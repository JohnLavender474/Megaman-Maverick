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
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.objects.Properties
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
        private const val DAMAGE_WIDTH = 1.5f
        private const val DAMAGE_HEIGHT = 4.1875f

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
        body.setSize(DAMAGE_WIDTH * ConstVals.PPM, DAMAGE_HEIGHT * ConstVals.PPM)

        val debugShapes = Array<() -> IDrawableShape?>()

        val explosionFixture = Fixture(body, FixtureType.EXPLOSION, GameRectangle(body))
        body.addFixture(explosionFixture)

        val damagerFixture = Fixture(body, FixtureType.DAMAGER, GameRectangle(body))
        damagerFixture.drawingColor = Color.RED
        body.addFixture(damagerFixture)
        debugShapes.add { if (damagerFixture.isActive()) damagerFixture else null }

        body.preProcess.put(ConstKeys.DEFAULT) {
            val active = timer.time >= ACTIVE_START && timer.time < ACTIVE_END
            explosionFixture.setActive(active)
            damagerFixture.setActive(active)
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
