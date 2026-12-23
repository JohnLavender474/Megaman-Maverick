package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.shapes.GameRectangle
import kotlin.math.abs

/** The way that a hit surface faces: the ground faces [UP], the right wall [LEFT], the left wall [RIGHT]. */
enum class WilyMechImpactFacing { UP, LEFT, RIGHT }

/**
 * The rubble of a phase 3 fist that hits a wall or the ground, in art px of the standing mech ([WilyMechFistMotion]: y
 * down). Nothing here collides or does damage; `WilyMechFistRubble` draws it in front of the room's tiles, which cover
 * the sunken edge of the fist, and behind Mega Man.
 *
 * A hit ([hitGround], [hitWall]) makes dust puffs in two waves, large enough to cover the line where the fist and the
 * surface meet, that spread along the surface to both sides, chunks that fly off it, fall, bounce [CHUNK_BOUNCES]
 * times and go, and a collar of rubble on that line. The collar stays while the fist is stuck, and dust and crumbs
 * trickle from it ([loosen]: faster). A pull-out ([pullOut]) makes a smaller burst, and the collar breaks up and
 * leaves a crack mark that fades in steps ([COLLAR_FRAME_ENDS]).
 *
 * The surface is known per part of the fist's edge (a segment), and each part has its own collar, puffs and chunks at
 * its own height. A ground hit cuts the ground around the fist where its height changes: the part that stops the
 * fist, a lower part beside it (under the fist it gets a heap of rubble, [HEAP_REGION], high enough to fill the gap
 * under the knuckles, and one more large puff), and a higher part that the fist goes behind (only where the fist
 * overlaps it). A low hit on a wall has two segments: the wall step that stops the fist, and the wall over the step.
 *
 * Every slot is reused, the oldest first, and a hit takes no slot from the puffs and chunks that are still in the air
 * unless more than [PUFFS] or [CHUNKS] are live. No call allocates.
 */
class WilyMechFistImpact {

    companion object {
        const val PUFF_REGION = "phase_3/mech/fx/impact_puff"
        const val PUFF_CELL_SIZE = 32

        /**
         * The strip: a big puff (28 art px across) in [PUFF_BIG_FRAMES] frames, a middle one (18) in
         * [PUFF_MID_FRAMES], then a small one (8) in [PUFF_SMALL_FRAMES].
         */
        const val PUFF_BIG_FRAMES = 7
        const val PUFF_MID_FRAMES = 5
        const val PUFF_SMALL_FRAMES = 4
        const val PUFFS = 32
        private const val PUFF_FRAME_DUR = 0.09f
        private const val BIG = 0
        private const val MID = 1
        private const val SMALL = 2
        private val PUFF_FRAME_COUNTS = intArrayOf(PUFF_BIG_FRAMES, PUFF_MID_FRAMES, PUFF_SMALL_FRAMES)
        private val PUFF_FIRST_FRAMES = intArrayOf(0, PUFF_BIG_FRAMES, PUFF_BIG_FRAMES + PUFF_MID_FRAMES)

        /** A puff slows down at this rate per second, and rises this many art px per second. */
        private const val PUFF_DRAG = 7f
        private const val PUFF_RISE = 8f

        /** The center of a puff is this far out of the surface per size, so its foot is on the seam. */
        private val PUFF_OUTS = floatArrayOf(11f, 6f, 4f)

        /** A puff comes to rest at most this far past the end of its block. */
        private const val PUFF_OVERHANG = 10f

        /** The strip: [CHUNK_KINDS] chunks of the room's steel, teal plate and purple light, each flat and turned. */
        const val CHUNK_REGION = "phase_3/mech/fx/impact_chunk"
        const val CHUNK_CELL_SIZE = 8
        const val CHUNKS = 24
        private const val CHUNK_KINDS = 4
        private const val CHUNK_FRAME_DUR = 0.08f
        private const val CHUNK_GRAVITY = 480f
        private const val CHUNK_BOUNCE = 0.4f
        private const val CHUNK_SLIDE = 0.6f
        private const val CHUNK_BOUNCES = 2
        private const val CHUNK_MAX_AGE = 1.2f
        private const val CHUNK_OUT = 2f
        private const val CHUNK_FOOT = 2f

        /** A chunk off a wall also flies up at this speed, so that it falls in an arc. */
        private const val CHUNK_WALL_LIFT = 60f

        /**
         * The strip, [COLLAR_WIDTH] x [COLLAR_HEIGHT] per frame with the surface under row [COLLAR_OVER_SURFACE]: the
         * rubble around a stuck fist, the rubble as it breaks up, and the crack mark in 3 fading steps.
         */
        const val COLLAR_REGION = "phase_3/mech/fx/impact_collar"
        const val COLLAR_WIDTH = 64
        const val COLLAR_HEIGHT = 16
        const val COLLAR_OVER_SURFACE = 11
        const val COLLARS = 8

        /**
         * The strip of a heap, [COLLAR_WIDTH] x [HEAP_HEIGHT] per frame with the surface under row
         * [HEAP_OVER_SURFACE] and the frames of the collar: rubble that is at least 9 art px high under the fist, for
         * ground that lies lower than the fist's knuckles.
         */
        const val HEAP_REGION = "phase_3/mech/fx/impact_heap"
        const val HEAP_HEIGHT = 24
        const val HEAP_OVER_SURFACE = 19

        /** Seconds after the pull-out at which each frame after the first one ends; the last one frees the collar. */
        private val COLLAR_FRAME_ENDS = floatArrayOf(0.1f, 0.7f, 1.2f, 1.6f)
        private const val COLLAR_HELD = -1f

        /** Of each [TRICKLE_ROUND] trickles the last one is a crumb, the others are puffs: a haze on the seam. */
        private const val TRICKLE_INTERVAL = 0.1f
        private const val TRICKLE_INTERVAL_LOOSE = 0.05f
        private const val TRICKLE_ROUND = 3
        private const val TRICKLE_CHUNK_SPEED = 30f
        private val TRICKLE_OFFSETS = floatArrayOf(-17f, 9f, -4f, 19f, -11f, 14f, 2f, -20f)

        /**
         * Per puff: its place along the surface from the fist's center, its speed along it, its size, its delay. The
         * second wave of a hit keeps the seam covered until the collar and the haze have it.
         */
        private val HIT_PUFFS = floatArrayOf(
            -12f, -25f, 0f, 0f,
            12f, 25f, 0f, 0f,
            0f, 0f, 0f, 0.02f,
            -22f, -90f, 0f, 0f,
            22f, 90f, 0f, 0f,
            -24f, -160f, 1f, 0.03f,
            24f, 160f, 1f, 0.03f,
            -26f, -230f, 2f, 0.06f,
            26f, 230f, 2f, 0.06f,
            -18f, -50f, 1f, 0.08f,
            18f, 50f, 1f, 0.08f,
            -7f, -10f, 0f, 0.12f,
            7f, 10f, 0f, 0.12f
        )
        private val PULL_OUT_PUFFS = floatArrayOf(
            -8f, -20f, 0f, 0f,
            8f, 20f, 0f, 0f,
            -18f, -60f, 1f, 0f,
            18f, 60f, 1f, 0f,
            -4f, -10f, 1f, 0.05f,
            4f, 10f, 1f, 0.05f
        )

        /** The delay of the one more big puff on a heap. */
        private const val HEAP_PUFF_DELAY = 0.04f

        /** Per chunk: its place along the surface from the fist's center, its speed along and out of it, its kind. */
        private val HIT_CHUNKS = floatArrayOf(
            -20f, -70f, 120f, 0f,
            -14f, -30f, 160f, 2f,
            -6f, -50f, 95f, 1f,
            -2f, 15f, 175f, 3f,
            4f, -10f, 130f, 2f,
            10f, 45f, 150f, 0f,
            16f, 25f, 100f, 1f,
            21f, 80f, 125f, 3f,
            -24f, -100f, 140f, 1f,
            -10f, -20f, 190f, 0f,
            12f, 30f, 185f, 2f,
            24f, 105f, 145f, 0f
        )
        private val PULL_OUT_CHUNKS = floatArrayOf(
            -18f, -40f, 80f, 1f,
            -8f, 10f, 110f, 3f,
            0f, -15f, 70f, 2f,
            9f, 30f, 100f, 1f,
            18f, 45f, 85f, 2f
        )
        private const val ROW = 4

        private const val MAX_GROUNDS = 8
        private const val MAX_SEGMENTS = 4
        private const val FREE = Float.MAX_VALUE
    }

    /** True when nothing is left to draw: no puff, chunk, collar or mark. */
    val isEmpty: Boolean
        get() {
            for (i in 0 until PUFFS) if (puffAges[i] != FREE) return false
            for (i in 0 until CHUNKS) if (chunkAges[i] != FREE) return false
            for (i in 0 until COLLARS) if (collarAges[i] != FREE) return false
            return true
        }

    private val groundLefts = FloatArray(MAX_GROUNDS)
    private val groundRights = FloatArray(MAX_GROUNDS)
    private val groundTops = FloatArray(MAX_GROUNDS)
    private var groundCount = 0
    private var floorTop = 0f

    /** The last hit: its facing, the fist's center along the surface, and the segments of the surface. */
    private var facing = WilyMechImpactFacing.UP
    private var hitCenter = 0f
    private var segmentCount = 0
    private val segmentSurfaces = FloatArray(MAX_SEGMENTS)
    private val segmentFroms = FloatArray(MAX_SEGMENTS)
    private val segmentTos = FloatArray(MAX_SEGMENTS)

    /** The ends of the block that each segment is on: the dust spreads as far as its block goes. */
    private val segmentBlockFroms = FloatArray(MAX_SEGMENTS)
    private val segmentBlockTos = FloatArray(MAX_SEGMENTS)
    private val segmentIsHeaps = BooleanArray(MAX_SEGMENTS)

    /** A puff's age is negative until its delay is over, and [FREE] in a free slot. */
    private val puffAges = FloatArray(PUFFS) { FREE }
    private val puffStartXs = FloatArray(PUFFS)
    private val puffStartYs = FloatArray(PUFFS)
    private val puffSpeedXs = FloatArray(PUFFS)
    private val puffSpeedYs = FloatArray(PUFFS)
    private val puffSizes = IntArray(PUFFS)
    private var nextPuff = 0

    private val chunkAges = FloatArray(CHUNKS) { FREE }
    private val chunkXs = FloatArray(CHUNKS)
    private val chunkYs = FloatArray(CHUNKS)
    private val chunkSpeedXs = FloatArray(CHUNKS)
    private val chunkSpeedYs = FloatArray(CHUNKS)
    private val chunkKinds = IntArray(CHUNKS)
    private val chunkBounces = IntArray(CHUNKS)
    private var nextChunk = 0

    /** A collar's age is [COLLAR_HELD] while its fist is stuck, then the seconds since the pull-out. */
    private val collarAges = FloatArray(COLLARS) { FREE }
    private val collarFacings = kotlin.Array(COLLARS) { WilyMechImpactFacing.UP }
    private val collarSurfaces = FloatArray(COLLARS)
    private val collarFroms = FloatArray(COLLARS)
    private val collarTos = FloatArray(COLLARS)
    private val collarCenters = FloatArray(COLLARS)
    private val collarIsHeaps = BooleanArray(COLLARS)

    private var trickleTime = 0f
    private var trickleCount = 0
    private var trickleIsLoose = false

    /** Takes the [grounds] of the boss [room] (game px) and clears every effect. */
    fun reset(room: GameRectangle, grounds: Array<GameRectangle>) {
        check(grounds.size <= MAX_GROUNDS) { "WilyMechFistImpact: ${grounds.size} grounds, at most $MAX_GROUNDS" }
        groundCount = grounds.size
        floorTop = 0f
        for (i in 0 until grounds.size) {
            val ground = grounds[i]
            groundLefts[i] = WilyMechFistMotion.toArtX(
                room = room,
                gameX = ground.getX()
            )
            groundRights[i] = WilyMechFistMotion.toArtX(
                room = room,
                gameX = ground.getMaxX()
            )
            groundTops[i] = WilyMechFistMotion.toArtY(
                room = room,
                gameY = ground.getMaxY()
            )
            floorTop = maxOf(floorTop, groundTops[i])
        }
        clear()
    }

    fun clear() {
        puffAges.fill(FREE)
        chunkAges.fill(FREE)
        collarAges.fill(FREE)
        segmentCount = 0
        trickleTime = 0f
        trickleIsLoose = false
    }

    /**
     * A down fist with its center at art x [centerX] has hit the ground whose top is at art y [top]. Every part of the
     * ground within the collar's width gets its segment: not a higher block that the fist does not overlap.
     */
    fun hitGround(centerX: Float, top: Float) {
        startHit(
            facing = WilyMechImpactFacing.UP,
            center = centerX
        )
        val fistFrom = hitCenter - WilyMechFistMotion.FIST_SHORT / 2f
        val fistTo = hitCenter + WilyMechFistMotion.FIST_SHORT / 2f
        val end = minOf(WilyMechFistMotion.FAR_WALL_X, hitCenter + COLLAR_WIDTH / 2f)
        var from = maxOf(leftWall(), hitCenter - COLLAR_WIDTH / 2f)
        while (from < end - 0.5f && segmentCount < MAX_SEGMENTS) {
            val partTop = groundTopAt(from + 0.5f)
            val to = surfaceEnd(
                x = from + 0.5f,
                top = partTop,
                toRight = true
            )
            val isUnderFist = to > fistFrom + 1f && from < fistTo - 1f
            // A higher block: its tiles cover the fist, which shows only where the fist is behind it
            if (isUnderFist || partTop > top - 0.5f) addSegment(
                surface = partTop,
                blockFrom = surfaceEnd(
                    x = from + 0.5f,
                    top = partTop,
                    toRight = false
                ),
                blockTo = to,
                isHeap = isUnderFist && partTop > top + 0.5f
            )
            from = to
        }
        burst(
            puffs = HIT_PUFFS,
            chunks = HIT_CHUNKS
        )
    }

    /**
     * A side fist with its center at art y [centerY] has hit the wall that faces [facing], and stopped at the art x
     * [surface]: the wall, or the wall step in front of it.
     */
    fun hitWall(facing: WilyMechImpactFacing, surface: Float, centerY: Float) {
        startHit(
            facing = facing,
            center = centerY
        )
        val wall = if (facing == WilyMechImpactFacing.LEFT) WilyMechFistMotion.FAR_WALL_X
        else WilyMechPose.BODY_CELL_WIDTH - WilyMechFistMotion.FAR_WALL_X
        val stepTop = WilyMechFistMotion.HIGH_LANE_BOTTOM_Y
        if (abs(surface - wall) > 0.5f) addSegment(
            surface = surface,
            blockFrom = stepTop,
            blockTo = floorTop,
            isHeap = false
        )
        addSegment(
            surface = wall,
            blockFrom = 0f,
            blockTo = stepTop,
            isHeap = false
        )
        burst(
            puffs = HIT_PUFFS,
            chunks = HIT_CHUNKS
        )
    }

    /** The stuck fist rattles: dust and crumbs trickle faster from its collar. */
    fun loosen() {
        trickleIsLoose = true
    }

    /** The stuck fist pulls out: a smaller burst, and its collar breaks up and leaves the crack mark. */
    fun pullOut() {
        if (!holdsCollar()) return
        burst(
            puffs = PULL_OUT_PUFFS,
            chunks = PULL_OUT_CHUNKS
        )
        breakCollars()
    }

    /** Every collar of a stuck fist breaks up with no burst: its fist is gone. */
    fun breakCollars() {
        for (i in 0 until COLLARS) if (collarAges[i] == COLLAR_HELD) collarAges[i] = 0f
        trickleIsLoose = false
    }

    fun update(delta: Float) {
        for (i in 0 until PUFFS) if (puffAges[i] != FREE) {
            puffAges[i] += delta
            if (puffAges[i] >= PUFF_FRAME_COUNTS[puffSizes[i]] * PUFF_FRAME_DUR) puffAges[i] = FREE
        }
        for (i in 0 until CHUNKS) if (chunkAges[i] != FREE) moveChunk(i, delta)
        for (i in 0 until COLLARS) if (collarAges[i] != FREE && collarAges[i] != COLLAR_HELD) {
            collarAges[i] += delta
            if (collarAges[i] >= COLLAR_FRAME_ENDS[COLLAR_FRAME_ENDS.size - 1]) collarAges[i] = FREE
        }
        if (!holdsCollar()) return
        trickleTime += delta
        val interval = if (trickleIsLoose) TRICKLE_INTERVAL_LOOSE else TRICKLE_INTERVAL
        while (trickleTime >= interval) {
            trickleTime -= interval
            trickle()
        }
    }

    /** The frame of puff [index] in its strip, or -1. */
    fun puffFrame(index: Int): Int {
        val age = puffAges[index]
        if (age == FREE || age < 0f) return -1
        return PUFF_FIRST_FRAMES[puffSizes[index]] + (age / PUFF_FRAME_DUR).toInt()
    }

    /** The art x of the center of puff [index]: it slows down from its start speed and comes to rest. */
    fun puffX(index: Int) = puffStartXs[index] + puffSpeedXs[index] * puffTravel(index)

    fun puffY(index: Int) =
        puffStartYs[index] + puffSpeedYs[index] * puffTravel(index) - PUFF_RISE * maxOf(0f, puffAges[index])

    /** The frame of chunk [index] in its strip, or -1. */
    fun chunkFrame(index: Int) =
        if (chunkAges[index] == FREE) -1 else chunkKinds[index] * 2 + chunkStep(index) % 2

    fun chunkX(index: Int) = chunkXs[index]

    fun chunkY(index: Int) = chunkYs[index]

    /** The quarter turns of chunk [index], clockwise when it flies to the right. */
    fun chunkQuarterTurns(index: Int): Int {
        val turns = chunkStep(index) / 2 % 4
        return if (chunkSpeedXs[index] > 0f) -turns else turns
    }

    /** The frame of collar [index] in its strip, or -1. */
    fun collarFrame(index: Int): Int {
        val age = collarAges[index]
        if (age == FREE) return -1
        if (age == COLLAR_HELD) return 0
        var frame = 1
        while (frame < COLLAR_FRAME_ENDS.size && age >= COLLAR_FRAME_ENDS[frame - 1]) frame++
        return frame
    }

    fun collarFacing(index: Int) = collarFacings[index]

    /** True when collar [index] is a heap: its frames are those of [HEAP_REGION]. */
    fun collarIsHeap(index: Int) = collarIsHeaps[index]

    /** The art x of the wall, or the art y of the ground top, that collar [index] lies on. */
    fun collarSurface(index: Int) = collarSurfaces[index]

    /** The part of collar [index] that shows, along the surface: whole art px, an even count. */
    fun collarFrom(index: Int) = collarFroms[index]

    fun collarTo(index: Int) = collarTos[index]

    /** Where the middle of the collar's strip is along the surface: the fist's center. */
    fun collarCenter(index: Int) = collarCenters[index]

    private fun holdsCollar(): Boolean {
        for (i in 0 until COLLARS) if (collarAges[i] == COLLAR_HELD) return true
        return false
    }

    private fun startHit(facing: WilyMechImpactFacing, center: Float) {
        breakCollars()
        this.facing = facing
        hitCenter = MathUtils.round(center).toFloat()
        segmentCount = 0
        trickleTime = 0f
        trickleCount = 0
    }

    /**
     * A part of the surface, on a block that goes from [blockFrom] to [blockTo] along it, with its collar: the part of
     * the block within the collar's width around the fist, a heap when [isHeap]. Nothing when that is under 2 art px.
     */
    private fun addSegment(surface: Float, blockFrom: Float, blockTo: Float, isHeap: Boolean) {
        val start = MathUtils.ceil(maxOf(blockFrom, hitCenter - COLLAR_WIDTH / 2f))
        var end = MathUtils.floor(minOf(blockTo, hitCenter + COLLAR_WIDTH / 2f))
        if ((end - start) % 2 != 0) end--
        if (end - start < 2) return
        segmentBlockFroms[segmentCount] = blockFrom
        segmentBlockTos[segmentCount] = blockTo
        segmentSurfaces[segmentCount] = surface
        segmentFroms[segmentCount] = start.toFloat()
        segmentTos[segmentCount] = end.toFloat()
        segmentIsHeaps[segmentCount] = isHeap
        segmentCount++
        val collar = freeCollar()
        collarAges[collar] = COLLAR_HELD
        collarFacings[collar] = facing
        collarSurfaces[collar] = surface
        collarFroms[collar] = start.toFloat()
        collarTos[collar] = end.toFloat()
        collarCenters[collar] = hitCenter
        collarIsHeaps[collar] = isHeap
    }

    /** A free collar slot, or the one with the oldest mark. */
    private fun freeCollar(): Int {
        var oldest = 0
        for (i in 0 until COLLARS) {
            if (collarAges[i] == FREE) return i
            if (collarAges[i] > collarAges[oldest]) oldest = i
        }
        return oldest
    }

    private fun burst(puffs: FloatArray, chunks: FloatArray) {
        if (segmentCount == 0) return
        for (i in 0 until puffs.size / ROW) addPuff(
            offset = puffs[i * ROW],
            speed = puffs[i * ROW + 1],
            size = puffs[i * ROW + 2].toInt(),
            delay = puffs[i * ROW + 3]
        )
        for (i in 0 until segmentCount) if (segmentIsHeaps[i]) addPuff(
            offset = (segmentFroms[i] + segmentTos[i]) / 2f - hitCenter,
            speed = 0f,
            size = BIG,
            delay = HEAP_PUFF_DELAY
        )
        for (i in 0 until chunks.size / ROW) addChunk(
            offset = chunks[i * ROW],
            alongSpeed = chunks[i * ROW + 1],
            outSpeed = chunks[i * ROW + 2],
            kind = chunks[i * ROW + 3].toInt()
        )
    }

    private fun trickle() {
        if (segmentCount == 0) return
        val offset = TRICKLE_OFFSETS[trickleCount % TRICKLE_OFFSETS.size]
        val step = trickleCount % TRICKLE_ROUND
        if (step < TRICKLE_ROUND - 1) addPuff(
            offset = offset,
            speed = 0f,
            size = if (step == 0) MID else SMALL,
            delay = 0f
        ) else addChunk(
            offset = offset,
            alongSpeed = 0f,
            outSpeed = TRICKLE_CHUNK_SPEED,
            kind = 1 + trickleCount / TRICKLE_ROUND % (CHUNK_KINDS - 1)
        )
        trickleCount++
    }

    /** The segment of the last hit at [along], or the nearest one. */
    private fun segmentAt(along: Float): Int {
        var nearest = 0
        var nearestGap = Float.MAX_VALUE
        for (i in 0 until segmentCount) {
            val gap = maxOf(segmentFroms[i] - along, along - segmentTos[i])
            if (gap < nearestGap) {
                nearest = i
                nearestGap = gap
            }
        }
        return nearest
    }

    private fun addPuff(offset: Float, speed: Float, size: Int, delay: Float) {
        val segment = segmentAt(hitCenter + offset)
        val along = (hitCenter + offset).coerceIn(segmentFroms[segment], segmentTos[segment])
        // Its way to rest is speed / drag: it ends at most PUFF_OVERHANG past the end of its block
        val room = if (speed < 0f) segmentBlockFroms[segment] - PUFF_OVERHANG - along
        else segmentBlockTos[segment] + PUFF_OVERHANG - along
        val alongSpeed = if (abs(speed) > abs(room) * PUFF_DRAG) room * PUFF_DRAG else speed
        val slot = nextPuff
        nextPuff = (nextPuff + 1) % PUFFS
        puffAges[slot] = -delay
        puffSizes[slot] = size
        puffStartXs[slot] = artX(
            along = along,
            out = PUFF_OUTS[size],
            surface = segmentSurfaces[segment]
        )
        puffStartYs[slot] = artY(
            along = along,
            out = PUFF_OUTS[size],
            surface = segmentSurfaces[segment]
        )
        puffSpeedXs[slot] = if (facing == WilyMechImpactFacing.UP) alongSpeed else 0f
        puffSpeedYs[slot] = if (facing == WilyMechImpactFacing.UP) 0f else alongSpeed
    }

    /** The seconds of full speed that puff [index] has gone: it nears 1 / [PUFF_DRAG]. */
    private fun puffTravel(index: Int): Float {
        val age = maxOf(0f, puffAges[index])
        return (1f - MathUtils.clamp(1f - PUFF_DRAG * age / 2f, 0f, 1f).let { it * it }) / PUFF_DRAG
    }

    private fun addChunk(offset: Float, alongSpeed: Float, outSpeed: Float, kind: Int) {
        val segment = segmentAt(hitCenter + offset)
        val along = (hitCenter + offset).coerceIn(segmentFroms[segment], segmentTos[segment])
        val slot = nextChunk
        nextChunk = (nextChunk + 1) % CHUNKS
        chunkAges[slot] = 0f
        chunkKinds[slot] = kind
        chunkBounces[slot] = 0
        chunkXs[slot] = artX(
            along = along,
            out = CHUNK_OUT,
            surface = segmentSurfaces[segment]
        )
        chunkYs[slot] = artY(
            along = along,
            out = CHUNK_OUT,
            surface = segmentSurfaces[segment]
        )
        when (facing) {
            WilyMechImpactFacing.UP -> {
                chunkSpeedXs[slot] = alongSpeed
                chunkSpeedYs[slot] = -outSpeed
            }

            WilyMechImpactFacing.LEFT -> {
                chunkSpeedXs[slot] = -outSpeed
                chunkSpeedYs[slot] = alongSpeed - CHUNK_WALL_LIFT
            }

            WilyMechImpactFacing.RIGHT -> {
                chunkSpeedXs[slot] = outSpeed
                chunkSpeedYs[slot] = alongSpeed - CHUNK_WALL_LIFT
            }
        }
    }

    /** A chunk falls, bounces off the ground under it [CHUNK_BOUNCES] times and off the walls, and goes. */
    private fun moveChunk(index: Int, delta: Float) {
        chunkAges[index] += delta
        if (chunkAges[index] >= CHUNK_MAX_AGE) {
            chunkAges[index] = FREE
            return
        }
        chunkSpeedYs[index] += CHUNK_GRAVITY * delta
        val leftWall = leftWall()
        var x = chunkXs[index] + chunkSpeedXs[index] * delta
        if (x < leftWall || x > WilyMechFistMotion.FAR_WALL_X) {
            x = x.coerceIn(leftWall, WilyMechFistMotion.FAR_WALL_X)
            chunkSpeedXs[index] = -chunkSpeedXs[index] * CHUNK_BOUNCE
        }
        val y = chunkYs[index] + chunkSpeedYs[index] * delta
        val top = groundTopAt(x)
        when {
            chunkSpeedYs[index] < 0f || y + CHUNK_FOOT < top -> {
                chunkXs[index] = x
                chunkYs[index] = y
            }

            // The side of a higher block: the chunk turns back
            chunkYs[index] + CHUNK_FOOT > top + 0.5f -> {
                chunkSpeedXs[index] = -chunkSpeedXs[index] * CHUNK_SLIDE
                chunkYs[index] = minOf(y, groundTopAt(chunkXs[index]) - CHUNK_FOOT)
            }

            chunkBounces[index] >= CHUNK_BOUNCES -> chunkAges[index] = FREE

            else -> {
                chunkBounces[index]++
                chunkXs[index] = x
                chunkYs[index] = top - CHUNK_FOOT
                chunkSpeedXs[index] *= CHUNK_SLIDE
                chunkSpeedYs[index] = -chunkSpeedYs[index] * CHUNK_BOUNCE
            }
        }
    }

    private fun chunkStep(index: Int) = (chunkAges[index] / CHUNK_FRAME_DUR).toInt()

    /** The art y of the highest ground top at art x [x]; the floor where no ground is. */
    private fun groundTopAt(x: Float): Float {
        var top = floorTop
        for (i in 0 until groundCount)
            if (x >= groundLefts[i] && x < groundRights[i] && groundTops[i] < top) top = groundTops[i]
        return top
    }

    /**
     * The art x where the ground top stops being at [top], from [x] to the right or to the left: the next edge of a
     * ground with another top over it, or the wall.
     */
    private fun surfaceEnd(x: Float, top: Float, toRight: Boolean): Float {
        val wall = if (toRight) WilyMechFistMotion.FAR_WALL_X else leftWall()
        var at = x
        // Each pass goes to the next edge of a ground; the grounds have 2 edges each
        for (pass in 0 until 2 * MAX_GROUNDS) {
            var edge = wall
            for (i in 0 until groundCount) {
                edge = nearerEdge(
                    edge = edge,
                    other = groundLefts[i],
                    at = at,
                    toRight = toRight
                )
                edge = nearerEdge(
                    edge = edge,
                    other = groundRights[i],
                    at = at,
                    toRight = toRight
                )
            }
            if (edge == wall) return wall
            at = if (toRight) edge + 0.5f else edge - 0.5f
            if (abs(groundTopAt(at) - top) > 0.5f) return edge
        }
        return wall
    }

    /** [other] when it is past [at] and before [edge], else [edge]. */
    private fun nearerEdge(edge: Float, other: Float, at: Float, toRight: Boolean) =
        if (toRight) (if (other > at && other < edge) other else edge)
        else if (other < at && other > edge) other else edge

    private fun leftWall() = WilyMechPose.BODY_CELL_WIDTH - WilyMechFistMotion.FAR_WALL_X

    private fun artX(along: Float, out: Float, surface: Float) = when (facing) {
        WilyMechImpactFacing.UP -> along
        WilyMechImpactFacing.LEFT -> surface - out
        WilyMechImpactFacing.RIGHT -> surface + out
    }

    private fun artY(along: Float, out: Float, surface: Float) =
        if (facing == WilyMechImpactFacing.UP) surface - out else along
}
