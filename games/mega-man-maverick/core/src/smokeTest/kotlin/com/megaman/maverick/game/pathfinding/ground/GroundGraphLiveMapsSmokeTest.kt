package com.megaman.maverick.game.pathfinding.ground

import com.badlogic.gdx.ApplicationAdapter
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.assets.loaders.resolvers.InternalFileHandleResolver
import com.badlogic.gdx.backends.headless.HeadlessApplication
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.maps.tiled.TmxMapLoader
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.megaman.constants.MegamanValues
import com.megaman.maverick.game.levels.MaverickLevels
import com.megaman.maverick.game.titles.MaverickTitle
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.mockk.mockk

class GroundGraphLiveMapsSmokeTest : DescribeSpec({

    lateinit var application: HeadlessApplication

    beforeSpec {
        application = HeadlessApplication(object : ApplicationAdapter() {})
        val gl = mockk<GL20>(relaxed = true)
        Gdx.gl = gl
        Gdx.gl20 = gl
    }

    afterSpec { application.exit() }

    describe("GroundGraphBuilder on the live map of each level") {
        val loader = TmxMapLoader(InternalFileHandleResolver())
        val report = StringBuilder("level,map,buildMillis,nodes,links\n")
        var maxMillis = 0.0
        var maxLevel = ""
        var totalNodes = 0L
        var totalLinks = 0L

        MaverickLevels.all.values().forEach { level ->
            it("builds a graph with nodes for ${level.name}") {
                val map = loader.load(level.source)
                try {
                    val worldWidth = map.properties["width"] as Int
                    val worldHeight = map.properties["height"] as Int
                    val start = System.nanoTime()
                    val graph = GroundGraphBuilder.build(
                        layers = map.layers,
                        worldWidth = worldWidth,
                        worldHeight = worldHeight,
                        cellSize = ConstVals.PPM.toFloat(),
                        profile = MegamanValues.GROUND_MOVE_PROFILE,
                        titleNames = MaverickTitle.groundGraphObjectNames
                    )
                    val millis = (System.nanoTime() - start) / 1_000_000.0
                    report.append("${level.name},${level.tmxMapSource},${"%.2f".format(millis)},")
                        .append("${graph.nodeCount},${graph.links.size}\n")
                    if (millis > maxMillis) {
                        maxMillis = millis
                        maxLevel = level.name
                    }
                    totalNodes += graph.nodeCount
                    totalLinks += graph.links.size
                    withClue("ground graph nodes of ${level.name} (${level.tmxMapSource})") {
                        graph.nodeCount shouldBeGreaterThan 0
                    }
                } finally {
                    map.dispose()
                }
            }
        }

        it("prints the build times and the graph sizes") {
            report.append("max,$maxLevel,${"%.2f".format(maxMillis)},,\n")
            report.append("total,,,$totalNodes,$totalLinks\n")
            println(report)
        }
    }
})
