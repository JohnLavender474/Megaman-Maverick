package com.megaman.maverick.game.entities.explosions

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.animations.IAnimation
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.extensions.setToDirection
import com.maverick.game.engine.common.interfaces.IDirectional
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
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
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.IHazard
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getCenter

class BigAssMaverickRobotOrbExplosion(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ISpritesEntity,
    IAnimatedEntity, IDamagerEntity, IHazard, IDirectional {

    companion object {
        const val TAG = "BigAssMaverickRobotOrbExplosion"
        private const val SHOCK_DUR = 0.5f
        private const val DISSIPATE_DUR = 0.3f
        private const val SPRITE_SIZE = 32f
        private const val NES_PIXEL = 2f
        private val PULSE_HOLDS = gdxArrayOf(0.04f, 0.04f, 0.04f, 0.06f, 0.04f, 0.04f, 0.04f, 0.06f, 0.04f, 0.04f, 0.06f)
        private val DISSIPATE_HOLDS = gdxArrayOf(0.04f, 0.04f, 0.04f, 0.04f, 0.04f, 0.04f, 0.06f)
        private var explosionRegion: TextureRegion? = null
        private var dissipateRegion: TextureRegion? = null
    }

    override var direction: Direction
        get() = body.direction
        set(value) {
            body.direction = value
        }

    private val outward = Vector2()
    private var flipX = false
    private val shockTimer = Timer(SHOCK_DUR)
    private val dissipateTimer = Timer(DISSIPATE_DUR)

    override fun getType() = EntityType.EXPLOSION

    override fun init(vararg params: Any) {
        super.init()
        GameLogger.debug(TAG, "init()")
        if (explosionRegion == null || dissipateRegion == null) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.EXPLOSIONS_1.source)
            explosionRegion = atlas.findRegion("$TAG/ElectricPulse")
            dissipateRegion = atlas.findRegion("$TAG/ElectricDissipate")
        }
        addComponent(defineUpdatablesComponent())
        addComponent(defineBodyComponent())
        addComponent(defineSpritesComponent())
        addComponent(defineAnimationsComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        direction = spawnProps.getOrDefault(ConstKeys.DIRECTION, Direction.UP, Direction::class)
        flipX = spawnProps.getOrDefault(ConstKeys.FLIP, false, Boolean::class)
        val base = spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
        val center = outward.setToDirection(direction).scl(body.getHeight() / 2f).add(base)
        body.setCenter(center.x, center.y)
        shockTimer.reset()
        dissipateTimer.reset()
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        shockTimer.update(delta)
        if (shockTimer.isFinished()) {
            dissipateTimer.update(delta)
            if (dissipateTimer.isFinished()) destroy()
        }
    })

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(0.65f * ConstVals.PPM, 1.05f * ConstVals.PPM)
        body.drawingColor = Color.GRAY

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body }

        val damagerFixture = Fixture(
            body, FixtureType.DAMAGER, GameRectangle().setSize(
                0.5f * ConstVals.PPM,
                ConstVals.PPM.toFloat()
            )
        )
        body.addFixture(damagerFixture)
        damagerFixture.drawingColor = Color.RED
        debugShapes.add { damagerFixture }

        body.preProcess.put(ConstKeys.DEFAULT) { damagerFixture.setActive(!shockTimer.isFinished()) }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    private fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 2))
        sprite.setSize(SPRITE_SIZE)
        sprite.setOriginCenter()
        val spritesComponent = SpritesComponent(sprite)
        spritesComponent.putPreProcess { _, _ ->
            outward.setToDirection(direction)
            val center = body.getCenter()
            val surfaceOffset = (SPRITE_SIZE - body.getHeight()) / 2f
            val x = center.x + outward.x * surfaceOffset
            val y = center.y + outward.y * surfaceOffset
            sprite.setCenter(
                MathUtils.round(x / NES_PIXEL) * NES_PIXEL,
                MathUtils.round(y / NES_PIXEL) * NES_PIXEL
            )
            sprite.setFlip(flipX, false)
            sprite.rotation = direction.rotation
        }
        return spritesComponent
    }

    private fun defineAnimationsComponent(): AnimationsComponent {
        val keySupplier: (String?) -> String? = { if (shockTimer.isFinished()) "dissipate" else "pulse" }
        val animations = objectMapOf<String, IAnimation>(
            "dissipate" pairTo Animation(
                region = dissipateRegion!!,
                rows = 1,
                columns = DISSIPATE_HOLDS.size,
                durations = DISSIPATE_HOLDS,
                loop = false
            ),
            "pulse" pairTo Animation(
                region = explosionRegion!!,
                rows = 1,
                columns = PULSE_HOLDS.size,
                durations = PULSE_HOLDS,
                loop = false
            )
        )
        val animator = Animator(keySupplier, animations)
        return AnimationsComponent(this, animator)
    }
}
