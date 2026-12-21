package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.Sprite
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.objects.Properties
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
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyCapsuleBarrelMount
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyCapsuleHitShapes
import com.megaman.maverick.game.entities.contracts.AbstractBoss
import com.megaman.maverick.game.entities.contracts.IHazard
import com.megaman.maverick.game.entities.contracts.IOwnable
import com.megaman.maverick.game.entities.contracts.IProjectileEntity
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.projectiles.Bullet
import com.megaman.maverick.game.entities.utils.hardMode
import com.megaman.maverick.game.players.asPlayer
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.Receivers
import com.megaman.maverick.game.world.body.setReceiver

/**
 * An orb barrel of the capsule: a side barrel ([WilyCapsuleBarrelMount.LEFT], [WilyCapsuleBarrelMount.RIGHT]) or the
 * hard-mode bottom barrel ([WilyCapsuleBarrelMount.BOTTOM]) on its mount; its own entity on the capsule, as the fists
 * are in phase 3. In phase 2 it bounces shots off with `SHIELD` boxes fitted to its art and hurts Mega Man on contact
 * with `DAMAGER` boxes on the same outline ([WilyCapsuleHitShapes.placeBarrelBox]); each shot of Mega Man that touches
 * a shield also costs it health ([hitBy]): a buster shot 1, any other shot 2. When its health runs out it breaks: the
 * shields go, the damagers shrink to the stub, the debris strip plays once over the stub, and the boss reacts
 * ([WilyFinalBoss.onCapsuleBarrelBroken]). The stub stays on the mount until the barrel is destroyed.
 *
 * The bottom barrel tucks into its mount while the boss asks ([WilyFinalBoss.capsuleBottomBarrelTucks]): its art and
 * its boxes rise [TUCK_STEP_PX] per [TUCK_FRAME_DUR], and fully in its boxes are off; the mount stays drawn over it.
 * A stub does not tuck.
 *
 * In phase 3 the barrels draw on the docked capsule with their phase 2 state, with no fixtures: they take no hits and
 * hurt no one ([WilyFinalBoss.capsuleBarrelFixturesOn]).
 */
class WilyCapsuleBarrel(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ISpritesEntity, IHazard,
    IDamagerEntity, IOwnable<WilyFinalBoss> {

    companion object {
        const val TAG = "WilyCapsuleBarrel"

        const val DEBRIS = "debris"

        /** The barrel takes this many buster shots (normal and hard mode); another weapon's shot counts 2. */
        const val MAX_HEALTH = 6
        const val MAX_HEALTH_HARD = 8

        /** The tuck strip: each frame lifts the bottom barrel this many art px into its mount, for this long. */
        const val TUCK_FRAMES = 4
        const val TUCK_STEP_PX = 8
        const val TUCK_FRAME_DUR = 0.1f

        private const val SIDE_PREFIX = "phase_2/barrel/"
        private const val BOTTOM_PREFIX = "phase_2/barrel/bottom/"
        private const val INTACT = "intact"
        private const val INTACT_RIGHT = "intact_right"
        private const val FROZEN = "frozen"
        private const val DAMAGED = "damaged"
        private const val FROZEN_DAMAGED = "frozen_damaged"
        private const val BROKEN = "broken"
        private const val DEBRIS_REGION = "debris"
        private const val MOUNT_REGION = "mount"
        private const val TUCK_REGION = "tuck"
        private val STATE_KEYS = arrayOf(INTACT, FROZEN, DAMAGED, FROZEN_DAMAGED, BROKEN)

        private const val DEBRIS_FRAME_DUR = 0.05f
        private const val HIT_BLINK_DUR = 0.1f

        private val sideRegions = ObjectMap<String, TextureRegion>()
        private val sideDebris = Array<TextureRegion>()
        private val bottomRegions = ObjectMap<String, TextureRegion>()
        private val bottomDebris = Array<TextureRegion>()
        private val tuckFrames = Array<TextureRegion>()

        /** The bottom barrel's state regions cropped at the top by each tuck lift, by state then tuck frame. */
        private val bottomLifted = ObjectMap<String, Array<TextureRegion>>()
        private var mountRegion: TextureRegion? = null

        private fun strip(region: TextureRegion, cell: Int, out: Array<TextureRegion>) {
            for (i in 0 until region.regionWidth / cell) out.add(TextureRegion(region, i * cell, 0, cell, cell))
        }
    }

    override var owner: WilyFinalBoss? = null

    var mount = WilyCapsuleBarrelMount.LEFT
        private set
    val right: Boolean
        get() = mount == WilyCapsuleBarrelMount.RIGHT
    val bottom: Boolean
        get() = mount == WilyCapsuleBarrelMount.BOTTOM
    var health = MAX_HEALTH
        private set
    val broken: Boolean
        get() = health <= 0

    /** The bottom barrel's tuck frame, 0 (out) to [TUCK_FRAMES] - 1 (fully in). */
    val tuckFrame: Int
        get() = minOf((tuckTime / TUCK_FRAME_DUR + 0.5f).toInt(), TUCK_FRAMES - 1)

    private val shields = Array<Fixture>()
    private val damagers = Array<Fixture>()
    private val hitBlinkTimer = Timer(HIT_BLINK_DUR)
    private var timeSinceBreak = Float.MAX_VALUE
    private var tuckTime = 0f

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (sideRegions.isEmpty) loadRegions()
        super.init()
        addComponent(defineBodyComponent())
        addComponent(defineSpritesComponent())
        addComponent(UpdatablesComponent({ delta -> update(delta) }))
    }

    private fun loadRegions() {
        for (key in STATE_KEYS) sideRegions.put(key, region(SIDE_PREFIX, key))
        sideRegions.put(INTACT_RIGHT, region(SIDE_PREFIX, INTACT_RIGHT))
        val sideStrip = region(SIDE_PREFIX, DEBRIS_REGION)
        strip(sideStrip, sideStrip.regionHeight, sideDebris)

        for (key in STATE_KEYS) bottomRegions.put(key, region(BOTTOM_PREFIX, key))
        val bottomStrip = region(BOTTOM_PREFIX, DEBRIS_REGION)
        strip(bottomStrip, bottomStrip.regionHeight, bottomDebris)
        strip(region(BOTTOM_PREFIX, TUCK_REGION), WilyCapsuleHitShapes.BARREL_CELL_SIZE, tuckFrames)
        mountRegion = region(BOTTOM_PREFIX, MOUNT_REGION)

        val cell = WilyCapsuleHitShapes.BARREL_CELL_SIZE
        for (key in STATE_KEYS) {
            val lifted = Array<TextureRegion>()
            val whole = bottomRegions[key]
            for (frame in 0 until TUCK_FRAMES) {
                val lift = frame * TUCK_STEP_PX
                lifted.add(TextureRegion(whole, 0, lift, cell, cell - lift))
            }
            bottomLifted.put(key, lifted)
        }
    }

    private fun region(prefix: String, key: String): TextureRegion =
        services.assets.getTextureAtlas(TextureAsset.WILY_FINAL_BOSS.source).findRegion(prefix + key)
            ?: throw IllegalStateException("$TAG: no region $prefix$key in the WilyFinalBoss atlas; repack the atlas")

    /**
     * @param spawnProps [ConstKeys.OWNER] the boss, [ConstKeys.POSITION] the [WilyCapsuleBarrelMount] (left by
     * default).
     */
    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        owner = spawnProps.get(ConstKeys.OWNER, WilyFinalBoss::class)!!
        mount = spawnProps.getOrDefault(
            ConstKeys.POSITION,
            WilyCapsuleBarrelMount.LEFT,
            WilyCapsuleBarrelMount::class
        )
        health = maxHealth()
        hitBlinkTimer.setToEnd()
        timeSinceBreak = Float.MAX_VALUE
        tuckTime = 0f
        followOwner()
        placeFixtures()
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        owner = null
    }

    /** The boss removes its barrels itself; a defeat leaves them drawn on the capsule until it goes. */
    override fun onBossDefeated(boss: AbstractBoss) = Unit

    override fun canDamage(damageable: IDamageableEntity) =
        damageable != owner && owner?.canDamage(damageable) == true

    /** Puts the barrel on its mount of the capsule body; the boss calls it each time it moves the body. */
    fun followOwner() {
        val owner = owner ?: return
        body.setCenter(owner.capsuleBarrelCenter(mount = mount, out = GameObjectPools.fetch(Vector2::class)))
    }

    /**
     * A shot that touches a shield box: one of Mega Man's shots costs health while the barrel is whole and the capsule
     * takes hits. It runs before the shot's own bounce, so the shot still bounces.
     */
    private fun hitBy(projectile: IProjectileEntity) {
        val owner = owner ?: return
        if (broken || !owner.capsuleBarrelsTakeHits() || projectile.owner.asPlayer == null) return
        health -= if (projectile is Bullet) 1 else 2
        hitBlinkTimer.reset()
        services.audio.playSound(SoundAsset.ENEMY_DAMAGE_SOUND, false)
        if (broken) breakOff()
    }

    private fun breakOff() {
        GameLogger.debug(TAG, "breakOff(): mount=$mount")
        health = 0
        tuckTime = 0f
        timeSinceBreak = 0f
        placeFixtures()
        services.audio.playSound(SoundAsset.EXPLOSION_2_SOUND, false)
        owner!!.onCapsuleBarrelBroken()
    }

    private fun update(delta: Float) {
        followOwner()
        hitBlinkTimer.update(delta)
        if (timeSinceBreak < Float.MAX_VALUE) timeSinceBreak += delta
        val tucks = bottom && !broken && owner?.capsuleBottomBarrelTucks() == true
        val fullyIn = (TUCK_FRAMES - 1) * TUCK_FRAME_DUR
        tuckTime = (tuckTime + if (tucks) delta else -delta).coerceIn(0f, fullyIn)
        placeFixtures()
    }

    /**
     * Fits the shields and the damagers to the whole barrel, or the damagers to the stub once it is broken, lifted with
     * the tuck; all are off in phase 3, and when the bottom barrel is fully in its mount.
     */
    private fun placeFixtures() {
        val on = owner?.capsuleBarrelFixturesOn() == true && tuckFrame < TUCK_FRAMES - 1
        val count = WilyCapsuleHitShapes.barrelBoxCount(
            mount = mount,
            broken = broken
        )
        val lift = tuckFrame * TUCK_STEP_PX * ConstVals.GAME_PX_PER_NES_PX.toFloat()
        for (i in 0 until shields.size) {
            val damager = damagers[i]
            val shield = shields[i]
            if (i >= count) {
                damager.setActive(false)
                shield.setActive(false)
                continue
            }
            WilyCapsuleHitShapes.placeBarrelBox(
                mount = mount,
                broken = broken,
                index = i,
                box = damager.rawShape as GameRectangle,
                offset = damager.offsetFromBodyAttachment
            )
            damager.offsetFromBodyAttachment.y += lift
            (shield.rawShape as GameRectangle).set(damager.rawShape as GameRectangle)
            shield.offsetFromBodyAttachment.set(damager.offsetFromBodyAttachment)
            damager.setActive(on)
            shield.setActive(on && !broken)
        }
    }

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(WilyCapsuleHitShapes.BARREL_CELL_SIZE * ConstVals.GAME_PX_PER_NES_PX)
        val debugShapes = Array<() -> IDrawableShape?>()
        for (i in 0 until WilyCapsuleHitShapes.maxBarrelBoxCount) {
            val shield = Fixture(
                body = body,
                type = FixtureType.SHIELD,
                rawShape = GameRectangle()
            )
            shield.setReceiver(Receivers.HIT_BY_PROJECTILE) { projectile -> hitBy(projectile) }
            shield.drawingColor = Color.CYAN
            body.addFixture(shield)
            shields.add(shield)
            debugShapes.add { if (shield.isActive()) shield else null }

            val damager = Fixture(
                body = body,
                type = FixtureType.DAMAGER,
                rawShape = GameRectangle()
            )
            damager.drawingColor = Color.RED
            body.addFixture(damager)
            damagers.add(damager)
            debugShapes.add { if (damager.isActive()) damager else null }
        }
        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))
        return BodyComponentCreator.create(this, body)
    }

    private fun defineSpritesComponent(): SpritesComponent = SpritesComponentBuilder()
        .sprite(TAG, MountedBarrelSprite())
        .preProcess { _, sprite -> placeBarrel(sprite as MountedBarrelSprite) }
        .sprite(DEBRIS, GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 0)))
        .preProcess { _, sprite -> placeDebris(sprite) }
        .build()

    /** The barrel, and for the bottom barrel its mount over it, in one draw at one priority. */
    private class MountedBarrelSprite : GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 0)) {

        val mount = Sprite()
        var barrelShown = true
        var mountShown = false

        override fun draw(drawer: Batch) {
            if (hidden) return
            if (barrelShown) super.draw(drawer)
            if (mountShown && mount.texture != null) mount.draw(drawer)
        }
    }

    /** The state key: a whole barrel below half health, or in a phase 2 collapse, looks damaged, also when frozen. */
    private fun stateKey(owner: WilyFinalBoss): String {
        val damagedLook = health * 2 < maxHealth() || owner.capsuleCollapsed()
        return when {
            broken -> BROKEN
            owner.frozen -> if (damagedLook) FROZEN_DAMAGED else FROZEN
            damagedLook -> DAMAGED
            else -> INTACT
        }
    }

    private fun maxHealth() = if (services.gameState.hardMode) MAX_HEALTH_HARD else MAX_HEALTH

    /**
     * The side barrel's region (the right one draws [INTACT_RIGHT] as it is, each other left region flipped); the
     * bottom barrel's region lifted by its tuck ([tuckFrames] while whole, else its state cropped at the top), and its
     * mount over it.
     */
    private fun placeBarrel(sprite: MountedBarrelSprite) {
        val owner = owner
        if (owner == null || owner.capsuleBarrelHidden()) {
            sprite.hidden = true
            return
        }
        sprite.hidden = false
        owner.capsuleBarrelPriority(
            mount = mount,
            out = sprite.priority
        )
        sprite.barrelShown = hitBlinkTimer.isFinished()
        val key = stateKey(owner)
        val center = owner.capsuleBarrelDrawCenter(mount = mount, out = GameObjectPools.fetch(Vector2::class))
        val px = ConstVals.GAME_PX_PER_NES_PX.toFloat()
        val cell = WilyCapsuleHitShapes.BARREL_CELL_SIZE * px
        if (!bottom) {
            sprite.mountShown = false
            val rightIntact = right && key == INTACT
            sprite.setRegion(sideRegions[if (rightIntact) INTACT_RIGHT else key])
            sprite.setFlip(right && !rightIntact, false)
            sprite.setSize(cell, cell)
            sprite.setPosition(center.x - cell / 2f, center.y - cell / 2f)
            return
        }
        val frame = if (broken) 0 else tuckFrame
        val lift = frame * TUCK_STEP_PX * px
        if (key == INTACT) {
            sprite.setRegion(tuckFrames[frame])
            sprite.setSize(cell, cell)
            sprite.setPosition(center.x - cell / 2f, center.y - cell / 2f)
        } else {
            sprite.setRegion(bottomLifted[key][frame])
            sprite.setSize(cell, cell - lift)
            sprite.setPosition(center.x - cell / 2f, center.y - cell / 2f + lift)
        }
        sprite.setFlip(false, false)
        sprite.mountShown = true
        val mountCenter = WilyCapsuleHitShapes.bottomMountCenter(GameObjectPools.fetch(Vector2::class))
        val cellCenter = WilyCapsuleHitShapes.barrelCenter(
            mount = WilyCapsuleBarrelMount.BOTTOM,
            frameAboveBody = 0f,
            out = GameObjectPools.fetch(Vector2::class)
        )
        val width = WilyCapsuleHitShapes.BOTTOM_MOUNT_WIDTH * px
        val height = WilyCapsuleHitShapes.BOTTOM_MOUNT_HEIGHT * px
        sprite.mount.setRegion(mountRegion!!)
        sprite.mount.setSize(width, height)
        sprite.mount.setPosition(
            center.x + mountCenter.x - cellCenter.x - width / 2f,
            center.y + mountCenter.y - cellCenter.y - height / 2f
        )
    }

    private fun placeDebris(sprite: GameSprite) {
        val frames = if (bottom) bottomDebris else sideDebris
        val frame = (timeSinceBreak / DEBRIS_FRAME_DUR).toInt()
        val owner = owner
        if (owner == null) {
            sprite.hidden = true
            return
        }
        owner.capsuleBarrelPriority(
            mount = mount,
            out = sprite.priority
        )
        if (owner.capsuleBarrelHidden() || frame >= frames.size) {
            sprite.hidden = true
            return
        }
        sprite.hidden = false
        sprite.setRegion(frames[frame])
        sprite.setFlip(right, false)
        val size = frames[frame].regionHeight * ConstVals.GAME_PX_PER_NES_PX.toFloat()
        sprite.setSize(size, size)
        val center = owner.capsuleBarrelDrawCenter(mount = mount, out = GameObjectPools.fetch(Vector2::class))
        sprite.setPosition(center.x - size / 2f, center.y - size / 2f)
    }

    override fun getType() = EntityType.HAZARD
}
