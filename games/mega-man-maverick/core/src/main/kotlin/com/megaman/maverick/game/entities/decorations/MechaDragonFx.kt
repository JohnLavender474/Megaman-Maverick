package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.stepped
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
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.world.body.getCenter

class MechaDragonFxStrip(val regionName: String, val frames: Int, val frameDuration: Float)

private val smokeStrips = gdxArrayOf(
    MechaDragonFxStrip("smoke_a", 8, 0.065f),
    MechaDragonFxStrip("smoke_b", 7, 0.075f),
    MechaDragonFxStrip("smoke_c", 9, 0.06f),
    MechaDragonFxStrip("smoke_d", 6, 0.09f)
)

enum class MechaDragonFxKind(
    val strips: Array<MechaDragonFxStrip>,
    val loop: Boolean,
    val life: Float,
    val fades: Boolean,
    val drag: Float,
    val priority: Int,
    val followTime: Float,
    val holdTime: Float
) {
    SMOKE(smokeStrips, false, 0.54f, true, 5.5f, 3, 0.18f, 0.05f),
    SMOKE_BACK(smokeStrips, false, 0.54f, true, 5.5f, 0, 0.18f, 0.05f),
    FIRE_BURST(gdxArrayOf(MechaDragonFxStrip("fire_burst", 6, 0.05f)), false, 0.3f, false, 0f, 3, 0.3f, 0f),
    CORE_BLAST(gdxArrayOf(MechaDragonFxStrip("core_blast", 9, 0.07f)), false, 0.63f, false, 0f, 4, 0f, 0f)
}

class MechaDragonFx(services: MegaServices) : MegaGameEntity(services), ISpritesEntity, IAnimatedEntity {

    companion object {
        const val TAG = "MechaDragonFx"

        private const val GAME_PX_PER_ART_PX = 2f
        private const val FADE_START_RATIO = 0.5f
        private const val FADE_ALPHA_STEPS = 5

        private val regions = ObjectMap<String, TextureRegion>()

        private inline fun forEachStrip(action: (MechaDragonFxStrip) -> Unit) =
            MechaDragonFxKind.entries.forEach { kind -> kind.strips.forEach(action) }

        fun spawn(
            kind: MechaDragonFxKind,
            position: Vector2,
            trajectory: Vector2,
            follow: IBodyEntity? = null,
            strip: Int = 0,
            flipX: Boolean = false
        ) =
            MegaEntityFactory.fetch(MechaDragonFx::class)!!.spawn(
                props(
                    ConstKeys.TYPE pairTo kind,
                    ConstKeys.INDEX pairTo strip,
                    ConstKeys.FLIP pairTo flipX,
                    ConstKeys.POSITION pairTo position,
                    ConstKeys.TRAJECTORY pairTo trajectory,
                    ConstKeys.OWNER pairTo follow
                )
            )
    }

    private lateinit var kind: MechaDragonFxKind
    private lateinit var strip: MechaDragonFxStrip

    private val position = Vector2()
    private val velocity = Vector2()
    private var follow: IBodyEntity? = null
    private val lastFollowCenter = Vector2()
    private val lifeTimer = Timer()
    private var flipX = false

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.MECHA_DRAGON.source)
            forEachStrip { strip ->
                val key = "$TAG/${strip.regionName}"
                regions.put(
                    strip.regionName,
                    atlas.findRegion(key) ?: throw IllegalStateException("Missing region $key")
                )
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
        strip = kind.strips[spawnProps.get(ConstKeys.INDEX, Int::class)!!]
        flipX = spawnProps.get(ConstKeys.FLIP, Boolean::class)!!
        position.set(spawnProps.get(ConstKeys.POSITION, Vector2::class)!!)
        velocity.set(spawnProps.get(ConstKeys.TRAJECTORY, Vector2::class)!!)
        lifeTimer.resetDuration(kind.life)
        follow = spawnProps.get(ConstKeys.OWNER) as IBodyEntity?
        follow?.let { lastFollowCenter.set(it.body.getCenter()) }
    }

    override fun onDestroy() {
        super.onDestroy()
        follow = null
    }

    private fun applyFollow() {
        val target = follow ?: return
        if (lifeTimer.time >= kind.followTime) {
            follow = null
            return
        }
        val center = target.body.getCenter()
        position.add(center.x - lastFollowCenter.x, center.y - lastFollowCenter.y)
        lastFollowCenter.set(center)
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        applyFollow()
        if (lifeTimer.time >= kind.holdTime) {
            position.mulAdd(velocity, delta)
            velocity.scl(MathUtils.clamp(1f - kind.drag * delta, 0f, 1f))
        }
        lifeTimer.update(delta)
        if (lifeTimer.isFinished()) destroy()
    })

    private fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(TAG, GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 2)))
        .preProcess { _, sprite ->
            val region = regions[strip.regionName]
            sprite.setSize(
                region.regionWidth / strip.frames * GAME_PX_PER_ART_PX,
                region.regionHeight * GAME_PX_PER_ART_PX
            )
            sprite.priority.value = kind.priority
            sprite.setCenter(position)
            sprite.setFlip(flipX, false)
            sprite.setAlpha(if (kind.fades) fadeAlpha() else 1f)
        }
        .build()
        .also { component -> component.drawOffsetBody = { follow?.body } }

    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .key(TAG)
        .animator(
            AnimatorBuilder()
                .setKeySupplier { strip.regionName }
                .applyToAnimations { animations ->
                    MechaDragonFxKind.entries.forEach { kind ->
                        kind.strips.forEach { strip ->
                            animations.put(
                                strip.regionName,
                                Animation(regions[strip.regionName], 1, strip.frames, strip.frameDuration, kind.loop)
                            )
                        }
                    }
                }
                .build()
        )
        .build()

    override fun getType() = EntityType.DECORATION

    private fun fadeAlpha(): Float {
        val fadeRatio = MathUtils.clamp((lifeTimer.getRatio() - FADE_START_RATIO) / (1f - FADE_START_RATIO), 0f, 1f)
        return 1f - fadeRatio.stepped(FADE_ALPHA_STEPS)
    }
}
