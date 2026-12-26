package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.world.body.IBody
import com.maverick.game.engine.world.body.IFixture
import com.megaman.maverick.game.DELTA_SEQUENCES
import com.megaman.maverick.game.DeltaSequence
import com.megaman.maverick.game.DeltaSequenceStepper
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.decorations.KibboBike
import com.megaman.maverick.game.entities.explosions.Explosion
import com.megaman.maverick.game.entities.explosions.KibboRiderExplosion
import com.megaman.maverick.game.entities.state.mapObjectId
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.world.body.getPositionPoint
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.isSensing
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe
import kotlin.math.round

private const val EXPLOSION_SECONDS = 8 * 0.08f
private const val BIKE_DECEL = 16f * MET_PPM
private const val BIKE_STOP_SECONDS = BIKER_RIDE_SPEED / BIKE_DECEL
private const val BIKE_STOP_DISTANCE = BIKER_RIDE_SPEED * BIKER_RIDE_SPEED / (2f * BIKE_DECEL)
private const val TIME_TOLERANCE = 0.04f
private const val MAX_KILL_SECONDS = 0.4f

private class DeathSnapshot(val bottomCenter: Vector2, val velocityX: Float, val facing: Facing)

class BikerKibboDestroyTest : DescribeSpec({

    lateinit var rig: MetRig
    lateinit var stepper: DeltaSequenceStepper

    beforeEach {
        rig = MetRig(cameraTiles = 400f)
        stepper = DeltaSequenceStepper(rig.engine)
    }

    afterEach { rig.dispose() }

    fun passSpawnDelay() = rig.services.updatables.values().toList().forEach { it.update(1.1f) }

    fun bikes() = rig.liveOf<KibboBike>(KibboBike.TAG)

    fun explosions() = rig.liveOf<KibboRiderExplosion>(KibboRiderExplosion.TAG)

    fun bottomCenter(body: IBody) =
        Vector2(body.getPositionPoint(Position.BOTTOM_CENTER))

    fun killWithShots(sequence: DeltaSequence, biker: BikerKibbo) {
        val end = stepper.time + MAX_KILL_SECONDS
        while (!biker.isHealthDepleted()) {
            withClue("the shots kill the biker in time") { stepper.time shouldBeLessThan end }
            withClue("no split while the biker has health") {
                bikes().size shouldBe 0
                explosions().size shouldBe 0
            }
            if (!biker.invincible) {
                val center = biker.body.getCenter()
                rig.chargedShot(
                    full = true,
                    x = center.x / MET_PPM,
                    y = center.y / MET_PPM,
                    direction = biker.facing.value.toFloat()
                )
            }
            stepper.step(sequence)
        }
    }

    fun killAndSplit(sequence: DeltaSequence, biker: BikerKibbo): DeathSnapshot {
        killWithShots(
            sequence = sequence,
            biker = biker
        )
        val snapshot = DeathSnapshot(
            bottomCenter = bottomCenter(biker.body),
            velocityX = biker.body.physics.velocity.x,
            facing = biker.facing
        )
        withClue("no split before the spawn queue runs") {
            bikes().size shouldBe 0
            explosions().size shouldBe 0
        }
        stepper.step(sequence)
        withClue("the biker is gone") { biker.existenceState.liveNow shouldBe false }
        return snapshot
    }

    fun bikeHidden(bike: KibboBike, delta: Float): Boolean {
        bike.getComponent(SpritesComponent::class)!!.preProcess(delta)
        return bike.sprites[KibboBike.TAG]!!.hidden
    }

    fun rideRight(sequence: DeltaSequence): BikerKibbo {
        rig.longFloor()
        rig.placePlayerCenter(
            x = 150f,
            y = 0f
        )
        val biker = rig.biker(
            bottomCenterX = 0f,
            bottomY = 0f
        )
        stepper.stepUntil(
            sequence = sequence,
            maxSeconds = 3f
        ) { biker.shownMove() == BikerKibboMove.RIDE } shouldBe true
        stepper.step(sequence)
        return biker
    }

    describe("BikerKibbo destroy") {
        for (sequence in DELTA_SEQUENCES) {
            it("splits into a bike and a rider explosion at the biker, with its facing and speed: ${sequence.name}") {
                val biker = rideRight(sequence)
                val death = killAndSplit(
                    sequence = sequence,
                    biker = biker
                )
                death.velocityX shouldBe (BIKER_RIDE_SPEED plusOrMinus 0.01f)
                death.facing shouldBe Facing.RIGHT
                val bikes = bikes()
                val explosions = explosions()
                bikes.size shouldBe 1
                explosions.size shouldBe 1
                withClue("no generic explosion") { rig.liveOf<Explosion>(Explosion.TAG).size shouldBe 0 }
                val bike = bikes[0]
                val explosion = explosions[0]
                bike.facing shouldBe death.facing
                explosion.facing shouldBe death.facing
                withClue("the biker's speed, less at most one frame of slow-down") {
                    bike.body.physics.velocity.x shouldBeLessThan death.velocityX + 0.01f
                    bike.body.physics.velocity.x shouldBeGreaterThan death.velocityX - BIKE_DECEL / 30f - 0.01f
                }
                val explosionAt = bottomCenter(explosion.body)
                withClue("explosion at the biker") {
                    explosionAt.x shouldBe (death.bottomCenter.x plusOrMinus 0.01f)
                    explosionAt.y shouldBe (death.bottomCenter.y plusOrMinus 0.01f)
                }
                val bikeAt = bottomCenter(bike.body)
                withClue("bike at the biker, plus at most one step of motion") {
                    (bikeAt.x - death.bottomCenter.x) shouldBeGreaterThan -0.01f
                    (bikeAt.x - death.bottomCenter.x) shouldBeLessThan BIKER_RIDE_SPEED / 30f + 0.01f
                    bikeAt.y shouldBe (death.bottomCenter.y plusOrMinus 0.5f)
                }
            }

            it("leaves a still bike when the biker dies in REV: ${sequence.name}") {
                rig.longFloor()
                rig.placePlayerCenter(
                    x = -60f,
                    y = 0f
                )
                val biker = rig.biker(
                    bottomCenterX = 0f,
                    bottomY = 0f
                )
                stepper.stepUntil(
                    sequence = sequence,
                    maxSeconds = 0.3f
                ) { biker.body.isSensing(BodySense.FEET_ON_GROUND) } shouldBe true
                biker.shownMove() shouldBe BikerKibboMove.REV
                val death = killAndSplit(
                    sequence = sequence,
                    biker = biker
                )
                death.velocityX shouldBe 0f
                val bike = bikes().single()
                bike.facing shouldBe Facing.LEFT
                explosions().single().facing shouldBe Facing.LEFT
                bike.body.physics.velocity.x shouldBe 0f
                val startX = bike.body.getX()
                repeat(20) { stepper.step(sequence) }
                withClue("the bike does not move") { bike.body.getX() shouldBe (startX plusOrMinus 0.01f) }
                withClue("the bike parks on the floor") { bike.animationKey(KibboBike.TAG) shouldBe "park" }
            }

            it("keeps the explosion where the rider died while the bike rolls on: ${sequence.name}") {
                val biker = rideRight(sequence)
                killAndSplit(
                    sequence = sequence,
                    biker = biker
                )
                val bike = bikes().single()
                val explosion = explosions().single()
                val explosionStart = bottomCenter(explosion.body)
                val spawnTime = stepper.time
                while (explosion.existenceState.liveNow) {
                    withClue("explosion still at ${stepper.time} s") {
                        val at = bottomCenter(explosion.body)
                        at.x shouldBe (explosionStart.x plusOrMinus 0.01f)
                        at.y shouldBe (explosionStart.y plusOrMinus 0.01f)
                    }
                    stepper.step(sequence)
                    (stepper.time - spawnTime < 2f) shouldBe true
                }
                withClue("explosion life") {
                    (stepper.time - spawnTime) shouldBe (EXPLOSION_SECONDS plusOrMinus TIME_TOLERANCE)
                }
                withClue("the bike rolled away") {
                    (bike.body.getCenter().x - explosionStart.x) shouldBeGreaterThan 1.5f * MET_PPM
                }
                explosions().size shouldBe 0
            }

            it("slows to a stop on the ground, then parks and stays: ${sequence.name}") {
                val biker = rideRight(sequence)
                killAndSplit(
                    sequence = sequence,
                    biker = biker
                )
                val bike = bikes().single()
                val startX = bike.body.getX()
                val spawnTime = stepper.time
                var lastSpeed = bike.body.physics.velocity.x
                stepper.stepUntil(
                    sequence = sequence,
                    maxSeconds = 2f
                ) {
                    val speed = bike.body.physics.velocity.x
                    withClue("speed never grows at ${stepper.time - spawnTime} s") {
                        (speed <= lastSpeed) shouldBe true
                    }
                    lastSpeed = speed
                    speed == 0f
                } shouldBe true
                withClue("time to stop") {
                    (stepper.time - spawnTime) shouldBe (BIKE_STOP_SECONDS plusOrMinus 2f * TIME_TOLERANCE)
                }
                withClue("stop distance") {
                    (bike.body.getX() - startX) shouldBe (BIKE_STOP_DISTANCE plusOrMinus 0.25f * MET_PPM)
                }
                val stopX = bike.body.getX()
                val stopTime = stepper.time
                while (stepper.time - stopTime < 5f) {
                    val delta = stepper.step(sequence)
                    withClue("parked at ${stepper.time - stopTime} s") {
                        bike.existenceState.liveNow shouldBe true
                        bikeHidden(
                            bike = bike,
                            delta = delta
                        ) shouldBe false
                        bike.body.getX() shouldBe (stopX plusOrMinus 0.01f)
                        bike.animationKey(KibboBike.TAG) shouldBe "park"
                    }
                }
            }

            it("stops the bike at a wall: ${sequence.name}") {
                rig.longFloor()
                rig.placePlayerCenter(
                    x = 150f,
                    y = 0f
                )
                val biker = rig.biker(
                    bottomCenterX = 0f,
                    bottomY = 0f
                )
                stepper.stepUntil(
                    sequence = sequence,
                    maxSeconds = 3f
                ) { biker.shownMove() == BikerKibboMove.RIDE } shouldBe true
                killAndSplit(
                    sequence = sequence,
                    biker = biker
                )
                val bike = bikes().single()
                val wallX = round(bike.body.getMaxX() / MET_PPM) + 1f
                rig.block(
                    x = wallX,
                    y = 0f,
                    width = 1f,
                    height = 6f
                )
                withClue("bike stops, maxX ${bike.body.getMaxX() / MET_PPM}") {
                    stepper.stepUntil(
                        sequence = sequence,
                        maxSeconds = 1f
                    ) { bike.body.physics.velocity.x == 0f } shouldBe true
                }
                val stopX = bike.body.getMaxX()
                withClue("stopped at the wall") { stopX shouldBe (wallX * MET_PPM plusOrMinus 0.1f * MET_PPM) }
                repeat(10) { stepper.step(sequence) }
                bike.body.getMaxX() shouldBe (stopX plusOrMinus 0.01f)
                bike.body.physics.velocity.x shouldBe 0f
            }
        }

        it("gives the bike no damager, no damageable and no body fixture") {
            val sequence = DELTA_SEQUENCES[1]
            val biker = rideRight(sequence)
            killAndSplit(
                sequence = sequence,
                biker = biker
            )
            val bike = bikes().single()
            val fixtures = Array<IFixture>()
            for (type in arrayOf(FixtureType.DAMAGER, FixtureType.DAMAGEABLE, FixtureType.BODY)) {
                fixtures.clear()
                withClue("$type fixtures") { bike.body.getFixtures(fixtures, type).size shouldBe 0 }
            }
        }

        it("shows the jump pose in the air and the park pose after it lands") {
            val sequence = DELTA_SEQUENCES[1]
            rig.longFloor()
            rig.placePlayerCenter(
                x = 150f,
                y = 0f
            )
            val biker = rig.biker(
                bottomCenterX = 0f,
                bottomY = 4f
            )
            stepper.step(sequence)
            biker.body.isSensing(BodySense.FEET_ON_GROUND) shouldBe false
            killAndSplit(
                sequence = sequence,
                biker = biker
            )
            val bike = bikes().single()
            bike.animationKey(KibboBike.TAG) shouldBe "jump"
            stepper.stepUntil(
                sequence = sequence,
                maxSeconds = 1f
            ) { bike.body.isSensing(BodySense.FEET_ON_GROUND) } shouldBe true
            bike.animationKey(KibboBike.TAG) shouldBe "park"
        }

        it("blocks a respawn of the same map object while its bike is live, after the spawn delay") {
            val sequence = DELTA_SEQUENCES[1]
            val biker = rideRight(sequence)
            killAndSplit(
                sequence = sequence,
                biker = biker
            )
            val bike = bikes().single()
            bike.mapObjectId shouldBe 1
            passSpawnDelay()
            withClue("same id, bike live") {
                rig.spawnBiker(
                    biker = MegaEntityFactory.fetch(BikerKibbo::class)!!,
                    id = 1,
                    bottomCenterX = 20f,
                    bottomY = 0f
                ) shouldBe false
            }
            bike.destroy()
            rig.engine.update(0f)
            bike.existenceState.liveNow shouldBe false
            withClue("same id, bike gone") {
                rig.spawnBiker(
                    biker = MegaEntityFactory.fetch(BikerKibbo::class)!!,
                    id = 1,
                    bottomCenterX = 20f,
                    bottomY = 0f
                ) shouldBe true
            }
        }

        it("lets a biker of another map object spawn while the bike is live") {
            val sequence = DELTA_SEQUENCES[1]
            val biker = rideRight(sequence)
            killAndSplit(
                sequence = sequence,
                biker = biker
            )
            bikes().single().existenceState.liveNow shouldBe true
            rig.spawnBiker(
                biker = MegaEntityFactory.fetch(BikerKibbo::class)!!,
                id = 2,
                bottomCenterX = 20f,
                bottomY = 0f
            ) shouldBe true
        }

        it("spawns neither a bike nor an explosion on a destroy that is not a health depletion") {
            val sequence = DELTA_SEQUENCES[1]
            val biker = rideRight(sequence)
            biker.destroy()
            repeat(5) { stepper.step(sequence) }
            biker.existenceState.liveNow shouldBe false
            bikes().size shouldBe 0
            explosions().size shouldBe 0
            rig.liveOf<Explosion>(Explosion.TAG).size shouldBe 0
        }
    }
})
