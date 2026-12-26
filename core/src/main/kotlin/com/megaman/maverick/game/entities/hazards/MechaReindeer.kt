package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.animations.IAnimation
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.interfaces.IFaceable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.damage.IDamageableEntity
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setPosition
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.IHazard
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getPositionPoint

/** `MechaSanta` moves and poses its reindeer in each frame; a reindeer does nothing on its own. */
class MechaReindeer(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ISpritesEntity, IAnimatedEntity,
    IDamagerEntity, IHazard, IFaceable {

    companion object {
        const val TAG = "MechaReindeer"
        const val BODY_WIDTH = 1.75f
        const val BODY_HEIGHT = 1.4f
        private const val SPRITE_SIZE = 3f
        private const val FLIGHT_BARREL_Y = 0.4f
        private val regions = ObjectMap<String, TextureRegion>()
    }

    enum class ReindeerPose(val key: String) {
        AWAY("fly"), FLY("fly"), CHARGE_NOSE("charge_nose"), REAR("rear"), RUN("run")
    }

    override var facing = Facing.RIGHT

    var pose = ReindeerPose.AWAY
        private set
    var dangerous = false
        private set
    var drawingSection = DrawingSection.PLAYGROUND
    private var drawingValue = 0

    private lateinit var damager: Fixture
    private lateinit var shield: Fixture

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.CHRISTMAS_1.source)
            gdxArrayOf("fly", "charge_nose", "run", "rear").forEach { regions.put(it, atlas.findRegion("$TAG/$it")) }
        }
        super.init()
        addComponent(defineBodyComponent())
        addComponent(defineSpritesComponent())
        addComponent(defineAnimationsComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        drawingValue = spawnProps.get(ConstKeys.PRIORITY, Int::class)!!
        drawingSection = DrawingSection.PLAYGROUND
        facing = Facing.RIGHT
        body.physics.velocity.setZero()
        strike(ReindeerPose.AWAY, false)
    }

    /** The shield is up only on the ground: in front of the sled it would take the shots for the boss. */
    fun strike(pose: ReindeerPose, dangerous: Boolean) {
        this.pose = pose
        this.dangerous = dangerous
        val onGround = pose == ReindeerPose.REAR || pose == ReindeerPose.RUN
        damager.offsetFromBodyAttachment.y = if (onGround) 0f else FLIGHT_BARREL_Y * ConstVals.PPM
        shield.setActive(onGround)
    }

    fun place(x: Float, y: Float) {
        body.setBottomCenterToPoint(GameObjectPools.fetch(Vector2::class).set(x, y))
    }

    override fun canDamage(damageable: IDamageableEntity) = dangerous

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(BODY_WIDTH * ConstVals.PPM, BODY_HEIGHT * ConstVals.PPM)
        body.physics.gravityOn = false

        damager = Fixture(
            body = body,
            type = FixtureType.DAMAGER,
            rawShape = GameRectangle().setSize(body.getWidth(), body.getHeight())
        )
        body.addFixture(damager)

        shield = Fixture(
            body = body,
            type = FixtureType.SHIELD,
            rawShape = GameRectangle().setSize(body.getWidth(), body.getHeight())
        )
        shield.putProperty(ConstKeys.DIRECTION, Direction.UP)
        body.addFixture(shield)

        addComponent(DrawableShapesComponent(debugShapeSuppliers = gdxArrayOf({ damager }), debug = true))

        return BodyComponentCreator.create(this, body)
    }

    private fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 0))
        sprite.setSize(SPRITE_SIZE * ConstVals.PPM)
        val component = SpritesComponent(sprite)
        component.putPreProcess { _, _ ->
            sprite.hidden = pose == ReindeerPose.AWAY
            sprite.priority.section = drawingSection
            sprite.priority.value = drawingValue
            sprite.setPosition(body.getPositionPoint(Position.BOTTOM_CENTER), Position.BOTTOM_CENTER)
            sprite.setFlip(isFacing(Facing.LEFT), false)
        }
        return component
    }

    private fun defineAnimationsComponent() = AnimationsComponent(
        this,
        Animator(
            { pose.key },
            objectMapOf<String, IAnimation>(
                "fly" pairTo Animation(regions["fly"]!!, 1, 4, 0.1f, true),
                "charge_nose" pairTo Animation(regions["charge_nose"]!!, 1, 2, 0.08f, true),
                "run" pairTo Animation(regions["run"]!!, 1, 4, 0.06f, true),
                "rear" pairTo Animation(regions["rear"]!!, 1, 2, 0.15f, true)
            )
        )
    )

    override fun getType() = EntityType.HAZARD
}
