package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.audio.AudioComponent
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.enums.ProcessState
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.entities.contracts.IAudioEntity
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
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
import com.megaman.maverick.game.entities.contracts.IOwnable
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.decorations.FallingPiece
import com.megaman.maverick.game.entities.projectiles.Bullet
import com.megaman.maverick.game.entities.utils.getGameCameraCullingLogic
import com.megaman.maverick.game.entities.utils.getStandardEventCullingLogic
import com.megaman.maverick.game.players.asPlayer
import com.megaman.maverick.game.world.body.*

class SpikeTooth(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ICullableEntity, ISpritesEntity,
    IAudioEntity, IDamagerEntity, IHazard, IOwnable<IGameEntity> {

    companion object {
        const val TAG = "SpikeTooth"

        const val WIDTH = 0.25f
        private const val HEIGHT = 0.5f

        private const val GRAVITY = 22.5f
        private val STANDARD_GRAVITY = StandardGravity(
            ground = 0f,
            air = GRAVITY,
            holdsSpeedIntoGround = true
        )
        private val SHARDS = arrayOf("$TAG/shard1", "$TAG/shard2", "$TAG/shard3")

        private var region: TextureRegion? = null
    }

    override var owner: IGameEntity? = null

    override fun init(vararg params: Any) {
        if (region == null) region = services.assets.getTextureRegion(
            atlas = TextureAsset.HAZARDS_1.source,
            region = "$TAG/tooth"
        )
        FallingPiece.load(
            services = services,
            keys = SHARDS,
            asset = TextureAsset.HAZARDS_1
        )
        super.init()
        addComponent(AudioComponent())
        addComponent(defineBodyComponent())
        addComponent(defineSpritesComponent())
        addComponent(defineCullablesComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        super.onSpawn(spawnProps)
        owner = spawnProps.get(ConstKeys.OWNER, IGameEntity::class)
        val spawn = spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
        body.setTopCenterToPoint(spawn)
        val impulse = spawnProps.getOrDefault(ConstKeys.IMPULSE, Vector2.Zero, Vector2::class)
        body.physics.velocity.set(impulse)
    }

    private fun shatter() {
        destroy()
        FallingPiece.throwDebris(
            keys = SHARDS,
            position = body.getCenter(),
            random = services.random
        )
        services.audio.playSound(
            key = SoundAsset.THUMP_SOUND,
            loop = false
        )
    }

    private fun defineCullablesComponent() = CullablesComponent(
        objectMapOf(
            ConstKeys.CULL_OUT_OF_BOUNDS pairTo getGameCameraCullingLogic(this),
            ConstKeys.CULL_EVENTS pairTo getStandardEventCullingLogic(this)
        )
    )

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.DYNAMIC)
        body.setSize(
            width = WIDTH * ConstVals.PPM,
            height = HEIGHT * ConstVals.PPM
        )
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        body.drawingColor = Color.GRAY

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        val bodyFixture = Fixture(body, FixtureType.BODY, GameRectangle(body))
        bodyFixture.setReceiver(Receivers.HIT_BY_BODY) { entity, _ ->
            if (entity is SpikeTooth && entity.body.getY() < body.getY()) shatter()
        }
        // TODO: maybe fewer special weapons break a tooth (ticket #118)
        bodyFixture.setReceiver(Receivers.HIT_BY_PROJECTILE) { projectile ->
            if (projectile.owner.asPlayer != null && projectile !is Bullet) shatter()
        }
        body.addFixture(bodyFixture)

        val shieldFixture = Fixture(
            body = body,
            type = FixtureType.SHIELD,
            rawShape = GameRectangle(body)
        )
        shieldFixture.putProperty(
            key = ConstKeys.PASS_THROUGH,
            p = true
        )
        body.addFixture(shieldFixture)

        val feetFixture = Fixture(
            body = body,
            type = FixtureType.FEET,
            rawShape = GameRectangle().setSize(
                width = 0.2f * ConstVals.PPM,
                height = 0.1f * ConstVals.PPM
            )
        )
        feetFixture.setReceiver(
            key = Receivers.HIT_BY_BLOCK,
            state = ProcessState.BEGIN
        ) { block, _ ->
            body.setY(block.body.getMaxY())
            body.physics.velocity.y = 0f
            requestToPlaySound(SoundAsset.CRASH_BOMBER_SOUND, false)
        }
        feetFixture.bodyAttachmentPosition = Position.BOTTOM_CENTER
        body.addFixture(feetFixture)
        feetFixture.drawingColor = Color.GREEN
        debugShapes.add { feetFixture }

        body.preProcess.put(ConstKeys.GRAVITY, STANDARD_GRAVITY)

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body, BodyFixtureDef.of(FixtureType.DAMAGER))
    }

    private fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(
            TAG, GameSprite(region!!, DrawingPriority(DrawingSection.PLAYGROUND, 15))
                .also { sprite -> sprite.setSize(WIDTH * ConstVals.PPM, HEIGHT * ConstVals.PPM) }
        )
        .preProcess { _, sprite ->
            sprite.setCenter(body.getCenter())
            sprite.setFlip(false, body.isSensing(BodySense.FEET_ON_GROUND))
        }
        .build()

    override fun getType() = EntityType.HAZARD
}
