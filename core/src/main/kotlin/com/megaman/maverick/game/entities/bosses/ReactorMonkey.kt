package com.megaman.maverick.game.entities.bosses

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.animations.IAnimation
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.UtilMethods
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.interfaces.IFaceable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setPosition
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.drawables.sprites.splitAndFlatten
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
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
import com.megaman.maverick.game.damage.DamageNegotiation
import com.megaman.maverick.game.damage.IDamageNegotiator
import com.megaman.maverick.game.damage.dmgNeg
import com.megaman.maverick.game.drawables.ui.BossBitsBar
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.decorations.ReactorMonkeyDebris
import com.megaman.maverick.game.entities.bosses.bigassmaverickrobot.OrbAim
import com.megaman.maverick.game.entities.bosses.reactormonkey.ReactorMonkeyDebrisSpec
import com.megaman.maverick.game.entities.bosses.reactormonkey.ReactorMonkeyTuning
import com.megaman.maverick.game.entities.contracts.AbstractBoss
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.explosions.ChargedShotExplosion
import com.megaman.maverick.game.entities.explosions.IceBombExplosion
import com.megaman.maverick.game.entities.explosions.ReactorExplosion
import com.megaman.maverick.game.entities.hazards.MagmaFlame
import com.megaman.maverick.game.entities.hazards.SmallIceCube
import com.megaman.maverick.game.entities.items.HeartTank
import com.megaman.maverick.game.entities.megaman.constants.MegaHeartTank
import com.megaman.maverick.game.entities.players.PlayerSabreSlash
import com.megaman.maverick.game.entities.projectiles.Axe
import com.megaman.maverick.game.entities.projectiles.Bullet
import com.megaman.maverick.game.entities.projectiles.ChargedShot
import com.megaman.maverick.game.entities.projectiles.Fireball
import com.megaman.maverick.game.entities.projectiles.MagmaWave
import com.megaman.maverick.game.entities.projectiles.MoonScythe
import com.megaman.maverick.game.entities.projectiles.Needle
import com.megaman.maverick.game.entities.projectiles.PreciousGem
import com.megaman.maverick.game.entities.projectiles.ProtoBuster
import com.megaman.maverick.game.entities.projectiles.ReactorShot
import com.megaman.maverick.game.entities.projectiles.ReactorMonkeyBall
import com.megaman.maverick.game.entities.projectiles.SlashWave
import com.megaman.maverick.game.entities.state.BossPhase
import com.megaman.maverick.game.entities.utils.hardMode
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.MegaUtilMethods
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.utils.extensions.getPositionPoint
import com.megaman.maverick.game.world.body.*
import kotlin.math.ceil
import kotlin.reflect.KClass
import com.badlogic.gdx.utils.FloatArray as GdxFloatArray
import com.badlogic.gdx.utils.IntArray as GdxIntArray

private class ReactorMonkeyEarPoints(val leftX: Float, val leftY: Float, val rightX: Float, val rightY: Float)

private class ReactorMonkeyPoseBox(val backX: Float, val bottom: Float, val width: Float, val height: Float)

class ReactorMonkey(services: MegaServices) :
    AbstractBoss(
        services, dmgDuration = DEFAULT_MINI_BOSS_DMG_DURATION, defeatDur = DEFEAT_DUR, size = Size.LARGE
    ), IAnimatedEntity, IFaceable {

    companion object {
        const val TAG = "ReactorMonkey"
        const val BALL_SPAWN_Y_KEY = "${ConstKeys.BALL}_${ConstKeys.SPAWN}_${ConstKeys.Y}"

        const val CHEST_BEAT_PASSES = 3

        private const val THROW_DUR = 0.3f
        private const val THROW_RELEASE_TIME = 0.2f
        private const val THROW_CELL_DUR = 0.1f
        private const val TELL_THROW_START_CELL = 1

        private val TELL_LOB_DURS = gdxArrayOf(0.1f, 0.18f)
        private const val TELL_LOB_DUR = 0.28f
        private val TELL_SKIP_DURS = gdxArrayOf(0.1f, 0.2f)
        private const val TELL_SKIP_DUR = 0.3f
        private const val TELL_FAKE_CELL_DUR = 0.12f
        private val SKIP_RELEASE_DURS = gdxArrayOf(0.08f, 0.14f)
        private const val SKIP_RELEASE_DUR = 0.22f
        private const val SKIP_RELEASE_TIME = 0.08f
        private const val SKIP_RELEASE_BALL_ART_X = 34f
        private const val SKIP_RELEASE_BALL_ART_Y = 127f

        private val TELL_REGION_KEYS = gdxArrayOf(
            "tell_lob", "tell_lob_damaged", "mad_tell_lob", "mad_tell_lob_damaged",
            "tell_skip", "tell_skip_damaged", "mad_tell_skip", "mad_tell_skip_damaged",
            "tell_fake", "tell_fake_damaged", "mad_tell_fake", "mad_tell_fake_damaged",
            "skip_release", "skip_release_damaged", "mad_skip_release", "mad_skip_release_damaged"
        )
        private val THROW_KEYS = objectSetOf("throw", "throw_damaged", "mad_throw", "mad_throw_damaged")

        private const val BALL_CATCH_RADIUS = 0.25f
        private const val BALL_IMPULSE_Y = 6f

        private const val HORIZONTAL_SCALAR = 1.25f
        private const val VERTICAL_SCALAR = 1f

        private const val DEFAULT_BALL_SPAWN_Y = 8f

        private const val SKIP_FLOOR_AHEAD = 2f
        private const val SKIP_MAX_PLAYER_HEIGHT = 3f
        private const val NEAR_SPREAD = 1.5f

        private const val MAX_BALLS = 3
        private const val JUGGLE_DROP_INTERVAL = 0.4f
        private val THROW_AIMS = gdxArrayOf(OrbAim.LEAD, OrbAim.CURRENT, OrbAim.NEAR)
        private val JUGGLE_AIMS = THROW_AIMS

        private const val RETURNED_BALL_DAMAGE = 4
        private const val STUNNED_DAMAGE_SCALAR = 1.5f
        private val BALL_HIT_DURS = gdxArrayOf(0.06f, 0.14f, 0.14f, 0.14f, 0.14f)
        private const val BALL_HIT_LOOP_START = 2
        private const val BALL_HIT_LOOP_END = 3
        private const val BALL_HIT_DAZE_PASSES = 2
        private const val BALL_HIT_HOLD = 0.3f
        private const val BALL_HIT_THROW_START_CELL = 1
        private val BALL_HIT_KEYS = objectSetOf("ball_hit", "ball_hit_damaged", "mad_ball_hit", "mad_ball_hit_damaged")

        private const val DYING_FRAMES = 4
        private const val DYING_FRAME_DUR = 0.08f
        private const val DYING_LOOPS = 2
        private const val DYING_DUR = DYING_LOOPS * DYING_FRAMES * DYING_FRAME_DUR
        private val BLOW_APART_DURS = gdxArrayOf(0.1f, 0.1f, 0.1f, 0.1f, 0.08f, 0.06f, 0.06f, 0.06f, 0.06f, 0.1f, 0.1f, 0.1f)
        private val BLOW_APART_DUR = BLOW_APART_DURS.sum()
        private const val BLOW_APART_BLAST_CELL = 5
        private const val BLAST_SHAKE_DUR = 0.5f
        private const val BLAST_CELLS = 6
        private const val BLAST_CELL_SIZE = 224
        private const val BLAST_CELL_DUR = 0.06f
        private const val BLAST_CORE_ART_X = 72f
        private const val BLAST_CORE_ART_Y = 112f
        private const val DEFEAT_END_HOLD_DUR = 0.6f
        private val DEFEAT_DUR = DYING_DUR + BLOW_APART_DUR + DEFEAT_END_HOLD_DUR

        private const val INTRO_DROP_SPEED = 10f
        private const val INTRO_DROP_GRAVITY = -22.5f
        private val INTRO_LAND_DURS = gdxArrayOf(0.06f, 0.08f, 0.12f)
        private val INTRO_ROAR_DURS = gdxArrayOf(0.12f, 0.08f, 0.3f, 0.3f, 0.12f, 0.12f)
        private val INTRO_LAND_DUR = INTRO_LAND_DURS.sum()
        private val INTRO_ROAR_DUR = INTRO_ROAR_DURS.sum()
        private const val INTRO_ROAR_SOUND_TIME = 0.12f
        private const val LAND_SHAKE_DUR = 0.4f

        private val CHEST_BEAT_DURS = gdxArrayOf(0.1f, 0.1f, 0.3f, 0.06f, 0.06f, 0.08f, 0.06f, 0.06f, 0.08f, 0.12f)
        private const val CHEST_BEAT_LOOP_START = 3
        private const val CHEST_BEAT_LOOP_END = 8
        private const val CHEST_BEAT_LEFT_HIT_CELL = 3
        private const val CHEST_BEAT_RIGHT_HIT_CELL = 6
        private const val CHEST_BEAT_ROAR_TIME = 0.2f
        private const val CHEST_BEAT_SHAKE_DUR = 0.15f
        private const val CHEST_BEAT_SHAKE_INTERVAL = 0.05f
        private const val MAD_FLASH_DUR = 0.5f
        private const val MAD_FLASH_BLINK = 0.05f
        private val MAD_FLASH_COLOR: Color = Color.RED

        private const val SHAKE_INTERVAL = 0.1f
        private const val SHAKE_X = 0.001f
        private const val SHAKE_Y = 0.005f

        private const val SPRITE_SIZE = 10f
        private const val BLAST_SPRITE = "blast"
        private const val CELL_SIZE = 160f

        private const val STEAM_SIZE = 2f
        private const val STEAM_JET_SIZE = 1f
        private const val STEAM_OFFSET = 8f
        private const val STEAM_FRAMES = 5
        private const val STEAM_FRAME_DUR = 0.09f
        private const val STEAM_JET_FRAMES = 3
        private const val STEAM_JET_FRAME_DUR = 0.06f
        private const val STEAM_JET_DUR = STEAM_JET_FRAMES * STEAM_JET_FRAME_DUR
        private const val STEAM_PUFF_END = STEAM_JET_DUR + STEAM_FRAMES * STEAM_FRAME_DUR
        private const val STEAM_CYCLE = 0.8f
        private const val STEAM_KEY = "steam"
        private const val STEAM_JET_KEY = "steam_jet"
        private const val STEAM_LEFT_SPRITE = "steam_left"
        private const val STEAM_RIGHT_SPRITE = "steam_right"

        private val MAD_STAND_EARS = gdxArrayOf(
            ReactorMonkeyEarPoints(45f, 89f, 66f, 89f),
            ReactorMonkeyEarPoints(44f, 89f, 65f, 89f)
        )
        private val MAD_THROW_EARS = gdxArrayOf(
            ReactorMonkeyEarPoints(65f, 81f, 86f, 81f),
            ReactorMonkeyEarPoints(88f, 63f, 101f, 63f),
            ReactorMonkeyEarPoints(42f, 98f, 63f, 98f)
        )
        private val EAR_POINTS = objectMapOf(
            "mad_stand" pairTo MAD_STAND_EARS,
            "mad_stand_damaged" pairTo MAD_STAND_EARS,
            "mad_throw" pairTo MAD_THROW_EARS,
            "mad_throw_damaged" pairTo MAD_THROW_EARS
        )

        private const val THROW_CROUCH_CELL = 2
        private val POSE_BOXES = objectMapOf(
            ReactorMonkeyPose.HUNCH pairTo gdxArrayOf(
                ReactorMonkeyPoseBox(-0.25f, 2.25f, 4.75f, 2.625f),
                ReactorMonkeyPoseBox(0.25f, 0f, 4.25f, 2.25f),
                ReactorMonkeyPoseBox(2.6875f, 2.375f, 1.125f, 1.75f)
            ),
            ReactorMonkeyPose.UPRIGHT pairTo gdxArrayOf(
                ReactorMonkeyPoseBox(0.3125f, 5f, 1.375f, 0.75f),
                ReactorMonkeyPoseBox(0.6875f, 2.5f, 4.625f, 2.5f),
                ReactorMonkeyPoseBox(1f, 0f, 4.25f, 2.5f)
            ),
            ReactorMonkeyPose.LOB pairTo gdxArrayOf(
                ReactorMonkeyPoseBox(1.8125f, 3.5f, 4.625f, 2.5f),
                ReactorMonkeyPoseBox(1.75f, 1.75f, 3.25f, 1.75f),
                ReactorMonkeyPoseBox(0.3125f, 0f, 4.375f, 1.75f)
            ),
            ReactorMonkeyPose.FAKE pairTo gdxArrayOf(
                ReactorMonkeyPoseBox(1.125f, 3.75f, 3.5f, 1.875f),
                ReactorMonkeyPoseBox(1.5625f, 1.75f, 3.125f, 2f),
                ReactorMonkeyPoseBox(0.75f, 0f, 3.5f, 1.75f),
                ReactorMonkeyPoseBox(-2.0625f, 4.25f, 2.875f, 0.75f)
            ),
            ReactorMonkeyPose.SKIP pairTo gdxArrayOf(
                ReactorMonkeyPoseBox(0.1875f, 4.375f, 1.625f, 1f),
                ReactorMonkeyPoseBox(0.1875f, 2.5f, 3.625f, 1.875f),
                ReactorMonkeyPoseBox(0.625f, 0f, 3.25f, 2.5f)
            ),
            ReactorMonkeyPose.CROUCH pairTo gdxArrayOf(
                ReactorMonkeyPoseBox(0.1875f, 2f, 6.125f, 2.25f),
                ReactorMonkeyPoseBox(0.375f, 0f, 5.25f, 2f)
            )
        )
        private val POSE_BOX_COUNT = POSE_BOXES.values().maxOf { it.size }

        private val DAMAGED_KEYS = objectMapOf(
            "stand" pairTo "stand_damaged",
            "throw" pairTo "throw_damaged",
            "chest_beat" pairTo "chest_beat_damaged",
            "mad_stand" pairTo "mad_stand_damaged",
            "mad_throw" pairTo "mad_throw_damaged",
            "ball_hit" pairTo "ball_hit_damaged",
            "mad_ball_hit" pairTo "mad_ball_hit_damaged",
            "tell_lob" pairTo "tell_lob_damaged",
            "mad_tell_lob" pairTo "mad_tell_lob_damaged",
            "tell_skip" pairTo "tell_skip_damaged",
            "mad_tell_skip" pairTo "mad_tell_skip_damaged",
            "tell_fake" pairTo "tell_fake_damaged",
            "mad_tell_fake" pairTo "mad_tell_fake_damaged",
            "skip_release" pairTo "skip_release_damaged",
            "mad_skip_release" pairTo "mad_skip_release_damaged"
        )
        private val TIME_SYNCED_KEYS = objectMapOf(
            "tell_lob" pairTo "tell_lob_damaged",
            "tell_lob_damaged" pairTo "tell_lob",
            "mad_tell_lob" pairTo "mad_tell_lob_damaged",
            "mad_tell_lob_damaged" pairTo "mad_tell_lob",
            "tell_skip" pairTo "tell_skip_damaged",
            "tell_skip_damaged" pairTo "tell_skip",
            "mad_tell_skip" pairTo "mad_tell_skip_damaged",
            "mad_tell_skip_damaged" pairTo "mad_tell_skip",
            "tell_fake" pairTo "tell_fake_damaged",
            "tell_fake_damaged" pairTo "tell_fake",
            "mad_tell_fake" pairTo "mad_tell_fake_damaged",
            "mad_tell_fake_damaged" pairTo "mad_tell_fake",
            "skip_release" pairTo "skip_release_damaged",
            "skip_release_damaged" pairTo "skip_release",
            "mad_skip_release" pairTo "mad_skip_release_damaged",
            "mad_skip_release_damaged" pairTo "mad_skip_release",
            "throw" pairTo "throw_damaged",
            "throw_damaged" pairTo "throw",
            "mad_throw" pairTo "mad_throw_damaged",
            "mad_throw_damaged" pairTo "mad_throw",
            "chest_beat" pairTo "chest_beat_damaged",
            "chest_beat_damaged" pairTo "chest_beat",
            "ball_hit" pairTo "ball_hit_damaged",
            "ball_hit_damaged" pairTo "ball_hit",
            "mad_ball_hit" pairTo "mad_ball_hit_damaged",
            "mad_ball_hit_damaged" pairTo "mad_ball_hit"
        )

        private val DAMAGE = objectMapOf<KClass<out IDamagerEntity>, DamageNegotiation>(
            Bullet::class pairTo dmgNeg(2),
            ProtoBuster::class pairTo dmgNeg(2),
            PlayerSabreSlash::class pairTo dmgNeg {
                it as PlayerSabreSlash
                if (it.fullStrength) 4 else 2
            },
            ChargedShot::class pairTo dmgNeg {
                it as ChargedShot
                if (it.fullyCharged) 4 else 2
            },
            ChargedShotExplosion::class pairTo dmgNeg {
                it as ChargedShotExplosion
                if (it.fullyCharged) 4 else 2
            },
            Fireball::class pairTo dmgNeg(8),
            MagmaWave::class pairTo dmgNeg(8),
            MagmaFlame::class pairTo dmgNeg(8),
            MoonScythe::class pairTo dmgNeg(4),
            SmallIceCube::class pairTo dmgNeg(2),
            Axe::class pairTo dmgNeg(2),
            Needle::class pairTo dmgNeg(2),
            SlashWave::class pairTo dmgNeg(2),
            PreciousGem::class pairTo dmgNeg(2),
            ReactorShot::class pairTo dmgNeg(2),
            IceBombExplosion::class pairTo dmgNeg(2),
            ReactorExplosion::class pairTo dmgNeg(2),
            ReactorMonkeyBall::class pairTo dmgNeg {
                it as ReactorMonkeyBall
                if (it.returned) RETURNED_BALL_DAMAGE else 0
            }
        )

        private val regions = ObjectMap<String, TextureRegion>()
    }

    private enum class ReactorMonkeyState {
        INTRO_DROP, INTRO_LAND, INTRO_ROAR, STAND, TELL, HOLD, THROW, MAD_BEAT, BALL_HIT
    }

    private enum class ReactorMonkeyMove { THROW, JUGGLE }

    private enum class ReactorMonkeyThrowType { LOB, SKIP, FAKE }

    private enum class ReactorMonkeyPose { HUNCH, UPRIGHT, LOB, FAKE, SKIP, CROUCH }

    override val damageNegotiator: IDamageNegotiator = object : BossDamageNegotiator() {
        override fun get(damager: IDamagerEntity) = DAMAGE[damager::class]?.get(damager) ?: 0
    }
    override val healthPhases = 2
    override val healthBarRegions = gdxArrayOf(ConstKeys.STANDARD, BossBitsBar.PHASE_2_BITS)

    override lateinit var facing: Facing

    private lateinit var state: ReactorMonkeyState
    private val position = Vector2()

    private val tuning: ReactorMonkeyTuning
        get() = ReactorMonkeyTuning.of(services.gameState.hardMode, healthPhase)

    private val incomingBalls = Array<ReactorMonkeyBall>()
    private val liveBalls = Array<ReactorMonkeyBall>()
    private var heldBall: ReactorMonkeyBall? = null

    private var lastMove: ReactorMonkeyMove? = null
    private var juggling = false
    private var juggleBallCount = 0
    private var juggleBallsToDrop = 0
    private var juggleThrowIndex = 0
    private val juggleDropTimer = Timer(JUGGLE_DROP_INTERVAL)

    private val ballHitTimer = Timer()
    private var ballHitDur = 0f
    private var ballHitFromThrow = false

    private var blastTime = 0f
    private var blastDone = false
    private var blastElapsed = 0f
    private val blastFrames = Array<TextureRegion>()

    private val throwTimer = Timer(THROW_DUR)
    private val tellTimer = Timer()
    private var throwStartCell = 0
    private var throwReleaseTime = THROW_RELEASE_TIME
    private var juggleThrow = false
    private val throwDelayTimer = Timer()
    private val holdTimer = Timer()
    private val introTimer = Timer()
    private val madBeatTimer = Timer()

    private var ballSpawnY = DEFAULT_BALL_SPAWN_Y
    private val ballCatchArea = GameCircle().setRadius(BALL_CATCH_RADIUS * ConstVals.PPM)

    private var throwType = ReactorMonkeyThrowType.LOB
    private var lastThrowType: ReactorMonkeyThrowType? = null
    private val aimCycle = Array<OrbAim>()
    private val throwTypeChoices = Array<ReactorMonkeyThrowType>()
    private var aimIndex = 0
    private var throwAim = OrbAim.CURRENT
    private val aimTarget = Vector2()
    private val arena = GameRectangle()
    private val randomRange: (Float, Float) -> Float = { min, max -> services.random.nextFloat(min, max) }

    private var introDropOffsetY = 0f
    private var introDropVelocity = 0f
    private var introRoared = false

    private val chestBeatHitTimes = GdxFloatArray()
    private var chestBeatSteamTime = 0f
    private var madBeatPending = false
    private var madBeatHitIndex = 0
    private var madBeatRoared = false
    private var enraged = false

    private var steamOn = false
    private var steamTime = 0f

    private lateinit var animator: Animator
    private val poseFixtures = Array<Fixture>()

    private var megaHeartTank: MegaHeartTank? = null

    override fun init(vararg params: Any) {
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.REACTOR_MONKEY.source)
            gdxArrayOf(
                "stand",
                "stand_damaged",
                "throw",
                "throw_damaged",
                "intro_drop",
                "intro_land",
                "intro_roar",
                "chest_beat",
                "chest_beat_damaged",
                "mad_stand",
                "mad_stand_damaged",
                "mad_throw",
                "mad_throw_damaged",
                "ball_hit",
                "ball_hit_damaged",
                "mad_ball_hit",
                "mad_ball_hit_damaged",
                "dying",
                STEAM_KEY,
                STEAM_JET_KEY
            ).forEach { key ->
                val region = atlas.findRegion("$TAG/$key")
                regions.put(key, region)
            }
            val tellsAtlas = services.assets.getTextureAtlas(TextureAsset.REACTOR_MONKEY_2.source)
            for (i in 0 until TELL_REGION_KEYS.size) {
                val key = TELL_REGION_KEYS[i]
                regions.put(key, tellsAtlas.findRegion("$TAG/$key"))
            }
            val deathAtlas = services.assets.getTextureAtlas(TextureAsset.REACTOR_MONKEY_3.source)
            regions.put("blow_apart", deathAtlas.findRegion("$TAG/blow_apart"))
            regions.put("blast", deathAtlas.findRegion("$TAG/blast"))
        }
        super.init()
        aimCycle.addAll(THROW_AIMS)
        defineChestBeatTimes()
        defineBallHitTime()
        blastTime = DYING_DUR + cellsTime(BLOW_APART_DURS, BLOW_APART_BLAST_CELL)
        addComponent(defineAnimationsComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        spawnProps.put(ConstKeys.ORB, false)
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        val spawn = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getPositionPoint(Position.BOTTOM_CENTER)
        body.setBottomCenterToPoint(spawn)
        position.set(spawn)

        throwDelayTimer.resetDuration(tuning.throwDelayMax)
        throwTimer.reset()
        holdTimer.reset()
        tellTimer.reset()
        throwStartCell = 0
        throwReleaseTime = THROW_RELEASE_TIME
        juggleThrow = false
        madBeatTimer.reset()
        ballHitTimer.resetDuration(ballHitDur)
        ballHitFromThrow = false
        resetBlast()

        incomingBalls.clear()
        liveBalls.clear()
        heldBall = null
        lastMove = null
        juggling = false
        juggleBallCount = 0
        juggleBallsToDrop = 0
        juggleThrowIndex = 0
        juggleDropTimer.reset()

        state = ReactorMonkeyState.INTRO_DROP
        services.gameCamera.toGameRectangle(arena)
        introDropOffsetY = maxOf(arena.getMaxY() - position.y, 0f)
        introDropVelocity = -INTRO_DROP_SPEED * ConstVals.PPM
        introRoared = false

        throwType = ReactorMonkeyThrowType.LOB
        lastThrowType = null
        services.random.shuffle(aimCycle)
        aimIndex = 0
        throwAim = OrbAim.CURRENT

        madBeatPending = false
        madBeatHitIndex = 0
        madBeatRoared = false
        enraged = false
        steamOn = false
        steamTime = 0f

        facing = if (targetPlayer.body.getX() >= body.getX()) Facing.RIGHT else Facing.LEFT
        ballSpawnY = spawnProps.getOrDefault(BALL_SPAWN_Y_KEY, DEFAULT_BALL_SPAWN_Y, Float::class)

        megaHeartTank = when {
            spawnProps.containsKey("${ConstKeys.HEART}_${ConstKeys.TANK}") ->
                MegaHeartTank.valueOf(
                    spawnProps.get("${ConstKeys.HEART}_${ConstKeys.TANK}", String::class)!!.uppercase()
                )

            else -> null
        }
    }

    override fun isReady(delta: Float) = state == ReactorMonkeyState.STAND

    override fun preReady(delta: Float) {
        when (state) {
            ReactorMonkeyState.INTRO_DROP -> {
                introDropVelocity += INTRO_DROP_GRAVITY * ConstVals.PPM * delta
                introDropOffsetY += introDropVelocity * delta
                if (introDropOffsetY <= 0f) {
                    introDropOffsetY = 0f
                    state = ReactorMonkeyState.INTRO_LAND
                    introTimer.resetDuration(INTRO_LAND_DUR)
                    shakeCamera(LAND_SHAKE_DUR, SHAKE_INTERVAL)
                    requestToPlaySound(SoundAsset.QUAKE_SOUND, false)
                }
            }

            ReactorMonkeyState.INTRO_LAND -> {
                introTimer.update(delta)
                if (introTimer.isFinished()) {
                    state = ReactorMonkeyState.INTRO_ROAR
                    introTimer.resetDuration(INTRO_ROAR_DUR)
                }
            }

            ReactorMonkeyState.INTRO_ROAR -> {
                introTimer.update(delta)
                if (!introRoared && introTimer.time >= INTRO_ROAR_SOUND_TIME) {
                    introRoared = true
                    requestToPlaySound(SoundAsset.REACTOR_MONKEY_ROAR_SOUND, false)
                }
                if (introTimer.isFinished()) state = ReactorMonkeyState.STAND
            }

            else -> {}
        }
    }

    override fun canBeDamagedBy(damager: IDamagerEntity) =
        bossComponent.phase != BossPhase.ENTRANCE && super.canBeDamagedBy(damager)

    override fun onHealthPhaseStart(phase: Int) {
        GameLogger.debug(TAG, "onHealthPhaseStart(): phase=$phase")
        madBeatPending = true
    }

    override fun editDamageFrom(damager: IDamagerEntity, baseDamage: Int): Int {
        val damage = super.editDamageFrom(damager, baseDamage)
        if (state != ReactorMonkeyState.BALL_HIT || damager is ReactorMonkeyBall) return damage
        return ceil(damage * STUNNED_DAMAGE_SCALAR).toInt()
    }

    override fun takeDamageFrom(damager: IDamagerEntity): Boolean {
        val damaged = super.takeDamageFrom(damager)
        if (damaged && damager is ReactorMonkeyBall && canBeStunned()) startBallHit()
        return damaged
    }

    private fun canBeStunned() = !defeated && (state == ReactorMonkeyState.STAND ||
        state == ReactorMonkeyState.TELL || state == ReactorMonkeyState.HOLD || state == ReactorMonkeyState.THROW)

    override fun triggerDefeat() {
        super.triggerDefeat()
        explodeAllBalls()
        juggling = false
        juggleBallsToDrop = 0
        madBeatPending = false
        steamOn = false
        resetBlast()
    }

    private fun explodeAllBalls() {
        // TODO: a ball spawned in the same frame as the defeat is not in the engine yet, so it is destroyed with no
        //  explosion (bug #401)
        for (i in 0 until liveBalls.size) {
            val ball = liveBalls[i]
            if (ball.existenceState.liveNow) ball.explodeHarmless()
            else if (ball.existenceState.liveAfterUpdate) ball.destroy()
        }
        clearBalls()
    }

    private fun explodeBallsInHand() {
        for (i in 0 until incomingBalls.size) {
            val ball = incomingBalls[i]
            if (ball.existenceState.liveNow) ball.explodeAndDie()
            else if (ball.existenceState.liveAfterUpdate) ball.destroy()
        }
        incomingBalls.clear()
        val held = heldBall
        if (held != null && held.existenceState.liveNow) held.explodeAndDie()
        else if (held != null && held.existenceState.liveAfterUpdate) held.destroy()
        heldBall = null
    }

    private fun clearBalls() {
        incomingBalls.clear()
        liveBalls.clear()
        heldBall = null
    }

    private fun removeDeadBalls(balls: Array<ReactorMonkeyBall>) {
        var i = balls.size - 1
        while (i >= 0) {
            if (!balls[i].existenceState.liveAfterUpdate) balls.removeIndex(i)
            i--
        }
    }

    private fun pruneBalls() {
        removeDeadBalls(incomingBalls)
        removeDeadBalls(liveBalls)
        val held = heldBall
        if (held != null && !held.existenceState.liveAfterUpdate) heldBall = null
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()

        for (i in 0 until liveBalls.size) {
            val ball = liveBalls[i]
            if (ball.existenceState.liveAfterUpdate) ball.destroy()
        }
        clearBalls()
    }

    override fun onDefeatEnd() {
        super.onDefeatEnd()
        val tank = megaHeartTank ?: return
        if (services.gameState.containsHeartTank(tank)) return
        MegaEntityFactory.fetch(HeartTank::class)!!
            .spawn(props(ConstKeys.POSITION pairTo body.getCenter(), ConstKeys.VALUE pairTo tank))
    }

    private fun spawnNewMonkeyBall() {
        if (incomingBalls.size >= MAX_BALLS) throw IllegalStateException(
            "$TAG: ${incomingBalls.size} balls already fall in; the most is $MAX_BALLS"
        )

        val spawn = body.getPositionPoint(Position.TOP_CENTER).add(0f, ballSpawnY * ConstVals.PPM)

        val monkeyBall = MegaEntityFactory.fetch(ReactorMonkeyBall::class)!!
        monkeyBall.spawn(
            props(
                ConstKeys.OWNER pairTo this,
                ConstKeys.COLLIDE pairTo false,
                ConstKeys.POSITION pairTo spawn,
                ConstKeys.RED pairTo enraged
            )
        )

        incomingBalls.add(monkeyBall)
        liveBalls.add(monkeyBall)
    }

    private fun catchMonkeyBall(ball: ReactorMonkeyBall) {
        ball.body.setCenter(ballCatchArea.getCenter())
        ball.body.physics.velocity.setZero()
        ball.body.physics.gravityOn = false
        ball.hidden = true
    }

    private fun hurlMonkeyBall(ball: ReactorMonkeyBall) {
        services.gameCamera.toGameRectangle(arena)
        arena.set(arena.getX(), body.getY(), arena.getWidth(), arena.getMaxY() - body.getY())
        aimAtPlayerHeight(throwAim, aimTarget)
        GameLogger.debug(TAG, "hurlMonkeyBall(): type=$throwType, aim=$throwAim, target=$aimTarget")

        when (throwType) {
            ReactorMonkeyThrowType.SKIP -> {
                if (isSkipRelease()) ball.body.setCenter(
                    artPoint(SKIP_RELEASE_BALL_ART_X, SKIP_RELEASE_BALL_ART_Y, GameObjectPools.fetch(Vector2::class))
                )
                val ahead = body.getWidth() / 2f + SKIP_FLOOR_AHEAD * ConstVals.PPM
                val floorX = body.getCenter().x + facing.value * ahead
                val floorTarget = GameObjectPools.fetch(Vector2::class).set(floorX, body.getY())
                ball.skip(floorTarget, aimTarget.x, tuning.skipBounces)
            }

            else -> {
                val impulse = MegaUtilMethods.calculateJumpImpulse(
                    ballCatchArea.getCenter(),
                    aimTarget,
                    BALL_IMPULSE_Y * ConstVals.PPM,
                    HORIZONTAL_SCALAR,
                    VERTICAL_SCALAR
                )
                ball.lob(impulse)
            }
        }
    }

    private fun aimAtPlayerHeight(aim: OrbAim, out: Vector2): Vector2 {
        val player = targetPlayer.body
        val center = player.getCenter()
        when (aim) {
            OrbAim.LEAD -> out.set(center.x + player.physics.velocity.x * tuning.leadTime, center.y)
            OrbAim.CURRENT -> out.set(center)
            OrbAim.NEAR -> out.set(center.x + randomRange(-NEAR_SPREAD, NEAR_SPREAD) * ConstVals.PPM, center.y)
            OrbAim.WIDE -> throw IllegalStateException("$TAG: the monkey does not use the WIDE aim")
        }
        out.x = MathUtils.clamp(out.x, arena.getX(), arena.getMaxX())
        out.y = MathUtils.clamp(out.y, arena.getY(), arena.getMaxY())
        return out
    }

    private fun nextThrowType(): ReactorMonkeyThrowType {
        val playerHeight = targetPlayer.body.getY() - body.getY()
        val skipAllowed = playerHeight <= SKIP_MAX_PLAYER_HEIGHT * ConstVals.PPM
        throwTypeChoices.clear()
        ReactorMonkeyThrowType.entries.forEach { type ->
            if (type == lastThrowType) return@forEach
            if (type == ReactorMonkeyThrowType.SKIP && !skipAllowed) return@forEach
            throwTypeChoices.add(type)
        }
        return throwTypeChoices[services.random.nextInt(0, throwTypeChoices.size - 1)]
    }

    private fun nextAim(): OrbAim {
        if (aimIndex >= aimCycle.size) {
            services.random.shuffle(aimCycle)
            aimIndex = 0
        }
        return aimCycle[aimIndex++]
    }

    private fun resetThrowDelay() {
        val row = tuning
        val phaseHealthRatio = getCurrentHealth().toFloat() / getMaxHealth().toFloat()
        throwDelayTimer.resetDuration(UtilMethods.interpolate(row.throwDelayMin, row.throwDelayMax, phaseHealthRatio))
    }

    private fun nextMove(): ReactorMonkeyMove {
        if (!enraged) return ReactorMonkeyMove.THROW
        val moves = ReactorMonkeyMove.entries
        val last = lastMove
        if (last == null) return moves[services.random.nextInt(0, moves.size - 1)]
        var index = services.random.nextInt(0, moves.size - 2)
        if (index >= last.ordinal) index++
        return moves[index]
    }

    private fun startJuggle() {
        val count = tuning.juggleBalls
        if (count < 1 || count > JUGGLE_AIMS.size || count > MAX_BALLS) throw IllegalStateException(
            "$TAG: the juggle needs 1 to ${minOf(JUGGLE_AIMS.size, MAX_BALLS)} balls, the tuning row has $count"
        )
        GameLogger.debug(TAG, "startJuggle(): balls=$count")
        juggling = true
        juggleBallCount = count
        juggleThrowIndex = 0
        juggleBallsToDrop = count - 1
        juggleDropTimer.reset()
        steamTime = 0f
        spawnNewMonkeyBall()
    }

    private fun updateJuggleDrops(delta: Float) {
        if (juggleBallsToDrop <= 0) return
        juggleDropTimer.update(delta)
        if (!juggleDropTimer.isFinished()) return
        juggleBallsToDrop--
        juggleDropTimer.reset()
        spawnNewMonkeyBall()
    }

    private fun startThrow() {
        juggleThrow = juggling
        if (juggling) {
            throwType = ReactorMonkeyThrowType.LOB
            throwAim = JUGGLE_AIMS[juggleThrowIndex]
            juggleThrowIndex++
            if (juggleThrowIndex >= juggleBallCount) juggling = false
        } else {
            throwType = nextThrowType()
            lastThrowType = throwType
            throwAim = nextAim()
        }
        resetThrowDelay()
        when {
            juggleThrow -> beginThrow(startCell = 0)
            throwType == ReactorMonkeyThrowType.FAKE -> {
                val row = tuning
                holdTimer.resetDuration(services.random.nextFloat(row.fakeHoldMin, row.fakeHoldMax))
                state = ReactorMonkeyState.HOLD
            }

            else -> {
                tellTimer.resetDuration(if (throwType == ReactorMonkeyThrowType.SKIP) TELL_SKIP_DUR else TELL_LOB_DUR)
                state = ReactorMonkeyState.TELL
            }
        }
    }

    private fun beginThrow(startCell: Int) {
        throwStartCell = startCell
        if (isSkipRelease()) {
            throwTimer.resetDuration(SKIP_RELEASE_DUR)
            throwReleaseTime = SKIP_RELEASE_TIME
        } else {
            val skipped = startCell * THROW_CELL_DUR
            throwTimer.resetDuration(THROW_DUR - skipped)
            throwReleaseTime = THROW_RELEASE_TIME - skipped
        }
        state = ReactorMonkeyState.THROW
    }

    private fun isSkipRelease() = !juggleThrow && throwType == ReactorMonkeyThrowType.SKIP

    private fun startMadBeat() {
        GameLogger.debug(TAG, "startMadBeat(): passes=$CHEST_BEAT_PASSES")
        madBeatPending = false
        enraged = true
        madBeatTimer.reset()
        madBeatHitIndex = 0
        madBeatRoared = false
        steamOn = false
        steamTime = 0f
        state = ReactorMonkeyState.MAD_BEAT
    }

    private fun updateStand(delta: Float) {
        if (incomingBalls.size > 0) {
            val ball = incomingBalls.first()
            if (ballCatchArea.contains(ball.body.getCenter()) || ball.body.getY() < ballCatchArea.getY()) {
                incomingBalls.removeIndex(0)
                catchMonkeyBall(ball)
                heldBall = ball
                startThrow()
            }
            return
        }
        if (juggleBallsToDrop > 0) return
        juggling = false

        if (madBeatPending) {
            startMadBeat()
            return
        }

        throwDelayTimer.update(delta)
        if (!throwDelayTimer.isFinished()) return

        val move = nextMove()
        lastMove = move
        when (move) {
            ReactorMonkeyMove.THROW -> spawnNewMonkeyBall()
            ReactorMonkeyMove.JUGGLE -> startJuggle()
        }
    }

    private fun updateTell(delta: Float) {
        tellTimer.update(delta)
        if (!tellTimer.isFinished()) return
        beginThrow(startCell = if (isSkipRelease()) 0 else TELL_THROW_START_CELL)
    }

    private fun updateHold(delta: Float) {
        holdTimer.update(delta)
        if (holdTimer.isFinished()) beginThrow(startCell = TELL_THROW_START_CELL)
    }

    private fun updateThrow(delta: Float) {
        throwTimer.update(delta)
        val ball = heldBall
        if (throwTimer.time >= throwReleaseTime && ball != null) {
            hurlMonkeyBall(ball)
            heldBall = null
        }
        if (throwTimer.isFinished()) {
            state = ReactorMonkeyState.STAND
            throwTimer.reset()
        }
    }

    private fun updateMadBeat(delta: Float) {
        madBeatTimer.update(delta)
        val time = madBeatTimer.time

        if (!madBeatRoared && time >= CHEST_BEAT_ROAR_TIME) {
            madBeatRoared = true
            requestToPlaySound(SoundAsset.REACTOR_MONKEY_ROAR_SOUND, false)
        }

        while (madBeatHitIndex < chestBeatHitTimes.size && time >= chestBeatHitTimes[madBeatHitIndex]) {
            madBeatHitIndex++
            shakeCamera(CHEST_BEAT_SHAKE_DUR, CHEST_BEAT_SHAKE_INTERVAL)
            requestToPlaySound(SoundAsset.POUND_SOUND, false)
        }

        if (!steamOn && time >= chestBeatSteamTime) {
            steamOn = true
            steamTime = 0f
        }

        if (madBeatTimer.isFinished()) {
            state = ReactorMonkeyState.STAND
            resetThrowDelay()
        }
    }

    private fun startBallHit() {
        GameLogger.debug(TAG, "startBallHit(): state=$state")
        ballHitFromThrow = state == ReactorMonkeyState.HOLD || state == ReactorMonkeyState.THROW
        explodeBallsInHand()
        juggling = false
        juggleBallsToDrop = 0
        throwTimer.reset()
        holdTimer.reset()
        tellTimer.reset()
        throwStartCell = 0
        throwReleaseTime = THROW_RELEASE_TIME
        juggleThrow = false
        val skipped = if (ballHitFromThrow) cellsTime(BALL_HIT_DURS, BALL_HIT_THROW_START_CELL) else 0f
        ballHitTimer.resetDuration(ballHitDur - skipped)
        state = ReactorMonkeyState.BALL_HIT
    }

    private fun updateBallHit(delta: Float) {
        ballHitTimer.update(delta)
        if (!ballHitTimer.isFinished()) return
        state = ReactorMonkeyState.STAND
        resetThrowDelay()
    }

    private fun resetBlast() {
        blastDone = false
        blastElapsed = 0f
    }

    private fun updateDefeat(delta: Float) {
        if (blastDone) {
            blastElapsed += delta
            return
        }
        if (defeatTimer.time >= blastTime) startBlast()
    }

    private fun startBlast() {
        blastDone = true
        blastElapsed = 0f
        shakeCamera(BLAST_SHAKE_DUR, SHAKE_INTERVAL)
        requestToPlaySound(SoundAsset.EXPLOSION_2_SOUND, false)
        requestToPlaySound(SoundAsset.QUAKE_SOUND, false)
        val flip = isFacing(Facing.RIGHT)
        val direction = if (flip) -1f else 1f
        for (index in 0 until ReactorMonkeyDebrisSpec.ALL.size) {
            val spec = ReactorMonkeyDebrisSpec.ALL[index]
            val position = artPoint(spec.artX, spec.artY, GameObjectPools.fetch(Vector2::class))
            val trajectory = GameObjectPools.fetch(Vector2::class)
                .set(spec.velocityX * direction * ConstVals.PPM, spec.velocityY * ConstVals.PPM)
            MegaEntityFactory.fetch(ReactorMonkeyDebris::class)!!.spawn(
                props(
                    ConstKeys.INDEX pairTo index,
                    ConstKeys.POSITION pairTo position,
                    ConstKeys.TRAJECTORY pairTo trajectory,
                    ConstKeys.FLIP pairTo flip
                )
            )
        }
    }

    private fun shakeCamera(duration: Float, interval: Float) {
        services.events.submitEvent(
            Event(
                EventType.SHAKE_CAM, props(
                    ConstKeys.DURATION pairTo duration,
                    ConstKeys.INTERVAL pairTo interval,
                    ConstKeys.X pairTo SHAKE_X * ConstVals.PPM,
                    ConstKeys.Y pairTo SHAKE_Y * ConstVals.PPM
                )
            )
        )
    }

    private fun isMadFlashOn() = state == ReactorMonkeyState.MAD_BEAT && !defeated &&
        madBeatTimer.time < MAD_FLASH_DUR && (madBeatTimer.time / MAD_FLASH_BLINK).toInt() % 2 == 0

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta ->
            if (defeated) {
                updateDefeat(delta)
                return@add
            }

            if (bossComponent.phase != BossPhase.FIGHT) return@add

            pruneBalls()

            ballCatchArea.setCenter(body.getPositionPoint(Position.TOP_CENTER).add(0f, 1.75f * ConstVals.PPM))
            facing = if (targetPlayer.body.getX() >= body.getX()) Facing.RIGHT else Facing.LEFT

            if (steamOn) {
                steamTime += delta
                if (steamTime >= STEAM_CYCLE) steamTime -= STEAM_CYCLE
            }

            if (state != ReactorMonkeyState.BALL_HIT) updateJuggleDrops(delta)

            when (state) {
                ReactorMonkeyState.STAND -> updateStand(delta)
                ReactorMonkeyState.TELL -> updateTell(delta)
                ReactorMonkeyState.HOLD -> updateHold(delta)
                ReactorMonkeyState.THROW -> updateThrow(delta)
                ReactorMonkeyState.MAD_BEAT -> updateMadBeat(delta)
                ReactorMonkeyState.BALL_HIT -> updateBallHit(delta)
                else -> throw IllegalStateException("$TAG: the intro state $state cannot run in the fight")
            }
        }
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(3.5f * ConstVals.PPM, 5f * ConstVals.PPM)

        val bodyFixture = Fixture(body, FixtureType.BODY, GameRectangle(body))
        bodyFixture.putProperty("${ConstKeys.RECEIVE}_${ConstKeys.FORCE}", false)
        body.addFixture(bodyFixture)

        val debugShapes = gdxArrayOf<() -> IDrawableShape?>({ body.getBounds() }, { ballCatchArea })
        poseFixtures.clear()
        for (i in 0 until POSE_BOX_COUNT) {
            val damagerFixture = Fixture(body, FixtureType.DAMAGER, GameRectangle())
            damagerFixture.drawingColor = Color.RED
            body.addFixture(damagerFixture)
            poseFixtures.add(damagerFixture)
            debugShapes.add { if (damagerFixture.isActive()) damagerFixture else null }

            val damageableFixture = Fixture(body, FixtureType.DAMAGEABLE, GameRectangle())
            body.addFixture(damageableFixture)
            poseFixtures.add(damageableFixture)
        }

        body.preProcess.put(ConstKeys.DEFAULT) {
            body.physics.velocity.setZero()
            body.setBottomCenterToPoint(position)
            body.forEachFixture { fixture -> fixture.setActive(!defeated) }
            if (!defeated) placePoseFixtures()
        }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    private fun hitPose() = when (state) {
        ReactorMonkeyState.INTRO_DROP,
        ReactorMonkeyState.INTRO_LAND,
        ReactorMonkeyState.INTRO_ROAR,
        ReactorMonkeyState.MAD_BEAT,
        ReactorMonkeyState.BALL_HIT -> ReactorMonkeyPose.UPRIGHT
        ReactorMonkeyState.STAND -> ReactorMonkeyPose.HUNCH
        ReactorMonkeyState.TELL ->
            if (throwType == ReactorMonkeyThrowType.SKIP) ReactorMonkeyPose.SKIP else ReactorMonkeyPose.LOB
        ReactorMonkeyState.HOLD -> ReactorMonkeyPose.FAKE
        ReactorMonkeyState.THROW ->
            if (isSkipRelease() || throwCrouchCellReached()) ReactorMonkeyPose.CROUCH
            else ReactorMonkeyPose.LOB
    }

    private fun throwCrouchCellReached(): Boolean {
        val key = animator.currentKey
        if (key == null || !THROW_KEYS.contains(key)) return false
        return animator.currentAnimation!!.getIndex() >= THROW_CROUCH_CELL
    }

    private fun placePoseFixtures() {
        val boxes = POSE_BOXES[hitPose()]!!
        for (i in 0 until poseFixtures.size) {
            val fixture = poseFixtures[i]
            val boxIndex = i / 2
            if (boxIndex >= boxes.size) {
                fixture.setActive(false)
                continue
            }
            val box = boxes[boxIndex]
            (fixture.rawShape as GameRectangle).setSize(box.width * ConstVals.PPM, box.height * ConstVals.PPM)
            fixture.offsetFromBodyAttachment.set(
                box.backX * -facing.value * ConstVals.PPM,
                (box.bottom + box.height / 2f) * ConstVals.PPM - body.getHeight() / 2f
            )
        }
    }

    override fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 0))
        sprite.setSize(SPRITE_SIZE * ConstVals.PPM)
        val leftSteam = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 1))
        val rightSteam = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 1))
        val component = SpritesComponent(
            SpritesComponent.DEFAULT_KEY pairTo sprite,
            STEAM_LEFT_SPRITE pairTo leftSteam,
            STEAM_RIGHT_SPRITE pairTo rightSteam
        )
        defineBlastSprite(component)
        component.putPreProcess { _, _ ->
            val position = Position.BOTTOM_CENTER
            sprite.setPosition(body.getPositionPoint(position), position)
            sprite.translateX(0.5f * ConstVals.PPM * -facing.value)
            sprite.translateY(introDropOffsetY)

            sprite.setFlip(isFacing(Facing.RIGHT), false)

            sprite.hidden = if (defeated) defeatTimer.time >= DYING_DUR + BLOW_APART_DUR else damageBlink
            sprite.color = if (isMadFlashOn()) MAD_FLASH_COLOR else Color.WHITE
        }
        component.putPreProcess(STEAM_LEFT_SPRITE) { _, steam -> updateSteamSprite(steam, leftEar = true) }
        component.putPreProcess(STEAM_RIGHT_SPRITE) { _, steam -> updateSteamSprite(steam, leftEar = false) }
        return component
    }

    private fun defineBlastSprite(component: SpritesComponent) {
        val artPixel = SPRITE_SIZE * ConstVals.PPM / CELL_SIZE

        val blastRegion = regions["blast"]
        blastFrames.clear()
        for (i in 0 until BLAST_CELLS) blastFrames.add(
            TextureRegion(blastRegion, 0, i * BLAST_CELL_SIZE, BLAST_CELL_SIZE, BLAST_CELL_SIZE)
        )
        val blast = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 3))
        blast.setSize(BLAST_CELL_SIZE * artPixel)
        component.putSprite(BLAST_SPRITE, blast)
        component.putPreProcess(BLAST_SPRITE) { _, _ ->
            val index = (blastElapsed / BLAST_CELL_DUR).toInt()
            blast.hidden = !blastDone || index >= BLAST_CELLS
            if (blast.hidden) return@putPreProcess
            blast.setRegion(blastFrames[index])
            val core = artPoint(BLAST_CORE_ART_X, BLAST_CORE_ART_Y, GameObjectPools.fetch(Vector2::class))
            blast.setCenter(core.x, core.y)
        }
    }

    private fun steamKey(): String? = when {
        !steamOn -> null
        steamTime < STEAM_JET_DUR -> STEAM_JET_KEY
        steamTime < STEAM_PUFF_END -> STEAM_KEY
        else -> null
    }

    private fun currentEarPoints(): ReactorMonkeyEarPoints? {
        if (state == ReactorMonkeyState.MAD_BEAT) return MAD_STAND_EARS[0]
        val key = animator.currentKey ?: return null
        val points = EAR_POINTS[key] ?: return null
        val index = animator.currentAnimation?.getIndex() ?: 0
        return points[index.coerceIn(0, points.size - 1)]
    }

    private fun updateSteamSprite(steam: GameSprite, leftEar: Boolean) {
        val kind = steamKey()
        val ears = currentEarPoints()
        if (kind == null || ears == null || defeated || damageBlink) {
            steam.hidden = true
            return
        }
        steam.hidden = false

        val jet = kind == STEAM_JET_KEY
        steam.setSize((if (jet) STEAM_JET_SIZE else STEAM_SIZE) * ConstVals.PPM)

        val earX = if (leftEar) ears.leftX else ears.rightX
        val earY = if (leftEar) ears.leftY else ears.rightY
        val outward = if (leftEar) -1f else 1f
        val artX = if (jet) earX else earX + outward * STEAM_OFFSET
        val artY = if (jet) earY else earY - STEAM_OFFSET
        val point = artPoint(artX, artY, GameObjectPools.fetch(Vector2::class))

        val flip = leftEar == isFacing(Facing.RIGHT)
        steam.setFlip(flip, false)
        val anchor = when {
            !jet -> Position.BOTTOM_CENTER
            flip -> Position.BOTTOM_LEFT
            else -> Position.BOTTOM_RIGHT
        }
        steam.setPosition(point, anchor)
    }

    private fun artPoint(artX: Float, artY: Float, out: Vector2): Vector2 {
        val artPixel = SPRITE_SIZE * ConstVals.PPM / CELL_SIZE
        val left = body.getX() + body.getWidth() / 2f - SPRITE_SIZE * ConstVals.PPM / 2f +
            0.5f * ConstVals.PPM * -facing.value
        val bottom = body.getY() + introDropOffsetY
        val cellX = if (isFacing(Facing.RIGHT)) CELL_SIZE - artX - 0.5f else artX + 0.5f
        return out.set(left + cellX * artPixel, bottom + (CELL_SIZE - artY - 0.5f) * artPixel)
    }

    private fun stateKey(): String = when (state) {
        ReactorMonkeyState.INTRO_DROP -> "intro_drop"
        ReactorMonkeyState.INTRO_LAND -> "intro_land"
        ReactorMonkeyState.INTRO_ROAR -> "intro_roar"
        ReactorMonkeyState.STAND -> if (enraged) "mad_stand" else "stand"
        ReactorMonkeyState.TELL -> when {
            throwType == ReactorMonkeyThrowType.SKIP -> if (enraged) "mad_tell_skip" else "tell_skip"
            enraged -> "mad_tell_lob"
            else -> "tell_lob"
        }
        ReactorMonkeyState.HOLD -> if (enraged) "mad_tell_fake" else "tell_fake"
        ReactorMonkeyState.THROW -> when {
            isSkipRelease() -> if (enraged) "mad_skip_release" else "skip_release"
            enraged -> "mad_throw"
            else -> "throw"
        }
        ReactorMonkeyState.MAD_BEAT -> "chest_beat"
        ReactorMonkeyState.BALL_HIT -> if (enraged) "mad_ball_hit" else "ball_hit"
    }

    private fun defeatKey() = when {
        defeatTimer.time < DYING_DUR -> "dying"
        else -> "blow_apart"
    }

    private fun loopedCells(cellCount: Int, loopStart: Int, loopEnd: Int, passes: Int, out: GdxIntArray): GdxIntArray {
        for (i in 0 until loopStart) out.add(i)
        for (pass in 0 until passes) for (i in loopStart..loopEnd) out.add(i)
        for (i in loopEnd + 1 until cellCount) out.add(i)
        return out
    }

    private fun chestBeatCells(out: GdxIntArray) =
        loopedCells(CHEST_BEAT_DURS.size, CHEST_BEAT_LOOP_START, CHEST_BEAT_LOOP_END, CHEST_BEAT_PASSES, out)

    private fun ballHitCells(out: GdxIntArray) =
        loopedCells(BALL_HIT_DURS.size, BALL_HIT_LOOP_START, BALL_HIT_LOOP_END, BALL_HIT_DAZE_PASSES, out)

    private fun cellsTime(durations: Array<Float>, count: Int): Float {
        var time = 0f
        for (i in 0 until count) time += durations[i]
        return time
    }

    private fun defineBallHitTime() {
        val cells = ballHitCells(GdxIntArray())
        var time = 0f
        for (i in 0 until cells.size) time += BALL_HIT_DURS[cells[i]]
        ballHitDur = time + BALL_HIT_HOLD
    }


    private fun defineChestBeatTimes() {
        val cells = chestBeatCells(GdxIntArray())
        var time = 0f
        for (i in 0 until cells.size) {
            val cell = cells[i]
            if (cell == CHEST_BEAT_LEFT_HIT_CELL || cell == CHEST_BEAT_RIGHT_HIT_CELL) chestBeatHitTimes.add(time)
            if (i == cells.size - 1) chestBeatSteamTime = time
            time += CHEST_BEAT_DURS[cell]
        }
        madBeatTimer.resetDuration(time)
    }

    private fun loopedAnimation(region: TextureRegion, cellDurations: Array<Float>, cells: GdxIntArray): Animation {
        val split = region.splitAndFlatten(cellDurations.size, 1, Array())
        val frames = Array<TextureRegion>()
        val durations = Array<Float>()
        for (i in 0 until cells.size) {
            frames.add(split[cells[i]])
            durations.add(cellDurations[cells[i]])
        }
        return Animation(frames, durations, loop = false)
    }

    private fun chestBeatAnimation(region: TextureRegion) =
        loopedAnimation(region, CHEST_BEAT_DURS, chestBeatCells(GdxIntArray()))

    private fun ballHitAnimation(region: TextureRegion) =
        loopedAnimation(region, BALL_HIT_DURS, ballHitCells(GdxIntArray()))

    private fun defineAnimationsComponent(): AnimationsComponent {
        val keySupplier: (String?) -> String? = key@{
            if (defeated) return@key defeatKey()
            val key = stateKey()
            if (!damageTimer.isFinished()) return@key DAMAGED_KEYS[key] ?: key
            return@key key
        }
        val animations = objectMapOf<String, IAnimation>(
            "stand" pairTo Animation(regions["stand"], 2, 1, gdxArrayOf(1f, 0.1f), true),
            "stand_damaged" pairTo Animation(regions["stand_damaged"]),
            "throw" pairTo Animation(regions["throw"], 3, 1, 0.1f, false),
            "throw_damaged" pairTo Animation(regions["throw_damaged"], 3, 1, 0.1f, false),
            "intro_drop" pairTo Animation(regions["intro_drop"]),
            "intro_land" pairTo Animation(regions["intro_land"], 3, 1, INTRO_LAND_DURS, false),
            "intro_roar" pairTo Animation(regions["intro_roar"], 6, 1, INTRO_ROAR_DURS, false),
            "chest_beat" pairTo chestBeatAnimation(regions["chest_beat"]),
            "chest_beat_damaged" pairTo chestBeatAnimation(regions["chest_beat_damaged"]),
            "mad_stand" pairTo Animation(regions["mad_stand"], 2, 1, 0.08f, true),
            "mad_stand_damaged" pairTo Animation(regions["mad_stand_damaged"], 2, 1, 0.08f, true),
            "mad_throw" pairTo Animation(regions["mad_throw"], 3, 1, 0.1f, false),
            "mad_throw_damaged" pairTo Animation(regions["mad_throw_damaged"], 3, 1, 0.1f, false),
            "ball_hit" pairTo ballHitAnimation(regions["ball_hit"]),
            "ball_hit_damaged" pairTo ballHitAnimation(regions["ball_hit_damaged"]),
            "mad_ball_hit" pairTo ballHitAnimation(regions["mad_ball_hit"]),
            "mad_ball_hit_damaged" pairTo ballHitAnimation(regions["mad_ball_hit_damaged"]),
            "dying" pairTo Animation(regions["dying"], DYING_FRAMES, 1, DYING_FRAME_DUR, true),
            "blow_apart" pairTo Animation(regions["blow_apart"], BLOW_APART_DURS.size, 1, BLOW_APART_DURS, false),
            "tell_lob" pairTo Animation(regions["tell_lob"], 2, 1, TELL_LOB_DURS, false),
            "tell_lob_damaged" pairTo Animation(regions["tell_lob_damaged"], 2, 1, TELL_LOB_DURS, false),
            "mad_tell_lob" pairTo Animation(regions["mad_tell_lob"], 2, 1, TELL_LOB_DURS, false),
            "mad_tell_lob_damaged" pairTo Animation(regions["mad_tell_lob_damaged"], 2, 1, TELL_LOB_DURS, false),
            "tell_skip" pairTo Animation(regions["tell_skip"], 2, 1, TELL_SKIP_DURS, false),
            "tell_skip_damaged" pairTo Animation(regions["tell_skip_damaged"], 2, 1, TELL_SKIP_DURS, false),
            "mad_tell_skip" pairTo Animation(regions["mad_tell_skip"], 2, 1, TELL_SKIP_DURS, false),
            "mad_tell_skip_damaged" pairTo Animation(regions["mad_tell_skip_damaged"], 2, 1, TELL_SKIP_DURS, false),
            "tell_fake" pairTo Animation(regions["tell_fake"], 2, 1, TELL_FAKE_CELL_DUR, true),
            "tell_fake_damaged" pairTo Animation(regions["tell_fake_damaged"], 2, 1, TELL_FAKE_CELL_DUR, true),
            "mad_tell_fake" pairTo Animation(regions["mad_tell_fake"], 2, 1, TELL_FAKE_CELL_DUR, true),
            "mad_tell_fake_damaged" pairTo Animation(regions["mad_tell_fake_damaged"], 2, 1, TELL_FAKE_CELL_DUR, true),
            "skip_release" pairTo Animation(regions["skip_release"], 2, 1, SKIP_RELEASE_DURS, false),
            "skip_release_damaged" pairTo Animation(regions["skip_release_damaged"], 2, 1, SKIP_RELEASE_DURS, false),
            "mad_skip_release" pairTo Animation(regions["mad_skip_release"], 2, 1, SKIP_RELEASE_DURS, false),
            "mad_skip_release_damaged" pairTo Animation(
                regions["mad_skip_release_damaged"], 2, 1, SKIP_RELEASE_DURS, false
            )
        )
        val onChangeKey: (Animator, String?, String?) -> Unit = { _, previous, current ->
            if (previous != null && current != null && TIME_SYNCED_KEYS[previous] == current) {
                val time = animations[previous].getCurrentTime()
                animations[current].setCurrentTime(time)
                GameLogger.debug(TAG, "onChangeKey(): set current to time=$time")
            } else if (current != null && BALL_HIT_KEYS.contains(current) && ballHitFromThrow) {
                animations[current].setIndex(BALL_HIT_THROW_START_CELL)
            } else if (current != null && THROW_KEYS.contains(current) && throwStartCell > 0) {
                animations[current].setIndex(throwStartCell)
            }
        }
        animator = Animator(keySupplier, animations, onChangeKey = onChangeKey)
        val component = AnimationsComponent(this, animator)

        gdxArrayOf(STEAM_LEFT_SPRITE, STEAM_RIGHT_SPRITE).forEach { spriteKey ->
            val steamAnimations = objectMapOf<String, IAnimation>(
                STEAM_KEY pairTo Animation(regions[STEAM_KEY], STEAM_FRAMES, 1, STEAM_FRAME_DUR, false),
                STEAM_JET_KEY pairTo Animation(regions[STEAM_JET_KEY], STEAM_JET_FRAMES, 1, STEAM_JET_FRAME_DUR, false)
            )
            component.putAnimator(spriteKey, Animator({ steamKey() }, steamAnimations))
        }
        return component
    }
}
