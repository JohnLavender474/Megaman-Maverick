package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.objects.Properties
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
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyCapsuleWalkGait
import com.megaman.maverick.game.entities.contracts.IHazard
import com.megaman.maverick.game.entities.contracts.IOwnable
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.special.WavyTentacleOfJoints.TentacleState
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getCenter
import kotlin.math.roundToInt

private const val NES_PX = ConstVals.GAME_PX_PER_NES_PX

class WilyCapsuleTentacleScissor(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ISpritesEntity,
    IAnimatedEntity, IDamagerEntity, IHazard, IOwnable<WilyCapsuleTentacle> {

    companion object {
        const val TAG = "WilyCapsuleTentacleScissor"

        private const val SPRITE_WIDTH = 3f
        private const val SPRITE_HEIGHT = 2f
        private const val BODY_WIDTH = 3f
        private const val BODY_HEIGHT = 2f

        // Center fixture: small square covering the pivot
        private const val CENTER_DAMAGER_SIZE = 0.75f

        // Blade fixture: changes size based on state
        private const val CLOSED_BLADE_WIDTH = 0.75f
        private const val CLOSED_BLADE_HEIGHT = 1f
        private const val CHOP_BLADE_WIDTH = 2.5f
        private const val CHOP_BLADE_HEIGHT = 0.75f

        // How far the blade fixture is offset from center along the pointing direction
        private const val BLADE_OFFSET = 0.25f

        private const val CHOP_FRAME_DURATION = 0.05f

        private const val CLOSED_KEY = "closed"
        private const val CHOP_KEY = "chop"

        /** The claw as a foot, turned to its surface: the soles on the bottom row; its ring matches `closed`. */
        private const val PLANT_KEY = "plant"

        /** From the claw's center to the soles of the planted claw. */
        private const val SOLE_REACH = WilyCapsuleWalkGait.PLANT_HEIGHT

        const val DUST = "claw_dust"
        const val SPARK = "claw_spark"

        /** Vertical strips, one frame per row; the dust's floor line is its bottom edge. */
        private const val DUST_FRAMES = 4
        private const val DUST_FRAME_WIDTH = 48
        private const val DUST_FRAME_HEIGHT = 24
        private const val DUST_FRAME_DUR = 0.06f
        private const val SPARK_FRAMES = 3
        private const val SPARK_FRAME_SIZE = 32
        private const val SPARK_FRAME_DUR = 0.05f

        /** The spark sits this far above the floor, where the blade bites in. */
        private const val SPARK_FLOOR_HEIGHT = 0.25f

        /** A stuck claw shakes 1 NES px to each side, one step per this time. */
        private const val SHAKE_STEP_DUR = 0.05f

        private val regions = ObjectMap<String, TextureRegion>()
        private val dustFrames = Array<TextureRegion>()
        private val sparkFrames = Array<TextureRegion>()

        private fun loadFrames(out: Array<TextureRegion>, strip: TextureRegion, count: Int, width: Int, height: Int) {
            for (i in 0 until count) out.add(TextureRegion(strip, 0, i * height, width, height))
        }
    }

    override var owner: WilyCapsuleTentacle? = null

    // Rotation computed in updatables, read by sprites and body
    private var rotation = 0f

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.WILY_FINAL_BOSS.source)
            regions.put(CLOSED_KEY, atlas.findRegion("phase_2/scissors/closed"))
            regions.put(CHOP_KEY, atlas.findRegion("phase_2/scissors/chop"))
            regions.put(PLANT_KEY, atlas.findRegion("phase_2/scissors/plant"))
            loadFrames(
                out = dustFrames,
                strip = atlas.findRegion("phase_2/fx/claw_dust"),
                count = DUST_FRAMES,
                width = DUST_FRAME_WIDTH,
                height = DUST_FRAME_HEIGHT
            )
            loadFrames(
                out = sparkFrames,
                strip = atlas.findRegion("phase_2/fx/claw_spark"),
                count = SPARK_FRAMES,
                width = SPARK_FRAME_SIZE,
                height = SPARK_FRAME_SIZE
            )
        }
        super.init(*params)
        addComponent(defineBodyComponent())
        addComponent(defineUpdatablesComponent())
        addComponent(defineSpritesComponent())
        addComponent(defineAnimationsComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        rotation = 0f

        val center = spawnProps.get(ConstKeys.CENTER, Vector2::class)!!
        body.setCenter(center)
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
    }

    /**
     * The animation of the claw; the blade fixtures are the closed ones for every key but [CHOP_KEY]. A lashing claw
     * stays closed, so its blade box keeps the gap to the next joint wide.
     */
    private fun clawKey(): String {
        val claw = owner
        val state = claw?.getTentacleState()
        return when {
            claw?.planted == true -> PLANT_KEY
            claw?.chomping == true -> CHOP_KEY
            state == null || state == TentacleState.IDLE || state == TentacleState.RETURNING || claw.holding ||
                claw.lashing -> CLOSED_KEY

            else -> CHOP_KEY
        }
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ _ ->
        val prevJoint = owner?.getPenultimateJointPosition(GameObjectPools.fetch(Vector2::class))
        val claw = owner
        if (claw?.planted == true)
            rotation = MathUtils.atan2(claw.plantDirection.x, -claw.plantDirection.y) * MathUtils.radiansToDegrees
        else if (prevJoint != null) {
            val tipPos = body.getCenter()


            val dx = tipPos.x - prevJoint.x
            val dy = tipPos.y - prevJoint.y
            val rawAngle = MathUtils.atan2(dx, -dy) * MathUtils.radiansToDegrees
            // TODO: use Float.roundAngleToStep(45f) here (item 183, branch 183c)
            rotation = (rawAngle / 45f).roundToInt() * 45f
        }
    })

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(BODY_WIDTH * ConstVals.PPM, BODY_HEIGHT * ConstVals.PPM)
        body.drawingColor = Color.GRAY

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        // Center damager: always at body center
        val centerDamagerFixture = Fixture(
            body, FixtureType.DAMAGER,
            GameRectangle().setSize(CENTER_DAMAGER_SIZE * ConstVals.PPM)
        )
        body.addFixture(centerDamagerFixture)
        debugShapes.add { centerDamagerFixture }

        // Center shield: same size and position as center damager
        val centerShieldFixture = Fixture(
            body, FixtureType.SHIELD,
            GameRectangle().setSize(CENTER_DAMAGER_SIZE * ConstVals.PPM)
        )
        body.addFixture(centerShieldFixture)
        debugShapes.add { centerShieldFixture }

        // Blade damager: offset from center based on rotation
        val bladeDamagerFixture = Fixture(
            body, FixtureType.DAMAGER,
            GameRectangle().setSize(CLOSED_BLADE_WIDTH * ConstVals.PPM, CLOSED_BLADE_HEIGHT * ConstVals.PPM)
        )
        body.addFixture(bladeDamagerFixture)
        debugShapes.add { bladeDamagerFixture }

        // Blade shield: same size and position as blade damager
        val bladeShieldFixture = Fixture(
            body, FixtureType.SHIELD,
            GameRectangle().setSize(CLOSED_BLADE_WIDTH * ConstVals.PPM, CLOSED_BLADE_HEIGHT * ConstVals.PPM)
        )
        body.addFixture(bladeShieldFixture)
        debugShapes.add { bladeShieldFixture }

        body.preProcess.put(ConstKeys.DEFAULT) {
            val closed = clawKey() != CHOP_KEY

            val bladeW: Float
            val bladeH: Float
            if (closed) {
                bladeW = CLOSED_BLADE_WIDTH
                bladeH = CLOSED_BLADE_HEIGHT
            } else {
                bladeW = CHOP_BLADE_WIDTH
                bladeH = CHOP_BLADE_HEIGHT
            }

            val bladeSize = bladeW * ConstVals.PPM to bladeH * ConstVals.PPM
            (bladeDamagerFixture.rawShape as GameRectangle).setSize(bladeSize.first, bladeSize.second)
            (bladeShieldFixture.rawShape as GameRectangle).setSize(bladeSize.first, bladeSize.second)

            val rotRad = rotation * MathUtils.degreesToRadians
            val dirX = MathUtils.sin(rotRad)
            val dirY = -MathUtils.cos(rotRad)
            val offsetX = dirX * BLADE_OFFSET * ConstVals.PPM
            val offsetY = dirY * BLADE_OFFSET * ConstVals.PPM
            bladeDamagerFixture.offsetFromBodyAttachment.set(offsetX, offsetY)
            bladeShieldFixture.offsetFromBodyAttachment.set(offsetX, offsetY)
        }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    private fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(
            key = TAG,
            sprite = GameSprite(DrawingPriority(
                section = DrawingSection.PLAYGROUND,
                value = 8
            ))
                .also { it.setSize(SPRITE_WIDTH * ConstVals.PPM, SPRITE_HEIGHT * ConstVals.PPM) }
        )
        .preProcess { _, sprite ->
            sprite.setCenter(body.getCenter())
            sprite.setOriginCenter()
            sprite.rotation = rotation
            if (owner?.stuckInFloor == true) sprite.translateX(shakeOffset())
        }
        .sprite(
            key = DUST,
            sprite = GameSprite(DrawingPriority(
                section = DrawingSection.PLAYGROUND,
                value = 9
            ))
                .also { it.setSize(DUST_FRAME_WIDTH * NES_PX, DUST_FRAME_HEIGHT * NES_PX) }
        )
        .preProcess { _, sprite ->
            val claw = owner
            val frame = if (claw == null) DUST_FRAMES else (claw.floorContactTime / DUST_FRAME_DUR).toInt()
            sprite.hidden = claw == null || !claw.inFloorContact || frame >= DUST_FRAMES
            if (sprite.hidden) return@preProcess
            sprite.setRegion(dustFrames[frame])
            val center = body.getCenter()
            sprite.setOrigin(sprite.width / 2f, 0f)
            if (claw!!.planted) {
                sprite.rotation = rotation
                sprite.setPosition(
                    center.x + claw.plantDirection.x * SOLE_REACH * ConstVals.PPM - sprite.width / 2f,
                    center.y + claw.plantDirection.y * SOLE_REACH * ConstVals.PPM
                )
            } else {
                sprite.rotation = 0f
                sprite.setPosition(center.x - sprite.width / 2f, claw.floorContactY)
            }
        }
        .sprite(
            key = SPARK,
            sprite = GameSprite(DrawingPriority(
                section = DrawingSection.PLAYGROUND,
                value = 9
            ))
                .also { it.setSize(SPARK_FRAME_SIZE * NES_PX, SPARK_FRAME_SIZE * NES_PX) }
        )
        .preProcess { _, sprite ->
            val claw = owner
            sprite.hidden = claw == null || !claw.stuckInFloor
            if (sprite.hidden) return@preProcess
            sprite.setRegion(sparkFrames[(claw!!.floorContactTime / SPARK_FRAME_DUR).toInt() % SPARK_FRAMES])
            sprite.setCenter(body.getCenter().x, claw.floorContactY + SPARK_FLOOR_HEIGHT * ConstVals.PPM)
        }
        .build()

    private fun shakeOffset(): Float {
        val step = (owner!!.floorContactTime / SHAKE_STEP_DUR).toInt()
        return if (step % 2 == 0) NES_PX else -NES_PX
    }

    private fun defineAnimationsComponent(): AnimationsComponent {
        val animator = AnimatorBuilder()
            .setKeySupplier { clawKey() }
            .addAnimation(CLOSED_KEY, Animation(regions[CLOSED_KEY], 1, 1, 1f, false))
            .addAnimation(
                key = CHOP_KEY,
                animation = Animation(
                    region = regions[CHOP_KEY],
                    rows = 4,
                    columns = 1,
                    frameDuration = CHOP_FRAME_DURATION,
                    loop = true
                )
            )
            .addAnimation(
                key = PLANT_KEY,
                animation = Animation(
                    region = regions[PLANT_KEY],
                    rows = 1,
                    columns = 1,
                    frameDuration = 1f,
                    loop = false
                )
            )
            .build()
        val component = AnimationsComponent(this)
        component.putAnimator(TAG, animator)
        return component
    }

    override fun getType() = EntityType.HAZARD
}
