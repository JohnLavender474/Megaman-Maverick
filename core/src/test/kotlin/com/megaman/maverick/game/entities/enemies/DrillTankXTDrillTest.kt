package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.shapes.Triangle
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.world.body.Fixture
import com.maverick.game.engine.world.body.IFixtureType
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.blocks.CrackableBlock
import com.megaman.maverick.game.entities.blocks.WallCracks
import com.megaman.maverick.game.entities.blocks.wallCracksOf
import com.megaman.maverick.game.entities.explosions.AsteroidExplosion
import com.megaman.maverick.game.entities.projectiles.Rock
import com.megaman.maverick.game.world.body.FixtureType
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.collections.shouldBeIn
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeGreaterThanOrEqual
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.mockk.every
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt

private const val THRUST_DUR = 0.25f
private const val GRIND_DUR = 0.5f
private const val BOUT_DUR = 1f
private const val MAX_THRUST = 32f
private const val BODY_SPRITE_WIDTH = 96f
private const val DRILL_SPRITE_WIDTH = 82f
private const val CONE_LENGTH = 50f
private const val CONE_HEIGHT = 22f
private const val CONE_TIP_Y = 11f
private const val CRACK_SIZE = 32f
private const val CRACK_ART_SIZE = 16
private const val TIME_TOLERANCE = 1e-4f
private const val LEFT_WALL_ID = 10
private const val DRILL_ART_HEIGHT = 11
private const val DRILL_SPIN_FRAMES = 3
private const val DRILL_WARM_DUR = 0.1f
private const val EFFECT_WIDTH = 32f
private const val EFFECT_HEIGHT = 48f
private const val EFFECT_ART_HEIGHT = 24
private const val EFFECT_FRAME_DUR = 0.05f
private const val SPARKS_FRAMES = 10
private const val SPARKS_LOOP_START = 5
private const val GRIT_FRAMES = 5
private const val DRILL_SPIN_REGION_X = 0
private const val DRILL_HOT_REGION_X = 100
private const val SPARKS_REGION_X = 200
private const val GRIT_REGION_X = 300
private const val RIGHT_WALL_ID = 11

private class DrillDeltaSequence(val name: String, val deltas: FloatArray) {
    val maxDelta = deltas.max()
}

private val DRILL_DELTA_SEQUENCES = arrayOf(
    DrillDeltaSequence("30 fps", floatArrayOf(1f / 30f)),
    DrillDeltaSequence("60 fps", floatArrayOf(1f / 60f)),
    DrillDeltaSequence("90 fps", floatArrayOf(1f / 90f)),
    DrillDeltaSequence("mixed", floatArrayOf(1f / 60f, 1f / 30f, 1f / 90f, 1f / 45f, 1f / 60f))
)

private fun DrillTankXT.bodyKey(): String {
    val animator = getComponent(AnimationsComponent::class)!!.getAnimator(DrillTankXT.TAG) as Animator
    return animator.keySupplier(animator.currentKey)!!
}

private fun DrillTankXT.cone(type: IFixtureType): Triangle {
    val fixtures = body.fixtures[type]!!
    for (fixture in fixtures) if ((fixture as Fixture).rawShape is Triangle) return fixture.getShape() as Triangle
    throw IllegalStateException("No cone fixture of type $type")
}

private fun Triangle.vertex(index: Int) = getVertex(index, Vector2())

private fun MetRig.stubDrillTankRegions() {
    val atlas = services.assets.getTextureAtlas(TextureAsset.ENEMIES_1.source)
    val texture = atlas.findRegion("any").texture
    every { atlas.findRegion("DrillTankXT/drill_spin") } returns AtlasRegion(texture, DRILL_SPIN_REGION_X, 0, 41, 33)
    every { atlas.findRegion("DrillTankXT/drill_spin_hot") } returns AtlasRegion(texture, DRILL_HOT_REGION_X, 0, 41, 66)
    every { atlas.findRegion("DrillTankXT/grind_sparks") } returns AtlasRegion(texture, SPARKS_REGION_X, 0, 16, 240)
    every { atlas.findRegion("DrillTankXT/grit_puff") } returns AtlasRegion(texture, GRIT_REGION_X, 0, 16, 120)
}

private fun GameSprite.regionLeft() = (minOf(u, u2) * texture.width).roundToInt()

private class DrawnDrill(
    val tipX: Float,
    val x: Float,
    val maxX: Float,
    val hidden: Boolean,
    val hot: Boolean,
    val hotLevel: Int
)

private fun DrillTankXT.drawnDrill(): DrawnDrill {
    getComponent(SpritesComponent::class)!!.preProcess(0f)
    val drill = sprites["drill_spin"]!!
    val tipX = if (facing == Facing.LEFT) drill.x + drill.width - DRILL_SPRITE_WIDTH else drill.x + DRILL_SPRITE_WIDTH
    val hot = drill.regionLeft() >= DRILL_HOT_REGION_X
    val hotLevel = if (hot) drill.regionY / DRILL_ART_HEIGHT / DRILL_SPIN_FRAMES else -1
    return DrawnDrill(tipX, drill.x, drill.x + drill.width, drill.hidden, hot, hotLevel)
}

private class DrawnEffect(val hidden: Boolean, val frame: Int, val x: Float, val maxX: Float, val y: Float,
                          val height: Float)

private fun DrillTankXT.drawnEffect(key: String, regionX: Int): DrawnEffect {
    getComponent(SpritesComponent::class)!!.preProcess(0f)
    val sprite = sprites[key]!!
    if (!sprite.hidden) sprite.regionLeft() shouldBe regionX
    val frame = if (sprite.hidden) -1 else sprite.regionY / EFFECT_ART_HEIGHT
    return DrawnEffect(sprite.hidden, frame, sprite.x, sprite.x + sprite.width, sprite.y, sprite.height)
}

private fun sparksFrameOf(frame: Int) =
    if (frame < SPARKS_FRAMES) frame
    else SPARKS_LOOP_START + (frame - SPARKS_LOOP_START) % (SPARKS_FRAMES - SPARKS_LOOP_START)

private fun liveAsteroidExplosions() = MegaGameEntities.getOfTag(AsteroidExplosion.TAG).size

private fun liveRocks() = MegaGameEntities.getOfTag(Rock.TAG).size

private fun DrillTankXT.thrustOf(tipX: Float) =
    if (facing == Facing.LEFT) body.getMaxX() - BODY_SPRITE_WIDTH - tipX else tipX - body.getX() - BODY_SPRITE_WIDTH

private fun CrackableBlock.crackSprite(): GameSprite {
    getComponent(SpritesComponent::class)!!.preProcess(0f)
    return sprites["crack_0"]!!
}

private fun GameSprite.growthFrame() = regionY / CRACK_ART_SIZE

private class DrillFrame(
    val time: Float,
    val key: String,
    val facing: Facing,
    val thrust: Float,
    val drill: DrawnDrill,
    val damagerTip: Vector2,
    val damagerTop: Vector2,
    val damagerBottom: Vector2,
    val shieldTip: Vector2,
    val bodyY: Float,
    val sparks: DrawnEffect,
    val grit: DrawnEffect,
    val asteroidExplosions: Int,
    val rocks: Int
)

private class Bout(val facing: Facing, val frames: Array<DrillFrame>, val endTime: Float, val endKey: String,
                   val endFacing: Facing)

class DrillTankXTDrillTest : DescribeSpec({

    lateinit var rig: MetRig
    var time = 0f
    var frame = 0

    fun newRig() = MetRig(cameraTiles = 400f).also { it.stubDrillTankRegions() }

    beforeEach {
        rig = newRig()
        time = 0f
        frame = 0
    }

    afterEach { rig.dispose() }

    fun freshRig() {
        rig.dispose()
        rig = newRig()
        time = 0f
        frame = 0
    }

    fun step(sequence: DrillDeltaSequence): Float {
        val delta = sequence.deltas[frame % sequence.deltas.size]
        rig.engine.update(delta)
        time += delta
        frame++
        return delta
    }

    fun stepUntil(sequence: DrillDeltaSequence, maxSeconds: Float, done: () -> Boolean): Boolean {
        val end = time + maxSeconds
        while (time < end) {
            if (done()) return true
            step(sequence)
        }
        return done()
    }

    fun floor() = rig.block(-30f, -1f, 80f, 1f)

    fun crackable(x: Float, y: Float, width: Float, height: Float, id: Int?): CrackableBlock {
        val block = CrackableBlock(rig.services)
        val spawnProps = props(
            ConstKeys.BOUNDS pairTo GameRectangle(x * MET_PPM, y * MET_PPM, width * MET_PPM, height * MET_PPM)
        )
        if (id != null) spawnProps.put(ConstKeys.ID, id)
        block.spawn(spawnProps) shouldBe true
        return block
    }

    fun tank(centerX: Float): DrillTankXT {
        val tank = MegaEntityFactory.fetch(DrillTankXT::class)!!
        tank.spawn(
            props(
                ConstKeys.ID pairTo 1,
                ConstKeys.BOUNDS pairTo GameRectangle((centerX - 1f) * MET_PPM, 0f, 2f * MET_PPM, 1.5f * MET_PPM),
                ConstKeys.CULL_OUT_OF_BOUNDS pairTo false,
                ConstKeys.CULL_EVENTS pairTo false
            )
        ) shouldBe true
        rig.engine.update(0f)
        return tank
    }

    fun playerRightEdgeAt(x: Float) = rig.placePlayer(x - rig.playerBody.getWidth() / MET_PPM, 0f)

    fun playerLeftEdgeAt(x: Float) = rig.placePlayer(x, 0f)

    fun playerBounds() = rig.playerBody.getBounds(GameRectangle())

    fun recordFrame(tank: DrillTankXT, drillTime: Float): DrillFrame {
        val drill = tank.drawnDrill()
        val damager = tank.cone(FixtureType.DAMAGER)
        return DrillFrame(
            drillTime,
            tank.bodyKey(),
            tank.facing,
            tank.thrustOf(drill.tipX),
            drill,
            damager.vertex(0),
            damager.vertex(1),
            damager.vertex(2),
            tank.cone(FixtureType.SHIELD).vertex(0),
            tank.body.getY(),
            tank.drawnEffect("grind_sparks", SPARKS_REGION_X),
            tank.drawnEffect("grit_puff", GRIT_REGION_X),
            liveAsteroidExplosions(),
            liveRocks()
        )
    }

    fun nextBout(
        sequence: DrillDeltaSequence,
        tank: DrillTankXT,
        onFrame: (DrillFrame) -> Unit = {}
    ): Bout {
        stepUntil(sequence, 12f) { tank.bodyKey() == "drill" } shouldBe true
        val facing = tank.facing
        val frames = Array<DrillFrame>()
        var drillTime = 0f
        frames.add(recordFrame(tank, drillTime).also(onFrame))
        while (tank.bodyKey() == "drill") {
            drillTime += step(sequence)
            if (tank.bodyKey() != "drill") break
            frames.add(recordFrame(tank, drillTime).also(onFrame))
            if (drillTime > BOUT_DUR + 1f) break
        }
        return Bout(facing, frames, drillTime, tank.bodyKey(), tank.facing)
    }

    fun wallScene(facing: Facing): DrillTankXT {
        floor()
        crackable(-2f, 0f, 2f, 3f, LEFT_WALL_ID)
        crackable(8f, 0f, 2f, 3f, RIGHT_WALL_ID)
        if (facing == Facing.LEFT) rig.placePlayer(-1.5f, 3f) else rig.placePlayer(8.5f, 3f)
        return tank(4f)
    }

    fun postScene(facing: Facing, playerGap: Float): DrillTankXT {
        floor()
        return if (facing == Facing.LEFT) {
            rig.block(-0.25f, 0f, 0.25f, 12f)
            playerRightEdgeAt(-0.25f - playerGap)
            tank(2f)
        } else {
            rig.block(8f, 0f, 0.25f, 12f)
            playerLeftEdgeAt(8.25f + playerGap)
            tank(6f)
        }
    }

    describe("the drill thrust") {
        for (sequence in DRILL_DELTA_SEQUENCES) for (facing in listOf(Facing.LEFT, Facing.RIGHT)) {
            it("goes out 32 px in 0.25 s, grinds, comes back, then the tank turns ($facing, ${sequence.name})") {
                val tank = wallScene(facing)
                val bout = nextBout(sequence, tank)
                bout.facing shouldBe facing
                val frames = bout.frames
                frames[0].thrust shouldBe (0f plusOrMinus 0.01f)
                var last = -1f
                var maxInGrind = 0f
                var inPullBack = false
                for (index in 0 until frames.size) {
                    val f = frames[index]
                    withClue("t=${f.time} thrust=${f.thrust}") {
                        f.facing shouldBe facing
                        f.key shouldBe "drill"
                        when {
                            f.time < THRUST_DUR - TIME_TOLERANCE -> {
                                f.thrust shouldBeLessThan MAX_THRUST
                                f.thrust shouldBeGreaterThanOrEqual last
                                last = f.thrust
                            }
                            f.time < THRUST_DUR + GRIND_DUR - TIME_TOLERANCE -> {
                                f.thrust shouldBeIn listOf(MAX_THRUST - 2f, MAX_THRUST)
                                if (f.time >= THRUST_DUR - TIME_TOLERANCE && f.time < THRUST_DUR + 0.1f)
                                    maxInGrind = maxOf(maxInGrind, f.thrust)
                                last = f.thrust
                            }
                            f.time > THRUST_DUR + GRIND_DUR + TIME_TOLERANCE -> {
                                if (!inPullBack) last = MAX_THRUST
                                inPullBack = true
                                f.thrust shouldBeLessThanOrEqual last
                                last = f.thrust
                            }
                        }
                    }
                }
                maxInGrind shouldBe MAX_THRUST
                frames[frames.size - 1].time shouldBeLessThan BOUT_DUR + TIME_TOLERANCE
                bout.endTime shouldBeGreaterThanOrEqual BOUT_DUR - TIME_TOLERANCE
                bout.endTime shouldBeLessThan BOUT_DUR + sequence.maxDelta + TIME_TOLERANCE
                bout.endKey shouldBe "move"
                bout.endFacing shouldNotBe facing
                tank.thrustOf(tank.drawnDrill().tipX) shouldBe (0f plusOrMinus 0.01f)
            }
        }

        it("draws no drill column past the wall face") {
            for (facing in listOf(Facing.LEFT, Facing.RIGHT)) {
                freshRig()
                val tank = wallScene(facing)
                val faceX = if (facing == Facing.LEFT) 0f else 8f * MET_PPM
                tank.drawnDrill().let { it.maxX - it.x } shouldBe DRILL_SPRITE_WIDTH
                val bout = nextBout(DRILL_DELTA_SEQUENCES[1], tank)
                for (index in 0 until bout.frames.size) {
                    val f = bout.frames[index]
                    withClue("$facing t=${f.time}") {
                        if (facing == Facing.LEFT) f.drill.x shouldBeGreaterThanOrEqual faceX
                        else f.drill.maxX shouldBeLessThanOrEqual faceX
                    }
                }
            }
        }
    }

    describe("the grind effects") {
        for (sequence in DRILL_DELTA_SEQUENCES) for (facing in listOf(Facing.LEFT, Facing.RIGHT)) {
            it("show the hot drill only in the grind and the first 0.1 s of the pull back ($facing, ${sequence.name})") {
                val tank = wallScene(facing)
                val bout = nextBout(sequence, tank)
                var warm = 0
                var hot = 0
                var coolDown = 0
                for (index in 0 until bout.frames.size) {
                    val f = bout.frames[index]
                    val grind = f.time - THRUST_DUR
                    withClue("t=${f.time}") {
                        when {
                            grind < -TIME_TOLERANCE -> f.drill.hot.shouldBeFalse()
                            grind > TIME_TOLERANCE && grind < DRILL_WARM_DUR - TIME_TOLERANCE -> {
                                f.drill.hot.shouldBeTrue()
                                f.drill.hotLevel shouldBe 0
                                warm++
                            }
                            grind > DRILL_WARM_DUR + TIME_TOLERANCE && grind < GRIND_DUR - TIME_TOLERANCE -> {
                                f.drill.hot.shouldBeTrue()
                                f.drill.hotLevel shouldBe 1
                                hot++
                            }
                            grind > GRIND_DUR + TIME_TOLERANCE &&
                                grind < GRIND_DUR + DRILL_WARM_DUR - TIME_TOLERANCE -> {
                                f.drill.hot.shouldBeTrue()
                                f.drill.hotLevel shouldBe 0
                                coolDown++
                            }
                            grind > GRIND_DUR + DRILL_WARM_DUR + TIME_TOLERANCE -> f.drill.hot.shouldBeFalse()
                        }
                    }
                }
                warm shouldBeGreaterThan 0
                hot shouldBeGreaterThan 0
                coolDown shouldBeGreaterThan 0
                tank.drawnDrill().hot.shouldBeFalse()
            }

            it("play the sparks and the grit puffs only in the grind, at the frames of the grind time " +
                "($facing, ${sequence.name})") {
                val tank = wallScene(facing)
                val bout = nextBout(sequence, tank)
                var checked = 0
                for (index in 0 until bout.frames.size) {
                    val f = bout.frames[index]
                    val grind = f.time - THRUST_DUR
                    withClue("t=${f.time}") {
                        when {
                            grind > TIME_TOLERANCE && grind < GRIND_DUR - TIME_TOLERANCE -> {
                                f.sparks.hidden.shouldBeFalse()
                                f.grit.hidden.shouldBeFalse()
                                val low = floor((grind - TIME_TOLERANCE) / EFFECT_FRAME_DUR).toInt()
                                val high = floor((grind + TIME_TOLERANCE) / EFFECT_FRAME_DUR).toInt()
                                f.sparks.frame shouldBeIn listOf(sparksFrameOf(low), sparksFrameOf(high))
                                f.grit.frame shouldBeIn listOf(low % GRIT_FRAMES, high % GRIT_FRAMES)
                                checked++
                            }
                            grind < -TIME_TOLERANCE || grind > GRIND_DUR + TIME_TOLERANCE -> {
                                f.sparks.hidden.shouldBeTrue()
                                f.grit.hidden.shouldBeTrue()
                            }
                        }
                    }
                }
                checked shouldBeGreaterThan 10
            }

            it("draw no effect past the wall face and spawn no AsteroidExplosion ($facing, ${sequence.name})") {
                val tank = wallScene(facing)
                val faceX = if (facing == Facing.LEFT) 0f else 8f * MET_PPM
                val bout = nextBout(sequence, tank)
                var shown = 0
                var maxRocks = 0
                for (index in 0 until bout.frames.size) {
                    val f = bout.frames[index]
                    withClue("t=${f.time}") {
                        f.asteroidExplosions shouldBe 0
                        maxRocks = maxOf(maxRocks, f.rocks)
                        for (effect in listOf(f.sparks, f.grit)) if (!effect.hidden) {
                            shown++
                            effect.maxX - effect.x shouldBe EFFECT_WIDTH
                            effect.height shouldBe EFFECT_HEIGHT
                            effect.y shouldBe (0f plusOrMinus 0.01f)
                            if (facing == Facing.LEFT) effect.x shouldBe (faceX plusOrMinus 0.01f)
                            else effect.maxX shouldBe (faceX plusOrMinus 0.01f)
                        }
                    }
                }
                shown shouldBeGreaterThan 0
                maxRocks shouldBeGreaterThan 0
            }
        }
    }

    describe("the drill damager and shield") {
        for (sequence in DRILL_DELTA_SEQUENCES) for (facing in listOf(Facing.LEFT, Facing.RIGHT)) {
            it("are one cone, 50 x 22 px, at the drawn tip, mirrored by facing ($facing, ${sequence.name})") {
                val tank = wallScene(facing)
                val bout = nextBout(sequence, tank)
                for (index in 0 until bout.frames.size) {
                    val f = bout.frames[index]
                    withClue("t=${f.time}") {
                        f.damagerTip.x shouldBe (f.drill.tipX plusOrMinus 0.01f)
                        f.damagerTip.y shouldBe (f.bodyY + CONE_TIP_Y plusOrMinus 0.01f)
                        val baseX = f.drill.tipX - facing.value * CONE_LENGTH
                        f.damagerTop.x shouldBe (baseX plusOrMinus 0.01f)
                        f.damagerTop.y shouldBe (f.bodyY + CONE_HEIGHT plusOrMinus 0.01f)
                        f.damagerBottom.x shouldBe (baseX plusOrMinus 0.01f)
                        f.damagerBottom.y shouldBe (f.bodyY plusOrMinus 0.01f)
                        f.shieldTip shouldBe f.damagerTip
                    }
                }
            }
        }

        for (facing in listOf(Facing.LEFT, Facing.RIGHT)) {
            it("reach a player body behind a thin wall at full thrust, not at rest ($facing)") {
                val tank = postScene(facing, playerGap = 0f)
                var restOverlaps = false
                var fullOverlaps = false
                var maxThrust = 0f
                nextBout(DRILL_DELTA_SEQUENCES[1], tank) { f ->
                    val overlaps = tank.cone(FixtureType.DAMAGER).overlaps(playerBounds())
                    maxThrust = maxOf(maxThrust, f.thrust)
                    if (f.thrust < 0.5f) restOverlaps = restOverlaps || overlaps
                    if (f.thrust > MAX_THRUST - 0.5f) fullOverlaps = fullOverlaps || overlaps
                }
                withClue("max thrust $maxThrust, player body ${playerBounds()}") {
                    restOverlaps.shouldBeFalse()
                    fullOverlaps.shouldBeTrue()
                }
            }

            it("do not reach a player 2 tiles behind the thin wall ($facing)") {
                val tank = postScene(facing, playerGap = 2f)
                nextBout(DRILL_DELTA_SEQUENCES[1], tank) {
                    tank.cone(FixtureType.DAMAGER).overlaps(playerBounds()).shouldBeFalse()
                }
            }

            it("send back a shot that hits the cone past the thin wall ($facing)") {
                val tank = postScene(facing, playerGap = 3f)
                val sequence = DRILL_DELTA_SEQUENCES[1]
                stepUntil(sequence, 12f) { tank.bodyKey() == "drill" } shouldBe true
                var drillTime = 0f
                while (drillTime < THRUST_DUR + 0.02f) drillTime += step(sequence)
                val shotDirection = if (facing == Facing.LEFT) 1f else -1f
                val startX = if (facing == Facing.LEFT) -3f else 11f
                val shot = rig.bullet(startX, CONE_TIP_Y / MET_PPM, shotDirection)
                val tankHealth = tank.getCurrentHealth()
                var bounced = false
                while (drillTime < THRUST_DUR + GRIND_DUR - 0.02f) {
                    drillTime += step(sequence)
                    if (!shot.existenceState.liveNow) break
                    if (shot.body.physics.velocity.x * shotDirection < 0f) bounced = true
                }
                bounced.shouldBeTrue()
                tank.getCurrentHealth() shouldBe tankHealth
            }
        }
    }

    describe("the wall cracks") {
        for (sequence in DRILL_DELTA_SEQUENCES) {
            it("grow 1, 2, 3 at one spot, stop at 3, and each wall keeps its own (${sequence.name})") {
                val tank = wallScene(Facing.LEFT)
                val cracks = rig.services.levelState.wallCracksOf(LEFT_WALL_ID).cracks
                val rightCracks = rig.services.levelState.wallCracksOf(RIGHT_WALL_ID).cracks
                var leftBouts = 0
                while (leftBouts < 4) {
                    val bout = nextBout(sequence, tank)
                    if (bout.facing != Facing.LEFT) continue
                    leftBouts++
                    withClue("left bout $leftBouts") {
                        cracks.size shouldBe 1
                        cracks[0].stage shouldBe min(leftBouts, WallCracks.MAX_STAGE)
                        cracks[0].faceX shouldBe 0f
                        cracks[0].floorY shouldBe (0f plusOrMinus 0.01f)
                        cracks[0].drilledFromLeft.shouldBeFalse()
                        cracks[0].growing.shouldBeFalse()
                    }
                }
                rightCracks.size shouldBe 1
                rightCracks[0].faceX shouldBe 8f * MET_PPM
                rightCracks[0].drilledFromLeft.shouldBeTrue()
                rightCracks[0].stage shouldBeGreaterThanOrEqual 2
            }
        }

        it("start a new crack more than 0.5 tile from a crack, and advance one within it") {
            val cracks = WallCracks()
            cracks.drill(0f, 0f, drilledFromLeft = true).shouldNotBeNull().stage shouldBe 1
            cracks.drill(0f, 0.6f * MET_PPM, drilledFromLeft = true).shouldNotBeNull().stage shouldBe 1
            cracks.drill(0f, 0.4f * MET_PPM, drilledFromLeft = true).shouldNotBeNull().stage shouldBe 2
            cracks.drill(0f, 0f, drilledFromLeft = false).shouldNotBeNull().stage shouldBe 1
            cracks.cracks.size shouldBe 3
            cracks.drill(0f, 0f, drilledFromLeft = true).shouldNotBeNull().stage shouldBe 3
            cracks.drill(0f, 0f, drilledFromLeft = true).shouldBeNull()
            cracks.cracks[0].stage shouldBe 3
            cracks.cracks.size shouldBe 3
        }

        it("keep one store per block id under the CrackableBlock key") {
            val store = rig.services.levelState.wallCracksOf(7)
            rig.services.levelState.wallCracksOf(7) shouldBe store
            rig.services.levelState.objectData["${CrackableBlock.TAG}/7"] shouldBe store
        }

        for (facing in listOf(Facing.LEFT, Facing.RIGHT)) {
            it("are not made in a plain block or a crackable block with no id, and the drill still drills ($facing)") {
                floor()
                rig.block(-2f, 0f, 2f, 3f)
                val noId = crackable(8f, 0f, 2f, 3f, id = null)
                if (facing == Facing.LEFT) rig.placePlayer(-1.5f, 3f) else rig.placePlayer(8.5f, 3f)
                val tank = tank(4f)
                for (bout in 0 until 2) {
                    val frames = nextBout(DRILL_DELTA_SEQUENCES[1], tank).frames
                    var max = 0f
                    for (index in 0 until frames.size) max = maxOf(max, frames[index].thrust)
                    max shouldBe MAX_THRUST
                }
                rig.services.levelState.objectData.size shouldBe 0
                noId.crackSprite().hidden.shouldBeTrue()
            }
        }

        it("are drawn again by a crackable block that is culled and spawned again with the same id") {
            floor()
            val wall = crackable(-2f, 0f, 2f, 3f, LEFT_WALL_ID)
            rig.placePlayer(-1.5f, 3f)
            val tank = tank(4f)
            nextBout(DRILL_DELTA_SEQUENCES[1], tank)
            wall.destroy()
            rig.engine.update(0f)
            wall.existenceState.liveNow.shouldBeFalse()
            wall.spawn(
                props(
                    ConstKeys.ID pairTo LEFT_WALL_ID,
                    ConstKeys.BOUNDS pairTo GameRectangle(-2f * MET_PPM, 0f, 2f * MET_PPM, 3f * MET_PPM)
                )
            ) shouldBe true
            rig.engine.update(0f)
            val sprite = wall.crackSprite()
            sprite.hidden.shouldBeFalse()
            sprite.x shouldBe -CRACK_SIZE
            sprite.y shouldBe (0f plusOrMinus 0.01f)
            sprite.isFlipX.shouldBeTrue()
            sprite.growthFrame() shouldBe 4
        }

        for (sequence in DRILL_DELTA_SEQUENCES) {
            it("show the growth frame of the grind time, then the resting stage (${sequence.name})") {
                floor()
                val wall = crackable(-2f, 0f, 2f, 3f, LEFT_WALL_ID)
                crackable(8f, 0f, 2f, 3f, RIGHT_WALL_ID)
                rig.placePlayer(-1.5f, 3f)
                val tank = tank(4f)
                var leftBouts = 0
                while (leftBouts < 3) {
                    val stageBefore = rig.services.levelState.wallCracksOf(LEFT_WALL_ID).cracks.let {
                        if (it.isEmpty) 0 else it[0].stage
                    }
                    var checked = 0
                    val bout = nextBout(sequence, tank) { f ->
                        if (f.facing != Facing.LEFT) return@nextBout
                        val sprite = wall.crackSprite()
                        withClue("bout ${leftBouts + 1} t=${f.time}") {
                            val grind = f.time - THRUST_DUR
                            when {
                                grind < -TIME_TOLERANCE ->
                                    if (stageBefore == 0) sprite.hidden.shouldBeTrue()
                                    else sprite.growthFrame() shouldBe 4

                                grind > TIME_TOLERANCE && grind < GRIND_DUR - TIME_TOLERANCE -> {
                                    sprite.hidden.shouldBeFalse()
                                    val low = min(floor((grind - TIME_TOLERANCE) / 0.1f).toInt(), 4)
                                    val high = min(floor((grind + TIME_TOLERANCE) / 0.1f).toInt(), 4)
                                    sprite.growthFrame() shouldBeIn listOf(low, high)
                                    checked++
                                }

                                grind > GRIND_DUR + TIME_TOLERANCE -> sprite.growthFrame() shouldBe 4
                            }
                        }
                    }
                    if (bout.facing != Facing.LEFT) continue
                    leftBouts++
                    checked shouldBeGreaterThan 3
                    wall.crackSprite().growthFrame() shouldBe 4
                }
            }
        }

        it("show the resting stage at once when the tank dies in the grind") {
            floor()
            val wall = crackable(-2f, 0f, 2f, 3f, LEFT_WALL_ID)
            rig.placePlayer(-1.5f, 3f)
            val tank = tank(4f)
            val sequence = DRILL_DELTA_SEQUENCES[1]
            stepUntil(sequence, 12f) { tank.bodyKey() == "drill" } shouldBe true
            var drillTime = 0f
            while (drillTime < THRUST_DUR + 0.15f) drillTime += step(sequence)
            wall.crackSprite().growthFrame() shouldBe 1
            tank.destroy()
            rig.engine.update(0f)
            val crack = rig.services.levelState.wallCracksOf(LEFT_WALL_ID).cracks[0]
            crack.growing.shouldBeFalse()
            crack.stage shouldBe 1
            wall.crackSprite().growthFrame() shouldBe 4
            tank.drawnEffect("grind_sparks", SPARKS_REGION_X).hidden.shouldBeTrue()
            tank.drawnEffect("grit_puff", GRIT_REGION_X).hidden.shouldBeTrue()
            tank.drawnDrill().hot.shouldBeFalse()
        }
    }
})
