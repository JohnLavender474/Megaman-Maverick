package com.megaman.maverick.game.entities.bosses

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.UtilMethods
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.extensions.*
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
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setPosition
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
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
import com.megaman.maverick.game.animations.AnimationDef
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.damage.DamageNegotiation
import com.megaman.maverick.game.damage.IDamageNegotiator
import com.megaman.maverick.game.damage.dmgNeg
import com.megaman.maverick.game.difficulty.DifficultyMode
import com.megaman.maverick.game.drawables.ui.BossBitsBar
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.bosses.bigassmaverickrobot.BigAssMaverickRobotMotion
import com.megaman.maverick.game.entities.bosses.bigassmaverickrobot.BigAssMaverickRobotTuning
import com.megaman.maverick.game.entities.bosses.bigassmaverickrobot.ClapAim
import com.megaman.maverick.game.entities.bosses.bigassmaverickrobot.ClapPlan
import com.megaman.maverick.game.entities.bosses.bigassmaverickrobot.HandAttack
import com.megaman.maverick.game.entities.bosses.bigassmaverickrobot.HandChoreography
import com.megaman.maverick.game.entities.bosses.bigassmaverickrobot.HandSide
import com.megaman.maverick.game.entities.bosses.bigassmaverickrobot.HandState
import com.megaman.maverick.game.entities.bosses.bigassmaverickrobot.MotionMode
import com.megaman.maverick.game.entities.bosses.bigassmaverickrobot.OrbAim
import com.megaman.maverick.game.entities.contracts.AbstractBoss
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.decorations.DefeatBlast
import com.megaman.maverick.game.entities.decorations.FallingPiece
import com.megaman.maverick.game.entities.decorations.FallingPieceDef
import com.megaman.maverick.game.entities.decorations.IntroCeilingDebris
import com.megaman.maverick.game.entities.explosions.BigAssMaverickRobotOrbExplosion
import com.megaman.maverick.game.entities.explosions.ChargedShotExplosion
import com.megaman.maverick.game.entities.explosions.Explosion
import com.megaman.maverick.game.entities.explosions.IceBombExplosion
import com.megaman.maverick.game.entities.explosions.MagmaExplosion
import com.megaman.maverick.game.entities.explosions.ReactorExplosion
import com.megaman.maverick.game.entities.hazards.MagmaFlame
import com.megaman.maverick.game.entities.hazards.SmallIceCube
import com.megaman.maverick.game.entities.players.PlayerSabreSlash
import com.megaman.maverick.game.entities.projectiles.Axe
import com.megaman.maverick.game.entities.projectiles.BigAssMaverickRobotOrb
import com.megaman.maverick.game.entities.projectiles.BigAssMaverickRobotOrb.OrbColor
import com.megaman.maverick.game.entities.projectiles.Bullet
import com.megaman.maverick.game.entities.projectiles.ChargedShot
import com.megaman.maverick.game.entities.projectiles.Fireball
import com.megaman.maverick.game.entities.projectiles.MagmaWave
import com.megaman.maverick.game.entities.projectiles.MoonScythe
import com.megaman.maverick.game.entities.projectiles.Needle
import com.megaman.maverick.game.entities.projectiles.PreciousGem
import com.megaman.maverick.game.entities.projectiles.PreciousShard
import com.megaman.maverick.game.entities.projectiles.ProtoBuster
import com.megaman.maverick.game.entities.projectiles.ReactorShot
import com.megaman.maverick.game.entities.projectiles.SlashWave
import com.megaman.maverick.game.entities.state.BossPhase
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getBoundingRectangle
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.utils.extensions.getPositionPoint
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getPositionPoint
import java.util.*
import kotlin.math.abs
import kotlin.reflect.KClass

class BigAssMaverickRobot(services: MegaServices) : AbstractBoss(services, defeatDur = DEFEAT_DUR), IAnimatedEntity,
    IFaceable {

    private class DefeatShard(
        val key: String,
        val offsetX: Float,
        val offsetY: Float,
        val speedX: Float,
        val speedY: Float
    )

    companion object {
        const val TAG = "BigAssMaverickRobot"

        private const val HEAD = "Head"

        private const val BODY_WIDTH = 8f
        private const val BODY_HEIGHT = 12f

        private const val TURN_HEAD_DELAY = 0.5f

        private const val HEAD_SPRITE_SIZE = 5f
        private const val HEAD_RADIUS = 1.25f
        private const val HEAD_DAMAGE_RADIUS = 1.5f
        private const val HEAD_ANGLES_SIZE = 3
        private val HEAD_ANGLES_LEFT = gdxArrayOf(180f, 135f, 90f)
        private val HEAD_ANGLES_RIGHT = gdxArrayOf(180f, 225f, 270f)

        private const val STUNNED_DUR = 0.5f

        const val LEFT_WALL = "${ConstKeys.LEFT}_${ConstKeys.WALL}"
        const val RIGHT_WALL = "${ConstKeys.RIGHT}_${ConstKeys.WALL}"
        const val CLAPS = 3
        private const val CLAP_BUMP_SHAKE_DUR = 0.1f
        private const val CLAP_BUMP_SHAKE_X = 0.0039f
        private const val CLAP_BUMP_DROP = 2f
        const val CLAP_SHAKE_DUR = 0.2f
        private const val CLAP_SHAKE_INTERVAL = 0.03f
        private const val CLAP_SHAKE_X = 0.0078125f

        private const val CLAP_IMPACT = "ClapImpact"
        private const val CLAP_IMPACT_FRAMES = 8
        private const val CLAP_IMPACT_FRAME_DUR = 0.04f
        private const val CLAP_IMPACT_WIDTH = 128f
        private const val CLAP_IMPACT_HEIGHT = 160f
        private const val CLAP_IMPACT_RISE = -8f
        private const val CLAP_IMPACT_GRID = 2f
        private var clapImpactRegion: TextureRegion? = null

        private const val FALL_GRAVITY = 15.0f
        private const val FALL_IMPULSE = 10f

        private const val SHAKE_X = 0f
        private const val SHAKE_Y = 0.005f
        private const val SHAKE_DUR = 1f
        private const val SHAKE_INTERVAL = 0.1f

        const val PHASE_SHAKE_DUR = 0.5f
        const val PHASE_FLASH_DUR = 0.6f

        const val DEFEAT_DUR = 4f
        const val DEFEAT_SHAKE_END = 1.5f
        const val DEFEAT_SINK_END = 3.5f
        const val DEFEAT_SINK = 1f
        const val DEFEAT_SHAKE = 2f
        const val DEFEAT_BLINK = 0.05f
        const val LAST_BLAST_SPREAD = 0.75f

        /** The ink center is 32 game px below the sprite top, which is 8 px above the hand's body. */
        private const val HAND_SHARD_CENTER_BELOW_BODY_TOP = 24f
        private const val KNUCKLES = "$TAG/Defeat/knuckles"
        private const val FINGER = "$TAG/Defeat/finger"
        private const val CUFF = "$TAG/Defeat/cuff"
        private const val SHELL = "$TAG/Defeat/shell"
        private const val STUD = "$TAG/Defeat/stud"
        private const val TEMPLE = "$TAG/Defeat/temple"
        private const val BAND = "$TAG/Defeat/band"
        private const val LENS = "$TAG/Defeat/lens"
        private const val BROW = "$TAG/Defeat/brow"
        private const val VISOR = "$TAG/Defeat/visor"
        private const val GUARD = "$TAG/Defeat/guard"
        private const val CHEEK = "$TAG/Defeat/cheek"
        private const val JAW = "$TAG/Defeat/jaw"
        private const val DEFEAT_BLAST_SHAKE_DUR = 0.5f
        private const val DEFEAT_BLAST_SHAKE_X = 0.001f
        private val DEFEAT_SHARD_REGIONS = arrayOf(
            KNUCKLES, FINGER, CUFF, SHELL, STUD, TEMPLE, BAND, LENS, BROW, VISOR, GUARD, CHEEK, JAW
        )
        private val LEFT_HAND_SHARDS = gdxArrayOf(
            DefeatShard(
                key = KNUCKLES,
                offsetX = -12f,
                offsetY = 16f,
                speedX = -1.5f,
                speedY = 12.75f
            ),
            DefeatShard(
                key = FINGER,
                offsetX = 16f,
                offsetY = 6f,
                speedX = 1.25f,
                speedY = 8f
            ),
            DefeatShard(
                key = CUFF,
                offsetX = -30f,
                offsetY = 8f,
                speedX = -4f,
                speedY = 7f
            ),
            DefeatShard(
                key = SHELL,
                offsetX = 16f,
                offsetY = -18f,
                speedX = -2f,
                speedY = 7.25f
            ),
            DefeatShard(
                key = STUD,
                offsetX = 32f,
                offsetY = -8f,
                speedX = 3.25f,
                speedY = 6f
            )
        )
        private val RIGHT_HAND_SHARDS = gdxArrayOf(
            DefeatShard(
                key = KNUCKLES,
                offsetX = -12f,
                offsetY = 10f,
                speedX = 2.5f,
                speedY = 10f
            ),
            DefeatShard(
                key = FINGER,
                offsetX = 18f,
                offsetY = 2f,
                speedX = 2.75f,
                speedY = 12.25f
            ),
            DefeatShard(
                key = CUFF,
                offsetX = -30f,
                offsetY = 4f,
                speedX = -5.75f,
                speedY = 5f
            ),
            DefeatShard(
                key = SHELL,
                offsetX = 16f,
                offsetY = -18f,
                speedX = 2.5f,
                speedY = 8f
            ),
            DefeatShard(
                key = STUD,
                offsetX = 32f,
                offsetY = -8f,
                speedX = 4.75f,
                speedY = 8f
            )
        )
        private val HEAD_SHARDS = gdxArrayOf(
            DefeatShard(
                key = TEMPLE,
                offsetX = -46f,
                offsetY = 44f,
                speedX = -8.5f,
                speedY = 5.5f
            ),
            DefeatShard(
                key = BAND,
                offsetX = -24f,
                offsetY = 54f,
                speedX = -7.75f,
                speedY = 11.75f
            ),
            DefeatShard(
                key = LENS,
                offsetX = 4f,
                offsetY = 42f,
                speedX = 7.75f,
                speedY = 12f
            ),
            DefeatShard(
                key = BROW,
                offsetX = 40f,
                offsetY = 32f,
                speedX = 8.75f,
                speedY = 8.5f
            ),
            DefeatShard(
                key = VISOR,
                offsetX = -26f,
                offsetY = 8f,
                speedX = -7.5f,
                speedY = 2f
            ),
            DefeatShard(
                key = GUARD,
                offsetX = 50f,
                offsetY = 0f,
                speedX = 8.5f,
                speedY = 4f
            ),
            DefeatShard(
                key = CHEEK,
                offsetX = -30f,
                offsetY = -30f,
                speedX = -5.5f,
                speedY = 1f
            ),
            DefeatShard(
                key = JAW,
                offsetX = 10f,
                offsetY = -34f,
                speedX = 7.25f,
                speedY = 1.75f
            )
        )

        private var headAnimDefs = orderedMapOf(
            "defeated" pairTo AnimationDef(2, 1, 0.1f, true),
            "stunned" pairTo AnimationDef(2, 1, 0.1f, true),
            "down" pairTo AnimationDef(2, 1, gdxArrayOf(1.5f, 0.15f), true),
            "turn" pairTo AnimationDef(2, 1, gdxArrayOf(1.5f, 0.15f), true),
            "turn_up" pairTo AnimationDef(2, 1, gdxArrayOf(1.5f, 0.15f), true)
        )
        private var regions = ObjectMap<String, TextureRegion>()

        private val DAMAGE = objectMapOf<KClass<out IDamagerEntity>, DamageNegotiation>(
            Bullet::class pairTo dmgNeg(3),
            ProtoBuster::class pairTo dmgNeg(4),
            PlayerSabreSlash::class pairTo dmgNeg {
                it as PlayerSabreSlash
                if (it.fullStrength) 6 else 4
            },
            ChargedShot::class pairTo dmgNeg {
                it as ChargedShot
                if (it.fullyCharged) 6 else 4
            },
            ChargedShotExplosion::class pairTo dmgNeg {
                it as ChargedShotExplosion
                if (it.fullyCharged) 4 else 3
            },
            SmallIceCube::class pairTo dmgNeg(3),
            IceBombExplosion::class pairTo dmgNeg(2),
            MagmaWave::class pairTo dmgNeg(3),
            Fireball::class pairTo dmgNeg(3),
            MagmaExplosion::class pairTo dmgNeg(2),
            MagmaFlame::class pairTo dmgNeg(2),
            MoonScythe::class pairTo dmgNeg(3),
            PreciousGem::class pairTo dmgNeg(3),
            PreciousShard::class pairTo dmgNeg(2),
            Axe::class pairTo dmgNeg(4),
            Needle::class pairTo dmgNeg(3),
            SlashWave::class pairTo dmgNeg(3),
            ReactorShot::class pairTo dmgNeg {
                it as ReactorShot
                if (it.big) 6 else 3
            },
            ReactorExplosion::class pairTo dmgNeg(3)
        )
    }

    override val damageNegotiator: IDamageNegotiator = object : BossDamageNegotiator() {
        override fun get(damager: IDamagerEntity) = DAMAGE[damager::class]?.get(damager) ?: super.get(damager)
    }
    override val healthPhases = 2
    override val healthBarRegions = gdxArrayOf(ConstKeys.STANDARD, BossBitsBar.PHASE_2_BITS)
    override val invincible: Boolean
        get() = super.invincible || stunned
    override lateinit var facing: Facing

    internal val tuning: BigAssMaverickRobotTuning
        get() = BigAssMaverickRobotTuning.of(services.gameState.getDifficultyMode() == DifficultyMode.HARD, healthPhase)
    internal val arena = GameRectangle()
    internal val motionMode: MotionMode
        get() = motion.mode

    private var fallTargetY = 0f
    private var wasFallTargetReached = false
    private val fallTargetReached: Boolean
        get() = body.getBounds().getY() <= fallTargetY

    private val allHands = Array<BigAssMaverickRobotHand>()
    private val freeHands = Array<BigAssMaverickRobotHand>()
    private var attack: HandAttack? = null
    private val motion = BigAssMaverickRobotMotion()

    private var attacker: BigAssMaverickRobotHand? = null
    private var partner: BigAssMaverickRobotHand? = null
    private var attackTuning = BigAssMaverickRobotTuning.NORMAL
    private val attackWait = Timer()
    private var lastSlamHealthPhase = 0
    private var handTarget: IPlayer? = null
    private val clapPlan = ClapPlan()
    private var clapsDone = 0
    private var bumpsDone = 0
    private val clapImpactTimer = Timer(CLAP_IMPACT_FRAMES * CLAP_IMPACT_FRAME_DUR).setToEnd()
    private lateinit var clapImpactAnimation: Animation

    private var volleyTuning = BigAssMaverickRobotTuning.NORMAL
    private var volleyRunning = false
    private var volleyTime = 0f
    private var orbsShot = 0
    private val volleyDelay = Timer()
    private var orbTarget: IPlayer? = null

    private var bigAssBody: BigAssMaverickRobotBody? = null

    private val shakeTimer = Timer(SHAKE_DUR)
    private val stunnedTimer = Timer(STUNNED_DUR)
    private val stunned: Boolean
        get() = !stunnedTimer.isFinished()
    private val phaseFlashTimer = Timer(PHASE_FLASH_DUR)

    private var defeatTime = 0f
    private var lastBlast = false

    private val turnHeadDelay = Timer(TURN_HEAD_DELAY)
    private val headAngleIndicesSorted = PriorityQueue<Int> comparator@{ index1, index2 ->
        val headAnglesArray = if (isFacing(Facing.LEFT)) HEAD_ANGLES_LEFT else HEAD_ANGLES_RIGHT

        val angle1 = headAnglesArray[index1]
        val angle2 = headAnglesArray[index2]

        val angleToMegaman =
            body.getPositionPoint(Position.TOP_CENTER).sub(targetPlayer.body.getCenter()).nor().angleDeg() + 90f
        val valToCompare1 = abs(angle1 - angleToMegaman)
        var valToCompare2 = abs(angle2 - angleToMegaman)

        return@comparator valToCompare1.compareTo(valToCompare2)
    }

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.BOSSES_3.source)
            headAnimDefs.keys().forEach { key -> regions.put(key, atlas.findRegion("$TAG/$HEAD/$key")) }
        }
        FallingPiece.load(
            services = services,
            keys = DEFEAT_SHARD_REGIONS,
            asset = TextureAsset.INTRO_BOSS_DEFEAT
        )
        if (clapImpactRegion == null) {
            clapImpactRegion = services.assets.getTextureRegion(
                atlas = TextureAsset.EXPLOSIONS_1.source,
                region = "${BigAssMaverickRobotOrbExplosion.TAG}/$CLAP_IMPACT"
            )
        }
        clapImpactAnimation = Animation(
            region = clapImpactRegion!!,
            rows = 1,
            columns = CLAP_IMPACT_FRAMES,
            frameDuration = CLAP_IMPACT_FRAME_DUR,
            loop = false
        )
        super.init()
        addComponent(defineAnimationsComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        val spawn = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getPositionPoint(Position.BOTTOM_CENTER)
        body.setBottomCenterToPoint(spawn)

        val bigAssBody = MegaEntityFactory.fetch(BigAssMaverickRobotBody::class)!!
        bigAssBody.spawn(props(ConstKeys.BOUNDS pairTo body.getBounds(), ConstKeys.OWNER pairTo this))
        this.bigAssBody = bigAssBody

        fallTargetY = spawnProps.get(
            ConstKeys.TARGET, RectangleMapObject::class
        )!!.rectangle.getPositionPoint(Position.BOTTOM_CENTER).y

        val left = spawnProps.get(LEFT_WALL, RectangleMapObject::class)!!.rectangle
        val right = spawnProps.get(RIGHT_WALL, RectangleMapObject::class)!!.rectangle
        val ground = spawnProps.get(ConstKeys.GROUND, RectangleMapObject::class)!!.rectangle
        val ceiling = spawnProps.get(ConstKeys.CEILING, RectangleMapObject::class)!!.rectangle
        val floor = ground.y + ground.height
        arena.set(left.x + left.width, floor, right.x - (left.x + left.width), ceiling.y - floor)

        wasFallTargetReached = false

        body.physics.gravityOn = true
        body.physics.gravity.y = -FALL_GRAVITY * ConstVals.PPM
        body.physics.velocity.y = -FALL_IMPULSE * ConstVals.PPM

        shakeTimer.reset()

        motion.reset(tuning.schedule.first())
        attack = null
        attacker = null
        partner = null
        handTarget = null
        orbTarget = null
        clapsDone = 0
        lastSlamHealthPhase = 0
        clapImpactTimer.setToEnd()
        attackTuning = tuning
        attackWait.resetDuration(attackTuning.attackWait)

        volleyTuning = tuning
        volleyRunning = false
        volleyTime = 0f
        orbsShot = 0
        volleyDelay.resetDuration(volleyTuning.volleyDelay)

        stunnedTimer.setToEnd()
        phaseFlashTimer.setToEnd()
        turnHeadDelay.setToEnd()
        defeatTime = 0f
        lastBlast = false

        facing = if (targetPlayer.body.getCenter().x < body.getCenter().x) Facing.LEFT else Facing.RIGHT

        if (spawnProps.containsKey(IntroCeilingDebris.MARKER_KEYS[0])) burstCeiling(spawnProps)

        spawnHands(spawnProps)

        requestToPlaySound(SoundAsset.THUMP_SOUND, false)
        requestToPlaySound(SoundAsset.SHAKE_SOUND, false)
    }

    private fun burstCeiling(spawnProps: Properties) {
        val debrisProps = props()
        IntroCeilingDebris.MARKER_KEYS.forEach { debrisProps.put(it, spawnProps.get(it)) }
        MegaEntityFactory.fetch(IntroCeilingDebris::class)!!.spawn(debrisProps)
    }

    override fun preReady(delta: Float) {
        if (fallTargetReached) {
            if (!wasFallTargetReached) {
                GameLogger.debug(TAG, "preReady(): just reached fall target")
                allHands.forEach { it.moveToOrigin() }
                shakeRoom(SHAKE_DUR)
            }

            shakeTimer.update(delta)
            if (shakeTimer.isJustFinished()) GameLogger.debug(TAG, "preReady(): shake timer just finished")

            body.setY(fallTargetY)
            body.physics.gravity.y = 0f
            body.physics.gravityOn = false
            body.physics.velocity.setZero()
        }

        wasFallTargetReached = fallTargetReached
    }

    private fun shakeRoom(duration: Float) {
        GameLogger.debug(TAG, "shakeRoom(): duration=$duration")
        shakeCamera(duration)
        requestToPlaySound(SoundAsset.QUAKE_SOUND, false)
    }

    private fun shakeCamera(
        duration: Float,
        interval: Float = SHAKE_INTERVAL,
        x: Float = SHAKE_X,
        y: Float = SHAKE_Y
    ) =
        services.events.submitEvent(
            Event(
                EventType.SHAKE_CAM, props(
                    ConstKeys.DURATION pairTo duration,
                    ConstKeys.INTERVAL pairTo interval,
                    ConstKeys.X pairTo x * ConstVals.PPM,
                    ConstKeys.Y pairTo y * ConstVals.PPM
                )
            )
        )

    private fun spawnHands(spawnProps: Properties) {
        GameLogger.debug(TAG, "spawnHands()")
        spawnHand(spawnProps, HandSide.LEFT, ConstKeys.LEFT)
        spawnHand(spawnProps, HandSide.RIGHT, ConstKeys.RIGHT)
    }

    private fun spawnHand(spawnProps: Properties, side: HandSide, key: String) {
        val origin = spawnProps.get(key, RectangleMapObject::class)!!.rectangle.getCenter()
        val armOrigin = spawnProps.get(
            "${key}_${ConstKeys.ARM}_${ConstKeys.ORIGIN}", RectangleMapObject::class
        )!!.rectangle.getCenter()
        val hand = MegaEntityFactory.fetch(BigAssMaverickRobotHand::class)!!
        hand.spawn(
            props(
                ConstKeys.OWNER pairTo this,
                ConstKeys.SIDE pairTo side,
                ConstKeys.ORIGIN pairTo origin,
                "${ConstKeys.ARM}_${ConstKeys.ORIGIN}" pairTo armOrigin
            )
        )
        allHands.add(hand)
    }

    internal fun slotOf(origin: Vector2, side: HandSide, out: Vector2): Vector2 {
        if (bossComponent.phase != BossPhase.FIGHT) {
            return BigAssMaverickRobotMotion.orbitSlot(
                origin = origin,
                side = side,
                traveledDegrees = 0f,
                out = out
            )
        }

        return motion.slot(
            origin = origin,
            side = side,
            amplitudeScale = tuning.hoverAmplitudeScale,
            out = out
        )
    }

    internal fun flashAt(point: Vector2) {
        val flash = MegaEntityFactory.fetch(BigAssMaverickRobotOrb::class)!!
        flash.spawn(
            props(
                ConstKeys.OWNER pairTo this,
                ConstKeys.POSITION pairTo point,
                ConstKeys.ACTIVE pairTo false,
                ConstKeys.HIT pairTo true,
                ConstKeys.CULL_OUT_OF_BOUNDS pairTo false,
                ConstKeys.COLOR pairTo OrbColor.ORANGE
            )
        )
        requestToPlaySound(SoundAsset.SMB3_BUMP_SOUND, loop = false)
    }

    override fun isReady(delta: Float) =
        fallTargetReached && !allHands.isEmpty && allHands.all { it.state == HandState.IDLE }

    override fun onReady() {
        GameLogger.debug(TAG, "onReady()")
        super.onReady()
    }

    override fun onHealthPhaseStart(phase: Int) {
        GameLogger.debug(TAG, "onHealthPhaseStart(): phase=$phase")
        shakeRoom(PHASE_SHAKE_DUR)
        phaseFlashTimer.reset()
        allHands.forEach { it.setArmOrbColor(OrbColor.ORANGE) }
    }

    override fun triggerDefeat() {
        super.triggerDefeat()
        attack = null
        defeatTime = 0f
        lastBlast = false
    }

    override fun onDefeatEnd() {
        super.onDefeatEnd()

        for (i in 0 until allHands.size) {
            val hand = allHands[i]
            val center = hand.body.getPositionPoint(Position.TOP_CENTER).sub(0f, HAND_SHARD_CENTER_BELOW_BODY_TOP)
            val shards = if (hand.side == HandSide.LEFT) LEFT_HAND_SHARDS else RIGHT_HAND_SHARDS
            spawnDefeatBlast(
                key = DefeatBlast.HAND,
                center = center
            )
            spawnDefeatShards(
                center = center,
                shards = shards
            )
        }
        val headCenter = body.getPositionPoint(Position.TOP_CENTER)
            .sub(0f, (HEAD_SPRITE_SIZE / 2f + DEFEAT_SINK) * ConstVals.PPM)
        spawnDefeatBlast(
            key = DefeatBlast.HEAD,
            center = headCenter
        )
        spawnDefeatShards(
            center = headCenter,
            shards = HEAD_SHARDS
        )

        services.audio.playSound(SoundAsset.EXPLOSION_2_SOUND, false)
        services.audio.playSound(SoundAsset.QUAKE_SOUND, false)
        shakeCamera(
            duration = DEFEAT_BLAST_SHAKE_DUR,
            x = DEFEAT_BLAST_SHAKE_X
        )
    }

    private fun spawnDefeatBlast(key: String, center: Vector2) {
        MegaEntityFactory.fetch(DefeatBlast::class)!!.spawn(
            props(
                ConstKeys.KEY pairTo key,
                ConstKeys.POSITION pairTo center
            )
        )
    }

    private fun spawnDefeatShards(center: Vector2, shards: Array<DefeatShard>) {
        for (i in 0 until shards.size) {
            val shard = shards[i]
            val position = GameObjectPools.fetch(Vector2::class).set(center).add(shard.offsetX, shard.offsetY)
            val velocity = GameObjectPools.fetch(Vector2::class)
                .set(shard.speedX, shard.speedY)
                .scl(ConstVals.PPM.toFloat())
            FallingPiece.spawn(
                def = FallingPieceDef.INTRO_BOSS_SHARD,
                key = shard.key,
                position = position,
                velocity = velocity
            )
        }
    }

    override fun spawnExplosionOrbs(spawn: Vector2) {
        val center = body.fixtures.get(FixtureType.BODY).first().getShape().getCenter()
        GameLogger.debug(TAG, "spawnExplosionOrbs(): center=$center")
        super.spawnExplosionOrbs(center)
    }

    override fun spawnDefeatExplosion() {
        GameLogger.debug(TAG, "spawnDefeatExplosion()")
        super.spawnDefeatExplosion()

        val position = GameObjectPools.fetch(Vector2::class)
        body.fixtures[FixtureType.DAMAGEABLE].first()
            .getShape()
            .getBoundingRectangle()
            .getRandomPositionInBounds(services.random, position)

        val explosion = MegaEntityFactory.fetch(Explosion::class)!!
        explosion.spawn(
            props(
                ConstKeys.DAMAGER pairTo false,
                ConstKeys.POSITION pairTo position,
                ConstKeys.SOUND pairTo SoundAsset.EXPLOSION_2_SOUND
            )
        )
    }

    private fun spawnLastBlast() {
        GameLogger.debug(TAG, "spawnLastBlast()")
        val center = body.fixtures[FixtureType.DAMAGEABLE].first().getShape().getCenter()
        val spread = LAST_BLAST_SPREAD * ConstVals.PPM
        for (i in -1..1) for (j in -1..1) {
            if (i != 0 && j != 0) continue
            val explosion = MegaEntityFactory.fetch(Explosion::class)!!
            explosion.spawn(
                props(
                    ConstKeys.DAMAGER pairTo false,
                    ConstKeys.POSITION pairTo GameObjectPools.fetch(Vector2::class)
                        .set(center.x + i * spread, center.y + j * spread)
                )
            )
        }
        requestToPlaySound(SoundAsset.BASSY_BLAST_SOUND, loop = false)
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()

        bigAssBody = null

        allHands.forEach { it.destroy() }
        allHands.clear()

        attack = null
        attacker = null
        partner = null
        handTarget = null
        orbTarget = null

        headAngleIndicesSorted.clear()
    }

    override fun takeDamageFrom(damager: IDamagerEntity): Boolean {
        GameLogger.debug(TAG, "takeDamageFrom(): damager=$damager")
        val damaged = super.takeDamageFrom(damager)
        if (damaged && damager is ChargedShot && damager.fullyCharged) stunnedTimer.reset()
        return damaged
    }

    private fun orbTrajectory(aim: OrbAim, target: IPlayer, from: Vector2, out: Vector2): Vector2 {
        val point = OrbAim.point(
            aim,
            target.body.getCenter(),
            target.body.physics.velocity,
            OrbAim.LEAD_TIME,
            arena,
            { min, max -> services.random.nextFloat(min, max) },
            GameObjectPools.fetch(Vector2::class)
        )
        val speed = UtilMethods.interpolate(volleyTuning.orbMinSpeed, volleyTuning.orbMaxSpeed, 1f - getHealthRatio())
        return out.set(point).sub(from).nor().scl(speed * ConstVals.PPM)
    }

    private fun nextTarget(last: IPlayer?): IPlayer {
        var first: IPlayer? = null
        var next: IPlayer? = null
        players.forEachLive { player ->
            if (first == null) first = player
            if (next == null && last != null && player.slot.index > last.slot.index) next = player
        }
        return next ?: first ?: targetPlayer
    }

    private fun nearestHand(free: Array<BigAssMaverickRobotHand>, target: IPlayer): BigAssMaverickRobotHand {
        val point = target.body.getCenter()
        var nearest = free[0]
        for (i in 1 until free.size)
            if (free[i].body.getCenter().dst2(point) < nearest.body.getCenter().dst2(point)) nearest = free[i]
        return nearest
    }

    private fun orderAttack() {
        val tuning = tuning
        val target = nextTarget(handTarget)

        val free = freeHands
        free.clear()
        allHands.forEach { if (it.state == HandState.IDLE && !it.isBeingStoodUpon()) free.add(it) }

        val total = tuning.totalWeight(free.size)
        val kind = when {
            total <= 0 -> null
            lastSlamHealthPhase < healthPhase -> HandAttack.SLAM
            else -> tuning.attackFor(services.random.nextInt(0, total - 1), free.size)
        }
        if (kind == null) {
            attackWait.resetDuration(tuning.attackWait)
            return
        }

        GameLogger.debug(TAG, "orderAttack(): kind=$kind, target=$target, free=${free.size}")
        handTarget = target
        attackTuning = tuning
        attack = kind
        val center = target.body.getCenter()
        when (kind) {
            HandAttack.PUNCH -> {
                val hand = nearestHand(free, target)
                attacker = hand
                hand.punch(center, tuning)
            }

            HandAttack.SLAM -> {
                lastSlamHealthPhase = healthPhase
                val hand = nearestHand(free, target)
                attacker = hand
                hand.slam(center, tuning)
            }

            HandAttack.PINCER_CLAP -> {
                attacker = allHands.first { it.side == HandSide.LEFT }
                clapsDone = 0
                startClap(
                    target = target,
                    opening = true
                )
            }
        }
        partner = allHands.first { it != attacker }
    }

    private fun startClap(target: IPlayer, opening: Boolean) {
        planClap(target)
        GameLogger.debug(TAG, "startClap(): meet=${clapPlan.meet}")
        bumpsDone = 0
        val bumpAt = if (!opening) null
        else arena.getCenter(GameObjectPools.fetch(Vector2::class)).sub(0f, CLAP_BUMP_DROP * ConstVals.PPM)
        allHands.forEach {
            it.clap(
                plan = clapPlan,
                tuning = attackTuning,
                bumpAt = bumpAt
            )
        }
    }

    private fun planClap(target: IPlayer) {
        val fist = allHands.first().body
        ClapAim.plan(
            target = target.body.getCenter(),
            arena = arena,
            fistHalfWidth = fist.getWidth() / 2f,
            floorReach = fist.getHeight() / 2f - BigAssMaverickRobotHand.FEET_OVER_BOTTOM * ConstVals.PPM,
            out = clapPlan
        )
    }

    private fun conductClap() {
        val first = allHands.first()
        if (first.state == HandState.CLAP_ALIGN && first.stateTime < attackTuning.clapTrackingDur) {
            val target = handTarget!!
            if (players.isLive(target)) {
                planClap(target)
                allHands.forEach { it.aimClap(clapPlan) }
            }
        }
        while (bumpsDone < first.bumpsHit) bump()
        if (!allHands.all { it.clapStepDone }) return
        if (first.state == HandState.CLAP_IMPACT) {
            clapsDone++
            if (clapsDone < CLAPS) startClap(
                target = handTarget!!,
                opening = false
            ) else allHands.forEach { it.returnToSlot() }
            return
        }
        allHands.forEach { it.advanceClap() }
        if (first.state == HandState.CLAP_IMPACT) {
            clapImpactTimer.reset()
            requestToPlaySound(SoundAsset.CLAP_OOMPH_SOUND, loop = false)
            shakeCamera(
                duration = CLAP_SHAKE_DUR,
                interval = CLAP_SHAKE_INTERVAL,
                x = CLAP_SHAKE_X,
                y = 0f
            )
        }
    }

    private fun bump() {
        bumpsDone++
        allHands.forEach { it.sparkBump() }
        requestToPlaySound(SoundAsset.POUND_SOUND, loop = false)
        shakeCamera(
            duration = CLAP_BUMP_SHAKE_DUR,
            interval = CLAP_SHAKE_INTERVAL,
            x = CLAP_BUMP_SHAKE_X,
            y = 0f
        )
    }

    private fun conductAttack() {
        val attacker = attacker!!
        val partner = partner!!
        when (attack!!) {
            HandAttack.PUNCH, HandAttack.SLAM -> {
                if (partner.state == HandState.IDLE) {
                    val towardHead = if (body.getCenter().x > partner.body.getCenter().x) 1f else -1f
                    HandChoreography.partnerOffset(
                        attacker.state,
                        attacker.stateTime,
                        attacker.stateDuration,
                        attacker.attackDirection,
                        towardHead,
                        partner.isBeingStoodUpon(),
                        attackTuning.partnerScale,
                        partner.partnerOffset
                    )
                } else partner.partnerOffset.setZero()
            }

            HandAttack.PINCER_CLAP -> conductClap()
        }

        if (allHands.all { it.state == HandState.IDLE }) {
            GameLogger.debug(TAG, "conductAttack(): attack $attack done")
            allHands.forEach { it.partnerOffset.setZero() }
            attack = null
            this.attacker = null
            this.partner = null
            attackWait.resetDuration(tuning.attackWait)
        }
    }

    private fun updateVolley(delta: Float) {
        if (volleyRunning) {
            volleyTime += delta
            val aims = volleyTuning.orbAims
            while (orbsShot < aims.size && volleyTime >= (orbsShot + 1) * volleyTuning.orbGap) {
                shootOrb(aims[orbsShot])
                orbsShot++
            }
            if (volleyTime >= volleyTuning.volleyDur) {
                volleyRunning = false
                volleyDelay.resetDuration(volleyTuning.volleyDelay)
            }
        } else {
            volleyDelay.update(delta)
            if (volleyDelay.isFinished()) {
                volleyTuning = tuning
                volleyRunning = true
                volleyTime = 0f
                orbsShot = 0
            }
        }
    }

    private fun handsArrived(): Boolean {
        val slot = GameObjectPools.fetch(Vector2::class)
        val distance = BigAssMaverickRobotMotion.ARRIVED_DISTANCE * ConstVals.PPM
        return allHands.all {
            it.state != HandState.IDLE || it.body.getCenter().dst2(it.slotTarget(slot)) <= distance * distance
        }
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta ->
            bigAssBody?.bounds?.setCenter(body.getCenter())
            clapImpactTimer.update(delta)

            if (defeated) {
                val before = defeatTime
                defeatTime += delta
                explodeOnDefeat(delta)
                if (before < DEFEAT_SINK_END && defeatTime >= DEFEAT_SINK_END && !lastBlast) {
                    lastBlast = true
                    spawnLastBlast()
                }
                return@add
            }

            phaseFlashTimer.update(delta)

            val fighting = bossComponent.phase == BossPhase.FIGHT
            val attacking = fighting && attack != null
            if (fighting) {
                val tuning = tuning
                val orbitSpeed = tuning.orbitSpeedScale * UtilMethods.interpolate(
                    BigAssMaverickRobotMotion.ORBIT_MIN_SPEED,
                    BigAssMaverickRobotMotion.ORBIT_MAX_SPEED,
                    1f - getHealthRatio()
                )
                motion.update(delta, orbitSpeed, tuning.hoverTimeScale, tuning.schedule, handsArrived())
                if (attacking) conductAttack()
            }

            stunnedTimer.update(delta)
            if (!stunnedTimer.isFinished()) return@add
            if (stunnedTimer.isJustFinished()) {
                GameLogger.debug(TAG, "update(): stunned timer just finished")
                damageTimer.reset()
            }

            if (!stunned) facing =
                if (targetPlayer.body.getCenter().x < body.getCenter().x) Facing.LEFT else Facing.RIGHT

            turnHeadDelay.update(delta)

            if (fighting) {
                if (attack != HandAttack.PINCER_CLAP) updateVolley(delta)

                if (!attacking) {
                    attackWait.update(delta)
                    if (attackWait.isFinished()) orderAttack()
                }
            }
        }
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        body.setSize(BODY_WIDTH * ConstVals.PPM, BODY_HEIGHT * ConstVals.PPM)
        body.drawingColor = Color.GRAY

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        val circle = GameCircle().setRadius(HEAD_DAMAGE_RADIUS * ConstVals.PPM)
        val offsetY = (body.getHeight() / 2f) - (2.5f * ConstVals.PPM)

        val headDamageable = Fixture(body, FixtureType.DAMAGEABLE, circle.copy())
        headDamageable.offsetFromBodyAttachment.y = offsetY
        body.addFixture(headDamageable)
        headDamageable.drawingColor = Color.PURPLE
        debugShapes.add { headDamageable }

        val headFixture = Fixture(body, FixtureType.BODY, GameCircle().setRadius(HEAD_RADIUS * ConstVals.PPM))
        headFixture.offsetFromBodyAttachment.y = offsetY
        body.addFixture(headFixture)
        headFixture.drawingColor = Color.DARK_GRAY
        debugShapes.add { headFixture }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    override fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(
            HEAD, GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, -2))
                .also { sprite -> sprite.setSize(HEAD_SPRITE_SIZE * ConstVals.PPM) }
        ).preProcess { _, sprite ->
            val position = Position.TOP_CENTER
            sprite.setPosition(body.getPositionPoint(position), position)
            if (defeated) {
                if (defeatTime < DEFEAT_SHAKE_END) sprite.translateX(HandChoreography.shake(defeatTime) / 2f * DEFEAT_SHAKE)
                val sink = MathUtils.clamp(
                    (defeatTime - DEFEAT_SHAKE_END) / (DEFEAT_SINK_END - DEFEAT_SHAKE_END), 0f, 1f
                )
                sprite.translateY(-sink * DEFEAT_SINK * ConstVals.PPM)
            }
            sprite.hidden = if (defeated) (defeatTime / DEFEAT_BLINK).toInt() % 2 == 1 else damageBlink && !stunned
            sprite.setFlip(isFacing(Facing.LEFT), false)
        }
        .sprite(
            key = CLAP_IMPACT,
            sprite = GameSprite(
                priority = DrawingPriority(DrawingSection.PLAYGROUND, 1),
                hidden = true
            )
        )
        .preProcess { _, sprite -> placeClapImpact(sprite) }
        .build()

    private fun placeClapImpact(sprite: GameSprite) {
        sprite.hidden = defeated || clapImpactTimer.isFinished()
        if (sprite.hidden) return
        clapImpactAnimation.setCurrentTime(clapImpactTimer.time)
        sprite.setRegion(clapImpactAnimation.getCurrentRegion())
        sprite.setSize(CLAP_IMPACT_WIDTH, CLAP_IMPACT_HEIGHT)
        sprite.setCenter(
            MathUtils.round(clapPlan.meet.x / CLAP_IMPACT_GRID) * CLAP_IMPACT_GRID,
            MathUtils.round(clapPlan.meet.y / CLAP_IMPACT_GRID) * CLAP_IMPACT_GRID + CLAP_IMPACT_RISE
        )
    }

    private fun defineAnimationsComponent() =
        AnimationsComponentBuilder(this)
            .key(HEAD)
            .animator(
                AnimatorBuilder()
                    .setKeySupplier keySupplier@{ oldKey ->
                        when {
                            defeated -> {
                                turnHeadDelay.setToEnd()
                                return@keySupplier "defeated"
                            }

                            stunned || !phaseFlashTimer.isFinished() -> {
                                turnHeadDelay.setToEnd()
                                return@keySupplier "stunned"
                            }

                            !turnHeadDelay.isFinished() -> oldKey

                            else -> {
                                (0 until HEAD_ANGLES_SIZE).forEach { headAngleIndicesSorted.add(it) }

                                val index = headAngleIndicesSorted.peek()

                                headAngleIndicesSorted.clear()

                                val key = when (index) {
                                    0 -> "down"
                                    1 -> "turn"
                                    else -> "turn_up"
                                }

                                if (key != oldKey) turnHeadDelay.reset()

                                return@keySupplier key
                            }
                        }
                    }
                    .applyToAnimations { animations ->
                        headAnimDefs.forEach { entry ->
                            val key = entry.key
                            val (rows, columns, durations, loop) = entry.value
                            animations.put(key, Animation(regions[key], rows, columns, durations, loop))
                        }
                    }
                    .build()
            )
            .build()

    private fun shootOrb(aim: OrbAim) {
        val target = nextTarget(orbTarget)
        orbTarget = target
        GameLogger.debug(TAG, "shootOrb(): aim=$aim, target=$target")

        val spawn = body.getPositionPoint(Position.TOP_CENTER).sub(0f, 1.25f * ConstVals.PPM)
        val hold = UtilMethods.interpolate(volleyTuning.orbMinHold, volleyTuning.orbMaxHold, getHealthRatio())

        val orb = MegaEntityFactory.fetch(BigAssMaverickRobotOrb::class)!!
        orb.spawn(
            props(
                ConstKeys.OWNER pairTo this,
                ConstKeys.DELAY pairTo hold,
                ConstKeys.POSITION pairTo spawn,
                ConstKeys.SUPPLIER pairTo { from: Vector2, out: Vector2 -> orbTrajectory(aim, target, from, out) },
                ConstKeys.COLOR pairTo OrbColor.ORANGE
            )
        )
    }
}
