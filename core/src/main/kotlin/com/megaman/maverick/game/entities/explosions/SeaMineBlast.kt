package com.megaman.maverick.game.entities.explosions

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.audio.AudioComponent
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.damage.IDamageableEntity
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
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
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.IHazard
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.contracts.overlapsGameCamera
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getCenter
import kotlin.math.min

/**
 * It is not `IOwnable` on purpose: `AbstractEnemy.canBeDamagedBy` refuses a damager that a non-player owns, and this
 * blast must hurt enemies.
 */
class SeaMineBlast(services: MegaServices) : MegaGameEntity(services), IHazard, IBodyEntity, ISpritesEntity,
    IAnimatedEntity, IAudioEntity, IDamagerEntity {

    companion object {
        const val TAG = "SeaMineBlast"

        private const val ICE_RADIUS = 2.5f
        private const val SPRITE_SIZE = 5f
        private const val FRAMES = 7
        private const val FRAME_DURATION = 0.06f

        /** One radius per drawn frame, up to the reach of its fireballs. No damage after the last one: the fire breaks up. */
        private val DAMAGE_RADII = gdxArrayOf(0.65f, 1.3f, 1.7f, 2f, 2f)

        private var region: TextureRegion? = null
    }

    private val durationTimer = Timer(FRAMES * FRAME_DURATION)
    private val damageTimer = Timer(DAMAGE_RADII.size * FRAME_DURATION)
    private val damageArea = GameCircle()
    private val alreadyHit = ObjectSet<IDamageableEntity>()

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (region == null) region = services.assets.getTextureRegion(TextureAsset.EXPLOSIONS_1.source, TAG)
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
        body.setCenter(spawnProps.get(ConstKeys.POSITION, Vector2::class)!!)
        body.forEachFixture { fixture -> fixture.setActive(true) }
        durationTimer.reset()
        damageTimer.reset()
        setDamageRadius(0)
        alreadyHit.clear()
        if (overlapsGameCamera()) requestToPlaySound(SoundAsset.BLAST_2_SOUND, false)
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        alreadyHit.clear()
    }

    override fun canDamage(damageable: IDamageableEntity) = !alreadyHit.contains(damageable)

    override fun onDamageInflictedTo(damageable: IDamageableEntity) {
        alreadyHit.add(damageable)
    }

    private fun setDamageRadius(frame: Int) {
        damageArea.setRadius(DAMAGE_RADII[frame] * ConstVals.PPM)
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        damageTimer.update(delta)
        setDamageRadius(min((damageTimer.time / FRAME_DURATION).toInt(), DAMAGE_RADII.size - 1))
        if (damageTimer.isJustFinished()) body.forEachFixture { fixture -> fixture.setActive(false) }
        durationTimer.update(delta)
        if (durationTimer.isFinished()) destroy()
    })

    private fun defineAnimationsComponent() =
        AnimationsComponent(this, Animator(Animation(region!!, 1, FRAMES, FRAME_DURATION, false)))

    private fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite(DrawingPriority(DrawingSection.FOREGROUND, 10))
        sprite.setSize(SPRITE_SIZE * ConstVals.PPM)
        val component = SpritesComponent(sprite)
        component.putPreProcess { _, _ -> sprite.setCenter(body.getCenter()) }
        return component
    }

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(2f * ICE_RADIUS * ConstVals.PPM)

        val damagerFixture = Fixture(body, FixtureType.DAMAGER, damageArea)
        body.addFixture(damagerFixture)

        val explosionFixture = Fixture(body, FixtureType.EXPLOSION, GameCircle().setRadius(ICE_RADIUS * ConstVals.PPM))
        body.addFixture(explosionFixture)

        val debugShapes = gdxArrayOf<() -> IDrawableShape?>({ damagerFixture }, { explosionFixture })
        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    override fun getType() = EntityType.EXPLOSION
}
