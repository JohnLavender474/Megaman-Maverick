package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.world.body.IFixture
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss
import com.megaman.maverick.game.world.body.FixtureType
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeGreaterThanOrEqual
import io.kotest.matchers.ints.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldStartWith
import kotlin.math.abs
import kotlin.math.sign

private const val NES = ConstVals.GAME_PX_PER_NES_PX
private const val TOL = 0.01f
private const val LAST_ART_PX = WilyShipThrusters.ART_FRAME_PX - 1
private const val DOWN_S = "phase_1/thruster_down_s"
private const val DOWN_M = "phase_1/thruster_down_m"
private const val DOWN_L = "phase_1/thruster_down_l"
private const val SIDE_L = "phase_1/thruster_side_l"
private const val FLY_IN_SPEED = WilyFinalBoss.Phase1ConstVals.FLY_IN_SPEED
private const val FLY_IN_SPEED_HARD = WilyFinalBoss.Phase1ConstVals.FLY_IN_SPEED_HARD
private const val FLY_BY = "phase_1/fly_by"
private const val TILT = "phase_1/tilt"
private const val HOVER = "phase_1/hover"
private const val LONG_FLY_IN_TILES = 24f
private val RETRO_LEAD_TICKS = Math.round(WilyFinalBoss.Phase1ConstVals.FLY_IN_RETRO_LEAD / STEP)
private val FRONT_KEYS = setOf(HOVER, "phase_1/shoot_missiles", "phase_1/shoot_missiles_up")

/** Moves each fly-in start [LONG_FLY_IN_TILES] beside its target: column 0 (fly_in_start_1 and _4) from the left. */
private fun longFlyIns(props: Properties) {
    listOf(1 to -1f, 2 to 1f, 3 to 1f, 4 to -1f).forEach { (i, side) ->
        val target = props.get("fly_in_target_$i", RectangleMapObject::class)!!.rectangle
        props.put(
            key = "fly_in_start_$i",
            value = RectangleMapObject(target.x + side * LONG_FLY_IN_TILES * T, target.y, target.width, target.height)
        )
    }
}

/** One drawn sprite after the sprite pre-process: its place, size, flip, and the key and frame of its animator. */
private class SpriteRead(sprite: GameSprite, val key: String?, val frame: Int?) {
    val hidden = sprite.hidden
    val x = sprite.x
    val y = sprite.y
    val width = sprite.width
    val flipX = sprite.isFlipX
}

/** The visible, moving ticks of one fly-in, then the ticks of the hover that follows it. */
private class FlyIn(val ticks: List<ThrusterRead>, val hover: List<ThrusterRead>) {
    val movingRight = ticks.first().velocityX > 0f
}

/**
 * The boss's active fixtures after a tick: each as its type and size in tiles ("SHIELD 4.0x4.0", "DAMAGEABLE r2.5"),
 * sorted, and the head (the one damageable circle): its radius and its x offset from the body center, in tiles (NaN
 * with no such head).
 */
private class FixturesRead(val boxes: List<String>, val headRadius: Float, val headOffsetX: Float)

private class ThrusterRead(
    val tick: Int,
    val ship: SpriteRead,
    val left: SpriteRead,
    val right: SpriteRead,
    val velocityX: Float,
    val velocityY: Float,
    val fixtures: FixturesRead
) {
    val speed: Float
        get() = kotlin.math.sqrt(velocityX * velocityX + velocityY * velocityY)
}

private fun Float.isWholeNesPx() = abs(this / NES - Math.round(this / NES)) < 0.001f

/** Expected flame offset from the ship sprite's corner, from an anchor and pivot in art px (y down). */
private fun expectedX(anchorX: Int, pivotCol: Int) = (anchorX - pivotCol) * NES

private fun expectedY(anchorY: Int, pivotRow: Int, frameHeight: Int) =
    WilyShipThrusters.ART_FRAME_PX * NES - (anchorY - pivotRow + frameHeight) * NES

class WilyFinalBossThrustersTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    beforeEach { rig = WilyFinalBossRig() }

    afterEach { rig.dispose() }

    fun animator(key: String) = rig.boss.getComponent(AnimationsComponent::class)!!.getAnimator(key) as Animator

    fun readSprite(key: String): SpriteRead {
        val sprite = rig.boss.getComponent(SpritesComponent::class)!!.sprites[key]
        val animator = animator(key)
        return SpriteRead(
            sprite = sprite,
            key = animator.currentKey,
            frame = animator.currentAnimation?.getIndex()
        )
    }

    fun readFixtures(): FixturesRead {
        val body = rig.boss.body
        val out = Array<IFixture>()
        body.getFixtures(out, FixtureType.DAMAGER, FixtureType.SHIELD, FixtureType.DAMAGEABLE, FixtureType.BODY)
        val active = out.filter { it.isActive() }
        val boxes = active.map { fixture ->
            when (val shape = fixture.getShape()) {
                is GameRectangle -> "${fixture.getType()} ${shape.getWidth() / T}x${shape.getHeight() / T}"
                is GameCircle -> "${fixture.getType()} r${shape.getRadius() / T}"
                else -> "${fixture.getType()} $shape"
            }
        }.sorted()
        // Phase 2 and the swoop have no head circle: NaN, which fails any head check
        val head = active.singleOrNull { it.getType() == FixtureType.DAMAGEABLE }?.getShape() as? GameCircle
            ?: return FixturesRead(
                boxes = boxes,
                headRadius = Float.NaN,
                headOffsetX = Float.NaN
            )
        return FixturesRead(
            boxes = boxes,
            headRadius = head.getRadius() / T,
            headOffsetX = (head.getX() - body.getCenter(Vector2()).x) / T
        )
    }

    fun tickAndRead(): ThrusterRead {
        rig.tick()
        rig.boss.getComponent(SpritesComponent::class)!!.preProcess(0f)
        val velocity = rig.boss.body.physics.velocity
        return ThrusterRead(
            tick = rig.tickIndex - 1,
            ship = readSprite(WilyFinalBoss.TAG),
            left = readSprite(WilyFinalBoss.THRUSTER_LEFT_POD),
            right = readSprite(WilyFinalBoss.THRUSTER_RIGHT_POD),
            velocityX = velocity.x / ConstVals.PPM,
            velocityY = velocity.y / ConstVals.PPM,
            fixtures = readFixtures()
        )
    }

    fun readUntil(maxSeconds: Float, reads: MutableList<ThrusterRead>, done: () -> Boolean) {
        var elapsed = 0f
        while (elapsed < maxSeconds && !done()) {
            reads.add(tickAndRead())
            elapsed += STEP
        }
    }

    fun spawnAndLand() {
        rig.landPlayers()
        rig.spawnBoss()
    }

    fun ThrusterRead.bothHidden() = left.hidden && right.hidden && left.key == null && right.key == null

    fun ThrusterRead.inFlight() = !ship.hidden && ship.key in setOf(FLY_BY, TILT) && speed > 0f

    /** Each fly-in that arrived: it ends on the tick the hover starts (key hover, velocity 0). */
    fun flyIns(reads: List<ThrusterRead>): List<FlyIn> = reads.indices.filter { i ->
        i > 0 && reads[i].ship.key == HOVER && reads[i].speed == 0f && reads[i - 1].inFlight()
    }.mapNotNull { arrival ->
        var start = arrival - 1
        while (start > 0 && reads[start - 1].inFlight()) start--
        val hover = reads.subList(arrival, minOf(arrival + 20, reads.size))
        if (hover.size < 20) null else FlyIn(
            ticks = reads.subList(start, arrival),
            hover = hover
        )
    }

    /** The damagers and shields of the drawn pose are exactly the boxes of its table in [WilyShipHitboxes]. */
    fun checkBoxes(fixtures: FixturesRead, pose: Array<WilyShipBreakupBox>) {
        val expected = pose.flatMap { box ->
            val size = "${(box.maxX - box.minX) * NES / T}x${(box.maxY - box.minY) * NES / T}"
            if (box.hasShield) listOf("DAMAGER $size", "SHIELD $size") else listOf("DAMAGER $size")
        }
        val boxes = fixtures.boxes.filter { it.startsWith("DAMAGER") || it.startsWith("SHIELD") }
        boxes shouldContainExactlyInAnyOrder expected
    }

    /** Fly-by fixtures: head r 3, 2 tiles to the front, and the boxes of the side view. */
    fun checkFlyByFixtures(fixtures: FixturesRead, velocityX: Float) {
        fixtures.headRadius shouldBe (3f plusOrMinus TOL)
        fixtures.headOffsetX shouldBe ((2f * velocityX.sign) plusOrMinus TOL)
        checkBoxes(
            fixtures = fixtures,
            pose = WilyShipHitboxes.SIDE_FLIGHT
        )
    }

    /** Front view fixtures: head r 2.5 centered, and the boxes of [pose]. */
    fun checkFrontFixtures(fixtures: FixturesRead, pose: Array<WilyShipBreakupBox>) {
        fixtures.headRadius shouldBe (2.5f plusOrMinus TOL)
        fixtures.headOffsetX shouldBe (0f plusOrMinus TOL)
        checkBoxes(
            fixtures = fixtures,
            pose = pose
        )
    }

    fun ThrusterRead.retroPod(): SpriteRead =
        listOf(left, right).single { it.key!!.startsWith("phase_1/thruster_side") }

    /** Checks the retro lead of one long fly-in at [fullSpeed]; tick by tick, and just before and just inside it. */
    fun checkRetroLead(flyIn: FlyIn, fullSpeed: Float) {
        val ticks = flyIn.ticks
        val slowDownStart = ticks.indexOfFirst { it.speed < fullSpeed - TOL }
        val retroStart = ticks.indexOfFirst { it.ship.key == TILT }
        withClue("a cruise, a retro lead and a slow-down") {
            (retroStart > 0 && slowDownStart - RETRO_LEAD_TICKS - 2 >= 0) shouldBe true
            (slowDownStart > retroStart) shouldBe true
        }
        withClue("the retro starts ${slowDownStart - retroStart} ticks before the slow-down") {
            abs(slowDownStart - retroStart - RETRO_LEAD_TICKS) shouldBeLessThanOrEqual 1
        }

        fun checkCruise(read: ThrusterRead) {
            read.ship.key shouldBe FLY_BY
            read.speed shouldBe (fullSpeed plusOrMinus TOL)
            read.left.hidden shouldBe true
            read.right.key shouldBe SIDE_L
        }

        fun checkRetro(read: ThrusterRead) {
            read.ship.key shouldBe TILT
            val retro = read.retroPod()
            val trailing = listOf(read.left, read.right).single { it !== retro }
            retro.key shouldBe WilyShipThrusters.animKey(
                strip = WilyShipFlameStrip.SIDE,
                tier = WilyShipThrusters.tierFor(read.speed)
            )
            trailing.key shouldBe DOWN_S
            withClue("the retro points forward") { retro.flipX shouldBe (read.velocityX < 0f) }
            val retroCenterX = retro.x + retro.width / 2f
            val shipCenterX = read.ship.x + WilyShipThrusters.ART_FRAME_PX * NES / 2f
            withClue("the retro is on the leading side") {
                (retroCenterX - shipCenterX).sign shouldBe read.velocityX.sign
            }
        }

        val justBefore = ticks[slowDownStart - RETRO_LEAD_TICKS - 2]
        withClue("just before the retro lead, tick ${justBefore.tick}") {
            checkCruise(justBefore)
            checkFlyByFixtures(
                fixtures = justBefore.fixtures,
                velocityX = justBefore.velocityX
            )
        }
        val justInside = ticks[slowDownStart - RETRO_LEAD_TICKS + 2]
        val midSlowDown = ticks[(slowDownStart + ticks.size) / 2]
        withClue("just inside the retro lead, tick ${justInside.tick}") {
            checkRetro(justInside)
            justInside.retroPod().key shouldBe SIDE_L
            checkFrontFixtures(
                fixtures = justInside.fixtures,
                pose = WilyShipHitboxes.TILT
            )
            withClue("the same fixtures as in the slow-down (tick ${midSlowDown.tick})") {
                justInside.fixtures.boxes shouldBe midSlowDown.fixtures.boxes
            }
        }

        // A frame runs the body's pre-process (the fixtures) before the boss's update (the state, the pose), so the
        // fixtures of a tick follow the pose drawn on the tick before; the first tick follows the hidden delay.
        for (i in 1 until ticks.size) {
            val read = ticks[i]
            val drawnBefore = ticks[i - 1]
            withClue("fly-in tick ${read.tick} ($i): fixtures follow the pose drawn on tick ${drawnBefore.tick}") {
                if (drawnBefore.ship.key == TILT) checkFrontFixtures(
                    fixtures = read.fixtures,
                    pose = WilyShipHitboxes.TILT
                )
                else checkFlyByFixtures(
                    fixtures = read.fixtures,
                    velocityX = read.velocityX
                )
            }
        }

        ticks.forEachIndexed { i, read ->
            withClue("fly-in tick ${read.tick} ($i), v (${read.velocityX}, ${read.velocityY})") {
                when {
                    i < retroStart -> checkCruise(read)
                    i < slowDownStart -> {
                        read.speed shouldBe (fullSpeed plusOrMinus TOL)
                        checkRetro(read)
                        read.retroPod().key shouldBe SIDE_L
                    }

                    else -> checkRetro(read)
                }
            }
        }
        withClue("the slow-down still steps the retro down to M and S") {
            val tiers = ticks.drop(slowDownStart).map { it.retroPod().key }.toSet()
            tiers.contains(WilyShipThrusters.animKey(
                strip = WilyShipFlameStrip.SIDE,
                tier = WilyShipFlameTier.M
            )) shouldBe true
            tiers.contains(WilyShipThrusters.animKey(
                strip = WilyShipFlameStrip.SIDE,
                tier = WilyShipFlameTier.S
            )) shouldBe true
        }
        flyIn.hover.forEachIndexed { i, read ->
            withClue("hover after the fly-in, tick ${read.tick}") {
                read.ship.key shouldBe HOVER
                read.ship.flipX shouldBe false
                read.left.key shouldBe DOWN_S
                read.right.key shouldBe DOWN_S
                val pose = if (i == 0) WilyShipHitboxes.TILT else WilyShipHitboxes.hover(jawStep = 0)
                checkFrontFixtures(
                    fixtures = read.fixtures,
                    pose = pose
                )
            }
        }
    }

    describe("hover") {
        it("draws both pods down S at a constant, whole NES px offset from the ship, which follows the bob") {
            spawnAndLand()
            withClue("the first hover starts") { rig.ticksUntil(30f) { rig.animKey == "phase_1/hover" } shouldBe true }
            val reads = List(60) { tickAndRead() }.filter { it.ship.key in FRONT_KEYS && !it.ship.hidden }
            reads.size shouldBeGreaterThan 40
            withClue("the ship bobs") { reads.map { it.ship.y }.toSet().size shouldBeGreaterThanOrEqual 2 }
            reads.forEach { read ->
                withClue("tick ${read.tick}") {
                    read.left.hidden shouldBe false
                    read.right.hidden shouldBe false
                    read.left.key shouldBe DOWN_S
                    read.right.key shouldBe DOWN_S
                    val leftDx = read.left.x - read.ship.x
                    val leftDy = read.left.y - read.ship.y
                    leftDx.isWholeNesPx() shouldBe true
                    leftDy.isWholeNesPx() shouldBe true
                    leftDx shouldBe (expectedX(
                        anchorX = 64,
                        pivotCol = 7
                    ) plusOrMinus TOL)
                    leftDy shouldBe (expectedY(
                        anchorY = 163,
                        pivotRow = 0,
                        frameHeight = 32
                    ) plusOrMinus TOL)
                    read.right.x - read.ship.x shouldBe (expectedX(
                        anchorX = 191,
                        pivotCol = 7
                    ) plusOrMinus TOL)
                    read.right.y - read.ship.y shouldBe (expectedY(
                        anchorY = 163,
                        pivotRow = 0,
                        frameHeight = 32
                    ) plusOrMinus TOL)
                    read.left.width shouldBe (16 * NES plusOrMinus TOL)
                }
            }
            reads.forEach { read ->
                withClue("the right pod is one frame behind the left at tick ${read.tick}") {
                    read.right.frame shouldBe (read.left.frame!! + 1) % WilyShipThrusters.FRAME_COUNT
                }
            }
            withClue("the flames flicker") { reads.map { it.left.frame }.toSet().size shouldBe 2 }
        }

        it("hides both flames on the ticks the damage blink hides the ship, and while frozen") {
            spawnAndLand()
            withClue("the first hover starts") { rig.ticksUntil(30f) { rig.animKey == "phase_1/hover" } shouldBe true }
            withClue("the bullet hurts") { rig.hitWithBullet() shouldBe true }
            val blinking = List(40) { tickAndRead() }
            withClue("the ship blinks") { blinking.count { it.ship.hidden } shouldBeGreaterThan 0 }
            blinking.forEach { read ->
                withClue("blink tick ${read.tick}, ship hidden ${read.ship.hidden}") {
                    read.left.hidden shouldBe read.ship.hidden
                    read.right.hidden shouldBe read.ship.hidden
                }
            }

            rig.ticks(2f)
            rig.boss.frozen = true
            val frozen = List(30) { tickAndRead() }
            frozen.forEach { read ->
                withClue("frozen tick ${read.tick}") {
                    read.ship.key!!.endsWith("_frozen") shouldBe true
                    read.bothHidden() shouldBe true
                }
            }
        }
    }

    describe("fly-by and fly-in") {
        it("side pose moving: one rear side flame behind the ship in both directions; still: none") {
            spawnAndLand()
            val reads = mutableListOf<ThrusterRead>()
            fun moving(flipX: Boolean) = reads.any {
                it.ship.key == "phase_1/fly_by" && !it.ship.hidden && it.speed > 0f && it.ship.flipX == flipX
            }
            readUntil(
                maxSeconds = 240f,
                reads = reads
            ) { moving(flipX = true) && moving(flipX = false) }
            withClue("side flights both ways") { (moving(flipX = true) && moving(flipX = false)) shouldBe true }

            reads.filter { it.ship.key == "phase_1/fly_by" && !it.ship.hidden }.forEach { read ->
                withClue("tick ${read.tick}, vx ${read.velocityX}") {
                    if (read.speed == 0f) read.bothHidden() shouldBe true
                    else {
                        read.left.hidden shouldBe true
                        read.left.key shouldBe null
                        read.right.hidden shouldBe false
                        read.right.key shouldBe WilyShipThrusters.animKey(
                            strip = WilyShipFlameStrip.SIDE,
                            tier = WilyShipThrusters.tierFor(read.speed)
                        )
                        val shipFlipX = read.ship.flipX
                        read.right.flipX shouldBe shipFlipX
                        val anchorX = if (shipFlipX) LAST_ART_PX - 190 else 190
                        val pivotCol = if (shipFlipX) 31 else 0
                        read.right.x - read.ship.x shouldBe (expectedX(
                            anchorX = anchorX,
                            pivotCol = pivotCol
                        ) plusOrMinus TOL)
                        read.right.y - read.ship.y shouldBe (expectedY(
                            anchorY = 150,
                            pivotRow = 7,
                            frameHeight = 16
                        ) plusOrMinus TOL)
                        val flameCenterX = read.right.x + read.right.width / 2f
                        val shipCenterX = read.ship.x + WilyShipThrusters.ART_FRAME_PX * NES / 2f
                        withClue("the flame is at the rear of the drawn ship") {
                            (flameCenterX - shipCenterX).sign shouldBe if (shipFlipX) -1f else 1f
                        }
                    }
                }
            }
            withClue("an L rear flame at fly-by speed") { reads.count { it.right.key == SIDE_L } shouldBeGreaterThan 0 }
        }

        it("tilt standing (fly-by pre-launch): both down M; tilt moving (fly-in retro): a retro on the leading pod") {
            spawnAndLand()
            val reads = mutableListOf<ThrusterRead>()
            fun tilt(read: ThrusterRead) = read.ship.key == "phase_1/tilt" && !read.ship.hidden
            fun slowing(read: ThrusterRead) = tilt(read) && read.speed > 0f && read.speed <= FLY_IN_SPEED + TOL
            readUntil(
                maxSeconds = 240f,
                reads = reads
            ) {
                reads.any { tilt(it) && !slowing(it) } && reads.any { slowing(it) && abs(it.velocityX) > 0.01f }
            }

            val preLaunch = reads.filter { tilt(it) && !slowing(it) }
            withClue("a fly-by pre-launch") { preLaunch.size shouldBeGreaterThan 0 }
            preLaunch.forEach { read ->
                withClue("pre-launch tick ${read.tick}") {
                    read.left.key shouldBe DOWN_M
                    read.right.key shouldBe DOWN_M
                }
            }

            val slowDown = reads.filter { slowing(it) && abs(it.velocityX) > 0.01f }
            withClue("a fly-in retro") { slowDown.size shouldBeGreaterThan 0 }
            slowDown.forEach { read ->
                withClue("retro tick ${read.tick}, v (${read.velocityX}, ${read.velocityY})") {
                    val pods = listOf(read.left, read.right)
                    val retro = pods.single { it.key!!.startsWith("phase_1/thruster_side") }
                    val trailing = pods.single { it !== retro }
                    trailing.key shouldBe DOWN_S
                    retro.key shouldBe WilyShipThrusters.animKey(
                        strip = WilyShipFlameStrip.SIDE,
                        tier = WilyShipThrusters.tierFor(read.speed)
                    )
                    withClue("the retro points forward") { retro.flipX shouldBe (read.velocityX < 0f) }
                    val retroCenterX = retro.x + retro.width / 2f
                    val shipCenterX = read.ship.x + WilyShipThrusters.ART_FRAME_PX * NES / 2f
                    withClue("the retro is on the leading side") {
                        (retroCenterX - shipCenterX).sign shouldBe read.velocityX.sign
                    }
                }
            }
        }
    }

    describe("fly-in retro lead") {
        it("long fly-ins in both directions: tilt, retro L and tilt fixtures from the lead before the slow-down") {
            rig.dispose()
            rig = WilyFinalBossRig(editSpawnProps = ::longFlyIns)
            spawnAndLand()
            val reads = mutableListOf<ThrusterRead>()
            fun bothWays() = flyIns(reads).map { it.movingRight }.toSet().size == 2
            readUntil(
                maxSeconds = 240f,
                reads = reads
            ) { reads.size % 60 == 0 && bothWays() }
            val flyIns = flyIns(reads)
            withClue("fly-ins both ways") { flyIns.map { it.movingRight }.toSet() shouldBe setOf(true, false) }
            flyIns.forEach { flyIn ->
                withClue("fly-in moving right ${flyIn.movingRight}") {
                    checkRetroLead(
                        flyIn = flyIn,
                        fullSpeed = FLY_IN_SPEED
                    )
                }
            }
        }

        it("hard mode: the lead is the same time at the higher fly-in speed") {
            rig.dispose()
            rig = WilyFinalBossRig(
                hardMode = true,
                editSpawnProps = ::longFlyIns
            )
            spawnAndLand()
            val reads = mutableListOf<ThrusterRead>()
            readUntil(
                maxSeconds = 30f,
                reads = reads
            ) { flyIns(reads).isNotEmpty() }
            val flyIn = flyIns(reads).firstOrNull()
            withClue("the first fly-in") { (flyIn != null) shouldBe true }
            checkRetroLead(
                flyIn = flyIn!!,
                fullSpeed = FLY_IN_SPEED_HARD
            )
        }
    }

    describe("phase transition") {
        it("draws down S while breaking up, down L while flying up, none while hidden, in phase 2 or on a lost pod") {
            spawnAndLand()
            withClue("the first hover starts") { rig.ticksUntil(30f) { rig.animKey == "phase_1/hover" } shouldBe true }
            rig.killPhase()
            val reads = mutableListOf<ThrusterRead>()
            readUntil(
                maxSeconds = 20f,
                reads = reads
            ) { rig.animKey?.startsWith("phase_2") == true }
            withClue("phase 2 starts") { rig.animKey!! shouldStartWith "phase_2" }

            val phase1 = reads.filter {
                it.ship.key == "phase_1/hover" || it.ship.key?.startsWith(WilyShipBreakup.STAGE_REGION) == true
            }
            val rightPodLostKeys = setOf(WilyShipBreakup.STAGE_KEYS[3], WilyShipBreakup.STAGE_KEYS[4])
            phase1.forEachIndexed { i, read ->
                val flyUpStartsNext = read.velocityY == 0f && (phase1.getOrNull(i + 1)?.velocityY ?: 0f) > 0f
                val rightPodLost = read.ship.key in rightPodLostKeys
                withClue("tick ${read.tick}, ship ${read.ship.key} hidden ${read.ship.hidden}, vy ${read.velocityY}") {
                    if (rightPodLost && !read.ship.hidden) withClue("the right pod lost its thruster") {
                        read.right.hidden shouldBe true
                    }
                    when {
                        read.ship.hidden -> read.bothHidden() shouldBe true
                        read.velocityY > 0f -> {
                            read.left.key shouldBe DOWN_L
                            if (!rightPodLost) read.right.key shouldBe DOWN_L
                        }

                        flyUpStartsNext -> withClue("the tick the fly-up starts, before it sets the velocity") {
                            (read.left.key in setOf(DOWN_S, DOWN_L)) shouldBe true
                            if (!rightPodLost) read.right.key shouldBe read.left.key
                        }

                        else -> {
                            read.left.key shouldBe DOWN_S
                            if (!rightPodLost) read.right.key shouldBe DOWN_S
                        }
                    }
                }
            }
            val shown = phase1.filter { !it.ship.hidden }
            withClue("exploding in view") { shown.count { it.velocityY == 0f } shouldBeGreaterThan 0 }
            withClue("flying up in view") { shown.count { it.velocityY > 0f } shouldBeGreaterThan 0 }

            val phase2 = List(120) { tickAndRead() }
            phase2.forEach { read -> withClue("phase 2 tick ${read.tick}") { read.bothHidden() shouldBe true } }
        }
    }
})
