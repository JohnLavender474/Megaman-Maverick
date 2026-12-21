package com.megaman.maverick.game.entities.contracts

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.audio.AudioComponent
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.interfaces.ISizable
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.IGameShape2D
import com.maverick.game.engine.components.IGameComponent
import com.maverick.game.engine.cullables.CullableOnEvent
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.damage.IDamageableEntity
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.entities.contracts.IAudioEntity
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.IFixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.explosions.Explosion
import com.megaman.maverick.game.entities.utils.getGameCameraCullingLogic
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.world.body.getCenter

const val PROJECTILE_DEFAULT_CULL_TIME = 0.05f

interface IProjectileEntity : IMegaGameEntity, IBodyEntity, IAudioEntity, ICullableEntity, IOwnable<IGameEntity>,
    IDamagerEntity, ISizable {

    val explodesOnDeathFixture: Boolean
        get() = false

    /**
     * For a shot in straight flight, the vector that it reads its velocity from, so that a change to it turns the shot.
     * Null for a projectile that nothing turns, such as a lobbed one.
     */
    // TODO: only some shots override this, and in play only bullets and charged shots are seen to turn on a `LilyPad`;
    //  review each projectile (moon scythes, needles, axes and others) for how a bouncer or the lily bloom should treat it
    val straightCourse: Vector2?
        get() = null

    override fun getType() = EntityType.PROJECTILE

    fun defineProjectileComponents(outOfBoundsCullTime: Float = PROJECTILE_DEFAULT_CULL_TIME): Array<IGameComponent> {
        val components = Array<IGameComponent>()
        components.add(AudioComponent())
        components.add(
            CullablesComponent(
                objectMapOf(
                    ConstKeys.CULL_EVENTS pairTo getCullOnEventsCullable(),
                    ConstKeys.CULL_OUT_OF_BOUNDS pairTo getCullOnOutOfGameCam(outOfBoundsCullTime)
                )
            )
        )
        return components
    }

    fun removeCullOnEventCullable() = removeCullable(ConstKeys.CULL_EVENTS)

    fun getCullOnEventsCullable(): CullableOnEvent {
        val cullEvents =
            objectSetOf<Any>(EventType.LEVEL_RESET, EventType.BEGIN_ROOM_TRANS, EventType.GATE_INIT_OPENING)
        return CullableOnEvent({ cullEvents.contains(it.key) }, cullEvents)
    }

    fun removeCullOnOutOfGameCam() = removeCullable(ConstKeys.CULL_OUT_OF_BOUNDS)

    fun getCullOnOutOfGameCam(outOfBoundsCullTime: Float = PROJECTILE_DEFAULT_CULL_TIME) =
        getGameCameraCullingLogic(this, outOfBoundsCullTime)

    override fun canDamage(damageable: IDamageableEntity) = damageable != owner

    fun explodeAndDie(vararg params: Any?) {
        destroy()

        val explosion = MegaEntityFactory.fetch(Explosion::class)!!
        val props = props(
            ConstKeys.OWNER pairTo this,
            ConstKeys.POSITION pairTo body.getCenter()
        )
        explosion.spawn(props)

        requestToPlaySound(SoundAsset.EXPLOSION_2_SOUND, false)
    }

    fun hitBody(bodyFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) {}

    fun hitBlock(blockFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) {}

    /** False when the contact with [shieldFixture] is part of a shield hit that already called [hitShield]. */
    fun startsShieldHit(shieldFixture: IFixture, thisShape: IGameShape2D) = true

    fun hitShield(shieldFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) {}

    fun hitWater(waterFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) {}

    fun hitSand(sandFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) {}

    fun hitProjectile(projectileFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) {}

    fun hitExplosion(explosionFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) {}

    fun defineBodyComponent(): BodyComponent

    fun defineSpritesComponent(): SpritesComponent
}
