package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.enums.ProcessState
import com.maverick.game.engine.common.extensions.equalsAny
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.extensions.orderedMapOf
import com.maverick.game.engine.common.interfaces.IFaceable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.cullables.ICullable
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setPosition
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.drawables.sprites.splitAndFlatten
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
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
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.contracts.IFreezableEntity
import com.megaman.maverick.game.entities.contracts.overlapsGameCamera
import com.megaman.maverick.game.entities.projectiles.DeathBomb
import com.megaman.maverick.game.entities.state.mapObjectId
import com.megaman.maverick.game.entities.utils.FreezableEntityHandler
import com.megaman.maverick.game.entities.utils.delayNextPossibleSpawn
import com.megaman.maverick.game.entities.utils.isNextPossibleSpawnDelayed
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.utils.extensions.getRandomPositionInBounds
import com.megaman.maverick.game.utils.extensions.getRotatedBounds
import com.megaman.maverick.game.utils.misc.FacingUtils
import com.megaman.maverick.game.weather.STORM_PUSH_SPEED
import com.megaman.maverick.game.world.body.*
import com.megaman.maverick.game.world.push.PushComponent
import com.megaman.maverick.game.world.push.PushKind

class Jetto(services: MegaServices) : AbstractEnemy(services), IFreezableEntity, IAnimatedEntity, IFaceable, ICullable {

    companion object {
        const val TAG = "Jetto"

        private val ANIM_KEYS = JettoColor.entries.map { color ->
            JettoState.entries.map { state -> "${color.name.lowercase()}/${state.name.lowercase()}" }
        }

        private val FLY_SQUINT_KEYS = JettoColor.entries.map { color -> "${color.name.lowercase()}/fly_squint" }
        private val FLY_OPEN_KEYS = JettoColor.entries.map { color -> "${color.name.lowercase()}/fly_open" }
        private val FLY_SQUINT_OPEN_KEYS =
            JettoColor.entries.map { color -> "${color.name.lowercase()}/fly_squint_open" }

        private const val SPEED = 12f

        private const val NET_SPEED_AGAINST_STORM = 3f
        private const val STORM_PUSH_SCALE = (SPEED - NET_SPEED_AGAINST_STORM) / STORM_PUSH_SPEED

        private const val CULL_TIME = 0.25f

        private const val BOMB_DROP_Y = -8f
        private const val BOMB_HATCH_OFFSET_X = 19f / ConstVals.PPM
        /** The bomb's art sits 1 game px left of its frame center, so this shift does not flip with [facing]. */
        private const val BOMB_ART_SHIFT_X = 1f / ConstVals.PPM
        private const val BOMB_SPAWN_OFFSET_Y = -26f / ConstVals.PPM
        private const val BOMB_DRAW_PRIORITY = -1
        private const val DROP_BOMB_DELAY = 0.2f

        private const val BOMB_DROP = "bomb_drop"
        private const val BOMB_DROP_OFFSET_Y = -38f / ConstVals.PPM
        private const val BOMB_DROP_FRAME_COUNT = 8
        private const val BOMB_DROP_FRAME_DURATION = 1f / 60f

        private const val FALL_EXPLODE_DELAY = 0.1f
        private const val FALL_BLINK_DELAY = 0.05f
        private const val FALL_GRAVITY = -56.25f

        private const val NEXT_POSSIBLE_SPAWN_DELAY = 1f

        private val animDefs = orderedMapOf(
            "fly" pairTo AnimationDef(3, 1, 0.1f, true),
            "fly_squint" pairTo AnimationDef(3, 1, 0.1f, true),
            "fly_open" pairTo AnimationDef(3, 1, 0.1f, true),
            "fly_squint_open" pairTo AnimationDef(3, 1, 0.1f, true),
            "fall" pairTo AnimationDef(),
            "frozen" pairTo AnimationDef()
        )
        private val regions = ObjectMap<String, TextureRegion>()
        private val bombDropFrames = Array<TextureRegion>()
    }

    private enum class JettoState { FLY, FALL, FROZEN }

    private enum class JettoColor { GRAY, BRONZE }

    override val invincible: Boolean
        get() = state == JettoState.FALL || super.invincible

    override lateinit var facing: Facing

    override var frozen: Boolean
        get() = freezeHandler.isFrozen()
        set(value) {
            freezeHandler.setFrozen(value)
        }

    private val freezeHandler = FreezableEntityHandler(
        this,
        onFrozen = { state = JettoState.FROZEN },
        onJustFinished = { state = JettoState.FALL }
    )

    private lateinit var state: JettoState

    private val cullTimer = Timer(CULL_TIME)

    private val dropBombDelay = Timer(DROP_BOMB_DELAY)

    private val fallExplodeTimer = Timer(FALL_EXPLODE_DELAY)
    private val fallBlinkTimer = Timer(FALL_BLINK_DELAY)
    private var fallBlink = false

    private lateinit var color: JettoColor

    private var passes = 0

    private val pushComponent: PushComponent
        get() = getComponent(PushComponent::class)!!

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.ENEMIES_1.source)
            JettoColor.entries.map { it.name.lowercase() }.forEach { color ->
                animDefs.keys().forEach { key -> regions.put("$color/$key", atlas.findRegion("$TAG/$color/$key")) }
            }
            atlas.findRegion("$TAG/$BOMB_DROP").splitAndFlatten(BOMB_DROP_FRAME_COUNT, 1, bombDropFrames)
        }
        super.init()
        addComponent(PushComponent(body, objectMapOf(PushKind.STORM pairTo STORM_PUSH_SCALE)))
        addComponent(defineAnimationsComponent())
    }

    override fun canSpawn(spawnProps: Properties): Boolean {
        if (!super.canSpawn(spawnProps)) return false
        if (!MegaGameEntities.getOfTag(TAG).isEmpty) return false

        val id = spawnProps.get(ConstKeys.ID, Int::class)!!
        val canSpawn = !isNextPossibleSpawnDelayed(services, TAG, id)
        GameLogger.debug(TAG, "canSpawn(): canSpawn=$canSpawn")

        return canSpawn
    }

    override fun onSpawn(spawnProps: Properties) {
        spawnProps.put(ConstKeys.CULL_OUT_OF_BOUNDS, false)
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        val center = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getCenter()
        body.setCenter(center)

        FacingUtils.setFacingOf(this)

        state = JettoState.FLY

        color = JettoColor.valueOf(
            spawnProps.getOrDefault(ConstKeys.COLOR, JettoColor.BRONZE.name, String::class).uppercase()
        )

        dropBombDelay.reset()

        cullTimer.reset()
        putCullable(ConstKeys.CUSTOM_CULL, this)

        fallExplodeTimer.setToEnd()
        fallBlinkTimer.reset()
        fallBlink = false

        passes = 1

        requestToPlaySound(SoundAsset.JET_SOUND, false)

        frozen = false
    }

    override fun onHealthDepleted() {
        GameLogger.debug(TAG, "onHealthDepleted(): do not destroy; set state to FALL")
        state = JettoState.FALL
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()

        if (overlapsGameCamera() && isHealthDepleted()) explode()

        delayNextPossibleSpawn(services, TAG, mapObjectId!!, NEXT_POSSIBLE_SPAWN_DELAY)

        frozen = false
    }

    override fun shouldBeCulled(delta: Float) = cullTimer.isFinished() &&
        (state == JettoState.FALL || passes >= 2)

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta ->
            freezeHandler.update(delta)

            if (frozen) {
                body.physics.velocity.x = 0f
                return@add
            }

            body.physics.velocity.x = SPEED * ConstVals.PPM * facing.value

            if (!body.getBounds().overlaps(services.gameCamera.getRotatedBounds())) cullTimer.update(delta)
            else cullTimer.reset()

            if (state == JettoState.FLY) {
                if (passes == 1) {
                    if (cullTimer.isFinished()) {
                        val centerX: Float
                        val facing: Facing
                        if (body.getBounds().getMaxX() < services.gameCamera.getRotatedBounds().getX()) {
                            centerX = services.gameCamera.getRotatedBounds().getX()
                            facing = Facing.RIGHT
                        } else {
                            centerX = services.gameCamera.getRotatedBounds().getMaxX()
                            facing = Facing.LEFT
                        }
                        body.setCenterX(centerX)
                        this.facing = facing

                        passes++

                        cullTimer.reset()

                        requestToPlaySound(SoundAsset.JET_SOUND, false)
                    }
                } else {
                    dropBombDelay.update(delta)
                    if (dropBombDelay.isFinished()) {
                        dropBomb()
                        dropBombDelay.reset()
                    }
                }
            } else {
                body.physics.velocity.x = 0f

                if (state != JettoState.FALL) return@add

                fallBlinkTimer.update(delta)
                if (fallBlinkTimer.isFinished()) {
                    fallBlink = !fallBlink
                    fallBlinkTimer.reset()
                }

                fallExplodeTimer.update(delta)
                if (fallExplodeTimer.isFinished()) {
                    val explosionProps = props(
                        ConstKeys.OWNER pairTo this,
                        ConstKeys.POSITION pairTo body.getBounds().getRandomPositionInBounds(services.random)
                    )
                    explode(explosionProps)

                    fallExplodeTimer.reset()
                }
            }
        }
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        body.setSize(3f * ConstVals.PPM, ConstVals.PPM.toFloat())
        body.drawingColor = Color.GRAY

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        val hitFunction: () -> Unit = { state = JettoState.FALL }

        val leftFixture =
            Fixture(body, FixtureType.SIDE, GameRectangle().setSize(0.1f * ConstVals.PPM, 0.75f * ConstVals.PPM))
        leftFixture.offsetFromBodyAttachment.x = -body.getWidth() / 2f
        leftFixture.setReceiver(Receivers.HIT_BY_BODY) { entity, processState ->
            if (processState.equalsAny(
                    ProcessState.BEGIN,
                    ProcessState.CONTINUE
                ) && entity is Jetto
            ) hitFunction.invoke()
        }
        leftFixture.putProperty(ConstKeys.SIDE, ConstKeys.LEFT)
        body.addFixture(leftFixture)
        leftFixture.drawingColor = Color.YELLOW
        debugShapes.add { leftFixture }

        val rightFixture =
            Fixture(body, FixtureType.SIDE, GameRectangle().setSize(0.1f * ConstVals.PPM, 0.75f * ConstVals.PPM))
        rightFixture.offsetFromBodyAttachment.x = body.getWidth() / 2f
        rightFixture.setReceiver(Receivers.HIT_BY_BODY) { entity, processState ->
            if (processState.equalsAny(
                    ProcessState.BEGIN,
                    ProcessState.CONTINUE
                ) && entity is Jetto
            ) hitFunction.invoke()
        }
        rightFixture.putProperty(ConstKeys.SIDE, ConstKeys.RIGHT)
        body.addFixture(rightFixture)
        rightFixture.drawingColor = Color.YELLOW
        debugShapes.add { rightFixture }

        val feetFixture =
            Fixture(body, FixtureType.FEET, GameRectangle().setSize(2.25f * ConstVals.PPM, 0.1f * ConstVals.PPM))
        feetFixture.offsetFromBodyAttachment.y = -body.getHeight() / 2f
        body.addFixture(feetFixture)
        feetFixture.drawingColor = Color.GREEN
        debugShapes.add { feetFixture }

        body.preProcess.put(ConstKeys.DEFAULT) {
            pushComponent.setScale(PushKind.STORM, if (state == JettoState.FLY) STORM_PUSH_SCALE else 0f)
            body.physics.gravity.y = if (state == JettoState.FALL) FALL_GRAVITY * ConstVals.PPM else 0f
            if (FacingUtils.isFacingBlock(this)) state = JettoState.FALL
            if (body.isSensing(BodySense.FEET_ON_GROUND)) {
                explode()
                destroy()
            }
        }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(
            this,
            body,
            BodyFixtureDef.of(FixtureType.BODY, FixtureType.DAMAGER, FixtureType.DAMAGEABLE)
        )
    }

    override fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(TAG, GameSprite().also { sprite -> sprite.setSize(4f * ConstVals.PPM, 2f * ConstVals.PPM) })
        .preProcess { _, sprite ->
            val position = if (isFacing(Facing.LEFT)) Position.CENTER_LEFT else Position.CENTER_RIGHT
            sprite.setPosition(body.getPositionPoint(position), position)
            sprite.translateX(0.5f * ConstVals.PPM * facing.value)
            sprite.setFlip(isFacing(Facing.LEFT), false)
            sprite.hidden = damageBlink || (state == JettoState.FALL && fallBlink)
        }
        .sprite(
            BOMB_DROP, GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 1))
                .also { sprite -> sprite.setSize(ConstVals.PPM.toFloat()) }
        )
        .preProcess { _, sprite ->
            val framesToDrop = MathUtils.round((DROP_BOMB_DELAY - dropBombDelay.time) / BOMB_DROP_FRAME_DURATION)
            val frame = BOMB_DROP_FRAME_COUNT - framesToDrop
            sprite.hidden = damageBlink || state != JettoState.FLY || passes < 2 ||
                frame !in 0 until BOMB_DROP_FRAME_COUNT
            if (sprite.hidden) return@preProcess
            sprite.setRegion(bombDropFrames[frame])
            sprite.setCenter(bombCenter(BOMB_DROP_OFFSET_Y))
        }
        .build()

    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .key(TAG)
        .animator(
            AnimatorBuilder()
                .setKeySupplier {
                    val squint = state == JettoState.FLY && pushComponent.pushVelocityX(PushKind.STORM) != 0f
                    val hatchOpen = state == JettoState.FLY && passes >= 2
                    when {
                        squint && hatchOpen -> FLY_SQUINT_OPEN_KEYS[color.ordinal]
                        squint -> FLY_SQUINT_KEYS[color.ordinal]
                        hatchOpen -> FLY_OPEN_KEYS[color.ordinal]
                        else -> ANIM_KEYS[color.ordinal][state.ordinal]
                    }
                }
                .applyToAnimations { animations ->
                    JettoColor.entries.map { it.name.lowercase() }.forEach { color ->
                        animDefs.forEach { entry ->
                            val key = entry.key
                            val (rows, columns, durations, loop) = entry.value
                            animations.put(
                                "$color/$key",
                                Animation(regions["$color/$key"], rows, columns, durations, loop)
                            )
                        }
                    }
                }
                .build()
        )
        .build()

    private fun dropBomb() {
        GameLogger.debug(TAG, "dropBomb()")

        val position = bombCenter(BOMB_SPAWN_OFFSET_Y)

        val impulse = GameObjectPools.fetch(Vector2::class)
            .set(0f, BOMB_DROP_Y)
            .scl(ConstVals.PPM.toFloat())

        val bomb = MegaEntityFactory.fetch(DeathBomb::class)!!
        bomb.spawn(
            props(
                ConstKeys.OWNER pairTo this,
                ConstKeys.IMPULSE pairTo impulse,
                ConstKeys.POSITION pairTo position,
                ConstKeys.PRIORITY pairTo BOMB_DRAW_PRIORITY
            )
        )
    }

    private fun bombCenter(offsetY: Float) = body.getCenter().add(
        (BOMB_HATCH_OFFSET_X * facing.value + BOMB_ART_SHIFT_X) * ConstVals.PPM,
        offsetY * ConstVals.PPM
    )
}
