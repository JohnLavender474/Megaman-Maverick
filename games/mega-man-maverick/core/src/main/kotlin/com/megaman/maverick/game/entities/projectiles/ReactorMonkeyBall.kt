package com.megaman.maverick.game.entities.projectiles

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.animations.IAnimation
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.ProcessState
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.damage.IDamageableEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.GameEntity
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.entities.contracts.IBodyEntity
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
import com.megaman.maverick.game.entities.contracts.AbstractBoss
import com.megaman.maverick.game.entities.contracts.AbstractProjectile
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.world.body.*
import kotlin.math.abs
import kotlin.math.sqrt

class ReactorMonkeyBall(services: MegaServices) : AbstractProjectile(services) {

    companion object {
        const val TAG = "ReactorMonkeyBall"
        private const val GRAVITY = -22.5f
        private const val MAX_BOUNCES = 3
        private const val BOUNCE_STRIPS = 3
        private const val SKIP_SPIKE_TIME = 0.3f
        private const val SKIP_HOP_HEIGHT = 1.5f
        private const val SKIP_MIN_SPEED_X = 3f
        private const val SKIP_MAX_SPEED_X = 8f
        private const val BOUNCE_VEL_SCALAR = 0.75f
        private const val EXPLODE_CELLS = 8
        private const val EXPLODE_CELL_DUR = 0.05f
        private const val EXPLODE_DUR = EXPLODE_CELLS * EXPLODE_CELL_DUR
        private const val EXPLODE_DAMAGE_DUR = 7 * EXPLODE_CELL_DUR
        private val EXPLODE_DAMAGE_RADII = gdxArrayOf(1.9f, 2.1f, 2.3f, 2.65f, 2.9f, 2.95f, 3f)
        private const val BALL_SPRITE_SIZE = 4f
        private const val EXPLODE_SPRITE_SIZE = 6f
        private const val RETURN_TARGET_HEIGHT_RATIO = 0.7f
        private const val RETURN_MIN_SPEED = 8f
        private const val RETURN_SPEED_SCALAR = 1.25f
        private val INIT_IMPULSE = Vector2(0f, -3f * ConstVals.PPM)
        private const val BALL_CELLS = 4
        private const val CALM_EXPLODE_KEY = "explode"
        private const val MAD_EXPLODE_KEY = "mad/explode"
        private val ANIM_DURS = gdxArrayOf(0.125f, 0.1f, 0.075f, 0.05f)
        private val CALM_KEYS = Array<String>().apply { for (i in 0..BOUNCE_STRIPS) add(i.toString()) }
        private val MAD_KEYS = Array<String>().apply { for (i in 0..BOUNCE_STRIPS) add("mad/$i") }
        private val regions = ObjectMap<String, TextureRegion>()
    }

    override var owner: IGameEntity? = null

    var hidden = false
    var collide = false
    var returned = false
        private set

    private var thrown = false
    private var thrower: IGameEntity? = null
    private var exploding = false
    private var harmless = false
    private val explodeTimer = Timer(EXPLODE_DUR)
    private var bounces = 0
    private var maxBounces = MAX_BOUNCES
    private var enraged = false

    private var skipping = false
    private var skipHopStarted = false
    private val skipHopVelocity = Vector2()

    override fun init(vararg params: Any) {
        if (regions.isEmpty) {
            val calmAtlas = services.assets.getTextureAtlas(TextureAsset.PROJECTILES_1.source)
            val madAtlas = services.assets.getTextureAtlas(MaverickTextureAsset.REACTOR_MONKEY_2.source)
            for (i in 0..BOUNCE_STRIPS) {
                regions.put(CALM_KEYS[i], calmAtlas.findRegion("$TAG/${CALM_KEYS[i]}"))
                regions.put(MAD_KEYS[i], madAtlas.findRegion("$TAG/${MAD_KEYS[i]}"))
            }
            regions.put(CALM_EXPLODE_KEY, calmAtlas.findRegion("$TAG/$CALM_EXPLODE_KEY"))
            regions.put(MAD_EXPLODE_KEY, madAtlas.findRegion("$TAG/$MAD_EXPLODE_KEY"))
        }
        super.init()
        addComponent(defineAnimationsComponent())
        addComponent(defineUpdatablesComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        super.onSpawn(spawnProps)

        owner = spawnProps.get(ConstKeys.OWNER, GameEntity::class)
        collide = spawnProps.getOrDefault(ConstKeys.COLLIDE, false, Boolean::class)
        enraged = spawnProps.getOrDefault(ConstKeys.RED, false, Boolean::class)

        val spawn = spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
        body.setCenter(spawn)
        body.physics.gravityOn = true
        body.physics.velocity.set(INIT_IMPULSE)

        exploding = false
        harmless = false
        explodeTimer.reset()
        hidden = false
        thrown = false
        returned = false
        thrower = null
        bounces = 0
        maxBounces = MAX_BOUNCES
        skipping = false
        skipHopStarted = false
        skipHopVelocity.setZero()
    }

    override fun onDestroy() {
        super.onDestroy()
        exploding = false
        harmless = false
        returned = false
        thrower = null
    }

    override fun canDamage(damageable: IDamageableEntity) =
        if (returned) damageable === thrower else damageable != owner

    override fun onDamageInflictedTo(damageable: IDamageableEntity) {
        super.onDamageInflictedTo(damageable)
        if (returned) explodeAndDie()
    }

    // TODO: no weapon knocks the ball back now (the charged shot did, too strong); a special weapon may call
    //  returnToThrower later (item 077, ticket #117)
    private fun canBeReturned() = thrown && collide && !exploding && !returned && owner is IBodyEntity

    private fun returnToThrower(shooter: IGameEntity) {
        val throwerBody = (owner as IBodyEntity).body
        thrower = owner
        owner = shooter
        returned = true
        skipping = false
        body.physics.gravityOn = false
        val center = body.getCenter()
        val target = GameObjectPools.fetch(Vector2::class).set(
            throwerBody.getCenter().x, throwerBody.getY() + throwerBody.getHeight() * RETURN_TARGET_HEIGHT_RATIO
        )
        val speed = maxOf(body.physics.velocity.len(), RETURN_MIN_SPEED * ConstVals.PPM) * RETURN_SPEED_SCALAR
        body.physics.velocity.set(target.x - center.x, target.y - center.y).nor().scl(speed)
        requestToPlaySound(SoundAsset.DINK_SOUND, false)
    }

    private fun endReturn() {
        owner = thrower
        thrower = null
        returned = false
        body.physics.gravityOn = true
    }

    fun lob(velocity: Vector2) {
        body.physics.velocity.set(velocity)
        release()
    }

    fun skip(floorTarget: Vector2, hopTargetX: Float, maxBounces: Int) {
        val ppm = ConstVals.PPM
        val gravity = GRAVITY * ppm
        val center = body.getCenter()
        val direction = if (floorTarget.x >= center.x) 1f else -1f
        val dx = floorTarget.x - center.x
        val dy = floorTarget.y + body.getHeight() / 2f - center.y
        val spikeTime = SKIP_SPIKE_TIME
        body.physics.velocity.set(dx / spikeTime, (dy - 0.5f * gravity * spikeTime * spikeTime) / spikeTime)

        val hopSpeedY = sqrt(2f * abs(gravity) * SKIP_HOP_HEIGHT * ppm)
        val hopTime = 2f * hopSpeedY / abs(gravity)
        val hopSpeedX = MathUtils.clamp(
            (hopTargetX - floorTarget.x) * direction / hopTime, SKIP_MIN_SPEED_X * ppm, SKIP_MAX_SPEED_X * ppm
        )
        skipHopVelocity.set(direction * hopSpeedX, hopSpeedY)
        this.maxBounces = maxBounces
        skipping = true
        skipHopStarted = false
        release()
    }

    private fun release() {
        body.physics.gravityOn = true
        hidden = false
        collide = true
        thrown = true
    }

    override fun explodeAndDie(vararg params: Any?) {
        if (exploding) return
        exploding = true
        hidden = false
        explodeTimer.reset()
        body.physics.gravityOn = false
        body.physics.velocity.setZero()
        requestToPlaySound(SoundAsset.EXPLOSION_2_SOUND, false)
    }

    fun explodeHarmless() {
        harmless = true
        explodeAndDie()
    }

    override fun onBossDefeated(boss: AbstractBoss) = explodeHarmless()

    private fun isDamagerOn() = !exploding || (!harmless && explodeTimer.time < EXPLODE_DAMAGE_DUR)

    private fun damagerRadius(ballRadius: Float): Float {
        if (!exploding) return ballRadius
        val cell = (explodeTimer.time / EXPLODE_CELL_DUR).toInt().coerceIn(0, EXPLODE_DAMAGE_RADII.size - 1)
        return EXPLODE_DAMAGE_RADII[cell] * ConstVals.PPM
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        if (exploding) {
            explodeTimer.update(delta)
            if (explodeTimer.isFinished()) destroy()
        }
    })

    private fun bounce(direction: Direction, add: Boolean = true) {
        if (!collide) return

        if (returned) endReturn()

        if (add) bounces++

        when {
            bounces >= maxBounces -> explodeAndDie()
            else -> {
                when (direction) {
                    Direction.UP -> {
                        if (skipping) skipHop()
                        else body.physics.velocity.y = abs(body.physics.velocity.y) * BOUNCE_VEL_SCALAR
                    }

                    Direction.DOWN -> body.physics.velocity.y = -abs(body.physics.velocity.y) * BOUNCE_VEL_SCALAR
                    Direction.LEFT -> body.physics.velocity.x = -abs(body.physics.velocity.x) * BOUNCE_VEL_SCALAR
                    Direction.RIGHT -> body.physics.velocity.x = abs(body.physics.velocity.x) * BOUNCE_VEL_SCALAR
                }
                requestToPlaySound(MaverickSoundAsset.BLOOPITY_SOUND, false)
            }
        }
    }

    private fun skipHop() {
        if (!skipHopStarted) {
            body.physics.velocity.x = skipHopVelocity.x
            skipHopStarted = true
        }
        body.physics.velocity.y = skipHopVelocity.y
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(3.5f * ConstVals.PPM)
        body.physics.gravity.y = GRAVITY * ConstVals.PPM
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        val headFixture =
            Fixture(body, FixtureType.HEAD, GameRectangle().setSize(0.25f * ConstVals.PPM, 0.1f * ConstVals.PPM))
        headFixture.offsetFromBodyAttachment.y = body.getHeight() / 2f
        headFixture.setReceiver(Receivers.HIT_BY_BLOCK, ProcessState.BEGIN) { _, _ -> bounce(Direction.DOWN) }
        body.addFixture(headFixture)
        debugShapes.add { headFixture }

        val feetFixture =
            Fixture(body, FixtureType.FEET, GameRectangle().setSize(0.25f * ConstVals.PPM, 0.1f * ConstVals.PPM))
        feetFixture.offsetFromBodyAttachment.y = -body.getHeight() / 2f
        feetFixture.setReceiver(Receivers.HIT_BY_BLOCK, ProcessState.BEGIN) { _, _ -> bounce(Direction.UP) }
        body.addFixture(feetFixture)
        debugShapes.add { feetFixture }

        val leftFixture =
            Fixture(body, FixtureType.SIDE, GameRectangle().setSize(0.1f * ConstVals.PPM, 1.5f * ConstVals.PPM))
        leftFixture.offsetFromBodyAttachment.x = -body.getWidth() / 2f
        leftFixture.putProperty(ConstKeys.SIDE, ConstKeys.LEFT)
        leftFixture.setReceiver(Receivers.HIT_BY_BLOCK, ProcessState.BEGIN) { _, _ -> bounce(Direction.RIGHT) }
        body.addFixture(leftFixture)
        debugShapes.add { leftFixture }

        val rightFixture =
            Fixture(body, FixtureType.SIDE, GameRectangle().setSize(0.1f * ConstVals.PPM, 1.5f * ConstVals.PPM))
        rightFixture.offsetFromBodyAttachment.x = body.getWidth() / 2f
        rightFixture.setReceiver(Receivers.HIT_BY_BLOCK, ProcessState.BEGIN) { _, _ -> bounce(Direction.LEFT) }
        rightFixture.putProperty(ConstKeys.SIDE, ConstKeys.RIGHT)
        body.addFixture(rightFixture)
        debugShapes.add { rightFixture }
        debugShapes.add { (body.fixtures[FixtureType.DAMAGER].first() as Fixture).takeIf { it.isActive() } }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        val circle = GameCircle().setRadius(body.getWidth() / 2f)

        body.preProcess.put(ConstKeys.DAMAGER) {
            val damager = body.fixtures[FixtureType.DAMAGER].first() as Fixture
            damager.setActive(isDamagerOn())
            (damager.rawShape as GameCircle).setRadius(damagerRadius(body.getWidth() / 2f))
        }

        return BodyComponentCreator.create(
            this, body, BodyFixtureDef.of(
                FixtureType.SHIELD pairTo circle.copy(),
                FixtureType.DAMAGER pairTo circle.copy(),
                FixtureType.PROJECTILE pairTo circle.copy(),
                FixtureType.WATER_LISTENER pairTo circle.copy()
            )
        )
    }

    override fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 5))
        sprite.setSize(BALL_SPRITE_SIZE * ConstVals.PPM)
        val component = SpritesComponent(sprite)
        component.putPreProcess { _, _ ->
            sprite.hidden = hidden
            sprite.setSize((if (exploding) EXPLODE_SPRITE_SIZE else BALL_SPRITE_SIZE) * ConstVals.PPM)
            sprite.setCenter(body.getCenter())
        }
        return component
    }

    private fun defineAnimationsComponent(): AnimationsComponent {
        val keySupplier: (String?) -> String? = {
            val index = bounces.coerceIn(0, BOUNCE_STRIPS)
            when {
                exploding -> if (enraged) MAD_EXPLODE_KEY else CALM_EXPLODE_KEY
                enraged -> MAD_KEYS[index]
                else -> CALM_KEYS[index]
            }
        }

        val animations = ObjectMap<String, IAnimation>()
        for (i in 0..BOUNCE_STRIPS) {
            for (key in gdxArrayOf(CALM_KEYS[i], MAD_KEYS[i])) {
                animations.put(key, Animation(regions[key]!!, BALL_CELLS, 1, ANIM_DURS[i], true))
            }
        }
        for (key in gdxArrayOf(CALM_EXPLODE_KEY, MAD_EXPLODE_KEY)) {
            animations.put(key, Animation(regions[key]!!, EXPLODE_CELLS, 1, EXPLODE_CELL_DUR, false))
        }

        val animator = Animator(keySupplier, animations)
        return AnimationsComponent(this, animator)
    }
}
