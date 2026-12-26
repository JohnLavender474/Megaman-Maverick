package com.megaman.maverick.game.entities.projectiles

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.shapes.IGameShape2D
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setPosition
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.maverick.game.engine.world.body.IFixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.contracts.AbstractProjectile
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getPositionPoint
import kotlin.math.abs

open class ReactorShockwave(services: MegaServices) : AbstractProjectile(services) {

    companion object {
        const val TAG = "ReactorShockwave"
        const val BODY_WIDTH = 1.5f
        const val BODY_HEIGHT = 2f
        private const val LEFT_WALL_ROTATION = 270f
        private const val RIGHT_WALL_ROTATION = 90f
        private const val WALL_SENSOR_SIZE = 0.5f
        private const val SPRITE_SIZE = 3f
        private const val FRAME_DUR = 0.05f
        const val DISSIPATE_FRAMES = 6
        private const val DISSIPATE_FRAME_DUR = 0.05f
        private var region: TextureRegion? = null
        private var dissipateRegion: TextureRegion? = null
    }

    /** True on a wall. */
    protected var climbing = false

    /** On a wall: the wave runs down it. */
    protected var descending = false
    protected var dissipating = false
        private set
    protected var movingRight = false
    protected var wallOnRight = false
    protected lateinit var wave: Animation
        private set
    protected lateinit var dissipate: Animation
        private set
    protected lateinit var wallSensor: Fixture
        private set
    protected lateinit var damagerFixture: Fixture
        private set

    override fun init(vararg params: Any) {
        wave = Animation(
            region = waveRegion(),
            rows = 1,
            columns = 8,
            frameDuration = FRAME_DUR,
            loop = true
        )
        dissipate = Animation(
            region = dissipateRegion(),
            rows = 1,
            columns = DISSIPATE_FRAMES,
            frameDuration = DISSIPATE_FRAME_DUR,
            loop = false
        )
        super.init()
        addComponent(UpdatablesComponent(update@{ delta ->
            if (dissipating) {
                dissipate.update(delta)
                if (dissipate.isFinished()) destroy()
                return@update
            }
            updateWave(delta)
        }))
    }

    protected open fun waveRegion() = region
        ?: services.assets.getTextureRegion(
            atlas = TextureAsset.PROJECTILES_1.source,
            region = "$TAG/wave"
        ).also { region = it }

    protected open fun dissipateRegion() = dissipateRegion
        ?: services.assets.getTextureRegion(
            atlas = TextureAsset.PROJECTILES_1.source,
            region = "$TAG/dissipate"
        )
            .also { dissipateRegion = it }

    /** Runs each frame until the wave dissipates. */
    protected open fun updateWave(delta: Float) {
        wave.update(delta)
        if (climbing && hasClimbedOutOfRoom()) startDissipating()
    }

    protected open fun shownAnimation() = if (dissipating) dissipate else wave

    override fun onSpawn(spawnProps: Properties) {
        super.onSpawn(spawnProps)
        climbing = false
        descending = false
        dissipating = false
        wallOnRight = false
        damagerFixture.setActive(true)
        wallSensor.setActive(true)
        setBodySize(BODY_WIDTH, BODY_HEIGHT)
        body.setBottomCenterToPoint(spawnProps.get(ConstKeys.POSITION, Vector2::class)!!)
        body.physics.velocity.set(spawnProps.get(ConstKeys.TRAJECTORY, Vector2::class)!!)
        movingRight = body.physics.velocity.x > 0f
        wave.reset()
        dissipate.reset()
    }

    override fun hitBlock(blockFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) {
        if (dissipating) return
        if (climbing) {
            startDissipating()
            return
        }

        val movingRight = body.physics.velocity.x > 0f
        val blockAhead =
            if (movingRight) otherShape.getX() >= body.getX() else otherShape.getMaxX() <= body.getMaxX()
        val blockReachesFloor = otherShape.getY() <= body.getY() + body.getHeight() / 2f
        if (!blockAhead || !blockReachesFloor) return

        startClimbing(movingRight, if (movingRight) otherShape.getX() else otherShape.getMaxX())
    }

    private fun startClimbing(wallOnRight: Boolean, wallFaceX: Float) {
        val speed = abs(body.physics.velocity.x)
        val bottom = body.getY()
        climbing = true
        this.wallOnRight = wallOnRight
        setBodySize(BODY_HEIGHT, BODY_WIDTH)
        if (wallOnRight) body.setMaxX(wallFaceX) else body.setX(wallFaceX)
        body.setY(bottom)
        body.physics.velocity.set(0f, speed)
    }

    protected fun startDissipating() {
        dissipating = true
        body.physics.velocity.setZero()
        damagerFixture.setActive(false)
        wallSensor.setActive(false)
    }

    protected fun setBodySize(width: Float, height: Float) {
        body.setSize(width * ConstVals.PPM, height * ConstVals.PPM)
        (damagerFixture.rawShape as GameRectangle).setSize(width * ConstVals.PPM, height * ConstVals.PPM)
        wallSensor.offsetFromBodyAttachment.y = (height - WALL_SENSOR_SIZE) * ConstVals.PPM / 2f
    }

    private fun hasClimbedOutOfRoom(): Boolean {
        val room = services.levelState.currentRoom ?: return false
        return body.getY() >= room.rectangle.y + room.rectangle.height
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(BODY_WIDTH * ConstVals.PPM, BODY_HEIGHT * ConstVals.PPM)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        wallSensor = Fixture(body, FixtureType.PROJECTILE, GameRectangle().setSize(WALL_SENSOR_SIZE * ConstVals.PPM))
        wallSensor.offsetFromBodyAttachment.y = (BODY_HEIGHT - WALL_SENSOR_SIZE) * ConstVals.PPM / 2f
        body.addFixture(wallSensor)
        debugShapes.add { wallSensor }

        damagerFixture = Fixture(
            body, FixtureType.DAMAGER, GameRectangle().setSize(BODY_WIDTH * ConstVals.PPM, BODY_HEIGHT * ConstVals.PPM)
        )
        body.addFixture(damagerFixture)
        debugShapes.add { damagerFixture }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    override fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 5))
        sprite.setSize(SPRITE_SIZE * ConstVals.PPM)
        val component = SpritesComponent(sprite)
        component.putPreProcess { _, _ ->
            sprite.setRegion(shownAnimation().getCurrentRegion())
            sprite.setOriginCenter()
            val halfSprite = SPRITE_SIZE * ConstVals.PPM / 2f
            val centerY = body.getY() + body.getHeight() / 2f
            when {
                !climbing -> {
                    sprite.rotation = 0f
                    sprite.setPosition(body.getPositionPoint(Position.BOTTOM_CENTER), Position.BOTTOM_CENTER)
                    sprite.setFlip(movingRight, false)
                }

                wallOnRight -> {
                    sprite.rotation = RIGHT_WALL_ROTATION
                    sprite.setCenter(body.getMaxX() - halfSprite, centerY)
                    sprite.setFlip(!descending, false)
                }

                else -> {
                    sprite.rotation = LEFT_WALL_ROTATION
                    sprite.setCenter(body.getX() + halfSprite, centerY)
                    sprite.setFlip(descending, false)
                }
            }
        }
        return component
    }
}
