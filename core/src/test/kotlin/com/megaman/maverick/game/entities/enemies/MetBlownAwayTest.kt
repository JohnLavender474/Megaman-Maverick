package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.entities.body
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.hazards.MetHelmet
import com.megaman.maverick.game.weather.StormPhase
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.isSensing
import com.megaman.maverick.game.world.push.PushComponent
import com.megaman.maverick.game.world.push.PushKind
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.ints.shouldBeInRange
import io.kotest.matchers.ints.shouldBeLessThan
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlin.math.abs
import kotlin.math.sqrt

private const val MET_RISE = 8f
private const val MET_DOWNWIND = 6.5f
private val HELMET_RISE = sqrt(2f * 15f * 2f)
private const val HELMET_DOWNWIND = 7f
private const val BLOWN_CRY = 0.45f
private const val BLOWN_GRAVITY = 12f
private const val BLOWN_MAX_FALL = 5f
private const val WINDOW_FRAMES = 15
private const val WINDOW = WINDOW_FRAMES * MET_DELTA
private val TALL_WALL = floatArrayOf(2f, 1f, 1f, 20f)
private val ROCK = floatArrayOf(6f, 1f, 2f, 3f)

class MetBlownAwayTest : DescribeSpec({

    lateinit var room: EnemyStormRoom

    afterEach { room.dispose() }

    fun met(x: Float = 10f, vararg extra: Pair<String, Any>) =
        room.rig.met(x, 1f, Met.RUNNING_ALLOWED to false, *extra)

    fun blownMet(): Met {
        val met = met()
        room.framesUntil(5f) { met.key() == "Blown" }
        room.frame()
        return met
    }

    fun blownOffHelmet() = room.rig.helmets().single { it.status == MetHelmet.HelmetStatus.LOST }

    fun travelInWindow(frames: Int = WINDOW_FRAMES, tiles: () -> Vector2): Vector2 {
        val start = tiles()
        room.frames(frames)
        return tiles().sub(start)
    }

    fun Met.velocityTiles() = body.physics.velocity.cpy().scl(1f / MET_PPM)

    fun breakHelmet(met: Met) {
        room.rig.stun(met, full = true, fromLeft = false)
        val helmet = room.rig.helmetOf(met).shouldNotBeNull()
        room.rig.ticks(0.15f)
        room.rig.hitHelmet(helmet, fromRight = false)
        room.rig.ticks(0.1f)
        room.rig.hitHelmet(helmet, fromRight = false)
        room.rig.ticksUntil(2f) { met.key() in DESPERATE_KEYS } shouldBe true
    }

    describe("a Met blown away by the gust") {

        it("holds still in place crying for 0.45 s (BlownCry), then lifts off (Blown) at its launch velocity") {
            room = EnemyStormRoom()
            room.spawnZone(STORM_FULL_GUST)
            val met = met()
            room.framesUntil(1f) { met.key() == "BlownCry" }

            val start = met.tiles()
            var cryFrames = 0
            while (met.key() == "BlownCry" && cryFrames < 60) {
                withClue("cry frame $cryFrames") {
                    met.tiles().x shouldBe (start.x plusOrMinus 0.001f)
                    met.tiles().y shouldBe (start.y plusOrMinus 0.01f)
                    met.body.physics.velocity.x shouldBe 0f
                    room.rig.helmets().size shouldBe 0
                }
                cryFrames++
                room.frame()
            }

            cryFrames * MET_DELTA shouldBe (BLOWN_CRY plusOrMinus 1.5f * MET_DELTA)
            met.key() shouldBe "Blown"
            met.velocityTiles().x shouldBe (-MET_DOWNWIND plusOrMinus 0.01f)
            met.velocityTiles().y shouldBe (MET_RISE plusOrMinus 0.01f)
            room.frame()
            val helmet = blownOffHelmet()
            helmet.tiles().y shouldBeGreaterThan start.y
            helmet.body.physics.velocity.y shouldBeGreaterThan 0f
        }

        it("holds a helmeted Met in place when full wind catches it during a jump") {
            val step = floatArrayOf(3f, 1f, 6f, 0.5f)
            room = EnemyStormRoom(solids = listOf(STORM_FLOOR, step))
            room.rig.placePlayer(7f, 1.5f)
            val met = room.rig.met(2.3f, 1f, ConstKeys.RIGHT to true)
            room.framesUntil(5f) { met.key() == "Jump" && met.tiles().y > 1.7f }
            room.spawnZone(STORM_FULL_GUST, 14f, ConstKeys.GUST to 5f)
            room.framesUntil(0.2f) { met.key() == "BlownCry" }

            val start = met.tiles()
            room.frames(15)
            met.key() shouldBe "BlownCry"
            met.tiles().x shouldBe (start.x plusOrMinus 0.001f)
            met.tiles().y shouldBe (start.y plusOrMinus 0.001f)
            room.framesUntil(0.3f) { met.key() == "Blown" }
            met.velocityTiles().y shouldBe (MET_RISE plusOrMinus 0.01f)
        }

        listOf(1f to 0f, 0f to 1f).forEach { (helmetFraction, metFraction) ->
            val helmetTilt = -BLOWN_SPREAD_DEGREES + 2f * BLOWN_SPREAD_DEGREES * helmetFraction
            val metTilt = -BLOWN_SPREAD_DEGREES + 2f * BLOWN_SPREAD_DEGREES * metFraction

            it("launches its helmet at $helmetTilt and itself at $metTilt degrees off their diagonals, at their speeds") {
                room = EnemyStormRoom(angleFractions = floatArrayOf(helmetFraction, metFraction))
                room.spawnZone(STORM_FULL_GUST, 6f, ConstKeys.GUST to 5f)
                val met = met()
                room.framesUntil(1f) { met.key() == "Blown" }
                val metLaunchVelocity = met.velocityTiles()
                room.frame()
                val helmet = blownOffHelmet()
                room.frame()

                val helmetLaunch = Vector2(HELMET_DOWNWIND, HELMET_RISE).rotateDeg(helmetTilt)
                withClue("the helmet rises and is pushed on its tilted diagonal") {
                    helmet.body.physics.velocity.y / MET_PPM shouldBe (helmetLaunch.y plusOrMinus 0.01f)
                    travelInWindow(10) { helmet.tiles() }.x shouldBe
                        (-helmetLaunch.x * 10 * MET_DELTA plusOrMinus 0.02f)
                }

                val metLaunch = Vector2(-MET_DOWNWIND, MET_RISE).rotateDeg(metTilt)
                withClue("the Met lifts off on its tilted diagonal") {
                    metLaunchVelocity.x shouldBe (metLaunch.x plusOrMinus 0.01f)
                    metLaunchVelocity.y shouldBe (metLaunch.y plusOrMinus 0.01f)
                }

                room.framesUntil(1f) { helmet.tiles().y > 6.5f }
                withClue("the helmet keeps the tilted drift once out of the storm") {
                    travelInWindow { helmet.tiles() }.x shouldBe (-helmetLaunch.x * WINDOW plusOrMinus 0.05f)
                }
            }
        }

        it("launches itself and its helmet within 6 degrees of their diagonals at their speeds with the game random") {
            room = EnemyStormRoom(angleFractions = floatArrayOf())
            room.spawnZone(STORM_FULL_GUST, 14f, ConstKeys.GUST to 5f)
            val met = met()
            room.framesUntil(1f) { met.key() == "Blown" }
            room.frame()
            val helmet = blownOffHelmet()
            room.frame()

            val helmetRise = helmet.body.physics.velocity.y / MET_PPM
            val helmetDownwind = -travelInWindow { helmet.tiles() }.x / WINDOW
            val helmetLaunch = Vector2(helmetDownwind, helmetRise)
            val helmetDiagonal = Vector2(HELMET_DOWNWIND, HELMET_RISE)
            helmetLaunch.len() shouldBe (helmetDiagonal.len() plusOrMinus 0.1f)
            abs(helmetLaunch.angleDeg() - helmetDiagonal.angleDeg()) shouldBeLessThan BLOWN_SPREAD_DEGREES + 0.5f

            room.framesUntil(1f) { met.key() == "Blown" }
            val metDiagonal = Vector2(-MET_DOWNWIND, MET_RISE)
            met.velocityTiles().len() shouldBe (metDiagonal.len() plusOrMinus 0.01f)
            abs(met.velocityTiles().angleDeg() - metDiagonal.angleDeg()) shouldBeLessThan BLOWN_SPREAD_DEGREES + 0.01f
        }

        it("and its helmet fly up and downwind at a steady speed while they are in the storm") {
            room = EnemyStormRoom()
            room.spawnZone(2.5f)
            val met = blownMet()
            val helmet = blownOffHelmet()
            room.frames(6)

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
            room.zone.phase shouldBe StormPhase.GUST
        }

        it("falls in an arc once its body leaves the top of the storm, and stays in the arc when it falls back in") {
            room = EnemyStormRoom()
            room.spawnZone(2.5f, 6f, ConstKeys.GUST to 5f)
            val met = blownMet()

            room.framesUntil(1f) { met.tiles().y > 6f }
            val afterExit = travelInWindow { met.tiles() }
            withClue("gravity slows the rise once out of the storm") {
                afterExit.y shouldBeLessThan MET_RISE * WINDOW - 0.15f
            }
            withClue("still blown with the wind") {
                afterExit.x shouldBe (-MET_DOWNWIND * WINDOW plusOrMinus 0.1f)
            }

            room.framesUntil(1.5f) { met.tiles().y < 6f }
            room.zone.phase shouldBe StormPhase.GUST
            val backInStorm = travelInWindow { met.tiles() }
            withClue("back in the gust, it keeps falling") { backInStorm.y shouldBeLessThan 0f }
            met.key() shouldBe "Blown"
            room.framesUntil(1.5f) { met.tiles().y < 1.6f }
        }

        it("falls in an arc when the gust ends while it is in the storm") {
            room = EnemyStormRoom()
            room.spawnZone(2.5f, 14f, ConstKeys.GUST to 1f)
            val met = blownMet()

            room.framesUntil(1f) { room.zone.phase == StormPhase.CALM }
            withClue("still inside the zone when the gust ends") { met.tiles().y shouldBeLessThan 14f }
            val afterGust = travelInWindow { met.tiles() }
            afterGust.y shouldBeLessThan MET_RISE * WINDOW - 0.15f
            afterGust.x shouldBe (-MET_DOWNWIND * WINDOW plusOrMinus 0.1f)
            room.framesUntil(1.5f) { met.body.physics.velocity.y < 0f }
            met.key() shouldBe "Blown"
        }

        it("arcs from its launch velocity when the gust ends in the cry, falls at most 5 tiles/s and recovers on landing") {
            room = EnemyStormRoom()
            room.spawnZone(STORM_GUST_START, 14f, ConstKeys.GUST to 0.5f)
            val met = met()
            room.framesUntil(1f) { met.key() == "BlownCry" }
            room.framesUntil(1f) { met.key() == "Blown" }

            withClue("the gust ended during the cry") { room.zone.phase shouldBe StormPhase.CALM }
            met.velocityTiles().x shouldBe (-MET_DOWNWIND plusOrMinus 0.01f)
            met.velocityTiles().y shouldBe (MET_RISE plusOrMinus 0.01f)

            val launchRise = met.velocityTiles().y
            room.frames(WINDOW_FRAMES)
            withClue("$BLOWN_GRAVITY tiles/s² of gravity, with the wind speed kept") {
                (met.velocityTiles().y - launchRise) shouldBe (-BLOWN_GRAVITY * WINDOW plusOrMinus 0.2f)
                met.velocityTiles().x shouldBe (-MET_DOWNWIND plusOrMinus 0.01f)
            }

            var fastestFall = 0f
            room.framesUntil(3f) {
                fastestFall = minOf(fastestFall, met.velocityTiles().y)
                met.key() == "Cry"
            }
            fastestFall shouldBe (-BLOWN_MAX_FALL plusOrMinus 0.25f)
            met.body.isSensing(BodySense.FEET_ON_GROUND) shouldBe true
            met.body.getY() / MET_PPM shouldBe (1f plusOrMinus 0.05f)
        }

        it("takes charged-shot damage during the preflight without interrupting the helmet split") {
            room = EnemyStormRoom()
            room.spawnZone(STORM_FULL_GUST)
            val met = met()
            room.framesUntil(1f) { met.key() == "BlownCry" }
            val health = met.getCurrentHealth()

            val shot = room.rig.chargedShot(
                full = false,
                x = 20f,
                y = 3f
            )
            met.canBeDamagedBy(shot) shouldBe true
            met.takeDamageFrom(shot) shouldBe true
            met.getCurrentHealth() shouldBeLessThan health
            met.key() shouldBe "BlownCry"
            withClue({ "${met.key()}, ${met.existenceState}, health ${met.getCurrentHealth()} at ${room.time}s" }) {
                room.framesUntil(0.5f) { met.key() == "Blown" }
            }
            room.frame()
            room.rig.helmets().single().status shouldBe MetHelmet.HelmetStatus.LOST
        }

        it("is destroyed with no item drop and no explosion once it leaves the view") {
            room = EnemyStormRoom(cameraTiles = 30f)
            room.spawnZone(STORM_FULL_GUST, 6f)
            val met = met(1f)
            room.framesUntil(1f) { met.key() == "Blown" }

            var lastX = met.tiles().x
            room.framesUntil(8f) {
                if (met.existenceState.liveNow) lastX = met.tiles().x
                MegaGameEntities.getOfTag(Met.TAG).isEmpty
            }
            withClue("it left the view on the downwind side, at x -15") { lastX shouldBeLessThan -15f }
            MegaGameEntities.getOfType(EntityType.ITEM).size shouldBe 0
            MegaGameEntities.getOfType(EntityType.EXPLOSION).size shouldBe 0
        }

        listOf(8.5f, 9.5f).forEach { startX ->
            it("climbs and clears the same downwind wall when launched from x=$startX") {
                room = EnemyStormRoom(solids = listOf(STORM_FLOOR, ROCK))
                room.spawnZone(STORM_FULL_GUST, 14f, ConstKeys.GUST to 5f)
                val met = met(startX)
                room.framesUntil(2f) { met.key() == "Blown" }
                room.framesUntil(0.4f) {
                    val x = met.body.getX() / MET_PPM
                    x shouldBeGreaterThan 7.99f
                    x < 8.01f
                }

                val start = met.tiles()
                repeat(5) {
                    room.frame()
                    met.key() shouldBe "Blown"
                    met.body.getX() / MET_PPM shouldBe (8f plusOrMinus 0.01f)
                }
                met.tiles().y - start.y shouldBe (MET_RISE * 5 * MET_DELTA plusOrMinus 0.03f)

                room.framesUntil(1f) {
                    val bottom = met.body.getY() / MET_PPM
                    if (bottom < 4f - 0.001f) met.body.getX() / MET_PPM shouldBeGreaterThan 7.99f
                    bottom >= 4f
                }
                val edge = met.tiles()
                room.frames(3)
                met.tiles().x shouldBeLessThan edge.x - 0.2f
                met.tiles().y - edge.y shouldBe (MET_RISE * 3 * MET_DELTA plusOrMinus 0.03f)
                met.key() shouldBe "Blown"
            }
        }

        listOf("NoHelmetRun", "NoHelmetJump").forEach { pose ->
            it("launches immediately with no helmet from $pose") {
                val step = floatArrayOf(3f, 1f, 6f, 0.5f)
                room = EnemyStormRoom(solids = listOf(STORM_FLOOR, step))
                room.rig.placePlayer(7f, 1.5f)
                val met = met(-3f, ConstKeys.RIGHT to true)
                breakHelmet(met)
                room.framesUntil(1f) { met.key() == pose }
                room.spawnZone(
                    offset = STORM_FULL_GUST,
                    height = 6f,
                    zoneProps = arrayOf(ConstKeys.GUST to 5f)
                )

                room.framesUntil(0.2f) {
                    met.key() shouldNotBe "BlownCry"
                    met.key() == "Blown"
                }
                met.velocityTiles().x shouldBe (-MET_DOWNWIND plusOrMinus 0.01f)
                met.velocityTiles().y shouldBe (MET_RISE plusOrMinus 0.01f)
                room.rig.helmets().size shouldBe 0
                room.framesUntil(5f) { met.key() in DESPERATE_KEYS }
            }
        }

        it("lands after leaving the storm and launches only when another gust arrives") {
            room = EnemyStormRoom(solids = listOf(STORM_FLOOR, TALL_WALL))
            room.spawnZone(STORM_FULL_GUST, 4.5f, ConstKeys.GUST to 6f)
            val met = met(5f)
            room.framesUntil(1f) { met.key() == "Blown" }
            withClue({ "after the first launch: ${met.key()} at ${met.tiles()} with velocity ${met.velocityTiles()}" }) {
                room.framesUntil(4f) { met.key() == "Cry" }
            }
            room.zone.phase shouldBe StormPhase.GUST
            met.body.isSensing(BodySense.FEET_ON_GROUND) shouldBe true
            val helmet = blownOffHelmet()

            room.framesUntil(7f) {
                met.key() shouldNotBe "Blown"
                met.key() shouldNotBe "BlownCry"
                room.zone.phase == StormPhase.CALM
            }
            room.framesUntil(5f) {
                met.key() shouldNotBe "BlownCry"
                met.key() == "Blown"
            }
            room.frame()
            room.rig.helmets().all { it === helmet } shouldBe true
        }

        it("rearms when the entire low-wind interval passes during its fall") {
            room = EnemyStormRoom(solids = listOf(STORM_FLOOR, TALL_WALL))
            room.spawnZone(
                1.7f,
                14f,
                ConstKeys.CALM to 1.25f,
                ConstKeys.TELEGRAPH to 0.1f,
                ConstKeys.GUST to 3.8f
            )
            val met = met(5f)
            room.framesUntil(1f) { met.key() == "Blown" }
            room.framesUntil(4f) { room.zone.phase == StormPhase.CALM }
            met.key() shouldBe "Blown"
            room.framesUntil(2f) { room.zone.phase == StormPhase.GUST && room.zone.timeInPhase > 0.35f }
            met.key() shouldBe "Blown"
            met.body.getY() / MET_PPM shouldBeGreaterThan 1.1f

            room.framesUntil(4f) { met.key() == "Cry" }
            room.zone.phase shouldBe StormPhase.GUST
            withClue({
                val push = met.getComponent(PushComponent::class)!!.pushVelocityX(PushKind.STORM) / MET_PPM
                "second gust at ${room.zone.timeInPhase}s: ${met.key()} at ${met.tiles()} with ${push} tiles/s push"
            }) {
                room.framesUntil(0.15f) {
                    met.key() shouldNotBe "BlownCry"
                    met.key() == "Blown"
                }
            }
            room.rig.helmets().size shouldBe 1
        }
    }

    describe("a Met frozen while it is blown away") {

        it("stays in place in the cry, and the rest of the 0.45 s cry runs after it thaws, then it lifts off") {
            room = EnemyStormRoom()
            room.spawnZone(STORM_FULL_GUST, 14f, ConstKeys.GUST to 8f)
            val met = met()
            room.framesUntil(1f) { met.key() == "BlownCry" }
            var cryFrames = 0
            repeat(12) {
                cryFrames++
                room.frame()
            }
            met.key() shouldBe "BlownCry"

            val start = met.tiles()
            met.frozen = true
            var frozenFrames = 0
            while (met.key() == "frozen" && frozenFrames < 240) {
                withClue("frozen frame $frozenFrames") {
                    met.tiles().x shouldBe (start.x plusOrMinus 0.001f)
                    met.tiles().y shouldBe (start.y plusOrMinus 0.01f)
                }
                frozenFrames++
                room.frame()
            }
            withClue("frozen for 2 s") { frozenFrames * MET_DELTA shouldBe (2f plusOrMinus 2f * MET_DELTA) }

            while (met.key() == "BlownCry" && cryFrames < 60) {
                cryFrames++
                room.frame()
            }
            withClue("the cry, without the frozen time") {
                cryFrames * MET_DELTA shouldBe (BLOWN_CRY plusOrMinus 2f * MET_DELTA)
            }
            met.key() shouldBe "Blown"
            met.velocityTiles().x shouldBe (-MET_DOWNWIND plusOrMinus 0.01f)
            met.velocityTiles().y shouldBe (MET_RISE plusOrMinus 0.01f)
        }

        it("stops rising when it is frozen after the lift-off and falls in the arc, with the wind speed kept") {
            room = EnemyStormRoom()
            room.spawnZone(STORM_FULL_GUST, 14f, ConstKeys.GUST to 8f)
            val met = blownMet()
            met.frozen = true
            room.frame()
            met.key() shouldBe "frozen"

            val rise = met.velocityTiles().y
            room.frames(WINDOW_FRAMES)
            withClue("$BLOWN_GRAVITY tiles/s² of gravity in the storm push, with the wind speed kept") {
                (met.velocityTiles().y - rise) shouldBe (-BLOWN_GRAVITY * WINDOW plusOrMinus 0.2f)
                met.velocityTiles().x shouldBe (-MET_DOWNWIND plusOrMinus 0.01f)
            }
            met.key() shouldBe "frozen"
            room.zone.phase shouldBe StormPhase.GUST
            withClue("still inside the zone") { met.tiles().y shouldBeLessThan 14f }
        }

        it("rises again on its own launch diagonal when it thaws in the storm push") {
            room = EnemyStormRoom(angleFractions = floatArrayOf(0.5f, 0.9f))
            room.spawnZone(STORM_FULL_GUST, 14f, ConstKeys.GUST to 8f)
            val met = blownMet()
            val launch = met.velocityTiles()
            withClue("the launch is off the old diagonal") { launch.x shouldNotBe (-MET_DOWNWIND plusOrMinus 0.1f) }
            met.frozen = true
            room.framesUntil(3f) { met.key() != "frozen" }

            room.zone.phase shouldBe StormPhase.GUST
            met.key() shouldBe "Blown"
            room.frame()
            met.velocityTiles().x shouldBe (launch.x plusOrMinus 0.01f)
            met.velocityTiles().y shouldBe (launch.y plusOrMinus 0.01f)
            val travel = travelInWindow { met.tiles() }
            withClue("the steady rise") {
                travel.x shouldBe (launch.x * WINDOW plusOrMinus 0.1f)
                travel.y shouldBe (launch.y * WINDOW plusOrMinus 0.1f)
            }
        }

        it("keeps falling until landing when it thaws after the gust ended") {
            room = EnemyStormRoom()
            room.spawnZone(STORM_FULL_GUST, 14f, ConstKeys.GUST to 1.4f)
            val met = blownMet()
            room.framesUntil(0.75f) { met.tiles().y > 4.5f }
            met.frozen = true
            room.framesUntil(3f) { met.key() != "frozen" }
            room.zone.phase shouldBe StormPhase.CALM

            room.framesUntil(3f) {
                met.velocityTiles().y shouldBeLessThan MET_RISE - 0.1f
                met.key() == "Cry"
            }
            met.body.isSensing(BodySense.FEET_ON_GROUND) shouldBe true
        }
    }

    describe("the helmet that the gust blows off") {

        it("is lost from its launch: no block collision and no shots; it falls through the floor") {
            room = EnemyStormRoom()
            room.spawnZone(STORM_FULL_GUST, 14f, ConstKeys.GUST to 1f)
            val met = met()
            room.framesUntil(1f) { met.key() == "Blown" }
            room.frame()
            val helmet = blownOffHelmet()

            room.framesUntil(4f) {
                withClue("at y ${helmet.tiles().y}") {
                    helmet.status shouldBe MetHelmet.HelmetStatus.LOST
                    helmet.owner.shouldBeNull()
                    helmet.body.physics.collisionOn shouldBe false
                    helmet.body.fixtures.get(FixtureType.SHIELD).first().isActive() shouldBe false
                }
                helmet.tiles().y < -1f
            }
        }

        it("takes the storm push only while it rises in the storm, and never seats on the Met") {
            room = EnemyStormRoom()
            room.spawnZone(STORM_FULL_GUST, 6f, ConstKeys.GUST to 5f)
            val met = met()
            room.framesUntil(1f) { met.key() == "Blown" }
            room.frame()
            val helmet = blownOffHelmet()
            val push = helmet.getComponent(PushComponent::class)!!
            room.frame()

            while (helmet.tiles().y < 5.5f) {
                withClue("rising at y ${helmet.tiles().y}") {
                    push.pushVelocityX(PushKind.STORM) / MET_PPM shouldBe (-HELMET_DOWNWIND plusOrMinus 0.01f)
                }
                room.frame()
            }
            room.framesUntil(1f) { helmet.tiles().y > 6.5f }
            room.framesUntil(3f) {
                withClue("out of the storm and falling back through it at y ${helmet.tiles().y}") {
                    push.pushVelocityX(PushKind.STORM) shouldBe 0f
                    helmet.status shouldNotBe MetHelmet.HelmetStatus.SEATED
                    met.key() shouldNotBe "HelmetLand"
                }
                helmet.tiles().y < 0f
            }
        }

        it("spins one 45-degree step per 0.025 s while it flies") {
            room = EnemyStormRoom()
            room.spawnZone(STORM_FULL_GUST, 14f, ConstKeys.GUST to 5f)
            val met = met()
            room.framesUntil(1f) { met.key() == "Blown" }
            room.frame()
            val helmet = blownOffHelmet()
            room.frame()

            var rotation = helmet.sprite().rotation
            var steps = 0
            repeat(30) {
                room.frame()
                helmet.status shouldBe MetHelmet.HelmetStatus.LOST
                val next = helmet.sprite().rotation
                if (next != rotation) steps++
                rotation = next
            }
            withClue("steps in 0.5 s") { steps shouldBeInRange 19..21 }
        }

        it("falls in an arc once its body leaves the top of the storm, with the drift of the gust and no second push") {
            room = EnemyStormRoom()
            room.spawnZone(2.5f, 6f, ConstKeys.GUST to 5f)
            blownMet()
            val helmet = blownOffHelmet()

            room.framesUntil(1f) { helmet.tiles().y > 6f }
            val afterExit = travelInWindow { helmet.tiles() }
            withClue("gravity slows the rise once out of the storm") {
                afterExit.y shouldBeLessThan HELMET_RISE * WINDOW - 0.15f
            }
            withClue("keeps the drift of the gust") {
                afterExit.x shouldBe (-HELMET_DOWNWIND * WINDOW plusOrMinus 0.2f)
            }

            room.framesUntil(1.5f) { helmet.tiles().y < 6f }
            room.zone.phase shouldBe StormPhase.GUST
            val backInStorm = travelInWindow { helmet.tiles() }
            withClue("back in the gust: falling, with the drift only") {
                backInStorm.y shouldBeLessThan 0f
                backInStorm.x shouldBe (-HELMET_DOWNWIND * WINDOW plusOrMinus 0.2f)
            }
        }

        it("falls in an arc when the gust ends while it is in the storm") {
            room = EnemyStormRoom()
            room.spawnZone(2.5f, 14f, ConstKeys.GUST to 1f)
            blownMet()
            val helmet = blownOffHelmet()

            room.framesUntil(1f) { room.zone.phase == StormPhase.CALM }
            withClue("still inside the zone when the gust ends") { helmet.tiles().y shouldBeLessThan 14f }
            val afterGust = travelInWindow { helmet.tiles() }
            afterGust.y shouldBeLessThan HELMET_RISE * WINDOW - 0.15f
            afterGust.x shouldBe (-HELMET_DOWNWIND * WINDOW plusOrMinus 0.25f)
        }
    }

    describe("a helmet that a charged shot launches in the gust") {

        it("takes no storm push, homes back and seats on its Met") {
            room = EnemyStormRoom(solids = listOf(STORM_FLOOR, ROCK))
            room.spawnZone(STORM_FULL_GUST, 14f, ConstKeys.GUST to 5f)
            val met = met(9f, ConstKeys.TYPE to "Snow")
            room.frames(20)
            withClue("pressed against the rock") { met.body.getX() / MET_PPM shouldBe (8f plusOrMinus 0.05f) }

            room.rig.shootAt(met, full = false, fromLeft = false)
            room.framesUntil(0.5f) { met.key() == "SnowStunned" }
            room.frame()
            val helmet = room.rig.helmetOf(met).shouldNotBeNull()
            val push = helmet.getComponent(PushComponent::class)!!
            val keys = ArrayList<String>()
            room.framesUntil(2f) {
                withClue("helmet push at ${helmet.tiles()}") { push.pushVelocityX(PushKind.STORM) shouldBe 0f }
                keys.add(met.key())
                met.key() == "SnowLayDown" && "SnowHelmetLand" in keys
            }
            keys shouldContain "SnowHelmetLand"
        }
    }
})
