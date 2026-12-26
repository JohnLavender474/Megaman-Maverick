package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.random.GameRandom
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.screens.levels.tiledmap.TiledMapLoadResult
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.special.SandstormZone
import com.megaman.maverick.game.entities.special.asStormZone
import com.megaman.maverick.game.entities.special.wakeStormZones
import com.megaman.maverick.game.weather.ShelterField
import com.megaman.maverick.game.weather.mapLayer
import com.megaman.maverick.game.weather.tileRect
import com.megaman.maverick.game.weather.tiledMap
import io.kotest.matchers.shouldBe

const val STORM_TELEGRAPH_START = 3f
const val STORM_GUST_START = 4.5f
const val STORM_FULL_GUST = STORM_GUST_START + 0.35f
const val BLOWN_SPREAD_DEGREES = 6f

val STORM_FLOOR = floatArrayOf(-30f, 0f, 60f, 1f)

/**
 * A [MetRig] room with [solids] (in tiles: x, y, width, height) as blocks and as the storm map, [lees] as StormLee
 * rects of the storm map, and a sandstorm zone from x -25 to 25 that [spawnZone] adds. The rig's random answers the blown launch angles with [angleFractions] of
 * the spread (0.5 is the old diagonal); with none, it is seeded.
 */
class EnemyStormRoom(
    cameraTiles: Float = 400f,
    angleFractions: FloatArray = floatArrayOf(0.5f),
    solids: List<FloatArray> = listOf(STORM_FLOOR),
    lees: List<FloatArray> = emptyList()
) {

    val random: GameRandom = SpreadScriptedRandom(BLOWN_SPREAD_DEGREES, *angleFractions)
    val rig = MetRig(
        cameraTiles = cameraTiles,
        random = random
    )
    lateinit var zone: SandstormZone

    val time: Float
        get() = rig.time

    init {
        solids.forEach { (x, y, width, height) -> rig.block(x, y, width, height) }
        val blocks = solids.map { (x, y, width, height) -> tileRect(x, y, width, height) }.toTypedArray()
        val leeRects = lees.map { (x, y, width, height) ->
            tileRect(
                x = x,
                y = y,
                width = width,
                height = height,
                name = ShelterField.LEE
            )
        }.toTypedArray()
        val map = tiledMap(mapLayer(ConstKeys.BLOCKS, *blocks), mapLayer(ConstKeys.STORM_SHELTER, *leeRects))
        rig.services.levelState.tiledMapLoadResult = TiledMapLoadResult(map, ObjectMap(), 60, 14, 32, 32)
        rig.placePlayer(28f, 1f)
    }

    /** Spawns and wakes the zone at [offset] s into its cycle (calm 3 s, telegraph 1.5 s, then the gust). */
    fun spawnZone(offset: Float, height: Float = 14f, vararg zoneProps: Pair<String, Any>): SandstormZone {
        zone = SandstormZone(rig.services)
        val spawnProps = props(
            ConstKeys.BOUNDS pairTo GameRectangle(-25f * MET_PPM, 0f, 50f * MET_PPM, height * MET_PPM),
            ConstKeys.PHASE pairTo offset
        ).asStormZone()
        zoneProps.forEach { (key, value) -> spawnProps.put(key, value) }
        zone.spawn(spawnProps) shouldBe true
        rig.engine.update(0f)
        wakeStormZones(rig.services)
        return zone
    }

    fun frame() {
        rig.tick()
        rig.services.events.run()
    }

    fun frames(count: Int) = repeat(count) { frame() }

    /** Steps frames until [done] is true, at most [maxSeconds]. Calls [done] once per frame, so it can count. */
    fun framesUntil(maxSeconds: Float, done: () -> Boolean) {
        val end = rig.time + maxSeconds
        var finished = done()
        while (rig.time < end && !finished) {
            frame()
            finished = done()
        }
        finished shouldBe true
    }

    fun dispose() = rig.dispose()
}
