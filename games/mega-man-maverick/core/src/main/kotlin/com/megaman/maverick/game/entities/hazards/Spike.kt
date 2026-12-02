package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.extensions.toObjectSet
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
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setPosition
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.entities.contracts.*
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.MaverickTextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.megaman.Megaman
import com.megaman.maverick.game.entities.utils.getGameCameraCullingLogic
import com.megaman.maverick.game.entities.utils.getStandardEventCullingLogic
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.misc.DirectionPositionMapper
import com.megaman.maverick.game.world.body.*

open class Spike(services: MegaServices) : MegaGameEntity(services), IChildEntity, IBodyEntity, ISpritesEntity,
    IAnimatedEntity, ICullableEntity, IDirectional, IEventListener {

    companion object {
        const val TAG = "Spike"
        private const val GRAVITY = 22.5f
        private const val GROUND_GRAVITY = 1.5f
        private var atlas: TextureAtlas? = null
    }

    override var direction: Direction
        get() = body.direction
        set(value) {
            body.direction = value
        }
    override val eventKeyMask = objectSetOf<Any>(EventType.BOSS_DEFEATED)
    override var parent: IGameEntity? = null

    private val offset = Vector2()

    private var block: Block? = null

    private var allowInstantDeath = true
    private var collisionOn = true

    private var followMegamanDir = false

    private var spriteWidth: Float? = null
    private var spriteHeight: Float? = null
    private val spriteOffset = Vector2()

    private var animation: Animation? = null
    private lateinit var region: TextureRegion

    // For some boss fights, there may be spikes present in the boss room. If this is true, then the spikes should
    // be destroyed when a boss is defeated.
    private var destroyOnBossDefeated = true

    private val cullOnOutOfBounds = getGameCameraCullingLogic(this)

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (atlas == null) atlas = services.assets.getTextureAtlas(MaverickTextureAsset.HAZARDS_1.source)
        super.init()
        addComponent(CullablesComponent())
        addComponent(defineBodyComponent())
        addComponent(defineSpritesComponent())
        addComponent(defineUpdatablesComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        services.events.addListener(this)

        val bounds = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!
        body.set(bounds)

        val bodyType = when {
            spawnProps.containsKey("${ConstKeys.BODY}_${ConstKeys.TYPE}") ->
                BodyType.valueOf(spawnProps.get("${ConstKeys.BODY}_${ConstKeys.TYPE}", String::class)!!.uppercase())
            else -> BodyType.DYNAMIC
        }
        body.type = bodyType

        direction = when {
            spawnProps.containsKey(ConstKeys.DIRECTION) ->
                Direction.valueOf(spawnProps.get(ConstKeys.DIRECTION, String::class)!!.uppercase())
            else -> services.gravity.direction
        }

        val gravityOn = spawnProps.getOrDefault(ConstKeys.GRAVITY_ON, false, Boolean::class)
        body.physics.gravityOn = gravityOn

        if (!gravityOn) parent?.let { if (it is IBodyEntity) offset.set(body.getCenter().sub(it.body.getCenter())) }

        spriteWidth = spawnProps.get(ConstKeys.SPRITE_WIDTH, Float::class)
        spriteHeight = spawnProps.get(ConstKeys.SPRITE_HEIGHT, Float::class)

        spriteOffset.x = spawnProps.getOrDefault("${ConstKeys.SPRITE}_${ConstKeys.OFFSET_X}", 0f, Float::class)
        spriteOffset.y = spawnProps.getOrDefault("${ConstKeys.SPRITE}_${ConstKeys.OFFSET_Y}", 0f, Float::class)

        val regionKey = spawnProps.get(ConstKeys.REGION, String::class)!!
        region = atlas!!.findRegion(regionKey)

        animation = if (spawnProps.isProperty(ConstKeys.ANIMATION, true)) {
            val animRows = spawnProps.get("${ConstKeys.ANIMATION}_${ConstKeys.ROWS}", Int::class)!!
            val animCols = spawnProps.get("${ConstKeys.ANIMATION}_${ConstKeys.COLUMNS}", Int::class)!!
            val animDuration = spawnProps.get("${ConstKeys.ANIMATION}_${ConstKeys.DURATION}", Float::class)!!
            Animation(region, animRows, animCols, animDuration)
        } else null

        val cullOutOfBounds = spawnProps.getOrDefault(ConstKeys.CULL_OUT_OF_BOUNDS, true, Boolean::class)
        when {
            cullOutOfBounds -> {
                cullOnOutOfBounds.reset()
                putCullable(ConstKeys.CULL_OUT_OF_BOUNDS, cullOnOutOfBounds)
            }
            else -> removeCullable(ConstKeys.CULL_OUT_OF_BOUNDS)
        }

        when {
            !cullOutOfBounds && spawnProps.containsKey(ConstKeys.CULL_EVENTS) -> {
                val cullEvents: ObjectSet<Any> =
                    spawnProps.get(ConstKeys.CULL_EVENTS, String::class)!!
                        .split(",")
                        .map { EventType.valueOf(it.uppercase()) }
                        .toObjectSet()
                val cullOnEvents = when {
                    cullEvents.isEmpty -> getStandardEventCullingLogic(this)
                    else -> getStandardEventCullingLogic(this, cullEvents)
                }
                putCullable(ConstKeys.CULL_EVENTS, cullOnEvents)
            }
            else -> removeCullable(ConstKeys.CULL_EVENTS)
        }

        val hasBlock = spawnProps.getOrDefault("${ConstKeys.HAS}_${ConstKeys.BLOCK}", true, Boolean::class)
        if (hasBlock) {
            block = MegaEntityFactory.fetch(Block::class)!!
            val blockProps = props(
                ConstKeys.BOUNDS pairTo spawnProps.get(ConstKeys.BOUNDS),
                ConstKeys.BLOCK_FILTERS pairTo TAG,
                ConstKeys.DRAW pairTo false
            )
            block!!.spawn(blockProps)
        }

        allowInstantDeath = spawnProps.getOrDefault(ConstKeys.INSTANT, true, Boolean::class)
        collisionOn = spawnProps.getOrDefault("${ConstKeys.COLLIDE}_${ConstKeys.ON}", true, Boolean::class)

        followMegamanDir =
            spawnProps.getOrDefault("${Megaman.TAG.lowercase()}_${ConstKeys.DIRECTION}", false, Boolean::class)

        destroyOnBossDefeated = spawnProps.getOrDefault(
            "${ConstKeys.DESTROY}_${ConstKeys.ON}_${ConstKeys.BOSS}_${ConstKeys.DEFEATED}", true, Boolean::class
        )
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()

        services.events.removeListener(this)

        block?.destroy()
        block = null

        parent = null

        offset.setZero()
    }

    override fun onEvent(event: Event) {
        GameLogger.debug(TAG, "onEvent(): event=$event")
        if (event.key == EventType.BOSS_DEFEATED && destroyOnBossDefeated) destroy()
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({
        if (followMegamanDir) direction = services.gravity.direction
    })

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.DYNAMIC)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        body.physics.receiveFrictionX = false
        body.physics.receiveFrictionY = false
        body.drawingColor = Color.GRAY

        val debugShapes = Array<() -> IDrawableShape?>()
        // debugShapes.add { body.getBounds() }

        val feetFixture = Fixture(body, FixtureType.FEET, GameRectangle().setSize(0.1f * ConstVals.PPM))
        feetFixture.setReceiver(Receivers.FILTER) { it.getEntity() != block }
        body.addFixture(feetFixture)
        feetFixture.drawingColor = Color.GREEN
        debugShapes.add { feetFixture }

        val deathFixture = Fixture(body, FixtureType.DEATH, GameRectangle())
        deathFixture.putProperty(ConstKeys.INSTANT, false)
        body.addFixture(deathFixture)
        deathFixture.drawingColor = Color.RED
        debugShapes.add { deathFixture }

        body.preProcess.put(ConstKeys.DEFAULT) {
            body.physics.collisionOn = collisionOn

            feetFixture.offsetFromBodyAttachment.y = -body.getHeight() / 2f
            (deathFixture.rawShape as GameRectangle).set(body.getBounds())

            val instant = if (allowInstantDeath) !body.isSensing(BodySense.FEET_ON_GROUND) else false
            deathFixture.putProperty(ConstKeys.INSTANT, instant)

            block?.let {
                it.body.setCenter(body.getCenter())
                it.body.physics.collisionOn = body.isSensing(BodySense.FEET_ON_GROUND)
            }

            val gravity = if (body.isSensing(BodySense.FEET_ON_GROUND)) GROUND_GRAVITY else GRAVITY
            val gravityVec = GameObjectPools.fetch(Vector2::class)
            when (direction) {
                Direction.UP -> gravityVec.set(0f, -gravity)
                Direction.DOWN -> gravityVec.set(0f, gravity)
                Direction.LEFT -> gravityVec.set(gravity, 0f)
                Direction.RIGHT -> gravityVec.set(-gravity, 0f)
            }.scl(ConstVals.PPM.toFloat())
            body.physics.gravity.set(gravityVec)

            parent?.let { p ->
                if (!body.physics.gravityOn && p is IBodyEntity) {
                    val parentCenter = p.body.getCenter()
                    val newCenter = parentCenter.add(offset)
                    body.setCenter(newCenter)
                }
            }
        }

        body.postProcess.put(ConstKeys.DEFAULT) { block?.body?.setCenter(body.getCenter()) }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body, BodyFixtureDef.of(FixtureType.DEATH))
    }

    private fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 10))
        val component = SpritesComponent(sprite)
        component.drawOffsetBody = {
            val p = parent
            if (!body.physics.gravityOn && p is IBodyEntity) p.body else null
        }
        component.putPreProcess { delta, _ ->
            sprite.setRegion(animation?.let {
                it.update(delta)
                it.getCurrentRegion()
            } ?: region)

            val width = if (spriteWidth != null) spriteWidth!! * ConstVals.PPM else body.getWidth()
            val height = if (spriteHeight != null) spriteHeight!! * ConstVals.PPM else body.getHeight()
            sprite.setSize(width, height)

            val position = DirectionPositionMapper.getPosition(direction).opposite()
            sprite.setPosition(body.getPositionPoint(position), position)

            sprite.translate(spriteOffset.x * ConstVals.PPM, spriteOffset.y * ConstVals.PPM)

            sprite.setOriginCenter()
            sprite.rotation = direction.rotation
        }
        return component
    }

    override fun getType() = EntityType.HAZARD
}
