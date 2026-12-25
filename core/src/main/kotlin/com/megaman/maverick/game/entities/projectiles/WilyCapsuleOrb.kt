package com.megaman.maverick.game.entities.projectiles

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectLongMap
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.shapes.IGameShape2D
import com.maverick.game.engine.damage.IDamageableEntity
import com.maverick.game.engine.damage.IDamagerEntity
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
import com.megaman.maverick.game.damage.StandardDamageNegotiator
import com.megaman.maverick.game.entities.contracts.AbstractBoss
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.blocks.WilyArenaPlatform
import com.megaman.maverick.game.entities.contracts.AbstractProjectile
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.explosions.ChargedShotExplosion
import com.megaman.maverick.game.entities.explosions.IceBombExplosion
import com.megaman.maverick.game.entities.explosions.ReactorExplosion
import com.megaman.maverick.game.entities.players.PlayerSabreSlash
import com.megaman.maverick.game.players.rootPlayer
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.OwnedArray
import com.megaman.maverick.game.world.body.*
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * A cannon orb of the Wily capsule (phases 2 and 3), on its own clock from its spawn: it flies out to its [ConstKeys.TARGET]
 * at [ConstKeys.SPEED], pauses there [ConstKeys.DELAY], then launches at the [ConstKeys.PLAYER]'s center at the launch
 * speed, so no owner that stops, freezes or changes phase leaves it paused. It explodes on a hit on a player or a block,
 * when a launched orb leaves the room ([ConstKeys.BOUNDS]) after it was in it (a pause point can be outside the room),
 * when a player's shot takes its [MAX_HEALTH] ([takeDamageFrom]), on a pop and at a boss defeat: the explosion art
 * plays [EXPLOSION_DURATION], and it hurts only for its first [EXPLOSION_DAMAGE_DURATION].
 *
 * With [STEERS_AROUND_PLATFORMS] (phase 2), a launched orb steers each frame at the launch speed, its heading turning
 * at most [STEER_TURN_RATE]: at the player while its swept path to him is clear, else at the cheapest corner of the
 * first [WilyArenaPlatform] in the way ([steerTarget]). A dodge that the turn rate cannot make still hits the platform.
 * Such an orb explodes in mid-air [STEER_LIFETIME] after its launch.
 *
 * Every attack of a player that hurts a normal enemy hurts the orb in each state before its explosion: shots, their
 * blasts, flames, a sabre and the needle spin's touch, for the damage of [damageFrom]. An attack counts once
 * ([countedBefore]), also when it pierces (a [SlashWave]) or stays in contact, and so does a shot with its own blast.
 */
class WilyCapsuleOrb(services: MegaServices) : AbstractProjectile(services, size = Size.MEDIUM), IDamageableEntity {

    companion object {
        const val TAG = "WilyCapsuleOrb"
        const val LAUNCH_BURST = "launch_burst"
        const val STEERS_AROUND_PLATFORMS = "steers_around_platforms"

        const val MAX_HEALTH = ConstVals.MAX_HEALTH

        const val EXPLOSION_DURATION = 0.45f
        const val EXPLOSION_DAMAGE_DURATION = 0.2f

        /** The most a steering orb's heading turns, in degrees per second. */
        const val STEER_TURN_RATE = 100f
        /** A steering orb explodes in mid-air this long (seconds) after its launch. */
        const val STEER_LIFETIME = 3f
        /** A detour corner is this far (tiles) out from the platform, past the orb's radius. */
        const val STEER_DETOUR_MARGIN = 0.5f

        /** The orb's body width (tiles) in its flight. */
        const val BALL_SIZE = 1f
        private const val EXPLOSION_SIZE = 2f

        /**
         * How far (tiles) the area that takes hits reaches past the orb. A running Mega Man's muzzle is up to 1.75 tiles
         * ahead of him, so without it a shot starts behind an orb that is about to touch him.
         */
        private const val DAMAGEABLE_MARGIN = 0.25f

        /** The orb takes this many times the damage of the [Size.MEDIUM] table, so a full charged shot destroys it. */
        private const val DAMAGE_SCALAR = 2
        /** The least that an attack in the table costs: no attack needs more than 3 hits. */
        private const val MIN_DAMAGE = MAX_HEALTH / 3

        /** How far, in game px, the center of a blast can be from the shot that burst into it ([countedBefore]). */
        private const val BLAST_CENTER_TOLERANCE = 0.1f

        /** The drawn flight angles, in degrees below the horizontal to the right; each angle has its own strip. */
        val FLIGHT_ANGLES = intArrayOf(0, 22, 45, 67, 90)
        private const val FLIGHT_ANGLE_STEP = 22.5f
        private const val FLIGHT_FRAME_SIZE = 64
        private const val FLIGHT_FRAMES = 4
        private const val FLIGHT_FRAME_DUR = 0.05f

        private const val PAUSE_FRAME_SIZE = 48
        private const val PAUSE_FRAMES = 8
        private const val PAUSE_FRAME_DUR = 0.09375f

        /** Under the capsule's cannon (6) while the orb leaves its hole. */
        const val IN_HOLE_DRAW_VALUE = 5
        /** Over the claw joints (7), tips (8) and their dust and sparks (9) once the orb is out (owner, 2026-12-21). */
        const val OUT_DRAW_VALUE = 10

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

        /**
         * True when a circle of [radius] that moves from ([ax], [ay]) to ([bx], [by]) touches the box ([minX], [minY]) to
         * ([maxX], [maxY]): a slab test of the segment on the box grown by [radius] on each side, so a graze counts.
         */
        fun sweptCircleHitsBox(
            ax: Float,
            ay: Float,
            bx: Float,
            by: Float,
            radius: Float,
            minX: Float,
            minY: Float,
            maxX: Float,
            maxY: Float
        ) = sweptCircleEntry(
            ax = ax,
            ay = ay,
            bx = bx,
            by = by,
            radius = radius,
            minX = minX,
            minY = minY,
            maxX = maxX,
            maxY = maxY
        ) >= 0f

        /** The segment's entry fraction (0 to 1) into the grown box of [sweptCircleHitsBox], or -1 when it misses. */
        fun sweptCircleEntry(
            ax: Float,
            ay: Float,
            bx: Float,
            by: Float,
            radius: Float,
            minX: Float,
            minY: Float,
            maxX: Float,
            maxY: Float
        ): Float {
            var tMin = 0f
            var tMax = 1f
            val dx = bx - ax
            val dy = by - ay
            for (axis in 0..1) {
                val start = if (axis == 0) ax else ay
                val dir = if (axis == 0) dx else dy
                val low = (if (axis == 0) minX else minY) - radius
                val high = (if (axis == 0) maxX else maxY) + radius
                if (abs(dir) < 0.0001f) {
                    if (start <= low || start >= high) return -1f
                    continue
                }
                var t1 = (low - start) / dir
                var t2 = (high - start) / dir
                if (t1 > t2) t1 = t2.also { t2 = t1 }
                if (t1 > tMin) tMin = t1
                if (t2 < tMax) tMax = t2
                if (tMin > tMax) return -1f
            }
            return tMin
        }

        /**
         * Where an orb of [radius] at [from] aims to reach [target] past the boxes [boxes] (4 floats per box: min x, min y,
         * max x, max y), in [out]: [target] when the swept path is clear; else the corner of the first box in the way, grown by
         * [radius] plus [margin], that the orb can reach straight and that makes the shortest path on to [target].
         * [target] again when no corner is reachable: the orb is already in the box's reach and hits it.
         */
        fun steerTarget(
            from: Vector2,
            target: Vector2,
            radius: Float,
            margin: Float,
            boxes: FloatArray,
            boxCount: Int,
            out: Vector2
        ): Vector2 {
            out.set(target)
            var first = -1
            var firstEntry = Float.MAX_VALUE
            for (i in 0 until boxCount) {
                val entry = sweptCircleEntry(
                    ax = from.x,
                    ay = from.y,
                    bx = target.x,
                    by = target.y,
                    radius = radius,
                    minX = boxes[i * 4],
                    minY = boxes[i * 4 + 1],
                    maxX = boxes[i * 4 + 2],
                    maxY = boxes[i * 4 + 3]
                )
                if (entry >= 0f && entry < firstEntry) {
                    first = i
                    firstEntry = entry
                }
            }
            if (first < 0) return out
            val minX = boxes[first * 4]
            val minY = boxes[first * 4 + 1]
            val maxX = boxes[first * 4 + 2]
            val maxY = boxes[first * 4 + 3]
            val grow = radius + margin
            var bestCost = Float.MAX_VALUE
            for (corner in 0..3) {
                val cx = if (corner % 2 == 0) minX - grow else maxX + grow
                val cy = if (corner < 2) minY - grow else maxY + grow
                val blocked = sweptCircleHitsBox(
                    ax = from.x,
                    ay = from.y,
                    bx = cx,
                    by = cy,
                    radius = radius,
                    minX = minX,
                    minY = minY,
                    maxX = maxX,
                    maxY = maxY
                )
                if (blocked) continue
                val cost = from.dst(cx, cy) + target.dst(cx, cy)
                if (cost < bestCost) {
                    bestCost = cost
                    out.set(cx, cy)
                }
            }
            return out
        }

        /**
         * Fills [into] with the bounds of the live arena platforms (4 floats per platform: min x, min y, max x, max y);
         * returns the array, grown when it was too small, and the count in [count].
         */
        fun collectPlatformBoxes(into: FloatArray, count: IntArray): FloatArray {
            val platforms = MegaGameEntities.getOfTag(WilyArenaPlatform.TAG).orderedItems()
            var boxes = into
            var n = 0
            for (i in 0 until platforms.size) {
                val platform = platforms[i] as WilyArenaPlatform
                if (!platform.existenceState.liveAfterUpdate) continue
                if (boxes.size < (n + 1) * 4) boxes = boxes.copyOf((n + 1) * 4)
                val bounds = platform.body.getBounds()
                boxes[n * 4] = bounds.getX()
                boxes[n * 4 + 1] = bounds.getY()
                boxes[n * 4 + 2] = bounds.getMaxX()
                boxes[n * 4 + 3] = bounds.getMaxY()
                n++
            }
            count[0] = n
            return boxes
        }

        /** [heading] turned toward [desired] (degrees) by at most [maxTurn] degrees, the short way round. */
        fun turnToward(heading: Float, desired: Float, maxTurn: Float): Float {
            val diff = (((desired - heading) % 360f) + 540f) % 360f - 180f
            return heading + diff.coerceIn(-maxTurn, maxTurn)
        }

        /** The shots of a player with a `SHIELD` fixture; a new weapon whose shot has one goes in here too. */
        private fun isShieldedShot(damager: IDamagerEntity) = damager is PreciousGem || damager is PreciousGemBomb ||
            damager is PreciousShard || damager is Axe || damager is MoonScythe

        /** The health that a hit of [damager] costs; 0 for a thing that hurts no normal enemy (a smoke puff). */
        private fun damageFrom(damager: IDamagerEntity): Int {
            if (isShieldedShot(damager)) return MAX_HEALTH
            val tableDamage = StandardDamageNegotiator.get(Size.MEDIUM, damager)
            return if (tableDamage <= 0) 0 else maxOf(tableDamage * DAMAGE_SCALAR, MIN_DAMAGE)
        }

        /**
         * Tells the attacks of one [damager] apart: a sabre slash is one entity for a whole chain of swings, and a pooled
         * shot can be spawned again in the frame after its hit.
         */
        private fun attackNumber(damager: IDamagerEntity) =
            if (damager is PlayerSabreSlash) damager.sabre!!.swings else (damager as MegaGameEntity).spawnOrder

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

    var health = MAX_HEALTH
        private set

    override val invincible: Boolean
        get() = orbState == WilyCapsuleOrbState.EXPLODING

    /** The [attackNumber] of the last hit of each live damager. */
    private val attacksCounted = ObjectLongMap<IDamagerEntity>()
    private val countedCenters = OwnedArray { Vector2() }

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
    private var steersAroundPlatforms = false
    private var platformBoxes = FloatArray(8)
    private val platformCount = IntArray(1)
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
        steersAroundPlatforms = spawnProps.getOrDefault(STEERS_AROUND_PLATFORMS, false, Boolean::class)
        enterState(WilyCapsuleOrbState.FLYING_OUT)
        enteredExpiryBounds = false
        launchBurstTime = LAUNCH_BURST_FRAMES * LAUNCH_BURST_FRAME_DUR
        health = MAX_HEALTH
        attacksCounted.clear()
        countedCenters.clear()
    }

    override fun onDestroy() {
        super.onDestroy()
        launchTarget = null
        attacksCounted.clear()
    }

    override fun hitBlock(blockFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) = explode()

    override fun canBeDamagedBy(damager: IDamagerEntity) =
        !invincible && damager.rootPlayer != null && !countedBefore(damager)

    /**
     * True for an attack that already hit this orb, and for the blast that such a shot burst into. A blast has no link to
     * its shot, but it stands still where the shot hit.
     */
    private fun countedBefore(damager: IDamagerEntity): Boolean {
        if (attacksCounted.get(damager, -1L) == attackNumber(damager)) return true
        val isBlast = damager is ChargedShotExplosion || damager is ReactorExplosion || damager is IceBombExplosion
        if (!isBlast) return false
        val center = (damager as IBodyEntity).body.getCenter()
        return countedCenters.any { it.epsilonEquals(center, BLAST_CENTER_TOLERANCE) }
    }

    override fun takeDamageFrom(damager: IDamagerEntity): Boolean {
        val damage = damageFrom(damager)
        if (damage <= 0) return false
        attacksCounted.put(damager, attackNumber(damager))
        health = (health - damage).coerceAtLeast(0)
        GameLogger.debug(TAG, "takeDamageFrom(): damager=$damager, damage=$damage, health=$health")
        if (health == 0) {
            explode()
            return true
        }
        countedCenters.add().set((damager as IBodyEntity).body.getCenter())
        requestToPlaySound(SoundAsset.ENEMY_DAMAGE_SOUND, false)
        return true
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

    /** Seconds until the launch: the rest of the fly-out at its speed and the pause; 0 once launched or exploding. */
    fun timeToLaunch() = when (orbState) {
        WilyCapsuleOrbState.FLYING_OUT -> body.getCenter().dst(flyOutTarget) / flyOutSpeed + pauseDuration
        WilyCapsuleOrbState.PAUSING -> maxOf(0f, pauseDuration - stateTime)
        else -> 0f
    }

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
        forgetGoneDamagers()
        stateTime += delta
        launchBurstTime += delta
        when (orbState) {
            WilyCapsuleOrbState.FLYING_OUT -> if (flyOut(delta)) {
                body.physics.velocity.setZero()
                enterState(WilyCapsuleOrbState.PAUSING)
            }

            WilyCapsuleOrbState.PAUSING -> if (stateTime >= pauseDuration) launch()

            WilyCapsuleOrbState.FLYING -> fly(delta)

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

    private fun forgetGoneDamagers() {
        val iterator = attacksCounted.keys()
        while (iterator.hasNext()) {
            val damager = iterator.next()
            if (!damager.existenceState.liveAfterUpdate) iterator.remove()
        }
    }

    private fun fly(delta: Float) {
        if (steersAroundPlatforms) {
            if (stateTime >= STEER_LIFETIME) {
                explode()
                return
            }
            steer(delta)
        }
        when {
            expiryBounds.contains(body.getCenter()) -> enteredExpiryBounds = true
            enteredExpiryBounds -> explode()
        }
    }

    /** Turns the heading toward [steerTarget] by at most [STEER_TURN_RATE] for [delta], at the launch speed. */
    private fun steer(delta: Float) {
        platformBoxes = collectPlatformBoxes(platformBoxes, platformCount)
        val boxCount = platformCount[0]
        val center = body.getCenter()
        val aim = steerTarget(
            from = center,
            target = launchTarget!!.body.getCenter(),
            radius = BALL_SIZE * ConstVals.PPM / 2f,
            margin = STEER_DETOUR_MARGIN * ConstVals.PPM,
            boxes = platformBoxes,
            boxCount = boxCount,
            out = GameObjectPools.fetch(Vector2::class)
        )
        val velocity = body.physics.velocity
        val heading = MathUtils.atan2(velocity.y, velocity.x) * MathUtils.radiansToDegrees
        val desired = MathUtils.atan2(aim.y - center.y, aim.x - center.x) * MathUtils.radiansToDegrees
        val turned = turnToward(
            heading = heading,
            desired = desired,
            maxTurn = STEER_TURN_RATE * delta
        ) * MathUtils.degreesToRadians
        velocity.set(cos(turned) * launchSpeed, sin(turned) * launchSpeed)
    }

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

        val damageableFixture = Fixture(body, FixtureType.DAMAGEABLE, GameCircle())
        body.addFixture(damageableFixture)

        body.preProcess.put(ConstKeys.DEFAULT) {
            (projectileFixture.rawShape as GameCircle).setRadius(body.getWidth() / 2f)
            (damagerFixture.rawShape as GameCircle).setRadius(body.getWidth() / 2f)
            (damageableFixture.rawShape as GameCircle)
                .setRadius(body.getWidth() / 2f + DAMAGEABLE_MARGIN * ConstVals.PPM)
            body.forEachFixture { it.setActive(hurts) }
            damageableFixture.setActive(!invincible)
        }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    override fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(TAG, GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, IN_HOLE_DRAW_VALUE)))
        .preProcess { _, sprite -> placeOrb(sprite) }
        .sprite(LAUNCH_BURST, GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, OUT_DRAW_VALUE)))
        .preProcess { _, sprite -> placeLaunchBurst(sprite) }
        .build()

    private fun placeOrb(sprite: GameSprite) {
        sprite.priority.value =
            if (orbState == WilyCapsuleOrbState.FLYING_OUT) IN_HOLE_DRAW_VALUE else OUT_DRAW_VALUE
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
