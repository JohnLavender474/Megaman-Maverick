package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.entities.body
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.projectiles.ArigockBall
import com.megaman.maverick.game.weather.STORM_SHOT_PUSH_SCALE
import com.megaman.maverick.game.weather.StormPhase
import com.megaman.maverick.game.world.push.PushComponent
import com.megaman.maverick.game.world.push.PushKind
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs

private const val WIND = 5.5f
private const val BALL_GRAVITY = 22.5f
private const val SPAWN_Y = 5f
private val SHELTER = floatArrayOf(-3f, 0f, 6f, 14f)

class ArigockBallStormTest : DescribeSpec({

    lateinit var room: EnemyStormRoom

    afterEach { room.dispose() }

    fun roomWithZone(offset: Float, gust: Float = 5f, lees: List<FloatArray> = emptyList()) {
        room = EnemyStormRoom(lees = lees)
        room.spawnZone(offset, 14f, ConstKeys.GUST to gust)
    }

    fun ball(x: Float = 0f, y: Float = SPAWN_Y, impulse: Vector2 = Vector2(2f, 0f)): ArigockBall {
        val ball = MegaEntityFactory.fetch(ArigockBall::class)!!
        ball.spawn(
            props(
                ConstKeys.POSITION pairTo Vector2(x * MET_PPM, y * MET_PPM),
                ConstKeys.IMPULSE pairTo impulse.cpy().scl(MET_PPM)
            )
        ) shouldBe true
        return ball
    }

    fun ArigockBall.velocityTiles() = body.physics.velocity.cpy().scl(1f / MET_PPM)

    fun ArigockBall.push() = getComponent(PushComponent::class)!!

    describe("a ball in the full gust") {

        it("rises at the wind speed, gravity off, carried downwind at the full wind") {
            roomWithZone(STORM_FULL_GUST)
            val ball = ball()
            room.frame()

            ball.body.physics.gravityOn shouldBe false
            ball.velocityTiles().x shouldBe (0f plusOrMinus 0.001f)
            ball.velocityTiles().y shouldBe (WIND plusOrMinus 0.01f)
            ball.push().scale(PushKind.STORM) * WIND shouldBe (WIND plusOrMinus 0.01f)
            room.frame()
            withClue("the next push is the full wind, to the left; the rise stays") {
                ball.push().pushVelocityX(PushKind.STORM) / MET_PPM shouldBe (-WIND plusOrMinus 0.01f)
                ball.velocityTiles().y shouldBe (WIND plusOrMinus 0.01f)
            }
            val startX = ball.body.getCenter(Vector2()).x
            room.frames(10)
            (ball.body.getCenter(Vector2()).x < startX) shouldBe true
        }

        it("falls under its own gravity with the speed of its last push when the gust ends; the push is off") {
            roomWithZone(STORM_FULL_GUST, gust = 1f)
            val ball = ball()
            room.framesUntil(1f) { room.zone.phase == StormPhase.CALM }
            room.framesUntil(0.1f) { ball.body.physics.gravityOn }

            ball.body.physics.gravity.y / MET_PPM shouldBe (-BALL_GRAVITY plusOrMinus 0.01f)
            ball.velocityTiles().x shouldBe (-WIND plusOrMinus 0.01f)
            ball.push().scale(PushKind.STORM) shouldBe 0f
        }
    }

    describe("a ball in the telegraph and the gust ramp") {

        it("keeps its arc and gravity, nudged sideways at the shot scale, until the push is full") {
            roomWithZone(STORM_GUST_START - 0.5f)
            val ball = ball(y = 10f, impulse = Vector2(2f, 8f))
            room.framesUntil(1f) { ball.push().pushVelocityX(PushKind.STORM) != 0f }

            room.framesUntil(1f) {
                val ramping = room.zone.phase != StormPhase.GUST || room.zone.timeInPhase < 0.25f
                if (ramping) withClue("phase ${room.zone.phase} at ${room.zone.timeInPhase} s") {
                    ball.body.physics.gravityOn shouldBe true
                    ball.push().scale(PushKind.STORM) shouldBe STORM_SHOT_PUSH_SCALE
                }
                !ramping
            }
            room.framesUntil(0.2f) { !ball.body.physics.gravityOn }
        }
    }

    describe("a ball out of the storm") {

        it("flies its arc under gravity with no wind flight") {
            roomWithZone(STORM_GUST_START - 3f)
            val ball = ball()
            room.frames(10)

            ball.body.physics.gravityOn shouldBe true
            ball.velocityTiles().x shouldBe (2f plusOrMinus 0.001f)
            (ball.velocityTiles().y < 0f) shouldBe true
            ball.push().scale(PushKind.STORM) shouldBe STORM_SHOT_PUSH_SCALE
        }

        it("flies its arc in the lee of a rock in the full gust") {
            roomWithZone(STORM_FULL_GUST, lees = listOf(SHELTER))
            val ball = ball(impulse = Vector2(0f, 0f))
            room.frames(10)

            ball.body.physics.gravityOn shouldBe true
            ball.velocityTiles().x shouldBe (0f plusOrMinus 0.001f)
            (ball.velocityTiles().y < 0f) shouldBe true
        }
    }

    describe("a pooled ball") {

        it("starts each spawn with no wind flight, gravity on and the shot scale") {
            roomWithZone(STORM_FULL_GUST)
            val ball = ball()
            room.frame()
            ball.body.physics.gravityOn shouldBe false
            room.frames(3)
            ball.destroy()
            room.frame()

            val again = ball(x = 28f, impulse = Vector2(0f, 2f))
            again shouldBeSameInstanceAs ball
            room.frame()
            again.body.physics.gravityOn shouldBe true
            again.push().scale(PushKind.STORM) shouldBe STORM_SHOT_PUSH_SCALE
            again.velocityTiles().x shouldBe (0f plusOrMinus 0.001f)
            again.velocityTiles().y shouldBe (2f plusOrMinus 0.5f)
        }
    }
})
