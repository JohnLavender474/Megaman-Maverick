package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.EntityExistenceState
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.IFixture
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss
import com.megaman.maverick.game.entities.decorations.WilyShipDebris
import com.megaman.maverick.game.entities.hazards.WilyPlaneBody
import com.megaman.maverick.game.world.body.FixtureType
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe

private const val PX = ConstVals.GAME_PX_PER_NES_PX

/** The seconds from the start of the break-up to stages 1 to 4. */
private val STAGE_TIMES = floatArrayOf(0.4f, 0.9f, 1.55f, 2.25f)

/** A rectangle as whole game px, so that boxes compare exactly. */
private data class PixelBox(val x: Int, val y: Int, val width: Int, val height: Int)

private fun GameRectangle.toBox() = PixelBox(
    x = Math.round(getX()),
    y = Math.round(getY()),
    width = Math.round(getWidth()),
    height = Math.round(getHeight())
)

private fun WilyShipBreakupBox.toBox(centerX: Float, centerY: Float) = PixelBox(
    x = Math.round(centerX + minX * PX),
    y = Math.round(centerY + minY * PX),
    width = Math.round((maxX - minX) * PX),
    height = Math.round((maxY - minY) * PX)
)

/** One tick of a recorded break-up: the hull key, the live debris parts and whether the wreck is live. */
private data class BreakupFrame(val animKey: String?, val debrisParts: Int, val wreckLive: Boolean)

class WilyFinalBossBreakupTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    beforeEach { rig = WilyFinalBossRig() }

    afterEach { rig.dispose() }

    fun liveDebris() = rig.spawned.filter { it is WilyShipDebris && it.existenceState.liveNow }
        .map { it as WilyShipDebris }

    fun liveWreck() = rig.spawned.filter { it is WilyPlaneBody && it.existenceState.liveNow }
        .map { it as WilyPlaneBody }

    fun activeBoxes(body: Body, type: FixtureType): List<PixelBox> {
        val out = Array<IFixture>()
        body.getFixtures(out, type)
        return out.filter { it.isActive() }.map { it.getShape() }.filterIsInstance<GameRectangle>().map { it.toBox() }
    }

    fun stageKey(stage: Int) = if (stage == 0) "phase_1/hover" else WilyShipBreakup.STAGE_KEYS[stage]

    fun preProcessSprites() = rig.boss.getComponent(SpritesComponent::class)!!.preProcess(0f)

    fun sprite(key: String) = rig.boss.getComponent(SpritesComponent::class)!!.sprites[key]

    /** Ticks until the drawn stage is [stage], then once more so that the body pre-process places its boxes. */
    fun untilStage(stage: Int) {
        withClue("stage $stage is drawn") { rig.ticksUntil(4f) { rig.animKey == stageKey(stage) } shouldBe true }
        rig.tick()
    }

    /** Ticks past the damage blink of the last hit, which hides the flames with the ship. */
    fun untilShipShows() {
        rig.ticksUntil(1f) {
            preProcessSprites()
            !rig.shipSprite.hidden
        } shouldBe true
    }

    fun startBreakup() {
        rig.spawnBoss()
        rig.hitWithBullet() shouldBe true
        rig.killPhase()
        rig.tick()
    }

    /** The table boxes of [boxes] around the center that puts the first (hull) box on the active one. */
    fun shouldMatch(body: Body, boxes: List<WilyShipBreakupBox>, label: String) {
        val damagers = activeBoxes(
            body = body,
            type = FixtureType.DAMAGER
        )
        val shields = activeBoxes(
            body = body,
            type = FixtureType.SHIELD
        )
        val hull = boxes.first()
        val activeHull = damagers.single { it.width == Math.round((hull.maxX - hull.minX) * PX) }
        val centerX = activeHull.x - hull.minX * PX
        val centerY = activeHull.y - hull.minY * PX
        withClue("$label damagers") {
            damagers shouldContainExactlyInAnyOrder boxes.map {
                it.toBox(
                    centerX = centerX,
                    centerY = centerY
                )
            }
        }
        withClue("$label shields") {
            shields shouldContainExactlyInAnyOrder boxes.filter { it.hasShield }.map {
                it.toBox(
                    centerX = centerX,
                    centerY = centerY
                )
            }
        }
        withClue("$label hull box center x is the body center x") {
            centerX shouldBe (body.getCenter(Vector2()).x plusOrMinus PX)
        }
    }

    describe("the break-up of the phase 1 ship") {
        it("shows the 4 stages in order, by the timeline") {
            startBreakup()
            val start = rig.tickIndex
            val shown = mutableListOf<Pair<String?, Int>>()
            var lastKey = rig.animKey
            rig.ticksUntil(3.1f) {
                if (rig.animKey != lastKey) {
                    lastKey = rig.animKey
                    shown.add(lastKey to rig.tickIndex - start)
                }
                false
            }
            shown.map { it.first } shouldBe (1..WilyShipBreakup.LAST_STAGE).map { stageKey(it) }
            for ((i, time) in STAGE_TIMES.withIndex()) withClue("stage ${i + 1}") {
                shown[i].second * STEP shouldBe (time plusOrMinus 3 * STEP)
            }
        }

        it("blinks from the last hit as from any hit, and shows without a break after the blink") {
            rig.spawnBoss()
            rig.hitWithBullet() shouldBe true
            rig.killPhase()
            val hiddenInBlink = mutableListOf<Boolean>()
            repeat((3f / STEP).toInt()) {
                rig.tick()
                preProcessSprites()
                if (rig.shipSprite.hidden) hiddenInBlink.add(rig.boss.damaged)
            }
            hiddenInBlink.size shouldBeGreaterThan 0
            hiddenInBlink.all { it } shouldBe true
        }

        it("cuts the damagers and the shields to the art of each stage, in the frame after the stage shows") {
            startBreakup()
            for (stage in 0..WilyShipBreakup.LAST_STAGE) {
                untilStage(stage)
                shouldMatch(
                    body = rig.boss.body,
                    boxes = WilyShipBreakup.STAGE_BOXES[stage].toList(),
                    label = "stage $stage"
                )
            }
        }

        it("keeps the stage 4 boxes in the fly-up and has none in the pause") {
            startBreakup()
            rig.ticks(3.1f)
            shouldMatch(
                body = rig.boss.body,
                boxes = WilyShipBreakup.STAGE_BOXES[4].toList(),
                label = "fly-up"
            )
            withClue("the wreck spawns as the ship leaves the room") {
                rig.ticksUntil(3f) { liveWreck().isNotEmpty() } shouldBe true
            }
            rig.tick()
            activeBoxes(
                body = rig.boss.body,
                type = FixtureType.DAMAGER
            ).size shouldBe 0
            activeBoxes(
                body = rig.boss.body,
                type = FixtureType.SHIELD
            ).size shouldBe 0
        }

        it("hides the right pod's thruster flame from stage 3 on") {
            startBreakup()
            untilStage(2)
            untilShipShows()
            sprite(WilyFinalBoss.THRUSTER_RIGHT_POD).hidden shouldBe false
            untilStage(3)
            untilShipShows()
            sprite(WilyFinalBoss.THRUSTER_RIGHT_POD).hidden shouldBe true
            sprite(WilyFinalBoss.THRUSTER_LEFT_POD).hidden shouldBe false
        }

        it("spawns the stage's pieces into one debris entity") {
            startBreakup()
            liveDebris().size shouldBe 1
            untilStage(2)
            val debris = liveDebris().single()
            val keys = (0 until debris.field.count).map { debris.field[it].key }
            keys.contains("breakup/pieces/wing_left") shouldBe true
            keys.contains("breakup/pieces/spike_right") shouldBe true
        }
    }

    describe("the wreck") {
        it("hurts only with the wreck's boxes, then breaks; the capsule drops 0.35 s later and phase 2 starts") {
            startBreakup()
            rig.ticksUntil(6f) { liveWreck().isNotEmpty() } shouldBe true
            rig.tick()
            val wreck = liveWreck().single()
            shouldMatch(
                body = wreck.body,
                boxes = WilyShipBreakup.WRECK_BOXES.toList(),
                label = "wreck"
            )

            rig.ticksUntil(4f) { !wreck.existenceState.liveNow } shouldBe true
            val brokeAt = rig.tickIndex
            val debris = liveDebris().single()
            val chunks = (0 until debris.field.count).count { debris.field[it].key.startsWith("breakup/chunks/") }
            chunks shouldBe 17

            rig.ticksUntil(2f) { rig.animKey?.startsWith("phase_2/") == true } shouldBe true
            ((rig.tickIndex - brokeAt) * STEP) shouldBe (WilyShipBreakup.CAPSULE_DELAY plusOrMinus 2f * STEP)
            rig.untilPhaseStarts() shouldBe true
            rig.boss.getCurrentHealth() shouldBe rig.boss.getMaxHealth()

            withClue("the debris goes once its last part has left") {
                rig.ticksUntil(6f) { liveDebris().isEmpty() } shouldBe true
            }
        }
    }

    describe("cleanup") {
        fun shouldLeaveNothing() {
            liveDebris().size shouldBe 0
            liveWreck().size shouldBe 0
        }

        it("removes the debris on a level reset in the break-up") {
            startBreakup()
            rig.ticks(1f)
            liveDebris().size shouldBe 1
            rig.levelReset()
            rig.tick()
            shouldLeaveNothing()
        }

        it("removes the debris and the wreck on a level reset in the fall and in the burn") {
            startBreakup()
            rig.ticksUntil(6f) { liveWreck().isNotEmpty() } shouldBe true
            rig.levelReset()
            rig.tick()
            shouldLeaveNothing()

            rig.respawnBoss()
            rig.killPhase()
            rig.tick()
            rig.ticksUntil(6f) { liveWreck().isNotEmpty() } shouldBe true
            rig.ticks(1.5f)
            liveWreck().size shouldBe 1
            rig.levelReset()
            rig.tick()
            shouldLeaveNothing()
        }

        it("removes the debris and the wreck when the boss is destroyed") {
            startBreakup()
            rig.ticksUntil(6f) { liveWreck().isNotEmpty() } shouldBe true
            rig.boss.destroy()
            rig.tick()
            rig.boss.existenceState shouldBe EntityExistenceState.UNSPAWNED
            shouldLeaveNothing()
        }

        it("plays the same break-up in a second fight after a level reset") {
            fun record(): List<BreakupFrame> {
                val frames = mutableListOf<BreakupFrame>()
                repeat((7f / STEP).toInt()) {
                    rig.tick()
                    frames.add(
                        BreakupFrame(
                            animKey = rig.animKey,
                            debrisParts = liveDebris().sumOf { it.field.count },
                            wreckLive = liveWreck().isNotEmpty()
                        )
                    )
                }
                return frames
            }

            rig.spawnBoss()
            rig.killPhase()
            val first = record()
            first.count { it.wreckLive } shouldBeGreaterThan 0
            rig.levelReset()
            rig.tick()
            rig.respawnBoss()
            rig.killPhase()
            record() shouldBe first
        }
    }
})
