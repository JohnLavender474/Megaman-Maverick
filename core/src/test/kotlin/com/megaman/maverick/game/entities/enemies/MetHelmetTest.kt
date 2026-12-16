package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.entities.body
import com.megaman.maverick.game.entities.hazards.MetHelmet
import com.megaman.maverick.game.entities.megaman.components.MEGAMAN_BODY_HEIGHT
import com.megaman.maverick.game.world.body.FixtureType
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.ints.shouldBeGreaterThan as intShouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeInRange
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldNotBeInstanceOf
import kotlin.math.abs

class MetHelmetTest : DescribeSpec({

    lateinit var rig: MetRig

    beforeEach {
        rig = MetRig()
        rig.floor()
    }

    afterEach { rig.dispose() }

    fun launch(met: Met, full: Boolean = false, fromLeft: Boolean = true): MetHelmet {
        rig.stun(met, full, fromLeft)
        return rig.helmetOf(met).shouldNotBeNull()
    }

    describe("the launch") {
        listOf(false to 1.5f, true to 3f).forEach { (full, apex) ->
            it("reaches an apex of $apex tiles (full=$full)") {
                val met = rig.met(0f, 1f)
                val helmet = launch(met, full)
                val start = met.body.getY() + 0.5f * MET_PPM
                var top = start
                rig.ticksUntil(2f) {
                    top = maxOf(top, helmet.body.getY())
                    helmet.status != MetHelmet.HelmetStatus.FLYING
                }
                (top - start) / MET_PPM shouldBe (apex plusOrMinus 0.15f)
            }
        }

        listOf(false to 2.3f, true to 4.9f).forEach { (full, distance) ->
            listOf(true, false).forEach { fromLeft ->
                it("drifts away from the shot side and rests about $distance tiles away (full=$full, fromLeft=$fromLeft)") {
                    val met = rig.met(0f, 1f)
                    val helmet = launch(met, full, fromLeft)
                    rig.ticksUntil(2f) { helmet.status == MetHelmet.HelmetStatus.RESTING } shouldBe true
                    val away = if (fromLeft) 1f else -1f
                    val offset = (helmet.tiles().x - met.tiles().x) * away
                    offset shouldBe (distance plusOrMinus 0.4f)
                    abs(offset) shouldBeGreaterThan 1f
                }
            }
        }

        it("lets the launching shot pass: it bounces once and does not count again") {
            val met = rig.met(0f, 1f)
            val shot = rig.shootAt(met, full = true)
            rig.ticksUntil(0.5f) { met.key() == "Stunned" } shouldBe true
            rig.tick()
            val helmet = rig.helmetOf(met).shouldNotBeNull()
            var reversed = 0
            var last = shot.body.physics.velocity.x
            rig.ticksUntil(0.4f) {
                val vx = shot.body.physics.velocity.x
                if (shot.existenceState.liveNow && vx * last < 0f) reversed++
                last = vx
                false
            }
            helmet.hits shouldBe 1
            reversed shouldBe 0
            shot.body.physics.velocity.x shouldBeLessThan 0f
        }

        it("lets the launching shot pass when it bounces up through the rising helmet") {
            val met = rig.met(0f, 1f)
            val shot = rig.chargedShot(true, 0f, 3.5f, Vector2(0f, -1f))
            rig.ticksUntil(0.5f) { met.key() == "Stunned" } shouldBe true
            rig.tick()
            val helmet = rig.helmetOf(met).shouldNotBeNull()
            var reversed = 0
            var last = shot.body.physics.velocity.y
            rig.ticksUntil(0.4f) {
                val vy = shot.body.physics.velocity.y
                if (shot.existenceState.liveNow && vy * last < 0f) reversed++
                last = vy
                false
            }
            helmet.hits shouldBe 1
            reversed shouldBe 0
            shot.body.physics.velocity.y shouldBeGreaterThan 0f
            met.getCurrentHealth() shouldBe 30
        }
    }

    describe("the helmet body") {
        it("does no damage to anyone") {
            val met = rig.met(0f, 1f)
            val helmet = launch(met)
            helmet.shouldNotBeInstanceOf<IDamagerEntity>()
            helmet.body.fixtures.get(FixtureType.DAMAGER).shouldBeNull()
        }

        it("goes down when a block is on its head") {
            rig.block(-30f, 2.3f, 60f, 1f)
            val met = rig.met(0f, 1f)
            val helmet = launch(met)
            var top = helmet.body.getMaxY()
            rig.ticksUntil(MET_T_MIN - 0.2f) {
                top = maxOf(top, helmet.body.getMaxY())
                helmet.status == MetHelmet.HelmetStatus.SEATED
            } shouldBe true
            helmet.body.getY() shouldBe (1.5f * MET_PPM plusOrMinus 0.01f)
            top shouldBeLessThan 2.3f * MET_PPM + 0.01f
        }

        it("rests on a block under its feet") {
            val met = rig.met(0f, 1f)
            val helmet = launch(met)
            rig.ticksUntil(2f) { helmet.status == MetHelmet.HelmetStatus.RESTING } shouldBe true
            helmet.body.getY() shouldBe (MET_PPM plusOrMinus 0.1f * MET_PPM)
            helmet.body.physics.velocity.x shouldBe 0f
        }

        it("is lost when a destroyed Met releases it: it falls through the block and is culled off camera") {
            val met = rig.met(0f, 1f)
            val helmet = launch(met)
            met.destroy()
            rig.tick()
            helmet.owner.shouldBeNull()
            helmet.status shouldBe MetHelmet.HelmetStatus.LOST
            rig.ticksUntil(2f) { helmet.body.getMaxY() < 0f } shouldBe true
            helmet.status shouldBe MetHelmet.HelmetStatus.LOST
            rig.ticksUntil(5f) { !helmet.existenceState.liveNow } shouldBe true
        }
    }

    describe("hits on the helmet") {
        it("pass through a lost helmet; a flying one is solid to them") {
            val met = rig.met(0f, 1f)
            val helmet = launch(met)
            rig.tick()
            helmet.body.fixtures.get(FixtureType.SHIELD).first().isActive() shouldBe true
            helmet.body.fixtures.get(FixtureType.BODY).first().isActive() shouldBe true
            rig.ticksUntil(2f) { helmet.status == MetHelmet.HelmetStatus.RESTING } shouldBe true
            met.destroy()
            rig.tick()
            helmet.body.fixtures.get(FixtureType.SHIELD).first().isActive() shouldBe false
            val center = helmet.tiles()
            val shot = rig.chargedShot(false, center.x - 1.5f, center.y, 1f)
            rig.ticks(0.3f)
            helmet.hits shouldBe 1
            shot.body.physics.velocity.x shouldBeGreaterThan 0f
            shot.body.getX() shouldBeGreaterThan helmet.body.getMaxX()
        }

        it("deflect the shot of a player who stands on its floor once it lands and rests") {
            val met = rig.met(0f, 1f, Met.RUNNING_ALLOWED to false)
            val helmet = launch(met, full = true)
            rig.ticksUntil(2f) { helmet.status == MetHelmet.HelmetStatus.RESTING } shouldBe true
            rig.ticks(0.05f)
            val shot = rig.bullet(
                x = helmet.tiles().x + 1.2f,
                y = 1f + MEGAMAN_BODY_HEIGHT / 2f,
                direction = -1f
            )
            rig.ticksUntil(0.5f) { shot.body.physics.velocity.x > 0f } shouldBe true
            met.getCurrentHealth() shouldBe met.getMaxHealth()
        }
    }

    describe("the look") {
        it("turns a flying helmet in 45-degree steps and draws a resting one upright") {
            val met = rig.met(0f, 1f)
            val helmet = launch(met)
            val angles = HashSet<Float>()
            rig.ticksUntil(2f) {
                if (helmet.status == MetHelmet.HelmetStatus.FLYING) {
                    val rotation = helmet.sprite().rotation
                    withClue("rotation $rotation") { (rotation % 45f) shouldBe 0f }
                    angles.add(rotation)
                }
                helmet.status == MetHelmet.HelmetStatus.RESTING
            } shouldBe true
            angles.size intShouldBeGreaterThan 2
            rig.tick()
            helmet.sprite().rotation shouldBe 0f
        }

        it("turns a shot-launched helmet one 45-degree step per 0.05 s") {
            val met = rig.met(0f, 1f)
            val helmet = launch(met, full = true)
            var rotation = helmet.sprite().rotation
            var steps = 0
            repeat(30) {
                rig.tick()
                helmet.status shouldBe MetHelmet.HelmetStatus.FLYING
                val next = helmet.sprite().rotation
                if (next != rotation) steps++
                rotation = next
            }
            withClue("steps in 0.5 s") { steps shouldBeInRange 9..11 }
        }

        it("draws a seated helmet upright") {
            rig.block(-30f, 2.3f, 60f, 1f)
            val met = rig.met(0f, 1f)
            val helmet = launch(met)
            var seated = 0
            var wasSeated = false
            rig.ticksUntil(2f) {
                val isSeated = helmet.existenceState.liveNow && helmet.status == MetHelmet.HelmetStatus.SEATED
                if (isSeated && wasSeated) {
                    seated++
                    helmet.sprite().rotation shouldBe 0f
                }
                wasSeated = isSeated
                !helmet.existenceState.liveNow
            } shouldBe true
            seated intShouldBeGreaterThan 0
        }

        it("draws an owned resting helmet in front, upright side up, at full brightness") {
            val met = rig.met(0f, 1f)
            val helmet = launch(met)
            rig.ticksUntil(2f) { helmet.status == MetHelmet.HelmetStatus.RESTING } shouldBe true
            val sprite = helmet.sprite()
            sprite.priority.value shouldBe 5
            sprite.isFlipY shouldBe false
            sprite.color.r shouldBe 1f
        }
    }
})
