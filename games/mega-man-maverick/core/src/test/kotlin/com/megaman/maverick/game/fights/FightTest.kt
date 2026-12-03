package com.megaman.maverick.game.fights

import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
import com.maverick.game.engine.state.Step
import com.maverick.game.engine.ConstKeys
import com.maverick.game.engine.assets.IMusicAsset
import com.megaman.maverick.game.assets.MaverickMusicAsset
import com.maverick.game.engine.entities.contracts.AbstractBoss
import com.maverick.game.engine.events.EventType
import com.maverick.game.engine.screens.levels.stats.BossHealthHandler
import com.maverick.game.engine.testServices
import com.megaman.maverick.game.titles.MaverickTitle
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import com.maverick.game.engine.fights.AwaitBossDefeatEnd
import com.maverick.game.engine.fights.AwaitBossGone
import com.maverick.game.engine.fights.AwaitBossReady
import com.maverick.game.engine.fights.BossDefeatLock
import com.maverick.game.engine.fights.ControllerOn
import com.maverick.game.engine.fights.EndBossSpawn
import com.maverick.game.engine.fights.Fight
import com.maverick.game.engine.fights.FightDirector
import com.maverick.game.engine.fights.FightLease
import com.maverick.game.engine.fights.FightPlan
import com.maverick.game.engine.fights.FightPlans
import com.maverick.game.engine.fights.FightRule
import com.maverick.game.engine.fights.FillBossHealthBar
import com.maverick.game.engine.fights.HideBossHealthBar
import com.maverick.game.engine.fights.HoldWorld
import com.maverick.game.engine.fights.LevelVictory
import com.maverick.game.engine.fights.MissingFightPlanException
import com.maverick.game.engine.fights.NotifyListenersOfBossDefeat
import com.maverick.game.engine.fights.ReleaseWorld
import com.maverick.game.engine.fights.StartBossFight
import com.maverick.game.engine.fights.UnlockGate

private const val DELTA = 0.1f

private class Probe(val name: String, val log: ArrayList<String>, var done: Boolean = true) : Step<Fight> {

    override fun begin(context: Fight) {
        log.add("begin:$name")
    }

    override fun isFinished(context: Fight) = done

    override fun end(context: Fight, interrupted: Boolean) {
        log.add("end:$name:$interrupted")
    }
}

private fun plan(intro: Array<Step<Fight>>, outro: Array<Step<Fight>> = Array()) =
    FightPlan(intro, FightRule.AllDefeated, outro, MaverickMusicAsset.VINNYZ_INTRO_BOSS_MUSIC_INTRO, null)

private fun boss(defeated: () -> Boolean = { false }) = mockk<AbstractBoss>(relaxed = true).also {
    every { it.defeated } answers { defeated() }
}

private fun fight(boss: AbstractBoss, plan: FightPlan) =
    Fight(boss, plan, testServices(), mockk<BossHealthHandler>(relaxed = true)) { null }

class FightTest : DescribeSpec({

    describe("Fight") {
        it("runs the intro, waits for the win rule, runs the outro and closes") {
            val log = ArrayList<String>()
            var defeated = false
            val fight = fight(
                boss { defeated },
                plan(gdxArrayOf(Probe("intro", log)), gdxArrayOf(Probe("outro", log)))
            )

            fight.update(DELTA)
            fight.update(DELTA)
            log.shouldContainExactly("begin:intro", "end:intro:false")
            fight.closed shouldBe false

            defeated = true
            fight.update(DELTA)
            log.shouldContainExactly("begin:intro", "end:intro:false", "begin:outro", "end:outro:false")
            fight.closed shouldBe true
        }

        it("releases each lease once, in reverse order, when it closes") {
            val log = ArrayList<String>()
            val fight = fight(boss { true }, plan(Array()))
            fight.lease(FightLease.WORLD_HOLD) { log.add("world") }
            fight.lease(FightLease.HEALTH_BAR) { log.add("bar") }

            fight.update(DELTA)
            fight.cancel()

            log.shouldContainExactly("bar", "world")
        }

        it("releases one lease by its key, and only once") {
            val log = ArrayList<String>()
            val fight = fight(boss(), plan(Array()))
            fight.lease(FightLease.WORLD_HOLD) { log.add("world") }

            fight.release(FightLease.WORLD_HOLD)
            fight.release(FightLease.WORLD_HOLD)
            fight.cancel()

            log.shouldContainExactly("world")
        }

        it("cancels the intro and goes to the outro on a win during the intro") {
            val log = ArrayList<String>()
            var defeated = false
            val fight = fight(
                boss { defeated },
                plan(gdxArrayOf(Probe("intro", log, done = false)), gdxArrayOf(Probe("outro", log)))
            )
            fight.lease(FightLease.WORLD_HOLD) { log.add("world") }

            fight.update(DELTA)
            defeated = true
            fight.update(DELTA)

            log.shouldContainExactly("begin:intro", "end:intro:true", "world", "begin:outro", "end:outro:false")
            fight.closed shouldBe true
        }

        it("updates its bar after the steps of the tick, with the same delta") {
            val log = ArrayList<String>()
            val bar = mockk<BossHealthHandler>(relaxed = true).also {
                every { it.finished } returns false
                every { it.update(any()) } answers { log.add("bar:${firstArg<Float>()}") }
            }
            val fight = Fight(boss(), plan(gdxArrayOf(Probe("intro", log, done = false))), testServices(), bar) { null }

            fight.update(DELTA)

            log.shouldContainExactly("begin:intro", "bar:$DELTA")
        }

        it("does not update a finished bar") {
            val bar = mockk<BossHealthHandler>(relaxed = true).also { every { it.finished } returns true }
            val fight = Fight(boss(), plan(gdxArrayOf(Probe("intro", ArrayList(), done = false))), testServices(), bar) {
                null
            }

            fight.update(DELTA)

            verify(exactly = 0) { bar.update(any()) }
        }

        it("sends END_BOSS_SPAWN from the EndBossSpawn step") {
            val services = testServices()
            val received = ArrayList<Any>()
            services.events.addListener(object : IEventListener {
                override val eventKeyMask = objectSetOf<Any>(EventType.END_BOSS_SPAWN)

                override fun onEvent(event: Event) {
                    received.add(event.key)
                }
            })
            val fight = Fight(boss(), plan(gdxArrayOf(EndBossSpawn)), services, mockk(relaxed = true)) { null }

            fight.update(DELTA)
            services.events.run()

            received.shouldContainExactly(EventType.END_BOSS_SPAWN)
        }

        it("ends a running step as interrupted on a cancel") {
            val log = ArrayList<String>()
            val fight = fight(boss(), plan(gdxArrayOf(Probe("intro", log, done = false))))

            fight.update(DELTA)
            fight.cancel()

            log.shouldContainExactly("begin:intro", "end:intro:true")
            fight.closed shouldBe true
        }
    }

    describe("FightDirector") {
        val bar = mockk<BossHealthHandler>(relaxed = true)

        it("does nothing with no fight") {
            val director = FightDirector()

            director.update(DELTA)
            director.cancel()

            director.active shouldBe false
        }

        it("is active while its fight is open") {
            val director = FightDirector()

            director.start(boss(), plan(gdxArrayOf(Probe("wait", ArrayList(), done = false))), testServices(), bar) { null }
            director.update(DELTA)

            director.active shouldBe true
        }

        it("drops a closed fight") {
            val director = FightDirector()

            director.start(boss { true }, plan(Array()), testServices(), bar) { null }
            director.update(DELTA)

            director.active shouldBe false
        }

        it("drops a cancelled fight") {
            val director = FightDirector()

            director.start(boss(), plan(Array()), testServices(), bar) { null }
            director.cancel()

            director.active shouldBe false
        }
    }

    describe("FightPlans") {
        it("gives a boss of the title the stage plans with the music of the title") {
            val titleMusic = ObjectMap<String, IMusicAsset>()
            titleMusic.put("TitleBoss", MaverickMusicAsset.MMX7_BOSS_FIGHT_MUSIC)
            val spawnProps = Properties()
            val plan = FightPlans.find("TitleBoss", Properties(), titleMusic, ObjectMap())
            FightPlans.resolve(plan, spawnProps)

            plan.outro.last() shouldBe LevelVictory
            plan.intro.contains(FillBossHealthBar, true) shouldBe true
            spawnProps.get(ConstKeys.MUSIC) shouldBe MaverickMusicAsset.MMX7_BOSS_FIGHT_MUSIC
            FightPlans.find("TitleBoss", Properties().also { it.put(ConstKeys.END, false) }, titleMusic, ObjectMap()).outro.last() shouldBe
                AwaitBossGone
            shouldThrow<MissingFightPlanException> {
                FightPlans.find("TitleBoss", Properties(), MaverickTitle.stageBossFightMusic, MaverickTitle.finalBossFightMusic)
            }
        }

        it("has a plan for each moved boss") {
            listOf(
                "BigAssMaverickRobot", "TimberWoman", "MoonMan", "ReactorMan", "GlacierMan", "DesertMan",
                "InfernoMan", "RodentMan", "PreciousWoman", "ElecDevil", "GutsTank", "SigmaRat", "MoonHead",
                "MechaDragon", "ReactorMonkey", "PenguinMiniBoss", "WilyFinalBoss"
            ).forEach { FightPlans.find(it, Properties(), MaverickTitle.stageBossFightMusic, MaverickTitle.finalBossFightMusic) shouldNotBe null }
        }

        it("throws for a boss with no plan, and names the boss") {
            listOf("MechaDragon_OLD", "ReactorMan_OLD", "SphinxMiniBoss", "NotABoss").forEach { boss ->
                val error = shouldThrow<MissingFightPlanException> { FightPlans.find(boss, Properties(), MaverickTitle.stageBossFightMusic, MaverickTitle.finalBossFightMusic) }

                error.message!! shouldContain "\"$boss\""
            }
        }

        it("chooses the final plan for WilyFinalBoss, whatever mini and end say") {
            listOf(
                Properties(),
                Properties().also { it.put(ConstKeys.END, true) },
                Properties().also { it.put(ConstKeys.END, false) },
                Properties().also { it.put(ConstKeys.MINI, true) }
            ).forEach { props ->
                val plan = FightPlans.find("WilyFinalBoss", props, MaverickTitle.stageBossFightMusic, MaverickTitle.finalBossFightMusic)

                plan.intro.toList() shouldBe listOf(
                    AwaitBossReady, HoldWorld, FillBossHealthBar, StartBossFight, ReleaseWorld, ControllerOn
                )
                plan.outro.toList() shouldBe listOf(
                    BossDefeatLock, NotifyListenersOfBossDefeat, HideBossHealthBar, AwaitBossDefeatEnd
                )
                plan.music shouldBe MaverickMusicAsset.OUR_BLOOD_BOILS_8_BIT
            }
        }

        it("writes the music of WilyFinalBoss to the spawn props") {
            val spawnProps = Properties()

            FightPlans.resolve(FightPlans.find("WilyFinalBoss", Properties(), MaverickTitle.stageBossFightMusic, MaverickTitle.finalBossFightMusic), spawnProps)

            spawnProps.get(ConstKeys.MUSIC) shouldBe MaverickMusicAsset.OUR_BLOOD_BOILS_8_BIT
        }

        it("says that only the stage plan ends the level") {
            fun plan(boss: String, vararg pairs: Pair<String, Boolean>) =
                FightPlans.find(boss, Properties().also { props -> pairs.forEach { props.put(it.first, it.second) } }, MaverickTitle.stageBossFightMusic, MaverickTitle.finalBossFightMusic)

            plan("GlacierMan").endsLevel shouldBe true
            plan("GlacierMan", ConstKeys.END to true).endsLevel shouldBe true
            plan("GlacierMan", ConstKeys.END to false).endsLevel shouldBe false
            plan("MoonHead", ConstKeys.MINI to true).endsLevel shouldBe false
            plan("WilyFinalBoss").endsLevel shouldBe false
        }

        it("gives the bosses with no music of their own a plan with no music") {
            listOf(
                "TimberWoman", "MoonMan", "ReactorMan", "GlacierMan", "DesertMan", "InfernoMan", "RodentMan",
                "PreciousWoman", "SigmaRat", "MoonHead", "MechaDragon", "ReactorMonkey", "PenguinMiniBoss"
            ).forEach { FightPlans.find(it, Properties(), MaverickTitle.stageBossFightMusic, MaverickTitle.finalBossFightMusic).music shouldBe null }
        }

        it("chooses the mini plan for mini=true, whatever end says, for each mini boss") {
            listOf("MoonHead", "MechaDragon", "ReactorMonkey", "PenguinMiniBoss").forEach { boss ->
                listOf(null, true, false).forEach { end ->
                    val props = Properties().also {
                        it.put(ConstKeys.MINI, true)
                        if (end != null) it.put(ConstKeys.END, end)
                    }

                    val plan = FightPlans.find(boss, props, MaverickTitle.stageBossFightMusic, MaverickTitle.finalBossFightMusic)

                    plan.intro.toList() shouldBe listOf(AwaitBossReady, EndBossSpawn, StartBossFight, ControllerOn)
                    plan.outro.toList() shouldBe listOf(
                        NotifyListenersOfBossDefeat, AwaitBossDefeatEnd, UnlockGate, ControllerOn, AwaitBossGone
                    )
                    plan.music shouldBe null
                }
            }
        }

        it("gives a mini plan no music, also for a boss with its own music") {
            val props = Properties().also { it.put(ConstKeys.MINI, true) }

            FightPlans.find("BigAssMaverickRobot", props, MaverickTitle.stageBossFightMusic, MaverickTitle.finalBossFightMusic).music shouldBe null
        }

        it("chooses the plan from end for each mini boss with no mini and with mini=false") {
            listOf("MoonHead", "MechaDragon", "ReactorMonkey", "PenguinMiniBoss").forEach { boss ->
                listOf(null, false).forEach { mini ->
                    fun plan(end: Boolean?) = FightPlans.find(boss, Properties().also {
                        if (mini != null) it.put(ConstKeys.MINI, mini)
                        if (end != null) it.put(ConstKeys.END, end)
                    }, MaverickTitle.stageBossFightMusic, MaverickTitle.finalBossFightMusic)

                    listOf(null, true, false).forEach { plan(it).intro.contains(FillBossHealthBar, true) shouldBe true }
                    plan(false).outro.last() shouldBe AwaitBossGone
                    plan(true).outro.last() shouldBe LevelVictory
                    plan(null).outro.last() shouldBe LevelVictory
                }
            }
        }

        it("writes the boss music of ElecDevil and GutsTank to the spawn props") {
            mapOf(
                "ElecDevil" to MaverickMusicAsset.JX_SHADOW_DEVIL_8BIT_REMIX_MUSIC,
                "GutsTank" to MaverickMusicAsset.MMX6_SIGMA_2_BATTLE_INTRO_MUSIC
            ).forEach { (boss, music) ->
                val spawnProps = Properties()

                FightPlans.resolve(FightPlans.find(boss, Properties(), MaverickTitle.stageBossFightMusic, MaverickTitle.finalBossFightMusic), spawnProps)

                spawnProps.get(ConstKeys.MUSIC) shouldBe music
            }
        }

        it("chooses the standard plan for no end and for end=true for each boss of the third batch") {
            listOf("ElecDevil", "GutsTank", "SigmaRat").forEach { boss ->
                fun exit(props: Properties) = FightPlans.find(boss, props, MaverickTitle.stageBossFightMusic, MaverickTitle.finalBossFightMusic).outro.last()

                exit(Properties().also { it.put(ConstKeys.END, true) }) shouldBe LevelVictory
                exit(Properties()) shouldBe LevelVictory
            }
        }

        it("chooses the plan from end for each boss of the second batch") {
            listOf("GlacierMan", "DesertMan", "InfernoMan", "RodentMan", "PreciousWoman").forEach { boss ->
                fun exit(props: Properties) = FightPlans.find(boss, props, MaverickTitle.stageBossFightMusic, MaverickTitle.finalBossFightMusic).outro.last()

                exit(Properties().also { it.put(ConstKeys.END, false) }) shouldBe AwaitBossGone
                exit(Properties().also { it.put(ConstKeys.END, true) }) shouldBe LevelVictory
                exit(Properties()) shouldBe LevelVictory
            }
        }

        it("writes the music of the plan to the spawn props") {
            val spawnProps = Properties()

            FightPlans.resolve(FightPlans.find("BigAssMaverickRobot", Properties(), MaverickTitle.stageBossFightMusic, MaverickTitle.finalBossFightMusic), spawnProps)

            spawnProps.get(ConstKeys.MUSIC) shouldBe MaverickMusicAsset.VINNYZ_INTRO_BOSS_MUSIC_INTRO
        }

        it("chooses the mid-level plan for end=false, and the standard plan for end=true and for no end") {
            fun exit(props: Properties) = FightPlans.find("BigAssMaverickRobot", props, MaverickTitle.stageBossFightMusic, MaverickTitle.finalBossFightMusic).outro.last()

            exit(Properties().also { it.put(ConstKeys.END, false) }) shouldBe AwaitBossGone
            exit(Properties().also { it.put(ConstKeys.END, true) }) shouldBe LevelVictory
            exit(Properties()) shouldBe LevelVictory
        }

        it("writes no music to the spawn props for a plan with no music") {
            val spawnProps = Properties()

            FightPlans.resolve(FightPlan(Array(), FightRule.AllDefeated, Array(), null, null), spawnProps)

            spawnProps.containsKey(ConstKeys.MUSIC) shouldBe false
        }
    }
})
