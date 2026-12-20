package com.megaman.maverick.game.entities.bosses

import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.random.GameRandom
import com.maverick.game.engine.common.random.SeededRandom
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.IGameEntity
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.hazards.MagmaFlame
import com.megaman.maverick.game.entities.projectiles.MagmaWave
import com.megaman.maverick.game.entities.state.BossPhase
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.setBodySense
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import java.util.Random

private class AlwaysLowRandom : GameRandom by SeededRandom(Random(0L)) {
    override fun nextFloat(min: Float, max: Float) = if (min == 0f && max == 1f) 0.1f else min
}

class InfernoManWaveTest : DescribeSpec({

    lateinit var rig: BossRig
    lateinit var boss: InfernoMan

    beforeEach {
        rig = BossRig(AlwaysLowRandom())
        rig.playerBody.setCenter(4f * BOSS_RIG_PPM, 12f * BOSS_RIG_PPM)
        boss = InfernoMan(rig.services)
        val spawner = RectangleMapObject(0f, 10f * BOSS_RIG_PPM, 16f * BOSS_RIG_PPM, BOSS_RIG_PPM)
        boss.spawn(
            props(
                ConstKeys.BOUNDS pairTo GameRectangle(10f * BOSS_RIG_PPM, 2f * BOSS_RIG_PPM, BOSS_RIG_PPM, BOSS_RIG_PPM),
                ConstKeys.SPAWNER pairTo spawner,
                ConstKeys.COLLIDE pairTo RectangleMapObject().also { it.properties.put(ConstKeys.ID, 1) }
            )
        ) shouldBe true
        rig.processSpawns()
        boss.bossComponent.phase = BossPhase.FIGHT
    }

    afterEach { rig.dispose() }

    fun shootWave(): Pair<MagmaWave, Properties> {
        var shot: Pair<IGameEntity, Properties>? = null
        val spawnPoint = Vector2()
        withClue("a magma wave within 20 seconds") {
            rig.ticksUntil(
                maxSeconds = 20f,
                each = {
                    boss.body.setBodySense(BodySense.FEET_ON_GROUND, true)
                    boss.body.physics.velocity.y = 0f
                    boss.body.getPositionPoint(Position.BOTTOM_CENTER, spawnPoint)
                }
            ) {
                shot = rig.queued.firstOrNull { it.first is MagmaWave }
                shot != null
            } shouldBe true
        }
        val (wave, waveProps) = shot.shouldNotBeNull()
        val position = waveProps.get(ConstKeys.POSITION, Vector2::class)!!
        position.x shouldBe (spawnPoint.x + BOSS_RIG_PPM * boss.facing.value plusOrMinus 0.01f)
        position.y shouldBe (spawnPoint.y plusOrMinus 0.01f)
        rig.processSpawns()
        return wave as MagmaWave to waveProps
    }

    describe("the magma wave") {
        it("spawns at his feet one tile ahead, turned with him, and drops flames in the world gravity") {
            rig.services.gravity.set(Direction.DOWN)
            rig.playerBody.direction = Direction.DOWN

            val (wave, waveProps) = shootWave()

            waveProps.get(ConstKeys.DIRECTION, Direction::class) shouldBe Direction.UP
            wave.direction shouldBe Direction.UP
            rig.ticksUntil(1f) { rig.spawned.any { it is MagmaFlame } } shouldBe true
            val flame = rig.spawned.first { it is MagmaFlame }
            rig.spawnProps[flame].get(ConstKeys.DIRECTION, Direction::class) shouldBe Direction.DOWN
        }

        it("drops flames in its own direction when no flame direction is given") {
            val wave = MagmaWave(rig.services)
            wave.spawn(
                props(
                    ConstKeys.POSITION pairTo Vector2(),
                    ConstKeys.TRAJECTORY pairTo Vector2(1f, 0f),
                    ConstKeys.DIRECTION pairTo Direction.LEFT,
                    ConstKeys.FACING pairTo Facing.RIGHT
                )
            ) shouldBe true
            rig.ticksUntil(1f) { rig.spawned.any { it is MagmaFlame } } shouldBe true
            val flame = rig.spawned.first { it is MagmaFlame }
            rig.spawnProps[flame].get(ConstKeys.DIRECTION, Direction::class) shouldBe Direction.LEFT
        }
    }
})
