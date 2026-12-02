package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.contracts.MegaGameEntity

enum class MechaDragonFxKind(
    val regionName: String,
    val frames: Int,
    val frameDuration: Float,
    val loop: Boolean,
    val life: Float,
    val fades: Boolean,
    val drag: Float,
    val priority: Int
) {
    STEAM("steam", 4, 0.1f, false, 0.4f, true, 0f, 2),
    SMOKE("smoke", 5, 0.09f, false, 0.54f, true, 5.5f, 2),
    SMOKE_BACK("smoke", 5, 0.09f, false, 0.54f, true, 5.5f, 0),
    SPARK("spark", 3, 0.05f, false, 0.15f, false, 0f, 2)
}

class MechaDragonFx(services: MegaServices) : MegaGameEntity(services), ISpritesEntity, IAnimatedEntity {

    companion object {
        const val TAG = "MechaDragonFx"

        private const val GAME_PX_PER_ART_PX = 2f

        private val regions = ObjectMap<MechaDragonFxKind, TextureRegion>()

        fun spawn(kind: MechaDragonFxKind, position: Vector2, trajectory: Vector2) =
            MegaEntityFactory.fetch(MechaDragonFx::class)!!.spawn(
                props(
                    ConstKeys.TYPE pairTo kind,
                    ConstKeys.POSITION pairTo position,
                    ConstKeys.TRAJECTORY pairTo trajectory
                )
            )
    }

    private lateinit var kind: MechaDragonFxKind

    private val position = Vector2()
    private val velocity = Vector2()
    private val lifeTimer = Timer()

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.MECHA_DRAGON.source)
            MechaDragonFxKind.entries.forEach { kind ->
                val key = "$TAG/${kind.regionName}"
                regions.put(kind, atlas.findRegion(key) ?: throw IllegalStateException("Missing region $key"))
            }
        }
        super.init()
        addComponent(defineUpdatablesComponent())
        addComponent(defineSpritesComponent())
        addComponent(defineAnimationsComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        kind = spawnProps.get(ConstKeys.TYPE, MechaDragonFxKind::class)!!
        position.set(spawnProps.get(ConstKeys.POSITION, Vector2::class)!!)
        velocity.set(spawnProps.get(ConstKeys.TRAJECTORY, Vector2::class)!!)
        lifeTimer.resetDuration(kind.life)
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        position.mulAdd(velocity, delta)
        velocity.scl(MathUtils.clamp(1f - kind.drag * delta, 0f, 1f))
        lifeTimer.update(delta)
        if (lifeTimer.isFinished()) destroy()
    })

    private fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(TAG, GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 2)))
        .preProcess { _, sprite ->
            val region = regions[kind]
            sprite.setSize(
                region.regionWidth / kind.frames * GAME_PX_PER_ART_PX,
                region.regionHeight * GAME_PX_PER_ART_PX
            )
            sprite.priority.value = kind.priority
            sprite.setCenter(position)
            sprite.setAlpha(if (kind.fades) 1f - lifeTimer.getRatio() else 1f)
        }
        .build()

    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .key(TAG)
        .animator(
            AnimatorBuilder()
                .setKeySupplier { kind.name }
                .applyToAnimations { animations ->
                    MechaDragonFxKind.entries.forEach { kind ->
                        animations.put(
                            kind.name,
                            Animation(regions[kind], 1, kind.frames, kind.frameDuration, kind.loop)
                        )
                    }
                }
                .build()
        )
        .build()

    override fun getType() = EntityType.DECORATION
}
