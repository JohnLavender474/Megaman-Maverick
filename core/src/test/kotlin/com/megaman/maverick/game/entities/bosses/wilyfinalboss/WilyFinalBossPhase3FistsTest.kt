package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.IGameEntity
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.hazards.WilyMechFist
import com.megaman.maverick.game.entities.hazards.WilyMechFistState
import com.megaman.maverick.game.entities.projectiles.WilyMechBurstOrb
import com.megaman.maverick.game.entities.projectiles.WilyMechCube
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getBounds
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainAll
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe

private const val REPLACE_DELAY = 6f
private const val EYE_HITS = 6
private const val EYE_HITS_HARD = 8
private const val PLAYER_WIDTH = 1f
private const val PLAYER_HEIGHT = 1.5f

private val HARMLESS_STATES = setOf(WilyMechFistState.STAND_UP, WilyMechFistState.ENTERING)

private val RED_STATES = setOf(
    WilyMechFistState.TELL,
    WilyMechFistState.FLY,
    WilyMechFistState.HOLD,
    WilyMechFistState.SLAM,
    WilyMechFistState.RAM_HOLD,
    WilyMechFistState.RAM
)

class WilyFinalBossPhase3FistsTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    afterEach { rig.dispose() }

    fun startFight(hardMode: Boolean = false) {
        rig = WilyFinalBossRig(
            hardMode = hardMode,
            stepsCannonOrbs = true
        )
        rig.toPhase3()
        rig.landPlayers()
        rig.tick()
    }

    fun solidBlockOf(fist: WilyMechFist) = rig.spawned.firstOrNull {
        it is Block && it.existenceState.liveNow && it.body.physics.collisionOn &&
            it.getProperty(ConstKeys.OWNER) === fist
    } as Block?

    fun isLiveShot(entity: IGameEntity) =
        (entity is WilyMechCube || entity is WilyMechBurstOrb) && entity.existenceState.liveNow

    fun eyeOpen(fist: WilyMechFist) = fist.state == WilyMechFistState.PALM && !fist.invincible

    fun untilEyeOpens(): WilyMechFist {
        withClue("a palm opens its eye") {
            rig.ticksUntil(120f) { rig.fists().any { eyeOpen(it) } } shouldBe true
        }
        return rig.fists().first { eyeOpen(it) }
    }

    /** Shoots the open eye in the palm until its fist is destroyed; returns the hits that counted. */
    fun destroyFist(fist: WilyMechFist): Int {
        var hits = 0
        withClue("the ${fist.side} fist is destroyed") {
            rig.ticksUntil(120f) {
                if (fist.existenceState.liveNow && rig.hitFistWithBullet(fist)) hits++
                !fist.existenceState.liveNow
            } shouldBe true
        }
        return hits
    }

    describe("the open eye in the palm") {
        for ((hardMode, expected) in listOf(false to EYE_HITS, true to EYE_HITS_HARD)) {
            it("takes $expected buster shots, and Wily loses no health (hard=$hardMode)") {
                startFight(hardMode = hardMode)
                destroyFist(untilEyeOpens()) shouldBe expected
                rig.boss.getCurrentHealth() shouldBe rig.boss.getMaxHealth()
            }
        }

        it("counts one shot once, also when the shot is still there after the pause of its hit") {
            startFight()
            val fist = untilEyeOpens()
            val before = fist.health
            val shot = rig.spawnBullet(
                position = fist.body.getBounds().getCenter(Vector2()),
                trajectory = Vector2()
            )
            fist.canBeDamagedBy(shot) shouldBe true
            fist.takeDamageFrom(shot)
            rig.ticks(WilyMechPalm.HIT_DUR + 0.1f)
            withClue("the eye takes hits again") { eyeOpen(fist) shouldBe true }
            fist.canBeDamagedBy(shot) shouldBe false
            rig.hitFistWithBullet(fist) shouldBe true
            fist.health shouldBe before - 2
        }
    }

    describe("a live fist") {
        for (hardMode in listOf(false, true)) {
            it("is a block in every state, hurts with its metal only in red, and takes hits only on the eye (hard=$hardMode)") {
                startFight(hardMode = hardMode)
                val faults = LinkedHashSet<String>()
                val seen = HashSet<WilyMechFistState>()
                var redTicks = 0
                val rider = GameRectangle()
                rig.ticksUntil(200f) {
                    val fists = rig.fists().filter { it.state !in HARMLESS_STATES }
                    for (fist in fists) {
                        seen.add(fist.state)
                        val damagers = fixturesOf(
                            entity = fist,
                            type = FixtureType.DAMAGER
                        )
                        val block = solidBlockOf(fist)
                        if (block == null) {
                            faults.add("${fist.state}: no block")
                            continue
                        }
                        if (fist.state == WilyMechFistState.STUCK && damagers.isNotEmpty())
                            faults.add("a stuck fist hurts")
                        if (fist.hurts) redTicks++
                        if (fist.hurts && fist.state !in RED_STATES) faults.add("${fist.state}: red")
                        if (fixturesOf(
                            entity = fist,
                            type = FixtureType.DAMAGEABLE
                        ).isNotEmpty() && fist.state != WilyMechFistState.PALM)
                            faults.add("${fist.state}: takes hits")
                        if (fist.pose != WilyMechFistPose.SIDE || fist.state == WilyMechFistState.PALM) continue
                        val bounds = block.body.getBounds()
                        rider.setSize(
                            width = PLAYER_WIDTH * T,
                            height = PLAYER_HEIGHT * T
                        )
                        rider.setPosition(
                            x = bounds.getX() + (bounds.getWidth() - rider.getWidth()) / 2f,
                            y = bounds.getMaxY() - 1f
                        )
                        val hurtsRider = damagers.any { it.getShape().overlaps(rider) }
                        if (hurtsRider != fist.hurts)
                            faults.add("${fist.state}: a rider is hurt $hurtsRider, the fist is red ${fist.hurts}")
                    }
                    if (fists.size == 2) {
                        val blocks = fists.mapNotNull { solidBlockOf(it) }
                        if (blocks.size == 2 && blocks[0].body.getBounds().overlaps(blocks[1].body.getBounds()))
                            faults.add("the fists overlap: ${fists.map { it.state }}")
                    }
                    false
                }
                faults.shouldBeEmpty()
                redTicks shouldBeGreaterThan 0
                seen shouldContainAll listOf(
                    WilyMechFistState.REST,
                    WilyMechFistState.FLY,
                    WilyMechFistState.SLAM,
                    WilyMechFistState.RAM,
                    WilyMechFistState.STUCK,
                    WilyMechFistState.PALM
                )
            }
        }

        it("squeezes Mega Man for the damage of a touch, and for none while it is stuck") {
            startFight()
            val player = rig.players[0]
            withClue("a fist sticks") {
                rig.ticksUntil(60f) { rig.fists().any { it.state == WilyMechFistState.STUCK } } shouldBe true
            }
            val fist = rig.fists().first { it.state == WilyMechFistState.STUCK }
            val before = player.getCurrentHealth()
            fist.crush(player)
            player.getCurrentHealth() shouldBe before
            withClue("the fist flies home") {
                rig.ticksUntil(10f) { fist.state == WilyMechFistState.RETURN } shouldBe true
            }
            fist.crush(player)
            (player.getCurrentHealth() < before) shouldBe true
        }
    }

    describe("a destroyed fist") {
        it("comes back after ${REPLACE_DELAY.toInt()} s or more, harmless and no block until it is whole, while the attacks go on") {
            startFight()
            val lost = untilEyeOpens()
            val side = lost.side
            destroyFist(lost)
            val destroyedAt = rig.tickIndex
            var attacked = false
            val faults = LinkedHashSet<String>()
            var enteredAt = -1
            val rests = rig.ticksUntil(60f) {
                val fist = rig.fists().singleOrNull { it.side == side }
                if (fist != null && enteredAt < 0) enteredAt = rig.tickIndex
                if (enteredAt < 0 && (rig.fists().any { it.hurts } || rig.spawned.any { isLiveShot(it) })) attacked = true
                if (fist != null && fist.state == WilyMechFistState.ENTERING) {
                    if (fixturesOf(
                        entity = fist,
                        type = FixtureType.DAMAGER
                    ).isNotEmpty()) faults.add("hurts while it enters")
                    if (solidBlockOf(fist) != null) faults.add("a block while it enters")
                }
                fist != null && fist.state !in HARMLESS_STATES
            }
            withClue("the replacement is whole") { rests shouldBe true }
            faults.shouldBeEmpty()
            ((enteredAt - destroyedAt) * STEP) shouldBeGreaterThanOrEqual REPLACE_DELAY
            withClue("the mech attacks while the fist is away") { attacked shouldBe true }
        }
    }
})
