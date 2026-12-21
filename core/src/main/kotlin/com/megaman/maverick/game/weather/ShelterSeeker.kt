package com.megaman.maverick.game.weather

import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstVals

class ShelterSeeker {

    companion object {
        const val REACH = 4f
        private const val STEP = 0.25f
        private const val FLOOR_PROBE_WIDTH = 0.1f
        private const val FLOOR_PROBE_DEPTH = 0.25f
        private const val WALL_PROBE_LIFT = 0.1f
    }

    private val sample = GameRectangle()
    private val floorProbe = GameRectangle()
    private val wallProbe = GameRectangle()

    // TODO: the floor is the bottom edge of the body, so a body under another gravity direction gets a wrong path;
    //  no storm room has another gravity (item 078i, #480)
    fun findNearestLee(field: ShelterField, body: GameRectangle, out: GameRectangle): Boolean {
        if (field.isSheltered(body)) {
            out.set(body)
            return true
        }

        val step = STEP * ConstVals.PPM
        var rightOpen = true
        var leftOpen = true
        for (k in 1..(REACH / STEP).toInt()) {
            if (rightOpen) {
                rightOpen = standsAt(field, body, k * step)
                if (rightOpen && field.isSheltered(sample)) return found(out)
            }
            if (leftOpen) {
                leftOpen = standsAt(field, body, -k * step)
                if (leftOpen && field.isSheltered(sample)) return found(out)
            }
            if (!rightOpen && !leftOpen) return false
        }
        return false
    }

    private fun found(out: GameRectangle): Boolean {
        out.set(sample)
        return true
    }

    private fun standsAt(field: ShelterField, body: GameRectangle, dx: Float): Boolean {
        sample.set(body).translate(dx, 0f)
        val probeWidth = FLOOR_PROBE_WIDTH * ConstVals.PPM
        val depth = FLOOR_PROBE_DEPTH * ConstVals.PPM
        floorProbe.set(sample.getX() + (sample.getWidth() - probeWidth) / 2f, sample.getY() - depth, probeWidth, depth)
        if (!field.overlapsBlock(floorProbe)) return false
        val lift = WALL_PROBE_LIFT * ConstVals.PPM
        wallProbe.set(sample.getX(), sample.getY() + lift, sample.getWidth(), sample.getHeight() - lift)
        return !field.overlapsBlock(wallProbe)
    }
}
