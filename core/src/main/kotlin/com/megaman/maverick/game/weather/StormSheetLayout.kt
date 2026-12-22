package com.megaman.maverick.game.weather

import com.maverick.game.engine.common.enums.Facing
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/**
 * Lays the baked [StormSheet]s out as the quads of one storm frame. The veil and the sun stand still on the screen, as
 * the sky does; every other sheet moves over the world, so that the dust keeps its place when the camera moves. All
 * positions are in wind space (see [StormRects]).
 */
class StormSheetLayout {

    companion object {
        const val VIEW_WIDTH = 256
        const val VIEW_HEIGHT = 224
        const val EDGE = 28f
        const val RAMP = 80f
        const val VEIL_IN_SPEED = 272f
        const val VEIL_OUT_SPEED = 320f
        const val FRONT_IN = 1.25f
        const val FRONT_SPEED = 480f
        const val FRONT_TAIL_LEAD = 40
        const val FAR_SPEED = 100f
        const val MID_SPEED = 200f
        const val NEAR_SPEED = 350f
        const val GUST_SPEED = 450f
        const val GRIT_SPEED = 550f
        const val GRIT_FALL_SPEED = 70f
        const val FLOOR_SAND_SPEED = 290f

        /** A view that is off the NES pixel grid shows a part of one more column on each side and of one more row. */
        private const val COVER_COLUMNS = VIEW_WIDTH + 2
        private const val COVER_ROWS = VIEW_HEIGHT + 1

        private const val VEIL_DRIFT_SPEED = 40f
        private const val VEIL_FRAME_STEP = 1
        private const val FRONT_DRIFT_SPEED = 192f
        private const val FRONT_FRAME_STEP = 2
        private const val LIP_SPEED = 300f

        /** Each edge sheet starts this far from its line, and is a closed surface from its join on. */
        private const val VEIL_IN_START = -50
        private const val VEIL_IN_JOIN = 130
        private const val VEIL_OUT_START = -206
        private const val VEIL_OUT_JOIN = -130
        private const val FRONT_IN_START = -24
        private const val FRONT_IN_JOIN = 160
        private const val FRONT_OUT_START = -226
        private const val FRONT_OUT_JOIN = -150

        private const val FAR_LEAD = 40
        private const val MID_LEAD = 64
        private const val NEAR_LEAD = -28
        private const val DUST_STRIP_TAIL_LEAD = 20
        private const val THIN_LEAD = 24
        private const val THIN_TAIL_LEAD = 60
        private const val BLOCK_LEAD = 40
        private const val LIP_LEAD = 60
        private const val LIP_TAIL_LEAD = 100
        private const val SUN_LEAD = 100
        private const val SUN_X = 86
        private const val SUN_Y = 66

        private const val NO_END = 1_000_000
        private const val BAND_ROWS = 8
        private const val JITTER = 8
        private const val JOIN_BAND_ROWS = 2
        private const val JOIN_JITTER = 28
        private const val JITTER_BANDS = 112
        private const val JITTER_SETS = 8
        private const val SUN_SET = 5
        private const val FRONT_JOIN_SET = 6
        private const val TAIL_JOIN_SET = 7
        private val JITTERS = IntArray(JITTER_SETS * JITTER_BANDS) { i ->
            val hash = ((i + 1) * 1103515245 + 12345) ushr 16 and 0x7FFF
            val reach = reachOf(set = i / JITTER_BANDS)
            hash % (2 * reach + 1) - reach
        }

        private fun isJoin(set: Int) = set >= FRONT_JOIN_SET

        private fun reachOf(set: Int) = if (isJoin(set)) JOIN_JITTER else JITTER

        fun veilTailAt(tailTime: Float) = VIEW_WIDTH + EDGE + RAMP - VEIL_OUT_SPEED * tailTime
    }

    val dustFreeColumns = StormRects()
    val actorGaps = StormActorGaps()

    private val noCuts = StormRects()
    private val cuts = StormRects()
    private val sunRect = StormRects()
    private val viewRect = StormRects()
    private lateinit var quads: StormQuads
    private lateinit var room: StormRoomRects
    private var activeCuts = noCuts

    private var viewLeft = 0
    private var viewTop = 0
    private var coverLeft = 0
    private var coverRight = 0
    private var coverBottom = 0

    private var sheet = StormSheet.VEIL_LOOP
    private var frame = 0
    private var shiftX = 0
    private var shiftY = 0

    private var veilFront = 0
    private var veilTail = 0
    private var dustFront = 0
    private var dustTail = 0

    /** @param viewLeft the left of the view in wind space; @param viewTop its top row */
    fun layOut(
        time: StormLookTime,
        room: StormRoomRects,
        wind: Facing,
        viewLeft: Int,
        viewTop: Int,
        sunlightEnabled: Boolean,
        quads: StormQuads
    ) {
        quads.clear()
        if (!time.visible) return

        this.quads = quads
        this.room = room
        this.viewLeft = viewLeft
        this.viewTop = viewTop
        coverLeft = viewLeft - 1
        coverRight = coverLeft + COVER_COLUMNS
        coverBottom = viewTop + COVER_ROWS
        viewRect.clear()
        viewRect.add(
            left = coverLeft,
            top = viewTop,
            right = coverRight,
            bottom = coverBottom
        )
        val sunLeft = viewLeft + if (wind == Facing.RIGHT) VIEW_WIDTH - SUN_X - StormSheet.SUN_HALO.width else SUN_X
        sunRect.clear()
        if (sunlightEnabled) sunRect.add(
            left = sunLeft,
            top = viewTop + SUN_Y,
            right = sunLeft + StormSheet.SUN_HALO.width,
            bottom = viewTop + SUN_Y + StormSheet.SUN_HALO.height
        )

        val inTail = time.tailTime > 0f
        val dustOn = time.frontTime > FRONT_IN
        veilFront = viewLeft + floor(VIEW_WIDTH + EDGE - VEIL_IN_SPEED * time.frontTime).toInt()
        veilTail = if (inTail) viewLeft + floor(veilTailAt(time.tailTime)).toInt() else NO_END
        dustFront = viewLeft + floor(VIEW_WIDTH + EDGE - FRONT_SPEED * (time.frontTime - FRONT_IN)).toInt()
        dustTail = if (inTail) veilTail - FRONT_TAIL_LEAD else NO_END

        layOutVeil(time.motionTime)
        layOutBackStrips(time.motionTime)
        layOutShine()
        layOutFrontStrips(
            motion = time.motionTime,
            dustOn = dustOn
        )
        if (dustOn) layOutFront(time.motionTime)
    }

    private fun layOutVeil(motion: Float) {
        quads.beginLayer(StormSheetLayer.VEIL)
        val loopLeft = veilFront + VEIL_IN_JOIN
        val loopRight = veilTail + VEIL_OUT_JOIN
        useLoop(
            sheet = StormSheet.VEIL_LOOP,
            scroll = scrolled(
                speed = VEIL_DRIFT_SPEED,
                motion = motion
            ),
            frameStep = VEIL_FRAME_STEP
        )
        shiftX -= viewLeft
        shiftY = -viewTop
        emit(
            rects = viewRect,
            left = loopLeft,
            right = loopRight
        )
        emitVeilEdges(
            rects = viewRect,
            inSheet = StormSheet.VEIL_IN,
            outSheet = StormSheet.VEIL_OUT
        )
        useSheet(
            sheet = StormSheet.SUN_HALO,
            x = sunLeft(),
            y = viewTop + SUN_Y
        )
        emitSun()
        useSheet(
            sheet = StormSheet.VEIL_DARK,
            x = 0,
            y = 0
        )
        emit(
            rects = room.shelter,
            left = loopLeft,
            right = loopRight
        )
        emitVeilEdges(
            rects = room.shelter,
            inSheet = StormSheet.VEIL_IN_DARK,
            outSheet = StormSheet.VEIL_OUT_DARK
        )
        quads.endLayer(StormSheetLayer.VEIL)
    }

    /** The plain edge ends in a dither over the loop. The dark edge is one color, so it stops at the join. */
    private fun emitVeilEdges(rects: StormRects, inSheet: StormSheet, outSheet: StormSheet) {
        val overlaps = inSheet == StormSheet.VEIL_IN
        useSheet(
            sheet = inSheet,
            x = veilFront + VEIL_IN_START,
            y = viewTop
        )
        emit(
            rects = rects,
            left = veilFront + VEIL_IN_START,
            right = veilFront + if (overlaps) VEIL_IN_START + inSheet.width else VEIL_IN_JOIN
        )
        if (veilTail == NO_END) return
        useSheet(
            sheet = outSheet,
            x = veilTail + VEIL_OUT_START,
            y = viewTop
        )
        emit(
            rects = rects,
            left = veilTail + if (overlaps) VEIL_OUT_START else VEIL_OUT_JOIN,
            right = veilTail + VEIL_OUT_START + outSheet.width
        )
    }

    private fun layOutBackStrips(motion: Float) {
        quads.beginLayer(StormSheetLayer.BACK_STRIPS)
        emitStrip(
            sheet = StormSheet.FAR_STRIP,
            speed = FAR_SPEED,
            motion = motion,
            left = veilFront + FAR_LEAD,
            right = veilTail - FAR_LEAD,
            jitterSet = 0
        )
        emitStrip(
            sheet = StormSheet.MID_STRIP,
            speed = MID_SPEED,
            motion = motion,
            left = veilFront + MID_LEAD,
            right = veilTail - MID_LEAD,
            jitterSet = 1
        )
        quads.endLayer(StormSheetLayer.BACK_STRIPS)
    }

    private fun layOutShine() {
        quads.beginLayer(StormSheetLayer.SHINE)
        useSheet(
            sheet = StormSheet.SUN_SHINE,
            x = sunLeft(),
            y = viewTop + SUN_Y
        )
        cuts.clear()
        addCuts(room.solids)
        activeCuts = cuts
        emitSun()
        activeCuts = noCuts
        quads.endLayer(StormSheetLayer.SHINE)
    }

    private fun sunLeft() = if (sunRect.size == 0) 0 else sunRect.left(0)

    private fun emitSun() = emit(
        rects = sunRect,
        left = veilFront + SUN_LEAD,
        leftJitterSet = SUN_SET,
        right = veilTail - SUN_LEAD,
        rightJitterSet = SUN_SET
    )

    private fun layOutFrontStrips(motion: Float, dustOn: Boolean) {
        quads.beginLayer(StormSheetLayer.FRONT_STRIPS)
        activeCuts = dustFreeColumns
        val dustRight = veilTail - DUST_STRIP_TAIL_LEAD
        if (dustOn) {
            for (i in 0 until room.floorTops.size) {
                val isShown = isInView(
                    rects = room.floorTops,
                    i = i
                )
                if (!isShown) continue
                useSheet(
                    sheet = StormSheet.FLOOR_SAND,
                    x = -scrolled(
                        speed = FLOOR_SAND_SPEED,
                        motion = motion
                    ),
                    y = room.floorTops.top(i)
                )
                emitOne(
                    rects = room.floorTops,
                    index = i,
                    left = dustFront,
                    right = dustRight
                )
            }
        }
        emitStrip(
            sheet = StormSheet.NEAR_STRIP,
            speed = NEAR_SPEED,
            motion = motion,
            left = veilFront + NEAR_LEAD,
            right = veilTail - NEAR_LEAD,
            jitterSet = 2
        )
        if (dustOn) {
            emitStrip(
                sheet = StormSheet.GUST_STRIP,
                speed = GUST_SPEED,
                motion = motion,
                left = dustFront,
                right = dustRight,
                jitterSet = 3
            )
            emitStrip(
                sheet = StormSheet.GRIT_STRIP,
                speed = GRIT_SPEED,
                motion = motion,
                left = dustFront,
                right = dustRight,
                jitterSet = 4,
                fall = scrolled(
                    speed = GRIT_FALL_SPEED,
                    motion = motion
                )
            )
        }
        activeCuts = noCuts
        quads.endLayer(StormSheetLayer.FRONT_STRIPS)
    }

    private fun emitStrip(
        sheet: StormSheet,
        speed: Float,
        motion: Float,
        left: Int,
        right: Int,
        jitterSet: Int,
        fall: Int = 0
    ) {
        useSheet(
            sheet = sheet,
            x = -scrolled(
                speed = speed,
                motion = motion
            ),
            y = fall
        )
        emit(
            rects = room.dust,
            left = left,
            leftJitterSet = jitterSet,
            right = right,
            rightJitterSet = jitterSet
        )
    }

    private fun layOutFront(motion: Float) {
        quads.beginLayer(StormSheetLayer.FRONT)
        val drift = scrolled(
            speed = FRONT_DRIFT_SPEED,
            motion = motion
        )
        cuts.clear()
        addCuts(dustFreeColumns)
        activeCuts = cuts
        useLoop(
            sheet = StormSheet.FRONT_BLOCK,
            scroll = drift,
            frameStep = FRONT_FRAME_STEP
        )
        emit(
            rects = room.blockInsides,
            left = dustFront + BLOCK_LEAD,
            leftJitterSet = FRONT_JOIN_SET,
            right = dustTail - THIN_TAIL_LEAD,
            rightJitterSet = TAIL_JOIN_SET
        )
        emitActorGaps(gaps = actorGaps.overMets)
        useLoop(
            sheet = StormSheet.FRONT_THIN,
            scroll = drift,
            frameStep = FRONT_FRAME_STEP
        )
        emitActorGaps(gaps = actorGaps.overPlayers)

        addCuts(actorGaps.overMets)
        addCuts(actorGaps.overPlayers)
        useLoop(
            sheet = StormSheet.FRONT_LOOP,
            scroll = drift,
            frameStep = FRONT_FRAME_STEP
        )
        emit(
            rects = room.dust,
            left = dustFront + FRONT_IN_JOIN,
            leftJitterSet = FRONT_JOIN_SET,
            right = dustTail + FRONT_OUT_JOIN,
            rightJitterSet = TAIL_JOIN_SET
        )
        useSheet(
            sheet = StormSheet.FRONT_IN,
            x = dustFront + FRONT_IN_START,
            y = viewTop
        )
        emit(
            rects = room.dust,
            left = dustFront + FRONT_IN_START,
            right = dustFront + FRONT_IN_JOIN,
            rightJitterSet = FRONT_JOIN_SET
        )
        if (dustTail != NO_END) {
            useSheet(
                sheet = StormSheet.FRONT_OUT,
                x = dustTail + FRONT_OUT_START,
                y = viewTop
            )
            emit(
                rects = room.dust,
                left = dustTail + FRONT_OUT_JOIN,
                leftJitterSet = TAIL_JOIN_SET,
                right = dustTail + FRONT_OUT_START + StormSheet.FRONT_OUT.width
            )
        }
        val lipDrift = scrolled(
            speed = LIP_SPEED,
            motion = motion
        )
        for (i in 0 until room.lips.size) {
            val isShown = isInView(
                rects = room.lips,
                i = i
            )
            if (!isShown) continue
            useLoop(
                sheet = StormSheet.FRONT_LIP,
                scroll = lipDrift,
                frameStep = FRONT_FRAME_STEP
            )
            shiftY = -room.lips.top(i)
            emitOne(
                rects = room.lips,
                index = i,
                left = dustFront + LIP_LEAD,
                right = dustTail - LIP_TAIL_LEAD
            )
        }
        activeCuts = noCuts
        quads.endLayer(StormSheetLayer.FRONT)
    }

    private fun emitActorGaps(gaps: StormRects) {
        for (g in 0 until gaps.size) {
            val isShown = isInView(
                rects = gaps,
                i = g
            )
            if (!isShown) continue
            for (i in 0 until room.dust.size) {
                val left = max(gaps.left(g), max(room.dust.left(i), dustFront + THIN_LEAD))
                val top = max(gaps.top(g), room.dust.top(i))
                val right = min(gaps.right(g), min(room.dust.right(i), dustTail - THIN_TAIL_LEAD))
                val bottom = min(gaps.bottom(g), room.dust.bottom(i))
                cutAndTile(
                    left = left,
                    top = top,
                    right = right,
                    bottom = bottom,
                    cut = 0
                )
            }
        }
    }

    private fun addCuts(rects: StormRects) {
        for (i in 0 until rects.size) {
            val isShown = isInView(
                rects = rects,
                i = i
            )
            if (!isShown) continue
            cuts.add(
                left = rects.left(i),
                top = rects.top(i),
                right = rects.right(i),
                bottom = rects.bottom(i)
            )
        }
    }

    private fun scrolled(speed: Float, motion: Float) = floor(speed * motion).toInt()

    private fun useSheet(sheet: StormSheet, x: Int, y: Int) {
        this.sheet = sheet
        frame = 0
        shiftX = -x
        shiftY = -y
    }

    private fun useLoop(sheet: StormSheet, scroll: Int, frameStep: Int) {
        this.sheet = sheet
        val ditherStep = sheet.frames * frameStep
        val part = Math.floorMod(scroll, ditherStep)
        frame = part / frameStep
        shiftX = scroll - part
        shiftY = 0
    }

    private fun isInView(rects: StormRects, i: Int) = rects.left(i) < coverRight && rects.right(i) > coverLeft &&
        rects.top(i) < coverBottom && rects.bottom(i) > viewTop

    private fun emit(rects: StormRects, left: Int, right: Int, leftJitterSet: Int = -1, rightJitterSet: Int = -1) {
        if (left - JOIN_JITTER >= coverRight || right + JOIN_JITTER <= coverLeft) return
        for (i in 0 until rects.size) {
            val isShown = isInView(
                rects = rects,
                i = i
            )
            if (!isShown) continue
            emitOne(
                rects = rects,
                index = i,
                left = left,
                right = right,
                leftJitterSet = leftJitterSet,
                rightJitterSet = rightJitterSet
            )
        }
    }

    private fun emitOne(
        rects: StormRects,
        index: Int,
        left: Int,
        right: Int,
        leftJitterSet: Int = -1,
        rightJitterSet: Int = -1
    ) {
        val rectLeft = max(rects.left(index), coverLeft)
        val rectRight = min(rects.right(index), coverRight)
        val rectTop = max(rects.top(index), viewTop)
        val rectBottom = min(rects.bottom(index), coverBottom)
        val leftIsRagged = leftJitterSet >= 0 && left + reachOf(leftJitterSet) > rectLeft
        val rightIsRagged = rightJitterSet >= 0 && right - reachOf(rightJitterSet) < rectRight
        if (!leftIsRagged && !rightIsRagged) {
            cutAndTile(
                left = max(rectLeft, left),
                top = rectTop,
                right = min(rectRight, right),
                bottom = rectBottom,
                cut = 0
            )
            return
        }
        val bandRows = if (isJoin(leftJitterSet) || isJoin(rightJitterSet)) JOIN_BAND_ROWS else BAND_ROWS
        var top = rectTop
        while (top < rectBottom) {
            val band = Math.floorDiv(top, bandRows)
            val bottom = min((band + 1) * bandRows, rectBottom)
            cutAndTile(
                left = max(rectLeft, left + jitter(set = leftJitterSet, band = band)),
                top = top,
                right = min(rectRight, right + jitter(set = rightJitterSet, band = band)),
                bottom = bottom,
                cut = 0
            )
            top = bottom
        }
    }

    /** Two sheets that meet at a join use one set, so that their ragged ends fit. */
    private fun jitter(set: Int, band: Int) =
        if (set < 0) 0 else JITTERS[set * JITTER_BANDS + Math.floorMod(band, JITTER_BANDS)]

    private fun cutAndTile(left: Int, top: Int, right: Int, bottom: Int, cut: Int) {
        if (left >= right || top >= bottom) return
        for (i in cut until activeCuts.size) {
            val cutLeft = max(activeCuts.left(i), left)
            val cutTop = max(activeCuts.top(i), top)
            val cutRight = min(activeCuts.right(i), right)
            val cutBottom = min(activeCuts.bottom(i), bottom)
            if (cutLeft >= cutRight || cutTop >= cutBottom) continue
            cutAndTile(
                left = left,
                top = top,
                right = right,
                bottom = cutTop,
                cut = i + 1
            )
            cutAndTile(
                left = left,
                top = cutTop,
                right = cutLeft,
                bottom = cutBottom,
                cut = i + 1
            )
            cutAndTile(
                left = cutRight,
                top = cutTop,
                right = right,
                bottom = cutBottom,
                cut = i + 1
            )
            cutAndTile(
                left = left,
                top = cutBottom,
                right = right,
                bottom = bottom,
                cut = i + 1
            )
            return
        }
        tile(
            left = left,
            top = top,
            right = right,
            bottom = bottom
        )
    }

    private fun tile(left: Int, top: Int, right: Int, bottom: Int) {
        if (sheet == StormSheet.VEIL_DARK) {
            addQuad(
                sheetX = 0,
                sheetY = 0,
                left = left,
                top = top,
                width = right - left,
                height = bottom - top
            )
            return
        }
        var y = top
        while (y < bottom) {
            val sheetY = Math.floorMod(y + shiftY, sheet.height)
            val height = min(bottom - y, sheet.height - sheetY)
            var x = left
            while (x < right) {
                val sheetX = Math.floorMod(x + shiftX, sheet.width)
                val width = min(right - x, sheet.width - sheetX)
                addQuad(
                    sheetX = sheetX,
                    sheetY = sheetY,
                    left = x,
                    top = y,
                    width = width,
                    height = height
                )
                x += width
            }
            y += height
        }
    }

    private fun addQuad(sheetX: Int, sheetY: Int, left: Int, top: Int, width: Int, height: Int) = quads.add(
        sheet = sheet,
        frame = frame,
        sheetX = sheetX,
        sheetY = sheetY,
        left = left,
        top = top,
        width = width,
        height = height
    )
}
