package com.megaman.maverick.game.entities.projectiles

import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.camera.CameraView
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.players.PlayerSlot
import com.maverick.game.engine.systems.GameSystem
import com.maverick.game.engine.updatables.UpdatablesSystem
import com.maverick.game.engine.world.WorldSystem
import com.maverick.game.engine.world.body.Fixture
import com.maverick.game.engine.world.contacts.ContactRuleDispatcher
import com.maverick.game.engine.world.container.SimpleGridWorldContainer
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.TestAtlas
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.players.TestBodyPlayer
import com.megaman.maverick.game.players.WorldGravity
import com.megaman.maverick.game.state.GameMode
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.setEntity
import com.megaman.maverick.game.world.collisions.MegaCollisionHandler
import com.megaman.maverick.game.world.contacts.MegaContactFilter
import com.megaman.maverick.game.world.contacts.megaContactRules
import io.kotest.matchers.shouldBe
import io.mockk.clearAllMocks
import io.mockk.every

/**
 * A level with one player who can be hurt, his center at ([playerX], 0) tiles, and with no walls: the real world,
 * contacts and updatables, then [moreSystems]. [regionOf] gives the atlas region of a region name.
 */
internal class ProjectileTestWorld(
    fixedStep: Float,
    viewSize: Float,
    playerX: Float,
    vararg moreSystems: GameSystem,
    regionOf: (String) -> AtlasRegion?
) {

    val engine: GameEngine
    val services: MegaServices
    val player: TestBodyPlayer
    private val delta = fixedStep

    init {
        val players = MegaPlayers()
        val gravity = WorldGravity(players)
        val worldContainer = SimpleGridWorldContainer(ConstVals.PPM)
        val worldSystem = WorldSystem(
            ppm = ConstVals.PPM,
            fixedStep = fixedStep,
            worldContainerSupplier = { worldContainer },
            contactListener = ContactRuleDispatcher(
                megaContactRules(
                    players = players,
                    gravity = gravity,
                    rules = GameMode.SINGLE.rules
                ) { _, _ -> false }
            ),
            collisionHandler = MegaCollisionHandler(),
            contactFilter = MegaContactFilter()
        )
        engine = GameEngine(Array<GameSystem>().apply {
            add(worldSystem)
            add(UpdatablesSystem())
            addAll(*moreSystems)
        })
        services = testServices(
            engine = engine,
            players = players,
            gravity = gravity,
            gameCamera = CameraView(
                OrthographicCamera().apply {
                    viewportWidth = viewSize * ConstVals.PPM
                    viewportHeight = viewSize * ConstVals.PPM
                }
            )
        )
        services.levelState.worldContainer = worldContainer
        val atlas = TestAtlas(regionOf)
        every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
        MegaEntityFactory.init(services)

        player = TestBodyPlayer(services)
        player.body.setCenter(
            x = playerX * ConstVals.PPM,
            y = 0f
        )
        val damageable = Fixture(
            body = player.body,
            type = FixtureType.DAMAGEABLE,
            rawShape = GameRectangle(player.body)
        )
        damageable.setEntity(player)
        player.body.addFixture(damageable)
        players.register(
            slot = PlayerSlot(0),
            entity = player
        )
        engine.spawn(
            entity = player,
            spawnProps = props()
        ) shouldBe true
        step()
    }

    fun step(cycles: Int = 1) = repeat(cycles) {
        engine.update(delta)
        GameObjectPools.performNextReclaim()
    }

    fun dispose() {
        engine.reset()
        MegaEntityFactory.reset()
        clearAllMocks(answers = false)
    }
}
