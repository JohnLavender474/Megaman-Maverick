package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.assets.SoundAsset
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeLessThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import java.io.File
import javax.imageio.ImageIO

private const val FRAMES = "../assets/sprites/frames/WilyFinalBoss"
private const val PX = ConstVals.GAME_PX_PER_NES_PX

/** The union of the opaque pixels of all [rows] frames of a strip of one column. */
private class ArtMask(path: String, rows: Int, firstRow: Int = 0, frameHeight: Int? = null) {

    val width: Int
    val height: Int
    private val opaque: Array<BooleanArray>

    init {
        val image = ImageIO.read(File(path))
        width = image.width
        height = frameHeight ?: (image.height / rows)
        opaque = Array(height) { row ->
            BooleanArray(width) { col ->
                (0 until rows).any { frame ->
                    (image.getRGB(col, firstRow + frame * height + row) ushr 24) != 0
                }
            }
        }
    }

    /** True when the art px at ([x], [y]) from the frame center (y up) is opaque. */
    fun opaqueAt(x: Int, y: Int): Boolean {
        val col = x + width / 2
        val row = height / 2 - 1 - y
        if (col !in 0 until width || row !in 0 until height) return false
        return opaque[row][col]
    }

    fun coverage(box: WilyShipBreakupBox): Float {
        var count = 0
        for (x in box.minX until box.maxX) for (y in box.minY until box.maxY) if (opaqueAt(
            x = x,
            y = y
        )) count++
        return count.toFloat() / ((box.maxX - box.minX) * (box.maxY - box.minY))
    }

    fun anyOpaque(minX: Int, maxX: Int, minY: Int, maxY: Int): Boolean {
        for (x in minX until maxX) for (y in minY until maxY) if (opaqueAt(
            x = x,
            y = y
        )) return true
        return false
    }
}

private fun stageMask(stage: Int) = if (stage == 0)
    ArtMask(
        path = "$FRAMES/phase_1/hover.png",
        rows = 1,
        firstRow = 72,
        frameHeight = 112
    )
else ArtMask(
    path = "$FRAMES/breakup/stage_$stage.png",
    rows = 2
)

class WilyShipBreakupTest : DescribeSpec({

    fun eventTimes(timeline: WilyShipBreakupTimeline, seconds: Float): List<Pair<Float, WilyShipBreakupEvent>> {
        val fired = mutableListOf<Pair<Float, WilyShipBreakupEvent>>()
        var elapsed = 0f
        while (elapsed < seconds) {
            elapsed += STEP
            timeline.update(STEP) { fired.add(timeline.time to it) }
        }
        return fired
    }

    describe("the break-up timeline") {
        it("shows the stages at 0.40, 0.90, 1.55 and 2.25 s, each in the first frame that reaches its time") {
            val fired = eventTimes(
                timeline = WilyShipBreakupTimeline(WilyShipBreakup.BREAKUP_EVENTS),
                seconds = 3f
            )
            val stages = fired.filter { it.second.type == WilyShipBreakupEventType.STAGE }
            stages.map { it.second.stage } shouldContainExactly listOf(1, 2, 3, 4)
            stages.map { it.second.time } shouldContainExactly listOf(0.40f, 0.90f, 1.55f, 2.25f)
            stages.forEach { (time, event) ->
                withClue("stage ${event.stage}") {
                    time shouldBe (event.time plusOrMinus STEP)
                    (time + 0.0001f >= event.time) shouldBe true
                }
            }
        }

        it("fires every event once, in table order, within 3 s") {
            val fired = eventTimes(
                timeline = WilyShipBreakupTimeline(WilyShipBreakup.BREAKUP_EVENTS),
                seconds = 3f
            )
            fired.map { it.second } shouldContainExactly WilyShipBreakup.BREAKUP_EVENTS.toList()
        }

        it("plays the same way after a reset") {
            val timeline = WilyShipBreakupTimeline(WilyShipBreakup.BREAKUP_EVENTS)
            val first = eventTimes(
                timeline = timeline,
                seconds = 3f
            )
            timeline.reset()
            eventTimes(
                timeline = timeline,
                seconds = 3f
            ) shouldBe first
        }

        it("breaks the wreck 1.25 s after the landing, with a final blast, 17 chunks and 25 junk") {
            val fired = eventTimes(
                timeline = WilyShipBreakupTimeline(WilyShipBreakup.LANDING_EVENTS),
                seconds = 1.3f
            ).map { it.second }
            fired.first().type shouldBe WilyShipBreakupEventType.LANDING
            fired.last().type shouldBe WilyShipBreakupEventType.FINAL_BREAK
            val atBreak = fired.filter { it.time == WilyShipBreakup.LANDING_BURN_DUR }
            atBreak.count { it.type == WilyShipBreakupEventType.FINAL_BLAST } shouldBe 1
            atBreak.count { it.type == WilyShipBreakupEventType.BLOWOUT } shouldBe 2
            atBreak.filter { it.type == WilyShipBreakupEventType.JUNK_BURST }.sumOf { it.count } shouldBe 25
            WilyShipBreakup.CHUNKS.size shouldBe 17
        }
    }

    describe("the burst sound gate") {
        it("plays at most one burst sound per 0.12 s and a blast for each stage, the landing and the final break") {
            val gate = WilyShipBurstSoundGate()
            val timeline = WilyShipBreakupTimeline(WilyShipBreakup.BREAKUP_EVENTS)
            val bursts = mutableListOf<Float>()
            var blasts = 0
            var elapsed = 0f
            while (elapsed < 3f) {
                elapsed += STEP
                gate.update(STEP)
                timeline.update(STEP) {
                    when (gate.soundFor(it)) {
                        SoundAsset.EXPLOSION_2_SOUND -> bursts.add(timeline.time)
                        SoundAsset.WILY_BOMB_BLAST_SOUND -> blasts++
                        else -> {}
                    }
                }
            }
            blasts shouldBe 4
            bursts.size shouldBeGreaterThan 10
            bursts.zipWithNext().forEach { (a, b) -> (b - a + 0.0001f >= WilyShipBurstSoundGate.MIN_GAP) shouldBe true }
        }
    }

    describe("the motion rules") {
        it("fans a junk burst from 25 to 155 degrees with the handoff's speeds") {
            WilyShipBreakup.junkAngle(
                index = 0,
                count = 6
            ) shouldBe (25f + 130f * 0.5f / 6f plusOrMinus 0.001f)
            WilyShipBreakup.junkAngle(
                index = 5,
                count = 6
            ) shouldBe (25f + 130f * 5.5f / 6f plusOrMinus 0.001f)
            (0 until 11).map { WilyShipBreakup.junkSpeed(it).toInt() } shouldContainExactly
                listOf(9, 14, 10, 15, 11, 16, 12, 17, 13, 9, 14)
        }

        it("tumbles in 8 steps of 45 degrees from upright, counting down when counterclockwise") {
            (0 until 8).map {
                WilyShipBreakup.tumbleStep(
                    time = it * 0.1f + 0.01f,
                    stepTime = 0.1f,
                    clockwise = true
                )
            } shouldContainExactly
                (0 until 8).toList()
            (0 until 3).map {
                WilyShipBreakup.tumbleStep(
                    time = it * 0.1f + 0.01f,
                    stepTime = 0.1f,
                    clockwise = false
                )
            } shouldContainExactly
                listOf(0, 7, 6)
            WilyShipBreakup.tumbleFrame(3) shouldBe 1
            WilyShipBreakup.tumbleRotation(3) shouldBe -90f
            WilyShipBreakup.tumbleRotation(7) shouldBe -270f
        }

        it("shakes the ship 0, +1, 0, -1 and the landed wreck +2, -2, +1, -1, then still, then again from 0.8 s") {
            (0 until 4).map { WilyShipBreakup.breakupShakeY(it * 0.05f + 0.01f) } shouldContainExactly listOf(0, 1, 0, -1)
            (0 until 4).map { WilyShipBreakup.landingShakeY(it * 0.05f + 0.01f) } shouldContainExactly listOf(2, -2, 1, -1)
            WilyShipBreakup.landingShakeY(0.5f) shouldBe 0
            WilyShipBreakup.landingShakeY(0.86f) shouldBe 1
        }
    }

    describe("the debris field") {
        it("spawns the stage's pieces at their offsets and lets them fall out below the room") {
            val field = WilyShipDebrisField()
            field.reset(cullY = -100f * T)
            field.spawnEvent(
                event = WilyShipBreakupEvent.stage(
                    time = 0.9f,
                    stage = 2
                ),
                originX = 0f,
                originY = 0f
            )
            field.count shouldBe 2
            val wing = (0 until field.count).map { field[it] }.single { it.key == "breakup/pieces/wing_left" }
            wing.x shouldBe -102f * PX
            wing.y shouldBe -8f * PX
            field.update(STEP)
            (wing.x < -102f * PX) shouldBe true
            repeat(600) { field.update(STEP) }
            field.isEmpty shouldBe true
        }

        it("leaves smoke behind a large piece, and ends each effect after its frames") {
            val field = WilyShipDebrisField()
            field.reset(cullY = -100f * T)
            field.spawnPart(
                def = WilyShipBreakup.PIECES[0],
                originX = 0f,
                originY = 0f
            )
            repeat(5) { field.update(STEP) }
            (0 until field.count).count { field[it].effect == WilyShipBreakupEffect.SMOKE } shouldBe 1

            val effects = WilyShipDebrisField()
            effects.reset(cullY = -100f * T)
            effects.spawnBurst(
                direction = WilyShipBurstDirection.E,
                x = 0f,
                y = 0f
            )
            effects[0].x shouldBe 26f * PX
            effects[0].drawRotation shouldBe -90f
            effects.update(0.39f)
            effects.count shouldBe 1
            effects.update(0.02f)
            effects.isEmpty shouldBe true
        }

        it("holds every part of the whole sequence: break-up, fly-up smoke, landing and final break") {
            val field = WilyShipDebrisField()
            field.reset(cullY = -7f * T)
            val breakup = WilyShipBreakupTimeline(WilyShipBreakup.BREAKUP_EVENTS)
            val landing = WilyShipBreakupTimeline(WilyShipBreakup.LANDING_EVENTS)
            var peak = 0
            var elapsed = 0f
            while (elapsed < 8f) {
                elapsed += STEP
                when {
                    elapsed < 3f -> breakup.update(STEP) {
                        field.spawnEvent(
                            event = it,
                            originX = 0f,
                            originY = 0f
                        )
                    }
                    elapsed < 4f -> if ((elapsed / WilyShipBreakup.FLY_UP_SMOKE_DELAY).toInt() !=
                        ((elapsed - STEP) / WilyShipBreakup.FLY_UP_SMOKE_DELAY).toInt()
                    ) field.spawnEffect(
                        effect = WilyShipBreakupEffect.SMOKE,
                        x = 0f,
                        y = (elapsed - 3f) * 16f * T
                    )

                    elapsed > 5f -> landing.update(STEP) {
                        field.spawnEvent(
                            event = it,
                            originX = 0f,
                            originY = -5f * T
                        )
                    }
                }
                field.update(STEP)
                peak = maxOf(peak, field.count)
            }
            peak shouldBeLessThan WilyShipDebrisField.CAPACITY
            peak shouldBeGreaterThan 42
        }
    }

    describe("the hitboxes against the art") {
        fun checkBoxes(label: String, boxes: List<WilyShipBreakupBox>, mask: ArtMask) {
            boxes.forEach { box ->
                withClue("$label box ${box.minX}..${box.maxX}, ${box.minY}..${box.maxY}") {
                    (mask.coverage(box) >= 0.75f) shouldBe true
                    mask.anyOpaque(
                        minX = box.minX,
                        maxX = box.maxX,
                        minY = box.maxY - 1,
                        maxY = box.maxY
                    ) shouldBe true
                    mask.anyOpaque(
                        minX = box.minX,
                        maxX = box.maxX,
                        minY = box.minY,
                        maxY = box.minY + 1
                    ) shouldBe true
                    mask.anyOpaque(
                        minX = box.minX,
                        maxX = box.minX + 1,
                        minY = box.minY,
                        maxY = box.maxY
                    ) shouldBe true
                    mask.anyOpaque(
                        minX = box.maxX - 1,
                        maxX = box.maxX,
                        minY = box.minY,
                        maxY = box.maxY
                    ) shouldBe true
                }
            }
        }

        it("puts each box of each stage on drawn art, edge to edge") {
            for (stage in 0..WilyShipBreakup.LAST_STAGE)
                checkBoxes(
                    label = "stage $stage",
                    boxes = WilyShipBreakup.STAGE_BOXES[stage].toList(),
                    mask = stageMask(stage)
                )
        }

        it("puts each box of the wreck on drawn art, edge to edge") {
            checkBoxes(
                label = "wreck",
                boxes = WilyShipBreakup.WRECK_BOXES.toList(),
                mask = ArtMask(
                    path = "$FRAMES/breakup/wreck.png",
                    rows = 2
                )
            )
        }

        it("has a box on the left wing until stage 2 and none after, as the art") {
            for (stage in 0..WilyShipBreakup.LAST_STAGE) withClue("stage $stage") {
                val leftWingDrawn = stageMask(stage).anyOpaque(
                    minX = -120,
                    maxX = -90,
                    minY = -20,
                    maxY = 4
                )
                val boxed = WilyShipBreakup.STAGE_BOXES[stage].any { it.minX < -90 }
                boxed shouldBe leftWingDrawn
                leftWingDrawn shouldBe (stage < 2)
            }
        }

        it("ends the right wing box at the wing's end: the tip from stage 4 on is gone") {
            for (stage in 0..WilyShipBreakup.LAST_STAGE) withClue("stage $stage") {
                val mask = stageMask(stage)
                val right = WilyShipBreakup.STAGE_BOXES[stage].maxOf { it.maxX }
                mask.anyOpaque(
                    minX = right - 1,
                    maxX = right,
                    minY = -20,
                    maxY = 4
                ) shouldBe true
                if (stage >= 4) mask.anyOpaque(
                    minX = right,
                    maxX = 128,
                    minY = -20,
                    maxY = 4
                ) shouldBe false
            }
        }

        it("cuts the right thruster box to the torn pod from stage 3 on") {
            for (stage in 0..WilyShipBreakup.LAST_STAGE) withClue("stage $stage") {
                val thruster = WilyShipBreakup.STAGE_BOXES[stage].single { it.minX == 48 }
                stageMask(stage).anyOpaque(
                    minX = 48,
                    maxX = 80,
                    minY = -40,
                    maxY = thruster.minY
                ) shouldBe false
                thruster.minY shouldBe (if (stage >= 3) -31 else -40)
            }
        }

        it("gives the wreck no left wing and no right wing tip") {
            val mask = ArtMask(
                path = "$FRAMES/breakup/wreck.png",
                rows = 2
            )
            WilyShipBreakup.WRECK_BOXES.none { it.minX < -80 } shouldBe true
            mask.anyOpaque(
                minX = -128,
                maxX = -88,
                minY = -56,
                maxY = 56
            ) shouldBe false
            WilyShipBreakup.WRECK_BOXES.maxOf { it.maxX } shouldBe 104
            WilyShipBreakup.WRECK_BOXES.size shouldNotBe 0
        }
    }
})
