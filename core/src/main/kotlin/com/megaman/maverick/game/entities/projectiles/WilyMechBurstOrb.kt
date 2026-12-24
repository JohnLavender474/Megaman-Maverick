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
import com.maverick.game.engine.damage.IDamageableEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setCenter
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
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistMotion
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechLobs
import com.megaman.maverick.game.entities.contracts.AbstractBoss
import com.megaman.maverick.game.entities.contracts.AbstractProjectile
import com.megaman.maverick.game.entities.utils.hardMode
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getCenter
import kotlin.math.abs

/**
 * [LOBBED] comes out of the mouth, bounces and bursts into pieces. [BIG] bursts into two [SPLIT] orbs, which bounce on and
 * burst into pieces. [WALL] flies to a wall, stays on it for its fuse and bursts into pieces along the wall.
 *
 * Lengths are art px, times are seconds; [rise] is how far the first arc goes over its start. After it come [bounces]
 * equal arcs, each [bounceLength] long and [bounceHeight] high.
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
    val fuseHard: Float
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
        flightDuration = 0.9f,
        flightDurationHard = 0.8f,
        bounces = 4,
        bounceLength = 62f,
        bounceHeight = 48f,
        bounceDuration = 0.5f,
        bounceDurationHard = 0.45f,
        fuse = 0.3f,
        fuseHard = 0.25f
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
        flightDuration = 0.5f,
        flightDurationHard = 0.45f,
        bounces = 2,
        bounceLength = 62f,
        bounceHeight = 48f,
        bounceDuration = 0.5f,
        bounceDurationHard = 0.45f,
        fuse = 0.2f,
        fuseHard = 0.2f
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
        flightDuration = 0.9f,
        flightDurationHard = 0.8f,
        bounces = 1,
        bounceLength = 80f,
        bounceHeight = 56f,
        bounceDuration = 0.6f,
        bounceDurationHard = 0.5f,
        fuse = 0.25f,
        fuseHard = 0.2f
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
        flightDuration = 0.8f,
        flightDurationHard = 0.7f,
        bounces = 0,
        bounceLength = 0f,
        bounceHeight = 0f,
        bounceDuration = 0f,
        bounceDurationHard = 0f,
        fuse = 0.45f,
        fuseHard = 0.4f
    )
}

/** [FLYING] lasts through every bounce; [LANDED] is the rest after the last one, on the floor or a wall. */
enum class WilyMechBurstOrbState { FLYING, LANDED, BURSTING, POPPING }

/**
 * A heavy orb that the phase 3 mech lobs out of its mouth. It comes down on the floor at [ConstKeys.TARGET], bounces on
 * from there in equal arcs and off the walls, blinks in its last arc, swells for its fuse where it lands, and bursts: two
 * pieces skim the floor to both sides, two fly out in an arc over them ([WilyMechBurstPiece]). A
 * [WilyMechBurstOrbKind.BIG] one breaks into two more orbs instead, and the pieces of a [WilyMechBurstOrbKind.WALL] one
 * go up and down its wall.
 *
 * It runs on its own clock from its spawn, so it always ends, and it moves by that clock: it passes through blocks, a
 * solid fist too, and touches down where its arc ends. It is iron: one that has landed on the floor bounces shots off
 * (owner, 2026-12-24) and takes no damage. Shots pass through it while it flies and bounces, where it can cross a line of
 * fire to the open head, also that of a needle, an axe or a moon scythe that rises from the floor; and always through one
 * at a wall, which is at the height of that head.
 */
class WilyMechBurstOrb(services: MegaServices) : AbstractProjectile(services) {

    companion object {
        const val TAG = "WilyMechBurstOrb"

        /** Harmless while it comes out of the slot. */
        private const val EMERGE_DUR = 0.1f
        private const val EMERGE_FRAMES = 2

        /** The part of the burst that hurts. */
        private const val BURST_DAMAGE_DUR = 0.15f

        /** The orbs together sound at most one bounce per this many seconds. */
        private const val BOUNCE_SOUND_INTERVAL = 0.2f

        /** The last part of the fuse, in which the orb is swollen. */
        private const val SWELL_DUR = 0.18f
        private const val SQUASH_DUR = 0.08f
        private const val BOUNCE_SQUASH_DUR = 0.05f

        private const val SKIM_SPEED = 112f
        private const val SKIM_DUR = 0.75f
        private const val SKIM_HEIGHT = 5f
        private const val WALL_DOWN_DUR = 0.6f
        private const val ARC_DISTANCE = 62f
        private const val ARC_RISE = 46f
        private const val ARC_DUR = 0.95f

        private const val SHAKE_DUR = 0.1f
        private const val SHAKE_INTERVAL = 0.05f
        private const val SHAKE = 0.002f

        /** Frames of an orb strip: out of the slot, the pulse, the landing's squash, the blink, the swollen blink. */
        private const val PULSE_FRAME = 2
        private const val PULSE_FRAMES = 4
        private const val PULSE_FRAME_DUR = 0.08f
        private const val SQUASH_FRAME = 6
        private const val BLINK_FRAME = 7
        private const val SWOLLEN_FRAME = 9
        private const val BLINK_FRAME_DUR = 0.06f
        private const val ORB_FRAMES = 11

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
    }

    var kind = WilyMechBurstOrbKind.LOBBED
        private set
    var state = WilyMechBurstOrbState.FLYING
        private set

    /** True from the last arc on, which it shows by its blink; never for a big one, whose two orbs still come. */
    val ends: Boolean
        get() = kind != WilyMechBurstOrbKind.BIG && (state != WilyMechBurstOrbState.FLYING || bouncesLeft == 0)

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
    private var gravity = 0f
    private var arcDuration = 0f
    private var arcTime = 0f
    private var bouncesLeft = 0
    private var touchedDown = false

    /** 1 to the right, -1 to the left: the way of the next arc. */
    private var bounceSign = 1f
    private var bounceSoundTime = 0f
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
    }

    private fun loadStrip(name: String, cellSize: Int, frames: Int): Array<TextureRegion> {
        val strip = services.assets.getTextureAtlas(TextureAsset.WILY_FINAL_BOSS.source).findRegion(name)
            ?: throw IllegalStateException("$TAG: no region $name in the WilyFinalBoss atlas; repack it")
        val out = Array<TextureRegion>()
        for (i in 0 until frames) out.add(TextureRegion(strip, i * cellSize, 0, cellSize, cellSize))
        return out
    }

    /**
     * @param spawnProps [ConstKeys.OWNER] the boss, [ConstKeys.TYPE] the [WilyMechBurstOrbKind], [ConstKeys.POSITION]
     * the center, [ConstKeys.TARGET] the center at the first touchdown, [ConstKeys.RIGHT] true when it bounces on to the
     * right, [ConstKeys.ROOM].
     */
    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        kind = spawnProps.get(ConstKeys.TYPE, WilyMechBurstOrbKind::class)!!
        size = kind.size
        room.set(spawnProps.get(ConstKeys.ROOM, GameRectangle::class)!!)
        landing.set(spawnProps.get(ConstKeys.TARGET, Vector2::class)!!)
        val start = spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
        bounceSign = if (spawnProps.get(ConstKeys.RIGHT, Boolean::class)!!) 1f else -1f
        bouncesLeft = kind.bounces
        touchedDown = false
        bounceSoundTime = BOUNCE_SOUND_INTERVAL
        arcTime = 0f
        arcDuration = if (services.gameState.hardMode) kind.flightDurationHard else kind.flightDuration
        gravity = WilyMechLobs.arc(
            dx = landing.x - start.x,
            dy = landing.y - start.y,
            rise = kind.rise * ConstVals.GAME_PX_PER_NES_PX,
            duration = arcDuration,
            velocity = launch
        )
        body.setSize(2f * kind.hitRadius * ConstVals.GAME_PX_PER_NES_PX)
        body.setCenter(start)
        body.physics.velocity.set(launch)
        enterState(WilyMechBurstOrbState.FLYING)
    }

    override fun canDamage(damageable: IDamageableEntity) = hurts && super.canDamage(damageable)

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

    /** The end of an arc: the next bounce, or the rest once none is left. */
    private fun touchDown() {
        GameLogger.debug(TAG, "touchDown(): kind=$kind, landing=$landing, bouncesLeft=$bouncesLeft")
        body.setCenter(landing)
        touchedDown = true
        if (kind == WilyMechBurstOrbKind.BIG) {
            requestToPlaySound(SoundAsset.WILY_BIG_LOB_LAND_SOUND, false)
            shake()
        } else playBounceSound()
        if (bouncesLeft > 0) startBounce() else {
            body.physics.velocity.setZero()
            enterState(WilyMechBurstOrbState.LANDED)
        }
    }

    /** From [landing] to the next one; past a wall, that is where the reflected arc comes down. */
    private fun startBounce() {
        val px = ConstVals.GAME_PX_PER_NES_PX
        bouncesLeft--
        arcTime = 0f
        arcDuration = if (services.gameState.hardMode) kind.bounceDurationHard else kind.bounceDuration
        gravity = WilyMechLobs.arc(
            dx = bounceSign * kind.bounceLength * px,
            dy = 0f,
            rise = kind.bounceHeight * px,
            duration = arcDuration,
            velocity = launch
        )
        val unreflectedX = landing.x + launch.x * arcDuration
        landing.x = reflectedX(unreflectedX)
        if (landing.x != unreflectedX) bounceSign = -bounceSign
    }

    private fun reflectOffWalls() {
        val center = body.getCenter()
        val x = reflectedX(center.x)
        if (x == center.x) return
        body.setCenter(x, center.y)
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
        requestToPlaySound(SoundAsset.WILY_LOB_LAND_SOUND, false)
    }

    private fun burst() {
        GameLogger.debug(TAG, "burst(): kind=$kind, landing=$landing")
        enterState(WilyMechBurstOrbState.BURSTING)
        body.setSize(2f * kind.burstRadius * ConstVals.GAME_PX_PER_NES_PX)
        body.setCenter(landing)
        if (kind == WilyMechBurstOrbKind.BIG) {
            requestToPlaySound(SoundAsset.WILY_BIG_LOB_BURST_SOUND, false)
            shake()
            spawnSplitOrb(second = false)
            spawnSplitOrb(second = true)
            return
        }
        requestToPlaySound(SoundAsset.WILY_LOB_BURST_SOUND, false)
        if (kind == WilyMechBurstOrbKind.WALL) {
            spawnWallPieces()
            return
        }
        spawnSkimPiece(side = -1f)
        spawnSkimPiece(side = 1f)
        spawnArcPiece(side = -1f)
        spawnArcPiece(side = 1f)
    }

    private fun floorY() = landing.y - kind.radius * ConstVals.GAME_PX_PER_NES_PX

    private fun spawnSplitOrb(second: Boolean) {
        val split = WilyMechBurstOrbKind.SPLIT
        val px = ConstVals.GAME_PX_PER_NES_PX
        val artX = WilyMechLobs.splitX(
            x = WilyMechFistMotion.toArtX(
                room = room,
                gameX = landing.x
            ),
            second = second
        )
        val splitX = room.getX() + artX * px
        val orb = MegaEntityFactory.fetch(WilyMechBurstOrb::class)!!
        orb.spawn(
            props(
                ConstKeys.OWNER pairTo owner,
                ConstKeys.TYPE pairTo split,
                ConstKeys.POSITION pairTo landing,
                ConstKeys.TARGET pairTo GameObjectPools.fetch(Vector2::class).set(
                    splitX,
                    floorY() + split.radius * px
                ),
                ConstKeys.RIGHT pairTo (splitX > landing.x),
                ConstKeys.ROOM pairTo room,
                ConstKeys.CULL_OUT_OF_BOUNDS pairTo false
            )
        )
    }

    /** Along the floor: the piece to jump. */
    private fun spawnSkimPiece(side: Float) {
        val px = ConstVals.GAME_PX_PER_NES_PX
        spawnPiece(
            position = GameObjectPools.fetch(Vector2::class).set(landing.x, floorY() + SKIM_HEIGHT * px),
            velocity = GameObjectPools.fetch(Vector2::class).set(side * SKIM_SPEED * px, 0f),
            gravity = 0f,
            duration = SKIM_DUR
        )
    }

    /** Along the wall: one piece to the ceiling, one down until it is over a Mega Man who stands on the floor. */
    private fun spawnWallPieces() {
        val px = ConstVals.GAME_PX_PER_NES_PX
        val left = landing.x < room.getX() + room.getWidth() / 2f
        val artX = WilyMechLobs.wallX(
            left = left,
            radius = SKIM_HEIGHT
        )
        val artY = WilyMechFistMotion.toArtY(
            room = room,
            gameY = landing.y
        )
        spawnPiece(
            position = GameObjectPools.fetch(Vector2::class).set(room.getX() + artX * px, landing.y),
            velocity = GameObjectPools.fetch(Vector2::class).set(0f, SKIM_SPEED * px),
            gravity = 0f,
            duration = (artY - WilyMechBurstPiece.RADIUS - WilyMechLobs.CEILING_Y) / SKIM_SPEED
        )
        spawnPiece(
            position = GameObjectPools.fetch(Vector2::class).set(room.getX() + artX * px, landing.y),
            velocity = GameObjectPools.fetch(Vector2::class).set(0f, -SKIM_SPEED * px),
            gravity = 0f,
            duration = WALL_DOWN_DUR
        )
    }

    /** Over a standing Mega Man near the orb, and down to the floor. */
    private fun spawnArcPiece(side: Float) {
        val px = ConstVals.GAME_PX_PER_NES_PX
        val velocity = GameObjectPools.fetch(Vector2::class)
        val gravity = WilyMechLobs.arc(
            dx = side * ARC_DISTANCE * px,
            dy = (WilyMechBurstPiece.RADIUS - kind.radius) * px,
            rise = ARC_RISE * px,
            duration = ARC_DUR,
            velocity = velocity
        )
        spawnPiece(
            position = landing,
            velocity = velocity,
            gravity = gravity,
            duration = ARC_DUR
        )
    }

    private fun spawnPiece(position: Vector2, velocity: Vector2, gravity: Float, duration: Float) {
        val piece = MegaEntityFactory.fetch(WilyMechBurstPiece::class)!!
        piece.spawn(
            props(
                ConstKeys.OWNER pairTo owner,
                ConstKeys.POSITION pairTo position,
                ConstKeys.TRAJECTORY pairTo velocity,
                ConstKeys.GRAVITY pairTo gravity,
                ConstKeys.DURATION pairTo duration,
                ConstKeys.ROOM pairTo room,
                ConstKeys.CULL_OUT_OF_BOUNDS pairTo false
            )
        )
    }

    /** Shorter than a fist's hit. */
    private fun shake() = services.events.submitEvent(
        Event(
            EventType.SHAKE_CAM, props(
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
        val projectile = Fixture(body, FixtureType.PROJECTILE, GameCircle())
        body.addFixture(projectile)
        val damager = Fixture(body, FixtureType.DAMAGER, GameCircle())
        body.addFixture(damager)
        val shield = Fixture(body, FixtureType.SHIELD, GameCircle())
        shield.drawingColor = Color.CYAN
        body.addFixture(shield)
        body.preProcess.put(ConstKeys.DEFAULT) {
            (projectile.rawShape as GameCircle).setRadius(body.getWidth() / 2f)
            (damager.rawShape as GameCircle).setRadius(body.getWidth() / 2f)
            (shield.rawShape as GameCircle).setRadius(body.getWidth() / 2f)
            projectile.setActive(hurts)
            damager.setActive(hurts)
            shield.setActive(state == WilyMechBurstOrbState.LANDED && kind != WilyMechBurstOrbKind.WALL)
        }
        addComponent(
            DrawableShapesComponent(
                debugShapeSuppliers = gdxArrayOf({ body.getBounds() }, { if (shield.isActive()) shield else null }),
                debug = true
            )
        )
        return BodyComponentCreator.create(this, body)
    }

    override fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(TAG, GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, DRAW_VALUE)))
        .preProcess { _, sprite -> placeOrb(sprite) }
        .build()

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
    }

    private fun orbFrame(): Int {
        if (state == WilyMechBurstOrbState.FLYING) {
            val emerges = kind != WilyMechBurstOrbKind.SPLIT && stateTime < EMERGE_DUR
            if (emerges) return (stateTime / EMERGE_DUR * EMERGE_FRAMES).toInt()
            if (touchedDown && arcTime < BOUNCE_SQUASH_DUR) return SQUASH_FRAME
            if (touchedDown && bouncesLeft == 0) return BLINK_FRAME + blinkStep()
            return PULSE_FRAME + (stateTime / PULSE_FRAME_DUR).toInt() % PULSE_FRAMES
        }
        if (stateTime < SQUASH_DUR && kind != WilyMechBurstOrbKind.WALL) return SQUASH_FRAME
        return blinkStep() + if (stateTime >= fuse() - SWELL_DUR) SWOLLEN_FRAME else BLINK_FRAME
    }

    private fun blinkStep() = (stateTime / BLINK_FRAME_DUR).toInt() % 2
}
