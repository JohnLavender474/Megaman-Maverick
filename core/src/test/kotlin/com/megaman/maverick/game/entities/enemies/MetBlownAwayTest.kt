package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.screens.levels.tiledmap.TiledMapLoadResult
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.hazards.MetHelmet
import com.megaman.maverick.game.entities.special.SandstormZone
import com.megaman.maverick.game.entities.special.asStormZone
import com.megaman.maverick.game.entities.special.wakeStormZones
import com.megaman.maverick.game.weather.StormPhase
import com.megaman.maverick.game.weather.mapLayer
import com.megaman.maverick.game.weather.tileRect
import com.megaman.maverick.game.weather.tiledMap
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe

private const val MET_RISE = 8f
private const val MET_DOWNWIND = 6.5f
private const val HELMET_RISE = 7.746f
private const val HELMET_DOWNWIND = 7f
private const val WINDOW_FRAMES = 15
private const val WINDOW = WINDOW_FRAMES * MET_DELTA

class MetBlownAwayTest : DescribeSpec({

    lateinit var rig: MetRig
    lateinit var zone: SandstormZone

    fun stormRoom(zoneHeight: Float, vararg zoneProps: Pair<String, Any>) {
        rig = MetRig(cameraTiles = 400f)
        rig.block(-30f, 0f, 60f, 1f)
        val map = tiledMap(mapLayer(ConstKeys.BLOCKS, tileRect(-30f, 0f, 60f, 1f)))
        rig.services.levelState.tiledMapLoadResult = TiledMapLoadResult(map, ObjectMap(), 60, 14, 32, 32)
        rig.placePlayer(28f, 1f)
        zone = SandstormZone(rig.services)
        val spawnProps = props(
            ConstKeys.BOUNDS pairTo GameRectangle(-25f * MET_PPM, 0f, 50f * MET_PPM, zoneHeight * MET_PPM),
            ConstKeys.PHASE pairTo 2.5f
        ).asStormZone()
        zoneProps.forEach { (key, value) -> spawnProps.put(key, value) }
        zone.spawn(spawnProps) shouldBe true
        rig.engine.update(0f)
        wakeStormZones(rig.services)
    }

    afterEach { rig.dispose() }

    fun frame() {
        rig.tick()
        rig.services.events.run()
    }

    fun frames(count: Int) = repeat(count) { frame() }

    fun framesUntil(maxSeconds: Float, done: () -> Boolean) {
        val end = rig.time + maxSeconds
        while (rig.time < end && !done()) frame()
        done() shouldBe true
    }

    fun blownMet(): Met {
        val met = rig.met(10f, 1f, Met.RUNNING_ALLOWED to false)
        framesUntil(5f) { met.key() == "Spin" }
        frame()
        return met
    }

    fun helmetOf(met: Met) = rig.helmets().single { it.owner === met }

    fun travelInWindow(tiles: () -> Vector2): Vector2 {
        val start = tiles()
        frames(WINDOW_FRAMES)
        return tiles().sub(start)
    }

    describe("a Met blown away by the gust") {

        it("and its helmet fly up and downwind at a steady speed while they are in the storm") {
            stormRoom(zoneHeight = 14f)
            val met = blownMet()
            val helmet = helmetOf(met)
            frames(6)

            repeat(2) { window ->
                val metTravel = travelInWindow { met.tiles() }
                withClue("Met, window $window: $MET_RISE tiles/s up, $MET_DOWNWIND tiles/s with the wind") {
                    metTravel.y shouldBe (MET_RISE * WINDOW plusOrMinus 0.1f)
                    metTravel.x shouldBe (-MET_DOWNWIND * WINDOW plusOrMinus 0.1f)
                }
            }
            repeat(2) { window ->
                val helmetTravel = travelInWindow { helmet.tiles() }
                withClue("helmet, window $window: $HELMET_RISE tiles/s up, $HELMET_DOWNWIND tiles/s with the wind") {
                    helmetTravel.y shouldBe (HELMET_RISE * WINDOW plusOrMinus 0.1f)
                    helmetTravel.x shouldBe (-HELMET_DOWNWIND * WINDOW plusOrMinus 0.1f)
                }
            }
            zone.phase shouldBe StormPhase.GUST
        }

        it("falls in an arc once its body leaves the top of the storm, and stays in the arc when it falls back in") {
            stormRoom(zoneHeight = 6f, ConstKeys.GUST to 5f)
            val met = blownMet()

            framesUntil(1f) { met.tiles().y > 6f }
            val afterExit = travelInWindow { met.tiles() }
            withClue("gravity slows the rise once out of the storm") {
                afterExit.y shouldBeLessThan MET_RISE * WINDOW - 0.15f
            }
            withClue("still blown with the wind") {
                afterExit.x shouldBe (-MET_DOWNWIND * WINDOW plusOrMinus 0.1f)
            }

            framesUntil(1.5f) { met.tiles().y < 6f }
            zone.phase shouldBe StormPhase.GUST
            val backInStorm = travelInWindow { met.tiles() }
            withClue("back in the gust, it keeps falling") { backInStorm.y shouldBeLessThan 0f }
            met.key() shouldBe "Spin"
            framesUntil(1.5f) { met.tiles().y < 1.6f }
        }

        it("falls in an arc when the gust ends while it is in the storm") {
            stormRoom(zoneHeight = 14f, ConstKeys.GUST to 1f)
            val met = blownMet()

            framesUntil(1f) { zone.phase == StormPhase.CALM }
            withClue("still inside the zone when the gust ends") { met.tiles().y shouldBeLessThan 14f }
            val afterGust = travelInWindow { met.tiles() }
            afterGust.y shouldBeLessThan MET_RISE * WINDOW - 0.15f
            afterGust.x shouldBe (-MET_DOWNWIND * WINDOW plusOrMinus 0.1f)
            framesUntil(1.5f) { met.body.physics.velocity.y < 0f }
            met.key() shouldBe "Spin"
        }
    }

    describe("the helmet that the gust blows off") {

        it("falls in an arc once its body leaves the top of the storm, with the drift of the gust and no second push") {
            stormRoom(zoneHeight = 6f, ConstKeys.GUST to 5f)
            val helmet = helmetOf(blownMet())

            framesUntil(1f) { helmet.tiles().y > 6f }
            val afterExit = travelInWindow { helmet.tiles() }
            withClue("gravity slows the rise once out of the storm") {
                afterExit.y shouldBeLessThan HELMET_RISE * WINDOW - 0.15f
            }
            withClue("keeps the drift of the gust") {
                afterExit.x shouldBe (-HELMET_DOWNWIND * WINDOW plusOrMinus 0.2f)
            }

            framesUntil(1.5f) { helmet.tiles().y < 6f }
            zone.phase shouldBe StormPhase.GUST
            val backInStorm = travelInWindow { helmet.tiles() }
            withClue("back in the gust: falling, with the drift only") {
                backInStorm.y shouldBeLessThan 0f
                backInStorm.x shouldBe (-HELMET_DOWNWIND * WINDOW plusOrMinus 0.2f)
            }
            framesUntil(1f) { helmet.status == MetHelmet.HelmetStatus.RESTING }
        }

        it("falls in an arc when the gust ends while it is in the storm") {
            stormRoom(zoneHeight = 14f, ConstKeys.GUST to 1f)
            val helmet = helmetOf(blownMet())

            framesUntil(1f) { zone.phase == StormPhase.CALM }
            withClue("still inside the zone when the gust ends") { helmet.tiles().y shouldBeLessThan 14f }
            val afterGust = travelInWindow { helmet.tiles() }
            afterGust.y shouldBeLessThan HELMET_RISE * WINDOW - 0.15f
            afterGust.x shouldBe (-HELMET_DOWNWIND * WINDOW plusOrMinus 0.25f)
            framesUntil(2f) { helmet.status == MetHelmet.HelmetStatus.RESTING }
        }
    }
})
