package com.megaman.maverick.game.entities.bosses.reactormonkey

import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.world.body.IFixture
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getBounds
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe

private class Box(val backX: Float, val bottom: Float, val width: Float, val height: Float)

private val HUNCH = listOf(Box(-0.25f, 2.25f, 4.75f, 2.625f), Box(0.25f, 0f, 4.25f, 2.25f), Box(2.6875f, 2.375f, 1.125f, 1.75f))
private val UPRIGHT = listOf(Box(0.3125f, 5f, 1.375f, 0.75f), Box(0.6875f, 2.5f, 4.625f, 2.5f), Box(1f, 0f, 4.25f, 2.5f))
private val LOB = listOf(Box(1.8125f, 3.5f, 4.625f, 2.5f), Box(1.75f, 1.75f, 3.25f, 1.75f), Box(0.3125f, 0f, 4.375f, 1.75f))
private val FAKE = listOf(
    Box(1.125f, 3.75f, 3.5f, 1.875f), Box(1.5625f, 1.75f, 3.125f, 2f), Box(0.75f, 0f, 3.5f, 1.75f),
    Box(-2.0625f, 4.25f, 2.875f, 0.75f)
)
private val SKIP = listOf(Box(0.1875f, 4.375f, 1.625f, 1f), Box(0.1875f, 2.5f, 3.625f, 1.875f), Box(0.625f, 0f, 3.25f, 2.5f))
private val CROUCH = listOf(Box(0.1875f, 2f, 6.125f, 2.25f), Box(0.375f, 0f, 5.25f, 2f))

class ReactorMonkeyPoseFixturesTest : DescribeSpec({

    lateinit var rig: ReactorMonkeyRig

    afterEach { rig.dispose() }

    fun active(type: FixtureType): List<IFixture> {
        rig.bossBody.preProcess()
        return rig.bossBody.fixtures[type].filter { it.isActive() }
    }

    fun shouldHavePose(pose: List<Box>, name: String, facingSign: Float = 1f) {
        withClue("pose $name in ${rig.animKey}") {
            listOf(FixtureType.DAMAGER, FixtureType.DAMAGEABLE).forEach { type ->
                val fixtures = active(type)
                fixtures.size shouldBe pose.size
                fixtures.forEachIndexed { i, fixture ->
                    val box = pose[i]
                    val shape = fixture.getShape() as GameRectangle
                    shape.getWidth() shouldBe (box.width * T plusOrMinus 0.01f)
                    shape.getHeight() shouldBe (box.height * T plusOrMinus 0.01f)
                    (shape.getX() + shape.getWidth() / 2f) shouldBe ((MONKEY_X + facingSign * box.backX * T) plusOrMinus 0.01f)
                    shape.getY() shouldBe ((FLOOR + box.bottom * T) plusOrMinus 0.01f)
                }
            }
        }
    }

    it("has no damager the size of the whole body rectangle") {
        rig = ReactorMonkeyRig()
        rig.startFight()
        rig.tick()
        active(FixtureType.DAMAGER).none {
            val shape = it.getShape() as GameRectangle
            shape.getWidth() == 3.5f * T && shape.getHeight() == 5f * T
        } shouldBe true
    }

    it("uses UPRIGHT in the intro and HUNCH in stand, mirrored with the facing") {
        rig = ReactorMonkeyRig()
        rig.spawnBoss()
        rig.tick()
        shouldHavePose(UPRIGHT, "UPRIGHT")
        rig.enterFight()
        rig.tick()
        rig.baseKey shouldBe "stand"
        shouldHavePose(HUNCH, "HUNCH")
        rig.placePlayer(14f)
        rig.tick()
        shouldHavePose(HUNCH, "HUNCH facing right", facingSign = -1f)
    }

    it("a player in the tail box of stand is inside a damager, outside the body rectangle") {
        rig = ReactorMonkeyRig()
        rig.startFight()
        rig.tick()
        val x = MONKEY_X + 2.6875f * T
        val y = FLOOR + (2.375f + 0.875f) * T
        rig.bossBody.getBounds().contains(x, y) shouldBe false
        active(FixtureType.DAMAGER).any { it.getShape().contains(x, y) } shouldBe true
    }

    it("uses LOB in a lob tell, then LOB and CROUCH from throw cell 2") {
        rig = ReactorMonkeyRig()
        rig.startFight()
        rig.random.ints.addLast(0)
        rig.nextThrowStart() shouldBe "tell_lob"
        shouldHavePose(LOB, "LOB")
        rig.untilKey("throw")
        rig.animator().currentAnimation!!.getIndex() shouldBe 1
        shouldHavePose(LOB, "LOB at throw cell 1")
        rig.ticksUntil(1f) { rig.animator().currentAnimation!!.getIndex() >= 2 } shouldBe true
        shouldHavePose(CROUCH, "CROUCH")
    }

    it("uses SKIP in a skip tell and CROUCH in the skip release") {
        rig = ReactorMonkeyRig()
        rig.startFight()
        rig.random.ints.addLast(1)
        rig.nextThrowStart() shouldBe "tell_skip"
        shouldHavePose(SKIP, "SKIP")
        rig.untilKey("skip_release")
        shouldHavePose(CROUCH, "CROUCH")
    }

    it("uses FAKE in the fake hold") {
        rig = ReactorMonkeyRig()
        rig.startFight()
        rig.random.ints.addLast(2)
        rig.nextThrowStart() shouldBe "tell_fake"
        shouldHavePose(FAKE, "FAKE")
    }

    it("uses UPRIGHT in the Mad Beat") {
        rig = ReactorMonkeyRig()
        rig.startFight()
        repeat(15) { rig.boss.takeDamageFrom(rig.bullet()) }
        rig.ticksUntil(1f) { rig.baseKey == "chest_beat" } shouldBe true
        shouldHavePose(UPRIGHT, "UPRIGHT")
    }

    it("turns every damager and damageable off when defeated") {
        rig = ReactorMonkeyRig()
        rig.startFight()
        rig.defeat()
        rig.tick()
        active(FixtureType.DAMAGER).size shouldBe 0
        active(FixtureType.DAMAGEABLE).size shouldBe 0
    }
})
