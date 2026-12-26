package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.GameLogger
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
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistBlast
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistGlowLook
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistJunkPiece
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistMotion
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistPose
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechPose
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechSide
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.loadStrip
import com.megaman.maverick.game.utils.misc.NesPixelGrid

/**
 * The explosion of a destroyed fist of the phase 3 mech ([WilyMechFistBlast]). It lives on its own, so it plays on when
 * the fist is gone and when the replacement comes out. It throws the junk pieces as [FallingPiece]s
 * ([FallingPieceDef.WILY_FIST_JUNK]; they blink, keep one look and fall off the screen) and draws the crack, the blast
 * and the embers. It hurts nobody and has no body. It goes when its last frame has ended, and at once on a level reset
 * (a player death), a room change and a gate that opens; the pieces end on their own life and their culling.
 *
 * The crack is the fist's own shape, so it is behind the room's tiles as the fist is: the tiles cut a stuck fist's
 * crack where they cut the fist. The blast and the embers are in front of the tiles and under Mega Man, so they never
 * hide a player who stood on the fist.
 */
class WilyMechFistExplosion(services: MegaServices) : MegaGameEntity(services), ISpritesEntity, IEventListener {

    companion object {
        const val TAG = "WilyMechFistExplosion"

        /** The spawn property that is true for a fist that was stuck in a wall or in the floor. */
        const val STUCK = "stuck"

        private const val CRACK_KEY = "crack"
        private const val BLAST_KEY = "blast"
        private const val PX = ConstVals.GAME_PX_PER_NES_PX
        private val EMBER_KEYS = kotlin.Array(WilyMechFistBlast.EMBERS) { "ember_$it" }
        private val PIECE_KEYS = WilyMechFistJunkPiece.entries.map { it.region }.distinct().toTypedArray()
        private val sideCrackFrames = Array<TextureRegion>()
        private val downCrackFrames = Array<TextureRegion>()
        private val diveRedFrames = Array<TextureRegion>()
        private val blastFrames = Array<TextureRegion>()
        private val emberFrames = Array<TextureRegion>()
    }

    override val eventKeyMask =
        objectSetOf<Any>(EventType.LEVEL_RESET, EventType.BEGIN_ROOM_TRANS, EventType.GATE_INIT_OPENING)

    private val center = Vector2()
    private var pose = WilyMechFistPose.SIDE
    private var side = WilyMechSide.LEFT
    private var age = 0f

    override fun getType() = EntityType.DECORATION

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        FallingPiece.load(
            services = services,
            keys = PIECE_KEYS,
            asset = TextureAsset.WILY_FINAL_BOSS
        )
        if (blastFrames.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.WILY_FINAL_BOSS.source)
            atlas.loadStrip(
                name = WilyMechFistBlast.SIDE_CRACK_REGION,
                tag = TAG,
                frames = WilyMechFistBlast.CRACK_FRAMES,
                width = WilyMechFistMotion.SIDE_CELL_WIDTH,
                height = WilyMechFistMotion.SIDE_CELL_HEIGHT,
                out = sideCrackFrames
            )
            atlas.loadStrip(
                name = WilyMechFistBlast.DOWN_CRACK_REGION,
                tag = TAG,
                frames = WilyMechFistBlast.CRACK_FRAMES,
                width = WilyMechFistMotion.DOWN_CELL_WIDTH,
                height = WilyMechFistMotion.DOWN_CELL_HEIGHT,
                out = downCrackFrames
            )
            atlas.loadStrip(
                name = WilyMechFistGlowLook.DIVE_BODY_REGION,
                tag = TAG,
                frames = WilyMechFistGlowLook.BODY_FRAMES,
                width = WilyMechFistMotion.DIVE_CELL_SIZE,
                height = WilyMechFistMotion.DIVE_CELL_SIZE,
                out = diveRedFrames
            )
            atlas.loadStrip(
                name = WilyMechFistBlast.BLAST_REGION,
                tag = TAG,
                frames = WilyMechFistBlast.BLAST_FRAMES,
                width = WilyMechFistBlast.BLAST_CELL,
                height = WilyMechFistBlast.BLAST_CELL,
                out = blastFrames
            )
            atlas.loadStrip(
                name = WilyMechFistBlast.EMBER_REGION,
                tag = TAG,
                frames = WilyMechFistBlast.EMBER_FRAMES,
                width = WilyMechFistBlast.EMBER_CELL,
                height = WilyMechFistBlast.EMBER_CELL,
                out = emberFrames
            )
        }
        super.init()
        addComponent(defineUpdatablesComponent())
        addComponent(defineSpritesComponent())
    }

    /**
     * @param spawnProps [ConstKeys.POSITION] the fist's center in game px, [ConstKeys.TYPE] its [WilyMechFistPose],
     * [ConstKeys.SIDE] its [WilyMechSide], [STUCK] true when it was stuck in a wall or in the floor.
     */
    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        center.set(spawnProps.get(ConstKeys.POSITION, Vector2::class)!!)
        pose = spawnProps.get(ConstKeys.TYPE, WilyMechFistPose::class)!!
        side = spawnProps.get(ConstKeys.SIDE, WilyMechSide::class)!!
        age = 0f
        throwPieces(spawnProps.get(STUCK, Boolean::class)!!)
        services.events.addListener(this)
    }

    /** Each piece starts where it sits on the fist and flies away from the fist's center. */
    private fun throwPieces(stuck: Boolean) {
        val angle = WilyMechFistBlast.lookAngle(
            pose = pose,
            side = side
        )
        WilyMechFistJunkPiece.entries.forEach { piece ->
            val place = WilyMechFistBlast.piecePlace(
                piece = piece,
                pose = pose,
                side = side,
                out = GameObjectPools.fetch(Vector2::class)
            )
            val velocity = WilyMechFistBlast.pieceVelocity(
                piece = piece,
                pose = pose,
                side = side,
                wasStuck = stuck,
                out = GameObjectPools.fetch(Vector2::class)
            )
            FallingPiece.spawn(
                def = FallingPieceDef.WILY_FIST_JUNK,
                key = piece.region,
                position = place.scl(PX).add(center),
                velocity = velocity.scl(ConstVals.PPM.toFloat()),
                angle = angle
            )
        }
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        services.events.removeListener(this)
    }

    override fun onEvent(event: Event) {
        destroy()
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        age += delta
        if (age >= WilyMechFistBlast.DURATION) destroy()
    })

    private fun defineSpritesComponent(): SpritesComponent {
        val builder = SpritesComponentBuilder()
        builder.sprite(
            key = CRACK_KEY,
            sprite = GameSprite(DrawingPriority(
                section = DrawingSection.BACKGROUND,
                value = WilyMechPose.FIST_DRAW_VALUE
            ))
        )
        builder.preProcess { _, sprite -> placeCrack(sprite) }
        builder.sprite(
            key = BLAST_KEY,
            sprite = GameSprite(DrawingPriority(
                section = DrawingSection.PLAYGROUND,
                value = 0
            ))
        )
        builder.preProcess { _, sprite -> placeBlast(sprite) }
        for (i in 0 until WilyMechFistBlast.EMBERS) {
            builder.sprite(
                key = EMBER_KEYS[i],
                sprite = GameSprite(DrawingPriority(
                    section = DrawingSection.PLAYGROUND,
                    value = 0
                ))
            )
            builder.preProcess { _, sprite ->
                placeEmber(
                    sprite = sprite,
                    index = i
                )
            }
        }
        return builder.build()
    }

    /**
     * The crack takes the place of the fist's picture: its cell lies where the fist's cell lay. An upright hand shows
     * the crack of a down fist turned over: the closed hand, on the wrist. A dive fist has no crack art: it stays
     * white-hot until the blast covers it.
     */
    private fun placeCrack(sprite: GameSprite) {
        val frame = WilyMechFistBlast.crackFrame(age)
        sprite.hidden = frame < 0
        if (sprite.hidden) return
        val upright = pose == WilyMechFistPose.UPRIGHT
        val down = pose == WilyMechFistPose.DOWN || upright
        val region = when {
            down -> downCrackFrames[frame]
            pose == WilyMechFistPose.DIVE -> diveRedFrames[WilyMechFistGlowLook.bodyFrame(redTime = 0f)]
            else -> sideCrackFrames[frame]
        }
        val centerInCellX = when {
            down -> WilyMechFistMotion.DOWN_CENTER_IN_CELL_X
            pose == WilyMechFistPose.DIVE -> WilyMechFistMotion.DIVE_CENTER_IN_CELL
            else -> WilyMechFistMotion.SIDE_CENTER_IN_CELL_X
        }
        val centerInCellY = when {
            down -> WilyMechFistMotion.DOWN_CENTER_IN_CELL_Y
            pose == WilyMechFistPose.DIVE -> WilyMechFistMotion.DIVE_CENTER_IN_CELL
            else -> WilyMechFistMotion.SIDE_CENTER_IN_CELL_Y
        }
        sprite.setRegion(region)
        sprite.setSize(region.regionWidth * PX, region.regionHeight * PX)
        sprite.setFlip(!down && side == WilyMechSide.RIGHT, upright)
        sprite.setPosition(
            NesPixelGrid.snap(center.x - centerInCellX * PX),
            NesPixelGrid.snap(center.y - (if (upright) centerInCellY else region.regionHeight - centerInCellY) * PX)
        )
    }

    /**
     * The blast of a down fist or an upright hand is the side one turned a quarter; a dive fist has the side one, as no
     * art turns by less. A right fist's is mirrored.
     */
    private fun placeBlast(sprite: GameSprite) {
        val frame = WilyMechFistBlast.blastFrame(age)
        sprite.hidden = frame < 0
        if (sprite.hidden) return
        val size = WilyMechFistBlast.BLAST_CELL * PX
        sprite.setRegion(blastFrames[frame])
        sprite.setSize(size, size)
        sprite.setOriginCenter()
        sprite.rotation = when (pose) {
            WilyMechFistPose.SIDE, WilyMechFistPose.DIVE -> 0f
            WilyMechFistPose.DOWN -> 90f
            WilyMechFistPose.UPRIGHT -> -90f
        }
        sprite.setFlip(side == WilyMechSide.RIGHT, false)
        sprite.setPosition(NesPixelGrid.snap(center.x - size / 2f), NesPixelGrid.snap(center.y - size / 2f))
    }

    private fun placeEmber(sprite: GameSprite, index: Int) {
        val frame = WilyMechFistBlast.emberFrame(
            index = index,
            age = age
        )
        sprite.hidden = frame < 0
        if (sprite.hidden) return
        val place = WilyMechFistBlast.emberPlace(
            index = index,
            age = age,
            isMirrored = side == WilyMechSide.RIGHT,
            out = GameObjectPools.fetch(Vector2::class)
        )
        val size = WilyMechFistBlast.EMBER_CELL * PX
        sprite.setRegion(emberFrames[frame])
        sprite.setSize(size, size)
        sprite.setPosition(
            NesPixelGrid.snap(center.x + place.x * PX - size / 2f),
            NesPixelGrid.snap(center.y + place.y * PX - size / 2f)
        )
    }
}
