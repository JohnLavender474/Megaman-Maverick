package com.megaman.maverick.game.entities.enemies

import com.maverick.game.engine.entities.body
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.weather.StormPhase
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.isSensing
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe

private const val PLATFORM_X = 3f
private const val PLATFORM_TOP = 3f
private val FLOATING_PLATFORM = floatArrayOf(PLATFORM_X, PLATFORM_TOP - 0.5f, 3f, 0.5f)
private const val MET_X = PLATFORM_X - 0.9f
private const val BOTH_FEET_OVERHANG = 0.1f

class MetJumpCrouchTest : DescribeSpec({

    lateinit var room: EnemyStormRoom

    afterEach { room.dispose() }

    fun crouchingMet(crouchKey: String, vararg extra: Pair<String, Any>): Met {
        room = EnemyStormRoom(solids = listOf(STORM_FLOOR, FLOATING_PLATFORM))
        room.rig.placePlayer(PLATFORM_X + 2f, PLATFORM_TOP)
        val met = room.rig.met(MET_X, 1f, *extra)
        room.framesUntil(4f) { met.key() == crouchKey }
        return met
    }

    describe("a helmeted Met at the end of its crouch") {

        it("plans the jump again from where the gust pushed it, and lands with both feet on the platform with no tail push") {
            val met = crouchingMet("SnowJumpCrouch", ConstKeys.TYPE to "Snow")
            val crouchX = met.tiles().x
            room.spawnZone(STORM_FULL_GUST, 14f, ConstKeys.GUST to 0.47f)

            room.framesUntil(1f) { room.zone.phase == StormPhase.CALM }
            met.key() shouldBe "SnowJumpCrouch"
            room.zone.destroy()
            room.framesUntil(1f) { met.key() != "SnowJumpCrouch" }
            withClue("the gust pushed it away from the platform in the crouch, and ended before the jump") {
                met.tiles().x shouldBeLessThan crouchX - 0.4f
                room.zone.phase shouldBe StormPhase.CALM
            }
            met.key() shouldBe "SnowJump"

            room.framesUntil(2f) { met.body.isSensing(BodySense.FEET_ON_GROUND) && met.key() != "SnowJump" }
            met.body.getY() / MET_PPM shouldBe (PLATFORM_TOP plusOrMinus 0.05f)
            withClue("both feet on the platform: at most $BOTH_FEET_OVERHANG tile over its edge") {
                met.body.getX() / MET_PPM shouldBeGreaterThan PLATFORM_X - BOTH_FEET_OVERHANG
            }
        }

        it("runs again, with no jump, when no plan reaches the player any more") {
            val met = crouchingMet("JumpCrouch")
            room.rig.placePlayer(12f, 1f)

            room.framesUntil(1f) { met.key() != "JumpCrouch" }
            met.key() shouldBe "Run"
            val keys = ArrayList<String>()
            repeat(18) {
                room.frame()
                keys.add(met.key())
            }
            keys shouldNotContain "Jump"
            met.body.isSensing(BodySense.FEET_ON_GROUND) shouldBe true
        }
    }
})
