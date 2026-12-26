package com.megaman.maverick.game.drawables.backgrounds

import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.updatables.UpdatablesSystem
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegamanMaverickGame
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.lights.LightConsumer
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.utils.extensions.requireRegion
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * The dark hangar of the Wily final fight. The art holds one screen in 4 light levels, one per quadrant: dark top left,
 * then top right, bottom left and bottom right. The dark one is the background, 3x3 times around the map object so that
 * a shake shows no edge; the lights of its key draw rows of the brighter ones over the center copy. Only background
 * pixels change, because every sprite and tile is drawn after the backgrounds.
 */
class HangarBackground(game: MegamanMaverickGame, o: RectangleMapObject) : Background(
    game = game,
    key = o.name,
    startX = o.rectangle.x - o.rectangle.width,
    startY = o.rectangle.y - o.rectangle.height,
    model = quadrant(
        sheet = sheet(game),
        level = 0
    ),
    modelWidth = o.rectangle.width,
    modelHeight = o.rectangle.height,
    rows = 3,
    columns = 3,
    priority = DrawingPriority(
        section = DrawingSection.BACKGROUND,
        value = 3
    ),
    parallaxX = o.properties.get("${ConstKeys.PARALLAX}_${ConstKeys.X}", 1f, Float::class.javaObjectType),
    parallaxY = o.properties.get("${ConstKeys.PARALLAX}_${ConstKeys.Y}", 1f, Float::class.javaObjectType),
    initPos = Vector2(
        o.rectangle.getCenter().x + offset(
            o = o,
            key = ConstKeys.OFFSET_X
        ),
        o.rectangle.getCenter().y + offset(
            o = o,
            key = ConstKeys.OFFSET_Y
        )
    )
) {

    companion object {
        private const val REGION = "WilyStage3/Hangar"
        private const val ART_WIDTH = 256
        private const val ART_HEIGHT = 224

        private fun sheet(game: MegamanMaverickGame) = game.assets
            .getTextureAtlas(TextureAsset.BACKGROUNDS_10.source)
            .requireRegion(
                name = REGION,
                tag = "HangarBackground"
            )

        private fun quadrant(sheet: TextureRegion, level: Int) =
            TextureRegion(sheet, (level % 2) * ART_WIDTH, (level / 2) * ART_HEIGHT, ART_WIDTH, ART_HEIGHT)

        private fun offset(o: RectangleMapObject, key: String) =
            o.properties.get(key, 0f, Float::class.javaObjectType) * ConstVals.PPM
    }

    private val lightKey = o.properties.get(ConstKeys.KEY, -1, Int::class.javaObjectType)
    private val left = o.rectangle.x
    private val top = o.rectangle.y + o.rectangle.height
    private val lit = Array<TextureRegion>()
    private val lights = HangarLights()

    init {
        for (level in 1..HangarLights.LEVELS) lit.add(quadrant(
            sheet = sheet(game),
            level = level
        ))
    }

    private val addLight = LightConsumer { keys, center, radius, radiance ->
        if (keys.contains(lightKey)) lights.add(
            x = center.x,
            y = center.y,
            radius = radius.toFloat(),
            cap = radiance.toInt()
        )
    }

    override fun update(delta: Float) {
        super.update(delta)
        if (worldStandsStill()) return
        lights.begin()
        game.services.lights.forEachLight(addLight)
        lights.end(delta)
    }

    /** For example in a health refill: the light stays as it is. */
    private fun worldStandsStill(): Boolean {
        val systems = game.engine.systems
        for (i in 0 until systems.size) {
            val system = systems[i]
            if (system is UpdatablesSystem && !system.on) return true
        }
        return false
    }

    override fun reset() {
        super.reset()
        lights.clear()
    }

    /** `super.draw` leaves the drawer on this background's camera, moved by the shake times the parallax. */
    override fun draw(drawer: Batch) {
        super.draw(drawer)
        if (lights.size == 0) return
        val camera = viewport.camera.position
        val shift = if (doMove.invoke()) cameraDrawOffset else Vector2.Zero
        val gameCamera = game.gameCamera.position
        val offsetX = camera.x + shift.x * parallaxX - (gameCamera.x + cameraDrawOffset.x)
        val offsetY = camera.y + shift.y * parallaxY - (gameCamera.y + cameraDrawOffset.y)

        for (level in 1..HangarLights.LEVELS) for (i in 0 until lights.size) {
            if (level > lights.cap(i)) continue
            val px = ConstVals.GAME_PX_PER_NES_PX.toFloat()
            val centerX = ((lights.x(i) + offsetX - left) / px).roundToInt()
            val centerY = ((top - lights.y(i) - offsetY) / px).roundToInt()
            drawBand(
                drawer = drawer,
                art = lit[level - 1],
                level = level,
                centerX = centerX,
                centerY = centerY,
                radius = lights.radius(i) / px
            )
        }
    }

    /** Draws the rows of [art] inside one band; [centerX] and [centerY] are art px from the top left of the copy. */
    private fun drawBand(drawer: Batch, art: TextureRegion, level: Int, centerX: Int, centerY: Int, radius: Float) {
        val px = ConstVals.GAME_PX_PER_NES_PX.toFloat()
        val reach = lights.bandRadius(
            radius = radius,
            level = level
        ).toInt()
        for (row in max(0, centerY - reach)..min(ART_HEIGHT - 1, centerY + reach)) {
            val half = lights.halfWidth(
                radius = radius,
                level = level,
                dy = row - centerY,
                row = row
            )
            val x0 = max(0, centerX - half)
            val x1 = min(ART_WIDTH, centerX + half)
            if (x1 <= x0) continue
            drawer.draw(
                art.texture, left + x0 * px, top - (row + 1) * px, (x1 - x0) * px, px,
                art.regionX + x0, art.regionY + row, x1 - x0, 1, false, false
            )
        }
    }
}
