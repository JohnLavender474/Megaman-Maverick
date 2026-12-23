package com.megaman.maverick.game.entities.projectiles

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Interpolation
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.objects.Properties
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
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechCubePrintSprite
import com.megaman.maverick.game.entities.contracts.AbstractBoss
import com.megaman.maverick.game.entities.contracts.AbstractProjectile
import com.megaman.maverick.game.entities.contracts.IProjectileEntity
import com.megaman.maverick.game.players.asPlayer
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getCenter

/** The steps of a cube, in order; a shot can take it from any step after [PRINTING] to [BREAKING]. */
enum class WilyMechCubeState { PRINTING, HOLDING, AIMING, FLYING, BREAKING }

/**
 * A cube of the phase 3 mech, on its own clock from its spawn, so no card that ends leaves it hanging. The mech's mouth
 * prints it in the air ([WilyMechCubePrintSprite]; harmless, and no shot hits it). It hovers until
 * [ConstKeys.DELAY] after its spawn, locks its aim on the [ConstKeys.PLAYER]'s center, flashes and draws back for
 * [AIM_DUR], then speeds up and flies straight there. It breaks on a player, on a block, when it leaves the room
 * ([ConstKeys.ROOM]; the walls let boss shots pass), and when Mega Man's shots take its [MAX_HEALTH].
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
        private const val HIT_BLINK_DUR = 0.1f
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
        if (state == WilyMechCubeState.FLYING) breakApart()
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
        if (health <= 0) breakApart() else requestToPlaySound(SoundAsset.ENEMY_DAMAGE_SOUND, false)
        return true
    }

    override fun onBossDefeated(boss: AbstractBoss) = breakApart()

    /** An unfinished cube has nothing to break: it goes at once, with its beam. */
    fun breakApart() {
        if (state == WilyMechCubeState.BREAKING) return
        if (state == WilyMechCubeState.PRINTING) {
            destroy()
            return
        }
        GameLogger.debug(TAG, "breakApart(): state=$state")
        enterState(WilyMechCubeState.BREAKING)
        body.physics.velocity.setZero()
        requestToPlaySound(SoundAsset.PINK_BLOCK_EXPLODE_SOUND, false)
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

    private fun launch() {
        enterState(WilyMechCubeState.FLYING)
        requestToPlaySound(SoundAsset.WHOOSH_SOUND, false)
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
        sprite.setCenter(center)
        sprite.hidden = state != WilyMechCubeState.BREAKING && timeSinceHit < HIT_BLINK_DUR
    }

    private fun frame() = when (state) {
        WilyMechCubeState.PRINTING -> appearFrames[0]
        WilyMechCubeState.HOLDING ->
            if (stateTime < FINISHED_FLASH_DUR) appearFrames[3]
            else looped(frames = idleFrames, frameDur = IDLE_FRAME_DUR)

        WilyMechCubeState.AIMING, WilyMechCubeState.FLYING -> looped(frames = launchFrames, frameDur = LAUNCH_FRAME_DUR)
        WilyMechCubeState.BREAKING -> held(frames = breakFrames, frameDur = BREAK_DUR / 4f)
    }

    private fun looped(frames: Array<TextureRegion>, frameDur: Float) =
        frames[(stateTime / frameDur).toInt() % frames.size]

    private fun held(frames: Array<TextureRegion>, frameDur: Float) =
        frames[(stateTime / frameDur).toInt().coerceAtMost(frames.size - 1)]
}
