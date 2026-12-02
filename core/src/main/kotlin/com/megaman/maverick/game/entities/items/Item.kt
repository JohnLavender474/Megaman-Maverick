package com.megaman.maverick.game.entities.items

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.animations.IAnimation
import com.maverick.game.engine.audio.AudioComponent
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.set
import com.maverick.game.engine.common.extensions.setToDirection
import com.maverick.game.engine.common.interfaces.IDirectional
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.TimeMarkedRunnable
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setPosition
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.contracts.IAudioEntity
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.players.IPlayer
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.contracts.IKeyedDarkness
import com.megaman.maverick.game.entities.contracts.ILightSource
import com.megaman.maverick.game.entities.contracts.IScalableGravityEntity
import com.megaman.maverick.game.entities.contracts.ItemEntity
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.special.CartV2
import com.megaman.maverick.game.entities.state.TagsComponent
import com.megaman.maverick.game.entities.utils.getGameCameraCullingLogic
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.utils.extensions.getPositionPoint
import com.megaman.maverick.game.utils.misc.DirectionPositionMapper
import com.megaman.maverick.game.utils.misc.LightSourceUtils
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.Receivers
import com.megaman.maverick.game.world.body.addBlockFilter
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getEntity
import com.megaman.maverick.game.world.body.isSensing
import com.megaman.maverick.game.world.body.isSensingAny
import com.megaman.maverick.game.world.body.setReceiver
import com.megaman.maverick.game.world.body.getCenter as getBodyCenter
import com.megaman.maverick.game.world.body.getPositionPoint as getBodyPositionPoint

class Item(services: MegaServices, val def: ItemDef) : MegaGameEntity(services), ItemEntity, IBodyEntity,
    ISpritesEntity, IAnimatedEntity, IAudioEntity, ILightSource, IScalableGravityEntity, ICullableEntity, IDirectional {

    companion object {
        const val TAG = "Item"

        private const val GRAVITY = 37.5f
        private const val GROUND_GRAV = 1.5f
        private const val LOW_GRAVITY = 15.0f
        private const val WATER_GRAVITY = 15.0f

        private const val VEL_CLAMP = 12f
        private const val LOW_GRAVITY_VEL_CLAMP = 2.5f
        private const val WATER_VEL_CLAMP = 2.5f

        private const val SAND_GRAVITY = -15.0f
        private const val MIN_SAND_VEL_Y = -4f

        private const val BLINK_DUR = 0.01f

        private const val LARGE_KEY = "large"
        private const val SMALL_KEY = "small"
    }

    override var direction: Direction
        get() = body.direction
        set(value) {
            body.direction = value
        }
    override var gravityScalar = 1f

    override val lightSourceKeys = ObjectSet<Int>()
    override val lightSourceCenter: Vector2
        get() = body.getBodyCenter()
    override var lightSourceRadius = def.light?.radius ?: 0
    override var lightSourceRadiance = def.light?.radiance ?: 0f

    var large = true
        private set
    var value: Any? = null
        private set

    private var gravity = GRAVITY
    private var velClamp = VEL_CLAMP
    private var playerContact = true
    private var sticksToBlock = true

    private var timedCull = false
    private var warning = false
    private var blink = false
    private val blinkTimer = Timer(BLINK_DUR)
    private val cullTimer = when (val cullTimer = def.cullTimer) {
        is ItemCullTimer.Blinking -> Timer(cullTimer.seconds)
        else -> Timer()
    }

    private val cullOnOutOfBounds = getGameCameraCullingLogic(this)

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init(): def=$def")
        super.init()
        addComponent(AudioComponent())
        addComponent(CullablesComponent())
        addComponent(defineBodyComponent())
        addComponent(defineUpdatablesComponent())
        addComponent(defineSpritesComponent())
        addComponent(defineAnimationsComponent())
        val cullTimerDef = def.cullTimer
        if (cullTimerDef is ItemCullTimer.Blinking)
            cullTimer.addRunnable(TimeMarkedRunnable(cullTimerDef.blinkAfter) { warning = true })
    }

    override fun defineTagsComponent() = TagsComponent(def.name)

    override fun canSpawn(spawnProps: Properties): Boolean {
        if (!super.canSpawn(spawnProps)) return false
        val canSpawn = def.canSpawn
        return canSpawn == null || canSpawn.invoke(services, spawnProps)
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): def=$def, spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        sticksToBlock = true
        large =def.small == null || spawnProps.getOrDefault(ConstKeys.LARGE, true, Boolean::class)
        val form = if (large) def.large else def.small!!
        body.setSize(form.bodyWidth * ConstVals.PPM, form.bodyHeight * ConstVals.PPM)
        value = spawnProps.get(ConstKeys.VALUE)

        putProperty(ConstKeys.ENTITY_KILLED_BY_DEATH_FIXTURE, false)

        direction = Direction.valueOf(
            spawnProps.getOrDefault(ConstKeys.DIRECTION, services.gravity.direction.name, String::class).uppercase()
        )

        val centered = def.anchor == ItemAnchor.CENTER ||
            spawnProps.getOrDefault("${ConstKeys.CENTER}_${ConstKeys.POSITION}", false, Boolean::class)
        if (centered) {
            val spawn = when {
                spawnProps.containsKey(ConstKeys.BOUNDS) ->
                    spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getCenter()
                else -> spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
            }
            body.setCenter(spawn)
        } else {
            val position = DirectionPositionMapper.getInvertedPosition(direction)
            val spawn = when {
                spawnProps.containsKey(ConstKeys.BOUNDS) ->
                    spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getPositionPoint(position)
                else -> spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
            }
            body.positionOnPoint(spawn, position)
        }

        val cullOutOfBounds =
            def.cullsOutOfCamera && spawnProps.getOrDefault(ConstKeys.CULL_OUT_OF_BOUNDS, true, Boolean::class)
        when {
            cullOutOfBounds -> {
                cullOnOutOfBounds.reset()
                putCullable(ConstKeys.CULL_OUT_OF_BOUNDS, cullOnOutOfBounds)
            }
            else -> removeCullable(ConstKeys.CULL_OUT_OF_BOUNDS)
        }

        gravity = when (val itemGravity = def.gravity) {
            is ItemGravity.Fixed -> itemGravity.gravity
            is ItemGravity.Default -> spawnProps.getOrDefault(ConstKeys.GRAVITY, itemGravity.gravity, Float::class)
            ItemGravity.World -> spawnProps.getOrDefault(
                ConstKeys.GRAVITY,
                if (services.levelState.currentLevel!!.hasLowGravity) LOW_GRAVITY else GRAVITY,
                Float::class
            )
        }
        velClamp = spawnProps.getOrDefault(ConstKeys.CLAMP, VEL_CLAMP, Float::class)
        gravityScalar = spawnProps.getOrDefault("${ConstKeys.GRAVITY}_${ConstKeys.SCALAR}", 1f, Float::class)

        val impulse = spawnProps.get(ConstKeys.IMPULSE, Vector2::class)
        if (impulse != null) body.physics.velocity.set(impulse)

        playerContact = spawnProps.getOrDefault("${ConstKeys.PLAYER}_${ConstKeys.CONTACT}", true, Boolean::class)

        timedCull = when (def.cullTimer) {
            is ItemCullTimer.Blinking -> spawnProps.getOrDefault(ConstKeys.TIMED, true, Boolean::class)
            ItemCullTimer.FromSpawnProps -> spawnProps.containsKey(ConstKeys.CULL_TIME)
            null -> false
        }
        if (def.cullTimer == ItemCullTimer.FromSpawnProps && timedCull)
            cullTimer.resetDuration(spawnProps.get(ConstKeys.CULL_TIME, Float::class)!!)
        cullTimer.reset()
        warning = false
        blink = false
        blinkTimer.setToEnd()

        if (def.light?.keys is ItemLightKeys.FromSpawnProps)
            LightSourceUtils.loadLightSourceKeysFromProps(this, spawnProps)
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy(): def=$def")
        super.onDestroy()
        lightSourceKeys.clear()
    }

    override fun contactWithPlayer(player: IPlayer) {
        GameLogger.debug(TAG, "contactWithPlayer(): def=$def, player=$player")
        if (!playerContact) return
        destroy()
        def.onPlayerContact(this, player)
    }

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.DYNAMIC)
        body.drawingColor = Color.GRAY

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        val bodyFixture = Fixture(body, FixtureType.BODY, GameRectangle())
        body.addFixture(bodyFixture)

        val itemFixture = Fixture(body, FixtureType.ITEM, GameRectangle())
        body.addFixture(itemFixture)
        itemFixture.drawingColor = Color.PURPLE
        debugShapes.add { itemFixture }

        val waterListenerFixture = Fixture(body, FixtureType.WATER_LISTENER, GameRectangle())
        waterListenerFixture.setReceiver(Receivers.HIT_BY_WATER) {
            body.physics.velocity.setZero()
            gravity = WATER_GRAVITY
            velClamp = WATER_VEL_CLAMP
        }
        body.addFixture(waterListenerFixture)

        val feetFixture =
            Fixture(body, FixtureType.FEET, GameRectangle().setSize(0.5f * ConstVals.PPM, 0.1f * ConstVals.PPM))
        body.addFixture(feetFixture)
        feetFixture.drawingColor = Color.GREEN
        debugShapes.add { feetFixture }
        feetFixture.setReceiver(Receivers.STICK_TO_BLOCK) { _, blockFixture ->
            sticksToBlock && !isBelowCartTop(blockFixture.getEntity())
        }

        body.addBlockFilter { block, _ -> isBelowCartTop(block) }

        val passesThrough = def.passesThrough
        if (passesThrough != null) {
            body.addBlockFilter { block, _ -> passesThrough(block) }
            feetFixture.setReceiver(Receivers.FILTER) { fixture -> !passesThrough(fixture.getEntity()) }
        }

        if (def.sinksInSand) body.putProperty("${ConstKeys.TAKE_FRICTION}_${ConstKeys.SAND}", false)

        body.preProcess.put(ConstKeys.DEFAULT) {
            body.physics.gravity
                .setToDirection(direction.getOpposite())
                .scl(if (body.isSensing(BodySense.FEET_ON_GROUND)) GROUND_GRAV else gravity)
                .scl(gravityScalar * ConstVals.PPM.toFloat())

            if (services.levelState.currentLevel!!.hasLowGravity) velClamp = LOW_GRAVITY_VEL_CLAMP
            body.physics.velocityClamp.set(velClamp * ConstVals.PPM)

            if (body.isSensing(BodySense.FEET_ON_SAND)) whenFeetOnSand()
            if (!body.isSensingAny(BodySense.FEET_ON_GROUND, BodySense.FEET_ON_SAND)) body.physics.gravityOn = true

            (bodyFixture.rawShape as GameRectangle).set(body)
            (itemFixture.rawShape as GameRectangle).set(body)
            (waterListenerFixture.rawShape as GameRectangle).set(body)

            feetFixture.offsetFromBodyAttachment.y = -body.getHeight() / 2f
            sticksToBlock = !body.isSensing(BodySense.FEET_ON_SAND)
        }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    private fun whenFeetOnSand() {
        if (def.sinksInSand) {
            body.physics.gravity.y = SAND_GRAVITY * ConstVals.PPM
            if (body.physics.velocity.y < MIN_SAND_VEL_Y * ConstVals.PPM)
                body.physics.velocity.y = MIN_SAND_VEL_Y * ConstVals.PPM
        } else {
            body.physics.gravityOn = false
            body.physics.velocity.setZero()
        }
    }

    private fun isBelowCartTop(block: IGameEntity) =
        block is CartV2 && body.getY() < block.body.getY() + block.body.getHeight() / 2f

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        if (def.followsWorldGravity) direction = services.gravity.direction
        updateLight()
        if (timedCull) {
            if (warning) {
                blinkTimer.update(delta)
                if (blinkTimer.isFinished()) {
                    blinkTimer.reset()
                    blink = !blink
                }
            }
            cullTimer.update(delta)
            if (cullTimer.isFinished()) destroy()
        }
    })

    private fun updateLight() {
        val light = def.light ?: return
        when (val keys = light.keys) {
            ItemLightKeys.FromDarknesses -> {
                val darknesses = MegaGameEntities.getOfTag(IKeyedDarkness.TAG)
                if (darknesses.isEmpty) return
                lightSourceKeys.clear()
                darknesses.forEach { darkness -> lightSourceKeys.add((darkness as IKeyedDarkness).key) }
                LightSourceUtils.sendLightSourceEvent(this)
            }
            is ItemLightKeys.FromSpawnProps -> if (keys.lightsWhen(services)) LightSourceUtils.sendLightSourceEvent(this)
        }
    }

    private fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, def.drawPriority))
        sprite.setSize(def.spriteSize * ConstVals.PPM)
        val component = SpritesComponent(sprite)
        component.putPreProcess { _, _ ->
            when (def.anchor) {
                ItemAnchor.CENTER -> sprite.setCenter(body.getBodyCenter())
                ItemAnchor.BOTTOM -> {
                    sprite.setOriginCenter()
                    sprite.rotation = direction.rotation
                    val position = DirectionPositionMapper.getInvertedPosition(direction)
                    sprite.setPosition(body.getBodyPositionPoint(position), position)
                }
            }
            sprite.hidden = blink
        }
        return component
    }

    private fun defineAnimationsComponent(): AnimationsComponent {
        val atlas = services.assets.getTextureAtlas(def.atlas.source)
        fun animation(form: ItemForm): IAnimation {
            val region = atlas.findRegion(form.region)
                ?: throw IllegalStateException("No region \"${form.region}\" in ${def.atlas.source} for $def")
            val (rows, columns, durations, loop) = form.animation
            return Animation(region, rows, columns, durations, loop)
        }

        val small = def.small ?: return AnimationsComponent(this, Animator(animation(def.large)))
        val animations = ObjectMap<String, IAnimation>()
        animations.put(LARGE_KEY, animation(def.large))
        animations.put(SMALL_KEY, animation(small))
        return AnimationsComponent(this, Animator({ if (large) LARGE_KEY else SMALL_KEY }, animations))
    }

    override fun getType() = EntityType.ITEM
}
