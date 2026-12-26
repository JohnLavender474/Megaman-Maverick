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
         * Per frame with fire, in art px of the frame (x from the left, y rows from the top, rect bounds inclusive):
         * the damage shapes. Measured from `WilySwoopEruption.png` by `measure_eruption_shapes.py` in the branch
         * notes; redo when the art changes. The frames after these are smoke and do no damage.
         */
        private val FIRE_SHAPES = gdxArrayOf(
            gdxArrayOf(rect(8f, 75f, 23f, 79f)),
            gdxArrayOf(rect(13f, 18f, 18f, 68f), circle(16f, 82f, 14f)),
            gdxArrayOf(rect(2f, 7f, 29f, 79f), circle(16f, 7f, 9f)),
            gdxArrayOf(rect(2f, 8f, 29f, 79f), circle(16f, 8f, 9f)),
            gdxArrayOf(rect(2f, 8f, 29f, 79f), circle(16f, 8f, 9f)),
            gdxArrayOf(rect(2f, 8f, 29f, 79f), circle(16f, 8f, 9.5f)),
            gdxArrayOf(rect(2f, 9f, 29f, 79f), circle(16f, 9f, 9f)),
            gdxArrayOf(
                rect(11f, 0f, 27f, 15f), rect(4f, 2f, 9f, 26f), rect(22f, 15f, 27f, 38f), rect(11f, 19f, 20f, 45f),
                rect(4f, 31f, 9f, 48f), rect(22f, 43f, 27f, 64f), rect(4f, 48f, 26f, 79f)
            )
        )

        private const val FRAMES = 11
        private const val CRACK_FRAMES = 2
        private const val CRACK_FRAME_DUR = 0.04f
        private const val FRAME_DUR = 0.08f
        private const val ERUPT_TIME = CRACK_FRAMES * CRACK_FRAME_DUR
        private const val DUR = ERUPT_TIME + (FRAMES - CRACK_FRAMES) * FRAME_DUR

        private const val SHAKE_DUR = 0.4f
        private const val SHAKE_INTERVAL = 0.05f
        private const val SHAKE_X = 0.01f
        private const val SHAKE_Y = 0.02f

        private var region: TextureRegion? = null

        private fun rect(left: Float, top: Float, right: Float, bottom: Float) =
            FireShape(
                isCircle = false,
                a = left,
                b = top,
                c = right,
                d = bottom
            )

        private fun circle(centerX: Float, centerY: Float, radius: Float) =
            FireShape(
                isCircle = true,
                a = centerX,
                b = centerY,
                c = radius,
                d = 0f
            )

        private fun frameAt(time: Float) =
            if (time < ERUPT_TIME) (time / CRACK_FRAME_DUR).toInt()
            else CRACK_FRAMES + ((time - ERUPT_TIME) / FRAME_DUR).toInt()
    }

    /** A rect is (left, top, right, bottom) and a circle is (center x, center y, radius), in art px of the frame. */
    private class FireShape(val isCircle: Boolean, val a: Float, val b: Float, val c: Float, val d: Float)

    override var owner: IGameEntity? = null

    private val timer = Timer(DUR)
    private var shaken = false

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (region == null) region = services.assets.getTextureRegion(
            atlas = TextureAsset.EXPLOSIONS_1.source,
            region = TAG
        )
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
        if (!shaken && timer.time >= ERUPT_TIME) erupt()
        if (timer.isFinished()) destroy()
    })

    private fun erupt() {
        shaken = true
        requestToPlaySound(
            source = SoundAsset.EXPLOSION_2_SOUND,
            loop = false
        )
        services.events.submitEvent(
            Event(
                key = EventType.SHAKE_CAM,
                properties = props(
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
        body.setSize(
            width = SPRITE_WIDTH * ConstVals.PPM,
            height = SPRITE_HEIGHT * ConstVals.PPM
        )
        val debugShapes = Array<() -> IDrawableShape?>()
        var maxRects = 0
        var maxCircles = 0
        for (f in 0 until FIRE_SHAPES.size) {
            val shapes = FIRE_SHAPES[f]
            var circles = 0
            for (s in 0 until shapes.size) if (shapes[s].isCircle) circles++
            maxRects = maxOf(maxRects, shapes.size - circles)
            maxCircles = maxOf(maxCircles, circles)
        }
        val rects = Array<Fixture>()
        val circles = Array<Fixture>()
        for (type in arrayOf(FixtureType.DAMAGER, FixtureType.EXPLOSION)) {
            for (i in 0 until maxRects + maxCircles) {
                val isCircle = i >= maxRects
                val fixture = Fixture(
                    body = body,
                    type = type,
                    rawShape = if (isCircle) GameCircle() else GameRectangle(),
                    attachedToBody = false
                )
                body.addFixture(fixture)
                if (isCircle) circles.add(fixture) else rects.add(fixture)
                if (type == FixtureType.DAMAGER) {
                    fixture.drawingColor = Color.RED
                    debugShapes.add { if (fixture.isActive()) fixture else null }
                }
            }
        }
        body.preProcess.put(ConstKeys.DEFAULT) {
            for (i in 0 until rects.size) rects[i].setActive(false)
            for (i in 0 until circles.size) circles[i].setActive(false)
            val frame = frameAt(timer.time)
            if (frame >= FIRE_SHAPES.size) return@put
            val frameLeft = body.getX()
            val frameTop = body.getY() + FRAME_ART_HEIGHT * ART_PX
            val shapes = FIRE_SHAPES[frame]
            var rectIndex = 0
            var circleIndex = 0
            for (s in 0 until shapes.size) {
                val shape = shapes[s]
                if (shape.isCircle) {
                    for (type in 0 until 2) {
                        val fixture = circles[type * maxCircles + circleIndex]
                        fixture.setActive(true)
                        (fixture.rawShape as GameCircle)
                            .setRadius(shape.c * ART_PX)
                            .setCenter(
                                x = frameLeft + shape.a * ART_PX,
                                y = frameTop - shape.b * ART_PX
                            )
                    }
                    circleIndex++
                } else {
                    for (type in 0 until 2) {
                        val fixture = rects[type * maxRects + rectIndex]
                        fixture.setActive(true)
                        (fixture.rawShape as GameRectangle).set(
                            x = frameLeft + shape.a * ART_PX,
                            y = frameTop - (shape.d + 1f) * ART_PX,
                            width = (shape.c - shape.a + 1f) * ART_PX,
                            height = (shape.d - shape.b + 1f) * ART_PX
                        )
                    }
                    rectIndex++
                }
            }
        }
        addComponent(DrawableShapesComponent(
            debugShapeSuppliers = debugShapes,
            debug = true
        ))
        return BodyComponentCreator.create(this, body)
    }

    private fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite(DrawingPriority(
            section = DrawingSection.PLAYGROUND,
            value = 10
        ))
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
        val animation = Animation(
            region = region!!,
            rows = 1,
            columns = FRAMES,
            durations = durations,
            loop = false
        )
        return AnimationsComponent(
            entity = this,
            animator = Animator(animation)
        )
    }

    override fun getType() = EntityType.EXPLOSION
}
