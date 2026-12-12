package com.megaman.maverick.game.entities.contracts

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.audio.SoundRequest
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.damage.IDamageableEntity
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
import com.maverick.game.engine.players.IPlayer
import com.maverick.game.engine.players.forEach
import com.maverick.game.engine.points.PointsComponent
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.MusicAsset
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.damage.DamageNegotiation
import com.megaman.maverick.game.damage.IDamageNegotiator
import com.megaman.maverick.game.damage.dmgNeg
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.explosions.*
import com.megaman.maverick.game.entities.hazards.MagmaFlame
import com.megaman.maverick.game.entities.hazards.SmallIceCube
import com.megaman.maverick.game.entities.megaman.Megaman
import com.megaman.maverick.game.entities.megaman.constants.MegaEnhancement
import com.megaman.maverick.game.entities.projectiles.*
import com.megaman.maverick.game.entities.players.PlayerSabreSlash
import com.megaman.maverick.game.entities.state.BossComponent
import com.megaman.maverick.game.entities.state.BossPhase
import com.megaman.maverick.game.entities.state.SandReactionComponent
import com.megaman.maverick.game.entities.state.SandReaction
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.players.PlayerDamaged
import com.megaman.maverick.game.players.asPlayer
import com.megaman.maverick.game.world.body.getCenter
import kotlin.reflect.KClass

abstract class AbstractBoss(
    services: MegaServices,
    dmgDuration: Float = DEFAULT_BOSS_DMG_DURATION,
    dmgBlinkDur: Float = DEFAULT_DMG_BLINK_DUR,
    defeatDur: Float = DEFAULT_DEFEAT_DURATION,
    size: Size = Size.MEDIUM
) : AbstractEnemy(services, dmgDuration, dmgBlinkDur, size), IEventListener {

    companion object {
        const val TAG = "AbstractBoss"

        const val DEFAULT_BOSS_DMG_DURATION = 1.25f
        const val DEFAULT_MINI_BOSS_DMG_DURATION = 0.5f
        const val DEFAULT_DEFEAT_DURATION = 3f
        const val EXPLOSION_TIME = 0.25f

        protected val BOSS_DMG_NEG = objectMapOf<KClass<out IDamagerEntity>, DamageNegotiation>(
            Bullet::class pairTo dmgNeg(1),
            ProtoBuster::class pairTo dmgNeg(1),
            PlayerSabreSlash::class pairTo dmgNeg {
                it as PlayerSabreSlash
                if (it.fullStrength) 2 else 1
            },
            Fireball::class pairTo dmgNeg(1),
            MagmaFlame::class pairTo dmgNeg(1),
            MagmaWave::class pairTo dmgNeg(1),
            ChargedShot::class pairTo dmgNeg {
                it as ChargedShot
                if (it.fullyCharged) 2 else 1
            },
            ChargedShotExplosion::class pairTo dmgNeg {
                it as ChargedShotExplosion
                if (it.fullyCharged) 2 else 1
            },
            MoonScythe::class pairTo dmgNeg(1),
            SmallIceCube::class pairTo dmgNeg(1),
            Axe::class pairTo dmgNeg(1),
            Needle::class pairTo dmgNeg(1),
            SlashWave::class pairTo dmgNeg(1),
            PreciousGem::class pairTo dmgNeg(1),
            ReactorShot::class pairTo dmgNeg(1),
            IceBombExplosion::class pairTo dmgNeg(1),
            ReactorExplosion::class pairTo dmgNeg(1)
        )

        private val DEFAULT_BOSS_BATTLE_MUSIC = MusicAsset.MMX6_BOSS_FIGHT_MUSIC
    }

    /**
     * One group of health phases per entry, each with one bar region per health phase. Read from init() on, never
     * in a constructor: a subclass override is not set yet there.
     */
    open val healthBarRegionsByGroup: Array<Array<String>> = gdxArrayOf(gdxArrayOf(ConstKeys.STANDARD))
    val healthBarRegions: Array<String>
        get() = healthBarRegionsByGroup[healthPhaseGroup]
    val healthPhases: Int
        get() = healthBarRegions.size
    var healthPhaseGroup = 0
        private set
    var healthPhase = 1
        private set

    protected open class BossDamageNegotiator : IDamageNegotiator {

        override fun get(damager: IDamagerEntity) = BOSS_DMG_NEG[damager::class]?.get(damager) ?: 0
    }

    override val damageNegotiator: IDamageNegotiator = BossDamageNegotiator()
    override val eventKeyMask = objectSetOf<Any>(EventType.END_BOSS_SPAWN, EventType.LEVEL_RESET)

    protected open val defeatTimer = Timer(defeatDur)
    protected open val spawnDefeatExplosionTimer = Timer(EXPLOSION_TIME)

    val bossComponent = BossComponent()

    var mini = false
        private set
    var defeated = false
        private set
    var spawnDefeatOrbs = true
    private var defeatEnded = false

    private val playerDamagedListener: (PlayerDamaged) -> Unit = { onPlayerDamaged(it.damager, it.player) }

    override fun init(vararg params: Any) {
        super.init()
        addComponent(SandReactionComponent(SandReaction.SURFACE))
        addComponent(bossComponent)
        val groups = healthBarRegionsByGroup
        if (groups.isEmpty) throw IllegalStateException(
            "$TAG: ${this::class.simpleName} has no health phase group; give at least one group of bar regions"
        )
        for (group in 0 until groups.size) if (groups[group].isEmpty) throw IllegalStateException(
            "$TAG: ${this::class.simpleName} has no bar region in health phase group $group; give one bar region " +
                "per health phase"
        )
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")

        // Assume that none of the bosses should die by spikes or other "instant death" contacts
        body.forEachFixture { fixture -> fixture.putProperty(ConstKeys.DEATH_LISTENER, false) }

        services.events.addListener(this)
        players.playerDamaged.connect(playerDamagedListener)

        mini = spawnProps.getOrDefault(ConstKeys.MINI, false, Boolean::class)

        spawnProps.put(ConstKeys.DROP_ITEM_ON_DEATH, false)
        spawnProps.put(ConstKeys.CULL_OUT_OF_BOUNDS, false)

        bossComponent.phase = BossPhase.ENTRANCE
        defeated = false
        defeatEnded = false

        healthPhaseGroup = 0
        healthPhase = 1
        defeatTimer.setToEnd()
        spawnDefeatOrbs = spawnProps.getOrDefault(ConstKeys.ORB, !mini, Boolean::class)

        if (spawnProps.containsKey(ConstKeys.MUSIC)) putProperty(ConstKeys.MUSIC, spawnProps.get(ConstKeys.MUSIC))

        super.onSpawn(spawnProps)

        putProperty(ConstKeys.ENTITY_KILLED_BY_DEATH_FIXTURE, false)
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()

        players.playerDamaged.disconnect(playerDamagedListener)
        services.events.removeListener(this)
        removeProperty("${ConstKeys.BOSS}_${ConstKeys.KEY}")
    }

    protected fun endDefeat() {
        if (defeatEnded) return
        defeatEnded = true
        GameLogger.debug(TAG, "endDefeat()")
        onDefeatEnd()
        destroy()
    }

    protected open fun onDefeatEnd() {
        if (spawnDefeatOrbs) spawnExplosionOrbs(body.getCenter())
    }

    protected open fun spawnExplosionOrbs(spawn: Vector2) {
        services.audio.playSound(SoundAsset.DEFEAT_SOUND, false)

        ExplosionOrb.spawnRing(spawn)
    }

    override fun onEvent(event: Event) {
        GameLogger.debug(TAG, "onEvent: event=$event")
        when (event.key) {
            EventType.END_BOSS_SPAWN -> onEndBossSpawnEvent()
            EventType.LEVEL_RESET -> destroy()
        }
    }

    override fun canDamage(damageable: IDamageableEntity) =
        !defeated && bossComponent.phase != BossPhase.ENTRANCE && super.canDamage(damageable)

    override fun canBeDamagedBy(damager: IDamagerEntity) = !defeated && super.canBeDamagedBy(damager)

    override fun editDamageFrom(damager: IDamagerEntity, baseDamage: Int) = when {
        damager is IOwnable<*> && damager.owner.asPlayer != null &&
            services.gameState.containsEnhancement(MegaEnhancement.DAMAGE_INCREASE) ->
            MegaEnhancement.scaleDamage(baseDamage, MegaEnhancement.BOSS_DAMAGE_INCREASE_SCALAR)

        else -> baseDamage
    }

    open fun onPlayerDamaged(damager: IDamagerEntity, player: IPlayer) {}

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta ->
            if (bossComponent.phase == BossPhase.ENTRANCE) {
                preReady(delta)
                if (isReady(delta)) {
                    bossComponent.phase = BossPhase.INTRO
                    onReady()
                }
            }

            if (defeated) {
                defeatTimer.update(delta)
                onDefeated(delta)

                damageBlinkTimer.update(delta)
                if (damageBlinkTimer.isFinished()) {
                    damageBlinkTimer.reset()
                    damageBlink = !damageBlink
                }

                if (defeatTimer.isFinished()) {
                    GameLogger.debug(TAG, "update(): defeat timer finished")
                    endDefeat()
                }
            }
        }
    }

    // TODO: depleteHealth (a cart or a crusher) sets the health and skips the phase roll-over, so it kills through all phases; no live boss room has either (item 077, branch 077a NOTES "Health phases")
    override fun translateHealth(health: Int): Boolean {
        val points = getHealthPoints()
        val next = points.current + health
        if (health >= 0 || next > points.min || healthPhase >= healthPhases) return points.translate(health)
        healthPhase++
        points.set(maxOf(points.max - (points.min - next), points.min + 1))
        onHealthPhaseStart(healthPhase)
        return true
    }

    /** Spans the health phases of the current health phase group only: 1 again after startNextHealthPhaseGroup(). */
    override fun getHealthRatio(): Float {
        val max = getMaxHealth()
        return ((healthPhases - healthPhase) * max + getCurrentHealth()).toFloat() / (healthPhases * max).toFloat()
    }

    /**
     * Starts the next health phase group at health phase 1 with full health. It does not call onHealthPhaseStart(),
     * and it does not need the roll-over into the last phase of the group (depleteHealth skips it).
     */
    protected fun startNextHealthPhaseGroup() {
        if (healthPhaseGroup + 1 >= healthBarRegionsByGroup.size) throw IllegalStateException(
            "$TAG: ${this::class.simpleName} has no health phase group after group $healthPhaseGroup"
        )
        healthPhaseGroup++
        healthPhase = 1
        setHealthToMax()
    }

    protected open fun onHealthPhaseStart(phase: Int) {}

    protected open fun shouldTriggerDefeat(health: Int) = health <= ConstVals.MIN_HEALTH && !defeated

    override fun definePointsComponent(): PointsComponent {
        val pointsComponent = PointsComponent()
        pointsComponent.putPoints(
            ConstKeys.HEALTH, max = ConstVals.MAX_HEALTH, current = ConstVals.MAX_HEALTH, min = ConstVals.MIN_HEALTH
        )
        pointsComponent.putListener(ConstKeys.HEALTH) {
            if (shouldTriggerDefeat(it.current)) triggerDefeat()
        }
        return pointsComponent
    }

    protected open fun playBossMusic() = !mini

    protected abstract fun isReady(delta: Float): Boolean

    protected open fun preReady(delta: Float) {}

    protected open fun onReady() {
        GameLogger.debug(TAG, "onReady()")
    }

    protected open fun onEndBossSpawnEvent() {
        GameLogger.debug(TAG, "onEndBossSpawnEvent()")

        if (playBossMusic()) {
            try {
                val ass = when (val music = getProperty(ConstKeys.MUSIC)) {
                    null -> DEFAULT_BOSS_BATTLE_MUSIC
                    is MusicAsset -> music
                    is String -> MusicAsset.valueOf(music.uppercase())
                    else -> throw IllegalStateException("The music prop is not a music asset or a music name")
                }
                services.audio.playMusic(ass, ass.loop)
            } catch (e: Exception) {
                throw Exception("Failed to play music. Music prop: ${getProperty(ConstKeys.MUSIC)}.", e)
            }
        }
    }

    protected open fun triggerDefeat() {
        GameLogger.debug(TAG, "triggerDefeat()")
        services.events.submitEvent(Event(EventType.BOSS_DEFEATED, props(ConstKeys.BOSS pairTo this)))
        defeatTimer.reset()
        defeated = true
    }

    protected open fun onDefeated(delta: Float) {}

    protected open fun explodeOnDefeat(delta: Float) {
        spawnDefeatExplosionTimer.update(delta)
        if (spawnDefeatExplosionTimer.isFinished()) {
            spawnDefeatExplosion()
            spawnDefeatExplosionTimer.reset()
        }
    }

    protected open fun spawnDefeatExplosion() {
        val position = services.random.pick(Position.entries)

        val explosion = MegaEntityFactory.fetch(Explosion::class)!!
        explosion.spawn(
            props(
                ConstKeys.POSITION pairTo body.getCenter().add(
                    (position.x - 1) * 0.75f * ConstVals.PPM, (position.y - 1) * 0.75f * ConstVals.PPM
                ),
                ConstKeys.DAMAGER pairTo false,
            )
        )

        services.audio.playSound(
            SoundRequest(SoundAsset.EXPLOSION_2_SOUND, loop = false, allowOverlap = true)
        )
    }

    override fun getType() = EntityType.BOSS
}
