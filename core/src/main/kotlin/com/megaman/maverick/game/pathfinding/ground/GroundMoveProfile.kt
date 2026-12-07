package com.megaman.maverick.game.pathfinding.ground

data class GroundMoveProfile(
    val bodyHeight: Float,
    val runSpeed: Float,
    val fallAcceleration: Float,
    val maxFallDriftColumns: Int
) {

    init {
        require(bodyHeight > 0f) { "bodyHeight must be more than 0 tiles: $bodyHeight" }
        require(runSpeed > 0f) { "runSpeed must be more than 0 tiles per second: $runSpeed" }
        require(fallAcceleration > 0f) {
            "fallAcceleration must be more than 0 tiles per second squared: $fallAcceleration"
        }
        require(maxFallDriftColumns >= 0) { "maxFallDriftColumns must be 0 or more: $maxFallDriftColumns" }
    }
}
