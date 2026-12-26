package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss
import com.megaman.maverick.game.entities.hazards.WilyCapsuleTentacle
import com.megaman.maverick.game.entities.hazards.WilyCapsuleTentacleJoint
import com.megaman.maverick.game.entities.megaman.constants.MegamanValues
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.setBodySense
import kotlin.math.abs

/** Mega Man's reaction to a claw that has planted or an aim that has locked, and the space he must get. */
internal const val REACTION = 0.5f
internal const val REACTION_HARD = 0.4f
internal const val ESCAPE_GAP = 0.25f

internal const val DUCK_HEIGHT = 0.9f
internal const val STAND_HEIGHT = 1.5f
private const val HALF_WIDTH = 0.5f
private const val FALL_GRAVITY = -MegamanValues.FALL_GRAVITY
private const val FALL_SPEED_MAX = 20f
private const val HOP_HEIGHT = 1.1f

/** The bumps and the wall steps of the room: left, right and top, tiles. */
internal val BUMPS_AND_STEPS = arrayOf(
    floatArrayOf(4f, 6f, 2f),
    floatArrayOf(10f, 12f, 2f),
    floatArrayOf(0f, 1f, 3f),
    floatArrayOf(15f, 16f, 3f)
)

/** Adds the bumps and the wall steps of the real room to the boss's spawn props. */
internal fun putBumpsAndSteps(props: Properties) = BUMPS_AND_STEPS.forEachIndexed { i, ground ->
    props.put(
        key = "lazor_ground_${i + 2}",
        value = RectangleMapObject(ground[0] * T, 0f, (ground[1] - ground[0]) * T, ground[2] * T)
    )
}

private fun phase2Handler(rig: WilyFinalBossRig): Any {
    val field = WilyFinalBoss::class.java.getDeclaredField("phase2Handler")
    field.isAccessible = true
    return field.get(rig.boss)
}

/** A field of the private phase 2 handler, by reflection. */
internal fun WilyFinalBossRig.phase2Field(name: String): Any? {
    val handler = phase2Handler(this)
    val field = handler.javaClass.getDeclaredField(name)
    field.isAccessible = true
    return field.get(handler)
}

internal fun WilyFinalBossRig.setPhase2Field(name: String, value: Any) {
    val handler = phase2Handler(this)
    val field = handler.javaClass.getDeclaredField(name)
    field.isAccessible = true
    field.set(handler, value)
}

/** Hangs the claws as the boss does for a hop to [hullCenter] (game px). */
internal fun WilyFinalBossRig.restClawsAt(hullCenter: Vector2) {
    val handler = phase2Handler(this)
    val method = handler.javaClass.getDeclaredMethod("poseClawsAtRest", Vector2::class.java)
    method.isAccessible = true
    method.invoke(handler, hullCenter)
}

/** Moves the anchor of the phase 2 hull to ([x], [y]) (tiles). */
internal fun WilyFinalBossRig.putHull(x: Float, y: Float) {
    (phase2Field("hullMotion") as WilyCapsuleHullMotion).anchor.set(x * T, y * T)
}

/** Stands Mega Man still with his center at [x] and his feet at [feet] (tiles). */
internal fun WilyFinalBossRig.putMegaman(x: Float, feet: Float) {
    val body = players[0].body
    body.setHeight(STAND_HEIGHT * T)
    body.setX(x * T - body.getWidth() / 2f)
    body.setY(feet * T)
    body.physics.velocity.setZero()
}

/** Stands Mega Man with his center at [x] and his feet at [feet] (tiles), or puts him in the air there. */
internal fun WilyFinalBossRig.standMegaman(x: Float, feet: Float = 1f, grounded: Boolean = true) {
    val body = players[0].body
    body.setX(x * T - body.getWidth() / 2f)
    body.setY(feet * T)
    body.setBodySense(
        bodySense = BodySense.FEET_ON_GROUND,
        value = grounded
    )
}

internal fun ticksOf(seconds: Float) = Math.round(seconds / STEP)

/** The hull center of the capsule, in tiles. */
internal fun WilyFinalBossRig.hull(): Vector2 = boss.body.getCenter(Vector2()).scl(1f / T)

/** The tip of [claw], in tiles. */
internal fun tipOf(claw: WilyCapsuleTentacle): Vector2 = claw.getTarget(Vector2())!!.scl(1f / T)

/** The joints of [claw], in chain order from the anchor. */
internal fun WilyFinalBossRig.jointsOf(claw: WilyCapsuleTentacle): List<WilyCapsuleTentacleJoint> =
    clawHitParts().filterIsInstance<WilyCapsuleTentacleJoint>().filter { it.owner === claw }

/** How far (tiles) [point] is from the segment [a] to [b]. */
internal fun segmentDistance(point: Vector2, a: Vector2, b: Vector2): Float {
    val abx = b.x - a.x
    val aby = b.y - a.y
    val lengthSquared = abx * abx + aby * aby
    val t = if (lengthSquared < 1e-9f) 0f
    else (((point.x - a.x) * abx + (point.y - a.y) * aby) / lengthSquared).coerceIn(0f, 1f)
    return point.dst(a.x + abx * t, a.y + aby * t)
}

/** A place where an attack aims at Mega Man: his center x and his feet, in the left half of the room. */
internal class Spot(val name: String, val x: Float, val feet: Float) {
    fun x(right: Boolean) = if (right) 16f - x else x
}

internal val SPOTS = listOf(
    Spot("floor", 3.5f, 1f),
    Spot("floor near the step", 3f, 1f),
    Spot("floor beside the corner", 2.4f, 1f),
    Spot("bump", 4.2f, 2f),
    Spot("corner", 1.5f, 1f),
    Spot("middle of the floor", 7.9f, 1f),
    Spot("wall step", 0.75f, 3f),
    Spot("low wall", 0.75f, 4f),
    Spot("wall", 0.75f, 6f),
    Spot("high wall", 0.75f, 8.5f),
    Spot("wall under the ceiling", 0.75f, 11f),
    Spot("platform's wall side", 1.6f, 7f),
    Spot("platform", 3f, 7f),
    Spot("platform's room side", 4.3f, 7f)
)

/** Mega Man's run speed [time] seconds into a run: his real ramp. */
private fun runSpeed(time: Float) = minOf(
    MegamanValues.RUN_IMPULSE * time,
    MegamanValues.RUN_MAX_SPEED * when {
        time < MegamanValues.RUN_1_TIME -> MegamanValues.RUN_1_SCALAR
        time < MegamanValues.RUN_2_TIME -> MegamanValues.RUN_2_SCALAR
        else -> MegamanValues.RUN_3_SCALAR
    }
)

/** The top (tiles) of what a body centered on [x] lands on from [feet]. */
internal fun floorUnder(x: Float, feet: Float): Float {
    var top = 1f
    for (ground in BUMPS_AND_STEPS)
        if (x + 0.499f > ground[0] && x - 0.499f < ground[1] && ground[2] <= feet + 0.01f) top = maxOf(top, ground[2])
    for (left in floatArrayOf(2f, 12f)) if (x + 0.499f > left && x - 0.499f < left + 2f && feet >= 6.99f) top = 7f
    return top
}

private fun blocked(x: Float, feet: Float) = x < 0.75f || x > 15.25f || BUMPS_AND_STEPS.any {
    x + 0.499f > it[0] && x - 0.499f < it[1] && it[2] > feet + 0.01f
}

/**
 * What Mega Man does: he runs to [x] at his real speed, falls, and there ducks when [ducks]; or he [stays] where he is,
 * on the wall too. He hops onto a bump in his way with the shortest jump, and does not slide or jump otherwise.
 */
internal class Way(val x: Float, val ducks: Boolean = false, val stays: Boolean = false) {
    override fun toString() = if (stays) "stays" else "to $x${if (ducks) " and ducks" else ""}"
}

/** One tick of an attack: its [beat], the seconds since the claw planted or the aim locked, and what hurts (tiles). */
internal class AttackFrame(val beat: String, val sinceLock: Float, rig: WilyFinalBossRig) {

    val hull: Vector2 = rig.boss.body.getCenter(Vector2()).scl(1f / T)
    private val names = ArrayList<String>()
    private val boxes = ArrayList<FloatArray>()

    init {
        for (entity in listOf(rig.boss) + rig.clawHitParts() + rig.barrels()) {
            val damagers = (entity as IBodyEntity).body.fixtures[FixtureType.DAMAGER] ?: continue
            for (damager in damagers) {
                if (!damager.isActive()) continue
                val shape = damager.getShape()
                val radius = if (shape is GameCircle) shape.getRadius() else 0f
                val box = shape.getBoundingRectangle(GameRectangle())
                names.add(entity::class.simpleName!!)
                boxes.add(
                    floatArrayOf(
                        (box.getX() + radius) / T,
                        (box.getY() + radius) / T,
                        (box.getMaxX() - radius) / T,
                        (box.getMaxY() - radius) / T,
                        radius / T
                    )
                )
            }
        }
    }

    /** The space (tiles) from Mega Man to the nearest part that hurts, 0 or less when it touches him, and that part. */
    fun gap(x: Float, feet: Float, height: Float): Pair<Float, String> {
        var least = Float.MAX_VALUE
        var part = ""
        for ((i, box) in boxes.withIndex()) {
            val dx = maxOf(box[0] - x - HALF_WIDTH, x - HALF_WIDTH - box[2], 0f)
            val dy = maxOf(box[1] - feet - height, feet - box[3], 0f)
            val gap = Vector2.len(dx, dy) - box[4]
            if (gap >= least) continue
            least = gap
            part = names[i]
        }
        return least to part
    }
}

/** The frames in which an attack touches a Mega Man who stays at ([x], [feet]). */
internal fun List<AttackFrame>.touches(x: Float, feet: Float) = filter {
    it.gap(
        x = x,
        feet = feet,
        height = STAND_HEIGHT
    ).first <= 0f
}

/** The least space that Mega Man has on [way] from ([x], [feet]) from the end of his [reaction] on. */
internal fun List<AttackFrame>.gapOnWay(x: Float, feet: Float, way: Way, reaction: Float): Float {
    var nowX = x
    var nowFeet = feet
    var fall = 0f
    var hopTop = 0f
    var least = Float.MAX_VALUE
    for (frame in this) {
        val time = frame.sinceLock - reaction
        if (time < 0f) continue
        if (way.stays) {
            least = minOf(least, frame.gap(
                x = x,
                feet = feet,
                height = STAND_HEIGHT
            ).first)
            continue
        }
        val step = runSpeed(time) * STEP
        val next = nowX + (way.x - nowX).coerceIn(-step, step)
        if (!blocked(
            x = next,
            feet = nowFeet
        )) nowX = next
        else if (nowFeet == floorUnder(
            x = nowX,
            feet = nowFeet
        ) && !blocked(
            x = next,
            feet = nowFeet + HOP_HEIGHT
        )) hopTop = nowFeet + HOP_HEIGHT
        val floor = floorUnder(
            x = nowX,
            feet = nowFeet
        )
        if (nowFeet < hopTop) nowFeet += MegamanValues.JUMP_VEL * STEP
        else {
            hopTop = 0f
            fall = minOf(FALL_SPEED_MAX, fall + FALL_GRAVITY * STEP)
            nowFeet = maxOf(floor, nowFeet - fall * STEP)
            if (nowFeet == floor) fall = 0f
        }
        val ducks = way.ducks && nowFeet == floor && abs(way.x - nowX) < 0.01f
        least = minOf(least, frame.gap(
            x = nowX,
            feet = nowFeet,
            height = if (ducks) DUCK_HEIGHT else STAND_HEIGHT
        ).first)
    }
    return least
}

/** The best way out of an attack for Mega Man at ([x], [feet]), and the least space that it leaves him. */
internal fun List<AttackFrame>.bestWay(x: Float, feet: Float, reaction: Float): Pair<Way, Float> {
    val ways = arrayListOf(Way(
        x = x,
        stays = true
    ))
    val stops = listOf(x) + (2..30).map { it / 2f }.map { it.coerceIn(0.75f, 15.25f) }
    for (stop in stops) for (ducks in listOf(false, true)) ways.add(Way(
        x = stop,
        ducks = ducks
    ))
    return ways.map {
        it to gapOnWay(
            x = x,
            feet = feet,
            way = it,
            reaction = reaction
        )
    }.maxBy { it.second }
}
