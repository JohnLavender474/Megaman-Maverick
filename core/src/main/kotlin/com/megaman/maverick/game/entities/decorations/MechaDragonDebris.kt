package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.stepped
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.state.addLavaSink
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.getCenter

class MechaDragonDebrisSpec(
    val key: String,
    val cellSize: Int,
    val artX: Float,
    val artY: Float,
    val artWidth: Int,
    val artHeight: Int,
    val velocityX: Float,
    val velocityY: Float,
    val spinCellsPerSecond: Float
) {

    val restCell = if (artWidth >= artHeight) 0 else 1
    val restWidth = maxOf(artWidth, artHeight) * GAME_PX_PER_ART_PX
    val restHeight = minOf(artWidth, artHeight) * GAME_PX_PER_ART_PX

    companion object {
        const val CELLS = 4
        const val GAME_PX_PER_ART_PX = 2f

        val ALL = gdxArrayOf(
            MechaDragonDebrisSpec("head", 48, 61.5f, 30.5f, 41, 37, -5f, 13f, 5f),
            MechaDragonDebrisSpec("shard", 16, 59f, 42f, 8, 12, -8f, 16f, 9f),
            MechaDragonDebrisSpec("wing", 48, 34.5f, 49.5f, 47, 39, -9f, 10f, 4f),
            MechaDragonDebrisSpec("wing_far", 24, 58f, 55.5f, 24, 21, -2f, 17f, 6f),
            MechaDragonDebrisSpec("neck", 48, 46.5f, 73f, 15, 42, -6f, 8f, 6f),
            MechaDragonDebrisSpec("arm", 56, 91f, 60.5f, 54, 41, 8f, 12f, 5f),
            MechaDragonDebrisSpec("torso", 64, 74f, 94.5f, 60, 43, 2f, 7f, 3f),
            MechaDragonDebrisSpec("thigh", 32, 84.5f, 101.5f, 21, 25, 5f, 14f, 7f),
            MechaDragonDebrisSpec("leg_near", 32, 84f, 122.5f, 14, 27, 3f, 9f, 7f),
            MechaDragonDebrisSpec("leg_far", 48, 98f, 113f, 14, 42, 10f, 8f, 6f)
        )
    }
}

class MechaDragonDebris(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ISpritesEntity {

    companion object {
        const val TAG = "MechaDragonDebris"

        private const val GRAVITY = -30f
        private const val RESTITUTION = 0.4f
        private const val RESTITUTION_FADE = 0.5f
        private const val GROUND_FRICTION_X = 0.6f
        private const val REST_SPEED = 2.5f
        private const val PUSH_EPSILON = 0.01f
        private const val LIFE = 5f
        private const val FADE_DUR = 0.5f
        private const val FADE_ALPHA_STEPS = 5

        private val frames = ObjectMap<String, Array<TextureRegion>>()
    }

    private lateinit var spec: MechaDragonDebrisSpec
    private var mirrored = false
    private var time = 0f
    private var stepStartY = 0f
    private var restitution = RESTITUTION
    private var resting = false

    override fun getType() = EntityType.DECORATION

    override fun init(vararg params: Any) {
        if (frames.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.MECHA_DRAGON_2.source)
            for (index in 0 until MechaDragonDebrisSpec.ALL.size) {
                val spec = MechaDragonDebrisSpec.ALL[index]
                val region = atlas.findRegion("$TAG/${spec.key}")
                    ?: throw IllegalStateException("$TAG: missing region $TAG/${spec.key}")
                val cells = Array<TextureRegion>()
                for (i in 0 until MechaDragonDebrisSpec.CELLS) cells.add(
                    TextureRegion(region, i * spec.cellSize, 0, spec.cellSize, spec.cellSize)
                )
                frames.put(spec.key, cells)
            }
        }
        super.init()
        addComponent(defineUpdatablesComponent())
        addComponent(defineBodyComponent())
        addComponent(defineSpritesComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        super.onSpawn(spawnProps)
        spec = MechaDragonDebrisSpec.ALL[spawnProps.get(ConstKeys.INDEX, Int::class)!!]
        mirrored = spawnProps.get(ConstKeys.FLIP, Boolean::class)!!
        time = 0f
        restitution = RESTITUTION
        resting = false
        body.setSize(spec.restWidth, spec.restHeight)
        body.setCenter(spawnProps.get(ConstKeys.POSITION, Vector2::class)!!)
        body.physics.velocity.set(spawnProps.get(ConstKeys.TRAJECTORY, Vector2::class)!!)
        body.physics.gravity.set(0f, GRAVITY * ConstVals.PPM)
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        time += delta
        if (time >= LIFE) destroy()
    })

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.DYNAMIC)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        body.preProcess.put(ConstKeys.DEFAULT) { stepStartY = body.getY() }
        body.postProcess.put(ConstKeys.DEFAULT) { bounceOrRestOnGround() }
        addLavaSink(body)
        return BodyComponentCreator.create(this, body)
    }

    private fun bounceOrRestOnGround() {
        if (resting) return
        val velocity = body.physics.velocity
        val unpushedY = stepStartY + velocity.y * services.settings.performance.fixedStep
        if (velocity.y >= 0f || body.getY() - unpushedY <= PUSH_EPSILON) return

        val bounceSpeed = -velocity.y * restitution
        if (bounceSpeed < REST_SPEED * ConstVals.PPM) {
            resting = true
            velocity.setZero()
            body.physics.gravity.setZero()
            return
        }
        velocity.y = bounceSpeed
        velocity.x *= GROUND_FRICTION_X
        restitution *= RESTITUTION_FADE
    }

    private fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 3))
        val component = SpritesComponent(sprite)
        component.putPreProcess { _, _ ->
            val cells = frames[spec.key]
            val cell = if (resting) spec.restCell else (time * spec.spinCellsPerSecond).toInt() % cells.size
            sprite.setRegion(cells[cell])
            sprite.setSize(spec.cellSize * MechaDragonDebrisSpec.GAME_PX_PER_ART_PX)
            sprite.setCenter(body.getCenter())
            sprite.setFlip(mirrored, false)
            val fadeRatio = MathUtils.clamp((time - (LIFE - FADE_DUR)) / FADE_DUR, 0f, 1f)
            sprite.setAlpha(1f - fadeRatio.stepped(FADE_ALPHA_STEPS))
        }
        return component
    }
}
