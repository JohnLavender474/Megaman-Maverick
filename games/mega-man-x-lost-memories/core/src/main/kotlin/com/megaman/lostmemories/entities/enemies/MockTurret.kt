package com.megaman.lostmemories.entities.enemies

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.animations.IAnimation
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.interfaces.IDirectional
import com.maverick.game.engine.common.interfaces.IFaceable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setPosition
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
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
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.contracts.overlapsGameCamera
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.projectiles.Bullet
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getPositionPoint
import com.megaman.maverick.game.utils.misc.DirectionPositionMapper
import com.megaman.maverick.game.world.body.*

class MockTurret(services: MegaServices) : AbstractEnemy(services, size = Size.MEDIUM), IAnimatedEntity,
    IFaceable, IDirectional {

    companion object {
        const val TAG = "MockTurret"
        private const val REST_DUR = 1.5f
        private const val SHOOT_DUR = 0.75f
        private const val FIRE_TIME = 0.25f
        private const val BULLET_SPEED = 8f
        private val regions = ObjectMap<String, TextureRegion>()
    }

    private enum class MockTurretState { REST, SHOOT }

    override lateinit var facing: Facing
    override lateinit var direction: Direction

    private lateinit var state: MockTurretState
    private val restTimer = Timer(REST_DUR)
    private val shootTimer = Timer(SHOOT_DUR)
    private var fired = false

    override fun init(vararg params: Any) {
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.ENEMIES_1.source)
            // TODO: temporary art reused from Enemies1/PopupCanon/Down (item 185)
            regions.put("rest", atlas.findRegion("PopupCanon/Down"))
            // TODO: temporary art reused from Enemies1/PopupCanon/Up (item 185)
            regions.put("shoot", atlas.findRegion("PopupCanon/Up"))
        }
        super.init()
        addComponent(defineAnimationsComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        super.onSpawn(spawnProps)
        direction =
            Direction.valueOf(spawnProps.getOrDefault(ConstKeys.DIRECTION, ConstKeys.UP, String::class).uppercase())
        val position = DirectionPositionMapper.getInvertedPosition(direction)
        val bounds = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!
        body.positionOnPoint(bounds.getPositionPoint(position), position)
        state = MockTurretState.REST
        restTimer.reset()
        shootTimer.reset()
        fired = false
        faceTarget()
    }

    private fun faceTarget() {
        facing = if (targetPlayer.body.getCenter().x < body.getCenter().x) Facing.LEFT else Facing.RIGHT
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta ->
            faceTarget()
            when (state) {
                MockTurretState.REST -> {
                    restTimer.update(delta)
                    if (restTimer.isFinished() && overlapsGameCamera()) {
                        state = MockTurretState.SHOOT
                        shootTimer.reset()
                        fired = false
                    }
                }

                MockTurretState.SHOOT -> {
                    shootTimer.update(delta)
                    if (!fired && shootTimer.time >= FIRE_TIME) {
                        fireBullet()
                        fired = true
                    }
                    if (shootTimer.isFinished()) {
                        state = MockTurretState.REST
                        restTimer.reset()
                    }
                }
            }
        }
    }

    private fun fireBullet() {
        val spawn = body.getCenter()
        val trajectory = GameObjectPools.fetch(Vector2::class)
            .set(targetPlayer.body.getCenter())
            .sub(spawn)
            .nor()
            .scl(BULLET_SPEED * ConstVals.PPM * movementScalar)
        val bullet = MegaEntityFactory.fetch(Bullet::class)!!
        bullet.spawn(
            props(
                ConstKeys.OWNER pairTo this,
                ConstKeys.POSITION pairTo spawn,
                ConstKeys.TRAJECTORY pairTo trajectory
            )
        )
        requestToPlaySound(SoundAsset.ENEMY_BULLET_SOUND, loop = false)
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(ConstVals.PPM.toFloat())

        val bodyFixture = Fixture(body, FixtureType.BODY, GameRectangle(body))
        body.addFixture(bodyFixture)

        return BodyComponentCreator.create(
            this, body, BodyFixtureDef.of(FixtureType.DAMAGER, FixtureType.DAMAGEABLE)
        )
    }

    override fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite()
        sprite.setSize(2f * ConstVals.PPM)
        val spritesComponent = SpritesComponent(sprite)
        spritesComponent.putPreProcess { _, _ ->
            sprite.setOriginCenter()
            sprite.rotation = direction.rotation
            val position = DirectionPositionMapper.getPosition(direction).opposite()
            sprite.setPosition(body.getPositionPoint(position), position)
            when (direction) {
                Direction.UP, Direction.DOWN -> sprite.setFlip(isFacing(Facing.RIGHT), false)
                Direction.LEFT, Direction.RIGHT -> sprite.setFlip(false, isFacing(Facing.RIGHT))
            }
            sprite.hidden = damageBlink
        }
        return spritesComponent
    }

    private fun defineAnimationsComponent(): AnimationsComponent {
        val keySupplier: (String?) -> String? = { if (state == MockTurretState.SHOOT) "shoot" else "rest" }
        val animations = objectMapOf<String, IAnimation>(
            "rest" pairTo Animation(regions["rest"]),
            "shoot" pairTo Animation(regions["shoot"])
        )
        return AnimationsComponent(this, Animator(keySupplier, animations))
    }
}
