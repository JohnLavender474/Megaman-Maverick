package com.megaman.maverick.game.pathfinding.ground

import com.badlogic.gdx.utils.Array

class GroundGraph internal constructor(
    val width: Int,
    val height: Int,
    val cellSize: Float,
    private val nodeXs: IntArray,
    private val nodeYs: IntArray,
    private val nodeIndexByCell: IntArray,
    val links: Array<GroundLink>,
    private val linkStarts: IntArray
) {

    val nodeCount: Int
        get() = nodeXs.size

    fun nodeX(node: Int) = nodeXs[node]

    fun nodeY(node: Int) = nodeYs[node]

    fun nodeAt(x: Int, y: Int): Int {
        if (x < 0 || x >= width || y < 0 || y >= height) return NO_NODE
        return nodeIndexByCell[x + y * width]
    }

    fun firstLinkOf(node: Int) = linkStarts[node]

    fun endLinkOf(node: Int) = linkStarts[node + 1]

    companion object {
        const val NO_NODE = -1
    }
}
