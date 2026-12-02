package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.animations.IAnimation
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.GameEntity
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.IChildEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.MaverickTextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.IHazard
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getPositionPoint

class ElectrocutieChild(services: MegaServices) : MegaGameEntity(services), IHazard, IDamagerEntity, IBodyEntity,
    ISpritesEntity, IAnimatedEntity, IChildEntity {

    enum class ElectrocutieState {
        MOVE, CHARGE, SHOCK
    }

    companion object {
        const val TAG = "Electrocutie"
        private var moveRegion: TextureRegion? = null
        private var chargeRegion: TextureRegion? = null
        private var shockRegion: TextureRegion? = null
    }

    override var parent: IGameEntity? = null

    private lateinit var direction: Direction
    private val spawn = Vector2()
    private var resetBodyPosition = true

    override fun getType() = EntityType.HAZARD

    override fun init(vararg params: Any) {
        super.init()
        if (moveRegion == null || chargeRegion == null || shockRegion == null) {
            val atlas = services.assets.getTextureAtlas(MaverickTextureAsset.HAZARDS_1.source)
            moveRegion = atlas.findRegion("Electrocutie/Move")
            chargeRegion = atlas.findRegion("Electrocutie/Charge")
            shockRegion = atlas.findRegion("Electrocutie/Shock")
        }
        addComponent(defineBodyComponent())
        addComponent(defineSpritesComponent())
        addComponent(defineAnimationsComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        super.onSpawn(spawnProps)
        parent = spawnProps.get(ConstKeys.PARENT) as GameEntity?
        spawn.set(spawnProps.get(ConstKeys.POSITION, Vector2::class)!!)
        direction = spawnProps.get(ConstKeys.DIRECTION, Direction::class)!!
        resetBodyPosition = true
    }

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)

        val debugShapes = Array<() -> IDrawableShape?>()

        val bodyFixture = Fixture(body, FixtureType.BODY, GameRectangle())
        body.addFixture(bodyFixture)
        bodyFixture.drawingColor = Color.GRAY
        debugShapes.add { bodyFixture}

        val damagerFixture = Fixture(body, FixtureType.DAMAGER, GameRectangle())
        body.addFixture(damagerFixture)
        damagerFixture.drawingColor = Color.RED
        debugShapes.add { damagerFixture}

        val shieldFixture = Fixture(body, FixtureType.SHIELD, GameRectangle())
        body.addFixture(shieldFixture)
        shieldFixture.drawingColor = Color.BLUE
        debugShapes.add { shieldFixture}

        body.preProcess.put(ConstKeys.DEFAULT) {
            val size = if (direction.isVertical()) GameObjectPools.fetch(Vector2::class).set(0.85f * ConstVals.PPM, 0.35f * ConstVals.PPM)
            else GameObjectPools.fetch(Vector2::class).set(0.35f * ConstVals.PPM, 0.85f * ConstVals.PPM)

            body.setSize(size)
            body.forEachFixture { ((it as Fixture).rawShape as GameRectangle).setSize(size) }

            if (resetBodyPosition) {
                when (direction) {
                    Direction.UP -> body.setBottomCenterToPoint(spawn)
                    Direction.DOWN -> body.setTopCenterToPoint(spawn)
                    Direction.LEFT -> body.setCenterRightToPoint(spawn)
                    Direction.RIGHT -> body.setCenterLeftToPoint(spawn)
                }
                resetBodyPosition = false
            }
        }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    private fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite()
        sprite.setSize(1.25f * ConstVals.PPM)
        val spritesComponent = SpritesComponent(sprite)
        spritesComponent.drawOffsetBody = { parent?.let { (it as Electrocutie).body } }
        spritesComponent.putPreProcess { _, _ ->
            sprite.setOriginCenter()
            sprite.rotation = direction.rotation

            val position = when (direction) {
                Direction.UP -> Position.BOTTOM_CENTER
                Direction.DOWN -> Position.TOP_CENTER
                Direction.LEFT -> Position.CENTER_RIGHT
                Direction.RIGHT -> Position.CENTER_LEFT
            }
            val bodyPosition = body.getPositionPoint(position)
            sprite.setCenter(bodyPosition)

            val offset = when (direction) {
                Direction.UP -> GameObjectPools.fetch(Vector2::class).set(0f, 0.15f * ConstVals.PPM)
                Direction.DOWN -> GameObjectPools.fetch(Vector2::class).set(0f, -0.15f * ConstVals.PPM)
                Direction.LEFT -> GameObjectPools.fetch(Vector2::class).set(-0.15f * ConstVals.PPM, 0f)
                Direction.RIGHT -> GameObjectPools.fetch(Vector2::class).set(0.15f * ConstVals.PPM, 0f)
            }
            sprite.translate(offset.x, offset.y)
        }
        return spritesComponent
    }

    private fun defineAnimationsComponent(): AnimationsComponent {
        val keySupplier: (String?) -> String? = { (parent as Electrocutie).currentState.name }
        val animations = objectMapOf<String, IAnimation>(
            ElectrocutieState.MOVE.name pairTo Animation(moveRegion!!),
            ElectrocutieState.CHARGE.name pairTo Animation(chargeRegion!!, 1, 2, 0.1f, true),
            ElectrocutieState.SHOCK.name pairTo Animation(shockRegion!!)
        )
        val animator = Animator(keySupplier, animations)
        return AnimationsComponent(this, animator)
    }

}
