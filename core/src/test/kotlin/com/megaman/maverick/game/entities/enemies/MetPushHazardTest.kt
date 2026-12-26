package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.events.Event
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.special.SandstormZone
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.world.push.PushHazard
import com.megaman.maverick.game.world.push.PushHazardPhase
import com.megaman.maverick.game.world.push.PushKind
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe

private const val COVER_OFFSET = 3f

private class StubPushHazard(override val pushKind: PushKind) : PushHazard {

    override fun covers(point: Vector2) = true

    override fun findNearestCover(bounds: GameRectangle, out: GameRectangle): Boolean {
        out.set(bounds).translate(COVER_OFFSET * MET_PPM, 0f)
        return true
    }
}

class MetPushHazardTest : DescribeSpec({

    lateinit var rig: MetRig

    beforeEach {
        rig = MetRig(cameraTiles = 400f)
        rig.block(-30f, 0f, 60f, 1f)
    }

    afterEach { rig.dispose() }

    fun frame() {
        rig.tick()
        rig.services.events.run()
    }

    fun keysFor(met: Met, seconds: Float): Array<String> {
        val keys = Array<String>()
        val end = rig.time + seconds
        while (rig.time < end) {
            frame()
            keys.add(met.key())
        }
        return keys
    }

    fun submitPhase(hazard: PushHazard, phase: PushHazardPhase) {
        rig.services.events.submitEvent(
            Event(
                EventType.PUSH_HAZARD_PHASE,
                props(
                    ConstKeys.SOURCE pairTo hazard,
                    ConstKeys.PHASE pairTo phase
                )
            )
        )
        rig.services.events.run()
    }

    fun Met.x() = body.getX() / MET_PPM

    fun shelteringMet() = rig.met(0f, 1f, Met.RUNNING_ALLOWED to false, ConstKeys.SHELTER to true)

    describe("a Met with shelter=true and a push hazard that is not a storm zone") {

        it("runs to the cover of a blow-away hazard in its warning, shields there, and pops up 1 s after it clears") {
            val met = shelteringMet()
            keysFor(met, 0.2f)
            MegaGameEntities.getOfTag(SandstormZone.TAG).size shouldBe 0
            val startX = met.x()

            val hazard = StubPushHazard(PushKind.STORM)
            submitPhase(
                hazard = hazard,
                phase = PushHazardPhase.WARNING
            )
            keysFor(met, 1.2f) shouldContain "Run"
            met.key() shouldBe "LayDown"
            met.x() shouldBe ((startX + COVER_OFFSET) plusOrMinus 0.25f)

            submitPhase(
                hazard = hazard,
                phase = PushHazardPhase.ACTIVE
            )
            keysFor(met, 0.5f) shouldNotContain "PopUp"
            submitPhase(
                hazard = hazard,
                phase = PushHazardPhase.CLEAR
            )
            withClue("held until 0.9 s after the clear") { keysFor(met, 0.9f) shouldNotContain "PopUp" }
            keysFor(met, 0.2f) shouldContain "PopUp"
        }

        it("ignores the warning of a hazard of another push kind") {
            val met = shelteringMet()
            keysFor(met, 0.2f)
            val startX = met.x()

            submitPhase(
                hazard = StubPushHazard(PushKind.FAN),
                phase = PushHazardPhase.WARNING
            )
            keysFor(met, 1.2f) shouldNotContain "Run"
            met.x() shouldBe (startX plusOrMinus 0.01f)
        }
    }
})
