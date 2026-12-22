package com.megaman.maverick.game.entities.special

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.audio.AudioComponent
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.IGameEntity
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.enemies.CanonHopper
import com.megaman.maverick.game.entities.projectiles.Bullet
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.ints.shouldBeGreaterThanOrEqual
import io.kotest.matchers.ints.shouldBeLessThan
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe

private const val SURFACE = 0f
private const val PAD_X = 0f
private const val PAD_CENTER_X = PAD_X + 1f
private const val STILL_BLOOM_TOP = 34f
private const val STILL_BLOOM_MIDDLE = 28f

class LilyPadTest : DescribeSpec({

    lateinit var rig: BayouRig
    lateinit var pad: LilyPad

    var stillFrameWidth = 0

    fun plant() = pad.sprites["plant"]!!

    fun plantBouncing(): Boolean {
        if (stillFrameWidth == 0) stillFrameWidth = plant().regionWidth
        return plant().regionWidth != stillFrameWidth
    }

    fun plantFrame(): Pair<String, Int> =
        (if (plantBouncing()) "bounce" else "still") to plant().regionX / plant().regionWidth

    beforeEach {
        rig = BayouRig()
        pad = rig.lilyPad(PAD_X, SURFACE)
        rig.tick()
        stillFrameWidth = 0
        plantBouncing()
    }

    afterEach { rig.tearDown() }

    fun shot(
        centerX: Float,
        centerY: Float,
        trajectory: Vector2,
        owner: IGameEntity? = rig.walker,
        gravity: Vector2? = null
    ): Bullet {
        val spawnProps = props(
            ConstKeys.POSITION pairTo Vector2(centerX, centerY),
            ConstKeys.TRAJECTORY pairTo trajectory.cpy().scl(BAYOU_PPM),
            ConstKeys.OWNER pairTo owner,
            "${ConstKeys.SPAWN}_${ConstKeys.RESIDUAL}" pairTo false
        )
        gravity?.let { spawnProps.put(ConstKeys.GRAVITY, it) }
        return rig.spawned(MegaEntityFactory.fetch(Bullet::class)!!, spawnProps)
    }

    fun levelShotAtBloom(speed: Float = 8f, owner: IGameEntity? = rig.walker) =
        shot(-BAYOU_PPM, SURFACE + STILL_BLOOM_MIDDLE, Vector2(speed, 0f), owner)

    fun Bullet.speed() = body.physics.velocity.len() / BAYOU_PPM

    fun Bullet.angle() = body.physics.velocity.angleDeg()


    describe("a player bounce") {
        it("happens at the bloom, above the spawn bounds") {
            pad.body.getY() shouldBe SURFACE + 18f
            rig.walker.place(PAD_CENTER_X - 0.5f, 2f)
            var bottomAtBounce = Float.NaN
            repeat(30) {
                val falling = rig.walker.body.physics.velocity.y <= 0f
                val bottom = rig.walker.body.getY()
                rig.tick()
                if (falling && rig.walker.body.physics.velocity.y > 0f && bottomAtBounce.isNaN()) bottomAtBounce = bottom
            }
            bottomAtBounce shouldBeGreaterThan SURFACE + 0.5f * BAYOU_PPM
        }

        it("splashes at the bottom of the spawn bounds, under the bloom") {
            rig.walker.place(PAD_CENTER_X - 0.5f, 2f)
            repeat(20) { rig.tick() }
            val splashes = rig.splashes()
            splashes.size shouldBe 1
            val sprite = splashes[0].defaultSprite
            sprite.y shouldBe SURFACE - 10f
            (sprite.x + sprite.width / 2f) shouldBe (PAD_CENTER_X * BAYOU_PPM plusOrMinus BAYOU_PPM / 2f)
        }

        it("plays no dink sound") {
            pad.getComponent(AudioComponent::class).shouldBeNull()
        }
    }

    describe("the sprites") {
        it("animate the plant and the ripple, with the plant below the mud fill and the mud surface") {
            val plant = pad.sprites["plant"]!!
            val ripple = pad.sprites["ripple"]!!
            val plantRegions = HashSet<Int>()
            val rippleRegions = HashSet<Int>()
            repeat(40) {
                rig.tick()
                pad.getComponent(SpritesComponent::class)!!.preProcess(0f)
                plantRegions.add(plant.regionX)
                rippleRegions.add(ripple.regionX)
            }
            plantRegions.size shouldBeGreaterThanOrEqual 2
            rippleRegions.size shouldBeGreaterThanOrEqual 2
            plant.priority.section shouldBe DrawingSection.PLAYGROUND
            plant.priority.value shouldBeLessThan Mud.FILL_PRIORITY
            ripple.priority.value shouldBe Mud.SURFACE_DECOR_PRIORITY
            plant.y shouldBeLessThan SURFACE
        }
    }

    describe("a straight shot") {
        it("keeps the usual shield deflection at a SpringBouncer") {
            rig.spawned(
                MegaEntityFactory.fetch(SpringBouncer::class)!!,
                props(ConstKeys.BOUNDS pairTo tilesRect(6f, 0f, 1f, 1f))
            )
            val bullet = shot(
                centerX = 5f * BAYOU_PPM,
                centerY = 0.5f * BAYOU_PPM,
                trajectory = Vector2(8f, 0f)
            )
            repeat(12) { rig.tick() }
            bullet.body.physics.velocity.x shouldBeLessThan 0f
            bullet.body.physics.velocity.y shouldBe 5f * BAYOU_PPM
            rig.splashes().size shouldBe 0
        }

        it("flies 45 degrees up at the same speed when it is level, and the pad springs") {
            val bullet = levelShotAtBloom()
            repeat(10) { rig.tick() }
            bullet.angle() shouldBe (45f plusOrMinus 0.5f)
            bullet.speed() shouldBe (8f plusOrMinus 0.01f)
            rig.splashes().size shouldBe 1
            plantBouncing() shouldBe true
        }

        it("turns the same way for an enemy's shot") {
            val enemy = MegaEntityFactory.fetch(CanonHopper::class)!!
            val bullet = levelShotAtBloom(owner = enemy)
            repeat(10) { rig.tick() }
            bullet.angle() shouldBe (45f plusOrMinus 0.5f)
        }

        it("flies 45 degrees up at the same speed when it is falling") {
            val bullet = shot(-BAYOU_PPM, SURFACE + STILL_BLOOM_MIDDLE + 8f, Vector2(8f, -4f))
            repeat(10) { rig.tick() }
            bullet.angle() shouldBe (45f plusOrMinus 0.5f)
            bullet.speed() shouldBe (Vector2.len(8f, 4f) plusOrMinus 0.01f)
        }

        it("flies back up when it falls straight down") {
            val bullet = shot(PAD_CENTER_X * BAYOU_PPM, 2f * BAYOU_PPM, Vector2(0f, -8f))
            repeat(15) { rig.tick() }
            bullet.body.physics.velocity.x shouldBe 0f
            bullet.body.physics.velocity.y shouldBe (8f * BAYOU_PPM plusOrMinus 0.01f)
        }

        it("passes through the bloom when it is rising") {
            val bullet = shot(-BAYOU_PPM, SURFACE + 14f, Vector2(8f, 2f))
            repeat(20) { rig.tick() }
            bullet.body.physics.velocity shouldBe Vector2(8f, 2f).scl(BAYOU_PPM)
            bullet.body.getX() shouldBeGreaterThan PAD_CENTER_X * BAYOU_PPM
            rig.splashes().size shouldBe 0
        }

        it("passes through the bloom when it has gravity") {
            val bullet = shot(-BAYOU_PPM, SURFACE + STILL_BLOOM_MIDDLE, Vector2(8f, 0f), gravity = Vector2(0f, -0.01f))
            repeat(25) { rig.tick() }
            bullet.body.physics.velocity.x shouldBe 8f * BAYOU_PPM
            bullet.body.getX() shouldBeGreaterThan PAD_CENTER_X * BAYOU_PPM
            rig.splashes().size shouldBe 0
        }
    }

    describe("the drawn bloom") {
        it("does not turn a shot under the bloom, through the stem") {
            val bullet = shot(-BAYOU_PPM, SURFACE + 14f, Vector2(8f, 0f))
            repeat(30) { rig.tick() }
            bullet.body.physics.velocity shouldBe Vector2(8f, 0f).scl(BAYOU_PPM)
            bullet.body.getX() shouldBeGreaterThan 2f * BAYOU_PPM
        }

        it("does not turn a shot that falls beside it") {
            val bullet = shot((PAD_X + 2.4f) * BAYOU_PPM, 2f * BAYOU_PPM, Vector2(0f, -8f))
            repeat(20) { rig.tick() }
            bullet.body.physics.velocity shouldBe Vector2(0f, -8f).scl(BAYOU_PPM)
        }

        fun tickToBounceFrame(index: Int) {
            levelShotAtBloom()
            var guard = 0
            while (plantFrame() != ("bounce" to index)) {
                rig.tick()
                guard++
                guard shouldBeLessThan 30
            }
        }

        it("turns a shot only where the current animation frame draws it") {
            tickToBounceFrame(2)
            val high = shot(PAD_CENTER_X * BAYOU_PPM - 20f, SURFACE + 42f, Vector2(8f, 0f))
            rig.tick()
            high.angle() shouldBe (45f plusOrMinus 0.5f)
        }

        it("lets a shot pass at the still bloom's height when the current frame draws the bloom higher") {
            tickToBounceFrame(2)
            val low = shot(PAD_CENTER_X * BAYOU_PPM - 20f, SURFACE + STILL_BLOOM_MIDDLE - 4f, Vector2(8f, 0f))
            rig.tick()
            low.body.physics.velocity shouldBe Vector2(8f, 0f).scl(BAYOU_PPM)
        }
    }

    describe("a turned shot") {
        it("is snapped centred on the bloom with its bottom on the bloom top, and draws no slide") {
            val bullet = levelShotAtBloom()
            var guard = 0
            while (bullet.body.physics.velocity.y == 0f) {
                rig.engine.update(rig.services.settings.performance.fixedStep)
                guard++
                guard shouldBeLessThan 100
            }
            bullet.body.getCenter(Vector2()).x shouldBe (PAD_CENTER_X * BAYOU_PPM plusOrMinus 0.01f)
            bullet.body.getY() shouldBe (SURFACE + STILL_BLOOM_TOP plusOrMinus 0.01f)
            bullet.body.getStepMove(Vector2()) shouldBe Vector2.Zero
        }

        it("keeps the speed a clamped bullet visibly flew at") {
            val bullet = levelShotAtBloom(speed = 20f)
            rig.tick()
            val visible = bullet.speed()
            visible shouldBe (10f plusOrMinus 0.01f)
            repeat(15) { rig.tick() }
            bullet.angle() shouldBe (45f plusOrMinus 0.5f)
            bullet.speed() shouldBe (visible plusOrMinus 0.01f)
        }
    }

    describe("the bounce restart") {
        fun hitTicks(fire: (Int) -> Unit, total: Int): List<Int> {
            val hits = ArrayList<Int>()
            var count = rig.splashes().size
            for (tick in 0 until total) {
                fire(tick)
                rig.tick()
                val now = rig.splashes().size
                if (now > count) hits.add(tick)
                count = now
            }
            return hits
        }

        fun fireAt(vararg ticks: Int): (Int) -> Unit = { tick ->
            if (tick in ticks) shot(PAD_CENTER_X * BAYOU_PPM - 20f, SURFACE + STILL_BLOOM_MIDDLE, Vector2(8f, 0f))
        }

        it("does not restart for a shot before the bounce has run 0.15 s, which is still turned") {
            val shots = ArrayList<Bullet>()
            val hits = hitTicks({ tick ->
                if (tick == 0 || tick == 4) shots.add(
                    shot(PAD_CENTER_X * BAYOU_PPM - 20f, SURFACE + STILL_BLOOM_MIDDLE, Vector2(8f, 0f))
                )
            }, total = 8)
            hits.size shouldBe 1
            shots[1].body.physics.velocity.y shouldBeGreaterThan 0f
        }

        it("restarts for a shot once the bounce has run 0.15 s") {
            hitTicks(fireAt(0, 10), total = 14).zipWithNext { a, b -> b - a } shouldBe listOf(10)
        }

        it("restarts for a shot once the bounce has finished") {
            hitTicks(fireAt(0, 20), total = 24).zipWithNext { a, b -> b - a } shouldBe listOf(20)
        }

        it("always restarts for a player who lands") {
            rig.walker.place(PAD_CENTER_X - 0.5f, (STILL_BLOOM_TOP + 5f) / BAYOU_PPM)
            val hits = hitTicks(fireAt(0), total = 12)
            hits.size shouldBe 2
            (hits[1] - hits[0]) shouldBeLessThan 9
        }
    }
})
