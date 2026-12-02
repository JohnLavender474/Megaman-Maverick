package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.g2d.TextureRegion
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
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.getCenter

enum class MechaDragonFxKind(
    val regionName: String,
    val frames: Int,
    val frameDuration: Float,
    val loop: Boolean,
    val gravity: Float,
    val life: Float,
    val bounce: Float,
    val fades: Boolean
) {
    STEAM("steam", 4, 0.1f, false, 0f, 0.4f, 0f, true),
    OIL("oil", 2, 0.1f, true, -30f, 1f, 0f, false),
    SMOKE("smoke", 4, 0.08f, false, 0f, 0.32f, 0f, true),
    BOLT("bolt", 4, 0.05f, true, -35f, 1.5f, 0.5f, false),
    SPARK("spark", 3, 0.05f, false, 0f, 0.15f, 0f, false)
}

class MechaDragonFx(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ISpritesEntity,
    IAnimatedEntity {

    companion object {
        const val TAG = "MechaDragonFx"

        private const val GAME_PX_PER_ART_PX = 2f
        private const val BOUNCE_FRICTION_X = 0.8f
        private const val BODY_SIZE = 0.25f
        private const val PUSH_EPSILON = 0.01f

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

    private var stepStartY = 0f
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
        addComponent(defineBodyComponent())
        addComponent(defineUpdatablesComponent())
        addComponent(defineSpritesComponent())
        addComponent(defineAnimationsComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        kind = spawnProps.get(ConstKeys.TYPE, MechaDragonFxKind::class)!!
        body.setCenter(spawnProps.get(ConstKeys.POSITION, Vector2::class)!!)
        body.physics.velocity.set(spawnProps.get(ConstKeys.TRAJECTORY, Vector2::class)!!)
        body.physics.gravity.set(0f, kind.gravity * ConstVals.PPM)
        body.physics.collisionOn = kind.bounce > 0f
        lifeTimer.resetDuration(kind.life)
    }

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.DYNAMIC)
        body.setSize(BODY_SIZE * ConstVals.PPM)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        body.preProcess.put(ConstKeys.DEFAULT) { stepStartY = body.getY() }
        body.postProcess.put(ConstKeys.DEFAULT) {
            val velocity = body.physics.velocity
            val unpushedY = stepStartY + velocity.y * services.settings.performance.fixedStep
            if (body.physics.collisionOn && velocity.y < 0f && body.getY() - unpushedY > PUSH_EPSILON) {
                velocity.y = -velocity.y * kind.bounce
                velocity.x *= BOUNCE_FRICTION_X
            }
        }
        return BodyComponentCreator.create(this, body)
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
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
            sprite.setCenter(body.getCenter())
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
