package com.megaman.maverick.game.entities.projectiles

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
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
import com.megaman.maverick.game.entities.contracts.AbstractBoss
import com.megaman.maverick.game.entities.contracts.AbstractProjectile
import com.megaman.maverick.game.entities.contracts.IProjectileEntity
import com.megaman.maverick.game.players.asPlayer
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getCenter

/** The steps of a cube, in order; a shot can take it from any step after [APPEARING] to [BREAKING]. */
enum class WilyMechCubeState { APPEARING, HOLDING, AIMING, FLYING, BREAKING }

/**
 * A cube of the phase 3 mech, on its own clock from its spawn, so no card that ends leaves it hanging. It forms in the
 * air (harmless), holds until [ConstKeys.DELAY] after its spawn, locks its aim on the [ConstKeys.PLAYER]'s center and
 * flashes for [AIM_DUR], then flies straight there. It breaks on a player, on a block, when it leaves the room
 * ([ConstKeys.ROOM]; the walls let boss shots pass), and when Mega Man's shots take its [MAX_HEALTH].
 */
class WilyMechCube(services: MegaServices) : AbstractProjectile(services, size = Size.MEDIUM), IDamageableEntity {

    companion object {
        const val TAG = "WilyMechCube"

        /** Buster shots; any other shot of Mega Man breaks a cube at once. */
        const val MAX_HEALTH = 3

        const val APPEAR_DUR = 0.6f
        const val AIM_DUR = 0.3f
        const val BREAK_DUR = 0.24f

        private const val CELL_SIZE = 24
        private const val BODY_SIZE = 1.25f
        private const val DRAW_VALUE = 9
        private const val HIT_BLINK_DUR = 0.1f
        private const val IDLE_FRAME_DUR = 0.15f
        private const val LAUNCH_FRAME_DUR = 0.05f

        private const val REGION_PREFIX = "phase_3/cube/"
        private const val FALLBACK_REGION = "phase_3/mech/fx/platform_chunk"
        private const val FALLBACK_SIZE = 16

        private val appearFrames = Array<TextureRegion>()
        private val idleFrames = Array<TextureRegion>()
        private val launchFrames = Array<TextureRegion>()
        private val breakFrames = Array<TextureRegion>()
    }

    var state = WilyMechCubeState.APPEARING
        private set
    var health = MAX_HEALTH
        private set

    /** True until the cube flies or breaks. */
    val launchPending: Boolean
        get() = state < WilyMechCubeState.FLYING

    private val solid: Boolean
        get() = state != WilyMechCubeState.APPEARING && state != WilyMechCubeState.BREAKING

    override val invincible: Boolean
        get() = !solid

    private val damagersHit = ObjectSet<IDamagerEntity>()
    private val room = GameRectangle()
    private val course = Vector2()
    private var target: IBodyEntity? = null
    private var speed = 0f
    private var launchDelay = 0f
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
        }
        super.init()
        addComponent(UpdatablesComponent({ delta -> update(delta) }))
    }

    // TODO: drop the fallback once the phase_3/cube/ strips are in the WilyFinalBoss atlas (077j)
    private fun loadStrip(name: String, frames: Int, out: Array<TextureRegion>) {
        val atlas = services.assets.getTextureAtlas(TextureAsset.WILY_FINAL_BOSS.source)
        val strip = atlas.findRegion("$REGION_PREFIX$name")
        if (strip == null) {
            GameLogger.error(TAG, "loadStrip(): no region $REGION_PREFIX$name in the atlas, using $FALLBACK_REGION")
            out.add(TextureRegion(atlas.findRegion(FALLBACK_REGION), 0, 0, FALLBACK_SIZE, FALLBACK_SIZE))
            return
        }
        for (i in 0 until frames) out.add(TextureRegion(strip, i * CELL_SIZE, 0, CELL_SIZE, CELL_SIZE))
    }

    /**
     * @param spawnProps [ConstKeys.OWNER] the boss, [ConstKeys.POSITION] the center, [ConstKeys.DELAY] seconds from the
     * spawn to the aim, [ConstKeys.PLAYER] the target, [ConstKeys.SPEED] in game px per second, [ConstKeys.ROOM].
     */
    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        body.setCenter(spawnProps.get(ConstKeys.POSITION, Vector2::class)!!)
        body.physics.velocity.setZero()
        launchDelay = spawnProps.get(ConstKeys.DELAY, Float::class)!!
        target = spawnProps.get(ConstKeys.PLAYER, IBodyEntity::class)!!
        speed = spawnProps.get(ConstKeys.SPEED, Float::class)!!
        room.set(spawnProps.get(ConstKeys.ROOM, GameRectangle::class)!!)
        damagersHit.clear()
        health = MAX_HEALTH
        age = 0f
        timeSinceHit = Float.MAX_VALUE
        enterState(WilyMechCubeState.APPEARING)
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

    fun breakApart() {
        if (state == WilyMechCubeState.BREAKING) return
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
            WilyMechCubeState.APPEARING -> if (stateTime >= APPEAR_DUR) enterState(WilyMechCubeState.HOLDING)
            WilyMechCubeState.HOLDING -> if (age >= launchDelay) lockAim()
            WilyMechCubeState.AIMING -> if (stateTime >= AIM_DUR) launch()
            WilyMechCubeState.FLYING -> if (!room.contains(body.getCenter())) breakApart()
            WilyMechCubeState.BREAKING -> if (stateTime >= BREAK_DUR) destroy()
        }
    }

    private fun lockAim() {
        course.set(target!!.body.getCenter()).sub(body.getCenter())
        if (course.isZero) course.set(0f, -1f)
        course.nor().scl(speed)
        enterState(WilyMechCubeState.AIMING)
        requestToPlaySound(SoundAsset.CAPSULE_AIM_LOCK_SOUND, false)
    }

    private fun launch() {
        body.physics.velocity.set(course)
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
        .build()

    private fun placeCube(sprite: GameSprite) {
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
        WilyMechCubeState.APPEARING -> held(frames = appearFrames, frameDur = APPEAR_DUR / 4f)
        WilyMechCubeState.HOLDING -> looped(frames = idleFrames, frameDur = IDLE_FRAME_DUR)
        WilyMechCubeState.AIMING, WilyMechCubeState.FLYING -> looped(frames = launchFrames, frameDur = LAUNCH_FRAME_DUR)
        WilyMechCubeState.BREAKING -> held(frames = breakFrames, frameDur = BREAK_DUR / 4f)
    }

    private fun looped(frames: Array<TextureRegion>, frameDur: Float) =
        frames[(stateTime / frameDur).toInt() % frames.size]

    private fun held(frames: Array<TextureRegion>, frameDur: Float) =
        frames[(stateTime / frameDur).toInt().coerceAtMost(frames.size - 1)]
}
