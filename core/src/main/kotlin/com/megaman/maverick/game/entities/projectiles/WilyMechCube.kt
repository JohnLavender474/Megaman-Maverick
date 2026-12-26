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
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechCubeJunk
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechCubePrintSprite
import com.megaman.maverick.game.entities.contracts.AbstractBoss
import com.megaman.maverick.game.entities.contracts.AbstractProjectile
import com.megaman.maverick.game.entities.decorations.WilyMechCubeDebris
import com.megaman.maverick.game.entities.utils.GroundProbe
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.players.rootPlayer
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.loadStrip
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
 * ([ConstKeys.ROOM]), and when Mega Man's shots take its [MAX_HEALTH].
 *
 * Each break spawns a [WilyMechCubeDebris] that throws glass shards ([WilyMechCubeBurst]). A crash on a
 * block adds glass dust, a short camera shake and a heavy shatter. The other breaks
 * are lighter and go the way of the hit. A shot that does not break the cube flashes it white, nudges its sprite and
 * knocks 2 pieces off. The shards, the flash, the nudge, the strain before the launch and the afterimage in flight are
 * only drawn: the body, its speeds and its timings do not change with them.
 */
class WilyMechCube(services: MegaServices) : AbstractProjectile(
    services = services,
    size = Size.MEDIUM
), IDamageableEntity {

    companion object {
        const val TAG = "WilyMechCube"

        /** Buster shots; any other shot of Mega Man, and the touch of his needle spin, breaks a cube at once. */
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

        /** Halvings of one world step to find where the cube touched a block: under 0.03 game px at any speed. */
        private const val CONTACT_SEARCH_STEPS = 8

        /** How much the shards of a crash follow the cube's bounce off the surface, next to straight away from it. */
        private const val CRASH_BOUNCE_WEIGHT = 0.5f

        /** The glint of the launch, behind the cube's center, in art px. */
        private const val LAUNCH_GLINT_ART_PX = 8f
        private const val FINISHED_FLASH_DUR = 0.06f
        private const val IDLE_FRAME_DUR = 0.15f

        private const val REGION_PREFIX = "phase_3/cube/"
        private const val WHITE_REGION = "white"

        private val appearFrames = Array<TextureRegion>()
        private val idleFrames = Array<TextureRegion>()
        private val launchFrames = Array<TextureRegion>()
        private val breakFrames = Array<TextureRegion>()
        private var white: TextureRegion? = null

        /** The seed of the next burst of shards, so two bursts in a row differ. */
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
            val atlas = services.assets.getTextureAtlas(TextureAsset.WILY_FINAL_BOSS.source)
            atlas.loadStrip(
                name = "${REGION_PREFIX}appear",
                tag = TAG,
                frames = 4,
                width = CELL_SIZE,
                height = CELL_SIZE,
                out = appearFrames
            )
            atlas.loadStrip(
                name = "${REGION_PREFIX}idle",
                tag = TAG,
                frames = 2,
                width = CELL_SIZE,
                height = CELL_SIZE,
                out = idleFrames
            )
            atlas.loadStrip(
                name = "${REGION_PREFIX}launch",
                tag = TAG,
                frames = 6,
                width = CELL_SIZE,
                height = CELL_SIZE,
                out = launchFrames
            )
            atlas.loadStrip(
                name = "${REGION_PREFIX}break",
                tag = TAG,
                frames = 4,
                width = CELL_SIZE,
                height = CELL_SIZE,
                out = breakFrames
            )
            white = services.assets.getTextureAtlas(TextureAsset.COLORS.source).findRegion(WHITE_REGION)!!
        }
        super.init()
        groundProbe = GroundProbe(
            owner = this,
            levelState = services.levelState
        )
        addComponent(UpdatablesComponent({ delta -> update(delta) }))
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
        crash()
    }

    override fun canDamage(damageable: IDamageableEntity) = solid && super.canDamage(damageable)

    override fun onDamageInflictedTo(damageable: IDamageableEntity) {
        super.onDamageInflictedTo(damageable)
        breakApart()
    }

    override fun canBeDamagedBy(damager: IDamagerEntity) =
        !invincible && damager.rootPlayer != null && !damagersHit.contains(damager)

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
        throwShards(
            burst = WilyMechCubeBurst.CHIP,
            from = side,
            direction = GameObjectPools.fetch(Vector2::class).set(hitDirection).scl(-1f),
            surface = null,
            surfaceDistance = 0f
        )
        requestToPlaySound(
            source = SoundAsset.ENEMY_DAMAGE_SOUND,
            loop = false
        )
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

    /** The mech's defeat throws the shards upward. */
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

    /** @param direction the unit direction of the shards. */
    private fun breakApart(direction: Vector2) {
        if (!startBreak()) return
        throwShards(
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
     * The crash on a block, at the point where the cube touches it: the shards fly away from the surface and partly
     * along the cube's bounce off it, the dust lies on the surface, and the camera shakes along the hit.
     */
    private fun crash() {
        if (state != WilyMechCubeState.FLYING) return
        val surface = moveToContact()
        startBreak()
        val normal = GameObjectPools.fetch(Vector2::class).set(
            WilyMechCubeJunk.normalX(surface),
            WilyMechCubeJunk.normalY(surface)
        )
        val heading = GameObjectPools.fetch(Vector2::class).set(course).nor()
        val bounce = GameObjectPools.fetch(Vector2::class).set(heading).mulAdd(normal, -2f * heading.dot(normal))
        val direction = GameObjectPools.fetch(Vector2::class).set(normal).mulAdd(bounce, CRASH_BOUNCE_WEIGHT).nor()
        throwShards(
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
                key = EventType.SHAKE_CAM,
                properties = props(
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
     * True when the last world step took the cube from free space into a solid. The contact rules do not report every
     * surface of the arena: `BossArenaWall` and the `AbstractBlock` in the ceiling let a boss's shots pass.
     */
    private fun enteredSolid(): Boolean {
        if (!overlapsSolidAt(
            x = body.getX(),
            y = body.getY()
        )) return false
        val start = body.getStepStart(GameObjectPools.fetch(Vector2::class))
        return !overlapsSolidAt(
            x = start.x,
            y = start.y
        )
    }

    private fun overlapsSolidAt(x: Float, y: Float): Boolean {
        probeArea.set(
            x = x,
            y = y,
            width = body.getWidth(),
            height = body.getHeight()
        )
        return groundProbe.overlapsBlockingSolid(probeArea)
    }

    /**
     * Takes the cube back along its last world step to where it touches the solid that it entered.
     *
     * @return the side that the surface faces: UP for a floor.
     */
    private fun moveToContact(): Direction {
        val vertical = if (course.y < 0f) Direction.UP else Direction.DOWN
        val horizontal = if (course.x < 0f) Direction.RIGHT else Direction.LEFT
        val steepest = if (abs(course.y) >= abs(course.x)) vertical else horizontal
        if (!enteredSolid()) return steepest
        val free = body.getStepStart(GameObjectPools.fetch(Vector2::class))
        val inside = GameObjectPools.fetch(Vector2::class).set(body.getX(), body.getY())
        val middle = GameObjectPools.fetch(Vector2::class)
        repeat(CONTACT_SEARCH_STEPS) {
            middle.set(free).lerp(inside, 0.5f)
            if (overlapsSolidAt(
                x = middle.x,
                y = middle.y
            )) inside.set(middle) else free.set(middle)
        }
        body.setPosition(free)
        body.restartStep()
        return when {
            overlapsSolidAt(
                x = free.x,
                y = inside.y
            ) -> vertical
            overlapsSolidAt(
                x = inside.x,
                y = free.y
            ) -> horizontal
            else -> steepest
        }
    }

    /** Spawns the [WilyMechCubeDebris] of [burst], which throws the shards and draws the effects. */
    private fun throwShards(
        burst: WilyMechCubeBurst,
        from: Vector2,
        direction: Vector2,
        surface: Direction?,
        surfaceDistance: Float
    ) {
        val spawnProps = props(
            ConstKeys.TYPE pairTo burst,
            ConstKeys.POSITION pairTo from,
            ConstKeys.TRAJECTORY pairTo direction,
            ConstKeys.SURFACE pairTo surfaceDistance,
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
        body.setCenter(
            x = hangPoint.x,
            y = hangPoint.y + offset * ConstVals.GAME_PX_PER_NES_PX
        )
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
    }

    /** The cube kicks off: a glint stays behind it. */
    private fun launch() {
        enterState(WilyMechCubeState.FLYING)
        requestToPlaySound(
            source = SoundAsset.WILY_CUBE_LAUNCH_SOUND,
            loop = false
        )
        val heading = GameObjectPools.fetch(Vector2::class).set(course).nor()
        val behind = body.getCenter(GameObjectPools.fetch(Vector2::class))
            .mulAdd(heading, -LAUNCH_GLINT_ART_PX * ConstVals.GAME_PX_PER_NES_PX)
        throwShards(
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
        val projectile = Fixture(
            body = body,
            type = FixtureType.PROJECTILE,
            rawShape = GameRectangle().setSize(BODY_SIZE * ConstVals.PPM)
        )
        body.addFixture(projectile)
        val damager = Fixture(
            body = body,
            type = FixtureType.DAMAGER,
            rawShape = GameRectangle().setSize(BODY_SIZE * ConstVals.PPM)
        )
        damager.drawingColor = Color.RED
        body.addFixture(damager)
        debugShapes.add { if (damager.isActive()) damager else null }
        val damageable = Fixture(
            body = body,
            type = FixtureType.DAMAGEABLE,
            rawShape = GameRectangle().setSize(BODY_SIZE * ConstVals.PPM)
        )
        body.addFixture(damageable)
        body.preProcess.put(ConstKeys.DEFAULT) { body.forEachFixture { it.setActive(solid) } }
        body.postProcess.put(ConstKeys.DEFAULT) {
            if (state == WilyMechCubeState.FLYING && enteredSolid()) crash()
        }
        addComponent(DrawableShapesComponent(
            debugShapeSuppliers = debugShapes,
            debug = true
        ))
        return BodyComponentCreator.create(this, body)
    }

    override fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(
            key = TRAIL_KEY,
            sprite = GameSprite(DrawingPriority(
                section = DrawingSection.PLAYGROUND,
                value = DRAW_VALUE - 1
            ))
        )
        .preProcess { _, sprite -> placeTrail(sprite) }
        .sprite(
            key = TAG,
            sprite = GameSprite(DrawingPriority(
                section = DrawingSection.PLAYGROUND,
                value = DRAW_VALUE
            ))
        )
        .preProcess { _, sprite -> placeCube(sprite) }
        .sprite(
            key = PRINT_KEY,
            sprite = WilyMechCubePrintSprite(
                priority = DrawingPriority(
                    section = DrawingSection.PLAYGROUND,
                    value = PRINT_DRAW_VALUE
                ),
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

    /** The afterimage: a dithered outline behind it on its course, once it is at speed. */
    private fun placeTrail(sprite: GameSprite) {
        sprite.hidden = state != WilyMechCubeState.FLYING || stateTime < LAUNCH_RAMP_DUR
        if (sprite.hidden) return
        val region = appearFrames[2]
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

    private fun frame() = when {
        state == WilyMechCubeState.BREAKING -> held(
            frames = breakFrames,
            frameDur = BREAK_DUR / breakFrames.size
        )
        timeSinceHit < HIT_FLASH_DUR -> appearFrames[3]
        state == WilyMechCubeState.HOLDING && stateTime < FINISHED_FLASH_DUR -> appearFrames[3]
        state == WilyMechCubeState.AIMING -> held(
            frames = launchFrames,
            frameDur = AIM_DUR / launchFrames.size
        )
        else -> looped(
            frames = idleFrames,
            frameDur = IDLE_FRAME_DUR
        )
    }

    private fun looped(frames: Array<TextureRegion>, frameDur: Float) =
        frames[(stateTime / frameDur).toInt() % frames.size]

    private fun held(frames: Array<TextureRegion>, frameDur: Float) =
        frames[(stateTime / frameDur).toInt().coerceAtMost(frames.size - 1)]
}
