package com.maverick.game.engine.entities.decorations

enum class BlockPieceColor {
    RED,
    GOLD,
    BROWN,
    PINK;

    val regionKey = "BlockPiece/${name.lowercase()}"
}
