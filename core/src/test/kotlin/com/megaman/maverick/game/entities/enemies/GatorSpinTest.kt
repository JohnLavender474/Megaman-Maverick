package com.megaman.maverick.game.entities.enemies

import com.maverick.game.engine.common.enums.Facing
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.enemies.Gator.GatorState
import com.megaman.maverick.game.entities.projectiles.Axe
import com.megaman.maverick.game.players.PlayerDamageNegotiator
import com.megaman.maverick.game.world.body.Receivers
import com.megaman.maverick.game.world.body.receiver
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe

private const val SPIN_SPEED = 9.2f
private const val SPIN_MUD_SPEED = 6.9f
private const val SPIN_BRAKE = 24f

class GatorSpinTest : DescribeSpec({

    lateinit var rig: MetRig

    beforeEach { rig = MetRig(cameraTiles = 200f) }

    afterEach { rig.dispose() }

    fun floor() = rig.solid(-60f, 0f, 120f, 1f)

    fun Gator.speedX() = body.physics.velocity.x / MET_PPM

    fun spin(gator: Gator, turns: Int? = null) {
        gator.forceState(GatorState.CURL)
        if (turns != null) gator.setField("spinTurnsLeft", turns)
        rig.ticksUntilState(gator, GatorState.SPIN, 1f) shouldBe true
    }

    describe("the shield") {

        it("keeps every damager off a curled or spinning gator, the axe too") {
            floor()
            rig.standPlayerAt(30f, 1f)
            val gator = rig.gator(0f, 1f)
            rig.tick()
            val axe = MegaEntityFactory.fetch(Axe::class)!!
            axe.owner = rig.player
            val bullet = rig.bullet(-10f, 10f)
            val charged = rig.chargedShot(true, -10f, 12f)
            withClue("awake and crawling") {
                gator.canBeDamagedBy(bullet) shouldBe true
                gator.canBeDamagedBy(axe) shouldBe true
            }
            gator.forceState(GatorState.CURL)
            gator.canBeDamagedBy(bullet) shouldBe false
            gator.canBeDamagedBy(charged) shouldBe false
            gator.canBeDamagedBy(axe) shouldBe false
            rig.ticksUntilState(gator, GatorState.SPIN, 1f) shouldBe true
            gator.canBeDamagedBy(bullet) shouldBe false
            gator.canBeDamagedBy(axe) shouldBe false
        }

        it("ends the spin at a full charged shot, and keeps damage off for 0.1 s after") {
            floor()
            rig.standPlayerAt(30f, 1f)
            val gator = rig.gator(0f, 1f)
            spin(gator)
            val half = rig.chargedShot(false, -10f, 12f)
            rig.engine.update(0f)
            val shield = gator.fixture("shieldFixture")
            shield.receiver(Receivers.HIT_BY_PROJECTILE)!!.invoke(half)
            gator.gatorState shouldBe GatorState.SPIN

            val full = rig.chargedShot(true, -10f, 12f)
            rig.engine.update(0f)
            shield.receiver(Receivers.HIT_BY_PROJECTILE)!!.invoke(full)
            gator.gatorState shouldBe GatorState.DIZZY
            gator.speedX() shouldBe 0f
            val bullet = rig.bullet(-10f, 10f)
            gator.canBeDamagedBy(bullet) shouldBe false
            repeat(5) { rig.tick() }
            gator.canBeDamagedBy(bullet) shouldBe false
            repeat(2) { rig.tick() }
            gator.canBeDamagedBy(bullet) shouldBe true
        }

        it("ends the spin at a thaw") {
            floor()
            rig.standPlayerAt(30f, 1f)
            val gator = rig.gator(0f, 1f)
            spin(gator)
            gator.frozen = true
            rig.ticksUntil(5f) { !gator.frozen } shouldBe true
            rig.tick()
            gator.gatorState shouldBe GatorState.DIZZY
        }

        it("deflects a shot that hits a curled gator, and its body does not destroy the shot") {
            floor()
            rig.standPlayerAt(-30f, 1f)
            val gator = rig.gator(0f, 1f)
            gator.forceState(GatorState.CURL)
            val bullet = rig.bullet(-3f, 1.6f)
            rig.ticksUntil(0.3f) { bullet.body.physics.velocity.x < 0f } shouldBe true
            bullet.existenceState.liveNow shouldBe true
            gator.gatorState shouldBe GatorState.CURL
        }

        it("lets its body destroy a shot when it is not shielded") {
            floor()
            rig.standPlayerAt(-30f, 1f)
            val gator = rig.gator(0f, 1f)
            gator.forceState(GatorState.DIZZY)
            gator.takeDamageFrom(rig.bullet(-20f, 20f))
            val bullet = rig.bullet(-3f, 1.5f)
            rig.ticksUntil(0.3f) { !bullet.existenceState.liveNow } shouldBe true
        }
    }

    describe("damage") {

        it("a dizzy gator takes 10 from a buster bullet, 5 otherwise") {
            floor()
            rig.standPlayerAt(30f, 1f)
            val dizzy = rig.gator(0f, 1f)
            val crawling = rig.gator(10f, 1f)
            dizzy.forceState(GatorState.DIZZY)
            val start = dizzy.getCurrentHealth()
            dizzy.takeDamageFrom(rig.bullet(-10f, 10f)) shouldBe true
            (start - dizzy.getCurrentHealth()) shouldBe 10
            crawling.takeDamageFrom(rig.bullet(-10f, 10f)) shouldBe true
            (start - crawling.getCurrentHealth()) shouldBe 5
        }

        it("does 4 to the player while it snaps, leaps, spins or bites, and 3 otherwise") {
            floor()
            rig.standPlayerAt(30f, 1f)
            val gator = rig.gator(0f, 1f)
            val negotiator = PlayerDamageNegotiator(rig.player)
            negotiator.get(gator) shouldBe 3
            for (state in GatorState.entries) {
                gator.setField("state", state)
                val expected = when (state) {
                    GatorState.SNAP, GatorState.LEAP, GatorState.SPIN, GatorState.BITE -> 4
                    else -> 3
                }
                withClue("$state") { negotiator.get(gator) shouldBe expected }
            }
        }

        it("does 4 in a bite only while the jaws are closing (0.35 s)") {
            floor()
            rig.standPlayerAt(30f, 1f)
            val gator = rig.gator(0f, 1f)
            gator.setField("state", GatorState.BITE)
            val timer = gator.field("stateTimer") as com.maverick.game.engine.common.time.Timer
            timer.resetDuration(0.6f)
            timer.update(0.34f)
            PlayerDamageNegotiator(rig.player).get(gator) shouldBe 4
            timer.update(0.02f)
            PlayerDamageNegotiator(rig.player).get(gator) shouldBe 3
        }
    }

    describe("a spin on land") {

        it("rolls at $SPIN_SPEED tiles/s toward the player and ends dizzy after 2 s") {
            floor()
            rig.block(-40f, 6f, 4f, 1f)
            rig.standPlayerAt(-38f, 7f)
            val gator = rig.gator(0f, 1f, facing = "right")
            spin(gator, turns = 0)
            rig.tick()
            gator.speedX() shouldBe (-SPIN_SPEED plusOrMinus 0.01f)
            gator.facing shouldBe Facing.LEFT
            rig.ticksInState(gator, GatorState.SPIN, 3f) shouldBe (2f plusOrMinus 2f * MET_DELTA)
            gator.gatorState shouldBe GatorState.DIZZY
        }

        it("bounces off a wall once with the bump sound, and ends dizzy at the next wall") {
            floor()
            rig.block(-3f, 1f, 1f, 6f)
            rig.block(3f, 1f, 1f, 6f)
            rig.standPlayerAt(30f, 1f)
            val gator = rig.gator(0f, 1f)
            spin(gator, turns = 0)
            rig.ticksUntil(1f) { gator.speedX() < 0f } shouldBe true
            soundsOf(gator, SoundAsset.SMB3_BUMP_SOUND) shouldBe 1
            gator.transitionKey shouldBe "spin_bump"
            gator.gatorState shouldBe GatorState.SPIN
            rig.ticksUntilState(gator, GatorState.DIZZY, 1.5f) shouldBe true
            soundsOf(gator, SoundAsset.SMB3_BUMP_SOUND) shouldBe 1
            gator.speedX() shouldBe 0f
        }

        it("bounces twice in hard mode") {
            rig.hardMode()
            floor()
            rig.block(-3f, 1f, 1f, 6f)
            rig.block(3f, 1f, 1f, 6f)
            rig.standPlayerAt(30f, 1f)
            val gator = rig.gator(0f, 1f)
            spin(gator, turns = 0)
            rig.ticksUntilState(gator, GatorState.DIZZY, 2f) shouldBe true
            soundsOf(gator, SoundAsset.SMB3_BUMP_SOUND) shouldBe 2
        }

        it("brakes at $SPIN_BRAKE tiles/s², turns once and spins back at full speed when the player gets 1.5 tiles behind; each turn restarts the 2 s timer") {
            floor()
            rig.standPlayerAt(4f, 1f)
            val gator = rig.gator(0f, 1f)
            spin(gator)
            gator.facing shouldBe Facing.RIGHT
            rig.ticksUntil(2f) { gator.facing == Facing.LEFT } shouldBe true
            val turn = rig.time
            (gator.tilesX() - 4f) shouldBe (1.5f plusOrMinus 0.2f)
            soundsOf(gator, SoundAsset.REV_SOUND) shouldBe 2
            gator.transitionKey shouldBe "spin_turn"
            val before = gator.speedX()
            rig.tick()
            (before - gator.speedX()) shouldBe (SPIN_BRAKE * MET_DELTA plusOrMinus 0.01f)
            rig.ticksUntil(1f) { gator.speedX() <= -SPIN_SPEED } shouldBe true
            (rig.time - turn) shouldBe (2f * SPIN_SPEED / SPIN_BRAKE plusOrMinus 2f * MET_DELTA)

            rig.ticksUntil(2.5f) { gator.gatorState != GatorState.SPIN }
            gator.facing shouldBe Facing.LEFT
            (rig.time - turn) shouldBe (2f plusOrMinus 2f * MET_DELTA)
            soundsOf(gator, SoundAsset.REV_SOUND) shouldBe 2
        }

        it("turns twice in hard mode") {
            rig.hardMode()
            floor()
            rig.standPlayerAt(4f, 1f)
            val gator = rig.gator(0f, 1f)
            spin(gator)
            rig.ticksUntilState(gator, GatorState.DIZZY, 8f) shouldBe true
            soundsOf(gator, SoundAsset.REV_SOUND) shouldBe 3
        }

        it("brakes to a stop near the camera edge and ends dizzy") {
            rig.camera.viewportWidth = 20f * MET_PPM
            rig.camera.viewportHeight = 20f * MET_PPM
            rig.lookAt(0f, 0f)
            floor()
            rig.standPlayerAt(-30f, 1f)
            val gator = rig.gator(0f, 1f, facing = "right")
            spin(gator, turns = 0)
            rig.ticksUntil(2f) { gator.transitionKey == "spin_stop" } shouldBe true
            (gator.body.getX() / MET_PPM + 10f) shouldBeLessThan 1.5f
            val before = gator.speedX()
            rig.tick()
            (gator.speedX() - before) shouldBe (SPIN_BRAKE * MET_DELTA plusOrMinus 0.01f)
            rig.ticksUntilState(gator, GatorState.DIZZY, 1f) shouldBe true
            gator.speedX() shouldBe 0f
            withClue("the wheel stops on screen") {
                gator.tilesX() shouldBeGreaterThan -10f
            }
        }

        it("goes dizzy at the edge, then crawls") {
            rig.camera.viewportWidth = 20f * MET_PPM
            rig.camera.viewportHeight = 20f * MET_PPM
            rig.lookAt(0f, 0f)
            floor()
            rig.standPlayerAt(-30f, 1f)
            val gator = rig.gator(0f, 1f, facing = "right")
            spin(gator, turns = 0)
            rig.ticksUntilState(gator, GatorState.DIZZY, 3f) shouldBe true
            rig.ticksUntilState(gator, GatorState.CRAWL, 2f) shouldBe true
            gator.facing shouldBe Facing.LEFT
        }
    }

    describe("a spin into mud") {

        fun mudRoom() {
            rig.solid(-30f, 0f, 30f, 1f)
            rig.solid(-30f, -3f, 60f, 1f)
            rig.mud(0f, -2f, 10f, 3f)
            rig.solid(10f, -2f, 10f, 3.5f)
        }

        it("becomes a torpedo at $SPIN_MUD_SPEED tiles/s") {
            mudRoom()
            rig.standPlayerAt(25f, 1.5f)
            val gator = rig.gator(-2f, 1f)
            spin(gator, turns = 0)
            rig.ticksUntil(1f) { gator.tilesX() > 3f } shouldBe true
            gator.speedX() shouldBe (SPIN_MUD_SPEED plusOrMinus 0.01f)
            gator.gatorState shouldBe GatorState.SPIN
        }

        it("hops out of the mud onto a low bank while spinning") {
            rig.solid(-30f, 0f, 30f, 1f)
            rig.solid(-30f, -3f, 60f, 1f)
            rig.mud(0f, -2f, 6f, 3f)
            rig.solid(6f, -2f, 20f, 4f)
            rig.standPlayerAt(12f, 2f)
            val gator = rig.gator(-2f, 1f)
            spin(gator, turns = 0)
            var maxX = gator.tilesX()
            var maxBottom = gator.body.getY() / MET_PPM
            val reachedBank = rig.ticksUntil(2f) {
                maxX = maxOf(maxX, gator.tilesX())
                maxBottom = maxOf(maxBottom, gator.body.getY() / MET_PPM)
                gator.tilesX() > 7f && gator.body.getY() / MET_PPM >= 1.99f
            }
            withClue("The wheel reached x=$maxX with a maximum bottom y=$maxBottom") {
                reachedBank shouldBe true
            }
            soundsOf(gator, SoundAsset.SMB3_BUMP_SOUND) shouldBe 0
        }

        it("does not hop onto a higher bank: it bounces and ends lurking") {
            rig.solid(-30f, 0f, 30f, 1f)
            rig.solid(-30f, -3f, 60f, 1f)
            rig.mud(0f, -2f, 9f, 3f)
            rig.solid(9f, -2f, 10f, 6f)
            rig.standPlayerAt(25f, 4f)
            val gator = rig.gator(-2f, 1f)
            spin(gator, turns = 0)
            rig.ticksUntil(1.8f) { gator.speedX() < 0f } shouldBe true
            soundsOf(gator, SoundAsset.SMB3_BUMP_SOUND) shouldBe 1
            rig.ticksUntilState(gator, GatorState.LURK, 2f) shouldBe true
        }

        it("does not turn at a player behind it, and does not stop at the camera edge") {
            rig.camera.viewportWidth = 20f * MET_PPM
            rig.camera.viewportHeight = 20f * MET_PPM
            rig.lookAt(0f, 0f)
            rig.solid(-30f, 0f, 30f, 1f)
            rig.solid(-30f, -3f, 60f, 1f)
            rig.mud(0f, -2f, 30f, 3f)
            rig.standPlayerAt(-1f, 1f)
            val gator = rig.gator(-2f, 1f)
            spin(gator)
            rig.ticksUntil(1.8f) { gator.tilesX() > 8f } shouldBe true
            gator.gatorState shouldBe GatorState.SPIN
            gator.facing shouldBe Facing.RIGHT
            gator.speedX() shouldBe (SPIN_MUD_SPEED plusOrMinus 0.01f)
            soundsOf(gator, SoundAsset.REV_SOUND) shouldBe 1
        }
    }

    describe("a lily pad") {

        fun dropOnPad(state: GatorState?): Float {
            rig.solid(-30f, -3f, 60f, 1f)
            rig.mud(-10f, -2f, 20f, 3f)
            rig.lilyPad(-1f, 1f)
            rig.standPlayerAt(25f, 1.5f)
            val gator = rig.gator(0f, 2.3f)
            if (state == GatorState.SPIN) {
                gator.setField("spinTurnsLeft", 0)
                gator.forceState(GatorState.SPIN)
            }
            gator.body.physics.velocity.set(0f, -5f * MET_PPM)
            var peak = -100f
            rig.ticksUntil(0.3f) {
                peak = maxOf(peak, gator.body.physics.velocity.y / MET_PPM)
                false
            }
            return peak
        }

        it("bounces a spinning gator") {
            dropOnPad(GatorState.SPIN) shouldBeGreaterThan 20f
        }

        it("does not bounce a crawling gator") {
            dropOnPad(null) shouldBeLessThan 5f
        }
    }
})
