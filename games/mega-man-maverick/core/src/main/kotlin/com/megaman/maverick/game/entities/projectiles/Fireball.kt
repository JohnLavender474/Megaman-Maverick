package com.megaman.maverick.game.entities.projectiles

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Intersector
import com.badlogic.gdx.math.Rectangle
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.animations.IAnimation
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.UtilMethods
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.enums.ProcessState
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.shapes.IGameShape2D
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setPosition
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.*
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.MaverickSoundAsset
import com.megaman.maverick.game.assets.MaverickTextureAsset
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.contracts.AbstractProjectile
import com.megaman.maverick.game.entities.contracts.IFireEntity
import com.megaman.maverick.game.entities.contracts.overlapsGameCamera
import com.megaman.maverick.game.entities.enemies.ShieldAttacker
import com.megaman.maverick.game.entities.explosions.SmokePuff
import com.megaman.maverick.game.entities.hazards.FireballBar
import com.megaman.maverick.game.entities.state.mapObjectId
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getBoundingRectangle
import com.megaman.maverick.game.utils.extensions.getPositionPoint
import com.megaman.maverick.game.utils.extensions.getRotatedBounds
import com.megaman.maverick.game.utils.extensions.toGameRectangle
import com.megaman.maverick.game.utils.extensions.toGdxRectangle
import com.megaman.maverick.game.utils.misc.DirectionPositionMapper
import com.megaman.maverick.game.world.body.*

class Fireball(services: MegaServices) : AbstractProjectile(services), IAnimatedEntity, IFireEntity {

    companion object {
        const val TAG = "Fireball"

        const val BURST_ON_DAMAGE_INFLICTED = "burst_on_damage_inflicted"
        const val BURST_ON_HIT_BLOCK = "burst_on_hit_block"

        private const val BURST_CULL_DUR = 0.5f

        private const val NORMAL_SIZE = 0.35f
        private const val BURST_SIZE = 0.5f

        private val regions = ObjectMap<String, TextureRegion>()
    }

    private val burstCullTimer = Timer()
    private var burstDirection: Direction? = null

    private var burstOnHitBlock = true
    private var burst = false

    private var canDamage = true
    private var spawnSmoke = true
    private val collisionsToIgnore = ObjectSet<Int>()

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val fireballAtlas = services.assets.getTextureAtlas(TextureAsset.PROJECTILES_1.source)
            regions.put("fireball", fireballAtlas.findRegion("Fire/Fireball"))

            val flameAtlas = services.assets.getTextureAtlas(MaverickTextureAsset.HAZARDS_1.source)
            regions.put("burst", flameAtlas.findRegion("Flame"))
        }
        super.init()
        addComponent(defineAnimationsComponent())
        addComponent(defineUpdatablesComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        val spawn = spawnProps.getOrDefault(ConstKeys.POSITION, Vector2.Zero, Vector2::class)
        body.setCenter(spawn)

        val trajectory = spawnProps.getOrDefault(ConstKeys.TRAJECTORY, Vector2.Zero, Vector2::class)
        body.physics.velocity.set(trajectory)

        val cullTime = spawnProps.getOrDefault(ConstKeys.CULL_TIME, BURST_CULL_DUR, Float::class)
        burstCullTimer.resetDuration(cullTime)

        val gravity = spawnProps.getOrDefault(ConstKeys.GRAVITY, Vector2.Zero, Vector2::class)
        body.physics.gravity.set(gravity)

        burstOnHitBlock = spawnProps.getOrDefault(BURST_ON_HIT_BLOCK, true, Boolean::class)

        burst = false
        burstDirection = null

        canDamage = spawnProps.getOrDefault(ConstKeys.DAMAGER, true, Boolean::class)

        spawnSmoke = spawnProps.getOrDefault(ConstKeys.SMOKE, true, Boolean::class)

        val bodyType = spawnProps.getOrDefault(ConstKeys.BODY_TYPE, BodyType.DYNAMIC, BodyType::class)
        body.type = bodyType

        if (spawnProps.containsKey(ConstKeys.IGNORE))
            when (val value = spawnProps.get(ConstKeys.IGNORE)) {
                is Int -> collisionsToIgnore.add(value)
                is Iterable<*> -> value.forEach { id -> collisionsToIgnore.add(id as Int) }
                else -> throw Exception("Unsupported value for ${ConstKeys.IGNORE}: $value")
            }
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        collisionsToIgnore.clear()
    }

    override fun explodeAndDie(vararg params: Any?) {
        GameLogger.debug(TAG, "explodeAndDie(): params=$params")
        burst = true
        body.physics.gravity.setZero()
        try {
            val feetBounds = params[0] as GameRectangle
            val hitBounds = params[1] as GameRectangle
            burstDirection = UtilMethods.getOverlapPushDirection(feetBounds, hitBounds) ?: Direction.UP

            val overlap = GameObjectPools.fetch(Rectangle::class)
            Intersector.intersectRectangles(feetBounds.toGdxRectangle(), hitBounds.toGdxRectangle(), overlap)

            val position = DirectionPositionMapper.getInvertedPosition(burstDirection ?: Direction.UP)
            body.positionOnPoint(overlap.toGameRectangle().getPositionPoint(position), position)

            body.type = BodyType.DYNAMIC
        } catch (e: Exception) {
            GameLogger.error(TAG, "Error while creating fireball burst", e)
            destroy()
        }
        if (overlapsGameCamera()) requestToPlaySound(MaverickSoundAsset.ATOMIC_FIRE_SOUND, false)
    }

    override fun hitShield(shieldFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) {
        val entity = shieldFixture.getEntity()
        val id = entity.mapObjectId
        if (id != null && collisionsToIgnore.contains(id)) return
        if (owner != FireballBar || entity !is ShieldAttacker) {
            body.physics.velocity.x *= -1f
            requestToPlaySound(SoundAsset.DINK_SOUND, false)
        }
    }

    override fun hitWater(waterFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) {
        destroy()
        val spawn = GameObjectPools.fetch(Vector2::class).set(body.getCenter().x, waterFixture.getShape().getMaxY())
        val puff = MegaEntityFactory.fetch(SmokePuff::class)!!
        puff.spawn(props(ConstKeys.POSITION pairTo spawn, ConstKeys.OWNER pairTo owner))
        services.audio.playSound(SoundAsset.WHOOSH_SOUND, false)
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({
        val overlapsCamera = body.getBounds().overlaps(services.gameCamera.getRotatedBounds())
        val active = overlapsCamera && owner !is FireballBar
        body.physics.collisionOn = active
        body.forEachFixture { fixture ->
            // Damager fixture is set active/inactive in `body.preProcess`
            if (fixture.getType() != FixtureType.DAMAGER)
                fixture.setActive(active)
        }

        if (burst) {
            body.physics.velocity.setZero()
            burstCullTimer.update(it)
        }
        if (burstCullTimer.isFinished()) {
            destroy()
            if (spawnSmoke) {
                val position = when (burstDirection ?: Direction.UP) {
                    Direction.UP -> body.getPositionPoint(Position.BOTTOM_CENTER)
                    Direction.DOWN -> body.getPositionPoint(Position.TOP_CENTER)
                    Direction.LEFT -> body.getPositionPoint(Position.CENTER_RIGHT)
                    Direction.RIGHT -> body.getPositionPoint(Position.CENTER_LEFT)
                }

                val puff = MegaEntityFactory.fetch(SmokePuff::class)!!
                puff.spawn(
                    props(
                        ConstKeys.OWNER pairTo owner,
                        ConstKeys.POSITION pairTo position,
                        ConstKeys.DIRECTION pairTo burstDirection
                    )
                )
            }
        }
    })

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.DYNAMIC)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        body.setSize(0.35f * ConstVals.PPM)

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        val feetFixture =
            Fixture(body, FixtureType.FEET, GameRectangle().setSize(0.35f * ConstVals.PPM, 0.1f * ConstVals.PPM))
        feetFixture.setReceiver(Receivers.HIT_BY_BLOCK, ProcessState.BEGIN) { block, _ ->
            val id = block.mapObjectId
            if (block.body.hasBodyLabel(BodyLabel.COLLIDE_DOWN_ONLY) || (id != null && collisionsToIgnore.contains(id)))
                return@setReceiver

            if (burstOnHitBlock) explodeAndDie(
                feetFixture.getShape().getBoundingRectangle(),
                block.body.getBounds()
            )
        }
        feetFixture.offsetFromBodyAttachment.y = -body.getHeight() / 2f
        body.addFixture(feetFixture)
        feetFixture.drawingColor = Color.GREEN
        debugShapes.add { feetFixture }

        val damagerBounds = GameRectangle()
        val damagerFixture = Fixture(body, FixtureType.DAMAGER, damagerBounds)
        damagerFixture.attachedToBody = false
        body.addFixture(damagerFixture)
        damagerBounds.drawingColor = Color.RED
        debugShapes.add { damagerFixture }

        val projectileBounds = GameRectangle()
        val projectileFixture = Fixture(body, FixtureType.PROJECTILE, projectileBounds)
        projectileFixture.attachedToBody = false
        body.addFixture(projectileFixture)

        body.preProcess.put(ConstKeys.FIXTURES) {
            val size = if (burst) BURST_SIZE else NORMAL_SIZE
            damagerBounds.setSize(size * ConstVals.PPM)
            projectileBounds.setSize(size * ConstVals.PPM)

            val position = when {
                burst -> DirectionPositionMapper.getInvertedPosition(burstDirection ?: Direction.UP)
                else -> Position.CENTER
            }
            val bodyPoint = body.getPositionPoint(position)
            damagerBounds.positionOnPoint(bodyPoint, position)
            projectileBounds.positionOnPoint(bodyPoint, position)

            damagerFixture.setActive(canDamage)
            damagerFixture.drawingColor = if (damagerFixture.isActive()) Color.RED else Color.GRAY
        }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    override fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 5))
        val component = SpritesComponent(sprite)
        component.putPreProcess { _, sprite ->
            val size = if (burst) 1f else 2f
            sprite.setSize(size * ConstVals.PPM)

            val position = when {
                burst -> DirectionPositionMapper.getInvertedPosition(burstDirection ?: Direction.UP)
                else -> Position.CENTER
            }
            val bodyPosition = body.getPositionPoint(position)
            sprite.setPosition(bodyPosition, position)

            sprite.setOriginCenter()
            sprite.rotation = burstDirection?.rotation ?: 0f
        }
        return component
    }

    private fun defineAnimationsComponent(): AnimationsComponent {
        val keySupplier: (String?) -> String? = { if (burst) "burst" else "fireball" }
        val animations = objectMapOf<String, IAnimation>(
            "burst" pairTo Animation(regions["burst"], 1, 4, 0.1f, true),
            "fireball" pairTo Animation(regions["fireball"], 2, 2, 0.1f, true)
        )
        val animator = Animator(keySupplier, animations)
        return AnimationsComponent(this, animator)
    }
}
