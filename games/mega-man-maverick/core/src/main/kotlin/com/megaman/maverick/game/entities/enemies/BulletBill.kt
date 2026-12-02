package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.ProcessState
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.interfaces.IFaceable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.shapes.IGameShape2D
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.damage.IDamageableEntity
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.*
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.MaverickSoundAsset
import com.megaman.maverick.game.assets.MaverickTextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.contracts.IProjectileEntity
import com.megaman.maverick.game.entities.megaman.constants.MegamanValues
import com.megaman.maverick.game.entities.state.mapObjectId
import com.megaman.maverick.game.entities.utils.DrawableShapesComponentBuilder
import com.megaman.maverick.game.players.asPlayer
import com.megaman.maverick.game.world.body.*

class BulletBill(services: MegaServices) : AbstractEnemy(services), IProjectileEntity, IFaceable {

    companion object {
        const val TAG = "BulletBill"
        private const val SPEED = 8f
        private const val CULL_TIME = 0.5f
        private const val KNOCKABILITY_DELAY = 0.1f
        private var region: TextureRegion? = null
    }

    override lateinit var facing: Facing
    override var owner: IGameEntity? = null

    private var knockedToDeath = false
    private val collisionIdsToIgnore = ObjectSet<Int>()
    private val knockabilityDelayTimer = Timer(KNOCKABILITY_DELAY)

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (region == null) region = services.assets.getTextureRegion(MaverickTextureAsset.SMB3_ENEMIES.source, "${TAG}/missile")
        super.init()
    }

    override fun onSpawn(spawnProps: Properties) {
        spawnProps.put(ConstKeys.CULL_TIME, CULL_TIME)
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        val position = spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
        body.setCenter(position)

        facing = spawnProps.get(ConstKeys.FACING, Facing::class)!!

        owner = spawnProps.get(ConstKeys.OWNER, IGameEntity::class)!!

        val collisionIdsToIgnore = spawnProps.get(ConstKeys.IGNORE) as Array<Int>
        this.collisionIdsToIgnore.addAll(collisionIdsToIgnore)

        knockedToDeath = false
        knockabilityDelayTimer.reset()
    }

    override fun onHealthDepleted() {
        GameLogger.debug(TAG, "onHealthDepleted()")
        super.onHealthDepleted()
        spawnFloatingPoints()
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        collisionIdsToIgnore.clear()
    }

    override fun onDamageInflictedTo(damageable: IDamageableEntity) = explodeAndDie()

    override fun hitBlock(blockFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) {
        if (knockedToDeath) return

        val block = blockFixture.getEntity()
        val id = block.mapObjectId
        if (id == null || !collisionIdsToIgnore.contains(id)) explodeAndDie()
    }

    override fun canDamage(damageable: IDamageableEntity) =
        !knockedToDeath &&
            super<AbstractEnemy>.canDamage(damageable) &&
            super<IProjectileEntity>.canDamage(damageable)

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta -> knockabilityDelayTimer.update(delta) }
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(ConstVals.PPM.toFloat())
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false

        val drawableShapesComponentBuilder = DrawableShapesComponentBuilder()
        drawableShapesComponentBuilder.addDebug { body.getBounds() }

        val headFixture =
            Fixture(body, FixtureType.HEAD, GameRectangle().setSize(ConstVals.PPM.toFloat(), 0.1f * ConstVals.PPM))
        headFixture.offsetFromBodyAttachment.y = body.getHeight() / 2f
        headFixture.setReceiver(Receivers.HIT_BY_FEET, ProcessState.BEGIN) { feet, _ ->
            val player = feet.getEntity().asPlayer
            if (!knockedToDeath &&
                player != null &&
                knockabilityDelayTimer.isFinished() &&
                player.body.physics.velocity.y <= 0f
            ) {
                knockedToDeath = true

                spawnWhackForOverlap(headFixture.getShape(), feet.getShape())
                spawnFloatingPoints()

                // TODO: every player bounces with Mega Man's jump velocity; a bounce for each character is for the
                //  second playable character (item 081)
                player.body.physics.velocity.y = MegamanValues.JUMP_VEL * ConstVals.PPM / 2f
                services.audio.playSound(MaverickSoundAsset.SWIM_SOUND, false)
            }
        }
        body.addFixture(headFixture)
        headFixture.drawingColor = Color.ORANGE
        drawableShapesComponentBuilder.addDebug { headFixture }

        body.preProcess.put(ConstKeys.DAMAGER) {
            val damager = body.fixtures.get(FixtureType.DAMAGER).first()
            damager.setActive(!knockedToDeath)
        }

        body.preProcess.put(ConstKeys.MOVEMENT) {
            val velocityX = if (knockedToDeath) 0f else SPEED * facing.value * ConstVals.PPM
            body.physics.velocity.x = velocityX

            val velocityY = if (knockedToDeath) -SPEED * ConstVals.PPM else 0f
            body.physics.velocity.y = velocityY
        }

        addComponent(drawableShapesComponentBuilder.build())

        return BodyComponentCreator.create(
            this,
            body,
            BodyFixtureDef.of(FixtureType.BODY, FixtureType.DAMAGER, FixtureType.PROJECTILE, FixtureType.SHIELD)
        )
    }

    override fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(TAG, GameSprite(region!!).also { it.setSize(2f * ConstVals.PPM) })
        .preProcess { _, sprite ->
            sprite.setCenter(body.getCenter())
            sprite.setFlip(isFacing(Facing.RIGHT), false)
        }
        .build()

    override fun getType() = EntityType.ENEMY
}
