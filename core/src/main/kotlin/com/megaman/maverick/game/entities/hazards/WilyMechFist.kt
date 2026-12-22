package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.damage.IDamageableEntity
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.events.Event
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
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistLane
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistMotion
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistPose
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistRam
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechPose
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechRamKind
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechSide
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechVeins
import com.megaman.maverick.game.entities.contracts.IHazard
import com.megaman.maverick.game.entities.contracts.IOwnable
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.explosions.Explosion
import com.megaman.maverick.game.entities.projectiles.Bullet
import com.megaman.maverick.game.entities.utils.hardMode
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.players.asPlayer
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.BodyLabel
import com.megaman.maverick.game.world.body.FixtureLabel
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getCenter
import com.megaman.maverick.game.world.body.hasFeetBlock
import kotlin.math.abs

/** The steps of a phase 3 fist ([WilyMechFist]). */
enum class WilyMechFistState {
    ENTERING, REST, MOVE_AWAY, AWAY, TELL, FLY, RISE_TRACK, HOLD, SLAM, LINE_UP, RAM_HOLD, RAM, STUCK, RETURN
}

/**
 * A rocket fist of the phase 3 mech (`WilyFinalBoss`), one per side, on a vein tether from the mech's wrist. The boss
 * commands it ([punch], [slam], [ram], [moveAway], [returnToRest], [releaseStuck]); the fist runs the motion of each command.
 *
 * The glow rule (owner, 2026-12-18): the fist hurts on touch while its rocket glow or its punch flame shows, and in the
 * same states it takes damage from Mega Man's shots. A stuck fist shows neither: it is safe and takes no damage.
 * The top plate (owner, 2026-12-20): the fist's top is a platform for its whole life, drawn as a grate plate, and never
 * hurts; a rider rides it wherever it moves. A fist whose health runs out explodes; its plate goes with it.
 */
class WilyMechFist(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ISpritesEntity, IDamagerEntity,
    IDamageableEntity, IHazard, IOwnable<WilyFinalBoss> {

    companion object {
        const val TAG = "WilyMechFist"

        const val ROCKET_GLOW = "rocket_glow"
        const val FLAME = "flame"

        /** The grate plate on the fist's top: 4 pieces of the arena platform art (`fx/platform`), 8 art px tall. */
        val TOP_PLATE_KEYS = arrayOf("top_plate_0", "top_plate_1", "top_plate_2", "top_plate_3")

        /** The fist takes this many buster shots; another weapon's shot counts 2. */
        const val MAX_HEALTH = 6
        private const val DAMAGE_BLINK_DUR = 0.3f
        private const val DAMAGE_BLINK_INTERVAL = 0.05f

        private const val MOVE_AWAY_DUR = 0.5f
        const val TELL_DUR = 0.4f
        private const val TELL_BLINK_INTERVAL = 0.05f
        const val STUCK_DUR = 2f

        /** The slam: the down fist rises and tracks Mega Man, holds (the aim locks), slams, and sticks in the floor. */
        const val RISE_TRACK_DUR = 1.2f
        const val HOLD_DUR = 0.4f
        const val FLOOR_STUCK_DUR = 1f
        private const val TRACK_SPEED = 10f
        private const val SLAM_SPEED = 18f

        /** Speeds in tiles per second. */
        private const val FLY_SPEED = 14f
        private const val FLY_SPEED_HARD = 16f
        private const val RETURN_SPEED = 10f
        private const val ENTRY_SPEED = 8f
        private const val ART_PX_PER_TILE = ConstVals.PPM / ConstVals.GAME_PX_PER_NES_PX

        private const val GLOW_FRAMES = 4
        private const val GLOW_FRAME_DUR = 0.08f
        private const val GLOW_CELL_LONG = 64
        private const val GLOW_CELL_SHORT = 32

        private const val FLAME_FRAMES = 4
        private const val FLAME_FRAME_DUR = 0.05f
        private const val FLAME_CELL_WIDTH = 32
        private const val FLAME_CELL_HEIGHT = 48
        private const val LIGHT_FRAMES = 5
        private const val LIT_FRAME = 4

        /** The dust at the surface that a fist hits; drawn for a surface on its right edge. */
        private const val DUST = "impact_dust"
        private const val DUST_FRAMES = 4
        private const val DUST_FRAME_DUR = 0.08f
        private const val DUST_CELL_SIZE = 32

        /** The tether joints: always 4 (owner, 2026-12-20), shown and hurting for the fist's whole life. */
        private const val TETHER_JOINTS = 4
        private val TETHER_KEYS = Array(TETHER_JOINTS) { "tether_$it" }

        /**
         * The rest layout of the joints, in art px from the fist's center (x outward): a row in the notch under the
         * cuff, their lower halves under the fist's bottom, inside the space where the resting fist already hurts; a
         * down fist over the wrist (a slam's rise) shows the row under its knuckles.
         */
        private const val TETHER_REST_INNER_X = 4f
        private const val TETHER_REST_STEP_X = 6f
        private const val TETHER_REST_Y = 20.5f
        private const val TETHER_REST_DOWN_Y = 25f

        /**
         * Art px over which the joints move from the rest layout to the path: of the fist from its rest place, and of
         * the wrist's clearance beside or under the fist (a wrist over the fist's top counts none: a tell keeps the
         * rest layout, and no joint comes over the top plate).
         */
        private const val TETHER_REST_BLEND = 48f
        private const val TETHER_LINE_BLEND = 32f
        private const val TETHER_PATH_POINTS = 7

        /**
         * A joint slides between the rest layout and its place on the line at most [TETHER_FIST_STEP_RATIO] times the
         * fist's own step in a frame, plus [TETHER_JOINT_SPEED] art px a second, so a long slide along the path (around
         * the fist, or while the fist holds still) does not fling it faster than the fist. A joint that lags stays on
         * the path, so it is never behind the fist. When the fist turns (slam, return), each joint slides from the old
         * pose's layout to the new one under the same cap.
         */
        private const val TETHER_FIST_STEP_RATIO = 2f
        private const val TETHER_JOINT_SPEED = 120f

        /** The plate on the top: [BLOCK_HEIGHT] tiles (8 art px), the band of the fist where the damager does not reach. */
        private const val BLOCK_HEIGHT = 0.25f

        /**
         * Art px of each side of the fist where the damager does not reach: the feet (half a tile) leave the plate while
         * the body (a tile) still overlaps the fist by a quarter tile, so a walk off the edge never hurts.
         */
        private const val DAMAGER_SIDE_INSET = 4f

        /** The plate art: rows 0-3 and 12-15 of the 32 x 16 platform; cols 0-29 and 6-31 (side), 0-20 and 9-31 (down). */
        private const val PLATE_REGION = "phase_3/mech/fx/platform"
        private const val PLATE_ROWS = 4
        private const val PLATE_BOTTOM_ROW = 12
        private const val PLATE_SIDE_LEFT_COLS = 30
        private const val PLATE_SIDE_RIGHT_FROM = 6
        private const val PLATE_DOWN_LEFT_COLS = 21
        private const val PLATE_DOWN_RIGHT_FROM = 9
        private const val PLATE_ART_WIDTH = 32
        private const val IMPACT_SHAKE_DUR = 0.25f
        private const val IMPACT_SHAKE_INTERVAL = 0.05f
        private const val IMPACT_SHAKE = 0.002f

        /** The side fist in the 5 light levels of the stand-up; frame 4 is lit. */
        const val SIDE_LIGHT = "phase_3/mech/fist/light"
        private const val SIDE_TELL = "phase_3/mech/fist/tell"
        private const val SIDE_STUCK = "phase_3/mech/fist/stuck_wall"
        private const val SIDE_GLOW = "phase_3/mech/fist/glow"
        private const val SIDE_FLAME = "phase_3/mech/fist/flame"
        const val DOWN_TELL = "phase_3/mech/fist_down/tell"
        private const val DOWN_STUCK = "phase_3/mech/fist_down/stuck_floor"
        private const val DOWN_GLOW = "phase_3/mech/fist_down/glow"
        private const val DUST_REGION = "phase_3/mech/fx/impact_dust"

        private val sideLitFrames = Array<TextureRegion>()
        private val sideTellFrames = Array<TextureRegion>()
        private val sideGlowFrames = Array<TextureRegion>()
        private val flameFrames = Array<TextureRegion>()
        private val downTellFrames = Array<TextureRegion>()
        private val downGlowFrames = Array<TextureRegion>()
        private val dustFrames = Array<TextureRegion>()
        private val tetherJoint = Array<TextureRegion>()

        /** The plate pieces: top left, top right, bottom left, bottom right; per pose (side, down). */
        private val sidePlatePieces = Array<TextureRegion>()
        private val downPlatePieces = Array<TextureRegion>()
        private val regions = ObjectMap<String, TextureRegion>()
    }

    override var owner: WilyFinalBoss? = null

    var side = WilyMechSide.LEFT
        private set
    var state = WilyMechFistState.REST
        private set
    var lane = WilyMechFistLane.HIGH
        private set
    var pose = WilyMechFistPose.SIDE
        private set
    var health = MAX_HEALTH
        private set

    /** True while the fist hurts on touch and can be hurt: its glow or its flame shows. */
    val hurts: Boolean
        get() = glowShown() || flameShown()

    override val invincible: Boolean
        get() = !hurts || !damageBlinkTimer.isFinished()

    /** The fist's center in art px of the standing mech ([WilyMechFistMotion]). */
    private val center = Vector2()
    private val moveFrom = Vector2()
    private val room = GameRectangle()
    private val stateTimer = Timer()
    private val damageBlinkTimer = Timer(DAMAGE_BLINK_DUR)
    private var holdsStuck = false
    private val ram = WilyMechFistRam()
    private var ramStuckDuration = 0f
    private var clock = 0f
    private var block: Block? = null
    private val tetherJoints = Array<WilyMechFistTetherJoint>()
    private var tetherPoseFrom = WilyMechFistPose.SIDE
    private val tetherPoseBlends = FloatArray(TETHER_JOINTS)
    private val tetherWeights = FloatArray(TETHER_JOINTS)
    private var tetherRestAlong = 0f
    private var tetherLineAlong = 0f
    private val tetherFrom = Vector2()
    private val tetherShown = Array<Vector2>(TETHER_JOINTS).apply { repeat(TETHER_JOINTS) { add(Vector2()) } }
    private val tetherLastCenter = Vector2()
    private val tetherBox = GameRectangle()
    private val tetherPath = Array<Vector2>(TETHER_PATH_POINTS).apply { repeat(TETHER_PATH_POINTS) { add(Vector2()) } }
    private var tetherPathSize = 0
    private var clipFrom = 0f
    private var clipTo = 1f

    /** The room's grounds (the boss's owned rectangles): a slam sticks in the highest one under the fist. */
    private var grounds: Array<GameRectangle>? = null
    private var slamFloorTop = 0f

    /** Seconds since the fist hit a wall or the floor: the impact dust plays from 0. */
    private var timeSinceImpact = Float.MAX_VALUE
    private lateinit var damagerFixture: Fixture
    private lateinit var damageableFixture: Fixture

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.WILY_FINAL_BOSS.source)
            val sideCellWidth = WilyMechFistMotion.SIDE_CELL_WIDTH
            val sideCellHeight = WilyMechFistMotion.SIDE_CELL_HEIGHT
            val light = atlas.findRegion(SIDE_LIGHT)
            for (i in 0 until LIGHT_FRAMES) sideLitFrames.add(
                TextureRegion(light, i * sideCellWidth, 0, sideCellWidth, sideCellHeight)
            )
            val tell = atlas.findRegion(SIDE_TELL)
            for (i in 0 until 2) sideTellFrames.add(
                TextureRegion(tell, i * sideCellWidth, 0, sideCellWidth, sideCellHeight)
            )
            regions.put(SIDE_STUCK, atlas.findRegion(SIDE_STUCK))
            val glow = atlas.findRegion(SIDE_GLOW)
            for (i in 0 until GLOW_FRAMES) sideGlowFrames.add(
                TextureRegion(glow, i * GLOW_CELL_SHORT, 0, GLOW_CELL_SHORT, GLOW_CELL_LONG)
            )
            val flame = atlas.findRegion(SIDE_FLAME)
            for (i in 0 until FLAME_FRAMES) flameFrames.add(
                TextureRegion(flame, i * FLAME_CELL_WIDTH, 0, FLAME_CELL_WIDTH, FLAME_CELL_HEIGHT)
            )
            val downTell = atlas.findRegion(DOWN_TELL)
            for (i in 0 until 2) downTellFrames.add(
                TextureRegion(
                    downTell,
                    i * WilyMechFistMotion.DOWN_CELL_WIDTH,
                    0,
                    WilyMechFistMotion.DOWN_CELL_WIDTH,
                    WilyMechFistMotion.DOWN_CELL_HEIGHT
                )
            )
            regions.put(DOWN_STUCK, atlas.findRegion(DOWN_STUCK))
            val downGlow = atlas.findRegion(DOWN_GLOW)
            for (i in 0 until GLOW_FRAMES) downGlowFrames.add(
                TextureRegion(downGlow, i * GLOW_CELL_LONG, 0, GLOW_CELL_LONG, GLOW_CELL_SHORT)
            )
            val dust = atlas.findRegion(DUST_REGION)
            for (i in 0 until DUST_FRAMES) dustFrames.add(
                TextureRegion(dust, i * DUST_CELL_SIZE, 0, DUST_CELL_SIZE, DUST_CELL_SIZE)
            )
            val plate = atlas.findRegion(PLATE_REGION)
            addPlatePieces(
                plate = plate,
                leftCols = PLATE_SIDE_LEFT_COLS,
                rightFrom = PLATE_SIDE_RIGHT_FROM,
                out = sidePlatePieces
            )
            addPlatePieces(
                plate = plate,
                leftCols = PLATE_DOWN_LEFT_COLS,
                rightFrom = PLATE_DOWN_RIGHT_FROM,
                out = downPlatePieces
            )
            tetherJoint.add(
                TextureRegion(
                    atlas.findRegion(WilyMechVeins.JOINT_REGION),
                    WilyMechVeins.DIM_FRAME * WilyMechVeins.JOINT_CELL_SIZE,
                    0,
                    WilyMechVeins.JOINT_CELL_SIZE,
                    WilyMechVeins.JOINT_CELL_SIZE
                )
            )
        }
        super.init()
        addComponent(defineBodyComponent())
        addComponent(defineSpritesComponent())
        addComponent(UpdatablesComponent({ delta -> update(delta) }))
    }

    private fun addPlatePieces(plate: TextureRegion, leftCols: Int, rightFrom: Int, out: Array<TextureRegion>) {
        for (row in intArrayOf(0, PLATE_BOTTOM_ROW)) {
            out.add(TextureRegion(plate, 0, row, leftCols, PLATE_ROWS))
            out.add(TextureRegion(plate, rightFrom, row, PLATE_ART_WIDTH - rightFrom, PLATE_ROWS))
        }
    }

    /**
     * @param spawnProps [ConstKeys.OWNER] the boss, [ConstKeys.ROOM] the boss room, [ConstKeys.BLOCKS] the room's
     * grounds (an `Array<GameRectangle>` that the boss owns), [ConstKeys.SIDE] its [WilyMechSide], [ConstKeys.ENTER]
     * true for a replacement that flies in from above its top corner (else it spawns at rest).
     */
    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        owner = spawnProps.get(ConstKeys.OWNER, WilyFinalBoss::class)!!
        room.set(spawnProps.get(ConstKeys.ROOM, GameRectangle::class)!!)
        @Suppress("UNCHECKED_CAST")
        grounds = spawnProps.get(ConstKeys.BLOCKS) as Array<GameRectangle>
        side = spawnProps.get(ConstKeys.SIDE, WilyMechSide::class)!!
        health = MAX_HEALTH
        pose = WilyMechFistPose.SIDE
        timeSinceImpact = Float.MAX_VALUE
        damageBlinkTimer.setToEnd()
        holdsStuck = false
        clock = 0f
        lane = WilyMechFistLane.HIGH
        val enters = spawnProps.getOrDefault(ConstKeys.ENTER, false, Boolean::class)
        if (enters) {
            center.set(restX(), WilyMechFistMotion.ENTRY_Y)
            state = WilyMechFistState.ENTERING
            services.audio.playSound(SoundAsset.JET_SOUND, false)
        } else {
            center.set(restX(), WilyMechFistMotion.REST_Y)
            state = WilyMechFistState.REST
        }
        tetherPoseFrom = WilyMechFistPose.SIDE
        tetherPoseBlends.fill(1f)
        tetherLastCenter.set(center)
        val weight = tetherWeightTarget(pose)
        for (i in 0 until TETHER_JOINTS) {
            tetherWeights[i] = weight
            pointOnTetherPath(tetherAlong(i, pose, weight), tetherShown[i])
        }
        placeBody()
        applyFixtures()
        spawnBlock()
        spawnTetherJoints()
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        destroyBlock()
        for (i in 0 until tetherJoints.size) tetherJoints[i].destroy()
        tetherJoints.clear()
        owner = null
        grounds = null
    }

    /** Starts a punch from rest: the tell (the lane locks), the flight across the room, the stick, the return. */
    fun punch(lane: WilyMechFistLane, holdsStuck: Boolean) {
        check(state == WilyMechFistState.REST) { "$TAG: punch() in state $state; a fist punches only from rest" }
        this.lane = lane
        this.holdsStuck = holdsStuck
        moveFrom.set(center)
        goTo(
            state = WilyMechFistState.TELL,
            duration = TELL_DUR
        )
    }

    /**
     * Starts a slam from rest: the fist turns knuckles down, rises and tracks Mega Man, holds (the aim locks), slams
     * into the floor under it and sticks there; [holdsStuck] keeps it stuck until [releaseStuck].
     */
    fun slam(holdsStuck: Boolean) {
        check(state == WilyMechFistState.REST) { "$TAG: slam() in state $state; a fist slams only from rest" }
        this.holdsStuck = holdsStuck
        turnTo(WilyMechFistPose.DOWN)
        goTo(
            state = WilyMechFistState.RISE_TRACK,
            duration = RISE_TRACK_DUR
        )
    }

    /**
     * Starts a ram from rest or from the moved-away place: the fist lines up with Mega Man, holds (the aim locks), flies
     * its course ([WilyMechFistRam]) and sticks in the far wall for [stuckDuration].
     */
    fun ram(kind: WilyMechRamKind, stuckDuration: Float) {
        check(canRam()) { "$TAG: ram() in state $state; a fist rams only from rest or from its moved-away place" }
        holdsStuck = false
        ramStuckDuration = stuckDuration
        ram.start(kind)
        goTo(
            state = WilyMechFistState.LINE_UP,
            duration = WilyMechFistRam.LINE_UP_DUR
        )
    }

    fun canRam() = state == WilyMechFistState.REST || state == WilyMechFistState.AWAY

    /** A punch or a slam that was told to hold stays stuck until this call; then it returns. */
    fun releaseStuck() {
        holdsStuck = false
        if (state == WilyMechFistState.STUCK) startReturn()
    }

    /** The resting fist moves up and out of its wall, so that a punch from the other side has the whole wall. */
    fun moveAway() {
        check(state == WilyMechFistState.REST) { "$TAG: moveAway() in state $state" }
        moveFrom.set(center)
        goTo(
            state = WilyMechFistState.MOVE_AWAY,
            duration = MOVE_AWAY_DUR
        )
    }

    /** A fist that moved away returns to its rest place. */
    fun returnToRest() {
        if (state == WilyMechFistState.MOVE_AWAY || state == WilyMechFistState.AWAY) startReturn()
    }

    /** True while the fist is out of the space of its wall: moved away, or not on its side's wall at all. */
    fun clearOfWall() = state == WilyMechFistState.AWAY

    /** True while a live player stands on the fist's top plate. */
    fun ridden(): Boolean {
        val block = block ?: return false
        return players.anyLive { it is IBodyEntity && it.body.hasFeetBlock(block) }
    }

    private fun update(delta: Float) {
        if (owner!!.frozen) {
            applyFixtures()
            moveTetherJoints(delta)
            return
        }
        clock += delta
        if (timeSinceImpact < Float.MAX_VALUE) timeSinceImpact += delta
        damageBlinkTimer.update(delta)
        stateTimer.update(delta)
        when (state) {
            WilyMechFistState.ENTERING ->
                if (stepToRest(tilesPerSecond = ENTRY_SPEED, delta = delta)) state = WilyMechFistState.REST

            WilyMechFistState.REST, WilyMechFistState.AWAY -> {}

            WilyMechFistState.MOVE_AWAY -> {
                lerpFromTo(
                    x = mirrorX(WilyMechFistMotion.MOVE_AWAY_X),
                    y = WilyMechFistMotion.MOVE_AWAY_Y
                )
                if (stateTimer.isFinished()) state = WilyMechFistState.AWAY
            }

            WilyMechFistState.TELL -> {
                lerpFromTo(
                    x = restX(),
                    y = WilyMechFistMotion.laneCenterY(lane)
                )
                if (stateTimer.isFinished()) {
                    state = WilyMechFistState.FLY
                    services.audio.playSound(SoundAsset.JET_SOUND, false)
                }
            }

            WilyMechFistState.FLY -> {
                val speed = if (services.gameState.hardMode) FLY_SPEED_HARD else FLY_SPEED
                val arrived = stepToward(
                    x = mirrorX(WilyMechFistMotion.stuckCenterX(lane)),
                    y = WilyMechFistMotion.laneCenterY(lane),
                    tilesPerSecond = speed,
                    delta = delta
                )
                if (arrived) stick(STUCK_DUR)
            }

            WilyMechFistState.RISE_TRACK -> {
                stepToward(
                    x = trackX(),
                    y = WilyMechFistMotion.slamTrackCenterY(),
                    tilesPerSecond = TRACK_SPEED,
                    delta = delta
                )
                if (stateTimer.isFinished()) goTo(
                    state = WilyMechFistState.HOLD,
                    duration = HOLD_DUR
                )
            }

            WilyMechFistState.HOLD -> if (stateTimer.isFinished()) {
                slamFloorTop = floorTopUnder()
                state = WilyMechFistState.SLAM
                services.audio.playSound(SoundAsset.JET_SOUND, false)
            }

            WilyMechFistState.SLAM -> {
                val arrived = stepToward(
                    x = center.x,
                    y = WilyMechFistMotion.slamStuckCenterY(slamFloorTop),
                    tilesPerSecond = SLAM_SPEED,
                    delta = delta
                )
                if (arrived) stick(FLOOR_STUCK_DUR)
            }

            WilyMechFistState.LINE_UP -> lineUpRam(delta)

            WilyMechFistState.RAM_HOLD -> if (stateTimer.isFinished()) {
                state = WilyMechFistState.RAM
                services.audio.playSound(SoundAsset.JET_SOUND, false)
            }

            WilyMechFistState.RAM -> {
                val speed = if (services.gameState.hardMode) WilyMechFistRam.SPEED_HARD else WilyMechFistRam.SPEED
                val arrived = ram.advance(
                    position = center,
                    step = speed * ART_PX_PER_TILE * delta
                )
                if (arrived) stick(ramStuckDuration)
            }

            WilyMechFistState.STUCK -> if (!holdsStuck && stateTimer.isFinished()) startReturn()

            WilyMechFistState.RETURN ->
                if (stepToRest(tilesPerSecond = RETURN_SPEED, delta = delta)) state = WilyMechFistState.REST
        }
        placeBody()
        applyFixtures()
        moveTetherJoints(delta)
    }

    private fun mirrorX(x: Float) = WilyMechFistMotion.mirrorX(
        x = x,
        side = side
    )

    private fun restX() = mirrorX(WilyMechFistMotion.REST_X)

    private fun stepToRest(tilesPerSecond: Float, delta: Float) = stepToward(
        x = restX(),
        y = WilyMechFistMotion.REST_Y,
        tilesPerSecond = tilesPerSecond,
        delta = delta
    )

    private fun goTo(state: WilyMechFistState, duration: Float) {
        this.state = state
        stateTimer.resetDuration(duration)
    }

    private fun stepToward(x: Float, y: Float, tilesPerSecond: Float, delta: Float) =
        WilyMechFistMotion.stepToward(
            position = center,
            targetX = x,
            targetY = y,
            step = tilesPerSecond * ART_PX_PER_TILE * delta
        )

    private fun lerpFromTo(x: Float, y: Float) {
        val t = stateTimer.getRatio()
        center.set(moveFrom.x + (x - moveFrom.x) * t, moveFrom.y + (y - moveFrom.y) * t)
    }

    /** The fist follows Mega Man to its line-up place; at the end of the time its aim locks. */
    private fun lineUpRam(delta: Float) {
        val player = targetPlayer.body.getCenter()
        val playerX = WilyMechFistMotion.toArtX(
            room = room,
            gameX = player.x
        )
        val playerY = WilyMechFistMotion.toArtY(
            room = room,
            gameY = player.y
        )
        val place = ram.lineUpPlace(
            side = side,
            playerY = playerY,
            out = GameObjectPools.fetch(Vector2::class)
        )
        stepToward(
            x = place.x,
            y = place.y,
            tilesPerSecond = WilyMechFistRam.LINE_UP_SPEED,
            delta = delta
        )
        if (!stateTimer.isFinished()) return
        ram.lock(
            side = side,
            from = center,
            playerX = playerX,
            playerY = playerY
        )
        services.audio.playSound(SoundAsset.CAPSULE_AIM_LOCK_SOUND, false)
        goTo(
            state = WilyMechFistState.RAM_HOLD,
            duration = WilyMechFistRam.HOLD_DUR
        )
    }

    /** Mega Man's x in art px, between the walls: the slam tracks him. */
    private fun trackX(): Float {
        val playerX = WilyMechFistMotion.toArtX(
            room = room,
            gameX = targetPlayer.body.getCenter().x
        )
        return playerX.coerceIn(WilyMechFistMotion.SLAM_MIN_X, WilyMechFistMotion.SLAM_MAX_X)
    }

    /** The art y of the highest ground top under the fist: the floor, a bump or a wall step. */
    private fun floorTopUnder(): Float {
        val half = WilyMechFistMotion.FIST_SHORT / 2f
        val grounds = grounds!!
        var top = Float.MAX_VALUE
        for (i in 0 until grounds.size) {
            val ground = grounds[i]
            val left = WilyMechFistMotion.toArtX(
                room = room,
                gameX = ground.getX()
            )
            val right = WilyMechFistMotion.toArtX(
                room = room,
                gameX = ground.getMaxX()
            )
            if (right <= center.x - half || left >= center.x + half) continue
            val groundTop = WilyMechFistMotion.toArtY(
                room = room,
                gameY = ground.getMaxY()
            )
            if (groundTop < top) top = groundTop
        }
        if (top == Float.MAX_VALUE) throw IllegalStateException(
            "$TAG: no ground under a slam at art x ${center.x}; the room needs lazor_ground_N under the whole floor"
        )
        return top
    }

    /** The wall or the floor hit: a thwomp, a short camera shake and the dust. */
    private fun stick(duration: Float) {
        goTo(
            state = WilyMechFistState.STUCK,
            duration = duration
        )
        timeSinceImpact = 0f
        services.audio.playSound(SoundAsset.SMB3_THWOMP_SOUND, false)
        val slammed = pose == WilyMechFistPose.DOWN
        services.events.submitEvent(
            Event(
                EventType.SHAKE_CAM, props(
                    ConstKeys.DURATION pairTo IMPACT_SHAKE_DUR,
                    ConstKeys.INTERVAL pairTo IMPACT_SHAKE_INTERVAL,
                    ConstKeys.X pairTo if (slammed) 0f else IMPACT_SHAKE * ConstVals.PPM,
                    ConstKeys.Y pairTo if (slammed) IMPACT_SHAKE * ConstVals.PPM else 0f
                )
            )
        )
    }

    /** The return is in the side pose, from wherever the fist is. */
    private fun startReturn() {
        turnTo(WilyMechFistPose.SIDE)
        state = WilyMechFistState.RETURN
    }

    /** The art turns at once; the joints slide to the new pose's layout ([moveTetherJoints]). */
    private fun turnTo(pose: WilyMechFistPose) {
        if (pose == this.pose) return
        tetherPoseFrom = this.pose
        tetherPoseBlends.fill(0f)
        this.pose = pose
    }

    private fun spawnTetherJoints() {
        for (i in 0 until TETHER_JOINTS) {
            val joint = MegaEntityFactory.fetch(WilyMechFistTetherJoint::class)!!
            joint.spawn(
                props(
                    ConstKeys.OWNER pairTo this,
                    ConstKeys.CENTER pairTo tetherJointGameCenter(i)
                )
            )
            tetherJoints.add(joint)
        }
    }

    /**
     * Slides each joint's weight toward [tetherWeightTarget], and after a turn from the old pose's layout to the new
     * one, no faster than the cap of [TETHER_JOINT_SPEED].
     */
    private fun moveTetherJoints(delta: Float) {
        val maxStep = TETHER_FIST_STEP_RATIO * tetherLastCenter.dst(center) + TETHER_JOINT_SPEED * delta
        tetherLastCenter.set(center)
        val target = tetherWeightTarget(pose)
        for (i in 0 until tetherJoints.size) {
            val oldWeight = tetherWeights[i]
            tetherAlong(i, pose, 0f)
            val arc = abs(tetherLineAlong - tetherRestAlong)
            val maxChange = if (arc > maxStep) maxStep / arc else 1f
            tetherWeights[i] += MathUtils.clamp(target - tetherWeights[i], -maxChange, maxChange)
            val shown = pointOnTetherPath(
                tetherRestAlong + (tetherLineAlong - tetherRestAlong) * tetherWeights[i], tetherShown[i]
            )
            if (tetherPoseBlends[i] < 1f) {
                val from = pointOnTetherPath(tetherAlong(i, tetherPoseFrom, oldWeight), tetherFrom)
                val apart = from.dst(shown)
                val blend = if (apart <= maxStep) 1f else minOf(1f, tetherPoseBlends[i] + maxStep / apart)
                tetherPoseBlends[i] = blend
                shown.set(from.x + (shown.x - from.x) * blend, from.y + (shown.y - from.y) * blend)
            }
            tetherJoints[i].body.setCenter(tetherJointGameCenter(i))
        }
    }

    private fun tetherJointGameCenter(index: Int): Vector2 {
        val art = tetherJointCenter(index, GameObjectPools.fetch(Vector2::class))
        return WilyMechFistMotion.toGame(
            room = room,
            artX = art.x,
            artY = art.y,
            out = GameObjectPools.fetch(Vector2::class)
        )
    }

    /** The center of tether joint [index] in art px, on whole art px; the sprite and the hazard both use it. */
    private fun tetherJointCenter(index: Int, out: Vector2): Vector2 {
        val shown = tetherShown[index]
        return out.set(MathUtils.round(shown.x).toFloat(), MathUtils.round(shown.y).toFloat())
    }

    /**
     * The place of joint [index] for [pose], as a distance along [tetherPath], which this fills: the 4 joints spread evenly along the tether's path from the wrist to the nozzle (a side
     * fist's outer side, a down fist's top), which wraps around the fist's outline where a straight line would pass
     * behind the fist. Near rest, or while the fist covers the wrist, they slide on along the path, which goes on down
     * the fist's outer side and along its bottom to the rest layout; on or outside the outline, never behind the fist.
     */
    private fun tetherAlong(index: Int, pose: WilyMechFistPose, weight: Float): Float {
        val outward = if (side == WilyMechSide.LEFT) -1f else 1f
        val wristX = mirrorX(WilyMechFistMotion.WRIST_X)
        val wristY = WilyMechFistMotion.WRIST_Y
        val down = pose == WilyMechFistPose.DOWN
        val halfWidth = (if (down) WilyMechFistMotion.FIST_SHORT else WilyMechFistMotion.FIST_LONG) / 2f
        val halfHeight = (if (down) WilyMechFistMotion.FIST_LONG else WilyMechFistMotion.FIST_SHORT) / 2f
        tetherBox.set(center.x - halfWidth, center.y - halfHeight, 2f * halfWidth, 2f * halfHeight)
        val restY = center.y + if (down) TETHER_REST_DOWN_Y else TETHER_REST_Y
        val length = buildTetherPath(
            wristX = wristX,
            wristY = wristY,
            outward = outward,
            down = down,
            restY = restY
        )
        val toCorner = if (down) halfWidth + restY - tetherBox.getY() else restY - center.y
        tetherRestAlong = length + toCorner + halfWidth - TETHER_REST_INNER_X - TETHER_REST_STEP_X * index
        tetherLineAlong = length * index / (TETHER_JOINTS - 1f)
        return tetherRestAlong + (tetherLineAlong - tetherRestAlong) * weight
    }

    /**
     * How far the joints are from the rest layout (0) to the path (1) for [pose]: by the fist's distance from its rest
     * place and by the wrist's clearance beside or under the fist.
     */
    private fun tetherWeightTarget(pose: WilyMechFistPose): Float {
        val down = pose == WilyMechFistPose.DOWN
        val halfWidth = (if (down) WilyMechFistMotion.FIST_SHORT else WilyMechFistMotion.FIST_LONG) / 2f
        val halfHeight = (if (down) WilyMechFistMotion.FIST_LONG else WilyMechFistMotion.FIST_SHORT) / 2f
        val wristX = mirrorX(WilyMechFistMotion.WRIST_X)
        val clearanceX = maxOf(center.x - halfWidth - wristX, 0f, wristX - center.x - halfWidth)
        val clearanceY = maxOf(0f, WilyMechFistMotion.WRIST_Y - center.y - halfHeight)
        val clearance = Vector2.len(clearanceX, clearanceY)
        val fromRest = Vector2.dst(center.x, center.y, restX(), WilyMechFistMotion.REST_Y)
        return minOf(
            MathUtils.clamp(fromRest / TETHER_REST_BLEND, 0f, 1f),
            MathUtils.clamp(clearance / TETHER_LINE_BLEND, 0f, 1f)
        )
    }

    /**
     * Fills [tetherPath] from the wrist to the nozzle on [tetherBox] (art px, y down) and returns its length: straight,
     * or over the nozzle edge's corner, or over two corners, always around the outward side (a down fist) or around the
     * wrist's side of the nozzle (a side fist), so the path never flips sides. A wrist inside the box gives a straight
     * path; the rest layout covers that case. Past the nozzle the path goes on down the outer side to [restY] and in
     * along the bottom to the rest layout.
     */
    private fun buildTetherPath(wristX: Float, wristY: Float, outward: Float, down: Boolean, restY: Float): Float {
        val box = tetherBox
        val edgeX = if (outward < 0f) box.getX() else box.getMaxX()
        val innerX = if (outward < 0f) box.getMaxX() else box.getX()
        val nozzleX = if (down) center.x else edgeX
        val nozzleY = if (down) box.getY() else center.y
        val firstX: Float
        val firstY: Float
        val secondX: Float
        val secondY: Float
        if (down) {
            firstX = edgeX
            firstY = box.getY()
            secondX = edgeX
            secondY = box.getMaxY()
        } else {
            firstX = edgeX
            firstY = if (wristY < nozzleY) box.getY() else box.getMaxY()
            secondX = innerX
            secondY = firstY
        }
        tetherPathSize = 0
        tetherPath[tetherPathSize++].set(wristX, wristY)
        if (crossesTetherBox(wristX, wristY, nozzleX, nozzleY)) {
            if (crossesTetherBox(wristX, wristY, firstX, firstY)) tetherPath[tetherPathSize++].set(secondX, secondY)
            tetherPath[tetherPathSize++].set(firstX, firstY)
        }
        tetherPath[tetherPathSize++].set(nozzleX, nozzleY)
        var length = 0f
        for (i in 1 until tetherPathSize) length += tetherPath[i - 1].dst(tetherPath[i])
        if (down) tetherPath[tetherPathSize++].set(edgeX, box.getY())
        tetherPath[tetherPathSize++].set(edgeX, restY)
        tetherPath[tetherPathSize++].set(center.x - (edgeX - center.x), restY)
        return length
    }

    private fun pointOnTetherPath(distance: Float, out: Vector2): Vector2 {
        var left = distance
        for (i in 1 until tetherPathSize) {
            val from = tetherPath[i - 1]
            val to = tetherPath[i]
            val segment = from.dst(to)
            if (left <= segment || i == tetherPathSize - 1) {
                val t = if (segment == 0f) 0f else MathUtils.clamp(left / segment, 0f, 1f)
                return out.set(from.x + (to.x - from.x) * t, from.y + (to.y - from.y) * t)
            }
            left -= segment
        }
        return out.set(tetherPath[0])
    }

    /** True when the segment passes through the inside of [tetherBox] (Liang-Barsky); along an edge does not. */
    private fun crossesTetherBox(fromX: Float, fromY: Float, toX: Float, toY: Float): Boolean {
        val inset = 0.01f
        val box = tetherBox
        val dx = toX - fromX
        val dy = toY - fromY
        clipFrom = 0f
        clipTo = 1f
        return clipEdge(-dx, fromX - box.getX() - inset) &&
            clipEdge(dx, box.getMaxX() - inset - fromX) &&
            clipEdge(-dy, fromY - box.getY() - inset) &&
            clipEdge(dy, box.getMaxY() - inset - fromY) &&
            clipFrom < clipTo
    }

    private fun clipEdge(p: Float, q: Float): Boolean {
        if (p == 0f) return q > 0f
        val r = q / p
        if (p < 0f) {
            if (r > clipTo) return false
            if (r > clipFrom) clipFrom = r
        } else {
            if (r < clipFrom) return false
            if (r < clipTo) clipTo = r
        }
        return true
    }

    /** The platform on the fist's whole top, for the fist's whole life: it follows the top ([moveBlock]). */
    private fun spawnBlock() {
        val top = blockBounds(GameObjectPools.fetch(GameRectangle::class))
        val block = MegaEntityFactory.fetch(Block::class)!!
        block.spawn(
            props(
                ConstKeys.OWNER pairTo this,
                ConstKeys.BLOCK_FILTERS pairTo TAG,
                ConstKeys.FIXTURE_LABELS pairTo objectSetOf(
                    FixtureLabel.NO_SIDE_TOUCHIE,
                    FixtureLabel.NO_PROJECTILE_COLLISION
                ),
                "${ConstKeys.FEET}_${ConstKeys.SOUND}" pairTo false,
                ConstKeys.BOUNDS pairTo top,
                ConstKeys.BODY_LABELS pairTo objectSetOf(BodyLabel.COLLIDE_DOWN_ONLY)
            )
        )
        this.block = block
    }

    private fun destroyBlock() {
        block?.destroy()
        block = null
    }

    /** The top band of the fist, [BLOCK_HEIGHT] tiles tall, in game px. */
    private fun blockBounds(out: GameRectangle): GameRectangle {
        val bounds = fistBounds(GameObjectPools.fetch(GameRectangle::class))
        val height = BLOCK_HEIGHT * ConstVals.PPM
        return out.set(bounds.getX(), bounds.getMaxY() - height, bounds.getWidth(), height)
    }

    /**
     * Runs in each world cycle, before the bodies move: the block takes the size of the top and the velocity that
     * brings it there in one step, so that `FeetBlockRule` carries a rider by the block's position delta.
     */
    private fun moveBlock() {
        val block = block ?: return
        val top = blockBounds(GameObjectPools.fetch(GameRectangle::class))
        val step = services.settings.performance.fixedStep
        block.body.setSize(top.getWidth(), top.getHeight())
        block.body.physics.velocity.set(
            (top.getX() - block.body.getX()) / step,
            (top.getY() - block.body.getY()) / step
        )
    }

    private fun glowShown() = when (state) {
        WilyMechFistState.REST, WilyMechFistState.MOVE_AWAY, WilyMechFistState.AWAY, WilyMechFistState.TELL,
        WilyMechFistState.RISE_TRACK, WilyMechFistState.HOLD, WilyMechFistState.LINE_UP, WilyMechFistState.RAM_HOLD,
        WilyMechFistState.RETURN -> true

        else -> false
    }

    private fun flameShown() = state == WilyMechFistState.ENTERING || state == WilyMechFistState.FLY ||
        state == WilyMechFistState.SLAM || state == WilyMechFistState.RAM

    /**
     * A rider is never hurt by the fist it rides: the block follows the fist's top one world step late, so in a fast
     * rise the rider's feet can dip under the plate band for a frame.
     */
    override fun canDamage(damageable: IDamageableEntity): Boolean {
        val block = block ?: return true
        return !(damageable is IBodyEntity && damageable.body.hasFeetBlock(block))
    }

    override fun canBeDamagedBy(damager: IDamagerEntity) =
        !invincible && damager is IOwnable<*> && damager.owner.asPlayer != null

    override fun takeDamageFrom(damager: IDamagerEntity): Boolean {
        health -= if (damager is Bullet) 1 else 2
        damageBlinkTimer.reset()
        services.audio.playSound(SoundAsset.ENEMY_DAMAGE_SOUND, false)
        if (health <= 0) explode()
        return true
    }

    private fun explode() {
        GameLogger.debug(TAG, "explode(): side=$side")
        val explosion = MegaEntityFactory.fetch(Explosion::class)!!
        explosion.spawn(
            props(
                ConstKeys.POSITION pairTo body.getCenter(),
                ConstKeys.DAMAGER pairTo false
            )
        )
        services.audio.playSound(SoundAsset.EXPLOSION_2_SOUND, false)
        destroy()
    }

    /** The fist's bounds in game px. */
    private fun fistBounds(out: GameRectangle): GameRectangle {
        val px = ConstVals.GAME_PX_PER_NES_PX
        val down = pose == WilyMechFistPose.DOWN
        val width = (if (down) WilyMechFistMotion.FIST_SHORT else WilyMechFistMotion.FIST_LONG) * px
        val height = (if (down) WilyMechFistMotion.FIST_LONG else WilyMechFistMotion.FIST_SHORT) * px
        val gameCenter = WilyMechFistMotion.toGame(
            room = room,
            artX = center.x,
            artY = center.y,
            out = GameObjectPools.fetch(Vector2::class)
        )
        return out.setSize(width, height).setCenter(gameCenter.x, gameCenter.y)
    }

    private fun placeBody() {
        val bounds = fistBounds(GameObjectPools.fetch(GameRectangle::class))
        body.setSize(bounds.getWidth(), bounds.getHeight())
        body.setCenter(bounds.getCenter(GameObjectPools.fetch(Vector2::class)))
    }

    /**
     * The damager and the damageable are on in the same states: while the glow or the flame shows. The damager leaves
     * out the top plate and [DAMAGER_SIDE_INSET] of each side, so that a rider and a walk off the edge are safe.
     */
    private fun applyFixtures() {
        val on = hurts
        val px = ConstVals.GAME_PX_PER_NES_PX
        val plate = BLOCK_HEIGHT * ConstVals.PPM
        (damagerFixture.rawShape as GameRectangle).setSize(
            body.getWidth() - 2f * DAMAGER_SIDE_INSET * px,
            body.getHeight() - plate
        )
        damagerFixture.offsetFromBodyAttachment.set(0f, -plate / 2f)
        damagerFixture.setActive(on)
        (damageableFixture.rawShape as GameRectangle).setSize(body.getWidth(), body.getHeight())
        damageableFixture.setActive(on)
    }

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        val damager = Fixture(body, FixtureType.DAMAGER, GameRectangle())
        damager.drawingColor = Color.RED
        body.addFixture(damager)
        debugShapes.add { if (damager.isActive()) damager else null }
        damagerFixture = damager

        val damageable = Fixture(body, FixtureType.DAMAGEABLE, GameRectangle())
        damageable.drawingColor = Color.PURPLE
        body.addFixture(damageable)
        debugShapes.add { if (damageable.isActive()) damageable else null }
        damageableFixture = damageable

        body.preProcess.put(ConstKeys.DEFAULT) {
            applyFixtures()
            moveBlock()
        }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))
        return BodyComponentCreator.create(this, body)
    }

    /** The fist cell's top left in art px, for the fist's center and pose. */
    private fun cellTopLeft(out: Vector2): Vector2 = if (pose == WilyMechFistPose.DOWN) out.set(
        center.x - WilyMechFistMotion.DOWN_CENTER_IN_CELL_X,
        center.y - WilyMechFistMotion.DOWN_CENTER_IN_CELL_Y
    ) else out.set(
        center.x - WilyMechFistMotion.SIDE_CENTER_IN_CELL_X,
        center.y - WilyMechFistMotion.SIDE_CENTER_IN_CELL_Y
    )

    /** Puts [sprite] of [width] x [height] art px with its top left at art px ([artX], [artY]). */
    private fun placeArt(sprite: GameSprite, artX: Float, artY: Float, width: Int, height: Int) {
        val px = ConstVals.GAME_PX_PER_NES_PX
        sprite.setSize(width * px, height * px)
        val bottomLeft = WilyMechFistMotion.toGame(
            room = room,
            artX = artX,
            artY = artY + height,
            out = GameObjectPools.fetch(Vector2::class)
        )
        sprite.setPosition(bottomLeft.x, bottomLeft.y)
    }

    private fun defineSpritesComponent(): SpritesComponent {
        val builder = SpritesComponentBuilder()
            .sprite(TAG, GameSprite(DrawingPriority(DrawingSection.BACKGROUND, WilyMechPose.FIST_DRAW_VALUE)))
            .preProcess { _, sprite -> placeFist(sprite) }
            .sprite(
                ROCKET_GLOW,
                GameSprite(DrawingPriority(DrawingSection.BACKGROUND, WilyMechPose.FIST_PARTS_DRAW_VALUE))
            )
            .preProcess { _, sprite -> placeGlow(sprite) }
            .sprite(
                FLAME,
                GameSprite(DrawingPriority(DrawingSection.BACKGROUND, WilyMechPose.FIST_PARTS_DRAW_VALUE))
            )
            .preProcess { _, sprite -> placeFlame(sprite) }
            .sprite(DUST, GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 3)))
            .preProcess { _, sprite -> placeDust(sprite) }
        for (i in 0 until TETHER_JOINTS) {
            builder.sprite(
                TETHER_KEYS[i],
                GameSprite(DrawingPriority(DrawingSection.BACKGROUND, WilyMechPose.FIST_PARTS_DRAW_VALUE))
            )
            builder.preProcess { _, sprite -> placeTetherJoint(i, sprite) }
        }
        for (i in 0 until TOP_PLATE_KEYS.size) {
            builder.sprite(
                TOP_PLATE_KEYS[i],
                GameSprite(DrawingPriority(DrawingSection.BACKGROUND, WilyMechPose.FIST_PLATE_DRAW_VALUE))
            )
            builder.preProcess { _, sprite -> placeTopPlate(i, sprite) }
        }
        return builder.build()
    }

    private fun placeFist(sprite: GameSprite) {
        val down = pose == WilyMechFistPose.DOWN
        sprite.setRegion(fistRegion())
        val cell = cellTopLeft(GameObjectPools.fetch(Vector2::class))
        placeArt(
            sprite = sprite,
            artX = cell.x,
            artY = cell.y,
            width = if (down) WilyMechFistMotion.DOWN_CELL_WIDTH else WilyMechFistMotion.SIDE_CELL_WIDTH,
            height = if (down) WilyMechFistMotion.DOWN_CELL_HEIGHT else WilyMechFistMotion.SIDE_CELL_HEIGHT
        )
        sprite.setFlip(!down && side == WilyMechSide.RIGHT, false)
        sprite.hidden = !damageBlinkTimer.isFinished() &&
            (damageBlinkTimer.time / DAMAGE_BLINK_INTERVAL).toInt() % 2 == 0
    }

    /**
     * Piece [index] of the top plate (0 top left, 1 top right, 2 bottom left, 3 bottom right) over the top 8 art px of
     * the fist: at (4, 1) of a side cell, 56 px wide; at (1, 4) of a down cell, 44 px wide. It blinks with the fist.
     */
    private fun placeTopPlate(index: Int, sprite: GameSprite) {
        val down = pose == WilyMechFistPose.DOWN
        val piece = (if (down) downPlatePieces else sidePlatePieces)[index]
        sprite.setRegion(piece)
        val cell = cellTopLeft(GameObjectPools.fetch(Vector2::class))
        val leftCols = if (down) PLATE_DOWN_LEFT_COLS else PLATE_SIDE_LEFT_COLS
        placeArt(
            sprite = sprite,
            artX = cell.x + (if (down) 1f else 4f) + if (index % 2 == 1) leftCols else 0,
            artY = cell.y + (if (down) 4f else 1f) + if (index >= 2) PLATE_ROWS else 0,
            width = piece.regionWidth,
            height = PLATE_ROWS
        )
        sprite.hidden = !damageBlinkTimer.isFinished() &&
            (damageBlinkTimer.time / DAMAGE_BLINK_INTERVAL).toInt() % 2 == 0
    }

    private fun fistRegion(): TextureRegion {
        val blink = (stateTimer.time / TELL_BLINK_INTERVAL).toInt() % 2
        return if (pose == WilyMechFistPose.DOWN) when (state) {
            WilyMechFistState.STUCK -> regions[DOWN_STUCK]
            WilyMechFistState.HOLD -> downTellFrames[blink]
            else -> downTellFrames[0]
        } else when (state) {
            WilyMechFistState.STUCK -> regions[SIDE_STUCK]
            WilyMechFistState.TELL, WilyMechFistState.RAM_HOLD -> sideTellFrames[blink]
            else -> sideLitFrames[LIT_FRAME]
        }
    }

    /** The glow: at (-8, -11) art px from a side fist's cell (right fist: +40), at (-11, -8) from a down fist's. */
    private fun placeGlow(sprite: GameSprite) {
        sprite.hidden = !glowShown()
        if (sprite.hidden) return
        val frame = (clock / GLOW_FRAME_DUR).toInt() % GLOW_FRAMES
        val cell = cellTopLeft(GameObjectPools.fetch(Vector2::class))
        if (pose == WilyMechFistPose.DOWN) {
            sprite.setRegion(downGlowFrames[frame])
            placeArt(
                sprite = sprite,
                artX = cell.x - 11f,
                artY = cell.y - 8f,
                width = GLOW_CELL_LONG,
                height = GLOW_CELL_SHORT
            )
            sprite.setFlip(false, false)
        } else {
            sprite.setRegion(sideGlowFrames[frame])
            placeArt(
                sprite = sprite,
                artX = cell.x + if (side == WilyMechSide.LEFT) -8f else 40f,
                artY = cell.y - 11f,
                width = GLOW_CELL_SHORT,
                height = GLOW_CELL_LONG
            )
            sprite.setFlip(side == WilyMechSide.RIGHT, false)
        }
    }

    /**
     * The flame: behind a side fist, at (-26, 0) art px from its cell (right: +58); over a down fist, the same strip a
     * quarter turn clockwise (a 90-degree step, so no pixel leaves the grid), its box at (0, -26) from the down cell.
     */
    private fun placeFlame(sprite: GameSprite) {
        sprite.hidden = !flameShown()
        if (sprite.hidden) return
        sprite.setRegion(flameFrames[(clock / FLAME_FRAME_DUR).toInt() % FLAME_FRAMES])
        val cell = cellTopLeft(GameObjectPools.fetch(Vector2::class))
        if (pose == WilyMechFistPose.DOWN) {
            val boxCenterX = cell.x + FLAME_CELL_HEIGHT / 2f
            val boxCenterY = cell.y - 26f + FLAME_CELL_WIDTH / 2f
            placeArt(
                sprite = sprite,
                artX = boxCenterX - FLAME_CELL_WIDTH / 2f,
                artY = boxCenterY - FLAME_CELL_HEIGHT / 2f,
                width = FLAME_CELL_WIDTH,
                height = FLAME_CELL_HEIGHT
            )
            sprite.setFlip(false, false)
            sprite.setOriginCenter()
            sprite.rotation = -90f
        } else {
            placeArt(
                sprite = sprite,
                artX = cell.x + if (side == WilyMechSide.LEFT) -26f else 58f,
                artY = cell.y,
                width = FLAME_CELL_WIDTH,
                height = FLAME_CELL_HEIGHT
            )
            sprite.setFlip(side == WilyMechSide.RIGHT, false)
            sprite.rotation = 0f
        }
    }

    /**
     * The dust where a stuck fist went in: drawn for a surface on the cell's right edge, so a left fist's wall needs
     * nothing, a right fist's wall flips it, and the floor turns it a quarter turn clockwise.
     */
    private fun placeDust(sprite: GameSprite) {
        val frame = (timeSinceImpact / DUST_FRAME_DUR).toInt()
        sprite.hidden = state != WilyMechFistState.STUCK || frame >= DUST_FRAMES
        if (sprite.hidden) return
        sprite.setRegion(dustFrames[frame])
        val size = DUST_CELL_SIZE.toFloat()
        val visibleHalf = WilyMechFistMotion.FIST_LONG / 2f - WilyMechFistMotion.STUCK_DEPTH
        val artX: Float
        val artY: Float
        if (pose == WilyMechFistPose.DOWN) {
            artX = center.x - size / 2f
            artY = center.y + visibleHalf - size / 2f
        } else {
            val surfaceX = if (side == WilyMechSide.LEFT) center.x + visibleHalf else center.x - visibleHalf
            artX = if (side == WilyMechSide.LEFT) surfaceX - size else surfaceX
            artY = center.y - size / 2f
        }
        placeArt(
            sprite = sprite,
            artX = artX,
            artY = artY,
            width = DUST_CELL_SIZE,
            height = DUST_CELL_SIZE
        )
        sprite.setFlip(pose == WilyMechFistPose.SIDE && side == WilyMechSide.RIGHT, false)
        sprite.setOriginCenter()
        sprite.rotation = if (pose == WilyMechFistPose.DOWN) -90f else 0f
    }

    /** The sprite of tether joint [index], always shown, on the joint's center ([tetherJointCenter]). */
    private fun placeTetherJoint(index: Int, sprite: GameSprite) {
        val jointCenter = tetherJointCenter(index, GameObjectPools.fetch(Vector2::class))
        val size = WilyMechVeins.JOINT_CELL_SIZE
        sprite.setRegion(tetherJoint[0])
        placeArt(
            sprite = sprite,
            artX = jointCenter.x - size / 2,
            artY = jointCenter.y - size / 2,
            width = size,
            height = size
        )
    }

    override fun getType() = EntityType.HAZARD
}
