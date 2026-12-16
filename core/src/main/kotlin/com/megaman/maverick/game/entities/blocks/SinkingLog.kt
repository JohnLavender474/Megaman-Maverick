package com.megaman.maverick.game.entities.blocks

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.special.Mud
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max

/**
 * A log that floats half out of a `Mud`: it dips when a player lands on it, sinks while stood on, and rises back when
 * left. The spawn top is the rest height, [REST_ABOVE_SURFACE] above the mud surface.
 */
class SinkingLog(services: MegaServices) : FeetRiseSinkBlock(services), ISpritesEntity, IAnimatedEntity {

    companion object {
        const val TAG = "SinkingLog"

        const val BOB_DUR = 0.3f
        const val BOB_DEPTH = 4f

        const val DEFAULT_MIN = 1f
        const val DEFAULT_FALL = 0.5f
        const val DEFAULT_RISE = 1f

        private const val REST_ABOVE_SURFACE = 0.25f
        private const val RIPPLE_BELOW_SURFACE = 0.5f
        private const val RIPPLE_FRAME_DUR = 0.25f
        private const val PIXEL = 2f

        private val regions = ObjectMap<String, TextureRegion>()
    }

    private var bobbing = false

    private var hadFeet = false
    private var bobElapsed = 0f
    private var bobStartY = 0f

    private val logSprite = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 0))
    private val rippleSprite = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, Mud.SURFACE_DECOR_PRIORITY))

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.SPECIALS_1.source)
            regions.put("log", atlas.findRegion("$TAG/log"))
            regions.put("ripple", atlas.findRegion("$TAG/ripple"))
        }
        super.init()

        body.preProcess.put("bob") { bob() }

        logSprite.setRegion(regions["log"])
        addComponent(SpritesComponent())
        sprites.put("log", logSprite)
        sprites.put("ripple", rippleSprite)
        putSpritePreProcess("log") { _, _ -> updateSprites() }

        addComponent(AnimationsComponent())
        putAnimator("ripple", rippleSprite, Animator(Animation(regions["ripple"], 1, 2, RIPPLE_FRAME_DUR, true)))
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        minY = body.getY() - abs(spawnProps.getOrDefault(ConstKeys.MIN, DEFAULT_MIN, Float::class)) * ConstVals.PPM
        fallingSpeed = -abs(spawnProps.getOrDefault(ConstKeys.FALL, DEFAULT_FALL, Float::class))
        risingSpeed = abs(spawnProps.getOrDefault(ConstKeys.RISE, DEFAULT_RISE, Float::class))

        bobbing = false
        hadFeet = false
        bobElapsed = 0f
    }

    private fun bob() {
        val hasFeet = !feetSet.isEmpty
        if (hasFeet && !hadFeet) {
            bobbing = true
            bobElapsed = 0f
            bobStartY = body.getY()
        }
        hadFeet = hasFeet
        if (!bobbing) return

        val step = services.settings.performance.fixedStep
        bobElapsed += step
        if (bobElapsed >= BOB_DUR) {
            bobbing = false
            return
        }

        val dip = BOB_DEPTH * MathUtils.sin(MathUtils.PI * bobElapsed / BOB_DUR)
        val targetY = max(minY, bobStartY - dip)
        body.physics.velocity.y = (targetY - body.getY()) / step
    }

    private fun updateSprites() {
        val y = floor(body.getY() / PIXEL) * PIXEL
        logSprite.setBounds(body.getX(), y, body.getWidth(), body.getHeight())

        val surfaceY = maxY - REST_ABOVE_SURFACE * ConstVals.PPM
        val rippleHeight = body.getHeight() / 2f
        rippleSprite.setBounds(body.getX(), surfaceY - rippleHeight / 2f, body.getWidth(), rippleHeight)
        rippleSprite.hidden = body.getMaxY() <= surfaceY - RIPPLE_BELOW_SURFACE * ConstVals.PPM
    }
}
