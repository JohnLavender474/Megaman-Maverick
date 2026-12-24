package com.megaman.maverick.game.entities.blocks

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.extensions.*
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setBounds
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.entities.facing
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.*
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.leftSideFixture
import com.megaman.maverick.game.entities.projectiles.Axe
import com.megaman.maverick.game.entities.projectiles.PreciousGem
import com.megaman.maverick.game.entities.projectiles.PreciousShard
import com.megaman.maverick.game.entities.rightSideFixture
import com.megaman.maverick.game.entities.state.CrusherComponent
import com.megaman.maverick.game.entities.state.SandReactionComponent
import com.megaman.maverick.game.entities.state.SandReaction
import com.megaman.maverick.game.entities.state.worldToBodySide
import com.megaman.maverick.game.entities.utils.getStandardEventCullingLogic
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.screens.levels.spawns.SpawnType
import com.megaman.maverick.game.utils.extensions.getBoundingRectangle
import com.megaman.maverick.game.utils.extensions.getPositionPoint
import com.megaman.maverick.game.world.body.*
import kotlin.math.max
import kotlin.math.min

class PushableBlock(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ISpritesEntity, ICullableEntity {

    companion object {
        const val TAG = "PushableBlock"

        const val METAL_CRATE = "MetalCrate"

        private const val DEFAULT_FRICTION_X = 5f
        private const val X_VEL_CLAMP = 8f

        private const val PUSH_IMPULSE = 10f
        private const val PROJECTILE_IMPULSE = 5f

        private const val GRAVITY = 37.5f
        private const val GROUND_GRAVITY = 1.5f

        private const val BODY_WIDTH = 2f
        private const val BODY_HEIGHT = 2f

        private const val LEDGE_TOLERANCE = 0.5f
        private const val REST_GAP = 0.01f

        private val regions = ObjectMap<String, TextureRegion>()
    }

    private class InnerBlock(services: MegaServices, private val pushableBody: Body) : Block(services) {

        override fun hitByProjectile(projectileFixture: IFixture) {
            val projectile = projectileFixture.getEntity()
            if (projectile.isAny(PreciousGem::class, PreciousShard::class, Axe::class)) return

            val projectileX = projectileFixture.getShape().getBoundingRectangle().getX()

            val isProjectileRightOfBlock = projectileX > pushableBody.getCenter().x

            var impulse = PROJECTILE_IMPULSE * ConstVals.PPM
            if (isProjectileRightOfBlock) impulse *= -1f

            if (players.anyLive {
                    (impulse > 0f && it.leftSideFixture.overlaps(pushableBody.getBounds())) ||
                        (impulse < 0f && it.rightSideFixture.overlaps(pushableBody.getBounds()))
                }
            ) {
                pushableBody.physics.velocity.x = 0f
                return
            }

            pushableBody.physics.velocity.x += impulse
        }
    }

    private var block: InnerBlock? = null

    private lateinit var spawnRoom: String

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.PLATFORMS_1.source)
            gdxArrayOf(METAL_CRATE).forEach { regions.put(it, atlas.findRegion(it)) }
        }
        super.init()
        addComponent(defineBodyComponent())
        addComponent(defineSpritesComponent())
        addComponent(defineCullablesComponent())
        addComponent(defineUpdatablesComponent())
        addComponent(SandReactionComponent(SandReaction.SUBMERGE))
    }

    override fun onSpawn(spawnProps: Properties) {
        val currentRoom = services.levelState.currentRoom?.name
        GameLogger.debug(TAG, "onSpawn(): currentRoom=$currentRoom, spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        val spawn = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!
            .getPositionPoint(Position.BOTTOM_CENTER)
        body.setBottomCenterToPoint(spawn)

        block = InnerBlock(services, body)
        block!!.spawn(
            props(
                ConstKeys.OWNER pairTo this,
                ConstKeys.CULL_OUT_OF_BOUNDS pairTo false,
                ConstKeys.FIXTURE_LABELS pairTo objectSetOf(FixtureLabel.NO_SIDE_TOUCHIE),
                ConstKeys.BOUNDS pairTo GameRectangle(body),
                ConstKeys.BLOCK_FILTERS pairTo { entity: IGameEntity, block: IGameEntity ->
                    blockFilter(entity, block)
                },
                ConstKeys.CUSTOM_PRE_PROCESS pairTo { blockBody: Body -> blockBody.set(body) },
            )
        )

        spawnRoom = spawnProps.get(SpawnType.SPAWN_ROOM, String::class)!!
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        block?.destroy()
        block = null
    }

    private fun blockFilter(entity: IGameEntity, block: IGameEntity) =
        entity == this && block == this.block

    // TODO: with 2 players, a player on the far side does not stop this move, because the velocity test in preProcess
    //  does not see a translate (ticket #342)
    // TODO: a gap narrower than this block, with 16 px or less on each side, cancels the slides, so the block can sink
    //  through both ledges (ticket #342)
    // TODO: this filter runs before the one-way rules in MegaCollisionHandler, so a one-way block acts as a solid ledge
    //  (ticket #342)
    private fun slideOffLedge(ledge: IBody): Boolean {
        val across = min(body.getMaxX(), ledge.getMaxX()) - max(body.getX(), ledge.getX())
        val down = ledge.getMaxY() - body.getY()
        if (down <= 0f || across > LEDGE_TOLERANCE * ConstVals.PPM || across <= down) return false
        for (block in body.getFeetBlocks()) if (block !is PrivateSandFloor) return false
        body.translate(if (body.getX() > ledge.getX()) down else -down, 0f)
        return true
    }

    private fun restsOnFeetBlock(): Boolean {
        for (block in body.getFeetBlocks()) if (body.getY() - block.body.getMaxY() <= REST_GAP) return true
        return false
    }

    private fun defineCullablesComponent() = CullablesComponent(
        objectMapOf(
            ConstKeys.CULL_EVENTS pairTo getStandardEventCullingLogic(
                this, objectSetOf(EventType.LEVEL_RESET, EventType.END_ROOM_TRANS), cull@{ event ->
                    val room = services.levelState.currentRoom?.name
                    val cull = event.key == EventType.LEVEL_RESET || room != spawnRoom
                    GameLogger.debug(
                        TAG,
                        "defineCullablesComponent(): event=$event, currentRoom=$room, spawnRoom=$spawnRoom, cull=$cull"
                    )
                    return@cull cull
                }
            )
        )
    )

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        if (body.isSensing(BodySense.FEET_ON_GROUND)) when {
            players.anyLive {
                it.leftSideFixture.overlaps(body.getBounds()) &&
                    it.facing == Facing.LEFT &&
                    it.body.physics.velocity.x < 0f
            } -> {
                val impulse = PUSH_IMPULSE * ConstVals.PPM * delta
                body.physics.velocity.x -= impulse
            }

            players.anyLive {
                it.rightSideFixture.overlaps(body.getBounds()) &&
                    it.facing == Facing.RIGHT &&
                    it.body.physics.velocity.x > 0f
            } -> {
                val impulse = PUSH_IMPULSE * ConstVals.PPM * delta
                body.physics.velocity.x += impulse
            }
        } else body.physics.velocity.x = 0f
    })

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.DYNAMIC)
        body.setSize(BODY_WIDTH * ConstVals.PPM, BODY_HEIGHT * ConstVals.PPM)
        body.physics.velocityClamp.x = X_VEL_CLAMP * ConstVals.PPM
        body.physics.defaultFrictionOnSelf.x = DEFAULT_FRICTION_X
        body.physics.applyFrictionY = false

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        body.addBlockFilter { other, _ -> other is Block && slideOffLedge(other.body) }

        val feetFixture = Fixture(
            body,
            FixtureType.FEET,
            GameRectangle().setSize((BODY_WIDTH - 2f * LEDGE_TOLERANCE) * ConstVals.PPM, 0.1f * ConstVals.PPM)
        )
        feetFixture.offsetFromBodyAttachment.y = -ConstVals.PPM.toFloat()
        feetFixture.setReceiver(Receivers.FILTER) { it.getEntity() != block }
        body.addFixture(feetFixture)
        debugShapes.add { feetFixture }

        body.preProcess.put(ConstKeys.DEFAULT) {
            val gravity = when {
                services.levelState.roomTransition -> 0f
                body.isSensing(BodySense.FEET_ON_GROUND) -> GROUND_GRAVITY
                else -> GRAVITY
            }
            body.physics.gravity.y = -gravity * ConstVals.PPM

            if (restsOnFeetBlock()) body.physics.velocity.y = 0f

            if (services.levelState.roomTransition) body.physics.velocity.setZero()

            val velocity = body.physics.velocity
            if (players.anyLive {
                    (velocity.x > 0f && it.leftSideFixture.overlaps(body.getBounds())) ||
                        (velocity.x < 0f && it.rightSideFixture.overlaps(body.getBounds()))
                }
            ) velocity.x = 0f
        }

        val crusher = CrusherComponent(
            bounds = { body.getBounds() },
            side = { worldToBodySide(worldSide = Direction.UP, bodyDirection = it.body.direction) },
            active = { body.physics.velocity.y < 0f }
        )
        addComponent(crusher)
        body.preProcess.put(ConstKeys.DEATH) { players.forEachLive { crusher.crush(it) } }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body, BodyFixtureDef.of(FixtureType.BODY))
    }

    private fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite()
        val component = SpritesComponent(sprite)
        component.putPreProcess { _, _ ->
            sprite.setRegion(regions[METAL_CRATE])
            sprite.setBounds(body.getBounds())
        }
        return component
    }

    override fun getType() = EntityType.BLOCK
}
