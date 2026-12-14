package com.megaman.maverick.game.entities.decorations

enum class BlockPieceColor(chipCount: Int = 0) {
    RED(6),
    GOLD(6),
    BROWN,
    PINK;

    val regionKey = "BlockPiece/${name.lowercase()}"
    val chipKeys = Array(chipCount) { "$regionKey/chip${it + 1}" }
}
