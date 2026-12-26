package com.megaman.maverick.game.entities.projectiles

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.shapes.IGameShape2D
import com.maverick.game.engine.damage.IDamageableEntity
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.players.IPlayer
import com.maverick.game.engine.points.PointsComponent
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
import com.megaman.maverick.game.damage.CountedPlayerAttacks
import com.megaman.maverick.game.damage.StandardDamageNegotiator
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistMotion
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechLobs
import com.megaman.maverick.game.entities.contracts.AbstractBoss
import com.megaman.maverick.game.entities.contracts.AbstractProjectile
import com.megaman.maverick.game.entities.contracts.IHealthEntity
import com.megaman.maverick.game.entities.contracts.IProjectileEntity
import com.megaman.maverick.game.entities.players.PlayerSabreSlash
import com.megaman.maverick.game.entities.utils.hardMode
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.players.rootPlayer
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.loadStrip
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getBody
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getCenter
import com.megaman.maverick.game.world.body.isAxeShield
import com.megaman.maverick.game.world.body.touchesAxeShieldOf
import kotlin.math.abs
import kotlin.math.round

/**
 * [LOBBED] comes out of the mouth, bounces and bursts into pieces. [BIG] bursts into two [SPLIT] orbs, which bounce on and
 * burst into pieces. [WALL] meets a wall first: it rebounds, falls to the floor and bounces on into the room.
 *
 * Lengths are art px, times are seconds; [rise] is how far the first arc goes over its start. After it come [bounces]
 * arcs of [bounceDuration], each [bounceLength] long and [bounceHeight] high; the first one of a [WALL] orb is its fall
 * off the wall, which is higher. Every medium orb makes 3 arcs between its first touch and its rest: those of a [SPLIT]
 * orb start with its leap out of the big one.
 *
 * [health]: a plain bullet costs 5, a half charge 10 ([WilyMechBurstOrb.damageFrom]).
 */
enum class WilyMechBurstOrbKind(
    val size: Size,
    val region: String,
    val cellSize: Int,
    val burstCellSize: Int,
    val radius: Float,
    val hitRadius: Float,
    val burstRadius: Float,
    val rise: Float,
    val flightDuration: Float,
    val flightDurationHard: Float,
    val bounces: Int,
    val bounceLength: Float,
    val bounceHeight: Float,
    val bounceDuration: Float,
    val bounceDurationHard: Float,
    val fuse: Float,
    val fuseHard: Float,
    val health: Int
) {
    LOBBED(
        size = Size.MEDIUM,
        region = "ball",
        cellSize = 32,
        burstCellSize = 64,
        radius = 10f,
        hitRadius = 8f,
        burstRadius = 13f,
        rise = 16f,
        flightDuration = 1.15f,
        flightDurationHard = 1f,
        bounces = 3,
        bounceLength = 62f,
        bounceHeight = 48f,
        bounceDuration = 0.7f,
        bounceDurationHard = 0.6f,
        fuse = 0.3f,
        fuseHard = 0.25f,
        health = 10
    ),
    SPLIT(
        size = Size.MEDIUM,
        region = "ball",
        cellSize = 32,
        burstCellSize = 64,
        radius = 10f,
        hitRadius = 8f,
        burstRadius = 13f,
        rise = 34f,
        flightDuration = 0.7f,
        flightDurationHard = 0.6f,
        bounces = 2,
        bounceLength = 62f,
        bounceHeight = 48f,
        bounceDuration = 0.7f,
        bounceDurationHard = 0.6f,
        fuse = 0.2f,
        fuseHard = 0.2f,
        health = 10
    ),
    BIG(
        size = Size.LARGE,
        region = "big",
        cellSize = 48,
        burstCellSize = 96,
        radius = 16f,
        hitRadius = 13f,
        burstRadius = 20f,
        rise = 16f,
        flightDuration = 1.15f,
        flightDurationHard = 1f,
        bounces = 1,
        bounceLength = 80f,
        bounceHeight = 56f,
        bounceDuration = 0.84f,
        bounceDurationHard = 0.7f,
        fuse = 0.25f,
        fuseHard = 0.2f,
        health = 20
    ),
    WALL(
        size = Size.MEDIUM,
        region = "ball",
        cellSize = 32,
        burstCellSize = 64,
        radius = 10f,
        hitRadius = 8f,
        burstRadius = 13f,
        rise = 22f,
        flightDuration = 1f,
        flightDurationHard = 0.88f,
        bounces = 3,
        bounceLength = 62f,
        bounceHeight = 48f,
        bounceDuration = 0.7f,
        bounceDurationHard = 0.6f,
        fuse = 0.3f,
        fuseHard = 0.25f,
        health = 10
    )
}

/** [FLYING] lasts through every bounce; [LANDED] is the rest on the floor after the last one. */
enum class WilyMechBurstOrbState { FLYING, LANDED, BURSTING, POPPING }

/**
 * A heavy orb that the phase 3 mech lobs out of its mouth. It flies to [ConstKeys.TARGET] on the floor or a wall,
 * bounces on from there and off the walls, blinks in its last arc and for its fuse where it lands, and bursts: two pieces
 * skim the floor to both sides, two fly out in an arc over them ([WilyMechBurstPiece]). A [WilyMechBurstOrbKind.BIG] one
 * breaks into two more orbs instead.
 *
 * It runs on its own clock from its spawn, so it always ends, and it moves by that clock: it passes through blocks, a
 * solid fist too, and touches down where its arc ends.
 *
 * Every attack of a player hurts it, from its first frame in the slot to its burst (owner, 2026-12-25), once per attack
 * ([CountedPlayerAttacks]), for the damage of [damageFrom]. When its health runs out it breaks where it is ([breakBy]): a
 * big one into two [WilyMechBurstOrbKind.SPLIT] orbs, a medium one into two pieces. A full charged shot always breaks it,
 * and flies on.
 *
 * The wooden shield of Mega Man throws it back, in the air or at rest ([bounceOffAxeShield]); its burst passes the shield.
 */
class WilyMechBurstOrb(services: MegaServices) : AbstractProjectile(services), IHealthEntity, IDamageableEntity {

    companion object {
        const val TAG = "WilyMechBurstOrb"

        /** Harmless while it comes out of the slot. */
        private const val EMERGE_DUR = 0.1f
        private const val EMERGE_FRAMES = 2

        /** The part of the burst that hurts. */
        private const val BURST_DAMAGE_DUR = 0.15f

        /** The orbs together sound at most one bounce per this many seconds. */
        private const val BOUNCE_SOUND_INTERVAL = 0.2f

        private const val SKIM_SPEED = 112f
        private const val SKIM_DUR = 0.75f
        private const val SKIM_HEIGHT = 5f
        private const val ARC_DISTANCE = 62f
        private const val ARC_RISE = 46f
        private const val ARC_DUR = 0.95f

        /** The arc of the two pieces of an orb that a shot broke, in art px: lower and shorter than after a burst. */
        private const val SHOT_PIECE_DISTANCE = 40f
        private const val SHOT_PIECE_RISE = 30f

        /** What a shot breaks an orb into comes down at least this far from the shooter's place at the hit, in art px. */
        private const val SHOT_PIECE_CLEARANCE = 24f

        /** Half a bounce: the next arc of a [WilyMechBurstOrbKind.SPLIT] orb then has its middle over the shooter. */
        private val SHOT_ORB_CLEARANCE = WilyMechBurstOrbKind.SPLIT.bounceLength / 2f

        /** How far an orb goes over the place of its wall hit before it falls, in art px. */
        private const val WALL_REBOUND_RISE = 8f

        /** The least that an orb rises over the place where the wooden shield throws it back, in art px. */
        private const val SHIELD_BOUNCE_MIN_RISE = 16f

        /** Harmless for this long after a bounce off the wooden shield: about half of the arc away from it. */
        private const val SHIELD_BOUNCE_HARMLESS_DUR = 0.35f

        /** The least that a hit costs: what a plain bullet does. */
        private const val MIN_DAMAGE = 5

        /**
         * How far, in art px, the area that takes hits reaches past the one that hurts, so that a shot whose muzzle is
         * already past the front of a near orb still hits it.
         */
        private const val DAMAGEABLE_MARGIN = 4f

        /** The sprite blinks out and in after a hit that does not break the orb, unlike the white blink of the fuse. */
        private const val HIT_BLINK_DUR = 0.15f
        private const val HIT_BLINK_STEP = 0.05f

        private const val SHAKE_DUR = 0.1f
        private const val SHAKE_INTERVAL = 0.05f
        private const val SHAKE = 0.002f

        /**
         * Frames of an orb strip after the [EMERGE_FRAMES]: all with the same outline and the skull in the same place, so
         * that the ball looks rigid (owner, 2026-12-24). No code draws the strip's frames 2, 4 to 6, 9 and 10.
         */
        private const val FLIGHT_FRAME = 3
        private const val BLINK_FRAME = 7
        private const val BLINK_FRAMES = 2
        private const val BLINK_FRAME_DUR = 0.06f
        private const val ORB_FRAMES = BLINK_FRAME + BLINK_FRAMES

        private const val BURST_FRAMES = 6
        private const val POP_FRAMES = 5
        private const val POP_CELL_SIZE = 64
        private const val BURST_FRAME_DUR = 0.05f

        private const val REGION_PREFIX = "phase_3/burst_orb/"
        private const val POP_REGION = "${WilyCapsuleOrb.TAG}/${WilyCapsuleOrb.LAUNCH_BURST}"
        private const val DRAW_VALUE = 9

        /** Once it has touched down, an orb shows over the fists (12 to 17), because it passes through them. */
        private const val TOUCHED_DOWN_DRAW_VALUE = 18

        private val orbFrames = Array<Array<TextureRegion>>()
        private val burstFrames = Array<Array<TextureRegion>>()
        private val popFrames = Array<TextureRegion>()

        /** The health that a hit of [damager] costs; 0 for a thing that hurts no normal enemy (a smoke puff). */
        fun damageFrom(damager: IDamagerEntity): Int {
            val breaksEveryOrb = when (damager) {
                is ChargedShot -> damager.fullyCharged
                is ReactorShot -> damager.big
                is PlayerSabreSlash -> damager.fullStrength
                is Axe, is MoonScythe -> true
                else -> false
            }
            if (breaksEveryOrb) return ConstVals.MAX_HEALTH
            val tableDamage = StandardDamageNegotiator.get(
                size = Size.MEDIUM,
                damager = damager
            )
            return if (tableDamage > 0 || damager is IProjectileEntity) maxOf(tableDamage, MIN_DAMAGE) else 0
        }
    }

    var kind = WilyMechBurstOrbKind.LOBBED
        private set
    var state = WilyMechBurstOrbState.FLYING
        private set

    /** True once it bursts or goes with the spark. */
    override val invincible: Boolean
        get() = state >= WilyMechBurstOrbState.BURSTING

    private val hurts: Boolean
        get() = when (state) {
            WilyMechBurstOrbState.FLYING -> stateTime >= EMERGE_DUR
            WilyMechBurstOrbState.LANDED -> true
            WilyMechBurstOrbState.BURSTING -> stateTime < BURST_DAMAGE_DUR
            WilyMechBurstOrbState.POPPING -> false
        }

    /** Where the current arc ends. */
    private val landing = Vector2()
    private val launch = Vector2()
    private val room = GameRectangle()
    private var floorY = 0f
    private var gravity = 0f
    private var arcDuration = 0f
    private var arcTime = 0f
    private var bouncesLeft = 0
    private var touchedDown = false
    private val attacks = CountedPlayerAttacks()

    /** Since the last hit that did not break it. */
    private var hitTime = 0f

    /** 1 to the right, -1 to the left: the way of the next arc. */
    private var bounceSign = 1f
    private var bounceSoundTime = 0f

    /** Since the last bounce off the wooden shield. */
    private var shieldBounceTime = 0f

    /** True once the wooden shield has thrown it back with no bounce left: that one extra arc is its last. */
    private var usedExtraArc = false
    private var stateTime = 0f

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (popFrames.isEmpty) {
            val kinds = WilyMechBurstOrbKind.entries
            for (i in 0 until kinds.size) {
                orbFrames.add(
                    loadStrip(
                        name = "$REGION_PREFIX${kinds[i].region}",
                        cellSize = kinds[i].cellSize,
                        frames = ORB_FRAMES
                    )
                )
                burstFrames.add(
                    loadStrip(
                        name = "$REGION_PREFIX${kinds[i].region}_burst",
                        cellSize = kinds[i].burstCellSize,
                        frames = BURST_FRAMES
                    )
                )
            }
            popFrames.addAll(
                loadStrip(
                    name = POP_REGION,
                    cellSize = POP_CELL_SIZE,
                    frames = POP_FRAMES
                )
            )
        }
        super.init()
        addComponent(UpdatablesComponent({ delta -> update(delta) }))
        addComponent(PointsComponent().also {
            it.putPoints(
                key = ConstKeys.HEALTH,
                value = WilyMechBurstOrbKind.BIG.health
            )
        })
    }

    private fun loadStrip(name: String, cellSize: Int, frames: Int): Array<TextureRegion> {
        val out = Array<TextureRegion>()
        services.assets.getTextureAtlas(TextureAsset.WILY_FINAL_BOSS.source).loadStrip(
            name = name,
            tag = TAG,
            frames = frames,
            width = cellSize,
            height = cellSize,
            out = out
        )
        return out
    }

    /**
     * @param spawnProps [ConstKeys.OWNER] the boss, [ConstKeys.TYPE] the [WilyMechBurstOrbKind], [ConstKeys.POSITION]
     * the center, [ConstKeys.TARGET] the center at the first touch of the floor or a wall, [ConstKeys.GROUND] the y of
     * the floor, [ConstKeys.RIGHT] true when it bounces on to the right, [ConstKeys.ROOM], and [ConstKeys.SOURCE] the
     * [CountedPlayerAttacks] of the big orb it comes from, if a player broke that one.
     */
    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        kind = spawnProps.get(ConstKeys.TYPE, WilyMechBurstOrbKind::class)!!
        size = kind.size
        room.set(spawnProps.get(ConstKeys.ROOM, GameRectangle::class)!!)
        landing.set(spawnProps.get(ConstKeys.TARGET, Vector2::class)!!)
        floorY = spawnProps.get(ConstKeys.GROUND, Float::class)!!
        val start = spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
        bounceSign = if (spawnProps.get(ConstKeys.RIGHT, Boolean::class)!!) 1f else -1f
        bouncesLeft = kind.bounces
        touchedDown = false
        bounceSoundTime = BOUNCE_SOUND_INTERVAL
        shieldBounceTime = SHIELD_BOUNCE_HARMLESS_DUR
        usedExtraArc = false
        attacks.clear()
        hitTime = HIT_BLINK_DUR
        setMaxHealth(kind.health)
        setHealthToMax()
        arcTime = 0f
        arcDuration = if (services.gameState.hardMode) kind.flightDurationHard else kind.flightDuration
        var rise = kind.rise * ConstVals.GAME_PX_PER_NES_PX
        val source = spawnProps.get(ConstKeys.SOURCE, CountedPlayerAttacks::class)
        if (source != null) {
            attacks.setTo(source)
            rise = riseFrom(
                center = start,
                rise = kind.rise,
                radius = kind.radius
            )
            arcDuration = WilyMechLobs.arcDuration(
                dy = landing.y - start.y,
                rise = rise,
                gravity = splitLeapGravity()
            )
        }
        gravity = WilyMechLobs.arc(
            dx = landing.x - start.x,
            dy = landing.y - start.y,
            rise = rise,
            duration = arcDuration,
            velocity = launch
        )
        body.setSize(2f * kind.hitRadius * ConstVals.GAME_PX_PER_NES_PX)
        body.setCenter(start)
        body.physics.velocity.set(launch)
        enterState(WilyMechBurstOrbState.FLYING)
    }

    /** The fall of a [WilyMechBurstOrbKind.SPLIT] orb that leaps out of a big one at rest: from higher up it takes longer. */
    private fun splitLeapGravity() = WilyMechLobs.arc(
        dx = 0f,
        dy = (WilyMechBurstOrbKind.SPLIT.radius - WilyMechBurstOrbKind.BIG.radius) * ConstVals.GAME_PX_PER_NES_PX,
        rise = WilyMechBurstOrbKind.SPLIT.rise * ConstVals.GAME_PX_PER_NES_PX,
        duration = arcDuration,
        velocity = GameObjectPools.fetch(Vector2::class)
    )

    /** The art px [rise] in game px, less what the ceiling over [center] takes off. */
    private fun riseFrom(center: Vector2, rise: Float, radius: Float) = ConstVals.GAME_PX_PER_NES_PX *
        WilyMechLobs.riseUnderCeiling(
            rise = rise,
            y = WilyMechFistMotion.toArtY(
                room = room,
                gameY = center.y
            ),
            radius = radius
        )

    /**
     * True when it bursts within [seconds], or has burst; never for a big one, whose two orbs still come. Its pieces fly
     * on after the burst.
     */
    fun endsWithin(seconds: Float) = kind != WilyMechBurstOrbKind.BIG && timeToBurst() <= seconds

    private fun timeToBurst() = when (state) {
        WilyMechBurstOrbState.FLYING -> arcDuration - arcTime + bouncesLeft * bounceDuration() + fuse()
        WilyMechBurstOrbState.LANDED -> fuse() - stateTime
        WilyMechBurstOrbState.BURSTING, WilyMechBurstOrbState.POPPING -> 0f
    }

    override fun canDamage(damageable: IDamageableEntity) =
        hurts && super.canDamage(damageable) && !heldOffFrom(damageable)

    private fun heldOffFrom(damageable: IDamageableEntity) = state < WilyMechBurstOrbState.BURSTING &&
        (shieldBounceTime < SHIELD_BOUNCE_HARMLESS_DUR || touchesAxeShieldOf(damageable))

    override fun hitShield(shieldFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) {
        if (state >= WilyMechBurstOrbState.BURSTING || !shieldFixture.isAxeShield()) return
        bounceOffAxeShield(shieldFixture.getBody().getCenter().x)
    }

    /**
     * A new arc from where it is, away from [holderX] and down to the floor, with the fall of its floor bounce. It counts
     * as one of its bounces, so the orb lives no longer for it. In its last arc or at rest it gets one arc more, once;
     * after that the shield puts it out, so that nobody can keep an orb, and with it the mouth card, going.
     */
    private fun bounceOffAxeShield(holderX: Float) {
        GameLogger.debug(TAG, "bounceOffAxeShield(): kind=$kind, state=$state, bouncesLeft=$bouncesLeft")
        requestToPlaySound(
            source = SoundAsset.DINK_SOUND,
            loop = false
        )
        shieldBounceTime = 0f
        if (bouncesLeft == 0 && usedExtraArc) {
            pop()
            return
        }
        if (bouncesLeft > 0) bouncesLeft-- else usedExtraArc = true

        val px = ConstVals.GAME_PX_PER_NES_PX
        val from = placeInRoom(GameObjectPools.fetch(Vector2::class))
        val height = from.y - (floorY + kind.radius * px)
        val rise = riseFrom(
            center = from,
            rise = (kind.bounceHeight - height / px).coerceAtLeast(SHIELD_BOUNCE_MIN_RISE),
            radius = kind.radius
        )
        val floorBounceGravity = WilyMechLobs.arc(
            dx = 0f,
            dy = 0f,
            rise = kind.bounceHeight * px,
            duration = bounceDuration(),
            velocity = GameObjectPools.fetch(Vector2::class)
        )
        bounceSign = if (from.x >= holderX) 1f else -1f
        touchedDown = true
        state = WilyMechBurstOrbState.FLYING
        stateTime = EMERGE_DUR
        body.setCenter(from)
        landing.set(from)
        startArcFromLanding(
            rise = rise,
            duration = WilyMechLobs.arcDuration(
                dy = -height,
                rise = rise,
                gravity = floorBounceGravity
            )
        )
        body.physics.velocity.set(launch)
    }

    override fun canBeDamagedBy(damager: IDamagerEntity) = !invincible && damager.rootPlayer != null &&
        !attacks.contains(damager) && damageFrom(damager) > 0

    override fun takeDamageFrom(damager: IDamagerEntity): Boolean {
        attacks.count(damager)
        translateHealth(-damageFrom(damager))
        GameLogger.debug(TAG, "takeDamageFrom(): kind=$kind, damager=$damager, health=${getCurrentHealth()}")
        if (isHealthDepleted()) {
            breakBy(damager.rootPlayer!!)
            return true
        }
        hitTime = 0f
        requestToPlaySound(
            source = SoundAsset.ENEMY_DAMAGE_SOUND,
            loop = false
        )
        return true
    }

    /**
     * Breaks it where it is, with the harmless spark in place of the burst. What comes out ignores the attacks that hit
     * this orb, and comes down clear of the [player]'s place.
     */
    private fun breakBy(player: IPlayer) {
        GameLogger.debug(TAG, "breakBy(): kind=$kind, state=$state, player=$player")
        val isBigOrb = kind == WilyMechBurstOrbKind.BIG
        val shooterX = WilyMechFistMotion.toArtX(
            room = room,
            gameX = player.body.getCenter().x
        )
        val from = placeInRoom(GameObjectPools.fetch(Vector2::class))
        pop()
        requestToPlaySound(
            source = if (isBigOrb) SoundAsset.WILY_BIG_LOB_BURST_SOUND else SoundAsset.WILY_LOB_BURST_SOUND,
            loop = false
        )
        for (i in 0 until 2) {
            if (isBigOrb) spawnSplitOrb(
                from = from,
                isSecondOrb = i == 1,
                shooterX = shooterX
            ) else spawnShotPiece(
                from = from,
                side = if (i == 0) -1f else 1f,
                shooterX = shooterX
            )
        }
    }

    /** The center, kept in the room: the last frame of an arc can go a little past the floor or a wall. */
    private fun placeInRoom(out: Vector2): Vector2 {
        val px = ConstVals.GAME_PX_PER_NES_PX
        val center = body.getCenter()
        val left = room.getX() + px * WilyMechLobs.wallX(
            atLeftWall = true,
            radius = kind.radius
        )
        val right = room.getX() + px * WilyMechLobs.wallX(
            atLeftWall = false,
            radius = kind.radius
        )
        return out.set(center.x.coerceIn(left, right), center.y.coerceAtLeast(floorY + kind.radius * px))
    }

    /** The mech is defeated: the orb goes with a harmless spark, and with no pieces. */
    override fun onBossDefeated(boss: AbstractBoss) = pop()

    private fun pop() {
        if (state >= WilyMechBurstOrbState.BURSTING) return
        body.physics.velocity.setZero()
        enterState(WilyMechBurstOrbState.POPPING)
    }

    private fun enterState(state: WilyMechBurstOrbState) {
        this.state = state
        stateTime = 0f
    }

    private fun update(delta: Float) {
        if ((owner as? WilyFinalBoss)?.defeated == true) pop()
        stateTime += delta
        bounceSoundTime += delta
        shieldBounceTime += delta
        hitTime += delta
        attacks.forgetEnded()
        when (state) {
            WilyMechBurstOrbState.FLYING -> {
                arcTime += delta
                if (arcTime >= arcDuration) touchDown()
                if (state != WilyMechBurstOrbState.FLYING) return
                if (touchedDown) reflectOffWalls()
                body.physics.velocity.set(launch.x, launch.y - gravity * (arcTime + delta / 2f))
            }

            WilyMechBurstOrbState.LANDED -> if (stateTime >= fuse()) burst()
            WilyMechBurstOrbState.BURSTING -> if (stateTime >= BURST_FRAMES * BURST_FRAME_DUR) destroy()
            WilyMechBurstOrbState.POPPING -> if (stateTime >= POP_FRAMES * BURST_FRAME_DUR) destroy()
        }
    }

    private fun fuse() = if (services.gameState.hardMode) kind.fuseHard else kind.fuse

    private fun bounceDuration() =
        if (services.gameState.hardMode) kind.bounceDurationHard else kind.bounceDuration

    /** The end of an arc: the next bounce, or the rest once none is left. */
    private fun touchDown() {
        GameLogger.debug(TAG, "touchDown(): kind=$kind, landing=$landing, bouncesLeft=$bouncesLeft")
        body.setCenter(landing)
        touchedDown = true
        if (kind == WilyMechBurstOrbKind.BIG) {
            requestToPlaySound(
                source = SoundAsset.WILY_BIG_LOB_LAND_SOUND,
                loop = false
            )
            shake()
        } else playBounceSound()
        if (bouncesLeft > 0) startBounce() else {
            body.physics.velocity.setZero()
            enterState(WilyMechBurstOrbState.LANDED)
        }
    }

    /**
     * From [landing] to the next one on the floor; past a wall, that is where the reflected arc comes down. From a wall
     * hit the orb falls to the floor in the time of a bounce.
     */
    private fun startBounce() {
        val leavesWall = kind == WilyMechBurstOrbKind.WALL && bouncesLeft == kind.bounces
        bouncesLeft--
        startArcFromLanding(
            rise = (if (leavesWall) WALL_REBOUND_RISE else kind.bounceHeight) * ConstVals.GAME_PX_PER_NES_PX,
            duration = bounceDuration()
        )
    }

    /** Starts the arc of [bounceSign] and moves [landing] to its end. */
    private fun startArcFromLanding(rise: Float, duration: Float) {
        val px = ConstVals.GAME_PX_PER_NES_PX
        val floorCenterY = floorY + kind.radius * px
        arcTime = 0f
        arcDuration = duration
        gravity = WilyMechLobs.arc(
            dx = bounceSign * kind.bounceLength * px,
            dy = floorCenterY - landing.y,
            rise = rise,
            duration = arcDuration,
            velocity = launch
        )
        val unreflectedX = landing.x + launch.x * arcDuration
        landing.set(reflectedX(unreflectedX), floorCenterY)
        if (landing.x != unreflectedX) bounceSign = -bounceSign
    }

    private fun reflectOffWalls() {
        val center = body.getCenter()
        val x = reflectedX(center.x)
        if (x == center.x) return
        body.setCenter(
            x = x,
            y = center.y
        )
        launch.x = if (x > center.x) abs(launch.x) else -abs(launch.x)
        playBounceSound()
    }

    /** [WilyMechLobs.reflectedX] in game px; an [x] between the walls comes back unchanged. */
    private fun reflectedX(x: Float): Float {
        val artX = WilyMechFistMotion.toArtX(
            room = room,
            gameX = x
        )
        val reflected = WilyMechLobs.reflectedX(
            x = artX,
            radius = kind.radius
        )
        return if (reflected == artX) x else room.getX() + reflected * ConstVals.GAME_PX_PER_NES_PX
    }

    private fun playBounceSound() {
        val orbs = MegaGameEntities.getOfTag(TAG).orderedItems()
        for (i in 0 until orbs.size)
            if ((orbs[i] as WilyMechBurstOrb).bounceSoundTime < BOUNCE_SOUND_INTERVAL) return
        bounceSoundTime = 0f
        requestToPlaySound(
            source = SoundAsset.WILY_LOB_LAND_SOUND,
            loop = false
        )
    }

    private fun burst() {
        GameLogger.debug(TAG, "burst(): kind=$kind, landing=$landing")
        enterState(WilyMechBurstOrbState.BURSTING)
        body.setSize(2f * kind.burstRadius * ConstVals.GAME_PX_PER_NES_PX)
        body.setCenter(landing)
        if (kind == WilyMechBurstOrbKind.BIG) {
            requestToPlaySound(
                source = SoundAsset.WILY_BIG_LOB_BURST_SOUND,
                loop = false
            )
            shake()
            spawnSplitOrb(
                from = landing,
                isSecondOrb = false
            )
            spawnSplitOrb(
                from = landing,
                isSecondOrb = true
            )
            return
        }
        requestToPlaySound(
            source = SoundAsset.WILY_LOB_BURST_SOUND,
            loop = false
        )
        spawnSkimPiece(side = -1f)
        spawnSkimPiece(side = 1f)
        spawnArcPiece(side = -1f)
        spawnArcPiece(side = 1f)
    }

    /** @param shooterX the art x of the player who broke the big orb, if one did: the orb comes down clear of it. */
    private fun spawnSplitOrb(from: Vector2, isSecondOrb: Boolean, shooterX: Float? = null) {
        val split = WilyMechBurstOrbKind.SPLIT
        val px = ConstVals.GAME_PX_PER_NES_PX
        val fromX = WilyMechFistMotion.toArtX(
            room = room,
            gameX = from.x
        )
        val splitX = WilyMechLobs.splitX(
            x = fromX,
            isSecondOrb = isSecondOrb
        )
        val landingX = if (shooterX == null) splitX else WilyMechLobs.clearLandingX(
            fromX = fromX,
            landingX = splitX,
            playerX = shooterX,
            clearance = SHOT_ORB_CLEARANCE
        )
        val orb = MegaEntityFactory.fetch(WilyMechBurstOrb::class)!!
        orb.spawn(
            props(
                ConstKeys.OWNER pairTo owner,
                ConstKeys.TYPE pairTo split,
                ConstKeys.POSITION pairTo from,
                ConstKeys.TARGET pairTo GameObjectPools.fetch(Vector2::class).set(
                    room.getX() + landingX * px,
                    floorY + split.radius * px
                ),
                ConstKeys.GROUND pairTo floorY,
                ConstKeys.RIGHT pairTo (splitX > fromX),
                ConstKeys.SOURCE pairTo (if (shooterX == null) null else attacks),
                ConstKeys.ROOM pairTo room,
                ConstKeys.CULL_OUT_OF_BOUNDS pairTo false
            )
        )
    }

    /** Along the floor: the piece to jump. */
    private fun spawnSkimPiece(side: Float) {
        val px = ConstVals.GAME_PX_PER_NES_PX
        spawnPiece(
            position = GameObjectPools.fetch(Vector2::class).set(landing.x, floorY + SKIM_HEIGHT * px),
            velocity = GameObjectPools.fetch(Vector2::class).set(side * SKIM_SPEED * px, 0f),
            gravity = 0f,
            duration = SKIM_DUR
        )
    }

    /** Over a standing Mega Man near the orb, and down to the floor. */
    private fun spawnArcPiece(side: Float) {
        val velocity = GameObjectPools.fetch(Vector2::class)
        val gravity = burstPieceArc(
            side = side,
            velocity = velocity
        )
        spawnPiece(
            position = landing,
            velocity = velocity,
            gravity = gravity,
            duration = ARC_DUR
        )
    }

    /** [WilyMechLobs.arc] of an arc piece of a burst on the floor. */
    private fun burstPieceArc(side: Float, velocity: Vector2) = WilyMechLobs.arc(
        dx = side * ARC_DISTANCE * ConstVals.GAME_PX_PER_NES_PX,
        dy = (WilyMechBurstPiece.RADIUS - kind.radius) * ConstVals.GAME_PX_PER_NES_PX,
        rise = ARC_RISE * ConstVals.GAME_PX_PER_NES_PX,
        duration = ARC_DUR,
        velocity = velocity
    )

    /** Out of an orb that a player broke: over a Mega Man near the orb, and down clear of [shooterX] (art px). */
    private fun spawnShotPiece(from: Vector2, side: Float, shooterX: Float) {
        val px = ConstVals.GAME_PX_PER_NES_PX
        val fromX = WilyMechFistMotion.toArtX(
            room = room,
            gameX = from.x
        )
        val landingX = WilyMechLobs.clearLandingX(
            fromX = fromX,
            landingX = fromX + side * SHOT_PIECE_DISTANCE,
            playerX = shooterX,
            clearance = SHOT_PIECE_CLEARANCE
        )
        val velocity = GameObjectPools.fetch(Vector2::class)
        val dy = floorY + WilyMechBurstPiece.RADIUS * px - from.y
        val rise = riseFrom(
            center = from,
            rise = SHOT_PIECE_RISE,
            radius = WilyMechBurstPiece.RADIUS
        )
        val duration = WilyMechLobs.arcDuration(
            dy = dy,
            rise = rise,
            gravity = burstPieceArc(
                side = side,
                velocity = velocity
            )
        )
        val gravity = WilyMechLobs.arc(
            dx = (landingX - fromX) * px,
            dy = dy,
            rise = rise,
            duration = duration,
            velocity = velocity
        )
        spawnPiece(
            position = from,
            velocity = velocity,
            gravity = gravity,
            duration = duration,
            source = attacks
        )
    }

    private fun spawnPiece(
        position: Vector2,
        velocity: Vector2,
        gravity: Float,
        duration: Float,
        source: CountedPlayerAttacks? = null
    ) {
        val piece = MegaEntityFactory.fetch(WilyMechBurstPiece::class)!!
        piece.spawn(
            props(
                ConstKeys.OWNER pairTo owner,
                ConstKeys.POSITION pairTo position,
                ConstKeys.TRAJECTORY pairTo velocity,
                ConstKeys.GRAVITY pairTo gravity,
                ConstKeys.DURATION pairTo duration,
                ConstKeys.SOURCE pairTo source,
                ConstKeys.ROOM pairTo room,
                ConstKeys.CULL_OUT_OF_BOUNDS pairTo false
            )
        )
    }

    /** Shorter than a fist's hit. */
    private fun shake() = services.events.submitEvent(
        Event(
            key = EventType.SHAKE_CAM,
            properties = props(
                ConstKeys.DURATION pairTo SHAKE_DUR,
                ConstKeys.INTERVAL pairTo SHAKE_INTERVAL,
                ConstKeys.X pairTo 0f,
                ConstKeys.Y pairTo SHAKE * ConstVals.PPM
            )
        )
    )

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        val projectile = Fixture(
            body = body,
            type = FixtureType.PROJECTILE,
            rawShape = GameCircle()
        )
        body.addFixture(projectile)
        val damager = Fixture(
            body = body,
            type = FixtureType.DAMAGER,
            rawShape = GameCircle()
        )
        body.addFixture(damager)
        val damageable = Fixture(
            body = body,
            type = FixtureType.DAMAGEABLE,
            rawShape = GameCircle()
        )
        damageable.drawingColor = Color.PURPLE
        body.addFixture(damageable)
        body.preProcess.put(ConstKeys.DEFAULT) {
            (projectile.rawShape as GameCircle).setRadius(body.getWidth() / 2f)
            (damager.rawShape as GameCircle).setRadius(body.getWidth() / 2f)
            (damageable.rawShape as GameCircle)
                .setRadius((kind.hitRadius + DAMAGEABLE_MARGIN) * ConstVals.GAME_PX_PER_NES_PX)
            projectile.setActive(hurts)
            damager.setActive(hurts)
            damageable.setActive(!invincible)
        }
        addComponent(
            DrawableShapesComponent(
                debugShapeSuppliers = gdxArrayOf(
                    { body.getBounds() },
                    { if (damageable.isActive()) damageable else null }
                ),
                debug = true
            )
        )
        return BodyComponentCreator.create(this, body)
    }

    override fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(
            key = TAG,
            sprite = GameSprite(DrawingPriority(
                section = DrawingSection.PLAYGROUND,
                value = DRAW_VALUE
            ))
        )
        .preProcess { _, sprite -> placeOrb(sprite) }
        .postProcess { _, sprite -> snapToPixelGrid(sprite) }
        .build()

    /** Runs after the sprites system has set the draw offset: the snap must include it. */
    private fun snapToPixelGrid(sprite: GameSprite) {
        val px = ConstVals.GAME_PX_PER_NES_PX
        sprite.drawOffsetX = round((sprite.x + sprite.drawOffsetX) / px) * px - sprite.x
        sprite.drawOffsetY = round((sprite.y + sprite.drawOffsetY) / px) * px - sprite.y
    }

    private fun placeOrb(sprite: GameSprite) {
        val step = (stateTime / BURST_FRAME_DUR).toInt()
        val cellSize = when (state) {
            WilyMechBurstOrbState.FLYING, WilyMechBurstOrbState.LANDED -> {
                sprite.setRegion(orbFrames[kind.ordinal][orbFrame()])
                kind.cellSize
            }

            WilyMechBurstOrbState.BURSTING -> {
                sprite.setRegion(burstFrames[kind.ordinal][step.coerceAtMost(BURST_FRAMES - 1)])
                kind.burstCellSize
            }

            WilyMechBurstOrbState.POPPING -> {
                sprite.setRegion(popFrames[step.coerceAtMost(POP_FRAMES - 1)])
                POP_CELL_SIZE
            }
        }
        val overFists = touchedDown || kind == WilyMechBurstOrbKind.SPLIT
        sprite.priority.value = if (overFists) TOUCHED_DOWN_DRAW_VALUE else DRAW_VALUE
        val size = cellSize * ConstVals.GAME_PX_PER_NES_PX
        sprite.setSize(size, size)
        sprite.setCenter(body.getCenter())
        sprite.hidden = !invincible && hitTime < HIT_BLINK_DUR && (hitTime / HIT_BLINK_STEP).toInt() % 2 == 0
    }

    private fun orbFrame(): Int {
        if (state == WilyMechBurstOrbState.FLYING) {
            val emerges = kind != WilyMechBurstOrbKind.SPLIT && stateTime < EMERGE_DUR
            if (emerges) return (stateTime / EMERGE_DUR * EMERGE_FRAMES).toInt()
            if (!touchedDown || bouncesLeft > 0) return FLIGHT_FRAME
        }
        return BLINK_FRAME + (stateTime / BLINK_FRAME_DUR).toInt() % BLINK_FRAMES
    }
}
