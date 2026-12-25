package com.megaman.maverick.game.entities.bosses.mechasanta

import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.random.GameRandom
import com.maverick.game.engine.common.random.SeededRandom
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.damage.IDamageableEntity
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.entities.EntityExistenceState
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.IFixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.difficulty.DifficultyMode
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.bosses.BossRig
import com.megaman.maverick.game.entities.bosses.MechaSanta
import com.megaman.maverick.game.entities.bosses.MechaSanta.SantaState
import com.megaman.maverick.game.entities.contracts.AbstractProjectile
import com.megaman.maverick.game.entities.projectiles.ChristmasPresent
import com.megaman.maverick.game.entities.projectiles.ReindeerNoseShot
import com.megaman.maverick.game.entities.state.BossPhase
import com.megaman.maverick.game.world.body.FixtureType
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import java.util.Random

const val TILE = ConstVals.PPM.toFloat()
const val FRAME = 1f / 60f
const val FLOOR_Y = 2f * TILE

/** Seeds that are near each other give almost the same first numbers. */
private const val SEED_SPREAD = 0x1E3779B97F4A7C15L

/** Gives the scripted move for the first pick of a phase; the rest comes from a seed. */
class MoveScript(seed: Long) : GameRandom by SeededRandom(Random(seed)) {

    private val delegate = SeededRandom(Random(seed + 1L))
    var nextPick: Float? = null

    override fun nextFloat(min: Float, max: Float): Float {
        val pick = nextPick
        if (pick == null || min != 0f || max != 1f) return delegate.nextFloat(min, max)
        nextPick = null
        return pick
    }
}

/** A boss room whose bodies move as in the game; the test moves the player. All `x` are tiles from the left wall. */
class MechaSantaRig(val width: Float = 14f, hard: Boolean = false, seed: Long = 0L) {

    val random = MoveScript(seed * SEED_SPREAD)
    val base = BossRig(random)
    val playerBody: Body = base.playerBody
    private val blocks = Array<Block>()
    val boss = MechaSanta(base.services)

    /** Tiles from the left wall to the left edge of the room. */
    private val leftX = (16f - width) / 2f * TILE

    init {
        if (hard) base.services.gameState.setDifficultyMode(DifficultyMode.HARD)
        addBlock(0f, 0f, 16f * TILE, FLOOR_Y)
        addBlock(leftX - 2f * TILE, FLOOR_Y, 2f * TILE, 20f * TILE)
        addBlock(leftX + width * TILE, FLOOR_Y, 2f * TILE, 20f * TILE)
        base.processSpawns()
        place(width / 2f)
    }

    private fun addBlock(x: Float, y: Float, width: Float, height: Float) {
        val block = MegaEntityFactory.fetch(Block::class)!!
        block.spawn(Properties().also { it.put(ConstKeys.BOUNDS, GameRectangle(x, y, width, height)) })
        blocks.add(block)
    }

    fun dispose() = base.dispose()

    fun arenaProps() = Properties().also {
        it.put(ConstKeys.BOUNDS, GameRectangle(8f * TILE, 6f * TILE, TILE, TILE))
        it.put("floor", RectangleMapObject(0f, 0f, 16f * TILE, FLOOR_Y))
        it.put("left_wall", RectangleMapObject(leftX - 2f * TILE, 0f, 2f * TILE, 14f * TILE))
        it.put("right_wall", RectangleMapObject(leftX + width * TILE, 0f, 2f * TILE, 14f * TILE))
    }

    fun spawnBoss(props: Properties = arenaProps()) {
        boss.spawn(props) shouldBe true
        base.processSpawns()
    }

    fun startFight(phase2: Boolean = false, first: MechaSantaMove? = null) {
        spawnBoss()
        withClue("the entrance") { until(10f) { boss.bossComponent.phase == BossPhase.INTRO } shouldBe true }
        boss.bossComponent.phase = BossPhase.FIGHT
        if (phase2) {
            hurt(ConstVals.MAX_HEALTH - MechaSanta.PHASE_2_HEALTH)
            withClue("the harness break") {
                until(8f) { boss.inPhase2 && boss.state == SantaState.HOVER } shouldBe true
            }
        }
        if (first != null) random.nextPick = pickOf(first)
    }

    private fun pickOf(move: MechaSantaMove) = when (move) {
        MechaSantaMove.PRESENT_RUN, MechaSantaMove.PRESENT_BARRAGE -> 0.1f
        MechaSantaMove.LOBBED_PRESENTS -> 0.35f
        MechaSantaMove.NOSE_SHOTS, MechaSantaMove.STAMPEDE -> 0.6f
        MechaSantaMove.LOW_CHARGE, MechaSantaMove.SLED_DIVE -> 0.9f
    }

    fun hurt(points: Int) {
        boss.translateHealth(-points)
        base.checkPoints(boss)
    }

    fun place(x: Float, feet: Float = 0f) {
        playerBody.setBottomCenterToPoint(Vector2(leftX + x * TILE, FLOOR_Y + feet * TILE))
    }

    fun tilesX(x: Float) = (x - leftX) / TILE

    fun tilesY(y: Float) = (y - FLOOR_Y) / TILE

    fun tick() {
        dropCancelledSpawns()
        base.tick(FRAME)
        land()
        base.services.events.run()
        processDestroys()
    }

    fun until(seconds: Float, each: () -> Unit = {}, done: () -> Boolean): Boolean {
        repeat((seconds / FRAME).toInt()) {
            if (done()) return true
            each()
            tick()
        }
        return done()
    }

    fun run(seconds: Float, each: () -> Unit = {}) {
        until(seconds, each) { false }
    }

    inline fun <reified T : IGameEntity> live(): List<T> =
        base.spawned.filterIsInstance<T>().filter { it.existenceState.liveNow }

    fun bodyOf(entity: IGameEntity) = entity.getComponent(BodyComponent::class)!!.body

    fun fixture(entity: IGameEntity, type: FixtureType): IFixture =
        bodyOf(entity).getFixtures(Array<IFixture>(), type).first()

    /** The first entity whose active damager touches the player and may damage it. */
    fun hitter(): IGameEntity? {
        val player = playerBody.getBounds(GameRectangle())
        for (entity in base.spawned) {
            if (!entity.existenceState.liveNow || entity !is IDamagerEntity || entity === base.player) continue
            if (!entity.canDamage(base.player as IDamageableEntity)) continue
            val damagers = bodyOf(entity).getFixtures(Array<IFixture>(), FixtureType.DAMAGER)
            for (damager in damagers) if (damager.isActive() && damager.getShape().overlaps(player)) return entity
        }
        return null
    }

    private fun land() {
        base.spawned.toList().forEach {
            if (it !is ChristmasPresent && it !is ReindeerNoseShot) return@forEach
            val shape = fixture(it, FixtureType.PROJECTILE).getShape()
            for (block in blocks) {
                val side = fixture(block, FixtureType.BLOCK)
                if (it.existenceState.liveNow && shape.overlaps(side.getShape()))
                    (it as AbstractProjectile).hitBlock(side, shape, side.getShape())
            }
        }
    }

    private fun dropCancelledSpawns() {
        for (i in base.queued.size - 1 downTo 0)
            if (base.queued[i].first.existenceState != EntityExistenceState.SPAWN_QUEUED) base.queued.removeIndex(i)
    }

    fun processDestroys() {
        while (!base.destroyed.isEmpty) {
            val entity = base.destroyed.removeIndex(0)
            if (entity.existenceState != EntityExistenceState.DESTROY_QUEUED) continue
            entity.existenceState = EntityExistenceState.UNSPAWNED
            base.spawned.removeValue(entity, true)
            entity.onDestroy()
        }
    }
}
