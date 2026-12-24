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

/**
 * [LOBBED] comes out of the mouth and bursts into pieces. [BIG] bursts into two [SPLIT] orbs, which burst into pieces.
 * Lengths are art px, times are seconds; [rise] is how far the arc goes over its start.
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
        flightDuration = 1.2f,
        flightDurationHard = 1.05f,
        fuse = 0.55f,
        fuseHard = 0.45f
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
        flightDurationHard = 0.65f,
        fuse = 0.4f,
        fuseHard = 0.35f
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
        flightDuration = 1.3f,
        flightDurationHard = 1.15f,
        fuse = 0.6f,
        fuseHard = 0.5f
    )
}

enum class WilyMechBurstOrbState { FLYING, LANDED, BURSTING, POPPING }

/**
 * A heavy orb that the phase 3 mech lobs out of its mouth. It lands on the floor at [ConstKeys.TARGET], blinks and
 * swells for its fuse, and bursts: two pieces skim the floor to both sides, two fly out in an arc over them
 * ([WilyMechBurstPiece]); a [WilyMechBurstOrbKind.BIG] one breaks into two more orbs instead.
 *
 * It runs on its own clock from its spawn, so it always ends, and it moves by that clock: it passes through blocks and
 * lands where the arc ends. It is iron: a landed one bounces shots off (owner, 2026-12-24) and takes no damage. Shots
 * pass through it in the air, where it can cross a line of fire to the open head, also that of a needle, an axe or a
 * moon scythe that rises from the floor.
 */
class WilyMechBurstOrb(services: MegaServices) : AbstractProjectile(services) {

    companion object {
        const val TAG = "WilyMechBurstOrb"

        /** Harmless while it comes out of the slot. */
        private const val EMERGE_DUR = 0.1f
        private const val EMERGE_FRAMES = 2

        /** The part of the burst that hurts. */
        private const val BURST_DAMAGE_DUR = 0.15f

        /** The last part of the fuse, in which the orb is swollen. */
        private const val SWELL_DUR = 0.18f
        private const val SQUASH_DUR = 0.08f

        private const val SKIM_SPEED = 112f
        private const val SKIM_DUR = 0.75f
        private const val SKIM_HEIGHT = 5f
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

        private val orbFrames = Array<Array<TextureRegion>>()
        private val burstFrames = Array<Array<TextureRegion>>()
        private val popFrames = Array<TextureRegion>()
    }

    var kind = WilyMechBurstOrbKind.LOBBED
        private set
    var state = WilyMechBurstOrbState.FLYING
        private set

    private val hurts: Boolean
        get() = when (state) {
            WilyMechBurstOrbState.FLYING -> stateTime >= EMERGE_DUR
            WilyMechBurstOrbState.LANDED -> true
            WilyMechBurstOrbState.BURSTING -> stateTime < BURST_DAMAGE_DUR
            WilyMechBurstOrbState.POPPING -> false
        }

    private val landing = Vector2()
    private val launch = Vector2()
    private val room = GameRectangle()
    private var gravity = 0f
    private var flightDuration = 0f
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
     * the center, [ConstKeys.TARGET] the center once it has landed, [ConstKeys.ROOM].
     */
    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        kind = spawnProps.get(ConstKeys.TYPE, WilyMechBurstOrbKind::class)!!
        size = kind.size
        room.set(spawnProps.get(ConstKeys.ROOM, GameRectangle::class)!!)
        landing.set(spawnProps.get(ConstKeys.TARGET, Vector2::class)!!)
        val start = spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
        flightDuration = if (services.gameState.hardMode) kind.flightDurationHard else kind.flightDuration
        gravity = WilyMechLobs.arc(
            dx = landing.x - start.x,
            dy = landing.y - start.y,
            rise = kind.rise * ConstVals.GAME_PX_PER_NES_PX,
            duration = flightDuration,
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
        when (state) {
            WilyMechBurstOrbState.FLYING -> {
                if (stateTime >= flightDuration) land()
                else body.physics.velocity.set(launch.x, launch.y - gravity * (stateTime + delta / 2f))
            }

            WilyMechBurstOrbState.LANDED -> if (stateTime >= fuse()) burst()
            WilyMechBurstOrbState.BURSTING -> if (stateTime >= BURST_FRAMES * BURST_FRAME_DUR) destroy()
            WilyMechBurstOrbState.POPPING -> if (stateTime >= POP_FRAMES * BURST_FRAME_DUR) destroy()
        }
    }

    private fun fuse() = if (services.gameState.hardMode) kind.fuseHard else kind.fuse

    private fun land() {
        GameLogger.debug(TAG, "land(): kind=$kind, landing=$landing")
        body.physics.velocity.setZero()
        body.setCenter(landing)
        enterState(WilyMechBurstOrbState.LANDED)
        val big = kind == WilyMechBurstOrbKind.BIG
        requestToPlaySound(if (big) SoundAsset.WILY_BIG_LOB_LAND_SOUND else SoundAsset.WILY_LOB_LAND_SOUND, false)
        if (big) shake()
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
        val orb = MegaEntityFactory.fetch(WilyMechBurstOrb::class)!!
        orb.spawn(
            props(
                ConstKeys.OWNER pairTo owner,
                ConstKeys.TYPE pairTo split,
                ConstKeys.POSITION pairTo landing,
                ConstKeys.TARGET pairTo GameObjectPools.fetch(Vector2::class).set(
                    room.getX() + artX * px,
                    floorY() + split.radius * px
                ),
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
            shield.setActive(state == WilyMechBurstOrbState.LANDED)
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
        val size = cellSize * ConstVals.GAME_PX_PER_NES_PX
        sprite.setSize(size, size)
        sprite.setCenter(body.getCenter())
    }

    private fun orbFrame(): Int {
        if (state == WilyMechBurstOrbState.FLYING) {
            val emerges = kind != WilyMechBurstOrbKind.SPLIT && stateTime < EMERGE_DUR
            return if (emerges) (stateTime / EMERGE_DUR * EMERGE_FRAMES).toInt()
            else PULSE_FRAME + (stateTime / PULSE_FRAME_DUR).toInt() % PULSE_FRAMES
        }
        if (stateTime < SQUASH_DUR) return SQUASH_FRAME
        val blink = (stateTime / BLINK_FRAME_DUR).toInt() % 2
        return blink + if (stateTime >= fuse() - SWELL_DUR) SWOLLEN_FRAME else BLINK_FRAME
    }
}
