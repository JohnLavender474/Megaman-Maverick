package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.megaman.maverick.game.entities.projectiles.WilyMechBurstOrbKind
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldBeSorted
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.shouldBe

/** How far apart the last floor orb's burst and the first wall orb's touch of the floor may be, in seconds. */
private const val HANDOVER_TOLERANCE = 0.05f

private class LobShots(val floor: List<Float>, val walls: List<Float>, val openDuration: Float)

private fun lobShots(pattern: WilyMechMouthPattern, hardMode: Boolean): LobShots {
    val floor = ArrayList<Float>()
    val walls = ArrayList<Float>()
    var time = 0f
    val orbs = WilyMechMouthOrbs(
        fire = { _, _ -> },
        lob = { _, _ -> floor.add(time) },
        lobAtWalls = { walls.add(time) },
        shootElectricOrb = {}
    )
    orbs.start(
        pattern = pattern,
        hardMode = hardMode,
        sweepsFromLeft = true
    )
    while (time < 20f) {
        time += STEP
        orbs.update(STEP)
    }
    return LobShots(
        floor = floor,
        walls = walls,
        openDuration = orbs.openDuration()
    )
}

private fun WilyMechBurstOrbKind.life(hardMode: Boolean) =
    if (hardMode) flightDurationHard + bounces * bounceDurationHard + fuseHard
    else flightDuration + bounces * bounceDuration + fuse

/** From the shot at the walls to the first touch of the floor: the flight and the fall. */
private fun wallOrbFall(hardMode: Boolean) = WilyMechBurstOrbKind.WALL.let {
    if (hardMode) it.flightDurationHard + it.bounceDurationHard else it.flightDuration + it.bounceDuration
}

class WilyMechMouthOrbsTest : DescribeSpec({

    for (hardMode in listOf(false, true)) describe("a lob card (hard=$hardMode)") {
        for ((pattern, floorShots, wallShots) in listOf(
            Triple(WilyMechMouthPattern.LOB_PAIR, 1, if (hardMode) 2 else 1),
            Triple(WilyMechMouthPattern.LOB_WALK, if (hardMode) 4 else 3, if (hardMode) 2 else 1),
            Triple(WilyMechMouthPattern.LOB_SPLITTER, if (hardMode) 2 else 1, 2)
        )) it("$pattern lobs $floorShots at the floor, then $wallShots at the walls as the last floor orb has burst") {
            val shots = lobShots(
                pattern = pattern,
                hardMode = hardMode
            )
            shots.floor.size shouldBe floorShots
            shots.walls.size shouldBe wallShots
            (shots.floor + shots.walls).shouldBeSorted()
            shots.floor.first() shouldBe (WilyVolleyWarmUp.LEAD plusOrMinus 2f * STEP)
            withClue("the plate stays open for every shot") {
                shots.openDuration shouldBeGreaterThan (shots.floor + shots.walls).last()
            }
            val lastBurst = shots.floor.withIndex().maxOf { (shot, time) ->
                val kind = if (pattern == WilyMechMouthPattern.LOB_SPLITTER && shot == 0) WilyMechBurstOrbKind.BIG
                else WilyMechBurstOrbKind.LOBBED
                val splitLife = if (kind == WilyMechBurstOrbKind.BIG) WilyMechBurstOrbKind.SPLIT.life(hardMode) else 0f
                time + kind.life(hardMode) + splitLife
            }
            shots.walls.first() + wallOrbFall(hardMode) shouldBe (lastBurst plusOrMinus HANDOVER_TOLERANCE)
        }
    }
})
