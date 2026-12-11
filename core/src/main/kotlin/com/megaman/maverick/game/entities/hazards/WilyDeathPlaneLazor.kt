package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.OrderedMap
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.interfaces.IActivatable
import com.maverick.game.engine.common.interfaces.UpdateFunction
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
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
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss
import com.megaman.maverick.game.entities.contracts.IHazard
import com.megaman.maverick.game.entities.contracts.IOwnable
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.utils.OwnedArray
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getCenter

class WilyDeathPlaneLazor(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ISpritesEntity,
    IHazard, IDamagerEntity, IOwnable<WilyFinalBoss>, IActivatable {

    companion object {
        const val TAG = "WilyDeathPlaneLazor"

        private const val ART_PX = 2

        private const val BEAM_FRAME_ART_WIDTH = 32
        private const val BEAM_FRAME_ART_HEIGHT = 16
        private const val BEAM_FRAME_DUR = 0.05f

        private const val IMPACT_FRAME_ART_WIDTH = 64
        private const val IMPACT_FRAME_ART_HEIGHT = 32

        private const val DAMAGER_WIDTH = 1f
        private const val MAX_LENGTH = 12f

        private val beamFrames = Array<TextureRegion>()
        /** Frame i holds the beam column of beam frame i, so the impact plays on the beam's frame index. */
        private val impactFrames = Array<TextureRegion>()
    }

    override var owner: WilyFinalBoss? = null
    override var on = false

    private val grounds = OwnedArray { GameRectangle() }

    private var beamFrame = 0
    private val beamFrameTimer = Timer(BEAM_FRAME_DUR)

    private var hitsGround = false

    private lateinit var damager: Fixture

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (beamFrames.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.HAZARDS_2.source)
            atlas.findRegion("$TAG/beam")
                .split(BEAM_FRAME_ART_WIDTH, BEAM_FRAME_ART_HEIGHT)[0]
                .forEach { beamFrames.add(it) }
            atlas.findRegion("$TAG/impact")
                .split(IMPACT_FRAME_ART_WIDTH, IMPACT_FRAME_ART_HEIGHT)[0]
                .forEach { impactFrames.add(it) }
        }
        super.init()
        addComponent(defineBodyComponent())
        addComponent(defineSpritesComponent())
        addComponent(defineUpdatablesComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        owner = spawnProps.get(ConstKeys.OWNER, WilyFinalBoss::class)!!

        grounds.clear()
        val groundRects = spawnProps.get(ConstKeys.GROUND) as Array<*>
        for (i in 0 until groundRects.size) grounds.add().set(groundRects[i] as GameRectangle)

        beamFrame = 0
        beamFrameTimer.reset()

        hitsGround = false
        on = false
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        owner = null
    }

    /**
     * Puts the beam's top at ([x], [topY]) and its foot on the top of the highest ground below that holds [x];
     * with no ground there, the beam is [MAX_LENGTH] tiles long.
     */
    fun aim(x: Float, topY: Float) {
        var footY = topY - MAX_LENGTH * ConstVals.PPM
        hitsGround = false
        grounds.forEach { ground ->
            val groundTop = ground.getMaxY()
            if (x < ground.getX() || x > ground.getMaxX() || groundTop > topY || groundTop <= footY) return@forEach
            footY = groundTop
            hitsGround = true
        }
        body.setSize(DAMAGER_WIDTH * ConstVals.PPM, topY - footY)
        body.setTopCenterToPoint(x, topY)
        (damager.rawShape as GameRectangle).setSize(body.getWidth(), body.getHeight())
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        beamFrameTimer.update(delta)
        if (beamFrameTimer.isFinished()) {
            beamFrame = (beamFrame + 1) % beamFrames.size
            beamFrameTimer.reset()
        }
    })

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(DAMAGER_WIDTH * ConstVals.PPM, MAX_LENGTH * ConstVals.PPM)

        damager = Fixture(body, FixtureType.DAMAGER, GameRectangle(body))
        body.addFixture(damager)

        body.preProcess.put(ConstKeys.DEFAULT) { damager.setActive(on) }

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { if (on) damager else null }
        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    private fun defineSpritesComponent(): SpritesComponent {
        val sprites = OrderedMap<Any, GameSprite>()
        val preProcessFuncs = OrderedMap<Any, UpdateFunction<GameSprite>>()

        val segmentHeight = BEAM_FRAME_ART_HEIGHT * ART_PX.toFloat()
        val segments = MathUtils.ceil(MAX_LENGTH * ConstVals.PPM / segmentHeight)
        for (i in 0 until segments) {
            val sprite = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 4))
            val region = TextureRegion()
            sprites.put(i, sprite)

            preProcessFuncs.put(i) { _, _ ->
                val bottom = body.getY() + i * segmentHeight
                val visibleArtRows = ((body.getMaxY() - bottom) / ART_PX).toInt().coerceAtMost(BEAM_FRAME_ART_HEIGHT)
                sprite.hidden = !on || visibleArtRows <= 0
                if (sprite.hidden) return@put

                val frame = beamFrames[beamFrame]
                region.setRegion(
                    frame,
                    0,
                    BEAM_FRAME_ART_HEIGHT - visibleArtRows,
                    BEAM_FRAME_ART_WIDTH,
                    visibleArtRows
                )
                sprite.setRegion(region)
                sprite.setSize(BEAM_FRAME_ART_WIDTH * ART_PX.toFloat(), visibleArtRows * ART_PX.toFloat())
                sprite.setPosition(body.getCenter().x - sprite.width / 2f, bottom)
            }
        }

        val impact = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 5))
        impact.setSize(IMPACT_FRAME_ART_WIDTH * ART_PX.toFloat(), IMPACT_FRAME_ART_HEIGHT * ART_PX.toFloat())
        sprites.put("impact", impact)
        preProcessFuncs.put("impact") { _, _ ->
            impact.hidden = !on || !hitsGround
            impact.setRegion(impactFrames[beamFrame])
            impact.setPosition(body.getCenter().x - impact.width / 2f, body.getY())
        }

        return SpritesComponent(sprites = sprites, preProcessFuncs = preProcessFuncs)
    }

    override fun getType() = EntityType.HAZARD
}
