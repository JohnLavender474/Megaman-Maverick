package com.megaman.maverick.game.entities.projectiles

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Interpolation
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.shapes.IGameShape2D
import com.maverick.game.engine.damage.IDamageableEntity
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.events.Event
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
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechCubeBurst
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechCubeJunkField
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechCubePrintSprite
import com.megaman.maverick.game.entities.contracts.AbstractBoss
import com.megaman.maverick.game.entities.contracts.AbstractProjectile
import com.megaman.maverick.game.entities.contracts.IProjectileEntity
import com.megaman.maverick.game.entities.decorations.WilyMechCubeDebris
import com.megaman.maverick.game.entities.utils.GroundProbe
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.players.asPlayer
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getCenter
import kotlin.math.abs

/** The steps of a cube, in order; a shot can take it from any step after [PRINTING] to [BREAKING]. */
enum class WilyMechCubeState { PRINTING, HOLDING, AIMING, FLYING, BREAKING }

/**
 * A cube of the phase 3 mech, on its own clock from its spawn, so no card that ends leaves it hanging. The mech's mouth
 * prints it in the air ([WilyMechCubePrintSprite]; harmless, and no shot hits it). It hovers until
 * [ConstKeys.DELAY] after its spawn, locks its aim on the [ConstKeys.PLAYER]'s center, flashes and draws back for
 * [AIM_DUR], then speeds up and flies straight there. It breaks on a player, on a block, when it leaves the room
 * ([ConstKeys.ROOM]; the walls let boss shots pass), and when Mega Man's shots take its [MAX_HEALTH].
 *
 * Each break throws junk ([WilyMechCubeBurst], drawn by a [WilyMechCubeDebris] that outlives the cube): the crash on a
 * block is the heavy one, with dust on the surface, a short camera shake and the deep crash sound; the other breaks
 * are lighter and go the way of the hit. A shot that does not break the cube flashes it white, nudges its sprite and
 * knocks 2 pieces off. The junk, the flash, the nudge, the strain before the launch and the afterimage in flight are
 * only drawn: the body, its speeds and its timings do not change with them.
 */
class WilyMechCube(services: MegaServices) : AbstractProjectile(services, size = Size.MEDIUM), IDamageableEntity {

    companion object {
        const val TAG = "WilyMechCube"

        /** Buster shots; any other shot of Mega Man breaks a cube at once. */
        const val MAX_HEALTH = 3

        const val AIM_DUR = 0.3f
        const val BREAK_DUR = 0.24f

        /** The hover of a finished cube, and how far it draws back from its course in its aim, in art px. */
        private const val HOVER_ART_PX = 1.5f
        private const val HOVER_PERIOD = 1.6f
        private const val HOVER_EASE_DUR = 0.4f
        private const val DRAW_BACK_ART_PX = 6f

        /** A cube goes from rest to its speed in this many seconds. */
        private const val LAUNCH_RAMP_DUR = 0.1f

        private const val CELL_SIZE = 24
        private const val BODY_SIZE = 1.25f
        private const val DRAW_VALUE = 9

        /** The beam and the unfinished cube: over the mech and the tiles, under Mega Man. */
        private const val PRINT_DRAW_VALUE = -2
        private const val PRINT_KEY = "print"

        /** A shot that does not break the cube: the white frame, and the sprite pushed the way of the shot. */
        private const val HIT_FLASH_DUR = 0.066f
        private const val HIT_NUDGE_DUR = 0.1f
        private const val HIT_NUDGE_ART_PX = 2f

        /** The end of the aim: the sprite trembles across its course. */
        private const val STRAIN_DUR = 0.15f
        private const val STRAIN_STEP = 1f / 30f
        private const val STRAIN_ART_PX = 1f

        /** The afterimage of a cube at speed: one copy behind it, near and far in turn. */
        private const val TRAIL_KEY = "trail"
        private const val TRAIL_STEP = 1f / 30f
        private const val TRAIL_NEAR_ART_PX = 6f
        private const val TRAIL_FAR_ART_PX = 12f

        /** The crash on a block shakes the camera along the hit, shorter than a fist's impact (0.25 s). */
        private const val CRASH_SHAKE_DUR = 0.1f
        private const val CRASH_SHAKE_INTERVAL = 0.05f
        private const val CRASH_SHAKE = 0.002f

        /** How far past a side of the cube a block counts as the surface that it hit, in art px. */
        private const val SURFACE_REACH_ART_PX = 4f

        /** How much the junk of a crash follows the cube's bounce off the surface, next to straight away from it. */
        private const val CRASH_BOUNCE_WEIGHT = 0.5f

        /** The puff of the launch, behind the cube's center, in art px. */
        private const val LAUNCH_PUFF_ART_PX = 8f
        private const val FINISHED_FLASH_DUR = 0.06f
        private const val IDLE_FRAME_DUR = 0.15f
        private const val LAUNCH_FRAME_DUR = 0.05f

        private const val REGION_PREFIX = "phase_3/cube/"
        private const val WHITE_REGION = "white"

        private val appearFrames = Array<TextureRegion>()
        private val idleFrames = Array<TextureRegion>()
        private val launchFrames = Array<TextureRegion>()
        private val breakFrames = Array<TextureRegion>()
        private var white: TextureRegion? = null

        /** The seed of the next burst of junk, so two bursts in a row differ. */
        private var burstCount = 0
    }

    var state = WilyMechCubeState.PRINTING
        private set
    var health = MAX_HEALTH
        private set

    /** True until the cube flies or breaks. */
    val launchPending: Boolean
        get() = state < WilyMechCubeState.FLYING

    private val solid: Boolean
        get() = state != WilyMechCubeState.PRINTING && state != WilyMechCubeState.BREAKING

    override val invincible: Boolean
        get() = !solid

    private val damagersHit = ObjectSet<IDamagerEntity>()
    private val room = GameRectangle()
    private val course = Vector2()
    private val hangPoint = Vector2()
    private val mouth = Vector2()
    private val hitDirection = Vector2()
    private val floors = FloatArray(WilyMechCubeJunkField.COLUMNS)
    private val probeArea = GameRectangle()
    private lateinit var groundProbe: GroundProbe
    private var target: IBodyEntity? = null
    private var speed = 0f
    private var launchDelay = 0f
    private var printStart = 0f
    private var printDuration = 0f
    private var age = 0f
    private var stateTime = 0f
    private var timeSinceHit = Float.MAX_VALUE

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (appearFrames.isEmpty) {
            loadStrip(name = "appear", frames = 4, out = appearFrames)
            loadStrip(name = "idle", frames = 2, out = idleFrames)
            loadStrip(name = "launch", frames = 2, out = launchFrames)
            loadStrip(name = "break", frames = 4, out = breakFrames)
            white = services.assets.getTextureAtlas(TextureAsset.COLORS.source).findRegion(WHITE_REGION)!!
        }
        super.init()
        groundProbe = GroundProbe(
            owner = this,
            levelState = services.levelState
        )
        addComponent(UpdatablesComponent({ delta -> update(delta) }))
    }

    private fun loadStrip(name: String, frames: Int, out: Array<TextureRegion>) {
        val atlas = services.assets.getTextureAtlas(TextureAsset.WILY_FINAL_BOSS.source)
        val strip = atlas.findRegion("$REGION_PREFIX$name")
            ?: throw IllegalStateException("$TAG: no region $REGION_PREFIX$name in the WilyFinalBoss atlas; repack it")
        for (i in 0 until frames) out.add(TextureRegion(strip, i * CELL_SIZE, 0, CELL_SIZE, CELL_SIZE))
    }

    /**
     * @param spawnProps [ConstKeys.OWNER] the boss, [ConstKeys.POSITION] the center, [ConstKeys.DELAY] seconds from the
     * spawn to the aim, [ConstKeys.PLAYER] the target, [ConstKeys.SPEED] in game px per second, [ConstKeys.ROOM],
     * [ConstKeys.ORIGIN] the mouth, [ConstKeys.START] seconds from the spawn to the print, [ConstKeys.DURATION] the
     * print's seconds.
     */
    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        hangPoint.set(spawnProps.get(ConstKeys.POSITION, Vector2::class)!!)
        body.setCenter(hangPoint)
        body.physics.velocity.setZero()
        launchDelay = spawnProps.get(ConstKeys.DELAY, Float::class)!!
        target = spawnProps.get(ConstKeys.PLAYER, IBodyEntity::class)!!
        speed = spawnProps.get(ConstKeys.SPEED, Float::class)!!
        mouth.set(spawnProps.get(ConstKeys.ORIGIN, Vector2::class)!!)
        printStart = spawnProps.get(ConstKeys.START, Float::class)!!
        printDuration = spawnProps.get(ConstKeys.DURATION, Float::class)!!
        room.set(spawnProps.get(ConstKeys.ROOM, GameRectangle::class)!!)
        damagersHit.clear()
        health = MAX_HEALTH
        age = 0f
        timeSinceHit = Float.MAX_VALUE
        enterState(WilyMechCubeState.PRINTING)
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        target = null
        damagersHit.clear()
    }

    override fun hitBlock(blockFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) {
        if (state == WilyMechCubeState.FLYING) crash()
    }

    override fun canDamage(damageable: IDamageableEntity) = solid && super.canDamage(damageable)

    override fun onDamageInflictedTo(damageable: IDamageableEntity) {
        super.onDamageInflictedTo(damageable)
        breakApart()
    }

    override fun canBeDamagedBy(damager: IDamagerEntity) = !invincible && damager is IProjectileEntity &&
        damager.owner.asPlayer != null && !damagersHit.contains(damager)

    override fun takeDamageFrom(damager: IDamagerEntity): Boolean {
        damagersHit.add(damager)
        health -= if (damager is Bullet) 1 else MAX_HEALTH
        timeSinceHit = 0f
        aimHitDirection(damager)
        if (health <= 0) {
            breakApart(hitDirection)
            return true
        }
        val center = body.getCenter()
        val side = GameObjectPools.fetch(Vector2::class).set(hitDirection).scl(-body.getWidth() / 2f).add(center)
        throwJunk(
            burst = WilyMechCubeBurst.CHIP,
            from = side,
            direction = GameObjectPools.fetch(Vector2::class).set(hitDirection).scl(-1f),
            surface = null,
            surfaceDistance = 0f
        )
        requestToPlaySound(SoundAsset.ENEMY_DAMAGE_SOUND, false)
        return true
    }

    /** The way a shot flies: its velocity, or from it to the cube when it has none. */
    private fun aimHitDirection(damager: IDamagerEntity) {
        hitDirection.setZero()
        if (damager is IBodyEntity) {
            hitDirection.set(damager.body.physics.velocity)
            if (hitDirection.isZero) hitDirection.set(body.getCenter()).sub(damager.body.getCenter())
        }
        if (hitDirection.isZero) hitDirection.set(0f, 1f)
        hitDirection.nor()
    }

    /** The mech's defeat throws the junk upward. */
    override fun onBossDefeated(boss: AbstractBoss) = breakApart(GameObjectPools.fetch(Vector2::class).set(0f, 1f))

    /**
     * The light break, along the cube's course, or upward when it has none yet. An unfinished cube has nothing to
     * break: it goes at once, with its beam.
     */
    fun breakApart() {
        val direction = GameObjectPools.fetch(Vector2::class)
        if (state >= WilyMechCubeState.AIMING) direction.set(course).nor() else direction.set(0f, 1f)
        breakApart(direction)
    }

    /** @param direction the unit direction of the junk. */
    private fun breakApart(direction: Vector2) {
        if (!startBreak()) return
        throwJunk(
            burst = WilyMechCubeBurst.BREAK,
            from = body.getCenter(),
            direction = direction,
            surface = null,
            surfaceDistance = 0f
        )
        requestToPlaySound(
            source = SoundAsset.WILY_CUBE_BREAK_SOUND,
            loop = false
        )
    }

    /**
     * The crash on a block: the junk flies away from the surface and partly along the cube's bounce off it, the dust
     * lies on the surface, and the camera shakes along the hit.
     */
    private fun crash() {
        val surface = surfaceHit()
        if (!startBreak()) return
        val normal = GameObjectPools.fetch(Vector2::class).set(
            if (surface == Direction.LEFT) -1f else if (surface == Direction.RIGHT) 1f else 0f,
            if (surface == Direction.DOWN) -1f else if (surface == Direction.UP) 1f else 0f
        )
        val heading = GameObjectPools.fetch(Vector2::class).set(course).nor()
        val bounce = GameObjectPools.fetch(Vector2::class).set(heading).mulAdd(normal, -2f * heading.dot(normal))
        val direction = GameObjectPools.fetch(Vector2::class).set(normal).mulAdd(bounce, CRASH_BOUNCE_WEIGHT).nor()
        throwJunk(
            burst = WilyMechCubeBurst.CRASH,
            from = body.getCenter(),
            direction = direction,
            surface = surface,
            surfaceDistance = (if (surface.isHorizontal()) body.getWidth() else body.getHeight()) / 2f
        )
        requestToPlaySound(
            source = SoundAsset.WILY_CUBE_CRASH_SOUND,
            loop = false
        )
        services.events.submitEvent(
            Event(
                EventType.SHAKE_CAM, props(
                    ConstKeys.DURATION pairTo CRASH_SHAKE_DUR,
                    ConstKeys.INTERVAL pairTo CRASH_SHAKE_INTERVAL,
                    ConstKeys.X pairTo if (surface.isHorizontal()) CRASH_SHAKE * ConstVals.PPM else 0f,
                    ConstKeys.Y pairTo if (surface.isHorizontal()) 0f else CRASH_SHAKE * ConstVals.PPM
                )
            )
        )
    }

    /** Returns false when the cube already breaks, or goes with no break because it is not finished. */
    private fun startBreak(): Boolean {
        if (state == WilyMechCubeState.BREAKING) return false
        if (state == WilyMechCubeState.PRINTING) {
            destroy()
            return false
        }
        GameLogger.debug(TAG, "startBreak(): state=$state")
        enterState(WilyMechCubeState.BREAKING)
        body.physics.velocity.setZero()
        return true
    }

    /**
     * The side that the surface which the cube hit faces: UP for a floor. A block just past the middle of the side
     * that leads on an axis of the course decides it, the vertical axis first; the middle only, so the next tile of a
     * flat floor does not read as a wall.
     */
    private fun surfaceHit(): Direction {
        val bounds = body.getBounds()
        val reach = SURFACE_REACH_ART_PX * ConstVals.GAME_PX_PER_NES_PX
        if (course.y != 0f) {
            probeArea.set(
                x = bounds.getX() + bounds.getWidth() / 4f,
                y = if (course.y < 0f) bounds.getY() - reach else bounds.getMaxY(),
                width = bounds.getWidth() / 2f,
                height = reach
            )
            if (groundProbe.overlapsBlockingSolid(probeArea)) return if (course.y < 0f) Direction.UP else Direction.DOWN
        }
        if (course.x != 0f) {
            probeArea.set(
                x = if (course.x < 0f) bounds.getX() - reach else bounds.getMaxX(),
                y = bounds.getY() + bounds.getHeight() / 4f,
                width = reach,
                height = bounds.getHeight() / 2f
            )
            if (groundProbe.overlapsBlockingSolid(probeArea)) return if (course.x < 0f) Direction.RIGHT else Direction.LEFT
        }
        return when {
            abs(course.y) >= abs(course.x) -> if (course.y < 0f) Direction.UP else Direction.DOWN
            course.x < 0f -> Direction.RIGHT
            else -> Direction.LEFT
        }
    }

    /**
     * Spawns the [WilyMechCubeDebris] of [burst]. It reads the ground once here, one tile column at a time around the
     * cube: the highest ground top at or under the cube's center, or a wall when the column is solid at that height.
     */
    private fun throwJunk(
        burst: WilyMechCubeBurst,
        from: Vector2,
        direction: Vector2,
        surface: Direction?,
        surfaceDistance: Float
    ) {
        val center = body.getCenter()
        val ppm = ConstVals.PPM.toFloat()
        val left = (MathUtils.floor(center.x / ppm) - WilyMechCubeJunkField.COLUMNS / 2) * ppm
        val bottom = minOf(room.getY(), center.y) - ppm
        for (column in 0 until WilyMechCubeJunkField.COLUMNS) {
            val x = left + column * ppm + 1f
            probeArea.set(
                x = x,
                y = bottom,
                width = ppm - 2f,
                height = center.y - bottom
            )
            var floor = groundProbe.findGroundSurface(
                area = probeArea,
                direction = Direction.UP
            )
            if (floor == GroundProbe.NO_GROUND) {
                probeArea.set(
                    x = x,
                    y = center.y - 1f,
                    width = ppm - 2f,
                    height = 2f
                )
                floor =
                    if (groundProbe.overlapsBlockingSolid(probeArea)) WilyMechCubeJunkField.WALL
                    else WilyMechCubeJunkField.NO_GROUND
            }
            floors[column] = floor
        }
        val spawnProps = props(
            ConstKeys.TYPE pairTo burst,
            ConstKeys.POSITION pairTo from,
            ConstKeys.TRAJECTORY pairTo direction,
            ConstKeys.SURFACE pairTo surfaceDistance,
            ConstKeys.ARRAY pairTo floors,
            ConstKeys.LEFT pairTo left,
            ConstKeys.MIN pairTo bottom,
            ConstKeys.INDEX pairTo burstCount++
        )
        if (surface != null) spawnProps.put(
            key = ConstKeys.DIRECTION,
            value = surface
        )
        MegaEntityFactory.fetch(WilyMechCubeDebris::class)!!.spawn(spawnProps)
    }

    private fun enterState(state: WilyMechCubeState) {
        this.state = state
        stateTime = 0f
    }

    private fun update(delta: Float) {
        if (timeSinceHit < Float.MAX_VALUE) timeSinceHit += delta
        if (launchPending && (owner as? WilyFinalBoss)?.frozen == true) return
        age += delta
        stateTime += delta
        when (state) {
            WilyMechCubeState.PRINTING ->
                if (stateTime >= printStart + printDuration) enterState(WilyMechCubeState.HOLDING)

            WilyMechCubeState.HOLDING -> {
                hover()
                if (age >= launchDelay) lockAim()
            }

            WilyMechCubeState.AIMING -> {
                drawBack()
                if (stateTime >= AIM_DUR) launch()
            }

            WilyMechCubeState.FLYING -> {
                body.physics.velocity.set(course).scl(minOf(1f, stateTime / LAUNCH_RAMP_DUR))
                if (!room.contains(body.getCenter())) breakApart()
            }

            WilyMechCubeState.BREAKING -> if (stateTime >= BREAK_DUR) destroy()
        }
    }

    private fun hover() {
        val weight = Interpolation.smooth.apply(minOf(1f, stateTime / HOVER_EASE_DUR))
        val offset = HOVER_ART_PX * weight * MathUtils.sin(MathUtils.PI2 * stateTime / HOVER_PERIOD)
        body.setCenter(hangPoint.x, hangPoint.y + offset * ConstVals.GAME_PX_PER_NES_PX)
    }

    private fun drawBack() {
        val ratio = Interpolation.smooth.apply(minOf(1f, stateTime / AIM_DUR))
        val center = GameObjectPools.fetch(Vector2::class).set(hangPoint)
        body.setCenter(center.mulAdd(course, -DRAW_BACK_ART_PX * ConstVals.GAME_PX_PER_NES_PX * ratio / speed))
    }

    private fun lockAim() {
        hangPoint.set(body.getCenter())
        course.set(target!!.body.getCenter()).sub(hangPoint)
        if (course.isZero) course.set(0f, -1f)
        course.nor().scl(speed)
        enterState(WilyMechCubeState.AIMING)
        requestToPlaySound(SoundAsset.CAPSULE_AIM_LOCK_SOUND, false)
    }

    /** The cube kicks off: a puff stays behind it. */
    private fun launch() {
        enterState(WilyMechCubeState.FLYING)
        requestToPlaySound(SoundAsset.WHOOSH_SOUND, false)
        val heading = GameObjectPools.fetch(Vector2::class).set(course).nor()
        val behind = body.getCenter(GameObjectPools.fetch(Vector2::class))
            .mulAdd(heading, -LAUNCH_PUFF_ART_PX * ConstVals.GAME_PX_PER_NES_PX)
        throwJunk(
            burst = WilyMechCubeBurst.LAUNCH,
            from = behind,
            direction = heading,
            surface = null,
            surfaceDistance = 0f
        )
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(BODY_SIZE * ConstVals.PPM)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        body.drawingColor = Color.GRAY

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        val projectile = Fixture(body, FixtureType.PROJECTILE, GameRectangle().setSize(BODY_SIZE * ConstVals.PPM))
        body.addFixture(projectile)

        val damager = Fixture(body, FixtureType.DAMAGER, GameRectangle().setSize(BODY_SIZE * ConstVals.PPM))
        damager.drawingColor = Color.RED
        body.addFixture(damager)
        debugShapes.add { if (damager.isActive()) damager else null }

        val damageable = Fixture(body, FixtureType.DAMAGEABLE, GameRectangle().setSize(BODY_SIZE * ConstVals.PPM))
        body.addFixture(damageable)

        body.preProcess.put(ConstKeys.DEFAULT) { body.forEachFixture { it.setActive(solid) } }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))
        return BodyComponentCreator.create(this, body)
    }

    override fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(TRAIL_KEY, GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, DRAW_VALUE - 1)))
        .preProcess { _, sprite -> placeTrail(sprite) }
        .sprite(TAG, GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, DRAW_VALUE)))
        .preProcess { _, sprite -> placeCube(sprite) }
        .sprite(
            PRINT_KEY,
            WilyMechCubePrintSprite(
                priority = DrawingPriority(DrawingSection.PLAYGROUND, PRINT_DRAW_VALUE),
                white = white!!,
                corners = appearFrames[0],
                grid = appearFrames[1],
                hotCube = appearFrames[3],
                cube = idleFrames[0]
            ).apply { usesBodyDrawOffset = false }
        )
        .preProcess { _, sprite -> placePrint(sprite as WilyMechCubePrintSprite) }
        .build()

    private fun placePrint(sprite: WilyMechCubePrintSprite) {
        sprite.hidden = state != WilyMechCubeState.PRINTING
        if (sprite.hidden) return
        val size = CELL_SIZE * ConstVals.GAME_PX_PER_NES_PX
        val center = body.getCenter(GameObjectPools.fetch(Vector2::class))
        sprite.setSize(size, size)
        sprite.setCenter(center)
        sprite.mouth.set(mouth)
        sprite.time = stateTime
        sprite.progress = if (stateTime < printStart) -1f else (stateTime - printStart) / printDuration
        sprite.beamOn = (owner as? WilyFinalBoss)?.frozen != true
    }

    private fun placeCube(sprite: GameSprite) {
        if (state == WilyMechCubeState.PRINTING) {
            sprite.hidden = true
            return
        }
        val region = frame()
        sprite.setRegion(region)
        sprite.setSize(
            region.regionWidth.toFloat() * ConstVals.GAME_PX_PER_NES_PX,
            region.regionHeight.toFloat() * ConstVals.GAME_PX_PER_NES_PX
        )
        val center = body.getCenter(GameObjectPools.fetch(Vector2::class))
        sprite.setCenter(center.add(drawNudge()))
        sprite.hidden = false
    }

    /**
     * The shift of the sprite only, in whole art px: the way of a shot that just hit, and across the course at the end
     * of the aim.
     */
    private fun drawNudge(): Vector2 {
        val nudge = GameObjectPools.fetch(Vector2::class).setZero()
        val px = ConstVals.GAME_PX_PER_NES_PX
        if (state == WilyMechCubeState.BREAKING) return nudge
        if (timeSinceHit < HIT_NUDGE_DUR) {
            val artPx = if (timeSinceHit < HIT_NUDGE_DUR / 2f) HIT_NUDGE_ART_PX else HIT_NUDGE_ART_PX / 2f
            nudge.set(MathUtils.round(hitDirection.x * artPx) * px, MathUtils.round(hitDirection.y * artPx) * px)
        }
        if (state == WilyMechCubeState.AIMING && stateTime >= AIM_DUR - STRAIN_DUR) {
            val side = if (((AIM_DUR - stateTime) / STRAIN_STEP).toInt() % 2 == 0) STRAIN_ART_PX else -STRAIN_ART_PX
            if (abs(course.x) >= abs(course.y)) nudge.y += side * px else nudge.x += side * px
        }
        return nudge
    }

    /** The afterimage: the cube's frame behind it on its course, once it is at speed. */
    private fun placeTrail(sprite: GameSprite) {
        sprite.hidden = state != WilyMechCubeState.FLYING || stateTime < LAUNCH_RAMP_DUR
        if (sprite.hidden) return
        val region = frame()
        val px = ConstVals.GAME_PX_PER_NES_PX
        val artPx = if ((stateTime / TRAIL_STEP).toInt() % 2 == 0) TRAIL_NEAR_ART_PX else TRAIL_FAR_ART_PX
        val center = body.getCenter(GameObjectPools.fetch(Vector2::class))
        sprite.setRegion(region)
        sprite.setSize(region.regionWidth * px, region.regionHeight * px)
        sprite.setCenter(
            center.x - MathUtils.round(course.x / speed * artPx) * px,
            center.y - MathUtils.round(course.y / speed * artPx) * px
        )
    }

    private fun frame() = when (state) {
        WilyMechCubeState.PRINTING -> appearFrames[0]
        WilyMechCubeState.HOLDING ->
            if (stateTime < FINISHED_FLASH_DUR || timeSinceHit < HIT_FLASH_DUR) appearFrames[3]
            else looped(frames = idleFrames, frameDur = IDLE_FRAME_DUR)

        WilyMechCubeState.AIMING, WilyMechCubeState.FLYING ->
            if (timeSinceHit < HIT_FLASH_DUR) appearFrames[3]
            else looped(frames = launchFrames, frameDur = LAUNCH_FRAME_DUR)
        WilyMechCubeState.BREAKING -> held(frames = breakFrames, frameDur = BREAK_DUR / 4f)
    }

    private fun looped(frames: Array<TextureRegion>, frameDur: Float) =
        frames[(stateTime / frameDur).toInt() % frames.size]

    private fun held(frames: Array<TextureRegion>, frameDur: Float) =
        frames[(stateTime / frameDur).toInt().coerceAtMost(frames.size - 1)]
}
