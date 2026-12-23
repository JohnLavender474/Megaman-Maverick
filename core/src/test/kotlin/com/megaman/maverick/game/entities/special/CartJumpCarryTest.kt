package com.megaman.maverick.game.entities.special

import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.behaviors.BehaviorsComponent
import com.maverick.game.engine.behaviors.IBehavior
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.objects.pairTo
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
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.behaviors.BehaviorType
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.oneRegionAtlas
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.players.TestBodyPlayer
import com.megaman.maverick.game.players.WorldGravity
import com.megaman.maverick.game.state.GameMode
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.isSensing
import com.megaman.maverick.game.world.body.setBodySense
import com.megaman.maverick.game.world.body.setEntity
import com.megaman.maverick.game.world.collisions.MegaCollisionHandler
import com.megaman.maverick.game.world.contacts.MegaContactFilter
import com.megaman.maverick.game.world.contacts.megaContactRules
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk

private const val PPM = ConstVals.PPM.toFloat()
private const val FRAME = 1f / 60f
private const val JUMP_SPEED = 14f * PPM
private const val RUN_SPEED = 6f * PPM
private const val CART_SPEED = 6f * PPM
private const val MAX_FORWARD_SPEED = 10f * PPM

private class CartJumpRig(wallX: Float? = null, playerCount: Int = 1) {
    val players = MegaPlayers(playerCount)
    val gravity = WorldGravity(players)
    val world = SimpleGridWorldContainer(ConstVals.PPM)
    val engine = GameEngine(Array<GameSystem>().apply {
        add(UpdatablesSystem())
        add(
            WorldSystem(
                ppm = ConstVals.PPM,
                fixedStep = 1f / 150f,
                worldContainerSupplier = { world },
                contactListener = ContactRuleDispatcher(
                    megaContactRules(players, gravity, GameMode.SINGLE.rules) { _, _ -> false }
                ),
                collisionHandler = MegaCollisionHandler(),
                contactFilter = MegaContactFilter()
            )
        )
    })
    val services = testServices(engine = engine, players = players, gravity = gravity)
    val cart: Cart
    val allPlayers: List<TestBodyPlayer>
    val player get() = allPlayers[0]
    var runVelocityX = 0f

    init {
        val atlas = oneRegionAtlas()
        every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas

        Block(services).spawn(props(ConstKeys.BOUNDS pairTo GameRectangle(-10f * PPM, -PPM, 80f * PPM, PPM)))
        if (wallX != null)
            Block(services).spawn(props(ConstKeys.BOUNDS pairTo GameRectangle(wallX, 1.5f * PPM, PPM, 8f * PPM)))
        cart = Cart(services)
        spawnCart()

        allPlayers = List(playerCount) { slot -> spawnPlayer(PlayerSlot(slot)) }
        putPlayersOnCart()
    }

    private fun spawnPlayer(slot: PlayerSlot): TestBodyPlayer {
        val player = TestBodyPlayer(services)
        player.body.putProperty(ConstKeys.ENTITY, player)
        val feet = Fixture(
            body = player.body,
            type = FixtureType.FEET,
            rawShape = GameRectangle().setSize(0.5f * PPM, 0.2f * PPM)
        )
        feet.offsetFromBodyAttachment.y = -player.body.getHeight() / 2f
        feet.setEntity(player)
        player.body.addFixture(feet)
        player.body.putProperty(ConstKeys.FEET, feet)
        players.register(slot, player)
        engine.spawn(player, props()) shouldBe true
        return player
    }

    fun spawnCart() {
        cart.spawn(
            props(
                ConstKeys.BOUNDS pairTo GameRectangle(2f * PPM, 0f, 2f * PPM, PPM),
                ConstKeys.FACING pairTo Facing.RIGHT.name
            )
        ) shouldBe true
        engine.update(FRAME)
    }

    fun putPlayersOnCart() {
        allPlayers.forEach {
            it.body.setCenter(cart.body.getBounds().getCenter().x, cart.body.getMaxY() + it.body.getHeight() / 2f)
            it.body.physics.gravity.y = -30f * PPM
            it.body.physics.velocity.setZero()
        }
        cart.body.physics.velocity.x = 0f
        repeat(3) { step() }
        allPlayers.forEach { standsOnCart(it) shouldBe true }
    }

    fun step() {
        allPlayers.forEach { it.body.physics.velocity.x = runVelocityX }
        engine.update(FRAME)
    }

    fun jump(vararg jumpers: TestBodyPlayer = arrayOf(player)) {
        cart.body.physics.velocity.x = CART_SPEED
        jumpers.forEach { it.body.physics.velocity.y = JUMP_SPEED }
        repeat(3) { step() }
        jumpers.forEach { onGround(it) shouldBe false }
    }

    fun startBehavior(type: BehaviorType) {
        val behavior = mockk<IBehavior>(relaxed = true)
        every { behavior.isActive() } returns true
        player.addComponent(BehaviorsComponent(type pairTo behavior))
    }

    fun onGround(of: TestBodyPlayer = player) = of.body.isSensing(BodySense.FEET_ON_GROUND)

    fun standsOnCart(of: TestBodyPlayer = player) =
        of.body.getProperty(ConstKeys.FEET, Fixture::class)!!.getShape().overlaps(cart.body.getBounds())

    fun stepUntilLanded() {
        var frames = 0
        while (!onGround() && frames++ < 240) step()
        onGround() shouldBe true
    }

    fun travelIn(frames: Int, of: TestBodyPlayer = player): Float {
        val x = of.body.getX()
        repeat(frames) { step() }
        return of.body.getX() - x
    }
}

class CartJumpCarryTest : DescribeSpec({

    describe("a player who jumps on a rolling Cart") {
        it("comes down on the cart") {
            val rig = CartJumpRig()
            val offset = rig.player.body.getX() - rig.cart.body.getX()
            val startX = rig.player.body.getX()
            rig.jump()
            rig.stepUntilLanded()
            rig.standsOnCart() shouldBe true
            rig.player.body.getX() - rig.cart.body.getX() shouldBe (offset plusOrMinus 0.35f * PPM)
            rig.player.body.getX() - startX shouldBeGreaterThan 3f * PPM
        }

        it("keeps the cart at its speed while in the air") {
            val rig = CartJumpRig()
            rig.jump()
            rig.travelIn(20)
            rig.onGround() shouldBe false
            rig.cart.body.physics.velocity.x shouldBe (CART_SPEED plusOrMinus 0.3f * PPM)
        }

        it("goes further forward than its own run, up to the speed cap") {
            val rig = CartJumpRig()
            rig.runVelocityX = RUN_SPEED
            rig.jump()
            rig.travelIn(20) shouldBe (MAX_FORWARD_SPEED * 20 * FRAME plusOrMinus 0.1f * PPM)
        }

        it("gets the full cart speed against its own backward run") {
            val rig = CartJumpRig()
            rig.runVelocityX = -RUN_SPEED / 2f
            rig.jump()
            rig.travelIn(20) shouldBe ((CART_SPEED - RUN_SPEED / 2f) * 20 * FRAME plusOrMinus 0.25f * PPM)
        }
    }

    describe("the carry of a player in the air") {
        it("ends when the player lands on the floor") {
            val rig = CartJumpRig()
            rig.runVelocityX = RUN_SPEED
            rig.jump()
            rig.stepUntilLanded()
            rig.standsOnCart() shouldBe false
            rig.runVelocityX = 0f
            rig.step()
            rig.travelIn(5) shouldBe 0f
        }

        it("ends when the player is damaged") {
            val rig = CartJumpRig()
            rig.jump()
            rig.player.startDamage()
            rig.travelIn(10) shouldBe 0f
        }

        it("ends in water") {
            val rig = CartJumpRig()
            rig.jump()
            rig.player.body.setBodySense(BodySense.IN_WATER, true)
            rig.travelIn(10) shouldBe 0f
        }

        it("ends at a wall ahead") {
            val rig = CartJumpRig()
            rig.jump()
            rig.player.body.setBodySense(BodySense.SIDE_TOUCHING_BLOCK_RIGHT, true)
            rig.travelIn(10) shouldBe 0f
        }

        it("does not end at a wall behind") {
            val rig = CartJumpRig()
            rig.jump()
            rig.player.body.setBodySense(BodySense.SIDE_TOUCHING_BLOCK_LEFT, true)
            rig.travelIn(10) shouldBeGreaterThan 0.5f * PPM
        }

        listOf(
            BehaviorType.CLIMBING,
            BehaviorType.AIR_DASHING,
            BehaviorType.WALL_SLIDING,
            BehaviorType.JETPACKING
        ).forEach { type ->
            it("ends on $type") {
                val rig = CartJumpRig()
                rig.jump()
                rig.startBehavior(type)
                rig.travelIn(10) shouldBe 0f
            }
        }

        it("ends in a room transition, and does not come back after it") {
            val rig = CartJumpRig()
            rig.jump()
            rig.services.levelState.roomTransition = true
            rig.travelIn(10) shouldBe 0f
            rig.services.levelState.roomTransition = false
            rig.travelIn(10) shouldBe 0f
        }

        it("does not start after a room transition that took the player off the cart") {
            val rig = CartJumpRig()
            rig.cart.body.physics.velocity.x = CART_SPEED
            rig.services.levelState.roomTransition = true
            rig.player.body.setY(20f * PPM)
            rig.step()
            rig.services.levelState.roomTransition = false
            rig.travelIn(10) shouldBe 0f
        }

        it("does not push the player through a wall") {
            val wallX = 8f * PPM
            val rig = CartJumpRig(wallX)
            rig.runVelocityX = RUN_SPEED
            rig.jump()
            repeat(30) {
                rig.step()
                rig.player.body.getMaxX() shouldBeLessThan wallX + 1f
            }
        }

        it("does not go on after a respawn of the cart") {
            val rig = CartJumpRig()
            rig.jump()
            rig.cart.destroy()
            rig.engine.update(FRAME)
            rig.spawnCart()
            rig.player.body.setY(20f * PPM)
            rig.travelIn(10) shouldBe 0f
        }
    }

    describe("the carry of 2 players") {
        it("ends for one player and goes on for the other") {
            val rig = CartJumpRig(playerCount = 2)
            val (first, second) = rig.allPlayers
            rig.jump(first, second)
            first.body.setBodySense(BodySense.IN_WATER, true)
            val secondX = second.body.getX()
            rig.travelIn(10, of = first) shouldBe 0f
            second.body.getX() - secondX shouldBeGreaterThan 0.5f * PPM
        }

        listOf(0, 1).forEach { jumper ->
            it("keeps the cart at its speed when only the player of slot $jumper is in the air over it") {
                val rig = CartJumpRig(playerCount = 2)
                rig.allPlayers[1 - jumper].body.setY(20f * PPM)
                rig.jump(rig.allPlayers[jumper])
                rig.travelIn(20, of = rig.allPlayers[jumper])
                rig.cart.body.physics.velocity.x shouldBe (CART_SPEED plusOrMinus 0.3f * PPM)
            }
        }
    }
})
