package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.extensions.orderedMapOf
import com.maverick.game.engine.common.interfaces.IDirectional
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.animations.AnimationDef
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.contracts.IFreezableEntity
import com.megaman.maverick.game.entities.contracts.IFreezerEntity
import com.megaman.maverick.game.entities.utils.FreezableEntityHandler
import com.megaman.maverick.game.entities.utils.SpriteSkin
import com.megaman.maverick.game.world.body.*

class Wanaan(services: MegaServices) : AbstractEnemy(services, size = Size.MEDIUM), IAnimatedEntity, IFreezableEntity,
    IDirectional {

    companion object {
        const val TAG = "Wanaan"
        private val SKINS = objectSetOf(SpriteSkin.DEFAULT, SpriteSkin.WILY, SpriteSkin.LAB)
        private const val GRAVITY = 22.5f
        private const val FROZEN = "frozen"
        private val animDefs =
            orderedMapOf(FROZEN pairTo AnimationDef(), "chomp" pairTo AnimationDef(2, 1, 0.1f, true))
        private val regions = ObjectMap<String, TextureRegion>()

        private fun regionName(skin: SpriteSkin, key: String) =
            if (key == FROZEN) SpriteSkin.DEFAULT.regionName(TAG, key) else skin.regionName(TAG, key)

        private fun animationKey(skin: SpriteSkin, key: String) =
            if (key == FROZEN) key else skin.regionName(TAG, key)

        private val CHOMP_KEYS = SpriteSkin.entries.map {
            animationKey(
                skin = it,
                key = "chomp"
            )
        }.toTypedArray()
    }

    override var direction: Direction
        get() = body.direction
        set(value) {
            body.direction = value
        }

    override var frozen: Boolean
        get() = freezeHandler.isFrozen()
        set(value) {
            freezeHandler.setFrozen(value)
        }

    private val freezeHandler = FreezableEntityHandler(this)

    val comingDown: Boolean
        get() {
            val velocity = body.physics.velocity
            return when (direction) {
                Direction.UP -> velocity.y < 0f
                Direction.DOWN -> velocity.y > 0f
                Direction.LEFT -> velocity.x > 0f
                Direction.RIGHT -> velocity.x < 0f
            }
        }

    var goingUpward = false

    private var skin = SpriteSkin.DEFAULT

    val cullPoint: Vector2
        get() = body.getCenter()

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.ENEMIES_2.source)
            SKINS.forEach { skin ->
                animDefs.keys().forEach { key ->
                    regions.put(animationKey(skin, key), atlas.findRegion(regionName(skin, key)))
                }
            }
        }
        super.init()
        addComponent(defineAnimationsComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        skin = SpriteSkin.of(TAG, spawnProps, SKINS)

        val spawn = spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
        body.setBottomCenterToPoint(spawn)

        val gravityOn = spawnProps.getOrDefault(ConstKeys.GRAVITY_ON, false, Boolean::class)
        body.physics.gravityOn = gravityOn

        direction = spawnProps.get(ConstKeys.DIRECTION, Direction::class)!!

        frozen = false
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        frozen = false
    }
    
    override fun canBeDamagedBy(damager: IDamagerEntity) = false

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta -> freezeHandler.update(delta) }
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(ConstVals.PPM.toFloat())
        body.physics.applyFrictionY = false

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        val bodyFixture = Fixture(body, FixtureType.BODY, GameRectangle(body))
        bodyFixture.setReceiver(Receivers.HIT_BY_PROJECTILE) { projectile ->
            if (!frozen && projectile is IFreezerEntity) {
                frozen = true
                projectile.shatterAndDie()
            }
        }
        body.addFixture(bodyFixture)

        val headFixture =
            Fixture(body, FixtureType.HEAD, GameRectangle().setSize(0.75f * ConstVals.PPM, 0.1f * ConstVals.PPM))
        headFixture.offsetFromBodyAttachment.y = body.getHeight() / 2f
        body.addFixture(headFixture)
        headFixture.drawingColor = Color.YELLOW
        debugShapes.add { headFixture }

        body.preProcess.put(ConstKeys.DEFAULT) {
            val velocity = body.physics.velocity

            val gravity = body.physics.gravity

            if (frozen) {
                velocity.setZero()
                gravity.setZero()
                return@put
            }

            if (body.isSensing(BodySense.HEAD_TOUCHING_BLOCK)) when (direction) {
                Direction.UP -> if (velocity.y > 0f) velocity.y = 0f
                Direction.DOWN -> if (velocity.y < 0f) velocity.y = 0f
                Direction.RIGHT -> if (velocity.x > 0f) velocity.x = 0f
                Direction.LEFT -> if (velocity.x < 0f) velocity.x = 0f
            }

            when (direction) {
                Direction.UP -> gravity.y = -GRAVITY * ConstVals.PPM
                Direction.DOWN -> gravity.y = GRAVITY * ConstVals.PPM
                Direction.RIGHT -> gravity.x = -GRAVITY * ConstVals.PPM
                Direction.LEFT -> gravity.x = GRAVITY * ConstVals.PPM
            }
        }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body, BodyFixtureDef.of(FixtureType.SHIELD, FixtureType.DAMAGER))
    }

    override fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(
            TAG, GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, -2))
                .also { sprite -> sprite.setSize(2f * ConstVals.PPM) }
        )
        .preProcess { _, sprite ->
            sprite.hidden = damageBlink
            sprite.setCenter(body.getCenter())
            sprite.setFlip(false, if (frozen) !goingUpward else comingDown)
            sprite.setOriginCenter()
            when (direction) {
                Direction.UP -> sprite.rotation = 0f
                Direction.DOWN -> sprite.rotation = 180f
                Direction.LEFT -> sprite.rotation = 90f
                Direction.RIGHT -> sprite.rotation = 270f
            }
        }
        .build()

    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .key(TAG)
        .animator(
            AnimatorBuilder()
                .setKeySupplier { if (frozen) FROZEN else CHOMP_KEYS[skin.ordinal] }
                .applyToAnimations { animations ->
                    SKINS.forEach { skin ->
                        animDefs.forEach { entry ->
                            val key = animationKey(skin, entry.key)
                            val (rows, columns, durations, loop) = entry.value
                            animations.put(key, Animation(regions[key], rows, columns, durations, loop))
                        }
                    }
                }
                .build()
        )
        .build()

    fun explodeAndDie() {
        GameLogger.debug(TAG, "explodeAndDie()")
        explode()
        destroy()
    }
}
