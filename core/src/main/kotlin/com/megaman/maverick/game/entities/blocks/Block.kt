package com.megaman.maverick.game.entities.blocks

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.ProcessState
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.objects.GamePair
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.cullables.CullableOnEvent
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.entities.contracts.IDrawableShapesEntity
import com.maverick.game.engine.world.body.*
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.state.TagsComponent
import com.megaman.maverick.game.entities.state.hasTag
import com.megaman.maverick.game.entities.state.mapObjectId
import com.megaman.maverick.game.entities.state.tags
import com.megaman.maverick.game.entities.utils.getGameCameraCullingLogic
import com.megaman.maverick.game.entities.utils.getStandardBodyDoUpdatePredicate
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.world.body.*

open class Block(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ICullableEntity,
    IDrawableShapesEntity {

    companion object {
        const val TAG = "Block"
        const val STANDARD_FRICTION_X = 2.5f
        const val STANDARD_FRICTION_Y = 0f
        private val WHITESPACE = Regex("\\s+")
    }

    lateinit var blockFixture: Fixture
        private set

    var draw = true

    protected val debugShapeSuppliers = Array<() -> IDrawableShape?>()

    private val fixturesToRemove = ObjectSet<Fixture>()
    private var hasContactFilter = false

    private val cullOnOutOfBounds = getGameCameraCullingLogic(this)
    private var cullRoomName: String? = null
    private val cullRoomEvents = objectSetOf<Any>(EventType.END_ROOM_TRANS, EventType.SET_TO_ROOM_NO_TRANS)
    private val cullOnRoomChange = CullableOnEvent({ event ->
        cullRoomEvents.contains(event.key) &&
            event.getProperty(ConstKeys.ROOM, RectangleMapObject::class)?.name != cullRoomName
    }, cullRoomEvents)
    private val removeCullOnRoomChange: () -> Unit = {
        services.events.removeListener(cullOnRoomChange)
        runnablesOnDestroy.remove(ConstKeys.CULL_EVENTS)
    }

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        super.init()

        debugShapeSuppliers.add { if (draw) body.getBounds() else null }
        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapeSuppliers, debug = true))

        addComponent(CullablesComponent())
        addComponent(defineBodyComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        super.onSpawn(spawnProps)
        GameLogger.debug(
            TAG,
            "onSpawn(): mapObjectId=$mapObjectId, " +
                "blocks.size=${MegaGameEntities.getOfType(EntityType.BLOCK).size} " +
                "tags=$tags, " +
                "spawnProps=$spawnProps"
        )

        val cullOutOfBounds = spawnProps.getOrDefault(ConstKeys.CULL_OUT_OF_BOUNDS, true, Boolean::class)
        when {
            cullOutOfBounds -> {
                cullOnOutOfBounds.reset()
                putCullable(ConstKeys.CULL_OUT_OF_BOUNDS, cullOnOutOfBounds)
            }
            else -> removeCullable(ConstKeys.CULL_OUT_OF_BOUNDS)
        }

        val cullRoom = spawnProps.containsKey(ConstKeys.CULL_ROOM)
        when {
            cullRoom -> {
                cullRoomName = spawnProps.get(ConstKeys.CULL_ROOM, String::class)!!
                cullOnRoomChange.reset()
                services.events.addListener(cullOnRoomChange)
                runnablesOnDestroy.put(ConstKeys.CULL_EVENTS, removeCullOnRoomChange)
                putCullable(ConstKeys.CULL_ROOM, cullOnRoomChange)
            }
            else -> removeCullable(ConstKeys.CULL_ROOM)
        }

        bodyComponent.doUpdate = when {
            spawnProps.containsKey(ConstKeys.DO_UPDATE) -> spawnProps.get(ConstKeys.DO_UPDATE) as () -> Boolean
            else -> getStandardBodyDoUpdatePredicate(this, spawnProps)
        }

        body.physics.frictionToApply.x =
            spawnProps.getOrDefault(ConstKeys.FRICTION_X, STANDARD_FRICTION_X, Float::class)
        body.physics.frictionToApply.y =
            spawnProps.getOrDefault(ConstKeys.FRICTION_Y, STANDARD_FRICTION_Y, Float::class)

        val flipFriction = spawnProps.getOrDefault("${ConstKeys.FLIP}_${ConstKeys.FRICTION}", false, Boolean::class)
        if (flipFriction) {
            val temp = body.physics.frictionToApply.x
            body.physics.frictionToApply.x = body.physics.frictionToApply.y
            body.physics.frictionToApply.y = temp
        }

        body.physics.gravityOn = spawnProps.getOrDefault(ConstKeys.GRAVITY_ON, false, Boolean::class)

        val resistOn = spawnProps.getOrDefault(ConstKeys.RESIST_ON, true, Boolean::class)
        body.physics.applyFrictionX = resistOn
        body.physics.applyFrictionY = resistOn

        body.clearBodyLabels()
        if (spawnProps.containsKey(ConstKeys.BODY_LABELS)) {
            val labels = spawnProps.get(ConstKeys.BODY_LABELS)
            if (labels is String) {
                val labelStrings = labels.replace(WHITESPACE, "").split(",")
                labelStrings.forEach {
                    val bodyLabel = BodyLabel.valueOf(it.uppercase())
                    body.addBodyLabel(bodyLabel)
                }
            } else {
                labels as ObjectSet<BodyLabel>
                body.addBodyLabels(labels)
            }
        }

        blockFixture.clearFixtureLabels()
        if (spawnProps.containsKey(ConstKeys.FIXTURE_LABELS)) {
            val labels = spawnProps.get(ConstKeys.FIXTURE_LABELS)
            if (labels is String) {
                val labelStrings = labels.replace(WHITESPACE, "").split(",")
                labelStrings.forEach {
                    val fixtureLabel = FixtureLabel.valueOf(it.uppercase())
                    blockFixture.addFixtureLabel(fixtureLabel)
                }
            } else {
                labels as ObjectSet<FixtureLabel>
                blockFixture.addFixtureLabels(labels)
            }
        }
        if (spawnProps.getOrDefault(ConstKeys.LASER_SHARDS, false, Boolean::class))
            blockFixture.addFixtureLabel(FixtureLabel.LASER_SHARDS)

        val bounds = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)
        when {
            bounds != null -> body.set(bounds)
            else -> {
                val width = spawnProps.get(ConstKeys.WIDTH, Float::class)
                if (width != null) body.setWidth(width)

                val height = spawnProps.get(ConstKeys.HEIGHT, Float::class)
                if (height != null) body.setHeight(height)

                val position = spawnProps.get(ConstKeys.POSITION, Vector2::class)
                if (position != null) body.setPosition(position)
            }
        }

        val collisionOn = spawnProps.getOrDefault(ConstKeys.ON, true, Boolean::class)
        body.physics.collisionOn = collisionOn

        blockFixture.setActive(spawnProps.getOrDefault(ConstKeys.ACTIVE, true, Boolean::class))

        val fixtureEntriesToAdd = spawnProps.get(ConstKeys.FIXTURES) as Array<GamePair<FixtureType, Properties>>?
        fixtureEntriesToAdd?.forEach { fixtureEntry ->
            val (fixtureType, fixtureProps) = fixtureEntry
            val fixture = Fixture(body, fixtureType, GameRectangle(body))
            fixture.putAllProperties(fixtureProps)
            fixture.setEntity(this)
            body.addFixture(fixture)
            fixturesToRemove.add(fixture)
        }

        body.clearBlockFilters()
        if (spawnProps.containsKey(ConstKeys.BLOCK_FILTERS)) {
            var filters = spawnProps.get(ConstKeys.BLOCK_FILTERS)
            when (filters) {
                is String -> {
                    filters = filters.replace(WHITESPACE, "").split(",")
                    filters.forEach { tag ->
                        body.addBlockFilter { entity, _ ->
                            entity.hasTag(tag, ignoreCase = true)
                        }
                    }
                }

                is Iterable<*> -> {
                    try {
                        filters as Iterable<String>
                        filters.forEach { tag ->
                            body.addBlockFilter { entity, _ ->
                                entity.hasTag(tag, ignoreCase = true)
                            }
                        }
                    } catch (e: Exception) {
                        GameLogger.debug(TAG, "onSpawn(): e=$e")
                        filters as Iterable<(IGameEntity, IGameEntity) -> Boolean>
                        filters.forEach { filter -> body.addBlockFilter(filter) }
                    }
                }

                else -> {
                    val filter = filters as (IGameEntity, IGameEntity) -> Boolean
                    body.addBlockFilter(filter)
                }
            }
        }

        val contactFilter = spawnProps.get(ConstKeys.BLOCK_CONTACT_FILTER) as ((MegaGameEntity) -> Boolean)?
        if (contactFilter != null) {
            blockFixture.setReceiver(Receivers.FILTER) { contactFilter.invoke(it.getEntity()) }
            hasContactFilter = true
        }

        val customPreProcess = spawnProps.get(ConstKeys.CUSTOM_PRE_PROCESS) as ((Body) -> Unit)?
        if (customPreProcess != null) body.preProcess.put(ConstKeys.CUSTOM_PRE_PROCESS, customPreProcess)
        else body.preProcess.remove(ConstKeys.CUSTOM_PRE_PROCESS)

        val customPostProcess = spawnProps.get(ConstKeys.CUSTOM_POST_PROCESS) as ((Body) -> Unit)?
        if (customPostProcess != null) body.postProcess.put(ConstKeys.CUSTOM_POST_PROCESS, customPostProcess)
        else body.postProcess.remove(ConstKeys.CUSTOM_POST_PROCESS)

        draw = spawnProps.getOrDefault(ConstKeys.DRAW, true, Boolean::class)

        val owner = spawnProps.get(ConstKeys.OWNER, IGameEntity::class)
        if (owner == null) removeProperty(ConstKeys.OWNER) else putProperty(ConstKeys.OWNER, owner)
    }

    override fun onDestroy() {
        super.onDestroy()

        fixturesToRemove.forEach { body.removeFixture(it) }
        fixturesToRemove.clear()

        if (hasContactFilter) {
            blockFixture.removeProperty(Receivers.FILTER)
            hasContactFilter = false
        }

        GameLogger.debug(
            TAG,
            "onDestroy(): mapObjectId=$mapObjectId, blocks.size=${MegaGameEntities.getOfType(EntityType.BLOCK).size}"
        )
    }

    open fun hitByBody(bodyFixture: IFixture) {}

    open fun hitBySide(sideFixture: IFixture) {}

    open fun hitByFeet(processState: ProcessState, feetFixture: IFixture) {}

    open fun hitByHead(processState: ProcessState, headFixture: IFixture) {}

    open fun hitByProjectile(projectileFixture: IFixture) {}

    protected open fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.STATIC)
        debugShapeSuppliers.add { if (body.physics.collisionOn) body.getBounds() else null }

        val blockRect = GameRectangle()
        blockFixture = Fixture(body, FixtureType.BLOCK, blockRect)
        body.addFixture(blockFixture)
        debugShapeSuppliers.add { blockFixture }

        body.preProcess.put("${ConstKeys.BLOCK}_${ConstKeys.FIXTURE}") {
            blockRect.set(body)
            blockFixture.drawingColor = if (blockFixture.isActive()) Color.RED else Color.GRAY
        }

        return BodyComponentCreator.create(this, body, doUpdate = { true })
    }

    override fun getType() = EntityType.BLOCK

    override fun defineTagsComponent(): TagsComponent {
        val component = super.defineTagsComponent()
        component.add(TAG)
        return component
    }
}
