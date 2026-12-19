package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.extensions.orderedMapOf
import com.maverick.game.engine.common.interfaces.IDirectional
import com.maverick.game.engine.common.interfaces.IFaceable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.direction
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
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.contracts.EnemyDeathEffect
import com.megaman.maverick.game.entities.contracts.IOwnable
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.decorations.StarknerTrailSprite
import com.megaman.maverick.game.entities.explosions.IceBombExplosion
import com.megaman.maverick.game.entities.explosions.MagmaExplosion
import com.megaman.maverick.game.entities.explosions.StarExplosion
import com.megaman.maverick.game.entities.invincible
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.utils.misc.FacingUtils
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getCenter
import kotlin.reflect.KClass

class Starkner(services: MegaServices) : AbstractEnemy(services, size = Size.SMALL, dmgDuration = DMG_DUR),
    IAnimatedEntity, IFaceable, IDirectional {

    companion object {
        const val TAG = "Starkner"
        private const val CULL_TIME = 2f
        private const val DMG_DUR = 0.25f
        private const val ROTS_PER_SEC = 4
        private const val MAX_TARGET_TIME = 2f
        private const val TRAIL_SPRITE_DELAY = 0.1f
        private val STATE_DURS = objectMapOf(
            StarknerState.SLEEP pairTo 0.5f,
            StarknerState.BLUE pairTo 1.5f,
            StarknerState.YELLOW pairTo 1f,
            StarknerState.RED pairTo 0.75f,
            StarknerState.BLACKHOLE pairTo 2f
        )
        private val STATE_SPEEDS = orderedMapOf(
            StarknerState.BLUE pairTo 5f,
            StarknerState.YELLOW pairTo 7.5f,
            StarknerState.RED pairTo 10f,
        )
        private val TELEGRAPH_DURS = objectMapOf(
            StarknerState.BLUE pairTo 0.6f,
            StarknerState.YELLOW pairTo 0.6f,
            StarknerState.RED pairTo 0.8f
        )
        private val SIZES = objectMapOf(
            StarknerState.SLEEP pairTo 0.75f,
            StarknerState.BLUE pairTo 0.75f,
            StarknerState.YELLOW pairTo 0.75f,
            StarknerState.RED pairTo 0.75f,
            StarknerState.BLACKHOLE pairTo 3f
        )
        private const val BLACKHOLE_FADE_DUR = 0.2f
        private val animDefs = orderedMapOf(
            "sleep" pairTo AnimationDef(),
            "blue" pairTo AnimationDef(),
            "yellow" pairTo AnimationDef(2, 1, 0.1f, true),
            "red" pairTo AnimationDef(3, 1, 0.05f, true),
            "blackhole" pairTo AnimationDef(2, 1, 0.1f, true),
            "blackhole_appear" pairTo AnimationDef(2, 1, 0.1f, false),
            "blackhole_disappear" pairTo AnimationDef(2, 1, 0.1f, false)
        )
        private val regions = ObjectMap<String, TextureRegion>()
        private val STATE_KEYS = StarknerState.entries.map { it.name.lowercase() }.toTypedArray()
    }

    enum class StarknerState { SLEEP, BLUE, YELLOW, RED, BLACKHOLE }

    enum class StarknerPhase { IDLE, TELEGRAPH, MOVE, RECOVER }

    override val invincible: Boolean
        get() = state == StarknerState.BLACKHOLE || super.invincible
    override var direction: Direction
        get() = body.direction
        set(value) {
            body.direction = value
        }
    override lateinit var facing: Facing

    lateinit var state: StarknerState
        private set
    var phase = StarknerPhase.IDLE
        private set
    var move: StarknerMove? = null
        private set
    private val stateTimer = Timer()
    private val telegraphTimer = Timer()

    private val allowedMoves = ObjectSet<StarknerMove>()
    private val stageMoves = Array<StarknerMove>()
    private var lastMoveIndex = -1

    // TODO: each move's own state goes here when its real path comes (078j steps 7 to 9)
    private val targetTimer = Timer(MAX_TARGET_TIME)
    private val target = Vector2()

    private val trailSpriteTimer = Timer(TRAIL_SPRITE_DELAY)

    private var rawRotation = 0f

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
        spawnProps.put(ConstKeys.CULL_TIME, CULL_TIME)
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        val state = spawnProps.get(ConstKeys.STATE)
        this.state = when (state) {
            is StarknerState -> state
            is String -> StarknerState.valueOf(state.uppercase())
            else -> StarknerState.SLEEP
        }
        if (this.state != StarknerState.SLEEP) damageTimer.reset() else damageTimer.setToEnd()

        val duration = STATE_DURS[this.state]
        if (duration != null) stateTimer.resetDuration(duration) else stateTimer.setToEnd()

        val size = SIZES[this.state]
        body.setSize(size * ConstVals.PPM)

        val center = when {
            spawnProps.containsKey(ConstKeys.BOUNDS) ->
                spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getCenter()
            else -> spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
        }
        body.setCenter(center)
        target.set(center)

        targetTimer.reset()

        val rawMoves = spawnProps.get(ConstKeys.MOVES, String::class)
        when (rawMoves) {
            null -> {
                allowedMoves.clear()
                for (i in 0 until StarknerMove.entries.size) allowedMoves.add(StarknerMove.entries[i])
            }
            else -> parseStarknerMoves(
                raw = rawMoves,
                out = allowedMoves
            )
        }
        enterStageMoves()
        phase = StarknerPhase.IDLE

        trailSpriteTimer.setToEnd()

        FacingUtils.setFacingOf(this)

        rawRotation = 0f
    }

    override fun canBeDamagedBy(damager: IDamagerEntity): Boolean {
        val result = when {
            !super.canBeDamagedBy(damager) -> false
            damager is IOwnable<*> -> {
                val owner = damager.owner
                owner !is AbstractEnemy
            }
            else -> true
        }
        GameLogger.debug(TAG, "canBeDamagedBy(): damager=$damager, result=$result")
        return result
    }

    override fun collectDeathEffects(out: ObjectSet<EnemyDeathEffect>) {
        if (state == StarknerState.BLACKHOLE) super.collectDeathEffects(out)
    }

    override fun onHealthDepleted() {
        GameLogger.debug(TAG, "onHealthDepleted(): state=$state")
        when (state) {
            StarknerState.SLEEP, StarknerState.BLUE -> {
                runHealthDepletedCallbacks()
                spawnStageExplosion(IceBombExplosion::class)
                changeStage(StarknerState.YELLOW)
            }
            StarknerState.YELLOW -> {
                runHealthDepletedCallbacks()
                spawnStageExplosion(StarExplosion::class)
                changeStage(StarknerState.RED)
            }
            StarknerState.RED -> {
                runHealthDepletedCallbacks()
                spawnStageExplosion(MagmaExplosion::class)
                changeStage(StarknerState.BLACKHOLE)
            }
            StarknerState.BLACKHOLE -> super.onHealthDepleted()
        }
    }

    private fun runHealthDepletedCallbacks() {
        for (i in 0 until onHealthDepletedCallbacks.size) onHealthDepletedCallbacks[i].invoke()
    }

    private fun spawnStageExplosion(type: KClass<out MegaGameEntity>) {
        val explosion = MegaEntityFactory.fetch(type)!!
        explosion.spawn(
            props(
                ConstKeys.OWNER pairTo this,
                ConstKeys.ACTIVE pairTo false,
                ConstKeys.POSITION pairTo body.getCenter()
            )
        )
    }

    /** Resets the damage timer, so that the hit that ended the last stage cannot also end the new one at once. */
    private fun changeStage(next: StarknerState) {
        GameLogger.debug(TAG, "changeStage(): $state to $next")
        state = next
        refillHealthAndRearmDepletion()
        damageTimer.reset()
        stateTimer.resetDuration(STATE_DURS[next])

        val center = body.getCenter()
        body.setSize(SIZES[next] * ConstVals.PPM)
        body.setCenter(center)
        body.physics.velocity.setZero()
        target.set(center)

        targetTimer.reset()
        enterStageMoves()
        phase = StarknerPhase.IDLE
        trailSpriteTimer.setToEnd()
        FacingUtils.setFacingOf(this)
        rawRotation = 0f
    }

    private fun enterStageMoves() {
        collectStageMoves(
            stage = state,
            allowed = allowedMoves,
            out = stageMoves
        )
        lastMoveIndex = -1
        move = null
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add update@{ delta ->
            direction = targetPlayer.direction

            if (services.gameCamera.rotating) {
                body.physics.velocity.setZero()
                return@update
            }

            when (state) {
                StarknerState.SLEEP -> {
                    stateTimer.update(delta)
                    if (stateTimer.isFinished()) {
                        GameLogger.debug(TAG, "update(): state timer finished, go to blue state")
                        state = StarknerState.BLUE
                        enterStageMoves()
                    }
                }
                StarknerState.BLUE, StarknerState.YELLOW, StarknerState.RED -> updateStarStage(delta)
                StarknerState.BLACKHOLE -> {
                    stateTimer.update(delta)
                    if (stateTimer.isFinished()) destroy()

                    if (!services.audio.isSoundPlaying(SoundAsset.BLACKHOLE_SOUND))
                        services.audio.playSound(SoundAsset.BLACKHOLE_SOUND, false)
                }
            }
        }
    }

    private fun updateStarStage(delta: Float) {
        val playerLive = targetPlayer.existenceState.liveAfterUpdate
        when (phase) {
            StarknerPhase.IDLE -> {
                holdStill()
                stateTimer.update(delta)
                if (playerLive && stateTimer.isFinished()) startTelegraph()
            }
            StarknerPhase.TELEGRAPH -> {
                holdStill()
                telegraphTimer.update(delta)
                if (!telegraphTimer.isFinished()) return
                if (playerLive) startMove() else enterIdle()
            }
            StarknerPhase.MOVE -> {
                if (!playerLive) {
                    holdStill()
                    phase = StarknerPhase.RECOVER
                } else if (updateMove(delta)) {
                    GameLogger.debug(TAG, "updateStarStage(): move $move done")
                    phase = StarknerPhase.RECOVER
                }
            }
            StarknerPhase.RECOVER -> {
                holdStill()
                // TODO: a recover for each move, when the real moves come (078j steps 7 to 9)
                enterIdle()
            }
        }
    }

    private fun holdStill() {
        body.physics.velocity.setZero()
        trailSpriteTimer.setToEnd()
        FacingUtils.setFacingOf(this)
    }

    private fun enterIdle() {
        stateTimer.reset()
        phase = StarknerPhase.IDLE
    }

    private fun startTelegraph() {
        lastMoveIndex = pickNextStarknerMoveIndex(
            random = services.random,
            count = stageMoves.size,
            lastIndex = lastMoveIndex
        )
        move = stageMoves[lastMoveIndex]
        telegraphTimer.resetDuration(TELEGRAPH_DURS[state])
        phase = StarknerPhase.TELEGRAPH
        GameLogger.debug(TAG, "startTelegraph(): move=$move")
    }

    private fun startMove() {
        // TODO: each move's own start, when its real path comes (078j steps 7 to 9)
        targetTimer.reset()
        target.set(targetPlayer.body.getCenter())
        phase = StarknerPhase.MOVE
        GameLogger.debug(TAG, "startMove(): move=$move, target=$target")
    }

    /** Runs one frame of the current move and returns true when the move is done. */
    private fun updateMove(delta: Float) = when (move!!) {
        // TODO: the swim path (078j step 7)
        StarknerMove.SWIM -> updateDash(delta)
        // TODO: the orbit path (078j step 7)
        StarknerMove.ORBIT -> updateDash(delta)
        // TODO: the ricochet path (078j step 8)
        StarknerMove.RICOCHET -> updateDash(delta)
        // TODO: the twinkle path (078j step 8)
        StarknerMove.TWINKLE -> updateDash(delta)
        // TODO: the homing path (078j step 8)
        StarknerMove.HOMING -> updateDash(delta)
        // TODO: the meteor dive (078j step 9)
        StarknerMove.METEOR -> updateDash(delta)
        // TODO: the supernova (078j step 9)
        StarknerMove.SUPERNOVA -> updateDash(delta)
    }

    private fun updateDash(delta: Float): Boolean {
        val speed = STATE_SPEEDS[state]
        val trajectory = GameObjectPools.fetch(Vector2::class)
            .set(target)
            .sub(body.getCenter())
            .nor()
            .scl(speed * ConstVals.PPM)
        body.physics.velocity.set(trajectory)

        trailSpriteTimer.update(delta)
        if (trailSpriteTimer.isFinished()) {
            val trailSprite = MegaEntityFactory.fetch(StarknerTrailSprite::class)!!
            trailSprite.spawn(
                props(
                    ConstKeys.STATE pairTo state,
                    ConstKeys.POSITION pairTo body.getCenter(),
                    ConstKeys.ROTATION pairTo sprites[TAG].rotation
                )
            )
            trailSpriteTimer.reset()
        }

        targetTimer.update(delta)
        return targetTimer.isFinished() || body.getCenter().epsilonEquals(target, 0.25f * ConstVals.PPM)
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        body.drawingColor = Color.GRAY

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        gdxArrayOf(FixtureType.DAMAGER, FixtureType.DAMAGEABLE).forEach { type ->
            val fixture = Fixture(body, type, GameCircle())
            body.addFixture(fixture)
            debugShapes.add { fixture }
        }

        body.preProcess.put(ConstKeys.DEFAULT) {
            val radius = body.getWidth() / 2f
            body.forEachFixture { fixture -> ((fixture as Fixture).rawShape as GameCircle).setRadius(radius) }
        }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    override fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(TAG, GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 5)))
        .preProcess { delta, sprite ->
            val size = when (state) {
                StarknerState.BLACKHOLE -> 5f
                else -> 2.5f
            }
            sprite.setSize(size * ConstVals.PPM)

            sprite.setCenter(body.getCenter())

            sprite.setOriginCenter()
            if (!services.clock.paused) when {
                phase == StarknerPhase.MOVE && targetPlayer.existenceState.liveAfterUpdate -> rawRotation += ROTS_PER_SEC * 360f * delta * -facing.value
                else -> rawRotation = direction.rotation
            }
            sprite.rotation = (rawRotation / 90f).toInt() * 90f

            sprite.setFlip(isFacing(Facing.RIGHT), false)

            sprite.hidden = damageBlink
        }
        .build()

    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .key(TAG)
        .animator(
            AnimatorBuilder()
                .setKeySupplier key@{
                    if (state == StarknerState.BLACKHOLE) {
                        val time = stateTimer.time
                        if (time < BLACKHOLE_FADE_DUR) return@key "blackhole_appear"
                        if (time > STATE_DURS[state] - BLACKHOLE_FADE_DUR) return@key "blackhole_disappear"
                    }
                    return@key STATE_KEYS[state.ordinal]
                }
                .applyToAnimations { animations ->
                    animDefs.forEach { entry ->
                        val key = entry.key
                        val (rows, columns, durations, loop) = entry.value
                        animations.put(key, Animation(regions[key], rows, columns, durations, loop))
                    }
                }
                .build()
        )
        .build()
}
