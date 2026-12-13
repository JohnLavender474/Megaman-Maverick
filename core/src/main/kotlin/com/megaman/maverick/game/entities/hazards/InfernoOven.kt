package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.OrderedMap
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.animations.IAnimation
import com.maverick.game.engine.audio.AudioComponent
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.extensions.toGdxArray
import com.maverick.game.engine.common.interfaces.IDirectional
import com.maverick.game.engine.common.objects.Loop
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setPosition
import com.maverick.game.engine.entities.contracts.*
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.animations.AnimationDef
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.IHazard
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.contracts.overlapsGameCamera
import com.megaman.maverick.game.entities.utils.SpriteSkin
import com.megaman.maverick.game.entities.utils.getStandardEventCullingLogic
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.screens.levels.spawns.SpawnType
import com.megaman.maverick.game.utils.extensions.getBoundingRectangle
import com.megaman.maverick.game.utils.extensions.getOpposingPosition
import com.megaman.maverick.game.utils.extensions.getPositionPoint
import com.megaman.maverick.game.utils.misc.DirectionPositionMapper
import com.megaman.maverick.game.world.body.*

class InfernoOven(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ISpritesEntity, IAnimatedEntity,
    ICullableEntity, IAudioEntity, IDirectional, IDamagerEntity, IHazard {

    companion object {
        const val TAG = "InfernoOven"

        private const val FLAME = "flame"

        private const val SPRITE_WIDTH = 2f
        private const val SPRITE_HEIGHT = 6f

        private const val BODY_WIDTH = 2f
        private const val BODY_HEIGHT = 6f

        private const val DAMAGER_WIDTH = 0.5f
        private const val DAMAGER_HEIGHT = 3f

        private val SKINS = objectSetOf(SpriteSkin.DEFAULT, SpriteSkin.LAB)
        private val regions = ObjectMap<String, TextureRegion>()

        private val ANIMATION_KEYS = SpriteSkin.entries.map { skin ->
            InfernoOvenState.entries.map { state ->
                skin.regionName(
                    tag = TAG,
                    key = state.name.lowercase()
                )
            }.toTypedArray()
        }.toTypedArray()
        private val FLAME_KEYS = SpriteSkin.entries.map {
            it.regionName(
                tag = TAG,
                key = FLAME
            )
        }.toTypedArray()

        private fun animationKey(skin: SpriteSkin, state: InfernoOvenState) =
            ANIMATION_KEYS[skin.ordinal][state.ordinal]
        private val animDefs = ObjectMap<String, AnimationDef>()
    }

    private enum class InfernoOvenState(val duration: Float) { COLD(1f), WARMING_UP(1f), HOT(1f) }

    override var direction: Direction
        get() = body.direction
        set(value) {
            body.direction = value
        }

    private val loop = Loop(InfernoOvenState.entries.toGdxArray())
    private val currentState: InfernoOvenState
        get() = loop.getCurrent()
    private val timers = OrderedMap<InfernoOvenState, Timer>()
    private lateinit var spawnRoom: String
    private var skin = SpriteSkin.DEFAULT

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.HAZARDS_1.source)
            SKINS.forEach { entry ->
                InfernoOvenState.entries.forEach { state ->
                    val name = entry.regionName(TAG, state.name.lowercase())
                    regions.put(name, atlas.findRegion(name))
                }
                val flame = entry.regionName(TAG, FLAME)
                regions.put(flame, atlas.findRegion(flame))
            }
        }
        if (animDefs.isEmpty) {
            animDefs.put(InfernoOvenState.COLD.name.lowercase(), AnimationDef())
            animDefs.put(InfernoOvenState.WARMING_UP.name.lowercase(), AnimationDef(1, 2, 0.1f, true))
            animDefs.put(InfernoOvenState.HOT.name.lowercase(), AnimationDef(1, 2, 0.1f, true))
            animDefs.put(FLAME, AnimationDef(1, 2, 0.1f, true))
        }
        if (timers.isEmpty) InfernoOvenState.entries.forEach { state ->
            val timer = Timer(state.duration)
            timers.put(state, timer)
        }
        super.init()
        addComponent(defineUpdatablesComponent())
        addComponent(defineBodyComponent())
        addComponent(defineCullablesComponent())
        addComponent(defineSpritesComponent())
        addComponent(defineAnimationsComponent())
        addComponent(AudioComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        super.onSpawn(spawnProps)

        skin = SpriteSkin.of(TAG, spawnProps, SKINS)

        val direction =
            Direction.valueOf(spawnProps.getOrDefault(ConstKeys.DIRECTION, ConstKeys.UP, String::class).uppercase())

        val position = direction.getOpposingPosition()
        val spawn = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getPositionPoint(position)
        body.positionOnPoint(spawn, position)

        // set the class level `direction` var after setting the body (the body should be set assuming UP position)
        this.direction = direction

        loop.reset()
        timers.values().forEach { it.reset() }

        spawnRoom = spawnProps.get(SpawnType.SPAWN_ROOM, String::class)!!
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        val timer = timers[currentState]
        timer.update(delta)

        if (timer.isFinished()) {
            val nextState = loop.next()

            if (nextState == InfernoOvenState.HOT && overlapsGameCamera())
                requestToPlaySound(SoundAsset.FLAMETHROWER_SOUND, false)

            timer.reset()
        }
    })

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(BODY_WIDTH * ConstVals.PPM, BODY_HEIGHT * ConstVals.PPM)
        body.drawingColor = Color.GRAY

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        val damagerFixture = Fixture(
            body,
            FixtureType.DAMAGER,
            GameRectangle().setSize(DAMAGER_WIDTH * ConstVals.PPM, DAMAGER_HEIGHT * ConstVals.PPM)
        )
        damagerFixture.offsetFromBodyAttachment.y = DAMAGER_HEIGHT * ConstVals.PPM / 2f
        body.addFixture(damagerFixture)
        // debugShapes.add { damagerFixture }

        val explosionFixture= Fixture(body, FixtureType.EXPLOSION, GameRectangle())
        explosionFixture.attachedToBody = false
        body.addFixture(explosionFixture)
        explosionFixture.drawingColor = Color.ORANGE
        debugShapes.add { explosionFixture }

        body.preProcess.put(ConstKeys.DEFAULT) {
            val overlapsCamera = body.overlapsGameCam()

            damagerFixture.setActive(overlapsCamera && currentState == InfernoOvenState.HOT)
            damagerFixture.drawingColor = if (damagerFixture.isActive()) Color.RED else Color.WHITE

            explosionFixture.setActive(damagerFixture.isActive())
            (explosionFixture.rawShape as GameRectangle).set(damagerFixture.getShape().getBoundingRectangle())
        }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    private fun defineCullablesComponent() = CullablesComponent(
        objectMapOf(
            ConstKeys.CULL_EVENTS pairTo getStandardEventCullingLogic(
                this, objectSetOf(EventType.END_ROOM_TRANS), { event ->
                    val room = event.getProperty(ConstKeys.ROOM, RectangleMapObject::class)!!.name
                    val cull = room != spawnRoom
                    GameLogger.debug(
                        TAG,
                        "defineCullablesComponent(): currentRoom=$room, spawnRoom=$spawnRoom, cull=$cull"
                    )
                    cull
                }
            )
        )
    )

    private fun rotateAndPositionSprite(sprite: GameSprite) {
        sprite.setOriginCenter()
        sprite.rotation = direction.rotation

        val position = DirectionPositionMapper.getInvertedPosition(direction)
        sprite.setPosition(body.getPositionPoint(position), position)

        val translateX = if (direction == Direction.LEFT) -2f * ConstVals.PPM else 0f
        sprite.translateX(translateX)
    }

    private fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(
            TAG, GameSprite()
                .also { sprite ->
                    sprite.setSize(SPRITE_WIDTH * ConstVals.PPM, SPRITE_HEIGHT * ConstVals.PPM)
                }
        )
        .preProcess { _, sprite -> rotateAndPositionSprite(sprite) }
        .sprite(
            FLAME, GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 10))
                .also { sprite -> sprite.setSize(SPRITE_WIDTH * ConstVals.PPM, SPRITE_HEIGHT * ConstVals.PPM) }
        )
        .preProcess { _, sprite ->
            rotateAndPositionSprite(sprite)
            sprite.hidden = currentState != InfernoOvenState.HOT
        }
        .build()

    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .key(TAG)
        .animator(
            AnimatorBuilder()
                .setKeySupplier {
                    animationKey(
                        skin = skin,
                        state = currentState
                    )
                }
                .applyToAnimations { animations ->
                    SKINS.forEach { entry ->
                        InfernoOvenState.entries.forEach { state ->
                            val key = animationKey(
                                skin = entry,
                                state = state
                            )
                            val region = regions[key]
                            val animDef = animDefs[state.name.lowercase()]
                            animations.put(
                                key,
                                Animation(region, animDef.rows, animDef.cols, animDef.durations, animDef.loop)
                            )
                        }
                    }
                }
                .build()
        )
        .key(FLAME)
        .animator(
            Animator(
                keySupplier = { FLAME_KEYS[skin.ordinal] },
                animations = ObjectMap<String, IAnimation>().also { animations ->
                    val animDef = animDefs[FLAME]
                    SKINS.forEach { entry ->
                        val key = FLAME_KEYS[entry.ordinal]
                        animations.put(
                            key,
                            Animation(regions[key], animDef.rows, animDef.cols, animDef.durations, animDef.loop)
                        )
                    }
                },
                shouldAnimatePredicate = { currentState == InfernoOvenState.HOT }
            )
        )
        .build()

    override fun getType() = EntityType.HAZARD
}
