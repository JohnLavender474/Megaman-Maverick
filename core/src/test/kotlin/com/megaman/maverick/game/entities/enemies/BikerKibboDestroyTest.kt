package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.world.body.IBody
import com.maverick.game.engine.world.body.IFixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.decorations.KibboBike
import com.megaman.maverick.game.entities.explosions.Explosion
import com.megaman.maverick.game.entities.explosions.KibboRiderExplosion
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

private const val DESTROY_RIDE_SPEED = 8f * MET_PPM
private const val EXPLOSION_SECONDS = 8 * 0.08f
private const val BIKE_SOLID_SECONDS = 1f
private const val BIKE_LIFE_SECONDS = 1.5f
private const val TIME_TOLERANCE = 0.04f

private class DestroyDeltaSequence(val name: String, val deltas: FloatArray)

private val DESTROY_DELTA_SEQUENCES = arrayOf(
    DestroyDeltaSequence("30 fps", floatArrayOf(1f / 30f)),
    DestroyDeltaSequence("60 fps", floatArrayOf(1f / 60f)),
    DestroyDeltaSequence("90 fps", floatArrayOf(1f / 90f)),
    DestroyDeltaSequence("mixed", floatArrayOf(1f / 60f, 1f / 30f, 1f / 90f, 1f / 45f, 1f / 60f))
)

private class DeathSnapshot(val bottomCenter: Vector2, val velocityX: Float, val facing: Facing)

class BikerKibboDestroyTest : DescribeSpec({

    lateinit var rig: MetRig
    var time = 0f
    var frame = 0

    beforeEach {
        rig = MetRig(cameraTiles = 400f)
        time = 0f
        frame = 0
    }

    afterEach { rig.dispose() }

    fun biker(bottomCenterX: Float, bottomY: Float): BikerKibbo {
        val biker = MegaEntityFactory.fetch(BikerKibbo::class)!!
        biker.spawn(
            props(
                ConstKeys.ID pairTo 1,
                ConstKeys.BOUNDS pairTo GameRectangle(
                    (bottomCenterX - 1f) * MET_PPM, bottomY * MET_PPM, 2f * MET_PPM, 1.5f * MET_PPM
                ),
                ConstKeys.CULL_OUT_OF_BOUNDS pairTo false,
                ConstKeys.CULL_EVENTS pairTo false
            )
        ) shouldBe true
        rig.engine.update(0f)
        return biker
    }

    fun step(sequence: DestroyDeltaSequence): Float {
        val delta = sequence.deltas[frame % sequence.deltas.size]
        rig.engine.update(delta)
        time += delta
        frame++
        return delta
    }

    fun stepUntil(sequence: DestroyDeltaSequence, maxSeconds: Float, done: () -> Boolean): Boolean {
        val end = time + maxSeconds
        while (time < end) {
            if (done()) return true
            step(sequence)
        }
        return done()
    }

    fun longFloor() = rig.block(-100f, -1f, 300f, 1f)

    fun placePlayerCenter(x: Float) = rig.placePlayer(x - rig.playerBody.getWidth() / 2f / MET_PPM, 0f)

    fun bikes() = rig.liveOf<KibboBike>(KibboBike.TAG)

    fun explosions() = rig.liveOf<KibboRiderExplosion>(KibboRiderExplosion.TAG)

    fun bottomCenter(body: IBody) =
        Vector2(body.getPositionPoint(Position.BOTTOM_CENTER))

    fun killAndSplit(sequence: DestroyDeltaSequence, biker: BikerKibbo): DeathSnapshot {
        biker.depleteHealth()
        step(sequence)
        val snapshot = DeathSnapshot(bottomCenter(biker.body), biker.body.physics.velocity.x, biker.facing)
        withClue("no split before the spawn queue runs") { bikes().size shouldBe 0 }
        step(sequence)
        withClue("the biker is gone") { biker.existenceState.liveNow shouldBe false }
        return snapshot
    }

    fun bikeHidden(bike: KibboBike, delta: Float): Boolean {
        bike.getComponent(SpritesComponent::class)!!.preProcess(delta)
        return bike.sprites[KibboBike.TAG]!!.hidden
    }

    fun bikeKey(bike: KibboBike): String {
        val animator = bike.getComponent(AnimationsComponent::class)!!.getAnimator(KibboBike.TAG) as Animator
        return animator.keySupplier(animator.currentKey)!!
    }

    fun rideRight(sequence: DestroyDeltaSequence): BikerKibbo {
        longFloor()
        placePlayerCenter(150f)
        val biker = biker(0f, 0f)
        stepUntil(sequence, 3f) { biker.state == BikerKibboState.RIDE } shouldBe true
        step(sequence)
        return biker
    }

    describe("BikerKibbo destroy") {
        for (sequence in DESTROY_DELTA_SEQUENCES) {
            it("splits into a bike and a rider explosion at the biker, with its facing and speed: ${sequence.name}") {
                val biker = rideRight(sequence)
                val death = killAndSplit(sequence, biker)
                death.velocityX shouldBe (DESTROY_RIDE_SPEED plusOrMinus 0.01f)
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
                bike.body.physics.velocity.x shouldBe (death.velocityX plusOrMinus 0.01f)
                val explosionAt = bottomCenter(explosion.body)
                withClue("explosion at the biker") {
                    explosionAt.x shouldBe (death.bottomCenter.x plusOrMinus 0.01f)
                    explosionAt.y shouldBe (death.bottomCenter.y plusOrMinus 0.01f)
                }
                val bikeAt = bottomCenter(bike.body)
                withClue("bike at the biker, plus at most one step of motion") {
                    (bikeAt.x - death.bottomCenter.x) shouldBeGreaterThan -0.01f
                    (bikeAt.x - death.bottomCenter.x) shouldBeLessThan DESTROY_RIDE_SPEED / 30f + 0.01f
                    bikeAt.y shouldBe (death.bottomCenter.y plusOrMinus 0.5f)
                }
            }

            it("leaves a still bike when the biker dies in REV: ${sequence.name}") {
                longFloor()
                placePlayerCenter(-60f)
                val biker = biker(0f, 0f)
                stepUntil(sequence, 0.3f) { biker.body.isSensing(BodySense.FEET_ON_GROUND) } shouldBe true
                biker.state shouldBe BikerKibboState.REV
                val death = killAndSplit(sequence, biker)
                death.velocityX shouldBe 0f
                val bike = bikes().single()
                bike.facing shouldBe Facing.LEFT
                explosions().single().facing shouldBe Facing.LEFT
                bike.body.physics.velocity.x shouldBe 0f
                val startX = bike.body.getX()
                repeat(20) { step(sequence) }
                withClue("the bike does not move") { bike.body.getX() shouldBe (startX plusOrMinus 0.01f) }
                withClue("the bike stands on the floor") { bikeKey(bike) shouldBe "ride" }
            }

            it("keeps the explosion where the rider died while the bike rolls on: ${sequence.name}") {
                val biker = rideRight(sequence)
                killAndSplit(sequence, biker)
                val bike = bikes().single()
                val explosion = explosions().single()
                val explosionStart = bottomCenter(explosion.body)
                val spawnTime = time
                while (explosion.existenceState.liveNow) {
                    withClue("explosion still at $time s") {
                        val at = bottomCenter(explosion.body)
                        at.x shouldBe (explosionStart.x plusOrMinus 0.01f)
                        at.y shouldBe (explosionStart.y plusOrMinus 0.01f)
                    }
                    step(sequence)
                    (time - spawnTime < 2f) shouldBe true
                }
                withClue("explosion life") {
                    (time - spawnTime) shouldBe (EXPLOSION_SECONDS plusOrMinus TIME_TOLERANCE)
                }
                withClue("the bike rolled away") {
                    (bike.body.getCenter().x - explosionStart.x) shouldBeGreaterThan 3f * MET_PPM
                }
                explosions().size shouldBe 0
            }

            it("blinks after the solid time, then is destroyed: ${sequence.name}") {
                val biker = rideRight(sequence)
                killAndSplit(sequence, biker)
                val bike = bikes().single()
                val spawnTime = time
                var hiddenSeen = false
                var shownWhileBlinking = false
                while (bike.existenceState.liveNow) {
                    val delta = step(sequence)
                    if (!bike.existenceState.liveNow) break
                    val age = time - spawnTime
                    val hidden = bikeHidden(bike, delta)
                    if (age < BIKE_SOLID_SECONDS - TIME_TOLERANCE)
                        withClue("solid at $age s") { hidden shouldBe false }
                    else if (age > BIKE_SOLID_SECONDS + TIME_TOLERANCE) {
                        if (hidden) hiddenSeen = true else shownWhileBlinking = true
                    }
                    (age < 3f) shouldBe true
                }
                withClue("bike life") { (time - spawnTime) shouldBe (BIKE_LIFE_SECONDS plusOrMinus TIME_TOLERANCE) }
                withClue("hidden in the blink") { hiddenSeen shouldBe true }
                withClue("shown in the blink") { shownWhileBlinking shouldBe true }
            }

            it("stops the bike at a wall: ${sequence.name}") {
                longFloor()
                rig.block(8f, 0f, 1f, 6f)
                placePlayerCenter(150f)
                val biker = biker(0f, 0f)
                stepUntil(sequence, 3f) { biker.state == BikerKibboState.RIDE } shouldBe true
                killAndSplit(sequence, biker)
                val bike = bikes().single()
                withClue("bike stops, maxX ${bike.body.getMaxX() / MET_PPM}") {
                    stepUntil(sequence, 1f) { bike.body.physics.velocity.x == 0f } shouldBe true
                }
                val stopX = bike.body.getMaxX()
                withClue("stopped at the wall") { stopX shouldBe (8f * MET_PPM plusOrMinus 0.1f * MET_PPM) }
                repeat(10) { step(sequence) }
                bike.body.getMaxX() shouldBe (stopX plusOrMinus 0.01f)
                bike.body.physics.velocity.x shouldBe 0f
            }
        }

        it("gives the bike no damager, no damageable and no body fixture") {
            val sequence = DESTROY_DELTA_SEQUENCES[1]
            val biker = rideRight(sequence)
            killAndSplit(sequence, biker)
            val bike = bikes().single()
            val types = Array<IFixture>()
            for (type in arrayOf(FixtureType.DAMAGER, FixtureType.DAMAGEABLE, FixtureType.BODY)) {
                types.clear()
                withClue("$type fixtures") { bike.body.getFixtures(types, type).size shouldBe 0 }
            }
        }

        it("shows the jump pose in the air and the ride pose after it lands") {
            val sequence = DESTROY_DELTA_SEQUENCES[1]
            longFloor()
            placePlayerCenter(150f)
            val biker = biker(0f, 4f)
            step(sequence)
            biker.body.isSensing(BodySense.FEET_ON_GROUND) shouldBe false
            killAndSplit(sequence, biker)
            val bike = bikes().single()
            bikeKey(bike) shouldBe "jump"
            stepUntil(sequence, 1f) { bike.body.isSensing(BodySense.FEET_ON_GROUND) } shouldBe true
            bikeKey(bike) shouldBe "ride"
        }

        it("spawns neither a bike nor an explosion on a destroy that is not a health depletion") {
            val sequence = DESTROY_DELTA_SEQUENCES[1]
            val biker = rideRight(sequence)
            biker.destroy()
            repeat(5) { step(sequence) }
            biker.existenceState.liveNow shouldBe false
            bikes().size shouldBe 0
            explosions().size shouldBe 0
            rig.liveOf<Explosion>(Explosion.TAG).size shouldBe 0
        }
    }
})
