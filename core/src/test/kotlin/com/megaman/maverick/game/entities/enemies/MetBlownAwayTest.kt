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
import io.kotest.matchers.collections.shouldBeIn
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.ints.shouldBeInRange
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
private const val BLOWN_BOUNCE = 5f
private const val WINDOW_FRAMES = 15
private const val WINDOW = WINDOW_FRAMES * MET_DELTA
private val BLOWN_KEYS = setOf("BlownCry", "Blown")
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

    fun landingKeyAfterTheBlow(met: Met): String {
        val seen = ArrayList<String>()
        withClue({
            "keys ${seen.distinct()} at ${met.tiles()}, phase ${room.zone.phase}, ${met.existenceState}, " +
                "health ${met.getCurrentHealth()}, player at ${room.rig.playerBody.getX() / MET_PPM}"
        }) {
            room.framesUntil(3f) {
                seen.add(met.key())
                met.key() == "Blown"
            }
        }
        room.framesUntil(6f) { met.key() !in BLOWN_KEYS }
        return met.key()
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
                }
                cryFrames++
                room.frame()
            }

            cryFrames * MET_DELTA shouldBe (BLOWN_CRY plusOrMinus 1.5f * MET_DELTA)
            met.key() shouldBe "Blown"
            met.velocityTiles().x shouldBe (-MET_DOWNWIND plusOrMinus 0.01f)
            met.velocityTiles().y shouldBe (MET_RISE plusOrMinus 0.01f)
        }

        listOf(1f to 0f, 0f to 1f).forEach { (helmetFraction, metFraction) ->
            val helmetTilt = -BLOWN_SPREAD_DEGREES + 2f * BLOWN_SPREAD_DEGREES * helmetFraction
            val metTilt = -BLOWN_SPREAD_DEGREES + 2f * BLOWN_SPREAD_DEGREES * metFraction

            it("launches its helmet at $helmetTilt and itself at $metTilt degrees off their diagonals, at their speeds") {
                room = EnemyStormRoom(angleFractions = floatArrayOf(helmetFraction, metFraction))
                room.spawnZone(STORM_FULL_GUST, 6f, ConstKeys.GUST to 5f)
                val met = met()
                room.framesUntil(1f) { met.key() == "BlownCry" }
                room.frame()
                val helmet = blownOffHelmet()
                room.frame()

                val helmetLaunch = Vector2(HELMET_DOWNWIND, HELMET_RISE).rotateDeg(helmetTilt)
                withClue("the helmet rises and is pushed on its tilted diagonal") {
                    helmet.body.physics.velocity.y / MET_PPM shouldBe (helmetLaunch.y plusOrMinus 0.01f)
                    travelInWindow(10) { helmet.tiles() }.x shouldBe
                        (-helmetLaunch.x * 10 * MET_DELTA plusOrMinus 0.02f)
                }

                room.framesUntil(1f) { met.key() == "Blown" }
                val metLaunch = Vector2(-MET_DOWNWIND, MET_RISE).rotateDeg(metTilt)
                withClue("the Met lifts off on its tilted diagonal") {
                    met.velocityTiles().x shouldBe (metLaunch.x plusOrMinus 0.01f)
                    met.velocityTiles().y shouldBe (metLaunch.y plusOrMinus 0.01f)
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
            room.framesUntil(1f) { met.key() == "BlownCry" }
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

        it("arcs from its launch velocity when the gust ends in the cry, falls at most 5 tiles/s, bounces at 5") {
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
            var previousRise = met.velocityTiles().y
            room.framesUntil(3f) {
                val rise = met.velocityTiles().y
                fastestFall = minOf(fastestFall, rise)
                val bounced = previousRise <= 0f && rise > 0f
                previousRise = rise
                bounced
            }
            withClue("the fall is held at $BLOWN_MAX_FALL tiles/s, one step of gravity after the hold") {
                fastestFall shouldBe (-BLOWN_MAX_FALL plusOrMinus 0.25f)
            }
            met.velocityTiles().y shouldBe (BLOWN_BOUNCE plusOrMinus 0.01f)
            met.velocityTiles().x shouldBe (-MET_DOWNWIND plusOrMinus 0.01f)

            val bounceY = met.tiles().y
            var peakY = bounceY
            room.framesUntil(1f) {
                peakY = maxOf(peakY, met.tiles().y)
                met.body.physics.velocity.y < 0f
            }
            (peakY - bounceY) shouldBe (BLOWN_BOUNCE * BLOWN_BOUNCE / (2f * BLOWN_GRAVITY) plusOrMinus 0.1f)
        }

        it("takes damage while it is blown") {
            room = EnemyStormRoom()
            room.spawnZone(STORM_FULL_GUST)
            val met = met()
            room.framesUntil(1f) { met.key() == "BlownCry" }
            val health = met.getCurrentHealth()

            val center = met.tiles()
            room.rig.bullet(center.x + 1.2f, center.y, direction = -1f)
            room.framesUntil(0.3f) { met.getCurrentHealth() < health }
        }

        it("is destroyed with no item drop and no explosion once it leaves the view") {
            room = EnemyStormRoom(cameraTiles = 30f)
            room.spawnZone(STORM_FULL_GUST, 6f)
            val met = met()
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

        it("stops at a downwind block face, drops to the ground and cries: its helmet is lost (Cry)") {
            room = EnemyStormRoom(solids = listOf(STORM_FLOOR, TALL_WALL))
            room.spawnZone(STORM_FULL_GUST, 14f, ConstKeys.GUST to 5f)
            val met = met()
            room.framesUntil(1f) { met.key() == "Blown" }

            room.framesUntil(4f) {
                if (met.key() == "Blown" && met.body.getX() < 3.05f * MET_PPM)
                    withClue("no speed with the wind at the face") { met.body.physics.velocity.x shouldBe 0f }
                met.key() !in BLOWN_KEYS
            }
            met.key() shouldBe "Cry"
            withClue("stopped at most 0.1 tile from the face") { met.body.getX() / MET_PPM shouldBe (3.05f plusOrMinus 0.05f) }
            met.body.isSensing(BodySense.FEET_ON_GROUND) shouldBe true
            room.rig.helmetOf(met).shouldBeNull()
        }

        it("whose helmet broke in the air drops into the desperate run at the block face") {
            room = EnemyStormRoom(solids = listOf(STORM_FLOOR, TALL_WALL))
            val met = met()
            room.rig.stun(met, full = true, fromLeft = false)
            val helmet = room.rig.helmetOf(met).shouldNotBeNull()
            room.rig.ticks(0.15f)
            room.rig.hitHelmet(helmet, fromRight = false)
            room.rig.ticks(0.1f)
            room.rig.hitHelmet(helmet, fromRight = false)
            room.rig.ticksUntil(2f) { met.key() in DESPERATE_KEYS } shouldBe true
            room.spawnZone(STORM_FULL_GUST, 14f, ConstKeys.GUST to 5f)

            landingKeyAfterTheBlow(met) shouldBeIn DESPERATE_KEYS
            met.body.getX() / MET_PPM shouldBe (3.05f plusOrMinus 0.05f)
            withClue("no helmet to blow off") { room.rig.helmets().size shouldBe 0 }
        }

        it("that lost its helmet cries at the block face") {
            room = EnemyStormRoom(solids = listOf(STORM_FLOOR, TALL_WALL))
            room.rig.placePlayer(12f, 1f)
            val met = met()
            room.rig.stun(met, full = true)
            room.rig.helmetOf(met).shouldNotBeNull().destroy()
            room.rig.ticksUntil(2f) { met.key() == "Cry" } shouldBe true
            room.spawnZone(STORM_FULL_GUST, 14f, ConstKeys.GUST to 5f)

            landingKeyAfterTheBlow(met) shouldBe "Cry"
            met.body.getX() / MET_PPM shouldBe (3.05f plusOrMinus 0.05f)
            withClue("no helmet to blow off") { room.rig.helmets().size shouldBe 0 }
        }

        it("pressed against a downwind block rises straight up its face, then goes on downwind past its top") {
            room = EnemyStormRoom(solids = listOf(STORM_FLOOR, ROCK))
            room.spawnZone(STORM_FULL_GUST, 14f, ConstKeys.GUST to 5f)
            val met = met(8.5f)
            room.framesUntil(2f) { met.key() == "Blown" }
            met.key() shouldBe "Blown"
            room.frame()

            val alongFace = travelInWindow(8) { met.tiles() }
            withClue("up the face at $MET_RISE tiles/s, with no speed with the wind") {
                alongFace.y shouldBe (MET_RISE * 8 * MET_DELTA plusOrMinus 0.1f)
                met.body.getX() / MET_PPM shouldBe (8f plusOrMinus 0.05f)
                met.body.physics.velocity.x shouldBe 0f
            }

            room.framesUntil(1f) { met.body.getX() / MET_PPM < 7.5f }
            met.key() shouldBe "Blown"
            withClue("past the top of the block at y 4") { met.body.getY() / MET_PPM shouldBeGreaterThan 4f }
            met.velocityTiles().x shouldBe (-MET_DOWNWIND plusOrMinus 0.01f)
            met.velocityTiles().y shouldBe (MET_RISE plusOrMinus 0.01f)
        }

        it("is blown once per gust: it walks out from the block face unblown, and the next gust blows it again") {
            room = EnemyStormRoom(solids = listOf(STORM_FLOOR, TALL_WALL))
            room.rig.placePlayer(20f, 1f)
            room.spawnZone(STORM_FULL_GUST, 14f, ConstKeys.GUST to 8f)
            val met = room.rig.met(10f, 1f)
            landingKeyAfterTheBlow(met)

            var farthestFromFace = 0f
            room.framesUntil(8f) {
                withClue("blown again in the same gust at x ${met.tiles().x}") { met.key() shouldNotBe "BlownCry" }
                farthestFromFace = maxOf(farthestFromFace, met.body.getX() / MET_PPM - 3f)
                room.zone.phase != StormPhase.GUST
            }
            withClue("it left the block face in the gust") { farthestFromFace shouldBeGreaterThan 0.5f }

            room.framesUntil(5f) { room.zone.phase == StormPhase.GUST }
            room.framesUntil(1f) { met.key() == "BlownCry" }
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
            met.velocityTiles().x shouldBe (launch.x plusOrMinus 0.01f)
            met.velocityTiles().y shouldBe (launch.y plusOrMinus 0.01f)
            val travel = travelInWindow { met.tiles() }
            withClue("the steady rise") {
                travel.x shouldBe (launch.x * WINDOW plusOrMinus 0.1f)
                travel.y shouldBe (launch.y * WINDOW plusOrMinus 0.1f)
            }
        }

        it("keeps the arc and the bounces when it thaws after the gust ended") {
            room = EnemyStormRoom()
            room.spawnZone(STORM_FULL_GUST, 14f, ConstKeys.GUST to 1.2f)
            val met = blownMet()
            met.frozen = true
            room.framesUntil(3f) { met.key() != "frozen" }
            room.zone.phase shouldBe StormPhase.CALM

            var fastestRise = met.velocityTiles().y
            repeat(60) {
                room.frame()
                fastestRise = maxOf(fastestRise, met.velocityTiles().y)
                met.key() shouldBe "Blown"
                met.velocityTiles().x shouldBe (-MET_DOWNWIND plusOrMinus 0.01f)
            }
            withClue("no new rise: at most the $BLOWN_BOUNCE tiles/s bounce") {
                fastestRise shouldBeLessThan BLOWN_BOUNCE + 0.01f
            }
        }
    }

    describe("the helmet that the gust blows off") {

        it("is lost from its launch: no block collision and no shots; it falls through the floor") {
            room = EnemyStormRoom()
            room.spawnZone(STORM_FULL_GUST, 14f, ConstKeys.GUST to 1f)
            val met = met()
            room.framesUntil(1f) { met.key() == "BlownCry" }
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
            room.framesUntil(1f) { met.key() == "BlownCry" }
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
            room.framesUntil(1f) { met.key() == "BlownCry" }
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
