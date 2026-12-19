package com.megaman.maverick.game.entities.projectiles

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.isAny
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.shapes.IGameShape2D
import com.maverick.game.engine.damage.IDamageableEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.*
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.contracts.AbstractBoss
import com.megaman.maverick.game.entities.contracts.AbstractProjectile
import com.megaman.maverick.game.world.body.*
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sqrt

/**
 * A cannon orb of the Wily capsule (phases 2 and 3), on its own clock from its spawn: it flies out to its [ConstKeys.TARGET]
 * at [ConstKeys.SPEED], pauses there [ConstKeys.DELAY], then launches at the [ConstKeys.PLAYER]'s center at the launch
 * speed, so no owner that stops, freezes or changes phase leaves it paused. It explodes on a hit on a player or a block,
 * when a launched orb leaves the room ([ConstKeys.BOUNDS]) after it was in it (a pause point can be outside the room),
 * on a pop and at a boss defeat: the explosion art plays
 * [EXPLOSION_DURATION], and it hurts only for its first [EXPLOSION_DAMAGE_DURATION].
 */
class WilyCapsuleOrb(services: MegaServices) : AbstractProjectile(services, size = Size.MEDIUM) {

    companion object {
        const val TAG = "WilyCapsuleOrb"
        const val LAUNCH_BURST = "launch_burst"

        const val EXPLOSION_DURATION = 0.45f
        const val EXPLOSION_DAMAGE_DURATION = 0.2f

        private const val BALL_SIZE = 1f
        private const val EXPLOSION_SIZE = 2f

        /** The drawn flight angles, in degrees below the horizontal to the right; each angle has its own strip. */
        val FLIGHT_ANGLES = intArrayOf(0, 22, 45, 67, 90)
        private const val FLIGHT_ANGLE_STEP = 22.5f
        private const val FLIGHT_FRAME_SIZE = 64
        private const val FLIGHT_FRAMES = 4
        private const val FLIGHT_FRAME_DUR = 0.05f

        private const val PAUSE_FRAME_SIZE = 48
        private const val PAUSE_FRAMES = 8
        private const val PAUSE_FRAME_DUR = 0.09375f

        private const val LAUNCH_BURST_FRAME_SIZE = 64
        private const val LAUNCH_BURST_FRAMES = 5
        private const val LAUNCH_BURST_FRAME_DUR = 0.05f

        private const val EXPLOSION_FRAME_SIZE = 80
        private const val EXPLOSION_FRAMES = 9
        private const val EXPLOSION_FRAME_DUR = 0.05f

        private val flightFrames = Array<Array<TextureRegion>>()
        private val pauseFrames = Array<TextureRegion>()
        private val launchBurstFrames = Array<TextureRegion>()
        private val explosionFrames = Array<TextureRegion>()

        /** The index in [FLIGHT_ANGLES] of the drawn angle nearest to a velocity of ([vx], [vy]). */
        fun flightAngleIndex(vx: Float, vy: Float): Int {
            val degrees = atan2(abs(vy), abs(vx)) * MathUtils.radiansToDegrees
            return MathUtils.round(degrees / FLIGHT_ANGLE_STEP).coerceIn(0, FLIGHT_ANGLES.size - 1)
        }

        /** The frame at [time] of a strip of [frames] frames of [frameDur] each; the last frame holds unless [loop]. */
        fun frameAt(time: Float, frameDur: Float, frames: Int, loop: Boolean): Int {
            val frame = (time / frameDur).toInt()
            return if (loop) Math.floorMod(frame, frames) else frame.coerceAtMost(frames - 1)
        }

        private fun splitStrip(region: TextureRegion, frameSize: Int, frames: Int, out: Array<TextureRegion>) {
            for (i in 0 until frames) out.add(TextureRegion(region, i * frameSize, 0, frameSize, frameSize))
        }
    }

    enum class WilyCapsuleOrbState { FLYING_OUT, PAUSING, FLYING, EXPLODING }

    var orbState = WilyCapsuleOrbState.FLYING_OUT
        private set

    /** True until the orb launches or explodes: in the fly-out and the pause. */
    val launchPending: Boolean
        get() = orbState == WilyCapsuleOrbState.FLYING_OUT || orbState == WilyCapsuleOrbState.PAUSING

    /** True while the orb's fixtures hurt: before its explosion, and in the first part of it. */
    val hurts: Boolean
        get() = orbState != WilyCapsuleOrbState.EXPLODING || stateTime < EXPLOSION_DAMAGE_DURATION

    private val flyOutTarget = Vector2()
    private var flyOutSpeed = 0f
    private var pauseDuration = 0f
    private var launchTarget: IBodyEntity? = null
    private var launchSpeed = 0f
    private val expiryBounds = GameRectangle()
    private var enteredExpiryBounds = false

    private var stateTime = 0f
    private var flightAngleIndex = 0
    private var flipX = false
    private var flipY = false

    private val launchPoint = Vector2()
    private var launchBurstTime = LAUNCH_BURST_FRAMES * LAUNCH_BURST_FRAME_DUR

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (pauseFrames.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.WILY_FINAL_BOSS.source)
            for (angle in FLIGHT_ANGLES) {
                val frames = Array<TextureRegion>()
                splitStrip(atlas.findRegion("$TAG/flight", angle), FLIGHT_FRAME_SIZE, FLIGHT_FRAMES, frames)
                flightFrames.add(frames)
            }
            splitStrip(atlas.findRegion("$TAG/pause"), PAUSE_FRAME_SIZE, PAUSE_FRAMES, pauseFrames)
            splitStrip(atlas.findRegion("$TAG/$LAUNCH_BURST"), LAUNCH_BURST_FRAME_SIZE, LAUNCH_BURST_FRAMES, launchBurstFrames)
            splitStrip(atlas.findRegion("$TAG/explosion"), EXPLOSION_FRAME_SIZE, EXPLOSION_FRAMES, explosionFrames)
        }
        super.init()
        addComponent(defineUpdatablesComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        body.setSize(BALL_SIZE * ConstVals.PPM)
        body.setCenter(spawnProps.get(ConstKeys.POSITION, Vector2::class)!!)
        body.physics.velocity.setZero()
        flyOutTarget.set(spawnProps.get(ConstKeys.TARGET, Vector2::class)!!)
        flyOutSpeed = spawnProps.get(ConstKeys.SPEED, Float::class)!!
        pauseDuration = spawnProps.get(ConstKeys.DELAY, Float::class)!!
        launchTarget = spawnProps.get(ConstKeys.PLAYER, IBodyEntity::class)!!
        launchSpeed = spawnProps.get("${ConstKeys.LAUNCH}_${ConstKeys.SPEED}", Float::class)!!
        expiryBounds.set(spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!)
        enterState(WilyCapsuleOrbState.FLYING_OUT)
        enteredExpiryBounds = false
        launchBurstTime = LAUNCH_BURST_FRAMES * LAUNCH_BURST_FRAME_DUR
    }

    override fun onDestroy() {
        super.onDestroy()
        launchTarget = null
    }

    override fun hitBlock(blockFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) = explode()

    override fun hitProjectile(projectileFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) {
        val projectile = projectileFixture.getEntity()
        if (projectile.isAny(MoonScythe::class, Axe::class, PreciousGem::class)) explode()
    }

    override fun onDamageInflictedTo(damageable: IDamageableEntity) {
        super.onDamageInflictedTo(damageable)
        explode()
    }

    override fun onBossDefeated(boss: AbstractBoss) {
        GameLogger.debug(TAG, "onBossDefeated(): boss=$boss")
        explode()
    }

    fun pop() = explode()

    private fun explode() {
        if (orbState == WilyCapsuleOrbState.EXPLODING) return
        GameLogger.debug(TAG, "explode(): state=$orbState")
        enterState(WilyCapsuleOrbState.EXPLODING)
        body.physics.velocity.setZero()
        val center = body.getCenter()
        body.setSize(EXPLOSION_SIZE * ConstVals.PPM)
        body.setCenter(center)
        requestToPlaySound(SoundAsset.CAPSULE_ORB_EXPLOSION_SOUND, false)
    }

    private fun enterState(state: WilyCapsuleOrbState) {
        orbState = state
        stateTime = 0f
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        stateTime += delta
        launchBurstTime += delta
        when (orbState) {
            WilyCapsuleOrbState.FLYING_OUT -> if (flyOut(delta)) {
                body.physics.velocity.setZero()
                enterState(WilyCapsuleOrbState.PAUSING)
            }

            WilyCapsuleOrbState.PAUSING -> if (stateTime >= pauseDuration) launch()

            WilyCapsuleOrbState.FLYING -> when {
                expiryBounds.contains(body.getCenter()) -> enteredExpiryBounds = true
                enteredExpiryBounds -> explode()
            }

            WilyCapsuleOrbState.EXPLODING -> {
                body.physics.velocity.setZero()
                if (stateTime >= EXPLOSION_DURATION) destroy()
            }
        }
        val velocity = body.physics.velocity
        if (!velocity.isZero) {
            flightAngleIndex = flightAngleIndex(velocity.x, velocity.y)
            flipX = velocity.x < 0f
            flipY = velocity.y > 0f
        }
    })

    /** Flies toward [flyOutTarget] at [flyOutSpeed]; true once it is there (snapped in the frame it would pass it). */
    private fun flyOut(delta: Float): Boolean {
        val center = body.getCenter()
        val dx = flyOutTarget.x - center.x
        val dy = flyOutTarget.y - center.y
        val dist = sqrt(dx * dx + dy * dy)
        if (dist <= flyOutSpeed * delta) {
            body.setCenter(flyOutTarget)
            return true
        }
        body.physics.velocity.set(
            dx / dist * flyOutSpeed,
            dy / dist * flyOutSpeed
        )
        return false
    }

    /** At the target's center at the launch, at the launch speed; straight down when the orb is on it. */
    private fun launch() {
        val center = body.getCenter()
        val velocity = body.physics.velocity.set(launchTarget!!.body.getCenter()).sub(center)
        if (velocity.len2() < 0.0001f) velocity.set(0f, -1f)
        velocity.nor().scl(launchSpeed)
        launchPoint.set(center)
        launchBurstTime = 0f
        enterState(WilyCapsuleOrbState.FLYING)
        // The orbs of a volley launch in the same frame: one strike sound, not one per orb
        requestToPlaySound(SoundAsset.CAPSULE_ORB_STRIKE_SOUND, false)
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        body.drawingColor = Color.GRAY

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        val projectileFixture = Fixture(body, FixtureType.PROJECTILE, GameCircle())
        body.addFixture(projectileFixture)
        projectileFixture.drawingColor = Color.RED
        debugShapes.add { projectileFixture }

        val damagerFixture = Fixture(body, FixtureType.DAMAGER, GameCircle())
        body.addFixture(damagerFixture)

        body.preProcess.put(ConstKeys.DEFAULT) {
            (projectileFixture.rawShape as GameCircle).setRadius(body.getWidth() / 2f)
            (damagerFixture.rawShape as GameCircle).setRadius(body.getWidth() / 2f)
            body.forEachFixture { it.setActive(hurts) }
        }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    override fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(TAG, GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 5)))
        .preProcess { _, sprite -> placeOrb(sprite) }
        .sprite(LAUNCH_BURST, GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 5)))
        .preProcess { _, sprite -> placeLaunchBurst(sprite) }
        .build()

    private fun placeOrb(sprite: GameSprite) {
        val frameSize = when (orbState) {
            WilyCapsuleOrbState.FLYING_OUT, WilyCapsuleOrbState.FLYING -> {
                sprite.setRegion(flightFrames[flightAngleIndex][frameAt(stateTime, FLIGHT_FRAME_DUR, FLIGHT_FRAMES, true)])
                FLIGHT_FRAME_SIZE
            }

            WilyCapsuleOrbState.PAUSING -> {
                sprite.setRegion(pauseFrames[frameAt(stateTime, PAUSE_FRAME_DUR, PAUSE_FRAMES, true)])
                PAUSE_FRAME_SIZE
            }

            WilyCapsuleOrbState.EXPLODING -> {
                sprite.setRegion(explosionFrames[frameAt(stateTime, EXPLOSION_FRAME_DUR, EXPLOSION_FRAMES, false)])
                EXPLOSION_FRAME_SIZE
            }
        }
        val flies = orbState == WilyCapsuleOrbState.FLYING_OUT || orbState == WilyCapsuleOrbState.FLYING
        sprite.setFlip(flies && flipX, flies && flipY)
        val size = frameSize * ConstVals.GAME_PX_PER_NES_PX
        sprite.setSize(size, size)
        sprite.setCenter(body.getCenter())
    }

    /** The burst of the launch stays at the pause point; it does not move with the orb. */
    private fun placeLaunchBurst(sprite: GameSprite) {
        sprite.hidden = launchBurstTime >= LAUNCH_BURST_FRAMES * LAUNCH_BURST_FRAME_DUR
        if (sprite.hidden) return
        sprite.setRegion(launchBurstFrames[frameAt(launchBurstTime, LAUNCH_BURST_FRAME_DUR, LAUNCH_BURST_FRAMES, false)])
        val size = LAUNCH_BURST_FRAME_SIZE * ConstVals.GAME_PX_PER_NES_PX
        sprite.setSize(size, size)
        sprite.setCenter(launchPoint)
    }
}
