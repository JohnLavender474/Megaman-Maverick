package com.megaman.maverick.game.entities.projectiles

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.shapes.IGameShape2D
import com.maverick.game.engine.damage.IDamageableEntity
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.points.PointsComponent
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.maverick.game.engine.world.body.IFixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.damage.CountedPlayerAttacks
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistMotion
import com.megaman.maverick.game.entities.contracts.AbstractBoss
import com.megaman.maverick.game.entities.contracts.AbstractProjectile
import com.megaman.maverick.game.entities.contracts.IHealthEntity
import com.megaman.maverick.game.players.rootPlayer
import com.megaman.maverick.game.utils.extensions.loadStrip
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getCenter
import com.megaman.maverick.game.world.body.isAxeShield
import com.megaman.maverick.game.world.body.touchesAxeShieldOf

/**
 * A piece of a [WilyMechBurstOrb]. It flies its [ConstKeys.DURATION], straight along the floor or, with a
 * [ConstKeys.GRAVITY], in an arc that ends on the floor, and fizzles out there, on a wall of the [ConstKeys.ROOM] or on
 * a hit, and on the wooden shield of Mega Man. It passes through blocks, so a fist's top does not stop it. Any attack of a
 * player ends it too, but not one that hit the orb that it was broken out of ([ConstKeys.SOURCE]).
 */
class WilyMechBurstPiece(services: MegaServices) : AbstractProjectile(
    services = services,
    size = Size.SMALL
),
    IHealthEntity, IDamageableEntity {

    companion object {
        const val TAG = "WilyMechBurstPiece"

        /** The drawn radius, in art px. */
        const val RADIUS = 4f
        private const val HIT_RADIUS = 3.5f

        /** How far, in art px, the area that takes hits reaches past the one that hurts. */
        private const val DAMAGEABLE_MARGIN = 2f

        private const val REGION = "phase_3/burst_orb/piece"
        private const val CELL_SIZE = 16
        private const val FLIGHT_FRAMES = 3
        private const val FIZZLE_FRAMES = 3
        private const val FRAME_DUR = 0.05f
        private const val DRAW_VALUE = 9

        private val frames = Array<TextureRegion>()
    }

    override val invincible: Boolean
        get() = fizzling

    private val launch = Vector2()
    private val room = GameRectangle()
    private var gravity = 0f
    private var duration = 0f
    private val attacks = CountedPlayerAttacks()
    private var fizzling = false
    private var stateTime = 0f

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (frames.isEmpty) {
            services.assets.getTextureAtlas(TextureAsset.WILY_FINAL_BOSS.source).loadStrip(
                name = REGION,
                tag = TAG,
                frames = FLIGHT_FRAMES + FIZZLE_FRAMES,
                width = CELL_SIZE,
                height = CELL_SIZE,
                out = frames
            )
        }
        super.init()
        addComponent(UpdatablesComponent({ delta -> update(delta) }))
        addComponent(PointsComponent().also {
            it.putPoints(
                key = ConstKeys.HEALTH,
                value = 1
            )
        })
    }

    /**
     * @param spawnProps [ConstKeys.OWNER] the boss, [ConstKeys.POSITION] the center, [ConstKeys.TRAJECTORY] the launch
     * velocity and [ConstKeys.GRAVITY] the downward acceleration in game px, [ConstKeys.DURATION], [ConstKeys.ROOM],
     * and [ConstKeys.SOURCE] the [CountedPlayerAttacks] of its orb, if a player broke that one.
     */
    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        body.setCenter(spawnProps.get(ConstKeys.POSITION, Vector2::class)!!)
        launch.set(spawnProps.get(ConstKeys.TRAJECTORY, Vector2::class)!!)
        body.physics.velocity.set(launch)
        gravity = spawnProps.get(ConstKeys.GRAVITY, Float::class)!!
        duration = spawnProps.get(ConstKeys.DURATION, Float::class)!!
        attacks.clear()
        spawnProps.get(ConstKeys.SOURCE, CountedPlayerAttacks::class)?.let { attacks.setTo(it) }
        setHealthToMax()
        room.set(spawnProps.get(ConstKeys.ROOM, GameRectangle::class)!!)
        fizzling = false
        stateTime = 0f
    }

    override fun canDamage(damageable: IDamageableEntity) =
        !fizzling && super.canDamage(damageable) && !touchesAxeShieldOf(damageable)

    override fun onDamageInflictedTo(damageable: IDamageableEntity) {
        super.onDamageInflictedTo(damageable)
        fizzle()
    }

    override fun hitShield(shieldFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) {
        if (fizzling || !shieldFixture.isAxeShield()) return
        requestToPlaySound(
            source = SoundAsset.DINK_SOUND,
            loop = false
        )
        fizzle()
    }

    override fun canBeDamagedBy(damager: IDamagerEntity) = !invincible && damager.rootPlayer != null &&
        !attacks.contains(damager) && WilyMechBurstOrb.damageFrom(damager) > 0

    override fun takeDamageFrom(damager: IDamagerEntity): Boolean {
        depleteHealth()
        requestToPlaySound(
            source = SoundAsset.ENEMY_DAMAGE_SOUND,
            loop = false
        )
        fizzle()
        return true
    }

    override fun onBossDefeated(boss: AbstractBoss) = fizzle()

    private fun fizzle() {
        if (fizzling) return
        fizzling = true
        stateTime = 0f
        body.physics.velocity.setZero()
    }

    private fun update(delta: Float) {
        attacks.forgetEnded()
        stateTime += delta
        if (fizzling) {
            if (stateTime >= FIZZLE_FRAMES * FRAME_DUR) destroy()
            return
        }
        val x = WilyMechFistMotion.toArtX(
            room = room,
            gameX = body.getCenter().x
        )
        val atWall = WilyMechFistMotion.isInSideWall(
            x = x,
            radius = RADIUS
        )
        if (atWall || stateTime >= duration || (owner as? WilyFinalBoss)?.defeated == true) {
            fizzle()
            return
        }
        body.physics.velocity.set(launch.x, launch.y - gravity * (stateTime + delta / 2f))
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(2f * HIT_RADIUS * ConstVals.GAME_PX_PER_NES_PX)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        val radius = HIT_RADIUS * ConstVals.GAME_PX_PER_NES_PX
        body.addFixture(Fixture(
            body = body,
            type = FixtureType.PROJECTILE,
            rawShape = GameCircle().setRadius(radius)
        ))
        body.addFixture(Fixture(
            body = body,
            type = FixtureType.DAMAGER,
            rawShape = GameCircle().setRadius(radius)
        ))
        val damageableRadius = (HIT_RADIUS + DAMAGEABLE_MARGIN) * ConstVals.GAME_PX_PER_NES_PX
        body.addFixture(Fixture(
            body = body,
            type = FixtureType.DAMAGEABLE,
            rawShape = GameCircle().setRadius(damageableRadius)
        ))
        addComponent(DrawableShapesComponent(
            debugShapeSuppliers = gdxArrayOf({ body.getBounds() }),
            debug = true
        ))
        return BodyComponentCreator.create(this, body)
    }

    override fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(
            key = TAG,
            sprite = GameSprite(DrawingPriority(
                section = DrawingSection.PLAYGROUND,
                value = DRAW_VALUE
            ))
        )
        .preProcess { _, sprite -> placePiece(sprite) }
        .build()

    private fun placePiece(sprite: GameSprite) {
        val step = (stateTime / FRAME_DUR).toInt()
        sprite.setRegion(
            frames[if (fizzling) FLIGHT_FRAMES + step.coerceAtMost(FIZZLE_FRAMES - 1) else step % FLIGHT_FRAMES]
        )
        val size = CELL_SIZE * ConstVals.GAME_PX_PER_NES_PX
        sprite.setSize(size, size)
        sprite.setCenter(body.getCenter())
    }
}
