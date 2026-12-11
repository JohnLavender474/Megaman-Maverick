package com.megaman.maverick.game.entities.explosions

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.audio.AudioComponent
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.IGameEntity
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
import com.megaman.maverick.game.entities.contracts.IOwnable
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getCenter

class WilySwoopEruption(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ISpritesEntity, IAnimatedEntity,
    IAudioEntity, IDamagerEntity, IOwnable<IGameEntity> {

    companion object {
        const val TAG = "WilySwoopEruption"

        private const val SPRITE_WIDTH = 2f
        private const val SPRITE_HEIGHT = 5f

        private const val ART_PX = 2f
        private const val FRAME_ART_HEIGHT = 80

        /**
         * Per active frame, in art px of the frame (x from the left, rows from the top): the pillar's solid column
         * (left, right inclusive, top row; it reaches the bottom) and the crown circle (center x, center row, radius).
         * Measured from `WilySwoopEruption.png` by script; redo when the art changes.
         */
        private val ACTIVE_SHAPES = gdxArrayOf(
            floatArrayOf(6f, 25f, 7f, 16f, 12f, 10f),
            floatArrayOf(6f, 26f, 8f, 16.5f, 11.5f, 10.5f),
            floatArrayOf(6f, 25f, 8f, 16f, 11f, 10f),
            floatArrayOf(6f, 25f, 8f, 16f, 11f, 10f),
            floatArrayOf(6f, 25f, 9f, 16f, 13f, 10f)
        )

        private const val FRAMES = 11
        private const val CRACK_FRAMES = 2
        private const val CRACK_FRAME_DUR = 0.04f
        private const val FRAME_DUR = 0.08f
        private const val ACTIVE_FRAMES = 5
        private const val ACTIVE_START = CRACK_FRAMES * CRACK_FRAME_DUR
        private const val ACTIVE_END = ACTIVE_START + ACTIVE_FRAMES * FRAME_DUR
        private const val DUR = ACTIVE_START + (FRAMES - CRACK_FRAMES) * FRAME_DUR

        private const val SHAKE_DUR = 0.4f
        private const val SHAKE_INTERVAL = 0.05f
        private const val SHAKE_X = 0.01f
        private const val SHAKE_Y = 0.02f

        private var region: TextureRegion? = null
    }

    override var owner: IGameEntity? = null

    private val timer = Timer(DUR)
    private var shaken = false

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (region == null) region = services.assets.getTextureRegion(TextureAsset.EXPLOSIONS_1.source, TAG)
        super.init()
        addComponent(AudioComponent())
        addComponent(defineBodyComponent())
        addComponent(defineSpritesComponent())
        addComponent(defineAnimationsComponent())
        addComponent(defineUpdatablesComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        owner = spawnProps.get(ConstKeys.OWNER) as IGameEntity?

        val groundPoint = spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
        body.setBottomCenterToPoint(groundPoint)

        timer.reset()
        shaken = false
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        owner = null
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        timer.update(delta)
        if (!shaken && timer.time >= ACTIVE_START) erupt()
        if (timer.isFinished()) destroy()
    })

    private fun erupt() {
        shaken = true
        requestToPlaySound(SoundAsset.EXPLOSION_2_SOUND, false)
        services.events.submitEvent(
            Event(
                EventType.SHAKE_CAM, props(
                    ConstKeys.DURATION pairTo SHAKE_DUR,
                    ConstKeys.INTERVAL pairTo SHAKE_INTERVAL,
                    ConstKeys.X pairTo SHAKE_X * ConstVals.PPM,
                    ConstKeys.Y pairTo SHAKE_Y * ConstVals.PPM
                )
            )
        )
    }

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(SPRITE_WIDTH * ConstVals.PPM, SPRITE_HEIGHT * ConstVals.PPM)

        val debugShapes = Array<() -> IDrawableShape?>()

        val columns = Array<Fixture>()
        val crowns = Array<Fixture>()
        for (type in arrayOf(FixtureType.DAMAGER, FixtureType.EXPLOSION)) {
            val column = Fixture(body, type, GameRectangle(), attachedToBody = false)
            val crown = Fixture(body, type, GameCircle(), attachedToBody = false)
            body.addFixture(column)
            body.addFixture(crown)
            columns.add(column)
            crowns.add(crown)
            if (type == FixtureType.DAMAGER) {
                column.drawingColor = Color.RED
                crown.drawingColor = Color.RED
                debugShapes.add { if (column.isActive()) column else null }
                debugShapes.add { if (crown.isActive()) crown else null }
            }
        }

        body.preProcess.put(ConstKeys.DEFAULT) {
            val active = timer.time >= ACTIVE_START && timer.time < ACTIVE_END
            for (i in 0 until columns.size) {
                columns[i].setActive(active)
                crowns[i].setActive(active)
            }
            if (!active) return@put

            val frame = ((timer.time - ACTIVE_START) / FRAME_DUR).toInt().coerceIn(0, ACTIVE_FRAMES - 1)
            val shape = ACTIVE_SHAPES[frame]
            val frameLeft = body.getX()
            val frameTop = body.getY() + FRAME_ART_HEIGHT * ART_PX
            for (i in 0 until columns.size) {
                (columns[i].rawShape as GameRectangle).set(
                    frameLeft + shape[0] * ART_PX,
                    body.getY(),
                    (shape[1] - shape[0] + 1f) * ART_PX,
                    (FRAME_ART_HEIGHT - shape[2]) * ART_PX
                )
                (crowns[i].rawShape as GameCircle)
                    .setRadius(shape[5] * ART_PX)
                    .setCenter(frameLeft + shape[3] * ART_PX, frameTop - shape[4] * ART_PX)
            }
        }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    private fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 10))
        sprite.setSize(SPRITE_WIDTH * ConstVals.PPM, SPRITE_HEIGHT * ConstVals.PPM)
        val component = SpritesComponent(sprite)
        component.putPreProcess { _, _ ->
            val center = body.getCenter()
            sprite.setPosition(center.x - sprite.width / 2f, body.getY())
        }
        return component
    }

    private fun defineAnimationsComponent(): AnimationsComponent {
        val durations = Array<Float>()
        for (i in 0 until FRAMES) durations.add(if (i < CRACK_FRAMES) CRACK_FRAME_DUR else FRAME_DUR)
        val animation = Animation(region!!, 1, FRAMES, durations, false)
        return AnimationsComponent(this, Animator(animation))
    }

    override fun getType() = EntityType.EXPLOSION
}
