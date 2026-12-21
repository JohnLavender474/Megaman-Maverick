package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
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
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyCapsuleHitShapes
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
 * A side orb barrel of the phase 2 capsule: its own entity on the capsule, as the fists are in phase 3. It bounces
 * shots off with `SHIELD` boxes fitted to its art ([WilyCapsuleHitShapes.placeBarrelShield]), and each shot of Mega
 * Man that touches a box also costs it health ([hitBy]): a buster shot 1, any other shot 2. When its health runs out it
 * breaks: the boxes go, the debris strip plays once over the stub, and the boss loses a chunk of its bar
 * ([WilyFinalBoss.onCapsuleBarrelBroken]). The stub stays on the mount until the barrel is destroyed.
 *
 * The barrel has no damager: the capsule's own cannon damagers hurt Mega Man on contact, as before.
 */
class WilyCapsuleBarrel(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ISpritesEntity, IHazard,
    IOwnable<WilyFinalBoss> {

    companion object {
        const val TAG = "WilyCapsuleBarrel"

        const val DEBRIS = "debris"

        /** The barrel takes this many buster shots (normal and hard mode); another weapon's shot counts 2. */
        const val MAX_HEALTH = 6
        const val MAX_HEALTH_HARD = 8

        /** Barrel and debris draw over the hull (3) and under an orb in its hole (5) and the cannon art (6). */
        const val DRAW_VALUE = 4

        private const val REGION_PREFIX = "phase_2/barrel/"
        private const val INTACT = "intact"
        private const val INTACT_RIGHT = "intact_right"
        private const val FROZEN = "frozen"
        private const val DAMAGED = "damaged"
        private const val FROZEN_DAMAGED = "frozen_damaged"
        private const val FROZEN_DAMAGED_RIGHT = "frozen_damaged_right"
        private const val BROKEN = "broken"
        private const val DEBRIS_REGION = "debris"

        private const val DEBRIS_FRAME_DUR = 0.05f
        private const val HIT_BLINK_DUR = 0.1f

        private val regions = ObjectMap<String, TextureRegion>()

        /** The regions drawn for the right barrel as they are, by the left region they stand for. */
        private val unflippedKeys = ObjectMap<String, String>().apply {
            put(INTACT, INTACT_RIGHT)
            put(FROZEN_DAMAGED, FROZEN_DAMAGED_RIGHT)
        }
        private val debrisFrames = Array<TextureRegion>()
    }

    override var owner: WilyFinalBoss? = null

    var right = false
        private set
    var health = MAX_HEALTH
        private set
    val broken: Boolean
        get() = health <= 0

    private val shields = Array<Fixture>()
    private val hitBlinkTimer = Timer(HIT_BLINK_DUR)
    private var timeSinceBreak = Float.MAX_VALUE

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            for (key in arrayOf(INTACT, INTACT_RIGHT, FROZEN, FROZEN_DAMAGED, DAMAGED, BROKEN)) {
                regions.put(key, region(key))
            }
            optionalRegion(FROZEN_DAMAGED_RIGHT)?.let { regions.put(FROZEN_DAMAGED_RIGHT, it) }
            val debris = region(DEBRIS_REGION)
            val cell = debris.regionHeight
            for (i in 0 until debris.regionWidth / cell) {
                debrisFrames.add(TextureRegion(debris, i * cell, 0, cell, cell))
            }
        }
        super.init()
        addComponent(defineBodyComponent())
        addComponent(defineSpritesComponent())
        addComponent(UpdatablesComponent({ delta -> update(delta) }))
    }

    private fun optionalRegion(key: String): TextureRegion? =
        services.assets.getTextureAtlas(TextureAsset.WILY_FINAL_BOSS.source).findRegion(REGION_PREFIX + key)

    private fun region(key: String): TextureRegion = optionalRegion(key) ?: throw IllegalStateException(
        "$TAG: no region $REGION_PREFIX$key in the WilyFinalBoss atlas; repack the atlas"
    )

    /** @param spawnProps [ConstKeys.OWNER] the boss, [ConstKeys.RIGHT] true for the right barrel. */
    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        owner = spawnProps.get(ConstKeys.OWNER, WilyFinalBoss::class)!!
        right = spawnProps.getOrDefault(ConstKeys.RIGHT, false, Boolean::class)
        health = if (services.gameState.hardMode) MAX_HEALTH_HARD else MAX_HEALTH
        hitBlinkTimer.setToEnd()
        timeSinceBreak = Float.MAX_VALUE
        for (i in 0 until shields.size) {
            WilyCapsuleHitShapes.placeBarrelShield(
                index = i,
                right = right,
                box = shields[i].rawShape as GameRectangle,
                offset = shields[i].offsetFromBodyAttachment
            )
            shields[i].setActive(true)
        }
        followOwner()
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        owner = null
    }

    /** Puts the barrel on its mount of the capsule body; the boss calls it each time it moves the body. */
    fun followOwner() {
        val owner = owner ?: return
        body.setCenter(owner.capsuleBarrelCenter(right = right, out = GameObjectPools.fetch(Vector2::class)))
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
        GameLogger.debug(TAG, "breakOff(): right=$right")
        health = 0
        for (i in 0 until shields.size) shields[i].setActive(false)
        timeSinceBreak = 0f
        services.audio.playSound(SoundAsset.EXPLOSION_2_SOUND, false)
        owner!!.onCapsuleBarrelBroken()
    }

    private fun update(delta: Float) {
        followOwner()
        hitBlinkTimer.update(delta)
        if (timeSinceBreak < Float.MAX_VALUE) timeSinceBreak += delta
    }

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(WilyCapsuleHitShapes.BARREL_CELL_SIZE * ConstVals.GAME_PX_PER_NES_PX)
        val debugShapes = Array<() -> IDrawableShape?>()
        for (i in 0 until WilyCapsuleHitShapes.barrelShieldCount) {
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
        }
        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))
        return BodyComponentCreator.create(this, body)
    }

    private fun defineSpritesComponent(): SpritesComponent = SpritesComponentBuilder()
        .sprite(TAG, GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, DRAW_VALUE)))
        .preProcess { _, sprite -> placeBarrel(sprite) }
        .sprite(DEBRIS, GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, DRAW_VALUE)))
        .preProcess { _, sprite -> placeDebris(sprite) }
        .build()

    /**
     * The region key: a whole barrel below half health, or in a collapse, looks damaged, also when frozen; the right
     * barrel takes its own region where the atlas has one ([unflippedKeys]), else the left one flipped.
     */
    private fun regionKey(owner: WilyFinalBoss): String {
        val damagedLook = health * 2 < maxHealth() || owner.capsuleCollapsed()
        val key = when {
            broken -> BROKEN
            owner.frozen -> if (damagedLook) FROZEN_DAMAGED else FROZEN
            damagedLook -> DAMAGED
            else -> INTACT
        }
        if (!right) return key
        val rightKey = unflippedKeys[key] ?: return key
        return if (regions.containsKey(rightKey)) rightKey else key
    }

    private fun maxHealth() = if (services.gameState.hardMode) MAX_HEALTH_HARD else MAX_HEALTH

    private fun placeBarrel(sprite: GameSprite) {
        val owner = owner
        if (owner == null || owner.capsuleBarrelHidden()) {
            sprite.hidden = true
            return
        }
        val key = regionKey(owner)
        sprite.setRegion(regions[key]!!)
        sprite.hidden = !hitBlinkTimer.isFinished()
        sprite.setFlip(right && !unflippedKeys.containsValue(key, false), false)
        placeOnCell(sprite = sprite, nesSize = WilyCapsuleHitShapes.BARREL_CELL_SIZE)
    }

    private fun placeDebris(sprite: GameSprite) {
        val frame = (timeSinceBreak / DEBRIS_FRAME_DUR).toInt()
        val owner = owner
        if (owner == null || owner.capsuleBarrelHidden() || frame >= debrisFrames.size) {
            sprite.hidden = true
            return
        }
        sprite.hidden = false
        sprite.setRegion(debrisFrames[frame])
        sprite.setFlip(right, false)
        placeOnCell(sprite = sprite, nesSize = debrisFrames[frame].regionHeight)
    }

    /** Sizes [sprite] to a square of [nesSize] NES px and centers it on the barrel cell, at the drawn hull. */
    private fun placeOnCell(sprite: GameSprite, nesSize: Int) {
        val size = nesSize * ConstVals.GAME_PX_PER_NES_PX
        sprite.setSize(size, size)
        val center = owner!!.capsuleBarrelDrawCenter(right = right, out = GameObjectPools.fetch(Vector2::class))
        sprite.setPosition(center.x - size / 2f, center.y - size / 2f)
    }

    override fun getType() = EntityType.HAZARD
}
