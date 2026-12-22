package com.megaman.maverick.game.entities.megaman

import com.megaman.maverick.game.testServices
import com.maverick.game.engine.controller.ControllerComponent
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.behaviors.BehaviorsComponent
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.players.PlayerSlot
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.state.expectedStunBounce
import com.megaman.maverick.game.entities.state.stunSlot0Event
import com.megaman.maverick.game.entities.state.stunned
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.events.PlayerEventKeys
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.utils.misc.StunType
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.unmockkAll

class MegamanStunTargetTest : DescribeSpec({

    lateinit var megaman: Megaman

    beforeEach {
        val players = MegaPlayers(2)
        val services = testServices(engine = mockk<GameEngine>(relaxed = true), players = players)

        megaman = Megaman(services)
        megaman.addComponent(BodyComponent(Body(BodyType.DYNAMIC)))
        megaman.addComponent(BehaviorsComponent())
        megaman.addComponent(ControllerComponent())

        players.register(PlayerSlot(0), megaman)

        megaman.addComponent(megaman.defineStunComponent())
    }

    afterEach { unmockkAll() }

    fun stunEvent(targets: List<PlayerSlot>) = Event(
        EventType.STUN_PLAYER,
        props(
            ConstKeys.TYPE pairTo StunType.STUN_BOUNCE_ALWAYS,
            PlayerEventKeys.SLOTS pairTo Array<PlayerSlot>().apply { targets.forEach { add(it) } }
        )
    )

    describe("shooting") {
        it("reads the shoot animation timer that its setter drives") {
            megaman.shooting = true
            megaman.shooting shouldBe true

            megaman.shooting = false
            megaman.shooting shouldBe false
        }
    }

    describe("STUN_PLAYER") {
        it("stuns Megaman when the targets hold his slot") {
            megaman.facing = Facing.RIGHT

            megaman.onEvent(stunEvent(listOf(PlayerSlot(1), PlayerSlot(0))))

            megaman.stunned shouldBe true
        }

        it("is ignored when the targets do not hold Megaman's slot") {
            megaman.onEvent(stunEvent(listOf(PlayerSlot(1))))

            megaman.stunned shouldBe false
        }

        it("ignores a second stun while Megaman is stunned") {
            megaman.facing = Facing.RIGHT
            megaman.onEvent(stunEvent(listOf(PlayerSlot(0))))
            megaman.body.physics.velocity.setZero()

            megaman.onEvent(stunEvent(listOf(PlayerSlot(0))))

            megaman.body.physics.velocity.isZero shouldBe true
        }

        it("does not stun in the air when the type needs a surface") {
            megaman.facing = Facing.RIGHT

            megaman.onEvent(
                Event(
                    EventType.STUN_PLAYER,
                    props(
                        ConstKeys.TYPE pairTo StunType.STUN_BOUNCE_IF_ON_SURFACE,
                        PlayerEventKeys.SLOTS pairTo Array<PlayerSlot>().apply { add(PlayerSlot(0)) }
                    )
                )
            )

            megaman.stunned shouldBe false
        }

        for (facing in Facing.entries) for (direction in Direction.entries) {
            it("bounces Megaman up from the feet and back from the facing: gravity $direction, facing $facing") {
                megaman.body.direction = direction
                megaman.facing = facing
                megaman.onEvent(stunSlot0Event())
                megaman.body.physics.velocity shouldBe expectedStunBounce(
                    direction = direction,
                    facing = facing
                )
            }
        }

        it("scales only the backward part of the bounce with the movement scalar") {
            megaman.body.direction = Direction.LEFT
            megaman.facing = Facing.RIGHT
            megaman.addComponent(AnimationsComponent())
            megaman.movementScalar = 0.5f
            megaman.onEvent(stunSlot0Event())
            megaman.body.physics.velocity shouldBe expectedStunBounce(
                direction = Direction.LEFT,
                facing = Facing.RIGHT,
                movementScalar = 0.5f
            )
        }

        it("is ignored when the event has no targets") {
            megaman.onEvent(Event(EventType.STUN_PLAYER, props(ConstKeys.TYPE pairTo StunType.STUN_BOUNCE_ALWAYS)))

            megaman.stunned shouldBe false
        }
    }
})
