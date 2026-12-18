package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.common.enums.Facing
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.entities.contracts.EnemyDeathEffect
import com.megaman.maverick.game.entities.enemies.Gator.GatorState
import com.megaman.maverick.game.world.body.addContactWater
import com.megaman.maverick.game.world.body.removeContactWater
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe

private const val LURK_SPEED = 2.3f
private const val SWIM_SPEED = 3.5f
private const val BITE_SPEED = 9.2f
private const val LEAP_MAX_SPEED_X = 5.2f

class GatorMudTest : DescribeSpec({

    lateinit var rig: MetRig

    beforeEach { rig = MetRig(cameraTiles = 200f) }

    afterEach { rig.dispose() }

    fun Gator.speedX() = body.physics.velocity.x / MET_PPM

    fun Gator.topTiles() = body.getMaxY() / MET_PPM

    fun pond(bankTop: Float = 0.5f): com.megaman.maverick.game.entities.special.Mud {
        rig.solid(-40f, -4f, 80f, 1f)
        val mud = rig.mud(-20f, -3f, 40f, 3f)
        rig.solid(-40f, -3f, 20f, 3f + bankTop)
        rig.solid(20f, -3f, 20f, 3f + bankTop)
        return mud
    }

    fun playerInMud(mud: com.megaman.maverick.game.entities.special.Mud, x: Float) {
        rig.standPlayerAt(x, -3f)
        rig.playerBody.addContactWater(mud)
    }

    fun lurker(x: Float = 0f): Gator {
        val gator = rig.gator(x, -1.5f)
        rig.ticksUntilState(gator, GatorState.LURK, 1f) shouldBe true
        return gator
    }

    describe("a lurking gator") {

        it("holds its top 0.375 tiles over the mud surface and moves toward the player at $LURK_SPEED tiles/s") {
            pond()
            rig.standPlayerAt(-35f, 0.5f)
            val gator = lurker()
            rig.ticks(1f)
            gator.topTiles() shouldBe (0.375f plusOrMinus 0.02f)
            gator.facing shouldBe Facing.LEFT
            gator.speedX() shouldBe (-LURK_SPEED plusOrMinus 0.01f)
        }

        it("stops at a higher wall") {
            pond(bankTop = 1.25f)
            rig.standPlayerAt(-35f, 1.25f)
            val gator = lurker(-15f)
            rig.ticks(3f)
            gator.gatorState shouldBe GatorState.LURK
            gator.speedX() shouldBe 0f
            gator.body.getX() / MET_PPM shouldBe (-20f plusOrMinus 0.1f)
        }

        it("climbs onto a bank one tile above the mud") {
            pond(bankTop = 1f)
            rig.standPlayerAt(25f, 1f)
            val gator = lurker(17f)
            rig.ticksUntil(4f) {
                gator.tilesX() > 21f && gator.body.getY() / MET_PPM >= 0.99f
            } shouldBe true
        }

    }

    describe("the dive, swim and bite") {

        it("dives, swims at $SWIM_SPEED tiles/s at least 0.5 tiles under the surface, bites and rises; the next dive waits 1.5 s") {
            val mud = pond()
            playerInMud(mud, 6f)
            val gator = lurker()
            rig.ticksUntilState(gator, GatorState.DIVE, 0.5f) shouldBe true
            rig.ticksInState(gator, GatorState.DIVE, 1f) shouldBe (0.4f plusOrMinus 1.5f * MET_DELTA)
            gator.gatorState shouldBe GatorState.SWIM
            var maxTop = -100f
            var maxSpeed = 0f
            rig.ticksUntil(3f) {
                if (gator.gatorState != GatorState.SWIM) return@ticksUntil true
                maxTop = maxOf(maxTop, gator.topTiles())
                maxSpeed = maxOf(maxSpeed, gator.body.physics.velocity.len() / MET_PPM)
                false
            } shouldBe true
            maxSpeed shouldBe (SWIM_SPEED plusOrMinus 0.01f)
            maxTop shouldBeLessThanOrEqual -0.5f + 0.01f
            gator.gatorState shouldBe GatorState.BITE

            val bite = rig.time
            rig.tick()
            (gator.body.physics.velocity.len() / MET_PPM) shouldBe (BITE_SPEED plusOrMinus 0.01f)
            rig.ticksUntil(0.5f) { gator.body.physics.velocity.isZero } shouldBe true
            withClue("the lunge ends at the first frame after 0.175 s") {
                (rig.time - bite) shouldBe (0.175f + 0.5f * MET_DELTA plusOrMinus 0.5f * MET_DELTA)
            }
            soundsOf(gator, SoundAsset.GATOR_CHOMP_MUD_SOUND) shouldBe 1
            rig.ticksUntilState(gator, GatorState.LURK, 1f) shouldBe true
            (rig.time - bite) shouldBe (0.6f plusOrMinus 2f * MET_DELTA)

            val rise = rig.time
            rig.ticksUntilState(gator, GatorState.DIVE, 3f) shouldBe true
            (rig.time - rise) shouldBe (1.5f plusOrMinus 2f * MET_DELTA)
            soundsOf(gator, SoundAsset.CHOMP_SOUND) shouldBe 0
            soundsOf(gator, SoundAsset.SMB3_JUMP_SOUND) shouldBe 0
        }

        it("swims at most 3 s, then rises") {
            val mud = pond()
            val gator = lurker()
            fun keepAway() = playerInMud(mud, gator.tilesX() + 6f * (if (gator.tilesX() < 0f) 1f else -1f))
            keepAway()
            rig.ticksUntilState(gator, GatorState.SWIM, 1f) shouldBe true
            val start = rig.time
            rig.ticksUntil(4f) {
                keepAway()
                gator.gatorState != GatorState.SWIM
            } shouldBe true
            (rig.time - start) shouldBe (3f plusOrMinus 2f * MET_DELTA)
            gator.gatorState shouldBe GatorState.LURK
        }

        it("rises when the player leaves the mud") {
            val mud = pond()
            playerInMud(mud, 10f)
            val gator = lurker()
            rig.ticksUntilState(gator, GatorState.SWIM, 1f) shouldBe true
            rig.playerBody.removeContactWater(mud)
            rig.standPlayerAt(-35f, 0.5f)
            rig.ticks(2f * MET_DELTA)
            gator.gatorState shouldBe GatorState.LURK
        }
    }

    describe("the leap") {

        fun pillarPond(feet: Float, x: Float) {
            pond()
            rig.solid(x - 0.5f, -3f, 1f, 3f + feet)
            rig.standPlayerAt(x, feet)
        }

        fun measureLeapRise(gator: Gator): Float {
            val takeoffY = gator.body.getY()
            var apexY = takeoffY
            rig.ticksUntil(2f) {
                apexY = maxOf(apexY, gator.body.getY())
                gator.body.physics.velocity.y <= 0f
            } shouldBe true
            return (apexY - takeoffY) / MET_PPM
        }

        it("submerges 0.5 s, then leaps toward a player above the mud with the leap sound, and the chomp when the jaws close") {
            pillarPond(feet = 1.5f, x = 3.5f)
            val gator = lurker()
            rig.ticksUntilState(gator, GatorState.SUBMERGE, 1f) shouldBe true
            rig.ticksInState(gator, GatorState.SUBMERGE, 1f) shouldBe (0.5f plusOrMinus 1.5f * MET_DELTA)
            gator.gatorState shouldBe GatorState.LEAP
            soundsOf(gator, SoundAsset.GATOR_LEAP_MUD_SOUND) shouldBe 1
            gator.speedX() shouldBeGreaterThan 0f
            gator.facing shouldBe Facing.RIGHT
            rig.ticksUntil(0.5f) { soundsOf(gator, SoundAsset.GATOR_CHOMP_SOUND) == 1 } shouldBe true
            soundsOf(gator, SoundAsset.CHOMP_SOUND) shouldBe 0
            soundsOf(gator, SoundAsset.SMB3_JUMP_SOUND) shouldBe 0
        }

        it("leaps at most $LEAP_MAX_SPEED_X tiles/s sideways") {
            pillarPond(feet = 1.5f, x = 5f)
            val gator = lurker(-1f)
            rig.ticksUntilState(gator, GatorState.LEAP, 3f) shouldBe true
            gator.speedX() shouldBe (LEAP_MAX_SPEED_X plusOrMinus 0.01f)
        }

        it("aims its leap above the player's feet and waits a second after returning to the mud") {
            pond()
            rig.playerBody.physics.gravityOn = false
            rig.standPlayerAt(3f, 1.5f)
            val gator = lurker()
            val leapSound = SoundAsset.GATOR_LEAP_MUD_SOUND
            rig.ticksUntil(2f) { soundsOf(gator, leapSound) == 1 } shouldBe true
            measureLeapRise(gator) shouldBe (2.875f plusOrMinus 0.15f)

            rig.ticksUntil(2f) { gator.topTiles() <= 0.4f } shouldBe true
            val landing = rig.time
            rig.ticksUntil(2f) { soundsOf(gator, leapSound) == 2 } shouldBe true
            val cooldownAndSubmerge = rig.time - landing
            cooldownAndSubmerge shouldBe (1.5f plusOrMinus 0.12f)
        }

        it("uses the minimum leap height when the player's feet are level with the mud") {
            pond()
            rig.playerBody.physics.gravityOn = false
            rig.standPlayerAt(3f, 0f)
            val gator = lurker()
            rig.ticksUntil(2f) { soundsOf(gator, SoundAsset.GATOR_LEAP_MUD_SOUND) == 1 } shouldBe true
            measureLeapRise(gator) shouldBe (1.5f plusOrMinus 0.05f)
        }

        it("caps the leap height if the player rises during the windup") {
            pond()
            rig.playerBody.physics.gravityOn = false
            rig.standPlayerAt(3f, 2f)
            val gator = lurker()
            rig.ticksUntilState(gator, GatorState.SUBMERGE, 1f) shouldBe true
            rig.standPlayerAt(3f, 5f)
            rig.ticksUntil(1f) { soundsOf(gator, SoundAsset.GATOR_LEAP_MUD_SOUND) == 1 } shouldBe true
            measureLeapRise(gator) shouldBe (4.875f plusOrMinus 0.1f)
        }

        it("does not leap at a player higher than 3.5 tiles over the mud, or more than 3 tiles away") {
            pillarPond(feet = 3.75f, x = 3f)
            val gator = lurker()
            rig.ticks(1.5f)
            gator.gatorState shouldBe GatorState.LURK
        }

        it("does not leap at a player on a bank more than 1 tile past its edge; it lurks to the bank and starts to climb out") {
            pond()
            rig.standPlayerAt(22.3f, 0.5f)
            val gator = lurker(17f)
            val seen = ArrayList<GatorState>()
            rig.ticksUntil(3f) {
                seen.add(gator.gatorState)
                gator.gatorState == GatorState.CLIMB_OUT
            } shouldBe true
            withClue("$seen") { seen.contains(GatorState.SUBMERGE) shouldBe false }
        }

        it("starts the leap only within 3 tiles of the player") {
            pillarPond(feet = 1.5f, x = 9f)
            val gator = lurker()
            rig.ticksUntilState(gator, GatorState.SUBMERGE, 4f) shouldBe true
            val gap = (rig.playerBody.getX() - gator.body.getMaxX()) / MET_PPM
            gap shouldBeLessThanOrEqual 3f
            gap shouldBeGreaterThan 2.8f
        }

        it("leaps at a player on a bank within 1 tile of its edge") {
            pond()
            rig.standPlayerAt(20.8f, 0.5f)
            val gator = lurker(17f)
            rig.ticksUntilState(gator, GatorState.SUBMERGE, 1f) shouldBe true
        }

        it("leaps at a player on a sinking log: a log is no bank") {
            pond()
            rig.sinkingLog(3f, 0.25f, width = 6f)
            val gator = lurker()
            rig.standPlayerAt(3.5f, 0.3f)
            rig.ticksUntilState(gator, GatorState.SUBMERGE, 0.3f) shouldBe true
        }
    }

    describe("a sleeping gator on a sinking log") {

        it("sinks the log and becomes a snoring lurker in the mud") {
            pond()
            val log = rig.sinkingLog(-1.5f, 0.25f)
            val rest = log.body.getMaxY()
            rig.standPlayerAt(-35f, 0.5f)
            val gator = rig.gator(0f, 0.3f, asleep = true)
            rig.ticksUntilState(gator, GatorState.LURK_SLEEP, 4f) shouldBe true
            (rest - log.body.getMaxY()) / MET_PPM shouldBeGreaterThan 0.2f
            gator.getComponent(com.maverick.game.engine.drawables.sprites.SpritesComponent::class)!!.preProcess(0f)
            gator.sprites["overhead"]!!.hidden shouldBe false
        }
    }

    describe("a gator that dies") {

        fun deathEffects(gator: Gator): ObjectSet<EnemyDeathEffect> {
            val out = ObjectSet<EnemyDeathEffect>()
            val method = Gator::class.java.getDeclaredMethod("collectDeathEffects", ObjectSet::class.java)
            method.isAccessible = true
            method.invoke(gator, out)
            return out
        }

        it("drops no item in the mud, and can drop one out of it") {
            pond()
            rig.standPlayerAt(-35f, 0.5f)
            val lurking = lurker()
            deathEffects(lurking).contains(EnemyDeathEffect.DROP_ITEM) shouldBe false
            val falling = rig.gator(0f, 30f)
            rig.tick()
            deathEffects(falling).contains(EnemyDeathEffect.DROP_ITEM) shouldBe true
        }
    }
})
