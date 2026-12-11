package com.megaman.maverick.game.screens.levels.stats

import com.badlogic.gdx.graphics.OrthographicCamera
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.interfaces.IDirectional
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.EntityExistenceState
import com.maverick.game.engine.players.IPlayer
import com.maverick.game.engine.players.PlayerSlot
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.maverick.game.engine.world.container.IWorldContainer
import com.maverick.game.engine.world.container.SimpleGridWorldContainer
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.world.body.FixtureType
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import io.mockk.mockk

private const val PPM = ConstVals.PPM.toFloat()

private class HudBarCoverTestPlayer(services: MegaServices) : MegaGameEntity(services), IDirectional, IPlayer {
    override var direction = Direction.UP
    override fun getType() = EntityType.MEGAMAN
}

private fun tiles(x: Float, y: Float, width: Float, height: Float) = GameRectangle(
    x = x * PPM,
    y = y * PPM,
    width = width * PPM,
    height = height * PPM
)

private val HEALTH_BAR = tiles(
    x = ConstVals.HEALTH_BAR_X,
    y = ConstVals.STATS_BAR_Y,
    width = ConstVals.STAT_BIT_WIDTH,
    height = ConstVals.STANDARD_MAX_STAT_BITS * ConstVals.STAT_BIT_HEIGHT
)

class HudBarCoverTest : DescribeSpec({

    lateinit var services: MegaServices
    lateinit var camera: OrthographicCamera
    lateinit var players: MegaPlayers
    lateinit var container: SimpleGridWorldContainer
    var containerInLevel: IWorldContainer? = null

    beforeEach {
        services = testServices(engine = mockk<GameEngine>(relaxed = true))
        camera = OrthographicCamera()
        camera.position.set(ConstVals.VIEW_WIDTH * PPM / 2f, ConstVals.VIEW_HEIGHT * PPM / 2f, 0f)
        players = MegaPlayers()
        container = SimpleGridWorldContainer(ConstVals.PPM)
        containerInLevel = container
    }

    fun cover() = HudBarCover(
        camera = camera,
        players = players,
        worldContainer = { containerInLevel }
    )

    fun player(bounds: GameRectangle, state: EntityExistenceState) = HudBarCoverTestPlayer(services).also {
        val body = Body(
            type = BodyType.DYNAMIC,
            x = bounds.getX(),
            y = bounds.getY(),
            width = bounds.getWidth(),
            height = bounds.getHeight()
        )
        it.addComponent(BodyComponent(body))
        it.existenceState = state
        players.register(
            slot = PlayerSlot(0),
            entity = it
        )
    }

    fun fixture(type: FixtureType, bounds: GameRectangle, active: Boolean) {
        val fixture = Fixture(
            body = Body(BodyType.ABSTRACT),
            type = type,
            rawShape = bounds,
            active = active,
            attachedToBody = false
        )
        container.addFixture(fixture)
    }

    describe("uiAreaToWorld") {
        it("offsets the UI area by the camera view's bottom-left corner") {
            camera.position.add(10f * PPM, 2f * PPM, 0f)
            val world = uiAreaToWorld(
                camera = camera,
                uiArea = HEALTH_BAR,
                out = GameRectangle()
            )
            world.getX() shouldBe ((ConstVals.HEALTH_BAR_X + 10f) * PPM plusOrMinus 0.01f)
            world.getY() shouldBe ((ConstVals.STATS_BAR_Y + 2f) * PPM plusOrMinus 0.01f)
            world.getWidth() shouldBe (HEALTH_BAR.getWidth() plusOrMinus 0.01f)
            world.getHeight() shouldBe (HEALTH_BAR.getHeight() plusOrMinus 0.01f)
        }

        it("follows camera.up in a room turned by 90 degrees") {
            camera.up.set(-1f, 0f, 0f)
            val world = uiAreaToWorld(
                camera = camera,
                uiArea = HEALTH_BAR,
                out = GameRectangle()
            )
            val centerX = camera.position.x
            val centerY = camera.position.y
            world.getX() shouldBe (centerX - (HEALTH_BAR.getMaxY() - ConstVals.VIEW_HEIGHT * PPM / 2f) plusOrMinus 0.01f)
            world.getMaxX() shouldBe (centerX - (HEALTH_BAR.getY() - ConstVals.VIEW_HEIGHT * PPM / 2f) plusOrMinus 0.01f)
            world.getY() shouldBe (centerY + HEALTH_BAR.getX() - ConstVals.VIEW_WIDTH * PPM / 2f plusOrMinus 0.01f)
            world.getMaxY() shouldBe (centerY + HEALTH_BAR.getMaxX() - ConstVals.VIEW_WIDTH * PPM / 2f plusOrMinus 0.01f)
        }
    }

    describe("HudBarCover") {
        it("is not covered when nothing is in the world") {
            cover().covers(HEALTH_BAR) shouldBe false
        }

        it("is covered by a live player whose body overlaps the bar") {
            player(
                bounds = tiles(x = 0.75f, y = 8.5f, width = 1f, height = 1.5f),
                state = EntityExistenceState.LIVE
            )
            cover().covers(HEALTH_BAR) shouldBe true
        }

        it("is not covered by a player who is not in the world now") {
            player(
                bounds = tiles(x = 0.75f, y = 8.5f, width = 1f, height = 1.5f),
                state = EntityExistenceState.UNSPAWNED
            )
            cover().covers(HEALTH_BAR) shouldBe false
        }

        it("is not covered by a live player below the bar") {
            player(
                bounds = tiles(x = 0.75f, y = 6f, width = 1f, height = 1.5f),
                state = EntityExistenceState.LIVE
            )
            cover().covers(HEALTH_BAR) shouldBe false
        }

        it("is covered by an active damager that overlaps the bar") {
            fixture(
                type = FixtureType.DAMAGER,
                bounds = tiles(x = 0.2f, y = 10f, width = 0.5f, height = 0.5f),
                active = true
            )
            cover().covers(HEALTH_BAR) shouldBe true
        }

        it("is not covered by an inactive damager") {
            fixture(
                type = FixtureType.DAMAGER,
                bounds = tiles(x = 0.2f, y = 10f, width = 0.5f, height = 0.5f),
                active = false
            )
            cover().covers(HEALTH_BAR) shouldBe false
        }

        it("is not covered by an active fixture that is not a damager") {
            fixture(
                type = FixtureType.BODY,
                bounds = tiles(x = 0.2f, y = 11f, width = 0.5f, height = 0.5f),
                active = true
            )
            cover().covers(HEALTH_BAR) shouldBe false
        }

        it("is covered by an active damager that touches the bar's edge, as a wall vent next to the bar") {
            fixture(
                type = FixtureType.DAMAGER,
                bounds = tiles(x = 1f, y = 10f, width = 1.25f, height = 0.5f),
                active = true
            )
            cover().covers(HEALTH_BAR) shouldBe true
        }

        it("is not covered by an active damager in the bar's grid cell that is beyond the cover margin") {
            fixture(
                type = FixtureType.DAMAGER,
                bounds = tiles(x = 0f, y = 10f, width = 0.2f, height = 0.5f),
                active = true
            )
            cover().covers(HEALTH_BAR) shouldBe false
        }

        it("finds a live player near the bar who does not cover it") {
            player(
                bounds = tiles(x = 3f, y = 10f, width = 1f, height = 1.5f),
                state = EntityExistenceState.LIVE
            )
            cover().covers(HEALTH_BAR) shouldBe false
            cover().playerNear(HEALTH_BAR) shouldBe true
        }

        it("finds no player near the bar when the player is beyond the near margin") {
            player(
                bounds = tiles(x = 5f, y = 10f, width = 1f, height = 1.5f),
                state = EntityExistenceState.LIVE
            )
            cover().playerNear(HEALTH_BAR) shouldBe false
        }

        it("fails when the level has no world container") {
            containerInLevel = null
            shouldThrow<IllegalStateException> { cover().covers(HEALTH_BAR) }
        }
    }
})
