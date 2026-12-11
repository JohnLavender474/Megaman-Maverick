package com.megaman.maverick.game.weather

import com.badlogic.gdx.maps.MapLayer
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.maps.tiled.TiledMap
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals

internal object StormFillWarmUp {

    const val STEP = 0.1f
    const val TELEGRAPH = 1.5f
    const val GUST = 2.5f

    private const val ROOM_TILES_WIDE = 24f
    private const val ROOM_TILES_HIGH = 14f

    private val VIEWS = arrayOf(intArrayOf(-80, 260), intArrayOf(120, 224))

    fun run(fill: StormLayerFill) {
        val pixels = StormLayerPixels()
        val art = patternArt()
        val columns = StormColumns(1).apply { add(left = 150, top = 120, right = 182, bottom = 208) }
        val actors = StormActorCaps(2).apply {
            add(x = 100f, y = 190f, innerRadius = 14f, outerRadius = 30f, cap = 0.25f)
            add(x = 200f, y = 150f, innerRadius = 10f, outerRadius = 24f, cap = 0.1f)
        }
        val tiledMap = room()
        val ppm = ConstVals.PPM.toFloat()
        val zone = GameRectangle(0f, 0f, ROOM_TILES_WIDE * ppm, ROOM_TILES_HIGH * ppm)
        var frame = 0
        for (wind in arrayOf(Facing.LEFT, Facing.RIGHT)) {
            val field = ShelterField().apply { load(tiledMap, zone, wind) }
            val map = StormRoomMap().apply { build(field, zone, wind) }
            val time = StormLookTime()
            fun fillAt(phase: StormPhase, timeInPhase: Float) {
                time.update(phase, timeInPhase, TELEGRAPH, GUST)
                val view = VIEWS[frame++ % VIEWS.size]
                fill.fill(time, map, view[0], view[1], actors, columns, art, pixels)
            }
            steps(TELEGRAPH).forEach { fillAt(StormPhase.TELEGRAPH, it) }
            steps(GUST).forEach { fillAt(StormPhase.GUST, it) }
            steps(StormLookTime.TAIL_DURATION).forEach { fillAt(StormPhase.CALM, it) }
        }
    }

    private fun patternArt(): StormStripArt {
        fun strip(width: Int, height: Int, step: Int) =
            IntArray(width * height) { if (it % step == 0) StormLayerFill.MID else StormLayerFill.CLEAR }
        val stripWidth = StormStripArt.STRIP_WIDTH
        val stripHeight = StormStripArt.STRIP_HEIGHT
        return StormStripArt(
            far = strip(stripWidth, stripHeight, step = 3),
            mid = strip(stripWidth, stripHeight, step = 5),
            near = strip(stripWidth, stripHeight, step = 7),
            gust = strip(stripWidth, stripHeight, step = 11),
            grit = strip(stripWidth, stripHeight, step = 13),
            sandSheet = strip(StormStripArt.SHEET_WIDTH, StormStripArt.SHEET_HEIGHT, step = 2)
        )
    }

    private fun steps(duration: Float) = (0..(duration / STEP).toInt()).map { it * STEP }

    private fun room() = TiledMap().apply {
        layers.add(MapLayer().apply {
            name = ConstKeys.BLOCKS
            objects.add(tileRect(0f, 0f, ROOM_TILES_WIDE, 1f))
            objects.add(tileRect(6f, 1f, 2f, 1f))
            objects.add(tileRect(14f, 1f, 2f, 3f))
            objects.add(tileRect(19f, 6f, 3f, 1f))
        })
    }

    private fun tileRect(x: Float, y: Float, width: Float, height: Float): RectangleMapObject {
        val ppm = ConstVals.PPM.toFloat()
        return RectangleMapObject(x * ppm, y * ppm, width * ppm, height * ppm)
    }
}
