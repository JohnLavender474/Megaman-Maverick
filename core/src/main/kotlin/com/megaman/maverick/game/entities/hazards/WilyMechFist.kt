package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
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
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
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
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistLane
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistMotion
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechSide
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechVeins
import com.megaman.maverick.game.entities.contracts.IHazard
import com.megaman.maverick.game.entities.contracts.IOwnable
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.explosions.Explosion
import com.megaman.maverick.game.entities.projectiles.Bullet
import com.megaman.maverick.game.entities.utils.hardMode
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.players.asPlayer
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.BodyLabel
import com.megaman.maverick.game.world.body.FixtureLabel
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getCenter

/** The steps of a phase 3 fist ([WilyMechFist]). */
enum class WilyMechFistState { ENTERING, REST, MOVE_AWAY, AWAY, TELL, FLY, STUCK, RETURN }

/**
 * A rocket fist of the phase 3 mech (`WilyFinalBoss`), one per side, on a vein tether from the mech's wrist. The boss
 * commands it ([punch], [moveAway], [returnToRest], [releaseStuck]); the fist runs the motion of each command.
 *
 * The glow rule (owner, 2026-12-18): the fist hurts on touch while its rocket glow or its punch flame shows, and in the
 * same states it takes damage from Mega Man's shots. A stuck fist shows neither: it is safe, it takes no damage, and
 * its top is a platform. A fist whose health runs out explodes; the boss replaces it.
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
        const val STUCK_DUR = 2f

        /** Speeds in tiles per second. */
        private const val FLY_SPEED = 14f
        private const val FLY_SPEED_HARD = 16f
        private const val RETURN_SPEED = 8f
        private const val ENTRY_SPEED = 8f
        private const val ART_PX_PER_TILE = ConstVals.PPM / ConstVals.GAME_PX_PER_NES_PX

        private const val GLOW_FRAMES = 4
        private const val GLOW_FRAME_DUR = 0.08f
        private const val GLOW_CELL_LONG = 64
        private const val GLOW_CELL_SHORT = 32

        /** The glow cell's top is 11 art px over the fist cell's top: its bottom is 5 px under the cell's bottom. */
        private const val GLOW_CELL_BOTTOM_FROM_CELL_BOTTOM = -5f
        private const val FLAME_FRAMES = 4
        private const val FLAME_FRAME_DUR = 0.05f
        private const val FLAME_CELL_WIDTH = 32
        private const val FLAME_CELL_HEIGHT = 48
        private const val LIGHT_FRAMES = 5
        private const val LIT_FRAME = 4

        /** The tether joints: one every [WilyMechVeins.JOINT_SPACING] art px from the wrist to the nozzle. */
        private const val TETHER_JOINTS = 32
        private val TETHER_KEYS = Array(TETHER_JOINTS) { "tether_$it" }

        /** Shown only when the nozzle is this many art px from its rest place: at rest the fist covers the wrist. */
        private const val TETHER_MIN_LENGTH = 4f

        private const val BLOCK_HEIGHT = 0.25f
        private const val WALL_HIT_SHAKE_DUR = 0.25f
        private const val WALL_HIT_SHAKE_INTERVAL = 0.05f
        private const val WALL_HIT_SHAKE_X = 0.002f

        private const val SIDE_LIGHT = "phase_3/mech/fist/light"
        private const val SIDE_TELL = "phase_3/mech/fist/tell"
        private const val SIDE_STUCK = "phase_3/mech/fist/stuck_wall"
        private const val SIDE_GLOW = "phase_3/mech/fist/glow"
        private const val SIDE_FLAME = "phase_3/mech/fist/flame"

        private val sideLitFrames = Array<TextureRegion>()
        private val sideTellFrames = Array<TextureRegion>()
        private val sideGlowFrames = Array<TextureRegion>()
        private val flameFrames = Array<TextureRegion>()
        private val tetherJoint = Array<TextureRegion>()
        private val regions = ObjectMap<String, TextureRegion>()
    }

    override var owner: WilyFinalBoss? = null

    var side = WilyMechSide.LEFT
        private set
    var state = WilyMechFistState.REST
        private set
    var lane = WilyMechFistLane.HIGH
        private set
    var health = MAX_HEALTH
        private set

    /** True while the fist hurts on touch and can be hurt: its glow or its flame shows. */
    val hurts: Boolean
        get() = glowShown() || flameShown()

    override val invincible: Boolean
        get() = !hurts || !damageBlinkTimer.isFinished()

    /** The fist's center in art px of the standing mech ([WilyMechFistMotion]). */
    private val center = Vector2()
    private val moveFrom = Vector2()
    private val room = GameRectangle()
    private val stateTimer = Timer()
    private val damageBlinkTimer = Timer(DAMAGE_BLINK_DUR)
    private var holdsStuck = false
    private var clock = 0f
    private var block: Block? = null
    private lateinit var damagerFixture: Fixture
    private lateinit var damageableFixture: Fixture

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.WILY_FINAL_BOSS.source)
            val sideCellWidth = WilyMechFistMotion.SIDE_CELL_WIDTH
            val sideCellHeight = WilyMechFistMotion.SIDE_CELL_HEIGHT
            val light = atlas.findRegion(SIDE_LIGHT)
            for (i in 0 until LIGHT_FRAMES) sideLitFrames.add(
                TextureRegion(light, i * sideCellWidth, 0, sideCellWidth, sideCellHeight)
            )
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
            tetherJoint.add(
                TextureRegion(
                    atlas.findRegion(WilyMechVeins.JOINT_REGION),
                    WilyMechVeins.DIM_FRAME * WilyMechVeins.JOINT_CELL_SIZE,
                    0,
                    WilyMechVeins.JOINT_CELL_SIZE,
                    WilyMechVeins.JOINT_CELL_SIZE
                )
            )
        }
        super.init()
        addComponent(defineBodyComponent())
        addComponent(defineSpritesComponent())
        addComponent(UpdatablesComponent({ delta -> update(delta) }))
    }

    /**
     * @param spawnProps [ConstKeys.OWNER] the boss, [ConstKeys.ROOM] the boss room, [ConstKeys.SIDE] its
     * [WilyMechSide], [ConstKeys.ENTER] true for a replacement that flies in from above its top corner (else it spawns
     * at rest).
     */
    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        owner = spawnProps.get(ConstKeys.OWNER, WilyFinalBoss::class)!!
        room.set(spawnProps.get(ConstKeys.ROOM, GameRectangle::class)!!)
        side = spawnProps.get(ConstKeys.SIDE, WilyMechSide::class)!!
        health = MAX_HEALTH
        damageBlinkTimer.setToEnd()
        holdsStuck = false
        clock = 0f
        lane = WilyMechFistLane.HIGH
        val enters = spawnProps.getOrDefault(ConstKeys.ENTER, false, Boolean::class)
        if (enters) {
            center.set(restX(), WilyMechFistMotion.ENTRY_Y)
            state = WilyMechFistState.ENTERING
            services.audio.playSound(SoundAsset.JET_SOUND, false)
        } else {
            center.set(restX(), WilyMechFistMotion.REST_Y)
            state = WilyMechFistState.REST
        }
        placeBody()
        applyFixtures()
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        destroyBlock()
        owner = null
    }

    /** Starts a punch from rest: the tell (the lane locks), the flight across the room, the stick, the return. */
    fun punch(lane: WilyMechFistLane, holdsStuck: Boolean) {
        check(state == WilyMechFistState.REST) { "$TAG: punch() in state $state; a fist punches only from rest" }
        this.lane = lane
        this.holdsStuck = holdsStuck
        moveFrom.set(center)
        goTo(
            state = WilyMechFistState.TELL,
            duration = TELL_DUR
        )
    }

    /** A punch that [punch] told to hold stays stuck until this call; then it returns. */
    fun releaseStuck() {
        holdsStuck = false
        if (state == WilyMechFistState.STUCK) startReturn()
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

    private fun update(delta: Float) {
        if (owner!!.frozen) {
            applyFixtures()
            return
        }
        clock += delta
        damageBlinkTimer.update(delta)
        stateTimer.update(delta)
        when (state) {
            WilyMechFistState.ENTERING ->
                if (stepToRest(tilesPerSecond = ENTRY_SPEED, delta = delta)) state = WilyMechFistState.REST

            WilyMechFistState.REST, WilyMechFistState.AWAY -> {}

            WilyMechFistState.MOVE_AWAY -> {
                lerpFromTo(
                    x = mirrorX(WilyMechFistMotion.MOVE_AWAY_X),
                    y = WilyMechFistMotion.MOVE_AWAY_Y
                )
                if (stateTimer.isFinished()) state = WilyMechFistState.AWAY
            }

            WilyMechFistState.TELL -> {
                lerpFromTo(
                    x = restX(),
                    y = WilyMechFistMotion.laneCenterY(lane)
                )
                if (stateTimer.isFinished()) {
                    state = WilyMechFistState.FLY
                    services.audio.playSound(SoundAsset.JET_SOUND, false)
                }
            }

            WilyMechFistState.FLY -> {
                val speed = if (services.gameState.hardMode) FLY_SPEED_HARD else FLY_SPEED
                val arrived = stepToward(
                    x = mirrorX(WilyMechFistMotion.stuckCenterX(lane)),
                    y = WilyMechFistMotion.laneCenterY(lane),
                    tilesPerSecond = speed,
                    delta = delta
                )
                if (arrived) stick()
            }

            WilyMechFistState.STUCK -> if (!holdsStuck && stateTimer.isFinished()) startReturn()

            WilyMechFistState.RETURN ->
                if (stepToRest(tilesPerSecond = RETURN_SPEED, delta = delta)) state = WilyMechFistState.REST
        }
        placeBody()
        applyFixtures()
    }

    private fun mirrorX(x: Float) = WilyMechFistMotion.mirrorX(
        x = x,
        side = side
    )

    private fun restX() = mirrorX(WilyMechFistMotion.REST_X)

    private fun stepToRest(tilesPerSecond: Float, delta: Float) = stepToward(
        x = restX(),
        y = WilyMechFistMotion.REST_Y,
        tilesPerSecond = tilesPerSecond,
        delta = delta
    )

    private fun goTo(state: WilyMechFistState, duration: Float) {
        this.state = state
        stateTimer.resetDuration(duration)
    }

    private fun stepToward(x: Float, y: Float, tilesPerSecond: Float, delta: Float) =
        WilyMechFistMotion.stepToward(
            position = center,
            targetX = x,
            targetY = y,
            step = tilesPerSecond * ART_PX_PER_TILE * delta
        )

    private fun lerpFromTo(x: Float, y: Float) {
        val t = stateTimer.getRatio()
        center.set(moveFrom.x + (x - moveFrom.x) * t, moveFrom.y + (y - moveFrom.y) * t)
    }

    private fun stick() {
        goTo(
            state = WilyMechFistState.STUCK,
            duration = STUCK_DUR
        )
        services.audio.playSound(SoundAsset.SMB3_THWOMP_SOUND, false)
        services.events.submitEvent(
            Event(
                EventType.SHAKE_CAM, props(
                    ConstKeys.DURATION pairTo WALL_HIT_SHAKE_DUR,
                    ConstKeys.INTERVAL pairTo WALL_HIT_SHAKE_INTERVAL,
                    ConstKeys.X pairTo WALL_HIT_SHAKE_X * ConstVals.PPM,
                    ConstKeys.Y pairTo 0f
                )
            )
        )
        spawnBlock()
    }

    private fun startReturn() {
        destroyBlock()
        state = WilyMechFistState.RETURN
    }

    /** The platform on the stuck fist's top, over the part that the wall does not cover. */
    private fun spawnBlock() {
        val bounds = fistBounds(GameObjectPools.fetch(GameRectangle::class))
        val cut = WilyMechFistMotion.STUCK_DEPTH * ConstVals.GAME_PX_PER_NES_PX
        val width = bounds.getWidth() - cut
        val x = if (side == WilyMechSide.LEFT) bounds.getX() else bounds.getX() + cut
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
                ConstKeys.BOUNDS pairTo GameObjectPools.fetch(GameRectangle::class).set(
                    x,
                    bounds.getMaxY() - BLOCK_HEIGHT * ConstVals.PPM,
                    width,
                    BLOCK_HEIGHT * ConstVals.PPM
                ),
                ConstKeys.BODY_LABELS pairTo objectSetOf(BodyLabel.COLLIDE_DOWN_ONLY)
            )
        )
        this.block = block
    }

    private fun destroyBlock() {
        block?.destroy()
        block = null
    }

    private fun glowShown() = when (state) {
        WilyMechFistState.REST, WilyMechFistState.MOVE_AWAY, WilyMechFistState.AWAY, WilyMechFistState.TELL,
        WilyMechFistState.RETURN -> true

        else -> false
    }

    private fun flameShown() = state == WilyMechFistState.ENTERING || state == WilyMechFistState.FLY

    override fun canBeDamagedBy(damager: IDamagerEntity) =
        !invincible && damager is IOwnable<*> && damager.owner.asPlayer != null

    override fun takeDamageFrom(damager: IDamagerEntity): Boolean {
        health -= if (damager is Bullet) 1 else 2
        damageBlinkTimer.reset()
        services.audio.playSound(SoundAsset.ENEMY_DAMAGE_SOUND, false)
        if (health <= 0) explode()
        return true
    }

    private fun explode() {
        GameLogger.debug(TAG, "explode(): side=$side")
        val explosion = MegaEntityFactory.fetch(Explosion::class)!!
        explosion.spawn(
            props(
                ConstKeys.POSITION pairTo body.getCenter(),
                ConstKeys.DAMAGER pairTo false
            )
        )
        services.audio.playSound(SoundAsset.EXPLOSION_2_SOUND, false)
        destroy()
    }

    /** The fist's bounds in game px. */
    private fun fistBounds(out: GameRectangle): GameRectangle {
        val px = ConstVals.GAME_PX_PER_NES_PX
        val width = WilyMechFistMotion.FIST_LONG * px
        val height = WilyMechFistMotion.FIST_SHORT * px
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

    /** The damager and the damageable are on in the same states: while the glow or the flame shows. */
    private fun applyFixtures() {
        val on = hurts
        applyFixture(damagerFixture, on)
        applyFixture(damageableFixture, on)
    }

    private fun applyFixture(fixture: Fixture, on: Boolean) {
        (fixture.rawShape as GameRectangle).setSize(body.getWidth(), body.getHeight())
        fixture.setActive(on)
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

        body.preProcess.put(ConstKeys.DEFAULT) { applyFixtures() }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))
        return BodyComponentCreator.create(this, body)
    }

    /** The fist cell's bottom left in game px for the fist's center. */
    private fun cellBottomLeft(out: Vector2): Vector2 {
        val cellLeft = center.x - WilyMechFistMotion.SIDE_CENTER_IN_CELL_X
        val cellBottom = center.y - WilyMechFistMotion.SIDE_CENTER_IN_CELL_Y + WilyMechFistMotion.SIDE_CELL_HEIGHT
        return WilyMechFistMotion.toGame(
            room = room,
            artX = cellLeft,
            artY = cellBottom,
            out = out
        )
    }

    private fun defineSpritesComponent(): SpritesComponent {
        val px = ConstVals.GAME_PX_PER_NES_PX
        val builder = SpritesComponentBuilder()
            .sprite(TAG, GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 2)))
            .preProcess { _, sprite ->
                sprite.setRegion(fistRegion())
                sprite.setSize(WilyMechFistMotion.SIDE_CELL_WIDTH * px, WilyMechFistMotion.SIDE_CELL_HEIGHT * px)
                val bottomLeft = cellBottomLeft(GameObjectPools.fetch(Vector2::class))
                sprite.setPosition(bottomLeft.x, bottomLeft.y)
                sprite.setFlip(side == WilyMechSide.RIGHT, false)
                sprite.hidden = !damageBlinkTimer.isFinished() &&
                    (damageBlinkTimer.time / DAMAGE_BLINK_INTERVAL).toInt() % 2 == 0
            }
            .sprite(ROCKET_GLOW, GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 1)))
            .preProcess { _, sprite ->
                sprite.hidden = !glowShown()
                sprite.setRegion(sideGlowFrames[(clock / GLOW_FRAME_DUR).toInt() % GLOW_FRAMES])
                sprite.setSize(GLOW_CELL_SHORT * px, GLOW_CELL_LONG * px)
                val bottomLeft = cellBottomLeft(GameObjectPools.fetch(Vector2::class))
                val offsetX = if (side == WilyMechSide.LEFT) -8f else 40f
                sprite.setPosition(bottomLeft.x + offsetX * px, bottomLeft.y + GLOW_CELL_BOTTOM_FROM_CELL_BOTTOM * px)
                sprite.setFlip(side == WilyMechSide.RIGHT, false)
            }
            .sprite(FLAME, GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 1)))
            .preProcess { _, sprite ->
                sprite.hidden = !flameShown()
                sprite.setRegion(flameFrames[(clock / FLAME_FRAME_DUR).toInt() % FLAME_FRAMES])
                sprite.setSize(FLAME_CELL_WIDTH * px, FLAME_CELL_HEIGHT * px)
                val bottomLeft = cellBottomLeft(GameObjectPools.fetch(Vector2::class))
                val offsetX = if (side == WilyMechSide.LEFT) -26f else 58f
                sprite.setPosition(bottomLeft.x + offsetX * px, bottomLeft.y)
                sprite.setFlip(side == WilyMechSide.RIGHT, false)
            }
        for (i in 0 until TETHER_JOINTS) {
            builder.sprite(TETHER_KEYS[i], GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 1)))
            builder.preProcess { _, sprite -> placeTetherJoint(i, sprite) }
        }
        return builder.build()
    }

    private fun fistRegion(): TextureRegion = when (state) {
        WilyMechFistState.STUCK -> regions[SIDE_STUCK]
        WilyMechFistState.TELL -> sideTellFrames[(stateTimer.time / TELL_BLINK_INTERVAL).toInt() % 2]
        else -> sideLitFrames[LIT_FRAME]
    }

    /** The tether: joints on the line from the wrist to the nozzle, which is on the fist's outer side. */
    private fun placeTetherJoint(index: Int, sprite: GameSprite) {
        val wristX = mirrorX(WilyMechFistMotion.WRIST_X)
        val wristY = WilyMechFistMotion.WRIST_Y
        val outward = if (side == WilyMechSide.LEFT) -1f else 1f
        val nozzleX = center.x + outward * WilyMechFistMotion.FIST_LONG / 2f
        val nozzleY = center.y
        val restNozzleX = restX() + outward * WilyMechFistMotion.FIST_LONG / 2f
        val fromRest = Vector2.dst(nozzleX, nozzleY, restNozzleX, WilyMechFistMotion.REST_Y)
        val length = Vector2.dst(wristX, wristY, nozzleX, nozzleY)
        val along = index * WilyMechVeins.JOINT_SPACING
        sprite.hidden = fromRest < TETHER_MIN_LENGTH || along > length
        if (sprite.hidden) return
        val t = if (length == 0f) 0f else along / length
        val px = ConstVals.GAME_PX_PER_NES_PX
        val size = WilyMechVeins.JOINT_CELL_SIZE
        sprite.setRegion(tetherJoint[0])
        sprite.setSize(size * px, size * px)
        val point = WilyMechFistMotion.toGame(
            room = room,
            artX = wristX + (nozzleX - wristX) * t - size / 2f,
            artY = wristY + (nozzleY - wristY) * t + size / 2f,
            out = GameObjectPools.fetch(Vector2::class)
        )
        sprite.setPosition(point.x, point.y)
    }

    override fun getType() = EntityType.HAZARD
}
