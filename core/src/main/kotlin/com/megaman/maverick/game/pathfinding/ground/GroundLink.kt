package com.megaman.maverick.game.pathfinding.ground

enum class GroundLinkKind { WALK, FALL }

class GroundLink(val kind: GroundLinkKind, val from: Int, val to: Int, val landingColumn: Int, val cost: Int) {

    override fun toString() = "GroundLink(kind=$kind, from=$from, to=$to, landingColumn=$landingColumn, cost=$cost)"
}
