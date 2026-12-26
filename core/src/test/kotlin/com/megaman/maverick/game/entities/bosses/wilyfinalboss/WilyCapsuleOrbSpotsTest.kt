package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.camera.CameraView
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.players.PlayerSlot
import com.maverick.game.engine.systems.GameSystem
import com.maverick.game.engine.updatables.UpdatablesSystem
import com.maverick.game.engine.world.WorldSystem
import com.maverick.game.engine.world.container.SimpleGridWorldContainer
import com.maverick.game.engine.world.contacts.ContactRuleDispatcher
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.TestAtlas
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.blocks.WilyArenaPlatform
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss.Phase2ConstVals
import com.megaman.maverick.game.entities.projectiles.WilyCapsuleOrb
import com.megaman.maverick.game.entities.projectiles.WilyCapsuleOrb.WilyCapsuleOrbState
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.players.TestBodyPlayer
import com.megaman.maverick.game.players.WorldGravity
import com.megaman.maverick.game.state.GameMode
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.testTexture
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.world.collisions.MegaCollisionHandler
import com.megaman.maverick.game.world.contacts.MegaContactFilter
import com.megaman.maverick.game.world.contacts.megaContactRules
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.mockk.clearAllMocks
import io.mockk.every
import io.mockk.mockk
import kotlin.math.sqrt

private const val PX = ConstVals.PPM.toFloat()
private const val SIM_STEP = 1f / 150f
private const val MAX_FLIGHT = 7f

/** The arena of `wily_room` in tiles from its bottom left: min x, min y, width, height. */
private val ARENA_PLATFORMS = listOf(floatArrayOf(2f, 6f, 2f, 1f), floatArrayOf(12f, 6f, 2f, 1f))
private val ARENA_GROUNDS = listOf(
    floatArrayOf(-2f, -2f, 20f, 3f),
    floatArrayOf(0f, 1f, 1f, 2f),
    floatArrayOf(15f, 1f, 1f, 2f),
    floatArrayOf(4f, 1f, 2f, 1f),
    floatArrayOf(10f, 1f, 2f, 1f)
)
private val ARENA_WALLS = listOf(
    floatArrayOf(-2f, 1f, 2.25f, 13f),
    floatArrayOf(15.75f, 1f, 2.25f, 12f),
    floatArrayOf(6f, 13f, 4f, 0.75f)
)
private val STATIONS = listOf(Vector2(5.5f, 11f), Vector2(8f, 11.25f), Vector2(10.5f, 11f), Vector2(6.5f, 9.5f), Vector2(9.5f, 9.5f))

/** Mega Man's still places of the pass bar (feet center, tiles): the floor, the bumps, the corners, the walls, the platforms. */
private val STILL_SAMPLE = listOf(
    Vector2(0.75f, 3f), Vector2(1.75f, 1f), Vector2(3f, 1f), Vector2(5f, 2f), Vector2(7.75f, 1f), Vector2(8.25f, 1f),
    Vector2(9.25f, 1f), Vector2(11f, 2f), Vector2(13f, 1f), Vector2(15.25f, 3f), Vector2(0.75f, 6f),
    Vector2(0.75f, 11f), Vector2(15.25f, 5f), Vector2(15.25f, 9.5f), Vector2(1.75f, 7f), Vector2(3f, 7f),
    Vector2(13f, 7f), Vector2(14.25f, 7f)
)

private enum class OrbEnd { HIT, PLATFORM, OTHER }

class WilyCapsuleOrbSpotsTest : DescribeSpec({

    lateinit var engine: GameEngine
    lateinit var player: TestBodyPlayer
    lateinit var spots: WilyCapsuleOrbSpots
    val room = GameRectangle(
        x = 0f,
        y = 0f,
        width = 16f * PX,
        height = 14f * PX
    )
    val box = GameRectangle()

    fun spotProps(count: Int = ORB_SPOTS.size) = props().also { p ->
        for (i in 0 until count) {
            val spot = ORB_SPOTS[i]
            p.put(
                key = "orb_spot_${i + 1}",
                value = RectangleMapObject((spot.x - 0.5f) * PX, (spot.y - 0.5f) * PX, PX, PX)
            )
        }
    }

    fun groundRects() = Array<GameRectangle>().also { a ->
        for (g in ARENA_GROUNDS) a.add(GameRectangle(
            x = g[0] * PX,
            y = g[1] * PX,
            width = g[2] * PX,
            height = g[3] * PX
        ))
    }

    fun megamanBox(feet: Vector2) = box.set(
        x = (feet.x - 0.5f) * PX,
        y = feet.y * PX + 0.01f,
        width = PX,
        height = 1.5f * PX
    )

    fun pick(
        feet: Vector2,
        station: Vector2,
        velocity: Vector2 = Vector2(),
        leftFires: Boolean = true,
        rightFires: Boolean = true
    ): Int = spots.choose(
        capsule = Vector2(station.x * PX, station.y * PX),
        target = megamanBox(feet),
        velocity = velocity,
        room = room,
        leftFires = leftFires,
        rightFires = rightFires
    )

    fun verdicts(spot: Vector2, feet: Vector2): List<Int> {
        val volley = spots.plan(
            center = Vector2(spot.x * PX, spot.y * PX),
            room = room,
            out = WilyCapsuleOrbVolley()
        )
        val platforms = FloatArray(ARENA_PLATFORMS.size * 4)
        ARENA_PLATFORMS.forEachIndexed { i, p ->
            platforms[i * 4] = p[0] * PX
            platforms[i * 4 + 1] = p[1] * PX
            platforms[i * 4 + 2] = (p[0] + p[2]) * PX
            platforms[i * 4 + 3] = (p[1] + p[3]) * PX
        }
        val grounds = FloatArray(ARENA_GROUNDS.size * 4)
        ARENA_GROUNDS.forEachIndexed { i, g ->
            grounds[i * 4] = g[0] * PX
            grounds[i * 4 + 1] = g[1] * PX
            grounds[i * 4 + 2] = (g[0] + g[2]) * PX
            grounds[i * 4 + 3] = (g[1] + g[3]) * PX
        }
        return (0..1).map { side ->
            WilyCapsuleOrbSpots.verdict(
                from = volley.pauses[side],
                target = megamanBox(feet),
                platforms = platforms,
                platformCount = ARENA_PLATFORMS.size,
                grounds = grounds,
                groundCount = ARENA_GROUNDS.size
            )
        }
    }

    fun touches(center: Vector2, radius: Float, rect: GameRectangle): Boolean {
        val dx = center.x - center.x.coerceIn(rect.getX(), rect.getMaxX())
        val dy = center.y - center.y.coerceIn(rect.getY(), rect.getMaxY())
        return sqrt(dx * dx + dy * dy) < radius
    }

    /** Flies the real volley of [spot] at Mega Man held still at [feet]; how each orb ends. */
    fun flyVolley(spot: Vector2, feet: Vector2, launchSpeed: Float): List<OrbEnd> {
        player.body.setCenter(
            x = feet.x * PX,
            y = (feet.y + 0.75f) * PX + 0.01f
        )
        val volley = spots.plan(
            center = Vector2(spot.x * PX, spot.y * PX),
            room = room,
            out = WilyCapsuleOrbVolley()
        )
        val orbs = (0..1).map { side ->
            MegaEntityFactory.fetch(WilyCapsuleOrb::class)!!.also {
                it.spawn(
                    props(
                        ConstKeys.POSITION pairTo Vector2(volley.holes[side]),
                        ConstKeys.CULL_OUT_OF_BOUNDS pairTo false,
                        ConstKeys.TARGET pairTo Vector2(volley.pauses[side]),
                        ConstKeys.SPEED pairTo Phase2ConstVals.ORB_FLYOUT_SPEED * PX,
                        ConstKeys.DELAY pairTo volley.delays[side],
                        ConstKeys.PLAYER pairTo player,
                        "${ConstKeys.LAUNCH}_${ConstKeys.SPEED}" pairTo launchSpeed * PX,
                        ConstKeys.BOUNDS pairTo room,
                        WilyCapsuleOrb.STEERS_AROUND_PLATFORMS pairTo true
                    )
                )
            }
        }
        val ends = arrayOfNulls<OrbEnd>(2)
        val target = GameRectangle()
        var time = 0f
        while (ends.any { it == null } && time < MAX_FLIGHT) {
            player.body.setCenter(
                x = feet.x * PX,
                y = (feet.y + 0.75f) * PX + 0.01f
            )
            engine.update(SIM_STEP)
            GameObjectPools.performNextReclaim()
            time += SIM_STEP
            player.body.getBounds(target)
            for (side in 0..1) {
                if (ends[side] != null) continue
                val orb = orbs[side]
                val center = orb.body.getCenter(Vector2())
                if (orb.orbState != WilyCapsuleOrbState.EXPLODING) {
                    if (touches(
                        center = center,
                        radius = 0.5f * PX,
                        rect = target
                    )) {
                        ends[side] = OrbEnd.HIT
                        orb.pop()
                    }
                    continue
                }
                val nearPlatform = ARENA_PLATFORMS.any {
                    touches(
                        center = center,
                        radius = 0.5f * PX + 2f,
                        rect = GameRectangle(
                            x = it[0] * PX,
                            y = it[1] * PX,
                            width = it[2] * PX,
                            height = it[3] * PX
                        )
                    )
                }
                ends[side] = if (nearPlatform) OrbEnd.PLATFORM else OrbEnd.OTHER
            }
        }
        var settle = 0f
        while (settle < WilyCapsuleOrb.EXPLOSION_DURATION + 0.05f) {
            if (orbs.any { it.orbState != WilyCapsuleOrbState.EXPLODING && it.existenceState.liveAfterUpdate }) {
                orbs.forEach { it.pop() }
            }
            engine.update(SIM_STEP)
            GameObjectPools.performNextReclaim()
            settle += SIM_STEP
        }
        return ends.map { it ?: OrbEnd.OTHER }
    }

    beforeEach {
        val players = MegaPlayers()
        val gravity = WorldGravity(players)
        val worldContainer = SimpleGridWorldContainer(ConstVals.PPM)
        val worldSystem = WorldSystem(
            ppm = ConstVals.PPM,
            fixedStep = SIM_STEP,
            worldContainerSupplier = { worldContainer },
            contactListener = ContactRuleDispatcher(
                megaContactRules(
                    players = players,
                    gravity = gravity,
                    rules = GameMode.SINGLE.rules
                ) { _, _ -> false }
            ),
            collisionHandler = MegaCollisionHandler(),
            contactFilter = MegaContactFilter()
        )
        engine = GameEngine(Array<GameSystem>().apply {
            add(worldSystem)
            add(UpdatablesSystem())
        })
        val services = testServices(
            engine = engine,
            players = players,
            gravity = gravity,
            gameCamera = CameraView(
                OrthographicCamera().apply {
                    viewportWidth = 64f * PX
                    viewportHeight = 64f * PX
                }
            )
        )
        val texture = testTexture()
        val strip = AtlasRegion(texture, 0, 0, 720, 80)
        val flightStrip = AtlasRegion(texture, 0, 0, 256, 64)
        val atlas = TestAtlas { if (it == "${WilyCapsuleOrb.TAG}/flight") flightStrip else strip }
        every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
        MegaEntityFactory.init(services)

        player = TestBodyPlayer(services)
        player.body.physics.collisionOn = false
        players.register(
            slot = PlayerSlot(0),
            entity = player
        )
        engine.spawn(
            entity = player,
            spawnProps = props()
        )
        for (g in ARENA_GROUNDS + ARENA_WALLS) Block(services).spawn(
            props(ConstKeys.BOUNDS pairTo GameRectangle(
                x = g[0] * PX,
                y = g[1] * PX,
                width = g[2] * PX,
                height = g[3] * PX
            ))
        )
        for (p in ARENA_PLATFORMS) MegaEntityFactory.fetch(WilyArenaPlatform::class)!!.spawn(
            props(ConstKeys.BOUNDS pairTo GameRectangle(
                x = p[0] * PX,
                y = p[1] * PX,
                width = p[2] * PX,
                height = p[3] * PX
            ))
        )
        engine.update(SIM_STEP)

        spots = WilyCapsuleOrbSpots(
            flyoutX = Phase2ConstVals.CANNON_OFFSET_X + Phase2ConstVals.CAPSULE_ORB_FLYOUT_OFFSET_X,
            flyoutY = Phase2ConstVals.CANNON_OFFSET_Y + Phase2ConstVals.ORB_FLYOUT_OFFSET_Y,
            flyoutSpeed = Phase2ConstVals.ORB_FLYOUT_SPEED * PX,
            pauseDuration = Phase2ConstVals.ORB_PAUSE_DURATION
        )
        spots.load(
            spawnProps = spotProps(),
            groundBoxes = groundRects()
        )
    }

    afterEach {
        engine.reset()
        MegaEntityFactory.reset()
        clearAllMocks(answers = false)
    }

    describe("the spots") {
        it("are read in the order of their keys, as body centers") {
            spots.spots.size shouldBe ORB_SPOTS.size
            for (i in ORB_SPOTS.indices) spots.spots[i] shouldBe Vector2(ORB_SPOTS[i].x * PX, ORB_SPOTS[i].y * PX)
        }

        it("fail fast when the spawn props have none") {
            shouldThrow<IllegalStateException> {
                spots.load(
                    spawnProps = props(),
                    groundBoxes = groundRects()
                )
            }
        }
    }

    describe("the pick") {
        it("takes the spot whose orbs reach Mega Man clear of the platforms, when one exists") {
            val underPlatform = Vector2(3f, 1f)
            val onPlatform = Vector2(3f, 7f)
            for (station in STATIONS) {
                spots.reset()
                val low = pick(
                    feet = underPlatform,
                    station = station
                )
                withClue("under the platform, from $station") {
                    verdicts(
                        spot = ORB_SPOTS[low],
                        feet = underPlatform
                    ).none { it == WilyCapsuleOrbSpots.RISK } shouldBe true
                    verdicts(
                        spot = ORB_SPOTS[low],
                        feet = underPlatform
                    ).count { it == WilyCapsuleOrbSpots.SURE } shouldBeGreaterThan 0
                }
                spots.reset()
                val high = pick(
                    feet = onPlatform,
                    station = station
                )
                withClue("on the platform, from $station") {
                    verdicts(
                        spot = ORB_SPOTS[high],
                        feet = onPlatform
                    ).none { it == WilyCapsuleOrbSpots.RISK } shouldBe true
                    verdicts(
                        spot = ORB_SPOTS[high],
                        feet = onPlatform
                    ).count { it == WilyCapsuleOrbSpots.SURE } shouldBeGreaterThan 0
                }
            }
        }

        it("moves the old bad case, a volley from the left mid station at Mega Man under a platform, to a clear spot") {
            val underPlatform = Vector2(3.25f, 1f)
            val oldStation = STATIONS[3]
            verdicts(
                spot = oldStation,
                feet = underPlatform
            ) shouldBe List(2) { WilyCapsuleOrbSpots.RISK }
            flyVolley(
                spot = oldStation,
                feet = underPlatform,
                launchSpeed = Phase2ConstVals.CAPSULE_ORB_LAUNCH_SPEED
            ) shouldBe
                List(2) { OrbEnd.PLATFORM }

            val spot = ORB_SPOTS[pick(
                feet = underPlatform,
                station = oldStation
            )]
            verdicts(
                spot = spot,
                feet = underPlatform
            ).none { it == WilyCapsuleOrbSpots.RISK } shouldBe true
            val ends = flyVolley(
                spot = spot,
                feet = underPlatform,
                launchSpeed = Phase2ConstVals.CAPSULE_ORB_LAUNCH_SPEED
            )
            ends.contains(OrbEnd.HIT) shouldBe true
            ends.contains(OrbEnd.PLATFORM) shouldBe false
        }

        it("passes over a spot with a RISK orb, even one whose other orb flies straight in") {
            val floorRight = Vector2(13.75f, 1f)
            verdicts(
                spot = ORB_SPOTS[0],
                feet = floorRight
            ) shouldBe listOf(WilyCapsuleOrbSpots.SURE, WilyCapsuleOrbSpots.RISK)
            verdicts(
                spot = ORB_SPOTS[2],
                feet = floorRight
            ) shouldBe listOf(WilyCapsuleOrbSpots.SAFE, WilyCapsuleOrbSpots.SURE)
            spots.reset()
            pick(
                feet = floorRight,
                station = STATIONS[0]
            ) shouldBe 2
        }

        it("judges only the orbs of whole barrels: with the right barrel broken, the left orb's path alone counts") {
            val floorRight = Vector2(13.75f, 1f)
            spots.reset()
            val spot = pick(
                feet = floorRight,
                station = STATIONS[0],
                rightFires = false
            )
            verdicts(
                spot = ORB_SPOTS[spot],
                feet = floorRight
            )[0] shouldBe WilyCapsuleOrbSpots.SURE
            spots.reset()
            val mirrored = pick(
                feet = floorRight,
                station = STATIONS[0],
                leftFires = false
            )
            verdicts(
                spot = ORB_SPOTS[mirrored],
                feet = floorRight
            )[1] shouldBe WilyCapsuleOrbSpots.SURE
        }

        it("calls a blocked orb LIKELY only when the steer's detour is clear of the platforms and the ground") {
            val from = Vector2(4.5f * PX, 10f * PX)
            val platform = floatArrayOf(4f * PX, 6f * PX, 6f * PX, 7f * PX)
            val ground = floatArrayOf(1f * PX, 4f * PX, 9f * PX, 4.5f * PX)
            val target = megamanBox(Vector2(3f, 2f))
            WilyCapsuleOrbSpots.verdict(
                from = from,
                target = target,
                platforms = platform,
                platformCount = 1,
                grounds = ground,
                groundCount = 0
            ) shouldBe WilyCapsuleOrbSpots.LIKELY
            WilyCapsuleOrbSpots.verdict(
                from = from,
                target = target,
                platforms = platform,
                platformCount = 1,
                grounds = ground,
                groundCount = 1
            ) shouldBe WilyCapsuleOrbSpots.RISK
        }

        it("does not pick the same spot twice in a row when another one is as good") {
            val onPlatform = Vector2(13f, 7f)
            spots.reset()
            val first = pick(
                feet = onPlatform,
                station = STATIONS[1]
            )
            val second = pick(
                feet = onPlatform,
                station = STATIONS[1]
            )
            second shouldNotBe first
        }
    }

    describe("the volley from the picked spot at a still Mega Man") {
        for (hardMode in listOf(false, true)) {
            it("hits him with no orb crashing into a platform, at each place of the sample (hard=$hardMode)") {
                val launchSpeed = if (hardMode) Phase2ConstVals.CAPSULE_ORB_LAUNCH_SPEED_HARD
                else Phase2ConstVals.CAPSULE_ORB_LAUNCH_SPEED
                for (feet in STILL_SAMPLE) for (station in listOf(STATIONS[0], STATIONS[4])) {
                    spots.reset()
                    val spot = ORB_SPOTS[pick(
                        feet = feet,
                        station = station
                    )]
                    val ends = flyVolley(
                        spot = spot,
                        feet = feet,
                        launchSpeed = launchSpeed
                    )
                    withClue("Mega Man at $feet, capsule from $station, volley from $spot: $ends") {
                        ends.contains(OrbEnd.HIT) shouldBe true
                        ends.contains(OrbEnd.PLATFORM) shouldBe false
                    }
                }
            }
        }
    }

    describe("the hard-mode bottom orb's pause point") {
        it("stops short of the platform under the mouth, so that its flight out never touches it") {
            val radius = WilyCapsuleOrb.BALL_SIZE * PX / 2f
            val overPlatform = spots.bottomPause(
                mouth = Vector2(3f * PX, 10f * PX),
                distance = 6f * PX,
                out = Vector2()
            )
            overPlatform.x shouldBe 3f * PX
            overPlatform.y shouldBe (7f * PX + radius + WilyCapsuleOrbSpots.BOTTOM_PAUSE_MARGIN plusOrMinus 0.01f)
            val clear = spots.bottomPause(
                mouth = Vector2(8f * PX, 10f * PX),
                distance = 4f * PX,
                out = Vector2()
            )
            withClue("a clear path keeps its full length") { clear.y shouldBe (6f * PX plusOrMinus 0.01f) }
        }
    }
})
