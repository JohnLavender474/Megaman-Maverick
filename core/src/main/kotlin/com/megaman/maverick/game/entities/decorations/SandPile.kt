package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.ProcessState
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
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
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.state.mapObjectId
import com.megaman.maverick.game.entities.utils.getGameCameraCullingLogic
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.Receivers
import com.megaman.maverick.game.world.body.getBody
import com.megaman.maverick.game.world.body.getEntity
import com.megaman.maverick.game.world.body.setReceiver
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * A mound of loose sand on the ground, drawn grain by grain ([SandPileGrains]), with no damage and no blocking. Its
 * map object is a rect: its width is the footprint of the mound (1 to [SandPileGrains.MAX_PILE_COLUMNS] NES px), its
 * height the most that the mound rises (1 to [SandPileGrains.MAX_PILE_HEIGHT] NES px), and its `ground` object property
 * refers to the block under it, whose top must be its bottom edge.
 *
 * A sensor over the mound senses the feet of a player. Feet that run, slide or land through the mound kick its grains
 * up and out, and the mound flattens where they pass. It never grows back: it is full again only at its next spawn,
 * after it has left the camera view and comes back, or at a room or level reset.
 */
class SandPile(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ISpritesEntity, ICullableEntity {

    companion object {
        const val TAG = "SandPile"
        private const val MAX_STEP = 1f / 30f
        private const val GROUND_TOLERANCE = 1f
    }

    private inner class SandPileSprite : GameSprite(SandstormDecor.PRIORITY.copy()) {

        override fun draw(drawer: Batch) {
            if (hidden) return
            for (column in 0 until grains.pileColumns) {
                val left = grains.pileLeft + column * SandGrainArt.SIZE
                val height = grains.pileHeight(column)
                var runStart = 0
                for (row in 1..height) {
                    val color = grains.pileColor(
                        column = column,
                        row = runStart
                    )
                    if (row < height && grains.pileColor(
                            column = column,
                            row = row
                        ) == color
                    ) continue
                    SandGrainArt.drawColumnRun(
                        batch = drawer,
                        color = color,
                        left = left,
                        bottom = grains.pileBottom + runStart * SandGrainArt.SIZE,
                        rows = row - runStart
                    )
                    runStart = row
                }
            }
            val kicked = grains.kicked
            for (i in 0 until kicked.count) SandGrainArt.drawGrain(
                batch = drawer,
                color = kicked.variant[i].toInt(),
                centerX = kicked.x[i],
                centerY = kicked.y[i]
            )
        }
    }

    private val bounds = GameRectangle()
    private lateinit var grains: SandPileGrains
    private lateinit var sensorFixture: Fixture

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        SandGrainArt.loadFrames(services.assets)
        super.init()
        grains = SandPileGrains(services.random)
        addComponent(defineBodyComponent())
        addComponent(SpritesComponent(SandPileSprite()))
        addComponent(UpdatablesComponent({ delta -> grains.update(min(delta, MAX_STEP)) }))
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
        val columns = (bounds.getWidth() / SandGrainArt.SIZE).roundToInt()
        val rows = (bounds.getHeight() / SandGrainArt.SIZE).roundToInt()
        if (columns !in 1..SandPileGrains.MAX_PILE_COLUMNS || rows !in 1..SandPileGrains.MAX_PILE_HEIGHT)
            throw IllegalArgumentException(
                "$TAG (id=$mapObjectId) is ${bounds.getWidth()} x ${bounds.getHeight()} px. Make it 1 to " +
                    "${SandPileGrains.MAX_PILE_COLUMNS} NES px wide and 1 to ${SandPileGrains.MAX_PILE_HEIGHT} NES " +
                    "px high (${SandGrainArt.SIZE} px each): its width is the footprint of the mound, its height " +
                    "the most that the mound rises."
            )
        checkGround(spawnProps)

        grains.reset(
            pileLeft = bounds.getX(),
            pileColumns = columns,
            pileBottom = bounds.getY(),
            maxRows = rows
        )
        body.set(bounds)
        (sensorFixture.rawShape as GameRectangle).setSize(
            width = bounds.getWidth(),
            height = bounds.getHeight()
        )
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
    }

    private fun checkGround(spawnProps: Properties) {
        val ground = spawnProps.get(ConstKeys.GROUND)
        if (ground !is RectangleMapObject) throw IllegalArgumentException(
            "$TAG (id=$mapObjectId) has ${ConstKeys.GROUND}=$ground. Set it to an object property that refers to " +
                "the block object under the pile."
        )
        val rectangle = ground.rectangle
        val top = rectangle.y + rectangle.height
        val overlapsX = rectangle.x < bounds.getMaxX() && rectangle.x + rectangle.width > bounds.getX()
        if (abs(top - bounds.getY()) > GROUND_TOLERANCE || !overlapsX) throw IllegalArgumentException(
            "$TAG (id=$mapObjectId) refers to the ${ConstKeys.GROUND} block " +
                "(id=${ground.properties.get(ConstKeys.ID)}) whose top y=$top is not its bottom edge " +
                "y=${bounds.getY()} under x=${bounds.getX()} to ${bounds.getMaxX()}. Refer to the block under the " +
                "pile, or move the pile onto its top."
        )
    }

    private fun isPlayerFeet(fixture: IFixture) = fixture.getType() == FixtureType.FEET && fixture.getEntity().isPlayer

    private fun kickBy(feet: IFixture) {
        val shape = feet.getShape()
        val velocity = feet.getBody().physics.velocity
        grains.kick(
            left = shape.getX(),
            right = shape.getMaxX(),
            velocityX = velocity.x,
            velocityY = velocity.y
        )
    }

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.physics.collisionOn = false
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        sensorFixture = Fixture(body, FixtureType.CONSUMER)
        sensorFixture.setReceiver(Receivers.FILTER) { fixture -> isPlayerFeet(fixture) }
        sensorFixture.setReceiver(Receivers.CONSUMER) { state, fixture ->
            if (state != ProcessState.END && isPlayerFeet(fixture)) kickBy(fixture)
        }
        body.addFixture(sensorFixture)
        return BodyComponentCreator.create(this, body)
    }

    override fun getType() = EntityType.DECORATION
}
