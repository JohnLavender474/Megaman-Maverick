package com.megaman.maverick.game.entities.blocks

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.utils.OrderedSet
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.ProcessState
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.world.body.IFixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.state.tags
import com.megaman.maverick.game.players.asPlayer
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getEntity
import kotlin.math.abs

open class FeetRiseSinkBlock(services: MegaServices) : Block(services) {

    companion object {
        const val TAG = "FeetRiseSinkBlock"
        private const val TOP_TOLERANCE = 0.1f
    }

    protected val feetSet = OrderedSet<IFixture>()

    protected var maxY = 0f
    protected var minY = 0f

    protected var risingSpeed = 0f
    protected var fallingSpeed = 0f

    private var plateSprites: FeetRiseSinkBlockSprites? = null

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        super.init()

        body.preProcess.put(ConstKeys.MOVE) {
            val iter = feetSet.iterator()
            while (iter.hasNext) {
                val feet = iter.next()
                if (!feet.getShape().overlaps(body.getBounds())) {
                    iter.remove()
                    GameLogger.debug(
                        TAG,
                        "body.preProcess(): remove feet from body: " +
                            "feetSet.size=${feetSet.size}, " +
                            "entity=${feet.getEntity().tags}"
                    )
                }
            }

            when {
                shouldMoveDown() -> when {
                    body.getY() > minY -> body.physics.velocity.y = fallingSpeed * ConstVals.PPM
                    else -> body.physics.velocity.y = 0f
                }
                shouldMoveUp() -> body.physics.velocity.y = risingSpeed * ConstVals.PPM
                else -> body.physics.velocity.y = 0f
            }

            when {
                body.getMaxY() > maxY -> body.setMaxY(maxY)
                body.getY() < minY -> body.setY(minY)
            }
        }

        body.drawingColor = Color.BLUE
    }

    protected open fun shouldMoveDown() = !feetSet.isEmpty

    protected open fun shouldMoveUp() = feetSet.isEmpty && body.getMaxY() < maxY

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        val max = abs(spawnProps.getOrDefault(ConstKeys.MAX, 0f, Float::class))
        maxY = body.getMaxY() + (max * ConstVals.PPM)

        val min = abs(spawnProps.getOrDefault(ConstKeys.MIN, 0f, Float::class))
        minY = body.getY() - (min * ConstVals.PPM)

        fallingSpeed = -abs(spawnProps.getOrDefault(ConstKeys.FALL, 0f, Float::class))
        risingSpeed = abs(spawnProps.getOrDefault(ConstKeys.RISE, 0f, Float::class))

        val feetSound = spawnProps.getOrDefault("${ConstKeys.FEET}_${ConstKeys.SOUND}", false, Boolean::class)
        putProperty("${ConstKeys.FEET}_${ConstKeys.SOUND}", feetSound)

        defineDrawables(
            plate = spawnProps.getOrDefault(ConstKeys.SPRITE, false, Boolean::class),
            rail = spawnProps.getOrDefault(ConstKeys.RAIL, false, Boolean::class)
        )
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        feetSet.clear()
    }

    private fun defineDrawables(plate: Boolean, rail: Boolean) {
        val current = getComponent(SpritesComponent::class)
        val hasOwnSprites = current != null && current !== plateSprites?.sprites
        if (!plate && !rail) {
            if (current == null || hasOwnSprites) return
            removeComponent(SpritesComponent::class)
            removeComponent(AnimationsComponent::class)
            return
        }

        check(!hasOwnSprites) {
            "${this::class.simpleName} has its own sprites: remove its '${ConstKeys.SPRITE}' and '${ConstKeys.RAIL}'"
        }

        val drawables = plateSprites ?: FeetRiseSinkBlockSprites(
            atlas = services.assets.getTextureAtlas(TextureAsset.PLATFORMS_1.source),
            body = body,
            plateState = { plateState() }
        ).also { plateSprites = it }
        drawables.show(
            plate = plate,
            rail = rail,
            minY = minY,
            maxY = maxY
        )
        addComponent(drawables.sprites)
        addComponent(drawables.animations)
    }

    private fun plateState() = when {
        !feetSet.isEmpty -> FeetRiseSinkBlockSprites.SINK
        maxY - body.getMaxY() > TOP_TOLERANCE -> FeetRiseSinkBlockSprites.RISE
        else -> FeetRiseSinkBlockSprites.IDLE
    }

    protected open fun shouldListenToFeet(feetFixture: IFixture): Boolean {
        val entity = feetFixture.getEntity()
        val shouldListen = entity.asPlayer != null || entity is PushableBlock
        GameLogger.debug(TAG, "shouldListenToFeet(): shouldListen=$shouldListen, entity=$entity")
        return shouldListen
    }

    override fun hitByFeet(processState: ProcessState, feetFixture: IFixture) {
        when (processState) {
            ProcessState.BEGIN, ProcessState.CONTINUE -> if (shouldListenToFeet(feetFixture)) {
                feetSet.add(feetFixture)
                GameLogger.debug(TAG, "hitByFeet(): feetSet.size=${feetSet.size}")
            }
            ProcessState.END -> feetSet.remove(feetFixture)
        }
    }
}
