package com.megaman.maverick.game.screens.levels.camera

import com.badlogic.gdx.graphics.Camera
import com.maverick.game.engine.camera.CameraAxisLimit
import com.maverick.game.engine.camera.CameraFollow
import com.maverick.game.engine.camera.CameraRoomBounds
import com.maverick.game.engine.camera.CameraRoomTransition
import com.maverick.game.engine.camera.CameraView
import com.maverick.game.engine.camera.ICameraPart
import com.maverick.game.engine.common.interfaces.Resettable
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.players.forEach
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.state.ViewEdgeRules
import com.megaman.maverick.game.world.body.getBounds
import kotlin.math.abs

/**
 * Tells if a [CameraZone] or a [CameraScrollSection] controls the view, so that the view edge rules stay off.
 *
 * It must be the first effect: it reads the settled view before the shake and the turn, and the view edge effects read
 * its answer in the same frame. As a mover it would miss the last frame of a room transition.
 *
 * The control starts at once. It ends when the view is back at the follow and each live player is in the view, so that
 * the rules never start on a player that the section put out of it, and the focus of [PlayersFocus] does not jump.
 */
class CameraSectionControl(
    private val view: CameraView,
    private val follow: CameraFollow,
    private val roomBounds: CameraRoomBounds,
    private val transition: CameraRoomTransition,
    private val zones: CameraZones,
    private val scroll: CameraScroll,
    private val players: MegaPlayers,
    private val rules: ViewEdgeRules
) : ICameraPart, Resettable {

    companion object {
        const val SETTLED_EPSILON = 0.01f
        const val EDGE_TOLERANCE = 0.5f
    }

    val controlsView: Boolean
        get() = sectionInControl && roomHasSection()

    private var sectionInControl = false
    private val roomLimit = CameraAxisLimit()

    override fun update(camera: Camera, delta: Float): Boolean {
        if (roomBounds.currentGameRoom == null) return false

        sectionInControl = when {
            !roomHasSection() -> false
            zones.focusInZone || scroll.sectionRunning -> true
            transition.transitioning || follow.followedX.isNaN() || follow.followedY.isNaN() -> sectionInControl
            isOffFollow(camera) -> true
            // TODO: a player whom a section put out of the view is not brought back until it is in view again; a later
            //  phase of the shared screen sets a rule for it (item 047, ticket #87)
            else -> sectionInControl && !allPlayersInView(camera)
        }

        return false
    }

    override fun reset() {
        sectionInControl = false
    }

    private fun roomHasSection(): Boolean {
        val room = roomBounds.currentGameRoom?.rectangle ?: return false
        for (i in 0 until zones.zones.size) if (zones.zones[i].bounds.overlaps(room)) return true
        for (i in 0 until scroll.sections.size) if (scroll.sections[i].bounds.overlaps(room)) return true
        return false
    }

    private fun isOffFollow(camera: Camera): Boolean {
        val room = roomBounds.currentGameRoom!!.rectangle
        roomLimit.set(
            min = room.x,
            max = room.x + room.width
        )
        val x = roomLimit.clamp(
            center = follow.followedX.coerceIn(follow.minX, follow.maxX),
            viewSize = view.blendedViewWidth
        )
        roomLimit.set(
            min = room.y,
            max = room.y + room.height
        )
        val y = roomLimit.clamp(
            center = follow.followedY,
            viewSize = view.blendedViewHeight
        )
        return abs(camera.position.x - x) > SETTLED_EPSILON || abs(camera.position.y - y) > SETTLED_EPSILON
    }

    private fun allPlayersInView(camera: Camera): Boolean {
        players.forEach { player ->
            if (!players.isLive(player)) return@forEach
            val bounds = player.body.getBounds()
            if (!isWithin(
                    low = bounds.getX(),
                    high = bounds.getMaxX(),
                    center = camera.position.x,
                    halfSize = view.viewWidth / 2f + EDGE_TOLERANCE
                ) || !isWithin(
                    low = bounds.getY(),
                    high = bounds.getMaxY(),
                    center = camera.position.y,
                    halfSize = view.viewHeight / 2f + EDGE_TOLERANCE
                )
            ) return false
            if (!players.isBot(player.slot) && !fitsKeptFocus(bounds)) return false
        }
        return true
    }

    private fun fitsKeptFocus(bounds: GameRectangle): Boolean {
        val margin = PlayersFocus.KEEP_MARGIN * ConstVals.PPM
        val fitsX = !rules.keepsPlayerInViewX || isWithin(
            low = bounds.getX(),
            high = bounds.getMaxX(),
            center = follow.followedX,
            halfSize = view.viewWidth / 2f - margin
        )
        val fitsY = !rules.keepsPlayerInViewY || isWithin(
            low = bounds.getY(),
            high = bounds.getMaxY(),
            center = follow.followedY,
            halfSize = view.viewHeight / 2f - margin
        )
        return fitsX && fitsY
    }

    private fun isWithin(low: Float, high: Float, center: Float, halfSize: Float) =
        low >= center - halfSize && high <= center + halfSize
}
