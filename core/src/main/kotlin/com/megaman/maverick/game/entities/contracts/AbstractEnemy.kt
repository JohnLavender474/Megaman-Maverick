package com.megaman.maverick.game.entities.contracts

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.audio.AudioComponent
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.extensions.setToDirection
import com.maverick.game.engine.common.interfaces.ISizable
import com.maverick.game.engine.common.objects.GamePair
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.shapes.IGameShape2D
import com.maverick.game.engine.common.shapes.ShapeUtils
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.cullables.CullableOnEvent
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.damage.IDamageableEntity
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IAudioEntity
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.entities.direction
import com.maverick.game.engine.entities.facing
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.BodyComponent
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.damage.IDamageNegotiator
import com.megaman.maverick.game.damage.SelfSizeDamageNegotiator
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.decorations.FloatingPoints
import com.megaman.maverick.game.entities.decorations.FloatingPoints.FloatingPointsType
import com.megaman.maverick.game.entities.decorations.Whack
import com.megaman.maverick.game.entities.explosions.Disintegration
import com.megaman.maverick.game.entities.explosions.Explosion
import com.megaman.maverick.game.entities.healthRatio
import com.megaman.maverick.game.entities.items.HealthBulb
import com.megaman.maverick.game.entities.items.Life
import com.megaman.maverick.game.entities.items.WeaponEnergyBulb
import com.megaman.maverick.game.entities.megaman.constants.MegaEnhancement
import com.megaman.maverick.game.entities.projectiles.ReactorShot
import com.megaman.maverick.game.entities.shooting
import com.megaman.maverick.game.entities.state.SandReactionComponent
import com.megaman.maverick.game.entities.state.sandReaction
import com.megaman.maverick.game.entities.state.SandReaction
import com.megaman.maverick.game.entities.utils.GroundProbe
import com.megaman.maverick.game.entities.utils.getGameCameraCullingLogic
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.players.asPlayer
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getBoundingRectangle
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getCenter
import com.megaman.maverick.game.world.body.isSensing
import kotlin.reflect.KClass

abstract class AbstractEnemy(
    services: MegaServices,
    dmgDuration: Float = DEFAULT_DMG_DURATION,
    dmgBlinkBlur: Float = DEFAULT_DMG_BLINK_DUR,
    override var size: Size = Size.MEDIUM
) : AbstractHealthEntity(services, dmgDuration, dmgBlinkBlur), IDamagerEntity, IBodyEntity, IAudioEntity, ISpritesEntity,
    ICullableEntity, ISizable {

    companion object {
        const val TAG = "AbstractEnemy"

        const val DEFAULT_CULL_TIME = 1f
        const val MEGAMAN_HEALTH_INFLUENCE_FACTOR = 0.25f

        const val LIVES_THRESHOLD = 3
        const val LOW_LIFE_CHANCE = 4
        const val HIGH_LIFE_CHANCE = 8

        // TODO: const val SCREW_CHANCE = 50

        const val HEALTH_CHANCE = 25
        const val WEAPON_CHANCE = 50

        const val LARGE_ITEM_CHANCE = 25

        private const val SMALLEST_ITEM_HEIGHT = 0.5f

        private const val SPAWN_BLINK_INTERVAL = 0.05f

        // TODO: the HealthBulb odds read the target player's health ratio; with more players, whose health counts
        //  is a co-op rule (item 047)
        private val DROP_ENTITIES = gdxArrayOf<GamePair<KClass<out MegaGameEntity>, (AbstractEnemy) -> Number>>(
            Life::class pairTo {
                when {
                    it.services.gameState.getLives(it.targetPlayer.slot) < LIVES_THRESHOLD -> HIGH_LIFE_CHANCE
                    else -> LOW_LIFE_CHANCE
                }
            },
            // TODO: Screw::class pairTo { SCREW_CHANCE },
            HealthBulb::class pairTo chance@{ it ->
                val playerHealthModifier = 100 - (100 * it.targetPlayer.healthRatio)
                return@chance HEALTH_CHANCE + (playerHealthModifier * MEGAMAN_HEALTH_INFLUENCE_FACTOR)
            },
            WeaponEnergyBulb::class pairTo { WEAPON_CHANCE }
        )
    }

    val canDamagePredicates = Array<(IDamageableEntity) -> Boolean>()

    override val damageNegotiator: IDamageNegotiator = SelfSizeDamageNegotiator(this)

    protected var movementScalar = 1f

    private val defaultCullBoundsSupplier: () -> GameRectangle = { body.getBounds() }
    private var cullBoundsSupplier = defaultCullBoundsSupplier
    private val cullOnOutOfBounds =
        getGameCameraCullingLogic(services.gameCamera, { cullBoundsSupplier() }, DEFAULT_CULL_TIME)
    private val cullEventKeys = objectSetOf<Any>(
        EventType.GAME_OVER, EventType.LEVEL_RESET, EventType.BEGIN_ROOM_TRANS, EventType.GATE_INIT_OPENING
    )
    private val cullOnEvents = CullableOnEvent({ cullEventKeys.contains(it.key) }, cullEventKeys)
    private val removeCullOnEvents: () -> Unit = {
        services.events.removeListener(cullOnEvents)
        GameLogger.debug(TAG, "Removed CullableOnEvent from EventsManager")
    }
    private var dropItemOnDeath = true
    private val deathEffects = ObjectSet<EnemyDeathEffect>()
    private val dropPlaceProbe = GroundProbe(
        owner = this,
        levelState = services.levelState
    )
    private val dropPlace = GameRectangle()
    protected var onDamageInflictedTo: ((IDamageableEntity) -> Unit)? = null

    private val spawnBlinkTimer = Timer(0f)
    private val spawnBlinkIntervalTimer = Timer(SPAWN_BLINK_INTERVAL)
    private var spawnBlinkHidden = false

    override fun init(vararg params: Any) {
        super.init()

        addComponent(AudioComponent())
        addComponent(CullablesComponent())
        addComponent(defineBodyComponent())
        addComponent(defineSpritesComponent())
        addComponent(SandReactionComponent(SandReaction.SINK))

        invinciblePredicates.add { isSpawnBlinking() }
        canDamagePredicates.add { !isSpawnBlinking() }

        // An enemy that dies in sand drops nothing. Its center is below the surface, so a drop spawns inside the solid
        // ground around the sand, and the collision handler snaps the drop across the room into a wall.
        // TODO: body senses reset before onDestroy, so this rule reads the sense when the destroy is queued, and it
        //  counts only the end of the last step. It moves to the item drop system (item 048), and it reads "any step of
        //  the last frame" from the sense history (item 116)
        runnablesOnDestroyQueued.put(ConstKeys.SAND) {
            if (sandReaction == SandReaction.SINK && body.isSensing(BodySense.FEET_ON_SAND)) dropItemOnDeath = false
        }

        runnablesOnDestroy.put(ConstKeys.ITEMS) {
            if (!isHealthDepleted()) return@put

            deathEffects.clear()
            collectDeathEffects(deathEffects)
            if (deathEffects.contains(EnemyDeathEffect.DISINTEGRATE)) disintegrate()
            if (deathEffects.contains(EnemyDeathEffect.DROP_ITEM)) dropRandomItem()
        }
    }

    private fun dropRandomItem() {
        services.random.shuffle(DROP_ENTITIES)
        DROP_ENTITIES.any { (type, chanceFunction) ->
            val random = services.random.nextInt(0, 100)
            val chance = chanceFunction.invoke(this)
            if (random <= chance.toInt()) {
                val position = body.getCenter()
                val large = services.random.nextInt(0, 100) <= LARGE_ITEM_CHANCE
                val entity = MegaEntityFactory.fetch(type)!!
                return@any entity.spawn(props(ConstKeys.LARGE pairTo large, ConstKeys.POSITION pairTo position))
            }

            return@any false
        }
    }

    fun isSpawnBlinking() = !spawnBlinkTimer.isFinished()

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta ->
            if (!isSpawnBlinking()) return@add

            spawnBlinkTimer.update(delta)
            if (spawnBlinkTimer.isFinished()) {
                spawnBlinkHidden = false
                damageBlink = false
                return@add
            }

            spawnBlinkIntervalTimer.update(delta)
            if (spawnBlinkIntervalTimer.isFinished()) {
                spawnBlinkHidden = !spawnBlinkHidden
                spawnBlinkIntervalTimer.reset()
            }

            damageBlink = spawnBlinkHidden
        }
    }

    protected open fun collectDeathEffects(out: ObjectSet<EnemyDeathEffect>) {
        out.add(EnemyDeathEffect.DISINTEGRATE)
        // TODO: the block check moves to the item drop system (item 048)
        if (dropItemOnDeath && killer !is ISuppressesEnemyItemDrop && !isDropPlaceInsideBlock())
            out.add(EnemyDeathEffect.DROP_ITEM)
    }

    /**
     * An item spawns with its feet at the body center. The collision handler lifts it out of a floor only while its top
     * is above the surface; an item that is wholly inside a block can be moved through the block.
     */
    private fun isDropPlaceInsideBlock(): Boolean {
        val itemFeet = body.getCenter()
        if (!isInsideBlock(itemFeet)) return false

        val itemTop = GameObjectPools.fetch(Vector2::class)
            .setToDirection(services.gravity.direction)
            .scl(SMALLEST_ITEM_HEIGHT * ConstVals.PPM)
            .add(itemFeet)
        return isInsideBlock(itemTop)
    }

    private fun isInsideBlock(point: Vector2): Boolean {
        dropPlace.set(
            x = point.x,
            y = point.y,
            width = 0f,
            height = 0f
        )
        return dropPlaceProbe.overlapsBlockingSolid(dropPlace)
    }

    override fun onSpawn(spawnProps: Properties) {
        super.onSpawn(spawnProps)

        val spawnBlink = spawnProps.getOrDefault(ConstKeys.SPAWN_BLINK, 0f, Float::class)
        if (spawnBlink > 0f) {
            spawnBlinkTimer.resetDuration(spawnBlink)
            spawnBlinkIntervalTimer.reset()
        } else spawnBlinkTimer.setToEnd()
        spawnBlinkHidden = false

        onDamageInflictedTo = spawnProps.get(ConstKeys.ON_DAMAGE_INFLICTED_TO) as ((IDamageableEntity) -> Unit)?
        dropItemOnDeath = spawnProps.getOrDefault(ConstKeys.DROP_ITEM_ON_DEATH, true, Boolean::class)
        movementScalar = spawnProps.getOrDefault("${ConstKeys.MOVEMENT}_${ConstKeys.SCALAR}", 1f, Float::class)

        val cullWhenOutOfCamBounds = spawnProps.getOrDefault(ConstKeys.CULL_OUT_OF_BOUNDS, true, Boolean::class)
        if (cullWhenOutOfCamBounds) {
            cullOnOutOfBounds.timeToCull = spawnProps.getOrDefault(ConstKeys.CULL_TIME, DEFAULT_CULL_TIME, Float::class)
            @Suppress("UNCHECKED_CAST")
            cullBoundsSupplier = spawnProps.get(
                "${ConstKeys.CULL}_${ConstKeys.BOUNDS}_${ConstKeys.SUPPLIER}"
            ) as (() -> GameRectangle)? ?: defaultCullBoundsSupplier
            cullOnOutOfBounds.reset()
            putCullable(ConstKeys.CULL_OUT_OF_BOUNDS, cullOnOutOfBounds)
        } else removeCullable(ConstKeys.CULL_OUT_OF_BOUNDS)

        val cullEvents = spawnProps.getOrDefault(ConstKeys.CULL_EVENTS, true, Boolean::class)
        if (cullEvents) {
            cullOnEvents.reset()
            services.events.addListener(cullOnEvents)
            GameLogger.debug(TAG, "Added CullableOnEvent from EventsManager")

            runnablesOnDestroy.put(ConstKeys.CULL_EVENTS, removeCullOnEvents)

            putCullable(ConstKeys.CULL_EVENTS, cullOnEvents)
        } else removeCullable(ConstKeys.CULL_EVENTS)
    }

    protected abstract fun defineBodyComponent(): BodyComponent

    protected abstract fun defineSpritesComponent(): SpritesComponent

    override fun editDamageFrom(damager: IDamagerEntity, baseDamage: Int) = when {
        damager is IOwnable<*> && damager.owner.asPlayer != null &&
            services.gameState.containsEnhancement(MegaEnhancement.DAMAGE_INCREASE) ->
            MegaEnhancement.scaleDamage(baseDamage, MegaEnhancement.ENEMY_DAMAGE_INCREASE_SCALAR)
        else -> baseDamage
    }

    override fun canDamage(damageable: IDamageableEntity) = existenceState.liveAfterUpdate && canDamagePredicates.all { it.invoke(damageable) }

    override fun canBeDamagedBy(damager: IDamagerEntity): Boolean {
        val canBeDamaged = super.canBeDamagedBy(damager)
        if (!canBeDamaged) return false

        if (damager is ReactorShot) return damager.owner != this
        if (damager is IOwnable<*>) return damager.owner.asPlayer != null || damager.owner == null

        return true
    }

    override fun takeDamageFrom(damager: IDamagerEntity): Boolean {
        val damaged = super.takeDamageFrom(damager)
        if (damaged && overlapsGameCamera()) requestToPlaySound(SoundAsset.ENEMY_DAMAGE_SOUND, false)
        return damaged
    }

    override fun onDamageInflictedTo(damageable: IDamageableEntity) {
        onDamageInflictedTo?.invoke(damageable)
    }

    protected open fun disintegrate(disintegrationProps: Properties? = null) {
        if (overlapsGameCamera()) services.audio.playSound(SoundAsset.ENEMY_DAMAGE_SOUND, false)

        val disintegration = MegaEntityFactory.fetch(Disintegration::class)!!
        val props = disintegrationProps ?: props(ConstKeys.POSITION pairTo body.getCenter())
        disintegration.spawn(props)
    }

    protected open fun explode(explosionProps: Properties? = null) {
        if (overlapsGameCamera()) services.audio.playSound(SoundAsset.EXPLOSION_2_SOUND, false)

        val explosion = MegaEntityFactory.fetch(Explosion::class)!!
        val props = explosionProps ?: props(ConstKeys.OWNER pairTo this, ConstKeys.POSITION pairTo body.getCenter())
        explosion.spawn(props)
    }

    open fun isMegamanShootingAtMe() = players.anyLive { player ->
        player.shooting && (body.getX() < player.body.getX() && player.facing == Facing.LEFT ||
            body.getX() > player.body.getX() && player.facing == Facing.RIGHT)
    }

    open fun spawnWhackForOverlap(thisShape: IGameShape2D, otherShape: IGameShape2D) {
        val overlap = GameObjectPools.fetch(GameRectangle::class)
        ShapeUtils.intersectRectangles(thisShape.getBoundingRectangle(), otherShape.getBoundingRectangle(), overlap)

        val position = overlap.getCenter()

        val whack = MegaEntityFactory.fetch(Whack::class)!!
        whack.spawn(props(ConstKeys.POSITION pairTo position))

        services.audio.playSound(SoundAsset.SMB3_KICK_SOUND, false)
    }

    open fun spawnFloatingPoints() {
        var floatingPointsType = FloatingPointsType.POINTS100

        val timeSinceLastFloatingPoints = services.levelState.timeSinceLastFloatingPoints

        if (timeSinceLastFloatingPoints < ConstVals.AGGREGATE_FLOATING_POINTS_DUR) {
            val previousFloatingPointsType = services.levelState.lastFloatingPointsType

            if (previousFloatingPointsType != null &&
                previousFloatingPointsType.ordinal < FloatingPointsType.entries.size - 1
            ) floatingPointsType = FloatingPointsType.entries[previousFloatingPointsType.ordinal + 1]
        }

        services.levelState.lastFloatingPointsType = floatingPointsType
        services.levelState.timeSinceLastFloatingPoints = 0f

        val pointsToAdd = floatingPointsType.points
        if (pointsToAdd != null) {
            val currentPoints = services.levelState.levelPoints
            services.levelState.levelPoints = currentPoints + pointsToAdd
        }

        // TODO: the one-up goes to the target player's slot; with more players, who gets it is a co-op rule (item 047)
        if (floatingPointsType == FloatingPointsType.ONE_UP && services.gameState.addLife(targetPlayer.slot))
            requestToPlaySound(SoundAsset.ONE_UP_SOUND, false)

        val position = when (targetPlayer.direction) {
            Direction.UP -> GameObjectPools.fetch(Vector2::class)
                .set(
                    services.random.nextFloat(
                        body.getBounds().getX(),
                        body.getBounds().getMaxX()
                    ),
                    body.getBounds().getY()
                )
            Direction.DOWN -> GameObjectPools.fetch(Vector2::class)
                .set(
                    services.random.nextFloat(
                        body.getBounds().getX(),
                        body.getBounds().getMaxX()
                    ),
                    body.getBounds().getMaxY()
                )
            Direction.LEFT -> GameObjectPools.fetch(Vector2::class)
                .set(
                    body.getBounds().getMaxX(),
                    services.random.nextFloat(
                        body.getBounds().getY(),
                        body.getBounds().getMaxY()
                    ),
                )
            Direction.RIGHT -> GameObjectPools.fetch(Vector2::class)
                .set(
                    body.getBounds().getX(),
                    services.random.nextFloat(
                        body.getBounds().getY(),
                        body.getBounds().getMaxY()
                    ),
                )
        }

        FloatingPoints.spawnFloatingPoints(floatingPointsType, position, targetPlayer.direction)
    }

    override fun getType() = EntityType.ENEMY
}
