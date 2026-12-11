package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.body
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.projectiles.Needle
import com.megaman.maverick.game.entities.projectiles.NeedleDrawDirection
import com.megaman.maverick.game.weather.StormPhase
import com.megaman.maverick.game.world.push.PushComponent
import com.megaman.maverick.game.world.push.PushKind
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import kotlin.math.cos
import kotlin.math.sin

private const val WIND = 5.5f
private const val AIM_SPEED = 2f
private const val FALL_GRAVITY = 15f
private const val SPIN_STEP = 45f
private const val SPRITE_ANGLE_OFFSET = 270f
private const val SPAWN_Y = 5f

class NeedleWindFlightTest : DescribeSpec({

    lateinit var room: EnemyStormRoom

    afterEach { room.dispose() }

    fun roomWithZone(offset: Float, gust: Float = 5f, vararg angleFractions: Float) {
        room = EnemyStormRoom(angleFractions = if (angleFractions.isEmpty()) floatArrayOf(0.5f) else angleFractions)
        room.spawnZone(offset, 14f, ConstKeys.GUST to gust)
    }

    fun needle(x: Float = 0f, aim: Vector2 = Vector2(AIM_SPEED, 0f), gravity: Float? = null): Needle {
        val needle = MegaEntityFactory.fetch(Needle::class)!!
        val spawnProps = props(
            ConstKeys.POSITION pairTo Vector2(x * MET_PPM, SPAWN_Y * MET_PPM),
            ConstKeys.IMPULSE pairTo aim.cpy().scl(MET_PPM)
        )
        if (gravity != null) spawnProps.put(ConstKeys.GRAVITY, gravity * MET_PPM)
        needle.spawn(spawnProps) shouldBe true
        return needle
    }

    fun Needle.velocityTiles() = body.physics.velocity.cpy().scl(1f / MET_PPM)

    fun Needle.push() = getComponent(PushComponent::class)!!

    fun Needle.drawn(): Pair<Boolean, Float> {
        getComponent(SpritesComponent::class)!!.preProcess(0f)
        val sprite = sprites[SpritesComponent.DEFAULT_KEY]
        return sprite.isFlipX to sprite.rotation
    }

    fun expectedDraw(spriteAngle: Float): Pair<Boolean, Float> {
        val direction = NeedleDrawDirection()
        direction.set(spriteAngle)
        return direction.flipX to direction.rotation
    }

    describe("a needle in the full gust") {

        listOf(0.5f to 0f, 0f to -6f, 1f to 6f).forEach { (fraction, tilt) ->
            it("rises at $WIND tiles/s with the $WIND tiles/s push, both turned $tilt degrees, gravity off") {
                roomWithZone(STORM_FULL_GUST, angleFractions = floatArrayOf(fraction))
                val needle = needle()
                room.frame()

                val radians = Math.toRadians(tilt.toDouble())
                val pushX = WIND * cos(radians).toFloat() - WIND * sin(radians).toFloat()
                val riseY = WIND * sin(radians).toFloat() + WIND * cos(radians).toFloat()
                needle.body.physics.gravityOn shouldBe false
                needle.velocityTiles().x shouldBe (0f plusOrMinus 0.001f)
                needle.velocityTiles().y shouldBe (riseY plusOrMinus 0.01f)
                needle.push().scale(PushKind.STORM) * WIND shouldBe (pushX plusOrMinus 0.01f)
                room.frame()
                withClue("the next push takes the tilted scale; the rise stays") {
                    needle.push().pushVelocityX(PushKind.STORM) / MET_PPM shouldBe (-pushX plusOrMinus 0.01f)
                    needle.velocityTiles().y shouldBe (riseY plusOrMinus 0.01f)
                }
            }
        }

        it("spins one 45-degree step per 0.025 s in the wind's direction from its aimed angle") {
            roomWithZone(STORM_FULL_GUST)
            val needle = needle()
            room.frame()
            needle.body.physics.gravityOn shouldBe false

            var frames = 0
            listOf(1 to 0, 2 to 1, 4 to 2, 5 to 3, 7 to 4, 10 to 6).forEach { (after, steps) ->
                room.frames(after - frames)
                frames = after
                val (flipX, rotation) = expectedDraw(SPRITE_ANGLE_OFFSET + steps * SPIN_STEP)
                withClue("$after frames after the rise starts: $steps steps") {
                    val drawn = needle.drawn()
                    drawn.first shouldBe flipX
                    drawn.second shouldBe (rotation plusOrMinus 0.001f)
                }
            }
        }

        it("falls at 15 tiles/s2 with the speed of its last push when the gust ends; the push is off") {
            roomWithZone(STORM_FULL_GUST, gust = 1f)
            val needle = needle()
            room.framesUntil(1f) { room.zone.phase == StormPhase.CALM }
            room.framesUntil(0.1f) { needle.body.physics.gravityOn }

            needle.body.physics.gravityOn shouldBe true
            needle.body.physics.gravity.y / MET_PPM shouldBe (-FALL_GRAVITY plusOrMinus 0.01f)
            needle.velocityTiles().x shouldBe (-WIND plusOrMinus 0.01f)
            needle.push().scale(PushKind.STORM) shouldBe 0f
            withClue("it follows its velocity again") {
                val (flipX, rotation) = expectedDraw(needle.body.physics.velocity.angleDeg() + SPRITE_ANGLE_OFFSET)
                needle.drawn().first shouldBe flipX
                needle.drawn().second shouldBe (rotation plusOrMinus 0.001f)
            }
        }

        it("keeps a stronger spawn gravity when it falls") {
            roomWithZone(STORM_FULL_GUST, gust = 1f)
            val needle = needle(gravity = -30f)
            room.frame()
            needle.body.physics.gravityOn shouldBe false
            room.framesUntil(1f) { room.zone.phase == StormPhase.CALM }
            room.framesUntil(0.1f) { needle.body.physics.gravityOn }

            needle.body.physics.gravityOn shouldBe true
            needle.body.physics.gravity.y / MET_PPM shouldBe (-30f plusOrMinus 0.01f)
        }
    }

    describe("a needle in the telegraph and the gust ramp") {

        it("keeps its aimed path, nudged sideways at the full needle scale, until the push is full") {
            roomWithZone(STORM_GUST_START - 0.5f)
            val needle = needle(aim = Vector2(AIM_SPEED, 1f))
            room.framesUntil(1f) { needle.push().pushVelocityX(PushKind.STORM) != 0f }

            withClue("telegraph: half the wind at scale 1") {
                needle.push().pushVelocityX(PushKind.STORM) / MET_PPM shouldBe (-WIND / 2f plusOrMinus 0.01f)
            }
            room.framesUntil(1f) {
                val ramping = room.zone.phase != StormPhase.GUST || room.zone.timeInPhase < 0.25f
                if (ramping) withClue("phase ${room.zone.phase} at ${room.zone.timeInPhase} s") {
                    needle.velocityTiles().x shouldBe (AIM_SPEED plusOrMinus 0.001f)
                    needle.velocityTiles().y shouldBe (1f plusOrMinus 0.001f)
                    needle.body.physics.gravityOn shouldBe true
                    needle.push().scale(PushKind.STORM) shouldBe 1f
                }
                !ramping
            }
            room.framesUntil(0.2f) { !needle.body.physics.gravityOn }
        }
    }

    describe("a pooled needle") {

        it("starts each spawn with no wind flight, gravity on and storm scale 1") {
            roomWithZone(STORM_FULL_GUST)
            val needle = needle()
            room.frame()
            needle.body.physics.gravityOn shouldBe false
            room.frames(3)
            needle.destroy()
            room.frame()

            val again = needle(x = 28f, aim = Vector2(0f, AIM_SPEED))
            again shouldBeSameInstanceAs needle
            room.frame()
            again.body.physics.gravityOn shouldBe true
            again.velocityTiles().x shouldBe (0f plusOrMinus 0.001f)
            again.velocityTiles().y shouldBe (AIM_SPEED plusOrMinus 0.001f)
            again.push().scale(PushKind.STORM) shouldBe 1f
            val (flipX, rotation) = expectedDraw(90f + SPRITE_ANGLE_OFFSET)
            again.drawn().first shouldBe flipX
            again.drawn().second shouldBe (rotation plusOrMinus 0.001f)
            (again.body.getCenter(Vector2()).x / MET_PPM - 28f) shouldBeLessThan 0.01f
        }
    }
})
