package com.megaman.maverick.game.screens.levels.stats

import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.interfaces.Updatable
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.TimeMarkedRunnable
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.IDrawable
import com.megaman.maverick.game.ConstFuncs
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegamanMaverickGame
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.drawables.ui.BossBitsBar
import com.megaman.maverick.game.entities.contracts.AbstractBoss

class BossHealthHandler(private val game: MegamanMaverickGame) : IDrawable<Batch>, Updatable {

    companion object {
        fun phaseAtFillBit(bit: Int, max: Int, phases: Int) = phases - bit / max

        fun countAtFillBit(bit: Int, max: Int) = bit % max + 1
    }

    val finished: Boolean
        get() = timer == null || timer!!.isFinished()

    private val health: Int
        get() = if (entity != null && timer?.isFinished() != false) entity!!.getCurrentHealth() else temp

    private var entity: AbstractBoss? = null
    private var timer: Timer? = null
    private var bar: BossBitsBar? = null
    private var temp = 0
    private var fillPhase = 1

    private val hudBarCover = HudBarCover(
        camera = game.gameCamera,
        players = game.players,
        worldContainer = { game.levelState.worldContainer }
    )
    private val barFade = HudBarFade()
    private val barDamageFlash = HudBarDamageFlash()
    private val barUiBounds = GameRectangle()

    fun updateHudBar(delta: Float) {
        val currentBar = bar
        if (currentBar != null && finished) barDamageFlash.update(
            delta = delta,
            count = health
        )
        currentBar?.getUiBounds(barUiBounds)
        // No fade while the bar fills during the boss intro.
        val barCanFade = currentBar != null && finished
        barFade.update(
            delta = delta,
            covered = barCanFade && hudBarCover.covers(barUiBounds),
            playerNear = barCanFade && hudBarCover.playerNear(barUiBounds)
        )
    }

    override fun draw(drawer: Batch) {
        val currentBar = bar ?: return
        currentBar.alpha = barFade.alpha
        currentBar.deductedBitsEnd = barDamageFlash.deductedBitsEnd
        currentBar.deductedBitsShown = barDamageFlash.deductedBitsShown
        currentBar.draw(drawer)
    }

    override fun update(delta: Float) {
        timer?.update(delta)
    }

    /**
     * Builds the bar and starts the intro fill of the first health phase group. Call it once per fight: the fight step
     * that calls it submits END_BOSS_SPAWN in runOnFinished, and the bar follows a later health phase group by itself.
     */
    fun set(entity: AbstractBoss, runOnFirstUpdate: () -> Unit, runOnFinished: () -> Unit) {
        this.entity = entity
        temp = 0
        barDamageFlash.reset()
        fillPhase = entity.healthBarRegionsByGroup[0].size

        bar = BossBitsBar(
            assMan = game.assets,
            regionsByGroup = entity.healthBarRegionsByGroup,
            x = (ConstVals.VIEW_WIDTH - (ConstVals.HEALTH_BAR_X + ConstVals.STAT_BIT_WIDTH)) * ConstVals.PPM,
            y = ConstVals.STATS_BAR_Y * ConstVals.PPM,
            regionsSupplier = {
                if (timer?.isFinished() != false) entity.healthBarRegions
                else entity.healthBarRegionsByGroup[0]
            },
            phaseSupplier = { if (timer?.isFinished() != false) entity.healthPhase else fillPhase },
            countSupplier = { health },
            maxSupplier = { entity.getMaxHealth() }
        )
        bar!!.init()

        val max = entity.getMaxHealth()
        val phases = entity.healthBarRegionsByGroup[0].size
        val bits = max * phases
        val timer = Timer(ConstVals.DUR_PER_BIT * bits)

        val runnables = Array<TimeMarkedRunnable>()
        for (i in 0 until bits) {
            val timeToRun = ConstFuncs.fillBitTime(i)
            runnables.add(TimeMarkedRunnable(timeToRun) {
                fillPhase = phaseAtFillBit(i, max, phases)
                temp = countAtFillBit(i, max)
                game.audio.playSound(SoundAsset.ENERGY_FILL_SOUND)
            })
        }
        timer.addRunnables(runnables).setRunOnFirstupdate(runOnFirstUpdate).setRunOnJustFinished(runOnFinished)

        this.timer = timer
    }

    fun unset() {
        entity = null
        timer = null
        bar = null
    }
}
