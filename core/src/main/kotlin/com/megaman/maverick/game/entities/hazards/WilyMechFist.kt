package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Interpolation
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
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
import com.maverick.game.engine.players.IPlayer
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
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistCurves
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistLane
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistMotion
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistPiece
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistPose
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistPowerOn
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistRam
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistRespawn
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistReturn
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistSmoke
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistTop
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechImpactFacing
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechPose
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechRamKind
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechSide
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechStandUp
import com.megaman.maverick.game.entities.contracts.IHazard
import com.megaman.maverick.game.entities.contracts.IOwnable
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.decorations.WilyMechFistRubble
import com.megaman.maverick.game.entities.explosions.Explosion
import com.megaman.maverick.game.entities.projectiles.Bullet
import com.megaman.maverick.game.entities.utils.hardMode
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.players.asPlayer
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.MegaUtilMethods
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.BodyLabel
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.FixtureLabel
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getCenter
import com.megaman.maverick.game.world.body.hasFeetBlock
import com.megaman.maverick.game.world.body.isSensing

/** The steps of a phase 3 fist ([WilyMechFist]). */
enum class WilyMechFistState {
    STAND_UP, ENTERING, REST, MOVE_AWAY, AWAY, TELL, FLY, RISE_TRACK, HOLD, SLAM, LINE_UP, RAM_HOLD, RAM, STUCK, RETURN
}

/**
 * A rocket fist of the phase 3 mech (`WilyFinalBoss`), one per side, floating free. The boss
 * commands it ([punch], [slam], [ram], [moveAway], [returnToRest], [releaseStuck]); the fist runs the motion of each command.
 *
 * The first pair rises with the mech: in [WilyMechFistState.STAND_UP] the boss places the fist ([standUp]), it hurts
 * nobody and takes no damage; [startFight] then makes it live. A replacement comes out of the socket under the
 * shoulder pod as 4 pieces that lock together ([WilyMechFistState.ENTERING], [WilyMechFistRespawn]), as harmless, and
 * rests when it has settled. In both states the fist shows the dormant art, dark as the mech's body, with no glow, and
 * ends with the same power-on beat ([WilyMechFistPowerOn], [offFrame]): a fist that looks dormant is harmless.
 *
 * Each launch is one chain ([WilyMechFistCurves]): the fist hovers, winds up against its course with its aim locked, the
 * rocket catches [WilyMechFistCurves.IGNITE_LEAD] before the launch, and the fist speeds up and leaves smoke.
 *
 * The glow rule (owner, 2026-12-18): the fist hurts on touch while its rocket glow or its punch flame shows, and in the
 * same states it takes damage from Mega Man's shots, on its whole art. A stuck fist shows neither: it is safe and takes
 * no damage; it rattles for [PULL_OUT_DUR] before it pulls out. A hit and a pull-out throw dust and chunks, and rubble
 * lies around the stuck fist ([WilyMechFistRubble], which this fist spawns and tells; [hitSurface]). A fist whose
 * health runs out [explode]s, and so does one that the boss defeats; a plain `destroy()` is silent.
 *
 * The top of a side fist is stood on (owner, 2026-12-23; [WilyMechFistTop], [standable]): it never hurts, it carries a
 * rider, and it catches Mega Man at the top of his jump. No platform is drawn: the top keeps its lit art, and the rest
 * of a fist that hurts shows the `warn` frames ([warnFrame]). A down fist is never stood on, and all of it warns.
 */
class WilyMechFist(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ISpritesEntity, IDamagerEntity,
    IDamageableEntity, IHazard, IOwnable<WilyFinalBoss> {

    companion object {
        const val TAG = "WilyMechFist"

        const val ROCKET_GLOW = "rocket_glow"
        const val FLAME = "flame"

        /** The fist takes this many buster shots; another weapon's shot counts 2. */
        const val MAX_HEALTH = 6
        private const val DAMAGE_BLINK_DUR = 0.3f
        private const val DAMAGE_BLINK_INTERVAL = 0.05f

        private const val MOVE_AWAY_DUR = 0.5f
        const val TELL_DUR = 0.4f
        private const val TELL_BLINK_INTERVAL = 0.05f

        /** A punch that holds for no head window sticks this long; one that holds ([holdsStuck]) stays until released. */
        const val STUCK_DUR = 1.2f

        /** The end of each stuck time: the fist rattles, still harmless, before it pulls out and hurts again. */
        const val PULL_OUT_DUR = 0.4f
        private const val RATTLE_INTERVAL = 0.05f

        /** The slam: the down fist rises and tracks Mega Man, holds (the aim locks), slams, and sticks in the floor. */
        const val RISE_TRACK_DUR = 1.2f
        const val HOLD_DUR = 0.4f
        const val FLOOR_STUCK_DUR = 1f
        private const val TRACK_SPEED = 12f

        /** How closely a fist that tracks or lines up follows its target ([WilyMechFistCurves.follow]). */
        private const val FOLLOW_RATE = 14f

        /**
         * Tiles per second at full speed, after the launch ([WilyMechFistCurves.launchDistance]): no flight reaches a
         * place sooner than at a steady 18 (slam), 14 and 16 (punch), and each takes as long as at that speed.
         */
        private const val SLAM_SPEED = 24f
        private const val FLY_SPEED = 15.8f
        private const val FLY_SPEED_HARD = 18.3f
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

        /** The smoke: a burst across the rocket at the launch, a trail behind the flame, a last puff at the hit. */
        private val SMOKE_KEYS = kotlin.Array(WilyMechFistSmoke.SLOTS) { "rocket_smoke_$it" }
        private const val ROCKET_BEHIND_CENTER = 34f
        private const val FLAME_END_BEHIND_CENTER = 44f
        private const val SMOKE_BURST_SPREAD = 9f

        /** The old dust strip, drawn for a surface on its right edge: the steam of the socket. */
        private const val DUST_FRAMES = 4
        private const val DUST_CELL_SIZE = 32

        /** The small shake of a settled replacement and of a destroyed fist: a 1 art px step each interval. */
        private const val IMPACT_SHAKE_INTERVAL = 0.05f
        private const val IMPACT_SHAKE = 0.002f
        private const val SETTLE_SHAKE_DUR = 0.15f

        /**
         * The shake of a hit on a wall or the ground, along the course: the view jumps to and fro each frame, by 3, 2,
         * then 1 art px, each for [HIT_SHAKE_STEP_DUR], [HIT_SHAKE_STEP_GAP] apart (0.28 s in all). A pull-out has the
         * last step only. The level takes no shake while another one runs, so each step ends before the next one.
         */
        private val HIT_SHAKE_STEPS = floatArrayOf(3f, 2f, 1f)
        private const val HIT_SHAKE_STEP_DUR = 0.08f
        private const val HIT_SHAKE_STEP_GAP = 0.1f

        /**
         * The turn of a fist from down to side, as it pulls out of the floor after a slam or a dive: 0.08 s of blink in
         * the side pose, which is 5.5 art px wider per side, and harmless, so that the wider body hurts only once its
         * picture has shown. A turn from side to down, at the start of a slam and of a dive's hold, is as long and as
         * harmless. The fist's top stays at its height in each turn ([turnTo]).
         */
        private const val TURN_DUR = 0.08f
        private const val TURN_BLINK_INTERVAL = 0.04f

        /**
         * A destroyed fist ([explode]): a shake, and [BURST_OFFSETS] small blasts one after another, on top of the
         * explosion at its center. The blasts never hurt.
         */
        private const val EXPLODE_SHAKE_DUR = 0.15f
        private const val BURST_INTERVAL = 0.06f

        /** Where each burst blast goes, as (x, y) fractions of the fist's width and height from its center. */
        private val BURST_OFFSETS = floatArrayOf(-0.3f, -0.25f, 0.3f, 0.2f, 0.05f, 0.3f)

        /** The width in tiles of a burst blast: half of the explosion at the fist's center. */
        private const val BURST_BLAST_SIZE = Explosion.DEFAULT_SIZE / 2f

        /**
         * A harmless explosion of [size] tiles at ([x], [y]) in game px: it needs no fist, so a delayed run can spawn
         * it.
         */
        private fun spawnBlast(x: Float, y: Float, size: Float) {
            val explosion = MegaEntityFactory.fetch(Explosion::class)!!
            explosion.spawn(
                props(
                    ConstKeys.POSITION pairTo Vector2(x, y),
                    ConstKeys.SIZE pairTo size,
                    ConstKeys.DAMAGER pairTo false
                )
            )
        }

        private val SOCKET_SPARK_KEYS = kotlin.Array(WilyMechFistRespawn.SPARKS) { "socket_spark_$it" }
        private val SOCKET_STEAM_KEYS = kotlin.Array(WilyMechFistRespawn.STEAMS) { "socket_steam_$it" }
        private const val SOCKET_LAMP = "socket_lamp"
        private const val SOCKET_HATCH = "socket_hatch"
        private val PIECE_KEYS = kotlin.Array(WilyMechFistRespawn.PIECES.size) { "fist_piece_$it" }
        private const val PIECE_IN_HOLE = "fist_piece_in_hole"
        private val SEAM_KEYS = kotlin.Array(WilyMechFistRespawn.SEAMS) { "fist_seam_$it" }
        private const val WHITE_REGION = "white"
        private val LAMP_COLOR = Color.valueOf("FF3800")
        private val LAMP_BRIGHT_COLOR = Color.valueOf("FFB890")

        /** The side fist in the 5 light levels of the stand-up; frame 4 is lit. */
        private const val SIDE_LIGHT = "phase_3/mech/fist/light"
        private const val SIDE_TELL = "phase_3/mech/fist/tell"
        private const val SIDE_STUCK = "phase_3/mech/fist/stuck_wall"
        private const val SIDE_GLOW = "phase_3/mech/fist/glow"
        private const val SIDE_FLAME = "phase_3/mech/fist/flame"
        private const val DOWN_TELL = "phase_3/mech/fist_down/tell"
        private const val DOWN_STUCK = "phase_3/mech/fist_down/stuck_floor"
        private const val DOWN_GLOW = "phase_3/mech/fist_down/glow"
        private const val SIDE_WARN = "phase_3/mech/fist/warn"
        private const val DOWN_WARN = "phase_3/mech/fist_down/warn"
        private const val DUST_REGION = "phase_3/mech/fx/impact_dust"

        private val sideLightFrames = Array<TextureRegion>()
        private val sideOffFrames = Array<TextureRegion>()
        private val sideTellFrames = Array<TextureRegion>()
        private val sideGlowFrames = Array<TextureRegion>()
        private val flameFrames = Array<TextureRegion>()
        private val downTellFrames = Array<TextureRegion>()
        private val downGlowFrames = Array<TextureRegion>()
        private val sideWarnFrames = Array<TextureRegion>()
        private val downWarnFrames = Array<TextureRegion>()
        private val dustFrames = Array<TextureRegion>()
        private val smokeFrames = Array<TextureRegion>()
        private val socketSparkFrames = Array<TextureRegion>()
        private val socketHatchFrames = Array<TextureRegion>()
        private val regions = ObjectMap<String, TextureRegion>()

        /** The rows of a piece that show: `Sprite.setRegion` copies it, so every piece sprite shares it. */
        private val pieceRows = TextureRegion()
    }

    override var owner: WilyFinalBoss? = null

    var side = WilyMechSide.LEFT
        private set
    var state = WilyMechFistState.REST
        private set(value) {
            field = value
            stateTime = 0f
        }
    var lane = WilyMechFistLane.HIGH
        private set
    var pose = WilyMechFistPose.SIDE
        private set
    var health = MAX_HEALTH
        private set

    /** True while the fist hurts on touch and can be hurt: its glow or its flame shows. */
    val hurts: Boolean
        get() = state != WilyMechFistState.STAND_UP && state != WilyMechFistState.ENTERING &&
            (glowShown() || flameShown())

    override val invincible: Boolean
        get() = !hurts || !damageBlinkTimer.isFinished()

    /** The fist's center in art px of the standing mech ([WilyMechFistMotion]). */
    private val center = Vector2()
    private val moveFrom = Vector2()

    /** Seconds in [state]: its setter starts it again. */
    private var stateTime = 0f

    /** Where the fist is without its wind-up; it follows Mega Man, then [aimPlace] once the aim is locked. */
    private val aim = Vector2()
    private val aimVelocity = Vector2()
    private val aimPlace = Vector2()

    /** The direction (length 1) and the end of the flight; a stuck fist stays at the end. */
    private val course = Vector2()
    private val flightEnd = Vector2()
    private val returnPath = WilyMechFistReturn()
    private var returnDelay = 0f
    private val smoke = WilyMechFistSmoke()
    private val room = GameRectangle()
    private val stateTimer = Timer()
    private val damageBlinkTimer = Timer(DAMAGE_BLINK_DUR)
    private var holdsStuck = false
    private val ram = WilyMechFistRam()
    private var ramStuckDuration = 0f

    /** Seconds left of a turn between side and down: at a dive's lock, or at a down fist's return ([TURN_DUR]). */
    private var turnLeft = 0f

    /** True from a dive's landing until the fist rests: its return starts with a climb ([WilyMechFistReturn]). */
    private var climbsInReturn = false

    /** Seconds into [WilyMechFistState.ENTERING]: the clock of [WilyMechFistRespawn]. */
    private var respawnTime = 0f

    /** Seconds into the power-on beat of [WilyMechFistState.STAND_UP], negative before it: the boss sets it. */
    private var standUpPowerOnTime = -1f
    private var clock = 0f

    /** The light level (a frame of [SIDE_LIGHT]): it steps up in the stand-up. */
    private var lightFrame = LIT_FRAME

    /** The room's grounds (the boss's owned rectangles): a slam sticks in the highest one under the fist. */
    private var grounds: Array<GameRectangle>? = null

    /** The dust, the chunks and the rubble of this fist's hits; it lives on for a moment when the fist is gone. */
    private var rubble: WilyMechFistRubble? = null

    /** Seconds since the fist began to hurt, 0 while it does not: the clock of the warning pulse at rest. */
    private var hurtTime = 0f

    /** The one-way platform on the top of the side fist ([moveTop]); it is off while the top is not [standable]. */
    private var topBlock: Block? = null

    /**
     * The players who stand on the top, and those who stood on it and are still inside the fist: a walk off its edge,
     * or a top that went off under them. The fist does not hurt them ([canDamage]).
     */
    private val riders = ObjectSet<IPlayer>()
    private lateinit var damagerFixture: Fixture
    private lateinit var damageableFixture: Fixture

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.WILY_FINAL_BOSS.source)
            val sideCellWidth = WilyMechFistMotion.SIDE_CELL_WIDTH
            val sideCellHeight = WilyMechFistMotion.SIDE_CELL_HEIGHT
            val light = atlas.findRegion(SIDE_LIGHT)
            for (i in 0 until LIGHT_FRAMES) sideLightFrames.add(
                TextureRegion(light, i * sideCellWidth, 0, sideCellWidth, sideCellHeight)
            )
            val off = atlas.findRegion(WilyMechFistPowerOn.SIDE_REGION)
            for (i in 0 until WilyMechFistPowerOn.FRAMES) sideOffFrames.add(
                TextureRegion(off, i * sideCellWidth, 0, sideCellWidth, sideCellHeight)
            )
            regions.put(WilyMechFistPowerOn.DOWN_REGION, atlas.findRegion(WilyMechFistPowerOn.DOWN_REGION))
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
            val sideWarn = atlas.findRegion(SIDE_WARN)
            val downWarn = atlas.findRegion(DOWN_WARN)
            for (i in 0 until WilyMechFistTop.WARN_FRAMES) {
                sideWarnFrames.add(TextureRegion(sideWarn, i * sideCellWidth, 0, sideCellWidth, sideCellHeight))
                downWarnFrames.add(
                    TextureRegion(
                        downWarn,
                        i * WilyMechFistMotion.DOWN_CELL_WIDTH,
                        0,
                        WilyMechFistMotion.DOWN_CELL_WIDTH,
                        WilyMechFistMotion.DOWN_CELL_HEIGHT
                    )
                )
            }
            val dust = atlas.findRegion(DUST_REGION)
            for (i in 0 until DUST_FRAMES) dustFrames.add(
                TextureRegion(dust, i * DUST_CELL_SIZE, 0, DUST_CELL_SIZE, DUST_CELL_SIZE)
            )
            val smokeStrip = atlas.findRegion(WilyMechFistSmoke.REGION)
            val smokeSize = WilyMechFistSmoke.CELL_SIZE
            for (i in 0 until WilyMechFistSmoke.FRAMES) smokeFrames.add(
                TextureRegion(smokeStrip, i * smokeSize, 0, smokeSize, smokeSize)
            )
            val spark = atlas.findRegion(WilyMechStandUp.LINK_SPARK_REGION)
            val sparkSize = WilyMechStandUp.LINK_SPARK_CELL_SIZE
            for (i in 0 until WilyMechStandUp.LINK_SPARK_FRAMES) socketSparkFrames.add(
                TextureRegion(spark, i * sparkSize, 0, sparkSize, sparkSize)
            )
            val hatch = atlas.findRegion(WilyMechFistRespawn.HATCH_REGION)
            for (i in 0 until WilyMechFistRespawn.HATCH_FRAMES) socketHatchFrames.add(
                TextureRegion(
                    hatch,
                    i * WilyMechFistRespawn.HATCH_CELL_WIDTH,
                    0,
                    WilyMechFistRespawn.HATCH_CELL_WIDTH,
                    WilyMechFistRespawn.HATCH_CELL_HEIGHT
                )
            )
            for (i in 0 until WilyMechFistRespawn.PIECES.size) {
                val region = WilyMechFistRespawn.PIECES[i].region
                regions.put(region, atlas.findRegion(region))
            }
            regions.put(
                WHITE_REGION,
                services.assets.getTextureAtlas(TextureAsset.COLORS.source).findRegion(WHITE_REGION)
            )
        }
        super.init()
        addComponent(defineBodyComponent())
        addComponent(defineSpritesComponent())
        addComponent(UpdatablesComponent({ delta -> update(delta) }))
    }

    /**
     * @param spawnProps [ConstKeys.OWNER] the boss, [ConstKeys.ROOM] the boss room, [ConstKeys.BLOCKS] the room's
     * grounds (an `Array<GameRectangle>` that the boss owns), [ConstKeys.SIDE] its [WilyMechSide], [ConstKeys.ENTER]
     * true for a replacement that comes out of its socket (else it spawns hidden, for the boss's stand-up).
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
        smoke.clear()
        damageBlinkTimer.setToEnd()
        holdsStuck = false
        turnLeft = 0f
        climbsInReturn = false
        clock = 0f
        hurtTime = 0f
        riders.clear()
        lane = WilyMechFistLane.HIGH
        val enters = spawnProps.getOrDefault(ConstKeys.ENTER, false, Boolean::class)
        respawnTime = 0f
        standUpPowerOnTime = -1f
        lightFrame = WilyMechPose.LYING_SILHOUETTE_FRAME
        center.set(restX(), WilyMechFistMotion.REST_Y)
        if (enters) {
            state = WilyMechFistState.ENTERING
            placeRespawning()
            services.audio.playSound(SoundAsset.QUAKE_SOUND, false)
        } else state = WilyMechFistState.STAND_UP
        placeBody()
        applyFixtures()
        spawnTopBlock()
        val rubble = MegaEntityFactory.fetch(WilyMechFistRubble::class)!!
        rubble.spawn(
            props(
                ConstKeys.ROOM pairTo room,
                ConstKeys.BLOCKS pairTo grounds
            )
        )
        this.rubble = rubble
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        owner = null
        grounds = null
        topBlock?.destroy()
        topBlock = null
        riders.clear()
        rubble?.release()
        rubble = null
    }

    /**
     * Places the fist in the boss's stand-up: its center at ([artX], [artY]), its cell on whole art px as the mech's
     * parts, in the mech's [lightFrame], at [powerOnTime] seconds of its power-on beat (negative before it).
     */
    fun standUp(artX: Float, artY: Float, pose: WilyMechFistPose, lightFrame: Int, powerOnTime: Float) {
        check(state == WilyMechFistState.STAND_UP) { "$TAG: standUp() in state $state" }
        this.pose = pose
        this.lightFrame = lightFrame
        standUpPowerOnTime = powerOnTime
        center.set(artX, artY)
        val cell = cellTopLeft(GameObjectPools.fetch(Vector2::class))
        center.add(MathUtils.round(cell.x) - cell.x, MathUtils.round(cell.y) - cell.y)
        placeBody()
    }

    /**
     * The stand-up has taken blocks out of the room's grounds: the rubble reads them again, so that its collar goes as
     * far as the flat floor does. It clears the rubble's effects.
     */
    fun readGrounds() = rubble!!.impact.reset(
        room = room,
        grounds = grounds!!
    )

    /** The fist of the stand-up is down in the ground: the dust, the chunks and the rubble of a slam's hit. */
    fun smashGround() {
        check(state == WilyMechFistState.STAND_UP) { "$TAG: smashGround() in state $state" }
        flightEnd.set(center)
        hitSurface()
    }

    /** The fist of the stand-up comes out of the ground: the burst of a slam's pull-out. */
    fun liftFromGround() {
        check(state == WilyMechFistState.STAND_UP) { "$TAG: liftFromGround() in state $state" }
        rubble!!.impact.pullOut()
    }

    /** The stand-up is over: the fist has powered on and rests with a steady glow, so it hurts and takes damage. */
    fun startFight() {
        check(state == WilyMechFistState.STAND_UP) { "$TAG: startFight() in state $state" }
        state = WilyMechFistState.REST
    }

    /** Starts a punch from rest: the tell (the lane locks), the flight across the room, the stick, the return. */
    fun punch(lane: WilyMechFistLane, holdsStuck: Boolean) {
        check(state == WilyMechFistState.REST) { "$TAG: punch() in state $state; a fist punches only from rest" }
        this.lane = lane
        this.holdsStuck = holdsStuck
        moveFrom.set(center)
        course.set(if (side == WilyMechSide.LEFT) 1f else -1f, 0f)
        goTo(
            state = WilyMechFistState.TELL,
            duration = TELL_DUR
        )
        services.audio.playSound(SoundAsset.CAPSULE_AIM_LOCK_SOUND, false)
    }

    /**
     * Starts a slam from rest: the fist turns knuckles down, rises and tracks Mega Man, holds (the aim locks), slams
     * into the floor under it and sticks there; [holdsStuck] keeps it stuck until [releaseStuck].
     */
    fun slam(holdsStuck: Boolean) {
        check(state == WilyMechFistState.REST) { "$TAG: slam() in state $state; a fist slams only from rest" }
        this.holdsStuck = holdsStuck
        turnTo(WilyMechFistPose.DOWN)
        startAim()
        goTo(
            state = WilyMechFistState.RISE_TRACK,
            duration = RISE_TRACK_DUR
        )
    }

    /**
     * Starts a ram from rest or from the moved-away place: the fist lines up, holds (the aim locks; a dive turns
     * knuckles down), flies its course ([WilyMechFistRam]) and sticks in the far wall or, in a dive, the ground for
     * [stuckDuration].
     */
    fun ram(kind: WilyMechRamKind, stuckDuration: Float) {
        check(canRam()) { "$TAG: ram() in state $state; a fist rams only from rest or from its moved-away place" }
        holdsStuck = false
        ramStuckDuration = stuckDuration
        ram.start(kind)
        startAim()
        goTo(
            state = WilyMechFistState.LINE_UP,
            duration = WilyMechFistRam.LINE_UP_DUR
        )
    }

    fun canRam() = state == WilyMechFistState.REST || state == WilyMechFistState.AWAY

    /** A punch or a slam that was told to hold stays stuck until this call; then it rattles and returns. */
    fun releaseStuck() {
        if (!holdsStuck) return
        holdsStuck = false
        if (state == WilyMechFistState.STUCK) stateTimer.resetDuration(PULL_OUT_DUR)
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

    /** Seconds until a replacement has settled at rest; 0 for a fist that is not coming out of its socket. */
    fun timeToSettle() =
        if (state == WilyMechFistState.ENTERING) WilyMechFistRespawn.END - respawnTime else 0f

    private fun update(delta: Float) {
        if (owner!!.frozen) {
            applyFixtures()
            return
        }
        clock += delta
        smoke.update(delta)
        damageBlinkTimer.update(delta)
        stateTime += delta
        val ignitedBefore = ignited()
        stateTimer.update(delta)
        if (ignited() && !ignitedBefore) services.audio.playSound(SoundAsset.JET_SOUND, false)
        if (turnLeft > 0f) turnLeft = maxOf(0f, turnLeft - delta)
        hurtTime = if (hurts) hurtTime + delta else 0f
        when (state) {
            WilyMechFistState.ENTERING -> updateRespawn(delta)

            WilyMechFistState.STAND_UP -> {}

            WilyMechFistState.REST -> hoverAt(
                x = restX(),
                y = WilyMechFistMotion.REST_Y
            )

            WilyMechFistState.AWAY -> hoverAt(
                x = mirrorX(WilyMechFistMotion.MOVE_AWAY_X),
                y = WilyMechFistMotion.MOVE_AWAY_Y
            )

            WilyMechFistState.MOVE_AWAY -> {
                easeFromTo(
                    x = mirrorX(WilyMechFistMotion.MOVE_AWAY_X),
                    y = WilyMechFistMotion.MOVE_AWAY_Y,
                    out = center
                )
                if (stateTimer.isFinished()) state = WilyMechFistState.AWAY
            }

            WilyMechFistState.TELL -> {
                easeFromTo(
                    x = restX(),
                    y = WilyMechFistMotion.laneCenterY(lane),
                    out = aim
                )
                windUp()
                if (stateTimer.isFinished()) launch(
                    state = WilyMechFistState.FLY,
                    x = mirrorX(WilyMechFistMotion.STUCK_CENTER_X),
                    y = WilyMechFistMotion.laneCenterY(lane)
                )
            }

            WilyMechFistState.FLY -> {
                val speed = if (services.gameState.hardMode) FLY_SPEED_HARD else FLY_SPEED
                if (fly(tilesPerSecond = speed, delta = delta)) stick(STUCK_DUR)
            }

            WilyMechFistState.RISE_TRACK -> {
                aimPlace.set(trackX(), WilyMechFistMotion.slamTrackCenterY())
                followAimPlace(
                    tilesPerSecond = TRACK_SPEED,
                    delta = delta
                )
                center.set(aim)
                if (stateTimer.isFinished()) {
                    course.set(0f, 1f)
                    goTo(
                        state = WilyMechFistState.HOLD,
                        duration = HOLD_DUR
                    )
                    services.audio.playSound(SoundAsset.CAPSULE_AIM_LOCK_SOUND, false)
                }
            }

            WilyMechFistState.HOLD -> {
                followAimPlace(
                    tilesPerSecond = TRACK_SPEED,
                    delta = delta
                )
                windUp()
                if (stateTimer.isFinished()) launch(
                    state = WilyMechFistState.SLAM,
                    x = center.x,
                    y = WilyMechFistMotion.slamStuckCenterY(floorTopUnder(center.x))
                )
            }

            WilyMechFistState.SLAM ->
                if (fly(tilesPerSecond = SLAM_SPEED, delta = delta)) stick(FLOOR_STUCK_DUR)

            WilyMechFistState.LINE_UP -> lineUpRam(delta)

            WilyMechFistState.RAM_HOLD -> {
                followAimPlace(
                    tilesPerSecond = WilyMechFistRam.LINE_UP_SPEED,
                    delta = delta
                )
                windUp()
                if (stateTimer.isFinished()) launch(
                    state = WilyMechFistState.RAM,
                    x = ram.end.x,
                    y = ram.end.y
                )
            }

            WilyMechFistState.RAM -> {
                val speed = if (services.gameState.hardMode) WilyMechFistRam.SPEED_HARD else WilyMechFistRam.SPEED
                if (fly(tilesPerSecond = speed, delta = delta)) {
                    climbsInReturn = ram.kind == WilyMechRamKind.DIVE
                    stick(ramStuckDuration)
                }
            }

            WilyMechFistState.STUCK -> {
                center.set(flightEnd).mulAdd(course, WilyMechFistCurves.impactDepth(stateTime))
                if (!holdsStuck && holdTimeLeft() <= PULL_OUT_DUR) rubble!!.impact.loosen()
                if (!holdsStuck && stateTimer.isFinished()) startReturn()
            }

            WilyMechFistState.RETURN -> if (stateTime > returnDelay) {
                val arrived = returnPath.placeAt(
                    time = stateTime - returnDelay,
                    out = center
                )
                if (arrived) {
                    climbsInReturn = false
                    state = WilyMechFistState.REST
                }
            }
        }
        placeBody()
        applyFixtures()
    }

    private fun updateRespawn(delta: Float) {
        val from = respawnTime
        respawnTime += delta
        placeRespawning()
        if (WilyMechFistRespawn.bumpIn(from, respawnTime))
            services.audio.playSound(SoundAsset.SMB3_BUMP_SOUND, false)
        if (WilyMechStandUp.beatIn(WilyMechFistRespawn.CLAMP_TIME, from, respawnTime))
            services.audio.playSound(SoundAsset.POUND_SOUND, false)
        if (WilyMechStandUp.beatIn(WilyMechFistRespawn.IGNITE_TIME, from, respawnTime))
            services.audio.playSound(SoundAsset.JET_SOUND, false)
        if (respawnTime < WilyMechFistRespawn.END) return
        state = WilyMechFistState.REST
        services.audio.playSound(SoundAsset.SMB3_THWOMP_SOUND, false)
        shake(
            duration = SETTLE_SHAKE_DUR,
            vertical = true
        )
    }

    private fun placeRespawning() {
        center.y = WilyMechFistRespawn.cellY(respawnTime) + WilyMechFistMotion.SIDE_CENTER_IN_CELL_Y
        lightFrame = LIT_FRAME
    }

    private fun mirrorX(x: Float) = WilyMechFistMotion.mirrorX(
        x = x,
        side = side
    )

    private fun restX() = mirrorX(WilyMechFistMotion.REST_X)

    /** The two fists hover against each other: one goes down as the other one goes up. */
    private fun hoverAt(x: Float, y: Float) {
        val offset = WilyMechFistCurves.hover(stateTime)
        center.set(x, y + if (side == WilyMechSide.LEFT) offset else -offset)
    }

    private fun goTo(state: WilyMechFistState, duration: Float) {
        this.state = state
        stateTimer.resetDuration(duration)
    }

    private fun easeFromTo(x: Float, y: Float, out: Vector2) {
        val t = Interpolation.smooth.apply(stateTimer.getRatio())
        out.set(moveFrom.x + (x - moveFrom.x) * t, moveFrom.y + (y - moveFrom.y) * t)
    }

    /** The other pose, with the fist's top at the same height; the turn is harmless for [TURN_DUR]. */
    private fun turnTo(pose: WilyMechFistPose) {
        if (pose == this.pose) return
        val drop = WilyMechFistMotion.DOWN_CENTER_DROP
        center.y += if (pose == WilyMechFistPose.DOWN) drop else -drop
        this.pose = pose
        turnLeft = TURN_DUR
    }

    private fun startAim() {
        aim.set(center)
        aimVelocity.setZero()
    }

    private fun followAimPlace(tilesPerSecond: Float, delta: Float) = WilyMechFistCurves.follow(
        position = aim,
        velocity = aimVelocity,
        targetX = aimPlace.x,
        targetY = aimPlace.y,
        rate = FOLLOW_RATE,
        maxSpeed = tilesPerSecond * ART_PX_PER_TILE,
        delta = delta
    )

    private fun holdTimeLeft() = stateTimer.duration - stateTimer.time

    /** The fist at its aim, pulled back from its course as the hold runs out. */
    private fun windUp() {
        center.set(aim).mulAdd(course, -WilyMechFistCurves.pullBack(holdTimeLeft()))
    }

    /** True at the end of a hold: the rocket burns, and the fist strains against it until the launch. */
    private fun ignited() = when (state) {
        WilyMechFistState.TELL, WilyMechFistState.HOLD, WilyMechFistState.RAM_HOLD ->
            holdTimeLeft() <= WilyMechFistCurves.IGNITE_LEAD

        else -> false
    }

    /** Starts the flight to ([x], [y]) with a burst of smoke across the rocket. */
    private fun launch(state: WilyMechFistState, x: Float, y: Float) {
        moveFrom.set(center)
        flightEnd.set(x, y)
        course.set(flightEnd).sub(center).nor()
        this.state = state
        for (i in -1..1) puffSmoke(
            behind = ROCKET_BEHIND_CENTER,
            across = i * SMOKE_BURST_SPREAD
        )
    }

    /** Flies on; true when the fist is at the end of its course. */
    private fun fly(tilesPerSecond: Float, delta: Float): Boolean {
        val distance = WilyMechFistCurves.launchDistance(
            time = stateTime,
            topSpeed = tilesPerSecond * ART_PX_PER_TILE
        )
        if (distance >= moveFrom.dst(flightEnd)) {
            center.set(flightEnd)
            return true
        }
        center.set(moveFrom).mulAdd(course, distance)
        smoke.trail(
            delta = delta,
            x = behindX(behind = FLAME_END_BEHIND_CENTER, across = 0f),
            y = behindY(behind = FLAME_END_BEHIND_CENTER, across = 0f)
        )
        return false
    }

    private fun puffSmoke(behind: Float, across: Float) = smoke.puff(
        x = behindX(behind = behind, across = across),
        y = behindY(behind = behind, across = across)
    )

    /** The art x of the point [behind] the fist's center on the rocket's side, [across] art px off its axis. */
    private fun behindX(behind: Float, across: Float) = center.x + when {
        pose == WilyMechFistPose.DOWN -> across
        side == WilyMechSide.LEFT -> -behind
        else -> behind
    }

    private fun behindY(behind: Float, across: Float) =
        center.y + if (pose == WilyMechFistPose.DOWN) -behind else across

    /** The fist goes to its line-up place, which follows Mega Man in a level ram; at the end its aim locks. */
    private fun lineUpRam(delta: Float) {
        val playerY = WilyMechFistMotion.toArtY(
            room = room,
            gameY = targetPlayer.body.getCenter().y
        )
        val place = ram.lineUpPlace(
            side = side,
            playerY = playerY,
            out = GameObjectPools.fetch(Vector2::class)
        )
        aimPlace.set(place)
        followAimPlace(
            tilesPerSecond = WilyMechFistRam.LINE_UP_SPEED,
            delta = delta
        )
        center.set(aim)
        if (!stateTimer.isFinished()) return
        when (ram.kind) {
            WilyMechRamKind.LEVEL -> ram.lockLevel(
                side = side,
                centerY = aimPlace.y
            )

            WilyMechRamKind.DIVE -> lockDive()
        }
        course.set(ram.end).sub(aimPlace).nor()
        services.audio.playSound(SoundAsset.CAPSULE_AIM_LOCK_SOUND, false)
        goTo(
            state = WilyMechFistState.RAM_HOLD,
            duration = WilyMechFistRam.HOLD_DUR
        )
    }

    /**
     * The dive aims at the ground under Mega Man, also when he is in the air or on a wall, and the fist turns knuckles
     * down for it ([TURN_DUR]).
     */
    private fun lockDive() {
        val landingX = ram.diveLandingX(
            side = side,
            fromX = aimPlace.x,
            playerX = playerArtX()
        )
        ram.lockDive(
            landingX = landingX,
            groundTop = floorTopUnder(landingX)
        )
        turnTo(WilyMechFistPose.DOWN)
        aim.set(center)
        aimPlace.y += WilyMechFistMotion.DOWN_CENTER_DROP
    }

    private fun playerArtX() = WilyMechFistMotion.toArtX(
        room = room,
        gameX = targetPlayer.body.getCenter().x
    )

    /** Mega Man's x in art px, between the walls: the slam tracks him. */
    private fun trackX() = playerArtX().coerceIn(WilyMechFistMotion.SLAM_MIN_X, WilyMechFistMotion.SLAM_MAX_X)

    /**
     * The art y of the highest ground top under a down fist with its center at [artX],
     * [WilyMechFistMotion.SLAM_GROUND_PROBE] to each side.
     */
    private fun floorTopUnder(artX: Float): Float {
        val half = WilyMechFistMotion.SLAM_GROUND_PROBE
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
            if (right <= artX - half || left >= artX + half) continue
            val groundTop = WilyMechFistMotion.toArtY(
                room = room,
                gameY = ground.getMaxY()
            )
            if (groundTop < top) top = groundTop
        }
        if (top == Float.MAX_VALUE) throw IllegalStateException(
            "$TAG: no ground under a slam or a dive at art x $artX; the room needs lazor_ground_N under the whole floor"
        )
        return top
    }

    /**
     * The wall or the ground hit: a thwomp over a rumble, a shake that dies out ([HIT_SHAKE_STEPS]), the dust, chunks
     * and rubble at the surface ([hitSurface]), and the rocket goes out in a puff.
     */
    private fun stick(duration: Float) {
        goTo(
            state = WilyMechFistState.STUCK,
            duration = duration
        )
        hitSurface()
        puffSmoke(
            behind = ROCKET_BEHIND_CENTER,
            across = 0f
        )
        services.audio.playSound(SoundAsset.SMB3_THWOMP_SOUND, false)
        services.audio.playSound(SoundAsset.QUAKE_SOUND, false)
        shakeFromHit(firstStep = 0)
    }

    /**
     * Tells the rubble where the fist went in: the surface is [WilyMechFistMotion.STUCK_DEPTH] inside the fist's far
     * end. A down fist is in the ground; a side fist is in the far wall.
     */
    private fun hitSurface() {
        val reach = WilyMechFistMotion.FIST_LONG / 2f - WilyMechFistMotion.STUCK_DEPTH
        val impact = rubble!!.impact
        when {
            pose == WilyMechFistPose.DOWN -> impact.hitGround(
                centerX = flightEnd.x,
                top = flightEnd.y + reach
            )

            side == WilyMechSide.LEFT -> impact.hitWall(
                facing = WilyMechImpactFacing.LEFT,
                surface = flightEnd.x + reach,
                centerY = flightEnd.y
            )

            else -> impact.hitWall(
                facing = WilyMechImpactFacing.RIGHT,
                surface = flightEnd.x - reach,
                centerY = flightEnd.y
            )
        }
    }

    /**
     * The steps of [HIT_SHAKE_STEPS] from [firstStep] on. The later steps are delayed runs of the game, as the blasts
     * of [explode] are.
     */
    private fun shakeFromHit(firstStep: Int) {
        val vertical = pose == WilyMechFistPose.DOWN
        for (step in firstStep until HIT_SHAKE_STEPS.size) {
            val amount = HIT_SHAKE_STEPS[step] * ConstVals.GAME_PX_PER_NES_PX / (ConstVals.PPM * ConstVals.PPM)
            if (step == firstStep) shake(
                duration = HIT_SHAKE_STEP_DUR,
                vertical = vertical,
                amount = amount,
                interval = 0f
            ) else MegaUtilMethods.delayRun(services, HIT_SHAKE_STEP_GAP * (step - firstStep)) {
                shake(
                    duration = HIT_SHAKE_STEP_DUR,
                    vertical = vertical,
                    amount = amount,
                    interval = 0f
                )
            }
        }
    }

    /**
     * Shakes the view to one side, then the other, each [interval] (0: each frame), by [amount] in the unit of the
     * game's other shakes: game px / PPM squared. The level moves the view for one frame per step, and takes no shake
     * while another one runs.
     */
    private fun shake(
        duration: Float,
        vertical: Boolean,
        amount: Float = IMPACT_SHAKE,
        interval: Float = IMPACT_SHAKE_INTERVAL
    ) = services.events.submitEvent(
        Event(
            EventType.SHAKE_CAM, props(
                ConstKeys.DURATION pairTo duration,
                ConstKeys.INTERVAL pairTo interval,
                ConstKeys.X pairTo if (vertical) 0f else amount * ConstVals.PPM,
                ConstKeys.Y pairTo if (vertical) amount * ConstVals.PPM else 0f
            )
        )
    )

    /**
     * The return is in the side pose, from wherever the fist is. A down fist first turns from down to side in place
     * ([TURN_DUR]): the side picture blinks and the wider body is harmless, and no glow shows, until it has turned.
     * A stuck fist pulls out with a scrape, the last step of the hit's shake, and a smaller burst of dust and chunks;
     * its rubble breaks up and leaves a crack mark that fades.
     */
    private fun startReturn() {
        if (state == WilyMechFistState.STUCK) {
            center.set(flightEnd)
            rubble!!.impact.pullOut()
            shakeFromHit(firstStep = HIT_SHAKE_STEPS.size - 1)
            services.audio.playSound(SoundAsset.CAPSULE_WALK_RAISE_SOUND, false)
        }
        returnDelay = if (pose == WilyMechFistPose.DOWN) TURN_DUR else 0f
        turnTo(WilyMechFistPose.SIDE)
        returnPath.start(
            from = center,
            toX = restX(),
            toY = WilyMechFistMotion.REST_Y,
            climbs = climbsInReturn
        )
        state = WilyMechFistState.RETURN
    }

    private fun glowShown() = when (state) {
        WilyMechFistState.REST, WilyMechFistState.MOVE_AWAY, WilyMechFistState.AWAY, WilyMechFistState.LINE_UP -> true
        WilyMechFistState.TELL, WilyMechFistState.HOLD -> !ignited()
        WilyMechFistState.RAM_HOLD -> turnLeft <= 0f && !ignited()
        WilyMechFistState.RISE_TRACK, WilyMechFistState.RETURN -> turnLeft <= 0f

        WilyMechFistState.STAND_UP, WilyMechFistState.ENTERING -> WilyMechFistPowerOn.glowSputters(powerOnTime())
        else -> false
    }

    private fun flameShown() = when (state) {
        WilyMechFistState.FLY, WilyMechFistState.SLAM, WilyMechFistState.RAM -> true
        WilyMechFistState.STAND_UP, WilyMechFistState.ENTERING -> WilyMechFistPowerOn.coughs(powerOnTime())
        else -> ignited()
    }

    /** Seconds into the power-on beat of a harmless fist ([WilyMechFistPowerOn]), negative before it. */
    private fun powerOnTime() =
        if (state == WilyMechFistState.ENTERING) WilyMechFistRespawn.powerOnTime(respawnTime) else standUpPowerOnTime

    /**
     * The frame of `fist/off` that a harmless fist shows, or -1 for the lit art: dormant until the sweep of its
     * power-on beat has passed, and in the stand-up only from the mech's half light on (the levels under it are dark).
     */
    private fun offFrame() = when (state) {
        WilyMechFistState.ENTERING -> WilyMechFistPowerOn.frame(powerOnTime())
        WilyMechFistState.STAND_UP -> when {
            lightFrame < LIT_FRAME - 1 -> -1
            lightFrame < LIT_FRAME -> WilyMechFistPowerOn.HALF_FRAME
            else -> WilyMechFistPowerOn.frame(powerOnTime())
        }

        else -> -1
    }

    private fun piecesShown() = state == WilyMechFistState.ENTERING && WilyMechFistRespawn.piecesShown(respawnTime)

    override fun canBeDamagedBy(damager: IDamagerEntity) =
        !invincible && damager is IOwnable<*> && damager.owner.asPlayer != null

    override fun takeDamageFrom(damager: IDamagerEntity): Boolean {
        health -= if (damager is Bullet) 1 else 2
        damageBlinkTimer.reset()
        services.audio.playSound(SoundAsset.ENEMY_DAMAGE_SOUND, false)
        if (health <= 0) explode()
        return true
    }

    /**
     * Destroys the fist with a blast (the boss calls it at the mech's defeat, and the fist itself when its health runs
     * out): the explosion at its center, a 0.15 s shake, and [BURST_OFFSETS] small blasts over its body, [BURST_INTERVAL]
     * apart. The blasts are delayed runs of the game, not of this entity, so they go on after it is destroyed, and none
     * of them hurts. A plain `destroy()` makes none of it.
     */
    fun explode() {
        if (!existenceState.liveAfterUpdate) return
        if (!existenceState.liveNow) {
            destroy()
            return
        }
        GameLogger.debug(TAG, "explode(): side=$side")
        val blastCenter = body.getCenter()
        val centerX = blastCenter.x
        val centerY = blastCenter.y
        spawnBlast(
            x = centerX,
            y = centerY,
            size = Explosion.DEFAULT_SIZE
        )
        services.audio.playSound(SoundAsset.EXPLOSION_2_SOUND, false)
        shake(
            duration = EXPLODE_SHAKE_DUR,
            vertical = pose == WilyMechFistPose.DOWN
        )
        val width = body.getWidth()
        val height = body.getHeight()
        for (i in 0 until BURST_OFFSETS.size / 2) {
            val x = centerX + BURST_OFFSETS[i * 2] * width
            val y = centerY + BURST_OFFSETS[i * 2 + 1] * height
            MegaUtilMethods.delayRun(services, BURST_INTERVAL * (i + 1)) {
                spawnBlast(
                    x = x,
                    y = y,
                    size = BURST_BLAST_SIZE
                )
            }
        }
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
     * True while the top of the fist is stood on: a side fist that rests, punches, rams level, is stuck or returns, and
     * is not higher than at rest. Not in the stand-up, not a replacement before it rests, not a fist that moves away or
     * has moved away, and not a down fist or one that turns.
     */
    private fun standable() = pose == WilyMechFistPose.SIDE && turnLeft <= 0f &&
        WilyMechFistTop.lowEnough(center.y) && when (state) {
        WilyMechFistState.REST, WilyMechFistState.TELL, WilyMechFistState.FLY, WilyMechFistState.LINE_UP,
        WilyMechFistState.RAM_HOLD, WilyMechFistState.RAM, WilyMechFistState.STUCK, WilyMechFistState.RETURN -> true

        else -> false
    }

    /** The one-way platform of the top: no side, no sound, and shots pass it. It follows the top in [moveTop]. */
    private fun spawnTopBlock() {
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
                ConstKeys.CULL_OUT_OF_BOUNDS pairTo false,
                ConstKeys.BOUNDS pairTo topBounds(GameObjectPools.fetch(GameRectangle::class)),
                ConstKeys.BODY_LABELS pairTo objectSetOf(BodyLabel.COLLIDE_DOWN_ONLY),
                ConstKeys.ON pairTo false,
                ConstKeys.ACTIVE pairTo false
            )
        )
        topBlock = block
    }

    /** The safe band on the flat part of a side fist's top, in game px: its top edge is the top art row. */
    private fun topBounds(out: GameRectangle): GameRectangle {
        val px = ConstVals.GAME_PX_PER_NES_PX
        val bottomLeft = WilyMechFistMotion.toGame(
            room = room,
            artX = center.x - WilyMechFistMotion.SIDE_CENTER_IN_CELL_X + WilyMechFistTop.spanLeft(side),
            artY = center.y - WilyMechFistMotion.SIDE_CENTER_IN_CELL_Y + WilyMechFistTop.LINE_IN_CELL_Y +
                WilyMechFistTop.BAND,
            out = GameObjectPools.fetch(Vector2::class)
        )
        return out.set(bottomLeft.x, bottomLeft.y, WilyMechFistTop.SPAN_WIDTH * px, WilyMechFistTop.BAND * px)
    }

    /**
     * Runs in each world cycle, before the bodies move. The block takes the velocity that brings it to the top in one
     * step, so that `FeetBlockRule` carries a rider by the block's position delta; it trails the fist by one step. A top
     * that is not [standable] turns the block off, and a rider falls through the fist unhurt ([riders]). The catch: a
     * player in the air, at or after the top of his jump, with his feet in the band under the top line and over the
     * block, is set on the top.
     */
    private fun moveTop() {
        val block = topBlock ?: return
        val top = topBounds(GameObjectPools.fetch(GameRectangle::class))
        val step = services.settings.performance.fixedStep
        block.body.physics.velocity.set(
            (top.getX() - block.body.getX()) / step,
            (top.getY() - block.body.getY()) / step
        )
        val on = standable()
        block.body.physics.collisionOn = on
        block.blockFixture.setActive(on)
        val fistBounds = body.getBounds()
        val blockTop = block.body.getMaxY()
        val band = WilyMechFistTop.BAND * ConstVals.GAME_PX_PER_NES_PX
        val feetHalfWidth = ConstVals.PPM / 4f
        players.forEachLive { player ->
            val rider = player.body
            if (rider.hasFeetBlock(block)) riders.add(player)
            else if (!rider.getBounds().overlaps(fistBounds)) riders.remove(player)
            val x = rider.getCenter().x
            val caught = on && rider.physics.velocity.y <= 0f && !rider.isSensing(BodySense.FEET_ON_GROUND) &&
                rider.getY() < blockTop && rider.getY() >= blockTop - band &&
                x >= block.body.getX() - feetHalfWidth && x <= block.body.getMaxX() + feetHalfWidth
            if (caught) {
                rider.setY(blockTop)
                rider.physics.velocity.y = 0f
                riders.add(player)
            }
        }
    }

    /**
     * The fist hurts no rider ([riders]), and no player whose feet are in the safe band of a side fist's top, or
     * [WilyMechFistTop.GRAZE] under it.
     */
    override fun canDamage(damageable: IDamageableEntity): Boolean {
        if (damageable is IPlayer && riders.contains(damageable)) return false
        if (pose != WilyMechFistPose.SIDE || damageable !is IBodyEntity) return true
        // The body's top is 1 art px over the top art row
        val safeDepth = WilyMechFistTop.LINE_IN_CELL_Y - 1f + WilyMechFistTop.BAND + WilyMechFistTop.GRAZE
        return damageable.body.getY() < body.getMaxY() - safeDepth * ConstVals.GAME_PX_PER_NES_PX
    }

    /**
     * The damager and the damageable are on while the glow or the flame shows. The damageable covers the whole fist.
     * The damager of a side fist leaves out the top ([WilyMechFistTop.BAND]) and
     * [WilyMechFistTop.DAMAGER_BOTTOM_TRIM] at the bottom; a down fist hurts on its whole body.
     */
    private fun applyFixtures() {
        val on = hurts
        val px = ConstVals.GAME_PX_PER_NES_PX
        val side = pose == WilyMechFistPose.SIDE
        // The body's top is 1 art px over the top art row
        val topCut = if (side) (WilyMechFistTop.LINE_IN_CELL_Y - 1f + WilyMechFistTop.BAND) * px else 0f
        val bottomCut = if (side) WilyMechFistTop.DAMAGER_BOTTOM_TRIM * px else 0f
        (damagerFixture.rawShape as GameRectangle).setSize(body.getWidth(), body.getHeight() - topCut - bottomCut)
        damagerFixture.offsetFromBodyAttachment.set(0f, (bottomCut - topCut) / 2f)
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
            moveTop()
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
            .sprite(
                SOCKET_HATCH,
                GameSprite(DrawingPriority(DrawingSection.BACKGROUND, WilyMechPose.SOCKET_HATCH_DRAW_VALUE))
                    .apply { usesBodyDrawOffset = false }
            )
            .preProcess { _, sprite -> placeSocketHatch(sprite) }
            .sprite(
                PIECE_IN_HOLE,
                GameSprite(DrawingPriority(DrawingSection.BACKGROUND, WilyMechPose.SOCKET_PIECE_DRAW_VALUE))
                    .apply { usesBodyDrawOffset = false }
            )
            .preProcess { _, sprite -> placePieceInHole(sprite) }
            .sprite(SOCKET_LAMP, socketFxSprite())
            .preProcess { _, sprite -> placeSocketLamp(sprite) }
        for (i in 0 until WilyMechFistSmoke.SLOTS) builder
            .sprite(
                SMOKE_KEYS[i],
                GameSprite(DrawingPriority(DrawingSection.BACKGROUND, WilyMechPose.FIST_PARTS_DRAW_VALUE))
                    .apply { usesBodyDrawOffset = false }
            )
            .preProcess { _, sprite -> placeSmoke(i, sprite) }
        for (i in 0 until WilyMechFistRespawn.PIECES.size) {
            val piece = WilyMechFistRespawn.PIECES[i]
            val drawValue = if (piece == WilyMechFistPiece.SKULL_CUBE) WilyMechPose.FIST_SKULL_CUBE_DRAW_VALUE
            else WilyMechPose.FIST_DRAW_VALUE
            builder
                .sprite(
                    PIECE_KEYS[i],
                    GameSprite(DrawingPriority(DrawingSection.BACKGROUND, drawValue))
                        .apply { usesBodyDrawOffset = false }
                )
                .preProcess { _, sprite -> placePieceUnderSocket(piece, sprite) }
        }
        for (i in 0 until WilyMechFistRespawn.SEAMS) builder
            .sprite(SEAM_KEYS[i], socketFxSprite())
            .preProcess { _, sprite -> placeSeam(i, sprite) }
        for (i in 0 until WilyMechFistRespawn.STEAMS) builder
            .sprite(SOCKET_STEAM_KEYS[i], socketFxSprite())
            .preProcess { _, sprite -> placeSocketSteam(i, sprite) }
        for (i in 0 until WilyMechFistRespawn.SPARKS) builder
            .sprite(SOCKET_SPARK_KEYS[i], socketFxSprite())
            .preProcess { _, sprite -> placeSocketSpark(i, sprite) }
        return builder.build()
    }

    private fun socketFxSprite() =
        GameSprite(DrawingPriority(DrawingSection.BACKGROUND, WilyMechPose.SOCKET_FX_DRAW_VALUE))
            .apply { usesBodyDrawOffset = false }

    private fun placeSocketHatch(sprite: GameSprite) {
        val frame = if (state == WilyMechFistState.ENTERING) WilyMechFistRespawn.hatchFrame(respawnTime) else -1
        sprite.hidden = frame < 0
        if (sprite.hidden) return
        sprite.setRegion(socketHatchFrames[frame])
        val width = WilyMechFistRespawn.HATCH_CELL_WIDTH
        placeArt(
            sprite = sprite,
            artX = if (side == WilyMechSide.LEFT) WilyMechFistRespawn.HATCH_X
            else mirrorX(WilyMechFistRespawn.HATCH_X) - width,
            artY = WilyMechFistRespawn.HATCH_Y,
            width = width,
            height = WilyMechFistRespawn.HATCH_CELL_HEIGHT
        )
        sprite.setFlip(side == WilyMechSide.RIGHT, false)
    }

    /** The part of a piece that the open hole shows, over the hatch. */
    private fun placePieceInHole(sprite: GameSprite) {
        val piece = if (piecesShown()) WilyMechFistRespawn.pieceInHole(respawnTime) else null
        sprite.hidden = piece == null
        if (piece == null) return
        placePieceRows(
            sprite = sprite,
            piece = piece,
            top = WilyMechFistRespawn.holeOpenTopY(respawnTime),
            bottom = WilyMechFistRespawn.HOLE_BOTTOM_Y
        )
    }

    /** The part of a piece that has left the socket: the rows under its lower lip. */
    private fun placePieceUnderSocket(piece: WilyMechFistPiece, sprite: GameSprite) {
        sprite.hidden = !piecesShown()
        if (sprite.hidden) return
        placePieceRows(
            sprite = sprite,
            piece = piece,
            top = WilyMechFistRespawn.SOCKET_BOTTOM_Y,
            bottom = Float.MAX_VALUE
        )
    }

    /** Shows the rows of [piece] from the art y [top] until [bottom], or hides [sprite] when it has none there. */
    private fun placePieceRows(sprite: GameSprite, piece: WilyMechFistPiece, top: Float, bottom: Float) {
        val pieceY = piece.y(respawnTime)
        val from = maxOf(pieceY, top)
        val rows = (minOf(pieceY + piece.height, bottom) - from).toInt()
        sprite.hidden = rows <= 0
        if (sprite.hidden) return
        pieceRows.setRegion(regions[piece.region], 0, (from - pieceY).toInt(), piece.width, rows)
        sprite.setRegion(pieceRows)
        val pieceX = piece.x(respawnTime)
        placeArt(
            sprite = sprite,
            artX = if (side == WilyMechSide.LEFT) pieceX else mirrorX(pieceX) - piece.width,
            artY = from,
            width = piece.width,
            height = rows
        )
        sprite.setFlip(side == WilyMechSide.RIGHT, false)
    }

    private fun placeSeam(index: Int, sprite: GameSprite) {
        sprite.hidden = state != WilyMechFistState.ENTERING || !WilyMechFistRespawn.seamsFlash(respawnTime)
        if (sprite.hidden) return
        sprite.setRegion(regions[WHITE_REGION])
        val x = WilyMechFistRespawn.seamX(index)
        val width = WilyMechFistRespawn.seamWidth(index)
        placeArt(
            sprite = sprite,
            artX = if (side == WilyMechSide.LEFT) x else mirrorX(x) - width,
            artY = WilyMechFistRespawn.seamY(index),
            width = width,
            height = WilyMechFistRespawn.seamHeight(index)
        )
    }

    private fun placeSocketLamp(sprite: GameSprite) {
        sprite.hidden = state != WilyMechFistState.ENTERING
        if (sprite.hidden) return
        sprite.setRegion(regions[WHITE_REGION])
        sprite.color = if (WilyMechFistRespawn.lampBright(respawnTime)) LAMP_BRIGHT_COLOR else LAMP_COLOR
        placeArt(
            sprite = sprite,
            artX = mirrorX(WilyMechFistRespawn.LAMP_CENTER_X) - WilyMechFistRespawn.LAMP_WIDTH / 2f,
            artY = WilyMechFistRespawn.LAMP_TOP_Y,
            width = WilyMechFistRespawn.LAMP_WIDTH,
            height = WilyMechFistRespawn.LAMP_HEIGHT
        )
    }

    /** The impact dust, whose surface is its right edge, a quarter turn counterclockwise: it blows down off the socket. */
    private fun placeSocketSteam(index: Int, sprite: GameSprite) {
        val frame =
            if (state == WilyMechFistState.ENTERING) WilyMechFistRespawn.steamFrame(index, respawnTime) else -1
        sprite.hidden = frame < 0
        if (sprite.hidden) return
        sprite.setRegion(dustFrames[frame])
        val offset = if (index == 0) -WilyMechFistRespawn.STEAM_OFFSET_X else WilyMechFistRespawn.STEAM_OFFSET_X
        placeArt(
            sprite = sprite,
            artX = mirrorX(WilyMechFistRespawn.SOCKET_CENTER_X + offset) - DUST_CELL_SIZE / 2f,
            artY = WilyMechFistRespawn.SOCKET_BOTTOM_Y,
            width = DUST_CELL_SIZE,
            height = DUST_CELL_SIZE
        )
        sprite.setOriginCenter()
        sprite.rotation = 90f
    }

    private fun placeSocketSpark(index: Int, sprite: GameSprite) {
        val frame =
            if (state == WilyMechFistState.ENTERING) WilyMechFistRespawn.sparkFrame(index, respawnTime) else -1
        sprite.hidden = frame < 0
        if (sprite.hidden) return
        sprite.setRegion(socketSparkFrames[frame])
        val half = WilyMechStandUp.LINK_SPARK_CELL_SIZE / 2f
        placeArt(
            sprite = sprite,
            artX = mirrorX(WilyMechFistRespawn.sparkX(index, respawnTime)) - half,
            artY = WilyMechFistRespawn.sparkY(index, respawnTime) - half,
            width = WilyMechStandUp.LINK_SPARK_CELL_SIZE,
            height = WilyMechStandUp.LINK_SPARK_CELL_SIZE
        )
    }

    private fun placeFist(sprite: GameSprite) {
        val down = pose == WilyMechFistPose.DOWN
        sprite.setRegion(fistRegion())
        val cell = cellTopLeft(GameObjectPools.fetch(Vector2::class))
        val rattle = rattleOffset()
        placeArt(
            sprite = sprite,
            artX = cell.x + if (down) rattle else 0f,
            artY = cell.y + if (down) 0f else rattle,
            width = if (down) WilyMechFistMotion.DOWN_CELL_WIDTH else WilyMechFistMotion.SIDE_CELL_WIDTH,
            height = if (down) WilyMechFistMotion.DOWN_CELL_HEIGHT else WilyMechFistMotion.SIDE_CELL_HEIGHT
        )
        sprite.setFlip(!down && side == WilyMechSide.RIGHT, false)
        // The mech's parts take no draw offset: the fist rises, and locks together under its pod, in step with them
        sprite.usesBodyDrawOffset = state != WilyMechFistState.STAND_UP && state != WilyMechFistState.ENTERING
        sprite.hidden = lightFrame == WilyMechPose.LYING_SILHOUETTE_FRAME || damageBlinkHides() || piecesShown()
    }

    /**
     * The rattle of a stuck fist about to pull out, along the surface that it sticks in: 0 or 1 art px, and to both
     * sides in its second half. A fist strains against its burning rocket in the same way before the launch.
     */
    private fun rattleOffset(): Float {
        val left = holdTimeLeft()
        if (state == WilyMechFistState.STAND_UP || state == WilyMechFistState.ENTERING)
            return WilyMechFistPowerOn.rattle(powerOnTime())
        val rattles = state == WilyMechFistState.STUCK && !holdsStuck && left <= PULL_OUT_DUR
        if (!rattles && !ignited()) return 0f
        val out = (left / RATTLE_INTERVAL).toInt() % 2 == 1
        return if (out) 1f else if (rattles && left < PULL_OUT_DUR / 2f) -1f else 0f
    }

    private fun placeSmoke(slot: Int, sprite: GameSprite) {
        val frame = smoke.frame(slot)
        sprite.hidden = frame < 0
        if (sprite.hidden) return
        sprite.setRegion(smokeFrames[frame])
        val size = WilyMechFistSmoke.CELL_SIZE
        placeArt(
            sprite = sprite,
            artX = smoke.centers[slot].x - size / 2f,
            artY = smoke.centers[slot].y - size / 2f,
            width = size,
            height = size
        )
    }

    private fun damageBlinkHides() = !damageBlinkTimer.isFinished() &&
        (damageBlinkTimer.time / DAMAGE_BLINK_INTERVAL).toInt() % 2 == 0

    /** The tell frame of the turn: the bright one first, then the plain one. */
    private fun turnBlink() = 1 - ((TURN_DUR - turnLeft) / TURN_BLINK_INTERVAL).toInt().coerceAtMost(1)

    /**
     * The warn frame that shows in place of the fist's plain art, or -1: only while the fist [hurts]. At rest and in
     * the other states with the glow it pulses slowly between plain and warm; at an aim lock the hot frame takes the
     * place of the plain frame of the blink, so the bright blink frame stays; in flight hot and warm take turns.
     */
    private fun warnFrame(blink: Int) = if (!hurts) -1 else when (state) {
        WilyMechFistState.TELL, WilyMechFistState.HOLD, WilyMechFistState.RAM_HOLD ->
            if (blink == 0) WilyMechFistTop.HOT_FRAME else -1

        WilyMechFistState.FLY, WilyMechFistState.SLAM, WilyMechFistState.RAM -> WilyMechFistTop.flightWarnFrame(clock)
        else -> WilyMechFistTop.restWarnFrame(hurtTime)
    }

    private fun fistRegion(): TextureRegion {
        val blink = (stateTimer.time / TELL_BLINK_INTERVAL).toInt() % 2
        val warn = warnFrame(blink)
        if (warn >= 0) return (if (pose == WilyMechFistPose.DOWN) downWarnFrames else sideWarnFrames)[warn]
        val off = offFrame()
        if (off >= 0) return if (pose == WilyMechFistPose.DOWN) regions[WilyMechFistPowerOn.DOWN_REGION]
        else sideOffFrames[off]
        return if (pose == WilyMechFistPose.DOWN) when (state) {
            WilyMechFistState.STUCK -> regions[DOWN_STUCK]
            WilyMechFistState.HOLD, WilyMechFistState.RAM_HOLD -> downTellFrames[blink]
            else -> downTellFrames[if (turnLeft > 0f) turnBlink() else 0]
        } else when (state) {
            WilyMechFistState.STUCK -> regions[SIDE_STUCK]
            WilyMechFistState.TELL, WilyMechFistState.RAM_HOLD -> sideTellFrames[blink]
            WilyMechFistState.RETURN -> if (turnLeft > 0f) sideTellFrames[turnBlink()] else sideLightFrames[lightFrame]
            else -> sideLightFrames[lightFrame]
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
     * The flame, which has only its two short frames until the launch: behind a side fist, at (-26, 0) art px from its
     * cell (right: +58); over a down fist, the same strip a quarter turn clockwise (a 90-degree step, so no pixel leaves
     * the grid), its box at (0, -26) from the down cell.
     */
    private fun placeFlame(sprite: GameSprite) {
        sprite.hidden = !flameShown()
        if (sprite.hidden) return
        val frame = (clock / FLAME_FRAME_DUR).toInt() % FLAME_FRAMES
        val short = ignited() || state == WilyMechFistState.STAND_UP || state == WilyMechFistState.ENTERING
        sprite.setRegion(flameFrames[if (short) frame or 1 else frame])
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

    override fun getType() = EntityType.HAZARD
}
