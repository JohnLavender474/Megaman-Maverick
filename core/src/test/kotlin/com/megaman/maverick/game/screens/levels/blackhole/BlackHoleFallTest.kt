package com.megaman.maverick.game.screens.levels.blackhole

import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.g2d.TextureAtlas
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

/** Player 0 is at x 200, player 1 at x 230; the checkpoint of slot n is at x 600 + 100 n. All stand on one floor. */
private class FallRig(playerCount: Int = 1) {
    val engine = mockk<GameEngine>(relaxed = true)
    val players = MegaPlayers(2)
    val gravity = WorldGravity(players)
    val gameState = GameState().also { it.setLives(3) }
    val services = testServices(engine = engine, players = players, gravity = gravity, gameState = gameState)
    val world = SimpleGridWorldContainer(ConstVals.PPM)
    var held = false
    var refused = false
    var returns = 0
    val viewCenter = Vector3(200f, 40f, 0f)
    val fall: BlackHoleFall
    val first = player(0, 200f)
    val second = if (playerCount > 1) player(1, 230f) else null

    init {
        block(0f, FLOOR_TOP - SIZE)
        val atlas = oneRegionAtlas()
        every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
        MegaEntityFactory.init(services)
        val camera = OrthographicCamera().also {
            it.viewportWidth = 200f
            it.viewportHeight = 160f
        }
        val spots = WarpSpotTest(PPM, services.rules) { world }
        fall = BlackHoleFall(
            services = services,
            partnerSpot = PartnerSpot(spots, CameraView(camera, CameraRotation()), viewCenter),
            dropSpots = spots,
            held = { held },
            refused = { refused },
            returnToCheckpoint = { returns++ },
            checkpointProps = { slot ->
                props(ConstKeys.BOUNDS pairTo GameRectangle(595f + slot.index * 100f, FLOOR_TOP, SIZE, SIZE))
            }
        )
    }

    fun block(x: Float, y: Float) {
        val body = Body(BodyType.STATIC, x, y, 1000f, SIZE)
        body.putProperty(ConstKeys.ENTITY, TestFreezer(services))
        world.addBody(body)
    }

    private fun player(slot: Int, x: Float): TestHealthPlayer {
        val player = TestHealthPlayer(services)
        player.addComponent(WeaponWindupComponent())
        player.body.setSize(SIZE, HEIGHT).setCenter(x, FLOOR_TOP + HEIGHT / 2f)
        player.body.setBodySense(BodySense.FEET_ON_GROUND, true)
        players.register(PlayerSlot(slot), player)
        player.existenceState = EntityExistenceState.LIVE
        return player
    }

    fun run(seconds: Float) = repeat(Math.round(seconds / STEP)) { fall.update(STEP) }

    fun tears(): List<Vector2> {
        val spawned = mutableListOf<Properties>()
        verify(atLeast = 0) { engine.spawn(ofType<BlackHoleTear>(), capture(spawned)) }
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
        it("starts the shaft at once for a lone player, and holds the player out of play") {
            val rig = FallRig()
            rig.first.body.physics.velocity.set(50f, -80f)

            rig.fall.take(rig.first) shouldBe true

            rig.fall.inShaft shouldBe true
            rig.fall.active shouldBe true
            rig.first.isHeld() shouldBe true
            rig.first.playPhase shouldBe PlayPhase.PRE_PLAY
            rig.first.body.physics.velocity shouldBe Vector2()
        }

        it("refuses while the player moves are held or the player is refused, and changes nothing") {
            val rig = FallRig()
            rig.held = true
            rig.fall.take(rig.first) shouldBe false
            rig.held = false
            rig.refused = true
            rig.fall.take(rig.first) shouldBe false

            rig.fall.active shouldBe false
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
            rig.fall.take(rig.first)

            rig.run(BlackHoleFall.FALL_TIME - 2f * STEP)
            rig.returns shouldBe 0
            rig.tears() shouldBe emptyList()

            rig.run(3f * STEP)
            rig.returns shouldBe 1
            rig.fall.inShaft shouldBe false
            val top = FLOOR_TOP + HEIGHT / 2f + BlackHoleFall.MAX_DROP_HEIGHT * PPM
            rig.tears() shouldBe listOf(Vector2(600f, top))
            rig.first.body.getCenter().x shouldBe (600f plusOrMinus 0.01f)
            rig.first.body.getCenter().y shouldBe (top plusOrMinus 0.01f)
        }

        it("holds the player until the tear is open, then drops the player with damage recovery") {
            val rig = FallRig()
            rig.fall.take(rig.first)
            while (rig.fall.inShaft) rig.fall.update(STEP)

            rig.fall.update(BlackHoleTear.OPEN_TIME - 0.05f)
            rig.first.isHeld() shouldBe true
            rig.first.playPhase shouldBe PlayPhase.PRE_PLAY

            rig.fall.update(STEP)
            rig.first.isFree() shouldBe true
            rig.first.playPhase shouldBe PlayPhase.IN_PLAY
            rig.first.recovery.recovering shouldBe true
            rig.fall.active shouldBe false
        }

        it("covers the world until the frame after the return") {
            val rig = FallRig()
            rig.fall.coversWorld shouldBe false
            rig.fall.take(rig.first)
            rig.fall.coversWorld shouldBe true

            while (rig.fall.inShaft) rig.fall.update(STEP)
            rig.fall.coversWorld shouldBe true
            rig.fall.update(STEP)
            rig.fall.coversWorld shouldBe false
        }

        it("shows a player as the hole took the player, also when the shaft starts later") {
            val rig = FallRig(playerCount = 2)
            val sprite = GameSprite().also { it.setSize(3f, 4f) }
            rig.second!!.addComponent(SpritesComponent("main" pairTo sprite))
            rig.fall.take(rig.second)
            rig.fall.lookOf(rig.second) shouldBe null
            sprite.setSize(7f, 7f)
            rig.fall.take(rig.first)

            rig.fall.lookOf(rig.second)!!.width shouldBe 3f
            rig.fall.lookOf(rig.second)!!.height shouldBe 4f
        }

        it("waits at the open tear while the player moves are held") {
            val rig = FallRig()
            rig.fall.take(rig.first)
            while (rig.fall.inShaft) rig.fall.update(STEP)
            rig.held = true
            rig.run(1f)
            rig.first.isHeld() shouldBe true

            rig.held = false
            rig.run(STEP)
            rig.first.isFree() shouldBe true
        }

        it("costs no life") {
            val rig = FallRig()
            rig.fall.take(rig.first)
            rig.run(BlackHoleFall.FALL_TIME + 1f)

            rig.gameState.getLives(PlayerSlot(0)) shouldBe 3
        }

        it("opens the tear lower under a low ceiling") {
            val rig = FallRig()
            // The player fits up to a center 1.5 tiles over the spawn, and not at 2 tiles.
            rig.block(0f, FLOOR_TOP + HEIGHT + 1.5f * PPM + 2f)
            rig.fall.take(rig.first)
            rig.run(BlackHoleFall.FALL_TIME + STEP)

            rig.tears() shouldBe listOf(Vector2(600f, FLOOR_TOP + HEIGHT / 2f + 1.5f * PPM))
        }

        it("finds the place of the tear for the standing body of a player taken in a slide") {
            val rig = FallRig()
            rig.block(0f, FLOOR_TOP + HEIGHT + 1.5f * PPM + 2f)
            rig.first.body.setSize(SIZE, 0.9f * PPM)
            rig.fall.take(rig.first)
            rig.run(BlackHoleFall.FALL_TIME + STEP)

            rig.tears() shouldBe listOf(Vector2(600f, FLOOR_TOP + HEIGHT / 2f + 1.5f * PPM))
            rig.first.body.getHeight() shouldBe HEIGHT
        }

        it("opens the tear on the side away from the gravity") {
            val rig = FallRig()
            rig.world.clear()
            rig.gravity.set(Direction.DOWN)
            rig.fall.take(rig.first)
            rig.run(BlackHoleFall.FALL_TIME + STEP)

            rig.tears() shouldBe
                listOf(Vector2(600f, FLOOR_TOP + HEIGHT / 2f - BlackHoleFall.MAX_DROP_HEIGHT * PPM))
        }

        it("can take the player again after the return") {
            val rig = FallRig()
            rig.fall.take(rig.first)
            rig.run(BlackHoleFall.FALL_TIME + 1f)

            rig.fall.take(rig.first) shouldBe true
            rig.fall.shaftTime shouldBe 0f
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
            // The view goes up to y 85, and the player stands with the center at y 59.
            rig.viewCenter.y = 5f
            rig.first.body.setBodySense(BodySense.FEET_ON_GROUND, false)
            rig.fall.take(rig.second!!)
            rig.run(BlackHoleFall.FALL_TIME + BlackHoleFall.PARTNER_SPOT_CAP + 2f * STEP)

            rig.tears().single().y shouldBe (FLOOR_TOP + HEIGHT / 2f + 0.5f * PPM plusOrMinus 0.01f)
        }

        it("waits while the player moves are held") {
            val rig = FallRig(playerCount = 2)
            rig.fall.take(rig.second!!)
            rig.held = true
            rig.run(BlackHoleFall.FALL_TIME + 1f)
            rig.tears() shouldBe emptyList()

            rig.held = false
            rig.run(STEP)
            rig.tears().size shouldBe 1
        }

        it("waits for a partner in the air, and drops on the partner's spot after the cap") {
            val rig = FallRig(playerCount = 2)
            rig.first.body.setBodySense(BodySense.FEET_ON_GROUND, false)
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

            rig.fall.inShaft shouldBe true
            rig.fall.shaftTime shouldBe 0f
            rig.run(BlackHoleFall.FALL_TIME + STEP)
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
            rig.held = true
            rig.first.existenceState = EntityExistenceState.UNSPAWNED
            rig.run(BlackHoleFall.FALL_TIME + 1f)
            rig.fall.inShaft shouldBe false
            rig.fall.isAway(rig.second) shouldBe true
            rig.returns shouldBe 0

            rig.held = false
            rig.run(STEP)
            rig.fall.inShaft shouldBe true
        }

        it("starts the shaft when the partner is out of play") {
            val rig = FallRig(playerCount = 2)
            rig.first.setPlayPhase(PlayPhase.POST_PLAY)
            rig.fall.take(rig.second!!)

            rig.fall.inShaft shouldBe true
        }

        it("takes a bot along with the only human player") {
            val rig = FallRig(playerCount = 2)
            rig.players.setBot(PlayerSlot(1))
            rig.fall.take(rig.first)

            rig.fall.inShaft shouldBe true
            rig.second!!.isHeld() shouldBe true
        }
    }

    describe("the end of a fall from outside") {
        it("frees the player at a reset, in the shaft and away") {
            val shaft = FallRig()
            shaft.fall.take(shaft.first)
            shaft.fall.reset()
            shaft.fall.active shouldBe false
            shaft.fall.inShaft shouldBe false
            shaft.first.isFree() shouldBe true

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

            rig.fall.active shouldBe false
            rig.second.isFree() shouldBe true
        }
    }
})
