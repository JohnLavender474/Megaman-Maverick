package com.megaman.maverick.game.entities.bosses

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.world.body.IFixture
import com.maverick.game.engine.world.body.FixtureType
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import kotlin.math.abs
import com.maverick.game.engine.entities.bosses.BOSS_RIG_PPM

private const val TOLERANCE = 0.01f
private const val BODY_COPY_SCALE = 0.9f

private enum class Activity { ALWAYS, NOT_TURNING, TURNING, WING_UP }

private class Part(
    val name: String,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val activity: Activity,
    val damagerIsCircle: Boolean = false,
    val damagerOnly: Boolean = false
)

private val PARTS = listOf(
    Part("head", 2.625f, 1f, 1.75f, 3f, Activity.NOT_TURNING),
    Part("crest", 2f, 2.875f, 1.5f, 0.75f, Activity.NOT_TURNING),
    Part("neck", 1f, 1.25f, 1f, 1f, Activity.NOT_TURNING, damagerIsCircle = true),
    Part("body", 0f, 0f, 2.5f, 6f, Activity.ALWAYS),
    Part("legs", 0.6875f, -2.125f, 2.125f, 4.5f, Activity.NOT_TURNING),
    Part("tail mid", -1.875f, -1.5f, 1.25f, 2f, Activity.NOT_TURNING),
    Part("tail tip", -2.875f, -0.4375f, 1.25f, 0.875f, Activity.NOT_TURNING),
    Part("tail base", -1.1875f, -2.875f, 1.375f, 0.75f, Activity.NOT_TURNING),
    Part("wing", -2.375f, 2.25f, 2.25f, 2.5f, Activity.WING_UP, damagerOnly = true),
    Part("turn box", 0f, -0.75f, 3.5f, 7.5f, Activity.TURNING)
)

private val COPY_TYPES = listOf(FixtureType.DAMAGEABLE, FixtureType.BODY, FixtureType.SHIELD)
private val ALL_TYPES = listOf(FixtureType.DAMAGER) + COPY_TYPES

private val FRAMES = linkedMapOf("init" to 1, "fly" to 6, "fire1" to 10, "fire2" to 6, "charging" to 6, "frozen" to 1)
private val WING_UP = mapOf(
    "init" to setOf(0),
    "fly" to setOf(0, 3),
    "fire1" to setOf(2, 5, 8),
    "fire2" to setOf(0, 3),
    "charging" to setOf(0, 3),
    "frozen" to setOf(0)
)

class MechaDragonFixturesTest : DescribeSpec({

    lateinit var dragon: MechaDragonRig

    beforeEach { dragon = MechaDragonRig() }

    afterEach { dragon.dispose() }

    fun relative(fixture: IFixture): GameRectangle {
        val center = dragon.bodyCenter()
        val bounds = fixture.getShape().getBoundingRectangle(GameRectangle())
        val shapeCenter = bounds.getCenter(Vector2())
        return GameRectangle().setSize(bounds.getWidth() / BOSS_RIG_PPM, bounds.getHeight() / BOSS_RIG_PPM)
            .setCenter((shapeCenter.x - center.x) / BOSS_RIG_PPM, (shapeCenter.y - center.y) / BOSS_RIG_PPM) as GameRectangle
    }

    fun expectedSize(part: Part, type: FixtureType): Pair<Float, Float> = when {
        type == FixtureType.DAMAGER && part.damagerIsCircle -> 2f to 2f
        type == FixtureType.BODY -> part.width * BODY_COPY_SCALE to part.height * BODY_COPY_SCALE
        else -> part.width to part.height
    }

    fun near(a: Float, b: Float) = abs(a - b) <= TOLERANCE

    fun fixtureOf(part: Part, type: FixtureType): IFixture? {
        val (width, height) = expectedSize(part, type)
        val matches = dragon.fixtures(type).filter {
            val rect = relative(it)
            near(rect.getCenter(Vector2()).y, part.y) && near(rect.getWidth(), width) && near(rect.getHeight(), height)
        }
        if (matches.size > 1) throw IllegalStateException("${part.name} $type matches ${matches.size} fixtures")
        return matches.firstOrNull()
    }

    fun part(name: String) = PARTS.first { it.name == name }

    fun active(name: String, type: FixtureType = FixtureType.DAMAGER) = fixtureOf(part(name), type)!!.isActive()

    fun expectActivity(turning: Boolean, wingUp: Boolean, frozen: Boolean, clue: String) {
        PARTS.forEach { part ->
            val partActive = when (part.activity) {
                Activity.ALWAYS -> true
                Activity.NOT_TURNING -> !turning
                Activity.TURNING -> turning
                Activity.WING_UP -> wingUp && !turning
            }
            withClue("$clue: ${part.name} DAMAGER") { active(part.name) shouldBe partActive }
            if (part.damagerOnly) return@forEach
            withClue("$clue: ${part.name} DAMAGEABLE") { active(part.name, FixtureType.DAMAGEABLE) shouldBe partActive }
            withClue("$clue: ${part.name} BODY") { active(part.name, FixtureType.BODY) shouldBe partActive }
            withClue("$clue: ${part.name} SHIELD") {
                active(part.name, FixtureType.SHIELD) shouldBe (partActive && frozen)
            }
        }
    }

    describe("the hit parts of MechaDragon") {
        beforeEach { dragon.spawn(DRAGON_LEFT_X) }

        it("each part except the wing has a DAMAGER, a DAMAGEABLE, a BODY copy at 0.9 size and a SHIELD copy") {
            PARTS.filter { !it.damagerOnly }.forEach { part ->
                ALL_TYPES.forEach { type ->
                    withClue("${part.name} $type") { (fixtureOf(part, type) != null) shouldBe true }
                }
            }
        }

        it("the neck DAMAGER is a circle of radius 1 tile, and its DAMAGEABLE is a 1x1 square") {
            val neck = part("neck")
            (fixtureOf(neck, FixtureType.DAMAGER)!!.getShape() is GameCircle) shouldBe true
            (fixtureOf(neck, FixtureType.DAMAGEABLE)!!.getShape() is GameRectangle) shouldBe true
        }

        it("the wing has a DAMAGER only, and the body holds no other fixture") {
            val wing = part("wing")
            (fixtureOf(wing, FixtureType.DAMAGER) != null) shouldBe true
            COPY_TYPES.forEach { type ->
                withClue("wing $type") {
                    dragon.fixtures(type).count { near(relative(it).getCenter(Vector2()).y, wing.y) } shouldBe 0
                }
            }
            dragon.fixtures(FixtureType.DAMAGER).size shouldBe PARTS.size
            COPY_TYPES.forEach { type -> withClue("$type") { dragon.fixtures(type).size shouldBe PARTS.size - 1 } }
            dragon.allFixtures().size shouldBe PARTS.size + COPY_TYPES.size * (PARTS.size - 1)
        }

        it("the legs DAMAGER covers the feet: its bottom is 4.375 tiles below the body center") {
            val legs = relative(fixtureOf(part("legs"), FixtureType.DAMAGER)!!)
            legs.getY() shouldBe (-4.375f plusOrMinus TOLERANCE)
        }

        listOf(Facing.RIGHT, Facing.LEFT).forEach { facing ->
            it("facing $facing, every fixture of a part has the part's x offset, with the sign of the facing") {
                dragon.boss.facing = facing
                dragon.body().preProcess()
                PARTS.forEach { part ->
                    val types = if (part.damagerOnly) listOf(FixtureType.DAMAGER) else ALL_TYPES
                    types.forEach { type ->
                        withClue("${part.name} $type") {
                            relative(fixtureOf(part, type)!!).getCenter(Vector2()).x shouldBe
                                (part.x * facing.value plusOrMinus TOLERANCE)
                        }
                    }
                }
            }
        }
    }

    describe("the activity of the parts by state and frame") {
        it("fly (INIT on the way to the first target): the wing is up only on frames 0 and 3") {
            dragon.spawn(DRAGON_LEFT_X, firstTargetX = DRAGON_LEFT_X + 3f)
            dragon.key() shouldBe "fly"
            (0 until FRAMES["fly"]!!).forEach { frame ->
                dragon.showFrame(frame)
                expectActivity(turning = false, wingUp = frame in WING_UP["fly"]!!, frozen = false, clue = "fly $frame")
            }
        }

        it("init (INIT at the first target): frame 0 is wing up") {
            dragon.spawn(DRAGON_LEFT_X)
            dragon.key() shouldBe "init"
            dragon.showFrame(0)
            expectActivity(turning = false, wingUp = true, frozen = false, clue = "init 0")
        }

        listOf("fire1", "fire2").forEach { key ->
            it("$key (HOVER_IN_PLACE while firing): the wing is up only on frames ${WING_UP[key]}") {
                dragon.spawn(DRAGON_LEFT_X)
                dragon.tickUntilKey(key) shouldBe true
                (0 until FRAMES[key]!!).forEach { frame ->
                    dragon.showFrame(frame)
                    expectActivity(turning = false, wingUp = frame in WING_UP[key]!!, frozen = false, clue = "$key $frame")
                }
            }
        }

        it("fly (HOVER_IN_PLACE, not firing): the wing is up only on frames 0 and 3") {
            dragon.spawn(DRAGON_LEFT_X)
            dragon.tickUntilKey("fire2") shouldBe true
            dragon.tickUntilKey("fly") shouldBe true
            (0 until FRAMES["fly"]!!).forEach { frame ->
                dragon.showFrame(frame)
                expectActivity(turning = false, wingUp = frame in WING_UP["fly"]!!, frozen = false, clue = "fly $frame")
            }
        }

        it("charging (CHARGE_TO_OTHER_SIDE): the wing is up only on frames 0 and 3") {
            dragon.spawn(DRAGON_LEFT_X)
            dragon.tickUntilKey("charging") shouldBe true
            (0 until FRAMES["charging"]!!).forEach { frame ->
                dragon.showFrame(frame)
                expectActivity(
                    turning = false, wingUp = frame in WING_UP["charging"]!!, frozen = false, clue = "charging $frame"
                )
            }
        }

        it("turning (TURNING_AROUND): only the body and the turn box are active, on every frame") {
            dragon.spawn(DRAGON_RIGHT_X)
            dragon.boss.facing shouldBe Facing.RIGHT
            dragon.tickUntilKey("turning") shouldBe true
            (0 until 5).forEach { frame ->
                dragon.showFrame(frame)
                expectActivity(turning = true, wingUp = false, frozen = false, clue = "turning $frame")
            }
        }

        it("after a charge the dragon turns around, and then the side parts come back on the new side") {
            dragon.spawn(DRAGON_LEFT_X)
            dragon.tickUntilKey("charging") shouldBe true
            dragon.tickUntilKey("turning") shouldBe true
            dragon.showFrame(2)
            expectActivity(turning = true, wingUp = false, frozen = false, clue = "turning after charge")
            dragon.tickUntilKey("fly") shouldBe true
            dragon.boss.facing shouldBe Facing.LEFT
            dragon.showFrame(0)
            expectActivity(turning = false, wingUp = true, frozen = false, clue = "fly after turn")
            relative(fixtureOf(part("head"), FixtureType.DAMAGER)!!).getCenter(Vector2()).x shouldBe
                (-part("head").x plusOrMinus TOLERANCE)
        }

        it("frozen (not turning): the SHIELD copies of the active parts are on, and the wing is up on frame 0") {
            dragon.spawn(DRAGON_LEFT_X)
            dragon.tickUntilKey("fire1") shouldBe true
            dragon.boss.frozen = true
            dragon.animate()
            dragon.key() shouldBe "frozen"
            dragon.showFrame(0)
            expectActivity(turning = false, wingUp = true, frozen = true, clue = "frozen 0")
        }

        it("frozen during TURNING_AROUND: the body and turn box SHIELDs are on, the wing stays off on frame 0") {
            dragon.spawn(DRAGON_RIGHT_X)
            dragon.tickUntilKey("turning") shouldBe true
            dragon.boss.frozen = true
            dragon.animate()
            dragon.key() shouldBe "frozen"
            dragon.showFrame(0)
            expectActivity(turning = true, wingUp = false, frozen = true, clue = "frozen while turning")
        }

        it("not frozen: no SHIELD copy is on in any state") {
            dragon.spawn(DRAGON_LEFT_X)
            dragon.showFrame(0)
            dragon.fixtures(FixtureType.SHIELD).count { it.isActive() } shouldBe 0
            dragon.tickUntilKey("fire1") shouldBe true
            dragon.showFrame(2)
            dragon.fixtures(FixtureType.SHIELD).count { it.isActive() } shouldBe 0
        }

        listOf(false, true).forEach { frozen ->
            it("defeated (frozen=$frozen): every fixture is off") {
                dragon.spawn(DRAGON_LEFT_X)
                dragon.tickUntilKey("fire1") shouldBe true
                if (frozen) dragon.boss.frozen = true
                dragon.boss.depleteHealth()
                dragon.rig.checkPoints(dragon.boss)
                dragon.boss.defeated shouldBe true
                dragon.animate()
                dragon.key() shouldBe "defeated"
                (0 until 4).forEach { frame ->
                    dragon.showFrame(frame)
                    withClue("defeated $frame") { dragon.allFixtures().count { it.isActive() } shouldBe 0 }
                }
            }
        }

        it("defeated during TURNING_AROUND: every fixture is off, also the turn box") {
            dragon.spawn(DRAGON_RIGHT_X)
            dragon.tickUntilKey("turning") shouldBe true
            dragon.boss.depleteHealth()
            dragon.rig.checkPoints(dragon.boss)
            dragon.boss.defeated shouldBe true
            dragon.body().preProcess()
            dragon.allFixtures().count { it.isActive() } shouldBe 0
        }
    }
})
