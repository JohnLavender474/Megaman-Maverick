package com.megaman.maverick.game.entities.decorations

import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistBlast
import com.megaman.maverick.game.entities.utils.TickFrames

enum class FallingPieceDef(
    val gravity: Float,
    val fallClamp: Float?,
    val frictionX: Boolean,
    val jitter: Float,
    val size: FallingPieceSize,
    val spin: FallingPieceSpin?,
    val blink: Float?,
    val life: Float = FallingPiece.DEFAULT_LIFE,
    val cullable: Boolean = false,
    val poses: Int = 1,
    val showDelay: Float = 0f,
    val blinkDelay: Float = 0f,
    val snapToNesGrid: Boolean = false
) {
    DEBRIS(
        gravity = -35f,
        fallClamp = 12f,
        frictionX = false,
        jitter = 0.2f,
        size = FallingPieceSize.RegionScale(TickFrames.SCALE),
        spin = null,
        blink = 0.033f
    ),
    BLOCK(
        gravity = -37.5f,
        fallClamp = null,
        frictionX = true,
        jitter = 0f,
        size = FallingPieceSize.Tiles(1f),
        spin = FallingPieceSpin(step = 45f, delay = 0.1f),
        blink = null
    ),
    BLOCK_CHIP(
        gravity = -37.5f,
        fallClamp = null,
        frictionX = true,
        jitter = 0f,
        size = FallingPieceSize.Tiles(1f),
        spin = FallingPieceSpin(step = 45f, delay = 0.1f),
        blink = null,
        poses = 8
    ),
    ASTEROID_CHIP(
        gravity = -35f,
        fallClamp = 12f,
        frictionX = false,
        jitter = 0.1875f,
        size = FallingPieceSize.Tiles(1f),
        spin = FallingPieceSpin(step = 90f, delay = 0.1f),
        blink = 0.066f,
        showDelay = 0.048f,
        blinkDelay = 0.3f
    ),
    WOOD_CRATE(
        gravity = -37.5f,
        fallClamp = null,
        frictionX = true,
        jitter = 0f,
        size = FallingPieceSize.Tiles(0.1875f),
        spin = FallingPieceSpin(step = 90f, delay = 0.05f),
        blink = null
    ),
    MOON_HEAD_LARGE(
        gravity = 0f,
        fallClamp = null,
        frictionX = false,
        jitter = 0f,
        size = FallingPieceSize.RegionScale(2f),
        spin = null,
        blink = 0.05f,
        life = 5f,
        cullable = true
    ),
    MOON_HEAD_SMALL(
        gravity = 0f,
        fallClamp = null,
        frictionX = false,
        jitter = 0f,
        size = FallingPieceSize.RegionScale(2f),
        spin = FallingPieceSpin(step = 90f, delay = 0.2f),
        blink = 0.05f,
        life = 5f,
        cullable = true
    ),
    INTRO_BOSS_SHARD(
        gravity = -35f,
        fallClamp = null,
        frictionX = false,
        jitter = 0f,
        size = FallingPieceSize.RegionScale(TickFrames.SCALE),
        spin = FallingPieceSpin(
            step = 90f,
            delay = 0.1f,
            usesElapsedTime = true
        ),
        blink = null,
        life = 1.2f,
        cullable = true,
        snapToNesGrid = true
    ),

    /**
     * The 4 pieces of a `WilyArenaPlatform` or a `WilyArenaGround`: one strip, the spawn angle (0, 90, 180, 270) picks
     * the piece.
     */
    WILY_PLATFORM_CHUNK(
        gravity = -35f,
        fallClamp = null,
        frictionX = false,
        jitter = 0f,
        size = FallingPieceSize.RegionScale(TickFrames.SCALE),
        spin = null,
        blink = null,
        life = 1.2f,
        cullable = true,
        poses = 4,
        snapToNesGrid = true
    ),

    /**
     * A junk piece of a broken `WilyMechCube`: it keeps its upright look (frame 0 of its 2-frame strip), blinks from the
     * first frame like [DEBRIS], and falls through the floor and off the screen.
     */
    WILY_CUBE_JUNK(
        gravity = -35f,
        fallClamp = 12f,
        frictionX = false,
        jitter = 0f,
        size = FallingPieceSize.RegionScale(TickFrames.SCALE),
        spin = null,
        blink = 0.033f,
        cullable = true,
        poses = 2,
        snapToNesGrid = true
    ),

    /**
     * A junk piece of a destroyed `WilyMechFist`: as [WILY_CUBE_JUNK], but its strip has 3 looks (as on the left fist,
     * as on the right fist, as on a down fist) and the spawn angle picks one (`WilyMechFistBlast.lookAngle`); it shows
     * when the fist's crack has ended.
     */
    WILY_FIST_JUNK(
        gravity = -35f,
        fallClamp = 12f,
        frictionX = false,
        jitter = 0f,
        size = FallingPieceSize.RegionScale(TickFrames.SCALE),
        spin = null,
        blink = 0.033f,
        cullable = true,
        poses = 3,
        showDelay = WilyMechFistBlast.JUNK_SHOW_DELAY,
        snapToNesGrid = true
    )
}

sealed interface FallingPieceSize {

    data class Tiles(val size: Float) : FallingPieceSize

    data class RegionScale(val scale: Float) : FallingPieceSize
}

data class FallingPieceSpin(
    val step: Float,
    val delay: Float,
    val usesElapsedTime: Boolean = false
)
