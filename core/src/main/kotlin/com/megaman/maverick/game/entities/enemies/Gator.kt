package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.ProcessState
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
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
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.drawables.sprites.splitAndFlatten
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IBodyEntity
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
import com.megaman.maverick.game.damage.dmgNeg
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.blocks.MudSurface
import com.megaman.maverick.game.entities.blocks.SinkingLog
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.contracts.EnemyDeathEffect
import com.megaman.maverick.game.entities.contracts.IFreezableEntity
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.decorations.FallingPiece
import com.megaman.maverick.game.entities.decorations.GatorMudEffect
import com.megaman.maverick.game.entities.projectiles.Bullet
import com.megaman.maverick.game.entities.projectiles.ChargedShot
import com.megaman.maverick.game.entities.special.FlatSpriteClipper
import com.megaman.maverick.game.entities.special.Mud
import com.megaman.maverick.game.entities.utils.FreezableEntityHandler
import com.megaman.maverick.game.entities.utils.GroundAhead
import com.megaman.maverick.game.entities.utils.GroundProbe
import com.megaman.maverick.game.entities.utils.JumpPlan
import com.megaman.maverick.game.entities.utils.JumpPlanner
import com.megaman.maverick.game.entities.utils.hardMode
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.utils.extensions.getRotatedBounds
import com.megaman.maverick.game.utils.misc.FacingUtils
import com.megaman.maverick.game.world.body.*
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.sign
import kotlin.math.sqrt

/**
 * A robot alligator of the bayou. On land it sleeps, crawls, jumps up steps and onto platforms toward the player
 * (with `JumpPlanner`, as `Met`), snaps, and curls into a wheel that spins at the player;
 * in a `Mud` it lurks at the surface, swims under it to bite a player in the mud, and leaps at a player above it.
 * The spec is `wip/078p-timber-mocking-section/specs/gator.md`. The art faces left.
 */
class Gator(services: MegaServices) : AbstractEnemy(services, size = Size.MEDIUM), IFaceable, IFreezableEntity {

    companion object {
        const val TAG = "Gator"
        private val DEBRIS = arrayOf("$TAG/debris1", "$TAG/debris2", "$TAG/debris3", "$TAG/debris4")

        private const val ASLEEP_KEY = "asleep"
        private const val WAKE_RADIUS_KEY = "wake_radius"

        private const val BODY_WIDTH = 2f
        private const val BODY_HEIGHT = 1f
        private const val WHEEL_SIZE = 1.25f
        private const val SPRITE_WIDTH = 3f
        private const val SPRITE_HEIGHT = 2f
        private const val ART_PIXEL = 2f

        private const val GRAVITY = 22.5f
        private const val GROUND_GRAVITY = 1.5f
        private val STANDARD_GRAVITY = StandardGravity(
            ground = GROUND_GRAVITY,
            air = GRAVITY
        )

        private const val WAKE_RADIUS = 4f
        private const val NOISE_RANGE = 8f

        private const val STARTLE_DUR = 0.6f
        private const val STARTLE_HOP = 6f

        private const val CRAWL_SPEED = 2.9f
        private const val CRAWL_SPEED_HARD = 3.45f
        private const val CRAWL_DUR = 1.5f

        private const val SNAP_REACH_X = 1.25f
        private const val RUSH_RANGE = 5f
        private const val RUSH_SPEED = 7f
        private const val RUSH_SPEED_HARD = 8f
        private const val RUSH_MAX_DUR = 1f
        private const val RUSH_COOLDOWN = 1.5f
        private const val RUSH_ANIMATION_SCALE = 2.5f
        private const val RUSH_OPEN_JAWS_DUR = 0.25f
        private const val OPEN_JAWS_DUR = 0.4f
        private const val SNAP_MAX_DUR = 0.25f
        private const val SNAP_LUNGE = 1.25f
        private const val SNAP_SPEED = 9.6f
        private const val RECOVER_DUR = 0.5f

        private const val SPIN_MIN_DX = 3f
        private const val CURL_DUR = 0.5f
        private const val SPIN_SPEED = 9.2f
        private const val SPIN_MUD_SPEED = 6.9f
        private const val SPIN_MAX_DUR = 2f
        private const val SPIN_BOUNCES = 1
        private const val SPIN_BOUNCES_HARD = 2
        private const val SPIN_BOUNCE_HOP = 4f
        private const val SPIN_TURNS = 1
        private const val SPIN_TURNS_HARD = 2
        private const val SPIN_TURN_BEHIND = 1.5f
        private const val SPIN_BRAKE = 24f
        private const val SPIN_SCREEN_MARGIN = 1.5f
        private const val SHIELD_GRACE_DUR = 0.1f
        private const val BANK_HOP = 10f

        private const val DIZZY_DUR = 1f
        private const val DIZZY_DUR_HARD = 0.6f
        private const val DIZZY_OUT_DUR = 0.24f
        private const val DIZZY_OUT_FLIP_TIME_LEFT = 0.18f
        private const val TRANSITION_FRAME_DUR = 0.06f

        private const val LURK_SPEED = 2.3f
        private const val LURK_STOP_DX = 0.1f
        private const val PINNED_ABOVE_SURFACE = 0.375f
        private const val RISE_RATE = 4f
        private const val DIVE_RATE = 2.1875f
        private const val SUBMERGE_RATE = 1.25f
        private const val TORPEDO_PIN_RATE = 8f

        private const val DIVE_DUR = 0.4f
        private const val DIVE_TOP_UNDER_SURFACE = 0.5f
        private const val DIVE_EFFECTS_TIME = 0.1f
        private const val SWIM_SPEED = 3.5f
        private const val SWIM_MAX_DUR = 3f
        private const val BITE_REACH = 1.5f
        private const val BITE_SPEED = 9.2f
        private const val BITE_LUNGE_DUR = 0.175f
        private const val BITE_JAW_DUR = 0.35f
        private const val BITE_DUR = 0.6f
        private const val BITE_SURGE_MAX_DEPTH = 1f
        private const val ATTACK_COOLDOWN = 1.5f

        private const val SUBMERGE_DUR = 0.5f
        private const val SUBMERGE_TOP_UNDER_SURFACE = 0.25f
        private const val LEAP_REACH_X = 3f
        private const val LEAP_MIN_FEET = 0f
        private const val LEAP_MAX_FEET = 3.5f
        private const val LEAP_EXTRA_HEIGHT = 1.375f
        private const val LEAP_MIN_HEIGHT = 1.5f
        private const val LEAP_MAX_HEIGHT = 4.875f
        private const val LEAP_MAX_SPEED_X = 5.2f
        private const val LEAP_MAX_BANK_GAP = 1f
        private const val LEAP_FRAME_SPEED = 2.5f
        private const val LEAP_COOLDOWN = 1f

        private const val JUMP_CHECK_DELAY = 0.25f
        private const val JUMP_CROUCH_DUR = 0.15f
        private const val MAX_JUMP_DUR = 2f
        private const val NO_SPEED_CLAMP = Float.MAX_VALUE
        private const val STEP_LOOKAHEAD = 1.25f
        private const val STEP_MIN_RISE = 0.5f
        private const val PLATFORM_MIN_RISE = 1f
        private const val PLAYER_ABOVE_MIN = 1.5f
        private const val PLAYER_ABOVE_MAX_DX = 6f
        private const val LANDING_MAX_OVERHANG = 0.1f
        private const val LANDING_FLOOR_TOLERANCE = 0.1f
        private const val LANDING_EDGE_TOLERANCE = 0.01f
        private val STEP_JUMPS = gdxArrayOf(
            Vector2(2.5f, 10f), Vector2(3.5f, 11f), Vector2(3f, 12.5f), Vector2(4f, 13f), Vector2(3.5f, 14.5f),
            Vector2(4.5f, 15f)
        )
        private val PLATFORM_JUMPS = gdxArrayOf(
            Vector2(2.5f, 13f), Vector2(3.5f, 13f), Vector2(4.5f, 13f), Vector2(3f, 15f), Vector2(4.5f, 15f),
            Vector2(6f, 15f)
        )

        private const val CLIMB_SPEED_X = 1.7f
        private const val CLIMB_HOP = 8f
        private const val BANK_MAX_HEIGHT = 1f
        private const val BANK_PROBE_WIDTH = 0.5f
        private const val BANK_PROBE_DEPTH = 0.5f

        private const val JAW_WIDTH = 1f
        private const val JAW_HEIGHT = 0.75f
        private const val LEDGE_PROBE_OFFSET = 0.25f
        private const val LEDGE_PROBE_HEIGHT = 0.75f
        private const val OVERHEAD_SIZE = 1f
        private const val OVERHEAD_ABOVE_BODY = 0.5f
        private const val OVERHEAD_TOWARD_SNOUT = 0.5f

        private const val BELLY_BULLET_DAMAGE = 10
        private const val BULLET_DAMAGE = 5

        private const val GLOW_PRIORITY = 22

        private const val SNOUT_TIP_X = 1f
        private const val SNOUT_TIP_Y = 19f
        private const val BURST_ANCHOR_X = 24f
        private const val BURST_ANCHOR_Y = 16f
        private const val BURST_SIZE = 32f
        private const val SURGE_SIZE = 32f
        private const val SURGE_AHEAD = 4f
        private const val SPLASH_WIDTH = 64f
        private const val GUST_WIDTH = 80f
        private const val GUST_UNDER_SURFACE = 1f
        private const val WAKE_WIDTH = 32f
        private const val WAKE_BEHIND = 5f
        private const val TAIL_TIP_X = 47f
        private const val BUBBLES_WIDTH = 64f
        private const val BUBBLES_HEIGHT = 32f
        private const val BUBBLES_SURFACE_ROW = 11f
        private const val SURFACE_EFFECT_DEPTH = 10f
        private const val BULGE_WIDTH = 40f
        private const val BULGE_HEIGHT = 16f
        private const val BULGE_AHEAD = 4f
        private const val STREAKS_WIDTH = 40f
        private const val STREAKS_HEIGHT = 24f
        private const val STREAKS_TOP_ROW = 10f
        private const val EFFECT_FRAME_DUR = 0.1f
        private const val FRAME_ART_WIDTH = 48f
        private const val FRAME_ART_HEIGHT = 32f

        private val mainAnimations = ObjectMap<String, AnimationSpec>()
        private val regions = ObjectMap<String, TextureRegion>()
        private val glowFrames = ObjectMap<String, Array<TextureRegion>>()
        private val leapFrames = Array<TextureRegion>()
        private val STATE_KEYS = GatorState.entries.map { it.name.lowercase() }.toTypedArray()
        private val GLOW_KEYS = arrayOf("submerge", "dive", "swim", "bite", "leap")
        private val EXTRA_REGION_KEYS =
            arrayOf("leap", "overhead_zzz", "overhead_alert", "overhead_stars", "swim_bulge", "swim_streaks")

        private class AnimationSpec(val rows: Int, val durations: Array<Float>, val loop: Boolean)

        private fun spec(vararg durations: Float, loop: Boolean) =
            AnimationSpec(durations.size, Array<Float>().also { array -> durations.forEach { array.add(it) } }, loop)

        init {
            mainAnimations.put("sleep", spec(0.8f, 0.6f, loop = true))
            mainAnimations.put("lurk_sleep", spec(0.8f, 0.6f, loop = true))
            mainAnimations.put("startle", spec(0.1f, 0.3f, 0.2f, loop = false))
            mainAnimations.put("crawl", spec(0.1f, 0.1f, 0.1f, 0.1f, 0.1f, 0.1f, loop = true))
            mainAnimations.put("open_jaws", spec(0.1f, 0.3f, loop = false))
            mainAnimations.put("snap", spec(0.075f, 0.075f, loop = false))
            mainAnimations.put("recover", spec(0.25f, 0.25f, loop = false))
            mainAnimations.put("curl", spec(0.125f, 0.125f, 0.125f, 0.125f, loop = false))
            mainAnimations.put("spin", spec(0.05f, 0.05f, 0.05f, 0.05f, loop = true))
            mainAnimations.put("dizzy", spec(0.15f, 0.15f, loop = true))
            mainAnimations.put("lurk", spec(0.2f, 0.2f, loop = true))
            mainAnimations.put("dive", spec(0.1f, 0.1f, 0.1f, 0.1f, loop = false))
            mainAnimations.put("swim", spec(0.1f, 0.1f, 0.1f, 0.1f, 0.1f, 0.1f, loop = true))
            mainAnimations.put("bite", spec(0.05f, 0.15f, 0.15f, 0.25f, loop = false))
            mainAnimations.put("submerge", spec(0.25f, 0.25f, loop = false))
            mainAnimations.put("climb_out", spec(1f, loop = false))
            mainAnimations.put("frozen", spec(1f, loop = false))
            mainAnimations.put("frozen_dizzy", spec(1f, loop = false))
            mainAnimations.put("frozen_sleep", spec(1f, loop = false))
            mainAnimations.put("frozen_lurk", spec(1f, loop = false))

            val frame = TRANSITION_FRAME_DUR
            mainAnimations.put("dizzy_in", spec(frame, frame, frame, loop = false))
            mainAnimations.put("dizzy_out", spec(frame, frame, frame, frame, loop = false))
            mainAnimations.put("spin_turn", spec(0.12f, 0.14f, 0.14f, 0.1f, loop = false))
            mainAnimations.put("spin_stop", spec(0.1f, 0.1f, 0.13f, loop = false))
            mainAnimations.put("spin_bump", spec(0.05f, 0.05f, loop = false))
            mainAnimations.put("turn", spec(frame, frame, loop = false))
            mainAnimations.put("lurk_turn", spec(frame, frame, loop = false))
            mainAnimations.put("uncurl_mud", spec(frame, frame, frame, loop = false))
            mainAnimations.put("climb_start", spec(frame, frame, loop = false))
            mainAnimations.put("land", spec(frame, frame, loop = false))
            mainAnimations.put("mud_in", spec(frame, 0.07f, loop = false))
        }
    }

    enum class GatorState {
        SLEEP, LURK_SLEEP, STARTLE, CRAWL, OPEN_JAWS, SNAP, RECOVER, CURL, SPIN, DIZZY, LURK, DIVE, SWIM, BITE,
        SUBMERGE, LEAP, CLIMB_OUT, JUMP_CROUCH, JUMP
    }

    override lateinit var facing: Facing

    override var frozen: Boolean
        get() = freezeHandler.isFrozen()
        set(value) {
            freezeHandler.setFrozen(value)
        }

    /** True in each state whose hit does the attack damage of `PlayerDamageNegotiator`, not the body damage. */
    val attacking: Boolean
        get() = when (state) {
            GatorState.SNAP, GatorState.LEAP, GatorState.SPIN -> true
            GatorState.BITE -> stateTimer.time < BITE_JAW_DUR
            else -> false
        }

    /** True while a `LilyPad` bounces it: only the wheel keeps the bounce. */
    val spinning: Boolean
        get() = state == GatorState.SPIN

    private val freezeHandler = FreezableEntityHandler(
        entity = this,
        onJustFinished = { if (state == GatorState.CURL || state == GatorState.SPIN) endSpin() }
    )

    private var state = GatorState.SLEEP
    private val stateTimer = Timer()
    private val cooldownTimer = Timer()
    private val wakeArea = GameCircle()
    private var wakeRadius = WAKE_RADIUS

    private var mud: Mud? = null
    private var lastMud: Mud? = null
    private var ridingLog = false
    private var hopping = false

    private var spinDirection = Facing.LEFT
    private var spinBouncesLeft = 0
    private var spinTurnsLeft = 0
    private var spinTurning = false
    private var spinStopping = false
    private val shieldGraceTimer = Timer(SHIELD_GRACE_DUR)
    private val rushTimer = Timer(RUSH_MAX_DUR)
    private val rushCooldownTimer = Timer(RUSH_COOLDOWN)
    private var rushing = false
    private var rushedIntoSnap = false

    private var dizzyOutStarted = false
    private var dizzyOutFlipped = false

    private val biteDirection = Vector2()
    private var biteBurstSpawned = false
    private var diveEffectsSpawned = false

    private var snapStartX = 0f

    private var leapTargetX = 0f
    private var leapSpeedX = 0f
    private var leapLeftMud = false
    private var leapJawsClosed = false

    private var climbDirection = Facing.LEFT

    private val jumpCheckTimer = Timer(JUMP_CHECK_DELAY)
    private lateinit var groundProbe: GroundProbe
    private lateinit var jumpPlanner: JumpPlanner
    private val jumpPlan = JumpPlan()
    private val planStart = GameRectangle()
    private val planTarget = GameRectangle()
    private val playerBounds = GameRectangle()
    private val footProbe = GameRectangle()
    private var crouchedForStepJump = false
    private var jumpLeftGround = false
    private val stepGoal: (GameRectangle) -> Boolean = { landing ->
        landing.getY() - planStart.getY() >= STEP_MIN_RISE * ConstVals.PPM &&
            (landing.getX() - planStart.getX()) * facing.value > 0f && landsOnBothFeet(landing)
    }
    private val platformGoal: (GameRectangle) -> Boolean = { landing ->
        landing.getY() - planStart.getY() >= PLATFORM_MIN_RISE * ConstVals.PPM &&
            abs(centerX(landing) - centerX(planTarget)) < abs(centerX(planStart) - centerX(planTarget)) &&
            landsOnBothFeet(landing)
    }
    private var lastWakeTile = Int.MIN_VALUE

    private var pinTop = Float.NaN
    private var pinRate = 0f
    private var kinematic = false

    private var leftFootSeesFloor = false
    private var rightFootSeesFloor = false

    private val animations = ObjectMap<String, Animation>()
    private var transitionKey: String? = null
    private var lastFacing = Facing.LEFT
    private lateinit var riseAnimation: Animation
    private lateinit var zzzAnimation: Animation
    private lateinit var starsAnimation: Animation
    private lateinit var bulgeAnimation: Animation
    private lateinit var streaksAnimation: Animation

    private val mainSprite = GameSprite()
    private val glowSprite = MudGlowSprite()
    private val overheadSprite = GameSprite()
    private val bulgeSprite = GameSprite(surfaceDecorPriority())
    private val streaksSprite = GameSprite(surfaceDecorPriority())

    private val bankProbe = GameRectangle()
    private val blockBounds = GameRectangle()

    private lateinit var bodyFixture: Fixture
    private lateinit var damagerFixture: Fixture
    private lateinit var damageableFixture: Fixture
    private lateinit var shieldFixture: Fixture
    private lateinit var jawFixture: Fixture
    private lateinit var feetFixture: Fixture
    private lateinit var leftSideFixture: Fixture
    private lateinit var rightSideFixture: Fixture
    private lateinit var leftFootFixture: Fixture
    private lateinit var rightFootFixture: Fixture
    private lateinit var waterListenerFixture: Fixture

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.ENEMIES_1.source)
            for (key in mainAnimations.keys()) regions.put(key, atlas.findRegion("$TAG/$key"))
            for (key in EXTRA_REGION_KEYS) regions.put(key, atlas.findRegion("$TAG/$key"))
            for (key in GLOW_KEYS) {
                val region = atlas.findRegion("$TAG/${key}_glow")
                glowFrames.put(key, region.splitAndFlatten(region.regionHeight / FRAME_ART_HEIGHT.toInt(), 1, Array()))
            }
            regions["leap"].splitAndFlatten(3, 1, leapFrames)
        }
        FallingPiece.load(services, DEBRIS, TextureAsset.ENEMIES_1)
        super.init()
        for (entry in mainAnimations) {
            val spec = entry.value
            animations.put(entry.key, Animation(regions[entry.key], spec.rows, 1, Array(spec.durations), spec.loop))
        }
        riseAnimation = Animation(
            animation = animations["dive"],
            reverse = true
        )
        zzzAnimation = Animation(regions["overhead_zzz"], 3, 1, 0.3f, true)
        starsAnimation = Animation(regions["overhead_stars"], 2, 1, 0.15f, true)
        bulgeAnimation = Animation(regions["swim_bulge"], 4, 1, EFFECT_FRAME_DUR, true)
        streaksAnimation = Animation(regions["swim_streaks"], 4, 1, EFFECT_FRAME_DUR, true)
        damageOverrides.put(
            Bullet::class,
            dmgNeg { if (state == GatorState.DIZZY) BELLY_BULLET_DAMAGE else BULLET_DAMAGE }
        )
        groundProbe = GroundProbe(
            owner = this,
            levelState = services.levelState
        )
        jumpPlanner = JumpPlanner(
            owner = this,
            probe = groundProbe,
            gravity = GRAVITY,
            maxSpeedForward = NO_SPEED_CLAMP,
            maxSpeedUp = NO_SPEED_CLAMP,
            maxFlightTime = MAX_JUMP_DUR,
            fixedStep = { services.settings.performance.fixedStep }
        )
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        body.setSize(BODY_WIDTH * ConstVals.PPM, BODY_HEIGHT * ConstVals.PPM)
        val bounds = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!
        body.setBottomCenterToPoint(bounds.getX() + bounds.getWidth() / 2f, bounds.getY())
        body.physics.velocity.setZero()
        shieldGraceTimer.setToEnd()
        rushCooldownTimer.setToEnd()
        rushing = false
        rushedIntoSnap = false
        jumpCheckTimer.reset()
        crouchedForStepJump = false

        val rawFacing = spawnProps.get(ConstKeys.FACING, String::class)
        facing = if (rawFacing != null) Facing.valueOf(rawFacing.uppercase())
        else FacingUtils.getPreferredFacingFor(this)
        lastFacing = facing
        wakeRadius = spawnProps.getOrDefault(WAKE_RADIUS_KEY, WAKE_RADIUS, Float::class)

        mud = null
        lastMud = null
        ridingLog = false
        hopping = false
        pinTop = Float.NaN
        kinematic = false
        lastWakeTile = Int.MIN_VALUE
        cooldownTimer.setToEnd()

        val asleep = spawnProps.getOrDefault(ASLEEP_KEY, true, Boolean::class)
        changeState(if (asleep) GatorState.SLEEP else GatorState.CRAWL)

        frozen = false
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        frozen = false
        mud = null
        lastMud = null
    }

    override fun disintegrate(disintegrationProps: Properties?) {
        explode(
            props(
                ConstKeys.OWNER pairTo this,
                ConstKeys.POSITION pairTo body.getCenter(),
                ConstKeys.DAMAGER pairTo false
            )
        )
        FallingPiece.throwDebris(DEBRIS, body.getCenter(), services.random)
    }

    override fun canBeDamagedBy(damager: IDamagerEntity) =
        super.canBeDamagedBy(damager) && !isShielded() && shieldGraceTimer.isFinished()

    override fun takeDamageFrom(damager: IDamagerEntity): Boolean {
        val damaged = super.takeDamageFrom(damager)
        if (damaged && isAsleep()) changeState(GatorState.STARTLE)
        return damaged
    }

    override fun collectDeathEffects(out: ObjectSet<EnemyDeathEffect>) {
        super.collectDeathEffects(out)
        if (mud != null) out.remove(EnemyDeathEffect.DROP_ITEM)
    }

    private fun surfaceDecorPriority() = DrawingPriority(
        section = DrawingSection.PLAYGROUND,
        value = Mud.SURFACE_DECOR_PRIORITY
    )

    private fun isAsleep() = state == GatorState.SLEEP || state == GatorState.LURK_SLEEP

    private fun isShielded() = state == GatorState.CURL || state == GatorState.SPIN

    private fun changeState(next: GatorState) {
        GameLogger.debug(TAG, "changeState(): $state -> $next")
        val previous = state
        if (rushing && next != GatorState.CRAWL) stopRush()
        if (next != GatorState.OPEN_JAWS) rushedIntoSnap = false
        state = next
        stateTimer.resetDuration(durationOf(next))
        animations[animationKeyOf(next)]?.reset()
        riseAnimation.reset()
        transitionKey = null

        when (next) {
            GatorState.STARTLE -> if (mud == null && body.isSensing(BodySense.FEET_ON_GROUND)) {
                body.physics.velocity.y = STARTLE_HOP * ConstVals.PPM
                requestToPlaySound(SoundAsset.GATOR_HOP_SOUND, false)
            }
            GatorState.CURL -> {
                spinBouncesLeft = if (services.gameState.hardMode) SPIN_BOUNCES_HARD else SPIN_BOUNCES
                spinTurnsLeft = if (services.gameState.hardMode) SPIN_TURNS_HARD else SPIN_TURNS
                if (!services.gameState.hardMode) spinDirection = facingTowardPlayer()
                requestToPlaySound(SoundAsset.REV_SOUND, false)
            }
            GatorState.SPIN -> {
                if (services.gameState.hardMode) spinDirection = facingTowardPlayer()
                facing = spinDirection
                hopping = false
                spinTurning = false
                spinStopping = false
            }
            GatorState.SNAP -> {
                snapStartX = body.getX()
                requestToPlaySound(SoundAsset.GATOR_CHOMP_SOUND, false)
            }
            GatorState.RECOVER -> body.physics.velocity.x = 0f
            GatorState.DIVE -> {
                diveEffectsSpawned = false
                requestToPlaySound(SoundAsset.BLOOPITY_SOUND, false)
            }
            GatorState.BITE -> {
                biteDirection.set(targetPlayer.body.getCenter()).sub(snoutX(), body.getCenter().y).nor()
                biteBurstSpawned = false
            }
            GatorState.SUBMERGE -> {
                leapTargetX = targetPlayer.body.getCenter().x
                requestToPlaySound(SoundAsset.BLOOPITY_SOUND, false)
                spawnSubmergeBubbles()
            }
            GatorState.DIZZY -> {
                dizzyOutStarted = false
                dizzyOutFlipped = false
                startTransition("dizzy_in")
            }
            GatorState.CRAWL ->
                if (previous == GatorState.CLIMB_OUT || previous == GatorState.LEAP || previous == GatorState.JUMP)
                    startTransition("land")
            GatorState.LURK -> when (previous) {
                GatorState.SPIN -> startTransition("uncurl_mud")
                GatorState.CRAWL, GatorState.OPEN_JAWS, GatorState.SNAP, GatorState.RECOVER, GatorState.CLIMB_OUT,
                GatorState.JUMP_CROUCH, GatorState.JUMP -> startTransition("mud_in")
                else -> {}
            }
            GatorState.LEAP -> startLeap()
            GatorState.CLIMB_OUT -> {
                climbDirection = facing
                pinTop = Float.NaN
                body.physics.velocity.y = CLIMB_HOP * ConstVals.PPM
                startTransition("climb_start")
            }
            GatorState.LURK_SLEEP -> ridingLog = isOnSinkingLog()
            GatorState.JUMP_CROUCH -> body.physics.velocity.x = 0f
            GatorState.JUMP -> {
                jumpLeftGround = false
                body.physics.velocity.set(jumpPlan.worldVelocity)
                requestToPlaySound(SoundAsset.GATOR_HOP_SOUND, false)
                startTransition("climb_start")
            }
            else -> {}
        }
    }

    private fun durationOf(next: GatorState) = when (next) {
        GatorState.STARTLE -> STARTLE_DUR
        GatorState.CRAWL -> CRAWL_DUR
        GatorState.OPEN_JAWS -> if (rushedIntoSnap) RUSH_OPEN_JAWS_DUR else OPEN_JAWS_DUR
        GatorState.SNAP -> SNAP_MAX_DUR
        GatorState.RECOVER -> RECOVER_DUR
        GatorState.CURL -> CURL_DUR
        GatorState.SPIN -> SPIN_MAX_DUR
        GatorState.DIZZY -> if (services.gameState.hardMode) DIZZY_DUR_HARD else DIZZY_DUR
        GatorState.DIVE -> DIVE_DUR
        GatorState.SWIM -> SWIM_MAX_DUR
        GatorState.BITE -> BITE_DUR
        GatorState.SUBMERGE -> SUBMERGE_DUR
        GatorState.JUMP_CROUCH -> JUMP_CROUCH_DUR
        GatorState.JUMP -> MAX_JUMP_DUR
        else -> 0f
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta -> updateGator(delta) }
    }

    private fun updateGator(delta: Float) {
        freezeHandler.update(delta)
        refreshMud()

        if (frozen) {
            body.physics.velocity.x = 0f
            kinematic = false
            pinTop = if (mud != null) body.getMaxY() else Float.NaN
            pinRate = 0f
            return
        }

        updateAnimations(delta)
        cooldownTimer.update(delta)
        shieldGraceTimer.update(delta)
        rushCooldownTimer.update(delta)
        if (rushing) rushTimer.update(delta)
        stateTimer.update(delta)
        kinematic = false
        pinTop = Float.NaN

        when (state) {
            GatorState.SLEEP -> {
                body.physics.velocity.x = 0f
                if (mud != null) changeState(GatorState.LURK_SLEEP)
                else if (isWakeTriggered()) changeState(GatorState.STARTLE)
            }
            GatorState.LURK_SLEEP -> {
                body.physics.velocity.x = 0f
                if (!ridingLog) pin(surfaceTop(), RISE_RATE)
                if (isWakeTriggered()) changeState(GatorState.STARTLE)
            }
            GatorState.STARTLE -> {
                if (mud != null) {
                    body.physics.velocity.x = 0f
                    pin(surfaceTop(), RISE_RATE)
                } else body.physics.velocity.x = 0f
                if (stateTimer.isFinished()) {
                    FacingUtils.setFacingOf(this)
                    changeState(if (mud != null) GatorState.LURK else GatorState.CRAWL)
                }
            }
            GatorState.CRAWL -> updateCrawl(delta)
            GatorState.OPEN_JAWS -> updateLandPause(GatorState.SNAP)
            GatorState.SNAP -> updateSnap(delta)
            GatorState.RECOVER -> {
                body.physics.velocity.x = 0f
                if (mud != null) changeState(GatorState.LURK)
                else if (stateTimer.isFinished()) {
                    FacingUtils.setFacingOf(this)
                    val curls = services.gameState.hardMode && playerDistanceX() >= SPIN_MIN_DX * ConstVals.PPM &&
                        body.isSensing(BodySense.FEET_ON_GROUND) && isPlayerInWheelBand()
                    changeState(if (curls) GatorState.CURL else GatorState.CRAWL)
                }
            }
            GatorState.CURL -> {
                body.physics.velocity.x = 0f
                if (mud != null) pin(surfaceTop(), TORPEDO_PIN_RATE)
                if (stateTimer.isFinished()) changeState(GatorState.SPIN)
            }
            GatorState.SPIN -> updateSpin(delta)
            GatorState.DIZZY -> {
                body.physics.velocity.x = 0f
                if (mud != null) changeState(GatorState.LURK)
                else if (stateTimer.isFinished()) {
                    FacingUtils.setFacingOf(this)
                    changeState(GatorState.CRAWL)
                } else updateDizzyOut()
            }
            GatorState.LURK -> updateLurk()
            GatorState.DIVE -> updateDive()
            GatorState.SWIM -> updateSwim()
            GatorState.BITE -> updateBite()
            GatorState.SUBMERGE -> {
                body.physics.velocity.x = 0f
                if (mud == null) changeState(GatorState.CRAWL)
                else {
                    pin(surfaceY() - SUBMERGE_TOP_UNDER_SURFACE * ConstVals.PPM, SUBMERGE_RATE)
                    if (stateTimer.isFinished()) changeState(GatorState.LEAP)
                }
            }
            GatorState.LEAP -> updateLeap()
            GatorState.CLIMB_OUT -> {
                body.physics.velocity.x = climbDirection.value * CLIMB_SPEED_X * ConstVals.PPM
                if (body.isSensing(BodySense.FEET_ON_GROUND) && body.physics.velocity.y <= 0f)
                    changeState(GatorState.CRAWL)
                else if (mud != null && body.physics.velocity.y < 0f) changeState(GatorState.LURK)
            }
            GatorState.JUMP_CROUCH -> updateJumpCrouch()
            GatorState.JUMP -> updateJump()
        }
        updateTurnTransition()
    }

    private fun startTransition(key: String) {
        animations[key].setIndex(0)
        transitionKey = key
    }

    private fun updateDizzyOut() {
        val timeLeft = stateTimer.duration - stateTimer.time
        if (!dizzyOutStarted && timeLeft <= DIZZY_OUT_DUR) {
            dizzyOutStarted = true
            startTransition("dizzy_out")
        }
        if (!dizzyOutFlipped && timeLeft <= DIZZY_OUT_FLIP_TIME_LEFT) {
            dizzyOutFlipped = true
            FacingUtils.setFacingOf(this)
        }
    }

    private fun updateTurnTransition() {
        if (facing == lastFacing) return
        lastFacing = facing
        val key = transitionKey
        if (key == "land" || key == "mud_in" || key == "uncurl_mud") return
        when (state) {
            GatorState.CRAWL -> startTransition("turn")
            GatorState.LURK -> startTransition("lurk_turn")
            else -> {}
        }
    }

    private fun updateLandPause(next: GatorState) {
        body.physics.velocity.x = 0f
        if (mud != null) changeState(GatorState.LURK) else if (stateTimer.isFinished()) changeState(next)
    }

    private fun updateCrawl(delta: Float) {
        if (mud != null) {
            changeState(GatorState.LURK)
            return
        }
        val speed = if (services.gameState.hardMode) CRAWL_SPEED_HARD else CRAWL_SPEED
        val onGround = body.isSensing(BodySense.FEET_ON_GROUND)
        jumpCheckTimer.update(delta)
        val towardScreen = towardScreen()
        if (towardScreen != null) {
            facing = towardScreen
            if (onGround && planStepJump()) {
                crouchForJump(stepJump = true)
                return
            }
            val blocked = isTouchingWall(facing) || onGround && !footSeesFloor(facing)
            body.physics.velocity.x = if (blocked) 0f else facing.value * speed * ConstVals.PPM
            if (isPlayerInSnapBox()) changeState(GatorState.OPEN_JAWS)
            return
        }
        if (onGround && jumpCheckTimer.isFinished()) {
            jumpCheckTimer.reset()
            if (planPlatformJump(targetPlayer.body.getBounds(playerBounds))) {
                crouchForJump(stepJump = false)
                return
            }
        }
        if (rushing && (rushTimer.isFinished() || !isPlayerAhead() || !onGround)) stopRush()
        if (!rushing && onGround && rushCooldownTimer.isFinished() && isPlayerInRushRange()) {
            rushing = true
            rushTimer.reset()
            requestToPlaySound(SoundAsset.REV_SOUND, false)
        }
        val rushSpeed = if (services.gameState.hardMode) RUSH_SPEED_HARD else RUSH_SPEED
        body.physics.velocity.x = facing.value * (if (rushing) rushSpeed else speed) * ConstVals.PPM

        when {
            isPlayerInSnapBox() -> {
                rushedIntoSnap = rushing
                changeState(GatorState.OPEN_JAWS)
            }
            onGround && isPlayerAhead() && planStepJump() -> crouchForJump(stepJump = true)
            isTouchingWall(facing) || onGround && !footSeesFloor(facing) -> {
                stopRush()
                facing = opposite(facing)
            }
            stateTimer.isFinished() -> {
                if (onGround && playerDistanceX() >= SPIN_MIN_DX * ConstVals.PPM && isPlayerInWheelBand())
                    changeState(GatorState.CURL)
                else {
                    FacingUtils.setFacingOf(this)
                    stateTimer.reset()
                }
            }
        }
    }

    private fun crouchForJump(stepJump: Boolean) {
        crouchedForStepJump = stepJump
        changeState(GatorState.JUMP_CROUCH)
    }

    private fun updateJumpCrouch() {
        body.physics.velocity.x = 0f
        if (mud != null) {
            changeState(GatorState.LURK)
            return
        }
        if (!body.isSensing(BodySense.FEET_ON_GROUND)) {
            changeState(GatorState.CRAWL)
            return
        }
        if (!stateTimer.isFinished()) return
        val planned = if (crouchedForStepJump) planStepJump()
        else planPlatformJump(targetPlayer.body.getBounds(playerBounds))
        changeState(if (planned) GatorState.JUMP else GatorState.CRAWL)
    }

    private fun updateJump() {
        if (mud != null) {
            changeState(GatorState.LURK)
            return
        }
        body.physics.velocity.x = jumpPlan.worldVelocity.x
        val onGround = body.isSensing(BodySense.FEET_ON_GROUND)
        if (!onGround) jumpLeftGround = true
        if ((jumpLeftGround && onGround && body.physics.velocity.y <= 0f) || stateTimer.isFinished()) {
            FacingUtils.setFacingOf(this)
            changeState(GatorState.CRAWL)
        }
    }

    private fun planStepJump(): Boolean {
        val ahead = groundProbe.checkAhead(
            facing = facing,
            direction = Direction.UP,
            lead = STEP_LOOKAHEAD * ConstVals.PPM,
            maxDrop = 0f
        )
        if (ahead != GroundAhead.WALL) return false
        body.getBounds(planStart)
        return jumpPlanner.plan(
            facing = facing,
            direction = Direction.UP,
            candidates = STEP_JUMPS,
            goal = stepGoal,
            out = jumpPlan
        )
    }

    private fun planPlatformJump(target: GameRectangle): Boolean {
        body.getBounds(planStart)
        planTarget.set(target)
        if (target.getY() - planStart.getY() < PLAYER_ABOVE_MIN * ConstVals.PPM) return false
        if (abs(centerX(target) - centerX(planStart)) > PLAYER_ABOVE_MAX_DX * ConstVals.PPM) return false
        val previousFacing = facing
        facing = if (centerX(target) > centerX(planStart)) Facing.RIGHT else Facing.LEFT
        val planned = jumpPlanner.plan(
            facing = facing,
            direction = Direction.UP,
            candidates = PLATFORM_JUMPS,
            goal = platformGoal,
            out = jumpPlan
        )
        if (!planned) facing = previousFacing
        return planned
    }

    private fun landsOnBothFeet(landing: GameRectangle): Boolean {
        val overhang = LANDING_MAX_OVERHANG * ConstVals.PPM
        val edge = LANDING_EDGE_TOLERANCE * ConstVals.PPM
        return footOnGround(
            x = landing.getX() + edge,
            footY = landing.getY(),
            width = overhang - edge
        ) && footOnGround(
            x = landing.getMaxX() - overhang,
            footY = landing.getY(),
            width = overhang - edge
        )
    }

    private fun footOnGround(x: Float, footY: Float, width: Float): Boolean {
        val floorTolerance = LANDING_FLOOR_TOLERANCE * ConstVals.PPM
        footProbe.set(
            x = x,
            y = footY - floorTolerance,
            width = width,
            height = 2f * floorTolerance
        )
        val surface = groundProbe.findGroundSurface(
            area = footProbe,
            direction = Direction.UP
        )
        return surface != GroundProbe.NO_GROUND
    }

    private fun centerX(rect: GameRectangle) = rect.getX() + rect.getWidth() / 2f

    private fun updateSnap(delta: Float) {
        if (mud != null) {
            changeState(GatorState.LURK)
            return
        }
        val moved = (facing.value * (body.getX() - snapStartX)).coerceAtLeast(0f)
        val left = SNAP_LUNGE * ConstVals.PPM - moved
        if (left <= 0f || stateTimer.isFinished()) {
            changeState(GatorState.RECOVER)
            return
        }
        body.physics.velocity.x = facing.value * minOf(SNAP_SPEED * ConstVals.PPM, left / delta)
    }

    private fun updateSpin(delta: Float) {
        if (hopping && (body.isSensing(BodySense.FEET_ON_GROUND) || body.physics.velocity.y <= 0f)) hopping = false

        val inMud = mud != null && !hopping
        val speed = if (inMud) SPIN_MUD_SPEED else SPIN_SPEED
        if (!inMud && !hopping && !spinTurning && spinTurnsLeft > 0 && isPlayerBehindWheel()) {
            spinTurnsLeft--
            spinTurning = true
            spinDirection = opposite(spinDirection)
            facing = spinDirection
            stateTimer.reset()
            requestToPlaySound(SoundAsset.REV_SOUND, false)
            startTransition("spin_turn")
        }
        if (!inMud && !hopping && !spinTurning && !spinStopping && isWheelLeavingScreen()) {
            spinStopping = true
            startTransition("spin_stop")
        }
        if (spinStopping) {
            val velocityX = body.physics.velocity.x
            val step = SPIN_BRAKE * ConstVals.PPM * delta
            body.physics.velocity.x = if (abs(velocityX) <= step) 0f else velocityX - sign(velocityX) * step
            if (body.physics.velocity.x == 0f) endSpin()
            return
        }
        val targetX = spinDirection.value * speed * ConstVals.PPM
        if (spinTurning && !inMud) {
            val step = SPIN_BRAKE * ConstVals.PPM * delta
            val velocityX = body.physics.velocity.x
            body.physics.velocity.x = if (abs(targetX - velocityX) <= step) targetX
            else velocityX + sign(targetX - velocityX) * step
            if (body.physics.velocity.x == targetX) spinTurning = false
        } else {
            spinTurning = false
            body.physics.velocity.x = targetX
        }
        if (inMud) pin(surfaceTop(), TORPEDO_PIN_RATE)

        if (!hopping && isTouchingWall(spinDirection)) {
            when {
                inMud && isLowBank(spinDirection) -> {
                    pinTop = Float.NaN
                    body.physics.velocity.y = BANK_HOP * ConstVals.PPM
                    hopping = true
                }
                spinBouncesLeft > 0 -> {
                    spinBouncesLeft--
                    spinTurning = false
                    spinDirection = opposite(spinDirection)
                    facing = spinDirection
                    body.physics.velocity.x = -body.physics.velocity.x
                    if (!inMud) body.physics.velocity.y = SPIN_BOUNCE_HOP * ConstVals.PPM
                    requestToPlaySound(SoundAsset.SMB3_BUMP_SOUND, false)
                    startTransition("spin_bump")
                }
                else -> {
                    endSpin()
                    return
                }
            }
        }

        if (stateTimer.isFinished()) endSpin()
    }

    private fun endSpin() {
        hopping = false
        body.physics.velocity.x = 0f
        changeState(if (mud != null) GatorState.LURK else GatorState.DIZZY)
    }

    private fun updateLurk() {
        val mud = mud
        if (mud == null) {
            changeState(GatorState.CRAWL)
            return
        }
        pin(surfaceTop(), RISE_RATE)

        if (cooldownTimer.isFinished()) {
            if (isPlayerInLeapBox(mud)) {
                changeState(GatorState.SUBMERGE)
                return
            }
            if (isPlayerInMud(mud)) {
                changeState(GatorState.DIVE)
                return
            }
        }

        val dx = targetPlayer.body.getCenter().x - body.getCenter().x
        if (abs(dx) < LURK_STOP_DX * ConstVals.PPM) {
            body.physics.velocity.x = 0f
            return
        }
        facing = if (dx < 0f) Facing.LEFT else Facing.RIGHT
        body.physics.velocity.x = facing.value * LURK_SPEED * ConstVals.PPM
        if (isTouchingWall(facing)) {
            if (isLowBank(facing)) changeState(GatorState.CLIMB_OUT) else body.physics.velocity.x = 0f
            return
        }
        spawnWakeOnNewTile()
    }

    private fun updateDive() {
        body.physics.velocity.x = 0f
        if (mud == null) {
            changeState(GatorState.CRAWL)
            return
        }
        pin(surfaceY() - DIVE_TOP_UNDER_SURFACE * ConstVals.PPM, DIVE_RATE)
        if (!diveEffectsSpawned && stateTimer.time >= DIVE_EFFECTS_TIME) {
            diveEffectsSpawned = true
            spawnDiveEffects()
        }
        if (stateTimer.isFinished()) changeState(GatorState.SWIM)
    }

    private fun updateSwim() {
        val mud = mud
        if (mud == null) {
            changeState(GatorState.CRAWL)
            return
        }
        if (stateTimer.isFinished() || !isPlayerInMud(mud)) {
            riseToLurk(ATTACK_COOLDOWN)
            return
        }
        if (isPlayerInBiteBox()) {
            changeState(GatorState.BITE)
            return
        }

        kinematic = true
        val playerCenter = targetPlayer.body.getCenter()
        val halfHeight = body.getHeight() / 2f
        val minCenterY = mud.body.getY() + halfHeight
        val maxCenterY = surfaceY() - DIVE_TOP_UNDER_SURFACE * ConstVals.PPM - halfHeight
        val targetY = playerCenter.y.coerceIn(minCenterY, maxOf(minCenterY, maxCenterY))
        val toTarget = GameObjectPools.fetch(Vector2::class)
            .set(playerCenter.x, targetY)
            .sub(body.getCenter())
        val step = services.settings.performance.fixedStep
        val speed = minOf(SWIM_SPEED * ConstVals.PPM, toTarget.len() / step)
        body.physics.velocity.set(toTarget).setLength(speed)
        if (abs(toTarget.x) > LURK_STOP_DX * ConstVals.PPM) facing = if (toTarget.x < 0f) Facing.LEFT else Facing.RIGHT
        spawnWakeOnNewTile()
    }

    private fun updateBite() {
        if (mud == null) {
            changeState(GatorState.CRAWL)
            return
        }
        kinematic = true
        if (stateTimer.time < BITE_LUNGE_DUR) {
            body.physics.velocity.set(biteDirection).scl(BITE_SPEED * ConstVals.PPM)
            if (body.getMaxY() >= surfaceTop() && body.physics.velocity.y > 0f) body.physics.velocity.y = 0f
            spawnWakeOnNewTile()
        } else body.physics.velocity.setZero()

        if (!biteBurstSpawned && stateTimer.time >= BITE_LUNGE_DUR) {
            biteBurstSpawned = true
            spawnBiteBurst()
            requestToPlaySound(SoundAsset.GATOR_CHOMP_MUD_SOUND, false)
            if (body.getMaxY() >= surfaceY() - BITE_SURGE_MAX_DEPTH * ConstVals.PPM) spawnBiteSurge()
        }
        if (stateTimer.isFinished()) riseToLurk(ATTACK_COOLDOWN)
    }

    private fun riseToLurk(cooldown: Float) {
        cooldownTimer.resetDuration(cooldown)
        body.physics.velocity.setZero()
        changeState(GatorState.LURK)
        spawnWake()
    }

    private fun startLeap() {
        if (services.gameState.hardMode) leapTargetX = targetPlayer.body.getCenter().x
        val surface = surfaceY()
        val feetHeight = (targetPlayer.body.getY() - surface) / ConstVals.PPM
        val height = (feetHeight + LEAP_EXTRA_HEIGHT).coerceIn(LEAP_MIN_HEIGHT, LEAP_MAX_HEIGHT)
        val speedY = sqrt(2f * GRAVITY * height)
        val riseTime = speedY / GRAVITY
        val dx = (leapTargetX - body.getCenter().x) / ConstVals.PPM
        leapSpeedX = (dx / riseTime).coerceIn(-LEAP_MAX_SPEED_X, LEAP_MAX_SPEED_X) * ConstVals.PPM
        pinTop = Float.NaN
        body.physics.velocity.set(leapSpeedX, speedY * ConstVals.PPM)
        if (abs(dx) > LURK_STOP_DX) facing = if (dx < 0f) Facing.LEFT else Facing.RIGHT
        leapLeftMud = false
        leapJawsClosed = false
        requestToPlaySound(SoundAsset.GATOR_LEAP_MUD_SOUND, false)
    }

    private fun updateLeap() {
        if (mud == null) leapLeftMud = true
        body.physics.velocity.x = leapSpeedX
        if (!leapJawsClosed && body.physics.velocity.y <= LEAP_FRAME_SPEED * ConstVals.PPM) {
            leapJawsClosed = true
            spawnBiteBurst()
            requestToPlaySound(SoundAsset.GATOR_CHOMP_SOUND, false)
        }
        when {
            leapLeftMud && mud != null && body.physics.velocity.y < 0f -> {
                cooldownTimer.resetDuration(LEAP_COOLDOWN)
                changeState(GatorState.LURK)
            }
            body.isSensing(BodySense.FEET_ON_GROUND) && body.physics.velocity.y <= 0f -> changeState(GatorState.CRAWL)
        }
    }

    private fun pin(top: Float, rate: Float) {
        pinTop = top
        pinRate = rate
    }

    private fun refreshMud() {
        var found: Mud? = null
        for (water in body.getContactWater()) if (water is Mud) {
            found = water
            break
        }
        mud = found
        if (found != null) lastMud = found
    }

    private fun surfaceY() = (mud ?: lastMud)!!.body.getMaxY()

    private fun surfaceTop() = surfaceY() + PINNED_ABOVE_SURFACE * ConstVals.PPM

    private fun isOnSinkingLog() = body.getFeetBlocks().any { it is SinkingLog }

    private fun skipsLogCollision() = when (state) {
        GatorState.LURK, GatorState.DIVE, GatorState.SWIM, GatorState.BITE, GatorState.SUBMERGE -> true
        GatorState.STARTLE -> mud != null
        GatorState.LURK_SLEEP -> !ridingLog
        GatorState.LEAP -> body.physics.velocity.y > 0f
        else -> false
    }

    private fun isWakeTriggered(): Boolean {
        wakeArea.setRadius(wakeRadius * ConstVals.PPM)
        wakeArea.setCenter(body.getCenter())
        if (players.anyLive { player -> player.body.getBounds().overlaps(wakeArea) }) return true
        return isMegamanShootingAtMe() &&
            targetPlayer.body.getCenter().dst(body.getCenter()) <= NOISE_RANGE * ConstVals.PPM
    }

    private fun facingTowardPlayer() =
        if (targetPlayer.body.getCenter().x < body.getCenter().x) Facing.LEFT else Facing.RIGHT

    private fun opposite(direction: Facing) = if (direction == Facing.LEFT) Facing.RIGHT else Facing.LEFT

    private fun towardScreen(): Facing? {
        val camera = services.gameCamera.getRotatedBounds()
        return when {
            body.getX() < camera.getX() -> Facing.RIGHT
            body.getMaxX() > camera.getMaxX() -> Facing.LEFT
            else -> null
        }
    }

    private fun isWheelLeavingScreen(): Boolean {
        val camera = services.gameCamera.getRotatedBounds()
        val margin = SPIN_SCREEN_MARGIN * ConstVals.PPM
        return if (spinDirection == Facing.LEFT) body.getX() < camera.getX() + margin
        else body.getMaxX() > camera.getMaxX() - margin
    }

    private fun isPlayerBehindWheel() =
        (targetPlayer.body.getCenter().x - body.getCenter().x) * spinDirection.value <
            -SPIN_TURN_BEHIND * ConstVals.PPM

    private fun playerDistanceX() = abs(targetPlayer.body.getCenter().x - body.getCenter().x)

    private fun snoutX() = if (facing == Facing.LEFT) body.getX() else body.getMaxX()

    private fun isPlayerInSnapBox(): Boolean {
        val playerBody = targetPlayer.body
        val snout = snoutX()
        val reach = SNAP_REACH_X * ConstVals.PPM
        val ahead = if (facing == Facing.LEFT) playerBody.getX() < snout && snout - playerBody.getMaxX() <= reach
        else playerBody.getMaxX() > snout && playerBody.getX() - snout <= reach
        val jawTop = body.getMaxY()
        return ahead && playerBody.getY() < jawTop && playerBody.getMaxY() > jawTop - JAW_HEIGHT * ConstVals.PPM
    }

    private fun stopRush() {
        if (!rushing) return
        rushing = false
        rushCooldownTimer.reset()
    }

    private fun isPlayerAhead() = (targetPlayer.body.getCenter().x - body.getCenter().x) * facing.value > 0f

    private fun isPlayerInRushRange(): Boolean {
        val playerBody = targetPlayer.body
        val snout = snoutX()
        val gap = if (facing == Facing.LEFT) snout - playerBody.getMaxX() else playerBody.getX() - snout
        val jawTop = body.getMaxY()
        return gap > SNAP_REACH_X * ConstVals.PPM && gap <= RUSH_RANGE * ConstVals.PPM &&
            playerBody.getY() < jawTop && playerBody.getMaxY() > jawTop - JAW_HEIGHT * ConstVals.PPM
    }

    private fun isPlayerInWheelBand(): Boolean {
        val playerBody = targetPlayer.body
        val bottom = body.getY()
        return playerBody.getY() < bottom + WHEEL_SIZE * ConstVals.PPM && playerBody.getMaxY() > bottom
    }

    private fun isPlayerInMud(mud: Mud) = targetPlayer.body.getContactWater().contains(mud)

    private fun isPlayerInLeapBox(mud: Mud): Boolean {
        if (isPlayerInMud(mud)) return false
        val playerBody = targetPlayer.body
        val gapX = maxOf(playerBody.getX() - body.getMaxX(), body.getX() - playerBody.getMaxX())
        val feetHeight = playerBody.getY() - surfaceY()
        return gapX <= LEAP_REACH_X * ConstVals.PPM &&
            feetHeight >= LEAP_MIN_FEET * ConstVals.PPM && feetHeight <= LEAP_MAX_FEET * ConstVals.PPM &&
            !isPlayerFarOnBank()
    }

    private fun isPlayerFarOnBank(): Boolean {
        val playerBody = targetPlayer.body
        val toRight = playerBody.getCenter().x > body.getCenter().x
        val sign = if (toRight) 1f else -1f
        val near = if (toRight) body.getMaxX() else body.getX()
        val playerNear = if (toRight) playerBody.getX() else playerBody.getMaxX()
        if (sign * (playerNear - near) <= 0f) return false
        val bottom = surfaceY() - BANK_PROBE_DEPTH * ConstVals.PPM
        bankProbe.set(minOf(near, playerNear), bottom, abs(playerNear - near), playerBody.getY() - ART_PIXEL - bottom)
        val blocks = MegaGameEntities.getOfType(EntityType.BLOCK).orderedItems()
        var edgeGap = Float.MAX_VALUE
        for (i in 0 until blocks.size) {
            val block = blocks[i]
            if (block is MudSurface || block is SinkingLog || block !is IBodyEntity) continue
            val bounds = block.body.getBounds(blockBounds)
            if (!bounds.overlaps(bankProbe)) continue
            val edge = if (toRight) bounds.getX() else bounds.getMaxX()
            edgeGap = minOf(edgeGap, (sign * (edge - near)).coerceAtLeast(0f))
        }
        if (edgeGap == Float.MAX_VALUE) return false
        return sign * (playerNear - near) - edgeGap > LEAP_MAX_BANK_GAP * ConstVals.PPM
    }

    private fun isPlayerInBiteBox() =
        targetPlayer.body.getCenter().dst(snoutX(), body.getCenter().y) <= BITE_REACH * ConstVals.PPM

    private fun isTouchingWall(direction: Facing) = body.isSensing(
        if (direction == Facing.LEFT) BodySense.SIDE_TOUCHING_BLOCK_LEFT else BodySense.SIDE_TOUCHING_BLOCK_RIGHT
    )

    private fun footSeesFloor(direction: Facing) =
        if (direction == Facing.LEFT) leftFootSeesFloor else rightFootSeesFloor

    private fun isLowBank(direction: Facing): Boolean {
        val surface = surfaceY()
        val x = if (direction == Facing.LEFT) body.getX() - BANK_PROBE_WIDTH * ConstVals.PPM else body.getMaxX()
        bankProbe.set(
            x,
            surface + BANK_MAX_HEIGHT * ConstVals.PPM + ART_PIXEL,
            BANK_PROBE_WIDTH * ConstVals.PPM,
            SPRITE_HEIGHT * ConstVals.PPM
        )
        if (overlapsSolidBlock()) return false
        bankProbe.set(
            x,
            surface - BANK_PROBE_DEPTH * ConstVals.PPM,
            BANK_PROBE_WIDTH * ConstVals.PPM,
            (BANK_PROBE_DEPTH + BANK_MAX_HEIGHT) * ConstVals.PPM
        )
        return overlapsSolidBlock()
    }

    private fun overlapsSolidBlock(): Boolean {
        val blocks = MegaGameEntities.getOfType(EntityType.BLOCK).orderedItems()
        for (i in 0 until blocks.size) {
            val block = blocks[i]
            if (block is MudSurface || block !is IBodyEntity) continue
            if (block.body.getBounds(blockBounds).overlaps(bankProbe)) return true
        }
        return false
    }

    private fun spriteX() = body.getCenter().x - SPRITE_WIDTH * ConstVals.PPM / 2f

    private fun spawnEffect(kind: GatorMudEffect.Kind, x: Float, y: Float) {
        val position = GameObjectPools.fetch(Vector2::class).set(x, y)
        MegaEntityFactory.fetch(GatorMudEffect::class)!!.spawn(
            props(
                ConstKeys.TYPE pairTo kind,
                ConstKeys.POSITION pairTo position,
                ConstKeys.FACING pairTo facing
            )
        )
    }

    private fun spawnBiteBurst() {
        val frameLeft = spriteX()
        val frameTop = body.getY() + SPRITE_HEIGHT * ConstVals.PPM
        val tipY = frameTop - SNOUT_TIP_Y * ART_PIXEL
        val x = if (facing == Facing.LEFT) frameLeft + (SNOUT_TIP_X - BURST_ANCHOR_X) * ART_PIXEL
        else frameLeft + (FRAME_ART_WIDTH - SNOUT_TIP_X - (BURST_SIZE - BURST_ANCHOR_X)) * ART_PIXEL
        val y = tipY + BURST_ANCHOR_Y * ART_PIXEL - BURST_SIZE * ART_PIXEL
        spawnEffect(GatorMudEffect.Kind.BITE_BURST, x, y)
    }

    private fun spawnBiteSurge() {
        val frameLeft = spriteX()
        val centerX = if (facing == Facing.LEFT) frameLeft - SURGE_AHEAD * ART_PIXEL
        else frameLeft + (FRAME_ART_WIDTH + SURGE_AHEAD) * ART_PIXEL
        spawnEffect(
            GatorMudEffect.Kind.BITE_SURGE,
            centerX - SURGE_SIZE * ART_PIXEL / 2f,
            surfaceY() - SURFACE_EFFECT_DEPTH
        )
    }

    private fun spawnDiveEffects() {
        val centerX = body.getCenter().x
        spawnEffect(
            GatorMudEffect.Kind.DIVE_SPLASH,
            centerX - SPLASH_WIDTH * ART_PIXEL / 2f,
            surfaceY() - SURFACE_EFFECT_DEPTH
        )
        spawnEffect(
            GatorMudEffect.Kind.DIVE_GUST,
            centerX - GUST_WIDTH * ART_PIXEL / 2f,
            surfaceY() - GUST_UNDER_SURFACE * ART_PIXEL
        )
    }

    private fun spawnSubmergeBubbles() = spawnEffect(
        GatorMudEffect.Kind.SUBMERGE_BUBBLES,
        body.getCenter().x - BUBBLES_WIDTH * ART_PIXEL / 2f,
        surfaceY() + BUBBLES_SURFACE_ROW * ART_PIXEL - BUBBLES_HEIGHT * ART_PIXEL
    )

    private fun tailTipX() = if (facing == Facing.LEFT) spriteX() + TAIL_TIP_X * ART_PIXEL
    else spriteX() + (FRAME_ART_WIDTH - TAIL_TIP_X) * ART_PIXEL

    private fun spawnWakeOnNewTile() {
        val tile = floor(tailTipX() / ConstVals.PPM).toInt()
        if (tile == lastWakeTile) return
        lastWakeTile = tile
        spawnWake()
    }

    private fun spawnWake() {
        val behind = if (facing == Facing.LEFT) WAKE_BEHIND * ART_PIXEL else -WAKE_BEHIND * ART_PIXEL
        spawnEffect(
            GatorMudEffect.Kind.SWIM_WAKE,
            tailTipX() + behind - WAKE_WIDTH * ART_PIXEL / 2f,
            surfaceY() - SURFACE_EFFECT_DEPTH
        )
    }

    private fun isRising() = state == GatorState.LURK && !pinTop.isNaN() && body.getMaxY() < pinTop - ART_PIXEL

    private fun currentAnimation(): Animation? {
        val transition = transitionKey
        return when {
            frozen -> animations[frozenKey()]
            transition != null -> animations[transition]
            isRising() -> riseAnimation
            state == GatorState.LEAP -> null
            else -> animations[animationKeyOf(state)]
        }
    }

    private fun animationKeyOf(state: GatorState) = when (state) {
        GatorState.JUMP_CROUCH -> "land"
        GatorState.JUMP -> "climb_out"
        else -> STATE_KEYS[state.ordinal]
    }

    private fun frozenKey() = when (state) {
        GatorState.DIZZY -> "frozen_dizzy"
        GatorState.SLEEP -> "frozen_sleep"
        GatorState.LURK_SLEEP, GatorState.LURK, GatorState.DIVE, GatorState.SWIM, GatorState.BITE,
        GatorState.SUBMERGE -> "frozen_lurk"
        GatorState.STARTLE -> if (mud != null) "frozen_lurk" else "frozen"
        else -> "frozen"
    }

    private fun leapFrameIndex(): Int {
        val speedY = body.physics.velocity.y
        return when {
            speedY > LEAP_FRAME_SPEED * ConstVals.PPM -> 0
            speedY >= -LEAP_FRAME_SPEED * ConstVals.PPM -> 1
            else -> 2
        }
    }

    private fun updateAnimations(delta: Float) {
        val rushScale = if (rushing && state == GatorState.CRAWL && transitionKey == null) RUSH_ANIMATION_SCALE else 1f
        currentAnimation()?.update(delta * rushScale)
        val transition = transitionKey
        if (transition != null && transition != "spin_stop" && animations[transition].isFinished()) transitionKey = null
        when (state) {
            GatorState.SLEEP, GatorState.LURK_SLEEP -> zzzAnimation.update(delta)
            GatorState.DIZZY -> starsAnimation.update(delta)
            GatorState.SWIM, GatorState.BITE -> {
                bulgeAnimation.update(delta)
                streaksAnimation.update(delta)
            }
            else -> {}
        }
    }

    private fun mainRegion(): TextureRegion =
        currentAnimation()?.getCurrentRegion() ?: leapFrames[leapFrameIndex()]

    private fun glowRegion(): TextureRegion? {
        if (frozen || transitionKey != null) return null
        if (isRising()) {
            val frames = glowFrames["dive"]
            return frames[frames.size - 1 - riseAnimation.getIndex()]
        }
        return when (state) {
            GatorState.LEAP -> glowFrames["leap"][leapFrameIndex()]
            GatorState.SUBMERGE, GatorState.DIVE, GatorState.SWIM, GatorState.BITE ->
                glowFrames[STATE_KEYS[state.ordinal]][animations[STATE_KEYS[state.ordinal]].getIndex()]
            else -> null
        }
    }

    override fun defineSpritesComponent(): SpritesComponent {
        val component = SpritesComponent()
        mainSprite.setSize(SPRITE_WIDTH * ConstVals.PPM, SPRITE_HEIGHT * ConstVals.PPM)
        overheadSprite.setSize(OVERHEAD_SIZE * ConstVals.PPM)
        component.sprites.put(TAG, mainSprite)
        component.sprites.put("glow", glowSprite)
        component.sprites.put("overhead", overheadSprite)
        component.sprites.put("swim_bulge", bulgeSprite)
        component.sprites.put("swim_streaks", streaksSprite)
        component.putPreProcess(TAG) { _, _ -> updateMainSprite() }
        component.putPreProcess("glow") { _, _ -> updateGlowSprite() }
        component.putPreProcess("overhead") { _, _ -> updateOverheadSprite() }
        component.putPreProcess("swim_bulge") { _, _ -> updateSwimSprites() }
        return component
    }

    private fun updateMainSprite() {
        mainSprite.setRegion(mainRegion())
        mainSprite.setPosition(spriteX(), body.getY())
        mainSprite.setFlip(facing == Facing.RIGHT, false)
        mainSprite.hidden = damageBlink
    }

    private fun updateGlowSprite() {
        val region = glowRegion()
        val mud = mud ?: lastMud
        glowSprite.hidden = region == null || mud == null || damageBlink
        if (glowSprite.hidden) return
        glowSprite.setRegion(region)
        glowSprite.setBounds(mainSprite.x, mainSprite.y, mainSprite.width, mainSprite.height)
        glowSprite.setFlip(facing == Facing.RIGHT, false)
        val clipY = mud!!.body.getMaxY() - Mud.SILHOUETTE_CLIP_DEPTH
        val cut = floor((clipY - glowSprite.y) / ART_PIXEL) * ART_PIXEL
        glowSprite.clipTop = glowSprite.y + cut
        if (cut <= 0f) glowSprite.hidden = true
    }

    private fun updateOverheadSprite() {
        val region = when {
            frozen -> null
            isAsleep() -> zzzAnimation.getCurrentRegion()
            state == GatorState.STARTLE -> regions["overhead_alert"]
            state == GatorState.DIZZY -> if (areDizzyStarsHidden()) null else starsAnimation.getCurrentRegion()
            else -> null
        }
        overheadSprite.hidden = region == null || damageBlink
        if (region == null) return
        overheadSprite.setRegion(region)
        val centerX = body.getCenter().x + facing.value * OVERHEAD_TOWARD_SNOUT * ConstVals.PPM
        overheadSprite.setPosition(
            centerX - overheadSprite.width / 2f,
            body.getMaxY() + OVERHEAD_ABOVE_BODY * ConstVals.PPM
        )
    }

    private fun areDizzyStarsHidden() = transitionKey == "dizzy_out" && animations["dizzy_out"].getIndex() >= 2

    private fun updateSwimSprites() {
        val shown = !frozen && (state == GatorState.SWIM ||
            state == GatorState.BITE && stateTimer.time < BITE_LUNGE_DUR) && mud != null
        bulgeSprite.hidden = !shown
        streaksSprite.hidden = !shown
        if (!shown) return

        val frameLeft = spriteX()
        val frameRight = frameLeft + SPRITE_WIDTH * ConstVals.PPM
        val frameTop = body.getY() + SPRITE_HEIGHT * ConstVals.PPM
        val facingLeft = facing == Facing.LEFT

        bulgeSprite.setRegion(bulgeAnimation.getCurrentRegion())
        bulgeSprite.setSize(BULGE_WIDTH * ART_PIXEL, BULGE_HEIGHT * ART_PIXEL)
        bulgeSprite.setFlip(!facingLeft, false)
        bulgeSprite.setPosition(
            if (facingLeft) frameLeft - BULGE_AHEAD * ART_PIXEL
            else frameRight + BULGE_AHEAD * ART_PIXEL - bulgeSprite.width,
            surfaceY() - SURFACE_EFFECT_DEPTH
        )

        streaksSprite.setRegion(streaksAnimation.getCurrentRegion())
        streaksSprite.setSize(STREAKS_WIDTH * ART_PIXEL, STREAKS_HEIGHT * ART_PIXEL)
        streaksSprite.setFlip(!facingLeft, false)
        streaksSprite.setPosition(
            if (facingLeft) frameLeft + TAIL_TIP_X * ART_PIXEL
            else frameRight - TAIL_TIP_X * ART_PIXEL - streaksSprite.width,
            frameTop - STREAKS_TOP_ROW * ART_PIXEL - streaksSprite.height
        )
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.DYNAMIC)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        body.setSize(BODY_WIDTH * ConstVals.PPM, BODY_HEIGHT * ConstVals.PPM)

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        bodyFixture = Fixture(body = body, type = FixtureType.BODY, rawShape = GameRectangle())
        bodyFixture.addFixtureLabel(FixtureLabel.NO_PROJECTILE_COLLISION)
        bodyFixture.setReceiver(Receivers.NO_PROJECTILE_COLLISION_EXCEPTION) { _, _ -> !isShielded() }
        body.addFixture(bodyFixture)

        damagerFixture = Fixture(body = body, type = FixtureType.DAMAGER, rawShape = GameRectangle())
        body.addFixture(damagerFixture)

        damageableFixture = Fixture(body = body, type = FixtureType.DAMAGEABLE, rawShape = GameRectangle())
        body.addFixture(damageableFixture)
        debugShapes.add { damageableFixture }

        shieldFixture = Fixture(body = body, type = FixtureType.SHIELD, rawShape = GameRectangle())
        shieldFixture.setReceiver(Receivers.HIT_BY_PROJECTILE) { projectile ->
            if (isShielded() && projectile is ChargedShot && projectile.fullyCharged) {
                shieldGraceTimer.reset()
                endSpin()
            }
        }
        body.addFixture(shieldFixture)
        shieldFixture.drawingColor = Color.BLUE
        debugShapes.add { if (shieldFixture.isActive()) shieldFixture else null }

        jawFixture = Fixture(
            body = body,
            type = FixtureType.DAMAGER,
            rawShape = GameRectangle().setSize(JAW_WIDTH * ConstVals.PPM, JAW_HEIGHT * ConstVals.PPM)
        )
        body.addFixture(jawFixture)
        jawFixture.drawingColor = Color.RED
        debugShapes.add { if (jawFixture.isActive()) jawFixture else null }

        feetFixture = Fixture(body = body, type = FixtureType.FEET, rawShape = GameRectangle())
        body.addFixture(feetFixture)
        feetFixture.drawingColor = Color.GREEN
        debugShapes.add { feetFixture }

        leftSideFixture = Fixture(body = body, type = FixtureType.SIDE, rawShape = GameRectangle())
        leftSideFixture.putProperty(ConstKeys.SIDE, ConstKeys.LEFT)
        body.addFixture(leftSideFixture)
        debugShapes.add { leftSideFixture }

        rightSideFixture = Fixture(body = body, type = FixtureType.SIDE, rawShape = GameRectangle())
        rightSideFixture.putProperty(ConstKeys.SIDE, ConstKeys.RIGHT)
        body.addFixture(rightSideFixture)
        debugShapes.add { rightSideFixture }

        leftFootFixture = defineFootFixture(
            body = body,
            onFloor = { leftFootSeesFloor = true }
        )
        debugShapes.add { leftFootFixture }
        rightFootFixture = defineFootFixture(
            body = body,
            onFloor = { rightFootSeesFloor = true }
        )
        debugShapes.add { rightFootFixture }

        waterListenerFixture = Fixture(body = body, type = FixtureType.WATER_LISTENER, rawShape = GameRectangle())
        body.addFixture(waterListenerFixture)
        waterListenerFixture.drawingColor = Color.CYAN
        debugShapes.add { waterListenerFixture }

        body.addBlockFilter { block, _ -> block is SinkingLog && skipsLogCollision() }

        body.preProcess.put(ConstKeys.GRAVITY, STANDARD_GRAVITY)
        body.preProcess.put(ConstKeys.DEFAULT) {
            leftFootSeesFloor = false
            rightFootSeesFloor = false
            resizeBody()
            placeFixtures()
            applyPin()
        }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    private fun defineFootFixture(body: Body, onFloor: () -> Unit): Fixture {
        val fixture = Fixture(
            body = body,
            type = FixtureType.CONSUMER,
            rawShape = GameRectangle().setSize(0.1f * ConstVals.PPM, LEDGE_PROBE_HEIGHT * ConstVals.PPM)
        )
        fixture.setReceiver(Receivers.FILTER) { other ->
            other.getType() == FixtureType.BLOCK || other.getType() == FixtureType.WATER
        }
        fixture.setReceiver(Receivers.CONSUMER) { processState, _ ->
            if (processState != ProcessState.END) onFloor()
        }
        body.addFixture(fixture)
        return fixture
    }

    private fun resizeBody() {
        val size = if (isShielded()) WHEEL_SIZE else BODY_WIDTH
        val height = if (isShielded()) WHEEL_SIZE else BODY_HEIGHT
        if (body.getWidth() == size * ConstVals.PPM && body.getHeight() == height * ConstVals.PPM) return
        val centerX = body.getX() + body.getWidth() / 2f
        val bottom = body.getY()
        body.setSize(size * ConstVals.PPM, height * ConstVals.PPM)
        body.setBottomCenterToPoint(centerX, bottom)
    }

    private fun placeFixtures() {
        val width = body.getWidth()
        val height = body.getHeight()
        (bodyFixture.rawShape as GameRectangle).setSize(width, height)
        (damagerFixture.rawShape as GameRectangle).setSize(width, height)
        (damageableFixture.rawShape as GameRectangle).setSize(width, height)
        (shieldFixture.rawShape as GameRectangle).setSize(width, height)
        shieldFixture.setActive(isShielded())

        jawFixture.setActive(
            state == GatorState.SNAP || state == GatorState.LEAP ||
                state == GatorState.BITE && stateTimer.time < BITE_JAW_DUR
        )
        jawFixture.offsetFromBodyAttachment.set(
            facing.value * width / 2f,
            height / 2f - JAW_HEIGHT * ConstVals.PPM / 2f
        )

        (feetFixture.rawShape as GameRectangle).setSize(width - 0.25f * ConstVals.PPM, 0.1f * ConstVals.PPM)
        feetFixture.offsetFromBodyAttachment.y = -height / 2f

        (leftSideFixture.rawShape as GameRectangle).setSize(0.1f * ConstVals.PPM, height / 2f)
        leftSideFixture.offsetFromBodyAttachment.x = -width / 2f
        (rightSideFixture.rawShape as GameRectangle).setSize(0.1f * ConstVals.PPM, height / 2f)
        rightSideFixture.offsetFromBodyAttachment.x = width / 2f

        val footY = -height / 2f - LEDGE_PROBE_HEIGHT * ConstVals.PPM / 2f
        leftFootFixture.offsetFromBodyAttachment.set(-width / 2f - LEDGE_PROBE_OFFSET * ConstVals.PPM, footY)
        rightFootFixture.offsetFromBodyAttachment.set(width / 2f + LEDGE_PROBE_OFFSET * ConstVals.PPM, footY)

        (waterListenerFixture.rawShape as GameRectangle).setSize(width, 0.25f * ConstVals.PPM)
        waterListenerFixture.offsetFromBodyAttachment.y = -height / 2f + 0.125f * ConstVals.PPM
    }

    private fun applyPin() {
        val pinned = !pinTop.isNaN()
        body.physics.gravityOn = !pinned && !kinematic
        if (!pinned) return
        val step = services.settings.performance.fixedStep
        val maxSpeed = pinRate * ConstVals.PPM
        body.physics.velocity.y = ((pinTop - body.getMaxY()) / step).coerceIn(-maxSpeed, maxSpeed)
    }

    /** Draws the eye glow only below the silhouette line of the mud, in the colors of its region. */
    private class MudGlowSprite : GameSprite(
        DrawingPriority(
            section = DrawingSection.PLAYGROUND,
            value = GLOW_PRIORITY
        )
    ) {

        private val clipper = FlatSpriteClipper()
        var clipTop = 0f

        override fun draw(drawer: Batch) {
            if (hidden || texture == null) return
            clipper.draw(
                drawer = drawer,
                sprite = this,
                color = Color.WHITE_FLOAT_BITS,
                minX = -Float.MAX_VALUE,
                maxX = Float.MAX_VALUE,
                minY = -Float.MAX_VALUE,
                maxY = clipTop
            )
        }
    }
}
