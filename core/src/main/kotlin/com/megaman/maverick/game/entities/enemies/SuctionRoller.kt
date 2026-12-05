package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.interfaces.IFaceable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.damage.IDamageableEntity
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setPosition
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.body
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
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.contracts.IFlattenable
import com.megaman.maverick.game.entities.contracts.IFreezableEntity
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.utils.FreezableEntityHandler
import com.megaman.maverick.game.utils.AnimationUtils
import com.megaman.maverick.game.utils.extensions.getPositionPoint
import com.megaman.maverick.game.utils.misc.FacingUtils
import com.megaman.maverick.game.world.body.*
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

class SuctionRoller(services: MegaServices) : AbstractEnemy(services, size = Size.SMALL), IFreezableEntity, IFaceable,
    IFlattenable {

    companion object {
        const val TAG = "SuctionRoller"

        private const val GRAVITY = -15.0f
        private const val VEL_X = 2.5f
        private const val VEL_Y = 2.5f

        private const val FLATTEN_FLOOR_TOLERANCE = 0.25f
        private const val FLATTEN_FINISH_SPEED = 3f
        private const val FLATTEN_UNPRESSED_FRAMES = 2
        private const val FLATTENED_SPRITE_PRIORITY_VALUE = -1
        private const val PANCAKE_DUR = 1.5f
        private const val PANCAKE_BLINK_DUR = 0.6f
        private const val PANCAKE_BLINK_INTERVAL = 0.1f

        private const val FLATTEN_SINK_START = 2f / 3f
        private const val DRUM_REST_HEIGHT_MAX = 0.5f
        private const val DRUM_REST_HEIGHT_PANCAKE = 0.3125f

        private val FLATTEN_KEYS = gdxArrayOf("flatten1", "flatten2", "flatten3", "pancake")

        private val regions = ObjectMap<String, TextureRegion>()
        private val animDefs = objectMapOf(
            "walk" pairTo AnimationDef(1, 5, 0.1f, true),
            "frozen" pairTo AnimationDef(),
            "flatten1" pairTo AnimationDef(),
            "flatten2" pairTo AnimationDef(),
            "flatten3" pairTo AnimationDef(),
            "pancake" pairTo AnimationDef()
        )
    }

    override lateinit var facing: Facing

    override var frozen: Boolean
        get() = freezeHandler.isFrozen()
        set(value) {
            freezeHandler.setFrozen(value)
        }

    private val freezeHandler = FreezableEntityHandler(this)

    private var onWall = false
    private var wasOnWall = false

    private var flattening = false
    private var flattenProgress = 0f
    private var drumFromLeft = false
    private var framesSincePressed = 0
    private val pancakeTimer = Timer(PANCAKE_DUR + PANCAKE_BLINK_DUR)
    private val pancakeBlinkTimer = Timer(PANCAKE_BLINK_INTERVAL)
    private var pancakeHidden = false

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.ENEMIES_1.source)
            animDefs.keys().forEach { key -> regions.put(key, atlas.findRegion("$TAG/$key")) }
        }
        super.init()
        addComponent(defineAnimationsComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        val spawn = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getPositionPoint(Position.BOTTOM_CENTER)
        body.positionOnPoint(spawn, Position.BOTTOM_CENTER)

        facing = if (targetPlayer.body.getX() > body.getX()) Facing.RIGHT else Facing.LEFT

        onWall = false
        wasOnWall = false

        frozen = false

        flattening = false
        flattenProgress = 0f
        drumFromLeft = false
        framesSincePressed = 0
        pancakeTimer.reset()
        pancakeBlinkTimer.reset()
        pancakeHidden = false
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        frozen = false
    }

    override fun canDamage(damageable: IDamageableEntity) = !flattening && super.canDamage(damageable)

    override fun canBeDamagedBy(damager: IDamagerEntity) = !flattening && super.canBeDamagedBy(damager)

    override fun flattenUnder(drum: GameRectangle): Float {
        if (!flattening) {
            if (!canStartFlatten(drum)) return 0f
            startFlatten(drum)
        }

        framesSincePressed = 0
        flattenProgress = max(flattenProgress, axleProgress(drum))
        return drumRestHeight()
    }

    private fun canStartFlatten(drum: GameRectangle): Boolean {
        // TODO: a frozen SuctionRoller is not flattened; this may need tuning (ticket #484)
        if (frozen) return false

        return !onWall && !isHealthDepleted() && body.isSensing(BodySense.FEET_ON_GROUND) &&
            abs(drum.getY() - body.getY()) <= FLATTEN_FLOOR_TOLERANCE * ConstVals.PPM
    }

    private fun startFlatten(drum: GameRectangle) {
        GameLogger.debug(TAG, "startFlatten()")
        flattening = true
        flattenProgress = 0f
        drumFromLeft = axleX(drum) < body.getCenter().x
        body.physics.velocity.x = 0f
        requestToPlaySound(SoundAsset.PANCAKE_SOUND, loop = false)
    }

    private fun axleX(drum: GameRectangle) = drum.getX() + drum.getWidth() / 2f

    private fun axleProgress(drum: GameRectangle): Float {
        val reach = (drum.getWidth() + body.getWidth()) / 2f
        val offset = body.getCenter().x - axleX(drum)
        val axleToCenter = if (drumFromLeft) offset else -offset
        return (1f - axleToCenter / reach).coerceIn(0f, 1f)
    }

    private fun drumRestHeight(): Float {
        if (flattenProgress <= FLATTEN_SINK_START) return DRUM_REST_HEIGHT_MAX * ConstVals.PPM

        val sunk = (flattenProgress - FLATTEN_SINK_START) / (1f - FLATTEN_SINK_START)
        return (DRUM_REST_HEIGHT_MAX + (DRUM_REST_HEIGHT_PANCAKE - DRUM_REST_HEIGHT_MAX) * sunk) * ConstVals.PPM
    }

    private fun flattenStage() = when {
        flattenProgress >= 1f -> 3
        flattenProgress > FLATTEN_SINK_START -> 2
        flattenProgress > 1f / 3f -> 1
        else -> 0
    }

    private fun updateFlatten(delta: Float) {
        body.physics.velocity.x = 0f

        if (flattenProgress < 1f) {
            framesSincePressed++
            if (framesSincePressed > FLATTEN_UNPRESSED_FRAMES)
                flattenProgress = min(1f, flattenProgress + FLATTEN_FINISH_SPEED * delta)
            return
        }

        pancakeTimer.update(delta)
        if (pancakeTimer.time > PANCAKE_DUR) {
            pancakeBlinkTimer.update(delta)
            if (pancakeBlinkTimer.isFinished()) {
                pancakeHidden = !pancakeHidden
                pancakeBlinkTimer.reset()
            }
        }
        if (pancakeTimer.isFinished()) destroy()
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta ->
            freezeHandler.update(delta)

            if (flattening) {
                updateFlatten(delta)
                return@add
            }

            if (frozen) {
                body.physics.velocity.x = 0f
                return@add
            }

            wasOnWall = onWall
            onWall = FacingUtils.isFacingBlock(this)

            if (targetPlayer.existenceState.liveAfterUpdate && body.isSensing(BodySense.FEET_ON_GROUND)) when {
                targetPlayer.body.getBounds().getPositionPoint(Position.BOTTOM_RIGHT).x < body.getX() ->
                    facing = Facing.LEFT

                targetPlayer.body.getX() > body.getBounds().getPositionPoint(Position.BOTTOM_RIGHT).x ->
                    facing = Facing.RIGHT
            }
        }
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.DYNAMIC)
        body.setSize(ConstVals.PPM.toFloat())
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        val bodyFixture = Fixture(
            body,
            FixtureType.BODY,
            GameRectangle().setSize(0.75f * ConstVals.PPM, ConstVals.PPM.toFloat()),
        )
        bodyFixture.putProperty(ConstKeys.GRAVITY_ROTATABLE, false)
        body.addFixture(bodyFixture)
        bodyFixture.drawingColor = Color.BLUE
        debugShapes.add { bodyFixture }

        val feetFixture =
            Fixture(body, FixtureType.FEET, GameRectangle().setSize(0.25f * ConstVals.PPM, 0.1f * ConstVals.PPM))
        feetFixture.offsetFromBodyAttachment.y = -body.getHeight() / 2f
        body.addFixture(feetFixture)
        feetFixture.drawingColor = Color.GREEN
        debugShapes.add { feetFixture }

        val leftFixture =
            Fixture(
                body,
                FixtureType.SIDE,
                GameRectangle().setSize(ConstVals.PPM / 32f, ConstVals.PPM.toFloat())
            )
        leftFixture.offsetFromBodyAttachment.x = -body.getWidth() / 2f
        leftFixture.offsetFromBodyAttachment.y = 0.25f * ConstVals.PPM
        leftFixture.putProperty(ConstKeys.SIDE, ConstKeys.LEFT)
        body.addFixture(leftFixture)
        leftFixture.drawingColor = Color.ORANGE
        debugShapes.add { leftFixture }

        val rightFixture = Fixture(
            body,
            FixtureType.SIDE,
            GameRectangle().setSize(0.1f * ConstVals.PPM, ConstVals.PPM.toFloat())
        )
        rightFixture.offsetFromBodyAttachment.x = body.getWidth() / 2f
        rightFixture.offsetFromBodyAttachment.y = 0.25f * ConstVals.PPM
        rightFixture.putProperty(ConstKeys.SIDE, ConstKeys.RIGHT)
        body.addFixture(rightFixture)
        rightFixture.drawingColor = Color.ORANGE
        debugShapes.add { rightFixture }

        val damageableFixture = Fixture(
            body,
            FixtureType.DAMAGEABLE,
            GameRectangle().setSize(0.75f * ConstVals.PPM, ConstVals.PPM.toFloat()),
        )
        body.addFixture(damageableFixture)

        val damagerFixture = Fixture(
            body,
            FixtureType.DAMAGER,
            GameRectangle().setSize(0.75f * ConstVals.PPM, ConstVals.PPM.toFloat()),
        )
        body.addFixture(damagerFixture)
        debugShapes.add { damagerFixture }

        body.preProcess.put(ConstKeys.DEFAULT) {
            body.physics.gravity.y =
                if (body.isSensing(BodySense.FEET_ON_GROUND)) 0f else GRAVITY * ConstVals.PPM

            if (flattening) body.physics.velocity.x = 0f
            else if (!frozen) when {
                onWall -> {
                    if (!wasOnWall) body.physics.velocity.x = 0f
                    body.physics.velocity.y = VEL_Y * ConstVals.PPM
                }
                else -> {
                    if (wasOnWall) body.translate(0f, ConstVals.PPM / 10f)
                    body.physics.velocity.x = VEL_X * ConstVals.PPM * facing.value
                }
            }
        }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    override fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite()
        sprite.setSize(2f * ConstVals.PPM)
        val component = SpritesComponent(TAG pairTo sprite)
        component.putPreProcess(TAG) { _, _ ->
            sprite.setFlip(facing == Facing.RIGHT, false)
            sprite.hidden = damageBlink || pancakeHidden
            sprite.priority.value = if (flattening) FLATTENED_SPRITE_PRIORITY_VALUE else 0

            val position = when {
                onWall -> if (facing == Facing.LEFT) Position.CENTER_LEFT else Position.CENTER_RIGHT
                else -> Position.BOTTOM_CENTER
            }

            val bodyPosition = when {
                onWall -> when (position) {
                    Position.CENTER_LEFT -> body.getPositionPoint(Position.CENTER_LEFT)
                    else -> body.getPositionPoint(Position.CENTER_RIGHT)
                }
                else -> body.getPositionPoint(Position.BOTTOM_CENTER)
            }

            sprite.setPosition(bodyPosition, position)

            sprite.setOriginCenter()
            sprite.rotation = when {
                onWall -> if (facing == Facing.LEFT) -90f else 90f
                else -> 0f
            }
        }
        return component
    }

    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .key(TAG)
        .animator(
            AnimatorBuilder()
                .setKeySupplier {
                    when {
                        frozen -> "frozen"
                        flattening -> FLATTEN_KEYS[flattenStage()]
                        else -> "walk"
                    }
                }
                .applyToAnimations { animations ->
                    AnimationUtils.loadAnimationDefs(animDefs, animations, regions)
                }
                .build()
        )
        .build()
}
