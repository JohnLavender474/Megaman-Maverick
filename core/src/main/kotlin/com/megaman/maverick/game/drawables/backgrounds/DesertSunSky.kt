package com.megaman.maverick.game.drawables.backgrounds

import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegamanMaverickGame
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.special.SandstormZone
import com.megaman.maverick.game.weather.StormSkyStep

class DesertSunSky(game: MegamanMaverickGame, it: RectangleMapObject) : AnimatedBackground(
    game,
    "DesertSunSky",
    startX = it.rectangle.x,
    startY = it.rectangle.y,
    model = game.assets.getTextureRegion(TextureAsset.BACKGROUNDS_7.source, "Desert/SunSky"),
    modelWidth = 16f * ConstVals.PPM,
    modelHeight = 14f * ConstVals.PPM,
    rows = 1,
    columns = 1,
    animRows = ANIM_ROWS,
    animColumns = ANIM_COLUMNS,
    duration = FRAME_DURATION,
    priority = DrawingPriority(DrawingSection.BACKGROUND, 0),
    parallaxX = 0f,
    parallaxY = 0f
) {

    companion object {
        const val STORM_1_REGION = "Sky/SunSkyStorm1"
        const val STORM_2_REGION = "Sky/SunSkyStorm2"
        private const val ANIM_ROWS = 2
        private const val ANIM_COLUMNS = 4
        private const val FRAME_DURATION = 0.15f
    }

    private val position = game.gameCamera.position
    private val viewCenter = Vector2()
    private val storm1 = stormAnimation(STORM_1_REGION)
    private val storm2 = stormAnimation(STORM_2_REGION)

    override fun update(delta: Float) {
        super.update(delta)
        storm1.update(delta)
        storm2.update(delta)
        val step = currentStormSkyStep()
        val region = when {
            step == StormSkyStep.STORM_1 -> storm1.getCurrentRegion()
            step == StormSkyStep.STORM_2 -> storm2.getCurrentRegion()
            else -> return
        }
        backgroundSprites[0, 0]?.setRegion(region)
    }

    private fun stormAnimation(region: String) = Animation(
        game.assets.getTextureRegion(TextureAsset.SANDSTORM.source, region), ANIM_ROWS, ANIM_COLUMNS, FRAME_DURATION,
        true
    )

    private fun currentStormSkyStep(): StormSkyStep {
        val zones = MegaGameEntities.getOfTag(SandstormZone.TAG).orderedItems()
        for (i in 0 until zones.size) {
            val zone = zones[i] as SandstormZone
            val holdsView = zone.contains(viewCenter.set(position.x, position.y))
            if (zone.existenceState.liveNow && holdsView) return zone.skyStep
        }
        return StormSkyStep.CALM
    }
}
