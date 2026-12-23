package com.megaman.maverick.game.state

import com.maverick.game.engine.common.enums.Direction

enum class ViewEdgeRule {
    NONE, WALL, BOUNCE, WARP, KILL;

    val playerCanLeave: Boolean
        get() = this == WARP || this == KILL
}

data class ViewEdgeRules(
    val left: ViewEdgeRule = ViewEdgeRule.WALL,
    val right: ViewEdgeRule = ViewEdgeRule.WALL,
    val top: ViewEdgeRule = ViewEdgeRule.NONE,
    val bottom: ViewEdgeRule = ViewEdgeRule.NONE,
    val delay: Float = 0f,
    val damage: Int = 0,
    val warpCap: Float = 3f
) {

    val keepsPlayerInViewX: Boolean
        get() = left.playerCanLeave || right.playerCanLeave

    val keepsPlayerInViewY: Boolean
        get() = bottom.playerCanLeave || top.playerCanLeave

    fun of(edge: Direction) = when (edge) {
        Direction.LEFT -> left
        Direction.RIGHT -> right
        Direction.UP -> top
        Direction.DOWN -> bottom
    }
}
