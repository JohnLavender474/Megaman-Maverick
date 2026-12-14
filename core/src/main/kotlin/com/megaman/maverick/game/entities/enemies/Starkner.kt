package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.extensions.orderedMapOf
import com.maverick.game.engine.common.interfaces.IDirectional
import com.maverick.game.engine.common.interfaces.IFaceable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.direction
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.animations.AnimationDef
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.contracts.EnemyDeathEffect
import com.megaman.maverick.game.entities.contracts.IOwnable
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.decorations.StarknerTrailSprite
import com.megaman.maverick.game.entities.explosions.IceBombExplosion
import com.megaman.maverick.game.entities.explosions.MagmaExplosion
import com.megaman.maverick.game.entities.explosions.StarExplosion
import com.megaman.maverick.game.entities.invincible
import com.megaman.maverick.game.entities.state.mapObjectId
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.utils.misc.FacingUtils
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getCenter

class Starkner(services: MegaServices) : AbstractEnemy(services, size = Size.SMALL, dmgDuration = DMG_DUR),
    IAnimatedEntity, IFaceable, IDirectional {

    companion object {
        const val TAG = "Starkner"
        private val ALIVE = ObjectSet<Int>()
        private const val CULL_TIME = 2f
        private const val DMG_DUR = 0.25f
        private const val ROTS_PER_SEC = 4
        private const val MAX_TARGET_TIME = 2f
        private const val TRAIL_SPRITE_DELAY = 0.1f
        private val STATE_DURS = objectMapOf(
            StarknerState.SLEEP pairTo 0.5f,
            StarknerState.BLUE pairTo 1.5f,
            StarknerState.YELLOW pairTo 1f,
            StarknerState.RED pairTo 0.75f,
            StarknerState.BLACKHOLE pairTo 2f
        )
        private val STATE_SPEEDS = orderedMapOf(
            StarknerState.BLUE pairTo 5f,
            StarknerState.YELLOW pairTo 7.5f,
            StarknerState.RED pairTo 10f,
        )
        private val SIZES = objectMapOf(
            StarknerState.SLEEP pairTo 0.75f,
            StarknerState.BLUE pairTo 0.75f,
            StarknerState.YELLOW pairTo 0.75f,
            StarknerState.RED pairTo 0.75f,
            StarknerState.BLACKHOLE pairTo 3f
        )
        private const val BLACKHOLE_FADE_DUR = 0.2f
        private val animDefs = orderedMapOf(
            "sleep" pairTo AnimationDef(),
            "blue" pairTo AnimationDef(),
            "yellow" pairTo AnimationDef(2, 1, 0.1f, true),
            "red" pairTo AnimationDef(3, 1, 0.05f, true),
            "blackhole" pairTo AnimationDef(2, 1, 0.1f, true),
            "blackhole_appear" pairTo AnimationDef(2, 1, 0.1f, false),
            "blackhole_disappear" pairTo AnimationDef(2, 1, 0.1f, false)
        )
        private val regions = ObjectMap<String, TextureRegion>()
        private val STATE_KEYS = StarknerState.entries.map { it.name.lowercase() }.toTypedArray()
    }

    enum class StarknerState { SLEEP, BLUE, YELLOW, RED, BLACKHOLE }

    override val invincible: Boolean
        get() = state == StarknerState.BLACKHOLE || super.invincible
    override var direction: Direction
        get() = body.direction
        set(value) {
            body.direction = value
        }
    override lateinit var facing: Facing

    private lateinit var state: StarknerState
    private val stateTimer = Timer()

    private val targetTimer = Timer(MAX_TARGET_TIME)
    private val target = Vector2()
    private var moving = false

    private val trailSpriteTimer = Timer(TRAIL_SPRITE_DELAY)

    private var rawRotation = 0f

    private var holdsAliveId = false

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.ENEMIES_1.source)
            animDefs.keys().forEach { key -> regions.put(key, atlas.findRegion("$TAG/$key")) }
        }
        super.init()
        addComponent(defineAnimationsComponent())
    }

    override fun canSpawn(spawnProps: Properties): Boolean {
        if (!super.canSpawn(spawnProps)) return false

        val id = spawnProps.get(ConstKeys.ID, Int::class)!!
        return !ALIVE.contains(id)
    }

    override fun onSpawn(spawnProps: Properties) {
        spawnProps.put(ConstKeys.CULL_TIME, CULL_TIME)
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        val state = spawnProps.get(ConstKeys.STATE)
        this.state = when (state) {
            is StarknerState -> state
            is String -> StarknerState.valueOf(state.uppercase())
            else -> StarknerState.SLEEP
        }
        // If not the first star that is spawned, then reset the damage timer so that the "new" star cannot instantly
        // be destroyed when spawned
        if (this.state != StarknerState.SLEEP) damageTimer.reset() else damageTimer.setToEnd()

        val duration = STATE_DURS[this.state]
        if (duration != null) stateTimer.resetDuration(duration) else stateTimer.setToEnd()

        val size = SIZES[this.state]
        body.setSize(size * ConstVals.PPM)

        val center = when {
            spawnProps.containsKey(ConstKeys.BOUNDS) ->
                spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getCenter()
            else -> spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
        }
        body.setCenter(center)
        target.set(center)

        targetTimer.reset()
        moving = false

        trailSpriteTimer.setToEnd()

        FacingUtils.setFacingOf(this)

        ALIVE.add(mapObjectId!!)
        holdsAliveId = true
        GameLogger.debug(TAG, "onSpawn(): added mapObjectId=$mapObjectId to ALIVE: $ALIVE")

        rawRotation = 0f
    }

    override fun onDestroyQueued() {
        releaseAliveId()
        super<AbstractEnemy>.onDestroyQueued()
    }

    override fun onDestroy() {
        releaseAliveId()
        super.onDestroy()
    }

    private fun releaseAliveId() {
        if (!holdsAliveId) return
        ALIVE.remove(mapObjectId!!)
        holdsAliveId = false
        GameLogger.debug(TAG, "releaseAliveId(): removed mapObjectId=$mapObjectId from ALIVE: $ALIVE")
    }

    override fun canBeDamagedBy(damager: IDamagerEntity): Boolean {
        val result = when {
            !super.canBeDamagedBy(damager) -> false
            damager is IOwnable<*> -> {
                val owner = damager.owner
                owner !is AbstractEnemy
            }
            else -> true
        }
        GameLogger.debug(TAG, "canBeDamagedBy(): damager=$damager, result=$result")
        return result
    }

    override fun collectDeathEffects(out: ObjectSet<EnemyDeathEffect>) {
        if (state == StarknerState.BLACKHOLE) super.collectDeathEffects(out)
    }

    override fun onHealthDepleted() {
        GameLogger.debug(TAG, "onHealthDepleted")
        super.onHealthDepleted()

        when (state) {
            StarknerState.SLEEP, StarknerState.BLUE -> {
                val yellowStar = MegaEntityFactory.fetch(Starkner::class)!!
                yellowStar.spawn(
                    props(
                        ConstKeys.ID pairTo mapObjectId!!,
                        ConstKeys.POSITION pairTo body.getCenter(),
                        ConstKeys.STATE pairTo StarknerState.YELLOW
                    )
                )

                val blueExplosion = MegaEntityFactory.fetch(IceBombExplosion::class)!!
                blueExplosion.spawn(
                    props(
                        ConstKeys.OWNER pairTo this,
                        ConstKeys.ACTIVE pairTo false,
                        ConstKeys.POSITION pairTo body.getCenter(),
                    )
                )
            }
            StarknerState.YELLOW -> {
                val redStar = MegaEntityFactory.fetch(Starkner::class)!!
                redStar.spawn(
                    props(
                        ConstKeys.ID pairTo mapObjectId!!,
                        ConstKeys.STATE pairTo StarknerState.RED,
                        ConstKeys.POSITION pairTo body.getCenter()
                    )
                )

                val yellowExplosion = MegaEntityFactory.fetch(StarExplosion::class)!!
                yellowExplosion.spawn(
                    props(
                        ConstKeys.OWNER pairTo this,
                        ConstKeys.ACTIVE pairTo false,
                        ConstKeys.POSITION pairTo body.getCenter()
                    )
                )
            }
            StarknerState.RED -> {
                val blackhole = MegaEntityFactory.fetch(Starkner::class)!!
                blackhole.spawn(
                    props(
                        ConstKeys.ID pairTo mapObjectId!!,
                        ConstKeys.POSITION pairTo body.getCenter(),
                        ConstKeys.STATE pairTo StarknerState.BLACKHOLE
                    )
                )

                val redExplosion = MegaEntityFactory.fetch(MagmaExplosion::class)!!
                redExplosion.spawn(
                    props(
                        ConstKeys.OWNER pairTo this,
                        ConstKeys.ACTIVE pairTo false,
                        ConstKeys.POSITION pairTo body.getCenter()
                    )
                )
            }
            StarknerState.BLACKHOLE -> {}
        }
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add update@{ delta ->
            direction = targetPlayer.direction

            if (services.gameCamera.rotating) {
                body.physics.velocity.setZero()
                return@update
            }

            when (state) {
                StarknerState.SLEEP -> {
                    stateTimer.update(delta)
                    if (stateTimer.isFinished()) {
                        GameLogger.debug(TAG, "update(): state timer finished, go to blue state")
                        state = StarknerState.BLUE
                    }
                }
                StarknerState.BLUE, StarknerState.YELLOW, StarknerState.RED -> {
                    if (!targetPlayer.existenceState.liveAfterUpdate) moving = false

                    if (moving) {
                        val speed = STATE_SPEEDS[state]
                        val trajectory = GameObjectPools.fetch(Vector2::class)
                            .set(target)
                            .sub(body.getCenter())
                            .nor()
                            .scl(speed * ConstVals.PPM)
                        body.physics.velocity.set(trajectory)

                        trailSpriteTimer.update(delta)
                        if (trailSpriteTimer.isFinished()) {
                            val trailSprite = MegaEntityFactory.fetch(StarknerTrailSprite::class)!!
                            trailSprite.spawn(
                                props(
                                    ConstKeys.STATE pairTo state,
                                    ConstKeys.POSITION pairTo body.getCenter(),
                                    ConstKeys.ROTATION pairTo sprites[TAG].rotation
                                )
                            )
                            trailSpriteTimer.reset()
                        }

                        targetTimer.update(delta)

                        if (targetTimer.isFinished() || body.getCenter().epsilonEquals(target, 0.25f * ConstVals.PPM)) {
                            GameLogger.debug(TAG, "update(): reached target=$target")
                            moving = false
                            stateTimer.reset()
                            targetTimer.reset()
                        }

                        return@update
                    }

                    body.physics.velocity.setZero()

                    stateTimer.update(delta)
                    if (targetPlayer.existenceState.liveAfterUpdate && stateTimer.isFinished()) {
                        moving = true
                        targetTimer.reset()
                        target.set(targetPlayer.body.getCenter())
                        GameLogger.debug(TAG, "update(): state timer finished, set moving to target=$target")
                    }

                    trailSpriteTimer.setToEnd()

                    FacingUtils.setFacingOf(this)
                }
                StarknerState.BLACKHOLE -> {
                    stateTimer.update(delta)
                    if (stateTimer.isFinished()) destroy()

                    if (!services.audio.isSoundPlaying(SoundAsset.BLACKHOLE_SOUND))
                        services.audio.playSound(SoundAsset.BLACKHOLE_SOUND, false)
                }
            }
        }
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        body.drawingColor = Color.GRAY

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        gdxArrayOf(FixtureType.DAMAGER, FixtureType.DAMAGEABLE).forEach { type ->
            val fixture = Fixture(body, type, GameCircle())
            body.addFixture(fixture)
            debugShapes.add { fixture }
        }

        body.preProcess.put(ConstKeys.DEFAULT) {
            val radius = body.getWidth() / 2f
            body.forEachFixture { fixture -> ((fixture as Fixture).rawShape as GameCircle).setRadius(radius) }
        }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    override fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(TAG, GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 5)))
        .preProcess { delta, sprite ->
            val size = when (state) {
                StarknerState.BLACKHOLE -> 5f
                else -> 2.5f
            }
            sprite.setSize(size * ConstVals.PPM)

            sprite.setCenter(body.getCenter())

            sprite.setOriginCenter()
            if (!services.clock.paused) when {
                moving && targetPlayer.existenceState.liveAfterUpdate -> rawRotation += ROTS_PER_SEC * 360f * delta * -facing.value
                else -> rawRotation = direction.rotation
            }
            sprite.rotation = (rawRotation / 90f).toInt() * 90f

            sprite.setFlip(isFacing(Facing.RIGHT), false)

            sprite.hidden = damageBlink
        }
        .build()

    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .key(TAG)
        .animator(
            AnimatorBuilder()
                .setKeySupplier key@{
                    if (state == StarknerState.BLACKHOLE) {
                        val time = stateTimer.time
                        if (time < BLACKHOLE_FADE_DUR) return@key "blackhole_appear"
                        if (time > STATE_DURS[state] - BLACKHOLE_FADE_DUR) return@key "blackhole_disappear"
                    }
                    return@key STATE_KEYS[state.ordinal]
                }
                .applyToAnimations { animations ->
                    animDefs.forEach { entry ->
                        val key = entry.key
                        val (rows, columns, durations, loop) = entry.value
                        animations.put(key, Animation(regions[key], rows, columns, durations, loop))
                    }
                }
                .build()
        )
        .build()
}
