package com.megaman.maverick.game.fights

import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.state.Step
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.assets.IMusicAsset
import com.megaman.maverick.game.assets.MusicAsset
import com.megaman.maverick.game.entities.bosses.D1000
import com.megaman.maverick.game.entities.bosses.GutsTank
import com.megaman.maverick.game.entities.bosses.MoonHead
import com.megaman.maverick.game.entities.bosses.PreciousWoman
import com.megaman.maverick.game.entities.bosses.ReactorMan
import com.megaman.maverick.game.entities.bosses.RodentMan

object FightPlans {

    fun find(
        bossName: String,
        props: Properties,
        titleStageBossFightMusic: ObjectMap<String, out IMusicAsset?>,
        titleFinalBossFightMusic: ObjectMap<String, IMusicAsset>
    ): FightPlan {
        val music = when (bossName) {
            D1000.TAG -> MusicAsset.MMX6_D1000_MUSIC
            GutsTank.TAG -> MusicAsset.MMX6_SIGMA_2_BATTLE_INTRO_MUSIC
            ReactorMan.TAG, RodentMan.TAG, PreciousWoman.TAG, MoonHead.TAG -> null
            else -> {
                val finalMusic = titleFinalBossFightMusic.get(bossName)
                if (finalMusic != null) return finalBossPlan(finalMusic)
                if (!titleStageBossFightMusic.containsKey(bossName)) throw MissingFightPlanException(bossName)
                titleStageBossFightMusic.get(bossName)
            }
        }

        val gateKey = props.get("${ConstKeys.BOSS}_${ConstKeys.KEY}", String::class)

        if (props.getOrDefault(ConstKeys.MINI, false, Boolean::class)) return miniBossPlan(gateKey)

        val end = props.getOrDefault(ConstKeys.END, true, Boolean::class)
        return if (end) standardBossPlan(music, gateKey) else midBossPlan(music, gateKey)
    }

    fun resolve(plan: FightPlan, spawnProps: Properties) {
        val music = plan.music ?: return
        spawnProps.put(ConstKeys.MUSIC, music)
    }

    private fun standardBossPlan(music: IMusicAsset?, gateKey: String?) = stageBossPlan(music, gateKey, LevelVictory)

    private fun finalBossPlan(music: IMusicAsset) = stageBossPlan(music, gateKey = null)

    private fun midBossPlan(music: IMusicAsset?, gateKey: String?) =
        stageBossPlan(music, gateKey, UnlockGate, ResumeAfterMidBoss, AwaitBossGone)

    private fun miniBossPlan(gateKey: String?) = FightPlan(
        intro = gdxArrayOf(
            AwaitBossReady,
            EndBossSpawn,
            StartBossFight,
            ControllerOn
        ),
        win = FightRule.AllDefeated,
        outro = gdxArrayOf(
            NotifyListenersOfBossDefeat,
            AwaitBossDefeatEnd,
            UnlockGate,
            ControllerOn,
            AwaitBossGone
        ),
        music = null,
        gateKey = gateKey
    )

    private fun stageBossPlan(music: IMusicAsset?, gateKey: String?, vararg exit: Step<Fight>) = FightPlan(
        intro = gdxArrayOf(
            AwaitBossReady,
            HoldWorld,
            FillBossHealthBar,
            StartBossFight,
            ReleaseWorld,
            ControllerOn
        ),
        win = FightRule.AllDefeated,
        outro = gdxArrayOf(
            BossDefeatLock,
            NotifyListenersOfBossDefeat,
            HideBossHealthBar,
            AwaitBossDefeatEnd,
            *exit
        ),
        music = music,
        gateKey = gateKey
    )
}
