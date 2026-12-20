package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.interfaces.IDirectional
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.random.GameRandom
import com.maverick.game.engine.common.random.SeededRandom
import com.maverick.game.engine.entities.EntityExistenceState
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.players.IPlayer
import com.maverick.game.engine.points.PointsSystem
import com.maverick.game.engine.systems.GameSystem
import com.maverick.game.engine.updatables.UpdatablesSystem
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.container.SimpleGridWorldContainer
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.enemies.Starkner.StarknerPhase
import com.megaman.maverick.game.entities.enemies.Starkner.StarknerState
import com.megaman.maverick.game.entities.enemies.starkner.StarknerMove
import com.megaman.maverick.game.entities.enemies.starkner.UnknownStarknerMoveException
import com.megaman.maverick.game.entities.enemies.starkner.collectStageMoves
import com.megaman.maverick.game.entities.enemies.starkner.parseStarknerMoves
import com.megaman.maverick.game.entities.enemies.starkner.pickNextStarknerMoveIndex
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.testServices
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.throwables.shouldThrowAny
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.util.Random

private const val STEP = 0.05f

class StarknerMoveTest : DescribeSpec({

    describe("parseStarknerMoves") {
        it("reads a comma list in any case, with spaces") {
            val out = ObjectSet<StarknerMove>()

            parseStarknerMoves(
                raw = "Swim, ORBIT,supernova",
                out = out
            )

            out.toSet() shouldBe setOf(StarknerMove.SWIM, StarknerMove.ORBIT, StarknerMove.SUPERNOVA)
        }

        it("fails on an unknown name") {
            shouldThrow<UnknownStarknerMoveException> {
                parseStarknerMoves(
                    raw = "swim,dash",
                    out = ObjectSet()
                )
            }
        }

        it("fails on an empty name") {
            shouldThrow<UnknownStarknerMoveException> {
                parseStarknerMoves(
                    raw = "swim,,orbit",
                    out = ObjectSet()
                )
            }
        }
    }

    describe("collectStageMoves") {
        it("keeps only the allowed moves of the stage") {
            val out = Array<StarknerMove>()

            collectStageMoves(
                stage = StarknerState.YELLOW,
                allowed = ObjectSet<StarknerMove>().apply {
                    add(StarknerMove.SWIM)
                    add(StarknerMove.TWINKLE)
                    add(StarknerMove.HOMING)
                },
                blocked = ObjectSet(),
                out = out
            )

            out.toList() shouldBe listOf(StarknerMove.TWINKLE, StarknerMove.HOMING)
        }

        it("uses all moves of the stage when none of them is allowed") {
            val out = Array<StarknerMove>()

            collectStageMoves(
                stage = StarknerState.RED,
                allowed = ObjectSet<StarknerMove>().apply { add(StarknerMove.SWIM) },
                blocked = ObjectSet(),
                out = out
            )

            out.toList() shouldBe listOf(StarknerMove.METEOR, StarknerMove.SUPERNOVA)
        }

        it("never collects a blocked move, also not when it falls back to all moves of the stage") {
            val out = Array<StarknerMove>()

            collectStageMoves(
                stage = StarknerState.RED,
                allowed = ObjectSet<StarknerMove>().apply { add(StarknerMove.METEOR) },
                blocked = ObjectSet<StarknerMove>().apply { add(StarknerMove.METEOR) },
                out = out
            )

            out.toList() shouldBe listOf(StarknerMove.SUPERNOVA)
        }
    }

    describe("pickNextStarknerMoveIndex") {
        it("skips the last move: a draw at or past it moves up by one") {
            val random = mockk<GameRandom>()
            every { random.nextInt(0, 1) } returnsMany listOf(0, 1)

            pickNextStarknerMoveIndex(
                random = random,
                count = 3,
                lastIndex = 1
            ) shouldBe 0
            pickNextStarknerMoveIndex(
                random = random,
                count = 3,
                lastIndex = 1
            ) shouldBe 2
        }

        it("never repeats the last move over many seeded picks, and reaches every other move") {
            val random = SeededRandom(Random(7L))
            val seen = HashSet<Int>()
            var last = -1

            repeat(300) {
                val next = pickNextStarknerMoveIndex(
                    random = random,
                    count = 3,
                    lastIndex = last
                )
                next shouldNotBe last
                seen.add(next)
                last = next
            }

            seen shouldBe setOf(0, 1, 2)
        }

        it("repeats the one move of a stage with one move, with no draw") {
            val random = mockk<GameRandom>()

            pickNextStarknerMoveIndex(
                random = random,
                count = 1,
                lastIndex = 0
            ) shouldBe 0
            verify(exactly = 0) { random.nextInt(any(), any()) }
        }
    }

    describe("the Starkner phases") {
        lateinit var engine: GameEngine
        lateinit var services: MegaServices
        val killer = mockk<IGameEntity>(relaxed = true)

        beforeEach {
            engine = GameEngine(Array<GameSystem>().apply {
                add(PointsSystem())
                add(UpdatablesSystem())
            })
            services = testServices(engine = engine, players = mockk<MegaPlayers>(relaxed = true))
            services.levelState.worldContainer = SimpleGridWorldContainer(ConstVals.PPM)
            val atlas = mockk<TextureAtlas>()
            every { atlas.findRegion(any()) } returns AtlasRegion(mockk<Texture>(relaxed = true), 0, 0, 64, 64)
            every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
            val target = mockk<IPlayer>(relaxed = true, moreInterfaces = arrayOf(IDirectional::class))
            every { (target as IDirectional).direction } returns Direction.UP
            every { target.getComponent(BodyComponent::class) } returns BodyComponent(Body(BodyType.ABSTRACT))
            every { target.existenceState } returns EntityExistenceState.LIVE
            every { services.players.targetFor(any()) } returns target
            MegaEntityFactory.init(services)
        }

        afterEach {
            engine.reset()
            MegaEntityFactory.reset()
        }

        fun spawn(extra: Properties = props()): Starkner {
            val starkner = Starkner(services)
            val spawnProps = props(
                ConstKeys.ID pairTo 301,
                ConstKeys.POSITION pairTo Vector2(),
                ConstKeys.STATE pairTo StarknerState.BLUE
            )
            spawnProps.putAll(extra)
            starkner.spawn(spawnProps) shouldBe true
            engine.update(0f)
            return starkner
        }

        fun nextStage(starkner: Starkner): Starkner {
            starkner.depleteHealth(killer)
            engine.update(0f)
            engine.update(0f)
            return MegaGameEntities.getOfTag(Starkner.TAG).single() as Starkner
        }

        fun runUntilTelegraph(starkner: Starkner) {
            var steps = 0
            while (starkner.phase != StarknerPhase.TELEGRAPH) {
                engine.update(STEP)
                steps++
                (steps < 1000) shouldBe true
            }
        }

        fun picksOver(starkner: Starkner, count: Int): List<StarknerMove> {
            val picks = ArrayList<StarknerMove>()
            repeat(count) {
                runUntilTelegraph(starkner)
                picks.add(starkner.move!!)
                engine.update(STEP)
                while (starkner.phase == StarknerPhase.TELEGRAPH) engine.update(STEP)
            }
            return picks
        }

        it("go idle, telegraph, move, recover, idle") {
            val starkner = spawn()
            val phases = ArrayList<StarknerPhase>()
            phases.add(starkner.phase)

            repeat(200) {
                engine.update(STEP)
                if (phases.last() != starkner.phase) phases.add(starkner.phase)
            }

            phases.take(5) shouldBe listOf(
                StarknerPhase.IDLE,
                StarknerPhase.TELEGRAPH,
                StarknerPhase.MOVE,
                StarknerPhase.RECOVER,
                StarknerPhase.IDLE
            )
        }

        it("hold the blue telegraph for 0.6 s") {
            val blue = spawn()
            runUntilTelegraph(blue)
            engine.update(0.55f)
            blue.phase shouldBe StarknerPhase.TELEGRAPH
            engine.update(0.1f)
            blue.phase shouldBe StarknerPhase.MOVE
        }

        it("hold the red telegraph for 0.8 s") {
            val red = spawn(props(ConstKeys.STATE pairTo StarknerState.RED))
            runUntilTelegraph(red)
            engine.update(0.75f)
            red.phase shouldBe StarknerPhase.TELEGRAPH
            engine.update(0.1f)
            red.phase shouldBe StarknerPhase.MOVE
        }

        it("pick from all moves of the stage when the map gives no moves, never twice in a row") {
            val starkner = spawn(props(ConstKeys.STATE pairTo StarknerState.YELLOW))

            val picks = picksOver(starkner, 12)

            picks.toSet() shouldBe setOf(StarknerMove.RICOCHET, StarknerMove.TWINKLE, StarknerMove.HOMING)
            for (i in 1 until picks.size) picks[i] shouldNotBe picks[i - 1]
        }

        it("pick only the allowed moves of each stage, and repeat a stage's one move") {
            val starkner = spawn(
                props(
                    ConstKeys.MOVES pairTo "swim,Ricochet",
                    ConstKeys.FLOOR pairTo RectangleMapObject(
                        -10f * ConstVals.PPM,
                        -3f * ConstVals.PPM,
                        20f * ConstVals.PPM,
                        ConstVals.PPM.toFloat()
                    )
                )
            )

            picksOver(starkner, 3) shouldBe List(3) { StarknerMove.SWIM }

            val yellow = nextStage(starkner)
            picksOver(yellow, 3) shouldBe List(3) { StarknerMove.RICOCHET }

            val red = nextStage(yellow)
            picksOver(red, 6).toSet() shouldBe setOf(StarknerMove.METEOR, StarknerMove.SUPERNOVA)
        }

        it("fail the spawn on an unknown move name") {
            val error = shouldThrowAny { spawn(props(ConstKeys.MOVES pairTo "swim,dash")) }

            generateSequence(error) { it.cause }.any { it is UnknownStarknerMoveException } shouldBe true
        }
    }
})
