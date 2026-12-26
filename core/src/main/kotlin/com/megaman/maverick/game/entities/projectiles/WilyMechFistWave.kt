package com.megaman.maverick.game.entities.projectiles

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.shapes.IGameShape2D
import com.maverick.game.engine.damage.IDamageableEntity
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.world.body.IFixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistMotion
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechFistWaveCourse
import com.megaman.maverick.game.entities.contracts.AbstractBoss
import com.megaman.maverick.game.entities.utils.hardMode
import com.megaman.maverick.game.players.asPlayer
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.world.body.getBounds
import kotlin.math.sign

/**
 * Reactor Man's shockwave in red, which a red fist of the phase 3 mech throws as it crashes (`WilyMechFist`). It follows
 * a [WilyMechFistWaveCourse] in place of contacts: the arena's walls and ceiling let a boss's shots pass. It passes the
 * fists, and hurts players only, once it has grown: until then it shows the dissipation backward.
 *
 * Two waves of different crashes that touch both dissipate where they meet ([meetOthers]): head on, one behind the other
 * and in a corner alike. The waves of one crash never cancel each other: they start side by side. A growing wave takes
 * part, as it is on its way and drawn; a dissipating one does not, as it is gone.
 */
class WilyMechFistWave(services: MegaServices) : ReactorShockwave(services) {

    companion object {
        const val TAG = "WilyMechFistWave"
        private const val WAVE_REGION = "phase_3/mech/fx/crash_wave"
        private const val DISSIPATE_REGION = "phase_3/mech/fx/crash_wave_dissipate"
        private var region: TextureRegion? = null
        private var dissipateRegion: TextureRegion? = null

        /** [ConstKeys] has no key for it: the crash, from [newCrash], that the wave comes from. */
        const val CRASH = "crash"

        private var crashes = 0

        /** Every wave between its spawn and its destruction: the waves that [meetOthers] looks at. */
        private val live = Array<WilyMechFistWave>()

        /** The token that the waves of one crash share. */
        fun newCrash() = ++crashes
    }

    private val course = WilyMechFistWaveCourse()
    private val room = GameRectangle()
    private var time = 0f
    private var grown = false
    private var crash = 0

    override fun waveRegion() = region
        ?: services.assets.getTextureRegion(
            atlas = TextureAsset.WILY_FINAL_BOSS.source,
            region = WAVE_REGION
        ).also { region = it }

    override fun dissipateRegion() = dissipateRegion
        ?: services.assets.getTextureRegion(
            atlas = TextureAsset.WILY_FINAL_BOSS.source,
            region = DISSIPATE_REGION
        )
            .also { dissipateRegion = it }

    /**
     * @param spawnProps [ConstKeys.OWNER] the boss, [ConstKeys.POSITION] the point of the surface at the fist's edge,
     * [ConstKeys.TRAJECTORY] the velocity along the surface in game px, [ConstKeys.ROOM], [ConstKeys.LENGTH] the reach on
     * the floor in art px ([WilyMechFistWaveCourse.start]), [CRASH] the crash it comes from ([newCrash]).
     */
    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        room.set(spawnProps.get(ConstKeys.ROOM, GameRectangle::class)!!)
        crash = spawnProps.get(CRASH, Int::class)!!
        if (!live.contains(this, true)) live.add(this)
        val position = spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
        val trajectory = spawnProps.get(ConstKeys.TRAJECTORY, Vector2::class)!!
        course.start(
            fromX = WilyMechFistMotion.toArtX(
                room = room,
                gameX = position.x
            ),
            fromY = WilyMechFistMotion.toArtY(
                room = room,
                gameY = position.y
            ),
            headingX = sign(trajectory.x),
            headingY = sign(trajectory.y),
            reach = spawnProps.get(ConstKeys.LENGTH, Float::class)!!,
            tilesPerSecond = trajectory.len() / ConstVals.PPM,
            inHardMode = services.gameState.hardMode
        )
        body.physics.velocity.setZero()
        time = 0f
        grown = false
        damagerFixture.setActive(false)
        wallSensor.setActive(false)
        dissipate.setIndex(DISSIPATE_FRAMES - 1)
        placeBody()
    }

    override fun onDestroy() {
        super.onDestroy()
        live.removeValue(this, true)
    }

    override fun canDamage(damageable: IDamageableEntity) =
        grown && !dissipating && (damageable as? IGameEntity).asPlayer != null

    override fun hitBlock(blockFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) {}

    override fun onBossDefeated(boss: AbstractBoss) = end()

    override fun shownAnimation() = if (grown && !dissipating) wave else dissipate

    override fun updateWave(delta: Float) {
        time += delta
        val atEnd = course.placeAt(time)
        placeBody()
        val growth = course.growth(time)
        when {
            atEnd || (owner as? WilyFinalBoss)?.defeated == true -> end()
            growth < 1f -> dissipate.setIndex(DISSIPATE_FRAMES - 1 - (growth * (DISSIPATE_FRAMES - 1)).toInt())
            !grown -> {
                grown = true
                damagerFixture.setActive(true)
                wallSensor.setActive(true)
            }

            else -> wave.update(delta)
        }
        if (!dissipating) meetOthers()
    }

    /**
     * Ends this wave and each live wave of another crash that its body touches, where they are. The waves place
     * themselves, so no contact reaches them, and a check between the live waves needs none: the two are in reach of
     * each other for the many frames that their bodies need to pass (at most 0.43 tiles a frame at 60 fps, hard mode,
     * head on, against 3 tiles of body together). A dissipating wave is skipped.
     */
    private fun meetOthers() {
        val bounds = body.getBounds()
        for (i in 0 until live.size) {
            val other = live[i]
            if (other === this || other.dissipating || other.crash == crash) continue
            if (!bounds.overlaps(other.body.getBounds())) continue
            other.end()
            end()
            return
        }
    }

    private fun end() {
        if (dissipating) return
        dissipate.setIndex(0)
        startDissipating()
    }

    private fun placeBody() {
        climbing = course.onWall
        descending = course.comesDownWall
        wallOnRight = course.wallOnRight
        movingRight = course.movingRight
        setBodySize(
            width = if (climbing) BODY_HEIGHT else BODY_WIDTH,
            height = if (climbing) BODY_WIDTH else BODY_HEIGHT
        )
        body.setCenter(
            WilyMechFistMotion.toGame(
                room = room,
                artX = course.center.x,
                artY = course.center.y,
                out = GameObjectPools.fetch(Vector2::class)
            )
        )
    }
}
