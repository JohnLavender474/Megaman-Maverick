package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.OrderedMap
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.animations.IAnimator
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.interfaces.IFaceable
import com.maverick.game.engine.common.interfaces.UpdateFunction
import com.maverick.game.engine.common.objects.GamePair
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.shapes.toGameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.*
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.MaverickSoundAsset
import com.megaman.maverick.game.assets.MaverickTextureAsset
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.damage.dmgNeg
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.contracts.IFreezableEntity
import com.megaman.maverick.game.entities.contracts.overlapsGameCamera
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.hazards.SmallIceCube
import com.megaman.maverick.game.entities.utils.FreezableEntityHandler
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.OwnedArray
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.utils.extensions.toGameRectangle
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getPositionPoint
import java.util.*

class Popoheli(services: MegaServices) : AbstractEnemy(services, size = Size.SMALL), IFreezableEntity, IAnimatedEntity,
    IFaceable {

    companion object {
        const val TAG = "Popoheli"

        private const val SPEED = 10f

        private const val ATTACK_DELAY = 0.25f
        private const val ATTACK_DUR = 1f

        private const val FLAMES = 4
        private const val FLAME_PADDING = 0.5f

        private var heliRegion: TextureRegion? = null
        private var frozenRegion: TextureRegion? = null
        private var flameRegion: TextureRegion? = null
    }

    private enum class PopoheliState { WAITING, APPROACHING, ATTACKING, FLEEING, FROZEN }

    private class TriggerDef {
        val trigger = GameRectangle()
        val start = Vector2()
        val target = Vector2()
    }

    override lateinit var facing: Facing

    override var frozen: Boolean
        get() = freezeHandler.isFrozen()
        set(value) {
            freezeHandler.setFrozen(value)
        }

    private val freezeHandler = FreezableEntityHandler(
        this,
        onFrozen = { onFrozen() },
        onJustFinished = { stateBeforeFrozen?.let { state = it } }
    )

    private val attackDelayTimer = Timer(ATTACK_DELAY)
    private val attackTimer = Timer(ATTACK_DUR)
    private val attacking: Boolean
        get() = state == PopoheliState.ATTACKING && attackDelayTimer.isFinished()
    private val waiting: Boolean
        get() = state == PopoheliState.WAITING

    private lateinit var state: PopoheliState
    private var stateBeforeFrozen: PopoheliState? = null

    private lateinit var faceOnEnd: Facing

    private val target = Vector2()
    private val triggers = OwnedArray { TriggerDef() }

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (heliRegion == null || flameRegion == null) {
            heliRegion = services.assets.getTextureRegion(TextureAsset.ENEMIES_1.source, "${TAG}/fly")
            frozenRegion = services.assets.getTextureRegion(TextureAsset.ENEMIES_1.source, "${TAG}/frozen")
            flameRegion = services.assets.getTextureRegion(MaverickTextureAsset.HAZARDS_1.source, "Flame2")
        }
        super.init()
        addComponent(defineAnimationsComponent())
        damageOverrides.put(SmallIceCube::class, dmgNeg(15))
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        val spawn = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getCenter()
        body.setCenter(spawn)

        val triggerable = spawnProps.getOrDefault(ConstKeys.TRIGGERABLE, false, Boolean::class)
        when {
            triggerable -> {
                spawnProps.forEach { key, value ->
                    if (key.toString().startsWith(ConstKeys.TRIGGER) && value is RectangleMapObject) {
                        val def = triggers.add()
                        value.rectangle.toGameRectangle(def.trigger)
                        (value.properties.get(ConstKeys.START) as RectangleMapObject).rectangle.getCenter(def.start)
                        (value.properties.get(ConstKeys.TARGET) as RectangleMapObject).rectangle.getCenter(def.target)
                    }
                }
                facing = if (targetPlayer.body.getX() < body.getX()) Facing.LEFT else Facing.RIGHT
            }
            else -> {
                val center = targetPlayer.body.getCenter()

                var found = false
                var bestDst2 = 0f
                spawnProps.forEach { key, value ->
                    if (!key.toString().startsWith(ConstKeys.TARGET)) return@forEach
                    val candidate = (value as RectangleMapObject).rectangle.getCenter()
                    val dst2 = candidate.dst2(center)
                    if (!found || dst2 < bestDst2) {
                        found = true
                        bestDst2 = dst2
                        target.set(candidate)
                    }
                }
                if (!found) throw IllegalStateException("No target in spawn props")

                facing = if (target.x < body.getX()) Facing.LEFT else Facing.RIGHT
            }
        }

        state = if (triggerable) PopoheliState.WAITING else PopoheliState.APPROACHING

        faceOnEnd = if (spawnProps.containsKey("${ConstKeys.FACE}_${ConstKeys.ON}_${ConstKeys.END}")) {
            val value =
                spawnProps.get("${ConstKeys.FACE}_${ConstKeys.ON}_${ConstKeys.END}", String::class)!!.uppercase()
            Facing.valueOf(value)
        } else facing

        attackTimer.reset()
        attackDelayTimer.reset()

        frozen = false
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        triggers.clear()
        frozen = false
    }

    private fun onFrozen() {
        stateBeforeFrozen = state
        state = PopoheliState.FROZEN
        requestToPlaySound(SoundAsset.ICE_SHARD_1_SOUND, false)
        GameLogger.debug(TAG, "onFrozen(): stateBeforeFrozen=$stateBeforeFrozen")
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta ->
            freezeHandler.update(delta)

            when (state) {
                PopoheliState.WAITING -> {
                    body.physics.velocity.setZero()
                    triggers.forEach {
                        if (players.anyLive { player -> player.body.getBounds().overlaps(it.trigger) }) {
                            body.setCenter(it.start)
                            target.set(it.target)
                            state = PopoheliState.APPROACHING
                        }
                    }
                }
                PopoheliState.APPROACHING -> {
                    val trajectory = GameObjectPools.fetch(Vector2::class)
                        .set(target)
                        .sub(body.getCenter())
                        .nor()
                        .scl(SPEED * ConstVals.PPM)
                    body.physics.velocity.set(trajectory)

                    if (body.getCenter().epsilonEquals(target, 0.1f * ConstVals.PPM)) {
                        body.physics.velocity.setZero()
                        state = PopoheliState.ATTACKING
                        facing = faceOnEnd
                    }
                }
                PopoheliState.ATTACKING -> {
                    attackDelayTimer.update(delta)
                    if (!attackDelayTimer.isFinished()) return@add
                    if (attackDelayTimer.isJustFinished() && overlapsGameCamera())
                        requestToPlaySound(MaverickSoundAsset.ATOMIC_FIRE_SOUND, false)

                    attackTimer.update(delta)
                    if (attackTimer.isFinished()) state = PopoheliState.FLEEING
                }
                PopoheliState.FLEEING -> body.physics.velocity.y = SPEED * ConstVals.PPM
                PopoheliState.FROZEN -> body.physics.velocity.setZero()
            }
        }
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(ConstVals.PPM.toFloat())

        val debugShapes = Array<() -> IDrawableShape?>()

        val bodyFixture = Fixture(body, FixtureType.BODY, GameRectangle(body))
        body.addFixture(bodyFixture)
        debugShapes.add { bodyFixture }

        val damagerFixture1 = Fixture(body, FixtureType.DAMAGER, GameRectangle(body))
        body.addFixture(damagerFixture1)
        debugShapes.add { damagerFixture1 }

        val damagerFixture2 = Fixture(
            body, FixtureType.DAMAGER, GameRectangle().setSize(
                FLAMES * FLAME_PADDING * ConstVals.PPM, 0.2f * ConstVals.PPM
            )
        )
        body.addFixture(damagerFixture2)
        debugShapes.add { damagerFixture2 }

        val damageableFixture = Fixture(
            body, FixtureType.DAMAGEABLE, GameRectangle().setSize(
                0.25f * ConstVals.PPM, 0.5f * ConstVals.PPM
            )
        )
        body.addFixture(damageableFixture)
        debugShapes.add { damageableFixture }

        val shieldFixture = Fixture(
            body, FixtureType.SHIELD, GameRectangle().setSize(
                0.35f * ConstVals.PPM, 0.65f * ConstVals.PPM
            )
        )
        body.addFixture(shieldFixture)
        debugShapes.add { shieldFixture }

        body.preProcess.put(ConstKeys.DEFAULT) {
            body.physics.collisionOn = !waiting
            body.forEachFixture { it.setActive(!waiting) }
            if (waiting) return@put

            damagerFixture2.offsetFromBodyAttachment.set(
                FLAMES * FLAME_PADDING * facing.value * 0.75f * ConstVals.PPM, -0.75f * ConstVals.PPM
            )
            damagerFixture2.setActive(attacking)

            damageableFixture.offsetFromBodyAttachment.x = 0.5f * ConstVals.PPM * -facing.value
            shieldFixture.offsetFromBodyAttachment.x = 0.4f * ConstVals.PPM * facing.value
        }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    override fun defineSpritesComponent(): SpritesComponent {
        val sprites = OrderedMap<Any, GameSprite>()
        val updateFunctions = ObjectMap<Any, UpdateFunction<GameSprite>>()

        val heliSprite = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 0))
        heliSprite.setSize(2f * ConstVals.PPM)
        sprites.put("heli", heliSprite)
        updateFunctions.put("heli") { _, sprite ->
            sprite.setFlip(isFacing(Facing.RIGHT), false)
            sprite.setCenter(body.getCenter())
            sprite.hidden = waiting || damageBlink
        }

        for (i in 0 until FLAMES) {
            val flameSprite = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 1))
            flameSprite.setSize(ConstVals.PPM.toFloat())
            sprites.put("flame_$i", flameSprite)
            updateFunctions.put("flame_$i") { _, sprite ->
                sprite.hidden = !attacking
                sprite.setPosition(
                    body.getPositionPoint(Position.BOTTOM_CENTER).add(
                        i * FLAME_PADDING * ConstVals.PPM * facing.value, -0.5f * ConstVals.PPM
                    ), if (isFacing(Facing.LEFT)) Position.BOTTOM_RIGHT else Position.BOTTOM_LEFT
                )
            }
        }

        return SpritesComponent(sprites, updateFunctions)
    }

    private fun defineAnimationsComponent(): AnimationsComponent {
        val animators = Array<GamePair<() -> GameSprite, IAnimator>>()

        val heliAnimation = Animation(heliRegion!!, 1, 2, 0.1f, true)
        val frozenAnimation = Animation(frozenRegion!!)
        val keySupplier: (String?) -> String? = { if (state == PopoheliState.FROZEN) "frozen" else "heli" }
        val heliAnimator = Animator(
            keySupplier, objectMapOf(
                "heli" pairTo heliAnimation,
                "frozen" pairTo frozenAnimation
            )
        )
        animators.add({ sprites.get("heli") } pairTo heliAnimator)

        for (i in 0 until FLAMES) {
            val flameAnimation = Animation(flameRegion!!, 1, 3, 0.1f, true)
            val flameAnimator = Animator(flameAnimation)
            animators.add({ sprites.get("flame_$i") } pairTo flameAnimator)
        }

        return AnimationsComponent(animators)
    }
}
