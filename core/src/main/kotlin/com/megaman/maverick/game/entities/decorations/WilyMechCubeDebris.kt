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
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechCubeJunk
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechCubeJunkEffect
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechCubeJunkField
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechCubeJunkPiece
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.loadStrip
import com.megaman.maverick.game.utils.misc.NesPixelGrid

/**
 * One burst of a cube of the phase 3 mech. It throws the glass shards as [FallingPiece]s
 * ([FallingPieceDef.WILY_CUBE_JUNK]; they blink, keep one look and fall off the screen) and draws the effects
 * ([WilyMechCubeJunkField]). It lives on its own, so the effects still play after the cube is gone. It goes when its
 * last effect has ended, and at once on a level reset (a player death), a room change and a gate that opens; the
 * pieces end on their own life and their culling.
 */
class WilyMechCubeDebris(services: MegaServices) : MegaGameEntity(services), ISpritesEntity, IEventListener {

    companion object {
        const val TAG = "WilyMechCubeDebris"

        /** Over the cube, which is at 9 in the playground. */
        private const val EFFECT_DRAW_VALUE = 11
        private const val PX = ConstVals.GAME_PX_PER_NES_PX
        private val effectFrames = ObjectMap<WilyMechCubeJunkEffect, Array<TextureRegion>>()
        private val PIECE_KEYS = WilyMechCubeJunkPiece.entries.map { it.region }.toTypedArray()
        private val SPRITE_KEYS = Array(WilyMechCubeJunkField.CAPACITY) { "junk_$it" }
    }

    override val eventKeyMask =
        objectSetOf<Any>(EventType.LEVEL_RESET, EventType.BEGIN_ROOM_TRANS, EventType.GATE_INIT_OPENING)

    private val field = WilyMechCubeJunkField()

    override fun getType() = EntityType.DECORATION

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        FallingPiece.load(
            services = services,
            keys = PIECE_KEYS,
            asset = TextureAsset.WILY_FINAL_BOSS
        )
        if (effectFrames.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.WILY_FINAL_BOSS.source)
            WilyMechCubeJunkEffect.entries.forEach { effect ->
                val frames = Array<TextureRegion>()
                atlas.loadStrip(
                    name = effect.region,
                    tag = TAG,
                    frames = effect.frames,
                    width = effect.width,
                    height = effect.height,
                    out = frames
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
     * (absent in the air), [ConstKeys.SURFACE] the game px from the start to that surface, [ConstKeys.INDEX] the seed.
     */
    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        field.reset()
        val burst = spawnProps.get(ConstKeys.TYPE, WilyMechCubeBurst::class)!!
        val position = spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
        val direction = spawnProps.get(ConstKeys.TRAJECTORY, Vector2::class)!!
        val seed = spawnProps.get(ConstKeys.INDEX, Int::class)!!
        val surface = spawnProps.get(ConstKeys.DIRECTION, Direction::class)
        val surfaceDistance = spawnProps.getOrDefault(ConstKeys.SURFACE, 0f, Float::class)
        throwPieces(
            burst = burst,
            position = position,
            direction = direction,
            seed = seed,
            surface = surface,
            surfaceDistance = surfaceDistance
        )
        field.spawnBurst(
            burst = burst,
            x = position.x,
            y = position.y,
            surface = surface,
            surfaceDistance = surfaceDistance
        )
        services.events.addListener(this)
    }

    /** The fan follows the bounce, but its starting line stays parallel to the surface so every shard clears it. */
    private fun throwPieces(
        burst: WilyMechCubeBurst,
        position: Vector2,
        direction: Vector2,
        seed: Int,
        surface: Direction?,
        surfaceDistance: Float
    ) {
        val normalX = if (surface == null) direction.x else WilyMechCubeJunk.normalX(surface)
        val normalY = if (surface == null) direction.y else WilyMechCubeJunk.normalY(surface)
        val pieces = burst.pieces
        val angle = MathUtils.atan2(direction.y, direction.x)
        for (index in 0 until pieces.size) {
            val offset = WilyMechCubeJunk.fanOffset(
                index = index,
                count = pieces.size,
                seed = seed
            )
            val pieceAngle = angle + offset * burst.fan * MathUtils.degreesToRadians
            val speed = WilyMechCubeJunk.speed(
                burst = burst,
                index = index,
                seed = seed
            ) * ConstVals.PPM
            val spread = offset * WilyMechCubeJunk.START_SPREAD_ART_PX * PX
            val inset = if (surface == null) 0f else pieces[index].halfSizeArtPx * PX - surfaceDistance
            FallingPiece.spawn(
                def = FallingPieceDef.WILY_CUBE_JUNK,
                key = pieces[index].region,
                position = GameObjectPools.fetch(Vector2::class).set(
                    position.x + normalX * inset - normalY * spread,
                    position.y + normalY * inset + normalX * spread
                ),
                velocity = GameObjectPools.fetch(Vector2::class).set(
                    MathUtils.cos(pieceAngle) * speed,
                    MathUtils.sin(pieceAngle) * speed + burst.lift * ConstVals.PPM
                ),
                angle = if ((seed + index) % 2 == 0) 0f else 180f
            )
        }
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        services.events.removeListener(this)
        field.reset()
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
            builder.sprite(
                key = SPRITE_KEYS[i],
                sprite = GameSprite(DrawingPriority(
                    section = DrawingSection.PLAYGROUND,
                    value = EFFECT_DRAW_VALUE
                ))
            )
            builder.preProcess { _, sprite ->
                placeParticle(
                    sprite = sprite,
                    index = i
                )
            }
        }
        return builder.build()
    }

    private fun placeParticle(sprite: GameSprite, index: Int) {
        sprite.hidden = index >= field.count
        if (sprite.hidden) return
        val particle = field[index]
        val effect = particle.effect!!
        val region = effectFrames[effect][particle.frame]
        val width = region.regionWidth * PX
        val height = region.regionHeight * PX
        sprite.setRegion(region)
        sprite.setSize(width, height)
        sprite.setOriginCenter()
        sprite.rotation = particle.rotation
        sprite.setPosition(NesPixelGrid.snap(particle.x) - width / 2f, NesPixelGrid.snap(particle.y) - height / 2f)
    }
}
