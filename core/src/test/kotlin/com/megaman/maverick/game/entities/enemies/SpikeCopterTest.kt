package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.audio.AudioComponent
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.locks.LocksComponent
import com.maverick.game.engine.points.PointsComponent
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.decorations.FallingPiece
import com.megaman.maverick.game.entities.hazards.SpikeTooth
import com.megaman.maverick.game.entities.megaman.constants.MegamanValues
import com.megaman.maverick.game.entities.projectiles.Fireball
import com.megaman.maverick.game.entities.projectiles.MagmaWave
import com.megaman.maverick.game.entities.state.WeaponWindupComponent
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.locks.MegaLockGroup
import com.megaman.maverick.game.state.Performance
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.isSensing
import com.megaman.maverick.game.utils.extensions.getCenter
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.round

private const val GRID = 0.25f * MET_PPM
private const val SMALL_OVERSHOOT = 0.0625f * MET_PPM
private const val BIG_OVERSHOOT = 0.28125f * MET_PPM
private const val COPTER_SPEED = 3f * MET_PPM
private const val LINE = 32f * GRID
private val FIXED_STEP = Performance.MEDIUM.fixedStep
private val STEP_PX = COPTER_SPEED * FIXED_STEP
private val START_DISTANCE = 8f * STEP_PX

private class FrameScenario(
    val name: String,
    val facing: Facing,
    val steps: IntArray,
    val copterFliesBack: Boolean,
    val maxOvershoot: Float
)

private val FRAME_SCENARIOS = arrayOf(
    FrameScenario(
        name = "approach",
        facing = Facing.RIGHT,
        steps = intArrayOf(4, 4),
        copterFliesBack = false,
        maxOvershoot = 0.01f
    ),
    FrameScenario(
        name = "small overshoot",
        facing = Facing.RIGHT,
        steps = intArrayOf(10),
        copterFliesBack = false,
        maxOvershoot = SMALL_OVERSHOOT
    ),
    FrameScenario(
        name = "big overshoot",
        facing = Facing.RIGHT,
        steps = intArrayOf(20, 4, 4, 4, 4),
        copterFliesBack = true,
        maxOvershoot = BIG_OVERSHOOT
    ),
    FrameScenario(
        name = "overshoot twice",
        facing = Facing.RIGHT,
        steps = intArrayOf(20, 20),
        copterFliesBack = true,
        maxOvershoot = BIG_OVERSHOOT
    ),
    FrameScenario(
        name = "big overshoot, facing left",
        facing = Facing.LEFT,
        steps = intArrayOf(20, 4, 4, 4, 4),
        copterFliesBack = true,
        maxOvershoot = BIG_OVERSHOOT
    )
)

class SpikeCopterTest : DescribeSpec({

    lateinit var rig: MetRig

    beforeEach { rig = MetRig(cameraTiles = 400f) }

    afterEach { rig.dispose() }

    fun copter(centerX: Float, centerY: Float): SpikeCopter {
        val copter = MegaEntityFactory.fetch(SpikeCopter::class)!!
        copter.spawn(
            props(
                ConstKeys.BOUNDS pairTo GameRectangle(
                    x = centerX - MET_PPM / 2f,
                    y = centerY - MET_PPM / 2f,
                    width = MET_PPM,
                    height = MET_PPM
                ),
                ConstKeys.CULL_OUT_OF_BOUNDS pairTo false,
                ConstKeys.CULL_EVENTS pairTo false
            )
        ) shouldBe true
        rig.engine.update(0f)
        return copter
    }

    fun teeth() = rig.liveOf<SpikeTooth>(SpikeTooth.TAG)

    fun step(delta: Float) = rig.engine.update(delta)

    fun stepUntilTeeth(delta: Float, maxSeconds: Float, onStep: () -> Unit = {}): Float {
        var time = 0f
        while (teeth().isEmpty() && time < maxSeconds) {
            step(delta)
            time += delta
            onStep()
        }
        return time
    }

    fun isOnGrid(x: Float) = abs(x - round(x / GRID) * GRID) < 0.001f

    fun lowerFloor() {
        rig.block(
            x = -30f,
            y = -4f,
            width = 90f,
            height = 1f
        )
        rig.placePlayer(
            x = 40f,
            y = -3f
        )
    }

    describe("a SpikeCopter drop") {
        for (delta in floatArrayOf(1f / 30f, 1f / 60f, 1f / 90f)) {
            for (facing in Facing.entries) {
                for (offset in 0 until GRID.toInt()) {
                    it("happens on an 8 px line within 1.5 s: ${round(1f / delta).toInt()} fps, $facing, offset $offset px") {
                        lowerFloor()
                        if (facing == Facing.LEFT) rig.placePlayer(
                            x = -25f,
                            y = -3f
                        )
                        val startX = 5f * GRID + offset
                        val copter = copter(
                            centerX = startX,
                            centerY = 5f * MET_PPM
                        )
                        val xs = Array<Float>()
                        val time = stepUntilTeeth(
                            delta = delta,
                            maxSeconds = 1.5f
                        ) { xs.add(copter.body.getCenter().x) }
                        withClue("time to drop") { time shouldBeLessThan 1.5f }
                        val centerX = copter.body.getCenter().x
                        withClue("copter center $centerX on an 8 px line") { isOnGrid(centerX) shouldBe true }
                        withClue("the copter flew toward the player") {
                            ((centerX - startX) * facing.value > 0f) shouldBe true
                        }
                        for (index in 0 until xs.size) {
                            withClue("step $index at ${xs[index]}: at most one step past the drop line") {
                                (xs[index] - centerX) * facing.value shouldBeLessThan COPTER_SPEED * delta + 0.001f
                            }
                        }
                        val lefts = Array<Float>()
                        teeth().sortedBy { it.body.getX() }.forEach { lefts.add(it.body.getX()) }
                        lefts.size shouldBe 4
                        for (index in 0 until 4) {
                            lefts[index] shouldBe (centerX - 2f * GRID + index * GRID plusOrMinus 0.001f)
                        }
                    }
                }
            }
        }

        for (scenario in FRAME_SCENARIOS) {
            it("frame scenario '${scenario.name}': drops on the line, fly-back ${scenario.copterFliesBack}") {
                lowerFloor()
                if (scenario.facing == Facing.LEFT) rig.placePlayer(
                    x = -25f,
                    y = -3f
                )
                val sign = scenario.facing.value
                val copter = copter(
                    centerX = LINE - sign * (GRID / 2f + COPTER_SPEED),
                    centerY = 5f * MET_PPM
                )
                step(0.5f)
                step(0.5f)
                withClue("no drop during the warm-up") { teeth().size shouldBe 0 }
                copter.body.setX(LINE - sign * START_DISTANCE - copter.body.getWidth() / 2f)
                var flewBack = false
                var maxPastLine = 0f
                for (steps in scenario.steps) {
                    if (teeth().isNotEmpty()) break
                    step(steps * FIXED_STEP)
                    val pastLine = (copter.body.getCenter().x - LINE) * sign
                    val headingBack = copter.body.physics.velocity.x * sign < 0f
                    if (pastLine > SMALL_OVERSHOOT) withClue("speed after an overshoot of $pastLine px") {
                        headingBack shouldBe true
                    }
                    if (headingBack) flewBack = true
                    maxPastLine = maxOf(maxPastLine, pastLine)
                }
                step(FIXED_STEP)
                withClue("4 teeth dropped") { teeth().size shouldBe 4 }
                copter.body.getCenter().x shouldBe (LINE plusOrMinus 0.001f)
                flewBack shouldBe scenario.copterFliesBack
                withClue("overshoot") { maxPastLine shouldBeLessThan scenario.maxOvershoot }
            }
        }

        it("drops on a line in the new direction when the player changes side during the wait") {
            lowerFloor()
            val copter = copter(
                centerX = 10f * GRID + GRID / 2f,
                centerY = 5f * MET_PPM
            )
            rig.ticks(1f)
            withClue("no drop before the turn") { teeth().size shouldBe 0 }
            rig.placePlayer(
                x = -25f,
                y = -3f
            )
            val turnX = copter.body.getCenter().x
            withClue("turn at $turnX, between two lines") { isOnGrid(turnX) shouldBe false }
            stepUntilTeeth(
                delta = 1f / 60f,
                maxSeconds = 1.5f
            )
            teeth().size shouldBe 4
            copter.facing shouldBe Facing.LEFT
            copter.body.getCenter().x shouldBe (floor(turnX / GRID) * GRID plusOrMinus 0.001f)
        }
    }

    describe("SpikeTooth") {
        it("lands flush: teeth over a ledge rest on its top, the others fall to the floor below") {
            rig.block(
                x = -30f,
                y = 0f,
                width = 30f,
                height = 1f
            )
            rig.block(
                x = -30f,
                y = -4f,
                width = 90f,
                height = 1f
            )
            rig.placePlayer(
                x = 40f,
                y = -3f
            )
            val copter = copter(
                centerX = -COPTER_SPEED - GRID / 2f,
                centerY = 5f * MET_PPM
            )
            stepUntilTeeth(
                delta = 1f / 60f,
                maxSeconds = 1.5f
            )
            copter.destroy()
            rig.ticks(3f)
            val sorted = teeth().sortedBy { it.body.getX() }
            sorted.size shouldBe 4
            sorted.map { it.body.getX() } shouldBe listOf(-2f * GRID, -GRID, 0f, GRID)
            sorted[0].body.getY() shouldBe (MET_PPM plusOrMinus 0.001f)
            sorted[1].body.getY() shouldBe (MET_PPM plusOrMinus 0.001f)
            sorted[2].body.getY() shouldBe (-3f * MET_PPM plusOrMinus 0.001f)
            sorted[3].body.getY() shouldBe (-3f * MET_PPM plusOrMinus 0.001f)
        }

        it("rests flush and still for 30 s from the first grounded step, with no sink, slide or hover") {
            rig.block(
                x = -30f,
                y = 0f,
                width = 90f,
                height = 1f
            )
            rig.placePlayer(
                x = 40f,
                y = 1f
            )
            val copter = copter(
                centerX = 5f * GRID + GRID / 2f,
                centerY = 8f * MET_PPM
            )
            stepUntilTeeth(
                delta = 1f / 60f,
                maxSeconds = 1.5f
            )
            copter.destroy()
            val lefts = teeth().sortedBy { it.body.getX() }.map { it.body.getX() }
            var time = 0f
            while (time < 30f) {
                rig.tick()
                time += 1f / 60f
                val sorted = teeth().sortedBy { it.body.getX() }
                withClue("at $time s") {
                    sorted.size shouldBe 4
                    for (index in 0 until 4) {
                        val tooth = sorted[index]
                        tooth.body.getX() shouldBe lefts[index]
                        if (tooth.body.isSensing(BodySense.FEET_ON_GROUND))
                            tooth.body.getY() shouldBe (MET_PPM plusOrMinus 0.0001f)
                    }
                }
            }
            teeth().all { it.body.isSensing(BodySense.FEET_ON_GROUND) } shouldBe true
        }

        for (turn in arrayOf(Direction.DOWN, Direction.LEFT, Direction.RIGHT)) {
            it("stays put on the floor when the world gravity turns $turn") {
                rig.block(
                    x = -30f,
                    y = 0f,
                    width = 90f,
                    height = 1f
                )
                rig.placePlayer(
                    x = 40f,
                    y = 1f
                )
                val copter = copter(
                    centerX = 5f * GRID,
                    centerY = 5f * MET_PPM
                )
                stepUntilTeeth(
                    delta = 1f / 60f,
                    maxSeconds = 1.5f
                )
                copter.destroy()
                rig.ticks(2f)
                val landed = teeth().map { it.body.getX() to it.body.getY() }
                landed.size shouldBe 4
                rig.gravity.set(turn)
                rig.ticks(5f)
                teeth().map { it.body.getX() to it.body.getY() } shouldBe landed
            }
        }

        it("a tooth with sideways speed stays flush on the floor and keeps that speed") {
            val speed = 2f * MET_PPM
            rig.block(
                x = -30f,
                y = 0f,
                width = 90f,
                height = 1f
            )
            rig.placePlayer(
                x = 40f,
                y = 1f
            )
            val tooth = MegaEntityFactory.fetch(SpikeTooth::class)!!
            tooth.spawn(
                props(
                    ConstKeys.POSITION pairTo Vector2(0f, 3f * MET_PPM),
                    ConstKeys.IMPULSE pairTo Vector2(speed, 0f),
                    ConstKeys.CULL_OUT_OF_BOUNDS pairTo false
                )
            ) shouldBe true
            rig.engine.update(0f)
            rig.ticksUntil(2f) { tooth.body.isSensing(BodySense.FEET_ON_GROUND) } shouldBe true
            var time = 0f
            while (time < 10f) {
                rig.tick()
                time += 1f / 60f
                withClue("at $time s") {
                    tooth.body.isSensing(BodySense.FEET_ON_GROUND) shouldBe true
                    tooth.body.getY() shouldBe (MET_PPM plusOrMinus 0.0001f)
                    tooth.body.physics.velocity.x shouldBe (speed plusOrMinus 0.001f)
                }
            }
        }

        it("lets a charged shot pass through all 4 teeth, and each tooth breaks into 3 shards") {
            rig.block(
                x = -30f,
                y = 0f,
                width = 90f,
                height = 1f
            )
            rig.placePlayer(
                x = 40f,
                y = 1f
            )
            val copter = copter(
                centerX = 5f * GRID,
                centerY = 5f * MET_PPM
            )
            stepUntilTeeth(
                delta = 1f / 60f,
                maxSeconds = 1.5f
            )
            copter.destroy()
            rig.ticks(2f)
            teeth().size shouldBe 4
            val shot = rig.chargedShot(
                full = true,
                x = -6f,
                y = 1.51f,
                direction = 1f
            )
            rig.ticksUntil(1.5f) { teeth().isEmpty() } shouldBe true
            withClue("the shot keeps going right") { (shot.body.physics.velocity.x > 0f) shouldBe true }
            rig.liveOf<FallingPiece>(FallingPiece.TAG).count { it.key.startsWith(SpikeTooth.TAG) } shouldBe 12
        }
    }

    describe("a single SpikeTooth") {
        fun floor() {
            rig.block(
                x = -30f,
                y = 0f,
                width = 90f,
                height = 1f
            )
            rig.placePlayer(
                x = 40f,
                y = 1f
            )
        }

        fun landedTooth(): SpikeTooth {
            val tooth = MegaEntityFactory.fetch(SpikeTooth::class)!!
            tooth.spawn(
                props(
                    ConstKeys.POSITION pairTo Vector2(0f, 3f * MET_PPM),
                    ConstKeys.CULL_OUT_OF_BOUNDS pairTo false
                )
            ) shouldBe true
            rig.engine.update(0f)
            rig.ticksUntil(2f) { tooth.body.isSensing(BodySense.FEET_ON_GROUND) } shouldBe true
            return tooth
        }

        fun fireball(owner: Any, direction: Float) {
            val shot = MegaEntityFactory.fetch(Fireball::class)!!
            shot.spawn(
                props(
                    ConstKeys.OWNER pairTo owner,
                    ConstKeys.POSITION pairTo Vector2(-3f * MET_PPM, 1.25f * MET_PPM),
                    ConstKeys.TRAJECTORY pairTo Vector2(direction * MegamanValues.BULLET_VEL * MET_PPM, 0f)
                )
            ) shouldBe true
        }

        fun shards() = rig.liveOf<FallingPiece>(FallingPiece.TAG).count { it.key.startsWith(SpikeTooth.TAG) }

        it("stays when it damages the player") {
            floor()
            val tooth = landedTooth()
            rig.placePlayer(
                x = -0.5f,
                y = 1f
            )
            rig.player.addComponent(rig.player.damageRecovery)
            rig.player.addComponent(LocksComponent(MegaLockGroup.entries.size))
            rig.player.addComponent(WeaponWindupComponent())
            rig.player.addComponent(AudioComponent())
            rig.engine.updateSystemMembershipsFor(rig.player)
            val health = rig.player.getComponent(PointsComponent::class)!!.getPoints(ConstKeys.HEALTH)
            val before = health.current
            rig.ticks(1f)
            withClue("the tooth damaged the player") { (health.current < before) shouldBe true }
            withClue("the tooth is still there") { teeth().contains(tooth) shouldBe true }
            shards() shouldBe 0
        }

        it("is shattered by a special weapon shot of the player, which is not a Bullet") {
            floor()
            landedTooth()
            fireball(
                owner = rig.player,
                direction = 1f
            )
            rig.ticksUntil(1.5f) { teeth().isEmpty() } shouldBe true
            shards() shouldBe 3
        }

        it("is not shattered by a Bullet of the player") {
            floor()
            val tooth = landedTooth()
            rig.bullet(
                x = -3f,
                y = 1.25f
            )
            rig.ticks(1.5f)
            teeth().contains(tooth) shouldBe true
            shards() shouldBe 0
        }

        it("is not shattered by a shot of an enemy") {
            floor()
            val tooth = landedTooth()
            fireball(
                owner = copter(
                    centerX = -10f * MET_PPM,
                    centerY = 8f * MET_PPM
                ),
                direction = 1f
            )
            rig.ticks(1.5f)
            teeth().contains(tooth) shouldBe true
            shards() shouldBe 0
        }

        it("lets a MagmaWave through its shield with no disintegration") {
            floor()
            val tooth = landedTooth()
            val wave = MegaEntityFactory.fetch(MagmaWave::class)!!
            wave.spawn(
                props(
                    ConstKeys.OWNER pairTo rig.player,
                    ConstKeys.POSITION pairTo Vector2(-1f * MET_PPM, 1f * MET_PPM),
                    ConstKeys.TRAJECTORY pairTo Vector2(MET_PPM, 0f),
                    ConstKeys.DIRECTION pairTo Direction.UP,
                    ConstKeys.FACING pairTo Facing.RIGHT
                )
            ) shouldBe true
            var passed = false
            rig.ticksUntil(2f) {
                passed = wave.body.getCenter().x > tooth.body.getCenter().x + 8f
                passed || wave.disintegrating
            }
            withClue("the wave went past the tooth") { passed shouldBe true }
            wave.disintegrating shouldBe false
        }

        for (type in arrayOf(EventType.LEVEL_RESET, EventType.BEGIN_ROOM_TRANS, EventType.GATE_INIT_OPENING)) {
            it("is culled on $type") {
                floor()
                val tooth = landedTooth()
                rig.ticks(0.1f)
                teeth().contains(tooth) shouldBe true
                rig.services.events.submitEvent(Event(type, props()))
                rig.services.events.run()
                rig.ticks(0.1f)
                teeth().contains(tooth) shouldBe false
            }
        }
    }
})
