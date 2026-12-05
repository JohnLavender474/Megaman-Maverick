package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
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

private val FLATTEN_KEYS = listOf("flatten1", "flatten2", "flatten3", "pancake")
private val LIFT_KEY_OF = mapOf("flatten1" to "roll_lift3", "flatten2" to "roll_lift2", "flatten3" to "roll_lift1")

private class FlattenDeltaSequence(val name: String, val deltas: FloatArray) {
    val maxDelta = deltas.max()
}

private val FLATTEN_DELTA_SEQUENCES = arrayOf(
    FlattenDeltaSequence("30 fps", floatArrayOf(1f / 30f)),
    FlattenDeltaSequence("60 fps", floatArrayOf(1f / 60f)),
    FlattenDeltaSequence("90 fps", floatArrayOf(1f / 90f)),
    FlattenDeltaSequence("mixed", floatArrayOf(1f / 60f, 1f / 30f, 1f / 90f, 1f / 45f, 1f / 60f))
)

private fun animationKey(entity: IGameEntity, key: String): String {
    val animator = entity.getComponent(AnimationsComponent::class)!!.getAnimator(key) as Animator
    return animator.keySupplier(animator.currentKey)!!
}

private fun SuctionRoller.key() = animationKey(this, SuctionRoller.TAG)

private fun SteamRollerMan.key() = animationKey(this, SteamRollerMan.TAG)

private fun runsOf(keys: Array<String>): List<String> {
    val runs = ArrayList<String>()
    for (index in 0 until keys.size) if (runs.isEmpty() || runs.last() != keys[index]) runs.add(keys[index])
    return runs
}

private class FlattenRecord {
    val victimKeys = Array<String>()
    val rollerKeys = Array<String>()
    val times = Array<Float>()
    var goneTime = -1f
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
            if (roller != null && roller.existenceState.liveNow) out.rollerKeys.add(roller.key())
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

            it("lifts the drum with the stage of the victim, frame by frame: ${sequence.name}") {
                val (roller, victim) = rollOverScene(Facing.RIGHT)
                val record = record(sequence, roller, victim, 4f)
                var liftFrames = 0
                for (index in 0 until record.victimKeys.size) {
                    val victimKey = record.victimKeys[index]
                    val rollerKey = record.rollerKeys[index]
                    withClue("frame $index at ${record.times[index]} s, victim $victimKey") {
                        val liftKey = LIFT_KEY_OF[victimKey]
                        if (liftKey != null) {
                            liftFrames++
                            rollerKey shouldBe liftKey
                        } else rollerKey.startsWith("roll_lift") shouldBe false
                    }
                }
                liftFrames shouldBeGreaterThan 0
                runsOf(record.rollerKeys).filter { it.startsWith("roll_lift") } shouldBe
                    listOf("roll_lift3", "roll_lift2", "roll_lift1")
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
                    withClue("no lift key with no victim") { alone.key().startsWith("roll_lift") shouldBe false }
                }
                withoutVictim shouldBe withVictim
            }

            it("keeps the stage when the drum backs off in REVERSE, then finishes alone: ${sequence.name}") {
                longFloor()
                rig.block(4.75f, 1.5f, 3f, 2f)
                rig.placePlayer(-20f, 0f)
                val roller = steamRollerMan(0f, Facing.RIGHT)
                val drumFront = roller.body.getCenter().x / MET_PPM + DRUM_FRONT_FROM_CENTER / MET_PPM
                val victim = suctionRoller(drumFront - 0.45f + 0.5f, 0f)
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
            roller.key() shouldBe "roll_lift3"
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
                    roller.key().startsWith("roll_lift") shouldBe false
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
            val ownFloor = GameRectangle(victim.body.getX() - MET_PPM, victim.body.getY(), 2f * MET_PPM, MET_PPM)
            victim.flattenUnder(ownFloor) shouldBe 0f
            victim.key() shouldBe "pancake"
        }
    }
})
