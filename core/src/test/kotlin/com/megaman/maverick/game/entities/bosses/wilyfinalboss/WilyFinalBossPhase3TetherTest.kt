package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.damage.IDamageableEntity
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.world.body.Fixture
import com.maverick.game.engine.world.body.IFixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.hazards.WilyMechFist
import com.megaman.maverick.game.entities.hazards.WilyMechFistState
import com.megaman.maverick.game.entities.hazards.WilyMechFistTetherJoint
import com.megaman.maverick.game.entities.megaman.components.MEGAMAN_BODY_HEIGHT
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getCenter
import com.megaman.maverick.game.world.body.setEntity
import com.megaman.maverick.game.world.contacts.rules.FeetBlockRule
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainAll
import io.kotest.matchers.shouldBe

private const val JOINTS = 4
private const val TETHER_PREFIX = "tether_"
private const val JOINT_RADIUS = WilyMechFistTetherJoint.BODY_RADIUS * T

/**
 * A joint moves at most this many times the fist's own step in a tick, plus [JOINT_STEP_SLACK_ART]: the move between
 * the rest layout and the path sweeps the joints faster than the fist (2.6 times at most, measured), a jump much more.
 * The slack covers the joints that slide while the fist holds still (the fist caps them at 2 art px a tick) and the
 * rounding to whole art px.
 */
private const val MAX_JOINT_STEP_RATIO = 3f
private const val JOINT_STEP_SLACK_ART = 4f
private const val PLAYER_UNDER_WRIST_X = 4f * T
private const val LANDING_DIP = T / 8f
private const val DAMAGER_SIDE_INSET = 4f * ConstVals.GAME_PX_PER_NES_PX
private const val MEGAMAN_HEIGHT = MEGAMAN_BODY_HEIGHT * T

/** The rig's floor: the ground rectangle is 1 tile tall at the room's bottom. */
private const val FLOOR_TOP = T

class WilyFinalBossPhase3TetherTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    afterEach { rig.dispose() }

    fun WilyFinalBossRig.toPhase3Fight() {
        toPhase3()
        landPlayers()
        tick()
    }

    fun WilyFinalBossRig.fistOn(side: WilyMechSide) = fists().singleOrNull { it.side == side }

    fun WilyFinalBossRig.joints(fist: WilyMechFist) = spawned.filter {
        it is WilyMechFistTetherJoint && it.existenceState.liveNow && it.owner === fist
    }.distinct().map { it as WilyMechFistTetherJoint }

    fun WilyFinalBossRig.allJoints() = spawned.filter {
        it is WilyMechFistTetherJoint && it.existenceState.liveNow
    }.distinct()

    fun WilyFinalBossRig.plateOf(fist: MegaGameEntity) = spawned.firstOrNull {
        it is Block && it.existenceState.liveNow && it.getProperty(ConstKeys.OWNER) === fist
    } as Block?

    fun fixture(joint: WilyMechFistTetherJoint, type: FixtureType): IFixture? {
        var found: IFixture? = null
        joint.body.forEachFixture { if (it.getType() == type && it.isActive()) found = it }
        return found
    }

    fun tetherSprites(fist: WilyMechFist): List<GameSprite> {
        val component = fist.getComponent(SpritesComponent::class)!!
        component.preProcess(0f)
        val byKey = HashMap<String, GameSprite>()
        for (entry in component.sprites) byKey[entry.key.toString()] = entry.value
        return (0 until byKey.keys.count { it.startsWith(TETHER_PREFIX) }).map { byKey["$TETHER_PREFIX$it"]!! }
    }

    /** The edge gaps in game px between neighbour joints of [fist], in chain order (the hazards keep it). */
    fun gaps(rig: WilyFinalBossRig, fist: WilyMechFist): List<Float> {
        val joints = rig.joints(fist)
        return (0 until joints.size - 1).map {
            joints[it].body.getCenter().dst(joints[it + 1].body.getCenter()) - 2f * JOINT_RADIUS
        }
    }

    describe("the tether's joints (owner, 2026-12-20)") {
        it("are 4, always shown, never wholly behind the fist, on whole NES px, with no jump, in every move") {
            val px = ConstVals.GAME_PX_PER_NES_PX
            val faults = ArrayList<String>()
            val seen = HashSet<WilyMechFistState>()
            var maxStep = 0f
            // A second fight with Mega Man under the left wrist: its slams pass over the wrist and hold there.
            for (playerX in listOf<Float?>(null, PLAYER_UNDER_WRIST_X)) {
                if (playerX != null) rig.dispose()
                rig = WilyFinalBossRig()
                rig.toPhase3Fight()
                if (playerX != null) rig.players[0].body.setCenter(playerX, 2f * T)
                val last = HashMap<WilyMechFist, List<Vector2>>()
                val lastFist = HashMap<WilyMechFist, Vector2>()
                rig.ticksUntil(60f) {
                    for (fist in rig.fists()) {
                        val at = "player x $playerX, tick ${rig.tickIndex}, ${fist.side} ${fist.state}"
                        seen.add(fist.state)
                        val sprites = tetherSprites(fist)
                        val joints = rig.joints(fist)
                        if (sprites.size != JOINTS) faults.add("$at: ${sprites.size} joint sprites")
                        if (joints.size != JOINTS) faults.add("$at: ${joints.size} joint hazards")
                        val shown = sprites.count { !it.hidden }
                        if (shown != JOINTS) faults.add("$at: $shown of ${sprites.size} joints shown")
                        for (sprite in sprites) if (sprite.x % px != 0f || sprite.y % px != 0f)
                            faults.add("$at: a joint at (${sprite.x}, ${sprite.y}) off the NES px grid")
                        val centers = joints.map { it.body.getCenter(Vector2()) }
                        for (i in centers.indices) {
                            val sprite = sprites.getOrNull(i) ?: continue
                            val drawn = Vector2(sprite.x + sprite.width / 2f, sprite.y + sprite.height / 2f)
                            if (drawn.dst(centers[i]) > 0.01f)
                                faults.add("$at: joint $i drawn at $drawn, hurts at ${centers[i]}")
                        }
                        val box = fist.body.getBounds()
                        for ((i, c) in centers.withIndex()) if (c.x - JOINT_RADIUS >= box.getX() &&
                            c.x + JOINT_RADIUS <= box.getMaxX() && c.y - JOINT_RADIUS >= box.getY() &&
                            c.y + JOINT_RADIUS <= box.getMaxY()
                        ) faults.add("$at: joint $i wholly behind the fist")
                        val before = last[fist]
                        val fistCenter = fist.body.getCenter(Vector2())
                        val fistStep = (lastFist[fist]?.dst(fistCenter) ?: 0f) / px
                        if (before != null && before.size == centers.size) for (i in centers.indices) {
                            val step = before[i].dst(centers[i]) / px
                            maxStep = maxOf(maxStep, step)
                            if (step > MAX_JOINT_STEP_RATIO * fistStep + JOINT_STEP_SLACK_ART)
                                faults.add("$at: joint $i jumped $step art px, the fist $fistStep")
                        }
                        last[fist] = centers
                        lastFist[fist] = fistCenter
                    }
                    false
                }
            }
            println("tether: largest joint step in a tick: $maxStep art px")
            faults.shouldBeEmpty()
            withClue("the minute shows every move") {
                seen shouldContainAll listOf(
                    WilyMechFistState.REST, WilyMechFistState.MOVE_AWAY, WilyMechFistState.AWAY,
                    WilyMechFistState.TELL, WilyMechFistState.FLY, WilyMechFistState.STUCK, WilyMechFistState.RETURN,
                    WilyMechFistState.RISE_TRACK, WilyMechFistState.HOLD, WilyMechFistState.SLAM
                )
            }
        }

        it("hurt Mega Man on touch and bounce his shots, but never while he stands on a fist's top plate") {
            rig = WilyFinalBossRig()
            rig.toPhase3Fight()
            val player = rig.players[0]
            val joints = rig.fists().flatMap { rig.joints(it) }
            joints.size shouldBe 2 * JOINTS
            for (joint in joints) withClue("joint of ${joint.owner!!.side}") {
                (fixture(joint, FixtureType.DAMAGER) != null) shouldBe true
                (fixture(joint, FixtureType.SHIELD) != null) shouldBe true
                (fixture(joint, FixtureType.DAMAGEABLE) == null) shouldBe true
                (joint is IDamageableEntity) shouldBe false
                joint.canDamage(player) shouldBe true
            }
            val left = rig.fistOn(WilyMechSide.LEFT)!!
            val right = rig.fistOn(WilyMechSide.RIGHT)!!
            val plate = rig.plateOf(left)!!
            val feet = Fixture(player.body, FixtureType.FEET, GameRectangle().setSize(T / 2f, T / 4f))
            feet.setEntity(player)
            player.body.addFixture(feet)
            player.body.setBottomCenterToPoint(plate.body.getBounds().getTopCenterPoint(Vector2()))
            var blockFixture: IFixture? = null
            plate.body.forEachFixture { if (it.getType() == FixtureType.BLOCK) blockFixture = it }
            FeetBlockRule.onBegin(feet, blockFixture!!, STEP)
            for (joint in joints) withClue("joint of ${joint.owner!!.side} vs a rider of the left fist") {
                joint.canDamage(player) shouldBe false
            }
            withClue("the other fist's punch still hurts the rider (ride response)") {
                right.canDamage(player) shouldBe true
            }
        }

        it("keep the top plate of a resting fist, the way onto it and the floor under it clear, and peek out") {
            rig = WilyFinalBossRig()
            rig.toPhase3Fight()
            val faults = ArrayList<String>()
            for (fist in rig.fists()) {
                fist.state shouldBe WilyMechFistState.REST
                val b = fist.body.getBounds()
                val top = b.getMaxY()
                val column = GameRectangle(b.getX() - T / 2f, top - LANDING_DIP, b.getWidth() + T, 3f * T)
                val knuckleX = if (fist.side == WilyMechSide.LEFT) b.getMaxX() - DAMAGER_SIDE_INSET
                else b.getX() - 1.5f * T
                val approach = GameRectangle(knuckleX, FLOOR_TOP, 1.5f * T + DAMAGER_SIDE_INSET, top + 3f * T)
                val floor = GameRectangle(b.getX(), FLOOR_TOP, b.getWidth(), MEGAMAN_HEIGHT)
                for ((i, joint) in rig.joints(fist).withIndex()) {
                    val at = "${fist.side} joint $i"
                    val shape = fixture(joint, FixtureType.DAMAGER)!!.getShape()
                    if (shape.overlaps(column)) faults.add("$at: over the top plate")
                    if (shape.overlaps(approach)) faults.add("$at: beside the knuckles")
                    if (shape.overlaps(floor)) faults.add("$at: in the headroom of the floor under the fist")
                    val c = joint.body.getCenter()
                    if (c.y - JOINT_RADIUS >= b.getY()) faults.add("$at: does not peek out under the fist")
                    if (c.x < b.getX() || c.x > b.getMaxX()) faults.add("$at: outside the fist's width")
                }
            }
            faults.shouldBeEmpty()
        }

        it("stand wider apart than Mega Man is tall on a tether stuck in the far wall") {
            rig = WilyFinalBossRig()
            rig.toPhase3Fight()
            val faults = ArrayList<String>()
            val range = HashMap<String, Pair<Float, Float>>()
            var wallSticks = 0
            rig.ticksUntil(60f) {
                for (fist in rig.fists()) {
                    if (fist.state == WilyMechFistState.REST) continue
                    val gaps = gaps(rig, fist)
                    if (gaps.isEmpty()) continue
                    val key = "${fist.state} ${fist.pose}"
                    val now = range[key]
                    range[key] = Pair(
                        minOf(now?.first ?: Float.MAX_VALUE, gaps.min()),
                        maxOf(now?.second ?: 0f, gaps.max())
                    )
                    if (fist.state == WilyMechFistState.STUCK && fist.pose == WilyMechFistPose.SIDE) {
                        wallSticks++
                        if (gaps.min() < MEGAMAN_HEIGHT)
                            faults.add("tick ${rig.tickIndex}, ${fist.side} ${fist.lane}: gap ${gaps.min()}")
                    }
                }
                false
            }
            for ((key, r) in range) println("tether gaps (art px), $key: ${r.first / 2f} to ${r.second / 2f}")
            withClue("a punch sticks in the far wall in the minute") { (wallSticks > 0) shouldBe true }
            faults.shouldBeEmpty()
        }

        it("go with a destroyed fist, come back with its replacement, and go at the defeat") {
            rig = WilyFinalBossRig()
            rig.toPhase3Fight()
            val fist = rig.fistOn(WilyMechSide.RIGHT)!!
            val old = rig.joints(fist)
            old.size shouldBe JOINTS
            rig.ticksUntil(10f) {
                if (fist.existenceState.liveNow) rig.hitFistWithBullet(fist)
                !fist.existenceState.liveNow
            } shouldBe true
            rig.tick()
            withClue("the old joints are gone") { old.none { it.existenceState.liveNow } shouldBe true }
            rig.ticksUntil(40f) { rig.fistOn(WilyMechSide.RIGHT) != null } shouldBe true
            rig.tick()
            val replacement = rig.fistOn(WilyMechSide.RIGHT)!!
            withClue("the replacement brings 4 joints") { rig.joints(replacement).size shouldBe JOINTS }
            rig.killPhase()
            rig.tick()
            withClue("no joint stays after the defeat") { rig.allJoints().shouldBeEmpty() }
        }
    }
})
