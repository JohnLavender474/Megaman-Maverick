package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.IGameEntity
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.projectiles.WilyCapsuleOrb
import com.megaman.maverick.game.entities.projectiles.WilyMechBurstOrb
import com.megaman.maverick.game.entities.projectiles.WilyMechBurstOrbKind
import com.megaman.maverick.game.entities.projectiles.WilyMechBurstOrbState
import com.megaman.maverick.game.entities.projectiles.WilyMechBurstPiece
import com.megaman.maverick.game.entities.projectiles.WilyMechCube
import com.megaman.maverick.game.entities.projectiles.WilyMechElectricOrb
import com.megaman.maverick.game.entities.projectiles.WilyMechFistWave
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import kotlin.math.abs

private val SHOTS = listOf(
    WilyMechCube::class,
    WilyMechBurstOrb::class,
    WilyMechBurstPiece::class,
    WilyMechElectricOrb::class,
    WilyMechFistWave::class
)

/** The longest end of a shot after the defeat, in seconds: its last frames, and no more of its way. */
private const val SHOTS_END_MAX = 1f

private fun WilyFinalBossRig.shots(): List<IGameEntity> =
    spawned.filter { it.existenceState.liveNow && it::class in SHOTS }

private fun WilyFinalBossRig.lobbedOrb() = shots().filterIsInstance<WilyMechBurstOrb>().firstOrNull {
    it.kind == WilyMechBurstOrbKind.LOBBED && it.state == WilyMechBurstOrbState.FLYING
}

/** A red wave on the floor from [artX], to the right or the left. */
private fun WilyFinalBossRig.throwFloorWave(artX: Float, right: Boolean, crash: Int): WilyMechFistWave {
    val room = GameRectangle(0f, 0f, 16f * T, 14f * T)
    val position = WilyMechFistMotion.toGame(
        room = room,
        artX = artX,
        artY = WilyMechElectricAim.FLOOR_Y,
        out = Vector2()
    )
    val wave = MegaEntityFactory.fetch(WilyMechFistWave::class)!!
    wave.spawn(
        props(
            ConstKeys.OWNER pairTo boss,
            ConstKeys.POSITION pairTo position,
            ConstKeys.TRAJECTORY pairTo Vector2((if (right) 1f else -1f) * WilyMechFistWaveCourse.SPEED * T, 0f),
            ConstKeys.ROOM pairTo room,
            ConstKeys.LENGTH pairTo WilyMechFistWaveCourse.REACH,
            WilyMechFistWave.CRASH pairTo crash,
            ConstKeys.CULL_OUT_OF_BOUNDS pairTo false
        )
    )
    processSpawns()
    return wave
}

private fun centerX(wave: WilyMechFistWave) = wave.body.getCenter(Vector2()).x

class WilyFinalBossPhase3ShotsTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    afterEach { rig.dispose() }

    fun start(hardMode: Boolean = false) {
        rig = WilyFinalBossRig(
            hardMode = hardMode,
            stepsCannonOrbs = true
        )
        rig.toPhase3()
        rig.landPlayers()
    }

    for (type in SHOTS) it("ends every ${type.simpleName} and all other shots at the defeat of the mech") {
        start()
        rig.ticksUntil(240f) { rig.shots().any { it::class == type } }.shouldBeTrue()
        rig.killPhase()
        rig.ticks(SHOTS_END_MAX)
        rig.shots().shouldBeEmpty()
    }

    it("breaks a lobbed orb with two bullets into two pieces, and counts a bullet that stays in it once") {
        start()
        rig.ticksUntil(240f) { rig.lobbedOrb() != null }.shouldBeTrue()
        val orb = rig.lobbedOrb()!!
        val first = rig.spawnBullet(orb.body.getCenter(Vector2()), Vector2())
        orb.canBeDamagedBy(first).shouldBeTrue()
        orb.takeDamageFrom(first)
        orb.canBeDamagedBy(first).shouldBeFalse()
        orb.state shouldBe WilyMechBurstOrbState.FLYING

        val pieces = rig.spawnLog.count { it is WilyMechBurstPiece }
        orb.takeDamageFrom(rig.spawnBullet(orb.body.getCenter(Vector2()), Vector2()))
        orb.state shouldBe WilyMechBurstOrbState.POPPING
        orb.canDamage(rig.players[0]).shouldBeFalse()
        rig.spawnLog.count { it is WilyMechBurstPiece } shouldBe pieces + 2
    }

    for (sameCrash in listOf(false, true)) {
        it(if (sameCrash) "lets two red waves of one crash pass each other" else "ends two red waves of different crashes where they meet") {
            start()
            val crash = WilyMechFistWave.newCrash()
            val left = rig.throwFloorWave(
                artX = 70f,
                right = true,
                crash = crash
            )
            val right = rig.throwFloorWave(
                artX = 186f,
                right = false,
                crash = if (sameCrash) crash else WilyMechFistWave.newCrash()
            )
            val player = rig.players[0]
            left.canDamage(player).shouldBeFalse()
            rig.ticksUntil(1f) { left.canDamage(player) && right.canDamage(player) }.shouldBeTrue()
            rig.ticksUntil(1.5f) { centerX(left) >= centerX(right) || !left.canDamage(player) }.shouldBeTrue()
            left.canDamage(player) shouldBe sameCrash
            right.canDamage(player) shouldBe sameCrash
            if (!sameCrash) abs(centerX(left) + centerX(right) - 16f * T) shouldBe 0f
        }
    }

    for (hardMode in listOf(false, true)) {
        it("lets the cannon orbs leave only with the jaw shut (hard=$hardMode)") {
            start(hardMode)
            var logged = rig.spawnLog.size
            var orbs = 0
            rig.ticksUntil(150f) {
                for (i in logged until rig.spawnLog.size) if (rig.spawnLog[i] is WilyCapsuleOrb) {
                    orbs++
                    withClue("orb $orbs at ${rig.tickIndex}") { rig.jawPlateFrame() shouldBe 0 }
                }
                logged = rig.spawnLog.size
                false
            }
            orbs shouldBeGreaterThan 3
        }
    }
})
