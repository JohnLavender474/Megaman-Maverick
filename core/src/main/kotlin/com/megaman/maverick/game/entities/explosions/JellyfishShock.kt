package com.megaman.maverick.game.entities.explosions

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.audio.AudioComponent
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.orderedMapOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.damage.IDamageableEntity
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.contracts.IAudioEntity
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.animations.AnimationDef
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.IHazard
import com.megaman.maverick.game.entities.contracts.IOwnable
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.contracts.overlapsGameCamera
import com.megaman.maverick.game.utils.AnimationUtils
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getCenter

/**
 * With an enemy as [owner] it hurts only players; with no owner it hurts enemies too (`AbstractEnemy.canBeDamagedBy`).
 */
class JellyfishShock(services: MegaServices) : MegaGameEntity(services), IHazard, IBodyEntity, ISpritesEntity,
    IAnimatedEntity, IAudioEntity, IDamagerEntity, IOwnable<IGameEntity> {

    companion object {
        const val TAG = "JellyfishShock"

        private const val SMALL_RADIUS = 1.75f
        private const val BIG_RADIUS = 3f
        private const val START_RADIUS_SCALAR = 0.5f

        // The art draws the ring at the start radius in the first START_FRAMES frames and at the full radius after.
        private const val FRAMES = 8
        private const val START_FRAMES = 2
        private const val FRAME_DURATION = 0.0625f

        private val animDefs = orderedMapOf(
            "small" pairTo AnimationDef(1, FRAMES, FRAME_DURATION, false),
            "big" pairTo AnimationDef(1, FRAMES, FRAME_DURATION, false)
        )
        private val regions = ObjectMap<String, TextureRegion>()
    }

    override var owner: IGameEntity? = null

    var big = false
        private set

    private val radius: Float
        get() = (if (big) BIG_RADIUS else SMALL_RADIUS) * ConstVals.PPM

    private val damageArea = GameCircle()
    private val startRadiusTimer = Timer(START_FRAMES * FRAME_DURATION)
    private val durationTimer = Timer(FRAMES * FRAME_DURATION)
    private val alreadyHit = ObjectSet<IDamageableEntity>()

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.EXPLOSIONS_1.source)
            AnimationUtils.loadRegions(TAG, atlas, animDefs.keys(), regions)
        }
        super.init()
        addComponent(defineSpritesComponent())
        addComponent(defineBodyComponent())
        addComponent(defineAnimationsComponent())
        addComponent(defineUpdatablesComponent())
        addComponent(AudioComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        owner = spawnProps.get(ConstKeys.OWNER, IGameEntity::class)
        big = spawnProps.getOrDefault(ConstKeys.BIG, false, Boolean::class)

        body.setSize(2f * radius)
        body.setCenter(spawnProps.get(ConstKeys.POSITION, Vector2::class)!!)
        damageArea.setRadius(START_RADIUS_SCALAR * radius)
        defaultSprite.setSize(2f * radius)

        startRadiusTimer.reset()
        durationTimer.reset()
        alreadyHit.clear()

        if (overlapsGameCamera()) requestToPlaySound(
            if (big) SoundAsset.JELLYFISH_SHOCK_BIG_SOUND else SoundAsset.JELLYFISH_SHOCK_SOUND, false
        )
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        alreadyHit.clear()
        owner = null
    }

    override fun canDamage(damageable: IDamageableEntity) = !alreadyHit.contains(damageable)

    override fun onDamageInflictedTo(damageable: IDamageableEntity) {
        alreadyHit.add(damageable)
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        startRadiusTimer.update(delta)
        if (startRadiusTimer.isFinished()) damageArea.setRadius(radius)

        durationTimer.update(delta)
        if (durationTimer.isFinished()) destroy()
    })

    private fun defineAnimationsComponent() = AnimationsComponent(
        this,
        AnimatorBuilder()
            .setKeySupplier { if (big) "big" else "small" }
            .applyToAnimations { animations -> AnimationUtils.loadAnimationDefs(animDefs, animations, regions) }
            .build()
    )

    private fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite(DrawingPriority(DrawingSection.FOREGROUND, 10))
        val component = SpritesComponent(sprite)
        component.putPreProcess { _, _ -> sprite.setCenter(body.getCenter()) }
        return component
    }

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)

        val damagerFixture = Fixture(body, FixtureType.DAMAGER, damageArea)
        body.addFixture(damagerFixture)

        addComponent(DrawableShapesComponent(debugShapeSuppliers = gdxArrayOf({ damagerFixture }), debug = true))

        return BodyComponentCreator.create(this, body)
    }

    override fun getType() = EntityType.EXPLOSION
}
