package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.animations.IAnimation
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.utils.SpriteSkin
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.screens.levels.GravityTurnFlash
import com.megaman.maverick.game.utils.extensions.getCenter
import kotlin.math.max

class GravitySwitchAura(services: MegaServices) : MegaGameEntity(services), ISpritesEntity, IAnimatedEntity {

    companion object {
        const val TAG = "GravitySwitchAura"

        private const val INIT_SIZE = 2f
        private const val SIZE_DELTA_SCALE = 2f
        private const val SCALE_TIMES = 10f
        private const val DELTA_DUR = 0.1f

        private val SKINS = objectSetOf(SpriteSkin.DEFAULT, SpriteSkin.LAB)
        private val regions = ObjectMap<SpriteSkin, TextureRegion>()

        private fun regionName(skin: SpriteSkin) = if (skin == SpriteSkin.DEFAULT) TAG else skin.regionName(TAG, TAG)

        fun spawnAtPlayers(players: MegaPlayers, skin: SpriteSkin) = players.forEachLive { player ->
            MegaEntityFactory.fetch(GravitySwitchAura::class)!!.spawn(
                props(
                    ConstKeys.POSITION pairTo player.body.getCenter(),
                    ConstKeys.COLOR pairTo skin.name,
                    ConstKeys.DELAY pairTo ConstVals.GRAVITY_TURN_HOLD_BEFORE
                )
            )
        }
    }

    private val delayTimer = Timer()
    private val deltaTimer = Timer(DELTA_DUR)
    private var deltaIndex = 0

    private val center = Vector2()
    private var size = INIT_SIZE

    private var skin = SpriteSkin.DEFAULT

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.DECORATIONS_1.source)
            SKINS.forEach { entry -> regions.put(entry, atlas.findRegion(regionName(entry))) }
        }
        super.init()
        addComponent(defineSpritesComponent())
        addComponent(defineAnimationsComponent())
        addComponent(defineUpdatablesComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        skin = SpriteSkin.of(TAG, spawnProps, SKINS)

        val center = spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
        this.center.set(center)

        size = INIT_SIZE

        delayTimer.resetDuration(spawnProps.getOrDefault(ConstKeys.DELAY, 0f, Float::class))
        deltaTimer.reset()
        deltaIndex = 0
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent(update@{ delta ->
        if (!delayTimer.isFinished()) {
            delayTimer.update(delta)
            return@update
        }
        deltaTimer.update(delta)
        if (deltaTimer.isFinished()) {
            deltaIndex++
            deltaTimer.reset()
            size *= SIZE_DELTA_SCALE
        }
        if (deltaIndex >= SCALE_TIMES) {
            destroy()
            return@update
        }
    })

    private fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(TAG, GameSprite(DrawingPriority(DrawingSection.FOREGROUND, GravityTurnFlash.ABOVE_FLASH_PRIORITY)))
        .preProcess { _, sprite ->
            sprite.hidden = !delayTimer.isFinished()
            sprite.setSize(size * ConstVals.PPM)
            sprite.setCenter(center)
            val alpha = max(0f, 1f - ((1f / SCALE_TIMES) * deltaIndex))
            sprite.setAlpha(alpha)
        }
        .build()

    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .key(TAG).animator(
            Animator(
                keySupplier = { skin.name },
                animations = ObjectMap<String, IAnimation>().also { animations ->
                    SKINS.forEach { entry -> animations.put(entry.name, Animation(regions[entry], 2, 2, 0.1f, true)) }
                }
            )
        )
        .build()

    override fun getType() = EntityType.DECORATION
}
