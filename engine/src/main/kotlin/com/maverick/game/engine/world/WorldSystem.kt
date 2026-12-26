package com.maverick.game.engine.world

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.IntArray
import com.badlogic.gdx.utils.LongSet
import com.badlogic.gdx.utils.ObjectIntMap
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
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

        // The default rounding error of SimpleGridWorldContainer (its insert shift); see queryCandidates()
        private const val QUERY_MARGIN = MathUtils.FLOAT_ROUNDING_ERROR
        private const val LARGE_INSERT_CELLS = 64

        // pre-built so that diagnostics entry names cost no string interpolation per cycle
        private val CYCLE_NAMES = Array(50) { "cycle[$it]" }

        private fun cycleName(iteration: Int) =
            if (iteration < CYCLE_NAMES.size) CYCLE_NAMES[iteration] else "cycle[$iteration]"
    }

    init {
        if (fixedStepScalar <= 0f) throw IllegalArgumentException("Value of fixedStepScalar must be greater than 0")
    }

    // Contacts are pooled because each cycle makes one Contact per overlapping pair. A freed contact points to the
    // dummy fixtures, so that the pool does not keep references to the fixtures of destroyed entities.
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

    override val handlesSkippedEntities = true

    var iteration = 0
        private set

    // Work counts of the broad and narrow phase, written to the diagnostics once per frame (see WorldSystemCounters).
    private val counters = WorldSystemCounters()

    private val countBounds = GameRectangle()
    private val countFixture: (IFixture) -> Unit = { fixture ->
        if (fixture.isActive()) {
            val cells = cellsOf(fixture.getShape().getBoundingRectangle(countBounds))
            counters.fixturesAdded++
            counters.fixtureCells += cells
            if (cells >= LARGE_INSERT_CELLS) counters.largeInserts++
        }
    }

    private val contactPool = ContactPool()

    // The contacts of the last cycle and of this cycle. Both are ordered sets: the listener gets BEGIN and CONTINUE
    // in the order in which this cycle found the contacts, and END in the order of the last cycle. Contact.equals
    // ignores the fixture order, so a set holds one contact per pair. processContacts() swaps the two sets.
    private var priorContactSet = OrderedSet<Contact>()
    private var currentContactSet = OrderedSet<Contact>()

    private var accumulator = 0f

    var stepSerial = 0
        private set

    private val containerBodies = Array<IBody>()

    private val skippedBodies = ObjectSet<IBody>()
    private val skippedFixtures = ObjectSet<IFixture>()
    private var insertingSkippedBody = false

    override val bodyCount: Int
        get() = containerBodies.size

    override fun getBody(index: Int): IBody = containerBodies[index]

    // The lambdas below are fields, not inline lambdas, so that a cycle allocates no closures. They read their inputs
    // from fields (passContainer, collectFixture, resolveBody, ...) that the caller sets before it uses them.
    private var passContainer: IWorldContainer? = null

    // Used after the last cycle of a frame: it fills the container for the queries of the other systems until the
    // next frame. These fixtures get no search order, because no contact collection runs on them.
    private val addActiveFixture: (IFixture) -> Unit = { fixture ->
        if (fixture.isActive()) passContainer!!.addFixture(fixture)
    }

    // The search order of a fixture: its index in the insert sequence of this cycle (body order, then fixture order).
    // It has 3 uses:
    // - The snapshot of the active state: a fixture with no order was not active at the insert, and it takes no part
    //   in this cycle's collection, also if it becomes active during the collection.
    // - The index of the fixture in fixtureShapeSnapshots.
    // - The order of the searches: a fixture with a lower order searches first, so the pair skip below can tell
    //   if the other fixture of a pair has already tested the pair.
    private val fixtureSearchOrders = ObjectIntMap<IFixture>()

    // The shape of each fixture, kept for the collection of this cycle. Fixture.getShape() calculates the shape from
    // the body position each time, and a fixture can be a candidate of many queries in one cycle. No body moves
    // during the collection (the listener runs after it), so the shape stays correct until the collection ends.
    private val fixtureShapeSnapshots = Array<IGameShape2D?>()
    private val addActiveFixtureAndShape: (IFixture) -> Unit = { fixture ->
        if (fixture.isActive()) {
            if (insertingSkippedBody) skippedFixtures.add(fixture)
            fixtureSearchOrders.put(fixture, fixtureShapeSnapshots.size)
            // a placeholder: fixtureShape() computes the shape on first use, because many fixtures (for example
            // blocks, which do not search) are never tested in a cycle
            fixtureShapeSnapshots.add(null)
            passContainer!!.addFixture(fixture)
        }
    }

    // The pairs that the earlier fixture of the pair has already tested in this cycle. When both fixtures of a pair
    // search, each one finds the other, and without this set the pair gets the filter and the overlap test twice.
    // A pair is recorded only when the filter passed for (earlier, later): the filter can be asymmetric, so a pair
    // that the earlier fixture rejected must still go through the filter from the later fixture's side.
    // The skip is correct because:
    // - overlaps() is symmetric for all shape pairs, so the second test gives the same result as the first;
    // - Contact.equals ignores the fixture order, so the second test could only add a duplicate contact.
    private val filteredPairs = LongSet()

    // True only during the body pass of the collection. The seam pass tests shifted copies of the shapes, so a result
    // of the body pass does not apply to it, and it does not record pairs either.
    private var skipFilteredPairs = false

    // Two search orders in one Long, so that the set needs no pair object. Both orders are 0 or more, so the low half
    // needs no sign mask.
    private fun pairKey(earlierOrder: Int, laterOrder: Int) = (earlierOrder.toLong() shl 32) or laterOrder.toLong()

    // The fixture that searches now, its shape (a shifted copy in the seam pass) and its search order.
    private lateinit var collectFixture: IFixture
    private lateinit var collectShape: IGameShape2D
    private var collectOrder = 0
    private val collectFixtureContacts: (IFixture) -> Unit = { fixture -> collectContacts(fixture) }
    private val collectCandidate: (IFixture, IWorldContainer) -> Boolean = { candidate, _ ->
        counters.candidates++
        val candidateOrder = fixtureSearchOrder(candidate)
        val skippedPair = skippedFixtures.size > 0 && skippedFixtures.contains(collectFixture) && skippedFixtures.contains(candidate)
        var testedBefore = skippedPair
        // A candidate with a lower order has already searched in this cycle. If it recorded this pair, the pair
        // already has its result: skip the filter and the overlap test.
        if (!testedBefore && skipFilteredPairs && candidateOrder < collectOrder) {
            counters.pairLookupsAndRecords++
            testedBefore = filteredPairs.contains(pairKey(candidateOrder, collectOrder))
        }
        if (!testedBefore) {
            counters.filterCalls++
            if (filterContact(collectFixture, candidate)) {
                // Record only for a later candidate: only a later fixture searches after this one and can find
                // this pair again. An earlier candidate has already done its search.
                if (skipFilteredPairs && candidateOrder > collectOrder) {
                    counters.pairLookupsAndRecords++
                    filteredPairs.add(pairKey(collectOrder, candidateOrder))
                }
                counters.narrowPhaseTests++
                if (collectShape.overlaps(fixtureShape(candidate, candidateOrder))) {
                    val contact = contactPool.fetch()
                    // The searching fixture is fixture1. When both fixtures of a pair search and the filter passes
                    // from both sides, the fixture with the lower search order (the earlier body) is fixture1.
                    contact.set(collectFixture, candidate)
                    // A pair already in the set (found from the other side in the seam pass, for example) keeps its
                    // first contact and its orientation.
                    if (!currentContactSet.add(contact))
                        contactPool.free(contact)
                }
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
    private val seamStepStart = Vector2()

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
                        if (isSkipped(entity)) skippedBodies.add(component.body)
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
            diagnostics?.beginEntry("clear")
            worldContainer.clear()
            diagnostics?.endEntry()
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
            skippedBodies.clear()
            skippedFixtures.clear()
            wrapBodies.clear()
            wrapCaps.clear()
            wrapRegion = null
        }

        val fixedStepScaled = fixedStep / fixedStepScalar
        alpha = if (iteration >= maxIterations) 1f
        else ((accumulator - (fixedStep - fixedStepScaled)) / fixedStepScaled).coerceIn(0f, 1f)

        counters.flushTo(diagnostics)
        diagnostics?.endEntry()
    }

    override fun reset() {
        super.reset()
        accumulator = 0f
        alpha = 1f
        containerBodies.clear()
        skippedBodies.clear()
        skippedFixtures.clear()
        insertingSkippedBody = false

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

    private fun isSkippedBody(body: IBody) = skippedBodies.size > 0 && skippedBodies.contains(body)

    internal fun filterContact(fixture1: IFixture, fixture2: IFixture) = contactFilter.filter(fixture1, fixture2)

    // Fixture.getShape() writes into one shape object per fixture and returns it, so the snapshot is a reference to
    // that object, not a copy. This is safe because nothing calls getShape() with a different body position during
    // the collection.
    private fun fixtureShape(fixture: IFixture, order: Int): IGameShape2D {
        val cached = fixtureShapeSnapshots[order]
        if (cached != null) return cached
        counters.shapeComputations++
        val shape = fixture.getShape()
        fixtureShapeSnapshots[order] = shape
        return shape
    }

    // A candidate always has an order: the container holds only the fixtures that this cycle inserted. A fixture with
    // no order means that other code added it to the container during the cycle. Its order (and so the pair skip and
    // the shape snapshot) would be wrong, so fail at once.
    private fun fixtureSearchOrder(fixture: IFixture): Int {
        counters.searchOrderLookups++
        val order = fixtureSearchOrders.get(fixture, -1)
        if (order == -1) throw IllegalStateException(
            "The world container holds fixture $fixture, which this cycle did not insert: only WorldSystem may add " +
                "fixtures to the container during a cycle"
        )
        return order
    }

    /**
     * An estimate with the plain floor(x / ppm) math. The container moves a value that lies on a cell line by its
     * rounding error, so for a body that fits the grid exactly the container holds fewer cells than this counts.
     */
    private fun cellsOf(bounds: GameRectangle): Int {
        val columns = MathUtils.floor(bounds.getMaxX() / ppm) - MathUtils.floor(bounds.getX() / ppm) + 1
        val rows = MathUtils.floor(bounds.getMaxY() / ppm) - MathUtils.floor(bounds.getY() / ppm) + 1
        return columns * rows
    }

    private fun countInserts(bodies: Array<IBody>) {
        counters.cycles++
        bodies.forEach { body ->
            if (body.physics.collisionOn) {
                val cells = cellsOf(body.getBounds(countBounds))
                counters.bodiesAdded++
                counters.bodyCells += cells
                if (cells >= LARGE_INSERT_CELLS) counters.largeInserts++
            }
            body.forEachFixture(countFixture)
        }
    }

    /**
     * A body of a skipped entity ([isEntitySkipped]) does not step, move, resolve or wrap, but stays in the container, so
     * the other bodies collide with it and find its fixtures. A contact of two skipped fixtures is not collected: the
     * one of the last cycle is carried into this cycle with no listener call, so it gets CONTINUE after the skip.
     */
    internal fun cycle(bodies: Array<IBody>, delta: Float, worldContainer: IWorldContainer) {
        diagnostics?.beginEntry("preProcess")
        bodies.forEach { body ->
            if (isSkippedBody(body)) return@forEach
            body.beginStep(stepSerial)
            body.preProcess()
        }
        diagnostics?.endEntry()

        // The container is built again each cycle: the bodies moved in the last cycle, so their cells are old.
        diagnostics?.beginEntry("clear")
        worldContainer.clear()
        diagnostics?.endEntry()

        diagnostics?.beginEntry("bodyProcess")

        diagnostics?.beginEntry("process")
        bodies.forEach { body -> if (!isSkippedBody(body)) body.process(delta) }
        diagnostics?.endEntry()

        diagnostics?.beginEntry("addBody")
        // This world system assumes that a body without collision does not need to be accounted for in collision
        // handling. The body's fixtures are still added for contact handling. This is an optimization trick.
        bodies.forEach { body -> if (body.physics.collisionOn) worldContainer.addBody(body) }
        diagnostics?.endEntry()

        diagnostics?.beginEntry("addFixtures")
        passContainer = worldContainer
        skippedFixtures.clear()
        bodies.forEach { body ->
            insertingSkippedBody = isSkippedBody(body)
            body.forEachFixture(addActiveFixtureAndShape)
        }
        insertingSkippedBody = false
        diagnostics?.endEntry()

        val timing = diagnostics
        if (timing != null) {
            timing.beginEntry("countInserts")
            countInserts(bodies)
            timing.endEntry()
        }

        diagnostics?.endEntry()

        diagnostics?.beginEntry("collectContacts")
        skipFilteredPairs = true
        bodies.forEach { body -> collectContacts(body, worldContainer) }
        skipFilteredPairs = false
        collectSeamContacts(worldContainer)
        // The listener and the collision handler can move bodies, so the orders, shapes and pairs of this
        // collection are not valid after this point.
        fixtureSearchOrders.clear()
        fixtureShapeSnapshots.clear()
        filteredPairs.clear()
        diagnostics?.endEntry()

        diagnostics?.beginEntry("processContacts")
        processContacts(delta)
        diagnostics?.endEntry()

        diagnostics?.beginEntry("resolveCollisions")
        bodies.forEach { body -> if (!isSkippedBody(body)) resolveCollisions(body, worldContainer) }
        resolveSeamCollisions(worldContainer)
        diagnostics?.endEntry()

        diagnostics?.beginEntry("postProcess")
        bodies.forEach { body ->
            if (isSkippedBody(body)) return@forEach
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
            if (isSkippedBody(body) || body.wrapCount >= wrapCaps[i]) continue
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

    // A wrapping body that crosses an edge of the wrap region also searches with a copy of each fixture shape, shifted
    // by one region width, so that the part across the edge finds contacts on the other side. This pass does not
    // check shouldProceedFiltering.
    private fun collectSeamContacts(fixture: IFixture) {
        counters.searchOrderLookups++
        val order = fixtureSearchOrders.get(fixture, -1)
        if (order == -1) return
        val shape = fixtureShape(fixture, order)
        val bounds = shape.getBoundingRectangle(out1)
        val dx = seamShift(bounds, seamRegion, seamBody, seamMaxWraps)
        if (dx == 0f) return

        // One reused copy per shape class, because the cached shape must not move.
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
        queryCandidates(bounds.getX() + dx, bounds.getY(), bounds.getMaxX() + dx, bounds.getMaxY())
    }

    private fun resolveSeamCollisions(worldContainer: IWorldContainer) {
        val region = wrapRegion ?: return
        for (i in 0 until wrapBodies.size) {
            val body = wrapBodies[i]
            if (body.type == BodyType.STATIC || isSkippedBody(body)) continue

            val dx = seamShift(body.getBounds(out1), region, body, wrapCaps[i])
            if (dx == 0f) continue

            body.getStepStart(seamStepStart)
            body.translate(dx, 0f)
            body.setStepStart(
                x = seamStepStart.x + dx,
                y = seamStepStart.y
            )
            resolveCollisions(body, worldContainer)
            body.translate(-dx, 0f)
            body.setStepStart(
                x = seamStepStart.x,
                y = seamStepStart.y
            )
        }
    }

    internal fun processContacts(delta: Float) {
        counters.contacts += currentContactSet.size
        diagnostics?.beginEntry("begin/continue contacts")
        currentContactSet.forEach {
            if (priorContactSet.contains(it)) contactListener.continueContact(it.fixture1, it.fixture2, delta)
            else contactListener.beginContact(it.fixture1, it.fixture2, delta)
        }
        diagnostics?.endEntry()

        diagnostics?.beginEntry("end contacts")
        priorContactSet.forEach {
            if (skippedFixtures.size > 0 && skippedFixtures.contains(it.fixture1) && skippedFixtures.contains(it.fixture2)) {
                if (!currentContactSet.add(it)) contactPool.free(it)
            } else {
                if (!currentContactSet.contains(it)) contactListener.endContact(it.fixture1, it.fixture2, delta)
                contactPool.free(it)
            }
        }
        diagnostics?.endEntry()

        // Swap in place of addAll and clear: this cycle's set becomes the prior set, and the emptied prior set
        // collects the next cycle. No contact is copied.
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
        // A fixture that does not search (a block, for example) is found only as a candidate of other searches. This
        // check comes first, so such a fixture costs no order lookup.
        if (!contactFilter.shouldProceedFiltering(fixture)) return
        counters.searchOrderLookups++
        val order = fixtureSearchOrders.get(fixture, -1)
        // No order: the fixture was not active at the insert (the snapshot rule).
        if (order == -1) return

        val shape = fixtureShape(fixture, order)
        collectFixture = fixture
        collectShape = shape
        collectOrder = order

        val bounds = shape.getBoundingRectangle(out1)
        queryCandidates(bounds.getX(), bounds.getY(), bounds.getMaxX(), bounds.getMaxY())
    }

    // The query uses floor on both sides, the same cell math as the insert in SimpleGridWorldContainer, so it
    // visits only the cells that an overlapping fixture can be in. The insert can move a min up or a max down by
    // the container's rounding error (when the value is a whole number within that error), which can put a fixture
    // one cell past its true bounds. The query widens each side by the same error, so it still reaches that cell.
    // The container returns each candidate once per query.
    private fun queryCandidates(minX: Float, minY: Float, maxX: Float, maxY: Float) {
        counters.queries++
        passContainer!!.forEachFixture(
            MathUtils.floor((minX - QUERY_MARGIN) / ppm),
            MathUtils.floor((minY - QUERY_MARGIN) / ppm),
            MathUtils.floor((maxX + QUERY_MARGIN) / ppm),
            MathUtils.floor((maxY + QUERY_MARGIN) / ppm),
            collectCandidate
        )
    }

    internal fun resolveCollisions(body: IBody, worldContainer: IWorldContainer) {
        // Static bodies never move, so they never need to be resolved OUT of anything. Any static-vs-dynamic overlap is
        // already handled from the dynamic body's side (dynamic bodies query the container, which includes static
        // bodies), and static-vs-static is meaningless. Skipping statics here removes a broad-phase grid query per
        // active static body every cycle -- a large saving in block-dense rooms.
        if (body.type == BodyType.STATIC) return

        if (!body.physics.collisionOn) return

        // This query keeps ceil for the max cells, unlike the contact queries. The collision handler moves bodies
        // during the resolution, but the container keeps the cells of the insert. The one extra column and row
        // finds bodies that moved toward this body since the insert; a floor range drops some collision calls.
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
