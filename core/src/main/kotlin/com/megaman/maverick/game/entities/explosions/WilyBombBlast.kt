package com.megaman.maverick.game.entities.explosions

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.OrderedMap
import com.maverick.game.engine.audio.AudioComponent
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.common.interfaces.UpdateFunction
import com.maverick.game.engine.entities.IGameEntity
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
import com.megaman.maverick.game.entities.utils.BlockCutout
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType

class WilyBombBlast(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ISpritesEntity,
    IAudioEntity, IDamagerEntity, IOwnable<IGameEntity> {

    companion object {
        const val TAG = "WilyBombBlast"

        private const val RADIUS = 3f

        private const val FRAMES = 8
        private const val ACTIVE_FRAMES = 5
        private const val FRAME_DUR = 0.075f
        private const val ACTIVE_DUR = ACTIVE_FRAMES * FRAME_DUR
        private const val DUR = FRAMES * FRAME_DUR

        private const val ART_PX = 2
        private const val FRAME_ART_SIZE = 96
        private const val MAX_PIECES = 16

        private val frames = Array<TextureRegion>()
    }

    override var owner: IGameEntity? = null

    private val timer = Timer(DUR)
    private val cutout = BlockCutout(
        levelState = services.levelState,
        artPx = ART_PX
    )
    private val bounds = GameRectangle()

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (frames.isEmpty) {
            val strip = services.assets.getTextureRegion(
                atlas = TextureAsset.EXPLOSIONS_1.source,
                region = TAG
            )
            for (i in 0 until FRAMES)
                frames.add(TextureRegion(strip, i * FRAME_ART_SIZE, 0, FRAME_ART_SIZE, FRAME_ART_SIZE))
        }
        super.init()
        addComponent(AudioComponent())
        addComponent(defineBodyComponent())
        addComponent(defineSpritesComponent())
        addComponent(defineUpdatablesComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        owner = spawnProps.get(ConstKeys.OWNER) as IGameEntity?
        val groundPoint = spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
        body.setCenter(groundPoint)
        timer.reset()
        requestToPlaySound(
            source = SoundAsset.WILY_BOMB_BLAST_SOUND,
            loop = false
        )
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        owner = null
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        timer.update(delta)
        if (timer.isFinished()) destroy()
    })

    /**
     * The damage circle is the art circle: its fire fills the whole radius in the [ACTIVE_FRAMES] frames. The parts the
     * cutout leaves out lie inside blocks, where nothing can be hit, so the circle needs no cut. Blocks do not shield
     * the blast: on a thin platform the art and the damage both reach the far side of it (see [BlockCutout]).
     */
    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(2f * RADIUS * ConstVals.PPM)
        val debugShapes = Array<() -> IDrawableShape?>()
        val explosionFixture = Fixture(
            body = body,
            type = FixtureType.EXPLOSION,
            rawShape = GameCircle().setRadius(RADIUS * ConstVals.PPM)
        )
        body.addFixture(explosionFixture)
        val damagerFixture = Fixture(
            body = body,
            type = FixtureType.DAMAGER,
            rawShape = GameCircle().setRadius(RADIUS * ConstVals.PPM)
        )
        damagerFixture.drawingColor = Color.RED
        body.addFixture(damagerFixture)
        debugShapes.add { if (damagerFixture.isActive()) damagerFixture else null }
        body.preProcess.put(ConstKeys.DEFAULT) {
            val active = timer.time < ACTIVE_DUR
            explosionFixture.setActive(active)
            damagerFixture.setActive(active)
        }
        addComponent(DrawableShapesComponent(
            debugShapeSuppliers = debugShapes,
            debug = true
        ))
        return BodyComponentCreator.create(this, body)
    }

    /**
     * The blast is a full circle around the ground point; [cutout] leaves out the parts inside blocks, so on a narrow
     * platform the lower half shows only past its edges. Piece sprite 0 updates the cutout for all of them.
     */
    private fun defineSpritesComponent(): SpritesComponent {
        val sprites = OrderedMap<Any, GameSprite>()
        val preProcessFuncs = OrderedMap<Any, UpdateFunction<GameSprite>>()
        for (i in 0 until MAX_PIECES) {
            val sprite = GameSprite(DrawingPriority(
                section = DrawingSection.PLAYGROUND,
                value = 10
            ))
            val region = TextureRegion()
            sprites.put(i, sprite)
            preProcessFuncs.put(i) { _, _ ->
                if (i == 0) {
                    cutout.update(body.getBounds(bounds))
                    if (cutout.pieces.size > MAX_PIECES)
                        GameLogger.error(TAG, "more than $MAX_PIECES pieces: ${cutout.pieces.size}")
                }
                placePiece(
                    sprite = sprite,
                    region = region,
                    index = i
                )
            }
        }
        return SpritesComponent(
            sprites = sprites,
            preProcessFuncs = preProcessFuncs
        )
    }

    private fun placePiece(sprite: GameSprite, region: TextureRegion, index: Int) {
        sprite.hidden = index >= cutout.pieces.size
        if (sprite.hidden) return

        val piece = cutout.pieces[index]
        val frame = frames[(timer.time / FRAME_DUR).toInt().coerceAtMost(FRAMES - 1)]
        region.setRegion(frame, piece.column, FRAME_ART_SIZE - piece.row - piece.rows, piece.columns, piece.rows)
        sprite.setRegion(region)
        sprite.setSize(piece.columns * ART_PX.toFloat(), piece.rows * ART_PX.toFloat())
        sprite.setPosition(body.getX() + piece.column * ART_PX, body.getY() + piece.row * ART_PX)
    }

    override fun getType() = EntityType.EXPLOSION
}
