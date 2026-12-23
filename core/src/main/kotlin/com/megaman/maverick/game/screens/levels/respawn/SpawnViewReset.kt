package com.megaman.maverick.game.screens.levels.respawn

import com.maverick.game.engine.camera.CameraController
import com.maverick.game.engine.camera.CameraFollow
import com.maverick.game.engine.camera.CameraRoomBounds
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.EventsManager
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.utils.extensions.getCenter

class SpawnViewReset(
    private val controller: CameraController,
    private val follow: CameraFollow,
    private val roomBounds: CameraRoomBounds,
    private val events: EventsManager
) {

    private var settlePending = false

    /**
     * Call it in the frame that spawns the player: the next camera update moves the view to the focus. A camera reset
     * sends no room event, so this sends it when the spawn is in another room.
     */
    fun showSpawn(spawnBounds: GameRectangle) {
        settlePending = true
        follow.stopSmoothFollow()
        controller.reset()

        val center = spawnBounds.getCenter()
        val room = roomBounds.gameRooms?.firstOrNull { it.rectangle.contains(center) }
        if (room == null || room === roomBounds.currentGameRoom) return
        events.submitEvent(
            Event(
                key = EventType.SET_TO_ROOM_NO_TRANS,
                properties = props(ConstKeys.ROOM pairTo room)
            )
        )
    }

    /**
     * Call it right after the camera update. The first update after a reset does not keep the view in the room, and no
     * fade covers that frame here, so this runs one more update with no time.
     */
    fun settleView() {
        if (!settlePending) return
        settlePending = false
        controller.update(0f)
    }
}
