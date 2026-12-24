package com.megaman.maverick.game.entities.projectiles

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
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
import kotlin.math.sign

/**
 * Reactor Man's shockwave in red, which a red fist of the phase 3 mech throws as it crashes (`WilyMechFist`). It follows
 * a [WilyMechFistWaveCourse] in place of contacts: the arena's walls and ceiling let a boss's shots pass. It passes the
 * fists, and hurts players only, once it has grown: until then it shows the dissipation backward.
 */
class WilyMechFistWave(services: MegaServices) : ReactorShockwave(services) {

    companion object {
        const val TAG = "WilyMechFistWave"
        private const val WAVE_REGION = "phase_3/mech/fx/crash_wave"
        private const val DISSIPATE_REGION = "phase_3/mech/fx/crash_wave_dissipate"
        private var region: TextureRegion? = null
        private var dissipateRegion: TextureRegion? = null
    }

    private val course = WilyMechFistWaveCourse()
    private val room = GameRectangle()
    private var time = 0f
    private var grown = false

    override fun waveRegion() = region
        ?: services.assets.getTextureRegion(TextureAsset.WILY_FINAL_BOSS.source, WAVE_REGION).also { region = it }

    override fun dissipateRegion() = dissipateRegion
        ?: services.assets.getTextureRegion(TextureAsset.WILY_FINAL_BOSS.source, DISSIPATE_REGION)
            .also { dissipateRegion = it }

    /**
     * @param spawnProps [ConstKeys.OWNER] the boss, [ConstKeys.POSITION] the point of the surface at the fist's edge,
     * [ConstKeys.TRAJECTORY] the velocity along the surface in game px, [ConstKeys.ROOM], [ConstKeys.LENGTH] the reach on
     * the floor in art px ([WilyMechFistWaveCourse.start]).
     */
    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        room.set(spawnProps.get(ConstKeys.ROOM, GameRectangle::class)!!)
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
    }

    private fun end() {
        if (dissipating) return
        dissipate.setIndex(0)
        startDissipating()
    }

    private fun placeBody() {
        climbing = course.onWall
        descending = course.descending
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
