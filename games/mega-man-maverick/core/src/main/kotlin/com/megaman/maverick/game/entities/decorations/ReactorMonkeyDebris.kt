package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.MaverickTextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.bosses.ReactorMonkey
import com.megaman.maverick.game.entities.bosses.reactormonkey.ReactorMonkeyDebrisSpec
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.utils.getGameCameraCullingLogic
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.getCenter

class ReactorMonkeyDebris(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ISpritesEntity,
    ICullableEntity {

    companion object {
        const val TAG = "ReactorMonkeyDebris"

        private const val GRAVITY = -30f

        private val frames = ObjectMap<String, Array<TextureRegion>>()
    }

    private lateinit var spec: ReactorMonkeyDebrisSpec
    private var mirrored = false
    private var time = 0f

    override fun getType() = EntityType.DECORATION

    override fun init(vararg params: Any) {
        if (frames.isEmpty) {
            val atlas = services.assets.getTextureAtlas(MaverickTextureAsset.REACTOR_MONKEY_3.source)
            for (index in 0 until ReactorMonkeyDebrisSpec.ALL.size) {
                val spec = ReactorMonkeyDebrisSpec.ALL[index]
                if (frames.containsKey(spec.key)) continue
                val region = atlas.findRegion("${ReactorMonkey.TAG}/${spec.key}")
                    ?: throw IllegalStateException("$TAG: missing region ${ReactorMonkey.TAG}/${spec.key}")
                val cells = Array<TextureRegion>()
                for (i in 0 until spec.cells) cells.add(
                    TextureRegion(region, 0, i * spec.cellSize, spec.cellSize, spec.cellSize)
                )
                frames.put(spec.key, cells)
            }
        }
        super.init()
        addComponent(defineUpdatablesComponent())
        addComponent(defineBodyComponent())
        addComponent(defineSpritesComponent())
        addComponent(defineCullablesComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        super.onSpawn(spawnProps)
        spec = ReactorMonkeyDebrisSpec.ALL[spawnProps.get(ConstKeys.INDEX, Int::class)!!]
        mirrored = spawnProps.get(ConstKeys.FLIP, Boolean::class)!!
        time = 0f
        body.setSize(spec.cellSize * ReactorMonkeyDebrisSpec.ART_PIXEL_TILES * ConstVals.PPM)
        body.setCenter(spawnProps.get(ConstKeys.POSITION, Vector2::class)!!)
        body.physics.velocity.set(spawnProps.get(ConstKeys.TRAJECTORY, Vector2::class)!!)
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta -> time += delta })

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.physics.collisionOn = false
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        body.physics.gravity.y = GRAVITY * ConstVals.PPM
        return BodyComponentCreator.create(this, body)
    }

    private fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 2))
        val component = SpritesComponent(sprite)
        component.putPreProcess { _, _ ->
            val cells = frames[spec.key]
            sprite.setRegion(cells[(time * spec.spinCellsPerSecond).toInt() % cells.size])
            sprite.setSize(spec.cellSize * ReactorMonkeyDebrisSpec.ART_PIXEL_TILES * ConstVals.PPM)
            sprite.setCenter(body.getCenter())
            sprite.setFlip(mirrored, false)
        }
        return component
    }

    private fun defineCullablesComponent() =
        CullablesComponent(objectMapOf(ConstKeys.CULL_OUT_OF_BOUNDS pairTo getGameCameraCullingLogic(this)))
}
