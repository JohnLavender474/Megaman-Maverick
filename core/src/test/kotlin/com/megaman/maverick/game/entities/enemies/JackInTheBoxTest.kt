package com.megaman.maverick.game.entities.enemies

import com.megaman.maverick.game.world.body.FixtureType
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.ints.shouldBeLessThan
import io.kotest.matchers.shouldBe

class JackInTheBoxTest : DescribeSpec({

    lateinit var rig: MetRig

    beforeEach { rig = MetRig() }

    afterEach { rig.dispose() }

    fun shootAt(jack: JackInTheBox) = rig.bullet(
        x = jack.centerX() - 2f,
        y = jack.body.getY() / MET_PPM + 0.6f
    )

    fun hurts(jack: JackInTheBox) = jack.body.fixtures.get(FixtureType.DAMAGER).first().isActive()

    fun spawnJack(): JackInTheBox {
        rig.floor()
        rig.placePlayer(-10f, 1f)
        return rig.spawnEnemy<JackInTheBox>(
            x = 0f,
            y = 1f
        )
    }

    describe("a closed JackInTheBox") {
        it("deflects a shot and takes no damage") {
            val jack = spawnJack()
            val health = jack.getCurrentHealth()
            val shot = shootAt(jack)
            rig.ticksUntil(1f) { shot.body.physics.velocity.x < 0f } shouldBe true
            rig.ticks(0.2f)
            jack.getCurrentHealth() shouldBe health
            jack.open shouldBe false
        }

        it("does not hurt a player that touches it before it pops open") {
            val jack = spawnJack()
            hurts(jack) shouldBe false
            rig.placePlayer(-0.5f, 1f)
            rig.ticks(0.3f)
            jack.animationKey(JackInTheBox.TAG) shouldBe "shake"
            hurts(jack) shouldBe false
            rig.ticksUntil(0.5f) { jack.open } shouldBe true
            hurts(jack) shouldBe true
        }
    }

    describe("an open JackInTheBox") {
        it("takes damage from a shot") {
            val jack = spawnJack()
            rig.placePlayer(-3.5f, 1f)
            rig.ticksUntil(1f) { jack.open } shouldBe true
            val health = jack.getCurrentHealth()
            shootAt(jack)
            rig.ticksUntil(1f) { jack.getCurrentHealth() < health } shouldBe true
        }

        it("closes again and deflects the next shot") {
            val jack = spawnJack()
            rig.placePlayer(-3.5f, 1f)
            rig.ticksUntil(1f) { jack.open } shouldBe true
            rig.ticksUntil(4f) { !jack.open } shouldBe true
            val health = jack.getCurrentHealth()
            val shot = shootAt(jack)
            rig.ticksUntil(1f) { shot.body.physics.velocity.x < 0f } shouldBe true
            jack.getCurrentHealth() shouldBe health
        }
    }

    describe("the trigger of a JackInTheBox") {
        it("stays closed while the player is far, and shakes before it opens when he is near") {
            val jack = spawnJack()
            rig.ticksUntil(3f) { jack.open } shouldBe false
            rig.placePlayer(-3.5f, 1f)
            rig.tick()
            jack.animationKey(JackInTheBox.TAG) shouldBe "shake"
            var ticks = 0
            rig.ticksUntil(0.45f) {
                ticks++
                jack.open
            } shouldBe false
            rig.ticksUntil(0.1f) { jack.open } shouldBe true
            ticks shouldBeLessThan 32
        }
    }
})
