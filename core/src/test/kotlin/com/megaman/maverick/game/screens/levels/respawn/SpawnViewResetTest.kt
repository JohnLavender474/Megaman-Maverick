package com.megaman.maverick.game.screens.levels.respawn

import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Rectangle
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.camera.CameraController
import com.maverick.game.engine.camera.CameraFollow
import com.maverick.game.engine.camera.CameraLimitStage
import com.maverick.game.engine.camera.CameraRoomBounds
import com.maverick.game.engine.camera.CameraRoomTransition
import com.maverick.game.engine.camera.CameraRotation
import com.maverick.game.engine.camera.CameraView
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.EntityExistenceState
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.EventsManager
import com.maverick.game.engine.events.IEventListener
import com.maverick.game.engine.players.PlayerSlot
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.state.CameraSubjectComponent
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.players.TestHealthPlayer
import com.megaman.maverick.game.screens.levels.camera.CameraRoomClamp
import com.megaman.maverick.game.screens.levels.camera.CameraScroll
import com.megaman.maverick.game.screens.levels.camera.CameraScrollSection
import com.megaman.maverick.game.screens.levels.camera.PlayersFocus
import com.megaman.maverick.game.screens.levels.camera.isPastCameraEdge
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.world.body.getBounds
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.shouldBe

private const val SPAWN_Y = 30f

private class ViewRig(startY: Float = SPAWN_Y) : IEventListener {
    override val eventKeyMask: ObjectSet<Any> = objectSetOf(EventType.SET_TO_ROOM_NO_TRANS)
    val roomEvents = Array<Event>()
    val events = EventsManager().also { it.addListener(this) }
    val players = MegaPlayers(2)
    private val services = testServices(
        events = events,
        players = players
    )
    val low = room("low", 0f, 600f)
    val high = room("high", 600f, 400f)
    val camera = OrthographicCamera().also {
        it.viewportWidth = 100f
        it.viewportHeight = 80f
    }
    val view = CameraView(
        camera = camera,
        rotation = CameraRotation()
    )
    val follow = CameraFollow(
        smoothStopDistance = 1f,
        interpolationValue = { 0.1f }
    )
    val transition = CameraRoomTransition(
        distanceOnTransition = 20f,
        transDelay = 0.1f,
        transDuration = 0.1f
    )
    val roomBounds = CameraRoomBounds(
        follow = follow,
        transition = transition,
        transitionScannerDimensions = Vector2(50f, 50f)
    ).also { it.gameRooms = Array.with(low, high) }
    val controller = CameraController(camera)
    val scroll = CameraScroll(
        view = view,
        follow = follow,
        roomBounds = roomBounds,
        settledPosition = controller.settledPosition,
        fallDirection = { Direction.DOWN }
    )
    val stage = CameraLimitStage(
        view = view,
        follow = follow,
        roomBounds = roomBounds,
        settledPosition = controller.settledPosition,
        defaultEaseSpeed = 100f
    )
    val focus = PlayersFocus(players)
    val viewReset = SpawnViewReset(
        controller = controller,
        follow = follow,
        roomBounds = roomBounds,
        events = events
    )
    val first = player(0, startY)
    val second = player(1, startY)

    init {
        val section = CameraScrollSection(
            bounds = Rectangle(0f, 0f, 100f, 400f),
            direction = Direction.UP,
            speed = 100f
        )
        scroll.sections = Array.with(section)
        stage.addRule(scroll)
        controller.addMover(roomBounds)
        controller.addMover(transition)
        controller.addMover(follow)
        controller.addMover(scroll)
        controller.addMover(stage)
        controller.addMover(CameraRoomClamp(view = view, stage = stage))
        controller.addEffect(focus)
        follow.setFocus(camera, focus)
        roomBounds.subject = focus
        controller.reset()
        controller.update(0.01f)
    }

    override fun onEvent(event: Event) {
        roomEvents.add(event)
    }

    private fun room(name: String, y: Float, height: Float) =
        RectangleMapObject(0f, y, 100f, height).also { it.name = name }

    private fun player(slot: Int, y: Float): TestHealthPlayer {
        val player = TestHealthPlayer(services)
        player.body.setSize(10f, 10f).setCenter(50f, y)
        player.addComponent(CameraSubjectComponent({ GameRectangle(player.body) }, { player.body.getCenter(Vector2()) }))
        players.register(PlayerSlot(slot), player)
        player.existenceState = EntityExistenceState.LIVE
        return player
    }

    fun rideScrollToEnd() = repeat(50) {
        controller.update(0.1f)
        first.body.setCenter(50f, camera.position.y)
        second.body.setCenter(50f, camera.position.y)
    }

    fun die(player: TestHealthPlayer) {
        player.existenceState = EntityExistenceState.UNSPAWNED
    }

    fun spawnLow(player: TestHealthPlayer) {
        player.body.setCenter(50f, SPAWN_Y)
        player.existenceState = EntityExistenceState.LIVE
    }

    fun spawnBounds() = GameRectangle().setSize(10f, 10f).setCenter(50f, SPAWN_Y)

    fun isPastKillEdge(player: TestHealthPlayer): Boolean {
        val edge = stage.killEdge(Direction.DOWN) ?: return false
        return isPastCameraEdge(
            bounds = player.body.getBounds(),
            direction = Direction.DOWN,
            edge = edge
        )
    }
}

class SpawnViewResetTest : DescribeSpec({

    describe("a spawn below a finished upward scroll") {
        it("is past the kill edge while the other player holds the view (#587)") {
            val rig = ViewRig()
            rig.rideScrollToEnd()
            rig.stage.killEdge(Direction.DOWN)!! shouldBeGreaterThan 100f

            rig.die(rig.first)
            rig.controller.update(0.01f)
            rig.spawnLow(rig.first)
            repeat(100) { rig.controller.update(0.01f) }
            rig.isPastKillEdge(rig.first) shouldBe true
        }

        it("is in view and not past the kill edge after the view reset") {
            val rig = ViewRig()
            rig.rideScrollToEnd()
            rig.die(rig.first)
            rig.die(rig.second)
            rig.controller.update(0.01f)

            rig.follow.startSmoothFollow()
            rig.viewReset.showSpawn(rig.spawnBounds())
            rig.spawnLow(rig.first)
            rig.controller.update(0.01f)
            rig.viewReset.settleView()
            rig.camera.position.y shouldBe 40f
            rig.isPastKillEdge(rig.first) shouldBe false
            repeat(9) {
                rig.controller.update(0.01f)
                rig.isPastKillEdge(rig.first) shouldBe false
            }
            rig.camera.position.y shouldBe 40f
        }
    }

    describe("the room event") {
        it("is sent when the spawn is in another room, which is then the current room") {
            val rig = ViewRig(startY = 700f)
            rig.roomBounds.currentGameRoom shouldBe rig.high
            rig.die(rig.first)
            rig.die(rig.second)
            rig.viewReset.showSpawn(rig.spawnBounds())
            rig.spawnLow(rig.first)
            rig.controller.update(0.01f)
            rig.events.run()

            rig.roomBounds.currentGameRoom shouldBe rig.low
            rig.roomEvents.size shouldBe 1
            rig.roomEvents[0].getProperty(ConstKeys.ROOM, RectangleMapObject::class) shouldBe rig.low
        }

        it("is not sent when the spawn is in the current room") {
            val rig = ViewRig()
            rig.viewReset.showSpawn(rig.spawnBounds())
            rig.controller.update(0.01f)
            rig.events.run()
            rig.roomEvents.size shouldBe 0
        }
    }
})
