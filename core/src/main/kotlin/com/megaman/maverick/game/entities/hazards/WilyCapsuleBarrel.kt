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
import com.maverick.game.engine.common.shapes.IGameShape2D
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
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.players.IPlayer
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
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyCapsuleBarrelMount
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyCapsuleHitShapes
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechStandUp
import com.megaman.maverick.game.entities.contracts.AbstractBoss
import com.megaman.maverick.game.entities.contracts.IHazard
import com.megaman.maverick.game.entities.contracts.IOwnable
import com.megaman.maverick.game.entities.contracts.IProjectileEntity
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.projectiles.Axe
import com.megaman.maverick.game.entities.projectiles.ChargedShot
import com.megaman.maverick.game.entities.projectiles.MoonScythe
import com.megaman.maverick.game.entities.utils.hardMode
import com.megaman.maverick.game.players.asPlayer
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.Receivers
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getEntity
import com.megaman.maverick.game.world.body.setReceiver

/**
 * An orb barrel of the capsule: a side barrel ([WilyCapsuleBarrelMount.LEFT], [WilyCapsuleBarrelMount.RIGHT]) or the
 * hard-mode bottom barrel ([WilyCapsuleBarrelMount.BOTTOM]) on its mount; its own entity on the capsule, as the fists
 * are in phase 3. In phase 2 it bounces shots off with `SHIELD` boxes fitted to its art and hurts Mega Man on contact
 * with `DAMAGER` boxes on the same outline ([WilyCapsuleHitShapes.placeBarrelBox]); a shot of Mega Man that touches a
 * shield also costs it health ([hitBy]): an axe, a moon scythe and a full charged shot 6, any other shot 5, and so does
 * the touch of his needle spin ([takeSpinHits]), 5. An axe
 * and a moon scythe do not bounce off it: they cut through, and can go on to hit Wily ([cutsThrough]). A charged shot
 * that touches it bursts into its explosion there ([ChargedShot.hitShield]). When its health runs out it breaks: the
 * shields go, the damagers shrink to the stub, the debris strip plays once over the stub, and the boss reacts
 * ([WilyFinalBoss.onCapsuleBarrelBroken]).
 *
 * The stub stays on the mount for [BROKEN_DURATION] ([BROKEN_DURATION_HARD] in hard mode), and then a new barrel blinks
 * in over it for [BLINK_IN_DURATION] and is whole again, as often as it breaks (owner, 2026-12-23). Until it completes,
 * the barrel counts as [broken] in every way: the blink is only drawn. It completes only when no player is where its
 * boxes go; until then it blinks on. The broken time holds in a freeze and in the phase 1 to 2 transition
 * ([WilyFinalBoss.capsuleBarrelRespawnClockRuns]). A freeze, a transition or a move that a new barrel would change
 * ([WilyFinalBoss.capsuleBarrelsMayRespawn]) shows the plain stub, and the blink then starts over, so that the full
 * warning always comes right before the barrel.
 *
 * In phase 3 the barrels draw on the docked capsule, respawn too, and take hits as in phase 2 (owner, 2026-12-22): a
 * whole barrel's shields bounce shots (an axe and a moon scythe cut through, a charged shot bursts) and cost it health,
 * docked or in the sortie, with the jaw plate open or closed; the open plate hangs over a docked bottom
 * barrel and bounces the shots at it. A broken stub has no shield, and the damagers, whole or
 * stub, hurt on contact ([WilyFinalBoss.capsuleBarrelFixturesOn]). In the stand-up they take hits, blink and break in
 * the same way (owner, 2026-12-24), and a barrel that breaks there stays broken into the fight, where its broken time
 * then runs. A break in phase 3 only changes Wily's face ([WilyFinalBoss.onCapsuleBarrelBroken]).
 *
 * No damage of phase 2 comes into the fight of phase 3 (owner, 2026-12-23: "The barrels should always become fixed at
 * the beginning of a phase"). The broken time does not carry into the stand-up: there the boss blinks in each barrel
 * that phase 2 broke ([mendBlink], the blink of a respawn, with no wait for a player), and at the end of the blink
 * ([WilyMechStandUp.BARRELS_MENDED_TIME]) every barrel is without the damage of phase 2 ([completeMend]), also one that
 * was only damaged. The hits of the stand-up ([standUpDamage]) stay. A phase 2 start, a level reset and a start at
 * phase 2 or 3 spawn the barrels whole.
 */
class WilyCapsuleBarrel(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ISpritesEntity, IHazard,
    IDamagerEntity, IOwnable<WilyFinalBoss> {

    companion object {
        const val TAG = "WilyCapsuleBarrel"

        const val DEBRIS = "debris"

        /** In both modes, as `GutsTankFist` (owner, 2026-12-21). */
        const val MAX_HEALTH = ConstVals.MAX_HEALTH

        /**
         * After a hit no shot costs health for this long, as `GutsTankFist`. A shot often touches several shield boxes
         * at once and each box reports it, so without this pause one shot would cost its damage once per box.
         */
        const val HIT_PAUSE_DURATION = 0.75f

        /**
         * The seconds that a barrel stays a stub. A break takes 3 to 4 s of hits (5 or 6 hits, 0.75 s apart), so its
         * window lasts about four times as long in normal mode, and three times as long in hard mode.
         */
        const val BROKEN_DURATION = 15f
        const val BROKEN_DURATION_HARD = 10f

        /**
         * The seconds that a new barrel blinks in, in both modes. A phase 2 hover and the tell after it last longer
         * together (1.35 s at least), so the blink fits between any two moves.
         */
        const val BLINK_IN_DURATION = 1f

        /** The blink's steps, and its faster steps from [BLINK_IN_FAST_TIME] on. */
        private const val BLINK_IN_STEP = 0.1f
        private const val BLINK_IN_FAST_STEP = 0.05f
        private const val BLINK_IN_FAST_TIME = 0.6f

        /** A new barrel completes only this far (tiles) from a player, so that the moving hull does not hit at once. */
        private const val RESPAWN_CLEARANCE = 0.25f

        /**
         * Added to the cost of every shot of Mega Man (owner, 2026-12-22, then twice on 2026-12-26): a bullet costs 5, an
         * axe 6, of [MAX_HEALTH] 30, so 6 hits break a barrel, or 5 with the 6-cost shots.
         */
        private const val DAMAGE_BUMP = 4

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
        private val STATE_KEYS = arrayOf(INTACT, FROZEN, DAMAGED, FROZEN_DAMAGED, BROKEN)

        private const val DEBRIS_FRAME_DUR = 0.05f
        private const val HIT_BLINK_DUR = 0.05f

        private val sideRegions = ObjectMap<String, TextureRegion>()
        private val sideDebris = Array<TextureRegion>()
        private val bottomRegions = ObjectMap<String, TextureRegion>()
        private val bottomDebris = Array<TextureRegion>()
        private var mountRegion: TextureRegion? = null

        /**
         * True when an axe or a moon scythe at [shot] passes [shieldFixture] by: a shield of a barrel, and also a shield
         * of the capsule while the shot touches a shield box of a barrel, since the capsule's boxes meet the barrel's
         * (the skull's rows over a barrel and next to its inner end) and a shot as big as a tile touches both at once.
         * Never a shield that stands in for the bare capsule of the stand-up: no shot may reach Dr. Wily there.
         */
        fun cutsThrough(shieldFixture: IFixture, shot: IGameShape2D): Boolean {
            val entity = shieldFixture.getEntity()
            if (entity is WilyCapsuleBarrel) return true
            return entity is WilyFinalBoss && !entity.shieldsBareCapsule(shieldFixture) &&
                entity.capsuleBarrelTouches(shot)
        }

        private fun strip(region: TextureRegion, cell: Int, out: Array<TextureRegion>) {
            for (i in 0 until region.regionWidth / cell) out.add(TextureRegion(region, i * cell, 0, cell, cell))
        }
    }

    override var owner: WilyFinalBoss? = null

    var mount = WilyCapsuleBarrelMount.LEFT
        private set
    val isRightBarrel: Boolean
        get() = mount == WilyCapsuleBarrelMount.RIGHT
    val isBottomBarrel: Boolean
        get() = mount == WilyCapsuleBarrelMount.BOTTOM
    var health = MAX_HEALTH
        private set
    val broken: Boolean
        get() = health <= 0

    private val shields = Array<Fixture>()
    private val damagers = Array<Fixture>()
    private val hitPauseTimer = Timer(HIT_PAUSE_DURATION)
    private var timeSinceBreak = Float.MAX_VALUE
    private val brokenTimer = Timer(BROKEN_DURATION)

    /** Seconds into the blink of a new barrel; 0 while none blinks in. It runs past the end while a player is near. */
    private var blinkInTime = 0f

    /** True while the stand-up of phase 3 mends this barrel: the boss sets the blink's time ([mendBlink]). */
    private var mendsInStandUp = false

    /** True once the skull of the defeated mech has thrown the barrel off: only its debris shows. */
    private var blownOff = false

    /** The health lost to shots in the stand-up of phase 3: the mend leaves it off. */
    private var standUpDamage = 0

    private val brokenInStandUp: Boolean
        get() = broken && standUpDamage > 0

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (sideRegions.isEmpty) loadRegions()
        super.init()
        addComponent(defineBodyComponent())
        addComponent(defineSpritesComponent())
        addComponent(defineUpdatablesComponent())
    }

    private fun loadRegions() {
        for (key in STATE_KEYS) sideRegions.put(key, region(
            prefix = SIDE_PREFIX,
            key = key
        ))
        sideRegions.put(INTACT_RIGHT, region(
            prefix = SIDE_PREFIX,
            key = INTACT_RIGHT
        ))
        val sideStrip = region(
            prefix = SIDE_PREFIX,
            key = DEBRIS_REGION
        )
        strip(
            region = sideStrip,
            cell = sideStrip.regionHeight,
            out = sideDebris
        )

        for (key in STATE_KEYS) bottomRegions.put(key, region(
            prefix = BOTTOM_PREFIX,
            key = key
        ))
        val bottomStrip = region(
            prefix = BOTTOM_PREFIX,
            key = DEBRIS_REGION
        )
        strip(
            region = bottomStrip,
            cell = bottomStrip.regionHeight,
            out = bottomDebris
        )
        mountRegion = region(
            prefix = BOTTOM_PREFIX,
            key = MOUNT_REGION
        )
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
        health = MAX_HEALTH
        hitPauseTimer.setToEnd()
        timeSinceBreak = Float.MAX_VALUE
        blinkInTime = 0f
        mendsInStandUp = false
        blownOff = false
        standUpDamage = 0
        followOwner()
        placeFixtures()
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        owner = null
    }

    /** The boss removes its barrels itself; at the final defeat they blow off just before the skull does. */
    override fun onBossDefeated(boss: AbstractBoss) = Unit

    override fun canDamage(damageable: IDamageableEntity) =
        damageable != owner && owner?.canDamage(damageable) == true

    /** Puts the barrel on its mount of the capsule body; the boss calls it each time it moves the body. */
    fun followOwner() {
        val owner = owner ?: return
        body.setCenter(owner.capsuleBarrelCenter(
            mount = mount,
            out = GameObjectPools.fetch(Vector2::class)
        ))
    }

    /**
     * A shot that touches a shield box: one of Mega Man's shots costs health while the barrel is whole and the capsule
     * takes hits, unless the pause after the last hit still runs. It runs before the shot's own bounce, so the shot still bounces.
     */
    private fun hitBy(projectile: IProjectileEntity) {
        if (projectile.owner.asPlayer == null || !takesHits()) return
        takeHit(
            when {
                projectile is Axe || projectile is MoonScythe -> 2
                projectile is ChargedShot && projectile.fullyCharged -> 2
                else -> 1
            }
        )
    }

    /**
     * The needle spin of a player costs as much as one of its needles. It is a direct check, because the barrel has no
     * `DAMAGEABLE` fixture: a shot costs health through the shields.
     */
    private fun takeSpinHits() {
        if (takesHits() && services.players.anyLive { spinTouches(it) }) takeHit(1)
    }

    /** True when the damager of [player]'s needle spin is on and touches a shield box. */
    private fun spinTouches(player: IPlayer): Boolean {
        val spinDamagers = player.body.fixtures.get(FixtureType.DAMAGER)?.orderedItems() ?: return false
        for (i in 0 until spinDamagers.size) {
            val damager = spinDamagers[i]
            if (damager.isActive() && shieldTouches(damager.getShape())) return true
        }
        return false
    }

    private fun takesHits() = !broken && owner?.capsuleBarrelsTakeHits() == true && hitPauseTimer.isFinished()

    /** Takes [weight] and the [DAMAGE_BUMP] of every hit off the health. */
    private fun takeHit(weight: Int) {
        val damage = DAMAGE_BUMP + weight
        health -= damage
        if (owner!!.standUpShown()) standUpDamage += damage
        hitPauseTimer.reset()
        services.audio.playSound(
            key = SoundAsset.ENEMY_DAMAGE_SOUND,
            loop = false
        )
        if (broken) breakOff()
    }

    /** True when [shape] touches a shield box of this barrel that is on. */
    fun shieldTouches(shape: IGameShape2D): Boolean {
        for (i in 0 until shields.size) {
            val shield = shields[i]
            if (shield.isActive() && shield.getShape().overlaps(shape)) return true
        }
        return false
    }

    private fun breakOff() {
        GameLogger.debug(TAG, "breakOff(): mount=$mount")
        health = 0
        timeSinceBreak = 0f
        brokenTimer.resetDuration(if (services.gameState.hardMode) BROKEN_DURATION_HARD else BROKEN_DURATION)
        blinkInTime = 0f
        mendsInStandUp = false
        placeFixtures()
        services.audio.playSound(
            key = SoundAsset.WILY_BARREL_BREAK_SOUND,
            loop = false
        )
        owner!!.onCapsuleBarrelBroken()
    }

    /** The barrel, or its stub, and its mount go in the debris of a break, without the sound and the boss's reaction. */
    fun blowOff() {
        blownOff = true
        timeSinceBreak = 0f
    }

    private fun update(delta: Float) {
        followOwner()
        hitPauseTimer.update(delta)
        if (timeSinceBreak < Float.MAX_VALUE) timeSinceBreak += delta
        if (broken && !mendsInStandUp) updateRespawn(delta)
        placeFixtures()
        takeSpinHits()
    }

    private fun updateRespawn(delta: Float) {
        val owner = owner ?: return
        if (owner.capsuleBarrelRespawnClockRuns()) brokenTimer.update(delta)
        if (!brokenTimer.isFinished() || !owner.capsuleBarrelsMayRespawn()) {
            blinkInTime = 0f
            return
        }
        blinkInTime += delta
        if (blinkInTime >= BLINK_IN_DURATION && !playerInTheWay()) completeRespawn()
    }

    private fun completeRespawn() {
        GameLogger.debug(TAG, "completeRespawn(): mount=$mount")
        makeWhole()
        services.audio.playSound(
            key = SoundAsset.WILY_BARREL_MEND_SOUND,
            loop = false
        )
    }

    private fun makeWhole() {
        health = MAX_HEALTH
        hitPauseTimer.setToEnd()
        timeSinceBreak = Float.MAX_VALUE
        blinkInTime = 0f
        mendsInStandUp = false
    }

    /** True when phase 2 broke the barrel or cost it health: the stand-up of phase 3 mends that. */
    fun needsMending() = !brokenInStandUp && health < MAX_HEALTH - standUpDamage

    /**
     * The stand-up of phase 3 shows the new barrel of one that phase 2 broke at [time] seconds into the blink: the
     * blink of the fight (same steps, [BLINK_IN_DURATION]), whatever the broken time was, with no wait for a player:
     * the blink warns, and nobody can stand at the docked capsule. A barrel that is not broken shows nothing until
     * [completeMend]. The boss sets the time each tick.
     */
    fun mendBlink(time: Float) {
        if (!broken || brokenInStandUp) return
        mendsInStandUp = true
        blinkInTime = time
    }

    /**
     * Takes the damage of phase 2 off the barrel at the end of the stand-up's blink: a barrel that phase 2 broke is
     * whole, another one keeps only the hits of the stand-up, and one that broke in the stand-up stays broken. It makes
     * no sound; the boss plays the complete sound once for all barrels.
     */
    fun completeMend() {
        GameLogger.debug(TAG, "completeMend(): mount=$mount, standUpDamage=$standUpDamage")
        if (brokenInStandUp) return
        if (broken) makeWhole() else health = MAX_HEALTH - standUpDamage
    }

    /** True when a live player is within [RESPAWN_CLEARANCE] of a box of the whole barrel. */
    private fun playerInTheWay(): Boolean {
        val center = body.getCenter(GameObjectPools.fetch(Vector2::class))
        val box = GameObjectPools.fetch(GameRectangle::class)
        val offset = GameObjectPools.fetch(Vector2::class)
        val margin = 2f * RESPAWN_CLEARANCE * ConstVals.PPM
        val count = WilyCapsuleHitShapes.barrelBoxCount(
            mount = mount,
            broken = false
        )
        for (i in 0 until count) {
            WilyCapsuleHitShapes.placeBarrelBox(
                mount = mount,
                broken = false,
                index = i,
                box = box,
                offset = offset
            )
            box.translateSize(
                width = margin,
                height = margin
            )
            box.setCenter(
                x = center.x + offset.x,
                y = center.y + offset.y
            )
            if (services.players.anyLive { it.body.getBounds().overlaps(box) }) return true
        }
        return false
    }

    /** The whole barrel's art shows over the stub in every other step of the blink, the first one too. */
    private fun blinkInShown() = when {
        blinkInTime <= 0f -> false
        blinkInTime < BLINK_IN_FAST_TIME -> (blinkInTime / BLINK_IN_STEP).toInt() % 2 == 0
        else -> ((blinkInTime - BLINK_IN_FAST_TIME) / BLINK_IN_FAST_STEP).toInt() % 2 == 0
    }

    /**
     * Fits the shields and the damagers to the whole barrel, or the damagers to the stub once it is broken. The shields
     * work in phase 2 and on the docked phase 3 capsule, the damagers too
     * ([WilyFinalBoss.capsuleBarrelFixturesOn]).
     */
    private fun placeFixtures() {
        val owner = owner
        val damagersOn = owner?.capsuleBarrelFixturesOn() == true
        val shieldsOn = damagersOn && !broken
        val count = WilyCapsuleHitShapes.barrelBoxCount(
            mount = mount,
            broken = broken
        )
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
            (shield.rawShape as GameRectangle).set(damager.rawShape as GameRectangle)
            shield.offsetFromBodyAttachment.set(damager.offsetFromBodyAttachment)
            damager.setActive(damagersOn)
            shield.setActive(shieldsOn)
        }
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta -> update(delta) })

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
        addComponent(DrawableShapesComponent(
            debugShapeSuppliers = debugShapes,
            debug = true
        ))
        return BodyComponentCreator.create(this, body)
    }

    private fun defineSpritesComponent(): SpritesComponent = SpritesComponentBuilder()
        .sprite(
            key = TAG,
            sprite = MountedBarrelSprite()
        )
        .preProcess { _, sprite -> placeBarrel(sprite as MountedBarrelSprite) }
        .sprite(
            key = DEBRIS,
            sprite = GameSprite(DrawingPriority(
                section = DrawingSection.PLAYGROUND,
                value = 0
            ))
        )
        .preProcess { _, sprite -> placeDebris(sprite) }
        .build()

    /** The barrel, and for the bottom barrel its mount over it, in one draw at one priority. */
    private class MountedBarrelSprite : GameSprite(DrawingPriority(
        section = DrawingSection.PLAYGROUND,
        value = 0
    )) {

        val mount = Sprite()
        var barrelShown = true
        var mountShown = false
        var owner: WilyFinalBoss? = null

        override fun draw(drawer: Batch) {
            if (hidden) return
            if (barrelShown) {
                super.draw(drawer)
                owner?.drawBlockSilhouettes(
                    drawer = drawer,
                    cover = this
                )
            }
            if (mountShown && mount.texture != null) mount.draw(drawer)
        }
    }

    /**
     * The state key: a whole barrel below half health, or in a phase 2 collapse, looks damaged, also when frozen. A new
     * barrel blinks in with the intact art.
     */
    private fun stateKey(owner: WilyFinalBoss): String {
        val damagedLook = health * 2 < MAX_HEALTH || owner.capsuleCollapsed()
        return when {
            broken -> if (blinkInShown()) INTACT else BROKEN
            owner.frozen -> if (damagedLook) FROZEN_DAMAGED else FROZEN
            damagedLook -> DAMAGED
            else -> INTACT
        }
    }

    /**
     * The side barrel's region (the right one draws [INTACT_RIGHT] as it is, each other left region flipped); the
     * bottom barrel's region, and its mount over it.
     */
    private fun placeBarrel(sprite: MountedBarrelSprite) {
        val owner = owner
        if (owner == null || blownOff || owner.capsuleBarrelHidden()) {
            sprite.hidden = true
            return
        }
        sprite.hidden = false
        sprite.owner = owner
        owner.capsuleBarrelPriority(sprite.priority)
        sprite.barrelShown = broken || hitPauseTimer.isFinished() ||
            (hitPauseTimer.time / HIT_BLINK_DUR).toInt() % 2 == 1
        val key = stateKey(owner)
        val center = owner.capsuleBarrelDrawCenter(
            mount = mount,
            out = GameObjectPools.fetch(Vector2::class)
        )
        val px = ConstVals.GAME_PX_PER_NES_PX.toFloat()
        val cell = WilyCapsuleHitShapes.BARREL_CELL_SIZE * px
        if (!isBottomBarrel) {
            sprite.mountShown = false
            val rightIntact = isRightBarrel && key == INTACT
            sprite.setRegion(sideRegions[if (rightIntact) INTACT_RIGHT else key])
            sprite.setFlip(isRightBarrel && !rightIntact, false)
            sprite.setSize(cell, cell)
            sprite.setPosition(center.x - cell / 2f, center.y - cell / 2f)
            return
        }
        sprite.setRegion(bottomRegions[key])
        sprite.setSize(cell, cell)
        sprite.setPosition(center.x - cell / 2f, center.y - cell / 2f)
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
        val frames = if (isBottomBarrel) bottomDebris else sideDebris
        val frame = (timeSinceBreak / DEBRIS_FRAME_DUR).toInt()
        val owner = owner
        if (owner == null) {
            sprite.hidden = true
            return
        }
        owner.capsuleBarrelPriority(sprite.priority)
        if (owner.capsuleBarrelHidden() || frame >= frames.size) {
            sprite.hidden = true
            return
        }
        sprite.hidden = false
        sprite.setRegion(frames[frame])
        sprite.setFlip(isRightBarrel, false)
        val size = frames[frame].regionHeight * ConstVals.GAME_PX_PER_NES_PX.toFloat()
        sprite.setSize(size, size)
        val center = owner.capsuleBarrelDrawCenter(
            mount = mount,
            out = GameObjectPools.fetch(Vector2::class)
        )
        sprite.setPosition(center.x - size / 2f, center.y - size / 2f)
    }

    override fun getType() = EntityType.HAZARD
}
