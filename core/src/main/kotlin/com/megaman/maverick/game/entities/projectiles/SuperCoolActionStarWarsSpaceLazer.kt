package com.megaman.maverick.game.entities.projectiles

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.extensions.putAll
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.shapes.IGameShape2D
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.damage.IDamageableEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.IFixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.contracts.AbstractProjectile
import com.megaman.maverick.game.entities.utils.SpriteSkin
import com.megaman.maverick.game.world.body.*

class SuperCoolActionStarWarsSpaceLazer(services: MegaServices) : AbstractProjectile(services), IAnimatedEntity {

    companion object {
        const val TAG = "SuperCoolActionStarWarsSpaceLazer"
        private val SKINS = objectSetOf(SpriteSkin.DEFAULT, SpriteSkin.LAB)
        private const val BURST_DUR = 0.2f
        private val regions = ObjectMap<String, TextureRegion>()
        private val LAZER_KEYS = SpriteSkin.entries.map {
            it.regionName(
                tag = TAG,
                key = "lazer"
            )
        }.toTypedArray()
        private val BURST_KEYS = SpriteSkin.entries.map {
            it.regionName(
                tag = TAG,
                key = "burst"
            )
        }.toTypedArray()
    }

    private var burst = false
    private var skin = SpriteSkin.DEFAULT
    private val burstTimer = Timer(BURST_DUR)

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")

        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.PROJECTILES_2.source)
            SKINS.forEach { skin ->
                gdxArrayOf("lazer", "burst").forEach { key ->
                    val name = skin.regionName(TAG, key)
                    regions.put(name, atlas.findRegion(name))
                }
            }
        }

        super.init()

        addComponent(defineUpdatablesComponent())
        addComponent(defineAnimationsComponent())
    }

    override val straightCourse: Vector2?
        get() = body.physics.velocity

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")

        super.onSpawn(spawnProps)

        skin = SpriteSkin.of(TAG, spawnProps, SKINS)

        val center = spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
        body.setCenter(center)

        val trajectory = spawnProps.get(ConstKeys.TRAJECTORY, Vector2::class)!!
        body.physics.velocity.set(trajectory)

        burst = false
        burstTimer.reset()
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")

        super.onDestroy()
    }

    override fun onDamageInflictedTo(damageable: IDamageableEntity) {
        burst = true
    }

    override fun hitBlock(blockFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) {
        burst = true
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        if (burst) {
            burstTimer.update(delta)
            if (burstTimer.isFinished()) destroy()
        }
    })

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(0.25f * ConstVals.PPM, 0.1f * ConstVals.PPM)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        body.preProcess.put(ConstKeys.BURST) { if (burst) body.physics.velocity.setZero() }

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body, BodyFixtureDef.of(FixtureType.PROJECTILE, FixtureType.DAMAGER))
    }

    override fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(TAG, GameSprite().also { sprite -> sprite.setSize(0.75f * ConstVals.PPM) })
        .preProcess { _, sprite ->
            sprite.setOriginCenter()
            sprite.rotation = if (burst) 0f else body.physics.velocity.angleDeg() % 180f

            sprite.setCenter(body.getCenter())
        }
        .build()

    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .key(TAG)
        .animator(
            AnimatorBuilder()
                .setKeySupplier { if (burst) BURST_KEYS[skin.ordinal] else LAZER_KEYS[skin.ordinal] }
                .applyToAnimations { animations ->
                    SKINS.forEach { skin ->
                        val lazer = LAZER_KEYS[skin.ordinal]
                        val burst = BURST_KEYS[skin.ordinal]
                        animations.putAll(
                            lazer pairTo Animation(regions[lazer], 2, 1, 0.1f, true),
                            burst pairTo Animation(regions[burst], 3, 1, 0.05f, false)
                        )
                    }
                }
                .build()
        )
        .build()
}
