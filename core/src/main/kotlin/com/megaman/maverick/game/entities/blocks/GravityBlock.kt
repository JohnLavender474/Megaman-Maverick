package com.megaman.maverick.game.entities.blocks

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.audio.AudioComponent
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.ProcessState
import com.maverick.game.engine.common.extensions.*
import com.maverick.game.engine.common.interfaces.IDirectional
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setBounds
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IAudioEntity
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.entities.direction
import com.maverick.game.engine.players.forEach
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.state.CrusherComponent
import com.megaman.maverick.game.entities.utils.getStandardBodyDoUpdatePredicate
import com.megaman.maverick.game.entities.utils.getStandardEventCullingLogic
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.screens.levels.spawns.SpawnType
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.utils.extensions.getRotatedBounds
import com.megaman.maverick.game.world.body.*

class GravityBlock(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ICullableEntity, ISpritesEntity,
    IAudioEntity, IDirectional {

    companion object {
        const val TAG = "GravityBlock"

        const val MOON_CRATE = "MoonCrate"

        private const val GRAVITY = 37.5f
        private const val GROUND_GRAVITY = 1.5f

        private const val MOVED_DISTANCE = 0.25f

        private const val BODY_WIDTH = 2f
        private const val BODY_HEIGHT = 2f

        private val regions = ObjectMap<String, TextureRegion>()
    }

    override var direction: Direction
        get() = body.direction
        set(value) {
            body.direction = value
        }

    val movedFromSpawn: Boolean
        get() = !body.getCenter().epsilonEquals(spawnCenter, MOVED_DISTANCE * ConstVals.PPM)

    private val spawnCenter = Vector2()
    private var innerBlock: Block? = null
    private lateinit var spawnRoom: String
    private lateinit var regionKey: String

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.PLATFORMS_1.source)
            gdxArrayOf(MOON_CRATE).forEach { regions.put(it, atlas.findRegion(it)) }
        }
        super.init()
        addComponent(AudioComponent())
        addComponent(defineBodyComponent())
        addComponent(defineSpritesComponent())
        addComponent(defineCullablesComponent())
        addComponent(defineUpdatablesComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        val center = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getCenter()
        val bounds =
            GameObjectPools.fetch(GameRectangle::class)
                .setSize(BODY_WIDTH * ConstVals.PPM, BODY_HEIGHT * ConstVals.PPM)
                .setCenter(center)
        body.set(bounds)
        spawnCenter.set(center)

        bodyComponent.doUpdate = getStandardBodyDoUpdatePredicate(this, spawnProps)

        innerBlock = MegaEntityFactory.fetch(Block::class)!!
        innerBlock!!.spawn(
            props(
                ConstKeys.OWNER pairTo this,
                ConstKeys.DRAW pairTo false,
                ConstKeys.BOUNDS pairTo bounds,
                ConstKeys.CULL_OUT_OF_BOUNDS pairTo false,
                ConstKeys.BLOCK_FILTERS pairTo { entity: IGameEntity, block: IGameEntity ->
                    blockFilter(entity, block)
                },
                ConstKeys.DO_UPDATE pairTo bodyComponent.doUpdate
            )
        )

        spawnRoom = spawnProps.get(SpawnType.SPAWN_ROOM, String::class)!!
        regionKey = spawnProps.getOrDefault(ConstKeys.REGION, MOON_CRATE, String::class)
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()

        innerBlock?.destroy()
        innerBlock = null
    }

    private fun blockFilter(entity: IGameEntity, block: IGameEntity) =
        entity == this && block == this.innerBlock

    private fun defineUpdatablesComponent() = UpdatablesComponent({ direction = services.gravity.direction })

    private fun defineCullablesComponent() = CullablesComponent(
        objectMapOf(
            ConstKeys.CULL_EVENTS pairTo getStandardEventCullingLogic(
                this,
                objectSetOf(EventType.LEVEL_RESET, EventType.END_ROOM_TRANS, EventType.SET_TO_ROOM_NO_TRANS),
                { event ->
                    event.key == EventType.LEVEL_RESET ||
                        event.getProperty(ConstKeys.ROOM, RectangleMapObject::class)!!.name != spawnRoom
                }
            )
        )
    )

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.DYNAMIC)
        body.setSize(BODY_WIDTH * ConstVals.PPM, BODY_HEIGHT * ConstVals.PPM)
        body.physics.receiveFrictionX = false
        body.physics.receiveFrictionY = false
        body.drawingColor = Color.GRAY

        val debugShapes = Array<() -> IDrawableShape?>()
        // debugShapes.add { body.getBounds() }

        val feetFixture = Fixture(
            body,
            FixtureType.FEET,
            GameRectangle().setSize(BODY_WIDTH * 0.75f * ConstVals.PPM, 0.25f * ConstVals.PPM)
        )
        feetFixture.setReceiver(Receivers.HIT_BY_BLOCK, ProcessState.BEGIN) hitByBlock@{ block, _ ->
            if (block == innerBlock) return@hitByBlock

            if (services.gameCamera.getRotatedBounds().overlaps(body.getBounds()))
                requestToPlaySound(SoundAsset.POUND_SOUND, false)
        }
        feetFixture.offsetFromBodyAttachment.y = -body.getHeight() / 2f
        body.addFixture(feetFixture)
        feetFixture.drawingColor = Color.GREEN
        // debugShapes.add { feetFixture }

        body.preProcess.put(ConstKeys.BLOCK) {
            innerBlock!!.let {
                it.body.direction = direction
                it.body.set(body)
            }
        }
        body.preProcess.put(ConstKeys.FEET_BLOCKS) {
            val feetBlocks = body.getFeetBlocks()
            val filteredFeetBlocks = feetBlocks.removeIf { it == innerBlock }
            body.setFeetBlocks(filteredFeetBlocks)
        }
        body.preProcess.put(ConstKeys.GRAVITY) {
            val gravity = GameObjectPools.fetch(Vector2::class)
            val value = when {
                body.isSensing(BodySense.FEET_ON_GROUND) && !body.getFeetBlocks().isEmpty -> GROUND_GRAVITY
                else -> GRAVITY
            }
            when (direction) {
                Direction.UP -> gravity.set(0f, -value)
                Direction.DOWN -> gravity.set(0f, value)
                Direction.LEFT -> gravity.set(value, 0f)
                Direction.RIGHT -> gravity.set(-value, 0f)
            }.scl(ConstVals.PPM.toFloat())
            body.physics.gravity.set(gravity)
        }
        body.preProcess.put(ConstKeys.MOVEMENT) {
            when {
                direction.isVertical() -> body.physics.velocity.x = 0f
                else -> body.physics.velocity.y = 0f
            }
        }
        val crusher = CrusherComponent(
            { body.getBounds() }, { Direction.UP }, { !body.isSensing(BodySense.FEET_ON_GROUND) }
        )
        addComponent(crusher)
        body.preProcess.put(ConstKeys.DEATH) { players.forEach { crusher.crush(it) } }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(
            this,
            body,
            BodyFixtureDef.of(FixtureType.BODY)
        )
    }

    private fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, -1)))
        .preProcess { _, sprite ->
            sprite.setRegion(regions[regionKey])
            sprite.setBounds(body.getBounds())
        }
        .build()

    override fun getType() = EntityType.BLOCK
}
