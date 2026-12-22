package com.megaman.maverick.game.entities.state

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.players.PlayerSlot
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.megaman.constants.MegamanValues
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.events.PlayerEventKeys
import com.megaman.maverick.game.utils.misc.StunType

fun stunSlot0Event() = Event(
    EventType.STUN_PLAYER,
    props(
        ConstKeys.TYPE pairTo StunType.STUN_BOUNCE_ALWAYS,
        PlayerEventKeys.SLOTS pairTo Array<PlayerSlot>().apply { add(PlayerSlot(0)) }
    )
)

/** The table of #311; its `UP` row is what `master` did before the fix. */
fun expectedStunBounce(direction: Direction, facing: Facing, movementScalar: Float = 1f): Vector2 {
    val backward = MegamanValues.STUN_IMPULSE_X * ConstVals.PPM * movementScalar * facing.value
    val up = MegamanValues.STUN_IMPULSE_Y * ConstVals.PPM
    return when (direction) {
        Direction.UP -> Vector2(-backward, up)
        Direction.DOWN -> Vector2(backward, -up)
        Direction.LEFT -> Vector2(-up, -backward)
        Direction.RIGHT -> Vector2(up, backward)
    }
}
