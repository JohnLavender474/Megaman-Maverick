package com.maverick.game.engine.world

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.IntArray
import com.badlogic.gdx.utils.LongMap
import com.badlogic.gdx.utils.ObjectIntMap
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.OrderedSet
import com.maverick.game.engine.common.objects.ImmutableCollection
import com.maverick.game.engine.common.objects.Pool
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.shapes.IGameShape2D
import com.maverick.game.engine.diagnostics.RuntimeDiagnostics
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.systems.GameSystem
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.IBody
import com.maverick.game.engine.world.body.IFixture
import com.maverick.game.engine.world.collisions.ICollisionHandler
import com.maverick.game.engine.world.contacts.Contact
import com.maverick.game.engine.world.contacts.IContactFilter
import com.maverick.game.engine.world.contacts.IContactListener
import com.maverick.game.engine.world.container.IWorldContainer

class WorldSystem(
    var ppm: Int,
    var fixedStep: Float,
    var worldContainerSupplier: () -> IWorldContainer?,
    var contactListener: IContactListener,
    var collisionHandler: ICollisionHandler,
    var contactFilter: IContactFilter,
    var fixedStepScalar: Float = 1f,
    var maxIterations: Int = Int.MAX_VALUE, // max iters cap does not account for fixed step scalar
    var diagnostics: RuntimeDiagnostics? = null,
    var wrap: WorldWrap? = null
) : GameSystem(BodyComponent::class), IWorldBodies {

    companion object {
        const val TAG = "WorldSystem"

        // pre-built so that diagnostics entry names cost no string interpolation per cycle
        private val CYCLE_NAMES = Array(50) { "cycle[$it]" }

        const val COUNTER_SHAPE_COMPUTATIONS = "WorldSystem.shapeComputations"
        const val COUNTER_QUERIES = "WorldSystem.queries"
        const val COUNTER_CANDIDATES = "WorldSystem.candidates"
        const val COUNTER_FILTER_CALLS = "WorldSystem.filterCalls"
        const val COUNTER_NARROW_PHASE_TESTS = "WorldSystem.narrowPhaseTests"
        const val COUNTER_CONTACTS = "WorldSystem.contacts"
        const val COUNTER_SEARCH_ORDER_LOOKUPS = "WorldSystem.searchOrderLookups"
        const val COUNTER_PAIR_LOOKUPS_AND_RECORDS = "WorldSystem.pairLookupsAndRecords"

        private fun cycleName(iteration: Int) =
            if (iteration < CYCLE_NAMES.size) CYCLE_NAMES[iteration] else "cycle[$iteration]"
    }

    init {
        if (fixedStepScalar <= 0f) throw IllegalArgumentException("Value of fixedStepScalar must be greater than 0")
    }

    private class ContactPool {

        private class DummyFixture : IFixture {
            override fun getShape() =
                throw IllegalStateException("The `getType` method should never be called on a DummyFixture instance")

            override fun setShape(shape: IGameShape2D) =
                throw IllegalStateException("The `setShape` method should never be called on a DummyFixture instance")

            override fun setActive(active: Boolean) =
                throw IllegalStateException("The `setShape` method should never be called on a DummyFixture instance")

            override fun isActive() =
                throw IllegalStateException("The `getType` method should never be called on a DummyFixture instance")

            override fun getType() =
                throw IllegalStateException("The `getType` method should never be called on a DummyFixture instance")

            override val properties: Properties
                get() = throw IllegalStateException("The `getType` method should never be called on a DummyFixture instance")
        }

        private val dummyFixture1 = DummyFixture()
        private val dummyFixture2 = DummyFixture()

        private val pool = Pool(
            supplier = { Contact(dummyFixture1, dummyFixture2) }
        )

        fun fetch() = pool.fetch()

        fun free(contact: Contact) {
            contact.set(dummyFixture1, dummyFixture2)
            pool.free(contact)
        }
    }

    var iteration = 0
        private set

    private var shapeComputations = 0
    private var queries = 0
    private var candidates = 0
    private var filterCalls = 0
    private var narrowPhaseTests = 0
    private var contacts = 0
    private var searchOrderLookups = 0
    private var pairLookupsAndRecords = 0

    private val contactPool = ContactPool()
    private var priorContactSet = OrderedSet<Contact>()
    private var currentContactSet = OrderedSet<Contact>()

    private var accumulator = 0f

    var stepSerial = 0
        private set

    private val containerBodies = Array<IBody>()

    override val bodyCount: Int
        get() = containerBodies.size

    override fun getBody(index: Int): IBody = containerBodies[index]

    private var passContainer: IWorldContainer? = null
    private val addActiveFixture: (IFixture) -> Unit = { fixture ->
        if (fixture.isActive()) passContainer!!.addFixture(fixture)
    }

    private val fixtureSearchOrders = ObjectIntMap<IFixture>()
    private val fixtureShapeSnapshots = Array<IGameShape2D?>()
    private val addActiveFixtureAndShape: (IFixture) -> Unit = { fixture ->
        if (fixture.isActive()) {
            fixtureSearchOrders.put(fixture, fixtureShapeSnapshots.size)
            // a placeholder: fixtureShape() computes the shape on first use, because many fixtures (for example
            // blocks, which do not search) are never tested in a cycle
            fixtureShapeSnapshots.add(null)
            passContainer!!.addFixture(fixture)
        }
    }

    private val filteredPairs = LongMap<Boolean>()
    private var skipFilteredPairs = false

    private fun pairKey(earlierOrder: Int, laterOrder: Int) = (earlierOrder.toLong() shl 32) or laterOrder.toLong()

    private lateinit var collectFixture: IFixture
    private lateinit var collectShape: IGameShape2D
    private var collectOrder = 0
    private val collectFixtureContacts: (IFixture) -> Unit = { fixture -> collectContacts(fixture) }
    private val collectCandidate: (IFixture, IWorldContainer) -> Boolean = { candidate, _ ->
        candidates++
        val candidateOrder = fixtureSearchOrder(candidate)
        val testedBefore = skipFilteredPairs && candidateOrder < collectOrder &&
            countedPairLookup(pairKey(candidateOrder, collectOrder))
        if (!testedBefore && countedFilterContact(collectFixture, candidate)) {
            if (skipFilteredPairs && candidateOrder > collectOrder) {
                pairLookupsAndRecords++
                filteredPairs.put(pairKey(collectOrder, candidateOrder), true)
            }
            if (countedOverlaps(collectShape, fixtureShape(candidate, candidateOrder))) {
                val contact = contactPool.fetch()
                contact.set(collectFixture, candidate)
                if (!currentContactSet.add(contact))
                    contactPool.free(contact)
            }
        }
        true
    }

    private lateinit var resolveBody: IBody
    private lateinit var resolveBounds: GameRectangle
    private val resolveCandidate: (IBody, IWorldContainer) -> Boolean = { candidate, _ ->
        if (candidate != resolveBody) {
            val candidateBounds = candidate.getBounds(out2)
            if (candidateBounds.overlaps(resolveBounds))
                collisionHandler.handleCollision(resolveBody, candidate)
        }
        true
    }
    var alpha = 1f
        private set

    private val bodyArray = Array<IBody>()
    private val out1 = GameRectangle()
    private val out2 = GameRectangle()
    private val tempCenter = Vector2()

    private val wrapRegionOut = GameRectangle()
    private var wrapRegion: GameRectangle? = null
    private val wrapBodies = Array<IBody>()
    private val wrapCaps = IntArray()
    private val seamShapes = ObjectMap<Class<*>, IGameShape2D>()
    private lateinit var seamRegion: GameRectangle
    private lateinit var seamBody: IBody
    private var seamMaxWraps = 0

    override fun process(on: Boolean, entities: ImmutableCollection<IGameEntity>, delta: Float) {
        if (!on) return

        diagnostics?.beginEntry("WorldSystem")

        iteration = 0
        accumulator += delta
        if (accumulator >= fixedStep) {
            val worldContainer = worldContainerSupplier()!!
            val wrap = this.wrap
            val region = wrap?.region(wrapRegionOut)
            wrapRegion = region

            diagnostics?.beginEntry("buildBodyArray")
            entities.forEach { entity ->
                try {
                    val component = entity.getComponent(BodyComponent::class)!!
                    if (component.doUpdate()) {
                        bodyArray.add(component.body)
                        if (region != null && wrap!!.wraps(entity)) {
                            wrapBodies.add(component.body)
                            wrapCaps.add(wrap.maxWraps(entity))
                        }
                    }
                } catch (e: Exception) {
                    throw Exception("Exception occurred while processing world for entity: $entity", e)
                }
            }
            diagnostics?.endEntry()

            val fixedStepScaled = fixedStep / fixedStepScalar
            while (accumulator >= fixedStep) {
                accumulator -= fixedStepScaled
                iteration++

                stepSerial++

                diagnostics?.beginEntry(cycleName(iteration))
                cycle(bodyArray, fixedStep, worldContainer)
                diagnostics?.endEntry()

                if (iteration >= maxIterations) {
                    accumulator = 0f  // drop leftover time — physics lags, but no spiral
                    break
                }
            }

            diagnostics?.beginEntry("updateWorldContainer")
            worldContainer.clear()
            containerBodies.clear()
            passContainer = worldContainer
            bodyArray.forEach { body ->
                if (body.physics.collisionOn) {
                    worldContainer.addBody(body)
                    containerBodies.add(body)
                }
                body.forEachFixture(addActiveFixture)
            }
            diagnostics?.endEntry()

            bodyArray.clear()
            wrapBodies.clear()
            wrapCaps.clear()
            wrapRegion = null
        }

        val fixedStepScaled = fixedStep / fixedStepScalar
        alpha = if (iteration >= maxIterations) 1f
        else ((accumulator - (fixedStep - fixedStepScaled)) / fixedStepScaled).coerceIn(0f, 1f)

        flushCounters()
        diagnostics?.endEntry()
    }

    override fun reset() {
        super.reset()
        accumulator = 0f
        alpha = 1f
        containerBodies.clear()

        priorContactSet.forEach { contactPool.free(it) }
        currentContactSet.forEach { contactPool.free(it) }
        priorContactSet.clear()
        currentContactSet.clear()
        fixtureSearchOrders.clear()
        fixtureShapeSnapshots.clear()
        filteredPairs.clear()
        skipFilteredPairs = false

        worldContainerSupplier()?.clear()
    }

    internal fun filterContact(fixture1: IFixture, fixture2: IFixture) = contactFilter.filter(fixture1, fixture2)

    private fun countedFilterContact(fixture1: IFixture, fixture2: IFixture): Boolean {
        filterCalls++
        return filterContact(fixture1, fixture2)
    }

    private fun countedOverlaps(shape: IGameShape2D, candidateShape: IGameShape2D): Boolean {
        narrowPhaseTests++
        return shape.overlaps(candidateShape)
    }

    private fun fixtureShape(fixture: IFixture, order: Int): IGameShape2D {
        val cached = fixtureShapeSnapshots[order]
        if (cached != null) return cached
        shapeComputations++
        val shape = fixture.getShape()
        fixtureShapeSnapshots[order] = shape
        return shape
    }

    private fun fixtureSearchOrder(fixture: IFixture): Int {
        val order = countedSearchOrder(fixture)
        if (order == -1) throw IllegalStateException(
            "The world container holds fixture $fixture, which this cycle did not insert: only WorldSystem may add " +
                "fixtures to the container during a cycle"
        )
        return order
    }

    private fun countedPairLookup(key: Long): Boolean {
        pairLookupsAndRecords++
        return filteredPairs.containsKey(key)
    }

    private fun countedSearchOrder(fixture: IFixture): Int {
        searchOrderLookups++
        return fixtureSearchOrders.get(fixture, -1)
    }

    private fun flushCounters() {
        diagnostics?.let {
            it.count(COUNTER_SHAPE_COMPUTATIONS, shapeComputations)
            it.count(COUNTER_QUERIES, queries)
            it.count(COUNTER_CANDIDATES, candidates)
            it.count(COUNTER_FILTER_CALLS, filterCalls)
            it.count(COUNTER_NARROW_PHASE_TESTS, narrowPhaseTests)
            it.count(COUNTER_CONTACTS, contacts)
            it.count(COUNTER_SEARCH_ORDER_LOOKUPS, searchOrderLookups)
            it.count(COUNTER_PAIR_LOOKUPS_AND_RECORDS, pairLookupsAndRecords)
        }
        shapeComputations = 0
        queries = 0
        candidates = 0
        filterCalls = 0
        narrowPhaseTests = 0
        contacts = 0
        searchOrderLookups = 0
        pairLookupsAndRecords = 0
    }

    internal fun cycle(bodies: Array<IBody>, delta: Float, worldContainer: IWorldContainer) {
        diagnostics?.beginEntry("preProcess")
        bodies.forEach { body ->
            body.beginStep(stepSerial)
            body.preProcess()
        }
        diagnostics?.endEntry()

        worldContainer.clear()

        diagnostics?.beginEntry("bodyProcess")

        diagnostics?.beginEntry("process")
        bodies.forEach { body -> body.process(delta) }
        diagnostics?.endEntry()

        diagnostics?.beginEntry("addBody")
        bodies.forEach { body -> worldContainer.addBody(body) }
        diagnostics?.endEntry()

        diagnostics?.beginEntry("addFixtures")
        passContainer = worldContainer
        bodies.forEach { body -> body.forEachFixture(addActiveFixtureAndShape) }
        diagnostics?.endEntry()

        diagnostics?.endEntry()

        diagnostics?.beginEntry("collectContacts")
        skipFilteredPairs = true
        bodies.forEach { body -> collectContacts(body, worldContainer) }
        skipFilteredPairs = false
        collectSeamContacts(worldContainer)
        fixtureSearchOrders.clear()
        fixtureShapeSnapshots.clear()
        filteredPairs.clear()
        diagnostics?.endEntry()

        diagnostics?.beginEntry("processContacts")
        processContacts(delta)
        diagnostics?.endEntry()

        diagnostics?.beginEntry("resolveCollisions")
        bodies.forEach { body -> resolveCollisions(body, worldContainer) }
        resolveSeamCollisions(worldContainer)
        diagnostics?.endEntry()

        diagnostics?.beginEntry("postProcess")
        bodies.forEach { body ->
            body.postProcess()
            body.endStep()
        }
        diagnostics?.endEntry()

        applyWraps()
    }

    private fun applyWraps() {
        val region = wrapRegion ?: return
        val width = region.getWidth()
        for (i in 0 until wrapBodies.size) {
            val body = wrapBodies[i]
            if (body.wrapCount >= wrapCaps[i]) continue
            val centerX = body.getBounds(out1).getCenter(tempCenter).x
            if (centerX < region.getX()) body.wrapBy(width)
            else if (centerX > region.getMaxX()) body.wrapBy(-width)
        }
    }

    private fun seamShift(bounds: GameRectangle, region: GameRectangle, body: IBody, maxWraps: Int) =
        WorldWrap.seamShift(
            minX = bounds.getX(),
            maxX = bounds.getMaxX(),
            region = region,
            wrapCount = body.wrapCount,
            lastWrapDx = body.lastWrapDx,
            maxWraps = maxWraps
        )

    private fun collectSeamContacts(worldContainer: IWorldContainer) {
        val region = wrapRegion ?: return
        seamRegion = region
        passContainer = worldContainer
        for (i in 0 until wrapBodies.size) {
            val body = wrapBodies[i]
            seamBody = body
            seamMaxWraps = wrapCaps[i]
            body.forEachFixture(collectSeamFixtureContacts)
        }
    }

    private val collectSeamFixtureContacts: (IFixture) -> Unit = { fixture -> collectSeamContacts(fixture) }

    private fun collectSeamContacts(fixture: IFixture) {
        val order = countedSearchOrder(fixture)
        if (order == -1) return
        val shape = fixtureShape(fixture, order)
        val bounds = shape.getBoundingRectangle(out1)
        val dx = seamShift(bounds, seamRegion, seamBody, seamMaxWraps)
        if (dx == 0f) return

        var seamShape = seamShapes[shape.javaClass]
        if (seamShape == null) {
            seamShape = shape.copy()
            seamShapes.put(shape.javaClass, seamShape)
        }
        seamShape.setTo(shape)
        seamShape.translate(dx, 0f)

        collectFixture = fixture
        collectShape = seamShape
        collectOrder = order
        queries++
        passContainer!!.forEachFixture(
            MathUtils.floor((bounds.getX() + dx) / ppm),
            MathUtils.floor(bounds.getY() / ppm),
            MathUtils.floor((bounds.getMaxX() + dx) / ppm),
            MathUtils.floor(bounds.getMaxY() / ppm),
            collectCandidate
        )
    }

    private fun resolveSeamCollisions(worldContainer: IWorldContainer) {
        val region = wrapRegion ?: return
        for (i in 0 until wrapBodies.size) {
            val body = wrapBodies[i]
            if (body.type == BodyType.STATIC) continue

            val dx = seamShift(body.getBounds(out1), region, body, wrapCaps[i])
            if (dx == 0f) continue

            body.translate(dx, 0f)
            resolveCollisions(body, worldContainer)
            body.translate(-dx, 0f)
        }
    }

    internal fun processContacts(delta: Float) {
        contacts += currentContactSet.size
        diagnostics?.beginEntry("begin/continue contacts")
        currentContactSet.forEach {
            if (priorContactSet.contains(it)) contactListener.continueContact(it.fixture1, it.fixture2, delta)
            else contactListener.beginContact(it.fixture1, it.fixture2, delta)
        }
        diagnostics?.endEntry()

        diagnostics?.beginEntry("end contacts")
        priorContactSet.forEach {
            if (!currentContactSet.contains(it)) contactListener.endContact(it.fixture1, it.fixture2, delta)
            contactPool.free(it)
        }
        diagnostics?.endEntry()

        diagnostics?.beginEntry("reset contact sets")
        priorContactSet.clear()
        val emptied = priorContactSet
        priorContactSet = currentContactSet
        currentContactSet = emptied
        diagnostics?.endEntry()
    }

    internal fun collectContacts(body: IBody, worldContainer: IWorldContainer) {
        passContainer = worldContainer
        body.forEachFixture(collectFixtureContacts)
    }

    private fun collectContacts(fixture: IFixture) {
        if (!contactFilter.shouldProceedFiltering(fixture)) return
        val order = countedSearchOrder(fixture)
        if (order == -1) return

        val shape = fixtureShape(fixture, order)
        collectFixture = fixture
        collectShape = shape
        collectOrder = order

        val bounds = shape.getBoundingRectangle(out1)
        queries++
        passContainer!!.forEachFixture(
            MathUtils.floor(bounds.getX() / ppm),
            MathUtils.floor(bounds.getY() / ppm),
            MathUtils.floor(bounds.getMaxX() / ppm),
            MathUtils.floor(bounds.getMaxY() / ppm),
            collectCandidate
        )
    }

    internal fun resolveCollisions(body: IBody, worldContainer: IWorldContainer) {
        // Static bodies never move, so they never need to be resolved OUT of anything. Any static-vs-dynamic overlap is
        // already handled from the dynamic body's side (dynamic bodies query the container, which includes static
        // bodies), and static-vs-static is meaningless. Skipping statics here removes a broad-phase grid query per
        // active static body every cycle -- a large saving in block-dense rooms.
        if (body.type == BodyType.STATIC) return

        resolveBody = body
        resolveBounds = body.getBounds(out1)
        worldContainer.forEachBody(
            MathUtils.floor(resolveBounds.getX() / ppm),
            MathUtils.floor(resolveBounds.getY() / ppm),
            MathUtils.ceil(resolveBounds.getMaxX() / ppm),
            MathUtils.ceil(resolveBounds.getMaxY() / ppm),
            resolveCandidate
        )
    }
}
