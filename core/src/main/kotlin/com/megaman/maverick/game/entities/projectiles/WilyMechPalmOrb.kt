package com.megaman.maverick.game.entities.projectiles

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.damage.IDamageableEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistMotion
import com.megaman.maverick.game.entities.contracts.AbstractBoss
import com.megaman.maverick.game.entities.contracts.AbstractProjectile
import com.megaman.maverick.game.utils.OwnedArray
import com.megaman.maverick.game.utils.extensions.loadStrip
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getCenter

/**
 * The orb that the eye in a fist's open palm shoots (`WilyMechFist`, `WilyMechPalm`). It flies straight and passes
 * through blocks, fists included. It ends with a harmless burst on the room's [ConstKeys.GROUND], at a wall or the
 * ceiling, on a hit, and when the mech is defeated. No shot meets it, as no shot meets the mouth's pellets.
 */
class WilyMechPalmOrb(services: MegaServices) : AbstractProjectile(services) {

    companion object {
        const val TAG = "WilyMechPalmOrb"

        /** Tiles per second: from half the room (8 tiles) away an orb is about 0.7 s on its way (hard 0.6 s). */
        const val SPEED = 11f
        const val SPEED_HARD = 13.5f

        /** The drawn radius, in art px. */
        const val RADIUS = 6f
        private const val HIT_RADIUS = 5f

        private const val ORB_REGION = "phase_3/palm_orb/orb"
        private const val ORB_CELL_SIZE = 16
        private const val ORB_FRAMES = 4
        private const val BURST_REGION = "phase_3/palm_orb/burst"
        private const val BURST_CELL_SIZE = 32
        private const val BURST_FRAMES = 4
        private const val FRAME_DUR = 0.06f
        private const val DRAW_VALUE = 9

        private val orbFrames = Array<TextureRegion>()
        private val burstFrames = Array<TextureRegion>()
    }

    private val trajectory = Vector2()
    private val room = GameRectangle()
    private val grounds = OwnedArray { GameRectangle() }
    private var bursting = false
    private var stateTime = 0f

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (orbFrames.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.WILY_FINAL_BOSS.source)
            atlas.loadStrip(
                name = ORB_REGION,
                tag = TAG,
                frames = ORB_FRAMES,
                width = ORB_CELL_SIZE,
                height = ORB_CELL_SIZE,
                out = orbFrames
            )
            atlas.loadStrip(
                name = BURST_REGION,
                tag = TAG,
                frames = BURST_FRAMES,
                width = BURST_CELL_SIZE,
                height = BURST_CELL_SIZE,
                out = burstFrames
            )
        }
        super.init()
        addComponent(UpdatablesComponent({ delta -> update(delta) }))
    }

    /**
     * @param spawnProps [ConstKeys.OWNER] the boss, [ConstKeys.POSITION] the center, [ConstKeys.TRAJECTORY] the
     * velocity in game px, [ConstKeys.ROOM], [ConstKeys.GROUND] the room's grounds (an `Array<GameRectangle>`).
     */
    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        body.setCenter(spawnProps.get(ConstKeys.POSITION, Vector2::class)!!)
        trajectory.set(spawnProps.get(ConstKeys.TRAJECTORY, Vector2::class)!!)
        body.physics.velocity.set(trajectory)
        room.set(spawnProps.get(ConstKeys.ROOM, GameRectangle::class)!!)
        grounds.clear()
        val groundRects = spawnProps.get(ConstKeys.GROUND) as Array<*>
        for (i in 0 until groundRects.size) grounds.add().set(groundRects[i] as GameRectangle)
        bursting = false
        stateTime = 0f
    }

    override fun canDamage(damageable: IDamageableEntity) = !bursting && super.canDamage(damageable)

    override fun onDamageInflictedTo(damageable: IDamageableEntity) {
        super.onDamageInflictedTo(damageable)
        burst()
    }

    override fun onBossDefeated(boss: AbstractBoss) = burst()

    private fun burst() {
        if (bursting) return
        GameLogger.debug(TAG, "burst()")
        bursting = true
        stateTime = 0f
        body.physics.velocity.setZero()
    }

    private fun update(delta: Float) {
        stateTime += delta
        when {
            bursting -> if (stateTime >= BURST_FRAMES * FRAME_DUR) destroy()
            outOfRoom() || onGround() || (owner as? WilyFinalBoss)?.defeated == true -> burst()
            else -> body.physics.velocity.set(trajectory)
        }
    }

    /** True at a wall or the ceiling. */
    private fun outOfRoom(): Boolean {
        val center = body.getCenter()
        val x = WilyMechFistMotion.toArtX(
            room = room,
            gameX = center.x
        )
        val y = WilyMechFistMotion.toArtY(
            room = room,
            gameY = center.y
        )
        return WilyMechFistMotion.isInSideWall(
            x = x,
            radius = RADIUS
        ) || y < RADIUS
    }

    private fun onGround(): Boolean {
        val bounds = body.getBounds()
        for (i in 0 until grounds.size) if (grounds[i].overlaps(bounds)) return true
        return false
    }

    override fun defineBodyComponent(): BodyComponent {
        val px = ConstVals.GAME_PX_PER_NES_PX
        val body = Body(BodyType.ABSTRACT)
        body.setSize(2f * RADIUS * px)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        val projectile = Fixture(
            body = body,
            type = FixtureType.PROJECTILE,
            rawShape = GameCircle().setRadius(HIT_RADIUS * px)
        )
        body.addFixture(projectile)
        val damager = Fixture(
            body = body,
            type = FixtureType.DAMAGER,
            rawShape = GameCircle().setRadius(HIT_RADIUS * px)
        )
        damager.drawingColor = Color.MAGENTA
        body.addFixture(damager)
        body.preProcess.put(ConstKeys.DEFAULT) { body.forEachFixture { it.setActive(!bursting) } }
        addComponent(
            DrawableShapesComponent(
                debugShapeSuppliers = gdxArrayOf({ if (damager.isActive()) damager else null }),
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
        .build()

    private fun placeOrb(sprite: GameSprite) {
        val step = (stateTime / FRAME_DUR).toInt()
        val frames = if (bursting) burstFrames else orbFrames
        sprite.setRegion(frames[if (bursting) step.coerceAtMost(BURST_FRAMES - 1) else step % ORB_FRAMES])
        val size = sprite.regionWidth * ConstVals.GAME_PX_PER_NES_PX
        sprite.setSize(size, size)
        sprite.setCenter(body.getCenter())
    }
}
