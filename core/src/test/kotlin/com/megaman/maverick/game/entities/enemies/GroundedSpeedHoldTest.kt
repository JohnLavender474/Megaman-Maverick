package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.body
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.hazards.Spike
import com.megaman.maverick.game.entities.hazards.SpikeTooth
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.isSensing
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import kotlin.math.abs
import kotlin.math.max
import kotlin.reflect.KClass

class GroundedSpeedHoldTest : DescribeSpec({

    lateinit var rig: MetRig

    beforeEach {
        rig = MetRig()
        rig.services.stubDrillTankRegions()
        rig.floor()
        rig.block(-31f, 1f, 1f, 20f)
        rig.block(30f, 1f, 1f, 20f)
    }

    afterEach { rig.dispose() }

    fun bounds() = GameRectangle(-0.5f * MET_PPM, 1f * MET_PPM, MET_PPM, MET_PPM)

    fun position() = Vector2(0f, 1.5f * MET_PPM)

    fun <T : MegaGameEntity> spawn(type: KClass<T>, spawnProps: Properties): T {
        val entity = MegaEntityFactory.fetch(type)!!
        spawnProps.put(ConstKeys.ID, 1000)
        spawnProps.put(ConstKeys.CULL_OUT_OF_BOUNDS, false)
        entity.spawn(spawnProps) shouldBe true
        rig.engine.update(0f)
        return entity
    }

    fun spawnOnFloor(type: KClass<out MegaGameEntity>) = spawn(type, props(ConstKeys.BOUNDS pairTo bounds()))

    fun spawnAt(type: KClass<out MegaGameEntity>) = spawn(type, props(ConstKeys.POSITION pairTo position()))

    fun shouldHoldItsSpeedIntoTheFloor(entity: MegaGameEntity, seconds: Float) {
        rig.ticks(1f)
        var maxIntoFloor = 0f
        var maxLateral = 0f
        var groundedSamples = 0
        val end = rig.time + seconds
        while (rig.time < end && entity.existenceState.liveNow) {
            rig.tick()
            val velocity = entity.body.physics.velocity
            maxLateral = max(maxLateral, abs(velocity.x) / MET_PPM)
            if (entity.body.isSensing(BodySense.FEET_ON_GROUND)) {
                groundedSamples++
                maxIntoFloor = max(maxIntoFloor, -velocity.y / MET_PPM)
            }
        }
        withClue("grounded samples") { groundedSamples shouldBeGreaterThan 0 }
        withClue("largest lateral speed $maxLateral tiles/s") { maxIntoFloor shouldBeLessThan maxLateral + 0.1f }
    }

    describe("a grounded body keeps its speed into the floor at its lateral speed") {
        it("DrillTankXT, after it wakes and patrols") {
            val tank = spawnOnFloor(DrillTankXT::class)
            rig.placePlayer(3f, 1f)
            rig.ticks(1f)
            rig.placePlayer(-20f, 1f)
            shouldHoldItsSpeedIntoTheFloor(tank, 10f)
        }

        it("RollingBot") {
            shouldHoldItsSpeedIntoTheFloor(spawnOnFloor(RollingBot::class), 10f)
        }

        it("Goomba") {
            shouldHoldItsSpeedIntoTheFloor(spawnOnFloor(Goomba::class), 10f)
        }

        it("GreenKoopa") {
            shouldHoldItsSpeedIntoTheFloor(spawnOnFloor(GreenKoopa::class), 10f)
        }

        it("RedKoopa") {
            shouldHoldItsSpeedIntoTheFloor(spawnOnFloor(RedKoopa::class), 45f)
        }

        it("GreenKoopaShell") {
            shouldHoldItsSpeedIntoTheFloor(spawnAt(GreenKoopaShell::class), 10f)
        }

        it("RedKoopaShell") {
            shouldHoldItsSpeedIntoTheFloor(spawnAt(RedKoopaShell::class), 10f)
        }

        it("StagedMoonLandingFlag") {
            shouldHoldItsSpeedIntoTheFloor(spawnAt(StagedMoonLandingFlag::class), 10f)
        }

        it("SpikeTooth") {
            shouldHoldItsSpeedIntoTheFloor(
                entity = spawnAt(SpikeTooth::class),
                seconds = 10f
            )
        }

        it("Spike with gravity on") {
            val spike = spawn(
                Spike::class,
                props(
                    ConstKeys.BOUNDS pairTo bounds(),
                    ConstKeys.GRAVITY_ON pairTo true,
                    ConstKeys.REGION pairTo "spike"
                )
            )
            shouldHoldItsSpeedIntoTheFloor(spike, 10f)
        }
    }

    describe("a body that walks off a ledge after a hold") {
        it("starts its fall level, not with the held speed into the floor") {
            rig.block(5f, 5f, 4f, 1f)
            val goomba = spawn(
                Goomba::class,
                props(ConstKeys.BOUNDS pairTo GameRectangle(6.5f * MET_PPM, 6f * MET_PPM, MET_PPM, MET_PPM))
            )
            rig.ticksUntil(1f) { goomba.body.isSensing(BodySense.FEET_ON_GROUND) } shouldBe true
            rig.ticksUntil(3f) { !goomba.body.isSensing(BodySense.FEET_ON_GROUND) } shouldBe true
            rig.tick()
            goomba.body.physics.velocity.y / MET_PPM shouldBeGreaterThan -1f
        }
    }
})
