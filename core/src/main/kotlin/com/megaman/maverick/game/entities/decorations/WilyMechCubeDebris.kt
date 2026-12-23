package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechCubeBurst
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechCubeJunkEffect
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechCubeJunkField
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechCubeJunkPiece
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.events.EventType

/**
 * Draws one burst of junk and effects of a cube of the phase 3 mech ([WilyMechCubeJunkField]). It lives on its own, so
 * the junk still lands after its cube is gone. It goes when its last part has gone, and at once on a level reset (a
 * player death), a room change and a gate that opens.
 */
class WilyMechCubeDebris(services: MegaServices) : MegaGameEntity(services), ISpritesEntity, IEventListener {

    companion object {
        const val TAG = "WilyMechCubeDebris"

        /** Over the cube, which is at 9 in the playground. */
        private const val PIECE_DRAW_VALUE = 10
        private const val EFFECT_DRAW_VALUE = 11
        private const val PX = ConstVals.GAME_PX_PER_NES_PX
        private val pieceFrames = ObjectMap<WilyMechCubeJunkPiece, Array<TextureRegion>>()
        private val effectFrames = ObjectMap<WilyMechCubeJunkEffect, Array<TextureRegion>>()
        private val SPRITE_KEYS = Array(WilyMechCubeJunkField.CAPACITY) { "junk_$it" }
    }

    override val eventKeyMask =
        objectSetOf<Any>(EventType.LEVEL_RESET, EventType.BEGIN_ROOM_TRANS, EventType.GATE_INIT_OPENING)

    private val field = WilyMechCubeJunkField()

    override fun getType() = EntityType.DECORATION

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (pieceFrames.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.WILY_FINAL_BOSS.source)
            fun strip(region: String) = atlas.findRegion(region)
                ?: throw IllegalStateException("$TAG: no region $region in the WilyFinalBoss atlas; repack it")

            WilyMechCubeJunkPiece.entries.forEach { piece ->
                val strip = strip(piece.region)
                val frames = Array<TextureRegion>()
                for (i in 0 until 2) frames.add(TextureRegion(strip, i * piece.size, 0, piece.size, piece.size))
                pieceFrames.put(piece, frames)
            }
            WilyMechCubeJunkEffect.entries.forEach { effect ->
                val strip = strip(effect.region)
                val frames = Array<TextureRegion>()
                for (i in 0 until effect.frames) frames.add(
                    if (effect.stacked) TextureRegion(strip, 0, i * effect.height, effect.width, effect.height)
                    else TextureRegion(strip, i * effect.width, 0, effect.width, effect.height)
                )
                effectFrames.put(effect, frames)
            }
        }
        super.init()
        addComponent(defineUpdatablesComponent())
        addComponent(defineSpritesComponent())
    }

    /**
     * @param spawnProps [ConstKeys.TYPE] the [WilyMechCubeBurst], [ConstKeys.POSITION] where it starts,
     * [ConstKeys.TRAJECTORY] its unit direction, [ConstKeys.DIRECTION] the side that the surface which was hit faces
     * (absent in the air), [ConstKeys.SURFACE] the game px from the start to that surface, [ConstKeys.ARRAY] the
     * `FloatArray` of ground heights ([WilyMechCubeJunkField.floors]; copied), [ConstKeys.LEFT] the world x of its
     * first column, [ConstKeys.MIN] the world y under which a piece is removed, [ConstKeys.INDEX] the seed.
     */
    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        val floors = spawnProps.get(ConstKeys.ARRAY, FloatArray::class)!!
        System.arraycopy(floors, 0, field.floors, 0, WilyMechCubeJunkField.COLUMNS)
        field.floorsLeft = spawnProps.get(ConstKeys.LEFT, Float::class)!!
        field.reset(spawnProps.get(ConstKeys.MIN, Float::class)!!)
        val position = spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
        val direction = spawnProps.get(ConstKeys.TRAJECTORY, Vector2::class)!!
        field.spawnBurst(
            burst = spawnProps.get(ConstKeys.TYPE, WilyMechCubeBurst::class)!!,
            x = position.x,
            y = position.y,
            directionX = direction.x,
            directionY = direction.y,
            surface = spawnProps.get(ConstKeys.DIRECTION, Direction::class),
            surfaceDistance = spawnProps.getOrDefault(ConstKeys.SURFACE, 0f, Float::class),
            seed = spawnProps.get(ConstKeys.INDEX, Int::class)!!
        )
        services.events.addListener(this)
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        services.events.removeListener(this)
        field.reset(0f)
    }

    override fun onEvent(event: Event) {
        destroy()
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        field.update(delta)
        if (field.isEmpty) destroy()
    })

    private fun defineSpritesComponent(): SpritesComponent {
        val builder = SpritesComponentBuilder()
        for (i in 0 until WilyMechCubeJunkField.CAPACITY) {
            builder.sprite(SPRITE_KEYS[i], GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, PIECE_DRAW_VALUE)))
            builder.preProcess { _, sprite -> placeParticle(sprite, i) }
        }
        return builder.build()
    }

    private fun placeParticle(sprite: GameSprite, index: Int) {
        sprite.hidden = index >= field.count || !field[index].shown
        if (sprite.hidden) return
        val particle = field[index]
        val effect = particle.effect
        val region =
            if (effect != null) effectFrames[effect][particle.frame] else pieceFrames[particle.piece][particle.frame]
        val width = region.regionWidth * PX
        val height = region.regionHeight * PX
        sprite.setRegion(region)
        sprite.setSize(width, height)
        sprite.setOriginCenter()
        sprite.rotation = particle.drawRotation
        sprite.setPosition(onGrid(particle.x) - width / 2f, onGrid(particle.y) - height / 2f)
        sprite.priority.value = if (effect != null) EFFECT_DRAW_VALUE else PIECE_DRAW_VALUE
    }

    private fun onGrid(value: Float) = MathUtils.round(value / PX) * PX
}
