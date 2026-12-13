package com.megaman.maverick.game.entities.bosses

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.badlogic.gdx.utils.OrderedSet
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.map
import com.maverick.game.engine.common.extensions.toGdxArray
import com.maverick.game.engine.common.interfaces.IActivatable
import com.maverick.game.engine.common.interfaces.IFaceable
import com.maverick.game.engine.common.objects.IntPair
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
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setPosition
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.IDrawableShapesEntity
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
import com.megaman.maverick.game.entities.bosses.ElecDevilConstants.BODY_SPRITE_FACING_LEFT_OFFSET_X
import com.megaman.maverick.game.entities.bosses.ElecDevilConstants.BODY_SPRITE_FACING_RIGHT_OFFSET_X
import com.megaman.maverick.game.entities.contracts.IHazard
import com.megaman.maverick.game.entities.contracts.IOwnable
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.misc.LightSourceBatch
import com.megaman.maverick.game.utils.misc.LightSourceUtils
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getPositionPoint

class ElecDevilBodyPieces(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ISpritesEntity,
    IAnimatedEntity, IDrawableShapesEntity, IOwnable<ElecDevilBody>, IFaceable, IActivatable, IDamagerEntity, IHazard {

    companion object {
        const val TAG = "ElecDevilBodyPieces"

        private const val BRIGHT_SOURCE_RADIUS = 5
        private const val BRIGHT_SOURCE_RADIANCE = 3f

        private const val DIM_SOURCE_RADIUS = 2
        private const val DIM_SOURCE_RADIANCE = 1.25f

        private const val STAND_BY_ALPHA = 0.5f
        private const val STAND_BY_BLINK_DELAY = 0.1f

        private val colors = gdxArrayOf(ConstKeys.WHITE, ConstKeys.BLUE, ConstKeys.GREEN)
        private val regions = ObjectMap<String, TextureRegion>()
    }

    override var owner: ElecDevilBody? = null
    override lateinit var facing: Facing
    override var on = false

    /** One state per cell, indexed `row * PIECE_COLUMNS + column`; an index that is not a cell stays INACTIVE. */
    private val pieceStates = kotlin.Array(ElecDevilConstants.PIECE_ROWS * ElecDevilConstants.PIECE_COLUMNS) {
        ElecDevilBodyPieceState.INACTIVE
    }

    private val lightSourceKeys = ObjectSet<Int>()
    private val lightSourceBatch = LightSourceBatch(
        owner = this,
        events = services.events
    )
    private val lightSourceSendEventDelay = Timer(ElecDevilConstants.LIGHT_SOURCE_SEND_EVENT_DELAY)

    private val standByBlinkTimer = Timer(STAND_BY_BLINK_DELAY)
    private var standByBlink = false

    override fun init(vararg params: Any) {
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.BOSSES_4.source)
            ElecDevilConstants.forEachCell { row, column ->
                val rowColumnKey = ElecDevilConstants.getRowColumnKey(row, column)
                colors.forEach { color ->
                    val piece = atlas.findRegion("${ElecDevil.TAG}/${ConstKeys.PIECES}/${color}/$rowColumnKey")
                    if (piece == null) throw IllegalStateException("Piece region is null: ${color}/${rowColumnKey}")
                    regions.put("${color}/${rowColumnKey}", piece)
                }
            }
        }
        super.init()
        addComponent(defineUpdatablesComponent())
        addComponent(defineBodyComponent())
        addComponent(defineSpritesComponent())
        addComponent(defineAnimationsComponent())
        GameLogger.debug(
            TAG,
            "init():\n" +
                "\thashcode=${hashCode()}\n," +
                "\tregions=${regions.map { it != null }}," +
                "\tsprites=${sprites.map { entry -> "${entry.key}:${entry.value.hashCode()}" }},\n" +
                "\tanimators=${animators.map { entry -> "${entry.key}:${entry.value.hashCode()}" }}"
        )
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): hashcode=${hashCode()}, spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        setStateOfAllPieces(ElecDevilBodyPieceState.INACTIVE)

        facing = spawnProps.get(ConstKeys.FACING, Facing::class)!!
        owner = spawnProps.get(ConstKeys.OWNER, ElecDevilBody::class)!!

        body.set(owner!!.body)

        lightSourceSendEventDelay.reset()
        lightSourceKeys.addAll(
            spawnProps.get("${ConstKeys.LIGHT}_${ConstKeys.SOURCE}_${ConstKeys.KEYS}") as ObjectSet<Int>
        )

        standByBlinkTimer.reset()
        standByBlink = false
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy(): hashcode=${hashCode()}")
        super.onDestroy()

        for (i in pieceStates.indices)
            if (pieceStates[i] == ElecDevilBodyPieceState.ACTIVE) pieceStates[i] = ElecDevilBodyPieceState.INACTIVE
        lightSourceKeys.clear()
    }

    private fun stateOf(row: Int, column: Int) = pieceStates[row * ElecDevilConstants.PIECE_COLUMNS + column]

    internal fun isPieceActive(row: Int, column: Int) = stateOf(
        row = row,
        column = column
    ) == ElecDevilBodyPieceState.ACTIVE

    internal fun setStateOfPiece(row: Int, column: Int, state: ElecDevilBodyPieceState) {
        pieceStates[row * ElecDevilConstants.PIECE_COLUMNS + column] = state
    }

    internal fun setStateOfAllPieces(state: ElecDevilBodyPieceState) =
        ElecDevilConstants.forEachCell { row, column -> setStateOfPiece(row, column, state) }

    private fun lightUp(row: Int, column: Int, bright: Boolean) {
        LightSourceUtils.sendLightSourceEvent(
            batch = lightSourceBatch,
            keys = lightSourceKeys,
            center = owner!!.getPositionOf(row, column, GameObjectPools.fetch(Vector2::class)).add(
                ElecDevilConstants.PIECE_WIDTH * ConstVals.PPM / 2f,
                ElecDevilConstants.PIECE_HEIGHT * ConstVals.PPM / 2f
            ),
            radiance = if (bright) BRIGHT_SOURCE_RADIANCE else DIM_SOURCE_RADIANCE,
            radius = if (bright) BRIGHT_SOURCE_RADIUS else DIM_SOURCE_RADIUS
        )
    }

    private fun lightUpPieces(state: ElecDevilBodyPieceState, bright: Boolean) {
        for (i in pieceStates.indices) if (pieceStates[i] == state) lightUp(
            row = i / ElecDevilConstants.PIECE_COLUMNS,
            column = i % ElecDevilConstants.PIECE_COLUMNS,
            bright = bright
        )
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        standByBlinkTimer.update(delta)
        if (standByBlinkTimer.isFinished()) {
            standByBlink = !standByBlink
            standByBlinkTimer.reset()
        }

        when {
            on -> {
                lightSourceSendEventDelay.update(delta)

                if (lightSourceSendEventDelay.isFinished()) {
                    if (standByBlink) lightUpPieces(
                        state = ElecDevilBodyPieceState.STANDBY,
                        bright = false
                    )

                    lightUpPieces(
                        state = ElecDevilBodyPieceState.ACTIVE,
                        bright = true
                    )

                    lightSourceSendEventDelay.reset()
                }
            }

            else -> lightSourceSendEventDelay.setToEnd()
        }
    })

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)

        val debugShapes = Array<() -> IDrawableShape?>()

        ElecDevilConstants.forEachCell { row, column ->
            val damager = GameRectangle().setSize(
                ElecDevilConstants.PIECE_WIDTH * ConstVals.PPM,
                ElecDevilConstants.PIECE_HEIGHT * ConstVals.PPM
            )

            val damagerFixture = Fixture(body, FixtureType.DAMAGER, damager)
            damagerFixture.attachedToBody = false
            body.addFixture(damagerFixture)

            val key = ElecDevilConstants.getRowColumnKey(row, column)
            body.preProcess.put(key) {
                damager.setPosition(owner!!.getPositionOf(row, column, GameObjectPools.fetch(Vector2::class)))

                damagerFixture.setActive(on && isPieceActive(row, column))
                damagerFixture.drawingColor = if (damagerFixture.isActive()) Color.RED else Color.GRAY
            }

            debugShapes.add { damagerFixture }
        }

        debugShapes.add { body.getBounds() }
        body.preProcess.put(ConstKeys.BODY) {
            body.set(owner!!.body)
            body.drawingColor = if (on) Color.GREEN else Color.GRAY
        }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    private fun defineSpritesComponent() = SpritesComponentBuilder()
        .also { builder ->
            ElecDevilConstants.forEachCell { row, column ->
                val key = ElecDevilConstants.getRowColumnKey(row, column)

                val sprite = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 3))
                sprite.setSize(
                    ElecDevilConstants.BODY_SPRITE_WIDTH * ConstVals.PPM,
                    ElecDevilConstants.BODY_SPRITE_HEIGHT * ConstVals.PPM
                )

                builder.sprite(key, sprite)

                builder.preProcess { _, sprite ->
                    val state = stateOf(
                        row = row,
                        column = column
                    )
                    val visible = on && (state == ElecDevilBodyPieceState.ACTIVE ||
                        (state == ElecDevilBodyPieceState.STANDBY && standByBlink))
                    sprite.hidden = !visible

                    sprite.color = if (owner!!.owner!!.isPhaseFlashOn()) ElecDevil.PHASE_FLASH_COLOR else Color.WHITE
                    sprite.setAlpha(if (state == ElecDevilBodyPieceState.ACTIVE) 1f else STAND_BY_ALPHA)

                    sprite.setFlip(isFacing(Facing.LEFT), false)

                    val position = Position.BOTTOM_CENTER
                    sprite.setPosition(body.getPositionPoint(position), position)

                    val offsetX = when {
                        isFacing(Facing.LEFT) -> BODY_SPRITE_FACING_LEFT_OFFSET_X
                        else -> BODY_SPRITE_FACING_RIGHT_OFFSET_X
                    }
                    sprite.translateX(offsetX * ConstVals.PPM)
                }
            }
        }
        .build()

    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .also { builder ->
            ElecDevilConstants.forEachCell { row, column ->
                val rowColumnKey = ElecDevilConstants.getRowColumnKey(row, column)

                val activeRegions = colors.map { color -> regions["${color}/${rowColumnKey}"] }.toGdxArray()
                val activeAnimation = Animation(activeRegions, 0.1f, true)

                val standByRegion = regions["${ConstKeys.WHITE}/${rowColumnKey}"]
                val standByAnimation = Animation(standByRegion)

                builder.key(rowColumnKey)
                    .animator(
                        AnimatorBuilder()
                            .setKeySupplier {
                                val state = stateOf(
                                    row = row,
                                    column = column
                                )
                                when (state) {
                                    ElecDevilBodyPieceState.STANDBY -> ConstKeys.STAND_BY
                                    ElecDevilBodyPieceState.ACTIVE -> ConstKeys.ACTIVE
                                    ElecDevilBodyPieceState.INACTIVE -> null
                                }
                            }
                            .applyToAnimations { animations ->
                                animations.put(ConstKeys.STAND_BY, standByAnimation)
                                animations.put(ConstKeys.ACTIVE, activeAnimation)
                            }
                            .build()
                    )
            }
        }
        .build()

    override fun getType() = EntityType.OTHER

    private fun activePiecesText(): String {
        val active = OrderedSet<IntPair>()
        for (i in pieceStates.indices) if (pieceStates[i] == ElecDevilBodyPieceState.ACTIVE)
            active.add(i / ElecDevilConstants.PIECE_COLUMNS pairTo i % ElecDevilConstants.PIECE_COLUMNS)
        return if (active.isEmpty) "[]" else "\n\t\t${active.toString("\n\t\t")}"
    }

    override fun toString() =
        "{ ElecDevilBodyPieces:[" + when {
            existenceState.liveNow ->
                "\n\t\tfacing=$facing," +
                    "\n\t\tbounds=${body.getBounds()}," +
                    "\n\t\tactivePieces=" + activePiecesText() + "\n\t] }"

            else -> "not spawned] }"
        }
}
