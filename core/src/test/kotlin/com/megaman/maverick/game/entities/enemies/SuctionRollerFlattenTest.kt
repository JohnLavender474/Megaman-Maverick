package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.entities.body
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getCenter
import com.megaman.maverick.game.world.body.isSensing
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import kotlin.math.max
import kotlin.math.min

private const val PANCAKE_SECONDS = 1.5f
private const val PANCAKE_LIFE_SECONDS = PANCAKE_SECONDS + 0.6f
private const val DRUM_BACK_FROM_CENTER = -12f
private const val DRUM_FRONT_FROM_CENTER = 72f
private const val AXLE_FROM_CENTER = (DRUM_BACK_FROM_CENTER + DRUM_FRONT_FROM_CENTER) / 2f
private const val FULL_ROLL_SPEED = 96f
private const val MAX_LIFT = 16
private const val PANCAKE_LIFT = 10
private const val LIFT_ROUNDING_OVERLAP = 2.5f
private const val DRUM_ARM_SPRITE = "drum_arm"

private val FLATTEN_KEYS = listOf("flatten1", "flatten2", "flatten3", "pancake")
private val BEND_OF_LIFT_ART = mapOf(1 to 0, 2 to 2, 3 to 2, 4 to 5, 5 to 5, 6 to 5, 7 to 8, 8 to 8)

private class FlattenDeltaSequence(val name: String, val deltas: FloatArray) {
    val maxDelta = deltas.max()
}

private val FLATTEN_DELTA_SEQUENCES = arrayOf(
    FlattenDeltaSequence("30 fps", floatArrayOf(1f / 30f)),
    FlattenDeltaSequence("60 fps", floatArrayOf(1f / 60f)),
    FlattenDeltaSequence("90 fps", floatArrayOf(1f / 90f)),
    FlattenDeltaSequence("mixed", floatArrayOf(1f / 60f, 1f / 30f, 1f / 90f, 1f / 45f, 1f / 60f))
)

private fun animationKeyOrNull(entity: IGameEntity, key: String): String? {
    val animator = entity.getComponent(AnimationsComponent::class)!!.getAnimator(key) as Animator
    return animator.keySupplier(animator.currentKey)
}

private fun animationKey(entity: IGameEntity, key: String) = animationKeyOrNull(entity, key)!!

private fun SteamRollerMan.key() = animationKey(this, SteamRollerMan.TAG)

private fun SteamRollerMan.drumArmKey() = animationKeyOrNull(this, DRUM_ARM_SPRITE)

private class DrawnDrum(val lift: Int, val hidden: Boolean, val sameX: Boolean, val sameFlip: Boolean)

private fun SteamRollerMan.drawnDrum(): DrawnDrum {
    getComponent(SpritesComponent::class)!!.preProcess(0f)
    val bodySprite = sprites[SteamRollerMan.TAG]!!
    val drumSprite = sprites[DRUM_ARM_SPRITE]!!
    val lift = if (drumSprite.hidden) 0 else Math.round(drumSprite.y - bodySprite.y)
    return DrawnDrum(
        lift,
        drumSprite.hidden,
        drumSprite.x == bodySprite.x,
        drumSprite.isFlipX == bodySprite.isFlipX
    )
}

private fun runsOf(keys: Array<String>): List<String> {
    val runs = ArrayList<String>()
    for (index in 0 until keys.size) if (runs.isEmpty() || runs.last() != keys[index]) runs.add(keys[index])
    return runs
}

private class FlattenRecord {
    val victimKeys = Array<String>()
    val rollerKeys = Array<String>()
    val drumArmKeys = Array<String?>()
    val drawnDrums = Array<DrawnDrum>()
    val overlaps = Array<Float>()
    val axleGaps = Array<Float>()
    val axleToCenters = Array<Float>()
    val times = Array<Float>()
    var goneTime = -1f

    fun firstIndex(predicate: (Int) -> Boolean): Int {
        for (index in 0 until times.size) if (predicate(index)) return index
        return -1
    }

    fun lastIndex(predicate: (Int) -> Boolean): Int {
        for (index in times.size - 1 downTo 0) if (predicate(index)) return index
        return -1
    }
}

class SuctionRollerFlattenTest : DescribeSpec({

    lateinit var rig: MetRig
    var time = 0f
    var frame = 0

    beforeEach {
        rig = MetRig(cameraTiles = 400f)
        time = 0f
        frame = 0
    }

    afterEach { rig.dispose() }

    fun freshRig() {
        rig.dispose()
        rig = MetRig(cameraTiles = 400f)
        time = 0f
        frame = 0
    }

    fun step(sequence: FlattenDeltaSequence): Float {
        val delta = sequence.deltas[frame % sequence.deltas.size]
        rig.engine.update(delta)
        time += delta
        frame++
        return delta
    }

    fun stepUntil(sequence: FlattenDeltaSequence, maxSeconds: Float, done: () -> Boolean): Boolean {
        val end = time + maxSeconds
        while (time < end) {
            if (done()) return true
            step(sequence)
        }
        return done()
    }

    fun longFloor() = rig.block(-100f, -1f, 300f, 1f)

    fun steamRollerMan(left: Float, facing: Facing, id: Int = 1): SteamRollerMan {
        val roller = MegaEntityFactory.fetch(SteamRollerMan::class)!!
        roller.spawn(
            props(
                ConstKeys.ID pairTo id,
                ConstKeys.FACING pairTo facing.name.lowercase(),
                ConstKeys.BOUNDS pairTo GameRectangle(left * MET_PPM, 0f, 4.75f * MET_PPM, 4f * MET_PPM),
                ConstKeys.CULL_EVENTS pairTo false
            )
        ) shouldBe true
        rig.engine.update(0f)
        return roller
    }

    fun suctionRoller(centerX: Float, bottomY: Float, id: Int = 2): SuctionRoller {
        val victim = MegaEntityFactory.fetch(SuctionRoller::class)!!
        victim.spawn(
            props(
                ConstKeys.ID pairTo id,
                ConstKeys.BOUNDS pairTo GameRectangle(
                    (centerX - 0.5f) * MET_PPM, bottomY * MET_PPM, MET_PPM, MET_PPM
                ),
                ConstKeys.CULL_OUT_OF_BOUNDS pairTo false,
                ConstKeys.CULL_EVENTS pairTo false
            )
        ) shouldBe true
        rig.engine.update(0f)
        return victim
    }

    fun drumOver(victim: SuctionRoller) = GameRectangle(
        x = victim.body.getX() - MET_PPM,
        y = victim.body.getY(),
        width = 2f * MET_PPM,
        height = MET_PPM
    )

    fun shouldNotFlatten(victim: SuctionRoller, key: String) {
        victim.flattenUnder(drumOver(victim)) shouldBe 0f
        victim.key() shouldBe key
    }

    fun walkingRoller(): SuctionRoller {
        longFloor()
        rig.placePlayer(-20f, 0f)
        val victim = suctionRoller(12f, 0f)
        repeat(10) { step(FLATTEN_DELTA_SEQUENCES[1]) }
        victim.key() shouldBe "walk"
        return victim
    }

    fun climbingRoller(wallHeight: Float): SuctionRoller {
        longFloor()
        rig.block(14f, 0f, 1f, wallHeight)
        rig.placePlayer(60f, 0f)
        val victim = suctionRoller(12f, 0f)
        stepUntil(FLATTEN_DELTA_SEQUENCES[1], 3f) { victim.inWallPose() } shouldBe true
        return victim
    }

    fun drumOverlap(roller: SteamRollerMan, victim: SuctionRoller): Float {
        val center = roller.body.getCenter().x
        val sign = roller.facing.value.toFloat()
        val a = center + DRUM_BACK_FROM_CENTER * sign
        val b = center + DRUM_FRONT_FROM_CENTER * sign
        return min(max(a, b), victim.body.getMaxX()) - max(min(a, b), victim.body.getX())
    }

    fun victimHidden(victim: SuctionRoller, delta: Float): Boolean {
        victim.getComponent(SpritesComponent::class)!!.preProcess(delta)
        return victim.sprites[SuctionRoller.TAG]!!.hidden
    }

    fun rollOverScene(facing: Facing): Pair<SteamRollerMan, SuctionRoller> {
        longFloor()
        return if (facing == Facing.RIGHT) {
            rig.placePlayer(-20f, 0f)
            steamRollerMan(0f, Facing.RIGHT) to suctionRoller(12f, 0f)
        } else {
            rig.placePlayer(60f, 0f)
            steamRollerMan(20f, Facing.LEFT) to suctionRoller(8f, 0f)
        }
    }

    fun record(
        sequence: FlattenDeltaSequence,
        roller: SteamRollerMan?,
        victim: SuctionRoller,
        maxSeconds: Float,
        out: FlattenRecord = FlattenRecord(),
        onFrame: (Float) -> Unit = {}
    ): FlattenRecord {
        val end = time + maxSeconds
        while (time < end) {
            val delta = step(sequence)
            if (!victim.existenceState.liveNow) {
                out.goneTime = time
                return out
            }
            out.victimKeys.add(victim.key())
            if (roller != null && roller.existenceState.liveNow) {
                out.rollerKeys.add(roller.key())
                out.drumArmKeys.add(roller.drumArmKey())
                out.drawnDrums.add(roller.drawnDrum())
                out.overlaps.add(drumOverlap(roller, victim))
                val axleX = roller.body.getCenter().x + AXLE_FROM_CENTER * roller.facing.value
                out.axleGaps.add(max(0f, max(victim.body.getX() - axleX, axleX - victim.body.getMaxX())))
                out.axleToCenters.add((victim.body.getCenter().x - axleX) * roller.facing.value)
            }
            out.times.add(time)
            onFrame(delta)
        }
        return out
    }

    describe("SuctionRoller under a SteamRollerMan drum") {
        for (sequence in FLATTEN_DELTA_SEQUENCES) {
            for (facing in arrayOf(Facing.RIGHT, Facing.LEFT)) {
                it("flattens through the 4 stages in order, facing $facing: ${sequence.name}") {
                    val (roller, victim) = rollOverScene(facing)
                    val record = record(sequence, roller, victim, 8f)
                    runsOf(record.victimKeys) shouldBe listOf("walk") + FLATTEN_KEYS
                    withClue("destroyed after the pancake") { (record.goneTime > 0f) shouldBe true }
                }
            }

            for (facing in arrayOf(Facing.RIGHT, Facing.LEFT)) {
                it("lifts the drum like a round drum riding over the victim, facing $facing: ${sequence.name}") {
                    val (roller, victim) = rollOverScene(facing)
                    val record = record(sequence, roller, victim, 4f)
                    val lifts = (0 until record.drawnDrums.size).map { record.drawnDrums[it].lift }
                    val oneFrameOfMotion = FULL_ROLL_SPEED * sequence.maxDelta + 0.5f
                    val first = record.firstIndex { lifts[it] > 0 }
                    val last = record.lastIndex { lifts[it] > 0 }
                    val peak = lifts.indexOf(lifts.max())
                    val pancake = record.firstIndex { record.victimKeys[it] == "pancake" }
                    withClue("lifts: $lifts") {
                        (first > 0) shouldBe true
                        (pancake > 0) shouldBe true
                        withClue("highest lift") { lifts[peak] shouldBe MAX_LIFT }
                        withClue("the peak comes before the pancake") { (peak < pancake) shouldBe true }
                        for (index in first + 1..peak) withClue("rises at frame $index") {
                            (lifts[index] >= lifts[index - 1]) shouldBe true
                        }
                        for (index in peak + 1 until lifts.size) withClue("sinks at frame $index") {
                            (lifts[index] <= lifts[index - 1]) shouldBe true
                        }
                    }
                    var plateauFrames = 0
                    for (index in 0 until lifts.size) withClue("frame $index at ${record.times[index]} s") {
                        val overlap = record.overlaps[index]
                        val drawn = record.drawnDrums[index]
                        if (overlap <= 0f) lifts[index] shouldBe 0
                        if (overlap > oneFrameOfMotion + LIFT_ROUNDING_OVERLAP) (lifts[index] > 0) shouldBe true
                        if (record.victimKeys[index] == "pancake" && record.axleGaps[index] == 0f) {
                            plateauFrames++
                            lifts[index] shouldBe PANCAKE_LIFT
                        }
                        withClue("no x offset and the same flip") {
                            drawn.sameX shouldBe true
                            drawn.sameFlip shouldBe true
                        }
                        if (lifts[index] == 0) {
                            drawn.hidden shouldBe true
                            record.drumArmKeys[index] shouldBe null
                            (record.rollerKeys[index] == "roll_body") shouldBe false
                        } else {
                            (lifts[index] % 2) shouldBe 0
                            record.rollerKeys[index] shouldBe "roll_body"
                            record.drumArmKeys[index] shouldBe "drum_arm_${BEND_OF_LIFT_ART[lifts[index] / 2]}"
                        }
                    }
                    withClue("the drum stays at the pancake height while its axle is over the pancake") {
                        plateauFrames shouldBeGreaterThan 0
                    }
                    withClue("the lift ends when the drum back edge leaves the victim") {
                        (last + 1 < lifts.size) shouldBe true
                        (record.overlaps[last + 1] <= oneFrameOfMotion + LIFT_ROUNDING_OVERLAP) shouldBe true
                    }
                    val liftSeconds = record.times[last] - record.times[first]
                    println("SuctionRollerFlattenTest lift ${sequence.name} $facing: $liftSeconds s")
                    withClue("lift time $liftSeconds s") {
                        liftSeconds shouldBeGreaterThan 1.05f
                        liftSeconds shouldBeLessThan 1.3f + sequence.maxDelta
                    }
                }

                it("is a pancake when the drum axle reaches its center, facing $facing: ${sequence.name}") {
                    val (roller, victim) = rollOverScene(facing)
                    val record = record(sequence, roller, victim, 4f)
                    val start = record.firstIndex { record.victimKeys[it] != "walk" }
                    val pancake = record.firstIndex { record.victimKeys[it] == "pancake" }
                    (start > 0) shouldBe true
                    (pancake > start) shouldBe true
                    val oneFrameOfMotion = FULL_ROLL_SPEED * sequence.maxDelta + 0.5f
                    withClue("the axle is at the center at the pancake") {
                        record.axleToCenters[pancake] shouldBeLessThan 0.01f
                        record.axleToCenters[pancake] shouldBeGreaterThan -oneFrameOfMotion
                        record.axleToCenters[pancake - 1] shouldBeGreaterThan 0f
                    }
                    val flattenSeconds = record.times[pancake] - record.times[start]
                    println("SuctionRollerFlattenTest flatten ${sequence.name} $facing: $flattenSeconds s")
                    withClue("flatten time $flattenSeconds s") {
                        flattenSeconds shouldBeGreaterThan 0.55f
                        flattenSeconds shouldBeLessThan 0.66f + sequence.maxDelta
                    }
                }
            }

            it("keeps the roller path equal with and without a victim: ${sequence.name}") {
                val (roller, victim) = rollOverScene(Facing.RIGHT)
                val withVictim = ArrayList<Float>()
                record(sequence, roller, victim, 2.5f) { withVictim.add(roller.body.getX()) }
                withClue("the victim was flattened") { victim.key() shouldBe "pancake" }
                freshRig()
                longFloor()
                rig.placePlayer(-20f, 0f)
                val alone = steamRollerMan(0f, Facing.RIGHT)
                val withoutVictim = ArrayList<Float>()
                while (withoutVictim.size < withVictim.size) {
                    step(sequence)
                    withoutVictim.add(alone.body.getX())
                    withClue("no lift with no victim") {
                        (alone.key() == "roll_body") shouldBe false
                        alone.drawnDrum().hidden shouldBe true
                    }
                }
                withoutVictim shouldBe withVictim
            }

            it("keeps the stage when the drum backs off in REVERSE, then finishes alone: ${sequence.name}") {
                longFloor()
                rig.block(4.75f, 1.5f, 3f, 2f)
                rig.placePlayer(-20f, 0f)
                val roller = steamRollerMan(0f, Facing.RIGHT)
                val drumFront = roller.body.getCenter().x / MET_PPM + DRUM_FRONT_FROM_CENTER / MET_PPM
                val victim = suctionRoller(drumFront - 0.4f, 0f)
                val startX = roller.body.getX()
                var highestStage = -1
                var stageBeforeReverse = -1
                val record = record(sequence, roller, victim, 4f) {
                    val stage = FLATTEN_KEYS.indexOf(victim.key())
                    withClue("stage never goes back at $time s") { (stage >= highestStage) shouldBe true }
                    highestStage = stage
                    if (roller.body.getX() >= startX) stageBeforeReverse = stage
                }
                withClue("pressed to flatten2 before the reverse") { stageBeforeReverse shouldBe 1 }
                withClue("the roller reversed") {
                    (startX - roller.body.getX()) shouldBeGreaterThan 0f
                    roller.key() shouldBe "reverse"
                }
                runsOf(record.victimKeys) shouldBe listOf("flatten2", "flatten3", "pancake")
                (record.goneTime > 0f) shouldBe true
            }

            it("finishes alone when the roller is destroyed mid-flatten: ${sequence.name}") {
                val (roller, victim) = rollOverScene(Facing.RIGHT)
                stepUntil(sequence, 4f) { victim.key() == "flatten2" } shouldBe true
                roller.destroy()
                val record = record(sequence, null, victim, 4f)
                withClue("the roller is gone") { roller.existenceState.liveNow shouldBe false }
                runsOf(record.victimKeys) shouldBe listOf("flatten2", "flatten3", "pancake")
                (record.goneTime > 0f) shouldBe true
            }

            it("stays a pancake for 1.5 s, blinks for 0.6 s, and goes with no item: ${sequence.name}") {
                val (roller, victim) = rollOverScene(Facing.RIGHT)
                var pancakeTime = -1f
                var hiddenBeforeBlink = 0
                var hiddenInBlink = 0
                val record = record(sequence, roller, victim, 8f) { delta ->
                    if (victim.key() != "pancake") return@record
                    if (pancakeTime < 0f) pancakeTime = time
                    val hidden = victimHidden(victim, delta)
                    if (time - pancakeTime < PANCAKE_SECONDS - sequence.maxDelta && hidden) hiddenBeforeBlink++
                    if (time - pancakeTime > PANCAKE_SECONDS + sequence.maxDelta && hidden) hiddenInBlink++
                }
                (pancakeTime > 0f) shouldBe true
                (record.goneTime > 0f) shouldBe true
                withClue("pancake life") {
                    (record.goneTime - pancakeTime) shouldBeGreaterThan PANCAKE_LIFE_SECONDS - 0.01f
                    (record.goneTime - pancakeTime) shouldBeLessThan
                        PANCAKE_LIFE_SECONDS + 2f * sequence.maxDelta + 0.01f
                }
                withClue("no blink before 1.5 s") { hiddenBeforeBlink shouldBe 0 }
                withClue("blinks in the last 0.6 s") { hiddenInBlink shouldBeGreaterThan 0 }
                repeat(3) { step(sequence) }
                withClue("no item") { MegaGameEntities.getOfType(EntityType.ITEM).size shouldBe 0 }
                withClue("no explosion and no disintegration") {
                    MegaGameEntities.getOfType(EntityType.EXPLOSION).size shouldBe 0
                }
                withClue("no points") { rig.services.levelState.levelPoints shouldBe 0 }
            }
        }

        it("starts to flatten when it walks into a still drum, then the drum rolls on") {
            val sequence = FLATTEN_DELTA_SEQUENCES[1]
            longFloor()
            rig.placePlayer(-20f, 0f)
            val roller = steamRollerMan(0f, Facing.RIGHT)
            val drumFront = roller.body.getCenter().x / MET_PPM + DRUM_FRONT_FROM_CENTER / MET_PPM
            val victim = suctionRoller(drumFront + 1f, 0f)
            stepUntil(sequence, 0.5f) { victim.key() == "flatten1" } shouldBe true
            withClue("the drum is still") { roller.body.physics.velocity.x shouldBe 0f }
            withClue("idle draws its normal frames") {
                roller.key() shouldBe "idle"
                roller.drawnDrum().hidden shouldBe true
            }
            val record = record(sequence, roller, victim, 6f)
            runsOf(record.victimKeys) shouldBe FLATTEN_KEYS
            (record.goneTime > 0f) shouldBe true
        }

        it("deals no damage and takes none from the start of the flatten") {
            val sequence = FLATTEN_DELTA_SEQUENCES[1]
            val (_, victim) = rollOverScene(Facing.RIGHT)
            val farShot = rig.bullet(-80f, 50f)
            withClue("walking: it can deal and take damage") {
                victim.canDamage(rig.player) shouldBe true
                victim.canBeDamagedBy(farShot) shouldBe true
            }
            stepUntil(sequence, 4f) { victim.key() == "flatten1" } shouldBe true
            victim.canDamage(rig.player) shouldBe false
            victim.canBeDamagedBy(farShot) shouldBe false
            stepUntil(sequence, 4f) { victim.key() == "pancake" } shouldBe true
            record(sequence, null, victim, 1.1f) { victim.canDamage(rig.player) shouldBe false }
            val health = victim.getCurrentHealth()
            val shot = rig.bullet(victim.body.getX() / MET_PPM - 2f, 0.5f, direction = 1f)
            var shotOverlapped = false
            record(sequence, null, victim, 0.3f) {
                if (shot.body.getBounds().overlaps(victim.body.getBounds()))
                    shotOverlapped = true
                victim.canDamage(rig.player) shouldBe false
            }
            withClue("the shot reached the pancake") { shotOverlapped shouldBe true }
            victim.getCurrentHealth() shouldBe health
            victim.existenceState.liveNow shouldBe true
        }

        it("is not flattened while frozen") {
            val sequence = FLATTEN_DELTA_SEQUENCES[1]
            longFloor()
            rig.placePlayer(-20f, 0f)
            val roller = steamRollerMan(0f, Facing.RIGHT)
            val victim = suctionRoller(5.4f, 0f)
            victim.frozen = true
            var overlapFrames = 0
            record(sequence, roller, victim, 1.9f) {
                if (drumOverlap(roller, victim) > 0f) overlapFrames++
                withClue("frozen at $time s") {
                    victim.frozen shouldBe true
                    victim.key() shouldBe "frozen"
                    (roller.key() == "roll_body") shouldBe false
                    roller.drawnDrum().hidden shouldBe true
                }
            }
            withClue("the drum was over the victim") { overlapFrames shouldBeGreaterThan 0 }
        }

        it("is not flattened on a wall") {
            val sequence = FLATTEN_DELTA_SEQUENCES[1]
            longFloor()
            rig.block(14f, 0f, 1f, 10f)
            rig.placePlayer(60f, 0f)
            val victim = suctionRoller(12f, 0f)
            stepUntil(sequence, 3f) {
                victim.getComponent(SpritesComponent::class)!!.preProcess(0f)
                victim.sprites[SuctionRoller.TAG]!!.rotation != 0f
            } shouldBe true
            val flattener = GameRectangle(victim.body.getX() - MET_PPM, victim.body.getY(), 2f * MET_PPM, MET_PPM)
            victim.flattenUnder(flattener) shouldBe 0f
            victim.key() shouldBe "walk"
        }

        it("is flattened while it stares at a player it cannot reach") {
            val sequence = FLATTEN_DELTA_SEQUENCES[1]
            longFloor()
            rig.block(10f, 6f, 6f, 1f)
            rig.camera.viewportWidth = 16f * MET_PPM
            rig.camera.viewportHeight = 14f * MET_PPM
            rig.lookAt(12f, 6f)
            rig.standPlayer(
                x = 13f,
                y = 7f
            )
            val roller = steamRollerMan(0f, Facing.RIGHT)
            val victim = suctionRoller(12f, 0f)
            stepUntil(sequence, 3f) {
                victim.animate()
                victim.settledInStare()
            } shouldBe true
            withClue("the drum has not reached it") { (drumOverlap(roller, victim) < 0f) shouldBe true }
            val record = record(sequence, roller, victim, 8f)
            runsOf(record.victimKeys).filter { !STILL_KEYS.contains(it) } shouldBe FLATTEN_KEYS
            (record.goneTime > 0f) shouldBe true
        }

        it("is not flattened on the first climbing step, with its feet still on the floor") {
            val victim = climbingRoller(wallHeight = 10f)
            victim.body.isSensing(BodySense.FEET_ON_GROUND) shouldBe true
            shouldNotFlatten(
                victim = victim,
                key = "walk"
            )
        }

        it("is not flattened in the hop at a wall top") {
            val victim = climbingRoller(wallHeight = 3f)
            stepUntil(FLATTEN_DELTA_SEQUENCES[1], 3f) { !victim.inWallPose() } shouldBe true
            victim.body.isSensing(BodySense.FEET_ON_GROUND) shouldBe false
            shouldNotFlatten(
                victim = victim,
                key = "walk"
            )
        }

        it("is not flattened from the gravity change on: not before the latch, in it, or walking on after it") {
            val sequence = FLATTEN_DELTA_SEQUENCES[1]
            val victim = walkingRoller()
            rig.gravity.set(Direction.DOWN)
            victim.body.isSensing(BodySense.FEET_ON_GROUND) shouldBe true
            shouldNotFlatten(
                victim = victim,
                key = "latch"
            )
            repeat(5) { step(sequence) }
            victim.body.isSensing(BodySense.FEET_ON_GROUND) shouldBe true
            shouldNotFlatten(
                victim = victim,
                key = "latch"
            )
            stepUntil(sequence, 3f) { victim.key() == "walk" } shouldBe true
            repeat(3) { step(sequence) }
            victim.direction shouldBe Direction.UP
            victim.body.isSensing(BodySense.FEET_ON_GROUND) shouldBe true
            shouldNotFlatten(
                victim = victim,
                key = "walk"
            )
        }

        for (turn in arrayOf(Direction.DOWN, Direction.LEFT, Direction.RIGHT)) {
            for (turnKey in arrayOf("flatten2", "pancake")) {
                for (byZone in booleanArrayOf(false, true)) {
                    val source = if (byZone) "zone" else "world"
                    it("stays in place until it goes when the $source gravity turns $turn at $turnKey") {
                        val sequence = FLATTEN_DELTA_SEQUENCES[1]
                        val (roller, victim) = rollOverScene(Facing.RIGHT)
                        stepUntil(sequence, 4f) { victim.key() == turnKey } shouldBe true
                        val center = victim.tiles()
                        if (byZone) victim.direction = turn else rig.gravity.set(turn)
                        val record = record(sequence, roller, victim, 6f) {
                            withClue("at $time s") {
                                victim.tiles().dst(center) shouldBeLessThan 0.001f
                                victim.direction shouldBe Direction.UP
                                victim.sprite().rotation shouldBe 0f
                            }
                        }
                        runsOf(record.victimKeys) shouldBe FLATTEN_KEYS.dropWhile { it != turnKey }
                        (record.goneTime > 0f) shouldBe true
                    }
                }
            }
        }

        it("is not flattened in the air") {
            longFloor()
            rig.placePlayer(-20f, 0f)
            val victim = suctionRoller(12f, 6f)
            step(FLATTEN_DELTA_SEQUENCES[1])
            victim.body.isSensing(BodySense.FEET_ON_GROUND) shouldBe false
            val flattener = GameRectangle(victim.body.getX() - MET_PPM, victim.body.getY(), 2f * MET_PPM, MET_PPM)
            victim.flattenUnder(flattener) shouldBe 0f
            victim.key() shouldBe "walk"
        }

        it("is not flattened on a step 1 tile above the drum floor, and is on its own floor") {
            val sequence = FLATTEN_DELTA_SEQUENCES[1]
            longFloor()
            rig.block(8f, 0f, 8f, 1f)
            rig.placePlayer(12f, 4f)
            val victim = suctionRoller(12f, 1f)
            repeat(10) { step(sequence) }
            victim.body.isSensing(BodySense.FEET_ON_GROUND) shouldBe true
            val drumFloor = GameRectangle(victim.body.getX() - MET_PPM, 0f, 2f * MET_PPM, 1.3125f * MET_PPM)
            victim.flattenUnder(drumFloor) shouldBe 0f
            victim.key() shouldBe "walk"
            val ownFloor = GameRectangle(victim.body.getCenter().x - MET_PPM, victim.body.getY(), 2f * MET_PPM, MET_PPM)
            victim.flattenUnder(ownFloor) shouldBe PANCAKE_LIFT.toFloat()
            victim.key() shouldBe "pancake"
        }
    }
})
