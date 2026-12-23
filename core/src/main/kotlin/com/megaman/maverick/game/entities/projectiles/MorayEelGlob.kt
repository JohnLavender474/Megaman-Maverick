package com.megaman.maverick.game.entities.projectiles

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.orderedMapOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.shapes.IGameShape2D
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.damage.IDamageableEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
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
import com.megaman.maverick.game.animations.AnimationDef
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.contracts.AbstractProjectile
import com.megaman.maverick.game.entities.contracts.IProjectileEntity
import com.megaman.maverick.game.entities.contracts.overlapsGameCamera
import com.megaman.maverick.game.players.asPlayer
import com.megaman.maverick.game.utils.AnimationUtils
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.BodyFixtureDef
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getCenter
import com.megaman.maverick.game.world.body.getEntity

class MorayEelGlob(services: MegaServices) : AbstractProjectile(services, size = Size.SMALL), IAnimatedEntity {

    companion object {
        const val TAG = "MorayEelGlob"

        private const val BODY_SIZE = 0.5f
        private const val FLY_SPRITE_SIZE = 1f
        private const val SPLAT_SPRITE_SIZE = 1.5f

        private const val MAX_DISTANCE = 12f
        private const val SPLAT_DUR = 0.24f

        private const val LIGHT_RADIUS = 1
        private const val RADIANCE = 1.25f

        private const val FLY = "fly"
        private const val SPLAT = "splat"

        private val animDefs = orderedMapOf(
            FLY pairTo AnimationDef(1, 4, 0.08f, true),
            SPLAT pairTo AnimationDef(1, 4, 0.06f, false)
        )
        private val regions = ObjectMap<String, TextureRegion>()
    }

    private var splatting = false
    private var distance = 0f
    private val splatTimer = Timer(SPLAT_DUR)
    private val lightSourceKeys = ObjectSet<Int>()

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.ENEMIES_3.source)
            AnimationUtils.loadRegions(TAG, atlas, animDefs.keys(), regions)
        }
        super.init()
        addComponent(defineUpdatablesComponent())
        addComponent(defineAnimationsComponent())
    }

    /** [ConstKeys.KEYS] is the set of darkness keys that the glob lights, not the comma-separated text of a map. */
    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        body.setCenter(spawnProps.get(ConstKeys.POSITION, Vector2::class)!!)
        body.physics.velocity.set(spawnProps.get(ConstKeys.TRAJECTORY, Vector2::class)!!)
        spawnProps.get(ConstKeys.KEYS, ObjectSet::class)!!.forEach { lightSourceKeys.add(it as Int) }
        body.forEachFixture { it.setActive(true) }
        splatting = false
        distance = 0f
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        lightSourceKeys.clear()
    }

    override fun canDamage(damageable: IDamageableEntity) = !splatting && damageable != owner

    override fun onDamageInflictedTo(damageable: IDamageableEntity) = splat()

    override fun hitBlock(blockFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) = splat()

    override fun hitShield(shieldFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) {
        if (shieldFixture.getEntity() != owner) splat()
    }

    override fun hitProjectile(projectileFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) {
        val projectile = projectileFixture.getEntity() as IProjectileEntity
        if (projectile.owner.asPlayer != null) splat()
    }

    private fun splat() {
        if (splatting) return
        GameLogger.debug(TAG, "splat()")
        splatting = true
        splatTimer.reset()
        body.physics.velocity.setZero()
        body.forEachFixture { it.setActive(false) }
        if (overlapsGameCamera()) requestToPlaySound(SoundAsset.MORAY_EEL_GLOB_SPLAT_SOUND, false)
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        if (splatting) {
            splatTimer.update(delta)
            if (splatTimer.isFinished()) destroy()
        } else {
            distance += body.physics.velocity.len() * delta
            if (distance >= MAX_DISTANCE * ConstVals.PPM) splat()
        }
        services.lights.add(
            keys = lightSourceKeys,
            center = body.getCenter(),
            radius = LIGHT_RADIUS * ConstVals.PPM,
            radiance = RADIANCE
        )
    })

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(BODY_SIZE * ConstVals.PPM)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false

        addComponent(DrawableShapesComponent(debugShapeSuppliers = gdxArrayOf({ body.getBounds() }), debug = true))

        return BodyComponentCreator.create(
            this,
            body,
            BodyFixtureDef.of(FixtureType.BODY, FixtureType.PROJECTILE, FixtureType.DAMAGER)
        )
    }

    override fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 5))
        val component = SpritesComponent(sprite)
        component.putPreProcess { _, _ ->
            sprite.setSize((if (splatting) SPLAT_SPRITE_SIZE else FLY_SPRITE_SIZE) * ConstVals.PPM)
            sprite.setCenter(body.getCenter())
        }
        return component
    }

    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .animator(
            AnimatorBuilder()
                .setKeySupplier { if (splatting) SPLAT else FLY }
                .applyToAnimations { animations -> AnimationUtils.loadAnimationDefs(animDefs, animations, regions) }
                .build()
        )
        .build()
}
