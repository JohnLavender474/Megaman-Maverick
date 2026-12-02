package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.MaverickTextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.utils.getGameCameraCullingLogic
import kotlin.math.min

class FloatingCanKnockedOff(services: MegaServices) : MegaGameEntity(services), ISpritesEntity, ICullableEntity {

    companion object {
        const val TAG = "FloatingCanKnockedOff"

        private const val CELL_PX = 32
        private const val CELL_TILES = 2f
        private const val SPIN_CELLS = 8
        private const val SPIN_CELL_DUR = 0.05f
        private const val FLASH_CELLS = 3
        private const val FLASH_CELL_DUR = 0.05f
        private const val FLASH_OFFSET_X = 0.5f

        private const val HIT_STOP = 0.1f
        private const val SPEED_X = 4.375f
        private const val DRAG_X = 1.25f
        private const val SPEED_Y = 6.875f
        private const val GRAVITY = 23.75f

        private const val MAX_SCALE = 3
        private const val GROW_TIME = 0.8f

        private const val CULL_TIME = 0.1f

        private const val CAN_PRIORITY = 25
        private const val FLASH_PRIORITY = 26

        private const val CAN_KEY = "can"
        private const val FLASH_KEY = "flash"

        private val spinCells = Array<TextureRegion>()
        private val flashCells = Array<TextureRegion>()
    }

    private val start = Vector2()
    private val center = Vector2()
    private val bounds = GameRectangle()
    private var mirrored = false
    private var time = 0f

    override fun getType() = EntityType.DECORATION

    override fun init(vararg params: Any) {
        if (spinCells.isEmpty) {
            val atlas = services.assets.getTextureAtlas(MaverickTextureAsset.REACTOR_MONKEY_3.source)
            loadCells(atlas.findRegion("$TAG/knocked_spin"), "knocked_spin", SPIN_CELLS, spinCells)
            loadCells(atlas.findRegion("$TAG/hit_flash"), "hit_flash", FLASH_CELLS, flashCells)
        }
        super.init()
        addComponent(UpdatablesComponent({ delta -> step(delta) }))
        addComponent(defineSpritesComponent())
        addComponent(defineCullablesComponent())
    }

    private fun loadCells(region: TextureRegion?, key: String, count: Int, out: Array<TextureRegion>) {
        if (region == null) throw IllegalStateException("$TAG: missing region $TAG/$key")
        for (i in 0 until count) out.add(TextureRegion(region, i * CELL_PX, 0, CELL_PX, CELL_PX))
    }

    override fun onSpawn(spawnProps: Properties) {
        super.onSpawn(spawnProps)
        start.set(spawnProps.get(ConstKeys.POSITION, Vector2::class)!!)
        mirrored = spawnProps.get(ConstKeys.FLIP, Boolean::class)!!
        time = 0f
        step(0f)
    }

    private fun step(delta: Float) {
        time += delta
        val t = flightTime()
        val tx = min(t, SPEED_X / DRAG_X)
        val dx = (SPEED_X * tx - 0.5f * DRAG_X * tx * tx) * (if (mirrored) -1f else 1f)
        val dy = SPEED_Y * t - 0.5f * GRAVITY * t * t
        center.set(start.x + dx * ConstVals.PPM, start.y + dy * ConstVals.PPM)
        val size = CELL_TILES * scale() * ConstVals.PPM
        bounds.setSize(size, size).setCenter(center)
    }

    private fun flightTime() = if (time > HIT_STOP) time - HIT_STOP else 0f

    private fun scale(): Int {
        val t = flightTime()
        if (t <= 0f) return 1
        val growth = min(1f, t / GROW_TIME)
        return 1 + min(MAX_SCALE - 1, (growth * MAX_SCALE).toInt())
    }

    private fun defineSpritesComponent(): SpritesComponent {
        val can = GameSprite(DrawingPriority(DrawingSection.FOREGROUND, CAN_PRIORITY))
        val flash = GameSprite(DrawingPriority(DrawingSection.FOREGROUND, FLASH_PRIORITY))
        flash.setSize(CELL_TILES * ConstVals.PPM)

        val component = SpritesComponent(CAN_KEY pairTo can, FLASH_KEY pairTo flash)
        component.putPreProcess(CAN_KEY) { _, _ ->
            val cell = if (time < HIT_STOP) 0 else (flightTime() / SPIN_CELL_DUR).toInt() % SPIN_CELLS
            can.setRegion(spinCells[cell])
            can.setSize(CELL_TILES * scale() * ConstVals.PPM)
            can.setCenter(center)
            can.setFlip(mirrored, false)
        }
        component.putPreProcess(FLASH_KEY) { _, _ ->
            val cell = (time / FLASH_CELL_DUR).toInt()
            flash.hidden = cell >= FLASH_CELLS
            if (flash.hidden) return@putPreProcess
            flash.setRegion(flashCells[cell])
            val offset = FLASH_OFFSET_X * ConstVals.PPM * (if (mirrored) 1f else -1f)
            flash.setCenter(start.x + offset, start.y)
        }
        return component
    }

    private fun defineCullablesComponent() = CullablesComponent(
        objectMapOf(
            ConstKeys.CULL_OUT_OF_BOUNDS pairTo getGameCameraCullingLogic(services.gameCamera, { bounds }, CULL_TIME)
        )
    )
}
