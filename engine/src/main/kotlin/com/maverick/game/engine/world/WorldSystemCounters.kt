package com.maverick.game.engine.world

import com.maverick.game.engine.diagnostics.RuntimeDiagnostics

class WorldSystemCounters {

    companion object {
        const val SHAPE_COMPUTATIONS = "WorldSystem.shapeComputations"
        const val QUERIES = "WorldSystem.queries"
        const val CANDIDATES = "WorldSystem.candidates"
        const val FILTER_CALLS = "WorldSystem.filterCalls"
        const val NARROW_PHASE_TESTS = "WorldSystem.narrowPhaseTests"
        const val CONTACTS = "WorldSystem.contacts"
        const val SEARCH_ORDER_LOOKUPS = "WorldSystem.searchOrderLookups"
        const val PAIR_LOOKUPS_AND_RECORDS = "WorldSystem.pairLookupsAndRecords"
    }

    var shapeComputations = 0
    var queries = 0
    var candidates = 0
    var filterCalls = 0
    var narrowPhaseTests = 0
    var contacts = 0
    var searchOrderLookups = 0
    var pairLookupsAndRecords = 0

    fun flushTo(diagnostics: RuntimeDiagnostics?) {
        diagnostics?.let {
            it.count(SHAPE_COMPUTATIONS, shapeComputations)
            it.count(QUERIES, queries)
            it.count(CANDIDATES, candidates)
            it.count(FILTER_CALLS, filterCalls)
            it.count(NARROW_PHASE_TESTS, narrowPhaseTests)
            it.count(CONTACTS, contacts)
            it.count(SEARCH_ORDER_LOOKUPS, searchOrderLookups)
            it.count(PAIR_LOOKUPS_AND_RECORDS, pairLookupsAndRecords)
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
}
