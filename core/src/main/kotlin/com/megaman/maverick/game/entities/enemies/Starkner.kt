package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.ProcessState
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.extensions.orderedMapOf
import com.maverick.game.engine.common.interfaces.IDirectional
import com.maverick.game.engine.common.interfaces.IFaceable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.shapes.IGameShape2D
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.drawables.sprites.splitAndFlatten
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.direction
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.pathfinding.PathResult
import com.maverick.game.engine.pathfinding.PathfinderParams
import com.maverick.game.engine.pathfinding.PathfindingComponent
import com.maverick.game.engine.players.IPlayer
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.maverick.game.engine.world.body.IBody
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.animations.AnimationDef
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.contracts.AbstractProjectile
import com.megaman.maverick.game.entities.contracts.EnemyDeathEffect
import com.megaman.maverick.game.entities.contracts.IOwnable
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.decorations.BlackHoleTornCopy
import com.megaman.maverick.game.entities.decorations.StarknerMeteorHole
import com.megaman.maverick.game.entities.decorations.StarknerTrailSprite
import com.megaman.maverick.game.entities.enemies.starkner.StarknerBlueTelegraphPose
import com.megaman.maverick.game.entities.enemies.starkner.StarknerHoming
import com.megaman.maverick.game.entities.enemies.starkner.StarknerMeteor
import com.megaman.maverick.game.entities.enemies.starkner.StarknerMove
import com.megaman.maverick.game.entities.enemies.starkner.StarknerOrbit
import com.megaman.maverick.game.entities.enemies.starkner.StarknerRicochet
import com.megaman.maverick.game.entities.enemies.starkner.StarknerSupernova
import com.megaman.maverick.game.entities.enemies.starkner.StarknerSwim
import com.megaman.maverick.game.entities.enemies.starkner.StarknerTurnFrame
import com.megaman.maverick.game.entities.enemies.starkner.StarknerTwinkle
import com.megaman.maverick.game.entities.enemies.starkner.collectStageMoves
import com.megaman.maverick.game.entities.enemies.starkner.parseStarknerMoves
import com.megaman.maverick.game.entities.enemies.starkner.pickNextStarknerMoveIndex
import com.megaman.maverick.game.entities.enemies.starkner.starknerBlueTelegraphLean
import com.megaman.maverick.game.entities.enemies.starkner.starknerBlueTelegraphPose
import com.megaman.maverick.game.entities.enemies.starkner.starknerDirectionIndex
import com.megaman.maverick.game.entities.enemies.starkner.starknerFadeBlinkOn
import com.megaman.maverick.game.entities.enemies.starkner.starknerHeadingDirectionIndex
import com.megaman.maverick.game.entities.enemies.starkner.starknerPanicSpot
import com.megaman.maverick.game.entities.enemies.starkner.starknerRedRingFrame
import com.megaman.maverick.game.entities.enemies.starkner.starknerRedTelegraphFlashing
import com.megaman.maverick.game.entities.enemies.starkner.starknerRedTelegraphVibration
import com.megaman.maverick.game.entities.enemies.starkner.starknerRicochetLaunch
import com.megaman.maverick.game.entities.enemies.starkner.starknerShardDirection
import com.megaman.maverick.game.entities.enemies.starkner.starknerSupernovaAim
import com.megaman.maverick.game.entities.enemies.starkner.starknerTurnFrame
import com.megaman.maverick.game.entities.enemies.starkner.starknerYellowGlintDistance
import com.megaman.maverick.game.entities.enemies.starkner.starknerYellowGlintFrame
import com.megaman.maverick.game.entities.enemies.starkner.starknerYellowTelegraphFlashing
import com.megaman.maverick.game.entities.explosions.Explosion
import com.megaman.maverick.game.entities.explosions.IceBombExplosion
import com.megaman.maverick.game.entities.explosions.MagmaExplosion
import com.megaman.maverick.game.entities.explosions.StarExplosion
import com.megaman.maverick.game.entities.hazards.StarknerGlitter
import com.megaman.maverick.game.entities.invincible
import com.megaman.maverick.game.entities.projectiles.Asteroid
import com.megaman.maverick.game.entities.projectiles.StarknerFlare
import com.megaman.maverick.game.entities.projectiles.StarknerShard
import com.megaman.maverick.game.entities.special.GauntletMaster
import com.megaman.maverick.game.entities.state.mapObjectId
import com.megaman.maverick.game.entities.utils.DynamicBodyHeuristic
import com.megaman.maverick.game.entities.utils.GroundProbe
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.pathfinding.BlockCells
import com.megaman.maverick.game.pathfinding.FlyerPathStrategy
import com.megaman.maverick.game.players.BlackHolePullLookComponent
import com.megaman.maverick.game.players.asPlayer
import com.megaman.maverick.game.players.rootPlayer
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.VelocityAlteration
import com.megaman.maverick.game.utils.VelocityAlterationType
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.utils.extensions.getRotatedBounds
import com.megaman.maverick.game.utils.extensions.toGridCoordinate
import com.megaman.maverick.game.utils.misc.FacingUtils
import com.megaman.maverick.game.utils.misc.NesPixelGrid
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.Receivers
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getCenter
import com.megaman.maverick.game.world.body.getBody
import com.megaman.maverick.game.world.body.getEntity
import com.megaman.maverick.game.world.body.setReceiver
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.reflect.KClass

class Starkner(services: MegaServices) : AbstractEnemy(services, size = Size.SMALL, dmgDuration = DMG_DUR),
    IAnimatedEntity, IFaceable, IDirectional {

    companion object {
        const val TAG = "Starkner"
        private val ALIVE = ObjectSet<Int>()
        internal const val CULL_TIME = 2f
        private const val DMG_DUR = 0.25f
        private const val ROTS_PER_SEC = 4
        private const val TRAIL_SPRITE_DELAY = 0.1f
        private val STATE_DURS = objectMapOf(
            StarknerState.SLEEP pairTo 0.5f,
            StarknerState.BLUE pairTo 1.5f,
            StarknerState.YELLOW pairTo 1f,
            StarknerState.RED pairTo 0.75f,
            StarknerState.BLACKHOLE pairTo BLACKHOLE_DUR
        )
        internal const val BLUE_TELEGRAPH_DUR = 0.6f
        internal const val YELLOW_TELEGRAPH_DUR = 0.6f
        internal const val RED_TELEGRAPH_DUR = 0.8f
        private val TELEGRAPH_DURS = objectMapOf(
            StarknerState.BLUE pairTo BLUE_TELEGRAPH_DUR,
            StarknerState.YELLOW pairTo YELLOW_TELEGRAPH_DUR,
            StarknerState.RED pairTo RED_TELEGRAPH_DUR
        )
        internal const val RECOVER_DUR = 0.3f

        internal const val BLUE_SQUASH_NEAR_END = 0.09f
        internal const val BLUE_SQUASH_END = 0.27f
        internal const val BLUE_REST_END = 0.36f
        internal const val BLUE_FLASH_START = 0.48f
        internal const val BLUE_FLASH_DUR = 4f / 60f
        internal const val BLUE_SQUASH_NEAR_LEAN = -2
        internal const val BLUE_SQUASH_FAR_LEAN = -4
        internal const val BLUE_REST_LEAN = -1
        internal const val BLUE_STRETCH_LEAN = 3

        internal const val YELLOW_GLINT_SPREAD_TIME = 0.33f
        internal const val YELLOW_GLINT_NEAR = 6
        internal const val YELLOW_GLINT_SPREAD = 16
        internal val YELLOW_GLINT_FRAMES = intArrayOf(0, 1, 2, 2, 1, 1, 0, 0)
        internal val YELLOW_BLINK_STARTS = floatArrayOf(0.15f, 0.36f)
        internal const val YELLOW_BLINK_DUR = 0.072f
        private const val GLINT_CELL = 8f
        private const val GLINT_FRAMES = 3
        private const val SHRINK_FRAMES = 4
        private const val TWINKLE_HIDDEN_LEVEL = SHRINK_FRAMES + 1
        private val GLINT_DIAGONALS_X = intArrayOf(1, -1, -1, 1)
        private val GLINT_DIAGONALS_Y = intArrayOf(1, 1, -1, -1)

        internal const val RED_RING_FRAMES = 4
        private const val RED_RING_CELL = 80f
        internal const val RED_VIBRATE = 1
        internal const val RED_VIBRATE_STEP = 2f / 30f
        internal const val RED_FLASH_SLOW_END = 0.32f
        internal const val RED_FLASH_FAST_END = 0.56f
        internal const val RED_FLASH_SLOW_PERIOD = 8f / 30f
        internal const val RED_FLASH_FAST_PERIOD = 4f / 30f
        internal const val RED_FLASH_FASTEST_PERIOD = 2f / 30f

        internal const val FADE_BLINK_TIME = 8f / 30f
        internal const val FADE_BLINK_STEP = 2f / 30f

        internal const val SWIM_SPEED = 3f
        internal const val SWIM_STROKE_LENGTH = 2f
        internal const val SWIM_SPEED_DIP = 0.85f
        internal const val SWIM_AMPLITUDE = 1.375f
        internal const val SWIM_END_DISTANCE = 2.5f
        internal const val SWIM_MIN_LENGTH = 0.5f
        internal const val SWIM_MAX_TIME = 4f
        internal const val SWIM_ROCK_THRESHOLD = 0.45f

        internal const val ORBIT_START_RADIUS = 3f
        internal const val ORBIT_END_RADIUS = 1.625f
        internal const val ORBIT_ENTER_TIME = 1f
        internal const val ORBIT_TIGHTEN_TIME = 2f
        internal const val ORBIT_TURNS_PER_SEC = 0.8f
        internal const val ORBIT_TURN_SPEEDUP = 0.9f
        internal const val ORBIT_SPIN_RATIO = 1.5f
        internal const val ORBIT_STOP_TIME = 0.45f
        internal const val ORBIT_FLASH_START = 0.15f
        internal const val ORBIT_FLASH_DUR = 4f / 60f
        internal const val ORBIT_LUNGE_OVERSHOOT = 2.5f
        internal const val ORBIT_LUNGE_TIME = 0.6f

        internal const val RICOCHET_SPEED = 13.125f
        internal const val RICOCHET_LAUNCH_DEGREES = 40f
        internal const val RICOCHET_BOUNCES = 5
        internal const val RICOCHET_MAX_TIME = 4f
        internal const val RICOCHET_BRAKE_TIME = 0.6f
        internal const val RICOCHET_GLITTER_INTERVAL = 1f / 15f
        internal const val RICOCHET_GLITTER_MIN_SPEED = 2f / 3f
        internal const val RICOCHET_GLITTER_SCATTER = 3
        internal const val RICOCHET_GLINT_STEPS_PER_SEC = 30f
        internal val RICOCHET_GLINT_SIZES = intArrayOf(6, 5, 4, 3, 2, 1)
        internal const val RICOCHET_TELL_TIME = 0.3f

        internal const val DASH_TELL_DOTS = 32
        internal const val DASH_TELL_GAP = 16
        internal const val DASH_TELL_SPACING = 6
        internal const val DASH_TELL_DOT_SIZE = 2
        internal const val DASH_TELL_BLINK_STEP = 2f / 30f

        internal const val TWINKLE_STEPS_PER_SEC = 30f
        internal const val TWINKLE_SPARK_TIME = 14f / 30f
        internal const val TWINKLE_SHRINK_TIME = 10f / 30f
        internal const val TWINKLE_GONE_TIME = 8f / 30f
        internal const val TWINKLE_APPEAR_TIME = 10f / 30f
        internal const val TWINKLE_HOLD_TIME = 12f / 30f
        internal const val TWINKLE_SIDE_OFFSET = 2.5f
        internal const val TWINKLE_DASH_SPEED = 16.875f
        internal const val TWINKLE_DASH_ACCEL_TIME = 0.1f
        internal const val TWINKLE_DASH_OVERSHOOT = 3f
        internal const val TWINKLE_DASH_MAX_TIME = 0.8f
        internal const val TWINKLE_BRAKE_TIME = 0.3f
        internal const val TWINKLE_SHRINK_STEPS_PER_LEVEL = 2
        internal const val TWINKLE_SHRINK_GLINT_START_STEP = 4
        internal const val TWINKLE_SHRINK_GLINT_SIZE = 3
        internal const val TWINKLE_GROW_START_STEP = 4
        internal const val TWINKLE_BLINK_PERIOD_STEPS = 4
        internal const val TWINKLE_BLINK_ON_STEPS = 2
        internal const val TWINKLE_HOLD_JITTER_START_STEP = 6
        internal const val TWINKLE_HOLD_GLINT_SIZE = 2
        internal val TWINKLE_SPARK_GLINT_SIZES = intArrayOf(2, 4, 6, 4, 2, 1, 0)
        internal val TWINKLE_GONE_GLINT_SIZES = intArrayOf(6, 4, 2)
        internal val TWINKLE_APPEAR_GLINT_SIZES = intArrayOf(2, 5, 8, 8, 6, 4, 3, 2, 1, 0)
        private val TWINKLE_SPARK_GLINT_X = intArrayOf(6, -7, 2)
        private val TWINKLE_SPARK_GLINT_Y = intArrayOf(6, -2, -7)
        private const val TWINKLE_HOLD_GLINT_X = 5
        private const val TWINKLE_HOLD_GLINT_Y = 6

        internal const val HOMING_SPEED = 7.125f
        internal const val HOMING_TURN_DEGREES_PER_SEC = 96f
        /**
         * The turn rate while a block is in the straight line to the target and the star follows its flyer path round
         * the block instead: fast enough to take the path's corners, so it does not stay under a platform.
         */
        internal const val HOMING_PATH_TURN_DEGREES_PER_SEC = 360f
        /** How many steps of the flyer path the homing star looks along for the farthest one in clear flight. */
        internal const val HOMING_PATH_LOOKAHEAD = 10
        /**
         * The cells that the flyer path search of the homing star may expand. The search grows evenly round the star,
         * so the game's default of 100 runs out under a wide platform, and its best cell is then the one under the
         * player, in the platform's shade.
         */
        internal const val HOMING_PATH_MAX_ITERATIONS = 1000
        internal const val HOMING_EASE_TIME = 8f / 30f
        internal const val HOMING_FLY_TIME = 4.6f
        internal const val HOMING_BRAKE_TIME = 14f / 30f
        internal const val HOMING_PULL_UP_HEIGHT = 2.5f
        internal const val HOMING_PULL_UP_MAX_UPWARD = 0.3f

        /**
         * Out of view this long, a star that is not in a move panics: it races back to [PANIC_INSET] tiles inside the
         * view at [PANIC_SPEED] tiles/s, so that a player who runs past it does not get it culled after [CULL_TIME].
         */
        internal const val PANIC_AFTER = 0.5f
        internal const val PANIC_SPEED = 16f
        internal const val PANIC_INSET = 2f

        internal const val METEOR_RISE_TIME = 14f / 30f
        /** The step of the search for the ground under the meteor's target, in tiles; then it halves to the pixel. */
        internal const val METEOR_GROUND_PROBE_STEP = 0.25f
        internal const val METEOR_GROUND_PROBE_HALVINGS = 6
        internal const val METEOR_HIDE_HEIGHT = 1.875f
        internal const val METEOR_MARKER_DELAY = 8f / 30f
        /** The star waits above the view for this long after the marker: keep the whole hide under [CULL_TIME]. */
        internal const val METEOR_FALL_DELAY = 1f
        internal const val METEOR_FALL_TIME = 10f / 30f
        internal const val METEOR_FALL_SLOPE = 0.3f
        internal const val METEOR_BURY_DEPTH = 0.125f
        /** Half the drawn red star's height in NES px: it draws behind the terrain until it clears the floor. */
        internal const val METEOR_STAR_HALF_HEIGHT = 8
        internal const val METEOR_BURIED_TIME = 38f / 30f
        internal const val METEOR_WIGGLE_START = 28f / 30f
        internal const val METEOR_WIGGLE_STEP = 1f / 30f
        internal const val METEOR_PULL_OUT_TIME = 18f / 30f
        internal const val METEOR_TRAIL_INTERVAL = 1f / 30f
        internal const val METEOR_MARKER_SLOW_BLINK = 4f / 30f
        internal const val METEOR_MARKER_FAST_BLINK = 2f / 30f
        internal const val METEOR_MARKER_FAST_START = 16f / 30f
        private const val METEOR_MARKER_GLINT_FRAME = 2
        internal const val METEOR_SHAKE_DUR = 0.4f
        private const val METEOR_SHAKE_INTERVAL = 0.05f
        private const val METEOR_SHAKE_X = 0.001f
        private const val METEOR_SHAKE_Y = 0.003f
        internal const val METEOR_EXPLOSION_RISE = 0.625f
        internal const val METEOR_FLARE_RISE = 0.5f
        internal val METEOR_FLARE_ARC_VELOCITIES_X = floatArrayOf(-3.5625f, -1.6875f, -0.375f, 0.9375f, 2.25f)
        internal val METEOR_FLARE_ARC_VELOCITIES_Y = floatArrayOf(7.125f, 8.625f, 9.375f, 8.625f, 7.125f)
        internal const val METEOR_FLARE_SKID_SPEED = 7.5f

        internal const val SUPERNOVA_SWELL_TIME = 1f
        internal const val SUPERNOVA_SWELL_HOLD_END = 0.2f
        internal const val SUPERNOVA_SWELL_FLICKER_SMALL_END = 0.4f
        internal const val SUPERNOVA_SWELL_MID_END = 0.5f
        internal const val SUPERNOVA_SWELL_FLICKER_BIG_END = 0.6f
        internal const val SUPERNOVA_FLASH_SLOW_END = 0.4f
        internal const val SUPERNOVA_FLASH_FAST_END = 0.7f
        internal const val SUPERNOVA_SHRINK_TIME = 8f / 30f
        internal const val SUPERNOVA_SHRINK_HOLD_END = 2f / 30f
        internal const val SUPERNOVA_SHRINK_FLICKER_BIG_END = 4f / 30f
        internal const val SUPERNOVA_SHRINK_FLICKER_SMALL_END = 6f / 30f
        internal const val SUPERNOVA_FLICKER_STEPS_PER_SEC = 30f
        internal const val SUPERNOVA_SHARDS = 8
        internal const val SUPERNOVA_SHARD_SPEED = 8.4375f
        internal const val SUPERNOVA_SHARD_START_DISTANCE = 0.5f
        /** The star stays this many tiles off the player while it lines up a shard, unless it is nearer already. */
        internal const val SUPERNOVA_AIM_MIN_DISTANCE = 3f
        internal const val SUPERNOVA_AIM_MAX_DISTANCE = 7f
        internal const val SUPERNOVA_AIM_DISTANCE_STEP = 1f
        internal const val SUPERNOVA_AIM_HIT_RADIUS = 0.5f
        internal const val SUPERNOVA_AIM_SHOT_STEP = 0.25f
        internal const val SUPERNOVA_AIM_SPEED = 6f
        internal const val SUPERNOVA_AIM_INTERVAL = 0.1f
        private val SUPERNOVA_SIZE_SCALES = floatArrayOf(1f, 1.5f, 2f)
        private const val SWELL_FRAMES = 2
        private const val SWELL_REGION_KEY = "red_swell"
        private val SWELL_KEYS = (0 until SWELL_FRAMES).map { "${SWELL_REGION_KEY}_$it" }.toTypedArray()
        private const val MARKER_KEY = "meteor_marker"
        private const val DASH_TELL_KEY_PREFIX = "dash_tell_"
        private const val AURA_KEY_PREFIX = "aura_"
        private val SIZES = objectMapOf(
            StarknerState.SLEEP pairTo 0.75f,
            StarknerState.BLUE pairTo 0.75f,
            StarknerState.YELLOW pairTo 0.75f,
            StarknerState.RED pairTo 0.75f,
            StarknerState.BLACKHOLE pairTo 3f
        )
        internal const val BLACKHOLE_DUR = 3f
        /** The map property that sets a black hole's life in seconds, fade in and fade out included. */
        const val BLACKHOLE_DURATION_KEY = "blackhole_duration"
        internal const val BLACKHOLE_FADE_DUR = 0.25f
        internal const val BLACKHOLE_PULL_RANGE = 6f
        internal const val BLACKHOLE_PULL_MAX_SPEED = 12f
        /**
         * The pull just inside the range, so a player whose body overlaps the drawn ring is pulled at once.
         */
        internal const val BLACKHOLE_PULL_RING_SPEED = 2f
        /**
         * How fast a player gets away from the core at least, in tiles/s, while his own sideways move (a run, an air
         * dash, a ground slide) points away from it, however strong the pull there. Each other move away (a fall, a
         * jump) is cancelled.
         */
        internal const val BLACKHOLE_ESCAPE_SPEED = 0.5f
        /** The radius of the black centre of the 112 px `blackhole` frames: 15 NES px. */
        internal const val BLACKHOLE_CORE_RADIUS = 0.9375f
        /**
         * The radius of the hole's damager: the outer edge of the red and orange swirl arms of the 112 px `blackhole`
         * frames, 36 NES px; only the loose wisps reach out past it.
         */
        internal const val BLACKHOLE_DAMAGE_RADIUS = 2.25f
        /** Within this many tiles the pull's look turns from a slide toward the hole into a tear in place. */
        internal const val BLACKHOLE_LOOK_TEAR_RANGE = 2.5f
        /** How often the sprite of a player in the core flashes up as a torn copy somewhere around the center. */
        internal const val BLACKHOLE_TORN_COPY_INTERVAL = 0.05f
        internal const val AURA_DOTS = 72
        internal const val AURA_TURN_DEGREES_PER_SEC = -20f
        internal const val AURA_DOT_SIZE = 2
        private const val AURA_PRIORITY = -2
        private val AURA_TINT = Color(152f / 255f, 120f / 255f, 248f / 255f, 0.7f)
        private const val BLACKHOLE_SPRITE_SIZE = 7f
        /** Below Mega Man's sprites (body at 1, jetpack flame and damage burst at 0), so the hole is behind him. */
        private const val BLACKHOLE_PRIORITY = -1
        private const val STAR_PRIORITY = 5
        private val animDefs = orderedMapOf(
            "sleep" pairTo AnimationDef(),
            "blue" pairTo AnimationDef(),
            "blue_squash" pairTo AnimationDef(),
            "blue_stretch" pairTo AnimationDef(),
            "blue_flash" pairTo AnimationDef(),
            "yellow_flash" pairTo AnimationDef(),
            "red_flash" pairTo AnimationDef(),
            "yellow" pairTo AnimationDef(2, 1, 0.1f, true),
            "red" pairTo AnimationDef(3, 1, 0.05f, true),
            "blackhole" pairTo AnimationDef(4, 1, 0.1f, true),
            "blackhole_appear" pairTo AnimationDef(5, 1, 0.05f, false),
            "blackhole_disappear" pairTo AnimationDef(5, 1, 0.05f, false)
        )
        private const val TURN_ANGLE_FRAMES = 3
        private val turnDefs = orderedMapOf(
            StarknerState.BLUE pairTo AnimationDef(),
            StarknerState.YELLOW pairTo AnimationDef(2, 1, 0.1f, true),
            StarknerState.RED pairTo AnimationDef(3, 1, 0.05f, true)
        )
        private val regions = ObjectMap<String, TextureRegion>()
        private val glintFrames = Array<TextureRegion>()
        private val ringFrames = Array<TextureRegion>()
        private var dashTellDot: TextureRegion? = null
        private var auraDot: TextureRegion? = null
        private val STATE_KEYS = StarknerState.entries.map { it.name.lowercase() }.toTypedArray()
        private val TURN_KEYS = StarknerState.entries.map { state ->
            (0 until TURN_ANGLE_FRAMES).map { angle -> "${state.name.lowercase()}_turn_$angle" }.toTypedArray()
        }.toTypedArray()
        private const val GLINT_KEY_PREFIX = "glint_"
        private const val MOVE_GLINT_KEY = "move_glint"
        private const val SHRINK_REGION_KEY = "yellow_shrink"
        private val SHRINK_KEYS = (0 until SHRINK_FRAMES).map { "${SHRINK_REGION_KEY}_$it" }.toTypedArray()
        private const val RING_KEY = "ring"
    }

    enum class StarknerState { SLEEP, BLUE, YELLOW, RED, BLACKHOLE }

    /** [PANIC] is the race back into view, between the other phases; see [PANIC_AFTER]. */
    enum class StarknerPhase { IDLE, TELEGRAPH, MOVE, RECOVER, PANIC }

    override val invincible: Boolean
        get() = state == StarknerState.BLACKHOLE || super.invincible
    override var direction: Direction
        get() = body.direction
        set(value) {
            body.direction = value
        }
    override lateinit var facing: Facing

    lateinit var state: StarknerState
        private set
    var phase = StarknerPhase.IDLE
        private set
    var move: StarknerMove? = null
        private set
    private val blackHoleOpen: Boolean
        get() = state == StarknerState.BLACKHOLE && stateTimer.time >= BLACKHOLE_FADE_DUR &&
            stateTimer.time <= stateTimer.duration - BLACKHOLE_FADE_DUR
    private val stateTimer = Timer()
    private val supernovaAimSpot = Vector2()
    private val supernovaAimTimer = Timer(SUPERNOVA_AIM_INTERVAL)
    private val supernovaCanFlyTo: (Vector2, Vector2) -> Boolean = { from, to ->
        isInView(to) && hasClearFlight(from, to)
    }
    private val supernovaShotBlocked: (Vector2) -> Boolean = { point -> isShotBlocked(point) }
    private val telegraphTimer = Timer()
    private val recoverTimer = Timer(RECOVER_DUR)
    private var telegraphTargetVertical = false
    private var telegraphTargetSign = 1

    private val allowedMoves = ObjectSet<StarknerMove>()
    private val stageMoves = Array<StarknerMove>()
    private var lastMoveIndex = -1

    private val target = Vector2()
    private val swim = StarknerSwim()
    private val orbit = StarknerOrbit()
    private val ricochet = StarknerRicochet()
    private val twinkle = StarknerTwinkle { out -> chooseTwinkleSpot(out) }
    private val homing = StarknerHoming()
    private val meteorGroundTopUnder: (Float) -> Float = { x -> groundTopUnder(x) }
    private val homingWaypoint = Vector2()
    private var homingWaypointSet = false
    private var homingSearchCountAtBegin = 0
    private val meteor = StarknerMeteor { onMeteorImpact() }
    private val supernova = StarknerSupernova { burstShards() }
    private val floor = GameRectangle()
    private val blockedMoves = ObjectSet<StarknerMove>()
    private val blockProbe = GroundProbe(this, services.levelState)
    private val probeArea = GameRectangle()
    private val glitterTimer = Timer(RICOCHET_GLITTER_INTERVAL)
    private var bounceGlintTime = 0f
    private val moveGlintCenter = Vector2()
    private var moveGlintSize = 0
    private val dashTellStart = Vector2()
    private val dashTellDirection = Vector2()
    private var dashTellLength = 0f
    private var dashTellTime = 0f
    private val ricochetLaunch = Vector2()
    private var ricochetLaunchAimed = false

    private val trailSpriteTimer = Timer(TRAIL_SPRITE_DELAY)

    private val turnFrame = StarknerTurnFrame()
    private var turnIndex = 0
    /** How long the star has been out of view, by the same test as its cull. */
    private var offScreenTime = 0f
    private var spinDegrees = 0f
    private var drawnRotation = 0f
    private var drawnFlipX = false

    private var holdsAliveId = false
    private val playersInCore = Array<IPlayer>()
    private val tornCopyTimer = Timer(BLACKHOLE_TORN_COPY_INTERVAL)
    private val stageSpawnProps = Properties()
    private val pullAlteration = VelocityAlteration(
        actionX = VelocityAlterationType.TRANSLATE,
        actionY = VelocityAlterationType.TRANSLATE
    )

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.ENEMIES_1.source)
            animDefs.keys().forEach { key -> regions.put(key, atlas.findRegion("$TAG/$key")) }
            turnDefs.keys().forEach { state ->
                val key = "${state.name.lowercase()}_turn"
                regions.put(key, atlas.findRegion("$TAG/$key"))
            }
            regions.put(SHRINK_REGION_KEY, atlas.findRegion("$TAG/$SHRINK_REGION_KEY"))
            regions.put(SWELL_REGION_KEY, atlas.findRegion("$TAG/$SWELL_REGION_KEY"))
            atlas.findRegion("$TAG/glow_ring").splitAndFlatten(RED_RING_FRAMES, 1, ringFrames)
            services.assets.getTextureAtlas(TextureAsset.PROJECTILES_1.source)
                .findRegion("StarknerGlint")
                .splitAndFlatten(GLINT_FRAMES, 1, glintFrames)
            // A yellow pixel of the middle glint frame: the left end of its bar.
            dashTellDot = TextureRegion(glintFrames[1], 1, 3, 1, 1)
            // A white pixel of the smallest glint frame: its center; the aura tints it.
            auraDot = TextureRegion(glintFrames[0], 3, 3, 1, 1)
        }
        super.init()
        addComponent(defineAnimationsComponent())
        addComponent(defineHomingPathComponent())
        canDamagePredicates.add { !isTwinkleGone() }
    }

    private fun blackHoleDuration(spawnProps: Properties): Float {
        val duration = spawnProps.getOrDefault(BLACKHOLE_DURATION_KEY, BLACKHOLE_DUR, Float::class)
        if (duration < 2f * BLACKHOLE_FADE_DUR) throw IllegalArgumentException(
            "The map property \"$BLACKHOLE_DURATION_KEY\" of Starkner ${spawnProps.get(ConstKeys.ID)} is " +
                "$duration s; it must be at least ${2f * BLACKHOLE_FADE_DUR} s, the fade in and fade out."
        )
        return duration
    }

    override fun canSpawn(spawnProps: Properties): Boolean {
        if (!super.canSpawn(spawnProps)) return false

        val id = spawnProps.get(ConstKeys.ID, Int::class)!!
        return !ALIVE.contains(id)
    }

    override fun onSpawn(spawnProps: Properties) {
        spawnProps.put(ConstKeys.CULL_TIME, CULL_TIME)
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        stageSpawnProps.clear()
        stageSpawnProps.putAll(spawnProps)

        val state = spawnProps.get(ConstKeys.STATE)
        this.state = when (state) {
            is StarknerState -> state
            is String -> StarknerState.valueOf(state.uppercase())
            else -> StarknerState.SLEEP
        }
        if (this.state != StarknerState.SLEEP) damageTimer.reset() else damageTimer.setToEnd()

        val duration = when (this.state) {
            StarknerState.BLACKHOLE -> blackHoleDuration(spawnProps)
            else -> STATE_DURS[this.state]
        }
        if (duration != null) stateTimer.resetDuration(duration) else stateTimer.setToEnd()

        val size = SIZES[this.state]
        body.setSize(size * ConstVals.PPM)

        val center = when {
            spawnProps.containsKey(ConstKeys.BOUNDS) ->
                spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getCenter()
            else -> spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
        }
        body.setCenter(center)
        target.set(center)

        // A star with no `floor` (as in MoonMan_16x14_v5.tmx) has nothing to land on, so it never picks METEOR.
        blockedMoves.clear()
        when {
            spawnProps.containsKey(ConstKeys.FLOOR) ->
                floor.set(spawnProps.get(ConstKeys.FLOOR, RectangleMapObject::class)!!.rectangle)
            else -> blockedMoves.add(StarknerMove.METEOR)
        }

        val rawMoves = spawnProps.get(ConstKeys.MOVES, String::class)
        when (rawMoves) {
            null -> {
                allowedMoves.clear()
                for (i in 0 until StarknerMove.entries.size) allowedMoves.add(StarknerMove.entries[i])
            }
            else -> parseStarknerMoves(
                raw = rawMoves,
                out = allowedMoves
            )
        }
        enterStageMoves()
        phase = StarknerPhase.IDLE
        offScreenTime = 0f

        trailSpriteTimer.setToEnd()

        FacingUtils.setFacingOf(this)

        resetTurn()
        drawnRotation = 0f
        drawnFlipX = false
        telegraphTargetVertical = false
        telegraphTargetSign = 1
        recoverTimer.reset()
        glitterTimer.reset()
        bounceGlintTime = RICOCHET_GLINT_SIZES.size / RICOCHET_GLINT_STEPS_PER_SEC
        moveGlintSize = 0

        ALIVE.add(mapObjectId!!)
        holdsAliveId = true
        GameLogger.debug(TAG, "onSpawn(): added mapObjectId=$mapObjectId to ALIVE: $ALIVE")
    }

    override fun onDestroyQueued() {
        releaseAliveId()
        playersInCore.clear()
        super<AbstractEnemy>.onDestroyQueued()
    }

    override fun onDestroy() {
        releaseAliveId()
        playersInCore.clear()
        stopHeldSounds()
        super.onDestroy()
    }

    /** Stops the sounds that would outlast this star: the black hole's loop, and the charge of a cut-off supernova. */
    private fun stopHeldSounds() {
        if (state == StarknerState.BLACKHOLE) services.audio.stopSound(SoundAsset.STARKNER_BLACKHOLE_LOOP_SOUND)
        if (isMoving(StarknerMove.SUPERNOVA) && supernova.stage == StarknerSupernova.StarknerSupernovaStage.SWELL)
            services.audio.stopSound(SoundAsset.STARKNER_SUPERNOVA_CHARGE_SOUND)
    }

    private fun releaseAliveId() {
        if (!holdsAliveId) return
        ALIVE.remove(mapObjectId!!)
        holdsAliveId = false
        GameLogger.debug(TAG, "releaseAliveId(): removed mapObjectId=$mapObjectId from ALIVE: $ALIVE")
    }

    override fun canBeDamagedBy(damager: IDamagerEntity): Boolean {
        val result = when {
            !super.canBeDamagedBy(damager) -> false
            isTwinkleGone() -> false
            damager is IOwnable<*> -> {
                val owner = damager.owner
                owner !is AbstractEnemy
            }
            else -> true
        }
        GameLogger.debug(TAG, "canBeDamagedBy(): damager=$damager, result=$result")
        return result
    }

    override fun collectDeathEffects(out: ObjectSet<EnemyDeathEffect>) {
        if (state == StarknerState.BLACKHOLE) super.collectDeathEffects(out)
    }

    override fun onHealthDepleted() {
        GameLogger.debug(TAG, "onHealthDepleted(): state=$state")
        super.onHealthDepleted()

        when (state) {
            StarknerState.SLEEP, StarknerState.BLUE -> spawnNextStage(
                next = StarknerState.YELLOW,
                explosionType = IceBombExplosion::class
            )
            StarknerState.YELLOW -> spawnNextStage(
                next = StarknerState.RED,
                explosionType = StarExplosion::class
            )
            StarknerState.RED -> spawnNextStage(
                next = StarknerState.BLACKHOLE,
                explosionType = MagmaExplosion::class
            )
            StarknerState.BLACKHOLE -> {}
        }
    }

    /**
     * Call it after [destroy]: the destroy frees the `ALIVE` id for the next star. The hand-off to a [GauntletMaster]
     * runs before this star's destroy runnables, which run only when the engine next destroys its queued entities.
     */
    private fun spawnNextStage(next: StarknerState, explosionType: KClass<out MegaGameEntity>) {
        val nextStageProps = stageSpawnProps.copy()
        nextStageProps.remove(ConstKeys.BOUNDS)
        nextStageProps.remove(ConstKeys.SPAWN_BLINK)
        nextStageProps.put(ConstKeys.STATE, next)
        nextStageProps.put(ConstKeys.POSITION, body.getCenter())

        val nextStar = MegaEntityFactory.fetch(Starkner::class)!!
        if (nextStar.spawn(nextStageProps)) nextStageProps.get(ConstKeys.GAUNTLET, GauntletMaster::class)?.handOff(
            from = this,
            to = nextStar
        )

        val explosion = MegaEntityFactory.fetch(explosionType)!!
        explosion.spawn(
            props(
                ConstKeys.OWNER pairTo this,
                ConstKeys.ACTIVE pairTo false,
                ConstKeys.POSITION pairTo body.getCenter()
            )
        )
    }

    private fun resetTurn() {
        turnIndex = 0
        spinDegrees = 0f
    }

    private fun enterStageMoves() {
        collectStageMoves(
            stage = state,
            allowed = allowedMoves,
            blocked = blockedMoves,
            out = stageMoves
        )
        lastMoveIndex = -1
        move = null
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add update@{ delta ->
            direction = targetPlayer.direction

            if (services.gameCamera.rotating) {
                body.physics.velocity.setZero()
                return@update
            }

            when (state) {
                StarknerState.SLEEP -> {
                    stateTimer.update(delta)
                    if (stateTimer.isFinished()) {
                        GameLogger.debug(TAG, "update(): state timer finished, go to blue state")
                        state = StarknerState.BLUE
                        enterStageMoves()
                    }
                }
                StarknerState.BLUE, StarknerState.YELLOW, StarknerState.RED -> {
                    updateStarStage(delta)
                    updateDashTell(delta)
                }
                StarknerState.BLACKHOLE -> {
                    stateTimer.update(delta)
                    if (stateTimer.isFinished()) destroy() else if (blackHoleOpen) pullBlackHoleDebris(delta)
                    updatePlayersInCore(delta)

                    if (!services.audio.isSoundPlaying(SoundAsset.STARKNER_BLACKHOLE_LOOP_SOUND))
                        services.audio.playSound(SoundAsset.STARKNER_BLACKHOLE_LOOP_SOUND, false)
                }
            }
        }
    }

    private fun pullBlackHoleDebris(delta: Float) {
        val projectiles = MegaGameEntities.getOfType(EntityType.PROJECTILE).orderedItems()
        for (i in 0 until projectiles.size) {
            val projectile = projectiles[i]
            if (projectile !is AbstractProjectile || !projectile.existenceState.liveAfterUpdate) continue
            if (projectile is StarknerFlare || projectile is StarknerShard || projectile.rootPlayer != null)
                pullIntoBlackHole(
                    entity = projectile,
                    entityBody = projectile.body,
                    delta = delta
                )
        }
        val glitter = MegaGameEntities.getOfTag(StarknerGlitter.TAG).orderedItems()
        for (i in 0 until glitter.size) {
            val speck = glitter[i]
            if (speck !is StarknerGlitter || !speck.existenceState.liveAfterUpdate) continue
            pullIntoBlackHole(
                entity = speck,
                entityBody = speck.body,
                delta = delta
            )
        }
    }

    /** Moves [entity] toward the core by the pull of its distance, and destroys it inside the core. */
    private fun pullIntoBlackHole(entity: MegaGameEntity, entityBody: IBody, delta: Float) {
        val step = GameObjectPools.fetch(Vector2::class)
        setBlackHolePull(
            from = entityBody.getCenter(),
            speed = starknerBlackHolePullSpeed(entityBody.getCenter().dst(body.getCenter()) / ConstVals.PPM) *
                ConstVals.PPM,
            delta = delta,
            out = step
        )
        if (entityBody.getCenter().dst(body.getCenter()) <= BLACKHOLE_CORE_RADIUS * ConstVals.PPM) {
            GameLogger.debug(TAG, "pullIntoBlackHole(): absorbed $entity")
            entity.destroy()
            return
        }
        entityBody.translate(step)
    }

    /**
     * Puts in [out] the move of one frame from [from] toward the core, in game px, at the pull speed of [pullDistance]
     * tiles; it never passes the center.
     */
    /** Puts in [out] the move from [from] toward the center at [speed] px/s for [delta] seconds, never past it. */
    private fun setBlackHolePull(from: Vector2, speed: Float, delta: Float, out: Vector2) {
        out.set(body.getCenter()).sub(from)
        val distance = out.len()
        if (distance == 0f) return
        out.scl(min(speed * delta, distance) / distance)
    }

    /**
     * Cuts the part of [playerBody]'s velocity that points away from the core down to the part of his sideways move
     * along [lateral] (a unit axis) that points away, so a fall, a jump or a push away is cancelled. Puts in [out] the
     * move back over what the cut part carried the body away in this step of [delta] seconds, and returns the speed
     * away that it keeps, in px/s; 0 when the body did not move away.
     */
    private fun resistEscape(playerBody: IBody, lateral: Vector2, delta: Float, out: Vector2): Float {
        out.setZero()
        val away = GameObjectPools.fetch(Vector2::class).set(playerBody.getCenter()).sub(body.getCenter())
        if (away.isZero) return 0f
        away.nor()
        val velocity = playerBody.physics.velocity
        val outward = velocity.dot(away)
        if (outward <= 0f) return 0f
        val sidewaysOutward = velocity.dot(lateral) * lateral.dot(away)
        val kept = MathUtils.clamp(sidewaysOutward, 0f, outward)
        val cut = outward - kept
        velocity.mulAdd(away, -cut)
        out.set(away).scl(-cut * delta)
        return kept
    }

    /** The distance in tiles from the hole's center to the nearest point of [bounds]; 0 when the center is inside. */
    private fun distanceToBounds(bounds: GameRectangle): Float {
        val center = body.getCenter()
        val dx = maxOf(bounds.getX() - center.x, 0f, center.x - bounds.getMaxX())
        val dy = maxOf(bounds.getY() - center.y, 0f, center.y - bounds.getMaxY())
        return Vector2.len(dx, dy) / ConstVals.PPM
    }

    /**
     * Puts in [pullAlteration] the pull on [player]'s body ([playerBody]) for a step of [delta] seconds. Each move away
     * from the core but his own sideways one is cancelled; that one beats the pull, by at least
     * [BLACKHOLE_ESCAPE_SPEED]. A player whose center ends in the core sheds torn copies of his sprite.
     */
    private fun pullPlayer(player: IPlayer, playerBody: IBody, delta: Float) {
        val lateral = GameObjectPools.fetch(Vector2::class)
        val direction = (player as? IDirectional)?.direction ?: Direction.UP
        if (direction.isVertical()) lateral.set(1f, 0f) else lateral.set(0f, 1f)
        val step = GameObjectPools.fetch(Vector2::class)
        val kept = resistEscape(playerBody = playerBody, lateral = lateral, delta = delta, out = step)
        val from = GameObjectPools.fetch(Vector2::class).set(playerBody.getCenter()).add(step)
        val pullSpeed = starknerBlackHolePullSpeed(distanceToBounds(playerBody.getBounds())) * ConstVals.PPM
        val escapeSpeed = BLACKHOLE_ESCAPE_SPEED * ConstVals.PPM
        val speed = if (kept > 0f) min(pullSpeed, max(kept - escapeSpeed, 0f)) else pullSpeed
        val pull = GameObjectPools.fetch(Vector2::class)
        setBlackHolePull(from = from, speed = speed, delta = delta, out = pull)
        step.add(pull)
        pullAlteration.forceX = step.x
        pullAlteration.forceY = step.y
        // TODO: a player who reaches the core falls through Moon Man's book shaft back to the checkpoint
        //  (item 205, #564)
        val inCore = from.add(pull).dst(body.getCenter()) <= BLACKHOLE_CORE_RADIUS * ConstVals.PPM
        val index = playersInCore.indexOf(player, true)
        if (inCore && index < 0) {
            if (playersInCore.isEmpty) tornCopyTimer.reset()
            playersInCore.add(player)
        } else if (!inCore && index >= 0) playersInCore.removeIndex(index)
    }

    /** Flashes torn copies of each player in the core; drops the ones that are no longer live or no longer pulled. */
    private fun updatePlayersInCore(delta: Float) {
        if (playersInCore.isEmpty) return
        if (!blackHoleOpen) {
            playersInCore.clear()
            return
        }
        for (i in playersInCore.size - 1 downTo 0)
            if (!playersInCore[i].existenceState.liveAfterUpdate) playersInCore.removeIndex(i)
        tornCopyTimer.update(delta)
        if (!tornCopyTimer.isFinished()) return
        tornCopyTimer.reset()
        for (i in 0 until playersInCore.size) spawnTornCopy(playersInCore[i])
    }

    private fun spawnTornCopy(player: IPlayer) {
        val sprite = player.getComponent(BlackHolePullLookComponent::class)?.drawnSprite ?: return
        if (sprite.hidden) return
        MegaEntityFactory.fetch(BlackHoleTornCopy::class)!!.spawn(props(ConstKeys.SPRITE pairTo sprite))
    }

    private fun updateStarStage(delta: Float) {
        val playerLive = targetPlayer.existenceState.liveAfterUpdate
        if (body.getBounds().overlaps(services.gameCamera.getRotatedBounds())) offScreenTime = 0f
        else offScreenTime += delta
        // A move keeps the star in view or hides it on purpose (the meteor), so the panic waits for the move's end.
        if (phase != StarknerPhase.MOVE && phase != StarknerPhase.PANIC && offScreenTime >= PANIC_AFTER) {
            GameLogger.debug(TAG, "updateStarStage(): out of view for $offScreenTime s, panic")
            phase = StarknerPhase.PANIC
        }
        when (phase) {
            StarknerPhase.IDLE -> {
                holdStill()
                stateTimer.update(delta)
                if (playerLive && stateTimer.isFinished()) startTelegraph()
            }
            StarknerPhase.TELEGRAPH -> {
                holdStill()
                aimTelegraph()
                telegraphTimer.update(delta)
                if (!telegraphTimer.isFinished()) return
                if (playerLive) startMove() else enterIdle()
            }
            StarknerPhase.MOVE -> {
                if (!playerLive) {
                    holdStill()
                    enterRecover()
                } else if (updateMove(delta)) {
                    GameLogger.debug(TAG, "updateStarStage(): move $move done")
                    enterRecover()
                }
            }
            StarknerPhase.RECOVER -> {
                holdStill()
                recoverTimer.update(delta)
                if (recoverTimer.isFinished()) enterIdle()
            }
            StarknerPhase.PANIC -> if (updatePanic(delta)) enterRecover()
        }
    }

    /** Races the star toward [starknerPanicSpot] in the view; returns true once it is there. */
    private fun updatePanic(delta: Float): Boolean {
        body.physics.velocity.setZero()
        val center = body.getCenter()
        val spot = starknerPanicSpot(
            from = center,
            view = services.gameCamera.getRotatedBounds(),
            inset = PANIC_INSET * ConstVals.PPM,
            out = GameObjectPools.fetch(Vector2::class)
        )
        val toSpot = GameObjectPools.fetch(Vector2::class).set(spot).sub(center)
        val distance = toSpot.len()
        val step = PANIC_SPEED * ConstVals.PPM * delta
        if (distance <= step) {
            body.setCenter(spot)
            return true
        }
        body.setCenter(center.mulAdd(toSpot, step / distance))
        turnIndex = starknerHeadingDirectionIndex(toSpot.angleDeg(), 90f + direction.rotation)
        updateTrail(delta)
        return false
    }

    /**
     * The yellow tell of where the star is about to dash: a blinking dotted line along the ricochet's launch in the
     * last [RICOCHET_TELL_TIME] of its wind-up, and along the twinkle's dash in its hold. The line ends at a block, at
     * the camera edge, or at the twinkle's dash length.
     */
    private fun updateDashTell(delta: Float) {
        var maxLength = Float.MAX_VALUE
        when {
            phase == StarknerPhase.TELEGRAPH && move == StarknerMove.RICOCHET &&
                telegraphTimer.time >= telegraphTimer.duration - RICOCHET_TELL_TIME ->
                dashTellDirection.set(aimRicochetLaunch())
            isMoving(StarknerMove.TWINKLE) && twinkle.stage == StarknerTwinkle.StarknerTwinkleStage.HOLD -> {
                dashTellDirection.set(targetPlayer.body.getCenter()).sub(twinkle.position)
                maxLength = dashTellDirection.len() + TWINKLE_DASH_OVERSHOOT * ConstVals.PPM
                if (dashTellDirection.isZero) dashTellDirection.set(1f, 0f) else dashTellDirection.nor()
            }
            else -> {
                dashTellLength = 0f
                dashTellTime = 0f
                return
            }
        }
        dashTellTime += delta
        dashTellStart.set(body.getCenter())
        val view = services.gameCamera.getRotatedBounds()
        val dot = GameObjectPools.fetch(Vector2::class)
        val half = NesPixelGrid.PIXEL / 2f
        dashTellLength = 0f
        for (i in 0 until DASH_TELL_DOTS) {
            val distance = (DASH_TELL_GAP + i * DASH_TELL_SPACING) * NesPixelGrid.PIXEL
            if (distance > maxLength) break
            dot.set(dashTellStart).mulAdd(dashTellDirection, distance)
            if (!view.contains(dot)) break
            probeArea.set(dot.x - half, dot.y - half, 2f * half, 2f * half)
            if (blockProbe.overlapsBlockingSolid(probeArea)) break
            dashTellLength = distance
        }
    }

    /**
     * The ricochet's launch diagonal, aimed at the first call of each wind-up and kept until the launch. Aimed live, it
     * flipped when the player crossed the star's height in the tell, and the tell showed two diagonals.
     */
    private fun aimRicochetLaunch(): Vector2 {
        if (!ricochetLaunchAimed) {
            starknerRicochetLaunch(
                from = body.getCenter(),
                target = targetPlayer.body.getCenter(),
                out = ricochetLaunch
            )
            ricochetLaunchAimed = true
        }
        return ricochetLaunch
    }

    private fun holdStill() {
        body.physics.velocity.setZero()
        trailSpriteTimer.setToEnd()
        FacingUtils.setFacingOf(this)
    }

    private fun enterRecover() {
        recoverTimer.reset()
        phase = StarknerPhase.RECOVER
    }

    private fun enterIdle() {
        stateTimer.reset()
        phase = StarknerPhase.IDLE
    }

    private fun startTelegraph() {
        lastMoveIndex = pickNextStarknerMoveIndex(
            random = services.random,
            count = stageMoves.size,
            lastIndex = lastMoveIndex
        )
        move = stageMoves[lastMoveIndex]
        telegraphTimer.resetDuration(TELEGRAPH_DURS[state])
        phase = StarknerPhase.TELEGRAPH
        ricochetLaunchAimed = false
        aimTelegraph()
        GameLogger.debug(TAG, "startTelegraph(): move=$move")
    }

    private fun aimTelegraph() {
        val toTarget = GameObjectPools.fetch(Vector2::class).set(targetPlayer.body.getCenter()).sub(body.getCenter())
        telegraphTargetVertical = abs(toTarget.y) > abs(toTarget.x)
        val along = if (telegraphTargetVertical) toTarget.y else toTarget.x
        telegraphTargetSign = if (along >= 0f) 1 else -1
    }

    private fun startMove() {
        target.set(targetPlayer.body.getCenter())
        resetTurn()
        moveGlintSize = 0
        trailSpriteTimer.resetDuration(TRAIL_SPRITE_DELAY)
        when (move!!) {
            StarknerMove.SWIM -> swim.begin(
                from = body.getCenter(),
                target = target
            )
            StarknerMove.ORBIT -> orbit.begin(
                from = body.getCenter(),
                center = target
            )
            StarknerMove.RICOCHET -> {
                ricochet.begin(
                    from = body.getCenter(),
                    launch = aimRicochetLaunch()
                )
                glitterTimer.reset()
                bounceGlintTime = RICOCHET_GLINT_SIZES.size / RICOCHET_GLINT_STEPS_PER_SEC
                services.audio.playSound(SoundAsset.STARKNER_DASH_SOUND, false)
            }
            StarknerMove.TWINKLE -> twinkle.begin(body.getCenter())
            StarknerMove.HOMING -> {
                homing.begin(
                    from = body.getCenter(),
                    target = target
                )
                homingWaypointSet = false
                homingSearchCountAtBegin = getComponent(PathfindingComponent::class)?.result?.searchCount ?: 0
            }
            StarknerMove.METEOR -> {
                val view = services.gameCamera.getRotatedBounds()
                meteor.begin(
                    from = body.getCenter(),
                    hideY = view.getMaxY() + METEOR_HIDE_HEIGHT * ConstVals.PPM,
                    floor = floor,
                    viewMinX = view.getX(),
                    viewMaxX = view.getMaxX()
                )
            }
            StarknerMove.SUPERNOVA -> {
                supernova.begin()
                supernovaAimSpot.set(body.getCenter())
                supernovaAimTimer.setToEnd()
                services.audio.playSound(SoundAsset.STARKNER_SUPERNOVA_CHARGE_SOUND, false)
            }
        }
        phase = StarknerPhase.MOVE
        GameLogger.debug(TAG, "startMove(): move=$move, target=$target")
    }

    /** Runs one frame of the current move and returns true when the move is done. */
    private fun updateMove(delta: Float) = when (move!!) {
        StarknerMove.SWIM -> updateSwim(delta)
        StarknerMove.ORBIT -> updateOrbit(delta)
        StarknerMove.RICOCHET -> updateRicochet(delta)
        StarknerMove.TWINKLE -> updateTwinkle(delta)
        StarknerMove.HOMING -> updateHoming(delta)
        StarknerMove.METEOR -> updateMeteor(delta)
        StarknerMove.SUPERNOVA -> updateSupernova(delta)
    }

    private fun updateSwim(delta: Float): Boolean {
        body.physics.velocity.setZero()
        val done = swim.update(delta)
        val center = GameObjectPools.fetch(Vector2::class).set(swim.position)
        keepInView(center)
        body.setCenter(center)
        turnIndex = swim.directionIndex
        updateTrail(delta)
        val nearPlayer = body.getCenter().dst(targetPlayer.body.getCenter()) <= SWIM_END_DISTANCE * ConstVals.PPM
        return done || nearPlayer
    }

    private fun updateOrbit(delta: Float): Boolean {
        body.physics.velocity.setZero()
        val done = orbit.update(
            delta = delta,
            center = targetPlayer.body.getCenter()
        )
        val center = GameObjectPools.fetch(Vector2::class).set(orbit.position)
        keepInView(center)
        body.setCenter(center)
        turnIndex = orbit.directionIndex
        if (orbit.stage == StarknerOrbit.StarknerOrbitStage.STOP) trailSpriteTimer.setToEnd() else updateTrail(delta)
        return done
    }

    /**
     * Moves [position], a body center, back inside the camera view by the body's half size, and returns true when it
     * had to. The swim, orbit, twinkle and homing use it so that the star stays on screen.
     */
    private fun keepInView(position: Vector2): Boolean {
        val view = services.gameCamera.getRotatedBounds()
        val halfWidth = body.getWidth() / 2f
        val halfHeight = body.getHeight() / 2f
        val x = MathUtils.clamp(position.x, view.getX() + halfWidth, view.getMaxX() - halfWidth)
        val y = MathUtils.clamp(position.y, view.getY() + halfHeight, view.getMaxY() - halfHeight)
        if (x == position.x && y == position.y) return false
        position.set(x, y)
        return true
    }

    private fun isInView(position: Vector2): Boolean {
        val view = services.gameCamera.getRotatedBounds()
        val halfWidth = body.getWidth() / 2f
        val halfHeight = body.getHeight() / 2f
        return position.x >= view.getX() + halfWidth && position.x <= view.getMaxX() - halfWidth &&
            position.y >= view.getY() + halfHeight && position.y <= view.getMaxY() - halfHeight
    }

    private fun updateRicochet(delta: Float): Boolean {
        body.physics.velocity.setZero()
        val done = ricochet.update(delta)
        bounceOffCameraEdges()
        body.setCenter(ricochet.position)
        spin(delta)
        updateTrail(delta)
        dropGlitter(delta)
        bounceGlintTime += delta
        val step = MathUtils.floor(bounceGlintTime * RICOCHET_GLINT_STEPS_PER_SEC)
        moveGlintSize = if (step < RICOCHET_GLINT_SIZES.size) RICOCHET_GLINT_SIZES[step] else 0
        return done
    }

    // The camera view edges reflect the ricochet like block faces, so that a star in a room with no ceiling or walls
    // stays in view instead of flying off and being culled.
    private fun bounceOffCameraEdges() {
        val view = services.gameCamera.getRotatedBounds()
        val halfWidth = body.getWidth() / 2f
        val halfHeight = body.getHeight() / 2f
        val position = ricochet.position
        val bounced = when {
            position.x - halfWidth < view.getX() -> {
                position.x = view.getX() + halfWidth
                ricochet.bounce(normalX = 1f, normalY = 0f)
            }
            position.x + halfWidth > view.getMaxX() -> {
                position.x = view.getMaxX() - halfWidth
                ricochet.bounce(normalX = -1f, normalY = 0f)
            }
            else -> false
        } or when {
            position.y - halfHeight < view.getY() -> {
                position.y = view.getY() + halfHeight
                ricochet.bounce(normalX = 0f, normalY = 1f)
            }
            position.y + halfHeight > view.getMaxY() -> {
                position.y = view.getMaxY() - halfHeight
                ricochet.bounce(normalX = 0f, normalY = -1f)
            }
            else -> false
        }
        if (bounced) {
            bounceGlintTime = 0f
            moveGlintCenter.set(position)
            services.audio.playSound(SoundAsset.STARKNER_BOUNCE_SOUND, false)
        }
    }

    private fun dropGlitter(delta: Float) {
        glitterTimer.update(delta)
        if (!glitterTimer.isFinished()) return
        glitterTimer.reset()
        if (ricochet.speed < RICOCHET_GLITTER_MIN_SPEED * RICOCHET_SPEED * ConstVals.PPM) return
        val spot = GameObjectPools.fetch(Vector2::class).set(body.getCenter())
        spot.x += services.random.nextInt(-RICOCHET_GLITTER_SCATTER, RICOCHET_GLITTER_SCATTER) * NesPixelGrid.PIXEL
        spot.y += services.random.nextInt(-RICOCHET_GLITTER_SCATTER, RICOCHET_GLITTER_SCATTER) * NesPixelGrid.PIXEL
        val glitter = MegaEntityFactory.fetch(StarknerGlitter::class)!!
        glitter.spawn(
            props(
                ConstKeys.OWNER pairTo this,
                ConstKeys.POSITION pairTo NesPixelGrid.snap(spot)
            )
        )
    }

    private fun updateTwinkle(delta: Float): Boolean {
        body.physics.velocity.setZero()
        val stageBefore = twinkle.stage
        val done = twinkle.update(
            delta = delta,
            target = targetPlayer.body.getCenter()
        )
        if (twinkle.stage != stageBefore) when (twinkle.stage) {
            StarknerTwinkle.StarknerTwinkleStage.SHRINK ->
                services.audio.playSound(SoundAsset.STARKNER_TWINKLE_VANISH_SOUND, false)
            StarknerTwinkle.StarknerTwinkleStage.APPEAR ->
                services.audio.playSound(SoundAsset.STARKNER_TWINKLE_APPEAR_SOUND, false)
            StarknerTwinkle.StarknerTwinkleStage.DASH -> services.audio.playSound(SoundAsset.STARKNER_DASH_SOUND, false)
            else -> {}
        }
        if (keepInView(twinkle.position)) twinkle.hitBlock()
        body.setCenter(twinkle.position)
        updateTwinkleGlint()
        if (twinkle.dashing) {
            spin(delta)
            updateTrail(delta)
        } else {
            resetTurn()
            trailSpriteTimer.setToEnd()
            FacingUtils.setFacingOf(this)
        }
        return done
    }

    private fun updateTwinkleGlint() {
        val step = twinkle.stageStep
        moveGlintCenter.set(twinkle.position)
        moveGlintSize = when (twinkle.stage) {
            StarknerTwinkle.StarknerTwinkleStage.SPARK -> {
                val spot = (step / TWINKLE_SPARK_GLINT_SIZES.size) % TWINKLE_SPARK_GLINT_X.size
                moveGlintCenter.add(
                    TWINKLE_SPARK_GLINT_X[spot] * NesPixelGrid.PIXEL,
                    TWINKLE_SPARK_GLINT_Y[spot] * NesPixelGrid.PIXEL
                )
                TWINKLE_SPARK_GLINT_SIZES[step % TWINKLE_SPARK_GLINT_SIZES.size]
            }
            StarknerTwinkle.StarknerTwinkleStage.SHRINK ->
                if (step >= TWINKLE_SHRINK_GLINT_START_STEP) TWINKLE_SHRINK_GLINT_SIZE else 0
            StarknerTwinkle.StarknerTwinkleStage.GONE ->
                if (step < TWINKLE_GONE_GLINT_SIZES.size) TWINKLE_GONE_GLINT_SIZES[step] else 0
            StarknerTwinkle.StarknerTwinkleStage.APPEAR ->
                TWINKLE_APPEAR_GLINT_SIZES[min(step, TWINKLE_APPEAR_GLINT_SIZES.size - 1)]
            StarknerTwinkle.StarknerTwinkleStage.HOLD -> {
                moveGlintCenter.add(TWINKLE_HOLD_GLINT_X * NesPixelGrid.PIXEL, TWINKLE_HOLD_GLINT_Y * NesPixelGrid.PIXEL)
                if (twinkleBlinkOn(step)) TWINKLE_HOLD_GLINT_SIZE else 0
            }
            StarknerTwinkle.StarknerTwinkleStage.DASH, StarknerTwinkle.StarknerTwinkleStage.BRAKE -> 0
        }
    }

    private fun twinkleBlinkOn(step: Int) = step % TWINKLE_BLINK_PERIOD_STEPS < TWINKLE_BLINK_ON_STEPS

    /** 0 is the full star, 1 to [SHRINK_FRAMES] the frames of `yellow_shrink`, [TWINKLE_HIDDEN_LEVEL] no star. */
    private fun twinkleStarLevel(): Int {
        if (phase != StarknerPhase.MOVE || move != StarknerMove.TWINKLE) return 0
        val step = twinkle.stageStep
        return when (twinkle.stage) {
            StarknerTwinkle.StarknerTwinkleStage.SHRINK -> min(step / TWINKLE_SHRINK_STEPS_PER_LEVEL, SHRINK_FRAMES)
            StarknerTwinkle.StarknerTwinkleStage.GONE -> TWINKLE_HIDDEN_LEVEL
            StarknerTwinkle.StarknerTwinkleStage.APPEAR -> when {
                step < TWINKLE_GROW_START_STEP -> TWINKLE_HIDDEN_LEVEL
                else -> max(0, SHRINK_FRAMES - (step - TWINKLE_GROW_START_STEP))
            }
            else -> 0
        }
    }

    private fun isTwinkleGone() = phase == StarknerPhase.MOVE && move == StarknerMove.TWINKLE && twinkle.intangible

    /**
     * Puts in [out] the spot [TWINKLE_SIDE_OFFSET] tiles beside the player, on the side away from the star, or on the
     * other side when a block or the camera edge is in the way; then above the player; else the star's own spot, moved
     * into view.
     */
    private fun chooseTwinkleSpot(out: Vector2) {
        val player = GameObjectPools.fetch(Vector2::class).set(targetPlayer.body.getCenter())
        val vanish = GameObjectPools.fetch(Vector2::class).set(body.getCenter())
        val sideX = MathUtils.cosDeg(direction.rotation)
        val sideY = MathUtils.sinDeg(direction.rotation)
        val along = (player.x - vanish.x) * sideX + (player.y - vanish.y) * sideY
        val awaySign = if (along >= 0f) 1f else -1f
        val offset = TWINKLE_SIDE_OFFSET * ConstVals.PPM
        for (i in 0 until 2) {
            val sign = if (i == 0) awaySign else -awaySign
            out.set(player).add(sideX * sign * offset, sideY * sign * offset)
            if (isInView(out) && hasRoomBetween(player, out)) return
        }
        out.set(player).add(-sideY * offset, sideX * offset)
        if (isInView(out) && hasRoomBetween(player, out)) return
        out.set(vanish)
        keepInView(out)
    }

    private fun hasRoomBetween(from: Vector2, to: Vector2): Boolean {
        val halfWidth = body.getWidth() / 2f
        val halfHeight = body.getHeight() / 2f
        val minX = min(from.x, to.x) - halfWidth
        val minY = min(from.y, to.y) - halfHeight
        probeArea.set(
            minX,
            minY,
            max(from.x, to.x) + halfWidth - minX,
            max(from.y, to.y) + halfHeight - minY
        )
        return !blockProbe.overlapsBlockingSolid(probeArea)
    }

    private fun updateHoming(delta: Float): Boolean {
        body.physics.velocity.setZero()
        val upDegrees = 90f + direction.rotation
        val target = targetPlayer.body.getCenter()
        val followPath = homingWaypointSet && !hasClearFlight(body.getCenter(), target)
        val done = homing.update(
            delta = delta,
            target = if (followPath) homingWaypoint else target,
            upDegrees = upDegrees,
            // The path keeps off the floor, and a pull-up under a platform would turn the star into it.
            nearFloor = !followPath && blockBelowWithin(HOMING_PULL_UP_HEIGHT * ConstVals.PPM),
            turnDegreesPerSec = if (followPath) HOMING_PATH_TURN_DEGREES_PER_SEC else HOMING_TURN_DEGREES_PER_SEC
        )
        keepInView(homing.position)
        body.setCenter(homing.position)
        turnIndex = homing.directionIndex(upDegrees)
        updateTrail(delta)
        return done
    }

    /**
     * The flyer path of the homing star to its target, so that a block in the straight line (a platform over the star
     * and the player on it) does not stop it: while the line is blocked, the star steers to [homingWaypoint].
     */
    private fun defineHomingPathComponent(): PathfindingComponent {
        val params = PathfinderParams(
            startCoordinateSupplier = { body.getCenter().toGridCoordinate() },
            targetCoordinateSupplier = { targetPlayer.body.getCenter().toGridCoordinate() },
            allowDiagonal = { true },
            filter = { x, y, cells -> cells == null || !BlockCells.containsBlockOverlappingCell(cells, x, y) },
            properties = props(
                ConstKeys.HEURISTIC pairTo DynamicBodyHeuristic(),
                ConstKeys.ITERATIONS pairTo HOMING_PATH_MAX_ITERATIONS
            )
        )
        return PathfindingComponent(
            FlyerPathStrategy(services.levelState, services.pathServices, params),
            { result -> setHomingWaypoint(result) },
            { isMoving(StarknerMove.HOMING) }
        )
    }

    /**
     * Sets [homingWaypoint] to the center of the farthest of the first [HOMING_PATH_LOOKAHEAD] steps of [result] that
     * the star can fly to in a straight line; leaves it unset for a result from before the move began.
     */
    private fun setHomingWaypoint(result: PathResult) {
        if (!isMoving(StarknerMove.HOMING) || result.searchCount == homingSearchCountAtBegin) return
        homingWaypointSet = false
        val center = body.getCenter()
        val cell = GameObjectPools.fetch(Vector2::class)
        for (i in 0 until min(result.size, HOMING_PATH_LOOKAHEAD)) {
            val step = result[i]
            cell.set((step.column + 0.5f) * ConstVals.PPM, (step.row + 0.5f) * ConstVals.PPM)
            if (!hasClearFlight(center, cell)) break
            homingWaypoint.set(cell)
            homingWaypointSet = true
        }
    }

    private fun canSmashAsteroids() =
        state != StarknerState.SLEEP && state != StarknerState.BLACKHOLE && !isTwinkleGone()

    /**
     * The top of the first blocking solid under [x], searched from the target's feet down to the bottom of the view in
     * steps of [METEOR_GROUND_PROBE_STEP] tiles and then to the pixel; NaN when there is none (a pit).
     */
    private fun groundTopUnder(x: Float): Float {
        val bottom = services.gameCamera.getRotatedBounds().getY()
        val step = METEOR_GROUND_PROBE_STEP * ConstVals.PPM
        var high = targetPlayer.body.getY()
        while (high > bottom) {
            val low = high - step
            probeArea.set(x - 1f, low, 2f, step)
            if (blockProbe.overlapsBlockingSolid(probeArea)) {
                var below = low
                var above = high
                repeat(METEOR_GROUND_PROBE_HALVINGS) {
                    val middle = (below + above) / 2f
                    probeArea.set(x - 1f, middle, 2f, above - middle)
                    if (blockProbe.overlapsBlockingSolid(probeArea)) below = middle else above = middle
                }
                return MathUtils.round(above).toFloat()
            }
            high = low
        }
        return Float.NaN
    }

    private fun blockBelowWithin(height: Float): Boolean {
        val center = body.getCenter()
        val width = body.getWidth()
        when (direction) {
            Direction.UP -> probeArea.set(center.x - width / 2f, center.y - height, width, height)
            Direction.DOWN -> probeArea.set(center.x - width / 2f, center.y, width, height)
            Direction.LEFT -> probeArea.set(center.x, center.y - width / 2f, height, width)
            Direction.RIGHT -> probeArea.set(center.x - height, center.y - width / 2f, height, width)
        }
        return blockProbe.overlapsBlockingSolid(probeArea)
    }

    private fun updateMeteor(delta: Float): Boolean {
        body.physics.velocity.setZero()
        val stageBefore = meteor.stage
        val done = meteor.update(
            delta = delta,
            targetX = targetPlayer.body.getCenter().x,
            groundTopUnder = meteorGroundTopUnder
        )
        body.setCenter(meteor.position)
        when (meteor.stage) {
            StarknerMeteor.StarknerMeteorStage.RISE -> {
                spin(delta)
                updateTrail(delta)
            }
            StarknerMeteor.StarknerMeteorStage.FALL -> {
                if (stageBefore != StarknerMeteor.StarknerMeteorStage.FALL) {
                    trailSpriteTimer.resetDuration(METEOR_TRAIL_INTERVAL)
                    trailSpriteTimer.setToEnd()
                    services.audio.playSound(SoundAsset.STARKNER_METEOR_FALL_SOUND, false)
                }
                turnIndex = starknerHeadingDirectionIndex(
                    headingDegrees = meteor.fallHeading,
                    upDegrees = 90f + direction.rotation
                )
                updateTrail(delta)
            }
            else -> {
                resetTurn()
                trailSpriteTimer.setToEnd()
                FacingUtils.setFacingOf(this)
            }
        }
        return done
    }

    // TODO: the meteor lands on the floor block's top and hides above the camera's top, so a star under a turned
    //  gravity still dives down (078j)
    private fun onMeteorImpact() {
        GameLogger.debug(TAG, "onMeteorImpact(): marker=${meteor.marker}")
        services.events.submitEvent(
            Event(
                EventType.SHAKE_CAM, props(
                    ConstKeys.DURATION pairTo METEOR_SHAKE_DUR,
                    ConstKeys.INTERVAL pairTo METEOR_SHAKE_INTERVAL,
                    ConstKeys.X pairTo METEOR_SHAKE_X * ConstVals.PPM,
                    ConstKeys.Y pairTo METEOR_SHAKE_Y * ConstVals.PPM
                )
            )
        )
        val impact = meteor.marker
        MegaEntityFactory.fetch(StarknerMeteorHole::class)!!.spawn(props(ConstKeys.POSITION pairTo impact))
        val explosion = MegaEntityFactory.fetch(Explosion::class)!!
        explosion.spawn(
            props(
                ConstKeys.OWNER pairTo this,
                ConstKeys.DAMAGER pairTo false,
                ConstKeys.SOUND pairTo SoundAsset.STARKNER_METEOR_CRASH_SOUND,
                ConstKeys.POSITION pairTo GameObjectPools.fetch(Vector2::class)
                    .set(impact.x, impact.y + METEOR_EXPLOSION_RISE * ConstVals.PPM)
            )
        )
        for (i in 0 until METEOR_FLARE_ARC_VELOCITIES_X.size) spawnFlare(
            mode = StarknerFlare.StarknerFlareMode.ARC,
            position = GameObjectPools.fetch(Vector2::class).set(impact.x, impact.y + METEOR_FLARE_RISE * ConstVals.PPM),
            trajectory = GameObjectPools.fetch(Vector2::class).set(
                METEOR_FLARE_ARC_VELOCITIES_X[i] * ConstVals.PPM,
                METEOR_FLARE_ARC_VELOCITIES_Y[i] * ConstVals.PPM
            )
        )
        for (sign in -1..1 step 2) spawnFlare(
            mode = StarknerFlare.StarknerFlareMode.SKID,
            position = GameObjectPools.fetch(Vector2::class).set(impact),
            trajectory = GameObjectPools.fetch(Vector2::class).set(sign * METEOR_FLARE_SKID_SPEED * ConstVals.PPM, 0f)
        )
    }

    private fun spawnFlare(mode: StarknerFlare.StarknerFlareMode, position: Vector2, trajectory: Vector2) {
        val flare = MegaEntityFactory.fetch(StarknerFlare::class)!!
        flare.spawn(
            props(
                ConstKeys.OWNER pairTo this,
                ConstKeys.TYPE pairTo mode,
                ConstKeys.POSITION pairTo position,
                ConstKeys.TRAJECTORY pairTo trajectory
            )
        )
    }

    private fun updateSupernova(delta: Float): Boolean {
        holdStill()
        if (supernova.stage == StarknerSupernova.StarknerSupernovaStage.SWELL) moveToSupernovaAim(delta)
        return supernova.update(delta)
    }

    /**
     * Glides the swelling star toward the spot where one of its shards lines up on the player ([starknerSupernovaAim]),
     * picked again every [SUPERNOVA_AIM_INTERVAL] as the player moves, at up to [SUPERNOVA_AIM_SPEED] tiles/s.
     */
    private fun moveToSupernovaAim(delta: Float) {
        supernovaAimTimer.update(delta)
        if (supernovaAimTimer.isFinished()) {
            supernovaAimTimer.reset()
            val center = body.getCenter()
            val target = targetPlayer.body.getCenter()
            starknerSupernovaAim(
                from = center,
                target = target,
                minDistance = min(SUPERNOVA_AIM_MIN_DISTANCE * ConstVals.PPM, center.dst(target)),
                maxDistance = SUPERNOVA_AIM_MAX_DISTANCE * ConstVals.PPM,
                canFlyTo = supernovaCanFlyTo,
                isShotBlocked = supernovaShotBlocked,
                out = supernovaAimSpot
            )
        }
        val center = GameObjectPools.fetch(Vector2::class).set(body.getCenter())
        val toSpot = GameObjectPools.fetch(Vector2::class).set(supernovaAimSpot).sub(center)
        val distance = toSpot.len()
        if (distance == 0f) return
        toSpot.scl(min(SUPERNOVA_AIM_SPEED * ConstVals.PPM * delta, distance) / distance)
        body.setCenter(center.add(toSpot))
    }

    /** True when the star's body fits at each point of the straight flight from [from] to [to], every half body. */
    private fun hasClearFlight(from: Vector2, to: Vector2): Boolean {
        val width = body.getWidth()
        val height = body.getHeight()
        val steps = max(1, MathUtils.ceil(from.dst(to) / (min(width, height) / 2f)))
        val point = GameObjectPools.fetch(Vector2::class)
        for (i in 0..steps) {
            point.set(from).lerp(to, i / steps.toFloat())
            probeArea.set(point.x - width / 2f, point.y - height / 2f, width, height)
            if (blockProbe.overlapsBlockingSolid(probeArea)) return false
        }
        return true
    }

    /** True when a shard centered on [point] would touch a block. */
    private fun isShotBlocked(point: Vector2): Boolean {
        val size = StarknerShard.BODY_SIZE * ConstVals.PPM
        probeArea.set(point.x - size / 2f, point.y - size / 2f, size, size)
        return blockProbe.overlapsBlockingSolid(probeArea)
    }

    private fun burstShards() {
        GameLogger.debug(TAG, "burstShards()")
        services.audio.playSound(SoundAsset.STARKNER_SUPERNOVA_SHOT_SOUND, false)
        val center = body.getCenter()
        for (i in 0 until SUPERNOVA_SHARDS) {
            val shardDirection = starknerShardDirection(i, GameObjectPools.fetch(Vector2::class))
            val directionX = shardDirection.x
            val directionY = shardDirection.y
            val shard = MegaEntityFactory.fetch(StarknerShard::class)!!
            shard.spawn(
                props(
                    ConstKeys.OWNER pairTo this,
                    ConstKeys.POSITION pairTo GameObjectPools.fetch(Vector2::class).set(
                        center.x + directionX * SUPERNOVA_SHARD_START_DISTANCE * ConstVals.PPM,
                        center.y + directionY * SUPERNOVA_SHARD_START_DISTANCE * ConstVals.PPM
                    ),
                    ConstKeys.TRAJECTORY pairTo GameObjectPools.fetch(Vector2::class).set(
                        directionX * SUPERNOVA_SHARD_SPEED * ConstVals.PPM,
                        directionY * SUPERNOVA_SHARD_SPEED * ConstVals.PPM
                    )
                )
            )
        }
    }

    private fun isMoving(which: StarknerMove) = phase == StarknerPhase.MOVE && move == which

    /** 0 is the 1x star; 1 and 2 are the frames of `red_swell` during the supernova. */
    private fun supernovaSizeLevel() = if (isMoving(StarknerMove.SUPERNOVA)) supernova.sizeLevel else 0

    private fun isMeteorBuried() =
        isMoving(StarknerMove.METEOR) && meteor.stage == StarknerMeteor.StarknerMeteorStage.BURIED

    /** True while the meteor star is in its crater: buried, or pulling out until its drawn bottom clears the floor. */
    internal fun isMeteorInGround() = isMeteorBuried() || isMoving(StarknerMove.METEOR) &&
        meteor.stage == StarknerMeteor.StarknerMeteorStage.PULL_OUT &&
        body.getCenter().y - METEOR_STAR_HALF_HEIGHT * NesPixelGrid.PIXEL < meteor.marker.y

    /**
     * Pushes the star out of the block face it touches. The ricochet reflects on it, the twinkle's dash stops, and
     * the homing slides along it.
     */
    private fun onBlockContact(blockShape: IGameShape2D) {
        if (phase != StarknerPhase.MOVE) return
        val activeMove = move
        when {
            activeMove == StarknerMove.RICOCHET || activeMove == StarknerMove.HOMING -> {}
            activeMove == StarknerMove.TWINKLE && twinkle.dashing -> {}
            else -> return
        }
        val center = GameObjectPools.fetch(Vector2::class).set(body.getCenter())
        var normalX = 0f
        var normalY = 0f
        if (center.y >= blockShape.getMaxY() || center.y <= blockShape.getY()) {
            normalY = if (center.y >= blockShape.getMaxY()) 1f else -1f
            center.y = if (normalY > 0f) blockShape.getMaxY() + body.getHeight() / 2f
            else blockShape.getY() - body.getHeight() / 2f
        } else {
            normalX = if (center.x >= (blockShape.getX() + blockShape.getMaxX()) / 2f) 1f else -1f
            center.x = if (normalX > 0f) blockShape.getMaxX() + body.getWidth() / 2f
            else blockShape.getX() - body.getWidth() / 2f
        }
        when (activeMove) {
            StarknerMove.RICOCHET -> {
                if (ricochet.bounce(
                        normalX = normalX,
                        normalY = normalY
                    )
                ) {
                    bounceGlintTime = 0f
                    moveGlintCenter.set(center)
                    services.audio.playSound(SoundAsset.STARKNER_BOUNCE_SOUND, false)
                }
                ricochet.position.set(center)
            }
            StarknerMove.TWINKLE -> {
                twinkle.hitBlock()
                twinkle.position.set(center)
            }
            else -> homing.position.set(center)
        }
        body.setCenter(center)
    }

    private fun spin(delta: Float) {
        spinDegrees += ROTS_PER_SEC * 360f * delta * -facing.value
        turnIndex = starknerDirectionIndex(spinDegrees)
    }

    private fun updateTrail(delta: Float) {
        trailSpriteTimer.update(delta)
        if (!trailSpriteTimer.isFinished()) return
        val trailSprite = MegaEntityFactory.fetch(StarknerTrailSprite::class)!!
        trailSprite.spawn(
            props(
                ConstKeys.STATE pairTo state,
                ConstKeys.POSITION pairTo body.getCenter(),
                ConstKeys.ROTATION pairTo starknerTurnFrame(turnIndex, turnFrame).rotation + direction.rotation
            )
        )
        trailSpriteTimer.reset()
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        body.drawingColor = Color.GRAY

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        val damagerCircle = GameCircle()
        val damagerFixture = Fixture(body, FixtureType.DAMAGER, damagerCircle)
        body.addFixture(damagerFixture)
        debugShapes.add { damagerFixture }

        val damageableCircle = GameCircle()
        val damageableFixture = Fixture(body, FixtureType.DAMAGEABLE, damageableCircle)
        body.addFixture(damageableFixture)
        debugShapes.add { damageableFixture }

        val pullCircle = GameCircle().setRadius(BLACKHOLE_PULL_RANGE * ConstVals.PPM)
        val pullFixture = Fixture(body, FixtureType.FORCE, pullCircle)
        pullFixture.setReceiver(Receivers.VELOCITY_ALTERATION) { fixture, delta, processState ->
            pullAlteration.forceX = 0f
            pullAlteration.forceY = 0f
            val player = fixture.getEntity().asPlayer
            if (player != null && processState == ProcessState.END) playersInCore.removeValue(player, true)
            else if (player != null) {
                val playerBody = fixture.getBody()
                val distance = playerBody.getCenter().dst(body.getCenter()) / ConstVals.PPM
                pullPlayer(player, playerBody, delta)
                fixture.getEntity().getComponent(BlackHolePullLookComponent::class)?.record(
                    center = body.getCenter(),
                    strength = starknerBlackHoleLookStrength(distance),
                    tear = starknerBlackHoleLookTear(distance)
                )
            }
            pullAlteration
        }
        body.addFixture(pullFixture)
        debugShapes.add { if (pullFixture.isActive()) pullFixture else null }

        val blockListenerShape = GameRectangle()
        val blockListener = Fixture(body, FixtureType.CONSUMER, blockListenerShape)
        blockListener.setReceiver(Receivers.FILTER) { fixture -> fixture.getType() == FixtureType.BLOCK }
        blockListener.setReceiver(Receivers.CONSUMER) { state, fixture ->
            if (state != ProcessState.END) onBlockContact(fixture.getShape())
        }
        body.addFixture(blockListener)

        // A star smashes each asteroid it touches; the asteroid's own explosion is the bang. The hole and a star that
        // is gone in its twinkle do not.
        val asteroidSmasher = Fixture(body, FixtureType.CONSUMER, damageableCircle)
        asteroidSmasher.setReceiver(Receivers.FILTER) { fixture ->
            fixture.getType() == FixtureType.PROJECTILE && fixture.getEntity() is Asteroid
        }
        asteroidSmasher.setReceiver(Receivers.CONSUMER) { state, fixture ->
            val asteroid = fixture.getEntity() as Asteroid
            if (state != ProcessState.END && canSmashAsteroids() && asteroid.existenceState.liveAfterUpdate)
                asteroid.explodeAndDie()
        }
        body.addFixture(asteroidSmasher)

        body.preProcess.put(ConstKeys.DEFAULT) {
            val radius = body.getWidth() / 2f * SUPERNOVA_SIZE_SCALES[supernovaSizeLevel()]
            damageableCircle.setRadius(radius)
            val blackHole = state == StarknerState.BLACKHOLE
            damagerCircle.setRadius(if (blackHole) BLACKHOLE_DAMAGE_RADIUS * ConstVals.PPM else radius)
            damagerFixture.setActive(!blackHole || blackHoleOpen)
            pullFixture.setActive(blackHoleOpen)
            blockListenerShape.setSize(body.getWidth(), body.getHeight())
        }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    override fun defineSpritesComponent(): SpritesComponent {
        val builder = SpritesComponentBuilder()
            .sprite(RING_KEY, GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 4)))
            .preProcess { _, sprite -> drawRing(sprite) }
            .sprite(TAG, GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, STAR_PRIORITY)))
            .preProcess { _, sprite -> drawStar(sprite) }
        for (i in 0 until GLINT_DIAGONALS_X.size) builder
            .sprite("$GLINT_KEY_PREFIX$i", GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 6)))
            .preProcess { _, sprite -> drawGlint(i, sprite) }
        builder
            .sprite(MOVE_GLINT_KEY, GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 6)))
            .preProcess { _, sprite -> drawMoveGlint(sprite) }
            .sprite(MARKER_KEY, GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 6)))
            .preProcess { _, sprite -> drawMeteorMarker(sprite) }
        for (i in 0 until DASH_TELL_DOTS) builder
            .sprite("$DASH_TELL_KEY_PREFIX$i", GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 6)))
            .preProcess { _, sprite -> drawDashTellDot(i, sprite) }
        for (i in 0 until AURA_DOTS) builder
            .sprite("$AURA_KEY_PREFIX$i", GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, AURA_PRIORITY)))
            .preProcess { _, sprite -> drawAuraDot(i, sprite) }
        return builder.build()
    }

    private fun drawStar(sprite: GameSprite) {
        val size = when {
            state == StarknerState.BLACKHOLE -> BLACKHOLE_SPRITE_SIZE
            supernovaSizeLevel() > 0 && !supernova.flashing -> 5f
            else -> 2.5f
        }
        sprite.setSize(size * ConstVals.PPM)
        sprite.priority.section = if (isMeteorInGround()) DrawingSection.BACKGROUND else DrawingSection.PLAYGROUND
        sprite.priority.value = if (state == StarknerState.BLACKHOLE) BLACKHOLE_PRIORITY else STAR_PRIORITY
        sprite.setCenter(NesPixelGrid.snap(drawCenter()))
        sprite.setOriginCenter()
        if (!services.clock.paused) updateDrawnTurn()
        sprite.rotation = drawnRotation
        sprite.setFlip(drawnFlipX, false)
        sprite.hidden = damageBlink || twinkleStarLevel() == TWINKLE_HIDDEN_LEVEL
    }

    private fun updateDrawnTurn() {
        when {
            phase == StarknerPhase.PANIC || (phase == StarknerPhase.MOVE && moveTurnsStar()) -> {
                starknerTurnFrame(turnIndex, turnFrame)
                drawnRotation = turnFrame.rotation + direction.rotation
                drawnFlipX = turnFrame.flipX
            }
            phase == StarknerPhase.TELEGRAPH && state == StarknerState.BLUE -> {
                drawnRotation = if (telegraphTargetVertical) 90f else 0f
                drawnFlipX = false
            }
            else -> {
                drawnRotation = direction.rotation
                drawnFlipX = isFacing(Facing.RIGHT)
            }
        }
    }

    /**
     * True while the move turns the star through its 16 directions. In the other move frames the star faces the player
     * as it does at rest; drawn from turn index 0, it faced left there.
     */
    private fun moveTurnsStar() = when (move) {
        StarknerMove.SUPERNOVA -> false
        StarknerMove.TWINKLE -> twinkle.dashing
        StarknerMove.METEOR -> meteor.stage == StarknerMeteor.StarknerMeteorStage.RISE ||
            meteor.stage == StarknerMeteor.StarknerMeteorStage.FALL
        else -> true
    }

    /** The body center plus the lean or shake of the wind-up or the twinkle's hold, in whole NES px; a pool scratch. */
    private fun drawCenter(): Vector2 {
        val center = GameObjectPools.fetch(Vector2::class).set(body.getCenter())
        if (phase == StarknerPhase.MOVE && move == StarknerMove.TWINKLE) addTwinkleHoldJitter(center)
        if (isMeteorBuried() && meteor.time >= METEOR_WIGGLE_START &&
            MathUtils.floor(meteor.time / METEOR_WIGGLE_STEP) % 2 == 1
        ) center.x += NesPixelGrid.PIXEL
        if (phase != StarknerPhase.TELEGRAPH) return center
        val time = telegraphTimer.time
        when (state) {
            StarknerState.BLUE -> {
                val lean = starknerBlueTelegraphLean(time) * telegraphTargetSign * NesPixelGrid.PIXEL
                if (telegraphTargetVertical) center.y += lean else center.x += lean
            }
            StarknerState.RED -> center.x += starknerRedTelegraphVibration(time) * NesPixelGrid.PIXEL
            else -> {}
        }
        return center
    }

    private fun addTwinkleHoldJitter(center: Vector2) {
        val step = twinkle.stageStep
        if (twinkle.stage != StarknerTwinkle.StarknerTwinkleStage.HOLD || step < TWINKLE_HOLD_JITTER_START_STEP ||
            !twinkleBlinkOn(step)
        ) return
        val toTarget = twinkle.dashDirection
        if (abs(toTarget.x) >= abs(toTarget.y)) center.x -= Math.signum(toTarget.x) * NesPixelGrid.PIXEL
        else center.y -= Math.signum(toTarget.y) * NesPixelGrid.PIXEL
    }

    private fun drawRing(sprite: GameSprite) {
        val swelling = isMoving(StarknerMove.SUPERNOVA) &&
            supernova.stage == StarknerSupernova.StarknerSupernovaStage.SWELL
        val blinkOn = if (swelling) starknerFadeBlinkOn(supernova.time, SUPERNOVA_SWELL_TIME)
        else starknerFadeBlinkOn(telegraphTimer.time, RED_TELEGRAPH_DUR)
        sprite.hidden = !blinkOn || (!swelling && (phase != StarknerPhase.TELEGRAPH || state != StarknerState.RED))
        if (sprite.hidden) return
        val frame = if (swelling) supernova.ringFrame else starknerRedRingFrame(telegraphTimer.time)
        sprite.setRegion(ringFrames[frame])
        sprite.setSize(RED_RING_CELL * NesPixelGrid.PIXEL)
        sprite.setCenter(NesPixelGrid.snap(drawCenter()))
    }

    private fun drawGlint(index: Int, sprite: GameSprite) {
        val time = telegraphTimer.time
        sprite.hidden = phase != StarknerPhase.TELEGRAPH || state != StarknerState.YELLOW ||
            !starknerFadeBlinkOn(time, YELLOW_TELEGRAPH_DUR)
        if (sprite.hidden) return
        sprite.setRegion(glintFrames[starknerYellowGlintFrame(time)])
        sprite.setSize(GLINT_CELL * NesPixelGrid.PIXEL)
        val distance = starknerYellowGlintDistance(time) * NesPixelGrid.PIXEL
        val center = GameObjectPools.fetch(Vector2::class).set(body.getCenter())
        center.x += GLINT_DIAGONALS_X[index] * distance
        center.y += GLINT_DIAGONALS_Y[index] * distance
        sprite.setCenter(NesPixelGrid.snap(center))
    }

    private fun drawMoveGlint(sprite: GameSprite) {
        sprite.hidden = phase != StarknerPhase.MOVE || moveGlintSize <= 0
        if (sprite.hidden) return
        sprite.setRegion(glintFrames[min(moveGlintSize, GLINT_FRAMES) - 1])
        sprite.setSize(GLINT_CELL * NesPixelGrid.PIXEL)
        sprite.setCenter(NesPixelGrid.snap(GameObjectPools.fetch(Vector2::class).set(moveGlintCenter)))
    }

    private fun drawMeteorMarker(sprite: GameSprite) {
        sprite.hidden = !isMoving(StarknerMove.METEOR) || !meteor.markerSet || !meteorMarkerBlinkOn() ||
            meteor.stage.ordinal > StarknerMeteor.StarknerMeteorStage.FALL.ordinal
        if (sprite.hidden) return
        sprite.setRegion(glintFrames[METEOR_MARKER_GLINT_FRAME])
        sprite.setSize(GLINT_CELL * NesPixelGrid.PIXEL)
        val spot = GameObjectPools.fetch(Vector2::class).set(meteor.marker)
        spot.y += sprite.height / 2f
        sprite.setCenter(NesPixelGrid.snap(spot))
    }

    private fun drawDashTellDot(index: Int, sprite: GameSprite) {
        val distance = (DASH_TELL_GAP + index * DASH_TELL_SPACING) * NesPixelGrid.PIXEL
        sprite.hidden = dashTellLength <= 0f || distance > dashTellLength ||
            MathUtils.floor(dashTellTime / DASH_TELL_BLINK_STEP) % 2 == 1
        if (sprite.hidden) return
        sprite.setRegion(dashTellDot!!)
        sprite.setSize(DASH_TELL_DOT_SIZE * NesPixelGrid.PIXEL)
        val spot = GameObjectPools.fetch(Vector2::class).set(dashTellStart).mulAdd(dashTellDirection, distance)
        sprite.setCenter(NesPixelGrid.snap(spot))
    }

    /** A dot of the ring that marks the pull range while the black hole is open; the ring turns slowly. */
    private fun drawAuraDot(index: Int, sprite: GameSprite) {
        sprite.hidden = !blackHoleOpen
        if (sprite.hidden) return
        sprite.setRegion(auraDot!!)
        sprite.setSize(AURA_DOT_SIZE * NesPixelGrid.PIXEL)
        sprite.setColor(AURA_TINT)
        val degrees = index * 360f / AURA_DOTS + stateTimer.time * AURA_TURN_DEGREES_PER_SEC
        val radius = BLACKHOLE_PULL_RANGE * ConstVals.PPM
        val spot = GameObjectPools.fetch(Vector2::class).set(body.getCenter())
            .add(MathUtils.cosDeg(degrees) * radius, MathUtils.sinDeg(degrees) * radius)
        sprite.setCenter(NesPixelGrid.snap(spot))
    }

    private fun meteorMarkerBlinkOn(): Boolean {
        val time = meteor.markerTime
        val halfPeriod = if (time < METEOR_MARKER_FAST_START) METEOR_MARKER_SLOW_BLINK else METEOR_MARKER_FAST_BLINK
        return MathUtils.floor(time / halfPeriod) % 2 == 0
    }

    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .key(TAG)
        .animator(
            AnimatorBuilder()
                .setKeySupplier key@{
                    if (state == StarknerState.BLACKHOLE) {
                        val time = stateTimer.time
                        if (time < BLACKHOLE_FADE_DUR) return@key "blackhole_appear"
                        if (time > stateTimer.duration - BLACKHOLE_FADE_DUR) return@key "blackhole_disappear"
                    }
                    return@key when (phase) {
                        StarknerPhase.TELEGRAPH -> telegraphKey()
                        StarknerPhase.PANIC -> TURN_KEYS[state.ordinal][starknerTurnFrame(turnIndex, turnFrame).frame]
                        StarknerPhase.MOVE -> {
                            val level = twinkleStarLevel()
                            when {
                                move == StarknerMove.ORBIT && orbit.flashing -> "blue_flash"
                                move == StarknerMove.SUPERNOVA -> when {
                                    supernova.flashing -> "red_flash"
                                    supernova.sizeLevel > 0 -> SWELL_KEYS[supernova.sizeLevel - 1]
                                    else -> STATE_KEYS[state.ordinal]
                                }
                                level in 1..SHRINK_FRAMES -> SHRINK_KEYS[level - 1]
                                else -> TURN_KEYS[state.ordinal][starknerTurnFrame(turnIndex, turnFrame).frame]
                            }
                        }
                        else -> STATE_KEYS[state.ordinal]
                    }
                }
                .applyToAnimations { animations ->
                    animDefs.forEach { entry ->
                        val key = entry.key
                        val (rows, columns, durations, loop) = entry.value
                        animations.put(key, Animation(regions[key], rows, columns, durations, loop))
                    }
                    turnDefs.forEach { entry ->
                        val stage = entry.key.name.lowercase()
                        val (rows, columns, durations, loop) = entry.value
                        val angles = regions["${stage}_turn"].splitAndFlatten(TURN_ANGLE_FRAMES, 1, Array())
                        for (angle in 0 until TURN_ANGLE_FRAMES) animations.put(
                            "${stage}_turn_$angle",
                            Animation(angles[angle], rows, columns, durations, loop)
                        )
                    }
                    val shrinkFrames = regions[SHRINK_REGION_KEY].splitAndFlatten(SHRINK_FRAMES, 1, Array())
                    for (i in 0 until SHRINK_FRAMES) animations.put(SHRINK_KEYS[i], Animation(shrinkFrames[i]))
                    val swellFrames = regions[SWELL_REGION_KEY].splitAndFlatten(SWELL_FRAMES, 1, Array())
                    for (i in 0 until SWELL_FRAMES) animations.put(SWELL_KEYS[i], Animation(swellFrames[i]))
                }
                .build()
        )
        .build()

    private fun telegraphKey(): String {
        val time = telegraphTimer.time
        return when (state) {
            StarknerState.BLUE -> when (starknerBlueTelegraphPose(time)) {
                StarknerBlueTelegraphPose.SQUASH -> "blue_squash"
                StarknerBlueTelegraphPose.REST -> "blue"
                StarknerBlueTelegraphPose.STRETCH -> "blue_stretch"
                StarknerBlueTelegraphPose.FLASH -> "blue_flash"
            }
            StarknerState.YELLOW -> if (starknerYellowTelegraphFlashing(time)) "yellow_flash" else "yellow"
            StarknerState.RED -> if (starknerRedTelegraphFlashing(time)) "red_flash" else "red"
            else -> STATE_KEYS[state.ordinal]
        }
    }
}

/**
 * The black hole's pull in tiles per second at [distance] tiles from its center: strongest at the center, falling
 * off with the square of the distance to [Starkner.BLACKHOLE_PULL_RING_SPEED] just inside
 * [Starkner.BLACKHOLE_PULL_RANGE], and 0 from there on.
 */
internal fun starknerBlackHolePullSpeed(distance: Float): Float {
    if (distance >= Starkner.BLACKHOLE_PULL_RANGE) return 0f
    val left = 1f - distance / Starkner.BLACKHOLE_PULL_RANGE
    return Starkner.BLACKHOLE_PULL_RING_SPEED +
        (Starkner.BLACKHOLE_PULL_MAX_SPEED - Starkner.BLACKHOLE_PULL_RING_SPEED) * left * left
}

/**
 * How much of the pull's look on a player's sprite at [distance] tiles is a tear in place: 1 in the core, falling to 0
 * at [Starkner.BLACKHOLE_LOOK_TEAR_RANGE], so the sprite stops sliding toward the hole where the slide would pass it.
 */
internal fun starknerBlackHoleLookTear(distance: Float) = MathUtils.clamp(
    (Starkner.BLACKHOLE_LOOK_TEAR_RANGE - distance) /
        (Starkner.BLACKHOLE_LOOK_TEAR_RANGE - Starkner.BLACKHOLE_CORE_RADIUS),
    0f,
    1f
)

/** The strength of the pull's look on a player's sprite at [distance] tiles: 1 at the core edge, 0 at the range. */
internal fun starknerBlackHoleLookStrength(distance: Float) = MathUtils.clamp(
    (Starkner.BLACKHOLE_PULL_RANGE - distance) / (Starkner.BLACKHOLE_PULL_RANGE - Starkner.BLACKHOLE_CORE_RADIUS),
    0f,
    1f
)
