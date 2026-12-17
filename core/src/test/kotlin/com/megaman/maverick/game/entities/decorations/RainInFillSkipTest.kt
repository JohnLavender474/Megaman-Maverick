package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.camera.CameraView
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.systems.GameSystem
import com.maverick.game.engine.updatables.UpdatablesSystem
import com.maverick.game.engine.world.WorldSystem
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.contacts.ContactRuleDispatcher
import com.maverick.game.engine.world.container.SimpleGridWorldContainer
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.contracts.AbstractBoss
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.state.BossComponent
import com.megaman.maverick.game.entities.state.BossPhase
import com.megaman.maverick.game.fights.Fight
import com.megaman.maverick.game.fights.FightPlans
import com.megaman.maverick.game.fights.SkipWorld
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.players.WorldGravity
import com.megaman.maverick.game.screens.levels.stats.BossHealthHandler
import com.megaman.maverick.game.state.GameMode
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.world.collisions.MegaCollisionHandler
import com.megaman.maverick.game.world.contacts.MegaContactFilter
import com.megaman.maverick.game.world.contacts.megaContactRules
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk

private const val PPM = ConstVals.PPM.toFloat()
private const val DT = 1f / 60f

class RainInFillSkipTest : DescribeSpec({

    lateinit var engine: GameEngine
    lateinit var services: MegaServices

    beforeEach {
        val players = MegaPlayers(2)
        val gravity = WorldGravity(players)
        val container = SimpleGridWorldContainer(ConstVals.PPM)
        val world = WorldSystem(
            ppm = ConstVals.PPM,
            fixedStep = 1f / 150f,
            worldContainerSupplier = { container },
            contactListener = ContactRuleDispatcher(megaContactRules(players, gravity, GameMode.SINGLE.rules) { _, _ -> false }),
            collisionHandler = MegaCollisionHandler(),
            contactFilter = MegaContactFilter()
        )
        engine = GameEngine(Array<GameSystem>().apply {
            add(world)
            add(UpdatablesSystem())
        })
        val camera = OrthographicCamera().apply {
            viewportWidth = 400f * PPM
            viewportHeight = 400f * PPM
        }
        services = testServices(engine = engine, players = players, gravity = gravity, gameCamera = CameraView(camera))
        val texture = mockk<Texture>(relaxed = true)
        every { texture.width } returns 1024
        every { texture.height } returns 1024
        val atlas = mockk<TextureAtlas>()
        every { atlas.findRegion(any()) } answers { AtlasRegion(texture, 0, 0, 10, 10) }
        every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
        MegaEntityFactory.init(services)
    }

    afterEach {
        engine.reset()
        MegaEntityFactory.reset()
        val left = Array<MegaGameEntity>()
        EntityType.entries.forEach { type -> MegaGameEntities.getOfType(type).forEach { left.add(it) } }
        left.forEach { MegaGameEntities.remove(it) }
    }

    fun skipTheWorld() {
        val boss = mockk<AbstractBoss>(relaxed = true)
        every { boss.bossComponent } returns BossComponent().apply { phase = BossPhase.INTRO }
        val fight = Fight(
            boss = boss,
            plan = FightPlans.find("BigAssMaverickRobot", Properties()),
            services = services,
            bar = mockk<BossHealthHandler>(relaxed = true)
        ) { null }
        SkipWorld.begin(fight)
    }

    describe("a rain drop during the boss fill skip") {

        it("falls and splashes on a skipped floor block") {
            Block(services).spawn(props(ConstKeys.BOUNDS pairTo GameRectangle(0f, 0f, 10f * PPM, PPM))) shouldBe true
            val drop = MegaEntityFactory.fetch(RainDrop::class)!!
            drop.spawn(
                props(
                    ConstKeys.POSITION pairTo Vector2(5f * PPM, 4f * PPM),
                    ConstKeys.TYPE pairTo "blue",
                    ConstKeys.IGNORE pairTo ObjectSet<Int>(),
                    ConstKeys.TRAJECTORY pairTo Vector2(0f, -16f * PPM),
                    "${ConstKeys.DEATH}_${ConstKeys.Y}" pairTo -100f * PPM
                )
            )
            engine.update(0f)
            skipTheWorld()
            val startY = drop.getComponent(BodyComponent::class)!!.body.getY()

            engine.update(DT)
            (drop.getComponent(BodyComponent::class)!!.body.getY() < startY) shouldBe true

            var splashed = false
            repeat(60) {
                engine.update(DT)
                if (MegaGameEntities.getOfTag(Splash.TAG).size > 0) splashed = true
            }

            splashed shouldBe true
            drop.existenceState.liveNow shouldBe false
        }
    }
})
