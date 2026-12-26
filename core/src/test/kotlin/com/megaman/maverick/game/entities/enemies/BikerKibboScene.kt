package com.megaman.maverick.game.entities.enemies

import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.body
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.MegaEntityFactory
import io.kotest.matchers.shouldBe
import kotlin.math.abs

internal const val BIKER_RIDE_SPEED = 8f * MET_PPM
internal const val BIKER_CHARGE_SPEED = 12f * MET_PPM
private const val SPEED_TOLERANCE = 0.01f

internal enum class BikerKibboMove { REV, CHARGE, RIDE, SKID_TURN }

internal fun BikerKibbo.key() = animationKey(BikerKibbo.TAG)

/**
 * The move that the pose and the speed show. The charge and the ride have the same pose, and only the speed tells them
 * apart. It is null at any other speed, such as in the frame between the rev and the first charge step.
 */
internal fun BikerKibbo.shownMove(): BikerKibboMove? {
    val speed = abs(body.physics.velocity.x)
    return when (key()) {
        "rev" -> BikerKibboMove.REV
        "turn" -> BikerKibboMove.SKID_TURN
        else -> when {
            abs(speed - BIKER_CHARGE_SPEED) <= SPEED_TOLERANCE -> BikerKibboMove.CHARGE
            speed in BIKER_RIDE_SPEED - SPEED_TOLERANCE..BIKER_CHARGE_SPEED -> BikerKibboMove.RIDE
            else -> null
        }
    }
}

internal fun MetRig.spawnBiker(biker: BikerKibbo, id: Int, bottomCenterX: Float, bottomY: Float) = biker.spawn(
    props(
        ConstKeys.ID pairTo id,
        ConstKeys.BOUNDS pairTo GameRectangle(
            x = (bottomCenterX - 1f) * MET_PPM,
            y = bottomY * MET_PPM,
            width = 2f * MET_PPM,
            height = 1.5f * MET_PPM
        ),
        ConstKeys.CULL_OUT_OF_BOUNDS pairTo false,
        ConstKeys.CULL_EVENTS pairTo false
    )
)

internal fun MetRig.biker(bottomCenterX: Float, bottomY: Float): BikerKibbo {
    val biker = MegaEntityFactory.fetch(BikerKibbo::class)!!
    spawnBiker(
        biker = biker,
        id = 1,
        bottomCenterX = bottomCenterX,
        bottomY = bottomY
    ) shouldBe true
    engine.update(0f)
    return biker
}
