package com.megaman.maverick.game.entities.bosses

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.Sprite
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Interpolation
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.badlogic.gdx.utils.OrderedMap
import com.badlogic.gdx.utils.Queue
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.UtilMethods
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.extensions.*
import com.maverick.game.engine.common.interfaces.IFaceable
import com.maverick.game.engine.common.interfaces.Initializable
import com.maverick.game.engine.common.interfaces.Resettable
import com.maverick.game.engine.common.interfaces.Updatable
import com.maverick.game.engine.common.objects.Matrix
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.shapes.IGameShape2D
import com.maverick.game.engine.common.time.TimeMarkedRunnable
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.containsRegion
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.entities.facing
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.locks.lock
import com.maverick.game.engine.players.all
import com.maverick.game.engine.players.forEach
import com.maverick.game.engine.state.EnumStateMachineBuilder
import com.maverick.game.engine.state.StateMachine
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.maverick.game.engine.world.body.IFixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.animations.AnimationDef
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.drawables.backgrounds.HangarLights
import com.megaman.maverick.game.drawables.ui.BossBitsBar
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.blocks.WilyArenaGround
import com.megaman.maverick.game.entities.blocks.WilyArenaPlatform
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss.Phase1ConstVals.FLY_IN_RETRO_LEAD
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss.Phase1ConstVals.FLY_IN_SLOW_DOWN_DISTANCE
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss.Phase1ConstVals.MAX_FLY_BYS
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss.Phase1ConstVals.OFF_SCREEN_BUFFER
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss.Phase1ConstVals.STATE_QUEUE_MAX_SIZE
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyCapsuleAttackPattern
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyCapsuleBarrelMount
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyCapsuleCannonStrip
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyCapsuleCannons
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyCapsuleHitShapes
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyCapsuleFx
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyCapsuleFxStrip
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyCapsuleDiveGrab
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyCapsuleCard
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyCapsuleHealthStage
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyCapsuleHullMotion
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyCapsuleJetFlame
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyCapsuleLight
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyCapsuleOrbSpots
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyCapsuleOrbVolley
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyCapsuleSlingshot
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyCapsuleSlingshotPoint
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyCapsuleStations
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyCapsuleTells
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyCapsuleWalkGait
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyCapsuleWalkSpot
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyHullAlpha
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyLazorVolley
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyPlayerSilhouette
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyPlasmaVolleyPattern
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyPlasmaVolleys
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyShipBreakup
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyShipBreakupBox
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyShipBreakupEffect
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyShipBreakupEvent
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyShipBreakupEventType
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyShipBreakupTimeline
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyShipBurstDirection
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyShipBurstSoundGate
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyShipFlameStrip
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyShipFlameTier
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyShipFlightFx
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyShipFxStrip
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyShipHitboxes
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyShipLight
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyShipMotion
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyShipThrusterCase
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyShipThrusterFlame
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyShipThrusters
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechAttackPattern
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechBreakup
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechBreakupPart
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechCard
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechCubeFormation
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechCubePrinter
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechCubePrinterPhase
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistLane
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistMotion
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistRam
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechHangarSprite
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechHeadFall
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechHeadFlame
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechHealthStage
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechJawPlate
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechJawPlatePhase
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechElectricAim
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistWaveCourse
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechMouthBarrel
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechLobs
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechMouthOrbs
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechMouthPattern
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechPartTell
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechPose
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechPrinterGlowSprite
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechRamKind
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechSide
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechSortie
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechStandUp
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechTellPart
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyVolleyWarmUp
import com.megaman.maverick.game.entities.contracts.AbstractBoss
import com.megaman.maverick.game.entities.contracts.IFreezableEntity
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.damaged
import com.megaman.maverick.game.entities.decorations.WarningSign
import com.megaman.maverick.game.entities.decorations.WilyCapsuleArmBreakup
import com.megaman.maverick.game.entities.decorations.WilyFlightArrow
import com.megaman.maverick.game.entities.decorations.WilyMechDestruction
import com.megaman.maverick.game.entities.decorations.WilyMechSilhouette
import com.megaman.maverick.game.entities.decorations.WilyShipDebris
import com.megaman.maverick.game.entities.explosions.Explosion
import com.megaman.maverick.game.entities.explosions.WilySwoopEruption
import com.megaman.maverick.game.entities.hazards.WilyCapsuleBarrel
import com.megaman.maverick.game.entities.hazards.WilyCapsuleTentacle
import com.megaman.maverick.game.entities.hazards.WilyDeathPlaneLazor
import com.megaman.maverick.game.entities.hazards.WilyMechFist
import com.megaman.maverick.game.entities.hazards.WilyMechFistState
import com.megaman.maverick.game.entities.hazards.WilyPlaneBody
import com.megaman.maverick.game.entities.projectiles.Axe
import com.megaman.maverick.game.entities.projectiles.MoonScythe
import com.megaman.maverick.game.entities.projectiles.WilyCapsuleOrb
import com.megaman.maverick.game.entities.projectiles.Bullet
import com.megaman.maverick.game.entities.projectiles.HomingMissile
import com.megaman.maverick.game.entities.projectiles.WilyPlaneBomb
import com.megaman.maverick.game.entities.projectiles.WilyMechCube
import com.megaman.maverick.game.entities.projectiles.WilyMechCubeState
import com.megaman.maverick.game.entities.projectiles.WilyMechBurstOrb
import com.megaman.maverick.game.entities.projectiles.WilyMechBurstOrbKind
import com.megaman.maverick.game.entities.projectiles.WilyMechElectricOrb
import com.megaman.maverick.game.entities.projectiles.WilyMechElectricOrbState
import com.megaman.maverick.game.entities.projectiles.WilyPlasmaPellet
import com.megaman.maverick.game.entities.special.DrWily
import com.megaman.maverick.game.entities.utils.FreezableEntityHandler
import com.megaman.maverick.game.entities.utils.hardMode
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.lights.LightSourceUtils
import com.megaman.maverick.game.locks.MegaLockGroup
import com.megaman.maverick.game.locks.MegaLockReason
import com.megaman.maverick.game.players.asPlayer
import com.megaman.maverick.game.players.bodyOverGround
import com.megaman.maverick.game.updatables.VisualUpdatesComponent
import com.megaman.maverick.game.utils.AnimationUtils
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.MegaUtilMethods
import com.megaman.maverick.game.utils.OwnedArray
import com.megaman.maverick.game.utils.extensions.getBoundingRectangle
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.utils.extensions.getPositionPoint
import com.megaman.maverick.game.utils.extensions.getRotatedBounds
import com.megaman.maverick.game.world.body.*
import com.megaman.maverick.game.world.body.getCenter
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

class WilyFinalBoss(services: MegaServices) :
    AbstractBoss(
        services = services,
        defeatDur = WilyMechBreakup.WILY_EXIT_TIME
    ), IAnimatedEntity, IFreezableEntity {

    companion object {
        const val TAG = "WilyFinalBoss"

        /** The spawn prop of the phase that the fight starts at: 1 (the default), 2 or 3, for a phase's test room. */
        const val START_PHASE = "${ConstKeys.START}_${ConstKeys.PHASE}"

        /** A block with its bottom this close to the top of the room is the ceiling. */
        private const val CEILING_MAX_DEPTH = 1.5f * ConstVals.PPM

        private const val REST_MAX_STEP_MOVE = 0.01f * ConstVals.PPM

        private const val LAZOR_MUZZLE_LEFT = "lazor_muzzle_left"
        private const val LAZOR_MUZZLE_RIGHT = "lazor_muzzle_right"
        private const val LAZOR_MUZZLE_CHARGE = "muzzle_charge"
        private const val LAZOR_MUZZLE_IGNITE = "muzzle_ignite"
        private const val LAZOR_MUZZLE_SUSTAIN = "muzzle_sustain"
        private const val LAZOR_MUZZLE_FRAMES = 4
        private const val LAZOR_MUZZLE_FRAME_DUR = 0.05f

        /** The warm-up glow in the mouth before a pellet volley ([WilyVolleyWarmUp]). */
        const val MOUTH_GLOW = "mouth_glow"
        private const val MOUTH_GLOW_REGION = "phase_1/mouth_glow"
        private const val PRINTER_GLOW = "printer_glow"
        private const val VOLLEY_MOUTH = "volley_mouth"
        private val mouthGlowFrames = Array<TextureRegion>()

        /** The same glow before an electric orb of phase 3: the cells and the clock of [MOUTH_GLOW_REGION]. */
        private const val ELECTRIC_GLOW_REGION = "phase_3/electric_orb/charge"
        private val electricGlowFrames = Array<TextureRegion>()
        private val flightFxFrames = ObjectMap<WilyShipFxStrip, Array<TextureRegion>>()
        private const val FX_BOOM = "fx_boom"
        private const val FX_SHOCK_ARC = "fx_shock_arc"
        private val FX_AFTERIMAGES = Array<String>()
            .also { keys -> repeat(WilyShipFlightFx.AFTERIMAGE_COUNT) { keys.add("fx_afterimage_$it") } }
        private val FX_STREAKS = Array<String>()
            .also { keys -> repeat(WilyShipFlightFx.STREAK_COUNT) { keys.add("fx_streak_$it") } }

        const val THRUSTER_LEFT_POD = "thruster_left_pod"
        const val THRUSTER_RIGHT_POD = "thruster_right_pod"

        /** The cannon art over the hull's holes ([WilyCapsuleCannons]); the bottom hole fires only in phase 3. */
        const val CANNON_LEFT = "cannon_left"
        const val CANNON_RIGHT = "cannon_right"
        const val CANNON_BOTTOM = "cannon_bottom"
        private val cannonFrames = ObjectMap<WilyCapsuleCannonStrip, Array<TextureRegion>>()

        /**
         * The barrels (`WilyCapsuleBarrel`) and their debris in phase 2: over the hull (3), under an orb in a hole (5).
         */
        const val CAPSULE_BARREL_DRAW_VALUE = 4

        /**
         * The capsule's jets, under the hull with the phase 1 pods (2), and its damage effects ([WilyCapsuleFx]), over
         * the barrels with the cannon art (6); docked in phase 3 the effects go with the head damage.
         */
        const val CAPSULE_JET_LEFT = "capsule_jet_left"
        const val CAPSULE_JET_RIGHT = "capsule_jet_right"
        const val CAPSULE_HIT_SPARK = "capsule_hit_spark"
        val CAPSULE_SMOKE_KEYS = Array<String>()
            .also { keys -> repeat(WilyCapsuleFx.SMOKE_SLOTS) { keys.add("capsule_smoke_$it") } }
        val CAPSULE_BACKFIRE_KEYS = gdxArrayOf("capsule_backfire_left", "capsule_backfire_right")
        val CAPSULE_GHOST_KEYS = Array<String>()
            .also { keys -> repeat(Phase2ConstVals.SLINGSHOT_GHOSTS) { keys.add("capsule_ghost_$it") } }
        private const val CAPSULE_GHOST_ALPHA = 0.45f
        private const val CAPSULE_JET_DRAW_VALUE = 2
        private const val CAPSULE_FX_DRAW_VALUE = 6
        private val capsuleFxFrames = ObjectMap<WilyCapsuleFxStrip, Array<TextureRegion>>()

        /** The glass over Dr. Wily, one 128 px square cell over each face of phases 2 and 3. */
        private const val GLASS_REGION = "phase_2/glass"
        private var glassRegion: TextureRegion? = null

        /** The steam over the two hull vents in the phase 2 collapse; the left vent runs [STEAM_LEFT_FRAMES_LATE] late. */
        const val STEAM_RIGHT_VENT = "steam_right_vent"
        const val STEAM_LEFT_VENT = "steam_left_vent"
        private const val STEAM_REGION = "phase_2/fx/steam"
        private const val STEAM_FRAMES = 4
        private const val STEAM_FRAME_WIDTH = 32
        private const val STEAM_FRAME_HEIGHT = 48
        private const val STEAM_FRAME_DUR = 0.1f
        private const val STEAM_LEFT_FRAMES_LATE = 2

        /** The bottom center of each steam frame, in game px from the hull sprite center. */
        private const val STEAM_RIGHT_VENT_X = 76f
        private const val STEAM_RIGHT_VENT_Y = 54f
        private const val STEAM_LEFT_VENT_X = -88f
        private const val STEAM_LEFT_VENT_Y = 64f
        private val steamFrames = Array<TextureRegion>()

        /** The mech body in the hangar background, behind the tiles ([WilyMechPose]). */
        const val MECH_BODY = "mech_body"
        const val MECH_SPIKE_LEFT = "mech_spike_left"
        const val MECH_SPIKE_RIGHT = "mech_spike_right"
        const val JAW_PLATE = "jaw_plate"
        const val MECH_REACTOR_GLOW = "mech_reactor_glow"
        const val MECH_BODY_DAMAGE = "mech_body_damage"
        const val HEAD_DAMAGE = "head_damage"
        const val JAW_SPARK = "jaw_spark"
        const val MOUTH_BARREL = "mouth_barrel"
        private val mechBodyLightFrames = Array<TextureRegion>()
        private val mechSpikeLightFrames = Array<TextureRegion>()

        /** The plate's frames of all damage levels: frame f of level n at n * [WilyMechJawPlate.FRAMES] + f. */
        private val jawPlateFrames = Array<TextureRegion>()
        private val reactorGlowFrames = Array<TextureRegion>()

        /** Damage overlays: index 0 is level 1, index 1 is level 2. */
        private val mechBodyDamageFrames = Array<TextureRegion>()
        private val headDamageFrames = Array<TextureRegion>()
        private val jawSparkFrames = Array<TextureRegion>()
        private val mouthBarrelFrames = Array<TextureRegion>()

        /** The white screen flash of the stand-up ([WilyMechStandUp.flashAlpha]): over the whole game camera view. */
        const val SCREEN_FLASH = "screen_flash"
        private const val SCREEN_FLASH_PRIORITY = 20
        private const val SCREEN_FLASH_REGION = "white"

        private val jawPlateLightFrames = Array<TextureRegion>()

        private const val MECH_SHAKE_DUR = 0.4f
        private const val MECH_SHAKE_INTERVAL = 0.05f
        private const val MECH_SHAKE = 0.003f

        private val BREAKUP_FLAME_KEYS = Array(WilyShipBreakup.SHIP_FLAMES.size) { "breakup_flame_$it" }
        private val FALLEN_HEAD_FLAME_KEYS = Array(WilyMechHeadFall.FLAMES.size / 2) { "fallen_head_flame_$it" }
        private val breakupFlameFrames = Array<TextureRegion>()

        /** Kept out of [animDefs]: the stage frames are indexed regions of one name ([WilyShipBreakup.STAGE_REGION]). */
        private val breakupAnimDefs = ObjectMap<String, AnimationDef>().also { defs ->
            for (stage in 1..WilyShipBreakup.LAST_STAGE) defs.put(
                WilyShipBreakup.STAGE_KEYS[stage],
                AnimationDef(
                    rows = WilyShipBreakup.STAGE_FRAMES,
                    cols = 1,
                    duration = WilyShipBreakup.STAGE_FRAME_DUR,
                    loop = true
                )
            )
        }

        private const val WILY_DEATH_PLANE_SPRITE_WIDTH = 16f
        private const val WILY_DEATH_PLANE_SPRITE_HEIGHT = 16f

        private const val WILY_PHASE_2_SPRITE_WIDTH = 8f
        private const val WILY_PHASE_2_SPRITE_HEIGHT = 8f

        /** The ship frame is drawn centered this far (tiles) above the body center. */
        private const val SHIP_DRAW_ABOVE_BODY = 0.5f

        private const val SHIP_FLAME_DRAW_VALUE = 2

        private const val FREEZE_DUR = 0.75f

        private const val PHASE_1_DAMAGE_SCALAR = 2

        /** The touch of a player's needle spin costs as much as one of its needles. */
        private const val SPIN_DAMAGE = 2

        private val regions = ObjectMap<String, TextureRegion>()

        private val animDefs = orderedMapOf(
            "phase_1/fly_by" pairTo AnimationDef(),
            "phase_1/hover" pairTo AnimationDef(),
            "phase_1/open_hatch" pairTo AnimationDef(),
            "phase_1/shoot_missiles" pairTo missileAnimDef(),
            "phase_1/shoot_missiles_up" pairTo missileAnimDef(),
            "phase_1/swoop" pairTo AnimationDef(
                rows = 5,
                cols = 2,
                durations = gdxFilledArrayOf(10, 0.05f).also { it[0] = 0.25f },
                loop = false
            ),
            "phase_1/tilt" pairTo AnimationDef(),
            "phase_1/fly_out" pairTo AnimationDef(2, 1, 0.05f, false),
            "phase_1/open_mouth" pairTo AnimationDef(
                rows = 5,
                cols = 1,
                durations = gdxFilledArrayOf(5, 0.05f).also { it[2] = 0.25f },
                loop = false
            ),
            "phase_1/$VOLLEY_MOUTH" pairTo AnimationDef(
                rows = 5,
                cols = 1,
                durations = gdxFilledArrayOf(5, 0.05f).also { it[2] = WilyVolleyWarmUp.SHIP_JAW_DUR - 0.2f },
                loop = false
            ),
            "phase_2/hover" pairTo AnimationDef(3, 1, gdxArrayOf(0.5f, 0.1f, 0.1f), true),
            "phase_2/angry" pairTo AnimationDef(3, 1, 0.1f, true),
            "phase_2/laugh" pairTo AnimationDef(2, 1, 0.1f, true),
            "phase_2/scared" pairTo AnimationDef(2, 1, 0.1f, true),
            "phase_2/strained" pairTo AnimationDef(2, 1, 0.1f, true),
            "phase_2/frozen" pairTo AnimationDef(),
            "phase_2/collapse" pairTo AnimationDef(2, 1, 0.2f, true),
            "phase_3/hover" pairTo AnimationDef(3, 1, gdxArrayOf(0.5f, 0.1f, 0.1f), true),
            "phase_3/angry" pairTo AnimationDef(3, 1, 0.1f, true),
            "phase_3/laugh" pairTo AnimationDef(2, 1, 0.1f, true),
            "phase_3/scared" pairTo AnimationDef(2, 1, 0.1f, true),
            "phase_3/frozen" pairTo AnimationDef(),
        )

        /** The volley jaw has the frames of `open_mouth`, which the roar keeps with its own timing. */
        private val ANIM_DEF_REGIONS = objectMapOf("phase_1/$VOLLEY_MOUTH" pairTo "phase_1/open_mouth")

        private val PHASE_1_STATE_KEYS = WilyPhase1State.entries.map { it.name.lowercase() }.toTypedArray()
        private val ANIMATION_KEYS = WilyFinalBossPhase.entries.map { ObjectMap<String, String>() }.toTypedArray()
        private val FROZEN_SUFFIXES = ObjectMap<String, String>()

        /** Kept out of [animDefs]: init() adds a `_frozen` def for each key there whose frozen region exists. */
        private val thrusterAnimDefs = ObjectMap<String, AnimationDef>().also { defs ->
            for (strip in WilyShipFlameStrip.entries) for (tier in WilyShipFlameTier.entries) defs.put(
                WilyShipThrusters.animKey(
                    strip = strip,
                    tier = tier
                ),
                AnimationDef(
                    rows = 1,
                    cols = WilyShipThrusters.FRAME_COUNT,
                    duration = WilyShipThrusters.FRAME_DUR,
                    loop = true
                )
            )
        }

        /** The steam frame at [time] into the collapse, for a vent that starts [framesLate] frames later. */
        fun steamFrame(time: Float, framesLate: Int) =
            Math.floorMod((time / STEAM_FRAME_DUR).toInt() - framesLate, STEAM_FRAMES)

        /**
         * Jaw opens (frames 0-4), the 4 missiles load one by one (5-9), push out (10), fire and embers (11-12), the
         * empty holes hold (13), the jaw closes (14-17). The real missiles spawn as frame 11 starts, at
         * [Phase1ConstVals.MISSILE_SPAWN_TIME].
         */
        private fun missileAnimDef() = AnimationDef(
            rows = 3,
            cols = 6,
            durations = gdxFilledArrayOf(18, 0.05f).also {
                it[13] = 0.75f
                for (i in 14 until 18) it[i] = 0.1f
            },
            loop = false
        )

        private fun animationKey(phase: WilyFinalBossPhase, suffix: String): String {
            val keys = ANIMATION_KEYS[phase.ordinal]
            return keys.get(suffix) ?: "${phase.name.lowercase()}/$suffix".also { keys.put(suffix, it) }
        }

        private fun frozenSuffix(suffix: String) =
            FROZEN_SUFFIXES.get(suffix) ?: "${suffix}_frozen".also { FROZEN_SUFFIXES.put(suffix, it) }
    }

    private enum class WilyFinalBossPhase { PHASE_1, PHASE_2, PHASE_3 }

    private enum class WilyPhase1State {
        SWOOP, HOVER, FLY_IN, FLY_BY, FLY_OUT, FIRE_LAZORS, SHOOT_MISSILES, DROP_BOMB, ROAR, PELLET_BARRAGE
    }

    private enum class WilyPhase2State {
        HOVER, REST, PREPARE, LUNGE, DIVE, PIN, CHARGE, SLINGSHOT, WALK, FRENZY_ROAR, COLLAPSE
    }

    private enum class WilyPhase3State {
        IDLE, ATTACK_TELL, PUNCH, RAM, SLAM, SLAM_PUNCH, DOUBLE_PUNCH, CUBES, CUBES_SLAM, MOUTH_ORBS,
        PALM_EYE, TAUNT
    }

    private enum class WilyPhaseTransState { INIT, FLY_UP, PAUSE, POST_PAUSE, END }

    override var damageNegotiator = object : BossDamageNegotiator() {

        override fun get(damager: IDamagerEntity): Int {
            if (damager is Bullet) return 1
            if (damager.asPlayer != null) return SPIN_DAMAGE
            if (currentPhase == WilyFinalBossPhase.PHASE_2 && (damager is Axe || damager is MoonScythe)) return 1
            val actualDamage = super.get(damager)
            return if (actualDamage == 1) 2 else actualDamage
        }
    }

    /**
     * One group per WilyFinalBossPhase, in its order: the END of each phase transition starts the next group, so the
     * group index follows the phase only from that END on (health stays 0 until then).
     */
    override val healthBarRegionsByGroup = gdxArrayOf(
        gdxArrayOf(ConstKeys.STANDARD, BossBitsBar.PHASE_2_BITS),
        gdxArrayOf(ConstKeys.STANDARD),
        gdxArrayOf(ConstKeys.STANDARD)
    )

    override var frozen: Boolean
        get() = freezeHandler.isFrozen()
        set(value) {
            freezeHandler.setFrozen(value)
        }

    /** A freeze would stretch the roar, so the roar cannot be frozen; a freeze before it delays its start instead. */
    private val freezeHandler = FreezableEntityHandler(
        entity = this,
        forceSound = true,
        duration = FREEZE_DUR,
        noDamageOnFrozen = false,
        canBeFrozen = { !phase1Handler.roaring() },
        onJustFinished = { damageTimer.reset() }
    )

    private lateinit var currentPhase: WilyFinalBossPhase
    private val stateMachines = OrderedMap<WilyFinalBossPhase, StateMachine<*>>()
    private val delayBetweenStates = Timer()

    private val phaseTransitionHandler = PhaseTransitionHandler()

    private val hullAlpha by lazy { WilyHullAlpha.load() }
    private val playerSilhouette = WilyPlayerSilhouette { hullAlpha }

    /** A block that shows as its bounds in its silhouette: under every boss sprite of the playground. */
    private val blockShape =
        GameSprite(DrawingPriority(
            section = DrawingSection.PLAYGROUND,
            value = WilyArenaPlatform.DRAW_PRIORITY_VALUE
        ))
    private val shipThrusters = WilyShipThrusters()
    private var thrusterFlickerClock = 0f
    private var capsuleLightClock = 0f
    private var logicRanShipVisuals = false
    private var cannonArtClock = 0f
    private val capsuleOrbs = Array<WilyCapsuleOrb>()
    private var orbFlightLooping = false
    private var slingshotStrainSounding = false
    private val flightFx = WilyShipFlightFx()
    private val capsuleFx = WilyCapsuleFx()
    private val glassSprite = Sprite()
    private val lightKeys = ObjectSet<Int>()
    private val mechLights = HangarLights()

    private val phase1Handler = Phase1Handler()
    private val phase2Handler = Phase2Handler()
    private val phase3Handler = Phase3Handler()

    private var initSequence = false

    private val room = GameRectangle()
    private val spawnCenter = Vector2()

    /**
     * The grounds of the room (`lazor_ground_N`: the floor, its bumps and the wall steps), filled at spawn. Only the
     * floor is left once the stand-up's fists have smashed the room flat ([keepFloorGround]).
     * Owned rectangles, not pool scratch: the pellets and the phase 2 claw walk read them long after init.
     */
    private val groundBlocks = Array<GameRectangle>()
    private val ownedGrounds = OwnedArray { GameRectangle() }

    /** The two walls of [arenaWalls]; each pellet copies them at its spawn. */
    private val arenaWallRects = Array<GameRectangle>().apply { repeat(2) { add(GameRectangle()) } }

    private val hullDamagers by lazy { createHullDamagers() }

    private lateinit var shipAnimator: Animator

    private val wilyUpperTarget = Vector2()
    private val wilyLowerTarget = Vector2()

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val bossAtlas = services.assets.getTextureAtlas(TextureAsset.WILY_FINAL_BOSS.source)
            animDefs.keys().forEach {
                val region = ANIM_DEF_REGIONS[it] ?: it
                regions.put(it, bossAtlas.findRegion(region))

                val frozenRegion = "${region}_frozen"
                if (bossAtlas.containsRegion(frozenRegion)) {
                    val frozenKey = "${it}_frozen"
                    animDefs.put(frozenKey, animDefs[it].copy())
                    regions.put(frozenKey, bossAtlas.findRegion(frozenRegion))
                }
            }
            loadFrozenVolleyMouth()

            loadGlowFrames(
                region = bossAtlas.findRegion(MOUTH_GLOW_REGION),
                out = mouthGlowFrames
            )
            loadGlowFrames(
                region = bossAtlas.findRegion(ELECTRIC_GLOW_REGION),
                out = electricGlowFrames
            )

            thrusterAnimDefs.keys().forEach { regions.put(it, bossAtlas.findRegion(it)) }

            for (stage in 1..WilyShipBreakup.LAST_STAGE) regions.put(
                WilyShipBreakup.STAGE_KEYS[stage],
                bossAtlas.findRegion(WilyShipBreakup.STAGE_REGION, stage)
            )
            val flame = WilyShipBreakupEffect.FLAME
            val flameRegion = bossAtlas.findRegion(flame.key)
            for (i in 0 until flame.frames) breakupFlameFrames.add(
                TextureRegion(flameRegion, i * flame.frameSize, 0, flame.frameSize, flame.frameSize)
            )

            val hazardsAtlas = services.assets.getTextureAtlas(TextureAsset.HAZARDS_2.source)
            gdxArrayOf(LAZOR_MUZZLE_CHARGE, LAZOR_MUZZLE_IGNITE, LAZOR_MUZZLE_SUSTAIN).forEach {
                regions.put(it, hazardsAtlas.findRegion("${WilyDeathPlaneLazor.TAG}/$it"))
            }

            WilyCapsuleCannonStrip.entries.forEach { strip ->
                val region = bossAtlas.findRegion(strip.key)
                val frames = Array<TextureRegion>()
                for (i in 0 until strip.frames)
                    frames.add(TextureRegion(region, i * strip.frameSize, 0, strip.frameSize, strip.frameSize))
                cannonFrames.put(strip, frames)
            }

            val mechBodyLight = bossAtlas.findRegion(WilyMechPose.BODY_LIGHT_REGION)
            val mechSpikeLight = bossAtlas.findRegion(WilyMechPose.SPIKE_LIGHT_REGION)
            for (i in 0 until WilyMechPose.LIGHT_FRAMES) {
                mechBodyLightFrames.add(
                    TextureRegion(
                        mechBodyLight,
                        i * WilyMechPose.BODY_CELL_WIDTH,
                        0,
                        WilyMechPose.BODY_CELL_WIDTH,
                        WilyMechPose.BODY_CELL_HEIGHT
                    )
                )
                mechSpikeLightFrames.add(
                    TextureRegion(
                        mechSpikeLight,
                        i * WilyMechPose.SPIKE_CELL_WIDTH,
                        0,
                        WilyMechPose.SPIKE_CELL_WIDTH,
                        WilyMechPose.SPIKE_CELL_HEIGHT
                    )
                )
            }

            for (level in WilyMechJawPlate.LEVEL_REGIONS) {
                val jawPlate = bossAtlas.findRegion(level)
                for (i in 0 until WilyMechJawPlate.FRAMES) jawPlateFrames.add(
                    TextureRegion(
                        jawPlate,
                        i * WilyMechJawPlate.CELL_WIDTH,
                        0,
                        WilyMechJawPlate.CELL_WIDTH,
                        WilyMechJawPlate.CELL_HEIGHT
                    )
                )
            }
            val reactorGlow = bossAtlas.findRegion(WilyMechPose.REACTOR_GLOW_REGION)
            val bodyDamage = bossAtlas.findRegion(WilyMechPose.BODY_DAMAGE_REGION)
            val headDamage = bossAtlas.findRegion(WilyMechPose.HEAD_DAMAGE_REGION)
            for (i in 0 until 2) {
                val bodyX = i * WilyMechPose.BODY_CELL_WIDTH
                reactorGlowFrames.add(
                    TextureRegion(reactorGlow, bodyX, 0, WilyMechPose.BODY_CELL_WIDTH, WilyMechPose.BODY_CELL_HEIGHT)
                )
                mechBodyDamageFrames.add(
                    TextureRegion(bodyDamage, bodyX, 0, WilyMechPose.BODY_CELL_WIDTH, WilyMechPose.BODY_CELL_HEIGHT)
                )
                val headSize = WilyMechPose.HEAD_CELL_SIZE
                headDamageFrames.add(TextureRegion(headDamage, i * headSize, 0, headSize, headSize))
            }
            val jawSpark = bossAtlas.findRegion(WilyMechJawPlate.SPARK_REGION)
            val sparkSize = WilyMechJawPlate.SPARK_CELL_SIZE
            for (i in 0 until WilyMechJawPlate.SPARK_FRAMES) jawSparkFrames.add(
                TextureRegion(jawSpark, i * sparkSize, 0, sparkSize, sparkSize)
            )
            val mouthBarrel = bossAtlas.findRegion(WilyMechMouthBarrel.REGION)
            for (i in 0 until WilyMechMouthBarrel.FRAMES) mouthBarrelFrames.add(
                TextureRegion(
                    mouthBarrel,
                    i * WilyMechMouthBarrel.CELL_WIDTH,
                    0,
                    WilyMechMouthBarrel.CELL_WIDTH,
                    WilyMechMouthBarrel.CELL_HEIGHT
                )
            )
            val jawPlateLight = bossAtlas.findRegion(WilyMechJawPlate.LIGHT_REGION)
            for (i in 0 until WilyMechJawPlate.LIGHT_FRAMES) jawPlateLightFrames.add(
                TextureRegion(
                    jawPlateLight,
                    i * WilyMechJawPlate.CELL_WIDTH,
                    0,
                    WilyMechJawPlate.CELL_WIDTH,
                    WilyMechJawPlate.CELL_HEIGHT
                )
            )
            regions.put(
                SCREEN_FLASH_REGION,
                services.assets.getTextureAtlas(TextureAsset.COLORS.source).findRegion(SCREEN_FLASH_REGION)
            )

            val steam = bossAtlas.findRegion(STEAM_REGION)
            for (i in 0 until STEAM_FRAMES) steamFrames.add(
                TextureRegion(steam, 0, i * STEAM_FRAME_HEIGHT, STEAM_FRAME_WIDTH, STEAM_FRAME_HEIGHT)
            )

            WilyShipFxStrip.entries.forEach { strip ->
                val region = bossAtlas.findRegion(strip.key)
                val frames = Array<TextureRegion>()
                for (i in 0 until strip.frames) {
                    val x = i * strip.frameWidth
                    frames.add(TextureRegion(region, x, 0, strip.frameWidth, strip.frameHeight))
                }
                flightFxFrames.put(strip, frames)
            }

            WilyCapsuleFxStrip.entries.forEach { strip ->
                val region = bossAtlas.findRegion(strip.key)
                val frames = Array<TextureRegion>()
                for (i in 0 until strip.frames)
                    frames.add(TextureRegion(region, i * strip.frameWidth, 0, strip.frameWidth, strip.frameHeight))
                capsuleFxFrames.put(strip, frames)
            }
            glassRegion = bossAtlas.findRegion(GLASS_REGION)
        }
        super.init()
        buildStateMachines()
        addComponent(defineAnimationsComponent())
        addComponent(defineVisualUpdatesComponent())
    }

    /** With no frozen art for the volley jaw, the open jaw stands in: without this key a freeze loses the jaw's time. */
    private fun loadFrozenVolleyMouth() {
        val key = "phase_1/$VOLLEY_MOUTH"
        val frozenKey = "${key}_frozen"
        if (regions.containsKey(frozenKey)) return
        animDefs.put(frozenKey, animDefs[key].copy())
        regions.put(frozenKey, regions[key])
    }

    override fun onSpawn(spawnProps: Properties) {
        spawnProps.put(ConstKeys.ORB, false)
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")

        super.onSpawn(spawnProps)

        frozen = false
        thrusterFlickerClock = 0f
        capsuleLightClock = 0f
        logicRanShipVisuals = false
        cannonArtClock = 0f
        flightFx.reset()
        capsuleFx.reset()
        lightKeys.clear()
        mechLights.clear()
        LightSourceUtils.loadLightSourceKeysFromProps(
            keys = lightKeys,
            props = spawnProps
        )

        val startPhase = readStartPhase(spawnProps)

        loadGroundBlocks(spawnProps)
        phase2Handler.loadOrbSpots(spawnProps)
        resetBody()
        if (startPhase == WilyFinalBossPhase.PHASE_1) {
            phase1Handler.buildBody(body)
            phase1Handler.init(spawnProps)
        }

        val spawn = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getCenter()
        body.setCenter(spawn)
        spawnCenter.set(spawn)

        val room = spawnProps.get(ConstKeys.ROOM, RectangleMapObject::class)!!.rectangle
        this.room.set(room)
        WilyMechSilhouette.destroyAll()

        currentPhase = startPhase
        stateMachines.values().forEach { it.reset() }

        phaseTransitionHandler.reset()
        val planeBodyTarget = spawnProps
            .get("skull_head_target", RectangleMapObject::class)!!
            .rectangle.getCenter()
        phaseTransitionHandler.planeBodyTarget.set(planeBodyTarget)

        initSequence = true

        delayBetweenStates.setToEnd()

        wilyUpperTarget.set(
            spawnProps
                .get("wily_upper_target", RectangleMapObject::class)!!
                .rectangle.getCenter()
        )
        wilyLowerTarget.set(
            spawnProps
                .get("wily_lower_target", RectangleMapObject::class)!!
                .rectangle.getCenter()
        )

        when (startPhase) {
            WilyFinalBossPhase.PHASE_1 -> {}
            WilyFinalBossPhase.PHASE_2 -> {
                body.setCenter(
                    x = spawnCenter.x,
                    y = spawnCenter.y + PhaseTransitionConstVals.CAPSULE_LANDING_OFFSET_Y * ConstVals.PPM
                )
                phase2Handler.init()
                phase2Handler.buildBody(body)
                phase2Handler.updateAnchors()
            }

            WilyFinalBossPhase.PHASE_3 -> {
                body.setCenter(
                    x = spawnCenter.x,
                    y = spawnCenter.y + PhaseTransitionConstVals.CAPSULE_LANDING_OFFSET_Y * ConstVals.PPM
                )
                currentPhase = WilyFinalBossPhase.PHASE_2
            }
        }
        if (startPhase == WilyFinalBossPhase.PHASE_3) startAtStandUp() else repeat(startPhase.ordinal) {
            startNextHealthPhaseGroup()
        }
    }

    /**
     * A start at phase 3 starts the stand-up at its first second, as at the end of phase 2: the capsule where the
     * phase 1 transition lands it, the phase 2 bar empty, no claws. The ready gate holds the stand-up until the
     * players stand on the ground.
     */
    private fun startAtStandUp() {
        phase2Handler.spawnBarrels()
        startNextHealthPhaseGroup()
        phaseTransitionHandler.start()
        setHealth(0)
    }

    private fun readStartPhase(spawnProps: Properties): WilyFinalBossPhase {
        val startPhase = spawnProps.getOrDefault(START_PHASE, 1, Int::class)
        if (startPhase !in 1..WilyFinalBossPhase.entries.size) throw IllegalStateException(
            "$TAG: $START_PHASE is $startPhase; a fight starts at phase 1 (the default), 2 or 3"
        )
        return WilyFinalBossPhase.entries[startPhase - 1]
    }

    private fun loadGroundBlocks(spawnProps: Properties) {
        groundBlocks.clear()
        ownedGrounds.clear()
        var groundIndex = 1
        while (spawnProps.containsKey("lazor_ground_$groundIndex")) {
            val ground = spawnProps.get("lazor_ground_$groundIndex", RectangleMapObject::class)!!
            groundBlocks.add(ownedGrounds.add().set(ground.rectangle))
            groundIndex++
        }
        if (groundBlocks.isEmpty) throw IllegalStateException("$TAG: no lazor_ground_1 in the spawn props")
    }

    /** Takes the bumps and the wall steps out of [groundBlocks]; the next spawn of the boss fills it again. */
    private fun keepFloorGround() {
        val floorTop = WilyCapsuleWalkGait.baseFloorY(groundBlocks)
        for (i in groundBlocks.size - 1 downTo 0)
            if (groundBlocks[i].getMaxY() > floorTop) groundBlocks.removeIndex(i)
    }

    /**
     * The side walls of the arena as rectangles over the room's height, from the wall face (art x 4 and
     * [WilyMechFistMotion.FAR_WALL_X], as the orbs' walls) out of the room. `BossArenaWall` lets a boss's shots
     * pass, so the pellets (phase 1 volleys and phase 3 mouth) are told where the walls are. The `BossArenaWall` blocks
     * of the room map and the test map have the same faces, 8 px inside the room's edges.
     */
    private fun arenaWalls(): Array<GameRectangle> {
        val px = ConstVals.GAME_PX_PER_NES_PX
        val depth = 2f * ConstVals.PPM
        val leftFace = room.getX() + WilyMechFistMotion.NEAR_WALL_X * px
        val rightFace = room.getX() + WilyMechFistMotion.FAR_WALL_X * px
        arenaWallRects[0].set(
            x = room.getX() - depth,
            y = room.getY(),
            width = leftFace - (room.getX() - depth),
            height = room.getHeight()
        )
        arenaWallRects[1].set(
            x = rightFace,
            y = room.getY(),
            width = room.getMaxX() + depth - rightFace,
            height = room.getHeight()
        )
        return arenaWallRects
    }

    override fun onDefeatEnd() {
        super.onDefeatEnd()
        phase3Handler.endBreakup()
        if (!targetPlayer.existenceState.liveAfterUpdate) return

        val wily = MegaEntityFactory.fetch(DrWily::class)!!
        val facing = if (targetPlayer.body.getX() >= body.getX()) Facing.RIGHT else Facing.LEFT
        wily.spawn(
            props(
                ConstKeys.POSITION pairTo body.getCenter(),
                ConstKeys.TARGET pairTo wilyLowerTarget,
                ConstKeys.MAX_Y pairTo wilyUpperTarget.y,
                ConstKeys.FACING pairTo facing
            )
        )

        players.forEach {
            it.lock(MegaLockGroup.DAMAGE, MegaLockReason.WILY_FINAL_BOSS)
            (it as? IFaceable)?.facing =
                if (body.getCenter().x > it.body.getX()) Facing.RIGHT else Facing.LEFT
        }

        services.events.submitEvent(Event(EventType.TURN_CONTROLLER_OFF))
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")

        super.onDestroy()

        resetBody()

        phase1Handler.reset()
        phase2Handler.reset()
        phase2Handler.removeBarrels()
        phase2Handler.removeArmBreakup()
        phase3Handler.reset()
        phaseTransitionHandler.reset()
        stopOrbFlightLoop()
        stopSlingshotStrainSound()

        frozen = false
    }

    override fun onEndBossSpawnEvent() {
        GameLogger.debug(TAG, "onEndBossSpawnEvent()")
        super.onEndBossSpawnEvent()
        if (!phaseTransitionHandler.inStandUp) phaseTransitionHandler.active = false
    }

    override fun playBossMusic() = services.audio.getCurrentMusicAsset() == null

    /** A hit on the capsule of phases 2 and 3 sparks where the shot is, or at the fallback when it is off the art. */
    override fun takeDamageFrom(damager: IDamagerEntity): Boolean {
        val damaged = super.takeDamageFrom(damager)
        if (damaged && capsuleShown()) {
            val topLeft = capsuleFrameTopLeft(GameObjectPools.fetch(Vector2::class))
            val px = ConstVals.GAME_PX_PER_NES_PX.toFloat()
            val size = WilyCapsuleHitShapes.FRAME_SIZE * px
            val point = GameObjectPools.fetch(Vector2::class).set(
                topLeft.x + WilyCapsuleFx.SPARK_FALLBACK_X * px,
                topLeft.y - WilyCapsuleFx.SPARK_FALLBACK_Y * px
            )
            if (damager is IBodyEntity) {
                val shot = damager.body.getCenter()
                if (shot.x in topLeft.x..topLeft.x + size && shot.y in topLeft.y - size..topLeft.y) point.set(shot)
            }
            capsuleFx.hit(
                x = point.x,
                y = point.y
            )
        }
        if (damaged && currentPhase == WilyFinalBossPhase.PHASE_3 && !phaseTransitionHandler.active && !defeated)
            phase3Handler.showDamageLevel()
        return damaged
    }

    override fun canBeDamagedBy(damager: IDamagerEntity): Boolean {
        if (phaseTransitionHandler.active) return false
        if (!super.canBeDamagedBy(damager)) return false
        return damager !is Explosion
    }

    override fun editDamageFrom(damager: IDamagerEntity, baseDamage: Int): Int {
        val damage = super.editDamageFrom(
            damager = damager,
            baseDamage = baseDamage
        )
        return when {
            currentPhase == WilyFinalBossPhase.PHASE_1 -> damage * PHASE_1_DAMAGE_SCALAR
            currentPhase == WilyFinalBossPhase.PHASE_3 && !phase3Handler.jawPlate.openToShots -> 0
            else -> damage
        }
    }

    override fun onHealthPhaseStart(phase: Int) {
        if (currentPhase == WilyFinalBossPhase.PHASE_1 && phase == 2) phase1Handler.startSecondBar()
    }

    override fun shouldTriggerDefeat(health: Int) =
        super.shouldTriggerDefeat(health) && !phaseTransitionHandler.active

    override fun triggerDefeat() {
        GameLogger.debug(TAG, "triggerDefeat(): currentPhase=$currentPhase")

        frozen = false

        phase1Handler.reset()
        phase2Handler.popUnlaunchedOrbs()
        if (currentPhase == WilyFinalBossPhase.PHASE_2) phase2Handler.breakArmsApart()
        phase2Handler.reset()
        phase3Handler.popUnlaunchedOrbs()

        when (currentPhase) {
            WilyFinalBossPhase.PHASE_3 -> {
                phase3Handler.startDefeat()
                super.triggerDefeat()
            }

            else -> {
                phase3Handler.reset()
                phaseTransitionHandler.start()
            }
        }
    }

    override fun onDefeated(delta: Float) {
        GameLogger.debug(TAG, "onDefeated()")
        super.onDefeated(delta)
    }

    override fun spawnDefeatExplosion() {
        val position = services.random.pick(Position.entries)

        val explosion = MegaEntityFactory.fetch(Explosion::class)!!
        explosion.spawn(
            props(
                ConstKeys.POSITION pairTo body.getCenter().add(
                    (position.x - 1) * 2f * ConstVals.PPM, (position.y - 1) * 2f * ConstVals.PPM
                ),
                ConstKeys.DAMAGER pairTo false,
            )
        )

        services.audio.playSound(SoundAsset.EXPLOSION_2_SOUND, false)
    }

    override fun isReady(delta: Float) = !initSequence

    /**
     * The feet fixture is narrower than the body, so a player who rests on the edge of a ledge has no feet on the ground.
     * `bodyOverGround` alone is also true for a step while he falls past a ledge that his body clips.
     */
    private fun playersLanded() = players.all { player ->
        if (player.body.isSensing(BodySense.FEET_ON_GROUND)) return@all true
        val stepMove = player.body.getStepMove(GameObjectPools.fetch(Vector2::class))
        (player as IBodyEntity).bodyOverGround && abs(stepMove.y) < REST_MAX_STEP_MOVE
    }

    /**
     * The ship visuals ([updateShipVisuals] and the hover bob) in a frame whose logic did not run: the boss health fill
     * holds the logic (`updatables/README.md`). In every other frame the logic updatable runs them at their place in
     * the frame, so outside the fill they look as before (run after the logic, a fly-by start would flash the arc
     * for one frame). The bob keeps the gates of its place in the logic.
     */
    private fun defineVisualUpdatesComponent() = VisualUpdatesComponent({ delta ->
        if (logicRanShipVisuals) {
            logicRanShipVisuals = false
            return@VisualUpdatesComponent
        }
        updateShipVisuals(delta)
        val shipBobs = !defeated && !phaseTransitionHandler.active && !frozen &&
            currentPhase == WilyFinalBossPhase.PHASE_1
        if (shipBobs) {
            val state = stateMachines.get(currentPhase).getCurrentElement() as WilyPhase1State
            phase1Handler.shipMotion.update(
                delta = delta,
                bobOn = phase1Handler.bobsIn(state)
            )
        }
    })

    /** The flight effects, the capsule effects, the hangar lights, the flame flicker and the capsule light. */
    private fun updateShipVisuals(delta: Float) {
        updateFlightFx(delta)
        updateCapsuleFx(delta)
        mechLights.begin()
        addShipLights()
        mechLights.end(delta)
        thrusterFlickerClock = (thrusterFlickerClock + delta) % (2f * WilyShipThrusters.FRAME_DUR)
        capsuleLightClock = (capsuleLightClock + delta) % WilyCapsuleLight.LOOP_DUR
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta ->
            logicRanShipVisuals = true
            updateShipVisuals(delta)
            cannonArtClock = (cannonArtClock + delta) % WilyCapsuleCannons.ART_CLOCK_LOOP
            phase1Handler.updateLazorRumble(delta)
            updateOrbFlightLoop()
            updateSlingshotStrainSound()

            if (defeated) {
                body.physics.velocity.setZero()
                if (!phase3Handler.rupturing()) explodeOnDefeat(delta)
                phase3Handler.updateDefeat(delta)
                return@add
            }

            if (phaseTransitionHandler.active && !(phaseTransitionHandler.inStandUp && initSequence)) {
                phaseTransitionHandler.update(delta)
                return@add
            }

            if (currentPhase != WilyFinalBossPhase.PHASE_1 && initSequence) {
                // TODO: players.all also visits a player who is dead or waits to respawn, as in the first swoop
                //  (item 047)
                if (playersLanded()) initSequence = false
                return@add
            }

            phase3Handler.updateDamageBlasts(delta)
            freezeHandler.update(delta)

            if (frozen) {
                body.physics.velocity.setZero()

                when (currentPhase) {
                    WilyFinalBossPhase.PHASE_1 -> {
                        phase1Handler.leftLazor?.on = false
                        phase1Handler.rightLazor?.on = false
                    }

                    WilyFinalBossPhase.PHASE_2 -> {
                        phase2Handler.leftTentacle?.on = false
                        phase2Handler.rightTentacle?.on = false
                        phase2Handler.endBreakReaction()
                    }

                    WilyFinalBossPhase.PHASE_3 -> phase3Handler.stopCubeTellSound()
                }

                return@add
            }

            if (currentPhase == WilyFinalBossPhase.PHASE_1) {
                val state = (stateMachines.get(currentPhase) as StateMachine<WilyPhase1State>).getCurrentElement()
                phase1Handler.updateWarningSigns(state)
                phase1Handler.shipMotion.update(
                    delta = delta,
                    bobOn = phase1Handler.bobsIn(state)
                )
            }

            if (currentPhase == WilyFinalBossPhase.PHASE_2) {
                val reacting = phase2Handler.updateBreakReaction(delta)
                phase2Handler.leftTentacle?.on = !reacting
                phase2Handler.rightTentacle?.on = !reacting
                if (reacting) {
                    body.physics.velocity.setZero()
                    return@add
                }
            }

            delayBetweenStates.update(delta)

            if (!delayBetweenStates.isFinished()) {
                body.physics.velocity.setZero()
                return@add
            }

            val currentStateMachine = stateMachines.get(currentPhase)
            when (currentPhase) {
                WilyFinalBossPhase.PHASE_1 -> {
                    val phase1StateMachine =
                        currentStateMachine as StateMachine<WilyPhase1State>

                    val state = phase1StateMachine.getCurrentElement()

                    when (state) {
                        WilyPhase1State.SWOOP -> {
                            // TODO: players.all also visits a player who is dead or waits to respawn; such a
                            //  player never lands, so the boss would never start; skipping players who are not
                            //  present is a co-op rule for item 047
                            if (initSequence && !playersLanded()) return@add

                            if (phase1Handler.swoopIn(delta)) {
                                GameLogger.debug(TAG, "update(): phase 1 - swoop: go to next state")
                                phase1StateMachine.next()
                            }
                        }

                        WilyPhase1State.FLY_IN -> {
                            if (delayBetweenStates.isJustFinished()) requestToPlaySound(SoundAsset.JET_SOUND, false)
                            if (phase1Handler.flyInToTarget(delta)) phase1StateMachine.next()
                        }

                        WilyPhase1State.FLY_BY -> {
                            if (delayBetweenStates.isJustFinished()) {
                                requestToPlaySound(
                                    source = SoundAsset.JET_SOUND,
                                    loop = false
                                )
                                launchBoom()
                            }
                            if (phase1Handler.updateFlyBy(delta)) phase1StateMachine.next()
                        }

                        WilyPhase1State.HOVER -> if (phase1Handler.hover(delta)) phase1StateMachine.next()
                        WilyPhase1State.ROAR -> if (phase1Handler.roar(delta)) phase1StateMachine.next()
                        WilyPhase1State.PELLET_BARRAGE -> {
                            val done = phase1Handler.updatePelletBarrage(delta)
                            phase1Handler.restartVolleyJawOnNewWarmUp()
                            if (done) phase1StateMachine.next()
                        }

                        WilyPhase1State.FIRE_LAZORS -> {
                            val done = phase1Handler.updateLazors(delta)
                            phase1Handler.restartVolleyJawOnNewWarmUp()
                            if (done) {
                                GameLogger.debug(TAG, "update(): phase 1 - fire lazors: go to next state")
                                phase1StateMachine.next()
                            }
                        }

                        WilyPhase1State.SHOOT_MISSILES -> {
                            body.physics.velocity.setZero()

                            val timer = phase1Handler.stateTimers[WilyPhase1State.SHOOT_MISSILES]
                            timer.update(delta)

                            if (timer.isFinished()) {
                                GameLogger.debug(TAG, "update(): phase 1 - shoot missiles: go to next state")
                                phase1StateMachine.next()
                            }
                        }

                        WilyPhase1State.FLY_OUT -> {
                            val timer = phase1Handler.stateTimers[WilyPhase1State.FLY_OUT]
                            timer.update(delta)

                            if (timer.isFinished()) {
                                GameLogger.debug(TAG, "update(): phase 1 - fly out: go to next state")
                                phase1StateMachine.next()
                            }
                        }

                        WilyPhase1State.DROP_BOMB -> {
                            if (delayBetweenStates.isJustFinished()) requestToPlaySound(SoundAsset.JET_SOUND, false)
                            if (phase1Handler.updateDropBomb(delta)) {
                                GameLogger.debug(TAG, "update(): phase 1 - drop bomb: go to next state")
                                phase1StateMachine.next()
                            }
                        }
                    }
                }

                WilyFinalBossPhase.PHASE_2 -> phase2Handler.update(delta)
                WilyFinalBossPhase.PHASE_3 -> phase3Handler.update(delta)
            }
        }
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.physics.collisionOn = false
        body.physics.receiveFrictionX = false
        body.physics.receiveFrictionY = false
        return BodyComponentCreator.create(this, body)
    }

    private fun resetBody() {
        GameLogger.debug(TAG, "resetBody()")
        body.fixtures.clear()
        body.preProcess.clear()
        body.postProcess.clear()
    }

    override fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(
            key = TAG,
            sprite = object : GameSprite(DrawingPriority(
                section = DrawingSection.BACKGROUND,
                value = 0
            )) {
                override fun draw(drawer: Batch) {
                    super.draw(drawer)
                    if (hidden || texture == null || color.a <= 0f) return
                    if (capsuleShown()) {
                        glassSprite.setRegion(glassRegion!!)
                        glassSprite.setBounds(x, y, width, height)
                        glassSprite.draw(drawer)
                    }
                    drawBlockSilhouettes(
                        drawer = drawer,
                        cover = this
                    )
                    services.players.forEach { player ->
                        if (!player.existenceState.liveNow || player !is ISpritesEntity) return@forEach
                        for (sprite in player.sprites.values()) playerSilhouette.draw(
                            batch = drawer,
                            hull = this,
                            player = sprite
                        )
                    }
                }
            }.also { sprite ->
                sprite.setSize(
                    WILY_DEATH_PLANE_SPRITE_WIDTH * ConstVals.PPM,
                    WILY_DEATH_PLANE_SPRITE_HEIGHT * ConstVals.PPM
                )
            }
        )
        .preProcess { _, sprite ->
            val center = shipDrawCenter(GameObjectPools.fetch(Vector2::class))

            if (currentPhase == WilyFinalBossPhase.PHASE_2 || currentPhase == WilyFinalBossPhase.PHASE_3) sprite.setSize(
                WILY_PHASE_2_SPRITE_WIDTH * ConstVals.PPM,
                WILY_PHASE_2_SPRITE_HEIGHT * ConstVals.PPM
            ) else if (breakupStageShown() > 0) sprite.setSize(
                WilyShipBreakup.STAGE_FRAME_WIDTH * ConstVals.GAME_PX_PER_NES_PX,
                WilyShipBreakup.STAGE_FRAME_HEIGHT * ConstVals.GAME_PX_PER_NES_PX
            ) else sprite.setSize(
                WILY_DEATH_PLANE_SPRITE_WIDTH * ConstVals.PPM,
                WILY_DEATH_PLANE_SPRITE_HEIGHT * ConstVals.PPM
            )

            sprite.setCenter(center.x, center.y + breakupShakeY() * ConstVals.GAME_PX_PER_NES_PX)
            sprite.hidden = shipHidden()

            if (phaseTransitionHandler.active) {
                sprite.setFlip(false, false)
                val mechHead = standUpShown()
                sprite.priority.section = if (mechHead) DrawingSection.BACKGROUND else DrawingSection.PLAYGROUND
                sprite.priority.value = if (mechHead) WilyMechPose.HEAD_DRAW_VALUE else 3
                return@preProcess
            } else when (currentPhase) {
                WilyFinalBossPhase.PHASE_1 -> {
                    val phase1StateMachine =
                        stateMachines.get(currentPhase) as StateMachine<WilyPhase1State>
                    val state = phase1StateMachine.getCurrentElement()

                    sprite.priority.section = when (state) {
                        WilyPhase1State.SWOOP -> when {
                            phase1Handler.stateTimers[state].getRatio() < 0.8f -> DrawingSection.PLAYGROUND
                            else -> DrawingSection.FOREGROUND
                        }

                        WilyPhase1State.FLY_OUT -> DrawingSection.FOREGROUND
                        else -> DrawingSection.PLAYGROUND
                    }

                    sprite.priority.value = when (state) {
                        WilyPhase1State.SWOOP -> when {
                            phase1Handler.stateTimers[state].getRatio() < 0.8f -> -1
                            else -> 3
                        }

                        else -> 3
                    }

                    sprite.setFlip(shipFlipX(), false)

                    sprite.setAlpha(1f)
                }

                WilyFinalBossPhase.PHASE_2 -> {
                    sprite.priority.section = DrawingSection.PLAYGROUND
                    sprite.priority.value = 3

                    sprite.setFlip(false, false)

                    sprite.setAlpha(1f)
                }

                WilyFinalBossPhase.PHASE_3 -> {
                    sprite.priority.section = DrawingSection.BACKGROUND
                    sprite.priority.value = WilyMechPose.HEAD_DRAW_VALUE

                    sprite.setFlip(false, false)

                    sprite.setAlpha(1f)
                }
            }
        }
        .sprite(
            key = MECH_BODY,
            sprite = mechHangarSprite(
                value = WilyMechPose.BODY_DRAW_VALUE,
                frames = mechBodyLightFrames
            )
        )
        .preProcess { _, sprite -> placeMechBody(sprite) }
        .sprite(
            key = MECH_REACTOR_GLOW,
            sprite = mechPartSprite(WilyMechPose.REACTOR_GLOW_DRAW_VALUE)
        )
        .preProcess { _, sprite -> placeReactorGlow(sprite) }
        .sprite(
            key = MECH_BODY_DAMAGE,
            sprite = mechPartSprite(WilyMechPose.BODY_DAMAGE_DRAW_VALUE)
        )
        .preProcess { _, sprite -> placeMechBodyDamage(sprite) }
        .sprite(
            key = HEAD_DAMAGE,
            sprite = mechPartSprite(
                value = WilyMechPose.HEAD_DAMAGE_DRAW_VALUE,
                followsHead = true
            )
        )
        .preProcess { _, sprite -> placeHeadDamage(sprite) }
        .sprite(
            key = MECH_SPIKE_LEFT,
            sprite = mechHangarSprite(
                value = WilyMechPose.SPIKE_DRAW_VALUE,
                frames = mechSpikeLightFrames
            )
        )
        .preProcess { _, sprite ->
            placeMechSpike(
                sprite = sprite,
                isRightSpike = false
            )
        }
        .sprite(
            key = MECH_SPIKE_RIGHT,
            sprite = mechHangarSprite(
                value = WilyMechPose.SPIKE_DRAW_VALUE,
                frames = mechSpikeLightFrames
            )
        )
        .preProcess { _, sprite ->
            placeMechSpike(
                sprite = sprite,
                isRightSpike = true
            )
        }
        .sprite(
            key = PRINTER_GLOW,
            sprite = printerGlowSprite()
        )
        .preProcess { _, sprite -> placePrinterGlow(sprite as WilyMechPrinterGlowSprite) }
        .sprite(
            key = MOUTH_BARREL,
            sprite = mechPartSprite(WilyMechPose.MOUTH_BARREL_DRAW_VALUE)
        )
        .preProcess { _, sprite -> placeMouthBarrel(sprite) }
        .sprite(
            key = JAW_PLATE,
            sprite = mechPartSprite(WilyMechPose.JAW_PLATE_DRAW_VALUE)
        )
        .preProcess { _, sprite -> placeJawPlate(sprite) }
        .sprite(
            key = JAW_SPARK,
            sprite = mechPartSprite(WilyMechPose.JAW_SPARK_DRAW_VALUE)
        )
        .preProcess { _, sprite -> placeJawSpark(sprite) }
        .also { builder -> addFallenHeadFlameSprites(builder) }
        .sprite(
            key = SCREEN_FLASH,
            sprite = GameSprite(DrawingPriority(
                section = DrawingSection.FOREGROUND,
                value = SCREEN_FLASH_PRIORITY
            ))
        )
        .preProcess { _, sprite -> placeScreenFlash(sprite) }
        .also { builder -> addFlightFxSprites(builder) }
        .sprite(
            key = LAZOR_MUZZLE_LEFT,
            sprite = lazorMuzzleSprite()
        )
        .preProcess { _, sprite ->
            placeLazorMuzzle(
                sprite = sprite,
                side = -1f
            )
        }
        .sprite(
            key = MOUTH_GLOW,
            sprite = mouthGlowSprite()
        )
        .preProcess { _, sprite -> placeMouthGlow(sprite) }
        .sprite(
            key = LAZOR_MUZZLE_RIGHT,
            sprite = lazorMuzzleSprite()
        )
        .preProcess { _, sprite ->
            placeLazorMuzzle(
                sprite = sprite,
                side = 1f
            )
        }
        .sprite(
            key = STEAM_RIGHT_VENT,
            sprite = steamSprite()
        )
        .preProcess { _, sprite ->
            placeSteam(
                sprite = sprite,
                ventX = STEAM_RIGHT_VENT_X,
                ventY = STEAM_RIGHT_VENT_Y,
                framesLate = 0
            )
        }
        .sprite(
            key = STEAM_LEFT_VENT,
            sprite = steamSprite()
        )
        .preProcess { _, sprite ->
            placeSteam(
                sprite = sprite,
                ventX = STEAM_LEFT_VENT_X,
                ventY = STEAM_LEFT_VENT_Y,
                framesLate = STEAM_LEFT_FRAMES_LATE
            )
        }
        .sprite(
            key = THRUSTER_LEFT_POD,
            sprite = GameSprite(DrawingPriority(
                section = DrawingSection.PLAYGROUND,
                value = SHIP_FLAME_DRAW_VALUE
            ))
        )
        .preProcess { _, sprite ->
            placeThrusterFlame(
                sprite = sprite,
                flame = selectShipThrusters().leftPod
            )
        }
        .sprite(
            key = THRUSTER_RIGHT_POD,
            sprite = GameSprite(DrawingPriority(
                section = DrawingSection.PLAYGROUND,
                value = SHIP_FLAME_DRAW_VALUE
            ))
        )
        .preProcess { _, sprite ->
            placeThrusterFlame(
                sprite = sprite,
                flame = selectShipThrusters().rightPod
            )
        }
        .also { builder -> addBreakupFlameSprites(builder) }
        .sprite(
            key = CANNON_LEFT,
            sprite = GameSprite(DrawingPriority(
                section = DrawingSection.PLAYGROUND,
                value = 6
            ))
        )
        .preProcess { _, sprite ->
            placeCannon(
                sprite = sprite,
                side = -1
            )
        }
        .sprite(
            key = CANNON_RIGHT,
            sprite = GameSprite(DrawingPriority(
                section = DrawingSection.PLAYGROUND,
                value = 6
            ))
        )
        .preProcess { _, sprite ->
            placeCannon(
                sprite = sprite,
                side = 1
            )
        }
        .sprite(
            key = CANNON_BOTTOM,
            sprite = GameSprite(DrawingPriority(
                section = DrawingSection.PLAYGROUND,
                value = 6
            ))
        )
        .preProcess { _, sprite ->
            placeCannon(
                sprite = sprite,
                side = 0
            )
        }
        .also { builder -> addCapsuleFxSprites(builder) }
        .also { builder -> addCapsuleGhostSprites(builder) }
        .build()

    /**
     * Draws the blocks of the room as flat silhouettes where [cover], a sprite of the boss, is over them: an arena
     * platform by its own art, any other block by its bounds. The ceiling and the fists' blocks show none.
     */
    fun drawBlockSilhouettes(drawer: Batch, cover: GameSprite) {
        val blocks = MegaGameEntities.getOfType(EntityType.BLOCK).orderedItems()
        for (i in 0 until blocks.size) {
            val block = blocks[i]
            if (!block.existenceState.liveNow) continue
            if (block is WilyArenaPlatform) {
                for (sprite in block.sprites.values()) playerSilhouette.draw(
                    batch = drawer,
                    hull = cover,
                    player = sprite
                )
                continue
            }
            if (block !is IBodyEntity || block.getProperty(ConstKeys.OWNER) is WilyMechFist) continue
            val body = block.body
            if (body.getY() > room.getMaxY() - CEILING_MAX_DEPTH) continue
            blockShape.setRegion(regions[SCREEN_FLASH_REGION])
            blockShape.setBounds(body.getX(), body.getY(), body.getWidth(), body.getHeight())
            playerSilhouette.draw(
                batch = drawer,
                hull = cover,
                player = blockShape
            )
        }
    }

    /**
     * A part of the mech. It stands in the room, so the moving ship's draw offset must not shift it, unless it
     * [followsHead] in the sortie: the head is this boss's body.
     */
    private fun mechPartSprite(value: Int, followsHead: Boolean = false) =
        GameSprite(DrawingPriority(
            section = DrawingSection.BACKGROUND,
            value = value
        )).apply { usesBodyDrawOffset = followsHead }

    /** A part that the ship's and the capsule's light reaches while the mech lies in the hangar. */
    private fun mechHangarSprite(value: Int, frames: Array<TextureRegion>) = WilyMechHangarSprite(
        priority = DrawingPriority(
            section = DrawingSection.BACKGROUND,
            value = value
        ),
        lights = mechLights,
        room = room,
        frames = frames,
        isLit = { mechLightFrame() == WilyMechPose.LYING_SILHOUETTE_FRAME }
    ).apply { usesBodyDrawOffset = false }

    /** The mech's vertical shake: each heave and each ground smash of the stand-up, a new damage level, a redock. */
    private fun shakeVertically() = services.events.submitEvent(
        Event(
            key = EventType.SHAKE_CAM,
            properties = props(
                ConstKeys.DURATION pairTo MECH_SHAKE_DUR,
                ConstKeys.INTERVAL pairTo MECH_SHAKE_INTERVAL,
                ConstKeys.X pairTo 0f,
                ConstKeys.Y pairTo MECH_SHAKE * ConstVals.PPM
            )
        )
    )

    /** True in the phase 2 to 3 transition: the mech stands up ([WilyMechStandUp]). */
    fun standUpShown() = phaseTransitionHandler.active && phaseTransitionHandler.inStandUp

    /** Art px of the mech under its standing place: lying until phase 3, rising in the stand-up, then standing. */
    private fun mechDropY() = when {
        standUpShown() -> WilyMechStandUp.dropY(phaseTransitionHandler.standUpClock)
        currentPhase == WilyFinalBossPhase.PHASE_3 -> 0
        else -> WilyMechPose.LYING_OFFSET_Y
    }

    /** The frame of the mech's `light` strips: the lying silhouette until phase 3, the stand-up's levels, then lit. */
    private fun mechLightFrame() = when {
        standUpShown() -> WilyMechStandUp.lightFrame(phaseTransitionHandler.standUpClock)
        currentPhase == WilyFinalBossPhase.PHASE_3 -> WilyMechPose.LIT_FRAME
        else -> WilyMechPose.LYING_SILHOUETTE_FRAME
    }

    /**
     * The mech lies as a dark silhouette low in the hangar background until phase 3, then stands lit; it goes when it
     * breaks up at the defeat ([WilyMechDestruction]).
     */
    private fun placeMechBody(sprite: GameSprite) {
        sprite.hidden = phase3Handler.brokenUp(WilyMechBreakupPart.BODY)
        if (sprite.hidden) return
        sprite.setRegion(mechBodyLightFrames[mechLightFrame()])
        placeMechPart(
            sprite = sprite,
            x = 0,
            y = 0,
            width = WilyMechPose.BODY_CELL_WIDTH,
            height = WilyMechPose.BODY_CELL_HEIGHT
        )
    }

    /** The shoulder spikes; the right one is the left one flipped. The ceiling and wall tiles cut them in every pose. */
    private fun placeMechSpike(sprite: GameSprite, isRightSpike: Boolean) {
        sprite.hidden = phase3Handler.spikeGone(isRightSpike)
        if (sprite.hidden) return
        val frame = mechLightFrame()
        sprite.setRegion(mechSpikeLightFrames[frame])
        sprite.setFlip(isRightSpike, false)
        placeMechPart(
            sprite = sprite,
            x = if (isRightSpike) WilyMechPose.SPIKE_RIGHT_X else WilyMechPose.SPIKE_LEFT_X,
            y = WilyMechPose.SPIKE_Y,
            width = WilyMechPose.SPIKE_CELL_WIDTH,
            height = WilyMechPose.SPIKE_CELL_HEIGHT
        )
    }

    /** The reactor lights up as the light steps up in the stand-up. */
    private fun placeReactorGlow(sprite: GameSprite) {
        val glowTime = if (standUpShown()) WilyMechStandUp.reactorGlowTime(phaseTransitionHandler.standUpClock) else -1f
        sprite.hidden = glowTime < 0f
        if (sprite.hidden) return
        val reactorIsLit = WilyMechStandUp.reactorLit(glowTime)
        val frame = if (reactorIsLit) WilyMechPose.REACTOR_LIT_FRAME else WilyMechPose.REACTOR_MID_FRAME
        sprite.setRegion(reactorGlowFrames[frame])
        placeMechPart(
            sprite = sprite,
            x = 0,
            y = 0,
            width = WilyMechPose.BODY_CELL_WIDTH,
            height = WilyMechPose.BODY_CELL_HEIGHT
        )
    }

    internal fun fistTellBlinks(side: WilyMechSide) = phase3Handler.fistTellBlinks(side)

    internal fun fistWaveFloorReach(fist: WilyMechFist) = phase3Handler.fistWaveFloorReach(fist)

    private fun mechDamageLevel() = if (currentPhase == WilyFinalBossPhase.PHASE_3) phase3Handler.damageLevel else 0

    private fun placeMechBodyDamage(sprite: GameSprite) {
        val level = mechDamageLevel()
        sprite.hidden = level == 0 || phase3Handler.brokenUp(WilyMechBreakupPart.BODY)
        if (sprite.hidden) return
        sprite.setRegion(mechBodyDamageFrames[level - 1])
        placeMechPart(
            sprite = sprite,
            x = 0,
            y = 0,
            width = WilyMechPose.BODY_CELL_WIDTH,
            height = WilyMechPose.BODY_CELL_HEIGHT
        )
    }

    /** The damage on the head: it blinks with the head, and hides while frozen (the frozen head has its own art). */
    private fun placeHeadDamage(sprite: GameSprite) {
        val level = mechDamageLevel()
        sprite.hidden = level == 0 || frozen || shipHidden()
        if (sprite.hidden) return
        sprite.setRegion(headDamageFrames[level - 1])
        placeMechPart(
            sprite = sprite,
            x = WilyMechPose.HEAD_CELL_X,
            y = WilyMechPose.HEAD_CELL_Y,
            width = WilyMechPose.HEAD_CELL_SIZE,
            height = WilyMechPose.HEAD_CELL_SIZE
        )
        val offset = headOffsetFromDock(GameObjectPools.fetch(Vector2::class))
        sprite.translate(offset.x, offset.y)
    }

    /**
     * Game px of the head away from its dock: zero but in the sortie ([WilyMechSortie]) and a fall at the defeat
     * ([WilyMechHeadFall]).
     */
    private fun headOffsetFromDock(out: Vector2): Vector2 {
        out.setZero()
        if (currentPhase != WilyFinalBossPhase.PHASE_3 || phaseTransitionHandler.active) return out
        val dock = phase3Handler.dockedBodyCenter(GameObjectPools.fetch(Vector2::class))
        return body.getCenter(out).sub(dock)
    }

    private fun printerGlowSprite() = WilyMechPrinterGlowSprite(
        priority = DrawingPriority(
            section = DrawingSection.BACKGROUND,
            value = WilyMechPose.PRINTER_GLOW_DRAW_VALUE
        ),
        white = regions[SCREEN_FLASH_REGION]
    ).apply { usesBodyDrawOffset = false }

    /** The light in the slot of the mouth barrel before and while it prints cubes. */
    private fun placePrinterGlow(sprite: WilyMechPrinterGlowSprite) {
        val glow = phase3Handler.cubePrinter.glow
        sprite.hidden = glow <= 0f || defeated || frozen
        if (sprite.hidden) return
        val mouth = phase3Handler.printerMouth(GameObjectPools.fetch(Vector2::class))
        sprite.setPosition(mouth.x, mouth.y)
        sprite.glow = glow
        sprite.time = phase3Handler.clock
    }

    /** The sparks at the plate's crack, at damage level 1 and 2; they ride down with the plate's drop. */
    private fun placeJawSpark(sprite: GameSprite) {
        val frame = WilyMechJawPlate.sparkFrame(
            time = phase3Handler.clock,
            damageLevel = mechDamageLevel()
        )
        sprite.hidden = frame < 0 || phase3Handler.brokenUp(WilyMechBreakupPart.PLATE)
        if (sprite.hidden) return
        sprite.priority.value = if (phase3Handler.headOverPlate()) WilyMechPose.JAW_SPARK_UNDER_HEAD_DRAW_VALUE
        else WilyMechPose.JAW_SPARK_DRAW_VALUE
        sprite.setRegion(jawSparkFrames[frame])
        placeMechPart(
            sprite = sprite,
            x = WilyMechJawPlate.CELL_X + WilyMechJawPlate.SPARK_X,
            y = WilyMechJawPlate.CELL_Y + WilyMechJawPlate.SPARK_Y +
                WilyMechJawPlate.dropOf(phase3Handler.jawPlate.frame),
            width = WilyMechJawPlate.SPARK_CELL_SIZE,
            height = WilyMechJawPlate.SPARK_CELL_SIZE
        )
    }

    /** The white flash over the game camera's view at the stand-up's light-up; not over the HUD (the UI camera). */
    private fun placeScreenFlash(sprite: GameSprite) {
        val alpha = if (standUpShown()) WilyMechStandUp.flashAlpha(phaseTransitionHandler.standUpClock) else 0f
        sprite.hidden = alpha <= 0f
        if (sprite.hidden) return
        sprite.setRegion(regions[SCREEN_FLASH_REGION])
        val view = services.gameCamera.toGameRectangle(GameObjectPools.fetch(GameRectangle::class))
        sprite.setBounds(view.getX(), view.getY(), view.getWidth(), view.getHeight())
        sprite.setAlpha(alpha)
    }

    /** The barrel behind the teeth of the open or parted plate ([WilyMechMouthBarrel]); a freeze holds it dark. */
    private fun placeMouthBarrel(sprite: GameSprite) {
        val barrel = phase3Handler.mouthBarrel
        sprite.hidden = currentPhase != WilyFinalBossPhase.PHASE_3 || !barrel.isShown ||
            phase3Handler.brokenUp(WilyMechBreakupPart.PLATE)
        if (sprite.hidden) return
        val barrelIsDark = frozen || defeated
        val printer = phase3Handler.cubePrinter
        val frame = if (printer.phase == WilyMechCubePrinterPhase.OFF)
            when {
                barrelIsDark -> barrel.printFrame(0f)
                phase3Handler.mouthGlowsForElectricOrb() -> barrel.frame(phase3Handler.mouthWarmUpTime())
                else -> barrel.flameSlot(phase3Handler.mouthFlameFrame())
            }
        else barrel.printFrame(if (barrelIsDark) 0f else printer.glow)
        sprite.setRegion(mouthBarrelFrames[frame])
        placeMechPart(
            sprite = sprite,
            x = WilyMechMouthBarrel.CELL_X,
            y = WilyMechMouthBarrel.CELL_Y + barrel.dropOn(phase3Handler.jawPlate.frame),
            width = WilyMechMouthBarrel.CELL_WIDTH,
            height = WilyMechMouthBarrel.CELL_HEIGHT
        )
    }

    /**
     * The jaw plate: its frame is the plate's ([WilyMechJawPlate.frame]). It draws over the docked head, and under all of
     * the head away from its dock ([Phase3Handler.headOverPlate]). The stand-up places it itself
     * ([placeStandUpJawPlate]).
     */
    private fun placeJawPlate(sprite: GameSprite) {
        sprite.hidden = currentPhase != WilyFinalBossPhase.PHASE_3 ||
            phase3Handler.brokenUp(WilyMechBreakupPart.PLATE)
        if (sprite.hidden) return
        sprite.priority.value = if (phase3Handler.headOverPlate()) WilyMechPose.JAW_PLATE_UNDER_HEAD_DRAW_VALUE
        else WilyMechPose.JAW_PLATE_DRAW_VALUE
        if (standUpShown()) {
            placeStandUpJawPlate(sprite)
            return
        }
        sprite.setRegion(jawPlateRegion())
        placeMechPart(
            sprite = sprite,
            x = WilyMechJawPlate.CELL_X,
            y = WilyMechJawPlate.CELL_Y,
            width = WilyMechJawPlate.CELL_WIDTH,
            height = WilyMechJawPlate.CELL_HEIGHT
        )
    }

    /**
     * The jaw plate in the stand-up: it shows with the rising mech, where it hangs open, flies up to the capsule, and
     * from [WilyMechStandUp.PLATE_SHUT_TIME] is shut over Dr. Wily and moves with the capsule. Its light is the mech's on
     * the way up, and the lit capsule's from its bite on.
     */
    private fun placeStandUpJawPlate(sprite: GameSprite) {
        val lightFrame = mechLightFrame()
        sprite.hidden = lightFrame == WilyMechPose.LYING_SILHOUETTE_FRAME
        if (sprite.hidden) return
        val plateIsShut = WilyMechStandUp.plateShut(phaseTransitionHandler.standUpClock)
        sprite.setRegion(
            if (plateIsShut) jawPlateFrames[WilyMechJawPlate.CLOSED_FRAME] else jawPlateLightFrames[lightFrame]
        )
        placeMechPart(
            sprite = sprite,
            x = WilyMechJawPlate.CELL_X,
            y = WilyMechJawPlate.CELL_Y,
            width = WilyMechJawPlate.CELL_WIDTH,
            height = WilyMechJawPlate.CELL_HEIGHT
        )
        val position = shutPlateBottomLeft(
            artDrop = if (plateIsShut) 0 else WilyMechJawPlate.dropOf(WilyMechJawPlate.OPEN_FRAME),
            out = GameObjectPools.fetch(Vector2::class)
        ).add(standUpPlateFromShut(GameObjectPools.fetch(Vector2::class)))
        sprite.setPosition(position.x, position.y)
    }

    /**
     * Sets [out] to the bottom left of the plate's cell, game px, that puts a plate drawn [artDrop] art px down in its
     * cell on its shut place on the capsule.
     */
    private fun shutPlateBottomLeft(artDrop: Int, out: Vector2): Vector2 {
        val px = ConstVals.GAME_PX_PER_NES_PX.toFloat()
        val right = WilyMechJawPlate.CELL_X - WilyMechPose.HEAD_CELL_X
        val down = WilyMechJawPlate.CELL_Y - WilyMechPose.HEAD_CELL_Y + WilyMechJawPlate.CELL_HEIGHT - artDrop
        return capsuleFrameTopLeft(out).add(right * px, -down * px)
    }

    /** Sets [out] to the way from the plate's shut place on the capsule to the drawn plate of the stand-up, game px. */
    private fun standUpPlateFromShut(out: Vector2): Vector2 {
        val clock = phaseTransitionHandler.standUpClock
        if (WilyMechStandUp.plateShut(clock)) return out.setZero()
        val shut = shutPlateBottomLeft(
            artDrop = WilyMechJawPlate.dropOf(WilyMechJawPlate.OPEN_FRAME),
            out = GameObjectPools.fetch(Vector2::class)
        )
        return WilyMechPose.cellBottomLeft(
            room = room,
            x = WilyMechJawPlate.CELL_X,
            y = WilyMechJawPlate.CELL_Y,
            height = WilyMechJawPlate.CELL_HEIGHT,
            dropY = mechDropY(),
            out = out
        ).sub(shut).scl(1f - WilyMechStandUp.plateUpRatio(clock))
    }

    private fun jawPlateRegion() =
        jawPlateFrames[phase3Handler.damageLevel * WilyMechJawPlate.FRAMES + phase3Handler.jawPlate.frame]

    /** Places a part of the mech: [mechDropY] art px under its standing place. */
    private fun placeMechPart(sprite: GameSprite, x: Int, y: Int, width: Int, height: Int) {
        sprite.setSize(width * ConstVals.GAME_PX_PER_NES_PX, height * ConstVals.GAME_PX_PER_NES_PX)
        val bottomLeft = WilyMechPose.cellBottomLeft(
            room = room,
            x = x,
            y = y,
            height = height,
            dropY = mechDropY(),
            out = GameObjectPools.fetch(Vector2::class)
        )
        sprite.setPosition(bottomLeft.x, bottomLeft.y)
    }

    /** The flames that stay on the breaking ship, over the hull, from their stage on; they shake with the hull. */
    private fun addBreakupFlameSprites(builder: SpritesComponentBuilder) {
        for (i in 0 until WilyShipBreakup.SHIP_FLAMES.size) {
            builder.sprite(
                key = BREAKUP_FLAME_KEYS[i],
                sprite = GameSprite(DrawingPriority(
                    section = DrawingSection.PLAYGROUND,
                    value = 4
                ))
            )
            builder.preProcess { _, sprite ->
                val anchor = WilyShipBreakup.SHIP_FLAMES[i]
                sprite.hidden = breakupStageShown() < anchor.stage || shipHidden()
                if (sprite.hidden) return@preProcess
                val px = ConstVals.GAME_PX_PER_NES_PX
                val size = WilyShipBreakupEffect.FLAME.frameSize * px
                sprite.setRegion(breakupFlameFrames[WilyShipBreakup.flameFrame(
                    time = phaseTransitionHandler.breakupClock,
                    index = i
                )])
                sprite.setSize(size, size)
                val center = shipDrawCenter(GameObjectPools.fetch(Vector2::class))
                val centerY = center.y + (anchor.y + breakupShakeY() + WilyShipBreakup.FLAME_CENTER_ABOVE_ANCHOR) * px
                sprite.setPosition(center.x + anchor.x * px - size / 2f, centerY - size / 2f)
            }
        }
    }

    /** The fires on the head that fell to the floor at the defeat; they do not blink with it. */
    private fun addFallenHeadFlameSprites(builder: SpritesComponentBuilder) {
        for (i in FALLEN_HEAD_FLAME_KEYS.indices) {
            builder.sprite(
                key = FALLEN_HEAD_FLAME_KEYS[i],
                sprite = mechPartSprite(
                    value = WilyMechPose.FALLEN_HEAD_FLAME_DRAW_VALUE,
                    followsHead = true
                )
            )
            builder.preProcess { _, sprite ->
                sprite.hidden = !phase3Handler.fallenHeadBurns()
                if (sprite.hidden) return@preProcess
                val px = ConstVals.GAME_PX_PER_NES_PX
                val size = WilyShipBreakupEffect.FLAME.frameSize * px
                sprite.setRegion(breakupFlameFrames[WilyShipBreakup.flameFrame(
                    time = phase3Handler.clock,
                    index = i
                )])
                sprite.setSize(size, size)
                val center = shipDrawCenter(GameObjectPools.fetch(Vector2::class))
                sprite.setCenter(
                    center.x + WilyMechHeadFall.FLAMES[2 * i] * px,
                    center.y + WilyMechHeadFall.FLAMES[2 * i + 1] * px
                )
            }
        }
    }

    /** The stage the breaking ship shows, or -1 when no break-up is drawn (the pause, the other transitions). */
    private fun breakupStageShown(): Int {
        val handler = phaseTransitionHandler
        if (!handler.active || !handler.inShipBreakup) return -1
        if (handler.state != WilyPhaseTransState.INIT && handler.state != WilyPhaseTransState.FLY_UP) return -1
        return handler.breakupStage
    }

    /** The sprite shake of the break-up in art px: only before the fly-up. */
    private fun breakupShakeY(): Int {
        val handler = phaseTransitionHandler
        if (!handler.active || !handler.inShipBreakup || handler.state != WilyPhaseTransState.INIT) return 0
        return WilyShipBreakup.breakupShakeY(handler.breakupClock)
    }

    /** The right pod's thruster flew off: its flame and its light are hidden. */
    private fun rightThrusterLost() = breakupStageShown() >= WilyShipBreakup.RIGHT_THRUSTER_LOST_STAGE

    private fun steamSprite() = GameSprite(DrawingPriority(
        section = DrawingSection.PLAYGROUND,
        value = 4
    )).also {
        it.setSize(STEAM_FRAME_WIDTH * ConstVals.GAME_PX_PER_NES_PX, STEAM_FRAME_HEIGHT * ConstVals.GAME_PX_PER_NES_PX)
    }

    /** Puts the bottom center of the steam frame on its vent, ([ventX], [ventY]) game px from the hull center. */
    private fun placeSteam(sprite: GameSprite, ventX: Float, ventY: Float, framesLate: Int) {
        sprite.hidden = defeated || frozen || phaseTransitionHandler.active ||
            currentPhase != WilyFinalBossPhase.PHASE_2 || !phase2Handler.collapsed()
        if (sprite.hidden) return
        sprite.setRegion(steamFrames[steamFrame(
            time = phase2Handler.collapseTime,
            framesLate = framesLate
        )])
        val center = shipDrawCenter(GameObjectPools.fetch(Vector2::class))
        sprite.setPosition(center.x + ventX - sprite.width / 2f, center.y + ventY)
    }

    /**
     * The art of one cannon hole, [side] -1 for the left one, 1 for the right one and 0 for the bottom one: the strips
     * are drawn for the left hole, so the right one flips them and the bottom one turns them a quarter turn to point down.
     */
    private fun placeCannon(sprite: GameSprite, side: Int) {
        val strip = cannonStrip(side)
        sprite.hidden = strip == null
        if (strip == null) return
        val frame = when (strip) {
            WilyCapsuleCannonStrip.IDLE -> WilyCapsuleCannons.idleFrame(cannonArtClock)
            WilyCapsuleCannonStrip.CHARGE_UP -> WilyCapsuleCannons.chargeUpFrame(
                progress = cannonChargeUpProgress(),
                artClock = cannonArtClock
            )
            WilyCapsuleCannonStrip.LAUNCH_MUZZLE -> WilyCapsuleCannons.launchMuzzleFrame(timeSinceCannonVolley())
        }
        sprite.setRegion(cannonFrames[strip][frame])
        sprite.setFlip(side > 0, false)
        val size = strip.frameSize * ConstVals.GAME_PX_PER_NES_PX
        sprite.setSize(size, size)
        sprite.setOriginCenter()
        sprite.rotation = if (side == 0) 90f else 0f
        val center = body.getCenter()
        if (side == 0) sprite.setCenter(center.x, center.y + WilyCapsuleCannons.BOTTOM_HOLE_Y)
        else sprite.setCenter(
            center.x + side * WilyCapsuleCannons.SIDE_HOLE_X,
            center.y + WilyCapsuleCannons.SIDE_HOLE_Y
        )
    }

    /**
     * The strip of one cannon hole ([placeCannon]): the launch muzzle just after a volley flies out, the charge-up
     * before it, the idle smolder otherwise; null when the hole shows nothing. Only the hole of a whole barrel shows
     * art ([Phase2Handler.barrelBroken]): the bottom hole only in hard mode, and it has no idle art. Phase 3 shows the
     * art only under the shut jaw plate of the plate card.
     */
    private fun cannonStrip(side: Int): WilyCapsuleCannonStrip? {
        if (defeated || frozen || phaseTransitionHandler.active) return null
        return when (currentPhase) {
            WilyFinalBossPhase.PHASE_2 -> when {
                phase2Handler.barrelBroken(side) -> null
                phase2Handler.timeSinceVolley < WilyCapsuleCannons.LAUNCH_MUZZLE_DURATION ->
                    WilyCapsuleCannonStrip.LAUNCH_MUZZLE
                WilyCapsuleCannons.phase2ChargeUpProgress(phase2Handler.getCannonTimeRatio()) >= 0f ->
                    WilyCapsuleCannonStrip.CHARGE_UP
                side == 0 -> null
                else -> WilyCapsuleCannonStrip.IDLE
            }

            WilyFinalBossPhase.PHASE_3 -> when {
                !phase3Handler.cannonsShown() -> null
                phase2Handler.barrelBroken(side) -> null
                phase3Handler.timeSinceVolley < WilyCapsuleCannons.LAUNCH_MUZZLE_DURATION ->
                    WilyCapsuleCannonStrip.LAUNCH_MUZZLE
                phase3Handler.volleyPending() -> WilyCapsuleCannonStrip.CHARGE_UP
                side == 0 -> null
                else -> WilyCapsuleCannonStrip.IDLE
            }

            else -> null
        }
    }

    private fun cannonChargeUpProgress() =
        if (currentPhase == WilyFinalBossPhase.PHASE_3) phase3Handler.getCannonTimeRatio()
        else WilyCapsuleCannons.phase2ChargeUpProgress(phase2Handler.getCannonTimeRatio())

    private fun timeSinceCannonVolley() =
        if (currentPhase == WilyFinalBossPhase.PHASE_3) phase3Handler.timeSinceVolley else phase2Handler.timeSinceVolley

    /**
     * Flies a capsule orb from [position] (a hole) to [target]; it pauses there [delay], then launches at Mega Man at
     * [launchSpeed] (tiles per second) by itself ([WilyCapsuleOrb]); with [steersAroundPlatforms] it steers around the
     * arena platforms after its launch ([WilyCapsuleOrb.STEERS_AROUND_PLATFORMS]).
     */
    private fun spawnCapsuleOrb(
        position: Vector2,
        target: Vector2,
        delay: Float,
        launchSpeed: Float,
        steersAroundPlatforms: Boolean
    ): WilyCapsuleOrb {
        val orb = MegaEntityFactory.fetch(WilyCapsuleOrb::class)!!
        orb.spawn(
            props(
                ConstKeys.POSITION pairTo position,
                ConstKeys.OWNER pairTo this,
                ConstKeys.CULL_OUT_OF_BOUNDS pairTo false,
                ConstKeys.TARGET pairTo target,
                ConstKeys.SPEED pairTo Phase2ConstVals.ORB_FLYOUT_SPEED * ConstVals.PPM,
                ConstKeys.DELAY pairTo delay,
                ConstKeys.PLAYER pairTo targetPlayer,
                "${ConstKeys.LAUNCH}_${ConstKeys.SPEED}" pairTo launchSpeed * ConstVals.PPM,
                ConstKeys.BOUNDS pairTo room,
                WilyCapsuleOrb.STEERS_AROUND_PLATFORMS pairTo steersAroundPlatforms
            )
        )
        if (!capsuleOrbs.contains(orb, true)) capsuleOrbs.add(orb)
        return orb
    }

    /** The time an orb takes from [from] to its pause point [to] at the fly-out speed. */
    private fun orbFlyOutTime(from: Vector2, to: Vector2) = from.dst(to) / (Phase2ConstVals.ORB_FLYOUT_SPEED * ConstVals.PPM)

    private fun WilyCapsuleOrb?.waitsToLaunch() = this != null && existenceState.liveAfterUpdate && launchPending

    /**
     * The hum of the launched capsule orbs: one loop while any of them flies, in both orb phases; a defeat or a phase
     * change stops it. It runs before the early returns of the update, so a freeze does not hold it. The loop goes
     * through the audio service, not the entity's audio component, so that a stop from onDestroy still reaches it.
     */
    private fun updateOrbFlightLoop() {
        for (i in capsuleOrbs.size - 1 downTo 0) if (!capsuleOrbs[i].existenceState.liveAfterUpdate) capsuleOrbs.removeIndex(i)
        var anyFlying = false
        for (i in 0 until capsuleOrbs.size) if (capsuleOrbs[i].orbState == WilyCapsuleOrb.WilyCapsuleOrbState.FLYING) anyFlying = true
        val orbLoopPlays = anyFlying && !defeated && !phaseTransitionHandler.active
        if (orbLoopPlays && !orbFlightLooping) services.audio.playSound(
            key = SoundAsset.CAPSULE_ORB_FLIGHT_LOOP_SOUND,
            loop = true
        )
        if (!orbLoopPlays && orbFlightLooping) services.audio.stopSound(SoundAsset.CAPSULE_ORB_FLIGHT_LOOP_SOUND)
        orbFlightLooping = orbLoopPlays
    }

    private fun stopOrbFlightLoop() {
        if (orbFlightLooping) services.audio.stopSound(SoundAsset.CAPSULE_ORB_FLIGHT_LOOP_SOUND)
        orbFlightLooping = false
        capsuleOrbs.clear()
    }

    /**
     * The creak of the slingshot, once per strain, a fake's too, cut as the strain ends: it is made longer than a strain.
     * A defeat, a freeze, a gloat or a break reaction cuts it, and it starts again when the strain goes on. As
     * [updateOrbFlightLoop], it runs before the early returns of the update and through the audio service.
     */
    private fun updateSlingshotStrainSound() {
        val slingshotStrains = !frozen && phase2Handler.slingshotStrains()
        if (!slingshotStrains) stopSlingshotStrainSound()
        else if (!slingshotStrainSounding) {
            services.audio.playSound(
                key = SoundAsset.CAPSULE_SLINGSHOT_STRAIN_SOUND,
                loop = false
            )
            slingshotStrainSounding = true
        }
    }

    private fun stopSlingshotStrainSound() {
        if (slingshotStrainSounding) services.audio.stopSound(SoundAsset.CAPSULE_SLINGSHOT_STRAIN_SOUND)
        slingshotStrainSounding = false
    }

    private fun lazorMuzzleSprite() = GameSprite(DrawingPriority(
        section = DrawingSection.PLAYGROUND,
        value = 5
    ))
        .also { it.setSize(3f * ConstVals.PPM, 3f * ConstVals.PPM) }

    /** The flare of one beam hole, [side] -1 for the left one and 1 for the right one. */
    private fun placeLazorMuzzle(sprite: GameSprite, side: Float) {
        val center = shipDrawCenter(GameObjectPools.fetch(Vector2::class))
        sprite.setCenter(center.x + side * 4f * ConstVals.PPM, center.y - 3f * ConstVals.PPM)
        sprite.setFlip(side > 0f, false)
        sprite.hidden = frozen || phaseTransitionHandler.active || currentPhase != WilyFinalBossPhase.PHASE_1 ||
            stateMachines.get(currentPhase).getCurrentElement() != WilyPhase1State.FIRE_LAZORS ||
            phase1Handler.lazorCompletionStarted
    }

    private fun loadGlowFrames(region: TextureRegion, out: Array<TextureRegion>) {
        for (i in 0 until WilyVolleyWarmUp.GLOW_FRAMES) out.add(
            TextureRegion(
                region,
                i * WilyVolleyWarmUp.GLOW_FRAME_WIDTH,
                0,
                WilyVolleyWarmUp.GLOW_FRAME_WIDTH,
                WilyVolleyWarmUp.GLOW_FRAME_HEIGHT
            )
        )
    }

    private fun mouthGlowSprite() = GameSprite(DrawingPriority(
        section = DrawingSection.PLAYGROUND,
        value = 5
    )).also {
        it.setSize(
            WilyVolleyWarmUp.GLOW_FRAME_WIDTH * ConstVals.GAME_PX_PER_NES_PX,
            WilyVolleyWarmUp.GLOW_FRAME_HEIGHT * ConstVals.GAME_PX_PER_NES_PX
        )
    }

    /**
     * Centers the glow frame on the point where the volley's pellets spawn; the art holds the jaw's place. In phase 3
     * that point is the slot of the mouth barrel, and the glow moves with its rise and recoil.
     */
    private fun placeMouthGlow(sprite: GameSprite) {
        val time = when {
            defeated || frozen || phaseTransitionHandler.active -> WilyVolleyWarmUp.NONE
            currentPhase == WilyFinalBossPhase.PHASE_1 -> phase1Handler.volleyWarmUpTime()
            currentPhase == WilyFinalBossPhase.PHASE_3 -> phase3Handler.mouthWarmUpTime()
            else -> WilyVolleyWarmUp.NONE
        }
        val inPhase1 = currentPhase == WilyFinalBossPhase.PHASE_1
        val glowIsElectric = currentPhase == WilyFinalBossPhase.PHASE_3 && phase3Handler.mouthGlowsForElectricOrb()
        val frame = when {
            time == WilyVolleyWarmUp.NONE -> -1
            inPhase1 -> if (WilyVolleyWarmUp.shipGlowShown(time)) WilyVolleyWarmUp.shipGlowFrame(time) else -1
            glowIsElectric -> if (WilyVolleyWarmUp.glowShown(time)) WilyVolleyWarmUp.glowFrame(time) else -1
            else -> phase3Handler.mouthFlameFrame()
        }
        sprite.hidden = frame < 0
        if (sprite.hidden) return
        val frames = if (glowIsElectric) electricGlowFrames else mouthGlowFrames
        sprite.setRegion(frames[frame])
        val mouth = GameObjectPools.fetch(Vector2::class)
        if (currentPhase == WilyFinalBossPhase.PHASE_3) {
            phase3Handler.mouthCenter(mouth)
            mouth.y -= phase3Handler.mouthBarrel.dropOn(phase3Handler.jawPlate.frame) * ConstVals.GAME_PX_PER_NES_PX
        } else phase1Handler.volleyMouth(mouth)
        sprite.setCenter(mouth.x, mouth.y)
    }

    /** Charges through the start pause, ignites once as the beams turn on, then sustains. */
    private fun lazorMuzzleAnimator() = AnimatorBuilder()
        .setKeySupplier {
            when {
                !phase1Handler.lazorStartPauseTimer.isFinished() -> LAZOR_MUZZLE_CHARGE
                !phase1Handler.lazorIgniteTimer.isFinished() -> LAZOR_MUZZLE_IGNITE
                else -> LAZOR_MUZZLE_SUSTAIN
            }
        }
        .applyToAnimations { animations ->
            gdxArrayOf(LAZOR_MUZZLE_CHARGE, LAZOR_MUZZLE_IGNITE, LAZOR_MUZZLE_SUSTAIN).forEach {
                val loop = it != LAZOR_MUZZLE_IGNITE
                val animation = Animation(
                    region = regions[it],
                    rows = 1,
                    columns = LAZOR_MUZZLE_FRAMES,
                    frameDuration = LAZOR_MUZZLE_FRAME_DUR,
                    loop = loop
                )
                animations.put(it, animation)
            }
        }
        .build()

    private fun shipDrawCenter(out: Vector2): Vector2 =
        body.getCenter(out).add(flyByPullBack(), SHIP_DRAW_ABOVE_BODY * ConstVals.PPM + phase1Handler.shipMotion.offsetY)

    /** The center of the cell of the barrel on [mount] at the body, where its boxes go (no draw offset). */
    fun capsuleBarrelCenter(mount: WilyCapsuleBarrelMount, out: Vector2): Vector2 {
        WilyCapsuleHitShapes.barrelCenter(
            mount = mount,
            frameAboveBody = SHIP_DRAW_ABOVE_BODY * ConstVals.PPM,
            out = out
        )
        return out.add(body.getCenter())
    }

    /** The center of the cell of the barrel on [mount] at the drawn hull ([shipDrawCenter]), where its art goes. */
    fun capsuleBarrelDrawCenter(mount: WilyCapsuleBarrelMount, out: Vector2): Vector2 {
        WilyCapsuleHitShapes.barrelCenter(
            mount = mount,
            frameAboveBody = 0f,
            out = out
        )
        return out.add(shipDrawCenter(GameObjectPools.fetch(Vector2::class)))
            .add(0f, breakupShakeY() * ConstVals.GAME_PX_PER_NES_PX)
    }

    /** The capsule of phases 2 and 3 is there: not the phase 1 ship, nor its break-up, nor the nova of the defeat. */
    private fun capsuleShown() = breakupStageShown() <= 0 && !phase3Handler.headBlownUp() &&
        (currentPhase == WilyFinalBossPhase.PHASE_2 || currentPhase == WilyFinalBossPhase.PHASE_3)

    /** The capsule is the docked mech's head: phase 3 from the stand-up on. */
    private fun capsuleDocked() =
        currentPhase == WilyFinalBossPhase.PHASE_3 && (!phaseTransitionHandler.active || standUpShown())

    /** Sets [out] to the top left of the drawn capsule frame, world game px. */
    private fun capsuleFrameTopLeft(out: Vector2): Vector2 {
        val half = WilyCapsuleHitShapes.FRAME_SIZE * ConstVals.GAME_PX_PER_NES_PX / 2f
        return shipDrawCenter(out).add(-half, half + breakupShakeY() * ConstVals.GAME_PX_PER_NES_PX)
    }

    /**
     * The jets burn under the flying capsule: not frozen, docked, hidden or cut ([Phase2Handler.jetsCut]). In phase 2
     * their flames hurt for exactly as long.
     */
    private fun capsuleJetsShown() = capsuleShown() && !capsuleDocked() && !frozen && !shipHidden() &&
        !(currentPhase == WilyFinalBossPhase.PHASE_2 && phase2Handler.jetsCut)

    /** The strip of both jets: the burst while the hull speeds up into a hop, the idle burn otherwise. */
    private fun capsuleJetStrip() = if (currentPhase == WilyFinalBossPhase.PHASE_2 && phase2Handler.jetsBurst())
        WilyCapsuleFxStrip.JET_BURST else WilyCapsuleFxStrip.JET_IDLE

    /**
     * The capsule effects age, and smoke and backfire spawn by the share of the phase's health lost; nothing shows off
     * the capsule, and the effects end with it.
     */
    private fun updateCapsuleFx(delta: Float) {
        if (!capsuleShown()) {
            capsuleFx.reset()
            return
        }
        val max = getMaxHealth()
        val damage = if (max > 0) 1f - getCurrentHealth().toFloat() / max else 0f
        capsuleFx.update(
            delta = delta,
            damage = damage,
            frameTopLeft = capsuleFrameTopLeft(GameObjectPools.fetch(Vector2::class)),
            backfires = capsuleJetsShown()
        )
    }

    /** The ghosts of a slingshot snap: the hull's frame, under the player, so that a ghost never hides him. */
    private fun addCapsuleGhostSprites(builder: SpritesComponentBuilder) {
        for (i in 0 until CAPSULE_GHOST_KEYS.size) {
            builder.sprite(
                key = CAPSULE_GHOST_KEYS[i],
                sprite = GameSprite(DrawingPriority(
                    section = DrawingSection.PLAYGROUND,
                    value = 0
                ))
            )
            builder.preProcess { _, sprite ->
                val ghost = if (currentPhase == WilyFinalBossPhase.PHASE_2 && !phaseTransitionHandler.active)
                    phase2Handler.slingshotGhost(i) else null
                val hull = getComponent(SpritesComponent::class)!!.sprites[TAG]
                sprite.hidden = ghost == null || shipHidden() || hull.texture == null
                if (sprite.hidden) return@preProcess
                sprite.setRegion(hull)
                sprite.setSize(WILY_PHASE_2_SPRITE_WIDTH * ConstVals.PPM, WILY_PHASE_2_SPRITE_HEIGHT * ConstVals.PPM)
                sprite.setCenter(ghost!!.x, ghost.y + SHIP_DRAW_ABOVE_BODY * ConstVals.PPM)
                sprite.setAlpha(CAPSULE_GHOST_ALPHA * (1f - i.toFloat() / CAPSULE_GHOST_KEYS.size))
            }
        }
    }

    private fun addCapsuleFxSprites(builder: SpritesComponentBuilder) {
        for (side in 0..1) {
            val key = if (side == 0) CAPSULE_JET_LEFT else CAPSULE_JET_RIGHT
            builder.sprite(
                key = key,
                sprite = GameSprite(DrawingPriority(
                    section = DrawingSection.PLAYGROUND,
                    value = CAPSULE_JET_DRAW_VALUE
                ))
            )
            builder.preProcess { _, sprite ->
                placeCapsuleJet(
                    sprite = sprite,
                    side = side
                )
            }
        }
        for (i in 0 until CAPSULE_BACKFIRE_KEYS.size) {
            builder.sprite(
                key = CAPSULE_BACKFIRE_KEYS[i],
                sprite = GameSprite(DrawingPriority(
                    section = DrawingSection.PLAYGROUND,
                    value = 0
                ))
            )
            builder.preProcess { _, sprite ->
                placeCapsuleBackfire(
                    sprite = sprite,
                    nozzle = i
                )
            }
        }
        for (i in 0 until CAPSULE_SMOKE_KEYS.size) {
            builder.sprite(
                key = CAPSULE_SMOKE_KEYS[i],
                sprite = GameSprite(DrawingPriority(
                    section = DrawingSection.PLAYGROUND,
                    value = 0
                ))
            )
            builder.preProcess { _, sprite ->
                placeCapsuleFxCell(
                    sprite = sprite,
                    strip = WilyCapsuleFxStrip.DAMAGE_SMOKE,
                    age = capsuleFx.smokeAges[i],
                    x = capsuleFx.smokePivots[i].x - WilyCapsuleFx.SMOKE_PIVOT_X * ConstVals.GAME_PX_PER_NES_PX,
                    top = capsuleFx.smokePivots[i].y + WilyCapsuleFx.SMOKE_PIVOT_Y * ConstVals.GAME_PX_PER_NES_PX
                )
            }
        }
        builder.sprite(
            key = CAPSULE_HIT_SPARK,
            sprite = GameSprite(DrawingPriority(
                section = DrawingSection.PLAYGROUND,
                value = 0
            ))
        )
        builder.preProcess { _, sprite ->
            val half = WilyCapsuleFxStrip.HIT_SPARK.frameWidth * ConstVals.GAME_PX_PER_NES_PX / 2f
            placeCapsuleFxCell(
                sprite = sprite,
                strip = WilyCapsuleFxStrip.HIT_SPARK,
                age = capsuleFx.sparkAge,
                x = capsuleFx.sparkCenter.x - half,
                top = capsuleFx.sparkCenter.y + half
            )
        }
    }

    private fun placeCapsuleJet(sprite: GameSprite, side: Int) {
        sprite.hidden = !capsuleJetsShown()
        if (sprite.hidden) return
        val strip = capsuleJetStrip()
        val px = ConstVals.GAME_PX_PER_NES_PX.toFloat()
        val topLeft = capsuleFrameTopLeft(GameObjectPools.fetch(Vector2::class))
        sprite.setRegion(capsuleFxFrames[strip][capsuleFx.jetFrame()])
        sprite.setSize(strip.frameWidth * px, strip.frameHeight * px)
        sprite.setPosition(
            topLeft.x + WilyCapsuleFx.JET_CELLS[side * 2] * px,
            topLeft.y - (WilyCapsuleFx.JET_CELLS[side * 2 + 1] + strip.frameHeight) * px
        )
    }

    /** A backfire stays on its nozzle, so it follows the capsule; it shows only with the jets. */
    private fun placeCapsuleBackfire(sprite: GameSprite, nozzle: Int) {
        val px = ConstVals.GAME_PX_PER_NES_PX.toFloat()
        val topLeft = capsuleFrameTopLeft(GameObjectPools.fetch(Vector2::class))
        placeCapsuleFxCell(
            sprite = sprite,
            strip = WilyCapsuleFxStrip.BACKFIRE,
            age = if (capsuleJetsShown()) capsuleFx.backfireAges[nozzle] else -1f,
            x = topLeft.x + (WilyCapsuleFx.NOZZLES[nozzle * 2] - WilyCapsuleFx.BACKFIRE_PIVOT_X) * px,
            top = topLeft.y - (WilyCapsuleFx.NOZZLES[nozzle * 2 + 1] - WilyCapsuleFx.BACKFIRE_PIVOT_Y) * px
        )
    }

    /**
     * One cell of a one-shot capsule effect at [age], its top left at [x], [top] (world game px). It does not blink
     * with the hull: a hit starts the spark and the damage blink together.
     */
    private fun placeCapsuleFxCell(sprite: GameSprite, strip: WilyCapsuleFxStrip, age: Float, x: Float, top: Float) {
        if (capsuleDocked()) {
            sprite.priority.section = DrawingSection.BACKGROUND
            sprite.priority.value = WilyMechPose.HEAD_DAMAGE_DRAW_VALUE
        } else {
            sprite.priority.section = DrawingSection.PLAYGROUND
            sprite.priority.value = CAPSULE_FX_DRAW_VALUE
        }
        val frame = capsuleFx.frame(
            strip = strip,
            age = age
        )
        sprite.hidden = frame < 0 || !capsuleShown()
        if (sprite.hidden) return
        val px = ConstVals.GAME_PX_PER_NES_PX.toFloat()
        sprite.setRegion(capsuleFxFrames[strip][frame])
        sprite.setSize(strip.frameWidth * px, strip.frameHeight * px)
        sprite.setPosition(x, top - strip.frameHeight * px)
    }

    /**
     * The hull's contact damagers in phases 2 and 3, fitted to the art down to its bottom corners
     * ([WilyCapsuleHitShapes.placeHullDamager]); the barrels hurt with their own.
     */
    private fun addHullDamagers(body: Body, debugShapes: Array<() -> IDrawableShape?>) {
        for (index in 0 until hullDamagers.size) {
            val damager = hullDamagers[index]
            damager.setActive(true)
            body.addFixture(damager)
            debugShapes.add { damager }
        }
    }

    private fun createHullDamagers() = Array<Fixture>().also { damagers ->
        for (index in 0 until WilyCapsuleHitShapes.hullDamagerCount) {
            val box = GameRectangle()
            val damager = Fixture(
                body = body,
                type = FixtureType.DAMAGER,
                rawShape = box
            )
            WilyCapsuleHitShapes.placeHullDamager(
                index = index,
                frameAboveBody = SHIP_DRAW_ABOVE_BODY * ConstVals.PPM,
                box = box,
                offset = damager.offsetFromBodyAttachment
            )
            damagers.add(damager)
        }
    }

    /**
     * The barrels show with the capsule of phases 2 and 3, in the transitions too, and blink with it. On the cracking
     * skull of the defeat they show until they blow off ([WilyCapsuleBarrel.blowOff]).
     */
    fun capsuleBarrelHidden() = currentPhase == WilyFinalBossPhase.PHASE_1 ||
        (shipHidden() && !phase3Handler.brokenUp(WilyMechBreakupPart.HEAD))

    /**
     * A barrel's damagers (whole or stub, in place of fixed cannon circles) and a whole barrel's shields work in phases
     * 2 and 3, also in the stand-up. The shields bounce shots, and a shot of Mega Man that touches one costs the barrel
     * health ([capsuleBarrelsTakeHits]).
     */
    fun capsuleBarrelFixturesOn() = currentPhase == WilyFinalBossPhase.PHASE_2 ||
        currentPhase == WilyFinalBossPhase.PHASE_3

    /**
     * Sets [out] to the draw priority of a barrel: over the hull in the playground in phase 2; in phase 3
     * between the head damage and the jaw plate, which draws over every barrel of the docked head in every plate state
     * and under all of the head away from its dock ([Phase3Handler.headOverPlate]).
     */
    fun capsuleBarrelPriority(out: DrawingPriority) {
        if (!capsuleDocked()) {
            out.section = DrawingSection.PLAYGROUND
            out.value = CAPSULE_BARREL_DRAW_VALUE
            return
        }
        out.section = DrawingSection.BACKGROUND
        out.value = WilyMechPose.BARREL_DRAW_VALUE
    }

    /**
     * A barrel takes hits in the phase 2 and phase 3 fights (owner, 2026-12-22): in phase 3 docked, in the sortie, and
     * with the jaw plate open or closed; and in the whole stand-up (owner, 2026-12-24). Not in the transition out of
     * phase 1, nor after the defeat.
     */
    fun capsuleBarrelsTakeHits() =
        (currentPhase == WilyFinalBossPhase.PHASE_2 || currentPhase == WilyFinalBossPhase.PHASE_3) &&
            (!phaseTransitionHandler.active || standUpShown()) && !defeated

    /**
     * The time that a barrel stays broken runs in the fights of phases 2 and 3, also in a gloat and a break reaction;
     * it holds in a freeze and in a transition, and after the defeat.
     */
    fun capsuleBarrelRespawnClockRuns() = capsuleBarrelsTakeHits() && !phaseTransitionHandler.active && !frozen

    /**
     * A new barrel blinks in, and completes, only between the moves that it would change
     * ([Phase2Handler.barrelsMayRespawn], [Phase3Handler.barrelsMayRespawn]).
     */
    fun capsuleBarrelsMayRespawn() = capsuleBarrelRespawnClockRuns() && when (currentPhase) {
        WilyFinalBossPhase.PHASE_2 -> phase2Handler.barrelsMayRespawn()
        WilyFinalBossPhase.PHASE_3 -> phase3Handler.barrelsMayRespawn()
        else -> false
    }

    /** True when [shape] touches a shield box of a barrel that is on ([WilyCapsuleBarrel.cutsThrough]). */
    fun capsuleBarrelTouches(shape: IGameShape2D) =
        phase2Handler.leftBarrel?.shieldTouches(shape) == true ||
            phase2Handler.rightBarrel?.shieldTouches(shape) == true ||
            phase2Handler.bottomBarrel?.shieldTouches(shape) == true

    /** True when [shield] stands in for the bare capsule of the stand-up, where Dr. Wily takes no damage. */
    fun shieldsBareCapsule(shield: IFixture) = standUpShown() && phase3Handler.shieldsBareCapsule(shield)

    fun capsuleCollapsed() = currentPhase == WilyFinalBossPhase.PHASE_2 && phase2Handler.collapsed()

    /**
     * A barrel broke: it costs the boss no health. In phase 2 the break reaction starts, or starts again
     * ([Phase2ConstVals.BREAK_REACTION_DURATION]); a freeze ends it. In phase 3 only Wily's face reacts for as long
     * ([Phase3Handler.startBreakFace]): the state machine, the fists, the cubes and the jaw plate run on. A defeated
     * boss, or one in the transition out of phase 1, does not react.
     */
    fun onCapsuleBarrelBroken() {
        GameLogger.debug(TAG, "onCapsuleBarrelBroken(): frozen=$frozen")
        if (!capsuleBarrelsTakeHits()) return
        when (currentPhase) {
            WilyFinalBossPhase.PHASE_2 -> phase2Handler.startBreakReaction()
            WilyFinalBossPhase.PHASE_3 -> phase3Handler.startBreakFace()
            else -> {}
        }
    }

    private fun flyByPullBack(): Float {
        if (currentPhase != WilyFinalBossPhase.PHASE_1 || phaseTransitionHandler.active) return 0f
        if (delayBetweenStates.isFinished()) return 0f
        if (stateMachines.get(currentPhase).getCurrentElement() != WilyPhase1State.FLY_BY) return 0f
        val px = WilyShipFlightFx.pullBack(
            delayRatio = delayBetweenStates.getRatio(),
            movingRight = phase1Handler.flyByMovingRight
        )
        return px * ConstVals.GAME_PX_PER_NES_PX
    }

    /** Lights the hangar background from the thrusters; in a swoop or fly-out the light grows with the drawn ship. */
    private fun addShipLights() {
        if (lightKeys.isEmpty || frozen) return

        if (!phaseTransitionHandler.active && currentPhase != WilyFinalBossPhase.PHASE_1) {
            if (currentPhase == WilyFinalBossPhase.PHASE_2 && !shipHidden()) addCapsuleLight()
            return
        }

        if (!phaseTransitionHandler.active) {
            val state = stateMachines.get(currentPhase).getCurrentElement() as WilyPhase1State
            if (state == WilyPhase1State.SWOOP || state == WilyPhase1State.FLY_OUT) {
                if (shipHidden()) return
                val index = shipAnimator.currentAnimation?.getIndex() ?: return
                val frame = if (state == WilyPhase1State.SWOOP) index else WilyShipLight.flyOutFrame(index)
                val px = ConstVals.GAME_PX_PER_NES_PX
                val scale = WilyShipLight.swoopScale(frame) * px
                val center = shipDrawCenter(GameObjectPools.fetch(Vector2::class))
                for (side in -1..1 step 2) {
                    val nozzle = GameObjectPools.fetch(Vector2::class)
                        .set(center.x + side * WilyShipLight.NOZZLE_X * scale, center.y - WilyShipLight.NOZZLE_Y * scale)
                    addLight(
                        center = nozzle,
                        radius = WilyShipLight.swoopRadius(frame),
                        cap = WilyShipLight.swoopCap(frame)
                    )
                }
                return
            }
        }

        val thrusters = selectShipThrusters()
        addFlameLight(thrusters.leftPod)
        addFlameLight(thrusters.rightPod)
    }

    private fun addCapsuleLight() {
        val px = ConstVals.GAME_PX_PER_NES_PX
        val bodyCenter = body.getCenter()
        val center = GameObjectPools.fetch(Vector2::class)
        val step = WilyCapsuleLight.step(capsuleLightClock)
        for (circle in 0 until WilyCapsuleLight.CIRCLES) {
            center.set(
                bodyCenter.x + WilyCapsuleLight.x(circle) * px,
                bodyCenter.y - WilyCapsuleLight.y(circle) * px
            )
            addLight(
                center = center,
                radius = WilyCapsuleLight.radius(
                    circle = circle,
                    step = step
                ),
                cap = WilyCapsuleLight.CAP
            )
        }
    }

    private fun addFlameLight(flame: WilyShipThrusterFlame) {
        if (!flameShown(flame)) return
        val px = ConstVals.GAME_PX_PER_NES_PX
        val center = shipDrawCenter(GameObjectPools.fetch(Vector2::class))
        val half = WilyShipThrusters.ART_FRAME_PX * px / 2f
        val nozzle = GameObjectPools.fetch(Vector2::class)
            .set(center.x - half + flame.anchorX * px, center.y + half - flame.anchorY * px)
        addLight(
            center = nozzle,
            radius = WilyShipLight.radius(flame.tier),
            cap = WilyShipLight.FULL_CAP
        )
    }

    /**
     * Lights the hangar and the lying mech.
     *
     * @param radius in NES px.
     */
    private fun addLight(center: Vector2, radius: Int, cap: Int) {
        val worldRadius = (radius * ConstVals.GAME_PX_PER_NES_PX).toInt()
        services.lights.add(
            keys = lightKeys,
            center = center,
            radius = worldRadius,
            radiance = cap.toFloat()
        )
        mechLights.add(
            x = center.x,
            y = center.y,
            radius = worldRadius.toFloat(),
            cap = cap
        )
    }

    /** True while the hull shows its tilt pose in flight: before a fly-by launches and in a fly-in's retro burn. */
    private fun shipTilted(state: WilyPhase1State) = when (state) {
        WilyPhase1State.FLY_BY -> !delayBetweenStates.isFinished()
        WilyPhase1State.FLY_IN -> phase1Handler.flyInRetroBurn
        else -> false
    }

    private fun updateFlightFx(delta: Float) {
        if (currentPhase != WilyFinalBossPhase.PHASE_1 || phaseTransitionHandler.active || frozen) {
            flightFx.reset()
            return
        }
        val state = stateMachines.get(currentPhase).getCurrentElement() as WilyPhase1State
        val sideFlight = state == WilyPhase1State.FLY_BY || state == WilyPhase1State.FLY_IN ||
            state == WilyPhase1State.DROP_BOMB
        val speed = abs(body.physics.velocity.x) / ConstVals.PPM
        val flying = sideFlight && speed >= WilyShipThrusters.TIER_L_MIN_SPEED && !shipHidden()
        val center = shipDrawCenter(GameObjectPools.fetch(Vector2::class))
        flightFx.update(
            delta = delta,
            flying = flying,
            x = center.x,
            y = center.y,
            flipX = shipFlipX(),
            inTiltPose = shipTilted(state)
        )
    }

    /** A boom stays behind a fly-by that starts on screen; the later passes start outside the room. */
    private fun launchBoom() {
        val center = shipDrawCenter(GameObjectPools.fetch(Vector2::class))
        if (!room.contains(center)) return
        val behind = WilyShipFlightFx.BOOM_BEHIND_PX * ConstVals.GAME_PX_PER_NES_PX
        val x = center.x + if (phase1Handler.flyByMovingRight) -behind else behind
        flightFx.launch(
            x = x,
            y = center.y,
            flipX = shipFlipX()
        )
    }

    private fun addFlightFxSprites(builder: SpritesComponentBuilder) {
        for (i in 0 until WilyShipFlightFx.AFTERIMAGE_COUNT) {
            builder.sprite(
                key = FX_AFTERIMAGES[i],
                sprite = GameSprite(DrawingPriority(
                    section = DrawingSection.PLAYGROUND,
                    value = 0
                ))
            )
            builder.preProcess { _, sprite ->
                val ghost = flightFx.afterimages[i]
                val strip =
                    if (ghost.inTiltPose) WilyShipFxStrip.AFTERIMAGE_TILT else WilyShipFxStrip.AFTERIMAGE_FLY
                sprite.hidden = !flightFx.visible(ghost)
                if (!sprite.hidden) placeFx(
                    sprite = sprite,
                    strip = strip,
                    frame = flightFx.frame(ghost),
                    x = ghost.x,
                    y = ghost.y,
                    flipX = ghost.flipX
                )
            }
        }

        builder.sprite(
            key = FX_BOOM,
            sprite = GameSprite(DrawingPriority(
                section = DrawingSection.PLAYGROUND,
                value = 2
            ))
        )
        builder.preProcess { _, sprite ->
            val boom = flightFx.boom
            sprite.hidden = !flightFx.boomVisible
            if (!sprite.hidden) {
                val strip = WilyShipFxStrip.LAUNCH_BOOM
                placeFx(
                    sprite = sprite,
                    strip = strip,
                    frame = flightFx.boomFrame,
                    x = boom.x,
                    y = boom.y,
                    flipX = boom.flipX
                )
            }
        }

        builder.sprite(
            key = FX_SHOCK_ARC,
            sprite = GameSprite(DrawingPriority(
                section = DrawingSection.PLAYGROUND,
                value = 4
            ))
        )
        builder.preProcess { _, sprite ->
            val offset =
                if (flyInRetroShown()) WilyShipFlightFx.SHOCK_ARC_TILT else WilyShipFlightFx.SHOCK_ARC_FLY
            sprite.hidden = !flightFx.flying || shipHidden()
            if (!sprite.hidden) placeFxAtShip(
                sprite = sprite,
                strip = WilyShipFxStrip.SHOCK_ARC,
                frame = flightFx.loopFrame(),
                offset = offset
            )
        }

        for (i in 0 until WilyShipFlightFx.STREAK_COUNT) {
            builder.sprite(
                key = FX_STREAKS[i],
                sprite = GameSprite(DrawingPriority(
                    section = DrawingSection.PLAYGROUND,
                    value = 2
                ))
            )
            builder.preProcess { _, sprite ->
                val offset = WilyShipFlightFx.streakOffset(
                    index = i,
                    inTiltPose = flyInRetroShown()
                )
                sprite.hidden = !flightFx.flying || shipHidden() || offset == null
                if (!sprite.hidden)
                    placeFxAtShip(
                        sprite = sprite,
                        strip = WilyShipFxStrip.SPEED_STREAK,
                        frame = flightFx.loopFrame(i),
                        offset = offset!!
                    )
            }
        }
    }

    /** In flight, only a fly-in's retro burn shows the tilt pose. */
    private fun flyInRetroShown() = phase1Handler.flyInRetroBurn &&
        stateMachines.get(currentPhase).getCurrentElement() == WilyPhase1State.FLY_IN

    private fun placeFxAtShip(sprite: GameSprite, strip: WilyShipFxStrip, frame: Int, offset: IntArray) {
        val center = shipDrawCenter(GameObjectPools.fetch(Vector2::class))
        val flipX = shipFlipX()
        val px = ConstVals.GAME_PX_PER_NES_PX
        val x = center.x + (if (flipX) -offset[0] else offset[0]) * px
        placeFx(
            sprite = sprite,
            strip = strip,
            frame = frame,
            x = x,
            y = center.y + offset[1] * px,
            flipX = flipX
        )
    }

    private fun placeFx(sprite: GameSprite, strip: WilyShipFxStrip, frame: Int, x: Float, y: Float, flipX: Boolean) {
        val px = ConstVals.GAME_PX_PER_NES_PX
        sprite.setRegion(flightFxFrames[strip][frame])
        sprite.setSize(strip.frameWidth * px, strip.frameHeight * px)
        sprite.setCenter(x, y)
        sprite.setFlip(flipX, false)
    }

    private fun shipHidden(): Boolean {
        if (phase3Handler.brokenUp(WilyMechBreakupPart.HEAD)) return true
        if (phaseTransitionHandler.active) {
            return when (phaseTransitionHandler.state) {
                WilyPhaseTransState.FLY_UP -> damageBlink || body.getY() > room.getMaxY()
                WilyPhaseTransState.PAUSE -> true
                else -> damageBlink
            }
        }

        if (currentPhase != WilyFinalBossPhase.PHASE_1) return damageBlink

        val state = stateMachines.get(currentPhase).getCurrentElement() as WilyPhase1State
        if (damageBlink || phase1Handler.stateTimers[state]?.isFinished() == true) return true
        return when (state) {
            WilyPhase1State.SWOOP ->
                !delayBetweenStates.isFinished() || !phase1Handler.swoopEntryDelayTimer.isFinished()

            WilyPhase1State.FLY_IN -> !delayBetweenStates.isFinished()
            else -> false
        }
    }

    /** Unflipped, the phase 1 ship art faces left; flipped, it moves right. */
    private fun shipFlipX(): Boolean {
        if (phaseTransitionHandler.active || currentPhase != WilyFinalBossPhase.PHASE_1) return false
        return when (stateMachines.get(currentPhase).getCurrentElement() as WilyPhase1State) {
            WilyPhase1State.FLY_BY, WilyPhase1State.DROP_BOMB -> phase1Handler.flyByMovingRight
            WilyPhase1State.FLY_IN -> phase1Handler.currentFlyInCol == 0
            else -> false
        }
    }

    private fun shipThrusterCase(): WilyShipThrusterCase {
        if (phaseTransitionHandler.active) return when (phaseTransitionHandler.state) {
            WilyPhaseTransState.INIT -> WilyShipThrusterCase.TRANSITION_INIT
            WilyPhaseTransState.FLY_UP -> WilyShipThrusterCase.TRANSITION_FLY_UP
            else -> WilyShipThrusterCase.NO_FLAMES
        }

        if (currentPhase == WilyFinalBossPhase.PHASE_3) return phase3Handler.headThrusterCase()
        if (currentPhase != WilyFinalBossPhase.PHASE_1) return WilyShipThrusterCase.NO_FLAMES

        return when (stateMachines.get(currentPhase).getCurrentElement() as WilyPhase1State) {
            WilyPhase1State.HOVER, WilyPhase1State.SHOOT_MISSILES, WilyPhase1State.ROAR,
            WilyPhase1State.PELLET_BARRAGE -> WilyShipThrusterCase.HOVER
            WilyPhase1State.FIRE_LAZORS -> when {
                phase1Handler.lazorBeamsOn() -> WilyShipThrusterCase.LAZOR_BEAMS_ON
                else -> WilyShipThrusterCase.HOVER
            }

            WilyPhase1State.FLY_BY -> when {
                !delayBetweenStates.isFinished() -> WilyShipThrusterCase.FLY_BY_PRE_LAUNCH
                else -> WilyShipThrusterCase.SIDE_FLIGHT
            }

            WilyPhase1State.FLY_IN -> when {
                phase1Handler.flyInRetroBurn -> WilyShipThrusterCase.FLY_IN_RETRO
                else -> WilyShipThrusterCase.SIDE_FLIGHT
            }

            WilyPhase1State.DROP_BOMB -> WilyShipThrusterCase.SIDE_FLIGHT
            WilyPhase1State.SWOOP, WilyPhase1State.FLY_OUT -> WilyShipThrusterCase.NO_FLAMES
        }
    }

    private fun flameShown(flame: WilyShipThrusterFlame) =
        flame.visible && !(flame === shipThrusters.rightPod && rightThrusterLost())

    /** Reads only the current state: the sprites and the animators each call it, in any order, for the same flames. */
    private fun selectShipThrusters(): WilyShipThrusters {
        val velocity = body.physics.velocity
        shipThrusters.select(
            case = shipThrusterCase(),
            velocityX = velocity.x / ConstVals.PPM,
            velocityY = velocity.y / ConstVals.PPM,
            shipFlipX = shipFlipX(),
            frozen = frozen,
            inPhase1 = currentPhase == WilyFinalBossPhase.PHASE_1,
            shipHidden = shipHidden()
        )
        return shipThrusters
    }

    private fun placeThrusterFlame(sprite: GameSprite, flame: WilyShipThrusterFlame) {
        sprite.hidden = !flameShown(flame)
        if (sprite.hidden) return
        val onMechHead = currentPhase == WilyFinalBossPhase.PHASE_3
        sprite.priority.section = if (onMechHead) DrawingSection.BACKGROUND else DrawingSection.PLAYGROUND
        sprite.priority.value = if (onMechHead) WilyMechPose.HEAD_FLAME_DRAW_VALUE else SHIP_FLAME_DRAW_VALUE
        val px = ConstVals.GAME_PX_PER_NES_PX
        val strip = flame.strip
        sprite.setSize(strip.frameWidth * px, strip.frameHeight * px)
        val center = shipDrawCenter(GameObjectPools.fetch(Vector2::class))
        val frameLeft = center.x - WilyShipThrusters.ART_FRAME_PX * px / 2f
        val frameTop = center.y + WilyShipThrusters.ART_FRAME_PX * px / 2f
        sprite.setPosition(
            frameLeft + (flame.anchorX - flame.pivotCol) * px,
            frameTop - (flame.anchorY - flame.pivotRow + strip.frameHeight) * px
        )
        sprite.setFlip(flame.flipX, false)
    }

    /**
     * Both pods take their flicker frame from one clock, so a key change of one pod (a tier, a pose) never puts them in
     * step; the right pod is one frame late, so the pods alternate big and small. The frame is set in the
     * shouldUpdateAnimation hook, which then returns false so that the animation's own time does not move it.
     */
    private fun thrusterPodAnimator(oneFrameLate: Boolean, pod: () -> WilyShipThrusterFlame) = AnimatorBuilder()
        .setKeySupplier {
            val flame = pod()
            if (flame.visible) flame.animKey else null
        }
        .shouldUpdateAnimation { _, animation, _ ->
            val frame = (thrusterFlickerClock / WilyShipThrusters.FRAME_DUR).toInt() + if (oneFrameLate) 1 else 0
            animation.setIndex(frame % WilyShipThrusters.FRAME_COUNT)
            false
        }
        .applyToAnimations { animations ->
            AnimationUtils.loadAnimationDefs(
                animDefs = thrusterAnimDefs,
                animations = animations,
                regions = regions
            )
        }
        .build()

    /** The animator resets the key it leaves, so the change listener carries the time into and out of a frozen copy. */
    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .key(TAG)
        .animator(
            AnimatorBuilder()
                .setKeySupplier keySupplier@{
                    val stage = breakupStageShown()
                    if (stage > 0) return@keySupplier WilyShipBreakup.STAGE_KEYS[stage]

                    val suffix = when (currentPhase) {
                        WilyFinalBossPhase.PHASE_1 -> {
                            val pose = when {
                                phaseTransitionHandler.active -> "hover"

                                else -> when (
                                    val state = stateMachines.get(WilyFinalBossPhase.PHASE_1).getCurrentElement()
                                ) {
                                    WilyPhase1State.FLY_BY ->
                                        if (!delayBetweenStates.isFinished()) "tilt" else "fly_by"

                                    WilyPhase1State.FLY_IN ->
                                        if (phase1Handler.flyInRetroBurn) "tilt" else "fly_by"

                                    WilyPhase1State.FIRE_LAZORS, WilyPhase1State.PELLET_BARRAGE ->
                                        if (phase1Handler.volleyJawShown()) VOLLEY_MOUTH else "hover"

                                    WilyPhase1State.DROP_BOMB ->
                                        if (phase1Handler.dropBombHatchOpen) "open_hatch" else "fly_by"

                                    WilyPhase1State.ROAR -> "open_mouth"

                                    WilyPhase1State.SHOOT_MISSILES -> when {
                                        !delayBetweenStates.isFinished() -> "hover"
                                        phase1Handler.currentFlyInRow == 0 -> "shoot_missiles_up"
                                        else -> "shoot_missiles"
                                    }

                                    else -> PHASE_1_STATE_KEYS[(state as WilyPhase1State).ordinal]
                                }
                            }

                            if (frozen) frozenSuffix(pose) else pose
                        }

                        WilyFinalBossPhase.PHASE_2 -> when {
                            frozen -> "frozen"
                            getCurrentHealth() == 0 -> "scared"
                            phase2Handler.collapsed() -> "collapse"
                            phase2Handler.breakReacting() -> phase2Handler.breakReactionFace()
                            !damageTimer.isFinished() -> when {
                                damageTimer.getRatio() < 0.5f -> "scared"
                                else -> "angry"
                            }

                            phase2Handler.gloating || targetPlayer.damaged -> "laugh"
                            else -> phase2Handler.stateFace() ?: "hover"
                        }

                        WilyFinalBossPhase.PHASE_3 -> when {
                            frozen -> "frozen"
                            getCurrentHealth() == 0 -> "scared"
                            !damageTimer.isFinished() -> when {
                                damageTimer.getRatio() < 0.5f -> "scared"
                                else -> "angry"
                            }

                            phase3Handler.breakFacing() -> phase3Handler.breakFace()
                            phase3Handler.taunting() || targetPlayer.damaged -> "laugh"
                            else -> "hover"
                        }
                    }

                    return@keySupplier animationKey(
                        phase = currentPhase,
                        suffix = suffix
                    )
                }
                .shouldAnimate shouldAnimate@{
                    if (phaseTransitionHandler.active) return@shouldAnimate true

                    return@shouldAnimate when (currentPhase) {
                        WilyFinalBossPhase.PHASE_1 -> {
                            val state =
                                stateMachines.get(currentPhase).getCurrentElement() as WilyPhase1State

                            if (state == WilyPhase1State.SWOOP)
                                return@shouldAnimate delayBetweenStates.isFinished() &&
                                    phase1Handler.swoopEntryDelayTimer.isFinished()

                            return@shouldAnimate true
                        }

                        else -> true
                    }
                }
                .shouldUpdateAnimation { key, _, _ -> !key.contains("_frozen") }
                .setOnChangeKeyListener { animator, curr, next ->
                    if (curr == null || next == null || curr == next) return@setOnChangeKeyListener
                    if (curr.removeSuffix("_frozen") != next.removeSuffix("_frozen")) return@setOnChangeKeyListener
                    val time = animator.animations[curr]?.getCurrentTime() ?: return@setOnChangeKeyListener
                    animator.animations[next]?.setCurrentTime(time)
                }
                .applyToAnimations { animations ->
                    AnimationUtils.loadAnimationDefs(
                        animDefs = animDefs,
                        animations = animations,
                        regions = regions
                    )
                    AnimationUtils.loadAnimationDefs(
                        animDefs = breakupAnimDefs,
                        animations = animations,
                        regions = regions
                    )
                }
                .build()
                .also { shipAnimator = it }
        )
        .key(LAZOR_MUZZLE_LEFT)
        .animator(lazorMuzzleAnimator())
        .key(LAZOR_MUZZLE_RIGHT)
        .animator(lazorMuzzleAnimator())
        .key(THRUSTER_LEFT_POD)
        .animator(thrusterPodAnimator(oneFrameLate = false) { selectShipThrusters().leftPod })
        .key(THRUSTER_RIGHT_POD)
        .animator(thrusterPodAnimator(oneFrameLate = true) { selectShipThrusters().rightPod })
        .build()

    private fun faceOfBarrelBreak(timer: Timer) =
        if (timer.time < Phase2ConstVals.BREAK_REACTION_SCARED_DURATION) "scared" else "angry"

    private fun startNextPhase() {
        val oldPhase = currentPhase
        currentPhase = WilyFinalBossPhase.entries[currentPhase.ordinal + 1]
        GameLogger.debug(TAG, "goToNextPhase(): oldPhase=$oldPhase, currentPhase=$currentPhase")

        resetBody()

        when (currentPhase) {
            WilyFinalBossPhase.PHASE_2 -> {
                phase2Handler.init()
                phase2Handler.buildBody(body)
                phase2Handler.updateAnchors()
            }

            WilyFinalBossPhase.PHASE_3 -> {
                phase3Handler.init()
                phase3Handler.buildBody(body)
            }

            else -> throw IllegalStateException("Should not transition to phase 1 in 'startNextPhase()'")
        }
    }

    object Phase1ConstVals {
        /**
         * The tuned values below hold 4 entries in this order: first health bar normal, first bar hard, second bar
         * normal, second bar hard ([Phase1Handler.tuned]). The second bar of normal mode is about the first bar of
         * hard mode; the second bar of hard mode goes further.
         */
        val MAX_ATTACK_CHANCES = floatArrayOf(0.8f, 0.8f, 0.9f, 0.9f)
        val CHANCE_INCR_SCALARS = floatArrayOf(1f, 1f, 1.5f, 1.5f)

        const val INIT_SWOOP_CHANCE = 0.2f
        const val INIT_MISSILES_CHANCE = 0.4f
        const val INIT_LAZOR_CHANCE = 0.35f
        const val INIT_DROP_BOMB_CHANCE = 0.2f

        const val SWOOP_CHANCE_INCR = 0.2f
        const val LAZOR_CHANCE_INCR = 0.3f
        const val MISSILES_CHANCE_INCR = 0.3f
        const val DROP_BOMB_CHANCE_INCR = 0.2f

        const val FLY_IN_SPEED = 18f
        const val FLY_IN_SPEED_HARD = 24f
        val FLY_IN_SPEEDS = floatArrayOf(FLY_IN_SPEED, FLY_IN_SPEED_HARD, 24f, 28f)
        const val FLY_IN_SLOW_DOWN_DISTANCE = 1.5f
        const val FLY_IN_RETRO_LEAD = 0.5f

        const val MAX_FLY_BYS = 2
        val FLY_BY_SPEEDS = floatArrayOf(20f, 24f, 24f, 28f)
        const val FLY_BY_CHANCE = 0.35f
        const val FLY_BY_AFTER_SWOOP_REPEAT_CHANCE = 0.15f
        const val OFF_SCREEN_BUFFER = 4f

        const val STATE_QUEUE_MAX_SIZE = 3

        const val SWOOP_ENTRY_DELAY = 0.75f
        const val SWOOP_STATE_DUR = 0.75f
        val HOVER_STATE_DURS = floatArrayOf(0.75f, 0.5f, 0.65f, 0.35f)
        const val FLY_BY_STATE_DUR = 0.5f
        const val FLY_OUT_STATE_DUR = 0.1f
        val SHOOT_MISSILES_STATE_DURS = floatArrayOf(2f, 1.75f, 2f, 1.75f)
        /** Start of frame 11 of the missile animation: the drawn missiles have just pushed out of the holes. */
        const val MISSILE_SPAWN_TIME = 0.55f

        /** The roar that opens the second bar lasts as long as its sound. */
        const val ROAR_DUR = 1.25f
        const val ROAR_SHAKE_DUR = 0.5f
        const val ROAR_SHAKE_INTERVAL = 0.1f
        const val ROAR_SHAKE_Y = 0.003f

        /** In the second bar, the chance that a bomb run leads to lasers, or a swoop to missiles, at the next hover. */
        const val COMBO_CHANCE = 0.6f

        val FLY_IN_STATE_DELAYS = floatArrayOf(1f, 0.75f, 0.9f, 0.75f)
        val FLY_BY_FROM_OUT_SWOOP_STATE_DELAYS = floatArrayOf(1f, 0.75f, 0.9f, 0.75f)
        val SHOOT_MISSILES_STATE_DELAYS = floatArrayOf(0.4f, 0.25f, 0.4f, 0.25f)
        val DROP_BOMB_STATE_DELAYS = floatArrayOf(0.75f, 0.5f, 0.65f, 0.5f)
        val AFTER_DROP_BOMB_STATE_DELAYS = floatArrayOf(1f, 1f, 0.9f, 0.75f)
        const val BOMB_RUN_DELAY = 0.75f
        /** Added to the delay before each attack: a longer breather in the hard second bar. */
        val EXTRA_ATTACK_DELAYS = floatArrayOf(0f, 0f, 0f, 0.25f)

        const val LAZOR_MAX_PASSES = 3
        const val LAZOR_CENTER_EPSILON = 0.15f
        const val LAZOR_VERTICAL_BOB = 0.6f
        /** The second bar sways a bit faster; its passes and pellets stay as in the first bar (owner, play test). */
        val LAZOR_ANGULAR_SPEEDS =
            floatArrayOf(MathUtils.PI2 / 10f, MathUtils.PI2 / 10f, MathUtils.PI2 / 9f, MathUtils.PI2 / 8f)
        const val LAZOR_BOB_ANGULAR_SPEED_MULT = 4f
        const val LAZOR_START_PAUSE_TIME = 1f
        const val LAZOR_END_PAUSE_TIME = 0.5f
        const val LAZOR_WARM_UP_START = 0.25f
        const val LAZOR_WARM_UP_RATE = 0.5f
        const val LAZOR_SHAKE_DUR = 0.2f
        const val LAZOR_SHAKE_INTERVAL = 0.1f
        const val LAZOR_SHAKE_X = 0f

        /** Times PPM is the shake event's Y; the camera shake scales it by PPM again: 0.002 is about 2 game px. */
        const val LAZOR_SHAKE_Y = 0.002f

        val PELLET_SPREAD_1 = WilyPlasmaVolleyPattern.Spread(
            gdxArrayOf(
                Vector2(-0.75f, -1f),
                Vector2(-0.5f, -1f),
                Vector2(0f, -1f),
                Vector2(0.5f, -1f),
                Vector2(0.75f, -1f)
            )
        )
        val PELLET_SPREAD_2 = WilyPlasmaVolleyPattern.Spread(
            gdxArrayOf(
                Vector2(-1f, -1f),
                Vector2(-0.75f, -1f),
                Vector2(-0.5f, -1f),
                Vector2(0.5f, -1f),
                Vector2(0.75f, -1f),
                Vector2(1f, -1f)
            )
        )

        /** Shuts the lane beside the ship that the other two leave open; its own lanes are nearer the beams. */
        val PELLET_SPREAD_GAP_SWAP = WilyPlasmaVolleyPattern.Spread(
            gdxArrayOf(
                Vector2(-0.75f, -1f),
                Vector2(-0.18f, -1f),
                Vector2(0.18f, -1f),
                Vector2(0.75f, -1f)
            )
        )
        val PELLET_AIMED_AT_PLAYER = WilyPlasmaVolleyPattern.AimedAtPlayer(gdxArrayOf(-22.5f, 0f, 22.5f))

        /**
         * The lazor volleys fire only around the turns of the sway (at 90, 270 and 450 degrees), where the beams move
         * slowly and Mega Man between them has a wide place on the flat floor. In the middle of the room he must run and
         * hop with the beams, and the gaps of a volley fell on the edges of the floor bumps (owner, 2026-12-26: a volley
         * "requires him to stand off of a ledge about halfway"). Angles, not seconds, keep a volley at its place at
         * each of the [LAZOR_ANGULAR_SPEEDS]. The pellets are down at Mega Man about 0.75 to 1 s after the shot, up to 45
         * degrees later, so the volleys fire ahead of the place where they land: a change of [WilyPlasmaPellet.SPEED]
         * moves these angles. Two volleys are at least [WilyVolleyWarmUp.SHIP_JAW_DUR] apart at the fastest sway, so that
         * the jaw closes between them.
         */
        val LAZOR_VOLLEYS = gdxArrayOf(
            WilyLazorVolley(swayDegrees = 67f, pattern = PELLET_SPREAD_1),
            WilyLazorVolley(swayDegrees = 104f, pattern = PELLET_SPREAD_2),
            WilyLazorVolley(swayDegrees = 217f, pattern = PELLET_SPREAD_2),
            WilyLazorVolley(swayDegrees = 284f, pattern = PELLET_SPREAD_GAP_SWAP),
            WilyLazorVolley(swayDegrees = 397f, pattern = PELLET_SPREAD_2),
            WilyLazorVolley(swayDegrees = 464f, pattern = PELLET_SPREAD_GAP_SWAP)
        )
        val LAZOR_VOLLEYS_HARD = gdxArrayOf(
            WilyLazorVolley(swayDegrees = 67f, pattern = PELLET_SPREAD_1),
            WilyLazorVolley(swayDegrees = 103.5f, pattern = PELLET_SPREAD_GAP_SWAP),
            WilyLazorVolley(swayDegrees = 209f, pattern = PELLET_SPREAD_2),
            WilyLazorVolley(swayDegrees = 245.5f, pattern = PELLET_SPREAD_1),
            WilyLazorVolley(swayDegrees = 282f, pattern = PELLET_SPREAD_GAP_SWAP),
            WilyLazorVolley(swayDegrees = 389f, pattern = PELLET_SPREAD_2),
            WilyLazorVolley(swayDegrees = 425.5f, pattern = PELLET_SPREAD_1),
            WilyLazorVolley(swayDegrees = 462f, pattern = PELLET_SPREAD_GAP_SWAP)
        )

        const val BARRAGE_CHANCE = 0.4f
        const val BARRAGE_MOVE_TIME = 0.5f
        const val BARRAGE_VOLLEYS = 3

        /** Each delay is at least [WilyVolleyWarmUp.SHIP_JAW_DUR], so that a jaw closes before the next warm-up. */
        const val BARRAGE_VOLLEY_DELAY = 0.85f
        const val BARRAGE_VOLLEY_DELAY_HARD = 0.8f

        const val MEGA_CHANCE = 0.35f
        const val MEGA_SWOOPS = 3
        const val MEGA_BOMB_RUNS = 2
        const val MEGA_BOMB_RUN_GAP = 0.35f

        val MISSILE_ANGLES = gdxArrayOf(225f, 180f, 180f, 135f)
        /**
         * The hole centers of the missile frames, in tiles from the body center; the same with the missiles up or
         * down. The frame draws each missile pushed out at its hole, so a change here needs new art.
         */
        val MISSILE_SPAWN_OFFSETS_X = floatArrayOf(-36f / 32f, -12f / 32f, 12f / 32f, 36f / 32f)
        const val MISSILE_SPAWN_OFFSET_Y = -66f / 32f
        /**
         * On the low row the outer missiles leave the holes over the corners of the floor steps (`lazor_ground_2`
         * and `_3`) and touch them about 0.1 to 0.2 s after the spawn; the grace lets them pass.
         */
        const val MISSILE_BLOCK_GRACE = 0.25f
        const val TIME_BEFORE_FIRST_RECALC = 0.75f

        const val FLY_IN_ALT_ROW_CHANCE = 0.67f

        const val GROUND_WARNING_SIGN_START_INDEX = 1
        const val GROUND_WARNING_SIGN_END_INDEX = 11
        val GROUND_WARNING_SIGNS_TO_BLOW = intArrayOf(4, 5, 6, 7)

        /** In the second bar, at least this many neighbouring signs (by x) stay dark: the safe spot. */
        const val SWOOP_SAFE_GAP_SIGNS = 2
        const val SWOOP_ERUPTION_FIRST_DELAY = 0.5f
        val SWOOP_ERUPTION_STAGGERS = floatArrayOf(0.12f, 0.12f, 0.09f, 0.09f)
        val WARNING_SIGN_KEYS = Array<String>()
            .also { keys ->
                for (i in GROUND_WARNING_SIGN_START_INDEX..GROUND_WARNING_SIGN_END_INDEX) keys
                    .add("ground_warning_sign_$i")
            }
    }

    private inner class Phase1Handler : PhaseHandler {

        val attackChances = orderedMapOf(
            WilyPhase1State.SWOOP pairTo Phase1ConstVals.INIT_SWOOP_CHANCE,
            WilyPhase1State.SHOOT_MISSILES pairTo Phase1ConstVals.INIT_MISSILES_CHANCE,
            WilyPhase1State.FIRE_LAZORS pairTo Phase1ConstVals.INIT_LAZOR_CHANCE,
            WilyPhase1State.DROP_BOMB pairTo Phase1ConstVals.INIT_DROP_BOMB_CHANCE,
        )

        var hoverPatternIndex = 0

        /** True from the start of phase 1's second health bar ([onHealthPhaseStart]) to the end of phase 1. */
        var inSecondBar = false

        /** Set at the start of the second bar: the next hover ends in the roar. */
        var roarPending = false

        /** Mega attack: swoops and bomb runs still to come, counted down as each starts. */
        var megaSwoopsLeft = 0
        var megaBombRunsLeft = 0

        private val barrageFrom = Vector2()
        private val barrageAnchor = Vector2()
        private val barrageMoveTimer = Timer(Phase1ConstVals.BARRAGE_MOVE_TIME)
        private val barrageVolleyTimer = Timer()
        private var barrageVolleysFired = 0
        private var shownVolleyWarmUpTime = WilyVolleyWarmUp.NONE

        /** The attack that the next hover must lead to (a second-bar combo), or null for the usual rolls. */
        var comboAttack: WilyPhase1State? = null

        val flyInStartPositions = flyInPositions()
        val flyInTargetPositions = flyInPositions()
        var currentFlyInCol = 0
        var currentFlyInRow = 1

        var flyInDecelerating = false

        /**
         * Tilt pose of a fly-in, from [FLY_IN_RETRO_LEAD] before the slow-down to the target: the one answer to "is the
         * tilt drawn", read by the hull key, the thruster case (retro flame) and the fixtures ([shipTilted]), so
         * the hitboxes match the drawn hull. Reset when FLY_IN starts: the sprites and the fixtures read it during
         * FLY_IN's hidden delay, before flyInToTarget sets it.
         */
        var flyInRetroBurn = false

        var flyByCount = 0
        var flyByDone = false
        var flyByMovingRight = false
        var flyByRenderOnlyOneWarning = false
        var currentFlyByStartCol = 0
        var currentFlyByStartRow = 0

        var swoopExplosionIndices = gdxArrayOf<Int>()
        private val swoopSignIndices = Array<Int>()
        private val swoopSignPicks = Array<Int>()
        private val eruptionPoints = OwnedArray { Vector2() }
        var lastSwoopFollowedByFlyBy = false
        val swoopEntryDelayTimer = Timer(Phase1ConstVals.SWOOP_ENTRY_DELAY)
            .setRunOnJustFinished {
                MegaUtilMethods.delayRun(
                    services = services,
                    delay = 0.1f
                ) {
                    requestToPlaySound(
                        source = SoundAsset.JET_SOUND,
                        loop = false
                    )
                }
            }

        val bombStartLeft = Vector2()
        val bombStartRight = Vector2()
        var dropBombHatchOpen = false
        var bombDropIndex = 0
        val bombXTriggers = Array<Float>()
        val bombDelay = Timer(Phase1ConstVals.BOMB_RUN_DELAY)

        val lazorLeftBound = Vector2()
        val lazorRightBound = Vector2()
        var lazorLeft = true
        var lazorPasses = 0
        var lazorTheta = 0f
        val lazorAnchor = Vector2()
        var lazorDirectionSign = 1f
        var lazorCompletionStarted = false
        var lazorWarmUpScalar = Phase1ConstVals.LAZOR_WARM_UP_START
        val lazorStartPauseTimer = Timer(Phase1ConstVals.LAZOR_START_PAUSE_TIME)
        val lazorIgniteTimer = Timer(LAZOR_MUZZLE_FRAMES * LAZOR_MUZZLE_FRAME_DUR)
        val lazorEndPauseTimer = Timer(Phase1ConstVals.LAZOR_END_PAUSE_TIME)
        var leftLazor: WilyDeathPlaneLazor? = null
        var rightLazor: WilyDeathPlaneLazor? = null

        val shipMotion = WilyShipMotion()
        private var lazorRumbling = false
        private val lazorShakeTimer = Timer(Phase1ConstVals.LAZOR_SHAKE_DUR).setToEnd()

        val pelletVolleys = WilyPlasmaVolleys(WilyPlasmaPellet.SPEED)
        private var lazorVolleysFired = 0

        /** From the shot of a lazor volley until its jaw has closed. */
        private val sinceLazorVolleyTimer =
            Timer(WilyVolleyWarmUp.SHIP_JAW_DUR - WilyVolleyWarmUp.SHIP_LEAD).setToEnd()

        val warningSigns = OrderedMap<String, WarningSign>()
        var flightArrow: WilyFlightArrow? = null

        val stateQueue = Queue<WilyPhase1State>()
        val stateTimers = orderedMapOf(
            WilyPhase1State.SWOOP pairTo Timer(Phase1ConstVals.SWOOP_STATE_DUR),
            WilyPhase1State.HOVER pairTo Timer(Phase1ConstVals.HOVER_STATE_DURS[0]),
            WilyPhase1State.FLY_BY pairTo Timer(Phase1ConstVals.FLY_BY_STATE_DUR),
            WilyPhase1State.FLY_OUT pairTo Timer(Phase1ConstVals.FLY_OUT_STATE_DUR),
            WilyPhase1State.ROAR pairTo Timer(Phase1ConstVals.ROAR_DUR),
            WilyPhase1State.SHOOT_MISSILES pairTo Timer(Phase1ConstVals.SHOOT_MISSILES_STATE_DURS[0])
                .addRunnable(TimeMarkedRunnable(Phase1ConstVals.MISSILE_SPAWN_TIME) {
                    shootMissiles(currentFlyInRow == 0)
                })
        )

        private val headDamageable by lazy { circleFixture(FixtureType.DAMAGEABLE) }
        private val headBody by lazy { circleFixture(FixtureType.BODY) }
        private val headFrozenShield by lazy { circleFixture(FixtureType.SHIELD) }
        private val jawDamageable by lazy { boxFixture(FixtureType.DAMAGEABLE) }
        private val jawBody by lazy { boxFixture(FixtureType.BODY) }
        private val damagers by lazy { hullBoxFixtures(FixtureType.DAMAGER) }
        private val shields by lazy { hullBoxFixtures(FixtureType.SHIELD) }

        fun roaring() = currentPhase == WilyFinalBossPhase.PHASE_1 &&
            stateMachines.get(WilyFinalBossPhase.PHASE_1)?.getCurrentElement() == WilyPhase1State.ROAR

        fun startSecondBar() {
            inSecondBar = true
            roarPending = true
        }

        private fun inMegaAttack() = megaSwoopsLeft > 0 || megaBombRunsLeft > 0

        private fun tunedIndex() = (if (inSecondBar) 2 else 0) + (if (services.gameState.hardMode) 1 else 0)

        /** The entry of a [Phase1ConstVals] tuned array for the current bar and mode. */
        fun tuned(values: FloatArray) = values[tunedIndex()]

        fun tuned(values: IntArray) = values[tunedIndex()]

        private fun flyInPositions() = Matrix<Vector2>(
            rows = 2,
            columns = 2
        ).also { positions ->
            for (col in 0..1) for (row in 0..1) positions[col, row] = Vector2()
        }

        private fun circleFixture(type: FixtureType) = Fixture(
            body = body,
            type = type,
            rawShape = GameCircle()
        )

        private fun boxFixture(type: FixtureType) = Fixture(
            body = body,
            type = type,
            rawShape = GameRectangle()
        )

        private fun hullBoxFixtures(type: FixtureType) = Array<Fixture>().also { fixtures ->
            repeat(maxOf(WilyShipHitboxes.MAX_BOXES, WilyShipBreakup.MAX_BOXES)) { fixtures.add(boxFixture(type)) }
        }

        override fun init(vararg params: Any) {
            GameLogger.debug(TAG, "Phase1Handler: init(): params=$params")

            leftLazor = MegaEntityFactory.fetch(WilyDeathPlaneLazor::class)!!
            rightLazor = MegaEntityFactory.fetch(WilyDeathPlaneLazor::class)!!

            val spawnProps = params[0] as Properties
            leftLazor!!.spawn(props(ConstKeys.OWNER pairTo this@WilyFinalBoss, ConstKeys.GROUND pairTo groundBlocks))
            rightLazor!!.spawn(props(ConstKeys.OWNER pairTo this@WilyFinalBoss, ConstKeys.GROUND pairTo groundBlocks))
            flightArrow = MegaEntityFactory.fetch(WilyFlightArrow::class)!!
            flightArrow!!.spawn(props())

            Phase1ConstVals.WARNING_SIGN_KEYS.forEach { key ->
                val center = spawnProps.get(key, RectangleMapObject::class)!!.rectangle.getCenter()
                val warningSign = MegaEntityFactory.fetch(WarningSign::class)!!
                warningSign.spawn(props(ConstKeys.CENTER pairTo center))
                warningSigns.put(key, warningSign)
            }

            val colRowOrder = gdxArrayOf(0 to 1, 1 to 1, 1 to 0, 0 to 0)
            for (i in 1..4) {
                val (col, row) = colRowOrder[i - 1]

                flyInStartPositions[col, row]!!.set(
                    spawnProps.get("fly_in_start_$i", RectangleMapObject::class)!!.rectangle.getCenter()
                )

                flyInTargetPositions[col, row]!!.set(
                    spawnProps.get("fly_in_target_$i", RectangleMapObject::class)!!.rectangle.getCenter()
                )
            }

            lazorLeftBound.set(
                spawnProps.get("lazor_left_bound", RectangleMapObject::class)!!.rectangle.getCenter()
            )
            lazorRightBound.set(
                spawnProps.get("lazor_right_bound", RectangleMapObject::class)!!.rectangle.getCenter()
            )

            bombStartLeft.set(
                spawnProps.get("bomb_start_left", RectangleMapObject::class)!!.rectangle.getCenter()
            )
            bombStartRight.set(
                spawnProps.get("bomb_start_right", RectangleMapObject::class)!!.rectangle.getCenter()
            )

            for (i in 1..3) bombXTriggers.add(
                spawnProps.get("bomb_pos_$i", RectangleMapObject::class)!!.rectangle.getCenter().x
            )
        }

        override fun buildBody(body: Body) {
            GameLogger.debug(TAG, "Phase1Handler: buildBody()")

            body.setSize(
                width = 8f * ConstVals.PPM,
                height = 4f * ConstVals.PPM
            )

            val debugShapes = Array<() -> IDrawableShape?>()
            addComponent(DrawableShapesComponent(
                debugShapeSuppliers = debugShapes,
                debug = true
            ))

            body.addFixture(headDamageable)
            headDamageable.drawingColor = Color.PURPLE
            debugShapes.add { headDamageable }

            body.addFixture(headBody)
            debugShapes.add { headBody }

            body.addFixture(headFrozenShield)
            body.addFixture(jawDamageable)
            jawDamageable.drawingColor = Color.PURPLE
            debugShapes.add { jawDamageable }

            body.addFixture(jawBody)
            for (i in 0 until damagers.size) {
                val damager = damagers[i]
                body.addFixture(damager)
                debugShapes.add add@{
                    damager.drawingColor = if (damager.isActive()) Color.RED else Color.GRAY
                    return@add damager
                }

                val shield = shields[i]
                body.addFixture(shield)
                debugShapes.add add@{
                    shield.drawingColor = if (shield.isActive()) Color.BLUE else Color.GRAY
                    return@add shield
                }
            }

            body.preProcess.put(ConstKeys.DEFAULT) {
                body.forEachFixture { it.setActive(false) }

                if (phaseTransitionHandler.active) {
                    if (!phaseTransitionHandler.breakupHitboxesShown()) return@put

                    placeHead(
                        fixture = headDamageable,
                        sideFlight = false
                    )
                    placeHead(
                        fixture = headBody,
                        sideFlight = false
                    )

                    val boxes = WilyShipBreakup.STAGE_BOXES[phaseTransitionHandler.breakupStage]
                    val center = shipDrawCenter(GameObjectPools.fetch(Vector2::class))
                    for (i in 0 until boxes.size) {
                        placeBox(
                            fixture = damagers[i],
                            box = boxes[i],
                            center = center,
                            followsBody = false
                        )
                        if (boxes[i].hasShield) placeBox(
                            fixture = shields[i],
                            box = boxes[i],
                            center = center,
                            followsBody = false
                        )
                    }
                    return@put
                }

                val state =
                    stateMachines.get(WilyFinalBossPhase.PHASE_1).getCurrentElement() as WilyPhase1State

                if (state == WilyPhase1State.FLY_OUT ||
                    (state == WilyPhase1State.SWOOP &&
                        phase1Handler.stateTimers[state].time !in 0.55f..0.65f)
                ) return@put

                val tilted = shipTilted(state)
                val sideFlight = !tilted && !inHoverState(state)
                val jawStep = if (tilted || sideFlight) 0 else WilyShipHitboxes.jawStep(
                    animationKey = shipAnimator.currentKey,
                    frame = shipAnimator.currentAnimation?.getIndex() ?: 0
                )

                placeHead(
                    fixture = headDamageable,
                    sideFlight = sideFlight
                )
                placeHead(
                    fixture = headBody,
                    sideFlight = sideFlight
                )
                if (frozen) placeHead(
                    fixture = headFrozenShield,
                    sideFlight = sideFlight
                )

                val center = body.getCenter().add(0f, SHIP_DRAW_ABOVE_BODY * ConstVals.PPM)
                if (jawStep > 0) {
                    placeBox(
                        fixture = jawDamageable,
                        box = WilyShipHitboxes.jaw(jawStep),
                        center = center,
                        followsBody = true
                    )
                    placeBox(
                        fixture = jawBody,
                        box = WilyShipHitboxes.jaw(jawStep),
                        center = center,
                        followsBody = true
                    )
                }

                val boxes = when {
                    tilted -> WilyShipHitboxes.TILT
                    sideFlight -> WilyShipHitboxes.SIDE_FLIGHT
                    else -> WilyShipHitboxes.hover(jawStep)
                }
                for (i in 0 until boxes.size) {
                    placeBox(
                        fixture = damagers[i],
                        box = boxes[i],
                        center = center,
                        followsBody = true
                    )
                    if (boxes[i].hasShield) placeBox(
                        fixture = shields[i],
                        box = boxes[i],
                        center = center,
                        followsBody = true
                    )
                }
            }

            BodyComponentCreator.amend(
                entity = this@WilyFinalBoss,
                component = bodyComponent
            )
        }

        /** The head circle on the drawn skull: in the middle of a front view, at the nose end in side flight. */
        private fun placeHead(fixture: Fixture, sideFlight: Boolean) {
            fixture.setActive(true)
            val circle = fixture.rawShape as GameCircle
            if (!sideFlight) {
                circle.setRadius(2.5f * ConstVals.PPM)
                fixture.offsetFromBodyAttachment.setZero()
                return
            }
            circle.setRadius(3f * ConstVals.PPM)
            val toNose = if (shipFlipX()) 2f else -2f
            fixture.offsetFromBodyAttachment.set(toNose, -0.25f).scl(ConstVals.PPM.toFloat())
        }

        /**
         * Puts [fixture] on [box] around the hull frame [center], mirrored with a flipped ship.
         *
         * @param followsBody the fixture moves with the body after this pre-process; else it stays until the next one.
         */
        private fun placeBox(fixture: Fixture, box: WilyShipBreakupBox, center: Vector2, followsBody: Boolean) {
            val px = ConstVals.GAME_PX_PER_NES_PX
            val minX = if (shipFlipX()) -box.maxX else box.minX
            val shape = fixture.rawShape as GameRectangle
            shape.set(
                x = center.x + minX * px,
                y = center.y + box.minY * px,
                width = (box.maxX - box.minX) * px,
                height = (box.maxY - box.minY) * px
            )
            fixture.setActive(true)
            fixture.attachedToBody = followsBody
            if (followsBody) shape.getCenter(fixture.offsetFromBodyAttachment).sub(body.getCenter())
        }

        /**
         * While the beams are on, the room shakes and the beams grind the ground (a looped sound). It reads the lazors'
         * `on` of the last frame, and runs before the early returns of the update, so a freeze, a defeat or a phase
         * change stops both; [reset] stops the sound too. The loop goes through the audio service, not the entity's
         * audio component, so that a stop from onDestroy (through [reset]) still reaches it.
         */
        fun updateLazorRumble(delta: Float) {
            val beamsRumble = !defeated && !frozen && !phaseTransitionHandler.active &&
                currentPhase == WilyFinalBossPhase.PHASE_1 && leftLazor?.on == true
            if (beamsRumble && !lazorRumbling) services.audio.playSound(
                key = SoundAsset.LAZOR_SCRAPE_LOOP_SOUND,
                loop = true
            )
            if (!beamsRumble && lazorRumbling) services.audio.stopSound(SoundAsset.LAZOR_SCRAPE_LOOP_SOUND)
            lazorRumbling = beamsRumble
            if (!beamsRumble) {
                lazorShakeTimer.setToEnd()
                return
            }

            lazorShakeTimer.update(delta)
            if (!lazorShakeTimer.isFinished()) return
            lazorShakeTimer.reset()
            services.events.submitEvent(
                Event(
                    key = EventType.SHAKE_CAM,
                    properties = props(
                        ConstKeys.DURATION pairTo Phase1ConstVals.LAZOR_SHAKE_DUR,
                        ConstKeys.INTERVAL pairTo Phase1ConstVals.LAZOR_SHAKE_INTERVAL,
                        ConstKeys.X pairTo Phase1ConstVals.LAZOR_SHAKE_X * ConstVals.PPM,
                        ConstKeys.Y pairTo Phase1ConstVals.LAZOR_SHAKE_Y * ConstVals.PPM
                    )
                )
            )
        }

        fun lazorBeamsOn() = lazorStartPauseTimer.isFinished() && !lazorCompletionStarted

        /** A fly-in bobs from its slow-down ([flyInDecelerating]), not from its tilt lead. */
        fun bobsIn(state: WilyPhase1State) =
            (inHoverState(state) || (state == WilyPhase1State.FLY_IN && flyInDecelerating)) &&
                !state.equalsAny(WilyPhase1State.SWOOP, WilyPhase1State.FIRE_LAZORS)

        private fun inHoverState(state: WilyPhase1State) = phaseTransitionHandler.active ||
            state.equalsAny(
                WilyPhase1State.HOVER,
                WilyPhase1State.SWOOP,
                WilyPhase1State.FIRE_LAZORS,
                WilyPhase1State.SHOOT_MISSILES,
                WilyPhase1State.ROAR,
                WilyPhase1State.PELLET_BARRAGE,
            )

        /** The barrage rolls before the lasers and missiles: their chances climb to 0.9 and would leave it no turn. */
        fun buildStateMachine() = EnumStateMachineBuilder
            .create<WilyPhase1State>()
            .initialState(WilyPhase1State.SWOOP)
            .onChangeState(::onChangeState)
            .triggerChangeWhenSameElement(true)
            // swoop
            .transition(WilyPhase1State.SWOOP, WilyPhase1State.SWOOP) { megaSwoopsLeft > 0 }
            .transition(WilyPhase1State.SWOOP, WilyPhase1State.DROP_BOMB) { megaBombRunsLeft > 0 }
            .transition(WilyPhase1State.SWOOP, WilyPhase1State.FLY_BY) { shouldFlyByAfterSwoop() }
            .transition(WilyPhase1State.SWOOP, WilyPhase1State.FLY_IN) { true }
            // fly in
            .transition(WilyPhase1State.FLY_IN, WilyPhase1State.HOVER) { true }
            // fly by
            .transition(WilyPhase1State.FLY_BY, WilyPhase1State.SWOOP) { shouldSwoop() }
            .transition(WilyPhase1State.FLY_BY, WilyPhase1State.FLY_IN) { true }
            // hover
            .transition(WilyPhase1State.HOVER, WilyPhase1State.ROAR) { roarPending }
            .transition(WilyPhase1State.HOVER, WilyPhase1State.PELLET_BARRAGE) { shouldPelletBarrage() }
            .transition(WilyPhase1State.HOVER, WilyPhase1State.FIRE_LAZORS) {
                comboAttack?.let { it == WilyPhase1State.FIRE_LAZORS } ?: shouldFireLazors()
            }
            .transition(WilyPhase1State.HOVER, WilyPhase1State.SHOOT_MISSILES) {
                comboAttack?.let { it == WilyPhase1State.SHOOT_MISSILES } ?: shouldShootMissiles()
            }
            .transition(WilyPhase1State.HOVER, WilyPhase1State.FLY_OUT) { shouldFlyOut() }
            .transition(WilyPhase1State.HOVER, WilyPhase1State.FLY_BY) { true }
            .transition(WilyPhase1State.ROAR, WilyPhase1State.HOVER) { true }
            // shoot missiles
            .transition(WilyPhase1State.SHOOT_MISSILES, WilyPhase1State.FLY_BY) { true }
            // drop bomb
            .transition(WilyPhase1State.DROP_BOMB, WilyPhase1State.DROP_BOMB) { megaBombRunsLeft > 0 }
            .transition(WilyPhase1State.DROP_BOMB, WilyPhase1State.FLY_IN) { true }
            .transition(WilyPhase1State.PELLET_BARRAGE, WilyPhase1State.FLY_OUT) { true }
            // fire lazors
            .transition(WilyPhase1State.FIRE_LAZORS, WilyPhase1State.FLY_OUT) { true }
            // fly out
            .transition(WilyPhase1State.FLY_OUT, WilyPhase1State.SWOOP) { shouldStartMegaAttack() }
            .transition(WilyPhase1State.FLY_OUT, WilyPhase1State.DROP_BOMB) { shouldDropBomb() }
            .transition(WilyPhase1State.FLY_OUT, WilyPhase1State.SWOOP) { shouldSwoop() }
            .transition(WilyPhase1State.FLY_OUT, WilyPhase1State.FLY_BY) { shouldFlyBy() }
            .transition(WilyPhase1State.FLY_OUT, WilyPhase1State.FLY_IN) { true }
            // build
            .build()

        private fun extraAttackDelay(current: WilyPhase1State) = when (current) {
            WilyPhase1State.SWOOP, WilyPhase1State.FLY_BY, WilyPhase1State.FIRE_LAZORS,
            WilyPhase1State.SHOOT_MISSILES, WilyPhase1State.DROP_BOMB, WilyPhase1State.PELLET_BARRAGE ->
                tuned(Phase1ConstVals.EXTRA_ATTACK_DELAYS)

            else -> 0f
        }

        private fun getStateDelay(current: WilyPhase1State, previous: WilyPhase1State): Float {
            if (current == WilyPhase1State.DROP_BOMB && previous == WilyPhase1State.DROP_BOMB)
                return Phase1ConstVals.MEGA_BOMB_RUN_GAP

            if (previous == WilyPhase1State.DROP_BOMB) return tuned(Phase1ConstVals.AFTER_DROP_BOMB_STATE_DELAYS)

            if (current == WilyPhase1State.FLY_IN) return tuned(Phase1ConstVals.FLY_IN_STATE_DELAYS)

            if (current == WilyPhase1State.FLY_BY) return when {
                previous.equalsAny(WilyPhase1State.FLY_OUT, WilyPhase1State.SWOOP) ->
                    tuned(Phase1ConstVals.FLY_BY_FROM_OUT_SWOOP_STATE_DELAYS)

                previous.equalsAny(WilyPhase1State.HOVER, WilyPhase1State.SHOOT_MISSILES) -> 0.1f
                else -> 0.25f
            }

            if (current == WilyPhase1State.SWOOP && initSequence) return 0.25f

            if (current == WilyPhase1State.SHOOT_MISSILES) return tuned(Phase1ConstVals.SHOOT_MISSILES_STATE_DELAYS)

            if (current == WilyPhase1State.DROP_BOMB) return tuned(Phase1ConstVals.DROP_BOMB_STATE_DELAYS)

            if (current == WilyPhase1State.SWOOP)
                return 0.1f

            return 0f
        }

        fun onChangeState(current: WilyPhase1State, previous: WilyPhase1State) {
            GameLogger.debug(TAG, "Phase1Handler: onChangeState(): current=$current, previous=$previous")
            delayBetweenStates.resetDuration(getStateDelay(
                current = current,
                previous = previous
            ) + extraAttackDelay(current))

            if (stateTimers.containsKey(previous)) stateTimers[previous].reset()

            if (current == previous) restartShipAnimation()

            if (stateQueue.isEmpty) stateQueue.addFirst(current)
            stateQueue.addLast(current)
            if (stateQueue.size > STATE_QUEUE_MAX_SIZE) stateQueue.removeFirst()

            when (current) {
                WilyPhase1State.SWOOP -> {
                    resetChance(
                        state = WilyPhase1State.SWOOP,
                        value = Phase1ConstVals.INIT_SWOOP_CHANCE
                    )

                    swoopExplosionIndices.clear()
                    pickSwoopExplosions(tuned(Phase1ConstVals.GROUND_WARNING_SIGNS_TO_BLOW))
                    if (inMegaAttack()) megaSwoopsLeft = maxOf(0, megaSwoopsLeft - 1)
                    else rollCombo(WilyPhase1State.SHOOT_MISSILES)

                    val position = flyInTargetPositions[0, 1]!!
                    body.setCenter(position)

                    swoopEntryDelayTimer.reset()
                }

                WilyPhase1State.FLY_BY -> {
                    flyByCount = 0
                    flyByDone = false

                    incrementChance(
                        state = WilyPhase1State.SHOOT_MISSILES,
                        amount = Phase1ConstVals.MISSILES_CHANCE_INCR
                    )
                    incrementChance(
                        state = WilyPhase1State.FIRE_LAZORS,
                        amount = Phase1ConstVals.LAZOR_CHANCE_INCR
                    )
                    incrementChance(
                        state = WilyPhase1State.DROP_BOMB,
                        amount = Phase1ConstVals.DROP_BOMB_CHANCE_INCR
                    )

                    stateTimers[WilyPhase1State.FLY_BY].reset()

                    if (previous.equalsAny(WilyPhase1State.HOVER, WilyPhase1State.SHOOT_MISSILES))
                        beginFlyByFromHover()
                    else {
                        currentFlyByStartCol = 1 - currentFlyByStartCol
                        currentFlyByStartRow = services.random.nextInt(
                            min = 0,
                            maxInclusive = 1
                        )
                        beginNextFlyBy()
                    }
                }

                WilyPhase1State.FLY_IN -> {
                    if (initSequence) {
                        currentFlyInCol = 0
                        currentFlyInRow = 1
                    } else {
                        currentFlyInCol = services.random.nextInt(
                            min = 0,
                            maxInclusive = 1
                        )
                        currentFlyInRow = when {
                            services.random.nextFloat(
                                min = 0f,
                                max = 1f
                            ) <=
                                Phase1ConstVals.FLY_IN_ALT_ROW_CHANCE -> 1 - currentFlyInRow

                            else -> currentFlyInRow
                        }
                    }
                    if (comboAttack == WilyPhase1State.FIRE_LAZORS) currentFlyInRow = 1
                    body.setCenter(flyInStartPositions[currentFlyInCol, currentFlyInRow]!!)
                    flyInRetroBurn = false
                }

                WilyPhase1State.HOVER -> {
                    stateTimers[WilyPhase1State.HOVER]!!.resetDuration(
                        tuned(Phase1ConstVals.HOVER_STATE_DURS)
                    )
                    if (initSequence) {
                        GameLogger.debug(TAG, "onChangeState(): end init sequence")
                        initSequence = false
                    }
                }

                WilyPhase1State.FIRE_LAZORS -> {
                    comboAttack = null
                    resetChance(
                        state = WilyPhase1State.FIRE_LAZORS,
                        value = Phase1ConstVals.INIT_LAZOR_CHANCE
                    )
                    incrementChance(
                        state = WilyPhase1State.SHOOT_MISSILES,
                        amount = Phase1ConstVals.MISSILES_CHANCE_INCR
                    )
                    incrementChance(
                        state = WilyPhase1State.DROP_BOMB,
                        amount = Phase1ConstVals.DROP_BOMB_CHANCE_INCR
                    )
                    startLazors()
                }

                WilyPhase1State.FLY_OUT -> {
                    body.physics.velocity.setZero()
                    requestToPlaySound(
                        source = SoundAsset.JET_SOUND,
                        loop = false
                    )
                    incrementChance(
                        state = WilyPhase1State.FIRE_LAZORS,
                        amount = Phase1ConstVals.LAZOR_CHANCE_INCR
                    )
                    incrementChance(
                        state = WilyPhase1State.SHOOT_MISSILES,
                        amount = Phase1ConstVals.MISSILES_CHANCE_INCR
                    )
                    incrementChance(
                        state = WilyPhase1State.DROP_BOMB,
                        amount = Phase1ConstVals.DROP_BOMB_CHANCE_INCR
                    )
                }

                WilyPhase1State.SHOOT_MISSILES -> {
                    stateTimers[WilyPhase1State.SHOOT_MISSILES]!!.resetDuration(
                        tuned(Phase1ConstVals.SHOOT_MISSILES_STATE_DURS)
                    )
                    comboAttack = null
                    resetChance(
                        state = WilyPhase1State.SHOOT_MISSILES,
                        value = Phase1ConstVals.INIT_MISSILES_CHANCE
                    )
                    incrementChance(
                        state = WilyPhase1State.FIRE_LAZORS,
                        amount = Phase1ConstVals.LAZOR_CHANCE_INCR
                    )
                    incrementChance(
                        state = WilyPhase1State.DROP_BOMB,
                        amount = Phase1ConstVals.DROP_BOMB_CHANCE_INCR
                    )
                }

                WilyPhase1State.ROAR -> {
                    roarPending = false
                    stateTimers[WilyPhase1State.ROAR].reset()
                    requestToPlaySound(
                        source = SoundAsset.WILY_ROAR_SOUND,
                        loop = false
                    )
                    services.events.submitEvent(
                        Event(
                            key = EventType.SHAKE_CAM,
                            properties = props(
                                ConstKeys.DURATION pairTo Phase1ConstVals.ROAR_SHAKE_DUR,
                                ConstKeys.INTERVAL pairTo Phase1ConstVals.ROAR_SHAKE_INTERVAL,
                                ConstKeys.X pairTo 0f,
                                ConstKeys.Y pairTo Phase1ConstVals.ROAR_SHAKE_Y * ConstVals.PPM
                            )
                        )
                    )
                }

                WilyPhase1State.DROP_BOMB -> {
                    resetChance(
                        state = WilyPhase1State.DROP_BOMB,
                        value = Phase1ConstVals.INIT_DROP_BOMB_CHANCE
                    )
                    incrementChance(
                        state = WilyPhase1State.SHOOT_MISSILES,
                        amount = Phase1ConstVals.MISSILES_CHANCE_INCR
                    )
                    incrementChance(
                        state = WilyPhase1State.FIRE_LAZORS,
                        amount = Phase1ConstVals.LAZOR_CHANCE_INCR
                    )
                    beginDropBomb(fromOtherSide = previous == WilyPhase1State.DROP_BOMB)
                    if (inMegaAttack()) megaBombRunsLeft = maxOf(0, megaBombRunsLeft - 1)
                    else rollCombo(WilyPhase1State.FIRE_LAZORS)
                }

                WilyPhase1State.PELLET_BARRAGE -> beginPelletBarrage()
            }

            when (previous) {
                WilyPhase1State.HOVER -> hoverPatternIndex++
                WilyPhase1State.FIRE_LAZORS -> {
                    leftLazor?.on = false
                    rightLazor?.on = false
                }

                else -> {}
            }

            updateSwoopChance(
                current = current,
                previous = previous
            )
        }

        private fun updateSwoopChance(current: WilyPhase1State, previous: WilyPhase1State) {
            // Increment when FLY_OUT skipped swoop in favour of FLY_BY
            if (current == WilyPhase1State.FLY_BY && previous == WilyPhase1State.FLY_OUT) {
                incrementChance(
                    state = WilyPhase1State.SWOOP,
                    amount = Phase1ConstVals.SWOOP_CHANCE_INCR
                )
                return
            }

            // Increment when FLY_BY or FLY_OUT skipped swoop in favour of FLY_IN
            if (current == WilyPhase1State.FLY_IN &&
                previous.equalsAny(WilyPhase1State.FLY_BY, WilyPhase1State.FLY_OUT)
            ) incrementChance(
                state = WilyPhase1State.SWOOP,
                amount = Phase1ConstVals.SWOOP_CHANCE_INCR
            )

            // Track whether the last swoop was followed by a fly-by
            if (previous == WilyPhase1State.SWOOP) lastSwoopFollowedByFlyBy = current == WilyPhase1State.FLY_BY
        }

        fun shouldSwoop() =
            !stateQueue.contains(WilyPhase1State.SWOOP) && rollChance(WilyPhase1State.SWOOP)

        fun shouldFlyBy() = !initSequence && services.random.nextBoolean()

        /** In the second bar, may queue [attack] for the next hover; the fly-in keeps its own arrow. */
        private fun rollCombo(attack: WilyPhase1State) {
            if (inSecondBar && !initSequence && services.random.nextFloat(
                min = 0f,
                max = 1f
            ) <= Phase1ConstVals.COMBO_CHANCE)
                comboAttack = attack
        }

        fun shouldFlyByAfterSwoop(): Boolean {
            if (initSequence || comboAttack != null) return false

            val chance = when {
                lastSwoopFollowedByFlyBy -> Phase1ConstVals.FLY_BY_AFTER_SWOOP_REPEAT_CHANCE
                else -> Phase1ConstVals.FLY_BY_CHANCE
            }

            return services.random.nextFloat(
                min = 0f,
                max = 1f
            ) <= chance
        }

        fun shouldPelletBarrage() =
            inSecondBar && comboAttack == null && hoverPatternIndex % 2 == 1 && currentFlyInRow == 1 &&
                !stateQueue.contains(WilyPhase1State.PELLET_BARRAGE) &&
                services.random.nextFloat(
                    min = 0f,
                    max = 1f
                ) <= Phase1ConstVals.BARRAGE_CHANCE

        /** Starts the counts when it rolls true: the SWOOP and DROP_BOMB transitions above then chain the attack. */
        fun shouldStartMegaAttack(): Boolean {
            if (!inSecondBar || initSequence || stateQueue.size < STATE_QUEUE_MAX_SIZE ||
                stateQueue.contains(WilyPhase1State.SWOOP) || stateQueue.contains(WilyPhase1State.DROP_BOMB) ||
                services.random.nextFloat(
                    min = 0f,
                    max = 1f
                ) > Phase1ConstVals.MEGA_CHANCE
            ) return false
            megaSwoopsLeft = Phase1ConstVals.MEGA_SWOOPS
            megaBombRunsLeft = Phase1ConstVals.MEGA_BOMB_RUNS
            comboAttack = null
            return true
        }

        fun shouldFlyOut() =
            currentFlyInRow == 1 &&
                services.random.nextBoolean() &&
                !stateQueue.contains(WilyPhase1State.FLY_OUT)

        fun shouldShootMissiles() = hoverPatternIndex % 2 == 1 &&
            !stateQueue.contains(WilyPhase1State.SHOOT_MISSILES) && rollChance(WilyPhase1State.SHOOT_MISSILES)

        fun shouldFireLazors() =
            hoverPatternIndex % 2 == 1 && rollChance(WilyPhase1State.FIRE_LAZORS) &&
                stateQueue.size >= STATE_QUEUE_MAX_SIZE && // Do not trigger lazor too soon after boss spawns
                !stateQueue.contains(WilyPhase1State.FIRE_LAZORS) && currentFlyInRow == 1

        fun shouldDropBomb() =
            stateQueue.size >= STATE_QUEUE_MAX_SIZE &&
                !stateQueue.contains(WilyPhase1State.DROP_BOMB) &&
                rollChance(WilyPhase1State.DROP_BOMB) &&
                currentFlyInRow == 1

        fun resetChance(state: WilyPhase1State, value: Float) {
            attackChances.put(state, value)
        }

        fun incrementChance(state: WilyPhase1State, amount: Float) {
            val scaled = amount * tuned(Phase1ConstVals.CHANCE_INCR_SCALARS)
            attackChances.put(state, min(tuned(Phase1ConstVals.MAX_ATTACK_CHANCES), attackChances[state]!! + scaled))
        }

        fun rollChance(state: WilyPhase1State) = services.random.nextFloat(
            min = 0f,
            max = 1f
        ) <= attackChances[state]!!

        /**
         * The x where a flight arrow meets a side of the room (column 0 is the left), 1 tile in from the wall. A fly-in
         * arrow runs from there to the fly-in target; a fly-by from hover runs from the ship to the far side.
         */
        private fun arrowEdgeX(col: Int) =
            if (col == 0) room.getX() + ConstVals.PPM else room.getMaxX() - ConstVals.PPM

        fun updateWarningSigns(state: WilyPhase1State) {
            warningSigns.values().forEach { it.on = false }
            flightArrow?.hide()

            if (initSequence) return

            when (state) {
                WilyPhase1State.FLY_IN -> {
                    val target = flyInTargetPositions[currentFlyInCol, currentFlyInRow]!!
                    flightArrow?.showLine(
                        tailX = arrowEdgeX(currentFlyInCol),
                        endX = target.x,
                        y = target.y,
                        endsAtStop = true
                    )
                }

                WilyPhase1State.FLY_BY -> {
                    val row = flyInTargetPositions[0, currentFlyByStartRow]!!
                    val endX = arrowEdgeX(if (flyByMovingRight) 1 else 0)
                    val tailX = if (flyByRenderOnlyOneWarning) row.x else arrowEdgeX(if (flyByMovingRight) 0 else 1)
                    flightArrow?.showLine(
                        tailX = tailX,
                        endX = endX,
                        y = row.y,
                        endsAtStop = false
                    )
                }

                WilyPhase1State.DROP_BOMB -> if (delayBetweenStates.isFinished()) {
                    flightArrow?.showLine(
                        tailX = arrowEdgeX(if (flyByMovingRight) 0 else 1),
                        endX = arrowEdgeX(if (flyByMovingRight) 1 else 0),
                        y = bombStartLeft.y,
                        endsAtStop = false
                    )
                    warningSigns["ground_warning_sign_1"]!!.on = true
                    warningSigns["ground_warning_sign_6"]!!.on = true
                    warningSigns["ground_warning_sign_11"]!!.on = true
                }

                WilyPhase1State.SWOOP -> {
                    swoopExplosionIndices.forEach { i -> warningSigns["ground_warning_sign_$i"]!!.on = true }
                    if (!delayBetweenStates.isFinished() || !swoopEntryDelayTimer.isFinished())
                        flightArrow?.showSwoop(shipDrawCenter(GameObjectPools.fetch(Vector2::class)))
                }

                else -> {}
            }
        }

        fun hover(delta: Float): Boolean {
            body.physics.velocity.setZero()
            val timer = stateTimers[WilyPhase1State.HOVER]
            timer.update(delta)
            return timer.isFinished()
        }

        private fun beginPelletBarrage() {
            barrageFrom.set(body.getCenter())
            barrageAnchor.set((lazorLeftBound.x + lazorRightBound.x) / 2f, barrageFrom.y)
            barrageMoveTimer.reset()
            barrageVolleyTimer.resetDuration(barrageVolleyDelay())
            barrageVolleysFired = 0
        }

        /** Glides to the top middle (the lasers' spot), fires its aimed volleys, then waits one gap before it is done. */
        fun updatePelletBarrage(delta: Float): Boolean {
            body.physics.velocity.setZero()

            if (!barrageMoveTimer.isFinished()) {
                barrageMoveTimer.update(delta)
                val t = Interpolation.smooth.apply(barrageMoveTimer.getRatio())
                body.setCenter(
                    x = MathUtils.lerp(barrageFrom.x, barrageAnchor.x, t),
                    y = MathUtils.lerp(barrageFrom.y, barrageAnchor.y, t)
                )
                return false
            }

            barrageVolleyTimer.update(delta)
            val volleys = Phase1ConstVals.BARRAGE_VOLLEYS
            if (!barrageVolleyTimer.isFinished()) return false
            if (barrageVolleysFired >= volleys) return true

            firePelletVolley(Phase1ConstVals.PELLET_AIMED_AT_PLAYER)
            barrageVolleysFired++
            barrageVolleyTimer.reset()
            return false
        }

        /**
         * The time since the warm-up of the current pellet volley started ([WilyVolleyWarmUp]), or
         * [WilyVolleyWarmUp.NONE]. It is read from the clocks that time the shots, so the glow never moves a shot.
         */
        fun volleyWarmUpTime() = when (stateMachines.get(WilyFinalBossPhase.PHASE_1).getCurrentElement()) {
            WilyPhase1State.FIRE_LAZORS -> lazorVolleyWarmUpTime()
            WilyPhase1State.PELLET_BARRAGE -> barrageVolleyWarmUpTime()
            else -> WilyVolleyWarmUp.NONE
        }

        fun volleyJawShown() = WilyVolleyWarmUp.shipJawShown(volleyWarmUpTime())

        private fun lazorVolleyWarmUpTime(): Float {
            if (lazorCompletionStarted || !lazorStartPauseTimer.isFinished()) return WilyVolleyWarmUp.NONE
            if (lazorVolleysFired < lazorVolleys().size) {
                val time = WilyVolleyWarmUp.beforeShipShot(timeToLazorVolley())
                if (time != WilyVolleyWarmUp.NONE) return time
            }
            if (sinceLazorVolleyTimer.isFinished()) return WilyVolleyWarmUp.NONE
            return WilyVolleyWarmUp.afterShipShot(sinceLazorVolleyTimer.time)
        }

        private fun barrageVolleyWarmUpTime(): Float {
            if (!barrageMoveTimer.isFinished()) return WilyVolleyWarmUp.NONE
            if (barrageVolleysFired < Phase1ConstVals.BARRAGE_VOLLEYS) {
                val time = WilyVolleyWarmUp.beforeShipShot(barrageVolleyTimer.duration - barrageVolleyTimer.time)
                if (time != WilyVolleyWarmUp.NONE) return time
            }
            if (barrageVolleysFired == 0) return WilyVolleyWarmUp.NONE
            return WilyVolleyWarmUp.afterShipShot(barrageVolleyTimer.time)
        }

        /**
         * The jaw animation does not loop, and two warm-ups of the barrage can follow each other with no tick between
         * them (so no key change resets it): each new warm-up sets it to the warm-up time.
         */
        fun restartVolleyJawOnNewWarmUp() {
            val time = volleyWarmUpTime()
            val newWarmUp = time != WilyVolleyWarmUp.NONE &&
                (shownVolleyWarmUpTime == WilyVolleyWarmUp.NONE || time < shownVolleyWarmUpTime)
            if (newWarmUp) {
                shipAnimator.animations["phase_1/$VOLLEY_MOUTH"]!!.setCurrentTime(time)
                shipAnimator.animations["phase_1/${VOLLEY_MOUTH}_frozen"]!!.setCurrentTime(time)
            }
            shownVolleyWarmUpTime = time
        }

        /** Where the pellets of a volley spawn, under the drawn jaw. */
        fun volleyMouth(out: Vector2): Vector2 =
            body.getCenter(out).add(0f, -1.75f * ConstVals.PPM + shipMotion.offsetY)

        fun roar(delta: Float): Boolean {
            body.physics.velocity.setZero()
            val timer = stateTimers[WilyPhase1State.ROAR]
            timer.update(delta)
            return timer.isFinished()
        }

        fun swoopIn(delta: Float): Boolean {
            body.physics.velocity.setZero()

            swoopEntryDelayTimer.update(delta)
            if (!swoopEntryDelayTimer.isFinished()) return false

            val timer = stateTimers[WilyPhase1State.SWOOP]
            if (!initSequence && timer.isAtBeginning()) loadSwoopExplosions()
            timer.update(delta)

            return timer.isFinished()
        }

        fun flyInToTarget(delta: Float): Boolean {
            val center = body.getCenter()

            val target = flyInTargetPositions[currentFlyInCol, currentFlyInRow]!!

            if (center.epsilonEquals(target, 0.1f * ConstVals.PPM)) {
                body.setCenter(target)
                body.physics.velocity.setZero()
                return true
            }

            val toTarget = GameObjectPools.fetch(Vector2::class).set(target).sub(center)
            val distance = toTarget.len()

            val slowDownThreshold = FLY_IN_SLOW_DOWN_DISTANCE * ConstVals.PPM

            flyInDecelerating = distance <= slowDownThreshold

            val flyInSpeed =
                tuned(Phase1ConstVals.FLY_IN_SPEEDS)
            flyInRetroBurn = distance <= slowDownThreshold + flyInSpeed * FLY_IN_RETRO_LEAD * ConstVals.PPM
            val speed = when {
                flyInDecelerating -> minOf(
                    flyInSpeed * ConstVals.PPM * (distance / slowDownThreshold),
                    distance / delta
                )

                else -> flyInSpeed * ConstVals.PPM
            }
            body.physics.velocity.set(toTarget.nor().scl(speed))

            return false
        }

        private fun applyFlyByVelocity() {
            val flyBySpeed =
                tuned(Phase1ConstVals.FLY_BY_SPEEDS)
            body.physics.velocity.x = if (flyByMovingRight) flyBySpeed * ConstVals.PPM else -flyBySpeed * ConstVals.PPM
            body.physics.velocity.y = 0f
        }

        fun beginFlyByFromHover() {
            flyByRenderOnlyOneWarning = true
            currentFlyByStartCol = currentFlyInCol
            currentFlyByStartRow = currentFlyInRow
            flyByMovingRight = currentFlyByStartCol == 0
            applyFlyByVelocity()
            GameLogger.debug(
                TAG,
                "Phase1Handler: beginFlyByFromHover(): " +
                    "col=$currentFlyByStartCol, row=$currentFlyByStartRow, movingRight=$flyByMovingRight"
            )
        }

        fun beginNextFlyBy() {
            flyByRenderOnlyOneWarning = false
            flyByMovingRight = currentFlyByStartCol == 0
            body.setCenter(flyInStartPositions[currentFlyByStartCol, currentFlyByStartRow]!!)
            applyFlyByVelocity()
            GameLogger.debug(
                TAG, "Phase1Handler: beginNextFlyBy(): flyByCount=$flyByCount, " +
                    "col=$currentFlyByStartCol, row=$currentFlyByStartRow, movingRight=$flyByMovingRight"
            )
            if (flyByCount != 0) requestToPlaySound(
                source = SoundAsset.JET_SOUND,
                loop = false
            )
        }

        /**
         * Restarts the current ship animation and its frozen copy. A state that follows itself (the mega attack's
         * swoops) keeps its animator key, and the animator resets only the key it leaves, so the non-looping swoop
         * would start on its last (foreground) frame.
         */
        private fun restartShipAnimation() {
            val key = shipAnimator.currentKey?.removeSuffix("_frozen") ?: return
            shipAnimator.animations[key]?.reset()
            shipAnimator.animations["${key}_frozen"]?.reset()
        }

        /** @param fromOtherSide a second run of the mega attack comes from the other side. */
        fun beginDropBomb(fromOtherSide: Boolean = false) {
            currentFlyByStartCol = if (fromOtherSide) 1 - currentFlyByStartCol else services.random.nextInt(
                min = 0,
                maxInclusive = 1
            )
            currentFlyByStartRow = 1

            dropBombHatchOpen = false
            bombDropIndex = if (currentFlyByStartCol == 1) 2 else 0

            if (fromOtherSide) bombDelay.setToEnd() else bombDelay.reset()

            flyByMovingRight = currentFlyByStartCol == 0

            val startPos = if (flyByMovingRight) bombStartLeft else bombStartRight
            body.setCenter(startPos)

            GameLogger.debug(
                TAG, "Phase1Handler: beginDropBomb(): " +
                    "col=$currentFlyByStartCol, movingRight=$flyByMovingRight"
            )
        }

        fun updateFlyBy(delta: Float): Boolean {
            if (flyByDone) {
                val timer = stateTimers[WilyPhase1State.FLY_BY]
                timer.update(delta)
                return timer.isFinished()
            }

            applyFlyByVelocity()

            val camBounds = services.gameCamera.getRotatedBounds()
            val offScreen = when {
                flyByMovingRight -> body.getX() > camBounds.getMaxX() + OFF_SCREEN_BUFFER * ConstVals.PPM
                else -> body.getMaxX() < camBounds.getX() - OFF_SCREEN_BUFFER * ConstVals.PPM
            }

            if (!offScreen) return false

            flyByCount++

            GameLogger.debug(TAG, "Phase1Handler: updateFlyBy(): fly-by complete, flyByCount=$flyByCount")

            if (flyByCount >= MAX_FLY_BYS) {
                body.physics.velocity.setZero()
                flyByDone = true
                return false
            }

            currentFlyByStartRow = 1 - currentFlyByStartRow
            currentFlyByStartCol = 1 - currentFlyByStartCol

            beginNextFlyBy()

            return false
        }

        fun updateDropBomb(delta: Float): Boolean {
            bombDelay.update(delta)
            if (!bombDelay.isFinished()) {
                body.physics.velocity.setZero()
                return false
            }

            applyFlyByVelocity()

            if (bombDropIndex in 0 until bombXTriggers.size) {
                val nextX = bombXTriggers[bombDropIndex]
                val crossed = when {
                    flyByMovingRight -> body.getCenter().x >= nextX + ConstVals.PPM
                    else -> body.getCenter().x <= nextX - ConstVals.PPM
                }
                if (crossed) {
                    dropBombHatchOpen = true

                    val position = GameObjectPools.fetch(Vector2::class)
                        .set(body.getPositionPoint(Position.BOTTOM_CENTER))
                        .add(
                            0.75f * ConstVals.PPM * if (flyByMovingRight) -1f else 1f,
                            -1f * ConstVals.PPM + shipMotion.offsetY
                        )
                    dropBomb(position)

                    if (flyByMovingRight) bombDropIndex++ else bombDropIndex--
                }
            }

            val camBounds = services.gameCamera.getRotatedBounds()
            return when {
                flyByMovingRight -> body.getX() > camBounds.getMaxX() + OFF_SCREEN_BUFFER * ConstVals.PPM
                else -> body.getMaxX() < camBounds.getX() - OFF_SCREEN_BUFFER * ConstVals.PPM
            }
        }

        fun dropBomb(position: Vector2) {
            GameLogger.debug(TAG, "Phase1Handler: dropBomb()")

            val bomb = MegaEntityFactory.fetch(WilyPlaneBomb::class)!!
            bomb.spawn(
                props(
                    ConstKeys.POSITION pairTo position,
                    ConstKeys.OWNER pairTo this@WilyFinalBoss,
                )
            )

            requestToPlaySound(
                source = SoundAsset.POUND_SOUND,
                loop = false
            )
        }

        private fun startLazors() {
            GameLogger.debug(TAG, "Phase1Handler: startLazors()")

            lazorPasses = 0
            lazorTheta = 0f
            lazorCompletionStarted = false
            lazorWarmUpScalar = Phase1ConstVals.LAZOR_WARM_UP_START

            val centerX = (lazorLeftBound.x + lazorRightBound.x) / 2f
            lazorAnchor.set(centerX, body.getCenter().y)

            lazorDirectionSign = if (lazorLeft) -1f else 1f
            lazorLeft = !lazorLeft

            lazorStartPauseTimer.reset()
            lazorIgniteTimer.reset()
            lazorEndPauseTimer.reset()
            lazorVolleysFired = 0
            sinceLazorVolleyTimer.setToEnd()
        }

        fun updateLazors(delta: Float): Boolean {
            // If we've already completed the passes and are now pausing at end
            if (lazorCompletionStarted) {
                leftLazor?.on = false
                rightLazor?.on = false

                lazorEndPauseTimer.update(delta)
                body.physics.velocity.setZero()
                return lazorEndPauseTimer.isFinished()
            }

            // Short pause before the sine wave begins
            lazorStartPauseTimer.update(delta)
            if (!lazorStartPauseTimer.isFinished()) {
                body.setCenter(lazorAnchor)
                body.physics.velocity.setZero()
                return false
            }

            if (lazorStartPauseTimer.isJustFinished()) requestToPlaySound(
                source = SoundAsset.LAZOR_FIRE_SOUND,
                loop = false
            )
            lazorIgniteTimer.update(delta)

            // Ramp up horizontal amplitude from Phase1ConstVals.LAZOR_WARM_UP_START to 1
            lazorWarmUpScalar = minOf(1f, lazorWarmUpScalar + Phase1ConstVals.LAZOR_WARM_UP_RATE * delta)

            // Continue sine movement
            lazorTheta += tuned(Phase1ConstVals.LAZOR_ANGULAR_SPEEDS) * delta
            val halfSpan = (lazorRightBound.x - lazorLeftBound.x) / 2f
            val centerX = (lazorLeftBound.x + lazorRightBound.x) / 2f

            // Both x and y use sin so at theta=0 the position is exactly (centerX, lazorAnchor.y)
            val x = centerX + lazorDirectionSign * halfSpan * lazorWarmUpScalar * MathUtils.sin(lazorTheta)
            val y = lazorAnchor.y + Phase1ConstVals.LAZOR_VERTICAL_BOB * ConstVals.PPM *
                MathUtils.sin(lazorTheta * Phase1ConstVals.LAZOR_BOB_ANGULAR_SPEED_MULT)

            body.setCenter(
                x = x,
                y = y
            )
            body.physics.velocity.setZero()

            lazorPasses = (lazorTheta / MathUtils.PI).toInt()

            val nearCenter = MathUtils.isEqual(x, centerX, Phase1ConstVals.LAZOR_CENTER_EPSILON * ConstVals.PPM)
            if (lazorPasses >= Phase1ConstVals.LAZOR_MAX_PASSES && nearCenter) {
                body.physics.velocity.setZero()
                lazorCompletionStarted = true
                lazorEndPauseTimer.reset()
            }

            leftLazor?.on = true
            rightLazor?.on = true
            val beamTopY = y - 2f * ConstVals.PPM + shipMotion.offsetY
            leftLazor?.aim(
                x = x - 4f * ConstVals.PPM,
                topY = beamTopY
            )
            rightLazor?.aim(
                x = x + 4f * ConstVals.PPM,
                topY = beamTopY
            )
            sinceLazorVolleyTimer.update(delta)
            if (lazorVolleysFired < lazorVolleys().size && timeToLazorVolley() <= 0f) {
                firePelletVolley(lazorVolleys()[lazorVolleysFired].pattern)
                lazorVolleysFired++
                sinceLazorVolleyTimer.reset()
            }

            return false
        }

        private fun lazorVolleys() =
            if (services.gameState.hardMode) Phase1ConstVals.LAZOR_VOLLEYS_HARD else Phase1ConstVals.LAZOR_VOLLEYS

        /** Seconds until the sway reaches the angle of the next lazor volley. */
        private fun timeToLazorVolley(): Float {
            val shotTheta = lazorVolleys()[lazorVolleysFired].swayDegrees * MathUtils.degreesToRadians
            return (shotTheta - lazorTheta) / tuned(Phase1ConstVals.LAZOR_ANGULAR_SPEEDS)
        }

        private fun barrageVolleyDelay() =
            if (services.gameState.hardMode) Phase1ConstVals.BARRAGE_VOLLEY_DELAY_HARD
            else Phase1ConstVals.BARRAGE_VOLLEY_DELAY

        fun firePelletVolley(pattern: WilyPlasmaVolleyPattern) {
            GameLogger.debug(TAG, "Phase1Handler: firePelletVolley()")
            val mouth = volleyMouth(GameObjectPools.fetch(Vector2::class))
            val trajectories = pelletVolleys.trajectories(
                pattern = pattern,
                mouth = mouth,
                target = targetPlayer.body.getCenter()
            )
            for (i in 0 until trajectories.size) {
                val pellet = MegaEntityFactory.fetch(WilyPlasmaPellet::class)!!
                pellet.spawn(
                    props(
                        ConstKeys.POSITION pairTo mouth,
                        ConstKeys.TRAJECTORY pairTo trajectories[i],
                        ConstKeys.OWNER pairTo this@WilyFinalBoss,
                        ConstKeys.GROUND pairTo groundBlocks,
                        ConstKeys.WALLS pairTo arenaWalls()
                    )
                )
            }

            requestToPlaySound(
                source = SoundAsset.SOLAR_BLAZE_SOUND,
                loop = false
            )
        }

        fun shootMissiles(firesUp: Boolean) {
            for (i in 0 until Phase1ConstVals.MISSILE_ANGLES.size) {
                val bodyCenter = body.getCenter()

                val position = bodyCenter.add(
                    Phase1ConstVals.MISSILE_SPAWN_OFFSETS_X[i] * ConstVals.PPM,
                    Phase1ConstVals.MISSILE_SPAWN_OFFSET_Y * ConstVals.PPM + shipMotion.offsetY
                )

                var angle = Phase1ConstVals.MISSILE_ANGLES[if (firesUp) 3 - i else i].toInt()
                if (firesUp) angle = (angle + 180) % 360

                var initDelay = Phase1ConstVals.TIME_BEFORE_FIRST_RECALC
                if (i == 0 || i == 3) initDelay *= 0.75f

                val missile = MegaEntityFactory.fetch(HomingMissile::class)!!
                missile.spawn(
                    props(
                        ConstKeys.ANGLE pairTo angle,
                        ConstKeys.POSITION pairTo position,
                        ConstKeys.OWNER pairTo this@WilyFinalBoss,
                        "${ConstKeys.INIT}_${ConstKeys.DELAY}" pairTo initDelay,
                        "${ConstKeys.BLOCK}_${ConstKeys.DELAY}" pairTo Phase1ConstVals.MISSILE_BLOCK_GRACE
                    )
                )
            }

            requestToPlaySound(
                source = SoundAsset.BLAST_2_SOUND,
                loop = false
            )
        }

        /**
         * Picks [count] ground signs to erupt. In the second bar, [Phase1ConstVals.SWOOP_SAFE_GAP_SIGNS] neighbouring
         * signs (by x) stay out of the pick first, so the denser swoop always leaves a safe spot.
         */
        private fun pickSwoopExplosions(count: Int) {
            swoopSignIndices.clear()
            (Phase1ConstVals.GROUND_WARNING_SIGN_START_INDEX..Phase1ConstVals.GROUND_WARNING_SIGN_END_INDEX)
                .forEach { swoopSignIndices.add(it) }
            if (inSecondBar) {
                swoopSignIndices.sort { a, b ->
                    warningSigns.get("ground_warning_sign_$a").center.x
                        .compareTo(warningSigns.get("ground_warning_sign_$b").center.x)
                }
                val gapStart =
                    services.random.nextInt(
                        min = 0,
                        maxInclusive = swoopSignIndices.size - Phase1ConstVals.SWOOP_SAFE_GAP_SIGNS
                    )
                repeat(Phase1ConstVals.SWOOP_SAFE_GAP_SIGNS) { swoopSignIndices.removeIndex(gapStart) }
            }
            swoopExplosionIndices.addAll(swoopSignIndices.getRandomElements(
                random = services.random,
                amount = count,
                temp = swoopSignPicks
            ))
        }

        fun loadSwoopExplosions() {
            swoopExplosionIndices.sort { a, b ->
                warningSigns.get("ground_warning_sign_$a").center.x
                    .compareTo(warningSigns.get("ground_warning_sign_$b").center.x)
            }
            if (services.random.nextBoolean()) swoopExplosionIndices.reverse()

            eruptionPoints.clear()
            for (order in 0 until swoopExplosionIndices.size) {
                val key = "ground_warning_sign_${swoopExplosionIndices[order]}"
                val warningSign = warningSigns.get(key)
                val groundPoint = eruptionPoints.add()
                    .set(warningSign.center.x, warningSign.center.y - 0.5f * ConstVals.PPM)
                val delay = Phase1ConstVals.SWOOP_ERUPTION_FIRST_DELAY + order * tuned(Phase1ConstVals.SWOOP_ERUPTION_STAGGERS)

                MegaUtilMethods.delayRun(
                    services = services,
                    delay = delay
                ) {
                    val eruption = MegaEntityFactory.fetch(WilySwoopEruption::class)!!
                    eruption.spawn(
                        props(
                            ConstKeys.POSITION pairTo groundPoint,
                            ConstKeys.OWNER pairTo this@WilyFinalBoss
                        )
                    )
                }
            }
        }

        override fun reset() {
            GameLogger.debug(TAG, "Phase1Handler: reset()")
            inSecondBar = false
            roarPending = false
            comboAttack = null
            megaSwoopsLeft = 0
            megaBombRunsLeft = 0
            hoverPatternIndex = 0
            lastSwoopFollowedByFlyBy = false

            if (lazorRumbling) services.audio.stopSound(SoundAsset.LAZOR_SCRAPE_LOOP_SOUND)
            lazorRumbling = false
            lazorShakeTimer.setToEnd()

            stateTimers.values().forEach { it.reset() }

            stateQueue.clear()

            currentFlyInCol = 0
            currentFlyInRow = 1
            flyInRetroBurn = false
            swoopEntryDelayTimer.reset()

            flyByCount = 0
            flyByDone = false
            flyByMovingRight = false
            flyByRenderOnlyOneWarning = false

            currentFlyByStartCol = 0
            currentFlyByStartRow = 0

            attackChances.put(WilyPhase1State.SWOOP, Phase1ConstVals.INIT_SWOOP_CHANCE)
            attackChances.put(WilyPhase1State.SHOOT_MISSILES, Phase1ConstVals.INIT_MISSILES_CHANCE)
            attackChances.put(WilyPhase1State.FIRE_LAZORS, Phase1ConstVals.INIT_LAZOR_CHANCE)
            attackChances.put(WilyPhase1State.DROP_BOMB, Phase1ConstVals.INIT_DROP_BOMB_CHANCE)

            dropBombHatchOpen = false
            bombDropIndex = 0
            bombXTriggers.clear()

            leftLazor?.destroy()
            leftLazor = null
            rightLazor?.destroy()
            rightLazor = null

            lazorLeft = true

            warningSigns.values().forEach { it.destroy() }
            warningSigns.clear()
            flightArrow?.destroy()
            flightArrow = null
            lazorVolleysFired = 0
            sinceLazorVolleyTimer.setToEnd()
            shipMotion.reset()
        }
    }

    object Phase2ConstVals {
        /**
         * The break reaction (seconds): the face is scared for [BREAK_REACTION_SCARED_DURATION], then angry; the
         * state timers, the hull, the claws and the cannon clock hold, while orbs that are out fly on.
         */
        const val BREAK_REACTION_DURATION = 1f
        const val BREAK_REACTION_SCARED_DURATION = 0.4f

        /**
         * The skull's top damager (tiles): its rows of the frame (32 to 51), over the full width of the skull, so that
         * it stops above the barrels' tops (row 52); the barrels hurt with their own damagers (`WilyCapsuleBarrel`).
         * Phase 3 keeps the same skull damager on the docked head.
         */
        const val SKULL_DAMAGER_WIDTH = 6f
        const val SKULL_DAMAGER_HEIGHT = 1.25f
        const val SKULL_DAMAGER_OFFSET_Y = 1.875f

        /**
         * The hard-mode bottom orb flies this far (tiles) straight down from the bottom barrel's mouth to its pause
         * point, less where a platform or the ground is in the way ([WilyCapsuleOrbSpots.bottomPause]).
         */
        const val BOTTOM_ORB_FLYOUT = 2.5f

        const val TENTACLE_OFFSET_X = 1.5f
        const val TENTACLE_OFFSET_Y = -1.5f

        const val HOP_LEAN_DURATION = 0.15f
        const val HOP_LEAN_DISTANCE = 0.5f
        const val HOP_DURATION = 0.5f
        const val HOP_DURATION_HARD = 0.35f
        const val SETTLE_DURATION = 0.15f
        const val SETTLE_DURATION_HARD = 0.05f

        const val PREPARE_DURATION = 1.1f
        const val PREPARE_DURATION_HARD = 0.85f
        const val CLAW_PREPARE_DURATION = 1f
        const val CLAW_PREPARE_DURATION_HARD = 0.8f

        const val AIM_LOCK_TIME = 0.5f
        const val AIM_LOCK_TIME_HARD = 0.4f

        const val CLAW_LUNGE_SPEED = 11f
        const val CLAW_LUNGE_SPEED_HARD = 13f
        const val PIN_FOLLOW_DELAY = 0.4f

        /**
         * The lash of the claw that lunges or pins, after its stab: its sweep speed (tiles per second). The lash stays
         * this far (tiles) from the side walls, over the wall steps' inner edges.
         */
        const val CLAW_LASH_SPEED = 9f
        const val CLAW_LASH_SPEED_HARD = 11f
        const val CLAW_LASH_WALL_GAP = 1.5f

        /** The idle claw tips keep this far (tiles) out of the space where Mega Man stands on a platform. */
        const val CLAW_KEEP_OUT_MARGIN = 0.5f

        const val GLOAT_DURATION = 0.7f
        const val GLOAT_DURATION_HARD = 0.5f

        const val STUCK_PULL_DOWN = 2f
        const val STUCK_PULL_SIDE_SCALE = 0.25f
        const val STUCK_PULL_SIDE_MAX = 1f
        const val STUCK_HULL_FLOOR_CLEARANCE = 2.5f

        /**
         * The dive is a grab and slam: the claws reach down to the floor at [DIVE_REACH_SPEED] (tiles per second) and
         * plant at their grab spots (`WilyCapsuleDiveGrab`), grip for [DIVE_GRIP_DURATION], then pull the hull down,
         * from rest and faster each frame, so it averages [DIVE_SPEED] and slams the ground under it: its center
         * [DIVE_SLAM_HULL_HEIGHT] over the highest ground under [DIVE_SLAM_HALF_WIDTH] to each side (its bottom on
         * that ground). It holds for [DIVE_HOLD_DURATION] (the punish window), the claws let go, and it rises at
         * [DIVE_ASCEND_SPEED]. The same in both modes.
         */
        const val DIVE_REACH_SPEED = 14f
        const val DIVE_GRIP_DURATION = 0.25f
        const val DIVE_SPEED = 10f
        const val DIVE_SLAM_HULL_HEIGHT = 2f
        const val DIVE_SLAM_HALF_WIDTH = 1.5f
        const val DIVE_HOLD_DURATION = 0.75f
        const val DIVE_ASCEND_SPEED = 8f

        /**
         * In a dive a claw with no grab spot folds up beside the hull, its tip this far (tiles) over its anchor, so it
         * stays clear of the floor in the slam.
         */
        const val DIVE_FOLD_TIP_Y = 1f
        const val DIVE_SLAM_SHAKE_DURATION = 0.3f
        const val DIVE_SLAM_SHAKE_INTERVAL = 0.05f
        const val DIVE_SLAM_SHAKE_Y = 0.004f

        /** A dive is dealt only while Mega Man is below the platforms and this close (tiles) to its station in x. */
        const val DIVE_CHECK_X_OFFSET = 5f

        // Cannon orb firing
        const val CANNON_OFFSET_X = 3f
        const val CANNON_OFFSET_Y = 0f
        const val CANNON_FIRE_INTERVAL = 5.5f
        const val CANNON_FIRE_INTERVAL_HARD = 5.5f

        /**
         * The cannon clock runs this much faster up to the charge-up: it runs only between attacks, so short gaps would
         * make the volleys rare.
         */
        const val CANNON_CLOCK_RATE = 1.5f

        /** The cannon clock holds at the charge-up start within this (seconds): its float time may stop just short. */
        const val CANNON_CLOCK_EPSILON = 0.0001f
        const val ORB_FLYOUT_OFFSET_Y = -2f

        /** The phase 2 orbs fly out this far (tiles) from a cannon, and pause beside the platforms, not over one. */
        const val CAPSULE_ORB_FLYOUT_OFFSET_X = 4.5f
        const val ORB_FLYOUT_SPEED = 12f
        const val ORB_PAUSE_DURATION = 0.75f
        const val ORB_LAUNCH_SPEED = 10f
        const val ORB_LAUNCH_SPEED_HARD = 12f
        const val CAPSULE_ORB_LAUNCH_SPEED = 8f
        const val CAPSULE_ORB_LAUNCH_SPEED_HARD = 10f

        const val CHARGE_SPEED = 5f
        const val CHARGE_SPEED_HARD = 6.5f
        const val CHARGE_RETURN_SPEED = 8f
        const val CHARGE_HOLD_DURATION = 0.7f

        /** The claws of a charge shoot out ahead of a still hull for this long; then the hull flies after them. */
        const val CHARGE_REACH_DURATION = 0.6f

        /** The hull of a charge stops this far (tiles) short of the aim, so its claws stay stretched out to it. */
        const val CHARGE_STANDOFF = 4f
        const val CHARGE_TARGET_ROOM_BUFFER = 2f

        const val CHARGE_LEAN_DISTANCE = 0.5f
        const val CHARGE_LEAN_SPEED = 3f
        const val CHARGE_MIN_START_DISTANCE = 6.5f

        /** The lowest charge target, in tiles above the room bottom: the hull itself passes over a standing Mega Man. */
        const val CHARGE_MIN_TARGET_Y = 6.3f

        /** The jaws of a charge aim this far (tiles) inside the room's edges, so that they do not swing into a wall. */
        const val CHARGE_JAW_ROOM_GAP = 1.5f

        const val SLINGSHOT_GATHER_DURATION = 0.5f
        const val SLINGSHOT_DESCEND_SPEED = 12.5f
        const val SLINGSHOT_ASCEND_SPEED = 8f

        /** The hull leaves the wall no faster than Mega Man runs. */
        const val SLINGSHOT_RECENTER_SPEED = 6f
        const val SLINGSHOT_SNAPS = 3
        const val SLINGSHOT_SNAPS_HARD = 4
        const val SLINGSHOT_NO_FAKE = -1

        /** The hull waits this long (seconds) for Mega Man to leave a place that no shot is fair to, then shoots. */
        const val SLINGSHOT_WAIT_MAX_TIME = 1f
        const val SLINGSHOT_SHOOT_DURATION = 0.2f

        /** A warning sign shows the grab point for at least this long (seconds) before the claw shoots out to it. */
        const val SLINGSHOT_WARN_DURATION = 0.6f
        const val SLINGSHOT_WARN_DURATION_HARD = 0.45f

        /**
         * The stab of the free claw at Mega Man starts with the shot to the grab point, after the same warning. Its speed
         * covers the straight distance in this time, near or far; its arc is a little longer. The claw stands for the
         * hold, lifts straight off by the lift (tiles), so that it does not sweep low, and goes home. The hull flies once
         * it has lifted.
         */
        const val SLINGSHOT_STAB_DURATION = 0.35f
        const val SLINGSHOT_STAB_HOLD = 0.12f
        const val SLINGSHOT_STAB_LIFT = 2.5f
        const val SLINGSHOT_STAB_LIFT_SPEED = 20f
        const val SLINGSHOT_STRAIN_DURATION = 0.5f
        const val SLINGSHOT_STRAIN_DURATION_HARD = 0.45f
        const val SLINGSHOT_SHAKE_STEP = 0.05f
        const val SLINGSHOT_COIL_DURATION = 0.1f

        /** The top speed of a snap, in tiles per second: a little over Mega Man's slide. */
        const val SLINGSHOT_SNAP_SPEED = 11f
        const val SLINGSHOT_SNAP_SPEED_HARD = 13f
        const val SLINGSHOT_SETTLE_DURATION = 0.45f
        const val SLINGSHOT_SETTLE_DURATION_HARD = 0.35f

        /** The hull's ghosts trail a snap this many seconds apart, and go this long after it. */
        const val SLINGSHOT_GHOSTS = 3
        const val SLINGSHOT_GHOST_STEP = 0.04f
        const val SLINGSHOT_GHOST_LINGER = 0.1f

        const val FRENZY_ROAR_DURATION = 1.5f
        const val FRENZY_HULL_SHAKE_STEP = 0.05f
        const val FRENZY_ROOM_SHAKE_DURATION = 1f
        const val FRENZY_ROOM_SHAKE_INTERVAL = 0.1f
        const val FRENZY_ROOM_SHAKE_Y = 0.003f

        const val COLLAPSE_SAG_DURATION = 0.75f
        const val COLLAPSE_HOLD_DURATION = 1.5f
        const val COLLAPSE_RECOVER_DURATION = 0.75f
        const val COLLAPSE_HULL_HEIGHT = 4f
        const val COLLAPSE_RECOVER_RISE = 2f

        /**
         * Jets that were cut light again with the hull center this far (tiles) over the lowest floor: the burst flame
         * then hurts from 2.625 tiles over it, clear of a Mega Man who stands on a floor bump (2.5).
         */
        const val JETS_LIGHT_HEIGHT = 5.75f

        /** The aimed stamps of each attack of the walk; a back-off comes before each attack. */
        val WALK_ATTACK_STAMPS = intArrayOf(2, 1)
        const val WALK_DESCEND_DURATION = 0.6f
        const val WALK_DESCEND_DURATION_HARD = 0.45f
        const val WALK_PLANT_SPEED = 14f
        const val WALK_LIFT_SPEED = 12f
        const val WALK_LIFT_SPEED_HARD = 18f
        const val WALK_BACK_OFF_SPEED = 18f
        const val WALK_BACK_OFF_SPEED_HARD = 22f

        /** A lifted claw follows Mega Man for this long at most; then it goes on to the last place it had for him. */
        const val WALK_TRACK_DURATION = 0.6f
        const val WALK_TRACK_DURATION_HARD = 0.5f
        const val WALK_HANG_DURATION = 0.3f
        const val WALK_CHOP_DURATION = 0.4f
        const val WALK_BACK_OFF_HANG_DURATION = 0.1f
        const val WALK_STAMP_SPEED = 16f
        const val WALK_SHIFT_DURATION = 0.8f
        const val WALK_SHIFT_DURATION_HARD = 0.6f

        /** A hull whose new place is this close to its goal (tiles) keeps the goal. */
        const val WALK_SHIFT_MIN_DISTANCE = 0.25f

        /** The claws stay planted for this long after the last stamp. */
        const val WALK_SETTLE_DURATION = 0.4f

        /** A lifted claw that is this close to its moving target (tiles) locks there and hangs. */
        const val WALK_HANG_LOCK_DISTANCE = 0.25f
        const val WALK_PLANT_SHAKE_DURATION = 0.15f
        const val WALK_PLANT_SHAKE_INTERVAL = 0.05f
        const val WALK_PLANT_SHAKE_Y = 0.002f
    }

    private enum class DivePhase { REACH, GRIP, PULL, HOLD, ASCEND }

    private enum class ChargePhase { REACH, APPROACH, HOLD, RETURN }

    private enum class SlingshotPhase { GATHER, DESCEND, SHOOT, STRAIN, COIL, SNAP, SETTLE, RECENTER, ASCEND }

    private enum class WalkPhase { DESCEND, RAISE, LIFT, HANG, CHOP, STAMP, SETTLE }

    private enum class CollapsePhase { SAG, HOLD, RECOVER }

    private enum class VolleyPhase { NONE, HOP, CHARGE }

    /** The volley of the phase 3 plate card, under the shut plate: the charge-up, then the orbs until they launch. */
    private enum class PlateVolleyPhase { NONE, CHARGE, OUT }

    /**
     * Phase 2, the capsule with two claws. Each cycle: a hover (a lean and a hop to a station, then a settle), then the
     * card that the attack pattern ([WilyCapsuleAttackPattern]) dealt at the hover start: a rest, a collapse, or a tell
     * (PREPARE: claw pose, face, sound) and its attack. A body attack is dealt only where it fits Mega Man's place (a
     * dive or a walk while he is below the platforms, a charge from a station far from him). The health stage
     * ([WilyCapsuleHealthStage]) sets the pattern's round at each hover start; the frenzy starts with a roar, and can
     * chain a claw attack into the body attack after it (its own tell first). An aimed attack locks its aim before
     * its end of the tell. A claw that stabs the floor sticks there and pulls the hull down; a hit on Mega Man stops
     * the capsule for a gloat. The cannon clock runs only in a hover, a rest and a tell, and holds at the charge-up start; a
     * hover that starts with the clock held there is a volley hover: it hops to the orb spot that [WilyCapsuleOrbSpots]
     * picks, charges up there and fires, then deals its card and hops on. Once the orbs fly out, each one flies, pauses
     * and launches on its own clock ([WilyCapsuleOrb]), whatever the capsule does.
     */
    private inner class Phase2Handler : PhaseHandler, Updatable {

        var leftTentacle: WilyCapsuleTentacle? = null
        var rightTentacle: WilyCapsuleTentacle? = null
        private val leftClawSpawnBounds = GameRectangle()
        private val rightClawSpawnBounds = GameRectangle()
        private var armBreakup: WilyCapsuleArmBreakup? = null

        private val hullMotion = WilyCapsuleHullMotion()
        private val attackPattern = WilyCapsuleAttackPattern()
        private var card = WilyCapsuleCard.REST
        private var station = -1
        private var firstHoverStarted = false
        private var attackerLeft = true

        private val hoverTimer = Timer()
        private val restTimer = Timer()
        private val prepareTimer = Timer()
        private val gloatTimer = Timer().setToEnd()
        private var megamanWasDamaged = false

        private var leftWasStuck = false
        private var rightWasStuck = false
        private val pullGoal = Vector2()

        private val cannonTimer = Timer(Phase2ConstVals.CANNON_FIRE_INTERVAL)
        private val diveHoldTimer = Timer(Phase2ConstVals.DIVE_HOLD_DURATION)
        private val diveGripTimer = Timer(Phase2ConstVals.DIVE_GRIP_DURATION)

        private var lungeLaunched = false

        private var divePhase = DivePhase.REACH
        private var diveReturnY = 0f
        private var diveStartY = 0f
        private var diveSlamY = 0f
        private var divePullTime = 0f
        private var divePullDuration = 0f
        private var leftGrabX = Float.NaN
        private var rightGrabX = Float.NaN

        private var pinLaunched = false
        private val pinFollowTimer = Timer()
        private var pinFollowPending = false

        private val aim = Vector2()
        private var aimLocked = false
        private var aimFloorY: Float? = null
        private val platformKeepOut = gdxArrayOf(GameRectangle(), GameRectangle())

        private var leftOrb: WilyCapsuleOrb? = null
        private var rightOrb: WilyCapsuleOrb? = null
        private var bottomOrb: WilyCapsuleOrb? = null

        /** An orb shot down holds the cannon clock until its launch was due: the next volley does not come sooner. */
        private var leftOrbLaunchIn = 0f
        private var rightOrbLaunchIn = 0f
        private var bottomOrbLaunchIn = 0f
        private val bottomHole = Vector2()
        private val bottomPause = Vector2()

        private val breakReactionTimer = Timer(Phase2ConstVals.BREAK_REACTION_DURATION).setToEnd()
        private var chargingUp = false
        /**
         * The barrels live from the phase 2 start to a reset, a respawn or the boss's end; phase 3 keeps them, and the
         * stand-up takes the damage of phase 2 off them ([mendBarrels]).
         */
        var leftBarrel: WilyCapsuleBarrel? = null
            private set
        var rightBarrel: WilyCapsuleBarrel? = null
            private set
        var bottomBarrel: WilyCapsuleBarrel? = null
            private set

        private val orbSpots = WilyCapsuleOrbSpots(
            flyoutX = Phase2ConstVals.CANNON_OFFSET_X + Phase2ConstVals.CAPSULE_ORB_FLYOUT_OFFSET_X,
            flyoutY = Phase2ConstVals.CANNON_OFFSET_Y + Phase2ConstVals.ORB_FLYOUT_OFFSET_Y,
            flyoutSpeed = Phase2ConstVals.ORB_FLYOUT_SPEED * ConstVals.PPM,
            pauseDuration = Phase2ConstVals.ORB_PAUSE_DURATION
        )
        private val volley = WilyCapsuleOrbVolley()
        private var volleyPhase = VolleyPhase.NONE
        private val megamanBox = GameRectangle()

        /** The time since the last volley flew out: the launch muzzle plays at its start. */
        var timeSinceVolley = WilyCapsuleCannons.LAUNCH_MUZZLE_DURATION
            private set

        // Charge state
        private var chargePhase = ChargePhase.APPROACH
        private val chargeTarget = Vector2()
        private val returnAnchor = Vector2()
        private val chargeHoldTimer = Timer(Phase2ConstVals.CHARGE_HOLD_DURATION)
        private val chargeOrigin = Vector2()
        private val chargeDirection = Vector2()
        private val chargeReachTimer = Timer(Phase2ConstVals.CHARGE_REACH_DURATION)

        private val slingshot = WilyCapsuleSlingshot()
        private var slingshotPhase = SlingshotPhase.GATHER
        private var slingshotReturnY = 0f
        private val slingshotTimer = Timer()
        private val slingshotFrom = Vector2()
        private var slingshotSnap = 0
        private var slingshotSnapCount = 0
        private var slingshotFakeSnap = Phase2ConstVals.SLINGSHOT_NO_FAKE
        private var slingshotFaking = false
        private var slingshotShot = false
        private var slingshotWarned = false
        private val slingshotWarnTimer = Timer()
        private var slingshotSign: WarningSign? = null
        private var slingshotWaitTime = 0f

        private var slingshotStabWarned = false
        private var slingshotStabOut = false
        private var slingshotStabLifts = false
        private var slingshotStabOnWall = false
        private val slingshotStabTarget = Vector2()
        private val slingshotStabDirection = Vector2(0f, -1f)
        private var slingshotStabSign: WarningSign? = null
        private val slingshotGhosts = Array<Vector2>().also { ghosts ->
            repeat(Phase2ConstVals.SLINGSHOT_GHOSTS) { ghosts.add(Vector2()) }
        }
        private var slingshotGhostCount = 0
        private var slingshotGhostTime = 0f

        private var restStartX = 0f

        private var healthStage = WilyCapsuleHealthStage.PROBE
        private var roarPending = false
        private var chainNext = false
        private var inChain = false
        private val roarTimer = Timer()
        private var roarBaseX = 0f

        private var collapsePhase = CollapsePhase.SAG
        private val collapseTimer = Timer()

        /**
         * True while the jets are out, so that their flames hurt no one where he has to be: in a collapse, whose hull is
         * open to him; while the claws carry the hull in a walk, over his head on a bump; and from the drop of a
         * slingshot on, whose low crossing he ducks under. They light again once the hull is
         * [Phase2ConstVals.JETS_LIGHT_HEIGHT] over the floor.
         */
        var jetsCut = false
            private set

        /** [WilyCapsuleJetFlame.MAX_BOXES] damagers for the flame of the left jet, then those for the right one. */
        private val jetFlameDamagers = Array<Fixture>()

        /** The time since the collapse began; the steam frames follow it. */
        var collapseTime = 0f
            private set

        private var walkPhase = WalkPhase.DESCEND
        private var walkAttacksStarted = 0
        private var walkBackingOff = false
        private var walkBacksOffToLeft = false
        private var walkStepsLeft = 0
        private var walkStepsLeftFoot = true
        private val walkLeftFoot = WilyCapsuleWalkSpot()
        private val walkRightFoot = WilyCapsuleWalkSpot()
        private val walkStep = WilyCapsuleWalkSpot()
        private val walkTimer = Timer()
        private var walkHullGoalX = 0f
        private var leftWasPlanted = false
        private var rightWasPlanted = false

        val gloating: Boolean
            get() = !gloatTimer.isFinished()

        fun buildStateMachine() = EnumStateMachineBuilder
            .create<WilyPhase2State>()
            .initialState(WilyPhase2State.HOVER)
            .transition(WilyPhase2State.HOVER, WilyPhase2State.FRENZY_ROAR) { roarPending }
            .transition(WilyPhase2State.HOVER, WilyPhase2State.REST) { card == WilyCapsuleCard.REST }
            .transition(WilyPhase2State.HOVER, WilyPhase2State.COLLAPSE) { card == WilyCapsuleCard.COLLAPSE }
            .transition(WilyPhase2State.HOVER, WilyPhase2State.PREPARE) { true }
            .transition(WilyPhase2State.REST, WilyPhase2State.HOVER) { true }
            .transition(WilyPhase2State.FRENZY_ROAR, WilyPhase2State.HOVER) { true }
            .transition(WilyPhase2State.COLLAPSE, WilyPhase2State.HOVER) { true }
            .transition(WilyPhase2State.PREPARE, WilyPhase2State.LUNGE) { card == WilyCapsuleCard.LUNGE }
            .transition(WilyPhase2State.PREPARE, WilyPhase2State.PIN) { card == WilyCapsuleCard.PIN }
            .transition(WilyPhase2State.PREPARE, WilyPhase2State.DIVE) { card == WilyCapsuleCard.DIVE }
            .transition(WilyPhase2State.PREPARE, WilyPhase2State.CHARGE) { card == WilyCapsuleCard.CHARGE }
            .transition(WilyPhase2State.PREPARE, WilyPhase2State.SLINGSHOT) { card == WilyCapsuleCard.SLINGSHOT }
            .transition(WilyPhase2State.PREPARE, WilyPhase2State.WALK) { card == WilyCapsuleCard.WALK }
            .also { builder ->
                val attacks = arrayOf(
                    WilyPhase2State.LUNGE,
                    WilyPhase2State.PIN,
                    WilyPhase2State.DIVE,
                    WilyPhase2State.CHARGE,
                    WilyPhase2State.SLINGSHOT,
                    WilyPhase2State.WALK
                )
                for (attack in attacks) builder
                    .transition(attack, WilyPhase2State.PREPARE) { chainNext }
                    .transition(attack, WilyPhase2State.HOVER) { true }
            }
            .onChangeState(this::onChangeState)
            .build()

        private fun currentState() =
            (stateMachines.get(WilyFinalBossPhase.PHASE_2) as StateMachine<WilyPhase2State>).getCurrentElement()

        /**
         * The face of the tell in PREPARE, strained while a slingshot pulls back on its claw (a fake too), angry in the
         * frenzy roar and the collapse's recovery; null otherwise.
         */
        fun stateFace() = when (currentState()) {
            WilyPhase2State.PREPARE -> WilyCapsuleTells.face(card)
            WilyPhase2State.SLINGSHOT -> when (slingshotPhase) {
                SlingshotPhase.STRAIN, SlingshotPhase.COIL -> "strained"
                else -> null
            }
            WilyPhase2State.FRENZY_ROAR -> "angry"
            WilyPhase2State.COLLAPSE -> if (collapsePhase == CollapsePhase.RECOVER) "angry" else null
            else -> null
        }

        /** The hull hangs collapsed (sagging or holding): the collapse face and the steam show. */
        fun collapsed() = currentState() == WilyPhase2State.COLLAPSE && collapsePhase != CollapsePhase.RECOVER

        private fun onChangeState(current: WilyPhase2State, previous: WilyPhase2State) {
            GameLogger.debug(TAG, "Phase2Handler: current=$current, previous=$previous, card=$card")

            when (current) {
                WilyPhase2State.HOVER -> beginHover()
                WilyPhase2State.REST -> {
                    restTimer.resetDuration(healthStage.restDuration(services.gameState.hardMode))
                    restStartX = hullMotion.anchor.x
                    poseClawsAtRest(body.getCenter())
                }
                WilyPhase2State.PREPARE -> {
                    inChain = chainNext
                    chainNext = false
                    beginTell()
                }

                WilyPhase2State.FRENZY_ROAR -> beginFrenzyRoar()
                WilyPhase2State.COLLAPSE -> beginCollapse()
                WilyPhase2State.WALK -> beginWalk()
                WilyPhase2State.LUNGE -> {
                    lungeLaunched = false
                    poseClawsAtRest(body.getCenter())
                }

                WilyPhase2State.DIVE -> beginDive()

                WilyPhase2State.PIN -> {
                    pinLaunched = false
                    pinFollowPending = false
                    poseClawsAtRest(body.getCenter())
                }

                WilyPhase2State.CHARGE -> {
                    chargePhase = ChargePhase.REACH
                    chargeReachTimer.reset()
                    returnAnchor.set(chargeOrigin)
                    requestToPlaySound(
                        source = SoundAsset.CAPSULE_CHARGE_SOUND,
                        loop = false
                    )
                    chargeDirection.set(aim).sub(hullMotion.anchor).nor()
                    setClawDrift(false)
                    setClawsKeepOut(false)
                    poseJaws(clawsClosed = false)
                    leftTentacle?.chomping = true
                    rightTentacle?.chomping = true
                }

                WilyPhase2State.SLINGSHOT -> beginSlingshot()
            }
        }

        private fun hopDuration() =
            if (services.gameState.hardMode) Phase2ConstVals.HOP_DURATION_HARD else Phase2ConstVals.HOP_DURATION

        /**
         * Starts a hover: a volley hover when the cannon clock reaches the charge-up start within a hover's length
         * and no roar is due, else the deal and the hop ([dealAndHop]). A new health stage starts here, never in an attack: the pattern
         * deals its rounds from now on, and the frenzy roars before its first card.
         */
        private fun beginHover() {
            inChain = false
            val stage = WilyCapsuleHealthStage.of(getCurrentHealth())
            if (stage != healthStage) {
                GameLogger.debug(TAG, "Phase2Handler: health stage $healthStage -> $stage")
                healthStage = stage
                attackPattern.setStage(stage)
                if (stage == WilyCapsuleHealthStage.FRENZY) roarPending = true
            }
            if (!roarPending && volleyDue()) beginVolleyHop() else dealAndHop()
        }

        private fun volleyDue() = !orbsOut() && !(barrelBroken(-1) && barrelBroken(1) && barrelBroken(0)) &&
            orbClockHold() - cannonTimer.time <= hoverDuration()

        private fun hoverDuration() = Phase2ConstVals.HOP_LEAN_DURATION + hopDuration() +
            if (services.gameState.hardMode) Phase2ConstVals.SETTLE_DURATION_HARD else Phase2ConstVals.SETTLE_DURATION

        /** The charge-up of a volley: the cannon clock from its hold to its end. */
        private fun volleyChargeDuration() = cannonTimer.duration - orbClockHold()

        /**
         * Starts the charge-up in the volley hop, timed to end as the hop ends; the cannon clock skips ahead to its
         * hold if it is not there yet, so the capsule never waits at the spot for it.
         */
        private fun beginVolleyCharge() {
            volleyPhase = VolleyPhase.CHARGE
            if (cannonTimer.time < orbClockHold()) cannonTimer.update(orbClockHold() - cannonTimer.time)
        }

        /** The cannon clock holds here outside a volley's charge-up: just before the charge-up art starts. */
        private fun orbClockHold() =
            cannonTimer.duration * WilyCapsuleCannons.CHARGE_UP_START_RATIO - Phase2ConstVals.CANNON_CLOCK_EPSILON

        /**
         * Hops to the orb spot picked for Mega Man's place and motion now ([WilyCapsuleOrbSpots.choose]), with the
         * claws tucked under the hull and no bob, so that the volley flies from the spot itself. The charge-up runs in
         * the hop's last part ([beginVolleyCharge]); the volley flies out only once the hop has ended.
         */
        private fun beginVolleyHop() {
            val megaman = targetPlayer.body
            megaman.getBounds(megamanBox)
            val spot = orbSpots.choose(
                capsule = hullMotion.anchor,
                target = megamanBox,
                velocity = megaman.physics.velocity,
                room = room,
                leftFires = !barrelBroken(-1),
                rightFires = !barrelBroken(1)
            )
            GameLogger.debug(TAG, "Phase2Handler: volley from orb spot ${spot + 1}")
            volleyPhase = VolleyPhase.HOP
            hullMotion.startHop(
                to = orbSpots.spots[spot],
                duration = hopDuration(),
                leanDuration = Phase2ConstVals.HOP_LEAN_DURATION,
                leanDistance = Phase2ConstVals.HOP_LEAN_DISTANCE * ConstVals.PPM
            )
            setClawDrift(false)
            poseClawsTucked()
            requestToPlaySound(
                source = SoundAsset.CAPSULE_HOP_SOUND,
                loop = false
            )
        }

        /**
         * Deals the next card, and hops to the station it needs. The whoosh plays as the hull leans toward the
         * station; the claws hang and drift all the way.
         */
        private fun dealAndHop() {
            val from = station
            val roamStation = WilyCapsuleStations.next(
                current = from,
                card = WilyCapsuleCard.REST,
                megamanX = targetPlayer.body.getCenter().x,
                room = room,
                random = services.random
            )
            card = if (roarPending) WilyCapsuleCard.REST else attackPattern.deal(services.random) {
                fits(
                    card = it,
                    start = WilyCapsuleStations.position(
                        station = stationFor(
                            card = it,
                            from = from,
                            roamStation = roamStation
                        ),
                        room = room,
                        out = GameObjectPools.fetch(Vector2::class)
                    )
                )
            }
            station = stationFor(
                card = card,
                from = from,
                roamStation = roamStation
            )
            val to = WilyCapsuleStations.position(
                station = station,
                room = room,
                out = GameObjectPools.fetch(Vector2::class)
            )
            hullMotion.startHop(
                to = to,
                duration = hopDuration(),
                leanDuration = Phase2ConstVals.HOP_LEAN_DURATION,
                leanDistance = Phase2ConstVals.HOP_LEAN_DISTANCE * ConstVals.PPM
            )
            hoverTimer.resetDuration(hoverDuration())
            poseClawsAtRest(to)
            setClawDrift(true)
            requestToPlaySound(
                source = SoundAsset.CAPSULE_HOP_SOUND,
                loop = false
            )
        }

        /** A dive and a slingshot have their own station; any other card goes to [roamStation]. */
        private fun stationFor(card: WilyCapsuleCard, from: Int, roamStation: Int) = when (card) {
            WilyCapsuleCard.DIVE, WilyCapsuleCard.SLINGSHOT -> WilyCapsuleStations.next(
                current = from,
                card = card,
                megamanX = targetPlayer.body.getCenter().x,
                room = room,
                random = services.random
            )

            else -> roamStation
        }

        /**
         * Whether [card] fits Mega Man's place for an attack that starts at [start]: a dive only while he is below the
         * platforms and near [start] in x, a walk only while he is below the platforms, a charge only from at least
         * [Phase2ConstVals.CHARGE_MIN_START_DISTANCE]; any other card fits.
         */
        private fun fits(card: WilyCapsuleCard, start: Vector2): Boolean {
            val megaman = targetPlayer.body
            return when (card) {
                WilyCapsuleCard.DIVE -> megamanBelowPlatforms() &&
                    start.x >= megaman.getX() - Phase2ConstVals.DIVE_CHECK_X_OFFSET * ConstVals.PPM &&
                    start.x <= megaman.getMaxX() + Phase2ConstVals.DIVE_CHECK_X_OFFSET * ConstVals.PPM

                WilyCapsuleCard.CHARGE ->
                    start.dst(megaman.getCenter()) >= Phase2ConstVals.CHARGE_MIN_START_DISTANCE * ConstVals.PPM

                WilyCapsuleCard.WALK -> megamanBelowPlatforms()
                else -> true
            }
        }

        private fun megamanBelowPlatforms() =
            WilyCapsuleStations.feetBelowPlatforms((targetPlayer.body.getY() - room.getY()) / ConstVals.PPM)

        private fun tellDuration(): Float {
            val hardMode = services.gameState.hardMode
            return when (card) {
                WilyCapsuleCard.LUNGE, WilyCapsuleCard.PIN ->
                    if (hardMode) Phase2ConstVals.CLAW_PREPARE_DURATION_HARD else Phase2ConstVals.CLAW_PREPARE_DURATION

                else -> if (hardMode) Phase2ConstVals.PREPARE_DURATION_HARD else Phase2ConstVals.PREPARE_DURATION
            }
        }

        private fun aimLockTime() =
            if (services.gameState.hardMode) Phase2ConstVals.AIM_LOCK_TIME_HARD else Phase2ConstVals.AIM_LOCK_TIME

        private fun beginTell() {
            prepareTimer.resetDuration(tellDuration())
            attackerLeft = targetPlayer.body.getCenter().x < body.getCenter().x
            poseClawsForTell()
            WilyCapsuleTells.sound(card)?.let {
                requestToPlaySound(
                    source = it,
                    loop = false
                )
            }
            aimLocked = false
            if (card == WilyCapsuleCard.CHARGE) chargeOrigin.set(hullMotion.anchor)
            followAim()
        }

        private fun aimsAtMegaman() = when (card) {
            WilyCapsuleCard.LUNGE, WilyCapsuleCard.PIN, WilyCapsuleCard.DIVE, WilyCapsuleCard.CHARGE -> true
            else -> false
        }

        /** The aim follows Mega Man until the lock; a charge's target is the aim kept inside its bounds. */
        private fun updateAim() {
            if (!aimsAtMegaman() || aimLocked) return
            if (prepareTimer.duration - prepareTimer.time > aimLockTime()) followAim() else lockAim()
        }

        private fun followAim() {
            aim.set(targetPlayer.body.getCenter())
            aimFloorY = floorUnderMegaman()
            if (card == WilyCapsuleCard.CHARGE) {
                val back = GameObjectPools.fetch(Vector2::class).set(chargeOrigin).sub(aim)
                back.limit(Phase2ConstVals.CHARGE_STANDOFF * ConstVals.PPM)
                clampChargeTarget(chargeTarget.set(aim).add(back))
            }
        }

        /** Locks the aim with a ping; the claws that will go to it chomp until they launch. */
        private fun lockAim() {
            aimLocked = true
            requestToPlaySound(
                source = SoundAsset.CAPSULE_AIM_LOCK_SOUND,
                loop = false
            )
            when (card) {
                WilyCapsuleCard.LUNGE -> attackingClaw()?.chomping = true
                WilyCapsuleCard.PIN -> {
                    attackingClaw()?.chomping = true
                    if (healthStage.bothClawsAct) otherClaw()?.chomping = true
                }

                else -> {
                    leftTentacle?.chomping = true
                    rightTentacle?.chomping = true
                }
            }
        }

        private fun attackingClaw() = if (attackerLeft) leftTentacle else rightTentacle

        private fun otherClaw() = if (attackerLeft) rightTentacle else leftTentacle

        /** The tell of a charge leans the hull toward the aim. */
        private fun updateChargeLean(delta: Float) {
            val lean = GameObjectPools.fetch(Vector2::class).set(chargeTarget).sub(chargeOrigin)
            lean.limit(Phase2ConstVals.CHARGE_LEAN_DISTANCE * ConstVals.PPM).add(chargeOrigin)
            stepAnchorToward(
                target = lean,
                speed = Phase2ConstVals.CHARGE_LEAN_SPEED,
                delta = delta
            )
        }

        private fun clawLungeSpeed() =
            if (services.gameState.hardMode) Phase2ConstVals.CLAW_LUNGE_SPEED_HARD else Phase2ConstVals.CLAW_LUNGE_SPEED

        private fun clawLashSpeed() =
            if (services.gameState.hardMode) Phase2ConstVals.CLAW_LASH_SPEED_HARD else Phase2ConstVals.CLAW_LASH_SPEED

        private fun setClawDrift(driftOn: Boolean) {
            leftTentacle?.driftOn = driftOn
            rightTentacle?.driftOn = driftOn
        }

        private fun poseClawsTucked() {
            leftTentacle?.setIdlePose(
                WilyCapsuleTells.tuckPose(
                    leftClaw = true,
                    out = GameObjectPools.fetch(Vector2::class)
                )
                    .scl(ConstVals.PPM.toFloat())
            )
            rightTentacle?.setIdlePose(
                WilyCapsuleTells.tuckPose(
                    leftClaw = false,
                    out = GameObjectPools.fetch(Vector2::class)
                )
                    .scl(ConstVals.PPM.toFloat())
            )
        }

        /** Hangs the claws for a hull at [hullCenter] (game px): the hull's place now, or where a hop goes. */
        private fun poseClawsAtRest(hullCenter: Vector2) {
            poseClawAtRest(
                claw = leftTentacle!!,
                leftClaw = true,
                hullCenter = hullCenter
            )
            poseClawAtRest(
                claw = rightTentacle!!,
                leftClaw = false,
                hullCenter = hullCenter
            )
        }

        private fun poseClawAtRest(claw: WilyCapsuleTentacle, leftClaw: Boolean, hullCenter: Vector2) {
            val side = if (leftClaw) -1f else 1f
            val anchorX = (hullCenter.x - room.getX()) / ConstVals.PPM + side * Phase2ConstVals.TENTACLE_OFFSET_X
            val anchorY = (hullCenter.y - room.getY()) / ConstVals.PPM + Phase2ConstVals.TENTACLE_OFFSET_Y
            claw.setIdlePose(
                WilyCapsuleTells.restPose(
                    leftClaw = leftClaw,
                    anchorX = anchorX,
                    anchorY = anchorY,
                    out = GameObjectPools.fetch(Vector2::class)
                ).scl(ConstVals.PPM.toFloat())
            )
        }

        private fun poseClawsForTell() {
            poseClawForTell(
                claw = leftTentacle!!,
                leftClaw = true
            )
            poseClawForTell(
                claw = rightTentacle!!,
                leftClaw = false
            )
        }

        /** The tell pose starts from where the tip is now, so the path check sees the real move. */
        private fun poseClawForTell(claw: WilyCapsuleTentacle, leftClaw: Boolean) {
            val anchor = clawAnchorInRoom(
                claw = claw,
                out = GameObjectPools.fetch(Vector2::class)
            )
            val tip = claw.getTarget(GameObjectPools.fetch(Vector2::class))!!
                .sub(room.getX(), room.getY()).scl(1f / ConstVals.PPM)
            claw.setIdlePose(
                WilyCapsuleTells.tellPose(
                    card = card,
                    leftClaw = leftClaw,
                    attackerLeft = attackerLeft,
                    anchorX = anchor.x,
                    anchorY = anchor.y,
                    fromX = tip.x - anchor.x,
                    fromY = tip.y - anchor.y,
                    out = GameObjectPools.fetch(Vector2::class)
                ).scl(ConstVals.PPM.toFloat())
            )
        }

        /** The claw's anchor in tiles from the room's bottom left. */
        private fun clawAnchorInRoom(claw: WilyCapsuleTentacle, out: Vector2): Vector2 =
            claw.getAnchor(out)!!.sub(room.getX(), room.getY()).scl(1f / ConstVals.PPM)

        private fun poseClaws(pose: WilyCapsuleCard) {
            val offset = GameObjectPools.fetch(Vector2::class)
            leftTentacle?.setIdlePose(
                WilyCapsuleTells.pose(
                    card = pose,
                    leftClaw = true,
                    attackerLeft = attackerLeft,
                    out = offset
                ).scl(ConstVals.PPM.toFloat())
            )
            rightTentacle?.setIdlePose(
                WilyCapsuleTells.pose(
                    card = pose,
                    leftClaw = false,
                    attackerLeft = attackerLeft,
                    out = offset
                ).scl(ConstVals.PPM.toFloat())
            )
        }

        /**
         * Ends the current attack. When the pattern chains it into the body slot after it, that card is dealt now (one
         * that fits from here) and its tell follows at once; a chained attack never chains again.
         */
        private fun finishAttack(phase2StateMachine: StateMachine<WilyPhase2State>) {
            chainNext = false
            if (!inChain && attackPattern.chainsAfter(
                    finished = card,
                    random = services.random,
                    hardMode = services.gameState.hardMode
                )
            ) {
                card = attackPattern.deal(services.random) {
                    fits(
                        card = it,
                        start = hullMotion.anchor
                    )
                }
                chainNext = true
            }
            phase2StateMachine.next()
        }

        private fun beginFrenzyRoar() {
            roarPending = false
            roarTimer.resetDuration(Phase2ConstVals.FRENZY_ROAR_DURATION)
            roarBaseX = hullMotion.anchor.x
            poseClawsAtRest(body.getCenter())
            requestToPlaySound(
                source = SoundAsset.CAPSULE_FRENZY_ROAR_SOUND,
                loop = false
            )
            services.events.submitEvent(
                Event(
                    key = EventType.SHAKE_CAM,
                    properties = props(
                        ConstKeys.DURATION pairTo Phase2ConstVals.FRENZY_ROOM_SHAKE_DURATION,
                        ConstKeys.INTERVAL pairTo Phase2ConstVals.FRENZY_ROOM_SHAKE_INTERVAL,
                        ConstKeys.X pairTo 0f,
                        ConstKeys.Y pairTo Phase2ConstVals.FRENZY_ROOM_SHAKE_Y * ConstVals.PPM
                    )
                )
            )
        }

        /** Shakes the hull 1 NES px to each side, then holds it where the roar began. */
        private fun updateFrenzyRoar(phase2StateMachine: StateMachine<WilyPhase2State>, delta: Float) {
            roarTimer.update(delta)
            if (roarTimer.isFinished()) {
                hullMotion.anchor.x = roarBaseX
                phase2StateMachine.next()
                return
            }
            val step = (roarTimer.time / Phase2ConstVals.FRENZY_HULL_SHAKE_STEP).toInt()
            hullMotion.anchor.x = roarBaseX + if (step % 2 == 0) ConstVals.GAME_PX_PER_NES_PX
            else -ConstVals.GAME_PX_PER_NES_PX
        }

        private fun beginCollapse() {
            collapsePhase = CollapsePhase.SAG
            collapseTime = 0f
            hullMotion.startHop(
                to = GameObjectPools.fetch(Vector2::class).set(
                    room.getX() + room.getWidth() / 2f,
                    WilyCapsuleWalkGait.baseFloorY(groundBlocks) + Phase2ConstVals.COLLAPSE_HULL_HEIGHT * ConstVals.PPM
                ),
                duration = Phase2ConstVals.COLLAPSE_SAG_DURATION
            )
            poseClaws(WilyCapsuleCard.COLLAPSE)
            leftTentacle?.driftOn = false
            rightTentacle?.driftOn = false
            requestToPlaySound(
                source = SoundAsset.CAPSULE_COLLAPSE_SOUND,
                loop = false
            )
        }

        /** Sags to the collapse point, holds there for free hits, then rises a little with the claws back up. */
        private fun updateCollapse(phase2StateMachine: StateMachine<WilyPhase2State>, delta: Float) {
            collapseTime += delta
            when (collapsePhase) {
                CollapsePhase.SAG -> if (!hullMotion.hopping) {
                    collapsePhase = CollapsePhase.HOLD
                    collapseTimer.resetDuration(Phase2ConstVals.COLLAPSE_HOLD_DURATION)
                }

                CollapsePhase.HOLD -> {
                    collapseTimer.update(delta)
                    if (!collapseTimer.isFinished()) return
                    collapsePhase = CollapsePhase.RECOVER
                    requestToPlaySound(
                        source = SoundAsset.CAPSULE_RECOVER_SOUND,
                        loop = false
                    )
                    hullMotion.startHop(
                        to = GameObjectPools.fetch(Vector2::class).set(hullMotion.anchor)
                            .add(0f, Phase2ConstVals.COLLAPSE_RECOVER_RISE * ConstVals.PPM),
                        duration = Phase2ConstVals.COLLAPSE_RECOVER_DURATION
                    )
                    poseClawsAtRest(
                        GameObjectPools.fetch(Vector2::class).set(hullMotion.anchor)
                            .add(0f, Phase2ConstVals.COLLAPSE_RECOVER_RISE * ConstVals.PPM)
                    )
                    leftTentacle?.driftOn = true
                    rightTentacle?.driftOn = true
                }

                CollapsePhase.RECOVER -> if (!hullMotion.hopping) phase2StateMachine.next()
            }
        }

        /**
         * Starts the walk with its first back-off: the hull drops to the walk height on the side of the room far from Mega
         * Man, as one claw shoots out to the wall there and the other one to the floor between him and the hull.
         */
        private fun beginWalk() {
            walkPhase = WalkPhase.DESCEND
            walkAttacksStarted = 0
            walkBackingOff = true
            walkBacksOffToLeft = megamanInRightHalf()
            walkBackOffSpot(
                leftFoot = true,
                out = walkLeftFoot
            )
            walkBackOffSpot(
                leftFoot = false,
                out = walkRightFoot
            )
            walkHullGoalX = WilyCapsuleWalkGait.hullX(
                left = walkLeftFoot,
                right = walkRightFoot,
                room = room
            )
            val hullHeight = if (hasBottomBarrel()) WilyCapsuleWalkGait.HULL_HEIGHT_OVER_BARREL
            else WilyCapsuleWalkGait.HULL_HEIGHT
            hullMotion.startHop(
                to = GameObjectPools.fetch(Vector2::class).set(
                    walkHullGoalX,
                    WilyCapsuleWalkGait.baseFloorY(groundBlocks) + hullHeight * ConstVals.PPM
                ),
                duration = if (services.gameState.hardMode) Phase2ConstVals.WALK_DESCEND_DURATION_HARD
                else Phase2ConstVals.WALK_DESCEND_DURATION
            )
            plantStartFeet()
        }

        private fun megamanInRightHalf() = targetPlayer.body.getCenter().x > room.getX() + room.getWidth() / 2f

        private fun walkBackOffSpot(leftFoot: Boolean, out: WilyCapsuleWalkSpot) = WilyCapsuleWalkGait.backOffSpot(
            leftFoot = leftFoot,
            toLeftWall = walkBacksOffToLeft,
            megaman = targetPlayer.body.getBounds(megamanBox),
            grounds = groundBlocks,
            room = room,
            out = out
        )

        private fun walkStampSpot(out: WilyCapsuleWalkSpot) = WilyCapsuleWalkGait.stampSpot(
            leftFoot = walkStepsLeftFoot,
            other = walkOtherFoot(),
            megaman = targetPlayer.body.getBounds(megamanBox),
            grounds = groundBlocks,
            room = room,
            out = out
        )

        private fun beginWalkAttack() {
            walkBackingOff = false
            walkStepsLeft = Phase2ConstVals.WALK_ATTACK_STAMPS[walkAttacksStarted++]
            walkStepsLeftFoot = WilyCapsuleWalkGait.attacksWithLeftClaw(
                left = walkLeftFoot,
                right = walkRightFoot,
                megaman = targetPlayer.body.getBounds(megamanBox),
                grounds = groundBlocks,
                room = room
            )
            startRaise()
        }

        /** Goes to the side far from Mega Man's place now: the claw of that wall first, unless it still holds the wall. */
        private fun beginWalkBackOff() {
            walkBackingOff = true
            walkBacksOffToLeft = megamanInRightHalf()
            val wallFoot = if (walkBacksOffToLeft) walkLeftFoot else walkRightFoot
            walkStepsLeft = if (wallFoot.onWall) 1 else 2
            walkStepsLeftFoot = walkBacksOffToLeft != wallFoot.onWall
            startRaise()
        }

        /** Plants each start foot whose claw is free; a claw that still returns from an attack plants once idle. */
        private fun plantStartFeet() {
            plantStartFoot(
                claw = leftTentacle!!,
                spot = walkLeftFoot
            )
            plantStartFoot(
                claw = rightTentacle!!,
                spot = walkRightFoot
            )
        }

        private fun plantStartFoot(claw: WilyCapsuleTentacle, spot: WilyCapsuleWalkSpot) {
            if (claw.holding || !claw.isIdle()) return
            if (spot.onWall) claw.shootAndPlant(
                target = spot.plant,
                direction = spot.direction,
                speed = Phase2ConstVals.WALK_PLANT_SPEED
            ) else plantFoot(
                claw = claw,
                x = spot.plant.x,
                speed = Phase2ConstVals.WALK_PLANT_SPEED
            )
        }

        private fun plantFoot(claw: WilyCapsuleTentacle, x: Float, speed: Float) {
            claw.plant(
                target = footTarget(
                    x = x,
                    out = GameObjectPools.fetch(Vector2::class)
                ),
                floorY = WilyCapsuleWalkGait.floorTopAt(
                    x = x,
                    grounds = groundBlocks
                ),
                speed = speed
            )
        }

        /** Where a foot planted at [x] holds its tip: the plant height over the floor there. */
        private fun footTarget(x: Float, out: Vector2): Vector2 =
            out.set(x, WilyCapsuleWalkGait.floorTopAt(
                x = x,
                grounds = groundBlocks
            ) + WilyCapsuleWalkGait.PLANT_HEIGHT * ConstVals.PPM)

        private fun walkLiftSpeed(): Float {
            val hardMode = services.gameState.hardMode
            return when {
                walkBackingOff && hardMode -> Phase2ConstVals.WALK_BACK_OFF_SPEED_HARD
                walkBackingOff -> Phase2ConstVals.WALK_BACK_OFF_SPEED
                hardMode -> Phase2ConstVals.WALK_LIFT_SPEED_HARD
                else -> Phase2ConstVals.WALK_LIFT_SPEED
            }
        }

        private fun walkStepper() = if (walkStepsLeftFoot) leftTentacle!! else rightTentacle!!

        private fun walkStepperFoot() = if (walkStepsLeftFoot) walkLeftFoot else walkRightFoot

        private fun walkOtherFoot() = if (walkStepsLeftFoot) walkRightFoot else walkLeftFoot

        /**
         * The stepping claw first goes straight away from its surface to its hang there, so it never sweeps low; the hull
         * sets off to its place for this step ([shiftWalkHull]).
         */
        private fun startRaise() {
            walkStepper().reachAndHold(
                target = walkStepperFoot().hang,
                speed = walkLiftSpeed()
            )
            requestToPlaySound(
                source = SoundAsset.CAPSULE_WALK_RAISE_SOUND,
                loop = false
            )
            walkPhase = WalkPhase.RAISE
            aimWalkStep()
            shiftWalkHull()
        }

        /** Sets [walkStep] to where the stepping claw goes for Mega Man's place now. */
        private fun aimWalkStep() =
            if (walkBackingOff) walkBackOffSpot(
                leftFoot = walkStepsLeftFoot,
                out = walkStep
            )
            else walkStampSpot(out = walkStep)

        /**
         * One step at a time. In an attack the stepping claw lifts, then follows Mega Man at the hang height, or out from
         * the wall that he is at, until it hangs by him; there it holds still, chops twice and stamps on the surface where
         * it hung. After the attack's last stamp the capsule backs off to the far side, with quick steps, and attacks from
         * there again. After the last attack the claws hold on for a moment.
         */
        private fun updateWalk(phase2StateMachine: StateMachine<WilyPhase2State>, delta: Float) {
            val stepper = walkStepper()
            when (walkPhase) {
                WalkPhase.DESCEND -> {
                    plantStartFeet()
                    if (!hullMotion.hopping && leftTentacle!!.planted && rightTentacle!!.planted) beginWalkAttack()
                }

                WalkPhase.RAISE -> if (stepper.holdReached) {
                    walkPhase = WalkPhase.LIFT
                    walkStep.set(walkStepperFoot())
                    walkTimer.resetDuration(
                        if (services.gameState.hardMode) Phase2ConstVals.WALK_TRACK_DURATION_HARD
                        else Phase2ConstVals.WALK_TRACK_DURATION
                    )
                }

                WalkPhase.LIFT -> moveLiftedClaw(
                    stepper = stepper,
                    delta = delta
                )

                WalkPhase.HANG -> {
                    walkTimer.update(delta)
                    if (!walkTimer.isFinished()) return
                    if (walkBackingOff) {
                        stampLiftedClaw(stepper)
                        return
                    }
                    walkPhase = WalkPhase.CHOP
                    walkTimer.resetDuration(Phase2ConstVals.WALK_CHOP_DURATION)
                    stepper.chomping = true
                    requestToPlaySound(
                        source = SoundAsset.CAPSULE_CLAW_CHOP_SOUND,
                        loop = false
                    )
                }

                WalkPhase.CHOP -> {
                    walkTimer.update(delta)
                    if (!walkTimer.isFinished()) return
                    stepper.chomping = false
                    stampLiftedClaw(stepper)
                }

                WalkPhase.STAMP -> if (stepper.planted) {
                    walkStepperFoot().set(walkStep)
                    walkStepsLeft--
                    when {
                        walkStepsLeft > 0 -> {
                            walkStepsLeftFoot = !walkStepsLeftFoot
                            startRaise()
                        }

                        walkBackingOff -> beginWalkAttack()
                        walkAttacksStarted < Phase2ConstVals.WALK_ATTACK_STAMPS.size -> beginWalkBackOff()
                        else -> {
                            walkPhase = WalkPhase.SETTLE
                            walkTimer.resetDuration(Phase2ConstVals.WALK_SETTLE_DURATION)
                        }
                    }
                }

                WalkPhase.SETTLE -> {
                    walkTimer.update(delta)
                    if (!walkTimer.isFinished() || hullMotion.hopping) return
                    leftTentacle!!.releaseHold()
                    rightTentacle!!.releaseHold()
                    poseClawsAtRest(body.getCenter())
                    finishAttack(phase2StateMachine)
                }
            }
        }

        private fun stampLiftedClaw(stepper: WilyCapsuleTentacle) {
            walkPhase = WalkPhase.STAMP
            if (walkStep.onWall) stepper.plantOnWall(
                target = walkStep.plant,
                direction = walkStep.direction,
                speed = Phase2ConstVals.WALK_STAMP_SPEED
            ) else plantFoot(
                claw = stepper,
                x = walkStep.plant.x,
                speed = Phase2ConstVals.WALK_STAMP_SPEED
            )
        }

        /** Moves the lifted claw to its hang, by Mega Man in an attack; there the place of its stamp is final. */
        private fun moveLiftedClaw(stepper: WilyCapsuleTentacle, delta: Float) {
            val wasOnWall = walkStep.onWall
            if (!walkTimer.isFinished()) {
                walkTimer.update(delta)
                aimWalkStep()
            }
            val tip = stepper.getTarget(GameObjectPools.fetch(Vector2::class))!!
            val lockDistance = Phase2ConstVals.WALK_HANG_LOCK_DISTANCE * ConstVals.PPM
            if (!stepper.holdReached || tip.dst(walkStep.hang) > lockDistance) {
                stepper.reachAndHold(
                    target = walkStep.hang,
                    speed = walkLiftSpeed(),
                    turnsInPlace = walkStep.onWall != wasOnWall
                )
                return
            }
            if (walkStep.onWall) WilyCapsuleWalkGait.wallSpot(
                leftWall = walkStepsLeftFoot,
                y = tip.y,
                grounds = groundBlocks,
                room = room,
                out = walkStep
            ) else WilyCapsuleWalkGait.floorSpot(
                x = tip.x,
                grounds = groundBlocks,
                room = room,
                out = walkStep
            )
            shiftWalkHull()
            walkPhase = WalkPhase.HANG
            walkTimer.resetDuration(
                if (walkBackingOff) Phase2ConstVals.WALK_BACK_OFF_HANG_DURATION else Phase2ConstVals.WALK_HANG_DURATION
            )
        }

        /**
         * Shifts the hull to its place for [walkStep]: in an attack by the stamping claw, in a back-off to the far side
         * with the last step. While the claw by Mega Man is still planted the hull waits: its arm would come down on him.
         */
        private fun shiftWalkHull() {
            if (walkBackingOff && walkStepsLeft > 1) return
            val x = when {
                !walkBackingOff -> WilyCapsuleWalkGait.attackHullX(
                    leftFoot = walkStepsLeftFoot,
                    stamping = walkStep,
                    other = walkOtherFoot(),
                    room = room
                )

                walkBacksOffToLeft -> room.getX() + WilyCapsuleWalkGait.HULL_SIDE_GAP * ConstVals.PPM
                else -> room.getMaxX() - WilyCapsuleWalkGait.HULL_SIDE_GAP * ConstVals.PPM
            }
            if (abs(x - walkHullGoalX) < Phase2ConstVals.WALK_SHIFT_MIN_DISTANCE * ConstVals.PPM) return
            walkHullGoalX = x
            hullMotion.startHop(
                to = GameObjectPools.fetch(Vector2::class).set(x, hullMotion.anchor.y),
                duration = if (services.gameState.hardMode) Phase2ConstVals.WALK_SHIFT_DURATION_HARD
                else Phase2ConstVals.WALK_SHIFT_DURATION
            )
        }

        /** Stamps and shakes the room when a claw plants, on the floor or on a wall. */
        private fun updatePlantedFeet() {
            val leftPlanted = leftTentacle?.planted == true
            val rightPlanted = rightTentacle?.planted == true
            if ((leftPlanted && !leftWasPlanted) || (rightPlanted && !rightWasPlanted)) {
                requestToPlaySound(
                    source = SoundAsset.CAPSULE_WALK_STAMP_SOUND,
                    loop = false
                )
                services.events.submitEvent(
                    Event(
                        key = EventType.SHAKE_CAM,
                        properties = props(
                            ConstKeys.DURATION pairTo Phase2ConstVals.WALK_PLANT_SHAKE_DURATION,
                            ConstKeys.INTERVAL pairTo Phase2ConstVals.WALK_PLANT_SHAKE_INTERVAL,
                            ConstKeys.X pairTo 0f,
                            ConstKeys.Y pairTo Phase2ConstVals.WALK_PLANT_SHAKE_Y * ConstVals.PPM
                        )
                    )
                )
            }
            leftWasPlanted = leftPlanted
            rightWasPlanted = rightPlanted
        }

        /** The floor under a grounded Mega Man, where a downward stab sticks; null while he is in the air. */
        private fun floorUnderMegaman() =
            if (targetPlayer.body.isSensing(BodySense.FEET_ON_GROUND)) targetPlayer.body.getY() else null

        override fun init(vararg params: Any) {
            GameLogger.debug(TAG, "Phase2Handler: init()")

            cannonTimer.resetDuration(
                if (services.gameState.hardMode) Phase2ConstVals.CANNON_FIRE_INTERVAL_HARD
                else Phase2ConstVals.CANNON_FIRE_INTERVAL
            )

            resetCycle()

            val center = body.getCenter()

            val idleOffset = WilyCapsuleTells.pose(
                card = WilyCapsuleCard.REST,
                leftClaw = true,
                attackerLeft = true,
                out = GameObjectPools.fetch(Vector2::class)
            ).scl(ConstVals.PPM.toFloat())

            leftClawSpawnBounds.setCenter(
                x = center.x - Phase2ConstVals.TENTACLE_OFFSET_X * ConstVals.PPM,
                y = center.y + Phase2ConstVals.TENTACLE_OFFSET_Y * ConstVals.PPM
            )
            spawnBarrels()
            leftTentacle = MegaEntityFactory.fetch(WilyCapsuleTentacle::class)!!
            leftTentacle!!.spawn(
                props(
                    ConstKeys.BOUNDS pairTo leftClawSpawnBounds,
                    ConstKeys.OFFSET pairTo idleOffset
                )
            )

            rightClawSpawnBounds.setCenter(
                x = center.x + Phase2ConstVals.TENTACLE_OFFSET_X * ConstVals.PPM,
                y = center.y + Phase2ConstVals.TENTACLE_OFFSET_Y * ConstVals.PPM
            )
            rightTentacle = MegaEntityFactory.fetch(WilyCapsuleTentacle::class)!!
            rightTentacle!!.spawn(
                props(
                    ConstKeys.BOUNDS pairTo rightClawSpawnBounds,
                    ConstKeys.OFFSET pairTo GameObjectPools.fetch(Vector2::class).set(-idleOffset.x, idleOffset.y)
                )
            )

            slingshotSign = MegaEntityFactory.fetch(WarningSign::class)!!
            slingshotSign!!.spawn(props(ConstKeys.CENTER pairTo center))
            slingshotStabSign = MegaEntityFactory.fetch(WarningSign::class)!!
            slingshotStabSign!!.spawn(props(ConstKeys.CENTER pairTo center))

            for (i in 0 until WilyCapsuleStations.PLATFORM_COUNT) {
                val space = WilyCapsuleStations.platformSpace(
                    index = i,
                    margin = Phase2ConstVals.CLAW_KEEP_OUT_MARGIN,
                    out = platformKeepOut[i]
                )
                space.set(
                    x = room.getX() + space.getX() * ConstVals.PPM,
                    y = room.getY() + space.getY() * ConstVals.PPM,
                    width = space.getWidth() * ConstVals.PPM,
                    height = space.getHeight() * ConstVals.PPM
                )
                leftTentacle!!.idleKeepOut.add(space)
                rightTentacle!!.idleKeepOut.add(space)
            }
            for (claw in arrayOf(leftTentacle!!, rightTentacle!!)) {
                claw.lashBounds.set(
                    x = room.getX() + Phase2ConstVals.CLAW_LASH_WALL_GAP * ConstVals.PPM,
                    y = room.getY(),
                    width = room.getWidth() - 2f * Phase2ConstVals.CLAW_LASH_WALL_GAP * ConstVals.PPM,
                    height = room.getHeight()
                )
                claw.lashGrounds.addAll(groundBlocks)
            }
        }

        /** Clears the state of the attack cycle; init() and reset() share it. */
        private fun resetCycle() {
            healthStage = WilyCapsuleHealthStage.PROBE
            attackPattern.reset(healthStage)
            roarPending = false
            chainNext = false
            inChain = false
            roarTimer.setToEnd()
            roarBaseX = 0f
            collapsePhase = CollapsePhase.SAG
            collapseTimer.setToEnd()
            collapseTime = 0f
            jetsCut = false
            walkPhase = WalkPhase.DESCEND
            walkAttacksStarted = 0
            walkBackingOff = false
            walkBacksOffToLeft = false
            walkStepsLeft = 0
            walkStepsLeftFoot = true
            walkHullGoalX = 0f
            walkLeftFoot.reset()
            walkRightFoot.reset()
            walkStep.reset()
            walkTimer.setToEnd()
            leftWasPlanted = false
            rightWasPlanted = false
            card = WilyCapsuleCard.REST
            station = -1
            firstHoverStarted = false
            attackerLeft = true
            gloatTimer.setToEnd()
            megamanWasDamaged = false
            leftWasStuck = false
            rightWasStuck = false
            pullGoal.setZero()
            hullMotion.reset(body.getCenter())

            lungeLaunched = false
            pinLaunched = false
            pinFollowTimer.setToEnd()
            pinFollowPending = false
            aim.setZero()
            aimLocked = false
            aimFloorY = null

            divePhase = DivePhase.REACH
            diveReturnY = 0f
            diveStartY = 0f
            diveSlamY = 0f
            divePullTime = 0f
            divePullDuration = 0f
            leftGrabX = Float.NaN
            rightGrabX = Float.NaN
            diveHoldTimer.reset()
            diveGripTimer.reset()
            chargePhase = ChargePhase.REACH
            chargeReachTimer.reset()
            chargeTarget.setZero()
            returnAnchor.setZero()
            chargeOrigin.setZero()
            chargeDirection.setZero()
            chargeHoldTimer.reset()
            slingshotPhase = SlingshotPhase.GATHER
            slingshotReturnY = 0f
            slingshotTimer.setToEnd()
            slingshotFrom.setZero()
            slingshotSnap = 0
            slingshotSnapCount = 0
            slingshotFakeSnap = Phase2ConstVals.SLINGSHOT_NO_FAKE
            slingshotFaking = false
            slingshotShot = false
            slingshotWarned = false
            slingshotWaitTime = 0f
            slingshotStabWarned = false
            slingshotStabOut = false
            slingshotStabLifts = false
            slingshotStabOnWall = false
            slingshotStabTarget.setZero()
            slingshotStabDirection.set(0f, -1f)
            slingshotGhostCount = 0
            slingshotGhostTime = 0f
            restStartX = 0f
            leftOrb = null
            rightOrb = null
            bottomOrb = null
            leftOrbLaunchIn = 0f
            rightOrbLaunchIn = 0f
            bottomOrbLaunchIn = 0f
            breakReactionTimer.setToEnd()
            chargingUp = false
            timeSinceVolley = WilyCapsuleCannons.LAUNCH_MUZZLE_DURATION
            volleyPhase = VolleyPhase.NONE
            orbSpots.reset()
        }

        override fun buildBody(body: Body) {
            GameLogger.debug(TAG, "Phase2Handler: buildBody(): fixtures.size=${body.fixtures.size}")
            val center = body.getCenter()
            body.setSize(
                width = 3f * ConstVals.PPM,
                height = 4f * ConstVals.PPM
            )
            body.setCenter(center)

            val debugShapes = Array<() -> IDrawableShape?>()
            addComponent(DrawableShapesComponent(
                debugShapeSuppliers = debugShapes,
                debug = true
            ))
            debugShapes.add { body.getBounds() }

            val frameAboveBody = SHIP_DRAW_ABOVE_BODY * ConstVals.PPM

            for (index in 0 until WilyCapsuleHitShapes.seatCircleCount) {
                val circle = GameCircle()
                val seatDamageable = Fixture(
                    body = body,
                    type = FixtureType.DAMAGEABLE,
                    rawShape = circle
                )
                WilyCapsuleHitShapes.placeSeatCircle(
                    index = index,
                    frameAboveBody = frameAboveBody,
                    circle = circle,
                    offset = seatDamageable.offsetFromBodyAttachment
                )
                body.addFixture(seatDamageable)
                seatDamageable.drawingColor = Color.PURPLE
                debugShapes.add { seatDamageable }
            }

            for (index in 0 until WilyCapsuleHitShapes.seatBoxCount) {
                val box = GameRectangle()
                val seatDamageable = Fixture(
                    body = body,
                    type = FixtureType.DAMAGEABLE,
                    rawShape = box
                )
                WilyCapsuleHitShapes.placeSeatBox(
                    index = index,
                    frameAboveBody = frameAboveBody,
                    box = box,
                    offset = seatDamageable.offsetFromBodyAttachment
                )
                body.addFixture(seatDamageable)
                seatDamageable.drawingColor = Color.PURPLE
                debugShapes.add { seatDamageable }
            }

            for (index in 0 until WilyCapsuleHitShapes.skullShieldCount) {
                val box = GameRectangle()
                val skullShield = Fixture(
                    body = body,
                    type = FixtureType.SHIELD,
                    rawShape = box
                )
                WilyCapsuleHitShapes.placeSkullShield(
                    index = index,
                    frameAboveBody = frameAboveBody,
                    box = box,
                    offset = skullShield.offsetFromBodyAttachment
                )
                body.addFixture(skullShield)
                skullShield.drawingColor = Color.CYAN
                debugShapes.add { skullShield }
            }

            for (index in 0 until WilyCapsuleHitShapes.skirtShieldCount) {
                val box = GameRectangle()
                val skirtShield = Fixture(
                    body = body,
                    type = FixtureType.SHIELD,
                    rawShape = box
                )
                WilyCapsuleHitShapes.placeSkirtShield(
                    index = index,
                    frameAboveBody = frameAboveBody,
                    box = box,
                    offset = skirtShield.offsetFromBodyAttachment
                )
                body.addFixture(skirtShield)
                skirtShield.drawingColor = Color.CYAN
                debugShapes.add { skirtShield }
            }

            val bodyFixture = Fixture(
                body = body,
                type = FixtureType.BODY,
                rawShape = GameRectangle().setSize(
                    width = 3f * ConstVals.PPM,
                    height = 2.5f * ConstVals.PPM
                )
            )
            bodyFixture.offsetFromBodyAttachment.y = -0.25f * ConstVals.PPM
            body.addFixture(bodyFixture)
            debugShapes.add { bodyFixture }

            addHullDamagers(
                body = body,
                debugShapes = debugShapes
            )

            val topDamagerFixture1 = Fixture(
                body = body,
                type = FixtureType.DAMAGER,
                rawShape = GameRectangle().setSize(
                    width = Phase2ConstVals.SKULL_DAMAGER_WIDTH * ConstVals.PPM,
                    height = Phase2ConstVals.SKULL_DAMAGER_HEIGHT * ConstVals.PPM
                )
            )
            topDamagerFixture1.offsetFromBodyAttachment.y = Phase2ConstVals.SKULL_DAMAGER_OFFSET_Y * ConstVals.PPM
            body.addFixture(topDamagerFixture1)
            debugShapes.add { topDamagerFixture1 }

            val topDamagerFixture2 = Fixture(
                body = body,
                type = FixtureType.DAMAGER,
                rawShape = GameRectangle().setSize(
                    width = 4f * ConstVals.PPM,
                    height = 0.5f * ConstVals.PPM
                )
            )
            topDamagerFixture2.offsetFromBodyAttachment.y = 3f * ConstVals.PPM
            body.addFixture(topDamagerFixture2)
            debugShapes.add { topDamagerFixture2 }

            val topBodyFixture = Fixture(
                body = body,
                type = FixtureType.BODY,
                rawShape = GameRectangle().setSize(
                    width = 6f * ConstVals.PPM,
                    height = 2f * ConstVals.PPM
                )
            )
            topBodyFixture.offsetFromBodyAttachment.y = 1.5f * ConstVals.PPM
            body.addFixture(topBodyFixture)
            debugShapes.add { topBodyFixture }

            jetFlameDamagers.clear()
            repeat(2 * WilyCapsuleJetFlame.MAX_BOXES) {
                val flameDamager = Fixture(
                    body = body,
                    type = FixtureType.DAMAGER,
                    rawShape = GameRectangle(),
                    active = false
                )
                body.addFixture(flameDamager)
                jetFlameDamagers.add(flameDamager)
                flameDamager.drawingColor = Color.YELLOW
                debugShapes.add { if (flameDamager.isActive()) flameDamager else null }
            }
            body.preProcess.put(ConstKeys.DEFAULT) { placeJetFlameDamagers() }

            BodyComponentCreator.amend(
                entity = this@WilyFinalBoss,
                component = bodyComponent
            )
        }

        /** Puts the flame damagers on the drawn jets ([capsuleJetsShown]); jets that are not drawn have none. */
        private fun placeJetFlameDamagers() {
            for (i in 0 until jetFlameDamagers.size) jetFlameDamagers[i].setActive(false)
            if (!capsuleJetsShown()) return
            val boxes = WilyCapsuleJetFlame.boxes(capsuleJetStrip())
            for (side in 0..1) for (index in 0 until boxes.size) {
                val damager = jetFlameDamagers[side * WilyCapsuleJetFlame.MAX_BOXES + index]
                WilyCapsuleJetFlame.place(
                    flameBox = boxes[index],
                    side = side,
                    frameAboveBody = SHIP_DRAW_ABOVE_BODY * ConstVals.PPM,
                    box = damager.rawShape as GameRectangle,
                    offset = damager.offsetFromBodyAttachment
                )
                damager.setActive(true)
            }
        }

        /** Cuts the jets in the states that [jetsCut] names, and lights them once the hull is high enough after them. */
        private fun updateJetsCut() {
            val cutsJets = when (currentState()) {
                WilyPhase2State.COLLAPSE -> collapsed()
                WilyPhase2State.WALK -> walkPhase != WalkPhase.DESCEND
                WilyPhase2State.SLINGSHOT ->
                    slingshotPhase != SlingshotPhase.GATHER && slingshotPhase != SlingshotPhase.ASCEND

                else -> false
            }
            val lightY = WilyCapsuleWalkGait.baseFloorY(groundBlocks) + Phase2ConstVals.JETS_LIGHT_HEIGHT * ConstVals.PPM
            jetsCut = cutsJets || (jetsCut && body.getCenter().y < lightY)
        }

        fun getCannonTimeRatio() = cannonTimer.getRatio()

        fun updateAnchors() {
            leftBarrel?.followOwner()
            rightBarrel?.followOwner()
            bottomBarrel?.followOwner()
            val center = body.getCenter()
            leftTentacle?.setAnchor(
                GameObjectPools.fetch(Vector2::class)
                    .set(-Phase2ConstVals.TENTACLE_OFFSET_X, Phase2ConstVals.TENTACLE_OFFSET_Y)
                    .scl(ConstVals.PPM.toFloat())
                    .add(center)
            )
            rightTentacle?.setAnchor(
                GameObjectPools.fetch(Vector2::class)
                    .set(Phase2ConstVals.TENTACLE_OFFSET_X, Phase2ConstVals.TENTACLE_OFFSET_Y)
                    .scl(ConstVals.PPM.toFloat())
                    .add(center)
            )
        }

        override fun update(delta: Float) {
            val phase2StateMachine =
                stateMachines.get(WilyFinalBossPhase.PHASE_2) as StateMachine<WilyPhase2State>

            if (!firstHoverStarted) {
                firstHoverStarted = true
                hullMotion.reset(body.getCenter())
                beginHover()
            }

            updateGloat(delta)
            updateStuckClaws()
            updatePlantedFeet()
            updateCannonOrbs(delta)

            if (!gloating) {
                hullMotion.updateHop(delta)
                updateState(
                    phase2StateMachine = phase2StateMachine,
                    delta = delta
                )
            }

            updateSlingshotSign()

            val anyClawStuck = leftTentacle?.stuckInFloor == true || rightTentacle?.stuckInFloor == true
            hullMotion.updateBobAndPull(
                delta = delta,
                bobOn = !gloating && !anyClawStuck && volleyPhase == VolleyPhase.NONE &&
                    bobsIn(phase2StateMachine.getCurrentElement()),
                pullGoal = pullGoal
            )

            body.setCenter(hullMotion.hullCenter(GameObjectPools.fetch(Vector2::class)))
            body.physics.velocity.setZero()
            updateJetsCut()

            updateAnchors()
        }

        /**
         * The cannon clock runs only in a hover, a rest and a tell, never in a gloat or an attack; it passes its hold
         * only in a volley hover, so no volley flies out during a tell or an attack. Orbs that are out already fly,
         * pause and launch on their own clock.
         */
        private fun orbClockStopped() = gloating || when (currentState()) {
            WilyPhase2State.HOVER, WilyPhase2State.REST, WilyPhase2State.PREPARE -> false
            else -> true
        }

        private fun bobsIn(state: WilyPhase2State) = when (state) {
            WilyPhase2State.HOVER, WilyPhase2State.REST, WilyPhase2State.LUNGE, WilyPhase2State.PIN -> true
            else -> false
        }

        /**
         * A new hit on Mega Man starts the gloat, except in a collapse; while it runs, the capsule holds still and no
         * claw stays stuck or lashes (a claw that would lash after its stab returns at once). Planted walking feet stay
         * planted.
         */
        private fun updateGloat(delta: Float) {
            val megamanDamaged = targetPlayer.damaged
            if (megamanDamaged && !megamanWasDamaged && currentState() != WilyPhase2State.COLLAPSE) gloatTimer.resetDuration(
                if (services.gameState.hardMode) Phase2ConstVals.GLOAT_DURATION_HARD
                else Phase2ConstVals.GLOAT_DURATION
            )
            megamanWasDamaged = megamanDamaged

            if (!gloating) return
            leftTentacle?.retract()
            rightTentacle?.retract()
            gloatTimer.update(delta)
        }

        /** Clangs when a claw sticks in the floor, and sets the pull of the hull toward the stuck claws. */
        private fun updateStuckClaws() {
            val leftStuck = leftTentacle?.stuckInFloor == true
            val rightStuck = rightTentacle?.stuckInFloor == true
            if ((leftStuck && !leftWasStuck) || (rightStuck && !rightWasStuck))
                requestToPlaySound(
                    source = SoundAsset.CAPSULE_CLAW_STICK_SOUND,
                    loop = false
                )
            leftWasStuck = leftStuck
            rightWasStuck = rightStuck
            pullGoal.setZero()
            if (!leftStuck && !rightStuck) return
            var count = 0
            var floorY = Float.MAX_VALUE
            if (leftStuck) {
                addSidePull(leftTentacle!!)
                floorY = minOf(floorY, leftTentacle!!.floorContactY)
                count++
            }
            if (rightStuck) {
                addSidePull(rightTentacle!!)
                floorY = minOf(floorY, rightTentacle!!.floorContactY)
                count++
            }
            pullGoal.x /= count

            val lowestCenterY = floorY + Phase2ConstVals.STUCK_HULL_FLOOR_CLEARANCE * ConstVals.PPM
            pullGoal.y = (-Phase2ConstVals.STUCK_PULL_DOWN * ConstVals.PPM)
                .coerceAtLeast(lowestCenterY - hullMotion.anchor.y)
                .coerceAtMost(0f)
        }

        private fun addSidePull(claw: WilyCapsuleTentacle) {
            val tip = claw.getTarget(GameObjectPools.fetch(Vector2::class)) ?: return
            val maxSide = Phase2ConstVals.STUCK_PULL_SIDE_MAX * ConstVals.PPM
            pullGoal.x += ((tip.x - hullMotion.anchor.x) * Phase2ConstVals.STUCK_PULL_SIDE_SCALE)
                .coerceIn(-maxSide, maxSide)
        }

        private fun updateState(phase2StateMachine: StateMachine<WilyPhase2State>, delta: Float) {
            when (phase2StateMachine.getCurrentElement()) {
                WilyPhase2State.HOVER -> {
                    if (volleyPhase == VolleyPhase.HOP && hullMotion.hopTimeLeft <= volleyChargeDuration())
                        beginVolleyCharge()
                    if (volleyPhase == VolleyPhase.NONE) {
                        hoverTimer.update(delta)
                        if (hoverTimer.isFinished()) phase2StateMachine.next()
                    }
                }

                WilyPhase2State.REST -> {
                    restTimer.update(delta)
                    hullMotion.anchor.x = restStartX +
                        WilyCapsuleStations.restDriftX(
                            station = station,
                            time = restTimer.time
                        ) * ConstVals.PPM
                    if (restTimer.isFinished()) phase2StateMachine.next()
                }

                WilyPhase2State.PREPARE -> {
                    prepareTimer.update(delta)
                    updateAim()
                    if (card == WilyCapsuleCard.CHARGE) updateChargeLean(delta)
                    if (prepareTimer.isFinished()) phase2StateMachine.next()
                }

                WilyPhase2State.LUNGE -> {
                    val attacker = attackingClaw()
                    if (!lungeLaunched) {
                        attacker?.chomping = false
                        attacker?.lunge(
                            target = aim,
                            floorY = aimFloorY,
                            speed = clawLungeSpeed(),
                            lashSpeed = clawLashSpeed()
                        )
                        requestToPlaySound(
                            source = SoundAsset.CAPSULE_CLAW_LUNGE_SOUND,
                            loop = false
                        )
                        lungeLaunched = true
                    } else if (attacker?.isIdle() == true) finishAttack(phase2StateMachine)
                }

                WilyPhase2State.DIVE -> updateDive(
                    phase2StateMachine = phase2StateMachine,
                    delta = delta
                )

                WilyPhase2State.PIN -> updatePin(
                    phase2StateMachine = phase2StateMachine,
                    delta = delta
                )

                WilyPhase2State.CHARGE -> updateCharge(
                    phase2StateMachine = phase2StateMachine,
                    delta = delta
                )
                WilyPhase2State.SLINGSHOT -> updateSlingshot(
                    phase2StateMachine = phase2StateMachine,
                    delta = delta
                )
                WilyPhase2State.WALK -> updateWalk(
                    phase2StateMachine = phase2StateMachine,
                    delta = delta
                )
                WilyPhase2State.FRENZY_ROAR -> updateFrenzyRoar(
                    phase2StateMachine = phase2StateMachine,
                    delta = delta
                )
                WilyPhase2State.COLLAPSE -> updateCollapse(
                    phase2StateMachine = phase2StateMachine,
                    delta = delta
                )
            }
        }

        /**
         * The pinning claw stabs the locked aim; from the brawl on, the other claw stabs the same aim
         * [Phase2ConstVals.PIN_FOLLOW_DELAY] later, so one move away from the aim dodges both.
         */
        private fun updatePin(phase2StateMachine: StateMachine<WilyPhase2State>, delta: Float) {
            val pinner = attackingClaw()
            val follower = otherClaw()
            if (!pinLaunched) {
                pinner?.chomping = false
                pinner?.pin(
                    target = aim,
                    floorY = aimFloorY,
                    speed = clawLungeSpeed(),
                    lashSpeed = clawLashSpeed()
                )
                requestToPlaySound(
                    source = SoundAsset.CAPSULE_CLAW_PIN_SOUND,
                    loop = false
                )
                pinLaunched = true
                pinFollowPending = healthStage.bothClawsAct
                pinFollowTimer.resetDuration(Phase2ConstVals.PIN_FOLLOW_DELAY)
                return
            }
            if (pinFollowPending) {
                pinFollowTimer.update(delta)
                if (pinFollowTimer.isFinished()) {
                    pinFollowPending = false
                    follower?.chomping = false
                    follower?.lunge(
                        target = aim,
                        speed = clawLungeSpeed()
                    )
                    requestToPlaySound(
                        source = SoundAsset.CAPSULE_CLAW_LUNGE_SOUND,
                        loop = false
                    )
                }
            }
            if (!pinFollowPending && pinner?.isIdle() == true) finishAttack(phase2StateMachine)
        }

        /**
         * Starts a dive at the hull's station: the claws stop chomping, sway, and each takes its grab spot, from Mega
         * Man's place now (`WilyCapsuleDiveGrab`); a claw with no clear spot hangs at rest. The slam height comes from
         * the ground under the hull, never above the hull.
         */
        private fun beginDive() {
            divePhase = DivePhase.REACH
            diveReturnY = hullMotion.anchor.y
            val hullX = hullMotion.anchor.x
            diveSlamY = minOf(
                WilyCapsuleWalkGait.floorTopAt(
                    x = hullX,
                    grounds = groundBlocks,
                    halfWidth = Phase2ConstVals.DIVE_SLAM_HALF_WIDTH
                ) + Phase2ConstVals.DIVE_SLAM_HULL_HEIGHT * ConstVals.PPM,
                hullMotion.anchor.y
            )
            val megamanX = targetPlayer.body.getCenter().x
            leftGrabX = WilyCapsuleDiveGrab.grabX(
                leftClaw = true,
                hullX = hullX,
                megamanX = megamanX,
                room = room
            )
            rightGrabX = WilyCapsuleDiveGrab.grabX(
                leftClaw = false,
                hullX = hullX,
                megamanX = megamanX,
                room = room
            )
            poseClawsAtRest(body.getCenter())
            if (leftGrabX.isNaN()) foldClawForDive(
                claw = leftTentacle,
                leftClaw = true
            )
            if (rightGrabX.isNaN()) foldClawForDive(
                claw = rightTentacle,
                leftClaw = false
            )
            leftTentacle?.chomping = false
            rightTentacle?.chomping = false
            requestToPlaySound(
                source = SoundAsset.CAPSULE_DIVE_SOUND,
                loop = false
            )
        }

        /**
         * The grab and slam: the claws reach to their grab spots and plant (each plant stamps, `updatePlantedFeet`),
         * grip, and pull the hull down from rest, faster each frame, into the slam; the hull holds (the punish window),
         * the claws let go, and the hull rises back to its station's height.
         */
        private fun updateDive(phase2StateMachine: StateMachine<WilyPhase2State>, delta: Float) {
            val anchor = hullMotion.anchor
            when (divePhase) {
                DivePhase.REACH -> {
                    val leftGrips = reachToGrab(
                        claw = leftTentacle!!,
                        grabX = leftGrabX
                    )
                    val rightGrips = reachToGrab(
                        claw = rightTentacle!!,
                        grabX = rightGrabX
                    )
                    if (leftGrips && rightGrips) {
                        divePhase = DivePhase.GRIP
                        diveGripTimer.reset()
                    }
                }

                DivePhase.GRIP -> {
                    diveGripTimer.update(delta)
                    if (diveGripTimer.isFinished()) {
                        divePhase = DivePhase.PULL
                        diveStartY = anchor.y
                        divePullTime = 0f
                        divePullDuration = (diveStartY - diveSlamY) / (Phase2ConstVals.DIVE_SPEED * ConstVals.PPM)
                    }
                }

                DivePhase.PULL -> {
                    divePullTime += delta
                    val ratio = if (divePullDuration <= 0f) 1f else minOf(1f, divePullTime / divePullDuration)
                    anchor.y = diveStartY - (diveStartY - diveSlamY) * ratio * ratio
                    if (ratio >= 1f) {
                        divePhase = DivePhase.HOLD
                        diveHoldTimer.reset()
                        slamGround()
                    }
                }

                DivePhase.HOLD -> {
                    diveHoldTimer.update(delta)
                    if (diveHoldTimer.isFinished()) {
                        divePhase = DivePhase.ASCEND
                        leftTentacle?.releaseHold()
                        rightTentacle?.releaseHold()
                    }
                }

                DivePhase.ASCEND -> {
                    anchor.y = minOf(diveReturnY, anchor.y + Phase2ConstVals.DIVE_ASCEND_SPEED * ConstVals.PPM * delta)
                    if (anchor.y >= diveReturnY) finishAttack(phase2StateMachine)
                }
            }
        }

        private fun foldClawForDive(claw: WilyCapsuleTentacle?, leftClaw: Boolean) {
            val pose = WilyCapsuleTells.tuckPose(
                leftClaw = leftClaw,
                out = GameObjectPools.fetch(Vector2::class)
            )
            pose.y = Phase2ConstVals.DIVE_FOLD_TIP_Y
            claw?.setIdlePose(pose.scl(ConstVals.PPM.toFloat()))
        }

        /**
         * Sends [claw] to plant at [grabX] once it is free (a claw that still returns from an attack plants once
         * idle). True when the claw grips: planted, or it has no grab spot ([grabX] is NaN) and does not grab.
         */
        private fun reachToGrab(claw: WilyCapsuleTentacle, grabX: Float): Boolean {
            if (grabX.isNaN()) return true
            if (!claw.holding && claw.isIdle()) plantFoot(
                claw = claw,
                x = grabX,
                speed = Phase2ConstVals.DIVE_REACH_SPEED
            )
            return claw.planted
        }

        private fun slamGround() {
            requestToPlaySound(
                source = SoundAsset.CAPSULE_CLAW_STICK_SOUND,
                loop = false
            )
            services.events.submitEvent(
                Event(
                    key = EventType.SHAKE_CAM,
                    properties = props(
                        ConstKeys.DURATION pairTo Phase2ConstVals.DIVE_SLAM_SHAKE_DURATION,
                        ConstKeys.INTERVAL pairTo Phase2ConstVals.DIVE_SLAM_SHAKE_INTERVAL,
                        ConstKeys.X pairTo 0f,
                        ConstKeys.Y pairTo Phase2ConstVals.DIVE_SLAM_SHAKE_Y * ConstVals.PPM
                    )
                )
            )
        }

        /**
         * The claws of a charge, for the hull's place now: open, they reach far out ahead of the hull on both sides of
         * its way; [clawsClosed], they meet at the aimed place, which can be under the hull's lowest target.
         */
        private fun poseJaws(clawsClosed: Boolean) {
            poseJaw(
                claw = leftTentacle,
                leftClaw = true,
                clawsClosed = clawsClosed
            )
            poseJaw(
                claw = rightTentacle,
                leftClaw = false,
                clawsClosed = clawsClosed
            )
        }

        private fun poseJaw(claw: WilyCapsuleTentacle?, leftClaw: Boolean, clawsClosed: Boolean) {
            val tile = ConstVals.PPM.toFloat()
            val tip = GameObjectPools.fetch(Vector2::class)
            if (clawsClosed) WilyCapsuleTells.closedJaw(
                leftClaw = leftClaw,
                directionX = chargeDirection.x,
                directionY = chargeDirection.y,
                out = tip
            ).scl(tile).add(aim)
            else WilyCapsuleTells.openJaw(
                leftClaw = leftClaw,
                directionX = chargeDirection.x,
                directionY = chargeDirection.y,
                out = tip
            ).scl(tile).add(hullMotion.anchor)
            val gap = Phase2ConstVals.CHARGE_JAW_ROOM_GAP * tile
            tip.x = tip.x.coerceIn(room.getX() + gap, room.getMaxX() - gap)
            tip.y = tip.y.coerceIn(room.getY() + gap, room.getMaxY() - gap)
            val side = if (leftClaw) -1f else 1f
            claw?.setIdlePose(
                tip.sub(hullMotion.anchor).sub(
                    side * Phase2ConstVals.TENTACLE_OFFSET_X * tile,
                    Phase2ConstVals.TENTACLE_OFFSET_Y * tile
                )
            )
        }

        private fun updateCharge(phase2StateMachine: StateMachine<WilyPhase2State>, delta: Float) {
            when (chargePhase) {
                ChargePhase.REACH -> {
                    chargeReachTimer.update(delta)
                    if (chargeReachTimer.isFinished()) chargePhase = ChargePhase.APPROACH
                }

                ChargePhase.APPROACH -> {
                    poseJaws(clawsClosed = false)
                    val speed = when {
                        services.gameState.hardMode -> Phase2ConstVals.CHARGE_SPEED_HARD
                        else -> Phase2ConstVals.CHARGE_SPEED
                    }
                    if (stepAnchorToward(
                        target = chargeTarget,
                        speed = speed,
                        delta = delta
                    )) {
                        chargePhase = ChargePhase.HOLD
                        poseJaws(clawsClosed = true)
                        chargeHoldTimer.reset()
                    }
                }

                ChargePhase.HOLD -> {
                    chargeHoldTimer.update(delta)
                    if (!chargeHoldTimer.isFinished()) return
                    chargePhase = ChargePhase.RETURN
                    leftTentacle?.chomping = false
                    rightTentacle?.chomping = false
                    poseClawsAtRest(returnAnchor)
                }

                ChargePhase.RETURN -> {
                    if (stepAnchorToward(
                        target = returnAnchor,
                        speed = Phase2ConstVals.CHARGE_RETURN_SPEED,
                        delta = delta
                    )) {
                        setClawDrift(true)
                        setClawsKeepOut(true)
                        finishAttack(phase2StateMachine)
                    }
                }
            }
        }

        /** A slingshot starts at the center station: the claws fold up, still, and the snaps and the fake are counted. */
        private fun beginSlingshot() {
            slingshotPhase = SlingshotPhase.GATHER
            slingshotTimer.resetDuration(Phase2ConstVals.SLINGSHOT_GATHER_DURATION)
            slingshotReturnY = hullMotion.anchor.y
            val hardMode = services.gameState.hardMode
            slingshotSnap = 0
            slingshotSnapCount =
                if (hardMode) Phase2ConstVals.SLINGSHOT_SNAPS_HARD else Phase2ConstVals.SLINGSHOT_SNAPS
            slingshotFakeSnap =
                if (hardMode) services.random.nextInt(
                    min = 1,
                    maxInclusive = slingshotSnapCount - 1
                ) else Phase2ConstVals.SLINGSHOT_NO_FAKE
            slingshotFaking = false
            slingshotShot = false
            slingshotWarned = false
            slingshotStabWarned = false
            slingshotStabOut = false
            setClawDrift(false)
            setClawsKeepOut(false)
            poseClawForSlingshot(
                claw = leftTentacle,
                leftClaw = true
            )
            poseClawForSlingshot(
                claw = rightTentacle,
                leftClaw = false
            )
        }

        private fun poseClawForSlingshot(claw: WilyCapsuleTentacle?, leftClaw: Boolean) {
            claw?.setIdlePose(
                WilyCapsuleTells.foldPose(
                    leftClaw = leftClaw,
                    out = GameObjectPools.fetch(Vector2::class)
                )
                    .scl(ConstVals.PPM.toFloat())
            )
        }

        private fun setClawsKeepOut(keepOut: Boolean) {
            leftTentacle?.keepsOut = keepOut
            rightTentacle?.keepsOut = keepOut
        }

        private fun slingshotClaw() = if (slingshot.leftClaw) leftTentacle else rightTentacle

        private fun slingshotFreeClaw() = if (slingshot.leftClaw) rightTentacle else leftTentacle

        /** The hard-mode bottom barrel is on: a ducking Mega Man fits under neither it nor its stub on the low crossing. */
        private fun hasBottomBarrel() = bottomBarrel != null

        /**
         * The slingshot ([WilyCapsuleSlingshot] picks the places): the hull folds its claws and drops to its start beside
         * the wall away from Mega Man, then snaps from side to side. In each snap a claw shoots out to a grab point on the
         * other side and plants, the hull strains straight back from it, holds for a moment, flies to it on the same line,
         * and bounces a little back while the claw lets go. A fake only strains; the other claw then plants at another
         * point for the snap. In each snap with no fake the free claw stabs the place where Mega Man was at the warning
         * ([aimSlingshotStab]). After the last snap the hull goes level to the room's center, so that it rises clear of a
         * Mega Man on a platform; with the bottom barrel on, it first rises straight up until he fits under that.
         */
        private fun updateSlingshot(phase2StateMachine: StateMachine<WilyPhase2State>, delta: Float) {
            val anchor = hullMotion.anchor
            val centerX = room.getX() + room.getWidth() / 2f
            val hardMode = services.gameState.hardMode
            if (slingshotStabOut) updateSlingshotStab()
            when (slingshotPhase) {
                SlingshotPhase.GATHER -> {
                    slingshotTimer.update(delta)
                    if (!slingshotTimer.isFinished()) return
                    slingshotPhase = SlingshotPhase.DESCEND
                    slingshot.startPoint(
                        megamanX = targetPlayer.body.getCenter().x,
                        room = room,
                        bottomBarrel = hasBottomBarrel(),
                        out = slingshotFrom
                    )
                }

                SlingshotPhase.DESCEND ->
                    if (stepAnchorToward(
                        target = slingshotFrom,
                        speed = Phase2ConstVals.SLINGSHOT_DESCEND_SPEED,
                        delta = delta
                    ))
                        slingshotPhase = SlingshotPhase.SHOOT

                SlingshotPhase.SHOOT -> if (!slingshotWarned) warnOfSlingshot(delta)
                else if (!slingshotShot) shootSlingshotClaw(delta)
                else if (slingshotClaw()?.planted == true) {
                    slingshotShot = false
                    slingshotWarned = false
                    slingshotFrom.set(anchor)
                    slingshotTimer.resetDuration(
                        if (hardMode) Phase2ConstVals.SLINGSHOT_STRAIN_DURATION_HARD
                        else Phase2ConstVals.SLINGSHOT_STRAIN_DURATION
                    )
                    slingshotPhase = SlingshotPhase.STRAIN
                }

                SlingshotPhase.STRAIN -> {
                    slingshotTimer.update(delta)
                    val left = 1f - slingshotTimer.getRatio()
                    anchor.set(slingshotFrom).lerp(slingshot.strain, 1f - left * left * left)
                    if (!slingshotTimer.isFinished()) {
                        val step = (slingshotTimer.time / Phase2ConstVals.SLINGSHOT_SHAKE_STEP).toInt()
                        val shake = GameObjectPools.fetch(Vector2::class).set(slingshot.stop).sub(slingshotFrom).nor()
                            .scl(ConstVals.GAME_PX_PER_NES_PX.toFloat())
                        if (step % 2 == 0) anchor.add(shake) else anchor.sub(shake)
                    } else if (slingshotFaking) slingshotPhase = SlingshotPhase.SHOOT
                    else {
                        slingshotPhase = SlingshotPhase.COIL
                        slingshotTimer.resetDuration(Phase2ConstVals.SLINGSHOT_COIL_DURATION)
                    }
                }

                SlingshotPhase.COIL -> {
                    slingshotTimer.update(delta)
                    if (!slingshotTimer.isFinished() || slingshotStabOut) return
                    slingshotPhase = SlingshotPhase.SNAP
                    slingshotTimer.resetDuration(
                        slingshot.snapDuration(
                            if (hardMode) Phase2ConstVals.SLINGSHOT_SNAP_SPEED_HARD
                            else Phase2ConstVals.SLINGSHOT_SNAP_SPEED
                        )
                    )
                    slingshotGhostCount = 0
                    slingshotGhostTime = 0f
                    requestToPlaySound(
                        source = SoundAsset.CAPSULE_SLINGSHOT_SNAP_SOUND,
                        loop = false
                    )
                }

                SlingshotPhase.SNAP -> {
                    slingshotTimer.update(delta)
                    trailSlingshotGhost(delta)
                    slingshot.snapPoint(
                        time = slingshotTimer.time,
                        duration = slingshotTimer.duration,
                        out = anchor
                    )
                    if (!slingshotTimer.isFinished()) return
                    slingshotClaw()?.releaseHold()
                    slingshotSnap++
                    slingshotPhase = SlingshotPhase.SETTLE
                    slingshotTimer.resetDuration(
                        if (hardMode) Phase2ConstVals.SLINGSHOT_SETTLE_DURATION_HARD
                        else Phase2ConstVals.SLINGSHOT_SETTLE_DURATION
                    )
                }

                SlingshotPhase.SETTLE -> {
                    slingshotTimer.update(delta)
                    val left = 1f - slingshotTimer.getRatio()
                    anchor.set(slingshot.stop).lerp(slingshot.rest, 1f - left * left * left)
                    if (slingshotTimer.isFinished()) slingshotPhase =
                        if (slingshotSnap < slingshotSnapCount) SlingshotPhase.SHOOT else SlingshotPhase.RECENTER
                }

                SlingshotPhase.RECENTER -> {
                    val duckY = room.getY() + WilyCapsuleSlingshotPoint.LEDGE.y * ConstVals.PPM
                    val goal = GameObjectPools.fetch(Vector2::class)
                    val rises = hasBottomBarrel() && anchor.y < duckY
                    if (rises) goal.set(anchor.x, duckY) else goal.set(centerX, anchor.y)
                    val reachedGoal = stepAnchorToward(
                        target = goal,
                        speed = Phase2ConstVals.SLINGSHOT_RECENTER_SPEED,
                        delta = delta
                    )
                    if (rises || !reachedGoal) return
                    slingshotPhase = SlingshotPhase.ASCEND
                    poseClawsAtRest(GameObjectPools.fetch(Vector2::class).set(centerX, slingshotReturnY))
                }

                SlingshotPhase.ASCEND -> {
                    val station = GameObjectPools.fetch(Vector2::class).set(centerX, slingshotReturnY)
                    if (!stepAnchorToward(
                        target = station,
                        speed = Phase2ConstVals.SLINGSHOT_ASCEND_SPEED,
                        delta = delta
                    )) return
                    setClawDrift(true)
                    setClawsKeepOut(true)
                    finishAttack(phase2StateMachine)
                }
            }
        }

        /** The warning signs show from the pick of a grab point until each claw is planted. */
        private fun updateSlingshotSign() {
            slingshotSign?.on = currentState() == WilyPhase2State.SLINGSHOT &&
                slingshotPhase == SlingshotPhase.SHOOT && slingshotWarned
            slingshotStabSign?.on = currentState() == WilyPhase2State.SLINGSHOT &&
                (slingshotStabWarned || (slingshotStabOut && !slingshotStabLifts && slingshotFreeClaw()?.planted != true))
        }

        /** True while the hull pulls away from the planted claw, or holds there before the snap, and nothing pauses it. */
        fun slingshotStrains() = currentState() == WilyPhase2State.SLINGSHOT && !gloating && !breakReacting() &&
            (slingshotPhase == SlingshotPhase.STRAIN || slingshotPhase == SlingshotPhase.COIL)

        /** Leaves a ghost where the hull is, once per ghost step; the oldest one goes. */
        private fun trailSlingshotGhost(delta: Float) {
            slingshotGhostTime += delta
            if (slingshotGhostTime < Phase2ConstVals.SLINGSHOT_GHOST_STEP) return
            slingshotGhostTime -= Phase2ConstVals.SLINGSHOT_GHOST_STEP
            for (i in slingshotGhosts.size - 1 downTo 1) slingshotGhosts[i].set(slingshotGhosts[i - 1])
            slingshotGhosts[0].set(hullMotion.anchor)
            slingshotGhostCount = minOf(slingshotGhostCount + 1, slingshotGhosts.size)
        }

        /** The hull center of ghost [index] (0 the newest) of the slingshot's snap; null while it does not show. */
        fun slingshotGhost(index: Int): Vector2? {
            if (currentState() != WilyPhase2State.SLINGSHOT || index >= slingshotGhostCount) return null
            val shown = slingshotPhase == SlingshotPhase.SNAP || (slingshotPhase == SlingshotPhase.SETTLE &&
                slingshotTimer.time < Phase2ConstVals.SLINGSHOT_GHOST_LINGER)
            return if (shown) slingshotGhosts[index] else null
        }

        /**
         * Picks the next grab point and puts the warning sign on it, with a ping; the claw then goes there, wherever
         * Mega Man is. The snap after a fake takes another point with the other claw. While no point fits Mega Man's
         * place, the hull waits, up to [Phase2ConstVals.SLINGSHOT_WAIT_MAX_TIME].
         */
        private fun warnOfSlingshot(delta: Float) {
            val fakes = slingshotSnap == slingshotFakeSnap
            val foundGrabPoint = slingshot.aim(
                hullCenter = hullMotion.anchor,
                megamanBounds = targetPlayer.body.getBounds(),
                room = room,
                bottomBarrel = hasBottomBarrel(),
                random = services.random,
                isFakeSnap = fakes,
                avoid = if (slingshotFaking) slingshot.point else null,
                hullWaits = slingshotWaitTime < Phase2ConstVals.SLINGSHOT_WAIT_MAX_TIME
            )
            slingshotWaitTime = if (foundGrabPoint) 0f else slingshotWaitTime + delta
            if (!foundGrabPoint) return
            if (fakes) slingshotFakeSnap = Phase2ConstVals.SLINGSHOT_NO_FAKE
            if (!fakes && !slingshotFaking) aimSlingshotStab()
            slingshotFaking = fakes
            slingshotWarned = true
            slingshotWarnTimer.resetDuration(
                if (services.gameState.hardMode) Phase2ConstVals.SLINGSHOT_WARN_DURATION_HARD
                else Phase2ConstVals.SLINGSHOT_WARN_DURATION
            )
            slingshotSign?.center?.set(slingshot.plant)
            requestToPlaySound(
                source = SoundAsset.CAPSULE_AIM_LOCK_SOUND,
                loop = false
            )
        }

        /**
         * Warns of a stab of the free claw at Mega Man's place now, moving or not: the ground under him, or the wall that
         * he hangs on. No stab when the hull leaves him no way out of it, and none with a fake or in the snap after it,
         * whose free claw is still across the room.
         */
        private fun aimSlingshotStab() {
            val megaman = targetPlayer.body.getBounds()
            val center = megaman.getCenter()
            val floorY = floorUnderMegaman()
            val leftWall = !megamanInRightHalf()
            slingshotStabOnWall = floorY == null && WilyCapsuleWalkGait.atWall(
                leftWall = leftWall,
                megaman = megaman,
                grounds = groundBlocks,
                room = room
            )
            if (!slingshot.stabLeavesWayOut(
                onWall = slingshotStabOnWall,
                bottomBarrel = hasBottomBarrel()
            )) return
            if (slingshotStabOnWall) {
                val gap = WilyCapsuleWalkGait.WALL_PLANT_SIDE_GAP * ConstVals.PPM
                slingshotStabTarget.set(if (leftWall) room.getX() + gap else room.getMaxX() - gap, center.y)
                slingshotStabDirection.set(if (leftWall) -1f else 1f, 0f)
            } else {
                val overPlatform = WilyCapsuleStations.overPlatform(
                    x = (center.x - room.getX()) / ConstVals.PPM,
                    feetY = (megaman.getY() - room.getY()) / ConstVals.PPM
                )
                val groundY = when {
                    floorY != null -> floorY
                    overPlatform -> room.getY() + WilyCapsuleStations.PLATFORM_TOP * ConstVals.PPM
                    else -> WilyCapsuleWalkGait.floorTopAt(
                        x = center.x,
                        grounds = groundBlocks,
                        halfWidth = WilyCapsuleWalkGait.MEGAMAN_HALF_WIDTH
                    )
                }
                slingshotStabTarget.set(center.x, groundY + WilyCapsuleWalkGait.PLANT_HEIGHT * ConstVals.PPM)
                slingshotStabDirection.set(0f, -1f)
            }
            slingshotStabWarned = true
            slingshotStabSign?.center?.set(slingshotStabTarget)
            slingshotFreeClaw()?.chomping = true
        }

        /** The free claw goes over in an arc and comes straight down on the warned place, so its arm passes overhead. */
        private fun launchSlingshotStab() {
            slingshotStabWarned = false
            val claw = slingshotFreeClaw()!!
            claw.chomping = false
            slingshotStabOut = true
            slingshotStabLifts = false
            val distance = claw.getTarget(GameObjectPools.fetch(Vector2::class))!!.dst(slingshotStabTarget) / ConstVals.PPM
            val speed = distance / Phase2ConstVals.SLINGSHOT_STAB_DURATION
            if (slingshotStabOnWall) claw.plantOnWall(
                target = slingshotStabTarget,
                direction = slingshotStabDirection,
                speed = speed
            ) else claw.plant(
                target = slingshotStabTarget,
                floorY = slingshotStabTarget.y - WilyCapsuleWalkGait.PLANT_HEIGHT * ConstVals.PPM,
                speed = speed
            )
        }

        /** The claw of a stab lifts off after its hold, then goes home; the hull holds until it has lifted. */
        private fun updateSlingshotStab() {
            val claw = slingshotFreeClaw()
            if (claw?.holding != true) {
                slingshotStabOut = false
                return
            }
            if (claw.planted && claw.floorContactTime >= Phase2ConstVals.SLINGSHOT_STAB_HOLD) {
                slingshotStabLifts = true
                val lift = GameObjectPools.fetch(Vector2::class).set(slingshotStabDirection)
                    .scl(-Phase2ConstVals.SLINGSHOT_STAB_LIFT * ConstVals.PPM).add(slingshotStabTarget)
                claw.reachAndHold(
                    target = lift,
                    speed = Phase2ConstVals.SLINGSHOT_STAB_LIFT_SPEED
                )
            }
            if (!slingshotStabLifts || !claw.holdReached) return
            claw.releaseHold()
            slingshotStabOut = false
        }

        /** Shoots the claw to the warned grab point, once it is home; a fake claw that still holds lets go then. */
        private fun shootSlingshotClaw(delta: Float) {
            slingshotWarnTimer.update(delta)
            if (!slingshotWarnTimer.isFinished()) return
            val fakeClaw = (if (slingshot.leftClaw) rightTentacle else leftTentacle)?.takeIf { it.holding }
            if (leftTentacle !== fakeClaw && leftTentacle?.isIdle() != true) return
            if (rightTentacle !== fakeClaw && rightTentacle?.isIdle() != true) return
            fakeClaw?.releaseHold()
            slingshotShot = true
            if (slingshotStabWarned) launchSlingshotStab()
            val claw = slingshotClaw()!!
            val distance = claw.getTarget(GameObjectPools.fetch(Vector2::class))!!.dst(slingshot.plant) / ConstVals.PPM
            claw.shootAndPlant(
                target = slingshot.plant,
                direction = slingshot.plantDirection,
                speed = distance / Phase2ConstVals.SLINGSHOT_SHOOT_DURATION
            )
            requestToPlaySound(
                source = SoundAsset.CAPSULE_CLAW_LUNGE_SOUND,
                loop = false
            )
        }

        private fun clampChargeTarget(out: Vector2): Vector2 {
            val buffer = Phase2ConstVals.CHARGE_TARGET_ROOM_BUFFER * ConstVals.PPM
            out.x = out.x.coerceIn(room.getX() + buffer, room.getMaxX() - buffer)
            val lowest = room.getY() + maxOf(buffer, Phase2ConstVals.CHARGE_MIN_TARGET_Y * ConstVals.PPM)
            out.y = out.y.coerceIn(lowest, room.getMaxY() - buffer)
            return out
        }

        private fun stepAnchorToward(target: Vector2, speed: Float, delta: Float): Boolean {
            val anchor = hullMotion.anchor
            val dx = target.x - anchor.x
            val dy = target.y - anchor.y
            val dist = kotlin.math.sqrt((dx * dx + dy * dy).toDouble()).toFloat()
            val step = speed * ConstVals.PPM * delta
            if (dist <= step) {
                anchor.set(target)
                return true
            }
            anchor.x += dx / dist * step
            anchor.y += dy / dist * step
            return false
        }

        private fun updateCannonOrbs(delta: Float) {
            updateOrbsOut(delta)
            if (orbsOut()) return
            if (!orbClockStopped()) runCannonClock(delta)
            if (cannonTimer.isFinished()) {
                cannonTimer.reset()
                chargingUp = false
                spawnCannonOrbs()
                if (volleyPhase == VolleyPhase.CHARGE) {
                    volleyPhase = VolleyPhase.NONE
                    dealAndHop()
                }
            }
        }

        private fun updateOrbsOut(delta: Float) {
            timeSinceVolley += delta
            leftOrbLaunchIn = orbLaunchIn(
                orb = leftOrb,
                last = leftOrbLaunchIn,
                delta = delta
            )
            rightOrbLaunchIn = orbLaunchIn(
                orb = rightOrb,
                last = rightOrbLaunchIn,
                delta = delta
            )
            bottomOrbLaunchIn = orbLaunchIn(
                orb = bottomOrb,
                last = bottomOrbLaunchIn,
                delta = delta
            )
            if (!leftOrb.waitsToLaunch()) leftOrb = null
            if (!rightOrb.waitsToLaunch()) rightOrb = null
            if (!bottomOrb.waitsToLaunch()) bottomOrb = null
        }

        private fun orbLaunchIn(orb: WilyCapsuleOrb?, last: Float, delta: Float) =
            if (orb.waitsToLaunch()) orb!!.timeToLaunch() else maxOf(0f, last - delta)

        /** True while an orb of the last volley waits to launch, or one shot down would not have launched yet. */
        private fun orbsOut() = leftOrb != null || rightOrb != null || bottomOrb != null ||
            leftOrbLaunchIn > 0f || rightOrbLaunchIn > 0f || bottomOrbLaunchIn > 0f

        private fun orbLaunchSpeed() =
            if (services.gameState.hardMode) Phase2ConstVals.CAPSULE_ORB_LAUNCH_SPEED_HARD
            else Phase2ConstVals.CAPSULE_ORB_LAUNCH_SPEED

        fun startBreakReaction() = breakReactionTimer.reset()

        fun endBreakReaction() = breakReactionTimer.setToEnd()

        fun breakReacting() = !breakReactionTimer.isFinished()

        fun breakReactionFace() = faceOfBarrelBreak(breakReactionTimer)

        /**
         * Runs the break reaction; true while it runs, and then the whole phase 2 update holds but the orbs that are
         * out, which fly on their own clock.
         */
        fun updateBreakReaction(delta: Float): Boolean {
            if (!breakReacting()) return false
            breakReactionTimer.update(delta)
            updateOrbsOut(delta)
            return true
        }

        /**
         * Runs the cannon clock up to [orbClockHold], and past it only in a volley hover's charge-up: the charge-up
         * art plays from there, the charge-up sound starts [WilyCapsuleCannons.CHARGE_UP_SOUND_DURATION] before the
         * end, and the volley flies out at the end, held just short of it while the volley hop still runs.
         */
        private fun runCannonClock(delta: Float) {
            if (volleyPhase != VolleyPhase.CHARGE) {
                cannonTimer.update(
                    minOf(delta * Phase2ConstVals.CANNON_CLOCK_RATE, maxOf(orbClockHold() - cannonTimer.time, 0f))
                )
                return
            }
            val fireTime = cannonTimer.duration - Phase2ConstVals.CANNON_CLOCK_EPSILON
            cannonTimer.update(if (hullMotion.hopping) minOf(delta, maxOf(fireTime - cannonTimer.time, 0f)) else delta)
            val chargeStart = cannonTimer.duration - WilyCapsuleCannons.CHARGE_UP_SOUND_DURATION
            if (chargingUp || cannonTimer.time < chargeStart - 2f * Phase2ConstVals.CANNON_CLOCK_EPSILON) return
            chargingUp = true
            // TODO: a gloat or a freeze in the charge-up stops the clock, so the sound ends before the launch (077j)
            requestToPlaySound(
                source = SoundAsset.CAPSULE_ORB_CHARGE_UP_SOUND,
                loop = false
            )
        }

        /**
         * Flies a volley out of the holes of the whole barrels ([WilyCapsuleOrbSpots.plan], and in hard mode
         * [WilyCapsuleOrbSpots.bottomPause] for the bottom barrel). Each orb flies to its pause point, then waits its
         * delay and launches at Mega Man by itself; the orbs that arrive first wait for the last one, so all launch
         * [Phase2ConstVals.ORB_PAUSE_DURATION] after the latest arrival.
         */
        private fun spawnCannonOrbs() {
            if (barrelBroken(-1) && barrelBroken(1) && barrelBroken(0)) return
            val center = body.getCenter()
            orbSpots.plan(
                center = center,
                room = room,
                out = volley
            )
            val firesBottom = !barrelBroken(0)
            if (firesBottom) {
                WilyCapsuleHitShapes.bottomMouth(
                    frameAboveBody = SHIP_DRAW_ABOVE_BODY * ConstVals.PPM,
                    out = bottomHole
                ).add(center)
                orbSpots.bottomPause(
                    mouth = bottomHole,
                    distance = Phase2ConstVals.BOTTOM_ORB_FLYOUT * ConstVals.PPM,
                    out = bottomPause
                )
                val bottomFlight = orbFlyOutTime(
                    from = bottomHole,
                    to = bottomPause
                )
                var lastArrival = bottomFlight
                for (side in 0..1) if (!barrelBroken(if (side == 0) -1 else 1))
                    lastArrival = maxOf(lastArrival, orbFlyOutTime(
                        from = volley.holes[side],
                        to = volley.pauses[side]
                    ))
                for (side in 0..1) volley.delays[side] = Phase2ConstVals.ORB_PAUSE_DURATION + lastArrival -
                    orbFlyOutTime(
                        from = volley.holes[side],
                        to = volley.pauses[side]
                    )
                bottomOrb = spawnCapsuleOrb(
                    position = bottomHole,
                    target = bottomPause,
                    delay = Phase2ConstVals.ORB_PAUSE_DURATION + lastArrival - bottomFlight,
                    launchSpeed = orbLaunchSpeed(),
                    steersAroundPlatforms = true
                )
                bottomOrbLaunchIn = Phase2ConstVals.ORB_PAUSE_DURATION + lastArrival
            }
            if (!barrelBroken(-1)) leftOrb = spawnCapsuleOrb(
                position = volley.holes[0],
                target = volley.pauses[0],
                delay = volley.delays[0],
                launchSpeed = orbLaunchSpeed(),
                steersAroundPlatforms = true
            )
            if (!barrelBroken(1)) rightOrb = spawnCapsuleOrb(
                position = volley.holes[1],
                target = volley.pauses[1],
                delay = volley.delays[1],
                launchSpeed = orbLaunchSpeed(),
                steersAroundPlatforms = true
            )
            leftOrbLaunchIn =
                if (leftOrb != null) orbFlyOutTime(
                    from = volley.holes[0],
                    to = volley.pauses[0]
                ) + volley.delays[0] else 0f
            rightOrbLaunchIn =
                if (rightOrb != null) orbFlyOutTime(
                    from = volley.holes[1],
                    to = volley.pauses[1]
                ) + volley.delays[1] else 0f

            timeSinceVolley = 0f
            requestToPlaySound(
                source = SoundAsset.CAPSULE_ORB_LAUNCH_SOUND,
                loop = false
            )
        }

        /** Reads the orb spots and the ground boxes the orbs can hit ([WilyCapsuleOrbSpots.load]). */
        fun loadOrbSpots(spawnProps: Properties) = orbSpots.load(
            spawnProps = spawnProps,
            groundBoxes = groundBlocks
        )

        /** Spawns the side barrels, and in hard mode the bottom barrel, whole; barrels left from a spawn go first. */
        fun spawnBarrels() {
            removeBarrels()
            leftBarrel = spawnBarrel(WilyCapsuleBarrelMount.LEFT)
            rightBarrel = spawnBarrel(WilyCapsuleBarrelMount.RIGHT)
            if (services.gameState.hardMode) bottomBarrel = spawnBarrel(WilyCapsuleBarrelMount.BOTTOM)
        }

        private fun spawnBarrel(mount: WilyCapsuleBarrelMount): WilyCapsuleBarrel {
            val barrel = MegaEntityFactory.fetch(WilyCapsuleBarrel::class)!!
            barrel.spawn(
                props(
                    ConstKeys.OWNER pairTo this@WilyFinalBoss,
                    ConstKeys.POSITION pairTo mount
                )
            )
            return barrel
        }

        /**
         * False in a volley hover, until the launch muzzle ends (the spot was picked for the barrels that were whole),
         * and in the attacks and the collapse, where the hull flies or hangs low: Mega Man reads their gaps from the
         * barrels that he saw at the start. A lunge and a pin keep the hull at its station.
         */
        fun barrelsMayRespawn() = volleyPhase == VolleyPhase.NONE &&
            timeSinceVolley >= WilyCapsuleCannons.LAUNCH_MUZZLE_DURATION &&
            when (currentState()) {
                WilyPhase2State.HOVER, WilyPhase2State.REST, WilyPhase2State.FRENZY_ROAR, WilyPhase2State.PREPARE,
                WilyPhase2State.LUNGE, WilyPhase2State.PIN -> true

                else -> false
            }

        /**
         * The stand-up's blink: each broken barrel shows its new one [time] seconds into the blink
         * ([WilyCapsuleBarrel.mendBlink]).
         */
        fun blinkBarrelsIn(time: Float) {
            leftBarrel?.mendBlink(time)
            rightBarrel?.mendBlink(time)
            bottomBarrel?.mendBlink(time)
        }

        /**
         * The end of the stand-up's blink: the damage of phase 2 is gone ([WilyCapsuleBarrel.completeMend]).
         * Returns true when a barrel had some, so that the caller plays the complete sound once.
         */
        fun mendBarrels(): Boolean {
            val mended = leftBarrel?.needsMending() == true || rightBarrel?.needsMending() == true ||
                bottomBarrel?.needsMending() == true
            leftBarrel?.completeMend()
            rightBarrel?.completeMend()
            bottomBarrel?.completeMend()
            return mended
        }

        /** The barrels of the defeated mech blow off its skull, whole or broken. */
        fun blowBarrelsOff() {
            leftBarrel?.blowOff()
            rightBarrel?.blowOff()
            bottomBarrel?.blowOff()
        }

        /** A level reset, a respawn or the boss's end: the barrels go, whole or broken; the stand-up mends them. */
        fun removeBarrels() {
            leftBarrel?.destroy()
            leftBarrel = null
            rightBarrel?.destroy()
            rightBarrel = null
            bottomBarrel?.destroy()
            bottomBarrel = null
        }

        /**
         * True when the barrel on [side] (-1 left, 1 right, 0 the hard-mode bottom barrel) is gone or broken, until the
         * new one is complete ([WilyCapsuleBarrel]): its hole fires no orb, in phases 2 and 3.
         */
        fun barrelBroken(side: Int): Boolean {
            val barrel = when {
                side < 0 -> leftBarrel
                side > 0 -> rightBarrel
                else -> bottomBarrel
            }
            return barrel == null || barrel.broken
        }

        /** The jets burst while the hull speeds up into a hop ([WilyCapsuleHullMotion.hopAccelerating]). */
        fun jetsBurst() = hullMotion.hopAccelerating

        /** The phase ends: the orbs that have not launched pop where they are; launched orbs fly on. */
        fun popUnlaunchedOrbs() {
            if (leftOrb.waitsToLaunch()) leftOrb!!.pop()
            if (rightOrb.waitsToLaunch()) rightOrb!!.pop()
            if (bottomOrb.waitsToLaunch()) bottomOrb!!.pop()
            leftOrb = null
            rightOrb = null
            bottomOrb = null
            leftOrbLaunchIn = 0f
            rightOrbLaunchIn = 0f
            bottomOrbLaunchIn = 0f
            breakReactionTimer.setToEnd()
        }

        /** The phase ends: the arms go in [reset], and their parts burst one after another in the stand-up. */
        fun breakArmsApart() {
            val breakup = MegaEntityFactory.fetch(WilyCapsuleArmBreakup::class)!!
            leftTentacle?.handPartsTo(breakup)
            rightTentacle?.handPartsTo(breakup)
            breakup.spawn(props())
            armBreakup = breakup
        }

        /** The parts that have not burst yet follow the hull, which has moved from [from] since the phase ended. */
        fun moveArmBreakup(from: Vector2) {
            armBreakup?.hullOffset?.set(body.getCenter())?.sub(from)
        }

        /** A level reset, a respawn or the boss's end: what is left of the arms goes at once. */
        fun removeArmBreakup() {
            armBreakup?.let { if (it.existenceState.liveAfterUpdate) it.destroy() }
            armBreakup = null
        }

        /** The arms go with no effect; at the end of the phase, [breakArmsApart] runs first. */
        override fun reset() {
            GameLogger.debug(TAG, "Phase2Handler: reset()")

            leftTentacle?.destroy()
            leftTentacle = null

            rightTentacle?.destroy()
            rightTentacle = null

            slingshotSign?.destroy()
            slingshotSign = null
            slingshotStabSign?.destroy()
            slingshotStabSign = null

            leftOrb?.destroy()
            rightOrb?.destroy()
            bottomOrb?.destroy()
            resetCycle()
        }
    }

    private object Phase3ConstVals {
        /** The head counts as docked within this many art px of its dock: the shake of the sortie moves it by 2. */
        const val DOCKED_REACH = 4f

        /**
         * The most shots of an electric card in hard mode: two pillars and two volleys, so that the card never has a
         * third pillar and ends on a volley (owner, 2026-12-25).
         */
        const val ELECTRIC_SHOTS_HARD_MAX = 4

        /** A destroyed fist's replacement enters at the first idle after this many seconds. */
        const val FIST_REPLACE_DELAY = 6f

        /** In the slam + punch card, the punch starts this long after the slam. */
        const val SLAM_PUNCH_DELAY = 0.5f

        /**
         * In the double punch, the overhead punch starts this long after the low one: it has left its rest place before
         * the low fist arrives under it, and flies off as that one sticks, so the two red fists do not meet in the room.
         */
        const val DOUBLE_PUNCH_DELAY = 0.65f

        /**
         * A fist this near to its home, in seconds, is on its own side of the room, clear of the other fist's
         * way.
         */
        const val NEAR_HOME_DUR = 0.7f

        /**
         * The other fist and the next card can start once a fist is this near to its home, in seconds. A free fist
         * first draws back over its way for 0.25 s, and leaves its place only when that one is on its own side. The
         * head opens 0.94 s after a tell starts, and a ram reaches the other side after 2.2 s: the fist is out of the
         * way by then.
         */
        const val CROSSING_DONE_DUR = 0.95f

        /**
         * A mouth card can end once each lobbed orb bursts within this many seconds: a fist takes at least 0.85 s back
         * to its wall.
         */
        const val MOUTH_CARD_BURST_LEAD = 0.8f

        /**
         * As [MOUTH_CARD_BURST_LEAD], for the orb of a taunt: the next card strikes 1.9 s after the taunt at the
         * earliest, or 1.8 s in hard mode.
         */
        const val TAUNT_CARD_BURST_LEAD = 1.6f

        /**
         * The art px between Mega Man and the launch place of the only fist within which a ram becomes a slam:
         * closer, the fist would line up on top of him.
         */
        const val RAM_MIN_PLAYER_DISTANCE = 44f

        /**
         * The barrel orbs pause this many tiles left and right of the head: art x 64 and 192, clear of the walls that
         * Mega Man climbs to shoot at it.
         */
        const val ORB_PAUSE_OFFSET_X = 4f
        const val CANNON_BOTTOM_OFFSET_Y = 2f
        const val ORB_FLYOUT_BOTTOM_Y = -4f

        /** Where the mouth orbs come out, in art px: between Dr. Wily's enclosure and the dropped plate. */
        const val MOUTH_X = 128f
        const val MOUTH_Y = 98f

        /** Seconds the mouth prints one cube, and from one print to the next: the last ends before a cube flies. */
        const val CUBE_PRINT_DUR = 0.6f
        const val CUBE_PRINT_DUR_HARD = 0.4f
        const val CUBE_PRINT_INTERVAL = 0.25f
        const val CUBE_PRINT_INTERVAL_HARD = 0.15f

        /** Seconds the first cube hangs before it aims, and from one cube's aim to the next. */
        const val CUBE_HOLD_DUR = 0.5f
        const val CUBE_INTERVAL = 0.55f
        const val CUBE_INTERVAL_HARD = 0.4f

        /** Tiles per second. */
        const val CUBE_SPEED = 11.8f
        const val CUBE_SPEED_HARD = 14.6f

        /** Behind a slam: the first cube aims this long after the fist's launch, when it has landed. */
        const val SLAM_CUBES = 2
        const val SLAM_CUBES_HARD = 3
        const val SLAM_CUBES_DELAY = 0.6f

        /**
         * A new damage level: harmless blasts over the head and the mech's shoulders (x and y in art px), one after
         * another. They stay high over a jump from the floor, so that they do not look like an attack.
         */
        val DAMAGE_BLASTS = floatArrayOf(176f, 40f, 80f, 44f, 120f, 28f)
        const val DAMAGE_BLAST_INTERVAL = 0.12f

        /** The defeat: from one fist's explosion to the next. */
        const val DEFEAT_FIST_INTERVAL = 0.15f

        /**
         * The scraps that fly off the head as it hits the floor, off each rupture of the mech, and off each side of the
         * nova, [NOVA_JUNK_X] art px from its center.
         */
        const val HEAD_LANDING_JUNK = 6
        const val RUPTURE_JUNK = 2
        const val NOVA_JUNK = 4
        const val NOVA_JUNK_X = 44f

        /**
         * The shake of the nova, on both axes: art px of each step, [NOVA_SHAKE_STEP_DUR] long and [NOVA_SHAKE_STEP_GAP]
         * after the one before. It is the heaviest of the fight: a fist's explosion has 4, then 2. A shake that starts
         * while another one runs is lost, so no beat of the defeat shakes just before it.
         */
        val NOVA_SHAKE_STEPS = floatArrayOf(7f, 5f, 3f)
        const val NOVA_SHAKE_STEP_DUR = 0.08f
        const val NOVA_SHAKE_STEP_GAP = 0.1f
    }

    private inner class Phase3Handler : PhaseHandler {

        val jawPlate = WilyMechJawPlate()

        /** The shield boxes of the jaw plate, which move with it ([placePlateFixtures]). */
        private val plateShields = Array<IFixture>()

        /** The box that takes damage on the head: the enclosure, or its part over the mouth barrel in the cube print. */
        private lateinit var headDamageable: Fixture

        /** The mouth barrel bounces shots only in the cube print, where it covers the head's lower part. */
        private lateinit var mouthBarrelShield: Fixture

        /** The contact damagers of the drawn jaw plate, one per shield box; the cap's one stays off. */
        private val plateDamagers = Array<IFixture>()

        /** Shields over the enclosure and the skirt: on in the stand-up until the jaw plate shuts over Dr. Wily. */
        private val uncoveredCapsuleShields = Array<IFixture>()

        /** Those of [uncoveredCapsuleShields] that are under the damageable box: on in the fight too. */
        private val chinShields = Array<IFixture>()

        /** [WilyMechHeadFlame.MAX_BOXES] damagers for the left flame of the flying head, then those for the right one. */
        private val headFlameDamagers = Array<IFixture>()

        private val idleTimer = Timer()
        private val attackPattern = WilyMechAttackPattern()

        /** The damage art level (0 clean, 1, 2): it changes at the hit that starts a stage's health. */
        var damageLevel = 0
            private set

        /** Seconds of phase 3 that ran, frozen time not counted: the clock of the seam sparks. */
        var clock = 0f
            private set

        private var leftFist: WilyMechFist? = null
        private var rightFist: WilyMechFist? = null
        private val leftFistReplaceTimer = Timer(Phase3ConstVals.FIST_REPLACE_DELAY)
        private val rightFistReplaceTimer = Timer(Phase3ConstVals.FIST_REPLACE_DELAY)

        /** The side of the next chained punch: it alternates. */
        private var nextPunchSide = WilyMechSide.LEFT

        /**
         * The card dealt at the end of the attack tell, for the fists as they are then; [cardStarted] is false when no
         * fist could start it, and the round keeps it next.
         */
        private var card = WilyMechCard.PUNCH
        private var cardStarted = false

        private var punchFist: WilyMechFist? = null
        private var farFist: WilyMechFist? = null
        private var punchStarted = false
        private var headCardStarted = false

        /** True when the head card of the chained punch is the sortie (stage 3), not the plate. */
        private var punchChainsSortie = false

        /** Seconds into the sortie ([WilyMechSortie]), or -1 while the plate drops before it. */
        private var sortieClock = -1f

        /** The half of the room that the head flies in: the one that the punching fist has left. */
        private var sortieFliesLeft = true

        /** True from the start of a taunt inside a ram or a punch card until that card ends ([updateChainedTaunt]). */
        private var tauntChained = false
        private var megamanWasDamaged = false

        /** True from a taunt's opening of the plate until the plate opens for something else. */
        private var plateTaunts = false

        /** The taunts of this phase: each few of them comes with an orb ([WilyMechHealthStage.tauntOrbInterval]). */
        private var tauntsOpened = 0

        /** Seconds since the defeat, or -1 before it. */
        private var defeatClock = -1f
        private var fistsExploded = 0

        /** Seconds since the last hit caught the head in its sortie, or -1 for a docked head. */
        private var headFallClock = -1f
        private val headFallStart = Vector2()
        private val headLanding = Vector2()
        private var headFallsOverPlate = false
        private var defeatDebris: WilyShipDebris? = null

        private var mechDestruction: WilyMechDestruction? = null
        private var skullDelay = 0f
        private var rupturesPlayed = 0
        private var beatsPlayedUntil = 0f

        /** Runs after the fist's own `preProcess`, which turns the fixtures on while the fist glows. */
        private val turnOffFixtures: (Body) -> Unit = { fistBody ->
            fistBody.forEachFixture { fixture -> fixture.setActive(false) }
        }

        /** The part that warns now ([WilyMechPartTell]), and for how long it has. */
        private var tellPart: WilyMechTellPart? = null
        private var partTellTime = 0f
        private var toldCard: WilyMechCard? = null
        private var toldFist: WilyMechSide? = null
        private var slamCubesOrdered = false

        /** Seconds until the next blast of a new damage level, and how many are still to come ([showDamageLevel]). */
        private var damageBlastClock = 0f
        private var damageBlastsLeft = 0

        private var slamFist: WilyMechFist? = null
        private var palmFist: WilyMechFist? = null
        private var slamCubesClock = 0f

        /** [PlateVolleyPhase.NONE] but in the plate card, from its start until its plate opens. */
        private var plateVolley = PlateVolleyPhase.NONE

        /** Seconds into the charge-up of the cannons. */
        private var volleyChargeClock = 0f

        private var leftOrb: WilyCapsuleOrb? = null
        private var rightOrb: WilyCapsuleOrb? = null
        private var bottomOrb: WilyCapsuleOrb? = null

        /** The time since the volley flew out: the launch muzzle plays at its start. */
        var timeSinceVolley = WilyCapsuleCannons.LAUNCH_MUZZLE_DURATION
            private set

        /**
         * The face of a barrel break, as in phase 2 (scared, then angry) but only the face: nothing else of phase 3
         * waits for it.
         */
        private val breakFaceTimer = Timer(Phase2ConstVals.BREAK_REACTION_DURATION).setToEnd()

        private var ramFist: WilyMechFist? = null
        private var ramsLeft = 0
        private var nextRamKind = WilyMechRamKind.LEVEL

        private val cubes = Array<WilyMechCube>()
        private val cubePlaces = Array<Vector2>()
        val cubePrinter = WilyMechCubePrinter()

        /** The card that would be dealt now, in the attack tell: the mouth shows a cube card before it is dealt. */
        private var expectedCard: WilyMechCard? = null
        private var cubeFormation = 0

        /** The mouth orbs run on their own card, and in the plate card while every barrel is broken. */
        private val mouthOrbs = WilyMechMouthOrbs(
            fire = { angle, aimed ->
                spawnMouthOrb(
                    angle = angle,
                    aimed = aimed
                )
            },
            lob = { shot, fromLeft ->
                lobMouthOrbs(
                    shot = shot,
                    fromLeft = fromLeft
                )
            },
            lobAtWalls = { lobMouthOrbsAtWalls() },
            shootElectricOrb = { orbIndex -> spawnElectricOrb(orbIndex) }
        )
        private var mouthCards = 0

        /** The barrel that the mouth orbs and the light of the cube printer leave from; it only draws. */
        val mouthBarrel = WilyMechMouthBarrel()

        private val startDealtCard: (WilyMechCard) -> Boolean = {
            card = it
            startCard()
        }

        /** Starts nothing, so [WilyMechAttackPattern.deal] only names the card and the round stays. */
        private val expectCard: (WilyMechCard) -> Boolean = {
            expectedCard = it
            false
        }

        fun startBreakFace() = breakFaceTimer.reset()

        /** Runs in the stand-up too, so that a break there does not leave its face for the fight. */
        fun updateBreakFace(delta: Float) = breakFaceTimer.update(delta)

        fun breakFacing() = !breakFaceTimer.isFinished()

        fun breakFace() = faceOfBarrelBreak(breakFaceTimer)

        private fun orbLaunchSpeed() =
            if (services.gameState.hardMode) Phase2ConstVals.ORB_LAUNCH_SPEED_HARD else Phase2ConstVals.ORB_LAUNCH_SPEED

        fun buildStateMachine() = EnumStateMachineBuilder
            .create<WilyPhase3State>()
            .initialState(WilyPhase3State.IDLE)
            .transition(WilyPhase3State.IDLE, WilyPhase3State.ATTACK_TELL) { true }
            .transition(WilyPhase3State.ATTACK_TELL, WilyPhase3State.IDLE) { !cardStarted }
            .transition(WilyPhase3State.ATTACK_TELL, WilyPhase3State.SLAM) { card == WilyMechCard.SLAM }
            .transition(WilyPhase3State.ATTACK_TELL, WilyPhase3State.SLAM_PUNCH) { card == WilyMechCard.SLAM_PUNCH }
            .transition(WilyPhase3State.ATTACK_TELL, WilyPhase3State.DOUBLE_PUNCH) {
                card == WilyMechCard.DOUBLE_PUNCH
            }
            .transition(WilyPhase3State.ATTACK_TELL, WilyPhase3State.RAM) {
                card == WilyMechCard.PUNCH || card == WilyMechCard.DIVE_PUNCH
            }
            .transition(WilyPhase3State.ATTACK_TELL, WilyPhase3State.CUBES) { card == WilyMechCard.CUBES }
            .transition(WilyPhase3State.ATTACK_TELL, WilyPhase3State.CUBES_SLAM) { card == WilyMechCard.CUBES_SLAM }
            .transition(WilyPhase3State.ATTACK_TELL, WilyPhase3State.MOUTH_ORBS) {
                card == WilyMechCard.MOUTH_ORBS || card == WilyMechCard.ELECTRIC_ORBS
            }
            .transition(WilyPhase3State.ATTACK_TELL, WilyPhase3State.PALM_EYE) { card == WilyMechCard.PALM_EYE }
            .transition(WilyPhase3State.ATTACK_TELL, WilyPhase3State.TAUNT) { card == WilyMechCard.TAUNT }
            .transition(WilyPhase3State.ATTACK_TELL, WilyPhase3State.PUNCH) { true }
            .transition(WilyPhase3State.PUNCH, WilyPhase3State.IDLE) { true }
            .transition(WilyPhase3State.RAM, WilyPhase3State.IDLE) { true }
            .transition(WilyPhase3State.CUBES, WilyPhase3State.IDLE) { true }
            .transition(WilyPhase3State.CUBES_SLAM, WilyPhase3State.IDLE) { true }
            .transition(WilyPhase3State.MOUTH_ORBS, WilyPhase3State.IDLE) { true }
            .transition(WilyPhase3State.PALM_EYE, WilyPhase3State.IDLE) { true }
            .transition(WilyPhase3State.TAUNT, WilyPhase3State.IDLE) { true }
            .transition(WilyPhase3State.SLAM, WilyPhase3State.IDLE) { true }
            .transition(WilyPhase3State.SLAM_PUNCH, WilyPhase3State.IDLE) { true }
            .transition(WilyPhase3State.DOUBLE_PUNCH, WilyPhase3State.IDLE) { true }
            .onChangeState(this::onChangeState)
            .build()

        /**
         * A stage changes only at an idle start, never inside a card; its damage art comes earlier, at the hit
         * ([showDamageLevel]). [init] does not read the health: the phase's health is 0 there, until the phase start
         * refills it.
         */
        private fun onChangeState(current: WilyPhase3State, previous: WilyPhase3State) {
            GameLogger.debug(TAG, "Phase3Handler: onChangeState(): current=$current, previous=$previous")
            when (current) {
                WilyPhase3State.IDLE -> {
                    attackPattern.startStage(WilyMechHealthStage.of(getCurrentHealth()))
                    resetIdleTimer()
                }

                WilyPhase3State.ATTACK_TELL -> {
                    clearPartTell()
                    toldCard = null
                    toldFist = null
                }

                else -> {}
            }
        }

        private fun resetIdleTimer() = idleTimer.resetDuration(
            if (services.gameState.hardMode) attackPattern.stage.idleDurationHard else attackPattern.stage.idleDuration
        )

        /** True while the fist of [side] shows its bright frame in the tell of its punch. */
        fun fistTellBlinks(side: WilyMechSide) = currentPhase == WilyFinalBossPhase.PHASE_3 && !defeated &&
            tellPart == side.tellPart() && WilyMechPartTell.blinks(partTellTime)

        /** How far along the floor the red wave runs that comes down the wall which [fist] hits ([WilyMechFistWaveCourse]). */
        fun fistWaveFloorReach(fist: WilyMechFist) = when (card) {
            WilyMechCard.SLAM_PUNCH -> WilyMechFistWaveCourse.FLOOR_REACH_BESIDE_SLAM
            WilyMechCard.DOUBLE_PUNCH ->
                if (fist === punchFist) WilyMechFistWaveCourse.FLOOR_REACH_BEFORE_SECOND_PUNCH
                else WilyMechFistWaveCourse.FLOOR_REACH_SHORT_OF_FAR_FIST

            WilyMechCard.PUNCH_SORTIE -> WilyMechFistWaveCourse.FLOOR_REACH_SHORT_OF_FAR_FIST
            else -> WilyMechFistWaveCourse.FLOOR_REACH
        }

        private fun WilyMechSide.tellPart() =
            if (this == WilyMechSide.LEFT) WilyMechTellPart.LEFT_FIST else WilyMechTellPart.RIGHT_FIST

        private fun clearPartTell() {
            tellPart = null
            partTellTime = 0f
        }

        /** Runs the tell of [part]; another part starts it anew. Returns true once it has run for [duration] seconds. */
        private fun updatePartTell(
            part: WilyMechTellPart?,
            delta: Float,
            duration: Float = WilyMechPartTell.DUR
        ): Boolean {
            if (part != tellPart) {
                tellPart = part
                partTellTime = 0f
            }
            partTellTime += delta
            return partTellTime >= duration
        }

        /**
         * After a hit: at the health of a new stage the damage art changes at once, under blasts and a shake, so that
         * the new level does not pop in.
         */
        fun showDamageLevel() {
            val level = WilyMechHealthStage.of(getCurrentHealth()).damageLevel
            if (level <= damageLevel) return
            damageLevel = level
            damageBlastsLeft = Phase3ConstVals.DAMAGE_BLASTS.size / 2
            damageBlastClock = 0f
            shakeVertically()
        }

        /** Runs in a freeze too, so that the blasts stay with the hit. */
        fun updateDamageBlasts(delta: Float) {
            if (damageBlastsLeft == 0) return
            damageBlastClock -= delta
            if (damageBlastClock > 0f) return
            damageBlastClock += Phase3ConstVals.DAMAGE_BLAST_INTERVAL
            val blasts = Phase3ConstVals.DAMAGE_BLASTS
            val index = blasts.size - 2 * damageBlastsLeft
            damageBlastsLeft--
            val explosion = MegaEntityFactory.fetch(Explosion::class)!!
            explosion.spawn(
                props(
                    ConstKeys.POSITION pairTo WilyMechFistMotion.toGame(
                        room = room,
                        artX = blasts[index],
                        artY = blasts[index + 1],
                        out = GameObjectPools.fetch(Vector2::class)
                    ),
                    ConstKeys.DAMAGER pairTo false
                )
            )
            requestToPlaySound(
                source = SoundAsset.WILY_MECH_DAMAGE_SOUND,
                loop = false
            )
        }

        /** The plate moves on; it clonks as it drops to its stop and bites as it shuts. */
        fun updateJawPlate(delta: Float) {
            val plateHung = jawPlate.frame >= WilyMechJawPlate.FIRST_OPEN_TO_SHOTS_FRAME
            val plateShut = jawPlate.phase == WilyMechJawPlatePhase.CLOSED
            jawPlate.update(delta)
            val plateDrops = !plateHung && jawPlate.frame >= WilyMechJawPlate.FIRST_OPEN_TO_SHOTS_FRAME
            val plateShuts = !plateShut && jawPlate.phase == WilyMechJawPlatePhase.CLOSED
            if (plateDrops) requestToPlaySound(
                source = SoundAsset.WILY_JAW_OPEN_SOUND,
                loop = false
            )
            if (plateShuts) requestToPlaySound(
                source = SoundAsset.WILY_JAW_SHUT_SOUND,
                loop = false
            )
        }

        /**
         * Only while the plate is closed and not parted for the cubes, and no volley charges or waits to launch: a side
         * that is open when the head window starts stays open until its end, and no hole joins a volley that charges.
         */
        fun barrelsMayRespawn() = jawPlate.phase == WilyMechJawPlatePhase.CLOSED && !jawPlate.openForPrint &&
            plateVolley == PlateVolleyPhase.NONE

        private fun firesFromBarrel() = !phase2Handler.barrelBroken(-1) || !phase2Handler.barrelBroken(1) ||
            !phase2Handler.barrelBroken(0)

        /**
         * The plate card: the barrels charge up and fire under the shut plate, and the plate opens for its window as the
         * orbs launch ([updatePlateCard]). The open plate covers the bottom barrel, and the orbs draw over the plate, so
         * an orb that left its hole then would pass through the plate (owner, 2026-12-25).
         */
        private fun startPlateCard() {
            if (!firesFromBarrel()) {
                openPlateForFan()
                return
            }
            plateVolley = PlateVolleyPhase.CHARGE
            volleyChargeClock = 0f
            requestToPlaySound(
                source = SoundAsset.CAPSULE_ORB_CHARGE_UP_SOUND,
                loop = false
            )
        }

        /** With every barrel broken, the plate card opens the plate at once, and the fan of the mouth comes. */
        private fun openPlateForFan() {
            plateVolley = PlateVolleyPhase.NONE
            openPlateForMouthOrbs(WilyMechMouthPattern.AIMED_FAN)
            requestToPlaySound(
                source = SoundAsset.WILY_MOUTH_WARM_UP_SOUND,
                loop = false
            )
        }

        override fun init(vararg params: Any) {
            GameLogger.debug(TAG, "Phase3Handler: init()")
            jawPlate.reset()
            nextPunchSide = WilyMechSide.LEFT
            attackPattern.reset()
            plateTaunts = false
            tauntsOpened = 0
            damageLevel = attackPattern.stage.damageLevel
            clock = 0f
            defeatClock = -1f
            megamanWasDamaged = false
            cardStarted = false
            clearPunchCard()
            clearAirAttacks()
            mouthBarrel.reset()
            leftFistReplaceTimer.reset()
            rightFistReplaceTimer.reset()
            resetIdleTimer()
        }

        /** The fists of the whole fight, from the start of the stand-up: [placeStandUpFists] raises them. */
        fun spawnStandUpFists() {
            leftFist = spawnFist(
                side = WilyMechSide.LEFT,
                enters = false
            )
            rightFist = spawnFist(
                side = WilyMechSide.RIGHT,
                enters = false
            )
        }

        /** Puts both fists where the stand-up has them at its clock. */
        fun placeStandUpFists() {
            placeStandUpFist(leftFist!!)
            placeStandUpFist(rightFist!!)
        }

        /**
         * A fist rises with the mech at its rest place in the light level of the mech, smashes its side of the room
         * flat ([WilyMechStandUp.smashFist]), and returns to rest, dormant until its power-on beat.
         */
        private fun placeStandUpFist(fist: WilyMechFist) {
            val time = phaseTransitionHandler.standUpClock
            val center = GameObjectPools.fetch(Vector2::class)
            val pose = WilyMechStandUp.smashFist(
                time = time,
                restY = WilyMechFistMotion.REST_Y + mechDropY(),
                out = center
            )
            fist.standUp(
                artX = WilyMechFistMotion.mirrorX(
                    x = center.x,
                    side = fist.side
                ),
                artY = center.y,
                pose = pose,
                lightFrame = mechLightFrame(),
                powerOnTime = time - WilyMechStandUp.FIST_POWER_ON_TIME
            )
        }

        /** The fists of the stand-up go into the ground at a blow's end; [groundFlattened]: it took grounds away. */
        fun smashGround(groundFlattened: Boolean) {
            if (groundFlattened) {
                leftFist!!.readGrounds()
                rightFist!!.readGrounds()
            }
            leftFist!!.smashGround()
            rightFist!!.smashGround()
        }

        fun liftFistsFromGround() {
            leftFist!!.liftFromGround()
            rightFist!!.liftFromGround()
        }

        /** The fight starts as the stand-up ends: the fists that rose with the mech have powered on and are live. */
        fun startFight() {
            GameLogger.debug(TAG, "Phase3Handler: startFight()")
            leftFist!!.startFight()
            rightFist!!.startFight()
            resetIdleTimer()
            setHeadFixtures()
        }

        /** The body center of the docked head: the capsule frame on [WilyMechPose.dockedHeadCenter]. */
        fun dockedBodyCenter(out: Vector2): Vector2 {
            WilyMechPose.dockedHeadCenter(
                room = room,
                out = out
            )
            return out.set(out.x, out.y - 0.5f * ConstVals.PPM)
        }

        /** The head docks on the mech's neck: the capsule frame sits on [WilyMechPose.dockedHeadCenter]. */
        override fun buildBody(body: Body) {
            GameLogger.debug(TAG, "Phase3Handler: buildBody()")

            body.setSize(3f * ConstVals.PPM, 4f * ConstVals.PPM)
            body.setCenter(dockedBodyCenter(GameObjectPools.fetch(Vector2::class)))

            val debugShapes = Array<() -> IDrawableShape?>()
            addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))
            debugShapes.add { body.getBounds() }

            val damageable = Fixture(
                body, FixtureType.DAMAGEABLE,
                GameRectangle().setSize(3f * ConstVals.PPM, 2.5f * ConstVals.PPM)
            )
            damageable.offsetFromBodyAttachment.y = -0.25f * ConstVals.PPM
            body.addFixture(damageable)
            headDamageable = damageable
            damageable.drawingColor = Color.PURPLE
            debugShapes.add { damageable }

            val barrelShield = Fixture(
                body = body,
                type = FixtureType.SHIELD,
                rawShape = GameRectangle()
            )
            barrelShield.setActive(false)
            body.addFixture(barrelShield)
            mouthBarrelShield = barrelShield
            barrelShield.drawingColor = Color.CYAN
            debugShapes.add { if (barrelShield.isActive()) barrelShield else null }
            val frameAboveBody = SHIP_DRAW_ABOVE_BODY * ConstVals.PPM
            plateShields.clear()
            plateDamagers.clear()
            uncoveredCapsuleShields.clear()
            chinShields.clear()
            headFlameDamagers.clear()
            for (index in 0 until WilyCapsuleHitShapes.seatBoxCount) {
                val box = GameRectangle()
                val seatShield = Fixture(
                    body = body,
                    type = FixtureType.SHIELD,
                    rawShape = box
                )
                WilyCapsuleHitShapes.placeSeatBox(
                    index = index,
                    frameAboveBody = frameAboveBody,
                    box = box,
                    offset = seatShield.offsetFromBodyAttachment
                )
                addUncoveredCapsuleShield(
                    body = body,
                    shield = seatShield,
                    debugShapes = debugShapes
                )
            }
            for (index in 0 until WilyCapsuleHitShapes.skirtShieldCount) {
                val box = GameRectangle()
                val skirtShield = Fixture(
                    body = body,
                    type = FixtureType.SHIELD,
                    rawShape = box
                )
                WilyCapsuleHitShapes.placeSkirtShield(
                    index = index,
                    frameAboveBody = frameAboveBody,
                    box = box,
                    offset = skirtShield.offsetFromBodyAttachment
                )
                addUncoveredCapsuleShield(
                    body = body,
                    shield = skirtShield,
                    debugShapes = debugShapes
                )
                if (index >= WilyCapsuleHitShapes.FIRST_CHIN_SHIELD) chinShields.add(skirtShield)
            }

            for (index in 0 until WilyCapsuleHitShapes.jawPlateShieldCount) {
                val box = GameRectangle()
                val plateShield = Fixture(
                    body = body,
                    type = FixtureType.SHIELD,
                    rawShape = box
                )
                WilyCapsuleHitShapes.placeJawPlateShield(
                    index = index,
                    drop = 0,
                    headOpen = false,
                    frameAboveBody = frameAboveBody,
                    box = box,
                    offset = plateShield.offsetFromBodyAttachment
                )
                body.addFixture(plateShield)
                plateShields.add(plateShield)
                plateShield.drawingColor = Color.CYAN
                debugShapes.add { if (plateShield.isActive()) plateShield else null }
                val damagerBox = GameRectangle()
                val plateDamager = Fixture(
                    body = body,
                    type = FixtureType.DAMAGER,
                    rawShape = damagerBox
                )
                WilyCapsuleHitShapes.placeJawPlateDamager(
                    index = index,
                    drop = 0,
                    frameAboveBody = frameAboveBody,
                    box = damagerBox,
                    offset = plateDamager.offsetFromBodyAttachment
                )
                body.addFixture(plateDamager)
                plateDamagers.add(plateDamager)
                debugShapes.add { if (plateDamager.isActive()) plateDamager else null }
            }

            for (index in 0 until WilyCapsuleHitShapes.skullShieldCount) {
                val box = GameRectangle()
                val skullShield = Fixture(
                    body = body,
                    type = FixtureType.SHIELD,
                    rawShape = box
                )
                WilyCapsuleHitShapes.placeSkullShield(
                    index = index,
                    frameAboveBody = frameAboveBody,
                    box = box,
                    offset = skullShield.offsetFromBodyAttachment
                )
                body.addFixture(skullShield)
                skullShield.drawingColor = Color.CYAN
                debugShapes.add { skullShield }
            }

            val bodyFixture = Fixture(
                body, FixtureType.BODY,
                GameRectangle().setSize(3f * ConstVals.PPM, 2.5f * ConstVals.PPM)
            )
            bodyFixture.offsetFromBodyAttachment.y = -0.25f * ConstVals.PPM
            body.addFixture(bodyFixture)
            debugShapes.add { bodyFixture }

            addHullDamagers(
                body = body,
                debugShapes = debugShapes
            )

            val topDamagerFixture1 = Fixture(
                body = body,
                type = FixtureType.DAMAGER,
                rawShape = GameRectangle().setSize(
                    width = Phase2ConstVals.SKULL_DAMAGER_WIDTH * ConstVals.PPM,
                    height = Phase2ConstVals.SKULL_DAMAGER_HEIGHT * ConstVals.PPM
                )
            )
            topDamagerFixture1.offsetFromBodyAttachment.y = Phase2ConstVals.SKULL_DAMAGER_OFFSET_Y * ConstVals.PPM
            body.addFixture(topDamagerFixture1)
            debugShapes.add { topDamagerFixture1 }

            val topDamagerFixture2 = Fixture(
                body,
                FixtureType.DAMAGER,
                GameRectangle().setSize(4f * ConstVals.PPM, 0.5f * ConstVals.PPM)
            )
            topDamagerFixture2.offsetFromBodyAttachment.y = 3f * ConstVals.PPM
            body.addFixture(topDamagerFixture2)
            debugShapes.add { topDamagerFixture2 }

            for (index in 0 until 2 * WilyMechHeadFlame.MAX_BOXES) {
                val flameDamager = Fixture(
                    body = body,
                    type = FixtureType.DAMAGER,
                    rawShape = GameRectangle()
                )
                body.addFixture(flameDamager)
                headFlameDamagers.add(flameDamager)
                flameDamager.drawingColor = Color.YELLOW
                debugShapes.add { if (flameDamager.isActive()) flameDamager else null }
            }

            body.preProcess.put(ConstKeys.DEFAULT) { setHeadFixtures() }
            BodyComponentCreator.amend(
                entity = this@WilyFinalBoss,
                component = bodyComponent
            )
        }

        private fun addUncoveredCapsuleShield(
            body: Body,
            shield: Fixture,
            debugShapes: Array<() -> IDrawableShape?>
        ) {
            body.addFixture(shield)
            uncoveredCapsuleShields.add(shield)
            shield.drawingColor = Color.CYAN
            debugShapes.add { if (shield.isActive()) shield else null }
        }

        fun shieldsBareCapsule(shield: IFixture) = uncoveredCapsuleShields.contains(shield, true)

        fun update(delta: Float) {
            clock += delta
            mouthBarrel.update(
                delta = delta,
                wanted = cubePrinter.barrelWanted || WilyMechMouthBarrel.wanted(
                    plate = jawPlate,
                    orbs = mouthOrbs
                )
            )
            timeSinceVolley += delta
            updateBreakFace(delta)
            if (!leftOrb.waitsToLaunch()) leftOrb = null
            if (!rightOrb.waitsToLaunch()) rightOrb = null
            if (!bottomOrb.waitsToLaunch()) bottomOrb = null

            val phase3StateMachine =
                stateMachines.get(WilyFinalBossPhase.PHASE_3) as StateMachine<WilyPhase3State>

            updateGloat()
            updateFistReplacements(delta)
            forgetGoneCubes()
            updateCubePrinter(delta)
            chooseFistHomes()
            if (jawPlate.phase == WilyMechJawPlatePhase.CLOSE && !tauntChained && !headCardStarted) {
                updateJawPlate(delta)
                setHeadFixtures()
            }

            when (phase3StateMachine.getCurrentElement()) {
                WilyPhase3State.IDLE -> {
                    idleTimer.update(delta)
                    if (!fistCrosses() && !electricOrbsLeft()) spawnDueFists()
                    returnUnusedFists()
                    if (idleTimer.isFinished() && nextCardReady()) {
                        cardStarted = false
                        phase3StateMachine.next()
                    }
                }

                WilyPhase3State.ATTACK_TELL -> if (updateAttackTell(delta)) phase3StateMachine.next()

                WilyPhase3State.PUNCH -> if (updatePunchCard(delta)) phase3StateMachine.next()
                WilyPhase3State.RAM -> if (updateRamCard(delta)) phase3StateMachine.next()
                WilyPhase3State.CUBES -> if (updateCubesCard()) phase3StateMachine.next()
                WilyPhase3State.CUBES_SLAM -> if (updateCubesSlamCard(delta)) phase3StateMachine.next()
                WilyPhase3State.MOUTH_ORBS -> if (updateMouthCard(delta)) phase3StateMachine.next()
                WilyPhase3State.SLAM -> if (updateSlamCard()) phase3StateMachine.next()
                WilyPhase3State.SLAM_PUNCH -> if (updateSlamPunchCard(delta)) phase3StateMachine.next()
                WilyPhase3State.DOUBLE_PUNCH -> if (updateDoublePunchCard(delta)) phase3StateMachine.next()
                WilyPhase3State.PALM_EYE -> if (updatePalmCard()) phase3StateMachine.next()
                WilyPhase3State.TAUNT -> if (updateTauntCard(delta)) phase3StateMachine.next()
            }
        }

        /**
         * A new hit on Mega Man makes the next card a taunt. Unlike the gloat of phase 2 it holds no attack that runs. A
         * hit in a card that taunts already does not count.
         */
        private fun updateGloat() {
            val megamanDamaged = targetPlayer.damaged
            if (megamanDamaged && !megamanWasDamaged && !taunting()) attackPattern.gloatNext()
            megamanWasDamaged = megamanDamaged
        }

        /**
         * Deals the card at the end of the attack tell, so that a fist lost in the tell counts. A card that no fist can
         * start goes back to the idle and stays the round's next card. A replacement that still comes out counts as there:
         * no card starts before it rests ([updateAttackTell]), so the preview names the card that comes then.
         */
        private fun dealCard(start: (WilyMechCard) -> Boolean) {
            cardStarted = attackPattern.deal(
                bothFistsPresent = leftFist != null && rightFist != null,
                anyFistPresent = leftFist != null || rightFist != null,
                start = start
            ) != null
        }

        /** The card that would be dealt now; the round stays where it is. */
        private fun previewCard(): WilyMechCard? {
            expectedCard = null
            dealCard(expectCard)
            return expectedCard
        }

        /** True for the cards that both fists make room for: they move away in its tell, or are away already. */
        private fun WilyMechCard?.clearsFists() =
            this == WilyMechCard.CUBES || this == WilyMechCard.MOUTH_ORBS || this == WilyMechCard.ELECTRIC_ORBS ||
                this == WilyMechCard.TAUNT

        private fun WilyMechCard?.rams() = this == WilyMechCard.PUNCH || this == WilyMechCard.DIVE_PUNCH

        /**
         * True for the cards that start with the fists at their moved-away places; the other ones need both at rest.
         */
        private fun WilyMechCard?.startsFromAway() =
            this != WilyMechCard.DOUBLE_PUNCH && this != WilyMechCard.SLAM_PUNCH

        /**
         * The next card names the home of each fist before it leaves the wall or the ground: its moved-away place, but
         * its rest place when it punches next. So the next warning does not wait for a fist that comes home only to
         * leave.
         */
        private fun chooseFistHomes() {
            val next = previewCard()
            leftFist?.chooseHome(away = homeIsAway(
                side = WilyMechSide.LEFT,
                next = next
            ))
            rightFist?.chooseHome(away = homeIsAway(
                side = WilyMechSide.RIGHT,
                next = next
            ))
        }

        /** In a ram card the fist that does not ram stays off the wall that the other one hits. */
        private fun homeIsAway(side: WilyMechSide, next: WilyMechCard?) =
            ramsLeft > 0 || (ramFist != null && ramFist !== fistOf(side)) ||
                (next.startsFromAway() && !(next?.chainsHeadCard() == true && side == nextPunchSide))

        /**
         * The attack tell starts when no fist is in the way of the next card any more: a fist can still be on the last
         * part of its way home ([Phase3ConstVals.CROSSING_DONE_DUR]), and the hand of a palm attack can still close
         * before a ram. The cubes part a plate that is shut, and no fist acts before the last electric pillar is gone.
         */
        private fun nextCardReady(): Boolean {
            val next = previewCard()
            val prints = next == WilyMechCard.CUBES || next == WilyMechCard.CUBES_SLAM
            if (prints && jawPlate.phase != WilyMechJawPlatePhase.CLOSED) return false
            if (!next.clearsFists() && electricOrbsLeft()) return false
            return leftFist.readyFor(next) && rightFist.readyFor(next) && attackerReady(next)
        }

        private fun WilyMechFist?.readyFor(next: WilyMechCard?) = when {
            this == null || resting() -> true
            !existenceState.liveNow -> false
            else -> when (state) {
                WilyMechFistState.AWAY -> next.startsFromAway()
                WilyMechFistState.RETURN -> next.startsFromAway() && !crosses() &&
                    (returnsAway || (next?.chainsHeadCard() == true && side == nextPunchSide))

                WilyMechFistState.PALM -> closesPalm() && next.rams()
                WilyMechFistState.ENTERING -> timeToSettle() <= WilyMechPartTell.DUR
                else -> false
            }
        }

        /**
         * True when the fist that the card wants is free: one on its way home is worth the wait, a missing one is not.
         */
        private fun attackerReady(next: WilyMechCard?) = when (next) {
            WilyMechCard.PUNCH, WilyMechCard.DIVE_PUNCH -> attackerReady(playerSide().other())
            WilyMechCard.SLAM, WilyMechCard.CUBES_SLAM -> attackerReady(playerSide())
            WilyMechCard.PALM_EYE -> palmSide() != null || leftFist.entering() || rightFist.entering()
            WilyMechCard.PUNCH_PLATE, WilyMechCard.PUNCH_SORTIE -> isFree(nextPunchSide.other())
            else -> true
        }

        private fun attackerReady(side: WilyMechSide) =
            if (fistOf(side).present()) isFree(side) else fistOf(side.other()).freeOrMissing()

        private fun WilyMechFist?.freeOrMissing() = !present() || this!!.isFree()

        private fun startCard() = when (card) {
            WilyMechCard.PUNCH, WilyMechCard.DIVE_PUNCH -> startRamCard(toldFist)
            WilyMechCard.PUNCH_PLATE, WilyMechCard.PUNCH_SORTIE -> startChainedPunchCard()
            WilyMechCard.CUBES -> startCubesCard()
            WilyMechCard.CUBES_SLAM -> startCubesSlamCard()
            WilyMechCard.MOUTH_ORBS -> startMouthCard()
            WilyMechCard.ELECTRIC_ORBS -> startElectricCard()
            WilyMechCard.DOUBLE_PUNCH -> startDoublePunchCard()
            WilyMechCard.SLAM -> startSlamCard(
                side = toldFist,
                withPunch = false
            )
            WilyMechCard.SLAM_PUNCH -> startSlamCard(
                side = toldFist,
                withPunch = true
            )
            WilyMechCard.PALM_EYE -> startPalmCard(toldFist)
            WilyMechCard.TAUNT -> startTauntCard()
        }

        /** The fist of [side] opens its hand at its own wall ([WilyMechPalm]); the other one moves away. */
        private fun startPalmCard(side: WilyMechSide?): Boolean {
            if (side == null) return false
            val fist = fistOf(side) ?: return false
            if (!isFree(side)) return false
            fist.palmAttack(attackPattern.stage.palmShots + if (services.gameState.hardMode) 1 else 0)
            palmFist = fist
            val other = fistOf(side.other())
            if (other.resting()) other!!.moveAway()
            GameLogger.debug(TAG, "Phase3Handler: startPalmCard(): side=$side, health=${fist.health}")
            return true
        }

        /** Returns true when the eye of the palm goes in (or its fist is gone): the hand closes in the idle. */
        private fun updatePalmCard(): Boolean {
            val fist = palmFist?.takeIf { it.existenceState.liveAfterUpdate }
            if (fist != null && !fist.closesPalm() && !fist.goesHome()) return false
            clearPunchCard()
            return true
        }

        /**
         * The fist that the eye's hits have hurt more, so that they add up; with equal ones the fist away from
         * Mega Man. Never the one that he stands on or beside while the other one is free. With one free fist it is
         * that one, or null while the other one, which comes home, is the better one.
         */
        private fun palmSide(): WilyMechSide? {
            val far = playerSide().other()
            val near = far.other()
            val best = when {
                !fistOf(far).present() -> near
                !fistOf(near).present() || playerAtLaunchPlace(near) -> far
                fistOf(near)!!.health < fistOf(far)!!.health -> near
                fistOf(near)!!.health > fistOf(far)!!.health || isFree(far) -> far
                else -> near
            }
            return best.takeIf { isFree(it) }
        }

        /**
         * The slam: the fist on Mega Man's side slams (the other one if that one is missing). In a plain slam the other
         * fist moves away, out of the slam's path; in a slam + punch the slam holds stuck and the
         * other fist punches the wall that the slam fist left, on the low lane: the slam lands clear of it
         * ([WilyMechFist.slam]), so beside that wall Mega Man has only the punch to duck.
         */
        private fun startSlamCard(side: WilyMechSide?, withPunch: Boolean): Boolean {
            if (side == null) return false
            val slam = fistOf(side) ?: return false
            if (!isFree(side)) return false
            val other = fistOf(side.other())
            slam.slam(
                besidePunch = withPunch && other.resting(),
                beforeCubes = card == WilyMechCard.CUBES_SLAM
            )
            slamFist = slam
            if (withPunch && other.resting()) {
                punchFist = other
                punchStarted = false
            } else {
                punchFist = null
                if (other.resting()) other!!.moveAway()
            }
            GameLogger.debug(TAG, "Phase3Handler: startSlamCard(): side=$side, withPunch=$withPunch")
            return true
        }

        /** Returns true when the slam fist goes home (or is gone). */
        private fun updateSlamCard(): Boolean {
            val slam = slamFist?.takeIf { it.existenceState.liveAfterUpdate }
            if (slam != null && !slam.goesHome()) return false
            clearPunchCard()
            return true
        }

        /**
         * The slam + punch: the punch starts [Phase3ConstVals.SLAM_PUNCH_DELAY] after the slam; the slam fist stays
         * stuck until the punch fist is near its rest place. Returns true when both go home (or are gone).
         */
        private fun updateSlamPunchCard(delta: Float): Boolean {
            val slam = slamFist?.takeIf { it.existenceState.liveAfterUpdate }
            val punch = punchFist?.takeIf { it.existenceState.liveAfterUpdate }
            if (!punchStarted && punch != null) {
                val tellDone = updatePartTell(
                    part = punch.side.tellPart(),
                    delta = delta,
                    duration = Phase3ConstVals.SLAM_PUNCH_DELAY
                )
                if (!tellDone) return false
                clearPartTell()
                punch.punch(
                    lane = WilyMechFistLane.LOW,
                    holdsStuck = false
                )
                punchStarted = true
            }
            val taunts = punchStarted && updateChainedTaunt(
                delta = delta,
                step = punch,
                other = slam
            )
            if (taunts) return false
            val punchDone = punch == null || (punchStarted && punch.nearHome())
            if (!punchDone) return false
            clearPartTell()
            slam?.releaseStuck()
            return updateSlamCard()
        }

        private fun spawnFist(side: WilyMechSide, enters: Boolean): WilyMechFist {
            val fist = MegaEntityFactory.fetch(WilyMechFist::class)!!
            fist.spawn(
                props(
                    ConstKeys.OWNER pairTo this@WilyFinalBoss,
                    ConstKeys.ROOM pairTo room,
                    ConstKeys.BLOCKS pairTo groundBlocks,
                    ConstKeys.SIDE pairTo side,
                    ConstKeys.ENTER pairTo enters
                )
            )
            return fist
        }

        /** A fist that its health destroyed leaves its side empty; its replacement clock starts. */
        private fun updateFistReplacements(delta: Float) {
            if (leftFist != null && !leftFist!!.existenceState.liveAfterUpdate) {
                leftFist = null
                leftFistReplaceTimer.reset()
            }
            if (rightFist != null && !rightFist!!.existenceState.liveAfterUpdate) {
                rightFist = null
                rightFistReplaceTimer.reset()
            }
            if (leftFist == null) leftFistReplaceTimer.update(delta)
            if (rightFist == null) rightFistReplaceTimer.update(delta)
        }

        /** A replacement comes out only in an idle, so that it never settles in the way of a punch at its wall. */
        private fun spawnDueFists() {
            if (leftFist == null && leftFistReplaceTimer.isFinished())
                leftFist = spawnFist(
                    side = WilyMechSide.LEFT,
                    enters = true
                )
            if (rightFist == null && rightFistReplaceTimer.isFinished())
                rightFist = spawnFist(
                    side = WilyMechSide.RIGHT,
                    enters = true
                )
        }

        private fun fistOf(side: WilyMechSide) = if (side == WilyMechSide.LEFT) leftFist else rightFist

        /** The half of the room that Mega Man is in. */
        private fun playerSide() =
            if (targetPlayer.body.getCenter().x < room.getX() + room.getWidth() / 2f) WilyMechSide.LEFT
            else WilyMechSide.RIGHT

        /** A fist whose spawn is still queued has the state of its last life, so it does not rest yet. */
        private fun WilyMechFist?.resting() =
            this != null && existenceState.liveNow && state == WilyMechFistState.REST

        /** True also while the spawn of a replacement is still queued (see [resting]). */
        private fun WilyMechFist?.entering() =
            this != null && (!existenceState.liveNow || state == WilyMechFistState.ENTERING)

        /** True from the start of its way home. The cards end there, so that the idle runs with the return. */
        private fun WilyMechFist.goesHome() =
            state == WilyMechFistState.RETURN || isFree()

        private fun WilyMechFist.nearHome() = goesHome() && timeToHome() <= Phase3ConstVals.NEAR_HOME_DUR

        /**
         * True while a fist flies home over the other one's side of the room. A fist that moved away, or a replacement,
         * waits for it there, and so does the next card: two solid fists must never meet.
         */
        private fun fistCrosses() = leftFist.crosses() || rightFist.crosses()

        private fun WilyMechFist?.crosses() = this != null && existenceState.liveNow &&
            state == WilyMechFistState.RETURN && timeToHome() > Phase3ConstVals.CROSSING_DONE_DUR

        /** True when the fist is there: not missing and not still coming out of its socket. */
        private fun WilyMechFist?.present() = this != null && !entering()

        private fun WilyMechSide.other() = if (this == WilyMechSide.LEFT) WilyMechSide.RIGHT else WilyMechSide.LEFT

        /**
         * Starts the punch that chains into the plate or the sortie; the punch side alternates. The pattern deals it only
         * with both fists present ([WilyMechAttackPattern]). The punching fist comes down to its rest place first
         * when it had moved away: with the other one up, that is the first sign of the card. Returns false when the
         * other fist is not free.
         */
        private fun startChainedPunchCard(): Boolean {
            val punch = fistOf(nextPunchSide)
            val far = fistOf(nextPunchSide.other())
            if (!punch.present() || !isFree(nextPunchSide.other())) return false
            punchFist = punch
            farFist = far
            punchChainsSortie = card == WilyMechCard.PUNCH_SORTIE
            punchStarted = false
            headCardStarted = false
            sortieFliesLeft = nextPunchSide == WilyMechSide.LEFT
            punch!!.returnToRest()
            if (punchChainsSortie || far.resting()) far!!.moveAway(forSortie = punchChainsSortie)
            GameLogger.debug(TAG, "Phase3Handler: startChainedPunchCard(): side=$nextPunchSide, card=$card")
            nextPunchSide = nextPunchSide.other()
            return true
        }

        /**
         * The ram cards: the stage's count of rams one after another, one more in hard mode. A dive card starts with a
         * dive and then takes turns with level rams. Returns false when no fist can ram.
         */
        private fun startRamCard(side: WilyMechSide?): Boolean {
            val dives = card == WilyMechCard.DIVE_PUNCH
            ramsLeft = (if (dives) attackPattern.stage.diveRams else attackPattern.stage.levelRams) +
                if (services.gameState.hardMode) 1 else 0
            nextRamKind = if (dives) WilyMechRamKind.DIVE else WilyMechRamKind.LEVEL
            return startRam(side)
        }

        /**
         * The fist on the side away from Mega Man rams, so that it never lines up on top of him; the other fist rams when
         * that one is missing, or slams when he is too close to its side ([startSlamInPlaceOfRam]). The fist that does
         * not ram moves out of the way.
         */
        private fun startRam(side: WilyMechSide?): Boolean {
            if (side == null) return false
            val fist = fistOf(side)?.takeIf { isFree(side) } ?: return false
            val farSide = playerSide().other()
            if (side != farSide && playerAtLaunchPlace(side)) return startSlamInPlaceOfRam(fist)
            ramsLeft--
            fist.ram(
                kind = nextRamKind,
                stuckDuration =
                    if (ramsLeft > 0) WilyMechFistRam.STUCK_DUR_BETWEEN_RAMS else WilyMechFistRam.STUCK_DUR
            )
            GameLogger.debug(TAG, "Phase3Handler: startRam(): side=$side, kind=$nextRamKind, ramsLeft=$ramsLeft")
            ramFist = fist
            if (card == WilyMechCard.DIVE_PUNCH) nextRamKind =
                if (nextRamKind == WilyMechRamKind.DIVE) WilyMechRamKind.LEVEL else WilyMechRamKind.DIVE
            val other = fistOf(side.other())
            if (other.resting()) other!!.moveAway()
            return true
        }

        /** True when Mega Man is where the fist of [side] would line up on top of him. */
        private fun playerAtLaunchPlace(side: WilyMechSide): Boolean {
            val playerX = WilyMechFistMotion.toArtX(
                room = room,
                gameX = targetPlayer.body.getCenter().x
            )
            val launchX = WilyMechFistMotion.mirrorX(
                x = WilyMechFistMotion.LAUNCH_X,
                side = side
            )
            return abs(playerX - launchX) <= Phase3ConstVals.RAM_MIN_PLAYER_DISTANCE
        }

        /**
         * A slam ends the ram card; the other fist moves out of its way.
         */
        private fun startSlamInPlaceOfRam(fist: WilyMechFist): Boolean {
            GameLogger.debug(TAG, "Phase3Handler: startSlamInPlaceOfRam(): side=${fist.side}, state=${fist.state}")
            ramFist = fist
            ramsLeft = 0
            fist.slam(
                besidePunch = false,
                beforeCubes = false
            )
            val other = fistOf(fist.side.other())
            if (other.resting()) other!!.moveAway()
            return true
        }

        /**
         * Returns true when the last ram's fist goes home (or is gone). The next ram starts when the last one's fist is
         * at its moved-away place, or near it with the fist on the side away from Mega Man free to ram.
         */
        private fun updateRamCard(delta: Float): Boolean {
            val fist = ramFist?.takeIf { it.existenceState.liveAfterUpdate }
            val taunts = ramsLeft == 0 && updateChainedTaunt(
                delta = delta,
                step = fist,
                other = null
            )
            if (taunts) return false
            if (fist != null && !fist.goesHome()) return false
            if (ramsLeft > 0) {
                val nextRams = fist == null || fist.isFree() || (!fist.crosses() && isFree(playerSide().other()))
                if (!nextRams || startRam(ramSide())) return false
            }
            clearPunchCard()
            return true
        }

        private fun isFree(side: WilyMechSide) = fistOf(side)?.let { it.present() && it.isFree() } == true

        private fun ramSide(): WilyMechSide? {
            val far = playerSide().other()
            return when {
                isFree(far) -> far
                isFree(far.other()) -> far.other()
                else -> null
            }
        }

        private fun preferredFist(next: WilyMechCard?) = when (next) {
            WilyMechCard.PUNCH, WilyMechCard.DIVE_PUNCH -> ramSide()
            WilyMechCard.PUNCH_PLATE, WilyMechCard.PUNCH_SORTIE -> nextPunchSide
            WilyMechCard.DOUBLE_PUNCH -> playerSide().other()
            WilyMechCard.PALM_EYE -> palmSide()
            WilyMechCard.SLAM, WilyMechCard.SLAM_PUNCH, WilyMechCard.CUBES_SLAM -> {
                val near = playerSide()
                when {
                    isFree(near) -> near
                    isFree(near.other()) -> near.other()
                    else -> null
                }
            }
            else -> null
        }

        /**
         * Keep the blinking side if the player moves. A lost fist or a new card starts a fresh warning. A fist card with no
         * blink ([WilyMechPartTell]) is dealt at once, and the fist's own motion warns. The fists clear the walls in
         * the tell, so it waits while one still settles, but for the cubes.
         */
        private fun updateAttackTell(delta: Float): Boolean {
            val next = previewCard()
            val side = toldFist?.takeIf { toldCard == next && tellPart != null && fistOf(it).present() }
                ?: preferredFist(next)
            if (toldCard != next || toldFist != side) {
                clearPartTell()
                stopCubePrinter()
                toldCard = next
                toldFist = side
            }
            val fistSettling = leftFist.entering() || rightFist.entering()
            val nextIsCubes = next == WilyMechCard.CUBES
            if (fistSettling && !nextIsCubes) return false
            val part = when (next) {
                WilyMechCard.DOUBLE_PUNCH -> side?.tellPart()
                WilyMechCard.CUBES, WilyMechCard.MOUTH_ORBS, WilyMechCard.ELECTRIC_ORBS, WilyMechCard.TAUNT ->
                    WilyMechTellPart.MOUTH
                else -> null
            }
            if (nextIsCubes) startCubeTell()
            if (!fistSettling && next.clearsFists()) moveRestingFistsAway()
            val tellDone = updatePartTell(
                part = part,
                delta = delta,
                duration = when {
                    part == null -> 0f
                    nextIsCubes -> WilyMechCubePrinter.TELL_DUR
                    else -> WilyMechPartTell.DUR
                }
            )
            if (!tellDone || fistSettling) return false
            clearPartTell()
            dealCard(startDealtCard)
            if (!cardStarted) stopCubePrinter()
            return true
        }

        /** The printer warms up through the whole tell; a call while it does so changes nothing. */
        private fun startCubeTell() {
            if (cubePrinter.startTell()) requestToPlaySound(
                source = SoundAsset.WILY_CUBE_PRINTER_OPEN_SOUND,
                loop = false
            )
        }

        private fun updateCubePrinter(delta: Float) {
            val ticks = cubePrinter.update(
                delta = delta,
                cubesPrinting = cubesPrinting()
            )
            if (ticks) requestToPlaySound(
                source = SoundAsset.WILY_CUBE_PRINT_SOUND,
                loop = false
            )
            jawPlate.partedFrame = cubePrinter.plateFrame
        }

        private fun stopCubePrinter() {
            stopCubeTellSound()
            cubePrinter.close()
        }

        /** The charge sound is as long as the tell, so only a tell cut short (a freeze, a defeat, a reset) needs this. */
        fun stopCubeTellSound() {
            if (cubePrinter.phase == WilyMechCubePrinterPhase.TELL)
                services.audio.stopSound(SoundAsset.WILY_CUBE_PRINTER_OPEN_SOUND)
        }

        /** The mouth as the cubes' printer, in game px. */
        fun printerMouth(out: Vector2) = WilyMechFistMotion.toGame(
            room = room,
            artX = WilyMechCubePrinter.MOUTH_X.toFloat(),
            artY = WilyMechCubePrinter.MOUTH_Y.toFloat(),
            out = out
        )

        /**
         * The fists have moved out of the cubes' way since the card's tell, or a replacement since it came to rest in
         * it. Cubes still pass through a fist.
         */
        private fun startCubesCard(): Boolean {
            val hardMode = services.gameState.hardMode
            val printDuration = if (hardMode) Phase3ConstVals.CUBE_PRINT_DUR_HARD else Phase3ConstVals.CUBE_PRINT_DUR
            spawnCubes(
                count = attackPattern.stage.cubes + if (hardMode) 1 else 0,
                firstDelay = printDuration + Phase3ConstVals.CUBE_HOLD_DUR
            )
            return true
        }

        /** Returns true when the last cube flies: it is gone before a fist that starts now has drawn back and left. */
        private fun updateCubesCard() = allCubesFly()

        private fun allCubesFly(): Boolean {
            for (i in 0 until cubes.size)
                if (!cubes[i].existenceState.liveNow || cubes[i].state < WilyMechCubeState.FLYING) return false
            return true
        }

        /** The mouth prints the cubes as the fist rises; they hang until it has landed, then fly one by one. */
        private fun startCubesSlamCard(): Boolean {
            if (!startSlamCard(
                side = toldFist,
                withPunch = false
            )) return false
            slamCubesOrdered = false
            slamCubesClock = 0f
            return true
        }

        private fun updateCubesSlamCard(delta: Float): Boolean {
            if (!slamCubesOrdered) {
                slamCubesClock += delta
                startCubeTell()
                val tellDone = updatePartTell(
                    part = WilyMechTellPart.MOUTH,
                    delta = delta,
                    duration = WilyMechCubePrinter.TELL_DUR
                )
                if (!tellDone) return false
                clearPartTell()
                val hardMode = services.gameState.hardMode
                val firstLaunch = WilyMechFist.RISE_TRACK_DUR + WilyMechFist.holdDuration(hardMode) +
                    Phase3ConstVals.SLAM_CUBES_DELAY
                spawnCubes(
                    count = if (hardMode) Phase3ConstVals.SLAM_CUBES_HARD else Phase3ConstVals.SLAM_CUBES,
                    firstDelay = (firstLaunch - slamCubesClock).coerceAtLeast(0f)
                )
                slamCubesOrdered = true
            }
            if (!allCubesFly()) return false
            return updateSlamCard()
        }

        /** @param firstDelay seconds from the start of the print to the first cube's aim. */
        private fun spawnCubes(count: Int, firstDelay: Float) {
            val playerCenter = targetPlayer.body.getCenter()
            val places = WilyMechCubeFormation.places(
                order = cubeFormation++,
                count = count,
                player = GameObjectPools.fetch(Vector2::class).set(
                    WilyMechFistMotion.toArtX(
                        room = room,
                        gameX = playerCenter.x
                    ),
                    WilyMechFistMotion.toArtY(
                        room = room,
                        gameY = playerCenter.y
                    )
                ),
                out = cubePlaces
            )
            val hardMode = services.gameState.hardMode
            val interval = if (hardMode) Phase3ConstVals.CUBE_INTERVAL_HARD else Phase3ConstVals.CUBE_INTERVAL
            val speed = if (hardMode) Phase3ConstVals.CUBE_SPEED_HARD else Phase3ConstVals.CUBE_SPEED
            val printDuration = if (hardMode) Phase3ConstVals.CUBE_PRINT_DUR_HARD else Phase3ConstVals.CUBE_PRINT_DUR
            val printInterval =
                if (hardMode) Phase3ConstVals.CUBE_PRINT_INTERVAL_HARD else Phase3ConstVals.CUBE_PRINT_INTERVAL
            val printStart = cubePrinter.startPrint()
            val mouth = printerMouth(GameObjectPools.fetch(Vector2::class))
            for (i in 0 until places.size) {
                val cube = MegaEntityFactory.fetch(WilyMechCube::class)!!
                cube.spawn(
                    props(
                        ConstKeys.OWNER pairTo this@WilyFinalBoss,
                        ConstKeys.POSITION pairTo WilyMechFistMotion.toGame(
                            room = room,
                            artX = places[i].x,
                            artY = places[i].y,
                            out = GameObjectPools.fetch(Vector2::class)
                        ),
                        ConstKeys.ORIGIN pairTo mouth,
                        ConstKeys.START pairTo printStart + i * printInterval,
                        ConstKeys.DURATION pairTo printDuration,
                        ConstKeys.DELAY pairTo printStart + firstDelay + i * interval,
                        ConstKeys.PLAYER pairTo targetPlayer,
                        ConstKeys.SPEED pairTo speed * ConstVals.PPM,
                        ConstKeys.ROOM pairTo room,
                        ConstKeys.CULL_OUT_OF_BOUNDS pairTo false
                    )
                )
                cubes.add(cube)
            }
        }

        private fun forgetGoneCubes() {
            for (i in cubes.size - 1 downTo 0) if (!cubes[i].existenceState.liveAfterUpdate) cubes.removeIndex(i)
        }

        /** A cube whose spawn is still queued has the state of its last life, so it counts as not finished. */
        private fun cubesPrinting(): Boolean {
            for (i in 0 until cubes.size)
                if (!cubes[i].existenceState.liveNow || cubes[i].state == WilyMechCubeState.PRINTING) return true
            return false
        }

        /**
         * The plate opens with no punch, for one mouth pattern; the stage's patterns take turns. The fists have moved
         * away since the card's tell.
         */
        private fun startMouthCard(): Boolean {
            val patterns = attackPattern.stage.mouthPatterns
            openPlateForMouthOrbs(patterns[mouthCards++ % patterns.size])
            requestToPlaySound(
                source = SoundAsset.WILY_MOUTH_WARM_UP_SOUND,
                loop = false
            )
            return true
        }

        /** As [startMouthCard], for the electric orbs in turn with pellet volleys; the plate stays open for all. */
        private fun startElectricCard(): Boolean {
            val hardMode = services.gameState.hardMode
            val stage = attackPattern.stage
            mouthOrbs.startElectric(
                shots = if (hardMode) minOf(stage.electricShots + 1, Phase3ConstVals.ELECTRIC_SHOTS_HARD_MAX)
                else stage.electricShots,
                volleyDelay = if (hardMode) stage.electricVolleyDelayHard else stage.electricVolleyDelay,
                orbDelay = if (hardMode) stage.electricOrbDelayHard else stage.electricOrbDelay,
                hardMode = hardMode
            )
            openPlateForStartedMouthOrbs()
            requestToPlaySound(
                source = SoundAsset.WILY_MOUTH_WARM_UP_SOUND,
                loop = false
            )
            return true
        }

        /**
         * The resting fists cover the walls that Mega Man climbs to shoot at the open head, and they are in the way of
         * the cubes.
         */
        private fun moveRestingFistsAway() {
            if (leftFist.resting()) leftFist!!.moveAway()
            if (rightFist.resting()) rightFist!!.moveAway()
        }

        private fun headWindow() =
            if (services.gameState.hardMode) attackPattern.stage.headWindowHard else attackPattern.stage.headWindow

        /** A long pattern holds the plate open for longer than the stage's window. */
        private fun openPlateForMouthOrbs(mouthPattern: WilyMechMouthPattern) {
            startMouthOrbs(mouthPattern)
            openPlateForStartedMouthOrbs()
        }

        private fun openPlateForStartedMouthOrbs() = openPlate(maxOf(headWindow(), mouthOrbs.openDuration()))

        private fun openPlate(duration: Float) {
            plateTaunts = false
            jawPlate.open(duration)
        }

        private fun startMouthOrbs(mouthPattern: WilyMechMouthPattern) = mouthOrbs.start(
            pattern = mouthPattern,
            hardMode = services.gameState.hardMode,
            sweepsFromLeft = targetPlayer.body.getCenter().x > room.getX() + room.getWidth() / 2f
        )

        /**
         * Returns true when the plate closes and each lobbed orb is in its last arc and about to burst, or gone: he
         * sees where it bursts, and it bursts before the next card strikes or a fist is back at a wall. The last electric
         * pillar burns by then: only a card that keeps both fists away starts while it does ([nextCardReady]).
         */
        private fun updateMouthCard(delta: Float) =
            updateOpenPlate(delta) && !burstOrbsOutlast(Phase3ConstVals.MOUTH_CARD_BURST_LEAD) &&
                !electricOrbsCome()

        /** True while an electric orb flies, or the line of its pillar still warns. */
        private fun electricOrbsCome(): Boolean {
            val orbs = MegaGameEntities.getOfTag(WilyMechElectricOrb.TAG).orderedItems()
            for (i in 0 until orbs.size) {
                val orb = orbs[i] as WilyMechElectricOrb
                if (orb.existenceState.liveAfterUpdate && orb.state < WilyMechElectricOrbState.BURNING) return true
            }
            return false
        }

        private fun electricOrbsLeft(): Boolean {
            val orbs = MegaGameEntities.getOfTag(WilyMechElectricOrb.TAG).orderedItems()
            for (i in 0 until orbs.size) if (orbs[i].existenceState.liveAfterUpdate) return true
            return false
        }

        /**
         * Runs the plate and the mouth until the close, which goes on by itself ([update]). Returns true from then on.
         */
        private fun updateOpenPlate(delta: Float): Boolean {
            if (plateCloses()) return true
            updateJawPlate(delta)
            setHeadFixtures()
            updateMouthOrbs(delta)
            return plateCloses()
        }

        private fun plateCloses() =
            jawPlate.phase == WilyMechJawPlatePhase.CLOSE || jawPlate.phase == WilyMechJawPlatePhase.CLOSED

        /** True while a lobbed orb needs more than [seconds] to its burst. */
        private fun burstOrbsOutlast(seconds: Float): Boolean {
            val orbs = MegaGameEntities.getOfTag(WilyMechBurstOrb.TAG).orderedItems()
            for (i in 0 until orbs.size) {
                val orb = orbs[i] as WilyMechBurstOrb
                if (orb.existenceState.liveAfterUpdate && !orb.endsWithin(seconds)) return true
            }
            return false
        }

        /**
         * Sends the moved-away fists to rest for a card that needs both there ([startsFromAway]), once no other fist
         * crosses their side and no electric orb or pillar is left.
         */
        private fun returnUnusedFists() {
            if (previewCard().startsFromAway() || fistCrosses() || electricOrbsLeft()) return
            leftFist?.takeIf { it.existenceState.liveNow }?.returnToRest()
            rightFist?.takeIf { it.existenceState.liveNow }?.returnToRest()
        }

        /** The mouth shoots only while the plate is fully open. */
        private fun updateMouthOrbs(delta: Float) {
            if (plateCloses()) mouthOrbs.stop()
            if (jawPlate.phase != WilyMechJawPlatePhase.OPEN || !mouthOrbs.update(delta)) return
            mouthBarrel.fire()
            requestToPlaySound(
                source = when {
                    mouthOrbs.lastShotWasElectric -> SoundAsset.WILY_ELECTRIC_SHOT_SOUND
                    mouthOrbs.pattern.lobs -> SoundAsset.WILY_MOUTH_LOB_SOUND
                    mouthOrbs.pattern == WilyMechMouthPattern.SWEEP -> SoundAsset.WILY_MOUTH_SHOT_SOUND
                    else -> SoundAsset.WILY_MOUTH_VOLLEY_SOUND
                },
                loop = false
            )
        }

        fun mouthWarmUpTime() = mouthOrbs.warmUpTime().takeIf { jawPlate.phase == WilyMechJawPlatePhase.OPEN }
            ?: WilyVolleyWarmUp.NONE

        fun mouthFlameFrame() = mouthOrbs.flameFrame(mouthWarmUpTime())

        fun mouthGlowsForElectricOrb() = mouthOrbs.patternIsRunning && mouthOrbs.glowsForElectricOrb()

        fun mouthCenter(out: Vector2) = WilyMechFistMotion.toGame(
            room = room,
            artX = Phase3ConstVals.MOUTH_X,
            artY = Phase3ConstVals.MOUTH_Y,
            out = out
        )

        /** One orb out of the mouth, [angle] degrees to the right of straight down or, [aimed], of the line to Mega Man. */
        private fun spawnMouthOrb(angle: Float, aimed: Boolean) {
            val mouth = mouthCenter(GameObjectPools.fetch(Vector2::class))
            val trajectory = GameObjectPools.fetch(Vector2::class).set(0f, -1f)
            if (aimed) {
                trajectory.set(targetPlayer.body.getCenter()).sub(mouth)
                if (trajectory.isZero) trajectory.set(0f, -1f)
            }
            trajectory.nor().scl(WilyPlasmaPellet.SPEED * ConstVals.PPM).rotateDeg(angle)
            val orb = MegaEntityFactory.fetch(WilyPlasmaPellet::class)!!
            orb.spawn(
                props(
                    ConstKeys.POSITION pairTo mouth,
                    ConstKeys.TRAJECTORY pairTo trajectory,
                    ConstKeys.OWNER pairTo this@WilyFinalBoss,
                    ConstKeys.GROUND pairTo groundBlocks,
                    ConstKeys.WALLS pairTo arenaWalls()
                )
            )
        }

        private fun spawnElectricOrb(orbIndex: Int) {
            val player = targetPlayer.body.getCenter()
            val playerX = WilyMechFistMotion.toArtX(
                room = room,
                gameX = player.x
            )
            val playerY = WilyMechFistMotion.toArtY(
                room = room,
                gameY = player.y
            )
            val surface = WilyMechElectricAim.surface(
                playerX = playerX,
                playerY = playerY,
                orb = orbIndex
            )
            val target = WilyMechElectricAim.hitPoint(
                surface = surface,
                playerX = playerX,
                playerY = playerY,
                out = GameObjectPools.fetch(Vector2::class)
            )
            MegaEntityFactory.fetch(WilyMechElectricOrb::class)!!.spawn(
                props(
                    ConstKeys.OWNER pairTo this@WilyFinalBoss,
                    ConstKeys.POSITION pairTo mouthCenter(GameObjectPools.fetch(Vector2::class)),
                    ConstKeys.TYPE pairTo surface,
                    ConstKeys.TARGET pairTo WilyMechFistMotion.toGame(
                        room = room,
                        artX = target.x,
                        artY = target.y,
                        out = target
                    ),
                    ConstKeys.CULL_OUT_OF_BOUNDS pairTo false
                )
            )
        }

        /** One floor shot of a lob pattern ([WilyMechMouthPattern]); an aimed orb takes Mega Man's place at the shot. */
        private fun lobMouthOrbs(shot: Int, fromLeft: Boolean) {
            val playerX = WilyMechFistMotion.toArtX(
                room = room,
                gameX = targetPlayer.body.getCenter().x
            )
            if (mouthOrbs.pattern == WilyMechMouthPattern.LOB_WALK) {
                lobMouthOrbOnFloor(
                    kind = WilyMechBurstOrbKind.LOBBED,
                    artX = WilyMechLobs.walkX(fromLeft)
                )
                return
            }
            if (mouthOrbs.pattern == WilyMechMouthPattern.LOB_TAUNT) {
                lobMouthOrbOnFloor(
                    kind = WilyMechBurstOrbKind.LOBBED,
                    artX = WilyMechLobs.pairX(
                        playerX = playerX,
                        isSecondOrb = true
                    )
                )
                return
            }
            val lobsSplitter = mouthOrbs.pattern == WilyMechMouthPattern.LOB_SPLITTER
            lobMouthOrbOnFloor(
                kind = if (lobsSplitter && shot == 0) WilyMechBurstOrbKind.BIG else WilyMechBurstOrbKind.LOBBED,
                artX = WilyMechLobs.pairX(
                    playerX = playerX,
                    isSecondOrb = false
                )
            )
            if (!lobsSplitter) lobMouthOrbOnFloor(
                kind = WilyMechBurstOrbKind.LOBBED,
                artX = WilyMechLobs.pairX(
                    playerX = playerX,
                    isSecondOrb = true
                )
            )
        }

        /** One orb at each wall, at Mega Man's height at the shot ([WilyMechLobs.wallY]); both rebound. */
        private fun lobMouthOrbsAtWalls() {
            val artY = WilyMechLobs.wallY(
                WilyMechFistMotion.toArtY(
                    room = room,
                    gameY = targetPlayer.body.getCenter().y
                )
            )
            lobMouthOrbAtWall(
                left = true,
                artY = artY
            )
            lobMouthOrbAtWall(
                left = false,
                artY = artY
            )
        }

        private fun lobMouthOrbAtWall(left: Boolean, artY: Float) {
            val kind = WilyMechBurstOrbKind.WALL
            lobMouthOrb(
                kind = kind,
                target = WilyMechFistMotion.toGame(
                    room = room,
                    artX = WilyMechLobs.wallX(
                        atLeftWall = left,
                        radius = kind.radius
                    ),
                    artY = artY,
                    out = GameObjectPools.fetch(Vector2::class)
                ),
                bouncesRight = left
            )
        }

        private fun lobMouthOrbOnFloor(kind: WilyMechBurstOrbKind, artX: Float) {
            val px = ConstVals.GAME_PX_PER_NES_PX
            lobMouthOrb(
                kind = kind,
                target = GameObjectPools.fetch(Vector2::class).set(
                    room.getX() + artX * px,
                    WilyCapsuleWalkGait.baseFloorY(groundBlocks) + kind.radius * px
                ),
                bouncesRight = WilyMechLobs.bouncesRight(artX)
            )
        }

        private fun lobMouthOrb(kind: WilyMechBurstOrbKind, target: Vector2, bouncesRight: Boolean) {
            val orb = MegaEntityFactory.fetch(WilyMechBurstOrb::class)!!
            orb.spawn(
                props(
                    ConstKeys.OWNER pairTo this@WilyFinalBoss,
                    ConstKeys.TYPE pairTo kind,
                    ConstKeys.POSITION pairTo mouthCenter(GameObjectPools.fetch(Vector2::class)),
                    ConstKeys.TARGET pairTo target,
                    ConstKeys.GROUND pairTo WilyCapsuleWalkGait.baseFloorY(groundBlocks),
                    ConstKeys.RIGHT pairTo bouncesRight,
                    ConstKeys.ROOM pairTo room,
                    ConstKeys.CULL_OUT_OF_BOUNDS pairTo false
                )
            )
        }

        /**
         * The cubes break where they are (one still queued or in print goes at once), and the mouth stops. A plate parted for
         * the print stays as it is: at the defeat Dr. Wily is in view, and a reset closes the plate itself.
         */
        private fun clearAirAttacks() {
            for (i in 0 until cubes.size) {
                val cube = cubes[i]
                if (!cube.existenceState.liveAfterUpdate) continue
                if (cube.existenceState.liveNow) cube.breakApart() else cube.destroy()
            }
            cubes.clear()
            cubeFormation = 0
            stopCubeTellSound()
            clearPartTell()
            toldCard = null
            toldFist = null
            slamCubesOrdered = false
            damageBlastsLeft = 0
            cubePrinter.reset()
            mouthOrbs.stop()
            mouthCards = 0
        }

        /**
         * The punch card: the fist on the target wall moves away, then the punch tells, flies and sticks. A chained
         * punch holds stuck until the plate closes: it rattles in the close, then returns.
         * When the punching fist is destroyed before it sticks, the head card starts as soon as the far fist is off its
         * wall. Returns true when the card is over.
         */
        private fun updatePunchCard(delta: Float): Boolean {
            val punch = punchFist?.takeIf { it.existenceState.liveAfterUpdate }
            val far = farFist?.takeIf { it.existenceState.liveAfterUpdate }
            val farClear = far == null || far.clearOfWall()

            if (!punchStarted && punch != null) {
                if (!punch.resting()) {
                    punch.returnToRest()
                    return false
                }
                if (!farClear) return false
                punch.punch(
                    lane = WilyMechFistLane.HIGH,
                    holdsStuck = true
                )
                punchStarted = true
                return false
            }

            if (!headCardStarted) {
                val punchOver = if (punch == null) farClear else punch.state == WilyMechFistState.STUCK
                if (!punchOver) return false
                val tellDone = updatePartTell(
                    part = WilyMechTellPart.MOUTH,
                    delta = delta
                )
                if (!tellDone) return false
                clearPartTell()
                if (punchChainsSortie) startSortieCard() else startPlateCard()
                headCardStarted = true
            }
            if (plateVolley != PlateVolleyPhase.NONE || jawPlate.phase != WilyMechJawPlatePhase.CLOSED) {
                if (punchChainsSortie) updateSortie(delta) else updatePlateCard(delta)
                if (plateVolley == PlateVolleyPhase.NONE && plateCloses()) punch?.releaseStuck()
                return false
            }

            if (punch != null && !punch.goesHome()) return false
            clearPunchCard()
            return true
        }

        private fun clearPunchCard() {
            punchFist = null
            farFist = null
            slamFist = null
            ramFist = null
            palmFist = null
            ramsLeft = 0
            clearPartTell()
            punchStarted = false
            headCardStarted = false
            plateVolley = PlateVolleyPhase.NONE
            punchChainsSortie = false
            sortieClock = -1f
            tauntChained = false
        }

        /**
         * The double punch (stage 3): the fist on the side away from Mega Man flies the low lane at once, since its tell
         * goes down to a standing head; the other fist flies the overhead lane, clear of the first one,
         * [Phase3ConstVals.DOUBLE_PUNCH_DELAY] later.
         * Each leaves its wall in its own tell, before the other's punch arrives there. The first one stays stuck until
         * the second one has left its wall, so that they go home one after the other and at two heights.
         * With a fist that does not rest, a plain punch goes instead.
         */
        private fun startDoublePunchCard(): Boolean {
            val side = toldFist ?: return false
            val first = fistOf(side)
            val second = fistOf(side.other())
            if (!first.resting() || !second.resting()) {
                card = WilyMechCard.PUNCH
                return startRamCard(side)
            }
            first!!.punch(
                lane = WilyMechFistLane.LOW,
                holdsStuck = true
            )
            punchFist = first
            farFist = second
            punchStarted = false
            GameLogger.debug(TAG, "Phase3Handler: startDoublePunchCard()")
            return true
        }

        /** Returns true when both fists go home (or are gone) after the second punch started. */
        private fun updateDoublePunchCard(delta: Float): Boolean {
            val first = punchFist?.takeIf { it.existenceState.liveAfterUpdate }
            val second = farFist?.takeIf { it.existenceState.liveAfterUpdate }
            if (!punchStarted) {
                if (second != null && second.resting()) {
                    val tellDone = updatePartTell(
                        part = second.side.tellPart(),
                        delta = delta,
                        duration = Phase3ConstVals.DOUBLE_PUNCH_DELAY
                    )
                    if (!tellDone) return false
                    second.punch(
                        lane = WilyMechFistLane.OVERHEAD,
                        holdsStuck = false
                    )
                }
                clearPartTell()
                punchStarted = true
            }
            val taunts = updateChainedTaunt(
                delta = delta,
                step = second,
                other = first
            )
            if (taunts) return false
            if (second != null && !second.goesHome()) return false
            first?.releaseStuck()
            if (first != null && !first.goesHome()) return false
            clearPunchCard()
            return true
        }

        /** The sortie's plate drops as the plate card's does, with no volley; the head flies once it is open. */
        private fun startSortieCard() {
            openPlate(headWindow())
            sortieClock = -1f
        }

        /**
         * The sortie: the plate drops; once it is open, it holds open while the head shakes, flies its
         * swing ([WilyMechSortie]) and redocks; then the plate closes. The head is open to shots the whole time. It flies
         * in the half of the room that has no fist: the punching fist sticks in the other half until the plate closes,
         * and the other one is parked over it.
         */
        private fun updateSortie(delta: Float) {
            if (sortieClock < 0f) {
                updateJawPlate(delta)
                if (jawPlate.phase == WilyMechJawPlatePhase.OPEN) sortieClock = 0f
            } else if (sortieClock < WilyMechSortie.DURATION) {
                val shook = sortieClock < WilyMechSortie.SHAKE_DUR
                sortieClock += delta
                if (shook && sortieClock >= WilyMechSortie.SHAKE_DUR)
                    requestToPlaySound(
                        source = SoundAsset.WILY_HEAD_LAUNCH_SOUND,
                        loop = false
                    )
                val dock = dockedBodyCenter(GameObjectPools.fetch(Vector2::class))
                body.setCenter(
                    WilyMechSortie.center(
                        time = sortieClock,
                        room = room,
                        dock = dock,
                        fliesLeft = sortieFliesLeft,
                        out = GameObjectPools.fetch(Vector2::class)
                    )
                )
                if (sortieClock >= WilyMechSortie.DURATION) {
                    body.setCenter(dock)
                    requestToPlaySound(
                        source = SoundAsset.WILY_HEAD_DOCK_SOUND,
                        loop = false
                    )
                    shakeVertically()
                    jawPlate.close()
                }
            } else updateJawPlate(delta)
            setHeadFixtures()
        }

        /**
         * The taunt on its own: the plate opens with no volley, and Wily laughs on his dock. The fists have moved away
         * since the card's tell, as for the mouth orbs: they cover the walls and the line of fire to the head.
         */
        private fun startTauntCard(): Boolean {
            openPlateToTaunt()
            return true
        }

        /** Returns true when the plate closes and the lobbed orb, if any, bursts before the next card strikes. */
        private fun updateTauntCard(delta: Float) =
            updateOpenPlate(delta) && !burstOrbsOutlast(Phase3ConstVals.TAUNT_CARD_BURST_LEAD)

        /**
         * With a lobbed orb the plate opens with the flash and the sound of an attack. The window is the same: the orb
         * goes to the other side of the room, and bounces to Mega Man's wall only after the close.
         */
        private fun openPlateToTaunt() {
            tauntsOpened++
            val interval = if (services.gameState.hardMode) attackPattern.stage.tauntOrbIntervalHard
            else attackPattern.stage.tauntOrbInterval
            if (interval > 0 && tauntsOpened % interval == 0) {
                openPlateForMouthOrbs(WilyMechMouthPattern.LOB_TAUNT)
                requestToPlaySound(
                    source = SoundAsset.WILY_MOUTH_WARM_UP_SOUND,
                    loop = false
                )
            } else jawPlate.openToTaunt(headWindow())
            plateTaunts = true
        }

        /**
         * The taunt inside a ram or a punch card: when the card's last fist sticks in a wall as a step for Mega Man and a
         * taunt is due ([WilyMechAttackPattern.takeTaunt]), the fist holds there and Wily laughs at once. A high
         * ram is a step too: Mega Man wall-jumps up its free end. A fist that sticks in the ground returns as
         * usual, and the taunt comes as a card of its own.
         *
         * @param step the fist that Mega Man climbs; it pulls out as the plate closes
         * @param other the card's other stuck fist, if any; it holds until the card calls `releaseStuck()`
         * @return true while the plate is open: the card waits
         */
        private fun updateChainedTaunt(delta: Float, step: WilyMechFist?, other: WilyMechFist?): Boolean {
            if (!tauntChained) {
                if (step?.stuckInWall != true) return false
                if (other != null && other.state != WilyMechFistState.STUCK) return false
                if (!attackPattern.takeTaunt()) return false
                tauntChained = true
                step.holdStuck()
                other?.holdStuck()
                openPlateToTaunt()
            }
            if (jawPlate.phase == WilyMechJawPlatePhase.CLOSED) return false
            updateJawPlate(delta)
            setHeadFixtures()
            updateMouthOrbs(delta)
            if (plateCloses()) step?.releaseStuck()
            return true
        }

        /** Also in the close after a taunt, which can run into the next card: he laughs until the plate hides him. */
        fun taunting() = tauntChained || (plateTaunts && jawPlate.phase == WilyMechJawPlatePhase.CLOSE) ||
            stateMachines.get(WilyFinalBossPhase.PHASE_3).getCurrentElement() == WilyPhase3State.TAUNT

        /**
         * The head flies its sortie on the phase 1 thrusters: low in the shake and the sweep, higher out and back. At the
         * defeat they sputter and go out.
         */
        fun headThrusterCase() = when {
            defeatClock >= 0f ->
                if (WilyMechHeadFall.flamesShown(headFallClock)) WilyShipThrusterCase.HEAD_HOVER
                else WilyShipThrusterCase.NO_FLAMES

            sortieClock < 0f || sortieClock >= WilyMechSortie.DURATION -> WilyShipThrusterCase.NO_FLAMES
            WilyMechSortie.boosts(sortieClock) -> WilyShipThrusterCase.HEAD_BOOST
            else -> WilyShipThrusterCase.HEAD_HOVER
        }

        /**
         * The plate and its volley ([startPlateCard]). The plate's tell runs in the end of the orbs' pause, so its white
         * flash warns of their launch, and the plate moves only as they launch. Orbs that are shot down bring the plate
         * sooner. A freeze holds the plate, not the orbs. A barrel that breaks in the charge-up fires no orb; the last one
         * to break ends the charge-up.
         */
        private fun updatePlateCard(delta: Float) {
            updateJawPlate(delta)
            setHeadFixtures()
            updateMouthOrbs(delta)
            when (plateVolley) {
                PlateVolleyPhase.NONE -> {}

                PlateVolleyPhase.CHARGE -> {
                    volleyChargeClock += delta
                    if (!firesFromBarrel()) {
                        services.audio.stopSound(SoundAsset.CAPSULE_ORB_CHARGE_UP_SOUND)
                        openPlateForFan()
                    } else if (volleyChargeClock >= WilyCapsuleCannons.CHARGE_UP_SOUND_DURATION) {
                        spawnCannonOrbs()
                        plateVolley = PlateVolleyPhase.OUT
                    }
                }

                PlateVolleyPhase.OUT ->
                    if (timeSinceVolley >= WilyCapsuleCannons.LAUNCH_MUZZLE_DURATION &&
                        timeToOrbLaunch() <= WilyMechJawPlate.TELL_DUR
                    ) {
                        plateVolley = PlateVolleyPhase.NONE
                        openPlate(headWindow())
                    }
            }
        }

        /** Seconds until the last orb of the volley launches; 0 when none waits. */
        private fun timeToOrbLaunch() = maxOf(
            leftOrb?.timeToLaunch() ?: 0f,
            rightOrb?.timeToLaunch() ?: 0f,
            bottomOrb?.timeToLaunch() ?: 0f
        )

        /**
         * The head's damageable fixture is on only while the plate leaves it open to shots. The skull's and the chin's
         * shields stay on, in the sortie too: they end above the damageable box and start under it. The stand-up has its
         * own rule ([setStandUpFixtures]).
         */
        private fun setHeadFixtures() {
            if (standUpShown()) {
                setStandUpFixtures()
                return
            }
            val headOpen = jawPlate.openToShots
            body.forEachFixture { fixture ->
                when {
                    fixture.getType() == FixtureType.DAMAGEABLE -> fixture.setActive(headOpen)
                    plateShields.contains(fixture, true) || plateDamagers.contains(fixture, true) ||
                        headFlameDamagers.contains(fixture, true) || fixture === mouthBarrelShield ->
                        fixture.setActive(false)
                    uncoveredCapsuleShields.contains(fixture, true) ->
                        fixture.setActive(chinShields.contains(fixture, true))
                    else -> fixture.setActive(true)
                }
            }
            placePrintFixtures()
            placePlateFixtures(headOpen)
            val thrusters = selectShipThrusters()
            placeHeadFlameDamagers(
                flame = thrusters.leftPod,
                first = 0
            )
            placeHeadFlameDamagers(
                flame = thrusters.rightPod,
                first = WilyMechHeadFlame.MAX_BOXES
            )
        }

        /**
         * Fits the head's damageable box to what shows of Dr. Wily: in the cube print it ends over the mouth barrel, which
         * then has its shield.
         */
        private fun placePrintFixtures() {
            val frameAboveBody = SHIP_DRAW_ABOVE_BODY * ConstVals.PPM
            val barrelDrop = if (mouthBarrel.isShown) mouthBarrel.dropOn(jawPlate.frame) else null
            WilyCapsuleHitShapes.placeHeadDamageable(
                openForPrint = jawPlate.openForPrint,
                plateFrame = jawPlate.frame,
                barrelDrop = barrelDrop,
                frameAboveBody = frameAboveBody,
                box = headDamageable.rawShape as GameRectangle,
                offset = headDamageable.offsetFromBodyAttachment
            )
            if (!jawPlate.openForPrint || barrelDrop == null) return
            WilyCapsuleHitShapes.placeMouthBarrelShield(
                barrelDrop = barrelDrop,
                frameAboveBody = frameAboveBody,
                box = mouthBarrelShield.rawShape as GameRectangle,
                offset = mouthBarrelShield.offsetFromBodyAttachment
            )
            mouthBarrelShield.setActive(true)
        }

        /**
         * Puts the plate's shields and damagers on the drawn plate, which stays at the dock while the head flies. Off
         * its dock the head can hang level with the plate or in front of it: the shields then leave the rows of the
         * shots at the head free, and only the damagers cover the whole plate.
         */
        private fun placePlateFixtures(headOpen: Boolean) {
            val px = ConstVals.GAME_PX_PER_NES_PX
            val dockFromBody = dockedBodyCenter(GameObjectPools.fetch(Vector2::class)).sub(body.getCenter())
            val docked = dockFromBody.len() <= Phase3ConstVals.DOCKED_REACH * px
            val frameAboveBody = SHIP_DRAW_ABOVE_BODY * ConstVals.PPM
            val drop = WilyMechJawPlate.dropOf(jawPlate.frame)
            for (index in 0 until plateShields.size) {
                val shield = plateShields[index] as Fixture
                val box = shield.rawShape as GameRectangle
                val shieldOn = if (docked) {
                    WilyCapsuleHitShapes.placeJawPlateShield(
                        index = index,
                        drop = drop,
                        headOpen = headOpen && !jawPlate.openForPrint,
                        frameAboveBody = frameAboveBody,
                        box = box,
                        offset = shield.offsetFromBodyAttachment
                    )
                    !headOpen || index != WilyCapsuleHitShapes.JAW_PLATE_CAP
                } else WilyCapsuleHitShapes.placeJawPlateShieldBesideHead(
                    index = index,
                    drop = drop,
                    headDrop = (dockFromBody.y / px).roundToInt(),
                    frameAboveBody = frameAboveBody,
                    box = box,
                    offset = shield.offsetFromBodyAttachment
                )
                shield.offsetFromBodyAttachment.add(dockFromBody)
                shield.setActive(shieldOn)
            }
            placePlateDamagers(
                drop = drop,
                fromBody = dockFromBody
            )
        }

        /** Puts the damagers on the whole drawn plate, dropped [drop] art px from its shut place at [fromBody]. */
        private fun placePlateDamagers(drop: Int, fromBody: Vector2) {
            for (index in 0 until plateDamagers.size) {
                if (index == WilyCapsuleHitShapes.JAW_PLATE_CAP) continue
                val damager = plateDamagers[index] as Fixture
                WilyCapsuleHitShapes.placeJawPlateDamager(
                    index = index,
                    drop = drop,
                    frameAboveBody = SHIP_DRAW_ABOVE_BODY * ConstVals.PPM,
                    box = damager.rawShape as GameRectangle,
                    offset = damager.offsetFromBodyAttachment
                )
                damager.offsetFromBodyAttachment.add(fromBody)
                damager.setActive(true)
            }
        }

        /** Puts the damagers from index [first] on the drawn [flame] of the flying head; a hidden flame has none. */
        private fun placeHeadFlameDamagers(flame: WilyShipThrusterFlame, first: Int) {
            if (!flameShown(flame)) return
            val px = ConstVals.GAME_PX_PER_NES_PX
            val half = WilyShipThrusters.ART_FRAME_PX / 2f
            val boxes = WilyMechHeadFlame.boxes(flame.tier)
            for (index in 0 until boxes.size) {
                val box = boxes[index]
                val damager = headFlameDamagers[first + index] as Fixture
                (damager.rawShape as GameRectangle).setSize(
                    width = (box.right - box.left) * px,
                    height = (box.bottom - box.top) * px
                )
                damager.offsetFromBodyAttachment.set(
                    (flame.anchorX + (box.left + box.right) / 2f - half) * px,
                    (half - flame.anchorY - (box.top + box.bottom) / 2f) * px + SHIP_DRAW_ABOVE_BODY * ConstVals.PPM
                )
                damager.setActive(true)
            }
        }

        /**
         * In the stand-up the capsule hurts on contact and bounces every shot (owner, 2026-12-24): off the jaw plate
         * once it is shut, off the bare capsule before. The plate bounces shots from its first drawn frame, and
         * hurts once it is shut: it flies up from the floor in the dark, with no warning. The `BODY` fixtures stay off: the boss takes no damage here, and a bullet that touches the
         * body of an entity it cannot damage is destroyed instead of bounced.
         */
        private fun setStandUpFixtures() {
            val plateShut = WilyMechStandUp.plateShut(phaseTransitionHandler.standUpClock)
            body.forEachFixture { fixture ->
                when {
                    plateShields.contains(fixture, true) || plateDamagers.contains(fixture, true) ||
                        headFlameDamagers.contains(fixture, true) || fixture === mouthBarrelShield ->
                        fixture.setActive(false)
                    uncoveredCapsuleShields.contains(fixture, true) -> fixture.setActive(!plateShut)
                    else -> fixture.setActive(
                        fixture.getType() == FixtureType.SHIELD || fixture.getType() == FixtureType.DAMAGER
                    )
                }
            }
            if (mechLightFrame() != WilyMechPose.LYING_SILHOUETTE_FRAME) placeStandUpPlateFixtures(plateShut)
        }

        /** Puts the plate's fixtures on the drawn plate ([standUpPlateFromShut]), the cap and the damagers once it is shut. */
        private fun placeStandUpPlateFixtures(plateShut: Boolean) {
            val fromShut = standUpPlateFromShut(GameObjectPools.fetch(Vector2::class))
            for (index in 0 until plateShields.size) {
                val shield = plateShields[index] as Fixture
                WilyCapsuleHitShapes.placeJawPlateShield(
                    index = index,
                    drop = 0,
                    headOpen = false,
                    frameAboveBody = SHIP_DRAW_ABOVE_BODY * ConstVals.PPM,
                    box = shield.rawShape as GameRectangle,
                    offset = shield.offsetFromBodyAttachment
                )
                shield.offsetFromBodyAttachment.add(fromShut)
                shield.setActive(plateShut || index != WilyCapsuleHitShapes.JAW_PLATE_CAP)
            }
            if (plateShut) placePlateDamagers(
                drop = 0,
                fromBody = fromShut
            )
        }

        /** True in the plate card until its plate opens: the only time the cannons show. */
        fun cannonsShown() = plateVolley != PlateVolleyPhase.NONE

        fun volleyPending() = plateVolley == PlateVolleyPhase.CHARGE

        /** The charge-up's progress, 0 to 1, from the plate card's start to the volley. */
        fun getCannonTimeRatio() = (volleyChargeClock / WilyCapsuleCannons.CHARGE_UP_SOUND_DURATION).coerceIn(0f, 1f)

        /**
         * Flies a volley out of the holes of the whole barrels; the bottom barrel exists only in hard mode. Each orb
         * flies to its pause point, then waits its delay and launches at Mega Man by itself; all launch
         * [Phase2ConstVals.ORB_PAUSE_DURATION] after the latest arrival. The pause points keep their place from the
         * head's center, not from the holes.
         */
        private fun spawnCannonOrbs() {
            val center = body.getCenter()

            val leftHole = GameObjectPools.fetch(Vector2::class).set(
                center.x - WilyCapsuleCannons.SIDE_HOLE_X,
                center.y + WilyCapsuleCannons.SIDE_HOLE_Y
            )
            val rightHole = GameObjectPools.fetch(Vector2::class).set(
                center.x + WilyCapsuleCannons.SIDE_HOLE_X,
                center.y + WilyCapsuleCannons.SIDE_HOLE_Y
            )
            val bottomHole = GameObjectPools.fetch(Vector2::class).set(
                center.x,
                center.y + WilyCapsuleCannons.BOTTOM_HOLE_Y
            )

            val cannonY = center.y + Phase2ConstVals.CANNON_OFFSET_Y * ConstVals.PPM
            val leftTarget = GameObjectPools.fetch(Vector2::class).set(
                center.x - Phase3ConstVals.ORB_PAUSE_OFFSET_X * ConstVals.PPM,
                cannonY + Phase2ConstVals.ORB_FLYOUT_OFFSET_Y * ConstVals.PPM
            )
            val rightTarget = GameObjectPools.fetch(Vector2::class).set(
                center.x + Phase3ConstVals.ORB_PAUSE_OFFSET_X * ConstVals.PPM,
                cannonY + Phase2ConstVals.ORB_FLYOUT_OFFSET_Y * ConstVals.PPM
            )
            val bottomTarget = GameObjectPools.fetch(Vector2::class).set(
                center.x,
                center.y - (Phase3ConstVals.CANNON_BOTTOM_OFFSET_Y - Phase3ConstVals.ORB_FLYOUT_BOTTOM_Y) * ConstVals.PPM
            )

            val firesLeft = !phase2Handler.barrelBroken(-1)
            val firesRight = !phase2Handler.barrelBroken(1)
            val firesBottom = !phase2Handler.barrelBroken(0)
            if (!firesLeft && !firesRight && !firesBottom) return
            val leftFlight = orbFlyOutTime(
                from = leftHole,
                to = leftTarget
            )
            val rightFlight = orbFlyOutTime(
                from = rightHole,
                to = rightTarget
            )
            val bottomFlight = orbFlyOutTime(
                from = bottomHole,
                to = bottomTarget
            )
            var lastArrival = 0f
            if (firesLeft) lastArrival = maxOf(lastArrival, leftFlight)
            if (firesRight) lastArrival = maxOf(lastArrival, rightFlight)
            if (firesBottom) lastArrival = maxOf(lastArrival, bottomFlight)

            if (firesLeft) leftOrb = spawnCapsuleOrb(
                position = leftHole,
                target = leftTarget,
                delay = Phase2ConstVals.ORB_PAUSE_DURATION + lastArrival - leftFlight,
                launchSpeed = orbLaunchSpeed(),
                steersAroundPlatforms = false
            )
            if (firesRight) rightOrb = spawnCapsuleOrb(
                position = rightHole,
                target = rightTarget,
                delay = Phase2ConstVals.ORB_PAUSE_DURATION + lastArrival - rightFlight,
                launchSpeed = orbLaunchSpeed(),
                steersAroundPlatforms = false
            )
            if (firesBottom) bottomOrb = spawnCapsuleOrb(
                position = bottomHole,
                target = bottomTarget,
                delay = Phase2ConstVals.ORB_PAUSE_DURATION + lastArrival - bottomFlight,
                launchSpeed = orbLaunchSpeed(),
                steersAroundPlatforms = false
            )

            timeSinceVolley = 0f
            requestToPlaySound(
                source = SoundAsset.CAPSULE_ORB_LAUNCH_SOUND,
                loop = false
            )
        }

        /** Phase 3 ends: the orbs that have not launched pop where they are; launched orbs fly on. */
        fun popUnlaunchedOrbs() {
            if (leftOrb.waitsToLaunch()) leftOrb!!.pop()
            if (rightOrb.waitsToLaunch()) rightOrb!!.pop()
            if (bottomOrb.waitsToLaunch()) bottomOrb!!.pop()
            leftOrb = null
            rightOrb = null
            bottomOrb = null
        }

        /**
         * The last hit: the attacks end and the fists hurt nobody at once, and explode one after the other. The plate
         * drops open, a head in its sortie falls ([startHeadFall]), and then the mech breaks up ([WilyMechBreakup]).
         */
        fun startDefeat() {
            GameLogger.debug(TAG, "Phase3Handler: startDefeat()")
            startHeadFall()
            val debris = MegaEntityFactory.fetch(WilyShipDebris::class)!!
            debris.spawn(props(ConstKeys.ROOM pairTo room))
            defeatDebris = debris
            clearPunchCard()
            clearAirAttacks()
            jawPlate.hangOpen()
            defeatClock = 0f
            startBreakup()
            fistsExploded = 0
            leftFist?.let { makeHarmless(it) }
            rightFist?.let { makeHarmless(it) }
            explodeDueFists()
        }

        /** Does nothing before the defeat. */
        fun updateDefeat(delta: Float) {
            if (defeatClock < 0f) return
            clock += delta
            defeatClock += delta
            updateJawPlate(delta)
            mouthBarrel.update(
                delta = delta,
                wanted = false
            )
            explodeDueFists()
            updateHeadFall(delta)
            mechDestruction?.time = defeatClock
            playDueBeats()
        }

        /** Reads the place of the head's fall, so it runs after [startHeadFall]. */
        private fun startBreakup() {
            val falls = headFallClock >= 0f
            val skullCenter = GameObjectPools.fetch(Vector2::class)
            if (falls) skullCenter.set(headLanding).add(0f, SHIP_DRAW_ABOVE_BODY * ConstVals.PPM)
            else WilyMechPose.dockedHeadCenter(
                room = room,
                out = skullCenter
            )
            skullDelay = if (falls) WilyMechBreakup.skullDelay(headFallDuration()) else 0f
            rupturesPlayed = 0
            beatsPlayedUntil = 0f
            defeatTimer.resetDuration(WilyMechBreakup.WILY_EXIT_TIME + skullDelay)
            val destruction = MegaEntityFactory.fetch(WilyMechDestruction::class)!!
            destruction.spawn(
                props(
                    ConstKeys.ROOM pairTo room,
                    ConstKeys.POSITION pairTo skullCenter,
                    ConstKeys.DELAY pairTo skullDelay,
                    WilyMechDestruction.GROUNDED pairTo falls,
                    WilyMechDestruction.HEAD_OVER_PLATE pairTo headOverPlate()
                )
            )
            mechDestruction = destruction
        }

        private fun skullTime() = WilyMechBreakup.skullTime(
            time = defeatClock,
            skullDelay = skullDelay
        )

        /** True from the first rupture on: the ruptures take the place of the stock explosions. */
        fun rupturing() = defeatClock >= WilyMechBreakup.FIRST_RUPTURE_TIME

        /** True when [part] has started to crack at the defeat: [WilyMechDestruction] draws it from then on. */
        fun brokenUp(part: WilyMechBreakupPart) = defeatClock >= 0f &&
            (if (part == WilyMechBreakupPart.HEAD) skullTime() else defeatClock) >= part.splitTime

        fun spikeGone(right: Boolean) = defeatClock >=
            if (right) WilyMechBreakup.RIGHT_SPIKE_GONE_TIME else WilyMechBreakup.LEFT_SPIKE_GONE_TIME

        fun headBlownUp() = defeatClock >= 0f && skullTime() >= WilyMechBreakup.NOVA_TIME

        /** The scraps, the sounds and the shakes of the break-up, each once as the defeat's clock passes it. */
        private fun playDueBeats() {
            while (rupturesPlayed < WilyMechBreakup.RUPTURE_COUNT) {
                val start = WilyMechBreakup.ruptureTime(
                    index = rupturesPlayed,
                    skullDelay = skullDelay
                )
                if (defeatClock < start) break
                playRupture(rupturesPlayed++)
            }
            if (beatDue(WilyMechBreakupPart.PLATE.releaseTime))
                requestToPlaySound(
                    source = SoundAsset.WILY_BARREL_BREAK_SOUND,
                    loop = false
                )
            if (beatDue(WilyMechBreakupPart.BODY.releaseTime)) {
                requestToPlaySound(
                    source = SoundAsset.WILY_GROUND_SMASH_SOUND,
                    loop = false
                )
                shakeVertically()
            }
            if (beatDue(WilyMechBreakup.BARRELS_GONE_TIME + skullDelay)) phase2Handler.blowBarrelsOff()
            if (beatDue(WilyMechBreakup.NOVA_TIME + skullDelay)) blowHeadUp()
            for (step in 0 until Phase3ConstVals.NOVA_SHAKE_STEPS.size) {
                val start = WilyMechBreakup.NOVA_TIME + skullDelay + step * Phase3ConstVals.NOVA_SHAKE_STEP_GAP
                if (beatDue(start)) shakeForNova(Phase3ConstVals.NOVA_SHAKE_STEPS[step])
            }
            beatsPlayedUntil = defeatClock
        }

        private fun beatDue(time: Float) = beatsPlayedUntil < time && defeatClock >= time

        private fun playRupture(index: Int) {
            val skull = shipDrawCenter(GameObjectPools.fetch(Vector2::class))
            val px = ConstVals.GAME_PX_PER_NES_PX
            val artPlace = WilyMechBreakup.rupturePlace(
                index = index,
                skullX = (skull.x - room.getX()) / px,
                skullY = (room.getMaxY() - skull.y) / px,
                out = GameObjectPools.fetch(Vector2::class)
            )
            val place = WilyMechFistMotion.toGame(
                room = room,
                artX = artPlace.x,
                artY = artPlace.y,
                out = GameObjectPools.fetch(Vector2::class)
            )
            val field = defeatDebris!!.field
            field.spawnEffect(
                effect = WilyShipBreakupEffect.SPARK,
                x = place.x,
                y = place.y
            )
            field.spawnJunkBurst(
                count = Phase3ConstVals.RUPTURE_JUNK,
                x = place.x,
                y = place.y
            )
            requestToPlaySound(
                source = SoundAsset.EXPLOSION_2_SOUND,
                loop = false
            )
        }

        /** The heaviest moment of the fight: the nova, with the ship's bomb and a fist's explosion as one sound. */
        private fun blowHeadUp() {
            GameLogger.debug(TAG, "Phase3Handler: blowHeadUp()")
            val center = shipDrawCenter(GameObjectPools.fetch(Vector2::class))
            for (side in -1..1 step 2) defeatDebris!!.field.spawnJunkBurst(
                count = Phase3ConstVals.NOVA_JUNK,
                x = center.x + side * Phase3ConstVals.NOVA_JUNK_X * ConstVals.GAME_PX_PER_NES_PX,
                y = center.y
            )
            services.audio.playSound(
                key = SoundAsset.WILY_BOMB_BLAST_SOUND,
                loop = false
            )
            services.audio.playSound(
                key = SoundAsset.WILY_FIST_EXPLOSION_SOUND,
                loop = false
            )
        }

        private fun shakeForNova(artPx: Float) {
            val amount = artPx * ConstVals.GAME_PX_PER_NES_PX / ConstVals.PPM
            services.events.submitEvent(
                Event(
                    key = EventType.SHAKE_CAM,
                    properties = props(
                        ConstKeys.DURATION pairTo Phase3ConstVals.NOVA_SHAKE_STEP_DUR,
                        ConstKeys.INTERVAL pairTo 0f,
                        ConstKeys.X pairTo amount,
                        ConstKeys.Y pairTo amount
                    )
                )
            )
        }

        /**
         * True while the head, its flames, its damage and its barrels draw over the jaw plate: in the sweep of the
         * sortie, which starts and ends where the head and the plate do not touch, and in a fall out of the sweep.
         */
        fun headOverPlate() = headFallsOverPlate || WilyMechSortie.sweeps(sortieClock)

        /**
         * Reads the sortie's clock, so it runs before [clearPunchCard]. Behind the plate, a fall straight down would
         * leave the head on the floor behind it, so it falls clear of the plate.
         */
        private fun startHeadFall() {
            headFallClock = -1f
            headFallsOverPlate = WilyMechSortie.sweeps(sortieClock)
            if (sortieClock < 0f || sortieClock >= WilyMechSortie.DURATION) return
            val dock = dockedBodyCenter(GameObjectPools.fetch(Vector2::class))
            if (sortieClock < WilyMechSortie.SHAKE_DUR) {
                body.setCenter(dock)
                return
            }
            headFallClock = 0f
            body.getCenter(headFallStart)
            val side = if (sortieFliesLeft) -1f else 1f
            headLanding.set(
                if (headFallsOverPlate) headFallStart.x
                else dock.x + side * WilyMechSortie.SWEEP_END_OFFSET_X * ConstVals.PPM,
                dock.y - WilyMechHeadFall.LANDING_DROP * ConstVals.GAME_PX_PER_NES_PX
            )
        }

        private fun updateHeadFall(delta: Float) {
            if (headFallClock < 0f) return
            val fallDuration = headFallDuration()
            val before = headFallClock
            headFallClock += delta
            body.setCenter(
                WilyMechHeadFall.center(
                    time = headFallClock,
                    start = headFallStart,
                    landing = headLanding,
                    out = GameObjectPools.fetch(Vector2::class)
                )
            )
            val sparkInterval = WilyMechHeadFall.SPARK_INTERVAL
            val sparks = headFallClock < WilyMechHeadFall.SPUTTER_DUR &&
                (before / sparkInterval).toInt() != (headFallClock / sparkInterval).toInt()
            if (sparks) sparkEngines()
            if (before < fallDuration && headFallClock >= fallDuration) landHead()
        }

        private fun sparkEngines() {
            val topLeft = capsuleFrameTopLeft(GameObjectPools.fetch(Vector2::class))
            val px = ConstVals.GAME_PX_PER_NES_PX
            for (nozzle in 0..1) defeatDebris!!.field.spawnEffect(
                effect = WilyShipBreakupEffect.SPARK,
                x = topLeft.x + WilyCapsuleFx.NOZZLES[nozzle * 2] * px,
                y = topLeft.y - WilyCapsuleFx.NOZZLES[nozzle * 2 + 1] * px
            )
        }

        private fun landHead() {
            GameLogger.debug(TAG, "Phase3Handler: landHead()")
            shakeVertically()
            requestToPlaySound(
                source = SoundAsset.WILY_GROUND_SMASH_SOUND,
                loop = false
            )
            val floor = WilyMechFistMotion.toGame(
                room = room,
                artX = 0f,
                artY = WilyMechFistMotion.FLOOR_Y,
                out = GameObjectPools.fetch(Vector2::class)
            )
            val field = defeatDebris!!.field
            field.spawnBurst(
                direction = WilyShipBurstDirection.NW,
                x = headLanding.x,
                y = floor.y
            )
            field.spawnBurst(
                direction = WilyShipBurstDirection.NE,
                x = headLanding.x,
                y = floor.y
            )
            field.spawnJunkBurst(
                count = Phase3ConstVals.HEAD_LANDING_JUNK,
                x = headLanding.x,
                y = floor.y
            )
        }

        private fun headFallDuration() = WilyMechHeadFall.duration(
            start = headFallStart,
            landing = headLanding
        )

        fun fallenHeadBurns() = headFallClock >= 0f && headFallClock >= headFallDuration() && !headBlownUp()

        /**
         * The end of the defeat, as Dr. Wily flies out of the nova: nothing of the mech stands, and the nova and the last
         * pieces play on without the boss.
         */
        fun endBreakup() {
            GameLogger.debug(TAG, "Phase3Handler: endBreakup()")
            defeatClock = maxOf(defeatClock, WilyMechBreakup.WILY_EXIT_TIME + skullDelay)
            playDueBeats()
            mechDestruction!!.time = defeatClock
            mechDestruction!!.release()
            mechDestruction = null
            defeatDebris!!.release()
            defeatDebris = null
        }

        /**
         * The left fist explodes at once, the right one after it, or at once when it is alone. Both stay in their fields:
         * an exploded fist lives until the end of the tick, and only [reset] may take its [turnOffFixtures] away.
         */
        private fun explodeDueFists() {
            while (fistsExploded < 2) {
                val fist = if (fistsExploded == 0) leftFist else rightFist
                val explodesAtOnce = fistsExploded == 0 || leftFist == null
                if (!explodesAtOnce && defeatClock < Phase3ConstVals.DEFEAT_FIST_INTERVAL) return
                fistsExploded++
                if (fist == null || !fist.existenceState.liveAfterUpdate) continue
                if (fist.existenceState.liveNow) fist.explode() else fist.destroy()
            }
        }

        private fun makeHarmless(fist: WilyMechFist) {
            fist.body.preProcess.put(ConstKeys.DEFEATED, turnOffFixtures)
            turnOffFixtures(fist.body)
        }

        private fun destroyFist(fist: WilyMechFist?) {
            if (fist == null) return
            fist.body.preProcess.remove(ConstKeys.DEFEATED)
            fist.destroy()
        }

        override fun reset() {
            GameLogger.debug(TAG, "Phase3Handler: reset()")
            jawPlate.reset()
            attackPattern.reset()
            plateTaunts = false
            tauntsOpened = 0
            damageLevel = 0
            clock = 0f
            defeatClock = -1f
            cardStarted = false
            headFallClock = -1f
            headFallsOverPlate = false
            defeatDebris?.let { if (it.existenceState.liveAfterUpdate) it.destroy() }
            defeatDebris = null
            mechDestruction?.let { if (it.existenceState.liveAfterUpdate) it.destroy() }
            mechDestruction = null
            clearPunchCard()
            clearAirAttacks()
            mouthBarrel.reset()
            destroyFist(leftFist)
            leftFist = null
            destroyFist(rightFist)
            rightFist = null
            leftOrb?.destroy()
            leftOrb = null
            rightOrb?.destroy()
            rightOrb = null
            bottomOrb?.destroy()
            bottomOrb = null
            timeSinceVolley = WilyCapsuleCannons.LAUNCH_MUZZLE_DURATION
            breakFaceTimer.setToEnd()
        }
    }

    object PhaseTransitionConstVals {
        const val EXPLODE_DUR = 3f
        const val FLY_UP_SPEED = 16f
        const val DROP_DOWN_SPEED = 8f
        const val CAPSULE_LANDING_OFFSET_Y = 1.5f
    }

    private inner class PhaseTransitionHandler : Updatable, Resettable {

        var active = false
        var state = WilyPhaseTransState.INIT

        val explodeTimer = Timer(PhaseTransitionConstVals.EXPLODE_DUR)

        val planeBodyTarget = Vector2()

        /** True in the transition out of phase 1: the ship breaks up, flies up, and its wreck falls and breaks. */
        var inShipBreakup = false
            private set

        /** The drawn stage of the breaking ship, 0 (the hover pose) to [WilyShipBreakup.LAST_STAGE]. */
        var breakupStage = 0
            private set

        /** Seconds since the transition started: the clock of the ship's flames and shake. */
        var breakupClock = 0f
            private set

        private val breakupTimeline = WilyShipBreakupTimeline(WilyShipBreakup.BREAKUP_EVENTS)
        private val burstSoundGate = WilyShipBurstSoundGate()
        private val fireBreakupEvent: (WilyShipBreakupEvent) -> Unit = { onBreakupEvent(it) }
        private val flyUpSmokeTimer = Timer(WilyShipBreakup.FLY_UP_SMOKE_DELAY)
        private var flyUpSmokeIndex = 0
        private var debris: WilyShipDebris? = null
        private var planeBody: WilyPlaneBody? = null
        private var wreckBroken = false
        private val onWreckBroken: () -> Unit = { wreckBroken = true }
        private val capsuleDelayTimer = Timer(WilyShipBreakup.CAPSULE_DELAY)

        /**
         * True in the transition out of phase 2: the mech stands up ([WilyMechStandUp]). The boss is in phase 3 from
         * its start; the capsule hurts and bounces shots all the time, and nothing damages it but its barrels. No lock,
         * no controller change and no music call (owner, 2026-12-18).
         */
        var inStandUp = false
            private set

        /** Seconds since the stand-up started. */
        var standUpClock = 0f
            private set

        private val driftFrom = Vector2()
        private val dockCenter = Vector2()

        fun start() {
            GameLogger.debug(TAG, "PhaseTransitionHandler: start()")
            active = true
            explodeTimer.reset()
            body.physics.velocity.setZero()
            state = WilyPhaseTransState.INIT
            inShipBreakup = currentPhase == WilyFinalBossPhase.PHASE_1
            inStandUp = currentPhase == WilyFinalBossPhase.PHASE_2
            if (inShipBreakup) startShipBreakup()
            if (inStandUp) startStandUp()
        }

        /** The boss turns to phase 3 at once; the capsule then drifts from where phase 2 left it to the dock. */
        private fun startStandUp() {
            standUpClock = 0f
            driftFrom.set(body.getCenter())
            startNextPhase()
            phase3Handler.dockedBodyCenter(dockCenter)
            body.setCenter(driftFrom)
            phase3Handler.spawnStandUpFists()
        }

        /** The first tick can run before the queued spawn of the fists, so they are placed only from the rise on. */
        private fun updateStandUp(delta: Float) {
            val from = standUpClock
            standUpClock += delta
            val to = standUpClock
            body.physics.velocity.setZero()
            phase3Handler.updateBreakFace(delta)

            if (!WilyMechStandUp.plateShut(to)) {
                if (damageTimer.isFinished()) damageTimer.reset()
            } else if (WilyMechStandUp.beatIn(
                time = WilyMechStandUp.PLATE_SHUT_TIME,
                from = from,
                to = to
            )) {
                damageTimer.setToEnd()
                requestToPlaySound(
                    source = SoundAsset.WILY_JAW_SHUT_SOUND,
                    loop = false
                )
            }

            body.setCenter(
                x = driftFrom.x + (dockCenter.x - driftFrom.x) * WilyMechStandUp.driftXRatio(to),
                y = driftFrom.y + (dockCenter.y - driftFrom.y) * WilyMechStandUp.driftYRatio(to)
            )
            phase2Handler.moveArmBreakup(driftFrom)

            for (heave in 0 until WilyMechStandUp.HEAVES)
                if (WilyMechStandUp.beatIn(
                    time = WilyMechStandUp.heaveStart(heave),
                    from = from,
                    to = to
                )) {
                    shakeVertically()
                    requestToPlaySound(
                        source = SoundAsset.WILY_MECH_HEAVE_SOUND,
                        loop = false
                    )
                }
            if (WilyMechStandUp.beatIn(
                time = WilyMechStandUp.DOCK_TIME,
                from = from,
                to = to
            ))
                requestToPlaySound(
                    source = SoundAsset.WILY_HEAD_DOCK_SOUND,
                    loop = false
                )
            updateBarrels(
                from = from,
                to = to
            )
            if (WilyMechStandUp.beatIn(
                time = WilyMechStandUp.LIT_TIME,
                from = from,
                to = to
            ))
                requestToPlaySound(
                    source = SoundAsset.WILY_MECH_LIT_SOUND,
                    loop = false
                )
            if (to >= WilyMechStandUp.RISE_START) phase3Handler.placeStandUpFists()
            updateSmash(
                from = from,
                to = to
            )
            if (WilyMechStandUp.beatIn(
                time = WilyMechStandUp.FIST_POWER_ON_TIME,
                from = from,
                to = to
            ))
                requestToPlaySound(
                    source = SoundAsset.WILY_FIST_POWER_ON_SOUND,
                    loop = false
                )

            if (to >= WilyMechStandUp.END) state = WilyPhaseTransState.END
        }

        /**
         * The stand-up undoes what phase 2 did to the barrels: those that it broke blink in from
         * [WilyMechStandUp.BARRELS_BLINK_TIME], as a respawn does, and at [WilyMechStandUp.BARRELS_MENDED_TIME] its
         * damage is gone, with one complete sound. The hits of the stand-up itself stay. The beat of the end falls in
         * the tick that covers it, so the mend is done before the stand-up ends, however long a tick is.
         */
        private fun updateBarrels(from: Float, to: Float) {
            if (WilyMechStandUp.beatIn(
                time = WilyMechStandUp.BARRELS_MENDED_TIME,
                from = from,
                to = to
            )) {
                if (phase2Handler.mendBarrels()) requestToPlaySound(
                    source = SoundAsset.WILY_BARREL_MEND_SOUND,
                    loop = false
                )
            } else if (to > WilyMechStandUp.BARRELS_BLINK_TIME && to < WilyMechStandUp.BARRELS_MENDED_TIME)
                phase2Handler.blinkBarrelsIn(to - WilyMechStandUp.BARRELS_BLINK_TIME)
        }

        /**
         * The blows of the fists, after the fists are placed for this tick. Each one breaks what is in the room at that
         * moment, so a platform that is gone already changes nothing, and nothing has to be kept or reset. What breaks
         * drops whoever stands on it; no blow hurts.
         */
        private fun updateSmash(from: Float, to: Float) {
            if (WilyMechStandUp.beatIn(
                time = WilyMechStandUp.PLATFORM_HIT_TIME,
                from = from,
                to = to
            ) && breakPlatforms())
                requestToPlaySound(
                    source = SoundAsset.WILY_PLATFORM_SMASH_SOUND,
                    loop = false
                )

            if (WilyMechStandUp.beatIn(
                time = WilyMechStandUp.FLOOR_HIT_TIME,
                from = from,
                to = to
            )) {
                breakGrounds(withWallSteps = false)
                keepFloorGround()
                hitGround(groundFlattened = true)
            }
            if (WilyMechStandUp.beatIn(
                time = WilyMechStandUp.FLOOR_LIFT_TIME,
                from = from,
                to = to
            )) phase3Handler.liftFistsFromGround()

            if (WilyMechStandUp.beatIn(
                time = WilyMechStandUp.WALL_STEP_HIT_TIME,
                from = from,
                to = to
            )) {
                breakGrounds(withWallSteps = true)
                hitGround(groundFlattened = false)
            }
            if (WilyMechStandUp.beatIn(
                time = WilyMechStandUp.WALL_STEP_LIFT_TIME,
                from = from,
                to = to
            ))
                phase3Handler.liftFistsFromGround()
        }

        private fun hitGround(groundFlattened: Boolean) {
            phase3Handler.smashGround(groundFlattened)
            requestToPlaySound(
                source = SoundAsset.WILY_GROUND_SMASH_SOUND,
                loop = false
            )
            shakeVertically()
        }

        /** Breaks the arena platforms in the room. Returns false when none was left. */
        private fun breakPlatforms(): Boolean {
            var platformBroken = false
            val platforms = MegaGameEntities.getOfTag(WilyArenaPlatform.TAG).orderedItems()
            for (i in 0 until platforms.size) {
                val platform = platforms[i] as WilyArenaPlatform
                if (!platform.existenceState.liveAfterUpdate || !room.contains(platform.body.getCenter())) continue
                platform.breakApart()
                platformBroken = true
            }
            return platformBroken
        }

        private fun breakGrounds(withWallSteps: Boolean) {
            val grounds = MegaGameEntities.getOfTag(WilyArenaGround.TAG).orderedItems()
            for (i in 0 until grounds.size) {
                val ground = grounds[i] as WilyArenaGround
                if (!ground.existenceState.liveAfterUpdate || !room.contains(ground.body.getCenter())) continue
                if (ground.isWallStep && !withWallSteps) continue
                ground.breakApart()
            }
        }

        private fun startShipBreakup() {
            breakupStage = 0
            breakupClock = 0f
            breakupTimeline.reset()
            burstSoundGate.reset()
            flyUpSmokeTimer.reset()
            flyUpSmokeIndex = 0
            wreckBroken = false
            capsuleDelayTimer.reset()
            val debris = MegaEntityFactory.fetch(WilyShipDebris::class)!!
            debris.spawn(props(ConstKeys.ROOM pairTo room))
            this.debris = debris
        }

        /** True when the ship shows the hitboxes of [breakupStage]: the break-up and the fly-up, not the pause. */
        fun breakupHitboxesShown() = inShipBreakup &&
            (state == WilyPhaseTransState.INIT ||
                (state == WilyPhaseTransState.FLY_UP && body.getY() <= room.getMaxY()))

        /** A phase that a transition reaches is no start-phase spawn: END clears [initSequence], the ready gate. */
        override fun update(delta: Float) {
            if (inShipBreakup) breakupClock += delta
            if (inStandUp && state != WilyPhaseTransState.END) {
                updateStandUp(delta)
                return
            }
            when (state) {
                WilyPhaseTransState.INIT -> {
                    body.physics.velocity.setZero()
                    burstSoundGate.update(delta)
                    breakupTimeline.update(
                        delta = delta,
                        fire = fireBreakupEvent
                    )

                    explodeTimer.update(delta)
                    if (explodeTimer.isFinished()) {
                        GameLogger.debug(TAG, "PhaseTransitionHandler: EXPLODING -> FLY_UP")
                        state = WilyPhaseTransState.FLY_UP
                    }
                }

                WilyPhaseTransState.FLY_UP -> {
                    body.physics.velocity.set(0f, PhaseTransitionConstVals.FLY_UP_SPEED * ConstVals.PPM)
                    leaveFlyUpSmoke(delta)

                    if (body.getY() - 10f * ConstVals.PPM > room.getMaxY()) {
                        GameLogger.debug(TAG, "PhaseTransitionHandler: FLY_UP -> PAUSE")

                        body.setCenter(spawnCenter.x, room.getMaxY() + body.getHeight())
                        body.physics.velocity.setZero()

                        state = WilyPhaseTransState.PAUSE
                        spawnPlaneBody()
                    }
                }

                WilyPhaseTransState.PAUSE -> {
                    damageTimer.setToEnd()

                    if (pauseFinished(delta)) {
                        GameLogger.debug(TAG, "PhaseTransitionHandler: PAUSE -> DROP_DOWN")
                        body.setCenter(spawnCenter.x, room.getMaxY() + body.getHeight())
                        state = WilyPhaseTransState.POST_PAUSE
                        // Go ahead and start the next phase before dropping down so that the animations
                        // are updated to use the next phase
                        startNextPhase()
                    }
                }

                WilyPhaseTransState.POST_PAUSE -> {
                    phase2Handler.updateAnchors()

                    body.physics.velocity.set(0f, -PhaseTransitionConstVals.DROP_DOWN_SPEED * ConstVals.PPM)

                    val landingY = spawnCenter.y + PhaseTransitionConstVals.CAPSULE_LANDING_OFFSET_Y * ConstVals.PPM
                    if (body.getCenter().y <= landingY) {
                        GameLogger.debug(TAG, "PhaseTransitionHandler: DROP_DOWN complete, starting next phase")

                        body.setCenter(
                            x = spawnCenter.x,
                            y = landingY
                        )
                        body.physics.velocity.setZero()

                        state = WilyPhaseTransState.END
                    }
                }

                WilyPhaseTransState.END -> {
                    active = false
                    initSequence = false
                    if (inShipBreakup) {
                        debris?.release()
                        debris = null
                        planeBody = null
                        inShipBreakup = false
                    }
                    val stoodUp = inStandUp
                    inStandUp = false
                    startNextHealthPhaseGroup()
                    if (stoodUp) phase3Handler.startFight()
                }
            }
        }

        /** After phase 1, the capsule drops [WilyShipBreakup.CAPSULE_DELAY] after the wreck's final break. */
        private fun pauseFinished(delta: Float): Boolean {
            if (!wreckBroken) return false
            capsuleDelayTimer.update(delta)
            return capsuleDelayTimer.isFinished()
        }

        private fun onBreakupEvent(event: WilyShipBreakupEvent) {
            val origin = shipDrawCenter(GameObjectPools.fetch(Vector2::class))
            debris!!.field.spawnEvent(
                event = event,
                originX = origin.x,
                originY = origin.y
            )
            val sound = burstSoundGate.soundFor(event)
            if (sound != null) requestToPlaySound(
                source = sound,
                loop = false
            )
            when (event.type) {
                WilyShipBreakupEventType.STAGE -> breakupStage = event.stage
                WilyShipBreakupEventType.BURST, WilyShipBreakupEventType.SPARK, WilyShipBreakupEventType.BLOWOUT,
                WilyShipBreakupEventType.JUNK_BURST -> {}

                else -> throw IllegalStateException("The ship break-up has no ${event.type} event")
            }
        }

        private fun leaveFlyUpSmoke(delta: Float) {
            flyUpSmokeTimer.update(delta)
            if (!flyUpSmokeTimer.isFinished()) return
            flyUpSmokeTimer.reset()
            val origin = shipDrawCenter(GameObjectPools.fetch(Vector2::class))
            val px = ConstVals.GAME_PX_PER_NES_PX
            debris!!.field.spawnEffect(
                effect = WilyShipBreakupEffect.SMOKE,
                x = origin.x + WilyShipBreakup.FLY_UP_SMOKE_XS[flyUpSmokeIndex] * px,
                y = origin.y + WilyShipBreakup.FLY_UP_SMOKE_Y * px
            )
            flyUpSmokeIndex = (flyUpSmokeIndex + 1) % WilyShipBreakup.FLY_UP_SMOKE_XS.size
        }

        private fun spawnPlaneBody() {
            GameLogger.debug(TAG, "spawnPlaneBody()")
            val planeBody = MegaEntityFactory.fetch(WilyPlaneBody::class)!!
            planeBody.spawn(
                props(
                    ConstKeys.TARGET pairTo planeBodyTarget,
                    ConstKeys.POSITION pairTo body.getCenter(),
                    ConstKeys.PARENT pairTo debris!!,
                    ConstKeys.RUNNABLE pairTo onWreckBroken
                )
            )
            this.planeBody = planeBody
        }

        /** Destroys the debris and the wreck of a break-up that has not ended. */
        private fun destroyBreakupEntities() {
            debris?.let { if (it.existenceState.liveAfterUpdate) it.destroy() }
            debris = null
            planeBody?.let { if (it.existenceState.liveAfterUpdate) it.destroy() }
            planeBody = null
        }

        override fun reset() {
            GameLogger.debug(TAG, "PhaseTransitionHandler: reset()")
            state = WilyPhaseTransState.INIT
            active = false
            explodeTimer.reset()
            destroyBreakupEntities()
            inStandUp = false
            standUpClock = 0f
            inShipBreakup = false
            breakupStage = 0
            breakupClock = 0f
            wreckBroken = false
        }
    }

    private interface PhaseHandler : Initializable, Resettable {

        fun buildBody(body: Body)
    }

    private fun buildStateMachines() {
        stateMachines.put(WilyFinalBossPhase.PHASE_1, phase1Handler.buildStateMachine())
        stateMachines.put(WilyFinalBossPhase.PHASE_2, phase2Handler.buildStateMachine())
        stateMachines.put(WilyFinalBossPhase.PHASE_3, phase3Handler.buildStateMachine())
    }
}
