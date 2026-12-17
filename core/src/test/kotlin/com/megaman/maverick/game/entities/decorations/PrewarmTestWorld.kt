package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.camera.CameraView
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.interfaces.IDirectional
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.entities.EntityExistenceState
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.players.IPlayer
import com.maverick.game.engine.players.PlayerSlot
import com.maverick.game.engine.systems.GameSystem
import com.maverick.game.engine.updatables.UpdatablesSystem
import com.maverick.game.engine.world.WorldSystem
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.contacts.ContactRuleDispatcher
import com.maverick.game.engine.world.container.SimpleGridWorldContainer
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.state.PlayPhase
import com.megaman.maverick.game.entities.state.PlayPhaseComponent
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.players.WorldGravity
import com.megaman.maverick.game.state.GameMode
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.world.collisions.MegaCollisionHandler
import com.megaman.maverick.game.world.contacts.MegaContactFilter
import com.megaman.maverick.game.world.contacts.megaContactRules
import io.mockk.every
import io.mockk.mockk

internal const val PREWARM_PPM = ConstVals.PPM.toFloat()
internal const val PREWARM_DT = 1f / 60f

private class PrewarmTestPlayer(services: MegaServices) : MegaGameEntity(services), IDirectional, IPlayer {
    override var direction = Direction.UP
    override fun getType() = EntityType.MEGAMAN
}

/**
 * An engine with the updatables system (and the world system when [withWorld]), a current room named [roomName]
 * with the given bounds in tiles, a camera over the whole room, and a registered player at [playerCenter] (tiles)
 * that is not spawned, so it touches nothing.
 */
internal class PrewarmTestWorld(
    roomName: String,
    roomX: Float,
    roomY: Float,
    roomWidth: Float,
    roomHeight: Float,
    playerCenter: Vector2,
    withWorld: Boolean
) {

    val engine: GameEngine
    val services: MegaServices
    val room = RectangleMapObject(
        roomX * PREWARM_PPM,
        roomY * PREWARM_PPM,
        roomWidth * PREWARM_PPM,
        roomHeight * PREWARM_PPM
    ).apply { name = roomName }

    init {
        val players = MegaPlayers(1)
        val gravity = WorldGravity(players)
        val systems = Array<GameSystem>()
        if (withWorld) {
            val container = SimpleGridWorldContainer(ConstVals.PPM)
            systems.add(
                WorldSystem(
                    ppm = ConstVals.PPM,
                    fixedStep = 1f / 150f,
                    worldContainerSupplier = { container },
                    contactListener = ContactRuleDispatcher(
                        megaContactRules(players, gravity, GameMode.SINGLE.rules) { _, _ -> false }
                    ),
                    collisionHandler = MegaCollisionHandler(),
                    contactFilter = MegaContactFilter()
                )
            )
        }
        systems.add(UpdatablesSystem())
        engine = GameEngine(systems)
        val camera = OrthographicCamera().apply {
            viewportWidth = roomWidth * PREWARM_PPM
            viewportHeight = roomHeight * PREWARM_PPM
            position.set((roomX + roomWidth / 2f) * PREWARM_PPM, (roomY + roomHeight / 2f) * PREWARM_PPM, 0f)
        }
        services = testServices(engine = engine, players = players, gravity = gravity, gameCamera = CameraView(camera))
        services.levelState.currentRoomSupplier = { room }

        val player = PrewarmTestPlayer(services)
        val body = Body(BodyType.DYNAMIC)
        body.setCenter(playerCenter.x * PREWARM_PPM, playerCenter.y * PREWARM_PPM)
        player.addComponent(BodyComponent(body))
        player.addComponent(PlayPhaseComponent(PlayPhase.PRE_PLAY))
        players.register(PlayerSlot(0), player)

        val texture = mockk<Texture>(relaxed = true)
        every { texture.width } returns 1024
        every { texture.height } returns 1024
        val atlas = mockk<TextureAtlas>()
        every { atlas.findRegion(any()) } answers { AtlasRegion(texture, 0, 0, 10, 10) }
        every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
        MegaEntityFactory.init(services)
    }

    fun update(times: Int = 1) = repeat(times) { engine.update(PREWARM_DT) }

    fun reset() {
        engine.reset()
        MegaEntityFactory.reset()
        val left = Array<MegaGameEntity>()
        EntityType.entries.forEach { type -> MegaGameEntities.getOfType(type).forEach { left.add(it) } }
        left.forEach { MegaGameEntities.remove(it) }
    }
}

/** The center of the entity's first sprite after its sprite pre-process, in tiles. */
internal fun MegaGameEntity.spriteCenterInTiles(): Vector2 {
    val component = getComponent(SpritesComponent::class)!!
    component.preProcess(0f)
    val sprite = component.sprites.values().first() as GameSprite
    return Vector2(
        (sprite.x + sprite.width / 2f) / PREWARM_PPM,
        (sprite.y + sprite.height / 2f) / PREWARM_PPM
    )
}

/** The entities of [tag] that are live and have no destroy queued. */
internal fun liveOfTag(tag: String): Array<MegaGameEntity> {
    val out = Array<MegaGameEntity>()
    MegaGameEntities.getOfTag(tag).forEach { if (it.existenceState == EntityExistenceState.LIVE) out.add(it) }
    return out
}
