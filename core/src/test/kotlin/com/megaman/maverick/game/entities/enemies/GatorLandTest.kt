package com.megaman.maverick.game.entities.enemies

import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.entities.enemies.Gator.GatorState
import com.megaman.maverick.game.players.PlayerBuster
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe

private const val CRAWL_SPEED = 2.9f
private const val CRAWL_SPEED_HARD = 3.45f
private const val RUSH_SPEED = 7f
private const val RUSH_SPEED_HARD = 8f
private const val SNAP_SPEED = 9.6f

class GatorLandTest : DescribeSpec({

    lateinit var rig: MetRig

    beforeEach { rig = MetRig(cameraTiles = 200f) }

    afterEach { rig.dispose() }

    fun floor() = rig.solid(-60f, 0f, 120f, 1f)

    fun Gator.speedX() = body.physics.velocity.x / MET_PPM

    fun startShooting() {
        val field = PlayerBuster::class.java.getDeclaredField("poseTimer")
        field.isAccessible = true
        (field.get(rig.player.buster) as Timer).reset()
    }

    describe("a sleeping gator") {

        it("sleeps while the player is outside its 4-tile wake circle, and startles when the player enters it") {
            floor()
            rig.standPlayerAt(-4.75f, 1f)
            val gator = rig.gator(0f, 1f, asleep = true, facing = "right")
            rig.ticks(1f)
            gator.gatorState shouldBe GatorState.SLEEP

            rig.standPlayerAt(-4f, 1f)
            rig.ticksUntilState(gator, GatorState.STARTLE, 0.2f) shouldBe true
        }

        it("reads the wake_radius property") {
            floor()
            rig.standPlayerAt(-3f, 1f)
            val gator = rig.gator(0f, 1f, asleep = true, "right", "wake_radius" to 2f)
            rig.ticks(1f)
            gator.gatorState shouldBe GatorState.SLEEP
            rig.standPlayerAt(-2f, 1f)
            rig.ticksUntilState(gator, GatorState.STARTLE, 0.2f) shouldBe true
        }

        it("wakes when the player shoots toward it within 8 tiles, and not from farther") {
            floor()
            rig.player.facing = Facing.RIGHT
            rig.standPlayerAt(-9f, 1f)
            val gator = rig.gator(0f, 1f, asleep = true)
            startShooting()
            rig.ticks(0.5f)
            gator.gatorState shouldBe GatorState.SLEEP

            rig.standPlayerAt(-7f, 1f)
            rig.ticksUntilState(gator, GatorState.STARTLE, 0.2f) shouldBe true
        }

        it("wakes when it is hit") {
            floor()
            rig.standPlayerAt(-20f, 1f)
            val gator = rig.gator(0f, 1f, asleep = true)
            gator.takeDamageFrom(rig.bullet(-2f, 1.5f)) shouldBe true
            gator.gatorState shouldBe GatorState.STARTLE
        }

        it("startles for 0.6 s with a hop and the hop sound on land, then faces the player and crawls") {
            floor()
            rig.standPlayerAt(-20f, 1f)
            val gator = rig.gator(0f, 1f, asleep = true, facing = "right")
            rig.ticks(0.2f)
            rig.standPlayerAt(-3.5f, 1f)
            rig.ticksUntilState(gator, GatorState.STARTLE, 0.2f) shouldBe true
            soundsOf(gator, SoundAsset.GATOR_HOP_SOUND) shouldBe 1
            val startle = rig.ticksInState(gator, GatorState.STARTLE, 1f)
            startle shouldBe (0.6f plusOrMinus 1.5f * MET_DELTA)
            gator.gatorState shouldBe GatorState.CRAWL
            gator.facing shouldBe Facing.LEFT
        }

        it("hops up at the startle on land") {
            floor()
            rig.standPlayerAt(-20f, 1f)
            val gator = rig.gator(0f, 1f, asleep = true)
            rig.ticks(0.2f)
            rig.standPlayerAt(-3.5f, 1f)
            var top = 0f
            rig.ticksUntil(0.4f) {
                top = maxOf(top, gator.body.getY() / MET_PPM)
                false
            }
            top shouldBeGreaterThan 1.3f
        }

        it("startles in the mud with no hop and no hop sound") {
            rig.block(-60f, -4f, 120f, 1f)
            rig.mud(-10f, -3f, 20f, 3f)
            rig.standPlayerAt(-30f, 1f)
            rig.block(-31f, 0f, 2f, 1f)
            val gator = rig.gator(0f, -1.5f, asleep = true)
            rig.ticksUntilState(gator, GatorState.LURK_SLEEP, 1f) shouldBe true
            rig.ticks(0.5f)
            val surfaceTop = gator.body.getMaxY()
            gator.takeDamageFrom(rig.bullet(-2f, -0.5f))
            gator.gatorState shouldBe GatorState.STARTLE
            var top = 0f
            rig.ticksUntil(0.5f) {
                top = maxOf(top, gator.body.getMaxY())
                false
            }
            top shouldBe (surfaceTop plusOrMinus 1f)
            soundsOf(gator, SoundAsset.GATOR_HOP_SOUND) shouldBe 0
        }
    }

    describe("a crawling gator") {

        it("turns at a wall it cannot jump") {
            floor()
            rig.block(-4f, 1f, 1f, 6f)
            rig.block(-40f, 10f, 4f, 1f)
            rig.standPlayerAt(-38f, 11f)
            val gator = rig.gator(0f, 1f)
            rig.ticksUntil(1.4f) { gator.facing == Facing.RIGHT } shouldBe true
            gator.body.getX() / MET_PPM shouldBe (-3f plusOrMinus 0.2f)
            rig.ticks(0.1f)
            gator.speedX() shouldBe (CRAWL_SPEED plusOrMinus 0.01f)
        }

        it("turns at a drop with no floor or mud below") {
            rig.block(-20f, 0f, 17f, 1f)
            rig.block(-40f, 10f, 4f, 1f)
            rig.standPlayerAt(-38f, 11f)
            val gator = rig.gator(-6f, 1f, facing = "right")
            rig.ticksUntil(1.4f) { gator.facing == Facing.LEFT } shouldBe true
            rig.ticks(0.2f)
            gator.body.getY() / MET_PPM shouldBe (1f plusOrMinus 0.05f)
            gator.body.getMaxX() / MET_PPM shouldBeLessThan -3f + 0.3f
        }

        it("walks off an edge into mud and lurks") {
            rig.block(-20f, 0f, 17f, 1f)
            rig.block(-20f, -4f, 40f, 1f)
            rig.mud(-3f, -3f, 10f, 3.5f)
            rig.block(-40f, 10f, 4f, 1f)
            rig.standPlayerAt(-38f, 11f)
            val gator = rig.gator(-6f, 1f, facing = "right")
            rig.ticksUntilState(gator, GatorState.LURK, 2f) shouldBe true
        }

        it("opens its jaws 0.4 s at a player in reach, lunges 1.25 tiles at $SNAP_SPEED tiles/s with the jaw on, and stops at the recover") {
            floor()
            rig.standPlayerAt(-2.1f, 1f)
            val gator = rig.gator(0f, 1f)
            rig.tick()
            gator.gatorState shouldBe GatorState.OPEN_JAWS
            gator.attacking shouldBe false
            val jaws = rig.ticksInState(gator, GatorState.OPEN_JAWS, 1f)
            jaws shouldBe (0.4f plusOrMinus 1.5f * MET_DELTA)
            gator.gatorState shouldBe GatorState.SNAP
            soundsOf(gator, SoundAsset.GATOR_CHOMP_SOUND) shouldBe 1
            val startX = gator.body.getX()

            rig.tick()
            gator.speedX() shouldBe (-SNAP_SPEED plusOrMinus 0.01f)
            var jawAlwaysOn = true
            var bitten = false
            val jaw = gator.fixture("jawFixture")
            val snap = rig.ticksUntil(0.5f) {
                if (gator.gatorState != GatorState.SNAP) return@ticksUntil true
                jawAlwaysOn = jawAlwaysOn && jaw.isActive() && gator.attacking
                if (jaw.getShape().overlaps(rig.playerBody.getBounds(GameRectangle()))) bitten = true
                false
            }
            snap shouldBe true
            withClue("the jaw is on for the whole lunge") { jawAlwaysOn shouldBe true }
            withClue("a player who stands still is bitten") { bitten shouldBe true }
            gator.gatorState shouldBe GatorState.RECOVER
            (startX - gator.body.getX()) / MET_PPM shouldBe (1.25f plusOrMinus 0.02f)
            rig.tick()
            gator.speedX() shouldBe 0f
            jaw.isActive() shouldBe false
            val recover = rig.ticksInState(gator, GatorState.RECOVER, 1f)
            recover shouldBe (0.5f plusOrMinus 2f * MET_DELTA)
        }

        it("ends the snap at 0.25 s when it cannot lunge") {
            floor()
            rig.block(-2f, 1f, 1f, 6f)
            rig.standPlayerAt(-2.1f + 0.2f, 1f)
            val gator = rig.gator(-0.1f, 1f)
            rig.ticksUntilState(gator, GatorState.SNAP, 1f) shouldBe true
            rig.ticksInState(gator, GatorState.SNAP, 1f) shouldBe (0.25f plusOrMinus 1.5f * MET_DELTA)
        }

        it("does not open its jaws at a player above the jaw's height band") {
            floor()
            rig.block(-4f, 2.2f, 2f, 1f)
            rig.standPlayerAt(-3f, 3.2f)
            val gator = rig.gator(0f, 1f, asleep = false)
            gator.forceFacing(Facing.LEFT)
            rig.ticks(0.3f)
            gator.gatorState shouldBe GatorState.CRAWL
        }
    }

    describe("the curl") {

        fun stateAfter(gator: Gator, seconds: Float): Array<GatorState> {
            val seen = ArrayList<GatorState>()
            rig.ticksUntil(seconds) {
                seen.add(gator.gatorState)
                false
            }
            return seen.toTypedArray()
        }

        it("comes at the end of a crawl when the player is 3 tiles or more away in the wheel's height band") {
            floor()
            rig.standPlayerAt(4f, 1f)
            val gator = rig.gator(0f, 1f)
            rig.ticksUntilState(gator, GatorState.CURL, 1.6f) shouldBe true
            rig.time shouldBe (1.5f plusOrMinus 2f * MET_DELTA)
            soundsOf(gator, SoundAsset.REV_SOUND) shouldBe 1
        }

        it("does not come at a player on a ledge above, and the gator keeps crawling") {
            floor()
            rig.block(10f, 1f, 6f, 2f)
            rig.standPlayerAt(12f, 3f)
            val gator = rig.gator(0f, 1f)
            stateAfter(gator, 3.2f).toList() shouldNotContain GatorState.CURL
            gator.gatorState shouldBe GatorState.CRAWL
        }

        it("comes after the recover in hard mode only") {
            for (hard in listOf(false, true)) {
                val local = MetRig(cameraTiles = 200f)
                if (hard) local.hardMode()
                local.block(-60f, 0f, 120f, 1f)
                local.standPlayerAt(-2.1f, 1f)
                val gator = local.gator(0f, 1f)
                local.ticksUntilState(gator, GatorState.RECOVER, 1f) shouldBe true
                local.standPlayerAt(5f, 1f)
                local.ticksUntil(1f) { gator.gatorState != GatorState.RECOVER }
                withClue("hard mode $hard") {
                    gator.gatorState shouldBe if (hard) GatorState.CURL else GatorState.CRAWL
                    gator.facing shouldBe Facing.RIGHT
                }
                local.dispose()
            }
        }
    }

    describe("the rush") {

        it("starts at a player ahead 1.25 to 5 tiles from the snout, at $RUSH_SPEED tiles/s with the rev sound, and opens the jaws 0.25 s") {
            floor()
            rig.standPlayerAt(-5f, 1f)
            val gator = rig.gator(0f, 1f)
            rig.tick()
            gator.rushing shouldBe true
            soundsOf(gator, SoundAsset.REV_SOUND) shouldBe 1
            rig.tick()
            gator.speedX() shouldBe (-RUSH_SPEED plusOrMinus 0.01f)
            rig.ticksUntilState(gator, GatorState.OPEN_JAWS, 1f) shouldBe true
            rig.ticksInState(gator, GatorState.OPEN_JAWS, 1f) shouldBe (0.25f plusOrMinus 1.5f * MET_DELTA)
        }

        it("runs at $RUSH_SPEED_HARD tiles/s in hard mode, and the crawl at $CRAWL_SPEED_HARD") {
            rig.hardMode()
            floor()
            rig.block(-40f, 10f, 4f, 1f)
            rig.standPlayerAt(-38f, 11f)
            val crawler = rig.gator(20f, 1f)
            rig.standPlayerAt(-5f, 1f)
            val gator = rig.gator(0f, 1f)
            rig.ticks(2f * MET_DELTA)
            gator.speedX() shouldBe (-RUSH_SPEED_HARD plusOrMinus 0.01f)
            crawler.speedX() shouldBe (-CRAWL_SPEED_HARD plusOrMinus 0.01f)
        }

        it("does not start at a player farther than 5 tiles or within snap reach") {
            floor()
            rig.standPlayerAt(-7f, 1f)
            val gator = rig.gator(0f, 1f)
            rig.tick()
            gator.rushing shouldBe false
            gator.speedX() shouldBe (-CRAWL_SPEED plusOrMinus 0.01f)
        }

        it("plays the crawl animation 2.5 times faster") {
            floor()
            rig.standPlayerAt(-5.5f, 1f)
            val gator = rig.gator(0f, 1f)
            rig.tick()
            gator.rushing shouldBe true
            val before = gator.animation("crawl").getCurrentTime()
            rig.tick()
            (gator.animation("crawl").getCurrentTime() - before) shouldBe (2.5f * MET_DELTA plusOrMinus 0.0001f)
        }

        it("stops after 1 s, then waits 1.5 s before the next rush") {
            floor()
            val gator = rig.gator(0f, 1f)
            fun keepAhead() = rig.standPlayerAt(gator.tilesX() - 2.9f, 1f)
            keepAhead()
            rig.tick()
            gator.rushing shouldBe true
            val rush = rig.time
            rig.ticksUntil(2f) {
                keepAhead()
                !gator.rushing
            } shouldBe true
            (rig.time - rush) shouldBe (1f plusOrMinus 2f * MET_DELTA)
            val stop = rig.time
            rig.ticksUntil(3f) {
                keepAhead()
                gator.rushing
            } shouldBe true
            (rig.time - stop) shouldBe (1.5f plusOrMinus 2f * MET_DELTA)
        }

        it("stops when the player gets behind it") {
            floor()
            rig.standPlayerAt(-5f, 1f)
            val gator = rig.gator(0f, 1f)
            rig.tick()
            gator.rushing shouldBe true
            rig.standPlayerAt(gator.tilesX() + 3f, 1f)
            rig.tick()
            gator.rushing shouldBe false
        }

        it("stops at a wall") {
            floor()
            rig.block(-3.5f, 1f, 0.5f, 6f)
            rig.standPlayerAt(-5f, 1f)
            val gator = rig.gator(0f, 1f)
            rig.tick()
            gator.rushing shouldBe true
            rig.ticksUntil(1f) { !gator.rushing } shouldBe true
            gator.facing shouldBe Facing.RIGHT
            gator.body.getX() / MET_PPM shouldBe (-3f plusOrMinus 0.3f)
        }

        it("stops at a drop") {
            rig.block(-2.5f, 0f, 10f, 1f)
            rig.block(-8f, 0f, 2f, 1f)
            rig.standPlayerAt(-6.5f, 1f)
            val gator = rig.gator(0f, 1f)
            rig.ticksUntil(1f) { gator.rushing } shouldBe true
            rig.ticksUntil(1f) { !gator.rushing } shouldBe true
            gator.facing shouldBe Facing.RIGHT
            rig.ticks(0.2f)
            gator.body.getY() / MET_PPM shouldBe (1f plusOrMinus 0.05f)
        }

        it("stops in the air") {
            floor()
            rig.standPlayerAt(-5f, 1f)
            val gator = rig.gator(0f, 1f)
            rig.tick()
            gator.rushing shouldBe true
            gator.body.setY(gator.body.getY() + 3f * MET_PPM)
            rig.ticks(2f * MET_DELTA)
            gator.rushing shouldBe false
        }
    }

    describe("the jumps") {

        it("crouches 0.15 s, then jumps with the hop sound up a step toward a player ahead") {
            floor()
            rig.block(-8f, 1f, 6f, 1f)
            rig.standPlayerAt(-7.5f, 2f)
            val gator = rig.gator(2f, 1f)
            rig.ticksUntilState(gator, GatorState.JUMP_CROUCH, 2f) shouldBe true
            val crouchX = gator.body.getX()
            rig.ticksInState(gator, GatorState.JUMP_CROUCH, 1f) shouldBe (0.15f plusOrMinus 1.5f * MET_DELTA)
            gator.body.getX() shouldBe (crouchX plusOrMinus 0.01f)
            gator.gatorState shouldBe GatorState.JUMP
            soundsOf(gator, SoundAsset.GATOR_HOP_SOUND) shouldBe 1
            rig.ticksUntilState(gator, GatorState.CRAWL, 2f) shouldBe true
            gator.body.getY() / MET_PPM shouldBe (2f plusOrMinus 0.05f)
            gator.body.getMaxX() / MET_PPM shouldBeLessThan -2f
        }

        it("does not jump a step 1.25 tiles or more ahead until it is near") {
            floor()
            rig.block(-8f, 1f, 4f, 1f)
            rig.standPlayerAt(-7.5f, 2f)
            val gator = rig.gator(0f, 1f)
            rig.ticksUntilState(gator, GatorState.JUMP_CROUCH, 2f) shouldBe true
            (gator.body.getX() / MET_PPM + 4f) shouldBe (1.25f plusOrMinus 0.1f)
        }

        it("jumps onto a platform nearer a player at least 1.5 tiles above and within 6 tiles") {
            floor()
            rig.block(-6f, 3.5f, 3f, 0.5f)
            rig.standPlayerAt(-4.5f, 4f)
            val gator = rig.gator(0f, 1f)
            rig.ticksUntilState(gator, GatorState.JUMP, 2f) shouldBe true
            rig.ticksUntilState(gator, GatorState.CRAWL, 2f) shouldBe true
            gator.body.getY() / MET_PPM shouldBe (4f plusOrMinus 0.05f)
        }

        it("does not jump at a player on a platform more than 6 tiles away") {
            floor()
            rig.block(-10f, 3.5f, 3f, 0.5f)
            rig.standPlayerAt(-8.5f, 4f)
            rig.block(-1.5f, 1f, 0.5f, 6f)
            val gator = rig.gator(1.5f, 1f)
            rig.ticks(1f)
            gator.gatorState shouldBe GatorState.CRAWL
            gator.body.getY() / MET_PPM shouldBe (1f plusOrMinus 0.05f)
        }

        it("jumps a step toward the screen while it crawls back") {
            rig.camera.viewportWidth = 20f * MET_PPM
            rig.camera.viewportHeight = 20f * MET_PPM
            rig.lookAt(0f, 0f)
            floor()
            rig.solid(11f, 1f, 2f, 1f)
            rig.standPlayerAt(-5f, 1f)
            val gator = rig.gator(15.5f, 1f, facing = "right")
            rig.ticksUntilState(gator, GatorState.JUMP_CROUCH, 2f) shouldBe true
            gator.facing shouldBe Facing.LEFT
            rig.ticksUntilState(gator, GatorState.CRAWL, 2f) shouldBe true
            gator.body.getY() / MET_PPM shouldBe (2f plusOrMinus 0.05f)
        }
    }

    describe("a gator off screen") {

        beforeEach {
            rig.camera.viewportWidth = 20f * MET_PPM
            rig.camera.viewportHeight = 20f * MET_PPM
            rig.lookAt(0f, 0f)
        }

        it("faces the screen and crawls back at its normal speed, and curls only once it is on screen") {
            floor()
            rig.standPlayerAt(-5f, 1f)
            val gator = rig.gator(16f, 1f, facing = "right")
            rig.ticks(2f * MET_DELTA)
            gator.facing shouldBe Facing.LEFT
            gator.speedX() shouldBe (-CRAWL_SPEED plusOrMinus 0.01f)
            val seen = ArrayList<GatorState>()
            rig.ticksUntil(3f) {
                if (gator.body.getMaxX() > 10f * MET_PPM) seen.add(gator.gatorState)
                gator.body.getMaxX() <= 10f * MET_PPM
            } shouldBe true
            seen shouldNotContain GatorState.CURL
            rig.ticksUntilState(gator, GatorState.CURL, 2f * MET_DELTA) shouldBe true
        }

        it("still snaps at a player in reach") {
            floor()
            rig.standPlayerAt(9.2f, 1f)
            val gator = rig.gator(11f, 1f, facing = "right")
            rig.ticksUntilState(gator, GatorState.OPEN_JAWS, 0.2f) shouldBe true
        }

        it("waits at a wall in its way") {
            floor()
            rig.solid(11f, 1f, 1f, 6f)
            rig.standPlayerAt(-5f, 1f)
            val gator = rig.gator(14f, 1f, facing = "right")
            rig.ticks(1f)
            gator.facing shouldBe Facing.LEFT
            gator.speedX() shouldBe 0f
            gator.body.getX() / MET_PPM shouldBe (12f plusOrMinus 0.1f)
            gator.gatorState shouldBe GatorState.CRAWL
        }

        it("waits at a drop in its way") {
            rig.solid(-60f, 0f, 70f, 1f)
            rig.solid(12f, 0f, 20f, 1f)
            rig.standPlayerAt(-5f, 1f)
            val gator = rig.gator(14f, 1f, facing = "right")
            rig.ticks(1.5f)
            gator.facing shouldBe Facing.LEFT
            gator.speedX() shouldBe 0f
            gator.body.getY() / MET_PPM shouldBe (1f plusOrMinus 0.05f)
        }
    }
})
