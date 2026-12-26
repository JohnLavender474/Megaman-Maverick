package com.megaman.maverick.game.screens.levels.blackhole

import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.math.Vector3
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.camera.CameraRotation
import com.maverick.game.engine.camera.CameraView
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.EntityExistenceState
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.locks.isLocked
import com.maverick.game.engine.players.PlayerSlot
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.container.SimpleGridWorldContainer
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.decorations.BlackHoleTear
import com.megaman.maverick.game.entities.state.PlayPhase
import com.megaman.maverick.game.entities.state.WeaponWindupComponent
import com.megaman.maverick.game.entities.state.playPhase
import com.megaman.maverick.game.entities.state.setPlayPhase
import com.megaman.maverick.game.locks.MegaLockGroup
import com.megaman.maverick.game.oneRegionAtlas
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.players.TestFreezer
import com.megaman.maverick.game.players.TestHealthPlayer
import com.megaman.maverick.game.players.WorldGravity
import com.megaman.maverick.game.screens.levels.camera.PartnerSpot
import com.megaman.maverick.game.screens.levels.camera.WarpSpotTest
import com.megaman.maverick.game.state.GameState
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.getCenter
import com.megaman.maverick.game.world.body.setBodySense
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

private const val PPM = ConstVals.PPM.toFloat()
private const val STEP = 0.1f
private const val SIZE = 10f
private const val HEIGHT = 1.5f * PPM
private const val FLOOR_TOP = 35f

private class FallRig(playerCount: Int = 1) {
    val engine = mockk<GameEngine>(relaxed = true)
    val players = MegaPlayers(2)
    val gravity = WorldGravity(players)
    val gameState = GameState().also { it.setLives(3) }
    val services = testServices(
        engine = engine,
        players = players,
        gravity = gravity,
        gameState = gameState
    )
    val world = SimpleGridWorldContainer(ConstVals.PPM)
    var playerMovesHeld = false
    var takeRefused = false
    var returns = 0
    var worldSteps = true
    var outletSpot: Vector2? = null
    val takenAt = mutableListOf<Vector2>()
    private var steps = 0
    val viewCenter = Vector3(200f, 40f, 0f)
    val fall: BlackHoleFall
    val first = player(
        slot = 0,
        x = 200f
    )
    val second = if (playerCount > 1) player(
        slot = 1,
        x = 230f
    ) else null

    init {
        block(
            x = 0f,
            y = FLOOR_TOP - SIZE
        )
        val atlas = oneRegionAtlas()
        every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
        MegaEntityFactory.init(services)
        val camera = OrthographicCamera().also {
            it.viewportWidth = 200f
            it.viewportHeight = 160f
        }
        val spots = WarpSpotTest(
            ppm = PPM,
            rules = services.rules,
            world = { world }
        )
        fall = BlackHoleFall(
            services = services,
            partnerSpot = PartnerSpot(
                spots = spots,
                view = CameraView(
                    camera = camera,
                    rotation = CameraRotation()
                ),
                viewCenter = viewCenter
            ),
            dropSpots = spots,
            playerMovesHeld = { playerMovesHeld },
            takeRefused = { takeRefused },
            worldSteps = { steps },
            returnToCheckpoint = { returns++ },
            checkpointProps = { slot ->
                props(
                    ConstKeys.BOUNDS pairTo GameRectangle(
                        x = 595f + slot.index * 100f,
                        y = FLOOR_TOP,
                        width = SIZE,
                        height = SIZE
                    )
                )
            },
            closestOutlet = { point ->
                takenAt.add(Vector2(point))
                outletSpot?.let { outletAt(it) }
            }
        )
    }

    private fun outletAt(center: Vector2) = BlackHoleOutlet(
        checkpoint = RectangleMapObject(),
        bounds = GameRectangle().setSize(
            width = 3f * PPM,
            height = 2f * PPM
        ).setCenter(center)
    )

    fun block(x: Float, y: Float) {
        val body = Body(
            type = BodyType.STATIC,
            x = x,
            y = y,
            width = 1000f,
            height = SIZE
        )
        body.putProperty(
            key = ConstKeys.ENTITY,
            p = TestFreezer(services)
        )
        world.addBody(body)
    }

    private fun player(slot: Int, x: Float): TestHealthPlayer {
        val player = TestHealthPlayer(services)
        player.addComponent(WeaponWindupComponent())
        player.addComponent(SpritesComponent(GameSprite()))
        player.body.setSize(
            width = SIZE,
            height = HEIGHT
        ).setCenter(
            x = x,
            y = FLOOR_TOP + HEIGHT / 2f
        )
        player.body.setBodySense(
            bodySense = BodySense.FEET_ON_GROUND,
            value = true
        )
        players.register(
            slot = PlayerSlot(slot),
            entity = player
        )
        player.existenceState = EntityExistenceState.LIVE
        return player
    }

    fun takeIntoShaft(player: TestHealthPlayer) {
        fall.take(player)
        update(0f)
    }

    fun update(delta: Float) {
        fall.update(delta)
        if (worldSteps) steps++
    }

    fun run(seconds: Float) = repeat(Math.round(seconds / STEP)) { update(STEP) }

    fun runToTear() {
        while (fall.coversWorld) update(STEP)
    }

    fun tears(): List<Vector2> {
        val spawned = mutableListOf<Properties>()
        verify(atLeast = 0) {
            engine.spawn(
                entity = ofType<BlackHoleTear>(),
                spawnProps = capture(spawned)
            )
        }
        return spawned.map { it.get(ConstKeys.POSITION, Vector2::class)!! }
    }
}

private fun TestHealthPlayer.isHeld() = isLocked(MegaLockGroup.MOVEMENT) && isLocked(MegaLockGroup.BEHAVIORS) &&
    isLocked(MegaLockGroup.DAMAGE) && !body.physics.gravityOn && !body.physics.collisionOn

private fun TestHealthPlayer.isFree() = !isLocked(MegaLockGroup.MOVEMENT) && !isLocked(MegaLockGroup.BEHAVIORS) &&
    !isLocked(MegaLockGroup.DAMAGE) && body.physics.gravityOn && body.physics.collisionOn

class BlackHoleFallTest : DescribeSpec({

    afterEach { MegaEntityFactory.reset() }

    describe("taking a player") {
        it("holds a lone player out of play, and starts the shaft at the next update") {
            val rig = FallRig()
            rig.first.body.physics.velocity.set(50f, -80f)

            rig.fall.take(rig.first) shouldBe true

            rig.fall.inShaft shouldBe false
            rig.fall.isAway(rig.first) shouldBe true
            rig.fall.hasFallingPlayer shouldBe true
            rig.first.isHeld() shouldBe true
            rig.first.playPhase shouldBe PlayPhase.PRE_PLAY
            rig.first.body.physics.velocity shouldBe Vector2()

            rig.run(STEP)
            rig.fall.inShaft shouldBe true
            rig.first.isHeld() shouldBe true
        }

        it("starts the shaft of a lone player only after a turn or a gate that began in the frame of the take") {
            val rig = FallRig()
            rig.fall.take(rig.first) shouldBe true
            rig.playerMovesHeld = true
            rig.run(BlackHoleFall.FALL_TIME + 1f)

            rig.fall.inShaft shouldBe false
            rig.fall.isAway(rig.first) shouldBe true
            rig.first.isHeld() shouldBe true
            rig.returns shouldBe 0

            rig.playerMovesHeld = false
            rig.run(STEP)
            rig.fall.inShaft shouldBe true
        }

        it("refuses while the player moves are held or the player is refused, and changes nothing") {
            val rig = FallRig()
            rig.playerMovesHeld = true
            rig.fall.take(rig.first) shouldBe false
            rig.playerMovesHeld = false
            rig.takeRefused = true
            rig.fall.take(rig.first) shouldBe false

            rig.fall.hasFallingPlayer shouldBe false
            rig.first.isFree() shouldBe true
            rig.first.playPhase shouldBe PlayPhase.IN_PLAY
        }

        it("refuses a frozen player") {
            val rig = FallRig()
            rig.first.freeze.freeze()

            rig.fall.take(rig.first) shouldBe false
        }

        it("refuses a dead player and a player who falls already") {
            val rig = FallRig()
            rig.first.existenceState = EntityExistenceState.UNSPAWNED
            rig.fall.take(rig.first) shouldBe false

            rig.first.existenceState = EntityExistenceState.LIVE
            rig.fall.take(rig.first) shouldBe true
            rig.fall.take(rig.first) shouldBe false
        }
    }

    describe("the shaft") {
        it("lasts the fall time, then returns to the checkpoint once and opens a tear over it") {
            val rig = FallRig()
            rig.takeIntoShaft(rig.first)

            rig.run(BlackHoleFall.FALL_TIME - 2f * STEP)
            rig.returns shouldBe 0
            rig.tears() shouldBe emptyList()

            rig.run(5f * STEP)
            rig.returns shouldBe 1
            rig.fall.inShaft shouldBe false
            val top = FLOOR_TOP + HEIGHT / 2f + BlackHoleFall.MAX_DROP_HEIGHT * PPM
            rig.tears() shouldBe listOf(Vector2(600f, top))
            rig.first.body.getCenter().x shouldBe (600f plusOrMinus 0.01f)
            rig.first.body.getCenter().y shouldBe (top plusOrMinus 0.01f)
        }

        it("holds the player until the tear is open, then drops the player with damage recovery") {
            val rig = FallRig()
            rig.takeIntoShaft(rig.first)
            rig.runToTear()

            rig.update(BlackHoleTear.OPEN_TIME - 0.05f)
            rig.first.isHeld() shouldBe true
            rig.first.playPhase shouldBe PlayPhase.PRE_PLAY

            rig.update(STEP)
            rig.first.isFree() shouldBe true
            rig.first.playPhase shouldBe PlayPhase.IN_PLAY
            rig.first.recovery.recovering shouldBe true
            rig.fall.hasFallingPlayer shouldBe false
        }

        it("covers the world and holds the player until a world step after the frame of the return") {
            val rig = FallRig()
            rig.fall.coversWorld shouldBe false
            rig.takeIntoShaft(rig.first)
            rig.fall.coversWorld shouldBe true

            while (rig.fall.inShaft) rig.update(STEP)
            rig.worldSteps = false
            rig.run(1f)
            rig.fall.coversWorld shouldBe true
            rig.fall.hasFallingPlayer shouldBe true
            rig.first.isHeld() shouldBe true
            rig.tears() shouldBe emptyList()

            rig.worldSteps = true
            rig.run(2f * STEP)
            rig.fall.coversWorld shouldBe false
            rig.tears().size shouldBe 1
        }

        it("shows a player as the hole took the player, also when the shaft starts later") {
            val rig = FallRig(playerCount = 2)
            val sprite = GameSprite().also { it.setSize(3f, 4f) }
            rig.second!!.addComponent(SpritesComponent("main" pairTo sprite))
            rig.fall.take(rig.second)
            rig.fall.lookOf(rig.second) shouldBe null
            sprite.setSize(7f, 7f)
            rig.takeIntoShaft(rig.first)

            rig.fall.lookOf(rig.second)!!.width shouldBe 3f
            rig.fall.lookOf(rig.second)!!.height shouldBe 4f
        }

        it("waits at the open tear while the player moves are held") {
            val rig = FallRig()
            rig.takeIntoShaft(rig.first)
            rig.runToTear()
            rig.playerMovesHeld = true
            rig.run(1f)
            rig.first.isHeld() shouldBe true

            rig.playerMovesHeld = false
            rig.run(STEP)
            rig.first.isFree() shouldBe true
        }

        it("costs no life") {
            val rig = FallRig()
            rig.takeIntoShaft(rig.first)
            rig.run(BlackHoleFall.FALL_TIME + 1f)

            rig.gameState.getLives(PlayerSlot(0)) shouldBe 3
        }

        it("opens the tear lower under a low ceiling") {
            val rig = FallRig()
            rig.block(
                x = 0f,
                y = FLOOR_TOP + HEIGHT + 1.5f * PPM + 2f
            )
            rig.takeIntoShaft(rig.first)
            rig.runToTear()

            rig.tears() shouldBe listOf(Vector2(600f, FLOOR_TOP + HEIGHT / 2f + 1.5f * PPM))
        }

        it("opens the tear lower under a ceiling that spawns only after the return") {
            val rig = FallRig()
            rig.takeIntoShaft(rig.first)
            while (rig.fall.inShaft) rig.run(STEP)
            rig.run(STEP)
            rig.block(
                x = 0f,
                y = FLOOR_TOP + HEIGHT + 1.5f * PPM + 2f
            )
            rig.runToTear()

            rig.tears() shouldBe listOf(Vector2(600f, FLOOR_TOP + HEIGHT / 2f + 1.5f * PPM))
        }

        it("finds the place of the tear for the standing body of a player taken in a slide") {
            val rig = FallRig()
            rig.block(
                x = 0f,
                y = FLOOR_TOP + HEIGHT + 1.5f * PPM + 2f
            )
            rig.first.body.setSize(
                width = SIZE,
                height = 0.9f * PPM
            )
            rig.takeIntoShaft(rig.first)
            rig.runToTear()

            rig.tears() shouldBe listOf(Vector2(600f, FLOOR_TOP + HEIGHT / 2f + 1.5f * PPM))
            rig.first.body.getHeight() shouldBe HEIGHT
        }

        it("opens the tear on the side away from the gravity") {
            val rig = FallRig()
            rig.world.clear()
            rig.gravity.set(Direction.DOWN)
            rig.takeIntoShaft(rig.first)
            rig.runToTear()

            rig.tears() shouldBe
                listOf(Vector2(600f, FLOOR_TOP + HEIGHT / 2f - BlackHoleFall.MAX_DROP_HEIGHT * PPM))
        }

        it("can take the player again after the return") {
            val rig = FallRig()
            rig.takeIntoShaft(rig.first)
            rig.run(BlackHoleFall.FALL_TIME + 1f)

            rig.fall.take(rig.first) shouldBe true
            rig.update(0f)
            rig.fall.shaftTime shouldBe 0f
        }
    }

    describe("an outlet") {
        it("opens the tear at its center, also under a low ceiling, and holds the player there until then") {
            val rig = FallRig()
            val spot = Vector2(450f, FLOOR_TOP + HEIGHT / 2f + 4f)
            rig.outletSpot = spot
            rig.block(
                x = 0f,
                y = FLOOR_TOP + HEIGHT + 0.25f * PPM
            )
            rig.takeIntoShaft(rig.first)
            while (rig.fall.inShaft) rig.update(STEP)
            rig.first.body.getCenter() shouldBe spot
            rig.fall.coversWorld shouldBe true
            rig.tears() shouldBe emptyList()

            rig.runToTear()
            rig.tears() shouldBe listOf(spot)
            rig.first.body.getCenter() shouldBe spot
        }

        it("does not raise the tear in free space") {
            val rig = FallRig()
            val spot = Vector2(450f, 300f)
            rig.outletSpot = spot
            rig.takeIntoShaft(rig.first)
            rig.runToTear()

            rig.tears() shouldBe listOf(spot)
        }

        it("is one for both players, from the place where the lowest slot was taken, with the slot offset") {
            val rig = FallRig(playerCount = 2)
            rig.outletSpot = Vector2(450f, 100f)
            rig.fall.take(rig.second!!)
            rig.run(1f)
            val firstTakenAt = Vector2(rig.first.body.getCenter())
            rig.takeIntoShaft(rig.first)
            rig.runToTear()

            rig.takenAt shouldBe listOf(firstTakenAt)
            rig.tears() shouldBe listOf(Vector2(450f, 100f), Vector2(450f + PPM, 100f))
        }

        it("does not change the place next to the partner in the away form") {
            val rig = FallRig(playerCount = 2)
            rig.outletSpot = Vector2(450f, 100f)
            rig.fall.take(rig.second!!)
            rig.run(BlackHoleFall.FALL_TIME + 2f * STEP)

            rig.takenAt shouldBe emptyList()
            rig.tears().single().x shouldBe (200f + PPM plusOrMinus 0.01f)
        }
    }

    describe("co-op") {
        it("keeps the stage running for the partner while the player is away") {
            val rig = FallRig(playerCount = 2)
            rig.fall.take(rig.second!!) shouldBe true

            rig.fall.inShaft shouldBe false
            rig.fall.isAway(rig.second) shouldBe true
            rig.fall.isAway(rig.first) shouldBe false
            rig.first.isFree() shouldBe true
            rig.run(BlackHoleFall.FALL_TIME - 2f * STEP)
            rig.tears() shouldBe emptyList()
        }

        it("drops the player next to the partner after the fall time, and not at the checkpoint") {
            val rig = FallRig(playerCount = 2)
            rig.fall.take(rig.second!!)
            rig.run(BlackHoleFall.FALL_TIME + 2f * STEP)

            rig.returns shouldBe 0
            rig.tears().single().x shouldBe (200f + PPM plusOrMinus 0.01f)
            rig.run(1f)
            rig.second.isFree() shouldBe true
            rig.second.playPhase shouldBe PlayPhase.IN_PLAY
        }

        it("keeps the tear in the view over a partner near the top of it") {
            val rig = FallRig(playerCount = 2)
            rig.viewCenter.y = 5f
            rig.first.body.setBodySense(
                bodySense = BodySense.FEET_ON_GROUND,
                value = false
            )
            rig.fall.take(rig.second!!)
            rig.run(BlackHoleFall.FALL_TIME + BlackHoleFall.PARTNER_SPOT_CAP + 2f * STEP)

            rig.tears().single().y shouldBe (FLOOR_TOP + HEIGHT / 2f + 0.5f * PPM plusOrMinus 0.01f)
        }

        it("waits while the player moves are held") {
            val rig = FallRig(playerCount = 2)
            rig.fall.take(rig.second!!)
            rig.playerMovesHeld = true
            rig.run(BlackHoleFall.FALL_TIME + 1f)
            rig.tears() shouldBe emptyList()

            rig.playerMovesHeld = false
            rig.run(STEP)
            rig.tears().size shouldBe 1
        }

        it("waits for a partner in the air, and drops on the partner's spot after the cap") {
            val rig = FallRig(playerCount = 2)
            rig.first.body.setBodySense(
                bodySense = BodySense.FEET_ON_GROUND,
                value = false
            )
            rig.fall.take(rig.second!!)
            rig.run(BlackHoleFall.FALL_TIME + BlackHoleFall.PARTNER_SPOT_CAP - 2f * STEP)
            rig.tears() shouldBe emptyList()

            rig.run(4f * STEP)
            rig.tears().single().x shouldBe (200f plusOrMinus 0.01f)
        }

        it("starts the shaft for both when the partner falls too, and returns each to the checkpoint") {
            val rig = FallRig(playerCount = 2)
            rig.fall.take(rig.second!!)
            rig.run(2f)
            rig.fall.take(rig.first) shouldBe true
            rig.update(0f)

            rig.fall.inShaft shouldBe true
            rig.fall.shaftTime shouldBe 0f
            rig.runToTear()
            rig.returns shouldBe 1
            rig.tears().map { it.x } shouldBe listOf(600f, 700f)
        }

        it("starts the shaft when the partner dies while the player is away") {
            val rig = FallRig(playerCount = 2)
            rig.fall.take(rig.second!!)
            rig.run(1f)
            rig.first.existenceState = EntityExistenceState.UNSPAWNED
            rig.run(STEP)

            rig.fall.inShaft shouldBe true
        }

        it("starts the shaft only after the player moves are free when the partner dies while they are held") {
            val rig = FallRig(playerCount = 2)
            rig.fall.take(rig.second!!)
            rig.run(1f)
            rig.playerMovesHeld = true
            rig.first.existenceState = EntityExistenceState.UNSPAWNED
            rig.run(BlackHoleFall.FALL_TIME + 1f)
            rig.fall.inShaft shouldBe false
            rig.fall.isAway(rig.second) shouldBe true
            rig.returns shouldBe 0

            rig.playerMovesHeld = false
            rig.run(STEP)
            rig.fall.inShaft shouldBe true
        }

        it("starts the shaft when the partner is out of play") {
            val rig = FallRig(playerCount = 2)
            rig.first.setPlayPhase(PlayPhase.POST_PLAY)
            rig.takeIntoShaft(rig.second!!)

            rig.fall.inShaft shouldBe true
        }

        it("takes a bot along with the only human player") {
            val rig = FallRig(playerCount = 2)
            rig.players.setBot(PlayerSlot(1))
            rig.takeIntoShaft(rig.first)

            rig.fall.inShaft shouldBe true
            rig.second!!.isHeld() shouldBe true
        }
    }

    describe("the end of a fall from outside") {
        it("frees the player at a reset, in the shaft, after the return and away") {
            val shaft = FallRig()
            shaft.takeIntoShaft(shaft.first)
            shaft.fall.reset()
            shaft.fall.hasFallingPlayer shouldBe false
            shaft.fall.inShaft shouldBe false
            shaft.first.isFree() shouldBe true

            val returned = FallRig()
            returned.takeIntoShaft(returned.first)
            while (returned.fall.inShaft) returned.update(STEP)
            returned.fall.reset()
            returned.fall.coversWorld shouldBe false
            returned.fall.hasFallingPlayer shouldBe false
            returned.first.isFree() shouldBe true

            val away = FallRig(playerCount = 2)
            away.fall.take(away.second!!)
            away.fall.reset()
            away.second.isFree() shouldBe true
        }

        it("frees an away player who leaves the game") {
            val rig = FallRig(playerCount = 2)
            rig.fall.take(rig.second!!)
            rig.second.existenceState = EntityExistenceState.UNSPAWNED
            rig.run(STEP)

            rig.fall.hasFallingPlayer shouldBe false
            rig.second.isFree() shouldBe true
        }
    }
})
