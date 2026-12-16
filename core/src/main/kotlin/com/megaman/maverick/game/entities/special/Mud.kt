package com.megaman.maverick.game.entities.special

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.badlogic.gdx.utils.OrderedSet
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.ProcessState
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.interfaces.Updatable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.shapes.ShapeUtils
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.splitAndFlatten
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.maverick.game.engine.world.body.IBody
import com.maverick.game.engine.world.body.IFixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.blocks.MudSurface
import com.megaman.maverick.game.entities.blocks.SinkingLog
import com.megaman.maverick.game.entities.contracts.IProjectileEntity
import com.megaman.maverick.game.entities.contracts.IWater
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.decorations.Splash.SplashType
import com.megaman.maverick.game.entities.players.PlayerSabreSlash
import com.megaman.maverick.game.entities.utils.getGameCameraCullingLogic
import com.megaman.maverick.game.players.asPlayer
import com.megaman.maverick.game.utils.extensions.getRotatedBounds
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.Receivers
import com.megaman.maverick.game.world.body.getEntity
import com.megaman.maverick.game.world.body.setReceiver
import kotlin.math.floor

/**
 * Opaque water: the water rules of [IWater] plus [MUD_FRICTION_X] and [MUD_FRICTION_Y]. The parts of the sprites of
 * bodies, shots, sabre slashes and sinking logs under the surface are drawn as flat black silhouettes. Needs gravity
 * `UP` (the silhouette cut is horizontal); wrap rooms are not supported.
 */
class Mud(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ISpritesEntity, ICullableEntity, IWater,
    Updatable {

    companion object {
        const val TAG = "Mud"

        const val MUD_FRICTION_X = 0.625f
        const val MUD_FRICTION_Y = 0.375f

        const val FILL_PRIORITY = 20
        const val SILHOUETTE_PRIORITY = 21
        const val SURFACE_DECOR_PRIORITY = 23

        /** Above each projectile sprite of the foreground section. */
        const val FOREGROUND_SILHOUETTE_PRIORITY = 11

        private const val OUTLINE_PRIORITY = 22
        private const val BACKGROUND_PRIORITY = -10

        const val WAVE_FRAMES = 4
        private const val SURFACE_FRAME_DUR = 0.2f
        private const val SKATE_SURFACE_HEIGHT = 0.25f
        private const val SILHOUETTE_CLIP_DEPTH = 6f
        private const val PIXEL = 2f

        private const val SURFACE_FILL = "surface_foreground"
        private const val SURFACE_OUTLINE = "surface_waves_outline"
        private const val SURFACE_BACKGROUND = "surface_background"
        private const val UNDER = "under"

        private val regions = ObjectMap<String, TextureRegion>()
        private val waves = ObjectMap<String, Array<TextureRegion>>()

        private var waveTime = 0f

        /** The wave frame of every [Mud] surface and every mud splash. It only advances while a [Mud] is live. */
        val waveFrame: Int
            get() = (waveTime / SURFACE_FRAME_DUR).toInt() % WAVE_FRAMES

        /** True when [position] is under the silhouette line of a live [Mud]. */
        fun isSubmerged(position: Vector2): Boolean {
            val muds = MegaGameEntities.getOfTag(TAG).orderedItems()
            for (i in 0 until muds.size) {
                val bounds = (muds[i] as Mud).fullBounds
                if (bounds.contains(position) && position.y < bounds.getMaxY() - SILHOUETTE_CLIP_DEPTH) return true
            }
            return false
        }
    }

    /** The entities whose sprites the silhouette pass draws: rebuilt at each world step by the sensor contacts. */
    private val inside = ObjectSet<MegaGameEntity>()

    private val fullBounds = GameRectangle()
    private val clampedBounds = GameRectangle()
    private val surfaceBounds = GameRectangle()

    private val fillSprites = Array<GameSprite>()
    private val outlineSprites = Array<GameSprite>()
    private val backgroundSprites = Array<GameSprite>()
    private var surfaceCells = 0
    private val silhouettes = MudSilhouettes(DrawingSection.PLAYGROUND, SILHOUETTE_PRIORITY)
    private val foregroundSilhouettes = MudSilhouettes(DrawingSection.FOREGROUND, FOREGROUND_SILHOUETTE_PRIORITY)

    private lateinit var waterFixture: Fixture
    private lateinit var silhouetteSensor: Fixture

    private var surface: MudSurface? = null
    private var splashSound = true

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.ENVIRONS_1.source)
            for (key in arrayOf(SURFACE_FILL, SURFACE_OUTLINE, SURFACE_BACKGROUND, UNDER))
                regions.put(key, atlas.findRegion("$TAG/$key"))
            for (key in arrayOf(SURFACE_FILL, SURFACE_OUTLINE, SURFACE_BACKGROUND))
                waves.put(key, regions[key].splitAndFlatten(2, 2, Array()))
        }
        super.init()
        addComponent(defineBodyComponent())
        addComponent(CullablesComponent(objectMapOf(ConstKeys.CULL_OUT_OF_BOUNDS pairTo getGameCameraCullingLogic(this))))
        addComponent(SpritesComponent())
        addComponent(UpdatablesComponent(this::update))
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        fullBounds.set(spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!)
        body.set(fullBounds)
        (waterFixture.rawShape as GameRectangle).set(fullBounds)
        (silhouetteSensor.rawShape as GameRectangle).set(fullBounds)
        inside.clear()

        splashSound = spawnProps.getOrDefault(ConstKeys.SPLASH, true, Boolean::class)

        defineCells(spawnProps.getOrDefault(ConstKeys.SURFACE, true, Boolean::class))

        if (spawnProps.getOrDefault("skate_${ConstKeys.SURFACE}", true, Boolean::class)) {
            surfaceBounds.set(
                fullBounds.getX(),
                fullBounds.getMaxY() - SKATE_SURFACE_HEIGHT * ConstVals.PPM,
                fullBounds.getWidth(),
                SKATE_SURFACE_HEIGHT * ConstVals.PPM
            )
            val mudSurface = MegaEntityFactory.fetch(MudSurface::class)!!
            mudSurface.spawn(
                props(
                    ConstKeys.BOUNDS pairTo surfaceBounds,
                    ConstKeys.CULL_OUT_OF_BOUNDS pairTo false
                )
            )
            surface = mudSurface
        }
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        surface?.destroy()
        surface = null
        inside.clear()
        sprites.clear()
    }

    override fun shouldSplash(fixture: IFixture): Boolean {
        val entity = fixture.getEntity()
        return entity.getType() != EntityType.PROJECTILE || (entity as IProjectileEntity).owner.asPlayer == null
    }

    override fun getSplashType(fixture: IFixture) = SplashType.MUD

    override fun doMakeSplashSound(fixture: IFixture) = splashSound

    override fun applyFriction(body: IBody) {
        body.physics.frictionOnSelf.set(MUD_FRICTION_X, MUD_FRICTION_Y).scl(ConstVals.PPM.toFloat())
    }

    override fun update(delta: Float) {
        if (this === MegaGameEntities.getOfTag(TAG).orderedItems().first())
            waveTime = (waveTime + delta) % (WAVE_FRAMES * SURFACE_FRAME_DUR)
        for (i in 0 until surfaceCells) {
            fillSprites[i].setRegion(waves[SURFACE_FILL][waveFrame])
            outlineSprites[i].setRegion(waves[SURFACE_OUTLINE][waveFrame])
            backgroundSprites[i].setRegion(waves[SURFACE_BACKGROUND][waveFrame])
        }
    }

    private fun defineCells(hasSurface: Boolean) {
        sprites.clear()
        sprites.put(TAG, silhouettes)
        sprites.put("${TAG}_foreground", foregroundSilhouettes)

        val columns = (fullBounds.getWidth() / ConstVals.PPM).toInt()
        val rows = (fullBounds.getHeight() / ConstVals.PPM).toInt()
        surfaceCells = if (hasSurface) columns else 0

        val size = ConstVals.PPM.toFloat()
        val topY = fullBounds.getMaxY() - size
        var index = 0
        for (x in 0 until columns) {
            val cellX = fullBounds.getX() + x * size
            if (hasSurface) {
                val outline = cellSprite(outlineSprites, x, OUTLINE_PRIORITY)
                outline.setBounds(cellX, topY, size, size)
                outline.setRegion(waves[SURFACE_OUTLINE][waveFrame])
                sprites.put("${SURFACE_OUTLINE}_$x", outline)

                val background = cellSprite(backgroundSprites, x, BACKGROUND_PRIORITY)
                background.setBounds(cellX, topY, size, size)
                background.setRegion(waves[SURFACE_BACKGROUND][waveFrame])
                sprites.put("${SURFACE_BACKGROUND}_$x", background)
            }
        }
        for (y in rows - 1 downTo 0) for (x in 0 until columns) {
            val fill = cellSprite(fillSprites, index, FILL_PRIORITY)
            fill.setBounds(fullBounds.getX() + x * size, fullBounds.getY() + y * size, size, size)
            fill.setRegion(if (hasSurface && y == rows - 1) waves[SURFACE_FILL][waveFrame] else regions[UNDER])
            sprites.put("fill_$index", fill)
            index++
        }
    }

    private fun cellSprite(pool: Array<GameSprite>, index: Int, priority: Int): GameSprite {
        while (pool.size <= index) pool.add(GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, priority)))
        return pool[index]
    }

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)

        val debugShapes = Array<() -> IDrawableShape?>()

        waterFixture = Fixture(body, FixtureType.WATER, GameRectangle(), attachedToBody = false)
        body.addFixture(waterFixture)
        debugShapes.add { waterFixture }

        silhouetteSensor =
            Fixture(body, FixtureType.CONSUMER, GameRectangle(), attachedToBody = false)
        silhouetteSensor.setReceiver(Receivers.FILTER) { other ->
            when (other.getType()) {
                FixtureType.BODY, FixtureType.PROJECTILE -> true
                FixtureType.BLOCK -> other.getEntity() is SinkingLog
                else -> false
            }
        }
        silhouetteSensor.setReceiver(Receivers.CONSUMER) { state, other ->
            if (state != ProcessState.END) inside.add(other.getEntity() as MegaGameEntity)
        }
        body.addFixture(silhouetteSensor)

        body.preProcess.put(ConstKeys.DEFAULT) {
            inside.clear()
            val overlaps =
                ShapeUtils.intersectRectangles(fullBounds, services.gameCamera.getRotatedBounds(), clampedBounds)
            (waterFixture.rawShape as GameRectangle).set(if (overlaps) clampedBounds else fullBounds)
        }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    override fun getType() = EntityType.SPECIAL

    /**
     * Draws in flat black, below the clip line, each sprite of [inside] at its full width, and the part in this mud of
     * each other projectile and sabre slash. It is drawn after every sprite pre-process. The foreground instance draws
     * the sprites of the foreground section, which only projectiles get shaded.
     */
    private inner class MudSilhouettes(section: DrawingSection, value: Int) :
        GameSprite(DrawingPriority(section, value)) {

        private val clipper = FlatSpriteClipper()

        override fun draw(drawer: Batch) {
            for (entity in inside) drawEntity(drawer, entity, -Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE)
            drawCovered(drawer, MegaGameEntities.getOfType(EntityType.PROJECTILE))
            drawCovered(drawer, MegaGameEntities.getOfTag(PlayerSabreSlash.TAG))
        }

        private fun drawCovered(drawer: Batch, entities: OrderedSet<MegaGameEntity>) {
            val items = entities.orderedItems()
            for (i in 0 until items.size) {
                val entity = items[i]
                if (!inside.contains(entity))
                    drawEntity(drawer, entity, fullBounds.getX(), fullBounds.getMaxX(), fullBounds.getY())
            }
        }

        private fun drawEntity(drawer: Batch, entity: MegaGameEntity, minX: Float, maxX: Float, minY: Float) {
            if (!entity.existenceState.liveNow || entity !is ISpritesEntity) return
            val projectile = entity.getType() == EntityType.PROJECTILE
            for (source in entity.sprites.values())
                if (isShadedHere(source, projectile)) drawSilhouette(drawer, source, minX, maxX, minY)
        }

        private fun isShadedHere(source: GameSprite, projectile: Boolean): Boolean {
            val section = source.priority.section
            if (priority.section == DrawingSection.FOREGROUND)
                return projectile && section == DrawingSection.FOREGROUND
            return when (section) {
                DrawingSection.BACKGROUND -> projectile
                DrawingSection.PLAYGROUND -> source.priority.value < FILL_PRIORITY
                DrawingSection.FOREGROUND -> false
            }
        }

        private fun drawSilhouette(drawer: Batch, source: GameSprite, minX: Float, maxX: Float, minY: Float) {
            if (source.hidden || source.texture == null) return

            val bottom = source.boundingRectangle.y + source.drawOffsetY
            val clipY = fullBounds.getMaxY() - SILHOUETTE_CLIP_DEPTH
            val cut = floor((clipY - bottom) / PIXEL) * PIXEL
            if (cut <= 0f) return

            val color = Color.toFloatBits(0f, 0f, 0f, source.color.a)
            clipper.draw(drawer, source, color, minX, maxX, minY, bottom + cut)
        }
    }
}
