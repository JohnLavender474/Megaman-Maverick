package com.megaman.maverick.game.entities.bosses.reactorman

import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.difficulty.DifficultyMode
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.bosses.ReactorMan
import com.megaman.maverick.game.entities.projectiles.ReactorShockwave
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.utils.extensions.getCenter
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldContainInOrder
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.mockk.mockk
import kotlin.math.abs

// The 6 dissipate frames of 0.05 s take 18 ticks; a few more for float drift
private const val DISSIPATE_TICKS = 24

class ReactorManSlamTest : DescribeSpec({

    lateinit var rig: ReactorManRig

    beforeEach { rig = ReactorManRig() }

    afterEach { rig.dispose() }

    fun shockwaves() = rig.spawned.filterIsInstance<ReactorShockwave>()

    fun runToSlam() {
        rig.random.moveRoll = 0.99f
        rig.startFight()
        rig.toPhase2()
        rig.ticksUntil(20f) { rig.animKey == "slam_crouch" } shouldBe true
    }

    fun runToImpact() {
        runToSlam()
        rig.ticksUntil(5f) { shockwaves().isNotEmpty() } shouldBe true
    }

    fun overlay(key: String): GameSprite = rig.boss.getComponent(SpritesComponent::class)!!.sprites[key]

    fun overlays() = listOf("slam_atoms", "slam_glow").map { overlay(it) }

    fun spawnWave(x: Float, speed: Float): ReactorShockwave {
        val wave = MegaEntityFactory.fetch(ReactorShockwave::class)!!
        wave.spawn(
            props(
                ConstKeys.POSITION pairTo Vector2(x, FLOOR),
                ConstKeys.TRAJECTORY pairTo Vector2(speed, 0f)
            )
        )
        rig.processSpawns()
        return wave
    }

    fun ReactorShockwave.hit(block: GameRectangle) = hitBlock(mockk(relaxed = true), mockk(relaxed = true), block)

    fun ReactorShockwave.sprite(): GameSprite {
        val component = getComponent(SpritesComponent::class)!!
        component.preProcess(STEP)
        return component.sprites[SpritesComponent.DEFAULT_KEY]
    }

    fun rightWall() = GameRectangle(RIGHT_WALL, FLOOR - T, 2f * T, 12f * T)

    fun leftWall() = GameRectangle(LEFT_WALL - 2f * T, FLOOR - T, 2f * T, 12f * T)

    describe("the meltdown slam") {
        it("crouches, charges and punches from a stand") {
            rig.random.moveRoll = 0.99f
            rig.startFight()
            rig.toPhase2()
            val frames = rig.record(20f) { frames ->
                val runs = ReactorManRig.runs(frames)
                runs.any { it.first == "slam_punch" } && runs.last().first != "slam_punch"
            }
            val runs = ReactorManRig.runs(frames)
            val keys = runs.map { it.first }
            keys shouldContainInOrder listOf("phase_flash", "stand_down", "slam_crouch", "slam_charge", "slam_punch")
            val crouch = keys.indexOf("slam_crouch")
            withClue("keys=$keys") {
                keys[crouch + 1] shouldBe "slam_charge"
                keys[crouch + 2] shouldBe "slam_punch"
            }
            withClue("the crouch, charge and punch durations") {
                runs[crouch].second.toFloat() shouldBe
                    (ReactorManRig.ticksOf(ReactorManTuning.SLAM_CROUCH_DUR) plusOrMinus 1f)
                runs[crouch + 1].second.toFloat() shouldBe
                    (ReactorManRig.ticksOf(ReactorManTuning.SLAM_CHARGE_DUR) plusOrMinus 1f)
                runs[crouch + 2].second.toFloat() shouldBe
                    (ReactorManRig.ticksOf(ReactorManTuning.SLAM_PUNCH_DUR) plusOrMinus 1f)
            }
        }

        it("does not leave the ground") {
            runToSlam()
            var slamTicks = 0
            rig.ticksUntil(3f, each = {
                if (rig.animKey!!.startsWith("slam_")) {
                    slamTicks++
                    rig.bossBody.getY() shouldBe (FLOOR plusOrMinus 0.01f)
                    rig.bossBody.physics.velocity.y shouldBe (0f plusOrMinus 0.01f * T)
                }
            }) { rig.animKey == "stand" || rig.animKey == "stand_down" } shouldBe true
            slamTicks shouldNotBe 0
        }

        it("sends no shockwave before the punch impact") {
            runToSlam()
            rig.ticksUntil(3f, each = {
                if (rig.animKey != "slam_punch") shockwaves().size shouldBe 0
            }) { rig.animKey == "slam_punch" } shouldBe true
            shockwaves().size shouldBe 0
            var ticks = 0
            rig.ticksUntil(1f, each = { ticks++ }) { shockwaves().isNotEmpty() } shouldBe true
            ticks.toFloat() shouldBe (ReactorManRig.ticksOf(ReactorManTuning.SLAM_PUNCH_IMPACT_TIME) plusOrMinus 1f)
            rig.animKey shouldBe "slam_punch"
        }

        it("sends one shockwave each way: forward from the fist, backward from his back foot") {
            runToImpact()
            val waves = shockwaves()
            waves.size shouldBe 2
            val speed = ReactorManTuning.NORMAL.shockwaveSpeed * T
            waves.map { it.body.physics.velocity.x }.sorted() shouldBe listOf(-speed, speed)
            val facing = rig.boss.facing.value.toFloat()
            val bossX = rig.bossBody.getCenter().x
            val artPixel = ReactorMan.SPRITE_SIZE * T / ReactorManTuning.ART_CELL_SIZE
            val fistReach = (ReactorManTuning.ART_CELL_SIZE / 2f - ReactorManTuning.SLAM_IMPACT_X) * artPixel
            waves.forEach { wave ->
                wave.body.getY() shouldBe (FLOOR plusOrMinus 0.01f)
                wave.body.physics.velocity.y shouldBe 0f
                val forward = wave.body.physics.velocity.x * facing > 0f
                val offset = (wave.body.getCenter().x - bossX) * (if (forward) facing else -facing)
                if (forward) offset shouldBe (fistReach plusOrMinus 0.01f)
                else offset shouldBe (rig.bossBody.getWidth() / 2f plusOrMinus 0.01f)
            }
        }

        it("sends no more shockwaves until the next slam") {
            runToImpact()
            rig.ticksUntil(3f) { rig.animKey == "stand" || rig.animKey == "stand_down" } shouldBe true
            shockwaves().size shouldBe 2
        }

        it("shakes the camera once at the impact") {
            runToSlam()
            var shakes = 0
            rig.services.events.addListener(object : IEventListener {
                override val eventKeyMask = objectSetOf<Any>(EventType.SHAKE_CAM)
                override fun onEvent(event: Event) {
                    shakes++
                }
            })
            rig.ticksUntil(3f) { shockwaves().isNotEmpty() } shouldBe true
            shakes shouldBe 1
            rig.ticksUntil(3f) { rig.animKey == "stand" || rig.animKey == "stand_down" } shouldBe true
            shakes shouldBe 1
        }

        it("sends shockwaves at 12 tiles per second in normal mode") {
            ReactorManTuning.NORMAL.shockwaveSpeed shouldBe 12f
            runToImpact()
            shockwaves().forEach { abs(it.body.physics.velocity.x) shouldBe 12f * T }
        }

        it("sends shockwaves at 15 tiles per second in hard mode") {
            ReactorManTuning.HARD.shockwaveSpeed shouldBe 15f
            rig.services.gameState.setDifficultyMode(DifficultyMode.HARD)
            runToImpact()
            shockwaves().size shouldBe 2
            shockwaves().forEach { abs(it.body.physics.velocity.x) shouldBe 15f * T }
        }

        it("shows the atoms and the glow over his fist only while he charges") {
            runToSlam()
            var shownTicks = 0
            rig.ticksUntil(3f, each = {
                val charging = rig.animKey == "slam_charge"
                overlays().forEach { sprite ->
                    withClue("key=${rig.animKey}") { sprite.hidden shouldBe !charging }
                }
                if (charging) {
                    shownTicks++
                    val artPixel = ReactorMan.SPRITE_SIZE * T / ReactorManTuning.ART_CELL_SIZE
                    val fistX = rig.bossBody.getCenter().x - rig.boss.facing.value *
                        (ReactorManTuning.SLAM_FIST_X - ReactorManTuning.ART_CELL_SIZE / 2f) * artPixel
                    val fistY = rig.bossBody.getY() +
                        (ReactorManTuning.ART_CELL_SIZE - ReactorManTuning.SLAM_FIST_Y) * artPixel
                    overlays().forEach { sprite ->
                        sprite.x + sprite.width / 2f shouldBe (fistX plusOrMinus 0.01f)
                        sprite.y + sprite.height / 2f shouldBe (fistY plusOrMinus 0.01f)
                    }
                }
            }) { rig.animKey == "stand" || rig.animKey == "stand_down" } shouldBe true
            shownTicks.toFloat() shouldBe (ReactorManRig.ticksOf(ReactorManTuning.SLAM_CHARGE_DUR) plusOrMinus 1f)
        }

        it("hides the atoms and the glow outside the slam") {
            rig.startFight()
            rig.ticksUntil(3f, each = { overlays().forEach { it.hidden shouldBe true } }) { false }
        }

        it("does not slam in phase 1") {
            rig.startFight()
            val frames = rig.record(20f) { frames ->
                ReactorManRig.runs(frames).any { it.first == "jump_throw_two" }
            }
            ReactorManRig.runs(frames).count { it.first.startsWith("slam_") } shouldBe 0
        }
    }

    describe("the shockwave") {
        it("runs along the floor with its art flipped to its direction") {
            val right = spawnWave(10f * T, 12f * T)
            right.sprite().rotation shouldBe 0f
            right.sprite().isFlipX shouldBe true
            val left = spawnWave(10f * T, -12f * T)
            left.sprite().rotation shouldBe 0f
            left.sprite().isFlipX shouldBe false
            left.body.getWidth() shouldBe ReactorShockwave.BODY_WIDTH * T
            left.body.getHeight() shouldBe ReactorShockwave.BODY_HEIGHT * T
        }

        it("climbs a right wall at the first block contact") {
            val wave = spawnWave(RIGHT_WALL - 0.5f * T, 12f * T)
            wave.hit(rightWall())
            wave.existenceState.liveAfterUpdate shouldBe true
            wave.body.physics.velocity.x shouldBe 0f
            wave.body.physics.velocity.y shouldBe 12f * T
            wave.body.getMaxX() shouldBe (RIGHT_WALL plusOrMinus 0.01f)
            wave.body.getY() shouldBe (FLOOR plusOrMinus 0.01f)
            wave.body.getWidth() shouldBe ReactorShockwave.BODY_HEIGHT * T
            wave.body.getHeight() shouldBe ReactorShockwave.BODY_WIDTH * T
            val sprite = wave.sprite()
            sprite.rotation shouldBe 90f
            sprite.isFlipX shouldBe true
            (sprite.x + sprite.width / 2f) shouldBe (RIGHT_WALL - sprite.width / 2f plusOrMinus 0.01f)
        }

        it("climbs a left wall at the first block contact") {
            val wave = spawnWave(LEFT_WALL + 0.5f * T, -12f * T)
            wave.hit(leftWall())
            wave.body.physics.velocity.x shouldBe 0f
            wave.body.physics.velocity.y shouldBe 12f * T
            wave.body.getX() shouldBe (LEFT_WALL plusOrMinus 0.01f)
            val sprite = wave.sprite()
            sprite.rotation shouldBe 270f
            sprite.isFlipX shouldBe false
        }

        it("ignores a block behind it") {
            val wave = spawnWave(RIGHT_WALL - 0.5f * T, -12f * T)
            wave.hit(rightWall())
            wave.existenceState.liveAfterUpdate shouldBe true
            wave.body.physics.velocity.x shouldBe -12f * T
            wave.body.physics.velocity.y shouldBe 0f
        }

        it("dissipates in place on the ceiling after it climbs, then breaks") {
            val wave = spawnWave(RIGHT_WALL - 0.5f * T, 12f * T)
            wave.hit(rightWall())
            wave.existenceState.liveAfterUpdate shouldBe true
            wave.hit(GameRectangle(LEFT_WALL, FLOOR + 10f * T, RIGHT_WALL - LEFT_WALL, T))
            wave.existenceState.liveAfterUpdate shouldBe true
            wave.body.physics.velocity shouldBe Vector2.Zero
            wave.body.fixtures[FixtureType.DAMAGER].first().isActive() shouldBe false
            val updatables = wave.getComponent(UpdatablesComponent::class)!!.updatables
            repeat(DISSIPATE_TICKS) { updatables.values().forEach { it.update(STEP) } }
            wave.existenceState.liveAfterUpdate shouldBe false
        }

        it("dissipates in place when it climbs out of the room top, then breaks") {
            rig.services.levelState.currentRoomSupplier = {
                RectangleMapObject(LEFT_WALL, FLOOR - T, RIGHT_WALL - LEFT_WALL, 6f * T)
            }
            val roomTop = FLOOR + 5f * T
            val wave = spawnWave(RIGHT_WALL - 0.5f * T, 12f * T)
            wave.hit(rightWall())
            val updatables = wave.getComponent(UpdatablesComponent::class)!!.updatables
            val damager = wave.body.fixtures[FixtureType.DAMAGER].first()

            wave.body.setY(roomTop - 0.1f * T)
            updatables.values().forEach { it.update(STEP) }
            withClue("below the room top it climbs on") {
                wave.body.physics.velocity.y shouldBe 12f * T
                damager.isActive() shouldBe true
            }

            wave.body.setY(roomTop)
            updatables.values().forEach { it.update(STEP) }
            wave.existenceState.liveAfterUpdate shouldBe true
            wave.body.physics.velocity shouldBe Vector2.Zero
            damager.isActive() shouldBe false
            repeat(DISSIPATE_TICKS) { updatables.values().forEach { it.update(STEP) } }
            wave.existenceState.liveAfterUpdate shouldBe false
        }

        it("starts again on the floor after a climb") {
            val wave = spawnWave(RIGHT_WALL - 0.5f * T, 12f * T)
            wave.hit(rightWall())
            wave.destroy()
            wave.onDestroy()
            val next = spawnWave(10f * T, -12f * T)
            next.body.getWidth() shouldBe ReactorShockwave.BODY_WIDTH * T
            next.body.physics.velocity.y shouldBe 0f
            next.sprite().rotation shouldBe 0f
        }
    }
})
