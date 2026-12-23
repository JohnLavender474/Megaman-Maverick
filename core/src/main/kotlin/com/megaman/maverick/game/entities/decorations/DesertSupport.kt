package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.ProcessState
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.splitAndFlatten
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.players.isPlayer
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.maverick.game.engine.world.body.IFixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.state.mapObjectId
import com.megaman.maverick.game.entities.utils.getGameCameraCullingLogic
import com.megaman.maverick.game.utils.OwnedArray
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.Receivers
import com.megaman.maverick.game.world.body.getEntity
import com.megaman.maverick.game.world.body.setReceiver
import kotlin.math.abs

/**
 * A wooden support under a floating block of the desert, drawn from the `Supports` pieces of the sandstorm atlas, with
 * no damage and no blocking. Its map object is the rect of the support: the top edge is the underside of the block,
 * the bottom edge the ground. Props: `type` is `frame` (default: 1 to 4 tiles wide, 2 or more tiles high) or `bracket`
 * (5 x 6 tiles, a cantilever from a wall at its left; `flip=true` puts the wall at its right); `block` is an object
 * property that refers to the block that it holds up. The post variants follow the map object id.
 *
 * A sensor along the top of that block senses the feet of a player. At each landing the support creaks
 * ([DesertSupportCreak]). It draws in the background section after every background sprite, so that it keeps the
 * place of the tile layers that held the old support tiles: in front of the sky and the storm veil, behind the tiles
 * and every playground sprite.
 */
class DesertSupport(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ISpritesEntity, ICullableEntity {

    companion object {
        const val TAG = "DesertSupport"
        const val FRAME = "frame"
        const val BRACKET = "bracket"
        const val SENSOR_HEIGHT = 0.125f * ConstVals.PPM
        val PRIORITY = DrawingPriority(DrawingSection.BACKGROUND, 20)
        private const val REGION_PREFIX = "Supports"
        private const val PIECE_FRAMES = 3
        private const val TILE = ConstVals.PPM.toFloat()
        private const val GRID_TOLERANCE = 1f
        private val pieceFrames = ObjectMap<DesertSupportArt, Array<TextureRegion>>()
        private val dustFrames = Array<TextureRegion>()
        private val splinterFrames = Array<TextureRegion>()
    }

    private inner class DesertSupportSprite : GameSprite(PRIORITY.copy()) {

        override fun draw(drawer: Batch) {
            if (hidden) return
            val left = bounds.getX() + drawOffsetX
            val bottom = bounds.getY() + drawOffsetY
            for (i in 0 until pieces.size) {
                val piece = pieces[i]
                val art = piece.art
                drawer.draw(
                    pieceFrames[art][creak.frameOf(piece)],
                    left + piece.x,
                    bottom + piece.y,
                    art.width / 2f,
                    art.height / 2f,
                    art.width,
                    art.height,
                    if (piece.flipX) -1f else 1f,
                    1f,
                    0f
                )
            }
            val bits = creak.bits
            val half = DesertSupportCreak.BIT_SIZE / 2f
            for (i in 0 until bits.count) {
                val frames = if (bits.variant[i] == DesertSupportCreak.DUST) dustFrames else splinterFrames
                drawer.draw(
                    frames[creak.bitFrame(i)],
                    bits.x[i] - half + drawOffsetX,
                    bits.y[i] - half + drawOffsetY,
                    DesertSupportCreak.BIT_SIZE,
                    DesertSupportCreak.BIT_SIZE
                )
            }
        }
    }

    private val bounds = GameRectangle()
    private val sensor = GameRectangle()
    private val pieces = OwnedArray { DesertSupportPiece() }
    private lateinit var creak: DesertSupportCreak
    private lateinit var sensorFixture: Fixture

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (pieceFrames.isEmpty) {
            DesertSupportArt.entries.forEach { art ->
                val frames = loadFrames(
                    regionName = art.regionName,
                    count = PIECE_FRAMES,
                    out = Array()
                )
                pieceFrames.put(art, frames)
            }
            loadFrames(
                regionName = "dust",
                count = DesertSupportCreak.BIT_FRAMES,
                out = dustFrames
            )
            loadFrames(
                regionName = "splinter",
                count = DesertSupportCreak.BIT_FRAMES,
                out = splinterFrames
            )
        }
        super.init()
        creak = DesertSupportCreak(services.random)
        addComponent(defineBodyComponent())
        addComponent(SpritesComponent(DesertSupportSprite()))
        addComponent(UpdatablesComponent({ delta -> creak.update(delta) }))
        addComponent(
            CullablesComponent(
                objectMapOf(
                    ConstKeys.CULL_OUT_OF_BOUNDS pairTo getGameCameraCullingLogic(
                        camera = services.gameCamera,
                        bounds = { bounds }
                    )
                )
            )
        )
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        bounds.set(spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!)
        val tilesWide = tilesOf(bounds.getWidth())
        val tilesHigh = tilesOf(bounds.getHeight())
        if (!isOnTileGrid(bounds.getX()) || !isOnTileGrid(bounds.getY()) || tilesWide < 1 || tilesHigh < 1)
            throw IllegalArgumentException(
                "$TAG (id=$mapObjectId) is at ${bounds.getX()}, ${bounds.getY()}, ${bounds.getWidth()} x " +
                    "${bounds.getHeight()} px. Snap its rect to the ${ConstVals.PPM} px tile grid."
            )
        bounds.set(
            x = tilesOf(bounds.getX()) * TILE,
            y = tilesOf(bounds.getY()) * TILE,
            width = tilesWide * TILE,
            height = tilesHigh * TILE
        )

        val type = spawnProps.getOrDefault(ConstKeys.TYPE, FRAME, String::class)
        val wallOnRight = spawnProps.getOrDefault(ConstKeys.FLIP, false, Boolean::class)
        when (type) {
            FRAME -> {
                if (tilesWide > DesertSupportLayout.MAX_FRAME_TILES_WIDE ||
                    tilesHigh < DesertSupportLayout.MIN_FRAME_TILES_HIGH
                ) throw IllegalArgumentException(
                    "$TAG (id=$mapObjectId) is a $FRAME of $tilesWide x $tilesHigh tiles. Make it 1 to " +
                        "${DesertSupportLayout.MAX_FRAME_TILES_WIDE} tiles wide and at least " +
                        "${DesertSupportLayout.MIN_FRAME_TILES_HIGH} tiles high (the top row and the foot row)."
                )
                DesertSupportLayout.frame(
                    tilesWide = tilesWide,
                    tilesHigh = tilesHigh,
                    seed = mapObjectId ?: 0,
                    out = pieces
                )
            }

            BRACKET -> {
                val art = DesertSupportArt.BRACKET
                if (tilesWide != art.tilesWide || tilesHigh != art.tilesHigh) throw IllegalArgumentException(
                    "$TAG (id=$mapObjectId) is a $BRACKET of $tilesWide x $tilesHigh tiles. Make it " +
                        "${art.tilesWide} x ${art.tilesHigh} tiles."
                )
                DesertSupportLayout.bracket(
                    wallOnRight = wallOnRight,
                    out = pieces
                )
            }

            else -> throw IllegalArgumentException(
                "$TAG (id=$mapObjectId) has ${ConstKeys.TYPE}=$type. Set it to $FRAME or $BRACKET."
            )
        }

        setSensor(spawnProps)
        creak.reset(if (type == BRACKET) Float.NaN else bounds.getY())
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
    }

    private fun loadFrames(regionName: String, count: Int, out: Array<TextureRegion>): Array<TextureRegion> {
        val region = services.assets.getTextureRegion(
            atlas = TextureAsset.SANDSTORM.source,
            region = "$REGION_PREFIX/$regionName"
        )
        return region.splitAndFlatten(
            rows = 1,
            columns = count,
            out = out
        )
    }

    private fun tilesOf(length: Float) = Math.round(length / TILE)

    private fun isOnTileGrid(position: Float) = abs(position - tilesOf(position) * TILE) <= GRID_TOLERANCE

    private fun setSensor(spawnProps: Properties) {
        val block = spawnProps.get(ConstKeys.BLOCK)
        if (block !is RectangleMapObject) throw IllegalArgumentException(
            "$TAG (id=$mapObjectId) has ${ConstKeys.BLOCK}=$block. Set it to an object property that refers to the " +
                "block object that the support holds up."
        )
        val rectangle = block.rectangle
        val overlapsX = rectangle.x < bounds.getMaxX() && rectangle.x + rectangle.width > bounds.getX()
        if (abs(rectangle.y - bounds.getMaxY()) > GRID_TOLERANCE || !overlapsX) throw IllegalArgumentException(
            "$TAG (id=$mapObjectId) refers to the block id=${block.properties.get(ConstKeys.ID)} at " +
                "${rectangle.x}, ${rectangle.y}, whose underside is not on its top edge y=${bounds.getMaxY()} over " +
                "x=${bounds.getX()} to ${bounds.getMaxX()}. Refer to the block that sits on the support, or move the " +
                "support."
        )
        sensor.set(
            x = rectangle.x,
            y = rectangle.y + rectangle.height,
            width = rectangle.width,
            height = SENSOR_HEIGHT
        )
        body.set(sensor)
        (sensorFixture.rawShape as GameRectangle).setSize(
            width = sensor.getWidth(),
            height = sensor.getHeight()
        )
    }

    private fun isPlayerFeet(fixture: IFixture) = fixture.getType() == FixtureType.FEET && fixture.getEntity().isPlayer

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.physics.collisionOn = false
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        sensorFixture = Fixture(body, FixtureType.CONSUMER)
        sensorFixture.setReceiver(Receivers.FILTER) { fixture -> isPlayerFeet(fixture) }
        sensorFixture.setReceiver(Receivers.CONSUMER) { state, fixture ->
            if (state == ProcessState.BEGIN && isPlayerFeet(fixture)) creak.land(
                pieces = pieces,
                originX = bounds.getX(),
                originY = bounds.getY()
            )
        }
        body.addFixture(sensorFixture)
        return BodyComponentCreator.create(this, body)
    }

    override fun getType() = EntityType.DECORATION
}
