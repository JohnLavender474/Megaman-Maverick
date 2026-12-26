package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Interpolation
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.LongArray
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.OrderedSet
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.shapes.IGameShape2D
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
import com.maverick.game.engine.world.body.IFixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechElectricAim
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistBlock
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistBox
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistCurves
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistFlame
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistGlowLook
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistHull
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistLane
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistMotion
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistPiece
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistPose
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistPowerOn
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistRam
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistRespawn
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistReturn
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistReturnRoute
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistSmoke
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistWaveCourse
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechImpactFacing
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechPalm
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechPalmBeat
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechPalmLook
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechPalmPose
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechPose
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechRamKind
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechSide
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechStandUp
import com.megaman.maverick.game.entities.contracts.IHazard
import com.megaman.maverick.game.entities.contracts.IOwnable
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.decorations.WilyMechFistExplosion
import com.megaman.maverick.game.entities.decorations.WilyMechFistRubble
import com.megaman.maverick.game.entities.explosions.ChargedShotExplosion
import com.megaman.maverick.game.entities.explosions.IceBombExplosion
import com.megaman.maverick.game.entities.explosions.ReactorExplosion
import com.megaman.maverick.game.entities.players.PlayerSabreSlash
import com.megaman.maverick.game.entities.projectiles.Bullet
import com.megaman.maverick.game.entities.projectiles.PreciousGem
import com.megaman.maverick.game.entities.projectiles.PreciousShard
import com.megaman.maverick.game.entities.projectiles.WilyMechFistWave
import com.megaman.maverick.game.entities.projectiles.WilyMechPalmOrb
import com.megaman.maverick.game.entities.utils.hardMode
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.players.asPlayer
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.MegaUtilMethods
import com.megaman.maverick.game.utils.OwnedArray
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.Receivers
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getCenter
import com.megaman.maverick.game.world.body.getEntity
import com.megaman.maverick.game.world.body.setReceiver
import kotlin.math.sqrt

/** The steps of a phase 3 fist ([WilyMechFist]). */
enum class WilyMechFistState {
    STAND_UP, ENTERING, REST, MOVE_AWAY, AWAY, TELL, FLY, RISE_TRACK, HOLD, SLAM, LINE_UP, RAM_HOLD, RAM, STUCK, RETURN,
    PALM
}

/**
 * A rocket fist of the phase 3 mech (`WilyFinalBoss`), one per side, floating free. The boss
 * commands it ([punch], [slam], [ram], [palmAttack], [moveAway], [returnToRest], [releaseStuck]); the fist runs the
 * motion of each command.
 *
 * The first pair rises with the mech: in [WilyMechFistState.STAND_UP] the boss places the fist ([standUp]), it hurts
 * nobody and takes no damage, but it bounces shots ([dormantFistShown]); [startFight] then makes it live. A
 * replacement comes out of the socket under the
 * shoulder pod as 4 pieces that lock together ([WilyMechFistState.ENTERING], [WilyMechFistRespawn]), as harmless, and
 * rests when it has settled. In both states the fist shows the dormant art, dark as the mech's body, with no glow, and
 * ends with the same power-on beat ([WilyMechFistPowerOn], [offFrame]): a fist that looks dormant is harmless.
 *
 * Each launch is one chain ([WilyMechFistCurves]): the fist hovers, winds up against its course with its aim locked, the
 * rocket catches [WilyMechFistCurves.IGNITE_LEAD] before the launch, and the fist speeds up and leaves smoke.
 *
 * The rule of the two colors (owner, 2026-12-23): a live fist is [isSolid] on all sides, in blue and in red, with the
 * same block and the same contact, and also stuck, in a turn and as the open hand (owner, 2026-12-24). The block is
 * the wide body of the fist: its cuff and its nozzle are not solid while the flame burns there
 * ([WilyMechFistHull]). The body of a blue fist does not hurt. While the fist burns red, from the ignition to the hit,
 * it [hurts] each player who touches it, also one who stands on it. In both colors the rocket flame hurts on touch, as
 * that of `RocketPlatform` does ([flameFixtures], [WilyMechFistFlame]), for exactly as long as it is drawn, but for the
 * [TURN_DUR] in which a fist comes free of the floor ([comesOutOfFloor]). The blue flame burns in every state of a live
 * fist, at rest and on each move, and goes out only while the fist is stuck or burns red (owner, 2026-12-26). A dormant
 * fist hurts nobody, also when its rocket coughs or sputters in the power-on beat. A solid fist that squeezes Mega Man
 * hurts him once, in each move, and lets him out at a free side ([WilyMechFistBlock]); the flame still reaches him. A
 * stuck fist never hurts ([crush]). It rattles for [PULL_OUT_DUR] before it pulls out, and then it takes a rider along. A hit
 * and a pull-out throw dust and chunks, and rubble lies around the stuck fist
 * ([WilyMechFistRubble], which this fist spawns and tells; [hitSurface]). A fist whose health runs out [explode]s, and
 * so does one that the boss defeats (its own [WilyMechFistExplosion], which outlives it); a plain `destroy()` is
 * silent.
 *
 * Mega Man's shots bounce off the metal of a blue, red, stuck or stand-up fist ([shieldFixtures]; owner,
 * 2026-12-23) and cost it nothing. The shields meet only his shots, so the boss's own orbs and cubes pass.
 *
 * In the palm attack ([WilyMechFistState.PALM], [WilyMechPalm]) the fist turns upright at its wall and opens. The eye
 * in its palm is the only part of a fist that takes damage, while its shutter is open. The upright hand is blue: its
 * flame hurts, its metal does not. It is a block too; behind it, at its wall, Mega Man has room to climb out over it,
 * and as it comes down it moves a player under it aside, unhurt ([sparesSqueezed]).
 *
 * The fist's own body tells where it goes next, with no marker at the place. A fist that changes its place with no
 * attack first draws back from its way ([drawBackFrom]), then starts slowly. It carries a rider along, and slows down
 * for a moment before it squeezes him under the ceiling ([pace]). Its metal hurts nobody but by a squeeze ([crush]).
 * Its flame stays at the nozzle, so on some of these moves it leads the fist. A fist that comes home from a wall or
 * the ground goes over the heads of the players on the floor ([WilyMechFistReturn]).
 *
 * A stuck fist is a step: Mega Man jumps up its sides as up a wall and stands on it. With no flame, its cuff is solid
 * too, until just before it pulls out of a wall ([cuffReach], [WilyMechFistHull.STUCK_DOWN_BLOCK]).
 *
 * The look follows the rule ([WilyMechFistGlowLook]): violent while the fist [hurts], calm in every other live state;
 * the hold before each launch warns in blue and white, long enough for a rider to jump off
 * ([holdDuration]).
 */
class WilyMechFist(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ISpritesEntity, IDamagerEntity,
    IDamageableEntity, IHazard, IOwnable<WilyFinalBoss> {

    companion object {
        const val TAG = "WilyMechFist"

        const val ROCKET_GLOW = "rocket_glow"
        const val FLAME = "flame"
        const val AURA = "red_aura"
        const val PALM_EYE = "palm_eye"
        private const val PALM_EYE_DAMAGE = "palm_eye_damage"
        private const val PALM_EYE_TOP = "palm_eye_top"
        private const val PALM_MUZZLE = "palm_muzzle"

        /**
         * Buster shots on the eye in the palm; another weapon's shot counts 2. Hits stay from one opening to the next.
         * About 1 to 1.5 openings for plain shots from jumps, one for a stronger weapon.
         */
        const val MAX_HEALTH = 6
        private const val MAX_HEALTH_HARD = 8

        /** How far, in game px, the center of a blast can be from the shot that burst into it ([countedBefore]). */
        private const val BLAST_CENTER_TOLERANCE = 0.1f

        /** A shot this near to the open eye, in art px, meets the eye and not the metal next to it. */
        private const val PALM_EYE_REACH = 3f

        private const val DAMAGE_BLINK_INTERVAL = 0.05f

        /**
         * The warning of a move that is no attack: the fist draws back from its way. With [MOVE_AWAY_DUR] it is no
         * longer than the tell of the mouth and the opening of the plate, so that the walls are free when the head opens.
         */
        private const val DRAW_BACK_DUR = 0.3f
        private const val DRAW_BACK_DUR_HARD = 0.25f
        private const val MOVE_AWAY_DUR = 0.6f

        /** A fist that tracks or lines up reaches its speed over this many seconds. */
        private const val FOLLOW_SPEED_UP_DUR = 0.35f

        /** Each hold includes the final red ignition. Longer warnings risk an early jump landing back on the fist. */
        const val TELL_DUR = 0.6f + WilyMechFistCurves.IGNITE_LEAD
        private const val TELL_DUR_HARD = 0.45f + WilyMechFistCurves.IGNITE_LEAD

        /**
         * A punch's tell: the fist goes back to its wall and to its lane in this time, and waits there, blinking, for
         * the rest of the hold.
         */
        private const val LANE_MOVE_DUR = 0.4f

        /** A punch that holds for no head window sticks this long; one that holds ([holdsStuck]) stays until released. */
        const val STUCK_DUR = 0.8f

        /** The end of each stuck time: the fist rattles, before it pulls out. */
        const val PULL_OUT_DUR = 0.4f
        private const val RATTLE_INTERVAL = 0.05f

        /**
         * The slam: the fist draws back, turns knuckles down as it rises, tracks Mega Man, holds (the aim locks), slams,
         * and sticks in the floor.
         */
        const val RISE_TRACK_DUR = 1.2f
        const val FLOOR_STUCK_DUR = 1f
        private const val RISE_SPEED = 10f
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

        private const val GLOW_CELL_LONG = 64
        private const val GLOW_CELL_SHORT = 32
        private const val GLOW_MOUTH_IN_CELL = 24

        /** The short flame of a rocket that coughs in the power-on beat. */
        private const val FLAME_FRAMES = 2
        private const val FLAME_FRAME_DUR = 0.1f
        private const val FLAME_CELL_WIDTH = 32
        private const val FLAME_CELL_HEIGHT = 48

        /** The nozzle edge of the flame and the jet, from the rocket end of the fist's cell. */
        private const val FLAME_NOZZLE_IN_CELL = 6f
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

        /** The small shake of a settled replacement: a 1 art px step each interval. */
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
         * the side pose, which is 5.5 art px wider per side, with no shields. It is solid in the shape of
         * the new pose, and its top goes to the new height in the turn, with a rider ([blockBounds]). A turn
         * from side to down, as a slam starts to rise, and from side to the slant of a dive, at the start of its hold, is
         * the same. The fist's top stays at its height in each turn ([turnTo]).
         */
        private const val TURN_DUR = 0.08f
        private const val TURN_BLINK_INTERVAL = 0.04f

        /**
         * How far a fist rises, in art px, in the turn in which it comes out of the floor: the flame of the side pose
         * is then 1 art px over a Mega Man who stands beside the fist.
         */
        private const val FLOOR_PULL_OUT_RISE = 6f

        /**
         * The down fist's flame stands on the middle of its top, so a slam with a rider turns only this long after its
         * hold has started to blink.
         */
        private const val RIDDEN_SLAM_TURN_DELAY = 0.3f

        /** The cuff of a fist that sticks in a wall draws in at the end of its rattle, before the flame is back. */
        private const val CUFF_DRAW_IN_DUR = 0.3f

        /** A fist that slowed down for a rider ([pace]) is at its full speed again in this time. */
        private const val PACE_RECOVER_DUR = 0.15f

        /**
         * The longest time that a fist waits for riders in one state, about a walk from the middle of its top to the
         * end: then it goes on and squeezes who is still there.
         */
        private const val MAX_RIDER_WAIT = 0.35f

        /**
         * A dive that hits the ground still shows its slant this long, first in a flash: it sinks in with the blow, and
         * the change to the upright stuck picture falls under the dust. Only the picture waits: the pose is
         * [WilyMechFistPose.DOWN] from the hit on. Shorter than each stuck time of a ram.
         */
        private const val DIVE_LANDING_DUR = 0.1f
        private const val DIVE_LANDING_FLASH_DUR = 0.04f

        /**
         * The shake of a destroyed fist ([explode]), on both axes: stronger than a hit's first step and shorter than
         * its 3 steps (4, then 2 art px; 0.18 s in all), since it is the player's reward.
         */
        private val EXPLODE_SHAKE_STEPS = floatArrayOf(4f, 2f)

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
        private const val DIVE_TELL = "phase_3/mech/fist_dive/tell"
        private const val DIVE_GLOW = "phase_3/mech/fist_dive/glow"
        private const val TELL_FRAMES = 2

        /** The part along each axis of a length on the slanted axis of a dive fist. */
        private val DIVE_SLANT = sqrt(0.5f)
        private const val DUST_REGION = "phase_3/mech/fx/impact_dust"

        private val sideLightFrames = Array<TextureRegion>()
        private val sideOffFrames = Array<TextureRegion>()
        private val sideTellFrames = Array<TextureRegion>()
        private val sideGlowFrames = Array<TextureRegion>()
        private val flameFrames = Array<TextureRegion>()
        private val downTellFrames = Array<TextureRegion>()
        private val downGlowFrames = Array<TextureRegion>()
        private val sideRedFrames = Array<TextureRegion>()
        private val downRedFrames = Array<TextureRegion>()
        private val sideAuraFrames = Array<TextureRegion>()
        private val downAuraFrames = Array<TextureRegion>()
        private val jetFrames = Array<TextureRegion>()
        private val diveTellFrames = Array<TextureRegion>()
        private val diveGlowFrames = Array<TextureRegion>()
        private val diveRedFrames = Array<TextureRegion>()
        private val diveAuraFrames = Array<TextureRegion>()
        private val diveJetFrames = Array<TextureRegion>()
        private val dustFrames = Array<TextureRegion>()
        private val smokeFrames = Array<TextureRegion>()
        private val socketSparkFrames = Array<TextureRegion>()
        private val socketHatchFrames = Array<TextureRegion>()
        private val palmTurnFrames = Array<TextureRegion>()
        private val palmOpenFrames = Array<TextureRegion>()
        private val palmPopFrames = Array<TextureRegion>()
        private val palmLookFrames = Array<TextureRegion>()
        private val palmShootFrames = Array<TextureRegion>()
        private val palmHurtFrames = Array<TextureRegion>()
        private val palmCrackedFrames = Array<TextureRegion>()
        private val palmSparkFrames = Array<TextureRegion>()
        private val palmShutterFrames = Array<TextureRegion>()
        private val palmMuzzleFrames = Array<TextureRegion>()

        /** The charge strips, by the ordinal of their [WilyMechPalmLook]. */
        private val palmChargeFrames = Array<Array<TextureRegion>>()
        private val regions = ObjectMap<String, TextureRegion>()

        /** The rows of a piece that show: `Sprite.setRegion` copies it, so every piece sprite shares it. */
        private val pieceRows = TextureRegion()

        fun holdDuration(hardMode: Boolean) = if (hardMode) TELL_DUR_HARD else TELL_DUR

        private fun drawBackDuration(hardMode: Boolean) = if (hardMode) DRAW_BACK_DUR_HARD else DRAW_BACK_DUR
    }

    override var owner: WilyFinalBoss? = null

    var side = WilyMechSide.LEFT
        private set
    var state = WilyMechFistState.REST
        private set(value) {
            field = value
            stateTime = 0f
            riderWait = 0f
        }
    var lane = WilyMechFistLane.HIGH
        private set
    var pose = WilyMechFistPose.SIDE
        private set
    var health = MAX_HEALTH
        private set

    /** Red: the fist hurts on touch, from the ignition of its rocket until it sticks. */
    val hurts: Boolean
        get() = poweredOn() && flameShown()

    /**
     * The fist is a block on all sides: always, once it is live (owner, 2026-12-24). Only the dormant fists of the
     * stand-up and the pieces of a replacement are none.
     */
    val isSolid: Boolean
        get() = poweredOn()

    val stuckInFloor: Boolean
        get() = state == WilyMechFistState.STUCK && pose == WilyMechFistPose.DOWN

    /** The fist sticks out of a wall: a step to the docked head. */
    val stuckInWall: Boolean
        get() = state == WilyMechFistState.STUCK && pose == WilyMechFistPose.SIDE

    /**
     * True in the palm attack, which is no attack with the body of the fist: who has no room under or beside the hand
     * is moved out unhurt while there is a free side.
     */
    val sparesSqueezed: Boolean
        get() = state == WilyMechFistState.PALM

    /**
     * The share of its speed that a fist has while it changes its place: under 1 while a rider has no room over his
     * head ([WilyMechFistBlock.riderRoom]) and can still get off.
     */
    var pace = 1f
        private set

    /** Only the eye in the open palm takes hits. */
    override val invincible: Boolean
        get() = !palmEyeOut() || !damageBlinkTimer.isFinished()

    /** The fist's center in art px of the standing mech ([WilyMechFistMotion]). */
    private val center = Vector2()
    private val moveFrom = Vector2()

    /** Where a move that is no attack leaves from: the fist draws back from [moveFrom] to here in [moveDelay]. */
    private val drawnBackPlace = Vector2()

    /** The x of the left fist's moved-away place ([moveAway]). */
    private var awayX = WilyMechFistMotion.MOVE_AWAY_X

    /** Seconds in [state]: its setter starts it again. */
    private var stateTime = 0f

    /** Seconds in [state] that the fist has lost to riders ([pace]). */
    private var riderWait = 0f

    /** Where the fist is without its wind-up; it follows Mega Man, then [aimPlace] once the aim is locked. */
    private val aim = Vector2()
    private val aimVelocity = Vector2()
    private val aimPlace = Vector2()

    /** The direction (length 1) and the end of the flight; a stuck fist stays at the end. */
    private val course = Vector2()
    private val flightEnd = Vector2()
    private val returnPath = WilyMechFistReturn()

    /** True when the way home ends at the moved-away place, not at rest ([chooseHome]). */
    var returnsAway = false
        private set

    /** Seconds in [state] before the fist leaves its place, in the states of a move that is no attack. */
    private var moveDelay = 0f

    private val smoke = WilyMechFistSmoke()
    private val room = GameRectangle()
    private val stateTimer = Timer()
    private val damageBlinkTimer = Timer(WilyMechPalm.HIT_DUR)

    /** The `spawnOrder` of each shot that cost this fist health, and where the shot was then ([countedBefore]). */
    private val countedShots = LongArray()
    private val countedShotCenters = OwnedArray { Vector2() }

    private var holdsStuck = false

    /** True in the slam of a slam + punch: it keeps clear of the punch fist. */
    private var slamsBesidePunch = false

    /** True in the slam of a cubes + slam: its waves are over before the second cube flies. */
    private var slamsBeforeCubes = false
    private val ram = WilyMechFistRam()
    private var ramStuckDuration = 0f

    /** [lane] stays that of the last punch in a ram, so the return reads this. */
    private var punchedOverhead = false
    private val palm = WilyMechPalm(
        playSound = { sound ->
            services.audio.playSound(
                key = sound,
                loop = false
            )
        },
        stopSound = { sound -> services.audio.stopSound(sound) },
        shoot = { shootPalmOrb() }
    )

    /** Seconds left of a turn between two poses ([TURN_DUR]): in a slam's rise, a dive's lock or a return. */
    private var turnLeft = 0f

    /** How much lower the top of the block is in the new pose than before the turn, in art px. */
    private var turnTopDrop = 0f

    /** Seconds left of [DIVE_LANDING_DUR]. */
    private var diveLandingLeft = 0f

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

    /** Seconds since the fist turned red ([hurts]), 0 while it is not: the clock of the red look. */
    private var redTime = 0f

    private val block = WilyMechFistBlock(
        fist = this,
        services = services
    )
    private val damagerFixtures = Array<Fixture>()
    private val flameFixtures = Array<Fixture>()
    private val shieldFixtures = Array<Fixture>()
    private lateinit var palmEyeFixture: Fixture
    private val palmEyeReach = GameCircle()
    private val gems = OrderedSet<PreciousGem>()
    private val meetsShield: (IFixture) -> Boolean = { other ->
        (other.getEntity() as? IOwnable<*>)?.owner.asPlayer != null && !meetsPalmEye(other.getShape())
    }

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
            for (i in 0 until 2 * WilyMechFistGlowLook.GLOW_FRAMES) sideGlowFrames.add(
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
            for (i in 0 until 2 * WilyMechFistGlowLook.GLOW_FRAMES) downGlowFrames.add(
                TextureRegion(downGlow, i * GLOW_CELL_LONG, 0, GLOW_CELL_LONG, GLOW_CELL_SHORT)
            )
            addFrames(
                out = sideRedFrames,
                strip = atlas.findRegion(WilyMechFistGlowLook.SIDE_BODY_REGION),
                frames = WilyMechFistGlowLook.BODY_FRAMES
            )
            addFrames(
                out = downRedFrames,
                strip = atlas.findRegion(WilyMechFistGlowLook.DOWN_BODY_REGION),
                frames = WilyMechFistGlowLook.BODY_FRAMES
            )
            addFrames(
                out = sideAuraFrames,
                strip = atlas.findRegion(WilyMechFistGlowLook.SIDE_AURA_REGION),
                frames = WilyMechFistGlowLook.AURA_FRAMES
            )
            addFrames(
                out = downAuraFrames,
                strip = atlas.findRegion(WilyMechFistGlowLook.DOWN_AURA_REGION),
                frames = WilyMechFistGlowLook.AURA_FRAMES
            )
            addFrames(
                out = jetFrames,
                strip = atlas.findRegion(WilyMechFistGlowLook.JET_REGION),
                frames = WilyMechFistGlowLook.JET_FRAMES
            )
            addFrames(
                out = diveTellFrames,
                strip = atlas.findRegion(DIVE_TELL),
                frames = TELL_FRAMES
            )
            addFrames(
                out = diveGlowFrames,
                strip = atlas.findRegion(DIVE_GLOW),
                frames = 2 * WilyMechFistGlowLook.GLOW_FRAMES
            )
            addFrames(
                out = diveRedFrames,
                strip = atlas.findRegion(WilyMechFistGlowLook.DIVE_BODY_REGION),
                frames = WilyMechFistGlowLook.BODY_FRAMES
            )
            addFrames(
                out = diveAuraFrames,
                strip = atlas.findRegion(WilyMechFistGlowLook.DIVE_AURA_REGION),
                frames = WilyMechFistGlowLook.AURA_FRAMES
            )
            addFrames(
                out = diveJetFrames,
                strip = atlas.findRegion(WilyMechFistGlowLook.DIVE_JET_REGION),
                frames = WilyMechFistGlowLook.JET_FRAMES
            )
            val dust = atlas.findRegion(DUST_REGION)
            for (i in 0 until DUST_FRAMES) dustFrames.add(
                TextureRegion(dust, i * DUST_CELL_SIZE, 0, DUST_CELL_SIZE, DUST_CELL_SIZE)
            )
            val smokeStrip = atlas.findRegion(WilyMechFistSmoke.REGION)
            val smokeSize = WilyMechFistSmoke.CELL_SIZE
            for (i in 0 until WilyMechFistSmoke.FRAMES) smokeFrames.add(
                TextureRegion(smokeStrip, i * smokeSize, 0, smokeSize, smokeSize)
            )
            val spark = atlas.findRegion(WilyMechFistRespawn.SPARK_REGION)
            val sparkSize = WilyMechFistRespawn.SPARK_CELL_SIZE
            for (i in 0 until WilyMechFistRespawn.SPARK_FRAMES) socketSparkFrames.add(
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
            loadPalmFrames()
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

    private fun loadPalmFrames() {
        val atlas = services.assets.getTextureAtlas(TextureAsset.WILY_FINAL_BOSS.source)
        fun strip(region: String) = atlas.findRegion(region)
            ?: throw IllegalStateException("$TAG: no region $region in the WilyFinalBoss atlas; repack it")
        addFrames(
            out = palmTurnFrames,
            strip = strip(WilyMechPalmPose.TURN_REGION),
            frames = WilyMechPalmPose.TURN_FRAMES
        )
        addFrames(
            out = palmOpenFrames,
            strip = strip(WilyMechPalmPose.OPEN_REGION),
            frames = WilyMechPalmPose.OPEN_FRAMES
        )
        addFrames(
            out = palmPopFrames,
            strip = strip(WilyMechPalmPose.POP_REGION),
            frames = WilyMechPalmPose.POP_FRAME_DURS.size
        )
        addFrames(
            out = palmLookFrames,
            strip = strip(WilyMechPalmPose.LOOK_REGION),
            frames = WilyMechPalmLook.entries.size
        )
        addFrames(
            out = palmShootFrames,
            strip = strip(WilyMechPalmPose.SHOOT_REGION),
            frames = WilyMechPalmLook.entries.size
        )
        addFrames(
            out = palmHurtFrames,
            strip = strip(WilyMechPalmPose.HURT_REGION),
            frames = WilyMechPalmPose.HURT_FRAMES
        )
        addFrames(
            out = palmCrackedFrames,
            strip = strip(WilyMechPalmPose.CRACKED_REGION),
            frames = WilyMechPalmLook.entries.size
        )
        addFrames(
            out = palmSparkFrames,
            strip = strip(WilyMechPalmPose.SPARK_REGION),
            frames = WilyMechPalmPose.SPARK_FRAMES
        )
        addFrames(
            out = palmShutterFrames,
            strip = strip(WilyMechPalmPose.SHUTTER_REGION),
            frames = WilyMechPalmPose.SHUTTER_FRAMES
        )
        addFrames(
            out = palmMuzzleFrames,
            strip = strip(WilyMechPalmPose.MUZZLE_REGION),
            frames = WilyMechPalmPose.MUZZLE_FRAMES
        )
        WilyMechPalmLook.entries.forEach { look ->
            val chargeFrames = Array<TextureRegion>()
            addFrames(
                out = chargeFrames,
                strip = strip(look.chargeRegion),
                frames = WilyMechPalmPose.CHARGE_FRAMES
            )
            palmChargeFrames.add(chargeFrames)
        }
        regions.put(WilyMechPalmPose.PALM_REGION, strip(WilyMechPalmPose.PALM_REGION))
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
        health = maxHealth()
        countedShots.clear()
        countedShotCenters.clear()
        pose = WilyMechFistPose.SIDE
        smoke.clear()
        damageBlinkTimer.setToEnd()
        holdsStuck = false
        slamsBesidePunch = false
        slamsBeforeCubes = false
        punchedOverhead = false
        returnsAway = false
        turnLeft = 0f
        pace = 1f
        diveLandingLeft = 0f
        moveDelay = 0f
        clock = 0f
        redTime = 0f
        lane = WilyMechFistLane.HIGH
        val enters = spawnProps.getOrDefault(ConstKeys.ENTER, false, Boolean::class)
        respawnTime = 0f
        standUpPowerOnTime = -1f
        lightFrame = WilyMechPose.LYING_SILHOUETTE_FRAME
        center.set(restX(), WilyMechFistMotion.REST_Y)
        if (enters) {
            state = WilyMechFistState.ENTERING
            placeRespawning()
            services.audio.playSound(
                key = SoundAsset.WILY_FIST_SOCKET_SOUND,
                loop = false
            )
        } else state = WilyMechFistState.STAND_UP
        placeBody()
        applyFixtures()
        block.spawn()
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
        palm.silence()
        owner = null
        grounds = null
        block.destroy()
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

    /** The stand-up is over: the fist has powered on and rests with a steady glow, so it is solid. */
    fun startFight() {
        check(state == WilyMechFistState.STAND_UP) { "$TAG: startFight() in state $state" }
        state = WilyMechFistState.REST
    }

    /** Starts a punch from rest: the tell (the lane locks), the flight across the room, the stick, the return. */
    fun punch(lane: WilyMechFistLane, holdsStuck: Boolean) {
        check(state == WilyMechFistState.REST) { "$TAG: punch() in state $state; a fist punches only from rest" }
        this.lane = lane
        punchedOverhead = lane == WilyMechFistLane.OVERHEAD
        this.holdsStuck = holdsStuck
        moveFrom.set(center)
        course.set(if (side == WilyMechSide.LEFT) 1f else -1f, 0f)
        goTo(
            state = WilyMechFistState.TELL,
            duration = holdDuration(services.gameState.hardMode)
        )
    }

    /**
     * Starts a slam from rest or from the moved-away place: the fist draws back, turns knuckles down as it rises,
     * tracks Mega Man, holds (the aim locks), slams into the floor under it and sticks there. [besidePunch] is for the
     * slam while the other fist punches: it lands clear of that fist's ways and stays stuck until [releaseStuck].
     * [beforeCubes] is for the slam that cubes follow: its waves run less far.
     */
    fun slam(besidePunch: Boolean, beforeCubes: Boolean) {
        check(isFree()) { "$TAG: slam() in state $state; a fist slams only from rest or from its moved-away place" }
        holdsStuck = besidePunch
        slamsBesidePunch = besidePunch
        slamsBeforeCubes = beforeCubes
        drawBackFrom(
            x = center.x,
            y = riseCenterY()
        )
        startAim()
        goTo(
            state = WilyMechFistState.RISE_TRACK,
            duration = RISE_TRACK_DUR
        )
    }

    /**
     * Starts a ram from rest or from the moved-away place: the fist lines up, holds (the aim locks; a dive turns to its
     * slant), flies its course ([WilyMechFistRam]) and sticks in the far wall or, in a dive, the ground for
     * [stuckDuration].
     */
    fun ram(kind: WilyMechRamKind, stuckDuration: Float) {
        check(isFree()) { "$TAG: ram() in state $state; a fist rams only from rest or from its moved-away place" }
        holdsStuck = false
        slamsBesidePunch = false
        slamsBeforeCubes = false
        punchedOverhead = false
        ramStuckDuration = stuckDuration
        ram.start(kind)
        val place = ramLineUpPlace()
        drawBackFrom(
            x = place.x,
            y = place.y
        )
        startAim()
        goTo(
            state = WilyMechFistState.LINE_UP,
            duration = moveDelay + WilyMechFistRam.LINE_UP_DUR
        )
    }

    /**
     * Starts the palm attack from rest or from the moved-away place ([WilyMechPalm]): the draw-back, the turn, the
     * flight to the hover place at the fist's own wall, the open hand whose eye shoots [shots] orbs and takes hits, and
     * the way back.
     */
    fun palmAttack(shots: Int) {
        check(isFree()) { "$TAG: palmAttack() in state $state; it starts only from rest or from the moved-away place" }
        palm.start(
            shots = shots,
            inHardMode = services.gameState.hardMode
        )
        val hoverPlace = palm.hoverPlace(
            side = side,
            out = GameObjectPools.fetch(Vector2::class)
        )
        drawBackFrom(
            x = hoverPlace.x,
            y = hoverPlace.y
        )
        state = WilyMechFistState.PALM
    }

    /** True at rest and at the moved-away place: a ram, a slam and the palm attack start from both. */
    fun isFree() = state == WilyMechFistState.REST || state == WilyMechFistState.AWAY

    /** The stuck fist stays where it is, with no rattle, until [releaseStuck]. */
    fun holdStuck() {
        check(state == WilyMechFistState.STUCK) { "$TAG: holdStuck() in state $state" }
        holdsStuck = true
    }

    /** A fist that holds (told at its punch or slam, or by [holdStuck]) stays stuck until this call; then it returns. */
    fun releaseStuck() {
        if (!holdsStuck) return
        holdsStuck = false
        if (state == WilyMechFistState.STUCK) stateTimer.resetDuration(PULL_OUT_DUR)
    }

    /**
     * The free fist moves up and out of its wall, so that a punch from the other side has the whole wall.
     * [forSortie]: it stays nearer to the wall, clear of the head that shakes and leaves its dock.
     */
    fun moveAway(forSortie: Boolean = false) {
        check(isFree()) { "$TAG: moveAway() in state $state" }
        awayX = if (forSortie) WilyMechFistMotion.SORTIE_AWAY_X else WilyMechFistMotion.MOVE_AWAY_X
        drawBackFrom(
            x = mirrorX(awayX),
            y = WilyMechFistMotion.MOVE_AWAY_Y
        )
        goTo(
            state = WilyMechFistState.MOVE_AWAY,
            duration = moveDelay + MOVE_AWAY_DUR
        )
    }

    /** A fist that moved away returns to its rest place. */
    fun returnToRest() {
        if (state != WilyMechFistState.MOVE_AWAY && state != WilyMechFistState.AWAY) return
        returnsAway = false
        startReturn()
    }

    /** Sets where the next way home ends: at the moved-away place ([away]) or at rest. One that has started stays. */
    fun chooseHome(away: Boolean) {
        if (state != WilyMechFistState.RETURN) returnsAway = away
    }

    /** True while the fist is out of the space of its wall: moved away, or not on its side's wall at all. */
    fun clearOfWall() = state == WilyMechFistState.AWAY

    /**
     * The most seconds until a fist on its way home is there; 0 for one that is not on its way. A rider can slow it
     * down ([pace]), so with one all the time that it may still lose counts.
     */
    fun timeToHome(): Float {
        if (state != WilyMechFistState.RETURN) return 0f
        val wait = if (block.hasRider || pace < 1f) maxOf(0f, MAX_RIDER_WAIT - riderWait) else 0f
        return maxOf(0f, moveDelay + returnPath.duration() - stateTime) + wait
    }

    /** True once the eye of the palm attack goes in: the fist is no threat until its next command. */
    fun closesPalm() = state == WilyMechFistState.PALM && palm.beat > WilyMechPalmBeat.WATCH

    /** Seconds until a replacement has settled at rest; 0 for a fist that is not coming out of its socket. */
    fun timeToSettle() =
        if (state == WilyMechFistState.ENTERING) WilyMechFistRespawn.END - respawnTime else 0f

    private fun update(delta: Float) {
        if (owner!!.frozen) {
            palm.silence()
            applyFixtures()
            hurtGems()
            return
        }
        clock += delta
        smoke.update(delta)
        damageBlinkTimer.update(delta)
        updatePace(delta)
        val moveDelta = delta * pace
        stateTime += moveDelta
        val ignitedBefore = ignited()
        stateTimer.update(moveDelta)
        if (ignited() && !ignitedBefore) services.audio.playSound(
            key = SoundAsset.WILY_FIST_LAUNCH_SOUND,
            loop = false
        )
        if (turnLeft > 0f) turnLeft = maxOf(0f, turnLeft - delta)
        if (diveLandingLeft > 0f) diveLandingLeft = maxOf(0f, diveLandingLeft - delta)
        redTime = if (hurts) redTime + delta else 0f
        if (waitsToMove()) center.set(moveFrom).lerp(
            drawnBackPlace,
            WilyMechFistCurves.drawBackRatio(
                time = stateTime,
                duration = moveDelay
            )
        ) else when (state) {
            WilyMechFistState.ENTERING -> updateRespawn(delta)

            WilyMechFistState.STAND_UP -> {}

            WilyMechFistState.REST -> hoverAt(
                x = restX(),
                y = WilyMechFistMotion.REST_Y
            )

            WilyMechFistState.AWAY -> hoverAt(
                x = mirrorX(awayX),
                y = WilyMechFistMotion.MOVE_AWAY_Y
            )

            WilyMechFistState.MOVE_AWAY -> {
                easeFromTo(
                    from = drawnBackPlace,
                    x = mirrorX(awayX),
                    y = WilyMechFistMotion.MOVE_AWAY_Y,
                    delay = moveDelay,
                    duration = MOVE_AWAY_DUR,
                    out = center
                )
                if (stateTimer.isFinished()) state = WilyMechFistState.AWAY
            }

            WilyMechFistState.TELL -> {
                easeFromTo(
                    from = moveFrom,
                    x = mirrorX(WilyMechFistMotion.LAUNCH_X),
                    y = WilyMechFistMotion.laneCenterY(lane),
                    delay = 0f,
                    duration = LANE_MOVE_DUR,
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
                if (fly(
                    tilesPerSecond = speed,
                    delta = delta
                )) stick(STUCK_DUR)
            }

            WilyMechFistState.RISE_TRACK -> {
                riseAndTrack(moveDelta)
                if (stateTimer.isFinished()) {
                    course.set(0f, 1f)
                    goTo(
                        state = WilyMechFistState.HOLD,
                        duration = holdDuration(services.gameState.hardMode)
                    )
                }
            }

            WilyMechFistState.HOLD -> {
                val turnsDown = !block.hasRider || stateTime >= RIDDEN_SLAM_TURN_DELAY
                if (pose == WilyMechFistPose.SIDE && turnsDown) turnForSlam()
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
                if (fly(
                    tilesPerSecond = SLAM_SPEED,
                    delta = delta
                )) stick(FLOOR_STUCK_DUR)

            WilyMechFistState.LINE_UP -> lineUpRam(moveDelta)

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
                if (fly(
                    tilesPerSecond = speed,
                    delta = delta
                )) {
                    if (pose == WilyMechFistPose.DIVE) landDive()
                    stick(ramStuckDuration)
                }
            }

            WilyMechFistState.STUCK -> {
                center.set(flightEnd).mulAdd(course, WilyMechFistCurves.impactDepth(stateTime))
                if (!holdsStuck && holdTimeLeft() <= PULL_OUT_DUR) rubble!!.impact.loosen()
                if (!holdsStuck && stateTimer.isFinished()) startReturn()
            }

            WilyMechFistState.RETURN -> {
                val arrived = returnPath.placeAt(
                    time = stateTime - moveDelay,
                    out = center
                )
                if (arrived) {
                    state = if (returnsAway) WilyMechFistState.AWAY else WilyMechFistState.REST
                    services.audio.playSound(
                        key = SoundAsset.WILY_FIST_HOME_SOUND,
                        loop = false
                    )
                }
            }

            WilyMechFistState.PALM -> updatePalmAttack(delta)
        }
        placeBody()
        applyFixtures()
        hurtGems()
    }

    /** The fist slows down at once as the room over a rider runs out, and speeds up again softly. */
    private fun updatePace(delta: Float) {
        if (!changesPlace() || riderWait >= MAX_RIDER_WAIT) {
            pace = 1f
            return
        }
        pace = minOf(pace + delta / PACE_RECOVER_DUR, 1f, block.riderRoom)
        riderWait += (1f - pace) * delta
    }

    /** The hand opens, closes and turns about its center, so no change of the pose moves the fist. */
    private fun updatePalmAttack(delta: Float) {
        val attackIsOver = palm.update(
            delta = delta,
            degreesToPlayer = degreesFromPalmEye()
        )
        pose = if (palm.isUpright && !attackIsOver) WilyMechFistPose.UPRIGHT else WilyMechFistPose.SIDE
        when {
            attackIsOver -> startReturn()

            palm.beat < WilyMechPalmBeat.FLY_OUT -> center.set(moveFrom).lerp(drawnBackPlace, palm.drawBackRatio())

            palm.beat == WilyMechPalmBeat.FLY_OUT -> {
                val hoverPlace = palm.hoverPlace(
                    side = side,
                    out = GameObjectPools.fetch(Vector2::class)
                )
                center.set(drawnBackPlace).lerp(hoverPlace, palm.flyOutRatio())
            }

            palm.beat > WilyMechPalmBeat.FLY_OUT -> palm.hoverPlace(
                side = side,
                out = center
            )
        }
    }

    private fun palmEyeOut() = state == WilyMechFistState.PALM && palm.eyeOut

    /** The center of the eye in game px, for the fist's place. */
    private fun palmEyeCenter() = boxCenter(WilyMechPalmPose.eyeBox(side))

    /** The line from the eye to Mega Man in degrees over level; over 90 when he is behind the palm. */
    private fun degreesFromPalmEye(): Float {
        val eye = palmEyeCenter()
        val player = targetPlayer.body.getCenter()
        val ahead = if (side == WilyMechSide.LEFT) player.x - eye.x else eye.x - player.x
        return MathUtils.atan2(player.y - eye.y, ahead) * MathUtils.radiansToDegrees
    }

    /** True for a shot at the eye while the eye takes hits: it then meets no shield. */
    private fun meetsPalmEye(shot: IGameShape2D) = !invincible && palmEyeReach.overlaps(shot)

    private fun shootPalmOrb() {
        val cell = cellTopLeft(GameObjectPools.fetch(Vector2::class))
        val muzzle = WilyMechFistMotion.toGame(
            room = room,
            artX = cell.x + WilyMechPalmPose.muzzleX(
                look = palm.look,
                side = side
            ),
            artY = cell.y + WilyMechPalmPose.muzzleY(palm.look),
            out = GameObjectPools.fetch(Vector2::class)
        )
        val speed = if (services.gameState.hardMode) WilyMechPalmOrb.SPEED_HARD else WilyMechPalmOrb.SPEED
        val angle = if (side == WilyMechSide.LEFT) palm.aimDegrees else 180f - palm.aimDegrees
        MegaEntityFactory.fetch(WilyMechPalmOrb::class)!!.spawn(
            props(
                ConstKeys.OWNER pairTo owner,
                ConstKeys.POSITION pairTo muzzle,
                ConstKeys.TRAJECTORY pairTo GameObjectPools.fetch(Vector2::class)
                    .set(speed * ConstVals.PPM, 0f)
                    .rotateDeg(angle),
                ConstKeys.ROOM pairTo room,
                ConstKeys.GROUND pairTo grounds,
                ConstKeys.CULL_OUT_OF_BOUNDS pairTo false
            )
        )
    }

    private fun updateRespawn(delta: Float) {
        val from = respawnTime
        respawnTime += delta
        placeRespawning()
        if (WilyMechFistRespawn.bumpIn(
            from = from,
            to = respawnTime
        ))
            services.audio.playSound(
                key = SoundAsset.WILY_FIST_PART_SOUND,
                loop = false
            )
        if (WilyMechStandUp.beatIn(
            time = WilyMechFistRespawn.CLAMP_TIME,
            from = from,
            to = respawnTime
        ))
            services.audio.playSound(
                key = SoundAsset.WILY_FIST_CLAMP_SOUND,
                loop = false
            )
        if (WilyMechStandUp.beatIn(
            time = WilyMechFistRespawn.IGNITE_TIME,
            from = from,
            to = respawnTime
        ))
            services.audio.playSound(
                key = SoundAsset.WILY_FIST_POWER_ON_SOUND,
                loop = false
            )
        if (respawnTime < WilyMechFistRespawn.END) return
        state = WilyMechFistState.REST
        services.audio.playSound(
            key = SoundAsset.WILY_FIST_SETTLE_SOUND,
            loop = false
        )
        shake(
            duration = SETTLE_SHAKE_DUR,
            vertical = true
        )
    }

    private fun placeRespawning() {
        center.set(
            mirrorX(WilyMechFistRespawn.cellX(respawnTime) + WilyMechFistMotion.SIDE_CENTER_IN_CELL_X),
            WilyMechFistRespawn.cellY(respawnTime) + WilyMechFistMotion.SIDE_CENTER_IN_CELL_Y
        )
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

    private fun easeFromTo(from: Vector2, x: Float, y: Float, delay: Float, duration: Float, out: Vector2) {
        val t = Interpolation.smooth.apply(((stateTime - delay) / duration).coerceIn(0f, 1f))
        out.set(from.x + (x - from.x) * t, from.y + (y - from.y) * t)
    }

    /**
     * The warning of a move to ([x], [y]) that is no attack: the fist draws back on the line of the move, less for a
     * short move. The ceiling is just over a fist that moved away, so there it draws back off its wall in place of up.
     */
    private fun drawBackFrom(x: Float, y: Float) {
        moveDelay = drawBackDuration(services.gameState.hardMode)
        moveFrom.set(center)
        val offset = GameObjectPools.fetch(Vector2::class).set(center).sub(x, y)
        val length = WilyMechFistCurves.drawBackLength(offset.len())
        offset.setLength(length)
        val rise = center.y - WilyMechFistMotion.MIN_CENTER_Y
        if (-offset.y > rise) {
            val offWall = sqrt(length * length - rise * rise)
            offset.set(if (side == WilyMechSide.LEFT) offWall else -offWall, -rise)
        }
        drawnBackPlace.set(center).add(offset)
    }

    /** True while a fist that changes its place with no attack draws back, or turns before its way home. */
    private fun waitsToMove() = when (state) {
        WilyMechFistState.MOVE_AWAY, WilyMechFistState.RISE_TRACK, WilyMechFistState.LINE_UP,
        WilyMechFistState.RETURN -> stateTime < moveDelay

        else -> false
    }

    /** The other pose, with the fist's top at the same height; the turn lasts [TURN_DUR]. */
    private fun turnTo(pose: WilyMechFistPose) {
        if (pose == this.pose) return
        val drop = WilyMechFistMotion.DOWN_CENTER_DROP
        val topBefore = blockTopY()
        center.y += if (pose == WilyMechFistPose.SIDE) -drop else drop
        this.pose = pose
        turnTopDrop = blockTopY() - topBefore
        turnLeft = TURN_DUR
    }

    /** The aim of a fist that tracks or lines up starts where the fist has drawn back to. */
    private fun startAim() {
        aim.set(drawnBackPlace)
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

    /** The share of its speed that a fist that tracks or lines up has: none in its warning, then it speeds up. */
    private fun followSpeedRatio() =
        Interpolation.smooth.apply(((stateTime - moveDelay) / FOLLOW_SPEED_UP_DUR).coerceIn(0f, 1f))

    private fun holdTimeLeft() = stateTimer.duration - stateTimer.time

    /** The fist at its aim, pulled back from its course as the hold runs out. */
    private fun windUp() {
        val pullBack = WilyMechFistCurves.pullBack(
            timeLeft = holdTimeLeft(),
            dives = state == WilyMechFistState.RAM_HOLD && ram.kind == WilyMechRamKind.DIVE
        )
        center.set(aim).mulAdd(course, -pullBack)
    }

    /** True at the end of a hold: the rocket burns red until the launch. */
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

    /**
     * The rise of a slam goes straight up, and the fist turns knuckles down once the longer pose clears a standing Mega
     * Man. It starts to track him only over the reach of his jump, so that it never comes at him from the side. With a
     * rider, or with a player who slides on its side, it stays where it is ([trackX]), or it would run after him, who
     * moves along with it, to the wall. While he rides it, it does not turn either: the flame would come up under his
     * feet ([RIDDEN_SLAM_TURN_DELAY]).
     */
    private fun riseAndTrack(delta: Float) {
        val turnsDown = pose == WilyMechFistPose.SIDE && !block.hasRider &&
            aim.y <= WilyMechFistMotion.SLAM_TURN_CENTER_Y
        if (turnsDown) turnForSlam()
        val stillRises = aim.y > WilyMechFistMotion.SLAM_FREE_CENTER_Y
        aimPlace.set(
            if (stillRises) drawnBackPlace.x else trackX(),
            if (pose == WilyMechFistPose.SIDE) riseCenterY() else WilyMechFistMotion.slamTrackCenterY()
        )
        followAimPlace(
            tilesPerSecond = (if (stillRises) RISE_SPEED else TRACK_SPEED) * followSpeedRatio(),
            delta = delta
        )
        center.set(aim)
    }

    /** Knuckles down, with the aim on the new center. */
    private fun turnForSlam() {
        turnTo(WilyMechFistPose.DOWN)
        aim.y += WilyMechFistMotion.DOWN_CENTER_DROP
        aimPlace.y = WilyMechFistMotion.slamTrackCenterY()
    }

    /** The center of the rising side fist with its top at the height of the tracking down fist. */
    private fun riseCenterY() = WilyMechFistMotion.slamTrackCenterY() - WilyMechFistMotion.DOWN_CENTER_DROP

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
            x = behindX(
                behind = FLAME_END_BEHIND_CENTER,
                across = 0f
            ),
            y = behindY(
                behind = FLAME_END_BEHIND_CENTER,
                across = 0f
            )
        )
        return false
    }

    private fun puffSmoke(behind: Float, across: Float) = smoke.puff(
        x = behindX(
            behind = behind,
            across = across
        ),
        y = behindY(
            behind = behind,
            across = across
        )
    )

    /** The art x of the point [behind] the drawn fist's center on the rocket's side, [across] art px off its axis. */
    private fun behindX(behind: Float, across: Float): Float {
        val drawnPose = drawnPose()
        if (drawnPose == WilyMechFistPose.DOWN) return center.x + across
        val back = if (drawnPose == WilyMechFistPose.DIVE) (behind + across) * DIVE_SLANT else behind
        return center.x + if (side == WilyMechSide.LEFT) -back else back
    }

    private fun behindY(behind: Float, across: Float) = center.y + when (drawnPose()) {
        WilyMechFistPose.DOWN -> -behind
        WilyMechFistPose.DIVE -> (across - behind) * DIVE_SLANT
        else -> across
    }

    /** The fist goes to its line-up place, which follows Mega Man in a level ram; at the end its aim locks. */
    private fun lineUpRam(delta: Float) {
        aimPlace.set(ramLineUpPlace())
        followAimPlace(
            tilesPerSecond = WilyMechFistRam.LINE_UP_SPEED * followSpeedRatio(),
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
        goTo(
            state = WilyMechFistState.RAM_HOLD,
            duration = holdDuration(services.gameState.hardMode)
        )
    }

    private fun ramLineUpPlace() = ram.lineUpPlace(
        side = side,
        playerY = WilyMechFistMotion.toArtY(
            room = room,
            gameY = targetPlayer.body.getCenter().y
        ),
        out = GameObjectPools.fetch(Vector2::class)
    )

    /**
     * The dive aims at the ground under Mega Man, also when he is in the air or on a wall, and the fist turns to its
     * slant for it ([TURN_DUR]). The course is 36 to 69 degrees steep; the art is always at 45.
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
        turnTo(WilyMechFistPose.DIVE)
        aim.set(center)
        aimPlace.y += WilyMechFistMotion.DOWN_CENTER_DROP
    }

    /** The knuckles of the two poses are at the same depth under the center, so the fist does not jump. */
    private fun landDive() {
        pose = WilyMechFistPose.DOWN
        diveLandingLeft = DIVE_LANDING_DUR
    }

    /** The pose of the picture, which is [pose] but for the start of a dive's stuck time ([DIVE_LANDING_DUR]). */
    private fun drawnPose() = if (diveLandingLeft > 0f) WilyMechFistPose.DIVE else pose

    private fun playerArtX() = WilyMechFistMotion.toArtX(
        room = room,
        gameX = targetPlayer.body.getCenter().x
    )

    /**
     * Mega Man's x in art px, between the walls, or clear of the punch fist: the slam tracks him. While somebody rides
     * the fist or slides on its side, its own x.
     */
    private fun trackX(): Float {
        val x = if (block.hasRider || block.hasWallSlider) aim.x else playerArtX()
        if (!slamsBesidePunch)
            return x.coerceIn(WilyMechFistMotion.SLAM_MIN_X, WilyMechFistMotion.SLAM_MAX_X)
        val near = mirrorX(WilyMechFistMotion.SLAM_BESIDE_PUNCH_MIN_X)
        val far = mirrorX(WilyMechFistMotion.SLAM_BESIDE_PUNCH_MAX_X)
        return x.coerceIn(minOf(near, far), maxOf(near, far))
    }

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
     * The wall or the ground hit: a clang on the wall or a boom on the ground, a shake that dies out
     * ([HIT_SHAKE_STEPS]), the dust, chunks and rubble at the surface ([hitSurface]), the red waves ([throwWaves]), and
     * the rocket goes out in a puff.
     */
    private fun stick(duration: Float) {
        goTo(
            state = WilyMechFistState.STUCK,
            duration = duration
        )
        hitSurface()
        throwWaves()
        puffSmoke(
            behind = ROCKET_BEHIND_CENTER,
            across = 0f
        )
        services.audio.playSound(
            key = if (pose == WilyMechFistPose.DOWN) SoundAsset.WILY_FIST_FLOOR_HIT_SOUND
            else SoundAsset.WILY_FIST_WALL_HIT_SOUND,
            loop = false
        )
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
                centerY = flightEnd.y
            )

            else -> impact.hitWall(
                facing = WilyMechImpactFacing.RIGHT,
                centerY = flightEnd.y
            )
        }
    }

    /**
     * The red waves of the crash, one to each side of the fist, from its drawn edges at the surface: up and down a wall,
     * left and right on the ground. On the ground a side with no room for Mega Man beside the wave gets none
     * ([WilyMechFistWaveCourse.fitsOnFloor]), and a slam beside a punch throws none toward the wall that the punch hits,
     * which is the slam fist's own: that fist throws its own waves there.
     */
    private fun throwWaves() {
        val crash = WilyMechFistWave.newCrash()
        val half = WilyMechFistMotion.FIST_SHORT / 2f
        if (pose != WilyMechFistPose.DOWN) {
            val wallX = mirrorX(WilyMechFistMotion.FAR_WALL_X)
            val reach = owner!!.fistWaveFloorReach(this)
            throwWave(
                artX = wallX,
                artY = flightEnd.y - half,
                headingX = 0f,
                headingY = 1f,
                reach = reach,
                crash = crash
            )
            throwWave(
                artX = wallX,
                artY = flightEnd.y + half,
                headingX = 0f,
                headingY = -1f,
                reach = reach,
                crash = crash
            )
        } else for (i in 0..1) {
            val headingX = if (i == 0) -1f else 1f
            val ownWallHeadingX = if (side == WilyMechSide.LEFT) -1f else 1f
            if (slamsBesidePunch && headingX == ownWallHeadingX) continue
            val edgeX = flightEnd.x + headingX * half
            val waveFits = WilyMechFistWaveCourse.fitsOnFloor(
                fromX = edgeX,
                headingX = headingX
            )
            if (waveFits) throwWave(
                artX = edgeX,
                artY = WilyMechElectricAim.FLOOR_Y,
                headingX = headingX,
                headingY = 0f,
                reach = if (slamsBeforeCubes) WilyMechFistWaveCourse.REACH_BEFORE_CUBES
                else WilyMechFistWaveCourse.REACH,
                crash = crash
            )
        }
        services.audio.playSound(
            key = SoundAsset.REACTOR_SHOCKWAVE_SOUND,
            loop = false
        )
    }

    /** @param headingY 1 for up. @param crash the token that the waves of one crash share ([WilyMechFistWave.newCrash]). */
    private fun throwWave(artX: Float, artY: Float, headingX: Float, headingY: Float, reach: Float, crash: Int) {
        val speed =
            if (services.gameState.hardMode) WilyMechFistWaveCourse.SPEED_HARD else WilyMechFistWaveCourse.SPEED
        MegaEntityFactory.fetch(WilyMechFistWave::class)!!.spawn(
            props(
                ConstKeys.OWNER pairTo owner,
                ConstKeys.POSITION pairTo WilyMechFistMotion.toGame(
                    room = room,
                    artX = artX,
                    artY = artY,
                    out = GameObjectPools.fetch(Vector2::class)
                ),
                ConstKeys.TRAJECTORY pairTo GameObjectPools.fetch(Vector2::class)
                    .set(headingX, headingY)
                    .scl(speed * ConstVals.PPM),
                ConstKeys.ROOM pairTo room,
                ConstKeys.LENGTH pairTo reach,
                WilyMechFistWave.CRASH pairTo crash,
                ConstKeys.CULL_OUT_OF_BOUNDS pairTo false
            )
        )
    }

    /**
     * The steps of [HIT_SHAKE_STEPS] from [firstStep] on, along the fist's course.
     */
    private fun shakeFromHit(firstStep: Int) = shakeInSteps(
        steps = HIT_SHAKE_STEPS,
        firstStep = firstStep,
        vertical = pose == WilyMechFistPose.DOWN,
        bothAxes = false
    )

    /**
     * Shakes the view by each of [steps] (art px) from [firstStep] on, each for [HIT_SHAKE_STEP_DUR],
     * [HIT_SHAKE_STEP_GAP] apart. The later steps are delayed runs of the game, so they go on after the fist is
     * destroyed.
     */
    private fun shakeInSteps(steps: FloatArray, firstStep: Int, vertical: Boolean, bothAxes: Boolean) {
        for (step in firstStep until steps.size) {
            val amount = steps[step] * ConstVals.GAME_PX_PER_NES_PX / (ConstVals.PPM * ConstVals.PPM)
            if (step == firstStep) shake(
                duration = HIT_SHAKE_STEP_DUR,
                vertical = vertical,
                amount = amount,
                interval = 0f,
                bothAxes = bothAxes
            ) else MegaUtilMethods.delayRun(
                services = services,
                delay = HIT_SHAKE_STEP_GAP * (step - firstStep)
            ) {
                shake(
                    duration = HIT_SHAKE_STEP_DUR,
                    vertical = vertical,
                    amount = amount,
                    interval = 0f,
                    bothAxes = bothAxes
                )
            }
        }
    }

    /**
     * Shakes the view to one side, then the other, each [interval] (0: each frame), by [amount] in the unit of the
     * game's other shakes: game px / PPM squared; on the x or the y axis, or on both with [bothAxes]. The level moves
     * the view for one frame per step, and takes no shake while another one runs.
     */
    private fun shake(
        duration: Float,
        vertical: Boolean,
        amount: Float = IMPACT_SHAKE,
        interval: Float = IMPACT_SHAKE_INTERVAL,
        bothAxes: Boolean = false
    ) = services.events.submitEvent(
        Event(
            key = EventType.SHAKE_CAM,
            properties = props(
                ConstKeys.DURATION pairTo duration,
                ConstKeys.INTERVAL pairTo interval,
                ConstKeys.X pairTo if (vertical && !bothAxes) 0f else amount * ConstVals.PPM,
                ConstKeys.Y pairTo if (vertical || bothAxes) amount * ConstVals.PPM else 0f
            )
        )
    )

    /**
     * The return is in the side pose, from wherever the fist is. A down fist first turns from down to side in place
     * ([TURN_DUR]) as it comes [FLOOR_PULL_OUT_RISE] out of the floor: the side picture blinks.
     * A stuck fist pulls out with a scrape, the last step of the hit's shake, and a smaller burst of dust and chunks;
     * its rubble breaks up and leaves a crack mark that fades. A fist that moved away draws back first
     * ([drawBackFrom]); a stuck one has rattled, and the open hand has closed and turned.
     */
    private fun startReturn() {
        val returnRoute = when {
            state != WilyMechFistState.STUCK -> WilyMechFistReturnRoute.STRAIGHT
            pose == WilyMechFistPose.DOWN -> WilyMechFistReturnRoute.FROM_GROUND
            punchedOverhead -> WilyMechFistReturnRoute.FROM_WALL_UNDER_CEILING
            else -> WilyMechFistReturnRoute.FROM_WALL
        }
        val movedAway = state == WilyMechFistState.MOVE_AWAY || state == WilyMechFistState.AWAY
        val fromFloor = stuckInFloor
        moveDelay = if (fromFloor) TURN_DUR else 0f
        if (state == WilyMechFistState.STUCK) {
            center.set(flightEnd)
            rubble!!.impact.pullOut()
            shakeFromHit(firstStep = HIT_SHAKE_STEPS.size - 1)
            services.audio.playSound(
                key = SoundAsset.WILY_FIST_PULL_OUT_SOUND,
                loop = false
            )
        }
        turnTo(WilyMechFistPose.SIDE)
        moveFrom.set(center)
        drawnBackPlace.set(center)
        if (fromFloor) drawnBackPlace.y -= FLOOR_PULL_OUT_RISE
        if (movedAway) drawBackFrom(
            x = restX(),
            y = WilyMechFistMotion.REST_Y
        )
        if (returnsAway) awayX = WilyMechFistMotion.MOVE_AWAY_X
        returnPath.start(
            from = drawnBackPlace,
            toX = if (returnsAway) mirrorX(awayX) else restX(),
            toY = if (returnsAway) WilyMechFistMotion.MOVE_AWAY_Y else WilyMechFistMotion.REST_Y,
            route = returnRoute
        )
        state = WilyMechFistState.RETURN
    }

    private fun poweredOn() = state != WilyMechFistState.STAND_UP && state != WilyMechFistState.ENTERING

    /** True while the blue glow is the long one of a hold: the drawn flame and its damager change together. */
    private fun flares() = state == WilyMechFistState.TELL || state == WilyMechFistState.HOLD ||
        state == WilyMechFistState.RAM_HOLD

    /** The blue flame of a live fist burns always, but while the fist is stuck or burns red (owner, 2026-12-26). */
    private fun glowShown() = when (state) {
        WilyMechFistState.STAND_UP, WilyMechFistState.ENTERING -> WilyMechFistPowerOn.glowSputters(powerOnTime())
        WilyMechFistState.STUCK -> false
        else -> !flameShown()
    }

    /** The red jet, or the short flame of a rocket that coughs. */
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

    /** True from the rise on: the fist of the stand-up is drawn, first as a dark shape, and bounces shots. */
    private fun dormantFistShown() =
        state == WilyMechFistState.STAND_UP && lightFrame != WilyMechPose.LYING_SILHOUETTE_FRAME

    private fun piecesShown() = state == WilyMechFistState.ENTERING && WilyMechFistRespawn.piecesShown(respawnTime)

    private fun maxHealth() = if (services.gameState.hardMode) MAX_HEALTH_HARD else MAX_HEALTH

    override fun canBeDamagedBy(damager: IDamagerEntity) =
        !invincible && (isSpin(damager) || (damager is IOwnable<*> && damager.owner.asPlayer != null)) &&
            !countedBefore(damager)

    /** True for the touch of a player's needle spin: its damager is the player himself, who has no owner. */
    private fun isSpin(damager: IDamagerEntity) = damager.asPlayer != null

    /**
     * True for a shot that already cost this fist health, and for the blast that it burst into: the blast stays on the
     * eye for up to 0.6 s, longer than [WilyMechPalm.HIT_DUR]. A blast has no link to its shot, but it stands still
     * where the shot hit. A sabre slash is one entity for a whole chain of swings, so each of its hits counts. A
     * precious gem survives its hit and comes round again, and a player is one entity for all of his spins, so only the
     * eye's pause limits these two.
     */
    private fun countedBefore(damager: IDamagerEntity): Boolean {
        if (damager is PlayerSabreSlash || damager is PreciousGem || isSpin(damager)) return false
        if (countedShots.contains((damager as MegaGameEntity).spawnOrder)) return true
        val isBlast = damager is ChargedShotExplosion || damager is ReactorExplosion || damager is IceBombExplosion
        if (!isBlast) return false
        val center = (damager as IBodyEntity).body.getCenter()
        return countedShotCenters.any { it.epsilonEquals(center, BLAST_CENTER_TOLERANCE) }
    }

    override fun takeDamageFrom(damager: IDamagerEntity): Boolean {
        countedShots.add((damager as MegaGameEntity).spawnOrder)
        countedShotCenters.add().set((damager as IBodyEntity).body.getCenter())
        val isLight = damager is Bullet || damager is PreciousGem || damager is PreciousShard || isSpin(damager)
        health -= if (isLight) 1 else 2
        damageBlinkTimer.reset()
        services.audio.playSound(
            key = SoundAsset.WILY_EYE_HIT_SOUND,
            loop = false
        )
        if (health <= 0) explode()
        return true
    }

    /**
     * Destroys the fist with its explosion (the boss calls it at the mech's defeat, and the fist itself when its health
     * runs out): a [WilyMechFistExplosion] where the fist is (the crack, the blast, the embers and the junk pieces),
     * the blast sound, and the shake of [EXPLODE_SHAKE_STEPS]. The explosion is its own entity and the later shake
     * step is a delayed run of the game, so both go on after the fist is destroyed, and none of it hurts. A plain
     * `destroy()` makes none of it.
     */
    fun explode() {
        if (!existenceState.liveAfterUpdate) return
        if (!existenceState.liveNow) {
            destroy()
            return
        }
        GameLogger.debug(TAG, "explode(): side=$side")
        val position = WilyMechFistMotion.toGame(
            room = room,
            artX = center.x,
            artY = center.y,
            out = GameObjectPools.fetch(Vector2::class)
        )
        MegaEntityFactory.fetch(WilyMechFistExplosion::class)!!.spawn(
            props(
                ConstKeys.POSITION pairTo position,
                ConstKeys.TYPE pairTo pose,
                ConstKeys.SIDE pairTo side,
                WilyMechFistExplosion.STUCK pairTo (state == WilyMechFistState.STUCK)
            )
        )
        services.audio.playSound(
            key = SoundAsset.WILY_FIST_EXPLOSION_SOUND,
            loop = false
        )
        shakeInSteps(
            steps = EXPLODE_SHAKE_STEPS,
            firstStep = 0,
            vertical = false,
            bothAxes = true
        )
        destroy()
    }

    /** The fist's bounds in game px. */
    private fun fistBounds(out: GameRectangle): GameRectangle {
        val px = ConstVals.GAME_PX_PER_NES_PX
        val width = px * when (pose) {
            WilyMechFistPose.SIDE -> WilyMechFistMotion.FIST_LONG
            WilyMechFistPose.DIVE -> WilyMechFistMotion.DIVE_WIDTH
            else -> WilyMechFistMotion.FIST_SHORT
        }
        val height = px * when (pose) {
            WilyMechFistPose.SIDE -> WilyMechFistMotion.FIST_SHORT
            WilyMechFistPose.DIVE -> WilyMechFistMotion.DIVE_HEIGHT
            else -> WilyMechFistMotion.FIST_LONG
        }
        val gameCenter = WilyMechFistMotion.toGame(
            room = room,
            artX = center.x,
            artY = center.y,
            out = GameObjectPools.fetch(Vector2::class)
        )
        return out.setSize(
            width = width,
            height = height
        ).setCenter(
            x = gameCenter.x,
            y = gameCenter.y
        )
    }

    private fun placeBody() {
        val bounds = fistBounds(GameObjectPools.fetch(GameRectangle::class))
        body.setSize(
            width = bounds.getWidth(),
            height = bounds.getHeight()
        )
        body.setCenter(bounds.getCenter(GameObjectPools.fetch(Vector2::class)))
    }

    /** True on the moves that are no attack, and in the palm attack, whose metal is harmless too. */
    private fun changesPlace() = when (state) {
        WilyMechFistState.MOVE_AWAY, WilyMechFistState.RISE_TRACK, WilyMechFistState.LINE_UP,
        WilyMechFistState.RETURN, WilyMechFistState.PALM -> true

        else -> false
    }

    /**
     * The place of the fist's block in game px: the wide body ([WilyMechFistHull]), up to the line that Mega Man stands
     * on. The top of a fist that turns goes from the height of the old pose to that of the new one.
     */
    fun blockBounds(out: GameRectangle): GameRectangle {
        val box = blockBox()
        val cell = blockCellTopLeft(GameObjectPools.fetch(Vector2::class))
        val cuff = cuffReach()
        val bottomLeft = WilyMechFistMotion.toGame(
            room = room,
            artX = cell.x + box.left - if (side == WilyMechSide.LEFT) cuff else 0f,
            artY = cell.y + box.bottom,
            out = GameObjectPools.fetch(Vector2::class)
        )
        val px = ConstVals.GAME_PX_PER_NES_PX
        return out.set(
            x = bottomLeft.x,
            y = bottomLeft.y,
            width = (box.right - box.left + cuff) * px,
            height = (box.bottom - box.top + turnTopDrop * turnLeft / TURN_DUR) * px
        )
    }

    private fun blockBox() = when {
        stuckInFloor -> WilyMechFistHull.STUCK_DOWN_BLOCK
        blockPose() == WilyMechFistPose.UPRIGHT -> WilyMechPalmPose.block(
            openFrame = palm.openFrame(),
            side = side
        )

        else -> WilyMechFistHull.block(
            pose = blockPose(),
            side = side
        )
    }

    /** True in the first picture of the turn to the upright hand, and in the last one of the turn back. */
    private fun handHalfTurned() = pose == WilyMechFistPose.UPRIGHT && palm.turnFrame() == 0

    /** The hand that is halfway through its turn still has the block of the side fist. */
    private fun blockPose() = if (handHalfTurned()) WilyMechFistPose.SIDE else pose

    private fun blockCellTopLeft(out: Vector2) = cellTopLeftOf(
        pose = blockPose(),
        out = out
    )

    /**
     * How far the block of a side fist reaches over its cuff, in art px: all of it while the fist sticks in a wall,
     * with no flame at the cuff. It draws in at the end of the rattle ([CUFF_DRAW_IN_DUR]), so that nobody stands over
     * the flame as it comes back with the pull-out.
     */
    private fun cuffReach() = when {
        !stuckInWall -> 0f
        holdsStuck -> WilyMechFistHull.CUFF_REACH
        else -> WilyMechFistHull.CUFF_REACH * (holdTimeLeft() / CUFF_DRAW_IN_DUR).coerceIn(0f, 1f)
    }

    /** The art y of the top of the block, for the fist's pose and place. */
    private fun blockTopY() = blockCellTopLeft(GameObjectPools.fetch(Vector2::class)).y + blockBox().top

    /** [box], in art px of the room, in game px. */
    fun roomBox(box: WilyMechFistBox, out: GameRectangle): GameRectangle {
        val px = ConstVals.GAME_PX_PER_NES_PX
        val bottomLeft = WilyMechFistMotion.toGame(
            room = room,
            artX = box.left,
            artY = box.bottom,
            out = GameObjectPools.fetch(Vector2::class)
        )
        return out.set(
            x = bottomLeft.x,
            y = bottomLeft.y,
            width = (box.right - box.left) * px,
            height = (box.bottom - box.top) * px
        )
    }

    /** The center of [box] in game px, for the fist's place. */
    private fun boxCenter(box: WilyMechFistBox): Vector2 {
        val cell = cellTopLeft(GameObjectPools.fetch(Vector2::class))
        return WilyMechFistMotion.toGame(
            room = room,
            artX = cell.x + (box.left + box.right) / 2f,
            artY = cell.y + (box.top + box.bottom) / 2f,
            out = GameObjectPools.fetch(Vector2::class)
        )
    }

    /**
     * The solid fist squeezes [player]: the damage of a touch, unless he is invulnerable or the boss is defeated. A
     * stuck fist hurts nobody, also as it springs back from its hit.
     */
    fun crush(player: IPlayer) {
        val damageable = player as IDamageableEntity
        if (state == WilyMechFistState.STUCK) return
        if (owner!!.defeated || !damageable.canBeDamagedBy(this)) return
        GameLogger.debug(TAG, "crush(): side=$side, state=$state")
        if (damageable.takeDamageFrom(this)) onDamageInflictedTo(damageable)
    }

    /**
     * The metal and the open eye hurt a player's precious gems in every color of the fist. It is no damager fixture,
     * because that would hurt players too. A gem that is no player's takes no damage ([PreciousGem.canBeDamagedBy]).
     */
    private fun hurtGems() {
        if (!isSolid || !existenceState.liveAfterUpdate) return
        MegaGameEntities.getOfTag(
            tag = PreciousGem.TAG,
            out = gems
        )
        val items = gems.orderedItems()
        for (i in 0 until items.size) {
            val gem = items[i]
            if (touches(gem.body.getBounds()) && gem.canBeDamagedBy(this)) gem.takeDamageFrom(this)
        }
        gems.clear()
    }

    /** True when [bounds] overlaps the block, the metal that sticks out of it, or the open eye. */
    private fun touches(bounds: GameRectangle) =
        blockBounds(GameObjectPools.fetch(GameRectangle::class)).overlaps(bounds) ||
            overlapsActive(
                fixture = palmEyeFixture,
                bounds = bounds
            ) ||
            shieldFixtures.any {
                overlapsActive(
                    fixture = it,
                    bounds = bounds
                )
            }

    private fun overlapsActive(fixture: Fixture, bounds: GameRectangle) =
        fixture.isActive() && fixture.getShape().overlaps(bounds)

    /**
     * The body's damagers are on while the fist [hurts]. The flame's damagers are on while a flame is drawn
     * ([flameBoxes]). The shields are on while [isWholeMetalInAir] or for a dormant fist of the stand-up
     * ([dormantFistShown]), and on the part of a stuck fist that is out of the wall or the ground. An upright hand
     * has its own shields, off in its turns; while its eye takes hits, the eye's circle is on and no shield covers it.
     */
    private fun applyFixtures() {
        placeBoxes(
            fixtures = damagerFixtures,
            boxes = if (hurts) WilyMechFistHull.RED_DAMAGERS.of(
                pose = pose,
                side = side
            ) else null
        )
        placeBoxes(
            fixtures = flameFixtures,
            boxes = flameBoxes()
        )
        placeBoxes(
            fixtures = shieldFixtures,
            boxes = when {
                isWholeMetalInAir() || dormantFistShown() -> WilyMechFistHull.SHIELDS.of(
                    pose = pose,
                    side = side
                )
                state == WilyMechFistState.STUCK -> WilyMechFistHull.STUCK_SHIELDS.of(
                    pose = pose,
                    side = side
                )
                handUpright() -> palmShields()
                else -> null
            }
        )
        palmEyeFixture.setActive(palmEyeOut())
        if (!palmEyeOut()) return
        val eye = palmEyeCenter()
        palmEyeFixture.offsetFromBodyAttachment.set(eye).sub(body.getCenter())
        palmEyeReach.setCenter(eye)
    }

    /** The boxes of the drawn flame: the red jet while the fist [hurts], else the blue glow, which can flare ([flares]). */
    private fun flameBoxes() = when {
        !poweredOn() || state == WilyMechFistState.STUCK || comesOutOfFloor() -> null
        handHalfTurned() -> WilyMechFistFlame.halfTurnedCalm(side)
        pose == WilyMechFistPose.UPRIGHT -> WilyMechFistFlame.UPRIGHT_CALM
        else -> WilyMechFistFlame.boxes(
            pose = pose,
            isRed = hurts,
            isFlaring = flares(),
            side = side
        )
    }

    /**
     * True in the turn of a fist that comes out of the floor. Its flame burns, but does not hurt yet: it comes up beside
     * the fist at the height of a standing Mega Man, and is over him at the end of the turn ([FLOOR_PULL_OUT_RISE]).
     */
    private fun comesOutOfFloor() = state == WilyMechFistState.RETURN && turnLeft > 0f

    /** The metal of the hand; the ball is part of it in the pop, on its way in, and just after a hit. */
    private fun palmShields() = when {
        !invincible -> WilyMechPalmPose.shieldsAroundEye(side)

        palm.eyeDrawn -> WilyMechPalmPose.popShields(
            popFrame = if (palm.popFrame() >= 0) palm.popFrame() else WilyMechPalmPose.POP_FRAME_DURS.lastIndex,
            side = side
        )

        else -> WilyMechPalmPose.openingShields(
            openFrame = palm.openFrame(),
            side = side
        )
    }

    /** A live fist in the air, blue or red, with its whole metal: not stuck, not in a turn and no upright hand. */
    private fun isWholeMetalInAir() = poweredOn() && pose != WilyMechFistPose.UPRIGHT &&
        state != WilyMechFistState.STUCK && turnLeft <= 0f

    /** True while the hand is upright and not in a turn. */
    private fun handUpright() = pose == WilyMechFistPose.UPRIGHT && !palm.isTurning

    /** Puts one of [fixtures] on each of [boxes] and turns it on; the others go off. */
    private fun placeBoxes(fixtures: Array<Fixture>, boxes: Array<WilyMechFistBox>?) {
        val px = ConstVals.GAME_PX_PER_NES_PX
        for (i in 0 until fixtures.size) {
            val fixture = fixtures[i]
            val box = if (boxes != null && i < boxes.size) boxes[i] else null
            fixture.setActive(box != null)
            if (box == null) continue
            (fixture.rawShape as GameRectangle)
                .setSize(
                    width = (box.right - box.left) * px,
                    height = (box.bottom - box.top) * px
                )
            fixture.offsetFromBodyAttachment.set(boxCenter(box)).sub(body.getCenter())
        }
    }

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.drawingColor = Color.GRAY
        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        fun addFixtures(out: Array<Fixture>, count: Int, type: FixtureType, color: Color) {
            out.clear()
            for (i in 0 until count) {
                val fixture = Fixture(
                    body = body,
                    type = type,
                    rawShape = GameRectangle()
                )
                fixture.drawingColor = color
                body.addFixture(fixture)
                debugShapes.add { if (fixture.isActive()) fixture else null }
                out.add(fixture)
            }
        }
        addFixtures(
            out = shieldFixtures,
            count = maxOf(WilyMechFistHull.MAX_SHIELDS, WilyMechPalmPose.MAX_SHIELDS),
            type = FixtureType.SHIELD,
            color = Color.CYAN
        )
        for (i in 0 until shieldFixtures.size) shieldFixtures[i].setReceiver(
            key = Receivers.FILTER,
            receiver = meetsShield
        )
        addFixtures(
            out = damagerFixtures,
            count = WilyMechFistHull.MAX_RED_DAMAGERS,
            type = FixtureType.DAMAGER,
            color = Color.MAGENTA
        )
        addFixtures(
            out = flameFixtures,
            count = WilyMechFistFlame.MAX_BOXES,
            type = FixtureType.DAMAGER,
            color = Color.YELLOW
        )
        val eyeRadius = WilyMechPalmPose.EYE_RADIUS * ConstVals.GAME_PX_PER_NES_PX
        palmEyeReach.setRadius(eyeRadius + PALM_EYE_REACH * ConstVals.GAME_PX_PER_NES_PX)
        palmEyeFixture = Fixture(
            body = body,
            type = FixtureType.DAMAGEABLE,
            rawShape = GameCircle().setRadius(eyeRadius)
        )
        palmEyeFixture.drawingColor = Color.GREEN
        body.addFixture(palmEyeFixture)
        debugShapes.add { if (palmEyeFixture.isActive()) palmEyeFixture else null }

        body.preProcess.put(ConstKeys.DEFAULT) {
            block.step()
            applyFixtures()
        }

        addComponent(DrawableShapesComponent(
            debugShapeSuppliers = debugShapes,
            debug = true
        ))
        return BodyComponentCreator.create(this, body)
    }

    /** The fist cell's top left in art px, for the fist's center and pose. */
    private fun cellTopLeft(out: Vector2) = cellTopLeftOf(
        pose = pose,
        out = out
    )

    private fun cellTopLeftOf(pose: WilyMechFistPose, out: Vector2): Vector2 = when (pose) {
        WilyMechFistPose.SIDE -> out.set(
            center.x - WilyMechFistMotion.SIDE_CENTER_IN_CELL_X,
            center.y - WilyMechFistMotion.SIDE_CENTER_IN_CELL_Y
        )

        WilyMechFistPose.DOWN -> out.set(
            center.x - WilyMechFistMotion.DOWN_CENTER_IN_CELL_X,
            center.y - WilyMechFistMotion.DOWN_CENTER_IN_CELL_Y
        )

        WilyMechFistPose.DIVE -> diveCellTopLeft(out)

        WilyMechFistPose.UPRIGHT -> out.set(
            center.x - WilyMechPalmPose.mirrored(
                x = WilyMechPalmPose.CENTER_IN_CELL_X,
                side = side
            ),
            center.y - WilyMechPalmPose.CENTER_IN_CELL_Y
        )
    }

    private fun diveCellTopLeft(out: Vector2): Vector2 =
        out.set(center).sub(WilyMechFistMotion.DIVE_CENTER_IN_CELL, WilyMechFistMotion.DIVE_CENTER_IN_CELL)

    /**
     * Puts [region], a cell of a `fist_dive/` strip, on the fist, [rattle] art px to the side. The body, the glow, the
     * jet and the aura share the cell, so they need no offsets of their own.
     */
    private fun placeDiveArt(sprite: GameSprite, region: TextureRegion, rattle: Float = 0f) {
        sprite.setRegion(region)
        val cell = diveCellTopLeft(GameObjectPools.fetch(Vector2::class))
        placeArt(
            sprite = sprite,
            artX = cell.x + rattle,
            artY = cell.y,
            width = WilyMechFistMotion.DIVE_CELL_SIZE,
            height = WilyMechFistMotion.DIVE_CELL_SIZE
        )
        sprite.setFlip(side == WilyMechSide.RIGHT, false)
    }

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
            .sprite(
                key = TAG,
                sprite = GameSprite(DrawingPriority(
                    section = DrawingSection.BACKGROUND,
                    value = WilyMechPose.FIST_DRAW_VALUE
                ))
            )
            .preProcess { _, sprite -> placeFist(sprite) }
            .sprite(
                key = ROCKET_GLOW,
                sprite = GameSprite(DrawingPriority(
                    section = DrawingSection.BACKGROUND,
                    value = WilyMechPose.FIST_PARTS_DRAW_VALUE
                ))
            )
            .preProcess { _, sprite -> placeGlow(sprite) }
            .sprite(
                key = FLAME,
                sprite = GameSprite(DrawingPriority(
                    section = DrawingSection.BACKGROUND,
                    value = WilyMechPose.FIST_PARTS_DRAW_VALUE
                ))
            )
            .preProcess { _, sprite -> placeFlame(sprite) }
            .sprite(
                key = AURA,
                sprite = GameSprite(DrawingPriority(
                    section = DrawingSection.BACKGROUND,
                    value = WilyMechPose.FIST_PARTS_DRAW_VALUE
                ))
            )
            .preProcess { _, sprite -> placeAura(sprite) }
            .sprite(
                key = PALM_EYE,
                sprite = GameSprite(DrawingPriority(
                    section = DrawingSection.BACKGROUND,
                    value = WilyMechPose.PALM_EYE_DRAW_VALUE
                ))
            )
            .preProcess { _, sprite -> placePalmEye(sprite) }
            .sprite(
                key = PALM_EYE_DAMAGE,
                sprite = GameSprite(DrawingPriority(
                    section = DrawingSection.BACKGROUND,
                    value = WilyMechPose.PALM_EYE_DAMAGE_DRAW_VALUE
                ))
            )
            .preProcess { _, sprite -> placePalmEyeDamage(sprite) }
            .sprite(
                key = PALM_EYE_TOP,
                sprite = GameSprite(DrawingPriority(
                    section = DrawingSection.BACKGROUND,
                    value = WilyMechPose.PALM_EYE_TOP_DRAW_VALUE
                ))
            )
            .preProcess { _, sprite -> placePalmEyeTop(sprite) }
            .sprite(
                key = PALM_MUZZLE,
                sprite = GameSprite(DrawingPriority(
                    section = DrawingSection.BACKGROUND,
                    value = WilyMechPose.PALM_MUZZLE_DRAW_VALUE
                ))
            )
            .preProcess { _, sprite -> placePalmMuzzle(sprite) }
            .sprite(
                key = SOCKET_HATCH,
                sprite = GameSprite(DrawingPriority(
                    section = DrawingSection.BACKGROUND,
                    value = WilyMechPose.SOCKET_HATCH_DRAW_VALUE
                ))
                    .apply { usesBodyDrawOffset = false }
            )
            .preProcess { _, sprite -> placeSocketHatch(sprite) }
            .sprite(
                key = PIECE_IN_HOLE,
                sprite = GameSprite(DrawingPriority(
                    section = DrawingSection.BACKGROUND,
                    value = WilyMechPose.SOCKET_PIECE_DRAW_VALUE
                ))
                    .apply { usesBodyDrawOffset = false }
            )
            .preProcess { _, sprite -> placePieceInHole(sprite) }
            .sprite(
                key = SOCKET_LAMP,
                sprite = socketFxSprite()
            )
            .preProcess { _, sprite -> placeSocketLamp(sprite) }
        for (i in 0 until WilyMechFistSmoke.SLOTS) builder
            .sprite(
                key = SMOKE_KEYS[i],
                sprite = GameSprite(DrawingPriority(
                    section = DrawingSection.BACKGROUND,
                    value = WilyMechPose.FIST_PARTS_DRAW_VALUE
                ))
                    .apply { usesBodyDrawOffset = false }
            )
            .preProcess { _, sprite ->
                placeSmoke(
                    slot = i,
                    sprite = sprite
                )
            }
        for (i in 0 until WilyMechFistRespawn.PIECES.size) {
            val piece = WilyMechFistRespawn.PIECES[i]
            val drawValue = if (piece == WilyMechFistPiece.SKULL_CUBE) WilyMechPose.FIST_SKULL_CUBE_DRAW_VALUE
            else WilyMechPose.FIST_DRAW_VALUE
            builder
                .sprite(
                    key = PIECE_KEYS[i],
                    sprite = GameSprite(DrawingPriority(
                        section = DrawingSection.BACKGROUND,
                        value = drawValue
                    ))
                        .apply { usesBodyDrawOffset = false }
                )
                .preProcess { _, sprite ->
                    placePieceUnderSocket(
                        piece = piece,
                        sprite = sprite
                    )
                }
        }
        for (i in 0 until WilyMechFistRespawn.SEAMS) builder
            .sprite(
                key = SEAM_KEYS[i],
                sprite = socketFxSprite()
            )
            .preProcess { _, sprite ->
                placeSeam(
                    index = i,
                    sprite = sprite
                )
            }
        for (i in 0 until WilyMechFistRespawn.STEAMS) builder
            .sprite(
                key = SOCKET_STEAM_KEYS[i],
                sprite = socketFxSprite()
            )
            .preProcess { _, sprite ->
                placeSocketSteam(
                    index = i,
                    sprite = sprite
                )
            }
        for (i in 0 until WilyMechFistRespawn.SPARKS) builder
            .sprite(
                key = SOCKET_SPARK_KEYS[i],
                sprite = socketFxSprite()
            )
            .preProcess { _, sprite ->
                placeSocketSpark(
                    index = i,
                    sprite = sprite
                )
            }
        return builder.build()
    }

    private fun socketFxSprite() =
        GameSprite(DrawingPriority(
            section = DrawingSection.BACKGROUND,
            value = WilyMechPose.SOCKET_FX_DRAW_VALUE
        ))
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
            if (state == WilyMechFistState.ENTERING) WilyMechFistRespawn.steamFrame(
                index = index,
                time = respawnTime
            ) else -1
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
            if (state == WilyMechFistState.ENTERING) WilyMechFistRespawn.sparkFrame(
                index = index,
                time = respawnTime
            ) else -1
        sprite.hidden = frame < 0
        if (sprite.hidden) return
        sprite.setRegion(socketSparkFrames[frame])
        val half = WilyMechFistRespawn.SPARK_CELL_SIZE / 2f
        placeArt(
            sprite = sprite,
            artX = mirrorX(WilyMechFistRespawn.sparkX(
                index = index,
                time = respawnTime
            )) - half,
            artY = WilyMechFistRespawn.sparkY(
                index = index,
                time = respawnTime
            ) - half,
            width = WilyMechFistRespawn.SPARK_CELL_SIZE,
            height = WilyMechFistRespawn.SPARK_CELL_SIZE
        )
    }

    /** The mech's parts take no draw offset, so a fist that rises or locks together in step with them takes none. */
    private fun placeFist(sprite: GameSprite) {
        if (pose == WilyMechFistPose.UPRIGHT) {
            placePalm(sprite)
            return
        }
        if (drawnPose() == WilyMechFistPose.DIVE) {
            placeDiveArt(
                sprite = sprite,
                region = diveRegion(),
                rattle = rattleOffset()
            )
            sprite.usesBodyDrawOffset = true
            sprite.hidden = damageBlinkHides()
            return
        }
        val isDownPose = pose == WilyMechFistPose.DOWN
        sprite.setRegion(fistRegion())
        val cell = cellTopLeft(GameObjectPools.fetch(Vector2::class))
        val rattle = rattleOffset()
        placeArt(
            sprite = sprite,
            artX = cell.x + if (isDownPose) rattle else 0f,
            artY = cell.y + if (isDownPose) 0f else rattle,
            width = if (isDownPose) WilyMechFistMotion.DOWN_CELL_WIDTH else WilyMechFistMotion.SIDE_CELL_WIDTH,
            height = if (isDownPose) WilyMechFistMotion.DOWN_CELL_HEIGHT else WilyMechFistMotion.SIDE_CELL_HEIGHT
        )
        sprite.setFlip(!isDownPose && side == WilyMechSide.RIGHT, false)
        sprite.usesBodyDrawOffset = state != WilyMechFistState.STAND_UP && state != WilyMechFistState.ENTERING
        sprite.hidden = lightFrame == WilyMechPose.LYING_SILHOUETTE_FRAME || damageBlinkHides() || piecesShown()
    }

    /** The upright hand, with an empty socket while the eye is drawn over it ([placePalmEye]). */
    private fun placePalm(sprite: GameSprite) {
        val turnFrame = palm.turnFrame()
        sprite.setRegion(
            when {
                turnFrame >= 0 -> palmTurnFrames[turnFrame]
                palm.eyeDrawn -> regions[WilyMechPalmPose.PALM_REGION]
                else -> palmOpenFrames[palm.openFrame()]
            }
        )
        val cell = cellTopLeft(GameObjectPools.fetch(Vector2::class))
        placeArt(
            sprite = sprite,
            artX = cell.x,
            artY = cell.y,
            width = WilyMechPalmPose.CELL_WIDTH,
            height = WilyMechPalmPose.CELL_HEIGHT
        )
        sprite.setFlip(side == WilyMechSide.RIGHT, false)
        sprite.usesBodyDrawOffset = true
        sprite.hidden = false
    }

    private fun palmEyeDrawn() = state == WilyMechFistState.PALM && palm.eyeDrawn

    /** The picture of a hit, or -1. Its flash covers everything; the rest does not hide the charge or the shot. */
    private fun palmHurtFrame(): Int {
        val time = damageBlinkTimer.time
        return when {
            damageBlinkTimer.isFinished() -> -1
            time < WilyMechPalmPose.HURT_FLASH_DUR -> 0
            palm.shooting() || palm.chargeFrame() >= 0 -> -1
            else -> 1 + ((time - WilyMechPalmPose.HURT_FLASH_DUR) / WilyMechPalmPose.HURT_FRAME_DUR).toInt() %
                (WilyMechPalmPose.HURT_FRAMES - 1)
        }
    }

    private fun placePalmEye(sprite: GameSprite) {
        sprite.hidden = !palmEyeDrawn()
        if (sprite.hidden) return
        val look = palm.look.ordinal
        val popFrame = palm.popFrame()
        val hurtFrame = palmHurtFrame()
        val chargeFrame = palm.chargeFrame()
        sprite.setRegion(
            when {
                popFrame >= 0 -> palmPopFrames[popFrame]
                hurtFrame >= 0 -> palmHurtFrames[hurtFrame]
                palm.shooting() -> palmShootFrames[look]
                chargeFrame >= 0 -> palmChargeFrames[look][chargeFrame]
                else -> palmLookFrames[look]
            }
        )
        placeEyeCell(sprite)
    }

    /** True while the ball shows the cracks of a low health: not behind its shutter, and not in a hit's picture. */
    private fun palmEyeCracked() =
        palmEyeDrawn() && palm.popFrame() < 0 && health <= maxHealth() / 2 && palmHurtFrame() < 0

    private fun placePalmEyeDamage(sprite: GameSprite) {
        sprite.hidden = !palmEyeCracked()
        if (sprite.hidden) return
        sprite.setRegion(palmCrackedFrames[palm.look.ordinal])
        placeEyeCell(sprite)
    }

    /** The shutter as it opens and closes, else the spark of a cracked eye. */
    private fun placePalmEyeTop(sprite: GameSprite) {
        val shutterIsShown = palmEyeDrawn() && palm.shutterHalfOpen
        val sparkFrame = if (palmEyeCracked()) palm.sparkFrame() else -1
        sprite.hidden = !shutterIsShown && sparkFrame < 0
        if (sprite.hidden) return
        sprite.setRegion(
            if (shutterIsShown) palmShutterFrames[WilyMechPalmPose.SHUTTER_HALF_FRAME] else palmSparkFrames[sparkFrame]
        )
        placeEyeCell(sprite)
    }

    private fun placeEyeCell(sprite: GameSprite) {
        val cell = cellTopLeft(GameObjectPools.fetch(Vector2::class))
        val size = WilyMechPalmPose.EYE_CELL_SIZE
        val isLeftFist = side == WilyMechSide.LEFT
        placeArt(
            sprite = sprite,
            artX = cell.x + if (isLeftFist) WilyMechPalmPose.EYE_CELL_X
            else WilyMechPalmPose.CELL_WIDTH - WilyMechPalmPose.EYE_CELL_X - size,
            artY = cell.y + WilyMechPalmPose.EYE_CELL_Y,
            width = size,
            height = size
        )
        sprite.setFlip(!isLeftFist, false)
    }

    private fun placePalmMuzzle(sprite: GameSprite) {
        val frame = if (palmEyeOut()) palm.muzzleFrame() else -1
        sprite.hidden = frame < 0
        if (sprite.hidden) return
        sprite.setRegion(palmMuzzleFrames[frame])
        val cell = cellTopLeft(GameObjectPools.fetch(Vector2::class))
        val size = WilyMechPalmPose.MUZZLE_CELL_SIZE
        placeArt(
            sprite = sprite,
            artX = cell.x - size / 2f + WilyMechPalmPose.muzzleX(
                look = palm.look,
                side = side
            ),
            artY = cell.y - size / 2f + WilyMechPalmPose.muzzleY(palm.look),
            width = size,
            height = size
        )
        sprite.setFlip(side == WilyMechSide.RIGHT, false)
    }

    /**
     * The rattle of a stuck fist about to pull out, along the surface that it sticks in: 0 or 1 art px, and to both
     * sides in its second half. Only a stuck fist rattles: a free one draws back.
     */
    private fun rattleOffset(): Float {
        val timeLeft = holdTimeLeft()
        if (state == WilyMechFistState.STAND_UP || state == WilyMechFistState.ENTERING)
            return WilyMechFistPowerOn.rattle(powerOnTime())
        val rattles = state == WilyMechFistState.STUCK && !holdsStuck && timeLeft <= PULL_OUT_DUR
        if (!rattles) return 0f
        val isOffCenter = (timeLeft / RATTLE_INTERVAL).toInt() % 2 == 1
        return if (isOffCenter) 1f else if (timeLeft < PULL_OUT_DUR / 2f) -1f else 0f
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

    private fun holdBlink() = WilyMechFistGlowLook.holdBlinkFrame(
        time = stateTime,
        timeToRed = holdTimeLeft() - WilyMechFistCurves.IGNITE_LEAD
    )

    /** The body of a dive: the blink of the hold, the red strobe, then the landing, a flash and the plain fist. */
    private fun diveRegion() = when {
        hurts -> diveRedFrames[WilyMechFistGlowLook.bodyFrame(redTime)]
        state == WilyMechFistState.RAM_HOLD -> diveTellFrames[holdBlink()]
        else -> diveTellFrames[if (DIVE_LANDING_DUR - diveLandingLeft < DIVE_LANDING_FLASH_DUR) 1 else 0]
    }

    private fun fistRegion(): TextureRegion {
        if (hurts) return (if (pose == WilyMechFistPose.DOWN) downRedFrames else sideRedFrames)[
            WilyMechFistGlowLook.bodyFrame(redTime)
        ]
        val off = offFrame()
        if (off < 0 && owner?.fistTellBlinks(side) == true)
            return (if (pose == WilyMechFistPose.DOWN) downTellFrames else sideTellFrames)[1]
        if (off >= 0) return if (pose == WilyMechFistPose.DOWN) regions[WilyMechFistPowerOn.DOWN_REGION]
        else sideOffFrames[off]
        return if (pose == WilyMechFistPose.DOWN) when (state) {
            WilyMechFistState.STUCK -> regions[DOWN_STUCK]
            WilyMechFistState.HOLD -> downTellFrames[holdBlink()]
            else -> downTellFrames[if (turnLeft > 0f) turnBlink() else 0]
        } else when (state) {
            WilyMechFistState.STUCK -> regions[SIDE_STUCK]
            WilyMechFistState.TELL, WilyMechFistState.HOLD, WilyMechFistState.RAM_HOLD -> sideTellFrames[holdBlink()]
            WilyMechFistState.RETURN -> if (turnLeft > 0f) sideTellFrames[turnBlink()] else sideLightFrames[lightFrame]
            else -> sideLightFrames[lightFrame]
        }
    }

    /**
     * The glow: at (-20, -11) art px from a side fist's cell (right fist: +52), at (-11, -20) from a down fist's, so
     * the nozzle's mouth is 24 art px into the glow's cell and the flame has that much room behind the fist. An upright
     * hand has the glow of the down fist turned over, on its own nozzle. A dive fist has its own strip, which a hand
     * that is halfway through its turn has upside down.
     */
    private fun placeGlow(sprite: GameSprite) {
        sprite.hidden = !glowShown()
        if (sprite.hidden) return
        val frame = WilyMechFistGlowLook.glowFrame(
            clock = clock,
            flares = flares()
        )
        if (pose == WilyMechFistPose.DIVE) {
            placeDiveArt(
                sprite = sprite,
                region = diveGlowFrames[frame]
            )
            return
        }
        val cell = cellTopLeft(GameObjectPools.fetch(Vector2::class))
        if (pose == WilyMechFistPose.DOWN) {
            sprite.setRegion(downGlowFrames[frame])
            placeArt(
                sprite = sprite,
                artX = cell.x - 11f,
                artY = cell.y - 20f,
                width = GLOW_CELL_LONG,
                height = GLOW_CELL_SHORT
            )
            sprite.setFlip(false, false)
        } else if (handHalfTurned()) {
            sprite.setRegion(diveGlowFrames[frame])
            val size = WilyMechFistMotion.DIVE_CELL_SIZE
            placeArt(
                sprite = sprite,
                artX = cell.x + if (side == WilyMechSide.LEFT) WilyMechPalmPose.HALF_TURNED_GLOW_X
                else WilyMechPalmPose.CELL_WIDTH - WilyMechPalmPose.HALF_TURNED_GLOW_X - size,
                artY = cell.y + WilyMechPalmPose.HALF_TURNED_GLOW_Y,
                width = size,
                height = size
            )
            sprite.setFlip(side == WilyMechSide.RIGHT, true)
        } else if (pose == WilyMechFistPose.UPRIGHT) {
            sprite.setRegion(downGlowFrames[frame])
            placeArt(
                sprite = sprite,
                artX = cell.x - GLOW_CELL_LONG / 2f + WilyMechPalmPose.mirrored(
                    x = WilyMechPalmPose.NOZZLE_X,
                    side = side
                ),
                artY = cell.y + WilyMechPalmPose.NOZZLE_Y + GLOW_MOUTH_IN_CELL - GLOW_CELL_SHORT,
                width = GLOW_CELL_LONG,
                height = GLOW_CELL_SHORT
            )
            sprite.setFlip(false, true)
        } else {
            sprite.setRegion(sideGlowFrames[frame])
            placeArt(
                sprite = sprite,
                artX = cell.x + if (side == WilyMechSide.LEFT) -20f else 52f,
                artY = cell.y - 11f,
                width = GLOW_CELL_SHORT,
                height = GLOW_CELL_LONG
            )
            sprite.setFlip(side == WilyMechSide.RIGHT, false)
        }
    }

    /**
     * The jet of a red fist, or the short flame of a rocket that coughs: behind a side fist, its nozzle edge 6 art px
     * inside the cell's rocket end; over a down fist, the same strip a quarter turn clockwise (a 90-degree step, so no
     * pixel leaves the grid). A dive fist has its own jet.
     */
    private fun placeFlame(sprite: GameSprite) {
        sprite.hidden = !flameShown()
        if (sprite.hidden) return
        if (pose == WilyMechFistPose.DIVE) {
            placeDiveArt(
                sprite = sprite,
                region = diveJetFrames[WilyMechFistGlowLook.jetFrame(redTime)]
            )
            sprite.rotation = 0f
            return
        }
        val showsJet = hurts
        sprite.setRegion(
            if (showsJet) jetFrames[WilyMechFistGlowLook.jetFrame(redTime)]
            else flameFrames[(clock / FLAME_FRAME_DUR).toInt() % FLAME_FRAMES]
        )
        val width = if (showsJet) WilyMechFistGlowLook.JET_CELL_SIZE else FLAME_CELL_WIDTH
        val height = if (showsJet) WilyMechFistGlowLook.JET_CELL_SIZE else FLAME_CELL_HEIGHT
        val cell = cellTopLeft(GameObjectPools.fetch(Vector2::class))
        if (pose == WilyMechFistPose.DOWN) {
            val boxCenterX = cell.x + WilyMechFistMotion.DOWN_CELL_WIDTH / 2f
            val boxCenterY = cell.y + FLAME_NOZZLE_IN_CELL - width / 2f
            placeArt(
                sprite = sprite,
                artX = boxCenterX - width / 2f,
                artY = boxCenterY - height / 2f,
                width = width,
                height = height
            )
            sprite.setFlip(false, false)
            sprite.setOriginCenter()
            sprite.rotation = -90f
        } else {
            val isLeftFist = side == WilyMechSide.LEFT
            placeArt(
                sprite = sprite,
                artX = cell.x + if (isLeftFist) FLAME_NOZZLE_IN_CELL - width
                else WilyMechFistMotion.SIDE_CELL_WIDTH - FLAME_NOZZLE_IN_CELL,
                artY = cell.y + (WilyMechFistMotion.SIDE_CELL_HEIGHT - height) / 2f,
                width = width,
                height = height
            )
            sprite.setFlip(!isLeftFist, false)
            sprite.rotation = 0f
        }
    }

    /** The aura of a red fist, under it: the fist's cell and a margin, so it is flipped with the fist. */
    private fun placeAura(sprite: GameSprite) {
        sprite.hidden = !hurts || damageBlinkHides()
        if (sprite.hidden) return
        val frame = WilyMechFistGlowLook.auraFrame(redTime)
        if (pose == WilyMechFistPose.DIVE) {
            placeDiveArt(
                sprite = sprite,
                region = diveAuraFrames[frame]
            )
            return
        }
        val isDownPose = pose == WilyMechFistPose.DOWN
        sprite.setRegion(if (isDownPose) downAuraFrames[frame] else sideAuraFrames[frame])
        val marginX = if (isDownPose) WilyMechFistGlowLook.AURA_MARGIN_SHORT else WilyMechFistGlowLook.AURA_MARGIN_LONG
        val marginY = if (isDownPose) WilyMechFistGlowLook.AURA_MARGIN_LONG else WilyMechFistGlowLook.AURA_MARGIN_SHORT
        val cell = cellTopLeft(GameObjectPools.fetch(Vector2::class))
        placeArt(
            sprite = sprite,
            artX = cell.x - marginX,
            artY = cell.y - marginY,
            width = sprite.regionWidth,
            height = sprite.regionHeight
        )
        sprite.setFlip(!isDownPose && side == WilyMechSide.RIGHT, false)
    }

    /** Adds the [frames] cells of [strip], which are side by side, to [out]. */
    private fun addFrames(out: Array<TextureRegion>, strip: TextureRegion, frames: Int) {
        val width = strip.regionWidth / frames
        for (i in 0 until frames) out.add(TextureRegion(strip, i * width, 0, width, strip.regionHeight))
    }

    override fun getType() = EntityType.HAZARD
}
