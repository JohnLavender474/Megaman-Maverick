package com.megaman.maverick.game.entities

import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.world.body.BodyType
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.blocks.WoodCrate
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.enemies.Elecn
import com.megaman.maverick.game.entities.enemies.MET_PPM
import com.megaman.maverick.game.entities.enemies.MetRig
import com.megaman.maverick.game.entities.enemies.Sealion
import com.megaman.maverick.game.entities.enemies.Wanaan
import com.megaman.maverick.game.entities.factories.EntityFactories
import com.megaman.maverick.game.entities.hazards.MagmaFlame
import com.megaman.maverick.game.entities.hazards.WanaanLauncher
import com.megaman.maverick.game.entities.projectiles.BouncingPebble
import com.megaman.maverick.game.world.body.getCenter
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs

class PooledSpawnStateTest : DescribeSpec({

    lateinit var rig: MetRig

    beforeEach {
        rig = MetRig()
        EntityFactories.initialize(rig.services)
        EntityFactories.init()
    }

    afterEach {
        rig.dispose()
        EntityFactories.clear()
    }

    fun tiles(x: Float, y: Float, width: Float, height: Float) =
        GameRectangle(
            x = x * MET_PPM,
            y = y * MET_PPM,
            width = width * MET_PPM,
            height = height * MET_PPM
        )

    fun destroyNow(entity: MegaGameEntity) {
        entity.destroy()
        rig.tick()
    }

    describe("a BouncingPebble that hits a wall") {
        fun velocityAfterHit(startX: Float, velocityX: Float): Float {
            rig.block(
                x = 2f,
                y = -5f,
                width = 1f,
                height = 20f
            )
            val pebble = MegaEntityFactory.fetch(BouncingPebble::class)!!
            pebble.spawn(
                props(
                    ConstKeys.POSITION pairTo Vector2(startX * MET_PPM, 5f * MET_PPM),
                    ConstKeys.IMPULSE pairTo Vector2(velocityX * MET_PPM, 0f)
                )
            ) shouldBe true
            rig.ticks(0.2f)
            return pebble.body.physics.velocity.x
        }

        it("goes left after its right side hits") {
            velocityAfterHit(
                startX = 1.5f,
                velocityX = 5f
            ) shouldBeLessThan 0f
        }

        it("goes right after its left side hits") {
            velocityAfterHit(
                startX = 3.5f,
                velocityX = -5f
            ) shouldBeGreaterThan 0f
        }
    }

    describe("a pooled WanaanLauncher") {
        it("does not take over a Wanaan that another owner spawned") {
            rig.placePlayer(
                x = 0f,
                y = 3f
            )
            val launcher = WanaanLauncher(rig.services)
            val launcherProps = props(
                ConstKeys.BOUNDS pairTo tiles(
                    x = 0f,
                    y = 0f,
                    width = 2f,
                    height = 1f
                ),
                ConstKeys.SENSOR pairTo RectangleMapObject(-MET_PPM, 0f, 4f * MET_PPM, 8f * MET_PPM)
            )
            launcher.spawn(launcherProps) shouldBe true
            rig.ticks(0.5f)
            val first = MegaGameEntities.getOfTag(Wanaan.TAG).first() as Wanaan
            destroyNow(launcher)
            destroyNow(first)

            val other = MegaEntityFactory.fetch(Wanaan::class)!!
            other.spawn(
                props(
                    ConstKeys.POSITION pairTo Vector2(10f * MET_PPM, 0f),
                    ConstKeys.DIRECTION pairTo Direction.UP
                )
            ) shouldBe true
            other shouldBeSameInstanceAs first

            launcher.spawn(launcherProps) shouldBe true
            rig.ticks(2f)

            other.body.physics.velocity.y shouldBe 0f
            MegaGameEntities.getOfTag(Wanaan.TAG).size shouldBe 2
        }
    }

    describe("a pooled Sealion") {
        it("holds its ball at the start of its next life") {
            val sealion = Sealion(rig.services)
            val sealionProps = props(ConstKeys.BOUNDS pairTo tiles(
                x = 0f,
                y = 0f,
                width = 1f,
                height = 1f
            ))
            fun animationKey(): String {
                val component = sealion.getComponent(AnimationsComponent::class)!!
                val animator = component.getAnimator(AnimationsComponent.DEFAULT_KEY) as Animator
                return animator.keySupplier(animator.currentKey)!!
            }
            sealion.spawn(sealionProps) shouldBe true
            rig.tick()
            rig.ticksUntil(2f) { animationKey() == "after_throw_ball" } shouldBe true
            destroyNow(sealion)

            sealion.spawn(sealionProps) shouldBe true
            rig.tick()

            animationKey() shouldBe "wait_with_ball"
        }
    }

    describe("a pooled Elecn") {
        fun secondLifeVelocityY(firstLife: Float, secondLife: Float): Float {
            val elecn = Elecn(rig.services)
            val elecnProps = props(ConstKeys.BOUNDS pairTo tiles(
                x = 0f,
                y = 0f,
                width = 1f,
                height = 1f
            ))
            elecn.spawn(elecnProps) shouldBe true
            rig.ticks(firstLife)
            destroyNow(elecn)

            elecn.spawn(elecnProps) shouldBe true
            rig.ticks(secondLife)
            return elecn.body.physics.velocity.y
        }

        it("starts its zigzag downward after a life that ended on the way up") {
            secondLifeVelocityY(
                firstLife = 0.7f,
                secondLife = 0.1f
            ) shouldBeLessThan 0f
        }

        it("takes the full time for its first zigzag leg") {
            secondLifeVelocityY(
                firstLife = 0.4f,
                secondLife = 0.3f
            ) shouldBeLessThan 0f
        }
    }

    describe("a WoodCrate near flames") {
        fun crate(): WoodCrate {
            val crate = WoodCrate(rig.services)
            crate.spawn(props(ConstKeys.BOUNDS pairTo tiles(
                x = 0f,
                y = 0f,
                width = 2f,
                height = 2f
            ))) shouldBe true
            rig.tick()
            return crate
        }

        fun flame(x: Float, y: Float): MagmaFlame {
            val flame = MegaEntityFactory.fetch(MagmaFlame::class)!!
            flame.spawn(
                props(
                    ConstKeys.POSITION pairTo Vector2(x * MET_PPM, y * MET_PPM),
                    "${ConstKeys.BODY}_${ConstKeys.TYPE}" pairTo BodyType.ABSTRACT
                )
            ) shouldBe true
            rig.tick()
            return flame
        }

        it("catches fire from a live flame on it") {
            val crate = crate()
            val flame = flame(
                x = 10f,
                y = 0f
            )

            flame.body.setCenter(crate.body.getCenter())
            rig.tick()

            crate.burning shouldBe true
        }

        it("does not catch fire from a destroyed flame that it saw before") {
            val crate = crate()
            val flame = flame(
                x = 10f,
                y = 0f
            )
            destroyNow(flame)

            flame.body.setCenter(crate.body.getCenter())
            rig.tick()

            crate.burning shouldBe false
        }
    }
})
