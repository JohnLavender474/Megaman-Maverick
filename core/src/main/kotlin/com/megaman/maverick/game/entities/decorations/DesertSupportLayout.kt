package com.megaman.maverick.game.entities.decorations

import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.utils.OwnedArray

/** One strip of `Supports/<regionName>` in the sandstorm atlas, [tilesWide] x [tilesHigh] tiles per frame. */
enum class DesertSupportArt(val regionName: String, val tilesWide: Int, val tilesHigh: Int) {
    TOP_POST("top_post", 1, 1),
    TOP_SINGLE("top_single", 1, 1),
    TOP_BEAM("top_beam", 1, 1),
    KNEE("knee", 1, 1),
    POST_A("post_a", 1, 1),
    POST_B("post_b", 1, 1),
    POST_C("post_c", 1, 1),
    FOOT("foot", 1, 1),
    BRACE_W2("brace_w2", 2, 1),
    BRACE_W3("brace_w3", 3, 2),
    BRACE_W4("brace_w4", 4, 3),
    BRACKET("bracket", 5, 6);

    val width: Float
        get() = tilesWide * ConstVals.PPM.toFloat()

    val height: Float
        get() = tilesHigh * ConstVals.PPM.toFloat()
}

/** A piece of a [DesertSupport], with its bottom-left corner at [x], [y] from the bottom-left of the support. */
class DesertSupportPiece {

    var art = DesertSupportArt.POST_A
    var x = 0f
    var y = 0f
    var flipX = false
    var creaks = false

    fun set(art: DesertSupportArt, x: Float, y: Float, flipX: Boolean): DesertSupportPiece {
        this.art = art
        this.x = x
        this.y = y
        this.flipX = flipX
        creaks = false
        return this
    }
}

/**
 * Lays out the pieces of a support in the order they are drawn. A frame is two columns of a post on a foot under a
 * beam, with knee braces from 3 tiles wide and an X brace when the posts are tall enough for it; a bracket is one
 * piece. The post variants follow the seed, so that supports of the same size do not look the same.
 */
object DesertSupportLayout {

    const val MAX_FRAME_TILES_WIDE = 4
    const val MIN_FRAME_TILES_HIGH = 2
    private const val TILE = ConstVals.PPM.toFloat()
    private const val HALF_TILE = TILE / 2f
    private val BRACES = arrayOf(DesertSupportArt.BRACE_W2, DesertSupportArt.BRACE_W3, DesertSupportArt.BRACE_W4)
    private val POSTS = arrayOf(DesertSupportArt.POST_A, DesertSupportArt.POST_B, DesertSupportArt.POST_C)
    private const val TWO_WIDE_POSTS = 2

    fun frame(tilesWide: Int, tilesHigh: Int, seed: Int, out: OwnedArray<DesertSupportPiece>) {
        require(tilesWide in 1..MAX_FRAME_TILES_WIDE && tilesHigh >= MIN_FRAME_TILES_HIGH) {
            "a frame is 1 to $MAX_FRAME_TILES_WIDE tiles wide and at least $MIN_FRAME_TILES_HIGH tiles high, " +
                "not $tilesWide x $tilesHigh"
        }
        out.clear()
        val postRows = tilesHigh - 2
        val topY = (tilesHigh - 1) * TILE
        if (tilesWide >= 2 && postRows >= tilesWide - 1) out.add().set(
            art = BRACES[tilesWide - 2],
            x = 0f,
            y = topY - (tilesWide - 1) * TILE,
            flipX = false
        )
        val columns = if (tilesWide == 1) 1 else 2
        val postKinds = if (tilesWide == 2) TWO_WIDE_POSTS else POSTS.size
        for (column in 0 until columns) {
            val isRight = column == 1
            val x = if (isRight) (tilesWide - 1) * TILE else 0f
            out.add().set(
                art = if (tilesWide == 1) DesertSupportArt.TOP_SINGLE else DesertSupportArt.TOP_POST,
                x = x,
                y = topY,
                flipX = isRight
            )
            for (row in 0 until postRows) {
                val post = POSTS[Math.floorMod(row + column * 2 + seed, postKinds)]
                out.add().set(
                    art = post,
                    x = x,
                    y = topY - (row + 1) * TILE,
                    flipX = isRight && post != DesertSupportArt.POST_C
                )
            }
            out.add().set(
                art = DesertSupportArt.FOOT,
                x = x,
                y = 0f,
                flipX = !isRight
            )
        }
        for (column in 1 until tilesWide - 1) out.add().set(
            art = DesertSupportArt.TOP_BEAM,
            x = column * TILE,
            y = topY,
            flipX = column % 2 == 0
        )
        if (tilesWide < 3) return
        out.add().set(
            art = DesertSupportArt.KNEE,
            x = HALF_TILE,
            y = topY,
            flipX = false
        )
        out.add().set(
            art = DesertSupportArt.KNEE,
            x = (tilesWide - 1) * TILE - HALF_TILE,
            y = topY,
            flipX = true
        )
    }

    fun bracket(wallOnRight: Boolean, out: OwnedArray<DesertSupportPiece>) {
        out.clear()
        out.add().set(
            art = DesertSupportArt.BRACKET,
            x = 0f,
            y = 0f,
            flipX = wallOnRight
        )
    }
}
