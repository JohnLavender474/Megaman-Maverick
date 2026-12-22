package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.maps.MapObject
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.screens.levels.tiledmap.TiledMapLoadResult
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.projectiles.Bullet
import com.megaman.maverick.game.entities.special.SandstormZone
import com.megaman.maverick.game.entities.special.asStormZone
import com.megaman.maverick.game.entities.special.wakeStormZones
import com.megaman.maverick.game.weather.StormPhase
import com.megaman.maverick.game.weather.mapLayer
import com.megaman.maverick.game.weather.tileRect
import com.megaman.maverick.game.weather.tiledMap
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.shouldBe

class MetShelterTest : DescribeSpec({

    lateinit var rig: MetRig
    lateinit var zone: SandstormZone

    beforeEach {
        rig = MetRig(cameraTiles = 400f)
        val blocks = mutableListOf<MapObject>()
        fun solid(x: Float, y: Float, width: Float, height: Float) {
            rig.block(x, y, width, height)
            blocks.add(tileRect(x, y, width, height))
        }
        solid(-30f, 0f, 60f, 1f)
        solid(6f, 1f, 2f, 3f)
        rig.services.levelState.tiledMapLoadResult =
            TiledMapLoadResult(tiledMap(mapLayer(ConstKeys.BLOCKS, *blocks.toTypedArray())), ObjectMap(), 60, 14, 32, 32)
        zone = SandstormZone(rig.services)
        zone.spawn(
            props(
                ConstKeys.BOUNDS pairTo GameRectangle(-25f * MET_PPM, 0f, 50f * MET_PPM, 14f * MET_PPM),
                ConstKeys.PHASE pairTo 2.5f
            ).asStormZone()
        ) shouldBe true
        rig.engine.update(0f)
        wakeStormZones(rig.services)
    }

    afterEach { rig.dispose() }

    fun frame() {
        rig.tick()
        rig.services.events.run()
    }

    fun framesUntil(maxSeconds: Float, done: () -> Boolean) {
        val end = rig.time + maxSeconds
        while (rig.time < end && !done()) frame()
        done() shouldBe true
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

    fun Met.x() = body.getX() / MET_PPM

    fun Met.sheltered() = zone.shelterField.isSheltered(body.getBounds(GameRectangle()))

    fun shelteringMet(x: Float) = rig.met(x, 1f, Met.RUNNING_ALLOWED to false, ConstKeys.SHELTER to true)

    describe("a Met with shelter=true") {

        it("runs to the nearest lee in the telegraph, shields there and is not carried by the gust") {
            val met = shelteringMet(0f)
            framesUntil(1f) { zone.phase == StormPhase.TELEGRAPH }

            val telegraphKeys = keysFor(met, 1.4f)
            telegraphKeys shouldContain "Run"
            met.key() shouldBe "LayDown"
            met.sheltered() shouldBe true
            met.x() shouldBe (3f plusOrMinus 0.25f)

            framesUntil(0.2f) { zone.phase == StormPhase.GUST }
            val gustStartX = met.x()
            val gustKeys = keysFor(met, 2.4f)
            gustKeys shouldNotContain "Run"
            gustKeys shouldNotContain "PopUp"
            met.x() shouldBe (gustStartX plusOrMinus 0.01f)
        }

        it("holds the shield until 1 s after the gust and does not shoot, then pops up") {
            val met = shelteringMet(0f)
            framesUntil(5f) { zone.phase == StormPhase.TELEGRAPH }
            val bulletsBefore = rig.liveOf<Bullet>(Bullet.TAG).count { it.owner === met }

            framesUntil(4.1f) { zone.phase == StormPhase.CALM }
            val heldKeys = keysFor(met, 0.9f)
            withClue("until 0.9 s after the gust") { heldKeys shouldNotContain "PopUp" }
            met.key() shouldBe "LayDown"
            rig.liveOf<Bullet>(Bullet.TAG).count { it.owner === met } shouldBe bulletsBefore

            keysFor(met, 0.2f) shouldContain "PopUp"
        }

        it("deflects the shot of a player who stands on its floor when it shields again after the gust") {
            val met = shelteringMet(0f)
            framesUntil(5f) { zone.phase == StormPhase.TELEGRAPH }
            framesUntil(4.1f) { zone.phase == StormPhase.CALM }
            framesUntil(1.5f) { met.key() == "PopUp" }
            framesUntil(3f) { met.key() == "LayDown" }
            rig.standingShotIsDeflected(met) shouldBe true
            met.getCurrentHealth() shouldBe 30
        }

        it("shields in place with no lee in reach, is carried by the telegraph and is blown away in the gust") {
            val met = shelteringMet(-5f)
            framesUntil(1f) { zone.phase == StormPhase.TELEGRAPH }
            val startX = met.x()

            val telegraphKeys = keysFor(met, 1.4f)
            telegraphKeys shouldNotContain "Run"
            met.key() shouldBe "LayDown"
            withClue("the half push of the telegraph, 2.5 tiles/s") {
                (startX - met.x()) shouldBe (3.5f plusOrMinus 0.1f)
            }

            framesUntil(0.2f) { zone.phase == StormPhase.GUST }
            val gustStartX = met.x()
            val gustKeys = keysFor(met, 1f)
            gustKeys shouldNotContain "PopUp"
            gustKeys shouldContain "BlownCry"
            gustKeys shouldContain "Blown"
            withClue("carried in the ramp, held in the cry, then blown with the wind") {
                (gustStartX - met.x()) shouldBeGreaterThan 1.5f
            }
        }
    }

    describe("a Met with no shelter property") {

        it("does not seek a lee, is carried by the telegraph and is blown away in the gust") {
            val met = rig.met(0f, 1f, Met.RUNNING_ALLOWED to false)
            framesUntil(1f) { zone.phase == StormPhase.TELEGRAPH }
            val startX = met.x()

            keysFor(met, 1.4f) shouldNotContain "Run"
            withClue("the half push of the telegraph, 2.5 tiles/s") {
                (startX - met.x()) shouldBe (3.5f plusOrMinus 0.1f)
            }

            framesUntil(0.2f) { zone.phase == StormPhase.GUST }
            val gustStartX = met.x()
            keysFor(met, 1f) shouldContain "Blown"
            (gustStartX - met.x()) shouldBeGreaterThan 1.5f
        }
    }
})
