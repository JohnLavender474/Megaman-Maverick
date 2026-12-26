package com.megaman.maverick.game.damage

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.ObjectLongMap
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.explosions.ChargedShotExplosion
import com.megaman.maverick.game.entities.explosions.IceBombExplosion
import com.megaman.maverick.game.entities.explosions.ReactorExplosion
import com.megaman.maverick.game.entities.players.PlayerSabreSlash
import com.megaman.maverick.game.players.asPlayer
import com.megaman.maverick.game.utils.OwnedArray
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getCenter

/**
 * The attacks of players that already hit one target, so that each counts once: also one that pierces or stays in
 * contact, and a shot with its own blast. The target calls [forgetEnded] each frame.
 */
class CountedPlayerAttacks {

    companion object {
        /** How far, in game px, the center of a blast can be from the shot that burst into it. */
        private const val BLAST_CENTER_TOLERANCE = 0.1f

        /**
         * Tells the attacks of one [damager] apart: a sabre slash is one entity for a whole chain of swings, and a pooled
         * shot can be spawned again in the frame after its hit.
         */
        private fun attackNumber(damager: IDamagerEntity) =
            if (damager is PlayerSabreSlash) damager.sabre!!.swings else (damager as MegaGameEntity).spawnOrder
    }

    /** The [attackNumber] of the last hit of each live damager. */
    private val numbers = ObjectLongMap<IDamagerEntity>()
    private val centers = OwnedArray { Vector2() }

    fun clear() {
        numbers.clear()
        centers.clear()
    }

    fun setTo(other: CountedPlayerAttacks) {
        clear()
        numbers.putAll(other.numbers)
        other.centers.forEach { centers.add().set(it) }
    }

    fun count(damager: IDamagerEntity) {
        numbers.put(damager, attackNumber(damager))
        centers.add().set((damager as IBodyEntity).body.getCenter())
    }

    /**
     * True for an attack that was counted, and for the blast that such a shot burst into. A blast has no link to its
     * shot, but it stands still where the shot hit.
     */
    fun contains(damager: IDamagerEntity): Boolean {
        if (numbers.get(damager, -1L) == attackNumber(damager)) return true
        val isBlast = damager is ChargedShotExplosion || damager is ReactorExplosion || damager is IceBombExplosion
        if (!isBlast) return false
        val center = (damager as IBodyEntity).body.getCenter()
        return centers.any { it.epsilonEquals(center, BLAST_CENTER_TOLERANCE) }
    }

    fun forgetEnded() {
        val iterator = numbers.keys()
        while (iterator.hasNext()) if (hasEnded(iterator.next())) iterator.remove()
    }

    /** A player who hurts by touch (the needle spin) is one entity for all of his spins: each ends with its damager. */
    private fun hasEnded(damager: IDamagerEntity): Boolean {
        if (!damager.existenceState.liveAfterUpdate) return true
        val player = damager.asPlayer ?: return false
        val damagers = player.body.fixtures.get(FixtureType.DAMAGER)?.orderedItems() ?: return true
        for (i in 0 until damagers.size) if (damagers[i].isActive()) return false
        return true
    }
}
