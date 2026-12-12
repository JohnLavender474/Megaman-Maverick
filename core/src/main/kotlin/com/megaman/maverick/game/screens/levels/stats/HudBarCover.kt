package com.megaman.maverick.game.screens.levels.stats

import com.badlogic.gdx.graphics.Camera
import com.badlogic.gdx.math.MathUtils
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.players.IPlayer
import com.maverick.game.engine.players.IPlayers
import com.maverick.game.engine.players.forEach
import com.maverick.game.engine.world.body.IFixture
import com.maverick.game.engine.world.container.IWorldContainer
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.world.body.FixtureType
import kotlin.math.max
import kotlin.math.min

/**
 * Maps a rectangle in UI coordinates to the world rectangle that the camera shows at that place on screen. It follows
 * camera.up, so it holds in a turned room; during a turn it gives the bounding box of the turned rectangle.
 */
fun uiAreaToWorld(camera: Camera, uiArea: GameRectangle, out: GameRectangle): GameRectangle {
    val halfViewWidth = ConstVals.VIEW_WIDTH * ConstVals.PPM / 2f
    val halfViewHeight = ConstVals.VIEW_HEIGHT * ConstVals.PPM / 2f
    val minRight = uiArea.getX() - halfViewWidth
    val maxRight = uiArea.getMaxX() - halfViewWidth
    val minUp = uiArea.getY() - halfViewHeight
    val maxUp = uiArea.getMaxY() - halfViewHeight
    val upX = camera.up.x
    val upY = camera.up.y
    val rightX = upY
    val rightY = -upX
    val minX = camera.position.x + min(minRight * rightX, maxRight * rightX) + min(minUp * upX, maxUp * upX)
    val maxX = camera.position.x + max(minRight * rightX, maxRight * rightX) + max(minUp * upX, maxUp * upX)
    val minY = camera.position.y + min(minRight * rightY, maxRight * rightY) + min(minUp * upY, maxUp * upY)
    val maxY = camera.position.y + max(minRight * rightY, maxRight * rightY) + max(minUp * upY, maxUp * upY)
    return out.set(
        x = minX,
        y = minY,
        width = maxX - minX,
        height = maxY - minY
    )
}

/** Reads the world container that WorldSystem filled at its last step, so it sees the world of that step. */
class HudBarCover(
    private val camera: Camera,
    private val players: IPlayers<IPlayer>,
    private val worldContainer: () -> IWorldContainer?
) {

    companion object {
        const val COVER_MARGIN = 0.25f
        const val PLAYER_NEAR_MARGIN = 3f
    }

    private val worldArea = GameRectangle()
    private val bodyBounds = GameRectangle()
    private var damagerFound = false
    private val findDamager: (IFixture, IWorldContainer) -> Boolean = { fixture, _ ->
        damagerFound = fixture.getType() == FixtureType.DAMAGER && fixture.isActive() &&
            fixture.getShape().overlaps(worldArea)
        !damagerFound
    }

    fun covers(uiArea: GameRectangle): Boolean {
        setWorldArea(
            uiArea = uiArea,
            marginInTiles = COVER_MARGIN
        )
        if (anyLivePlayerInWorldArea()) return true

        val container = worldContainer()
            ?: throw IllegalStateException("HudBarCover.covers: the level has no world container")
        damagerFound = false
        container.forEachFixture(
            minX = MathUtils.floor(worldArea.getX() / ConstVals.PPM),
            minY = MathUtils.floor(worldArea.getY() / ConstVals.PPM),
            maxX = MathUtils.floor(worldArea.getMaxX() / ConstVals.PPM),
            maxY = MathUtils.floor(worldArea.getMaxY() / ConstVals.PPM),
            action = findDamager
        )
        return damagerFound
    }

    fun playerNear(uiArea: GameRectangle): Boolean {
        setWorldArea(
            uiArea = uiArea,
            marginInTiles = PLAYER_NEAR_MARGIN
        )
        return anyLivePlayerInWorldArea()
    }

    private fun setWorldArea(uiArea: GameRectangle, marginInTiles: Float) {
        uiAreaToWorld(
            camera = camera,
            uiArea = uiArea,
            out = worldArea
        )
        val margin = marginInTiles * ConstVals.PPM
        worldArea.set(
            x = worldArea.getX() - margin,
            y = worldArea.getY() - margin,
            width = worldArea.getWidth() + 2f * margin,
            height = worldArea.getHeight() + 2f * margin
        )
    }

    private fun anyLivePlayerInWorldArea(): Boolean {
        players.forEach { player ->
            if (player.existenceState.liveNow && player.body.getBounds(bodyBounds).overlaps(worldArea)) return true
        }
        return false
    }
}
