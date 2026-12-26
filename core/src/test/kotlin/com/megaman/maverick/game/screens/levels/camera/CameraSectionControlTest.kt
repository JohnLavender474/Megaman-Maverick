package com.megaman.maverick.game.screens.levels.camera

import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Rectangle
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.camera.CameraController
import com.maverick.game.engine.camera.CameraDrawOffset
import com.maverick.game.engine.camera.CameraFollow
import com.maverick.game.engine.camera.CameraLimitStage
import com.maverick.game.engine.camera.CameraRoomBounds
import com.maverick.game.engine.camera.CameraRoomTransition
import com.maverick.game.engine.camera.CameraRotation
import com.maverick.game.engine.camera.CameraView
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.EntityExistenceState
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.players.PlayerSlot
import com.maverick.game.engine.world.IDrawOffsets
import com.maverick.game.engine.world.body.IBody
import com.maverick.game.engine.world.container.SimpleGridWorldContainer
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.currentHealth
import com.megaman.maverick.game.entities.hazards.ViewEdgeHazard
import com.megaman.maverick.game.entities.megaman.stubOneRegionAtlas
import com.megaman.maverick.game.entities.state.CameraSubjectComponent
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.players.TestHealthPlayer
import com.megaman.maverick.game.state.ViewEdgeRule
import com.megaman.maverick.game.state.ViewEdgeRules
import com.megaman.maverick.game.testServices
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.mockk.mockk
import kotlin.math.abs

private const val DELTA = 1f / 60f
private const val EASE_SPEED = 100f

private val RULES = ViewEdgeRules(
    left = ViewEdgeRule.NONE,
    right = ViewEdgeRule.NONE,
    bottom = ViewEdgeRule.WARP,
    delay = 100f
)

private class NoOffsets : IDrawOffsets {
    override fun getDrawOffset(body: IBody, out: Vector2): Vector2 = out.setZero()
}

private class SectionRig(
    zoneList: Array<CameraZone> = Array(),
    scrollList: Array<CameraScrollSection> = Array(),
    x: Float = 1000f,
    y: Float = 500f,
    partnerY: Float = y,
    rules: ViewEdgeRules = RULES,
    partnerIsBot: Boolean = false,
    rooms: Array<RectangleMapObject> = Array.with(room("a", 0f, 0f, 2000f, 1000f))
) {
    val players = MegaPlayers(2)
    val services = testServices(engine = mockk<GameEngine>(relaxed = true), players = players)
    val lead = player(0, x, y)
    val partner = player(1, x, partnerY)
    val camera = OrthographicCamera().also {
        it.viewportWidth = 512f
        it.viewportHeight = 448f
    }
    val view = CameraView(camera, CameraRotation())
    val follow = CameraFollow(1f, { 0.1f })
    val transition = CameraRoomTransition(
        distanceOnTransition = 20f,
        transDelay = 0.1f,
        transDuration = 0.1f
    )
    val roomBounds = CameraRoomBounds(follow, transition, Vector2(50f, 50f)).also { it.gameRooms = rooms }
    val controller = CameraController(camera)
    val settled = controller.settledPosition
    val stage = CameraLimitStage(
        view = view,
        follow = follow,
        roomBounds = roomBounds,
        settledPosition = settled,
        defaultEaseSpeed = EASE_SPEED
    )
    val zones = CameraZones(follow).also { it.zones = zoneList }
    val scroll = CameraScroll(
        view = view,
        follow = follow,
        roomBounds = roomBounds,
        settledPosition = settled,
        fallDirection = { Direction.DOWN }
    ).also { it.sections = scrollList }
    val control = CameraSectionControl(
        view = view,
        follow = follow,
        roomBounds = roomBounds,
        transition = transition,
        zones = zones,
        scroll = scroll,
        players = players,
        rules = rules
    )
    val edges = CameraViewEdges(
        view = view,
        viewCenter = settled,
        players = players,
        rules = rules,
        hazard = ViewEdgeHazard(services).also { it.init() },
        spots = PartnerSpot(WarpSpotTest(32f, services.rules) { SimpleGridWorldContainer(32) }, view, settled),
        room = { roomBounds.currentGameRoom?.rectangle },
        sectionControlsView = { control.controlsView }
    ) { !transition.transitioning }
    val focus = PlayersFocus(
        players = players,
        view = view,
        edges = rules,
        keepActive = { !transition.transitioning },
        sectionControlsView = { control.controlsView },
        excluded = { edges.isHeld(it) }
    )

    init {
        if (partnerIsBot) players.setBot(PlayerSlot(1))
        stage.addRule(zones)
        stage.addRule(scroll)
        controller.addMover(roomBounds)
        controller.addMover(transition)
        controller.addMover(follow)
        controller.addMover(scroll)
        controller.addMover(stage)
        controller.addMover(CameraRoomClamp(view, stage))
        controller.addMover(CameraRoomScan(roomBounds))
        controller.addEffect(control)
        controller.addEffect(focus)
        controller.addEffect(edges)
        controller.addEffect(CameraDrawOffset(view, follow, stage, settled, NoOffsets()))
        follow.setFocus(camera, focus)
        roomBounds.subject = focus
        controller.reset()
        controller.update(DELTA)
    }

    private fun player(slot: Int, x: Float, y: Float): TestHealthPlayer {
        val player = TestHealthPlayer(services)
        player.body.setSize(20f, 20f).setCenter(x, y)
        player.addComponent(
            CameraSubjectComponent({ GameRectangle(player.body) }, { player.body.getCenter(Vector2()) })
        )
        players.register(PlayerSlot(slot), player)
        player.existenceState = EntityExistenceState.LIVE
        return player
    }

    fun step(frames: Int = 1) = repeat(frames) { controller.update(DELTA) }

    fun moveBoth(x: Float, y: Float) {
        lead.body.translate(x, y)
        partner.body.translate(x, y)
        step()
    }

    fun followDistance() = abs(settled.x - lead.body.getCenter(Vector2()).x)
}

private fun room(name: String, x: Float, y: Float, width: Float, height: Float) =
    RectangleMapObject(x, y, width, height).also { it.name = name }

private fun zone(x: Float, width: Float, minX: Float? = null, maxX: Float? = null) =
    CameraZone(bounds = Rectangle(x, 0f, width, 1000f), minX = minX, maxX = maxX)

class CameraSectionControlTest : DescribeSpec({

    describe("a room with a zone far from the players") {
        it("keeps the view edge rules on") {
            val rig = SectionRig(Array.with(zone(0f, 200f, maxX = 600f)))
            rig.step(5)
            rig.control.controlsView shouldBe false

            rig.partner.body.setCenter(1000f, 50f)
            rig.step(60)
            rig.edges.isHeld(rig.partner) shouldBe true
        }

        it("keeps the rules on for a partner that starts out of view, because no section put it there") {
            val rig = SectionRig(Array.with(zone(0f, 200f, maxX = 600f)), partnerY = 50f)
            rig.step(2)
            rig.edges.isHeld(rig.partner) shouldBe true
        }
    }

    describe("a zone that the players enter and leave") {
        it("turns the rules off on every frame that it moves the view, and on when the view is back at the follow") {
            val rig = SectionRig(Array.with(zone(1100f, 200f, minX = 1100f)))
            rig.step(2)
            rig.control.controlsView shouldBe false

            repeat(130) {
                rig.moveBoth(1f, 0f)
                if (rig.followDistance() > 0.1f) rig.control.controlsView shouldBe true
            }
            rig.step(60)
            (rig.followDistance() > 50f) shouldBe true

            repeat(60) {
                rig.moveBoth(-1f, 0f)
                if (rig.followDistance() > 1f) rig.control.controlsView shouldBe true
            }
            rig.zones.focusInZone shouldBe false
            rig.control.controlsView shouldBe true

            rig.step(300)
            rig.followDistance() shouldBe (0f plusOrMinus 0.01f)
            rig.control.controlsView shouldBe false
        }

        it("keeps the rules off in the whole zone, also where its limit does not bind the view") {
            val rig = SectionRig(Array.with(zone(900f, 400f, minX = 100f)))
            rig.step(5)
            rig.followDistance() shouldBe (0f plusOrMinus 0.01f)
            rig.control.controlsView shouldBe true
        }

        it("keeps the rules off for a partner out of view until it is back in view") {
            val rig = SectionRig(Array.with(zone(900f, 200f, minX = 100f)))
            rig.step(2)
            rig.partner.body.setCenter(1000f, 50f)
            rig.step(60)

            rig.lead.body.setCenter(1300f, 500f)
            rig.partner.body.setCenter(1300f, 50f)
            rig.step(120)
            rig.zones.focusInZone shouldBe false
            rig.control.controlsView shouldBe true
            rig.edges.isHeld(rig.partner) shouldBe false
            rig.partner.currentHealth shouldNotBe 0

            rig.partner.body.setCenter(1300f, 450f)
            rig.step(60)
            rig.control.controlsView shouldBe false
            rig.edges.isHeld(rig.partner) shouldBe false
        }

        it("does not wait for a partner that is not live") {
            val rig = SectionRig(Array.with(zone(900f, 200f, minX = 100f)))
            rig.step(2)
            rig.partner.existenceState = EntityExistenceState.UNSPAWNED
            rig.partner.body.setCenter(0f, 0f)
            rig.lead.body.setCenter(1300f, 500f)
            rig.step(120)
            rig.control.controlsView shouldBe false
        }

        it("does not move the view when the rules come back on") {
            val rig = SectionRig(Array.with(zone(900f, 200f, minX = 100f)))
            rig.step(2)
            rig.lead.body.setCenter(1300f, 690f)
            rig.partner.body.setCenter(1300f, 310f)
            rig.step(120)
            rig.control.controlsView shouldBe false
            rig.settled.y shouldBe (500f plusOrMinus 0.01f)
        }

        it("comes back on while a player stands at a side of the view that gets a wall") {
            val rig = SectionRig(
                zoneList = Array.with(zone(900f, 200f, minX = 100f)),
                rules = RULES.copy(left = ViewEdgeRule.WALL, right = ViewEdgeRule.WALL)
            )
            stubOneRegionAtlas(rig.services)
            MegaEntityFactory.init(rig.services)
            try {
                rig.lead.body.setCenter(1746f, 500f)
                rig.partner.body.setCenter(1254f, 500f)
                rig.step(20)
                rig.control.controlsView shouldBe true
                rig.step(20)
                rig.control.controlsView shouldBe false
            } finally {
                MegaEntityFactory.reset()
            }
        }

        it("does not wait for a bot that is in the view but far from the focus") {
            val rig = SectionRig(
                zoneList = Array.with(zone(900f, 200f, minX = 100f)),
                partnerIsBot = true
            )
            rig.step(2)
            rig.lead.body.setCenter(1950f, 500f)
            rig.partner.body.setCenter(1550f, 500f)
            rig.step(120)
            rig.control.controlsView shouldBe false

            rig.lead.body.setCenter(1000f, 500f)
            rig.step(120)
            rig.lead.body.setCenter(1950f, 500f)
            rig.partner.body.setCenter(1400f, 500f)
            rig.step(120)
            rig.control.controlsView shouldBe true
        }

        it("does not count a player in the last part of the view, where the focus would move to keep it") {
            val rig = SectionRig(Array.with(zone(900f, 200f, minX = 100f)))
            rig.step(2)
            rig.lead.body.setCenter(1300f, 710f)
            rig.partner.body.setCenter(1300f, 290f)
            rig.step(120)
            rig.settled.y shouldBe (500f plusOrMinus 0.01f)
            rig.control.controlsView shouldBe true
        }
    }

    describe("a zone that takes the view while a player is held") {
        it("keeps the hold, so the player does not drop out of the view") {
            val rig = SectionRig(Array.with(zone(1100f, 200f, minX = 1100f)))
            rig.partner.body.setCenter(1000f, 50f)
            rig.step(60)
            rig.edges.isHeld(rig.partner) shouldBe true

            rig.lead.body.setCenter(1200f, 500f)
            rig.step(60)
            rig.control.controlsView shouldBe true
            rig.edges.isHeld(rig.partner) shouldBe true
            rig.partner.body.physics.gravityOn shouldBe false
        }

        it("starts no new hold") {
            val rig = SectionRig(Array.with(zone(900f, 400f, minX = 100f)))
            rig.step(2)
            rig.partner.body.setCenter(1000f, 50f)
            rig.step(60)
            rig.edges.isHeld(rig.partner) shouldBe false
        }
    }

    describe("a scroll") {
        val section = { CameraScrollSection(Rectangle(900f, 0f, 300f, 1000f), Direction.RIGHT, 200f) }

        it("turns the rules off from its start until the view is back at the follow") {
            val rig = SectionRig(scrollList = Array.with(section()), x = 700f)
            rig.step(5)
            rig.control.controlsView shouldBe false

            rig.moveBoth(250f, 0f)
            rig.step(60)
            rig.scroll.sectionRunning shouldBe true
            rig.control.controlsView shouldBe true

            rig.moveBoth(-200f, 0f)
            rig.scroll.sectionRunning shouldBe true
            rig.control.controlsView shouldBe true

            rig.moveBoth(800f, 0f)
            repeat(600) {
                rig.step()
                if (rig.scroll.sectionRunning || rig.followDistance() > 1f) rig.control.controlsView shouldBe true
            }
            rig.scroll.sectionRunning shouldBe false
            rig.followDistance() shouldBe (0f plusOrMinus 0.01f)
            rig.control.controlsView shouldBe false
        }

        it("turns the rules off again where its kept edge holds the view") {
            val rig = SectionRig(scrollList = Array.with(section()), x = 950f)
            rig.step(600)
            rig.scroll.sectionRunning shouldBe false
            rig.moveBoth(600f, 0f)
            rig.step(600)
            rig.control.controlsView shouldBe false

            rig.moveBoth(-150f, 0f)
            rig.step(120)
            (rig.followDistance() > 1f) shouldBe true
            rig.control.controlsView shouldBe true
        }
    }

    describe("the other rules") {
        it("gives no control in a room with no section, also with a player out of view") {
            val rig = SectionRig(
                zoneList = Array.with(zone(2500f, 200f, minX = 100f)),
                partnerY = 50f
            )
            rig.step(5)
            rig.control.controlsView shouldBe false
            rig.edges.isHeld(rig.partner) shouldBe true
        }

        it("keeps its answer while the follow is smooth, and still sees a zone start") {
            val rig = SectionRig(Array.with(zone(1100f, 200f, minX = 1100f)))
            rig.step(2)
            rig.moveBoth(40f, 0f)
            rig.follow.startSmoothFollow()
            rig.step(3)
            rig.follow.smooth shouldBe true
            rig.control.controlsView shouldBe false

            rig.moveBoth(100f, 0f)
            rig.step(60)
            rig.control.controlsView shouldBe true
        }

        it("keeps the control while the follow is smooth, because it cannot compare the view with it") {
            val rig = SectionRig(
                zoneList = Array.with(zone(900f, 200f, minX = 100f)),
                rules = RULES.copy(bottom = ViewEdgeRule.NONE)
            )
            rig.step(2)
            rig.follow.startSmoothFollow()
            rig.moveBoth(300f, 0f)
            rig.step(120)
            rig.zones.focusInZone shouldBe false
            rig.control.controlsView shouldBe true

            rig.follow.stopSmoothFollow()
            rig.step(2)
            rig.control.controlsView shouldBe false
        }

        it("reads a zone in the next room on the last frame of a transition") {
            val rig = SectionRig(
                zoneList = Array.with(zone(1000f, 400f, minX = 1000f)),
                x = 985f,
                rooms = Array.with(room("a", 0f, 0f, 1000f, 1000f), room("b", 1000f, 0f, 1000f, 1000f))
            )
            rig.moveBoth(20f, 0f)
            rig.transition.transitioning shouldBe true
            var frames = 0
            while (rig.transition.transitioning && frames++ < 200) rig.step()
            rig.transition.transitioning shouldBe false
            rig.control.controlsView shouldBe true
        }

        it("ends the control on a reset") {
            val rig = SectionRig(Array.with(zone(900f, 400f, minX = 100f)))
            rig.step(2)
            rig.control.controlsView shouldBe true
            rig.control.reset()
            rig.control.controlsView shouldBe false
        }
    }

    describe("PlayersFocus when a section takes the view") {
        it("eases from the kept focus to the midpoint, with no jump") {
            val rig = SectionRig()
            var controls = false
            val focus = PlayersFocus(
                players = rig.players,
                view = rig.view,
                edges = RULES,
                sectionControlsView = { controls }
            )
            rig.lead.body.setCenter(1000f, 800f)
            rig.partner.body.setCenter(1000f, 200f)
            focus.reset()
            val kept = focus.getFocusPosition().y
            (kept > 550f) shouldBe true

            controls = true
            focus.getFocusPosition().y shouldBe (kept plusOrMinus 0.01f)
            focus.update(rig.camera, PlayersFocus.EASE_DURATION)
            focus.getFocusPosition().y shouldBe (500f plusOrMinus 0.01f)
        }
    }
})
