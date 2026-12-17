package com.megaman.maverick.game.fights

import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.animations.AnimationsSystem
import com.maverick.game.engine.audio.AudioSystem
import com.maverick.game.engine.behaviors.BehaviorsSystem
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.controller.ControllerSystem
import com.maverick.game.engine.drawables.fonts.FontsSystem
import com.maverick.game.engine.drawables.shapes.DrawableShapesSystem
import com.maverick.game.engine.drawables.sprites.SpritesSystem
import com.maverick.game.engine.motion.MotionSystem
import com.maverick.game.engine.systems.GameSystem
import com.maverick.game.engine.updatables.UpdatablesSystem
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.AbstractBoss
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.state.BossComponent
import com.megaman.maverick.game.entities.state.BossPhase
import com.megaman.maverick.game.screens.levels.stats.BossHealthHandler
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.updatables.VisualUpdatesSystem
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk

private class SkipWorldCase {

    val audioSystem = AudioSystem(
        soundRequestProcessor = {},
        musicRequestProcessor = {},
        soundStopper = {},
        musicStopper = {}
    )
    val systemsLeftAlone = listOf(
        SpritesSystem(collector = {}),
        AnimationsSystem(),
        FontsSystem(fontsCollector = {}),
        DrawableShapesSystem(shapesCollector = {}),
        VisualUpdatesSystem()
    )
    val logicSystems = listOf(ControllerSystem(), BehaviorsSystem(), MotionSystem(), UpdatablesSystem())
    private val systems = Array<GameSystem>().apply {
        logicSystems.forEach { add(it) }
        systemsLeftAlone.forEach { add(it) }
        add(audioSystem)
    }
    val services = testServices(engine = mockk<GameEngine>(relaxed = true).also { every { it.systems } returns systems })

    var barFinished = false
    val bar = mockk<BossHealthHandler>(relaxed = true).also { every { it.finished } answers { barFinished } }
    val boss = mockk<AbstractBoss>(relaxed = true).also {
        every { it.bossComponent } returns BossComponent().apply { phase = BossPhase.INTRO }
    }
    val plan = FightPlans.find("BigAssMaverickRobot", Properties())
    val fight = Fight(boss, plan, services, bar) { null }

    fun entityOf(type: EntityType) = mockk<MegaGameEntity>().also { every { it.getType() } returns type }
}

class SkipWorldTest : DescribeSpec({

    describe("SkipWorld") {

        it("mutes the audio, skips all but decorations in logic systems, leaves draw and visual update systems") {
            val case = SkipWorldCase()

            SkipWorld.begin(case.fight)

            case.audioSystem.on shouldBe false
            case.systemsLeftAlone.forEach {
                it.on shouldBe true
                it.isEntitySkipped shouldBe null
            }
            val decoration = case.entityOf(EntityType.DECORATION)
            case.logicSystems.forEach { system ->
                system.on shouldBe true
                val rule = system.isEntitySkipped!!
                rule(decoration) shouldBe false
                EntityType.entries.filter { it != EntityType.DECORATION }
                    .forEach { type -> rule(case.entityOf(type)) shouldBe true }
            }
        }

        it("clears the rule and turns every system on at the release") {
            val case = SkipWorldCase()
            SkipWorld.begin(case.fight)
            case.logicSystems[0].on = false

            case.fight.release(FightLease.WORLD_SKIP)

            (case.logicSystems + case.systemsLeftAlone + case.audioSystem).forEach {
                it.on shouldBe true
                it.isEntitySkipped shouldBe null
            }
        }
    }

    describe("FightDirector.skipsWorld") {

        it("is true from the skip to the release of the stage fill, and false without a fight") {
            val case = SkipWorldCase()
            val director = FightDirector()
            director.skipsWorld shouldBe false

            director.start(case.boss, case.plan, case.services, case.bar) { null }
            director.update(0.1f)
            director.skipsWorld shouldBe true

            case.barFinished = true
            director.update(0.1f)
            director.skipsWorld shouldBe false
        }
    }
})
