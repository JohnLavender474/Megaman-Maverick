package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.megaman.maverick.game.ConstVals
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * A cube that the mech's mouth prints, bottom layer first, and the beam that prints it. Before its turn only the
 * corners of its place show; then the grid shows what is still to come, the print head runs back and forth along the
 * current layer, and a finished layer is hot (white) until the next one is done. The beam is a broken line of single
 * art px that run from the mouth to the print head: light, not a laser. The sprite's position is the bottom left of
 * the cube's cell.
 *
 * @param corners the frames of the cube's cell: the corners of the place, its grid, the hot cube, the finished cube.
 */
class WilyMechCubePrintSprite(
    priority: DrawingPriority,
    private val white: TextureRegion,
    private val corners: TextureRegion,
    private val grid: TextureRegion,
    private val hotCube: TextureRegion,
    private val cube: TextureRegion
) : GameSprite(priority) {

    companion object {
        /** The cube in its cell: 20 x 20 art px from (2, 2). */
        private const val CUBE_LEFT = 2
        private const val CUBE_BOTTOM = 22
        private const val CUBE_SIZE = 20

        private const val LAYERS = 5
        private const val LAYER_ROWS = CUBE_SIZE / LAYERS

        /** The beam's dots: this many art px lit of each period; they move outward 1 art px per frame. */
        private const val DOT_PERIOD = 6
        private const val DOT_LENGTH = 4
        private const val BEAM_START = 8
    }

    /** The emitter, in game px. */
    val mouth = Vector2()

    /** How much of the cube is printed, 0 to 1; below 0 before its turn. */
    var progress = 0f

    /** Seconds of the cube's clock. */
    var time = 0f
    var beamOn = false

    override fun draw(drawer: Batch) {
        if (hidden) return
        val color = drawer.packedColor
        if (progress < 0f) drawCell(
            drawer = drawer,
            art = corners,
            column = 0,
            row = 0,
            columns = corners.regionWidth,
            rows = corners.regionHeight
        ) else drawPrint(drawer)
        drawer.packedColor = color
    }

    private fun drawPrint(drawer: Batch) {
        val layers = progress.coerceAtMost(1f) * LAYERS
        val layer = layers.toInt().coerceAtMost(LAYERS - 1)
        val printed = ((layers - layer) * CUBE_SIZE).toInt().coerceIn(1, CUBE_SIZE)
        val toRight = layer % 2 == 0
        val layerTop = CUBE_BOTTOM - (layer + 1) * LAYER_ROWS
        val printedLeft = if (toRight) CUBE_LEFT else CUBE_LEFT + CUBE_SIZE - printed

        drawCell(
            drawer = drawer,
            art = grid,
            column = CUBE_LEFT,
            row = CUBE_BOTTOM - CUBE_SIZE,
            columns = CUBE_SIZE,
            rows = (LAYERS - layer) * LAYER_ROWS
        )
        if (layer > 1) drawCell(
            drawer = drawer,
            art = cube,
            column = CUBE_LEFT,
            row = layerTop + 2 * LAYER_ROWS,
            columns = CUBE_SIZE,
            rows = (layer - 1) * LAYER_ROWS
        )
        if (layer > 0) drawCell(
            drawer = drawer,
            art = hotCube,
            column = CUBE_LEFT,
            row = layerTop + LAYER_ROWS,
            columns = CUBE_SIZE,
            rows = LAYER_ROWS
        )
        drawCell(
            drawer = drawer,
            art = hotCube,
            column = printedLeft,
            row = layerTop,
            columns = printed,
            rows = LAYER_ROWS
        )

        val evenFrame = WilyMechPrintLight.frame(time) % 2 == 0
        fill(
            drawer = drawer,
            color = if (evenFrame) WilyMechPrintLight.LILAC else WilyMechPrintLight.VIOLET,
            column = CUBE_LEFT - 1,
            row = layerTop,
            columns = CUBE_SIZE + 2,
            rows = 1
        )
        val headColumn = if (toRight) printedLeft + printed - 1 else printedLeft
        fill(
            drawer = drawer,
            color = if (evenFrame) WilyMechPrintLight.VIOLET else WilyMechPrintLight.LILAC,
            column = headColumn - 2,
            row = layerTop - 1,
            columns = 5,
            rows = 3
        )
        fill(
            drawer = drawer,
            color = WilyMechPrintLight.WHITE,
            column = headColumn - 1,
            row = layerTop - 2,
            columns = 3,
            rows = LAYER_ROWS + 2
        )
        if (beamOn) drawBeam(
            drawer = drawer,
            toColumn = headColumn,
            toRow = layerTop - 2
        )
    }

    /** One art px per step of the longer axis, from the mouth to the print head. */
    private fun drawBeam(drawer: Batch, toColumn: Int, toRow: Int) {
        val px = ConstVals.GAME_PX_PER_NES_PX
        val fromColumn = ((mouth.x - x) / px).roundToInt()
        val fromRow = ((y + height - mouth.y) / px).roundToInt()
        val steps = max(abs(toColumn - fromColumn), abs(toRow - fromRow))
        val frame = WilyMechPrintLight.frame(time)
        for (step in BEAM_START until steps) {
            val place = Math.floorMod(step - frame, DOT_PERIOD)
            if (place >= DOT_LENGTH) continue
            val ratio = step.toFloat() / steps
            fill(
                drawer = drawer,
                color = when {
                    place == DOT_LENGTH - 1 -> WilyMechPrintLight.WHITE
                    place == DOT_LENGTH - 2 && frame % 2 == 0 -> WilyMechPrintLight.LILAC
                    else -> WilyMechPrintLight.VIOLET
                },
                column = (fromColumn + (toColumn - fromColumn) * ratio).roundToInt(),
                row = (fromRow + (toRow - fromRow) * ratio).roundToInt(),
                columns = 1,
                rows = 1
            )
        }
    }

    private fun fill(drawer: Batch, color: Float, column: Int, row: Int, columns: Int, rows: Int) =
        WilyMechPrintLight.fill(
            drawer = drawer,
            white = white,
            color = color,
            left = x + drawOffsetX,
            top = y + drawOffsetY + height,
            x = column,
            y = row,
            width = columns,
            height = rows
        )

    /** Draws a part of a cell of the cube art at its own place in the cell. */
    private fun drawCell(drawer: Batch, art: TextureRegion, column: Int, row: Int, columns: Int, rows: Int) {
        val px = ConstVals.GAME_PX_PER_NES_PX
        drawer.setColor(1f, 1f, 1f, 1f)
        drawer.draw(
            art.texture,
            x + drawOffsetX + column * px,
            y + drawOffsetY + height - (row + rows) * px,
            columns * px,
            rows * px,
            art.regionX + column,
            art.regionY + row,
            columns,
            rows,
            false,
            false
        )
    }
}
