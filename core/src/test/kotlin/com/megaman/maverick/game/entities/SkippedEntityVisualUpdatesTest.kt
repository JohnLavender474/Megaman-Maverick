package com.megaman.maverick.game.entities

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.updatables.UpdatablesSystem
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.bosses.BossRig
import com.megaman.maverick.game.entities.bosses.ElecDevilBody
import com.megaman.maverick.game.entities.bosses.ElecDevilBodyPieceState
import com.megaman.maverick.game.entities.bosses.ElecDevilBodyPieces
import com.megaman.maverick.game.entities.bosses.elecdevil.ElecDevilRig
import com.megaman.maverick.game.entities.decorations.FloatingEmber
import com.megaman.maverick.game.entities.enemies.BulbBlaster
import com.megaman.maverick.game.entities.hazards.LavaRiver
import com.megaman.maverick.game.entities.state.BossPhase
import com.megaman.maverick.game.lights.LightSourceBatch
import com.megaman.maverick.game.screens.levels.spawns.SpawnType
import com.megaman.maverick.game.updatables.VisualUpdatesSystem
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

private const val T = ConstVals.PPM.toFloat()
private const val DT = 1f / 60f

private fun LightSourceBatch.count(): Int {
    var count = 0
    forEachLight { _, _, _, _ -> count++ }
    return count
}

/**
 * Runs [seconds] of the boss fill on [entities]: UpdatablesSystem skips them, VisualUpdatesSystem has no rule. Counts
 * the lights that they send.
 */
private fun skippedLights(lights: LightSourceBatch, seconds: Float, vararg entities: IGameEntity): Int {
    val updatables = UpdatablesSystem()
    val visualUpdates = VisualUpdatesSystem()
    entities.forEach {
        updatables.add(it)
        visualUpdates.add(it)
    }
    updatables.isEntitySkipped = { true }
    var count = 0
    repeat((seconds / DT).toInt()) {
        lights.clear()
        updatables.update(DT)
        visualUpdates.update(DT)
        count += lights.count()
    }
    return count
}

class SkippedEntityVisualUpdatesTest : DescribeSpec({

    describe("visual updates of entities that UpdatablesSystem skips") {

        it("ElecDevil's lit body and body pieces keep sending their lights in the boss fill") {
            val elecDevil = ElecDevilRig()
            try {
                elecDevil.spawnBoss()
                elecDevil.rig.ticksUntil(3f) { elecDevil.boss.bossComponent.phase == BossPhase.INTRO } shouldBe true
                val body = elecDevil.rig.spawned.filterIsInstance<ElecDevilBody>().first().also { it.on = true }
                val pieces = elecDevil.rig.spawned.filterIsInstance<ElecDevilBodyPieces>().first().also {
                    it.on = true
                    it.setStateOfPiece(
                        row = 0,
                        column = 0,
                        state = ElecDevilBodyPieceState.ACTIVE
                    )
                }

                (skippedLights(elecDevil.rig.services.lights, 1f, body) > 0) shouldBe true
                (skippedLights(elecDevil.rig.services.lights, 1f, pieces) > 0) shouldBe true
            } finally {
                elecDevil.dispose()
            }
        }

        it("a BulbBlaster keeps toggling its light, and stops while frozen") {
            val rig = BossRig()
            try {
                val bulb = BulbBlaster(rig.services)
                bulb.spawn(
                    props(
                        ConstKeys.POSITION pairTo Vector2(2f * T, 2f * T),
                        ConstKeys.KEYS pairTo "1",
                        ConstKeys.LIGHT pairTo false,
                        SpawnType.SPAWN_ROOM pairTo "room"
                    )
                ) shouldBe true
                rig.processSpawns()

                (skippedLights(rig.services.lights, 4f, bulb) > 0) shouldBe true

                bulb.frozen = true
                skippedLights(rig.services.lights, 7f, bulb) shouldBe 0
            } finally {
                rig.dispose()
            }
        }

        it("a LavaRiver keeps spawning embers") {
            val rig = BossRig()
            try {
                val river = LavaRiver(rig.services)
                river.spawn(
                    props(
                        ConstKeys.BOUNDS pairTo GameRectangle(-2f * T, -2f * T, 4f * T, T),
                        SpawnType.SPAWN_ROOM pairTo "room",
                        ConstKeys.TYPE pairTo LavaRiver.TOP,
                        ConstKeys.FROZEN pairTo false
                    )
                ) shouldBe true
                rig.processSpawns()

                skippedLights(rig.services.lights, 2f, river)

                rig.queued.any { it.first is FloatingEmber } shouldBe true
            } finally {
                rig.dispose()
            }
        }
    }
})
