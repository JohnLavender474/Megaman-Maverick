package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.enums.Facing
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
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.blocks.CrackMasks
import com.megaman.maverick.game.entities.blocks.CrackableBlock
import com.megaman.maverick.game.entities.blocks.DrillableBlock
import com.megaman.maverick.game.entities.blocks.DrillableBlockCrackKind
import com.megaman.maverick.game.entities.blocks.WallCrack
import com.megaman.maverick.game.entities.blocks.WallCracks
import com.megaman.maverick.game.entities.blocks.drillableBlockDamageOf
import com.megaman.maverick.game.entities.blocks.wallCracksOf
import com.megaman.maverick.game.entities.decorations.FallingPiece
import com.megaman.maverick.game.entities.explosions.AsteroidExplosion
import com.megaman.maverick.game.entities.projectiles.Rock
import com.megaman.maverick.game.world.body.FixtureType
import com.badlogic.gdx.utils.ObjectMap
import com.megaman.maverick.game.DELTA_SEQUENCES
import com.megaman.maverick.game.DeltaSequence
import com.megaman.maverick.game.DeltaSequenceStepper
import io.kotest.assertions.throwables.shouldThrow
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
import io.kotest.matchers.ints.shouldBeLessThan
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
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
private const val HOUSING_WIDTH = 14f
private const val HOUSING_HEIGHT = 22f
private const val HOUSING_ART_HEIGHT = 11
private const val HOUSING_FRAMES = 7
private const val RIGHT_WALL_ID = 11
private const val SEE_THROUGH_MAX_DEPTH = 16
private val DRILLABLE_CHUNKS = listOf(
    "DrillableBlock/chunk_large", "DrillableBlock/chunk_medium", "DrillableBlock/chunk_small",
    "DrillableBlock/chunk_small", "DrillableBlock/chunk_pebble", "DrillableBlock/chunk_pebble",
    "DrillableBlock/chunk_grit", "DrillableBlock/chunk_grit"
)

private fun DrillTankXT.bodyKey() = animationKey(DrillTankXT.TAG)

private fun DrillTankXT.cone(type: IFixtureType): Triangle {
    val fixtures = body.fixtures[type]!!
    for (fixture in fixtures) if ((fixture as Fixture).rawShape is Triangle) return fixture.getShape() as Triangle
    throw IllegalStateException("No cone fixture of type $type")
}

private fun Triangle.vertex(index: Int) = getVertex(
    vertexIndex = index,
    pos = Vector2()
)

private fun GameSprite.regionLeft() = (minOf(u, u2) * texture.width).roundToInt()

private class DrawnDrill(
    val tipX: Float,
    val x: Float,
    val maxX: Float,
    val hidden: Boolean,
    val drillIsHot: Boolean,
    val hotLevel: Int
)

private fun DrillTankXT.preProcessSprites() = getComponent(SpritesComponent::class)!!.preProcess(0f)

private fun DrillTankXT.drawnDrill(preProcess: Boolean = true): DrawnDrill {
    if (preProcess) preProcessSprites()
    val drill = sprites["drill_spin"]!!
    val tipX = if (facing == Facing.LEFT) drill.x + drill.width - DRILL_SPRITE_WIDTH else drill.x + DRILL_SPRITE_WIDTH
    val drillIsHot = drill.regionLeft() >= DRILL_HOT_REGION_X
    val hotLevel = if (drillIsHot) drill.regionY / DRILL_ART_HEIGHT / DRILL_SPIN_FRAMES else -1
    return DrawnDrill(
        tipX = tipX,
        x = drill.x,
        maxX = drill.x + drill.width,
        hidden = drill.hidden,
        drillIsHot = drillIsHot,
        hotLevel = hotLevel
    )
}

private class DrawnEffect(
    val hidden: Boolean,
    val frame: Int,
    val x: Float,
    val maxX: Float,
    val y: Float,
    val height: Float
)

private fun DrillTankXT.drawnEffect(key: String, regionX: Int, preProcess: Boolean = true): DrawnEffect {
    if (preProcess) preProcessSprites()
    val sprite = sprites[key]!!
    if (!sprite.hidden) sprite.regionLeft() shouldBe regionX
    val frame = if (sprite.hidden) -1 else sprite.regionY / EFFECT_ART_HEIGHT
    return DrawnEffect(
        hidden = sprite.hidden,
        frame = frame,
        x = sprite.x,
        maxX = sprite.x + sprite.width,
        y = sprite.y,
        height = sprite.height
    )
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

private class SeeThroughPiece(val x: Float, val maxX: Float, val y: Float, val height: Float)

private fun DrillTankXT.seeThroughPieces(preProcess: Boolean = true): Array<SeeThroughPiece> {
    if (preProcess) preProcessSprites()
    val pieces = Array<SeeThroughPiece>()
    var index = 0
    while (true) {
        val sprite = sprites["see_through_$index"] ?: break
        if (!sprite.hidden) pieces.add(
            SeeThroughPiece(
                x = sprite.x,
                maxX = sprite.x + sprite.width,
                y = sprite.y,
                height = sprite.height
            )
        )
        index++
    }
    return pieces
}

private fun drillableCellId(column: Int, row: Int) = 1000 + (column + 100) * 10 + row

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
    lateinit var stepper: DeltaSequenceStepper

    fun newRig() = MetRig(cameraTiles = 400f).also { it.services.stubDrillTankRegions() }

    beforeEach {
        rig = newRig()
        stepper = DeltaSequenceStepper(rig.engine)
    }

    afterEach { rig.dispose() }

    fun freshRig() {
        rig.dispose()
        rig = newRig()
        stepper = DeltaSequenceStepper(rig.engine)
    }

    fun floor() = rig.block(
        x = -30f,
        y = -1f,
        width = 80f,
        height = 1f
    )

    fun crackable(x: Float, y: Float, width: Float, height: Float, id: Int): CrackableBlock {
        val block = CrackableBlock(rig.services)
        block.spawn(
            props(
                ConstKeys.ID pairTo id,
                ConstKeys.BOUNDS pairTo GameRectangle(
                    x = x * MET_PPM,
                    y = y * MET_PPM,
                    width = width * MET_PPM,
                    height = height * MET_PPM
                )
            )
        ) shouldBe true
        return block
    }

    fun tank(centerX: Float): DrillTankXT {
        val tank = MegaEntityFactory.fetch(DrillTankXT::class)!!
        tank.spawn(
            props(
                ConstKeys.ID pairTo 1,
                ConstKeys.BOUNDS pairTo GameRectangle(
                    x = (centerX - 1f) * MET_PPM,
                    y = 0f,
                    width = 2f * MET_PPM,
                    height = 1.5f * MET_PPM
                ),
                ConstKeys.CULL_OUT_OF_BOUNDS pairTo false,
                ConstKeys.CULL_EVENTS pairTo false
            )
        ) shouldBe true
        rig.engine.update(0f)
        return tank
    }

    fun playerRightEdgeAt(x: Float) = rig.placePlayer(
        x = x - rig.playerBody.getWidth() / MET_PPM,
        y = 0f
    )

    fun playerLeftEdgeAt(x: Float) = rig.placePlayer(
        x = x,
        y = 0f
    )

    fun playerBounds() = rig.playerBody.getBounds(GameRectangle())

    fun recordFrame(tank: DrillTankXT, drillTime: Float): DrillFrame {
        tank.preProcessSprites()
        val drill = tank.drawnDrill(preProcess = false)
        val damager = tank.cone(FixtureType.DAMAGER)
        return DrillFrame(
            time = drillTime,
            key = tank.bodyKey(),
            facing = tank.facing,
            thrust = tank.thrustOf(drill.tipX),
            drill = drill,
            damagerTip = damager.vertex(0),
            damagerTop = damager.vertex(1),
            damagerBottom = damager.vertex(2),
            shieldTip = tank.cone(FixtureType.SHIELD).vertex(0),
            bodyY = tank.body.getY(),
            sparks = tank.drawnEffect(
                key = "grind_sparks",
                regionX = SPARKS_REGION_X,
                preProcess = false
            ),
            grit = tank.drawnEffect(
                key = "grit_puff",
                regionX = GRIT_REGION_X,
                preProcess = false
            ),
            asteroidExplosions = liveAsteroidExplosions(),
            rocks = liveRocks()
        )
    }

    fun nextBout(
        sequence: DeltaSequence,
        tank: DrillTankXT,
        onFrame: (DrillFrame) -> Unit = {}
    ): Bout {
        stepper.stepUntil(
            sequence = sequence,
            maxSeconds = 12f
        ) { tank.bodyKey() == "drill" } shouldBe true
        val facing = tank.facing
        val frames = Array<DrillFrame>()
        var drillTime = 0f
        frames.add(
            recordFrame(
                tank = tank,
                drillTime = drillTime
            ).also(onFrame)
        )
        while (tank.bodyKey() == "drill") {
            drillTime += stepper.step(sequence)
            if (tank.bodyKey() != "drill") break
            frames.add(
                recordFrame(
                    tank = tank,
                    drillTime = drillTime
                ).also(onFrame)
            )
            if (drillTime > BOUT_DUR + 1f) break
        }
        return Bout(
            facing = facing,
            frames = frames,
            endTime = drillTime,
            endKey = tank.bodyKey(),
            endFacing = tank.facing
        )
    }

    fun wallScene(facing: Facing): DrillTankXT {
        floor()
        crackable(
            x = -2f,
            y = 0f,
            width = 2f,
            height = 3f,
            id = LEFT_WALL_ID
        )
        crackable(
            x = 8f,
            y = 0f,
            width = 2f,
            height = 3f,
            id = RIGHT_WALL_ID
        )
        rig.placePlayer(
            x = if (facing == Facing.LEFT) -1.5f else 8.5f,
            y = 3f
        )
        return tank(4f)
    }

    fun postScene(facing: Facing, playerGap: Float): DrillTankXT {
        floor()
        return if (facing == Facing.LEFT) {
            rig.block(
                x = -0.25f,
                y = 0f,
                width = 0.25f,
                height = 12f
            )
            playerRightEdgeAt(-0.25f - playerGap)
            tank(2f)
        } else {
            rig.block(
                x = 8f,
                y = 0f,
                width = 0.25f,
                height = 12f
            )
            playerLeftEdgeAt(8.25f + playerGap)
            tank(6f)
        }
    }

    describe("the drill thrust") {
        for (sequence in DELTA_SEQUENCES) for (facing in listOf(Facing.LEFT, Facing.RIGHT)) {
            it("goes out 32 px in 0.25 s, grinds, comes back, then the tank turns ($facing, ${sequence.name})") {
                val tank = wallScene(facing)
                val bout = nextBout(
                    sequence = sequence,
                    tank = tank
                )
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

        for (facing in listOf(Facing.LEFT, Facing.RIGHT)) {
            it("shows the housing over the drill from thrust 1 art px, frame min(t, 7) - 1, fixed to the body ($facing)") {
                val tank = wallScene(facing)
                var shownFrames = 0
                nextBout(
                    sequence = DELTA_SEQUENCES[1],
                    tank = tank
                ) { f ->
                    val housing = tank.sprites["drill_housing"]!!
                    val thrustArtPx = (f.thrust / 2f).roundToInt()
                    withClue("t=${f.time} thrust art px=$thrustArtPx") {
                        housing.hidden shouldBe (thrustArtPx == 0)
                        if (!housing.hidden) {
                            shownFrames++
                            housing.regionLeft() shouldBe HOUSING_REGION_X
                            housing.regionY / HOUSING_ART_HEIGHT shouldBe min(thrustArtPx, HOUSING_FRAMES) - 1
                            housing.width shouldBe HOUSING_WIDTH
                            housing.height shouldBe HOUSING_HEIGHT
                            housing.y shouldBe tank.body.getY()
                            housing.x shouldBe if (facing == Facing.LEFT)
                                tank.body.getMaxX() - BODY_SPRITE_WIDTH + 36f
                            else tank.body.getX() + BODY_SPRITE_WIDTH - 50f
                            housing.isFlipX shouldBe (facing == Facing.RIGHT)
                        }
                    }
                }
                shownFrames shouldBeGreaterThan 0
                tank.preProcessSprites()
                tank.sprites["drill_housing"]!!.hidden.shouldBeTrue()
            }
        }

        it("draws no drill column past the wall face") {
            for (facing in listOf(Facing.LEFT, Facing.RIGHT)) {
                freshRig()
                val tank = wallScene(facing)
                val faceX = if (facing == Facing.LEFT) 0f else 8f * MET_PPM
                tank.drawnDrill().let { it.maxX - it.x } shouldBe DRILL_SPRITE_WIDTH
                val bout = nextBout(
                    sequence = DELTA_SEQUENCES[1],
                    tank = tank
                )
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
        for (sequence in DELTA_SEQUENCES) for (facing in listOf(Facing.LEFT, Facing.RIGHT)) {
            it("show the hot drill only in the grind and the first 0.1 s of the pull back ($facing, ${sequence.name})") {
                val tank = wallScene(facing)
                val bout = nextBout(
                    sequence = sequence,
                    tank = tank
                )
                var warmFrames = 0
                var hotFrames = 0
                var coolDownFrames = 0
                for (index in 0 until bout.frames.size) {
                    val f = bout.frames[index]
                    val grindTime = f.time - THRUST_DUR
                    withClue("t=${f.time}") {
                        when {
                            grindTime < -TIME_TOLERANCE -> f.drill.drillIsHot.shouldBeFalse()
                            grindTime > TIME_TOLERANCE && grindTime < DRILL_WARM_DUR - TIME_TOLERANCE -> {
                                f.drill.drillIsHot.shouldBeTrue()
                                f.drill.hotLevel shouldBe 0
                                warmFrames++
                            }
                            grindTime > DRILL_WARM_DUR + TIME_TOLERANCE && grindTime < GRIND_DUR - TIME_TOLERANCE -> {
                                f.drill.drillIsHot.shouldBeTrue()
                                f.drill.hotLevel shouldBe 1
                                hotFrames++
                            }
                            grindTime > GRIND_DUR + TIME_TOLERANCE &&
                                grindTime < GRIND_DUR + DRILL_WARM_DUR - TIME_TOLERANCE -> {
                                f.drill.drillIsHot.shouldBeTrue()
                                f.drill.hotLevel shouldBe 0
                                coolDownFrames++
                            }
                            grindTime > GRIND_DUR + DRILL_WARM_DUR + TIME_TOLERANCE ->
                                f.drill.drillIsHot.shouldBeFalse()
                        }
                    }
                }
                warmFrames shouldBeGreaterThan 0
                hotFrames shouldBeGreaterThan 0
                coolDownFrames shouldBeGreaterThan 0
                tank.drawnDrill().drillIsHot.shouldBeFalse()
            }

            it("play the sparks and the grit puffs only in the grind, at the frames of the grind time " +
                "($facing, ${sequence.name})") {
                val tank = wallScene(facing)
                val bout = nextBout(
                    sequence = sequence,
                    tank = tank
                )
                var checked = 0
                for (index in 0 until bout.frames.size) {
                    val f = bout.frames[index]
                    val grindTime = f.time - THRUST_DUR
                    withClue("t=${f.time}") {
                        when {
                            grindTime > TIME_TOLERANCE && grindTime < GRIND_DUR - TIME_TOLERANCE -> {
                                f.sparks.hidden.shouldBeFalse()
                                f.grit.hidden.shouldBeFalse()
                                val low = floor((grindTime - TIME_TOLERANCE) / EFFECT_FRAME_DUR).toInt()
                                val high = floor((grindTime + TIME_TOLERANCE) / EFFECT_FRAME_DUR).toInt()
                                f.sparks.frame shouldBeIn listOf(sparksFrameOf(low), sparksFrameOf(high))
                                f.grit.frame shouldBeIn listOf(low % GRIT_FRAMES, high % GRIT_FRAMES)
                                checked++
                            }
                            grindTime < -TIME_TOLERANCE || grindTime > GRIND_DUR + TIME_TOLERANCE -> {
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
                val bout = nextBout(
                    sequence = sequence,
                    tank = tank
                )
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
        for (sequence in DELTA_SEQUENCES) for (facing in listOf(Facing.LEFT, Facing.RIGHT)) {
            it("are one cone, 50 x 22 px, at the drawn tip, mirrored by facing ($facing, ${sequence.name})") {
                val tank = wallScene(facing)
                val bout = nextBout(
                    sequence = sequence,
                    tank = tank
                )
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
                val tank = postScene(
                    facing = facing,
                    playerGap = 0f
                )
                var restOverlaps = false
                var fullOverlaps = false
                var maxThrust = 0f
                nextBout(
                    sequence = DELTA_SEQUENCES[1],
                    tank = tank
                ) { f ->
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
                val tank = postScene(
                    facing = facing,
                    playerGap = 2f
                )
                nextBout(
                    sequence = DELTA_SEQUENCES[1],
                    tank = tank
                ) {
                    tank.cone(FixtureType.DAMAGER).overlaps(playerBounds()).shouldBeFalse()
                }
            }

            it("send back a shot that hits the cone past the thin wall ($facing)") {
                val tank = postScene(
                    facing = facing,
                    playerGap = 3f
                )
                val sequence = DELTA_SEQUENCES[1]
                stepper.stepUntil(
                    sequence = sequence,
                    maxSeconds = 12f
                ) { tank.bodyKey() == "drill" } shouldBe true
                var drillTime = 0f
                while (drillTime < THRUST_DUR + 0.02f) drillTime += stepper.step(sequence)
                val shotDirection = if (facing == Facing.LEFT) 1f else -1f
                val startX = if (facing == Facing.LEFT) -3f else 11f
                val shot = rig.bullet(
                    x = startX,
                    y = CONE_TIP_Y / MET_PPM,
                    direction = shotDirection
                )
                val tankHealth = tank.getCurrentHealth()
                var shotBounced = false
                while (drillTime < THRUST_DUR + GRIND_DUR - 0.02f) {
                    drillTime += stepper.step(sequence)
                    if (!shot.existenceState.liveNow) break
                    if (shot.body.physics.velocity.x * shotDirection < 0f) shotBounced = true
                }
                shotBounced.shouldBeTrue()
                tank.getCurrentHealth() shouldBe tankHealth
            }
        }
    }

    describe("the wall cracks") {
        for (sequence in DELTA_SEQUENCES) {
            it("grow 1, 2, 3 at one spot, stop at 3, and each wall keeps its own (${sequence.name})") {
                val tank = wallScene(Facing.LEFT)
                val cracks = rig.services.levelState.wallCracksOf(LEFT_WALL_ID).cracks
                val rightCracks = rig.services.levelState.wallCracksOf(RIGHT_WALL_ID).cracks
                var leftBouts = 0
                var bouts = 0
                while (leftBouts < 4) {
                    bouts++
                    withClue("bouts=$bouts, x=${tank.body.getX()}, facing=${tank.facing}") {
                        bouts shouldBeLessThan 12
                    }
                    val bout = nextBout(
                        sequence = sequence,
                        tank = tank
                    )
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
            cracks.drill(
                faceX = 0f,
                floorY = 0f,
                drilledFromLeft = true
            ).shouldNotBeNull().stage shouldBe 1
            cracks.drill(
                faceX = 0f,
                floorY = 0.6f * MET_PPM,
                drilledFromLeft = true
            ).shouldNotBeNull().stage shouldBe 1
            cracks.drill(
                faceX = 0f,
                floorY = 0.4f * MET_PPM,
                drilledFromLeft = true
            ).shouldNotBeNull().stage shouldBe 2
            cracks.drill(
                faceX = 0f,
                floorY = 0f,
                drilledFromLeft = false
            ).shouldNotBeNull().stage shouldBe 1
            cracks.cracks.size shouldBe 3
            cracks.drill(
                faceX = 0f,
                floorY = 0f,
                drilledFromLeft = true
            ).shouldNotBeNull().stage shouldBe 3
            cracks.drill(
                faceX = 0f,
                floorY = 0f,
                drilledFromLeft = true
            ).shouldBeNull()
            cracks.cracks[0].stage shouldBe 3
            cracks.cracks.size shouldBe 3
        }

        it("keep one store per block id under the CrackableBlock key") {
            val store = rig.services.levelState.wallCracksOf(7)
            rig.services.levelState.wallCracksOf(7) shouldBe store
            rig.services.levelState.objectData["${CrackableBlock.TAG}/7"] shouldBe store
        }

        for (facing in listOf(Facing.LEFT, Facing.RIGHT)) {
            it("are not made in a plain block, the drill still drills, and a crackable block needs an id ($facing)") {
                floor()
                rig.block(
                    x = -2f,
                    y = 0f,
                    width = 2f,
                    height = 3f
                )
                rig.block(
                    x = 8f,
                    y = 0f,
                    width = 2f,
                    height = 3f
                )
                rig.placePlayer(
                    x = if (facing == Facing.LEFT) -1.5f else 8.5f,
                    y = 3f
                )
                val tank = tank(4f)
                for (bout in 0 until 2) {
                    val frames = nextBout(
                        sequence = DELTA_SEQUENCES[1],
                        tank = tank
                    ).frames
                    var max = 0f
                    for (index in 0 until frames.size) max = maxOf(max, frames[index].thrust)
                    max shouldBe MAX_THRUST
                }
                rig.services.levelState.objectData.size shouldBe 0
                val blockWithNoId = CrackableBlock(rig.services)
                blockWithNoId.spawn(
                    props(
                        ConstKeys.BOUNDS pairTo GameRectangle(
                            x = 8f * MET_PPM,
                            y = 0f,
                            width = 2f * MET_PPM,
                            height = 3f * MET_PPM
                        )
                    )
                ) shouldBe true
                shouldThrow<IllegalArgumentException> { rig.engine.update(0f) }
                blockWithNoId.destroy()
                rig.engine.update(0f)
                rig.services.levelState.objectData.size shouldBe 0
            }
        }

        it("are drawn again by a crackable block that is culled and spawned again with the same id") {
            floor()
            val wall = crackable(
                x = -2f,
                y = 0f,
                width = 2f,
                height = 3f,
                id = LEFT_WALL_ID
            )
            rig.placePlayer(
                x = -1.5f,
                y = 3f
            )
            val tank = tank(4f)
            nextBout(
                sequence = DELTA_SEQUENCES[1],
                tank = tank
            )
            wall.destroy()
            rig.engine.update(0f)
            wall.existenceState.liveNow.shouldBeFalse()
            wall.spawn(
                props(
                    ConstKeys.ID pairTo LEFT_WALL_ID,
                    ConstKeys.BOUNDS pairTo GameRectangle(
                        x = -2f * MET_PPM,
                        y = 0f,
                        width = 2f * MET_PPM,
                        height = 3f * MET_PPM
                    )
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

        for (sequence in DELTA_SEQUENCES) {
            it("show the growth frame of the grind time, then the resting stage (${sequence.name})") {
                floor()
                val wall = crackable(
                    x = -2f,
                    y = 0f,
                    width = 2f,
                    height = 3f,
                    id = LEFT_WALL_ID
                )
                crackable(
                    x = 8f,
                    y = 0f,
                    width = 2f,
                    height = 3f,
                    id = RIGHT_WALL_ID
                )
                rig.placePlayer(
                    x = -1.5f,
                    y = 3f
                )
                val tank = tank(4f)
                var leftBouts = 0
                while (leftBouts < 3) {
                    val stageBefore = rig.services.levelState.wallCracksOf(LEFT_WALL_ID).cracks.let {
                        if (it.isEmpty) 0 else it[0].stage
                    }
                    var checked = 0
                    val bout = nextBout(
                        sequence = sequence,
                        tank = tank
                    ) { f ->
                        if (f.facing != Facing.LEFT) return@nextBout
                        val sprite = wall.crackSprite()
                        withClue("bout ${leftBouts + 1} t=${f.time}") {
                            val grindTime = f.time - THRUST_DUR
                            when {
                                grindTime < -TIME_TOLERANCE ->
                                    if (stageBefore == 0) sprite.hidden.shouldBeTrue()
                                    else sprite.growthFrame() shouldBe 4

                                grindTime > TIME_TOLERANCE && grindTime < GRIND_DUR - TIME_TOLERANCE -> {
                                    sprite.hidden.shouldBeFalse()
                                    val low = min(floor((grindTime - TIME_TOLERANCE) / 0.1f).toInt(), 4)
                                    val high = min(floor((grindTime + TIME_TOLERANCE) / 0.1f).toInt(), 4)
                                    sprite.growthFrame() shouldBeIn listOf(low, high)
                                    checked++
                                }

                                grindTime > GRIND_DUR + TIME_TOLERANCE -> sprite.growthFrame() shouldBe 4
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
            val wall = crackable(
                x = -2f,
                y = 0f,
                width = 2f,
                height = 3f,
                id = LEFT_WALL_ID
            )
            rig.placePlayer(
                x = -1.5f,
                y = 3f
            )
            val tank = tank(4f)
            val sequence = DELTA_SEQUENCES[1]
            stepper.stepUntil(
                sequence = sequence,
                maxSeconds = 12f
            ) { tank.bodyKey() == "drill" } shouldBe true
            var drillTime = 0f
            while (drillTime < THRUST_DUR + 0.15f) drillTime += stepper.step(sequence)
            wall.crackSprite().growthFrame() shouldBe 1
            tank.destroy()
            rig.engine.update(0f)
            val crack = rig.services.levelState.wallCracksOf(LEFT_WALL_ID).cracks[0]
            crack.growing.shouldBeFalse()
            crack.stage shouldBe 1
            wall.crackSprite().growthFrame() shouldBe 4
            tank.drawnEffect(
                key = "grind_sparks",
                regionX = SPARKS_REGION_X
            ).hidden.shouldBeTrue()
            tank.drawnEffect(
                key = "grit_puff",
                regionX = GRIT_REGION_X
            ).hidden.shouldBeTrue()
            tank.drawnDrill().drillIsHot.shouldBeFalse()
        }
    }

    fun drillable(column: Int, row: Int): DrillableBlock {
        val block = DrillableBlock(rig.services)
        block.spawn(
            props(
                ConstKeys.ID pairTo drillableCellId(
                    column = column,
                    row = row
                ),
                ConstKeys.BOUNDS pairTo GameRectangle(
                    x = column * MET_PPM,
                    y = row * MET_PPM,
                    width = MET_PPM,
                    height = MET_PPM
                )
            )
        ) shouldBe true
        return block
    }

    fun damageOf(column: Int, row: Int) = rig.services.levelState.drillableBlockDamageOf(
        drillableCellId(
            column = column,
            row = row
        )
    )

    fun drillableWall(vararg columns: Int): ObjectMap<Int, DrillableBlock> {
        val cells = ObjectMap<Int, DrillableBlock>()
        for (column in columns) for (row in 0 until 3) {
            val id = drillableCellId(
                column = column,
                row = row
            )
            cells.put(
                id,
                drillable(
                    column = column,
                    row = row
                )
            )
        }
        return cells
    }

    fun drillableScene(vararg columns: Int): DrillTankXT {
        floor()
        drillableWall(*columns)
        rig.block(
            x = 8f,
            y = 0f,
            width = 2f,
            height = 3f
        )
        rig.placePlayer(
            x = columns.min() + 0.5f,
            y = 3f
        )
        return tank(4f)
    }

    fun nextLeftBout(sequence: DeltaSequence, tank: DrillTankXT, onFrame: (DrillFrame) -> Unit = {}): Bout {
        while (true) {
            val bout = nextBout(
                sequence = sequence,
                tank = tank
            ) { if (it.facing == Facing.LEFT) onFrame(it) }
            if (bout.facing == Facing.LEFT) return bout
        }
    }

    describe("the drillable blocks") {
        it("draw tile a where column + row is even and tile b where it is odd") {
            val cells = drillableWall(-2, -1)
            rig.engine.update(0f)
            for (column in -2..-1) for (row in 0 until 3) {
                val cell = cells[drillableCellId(
                    column = column,
                    row = row
                )]
                cell.getComponent(SpritesComponent::class)!!.preProcess(0f)
                withClue("column $column row $row") {
                    cell.sprites["tile"]!!.regionLeft() shouldBe
                        if (Math.floorMod(column + row, 2) == 0) TILE_A_REGION_X else TILE_B_REGION_X
                }
            }
        }

        for (sequence in DELTA_SEQUENCES) {
            it("crack the 2 cells of the column in front of the tip in bouts 1 and 2, and break them in bout 3 " +
                "(${sequence.name})") {
                val tank = drillableScene(-1)
                for (bout in 1..3) {
                    nextLeftBout(
                        sequence = sequence,
                        tank = tank
                    )
                    withClue("left bout $bout") {
                        for (row in 0 until 2) {
                            val damage = damageOf(
                                column = -1,
                                row = row
                            )
                            damage.crack.shouldNotBeNull().stage shouldBe bout
                            damage.crack!!.growing.shouldBeFalse()
                            damage.broken shouldBe (bout == 3)
                            MegaGameEntities.getOfId(
                                drillableCellId(
                                    column = -1,
                                    row = row
                                )
                            ).any {
                                it.existenceState.liveNow
                            } shouldBe (bout < 3)
                        }
                        damageOf(
                            column = -1,
                            row = 0
                        ).crackKind shouldBe DrillableBlockCrackKind.DRILL
                        damageOf(
                            column = -1,
                            row = 1
                        ).crackKind shouldBe DrillableBlockCrackKind.VIBRATION
                        damageOf(
                            column = -1,
                            row = 2
                        ).crack.shouldBeNull()
                        damageOf(
                            column = -1,
                            row = 2
                        ).broken.shouldBeFalse()
                    }
                }
                val pieces = MegaGameEntities.getOfTag(FallingPiece.TAG)
                pieces.size shouldBe 2 * DRILLABLE_CHUNKS.size
                val keys = HashMap<String, Int>()
                for (piece in pieces) keys.merge((piece as FallingPiece).key, 1, Int::plus)
                val expected = HashMap<String, Int>()
                for (key in DRILLABLE_CHUNKS) expected.merge(key, 2, Int::plus)
                keys shouldBe expected
            }

            it("tunnel on: the tank drills the next column after it breaks one (${sequence.name})") {
                val tank = drillableScene(-2, -1)
                for (bout in 1..3) nextLeftBout(
                    sequence = sequence,
                    tank = tank
                )
                damageOf(
                    column = -1,
                    row = 0
                ).broken.shouldBeTrue()
                damageOf(
                    column = -2,
                    row = 0
                ).crack.shouldBeNull()
                for (bout in 1..3) {
                    nextLeftBout(
                        sequence = sequence,
                        tank = tank
                    )
                    damageOf(
                        column = -2,
                        row = 0
                    ).crack.shouldNotBeNull().stage shouldBe bout
                    damageOf(
                        column = -2,
                        row = 1
                    ).crack.shouldNotBeNull().stage shouldBe bout
                }
                damageOf(
                    column = -2,
                    row = 0
                ).broken.shouldBeTrue()
                damageOf(
                    column = -2,
                    row = 1
                ).broken.shouldBeTrue()
                damageOf(
                    column = -2,
                    row = 2
                ).crack.shouldBeNull()
                damageOf(
                    column = -1,
                    row = 2
                ).crack.shouldBeNull()
                tank.existenceState.liveNow.shouldBeTrue()
            }
        }

        it("keep their crack across a cull and a spawn, and a broken cell does not spawn again") {
            val tank = drillableScene(-1)
            val sequence = DELTA_SEQUENCES[1]
            nextLeftBout(
                sequence = sequence,
                tank = tank
            )
            val cell = MegaGameEntities.getOfId(
                drillableCellId(
                    column = -1,
                    row = 0
                )
            ).first() as DrillableBlock
            cell.destroy()
            rig.engine.update(0f)
            cell.existenceState.liveNow.shouldBeFalse()
            val respawned = drillable(
                column = -1,
                row = 0
            )
            rig.engine.update(0f)
            respawned.crack.shouldNotBeNull().stage shouldBe 1
            respawned.getComponent(SpritesComponent::class)!!.preProcess(0f)
            respawned.sprites["crack"]!!.hidden.shouldBeFalse()
            nextLeftBout(
                sequence = sequence,
                tank = tank
            )
            nextLeftBout(
                sequence = sequence,
                tank = tank
            )
            damageOf(
                column = -1,
                row = 0
            ).broken.shouldBeTrue()
            val again = DrillableBlock(rig.services)
            again.spawn(
                props(
                    ConstKeys.ID pairTo drillableCellId(
                        column = -1,
                        row = 0
                    ),
                    ConstKeys.BOUNDS pairTo GameRectangle(
                        x = -MET_PPM,
                        y = 0f,
                        width = MET_PPM,
                        height = MET_PPM
                    )
                )
            ) shouldBe false
            rig.services.levelState.objectData.clear()
            again.spawn(
                props(
                    ConstKeys.ID pairTo drillableCellId(
                        column = -1,
                        row = 0
                    ),
                    ConstKeys.BOUNDS pairTo GameRectangle(
                        x = -MET_PPM,
                        y = 0f,
                        width = MET_PPM,
                        height = MET_PPM
                    )
                )
            ) shouldBe true
        }

        it("need a map-object id") {
            val block = DrillableBlock(rig.services)
            shouldThrow<IllegalArgumentException> {
                block.spawn(
                    props(
                        ConstKeys.BOUNDS pairTo GameRectangle(
                            x = 0f,
                            y = 0f,
                            width = MET_PPM,
                            height = MET_PPM
                        )
                    )
                )
            }
        }
    }

    fun checkSeeThrough(
        tank: DrillTankXT,
        faceX: Float,
        crackOf: () -> WallCrack?,
        shakeOf: () -> Float,
        bouts: Int,
        sequence: DeltaSequence
    ): Int {
        var shown = 0
        for (bout in 1..bouts) {
            nextLeftBout(
                sequence = sequence,
                tank = tank
            ) { f ->
                val pieces = tank.seeThroughPieces(preProcess = false)
                if (pieces.isEmpty) return@nextLeftBout
                crackOf().shouldNotBeNull()
                withClue("bout $bout t=${f.time} stage=${crackOf()!!.stage} frame=${crackOf()!!.shownFrame()}") {
                    f.key shouldBe "drill"
                    for (index in 0 until pieces.size) {
                        val piece = pieces[index]
                        piece.height shouldBe 2f
                        piece.y + piece.height shouldBeLessThanOrEqual crackOf()!!.floorY + MET_PPM
                        val row = CRACK_ART_SIZE - 1 - ((piece.y - crackOf()!!.floorY) / 2f).roundToInt()
                        val firstDepth = ((faceX + shakeOf() - piece.maxX) / 2f).roundToInt()
                        val lastDepth = ((faceX + shakeOf() - piece.x) / 2f).roundToInt() - 1
                        ((faceX + shakeOf() - piece.maxX) / 2f) shouldBe (firstDepth.toFloat() plusOrMinus 0.001f)
                        firstDepth shouldBeGreaterThanOrEqual 0
                        lastDepth shouldBeLessThan SEE_THROUGH_MAX_DEPTH
                        for (depth in firstDepth..lastDepth) {
                            withClue("row $row depth $depth") {
                                CrackMasks.isOpen(
                                    stage = crackOf()!!.stage,
                                    frame = crackOf()!!.shownFrame(),
                                    row = row,
                                    depth = depth
                                ).shouldBeTrue()
                            }
                            shown++
                        }
                    }
                }
            }
            tank.seeThroughPieces().isEmpty.shouldBeTrue()
        }
        return shown
    }

    describe("the see-through cracks") {
        for (sequence in DELTA_SEQUENCES) {
            it("show the drill only on open crack pixels of a crackable block, at most 16 px deep (${sequence.name})") {
                val tank = wallScene(Facing.LEFT)
                val shown = checkSeeThrough(
                    tank = tank,
                    faceX = 0f,
                    crackOf = {
                        rig.services.levelState.wallCracksOf(LEFT_WALL_ID).cracks.let {
                            if (it.isEmpty) null else it[0]
                        }
                    },
                    shakeOf = { 0f },
                    bouts = 4,
                    sequence = sequence
                )
                shown shouldBeGreaterThan 0
            }

            it("show the drill only on open crack pixels of a drillable block, at most 16 px deep (${sequence.name})") {
                val tank = drillableScene(-1)
                val drilledCell = MegaGameEntities.getOfId(
                    drillableCellId(
                        column = -1,
                        row = 0
                    )
                ).first() as DrillableBlock
                val shown = checkSeeThrough(
                    tank = tank,
                    faceX = 0f,
                    crackOf = {
                        damageOf(
                            column = -1,
                            row = 0
                        ).crack
                    },
                    shakeOf = { drilledCell.drawShakeX },
                    bouts = 3,
                    sequence = sequence
                )
                shown shouldBeGreaterThan 0
            }
        }

        it("show no piece on a block with no crack and none outside the drill") {
            floor()
            rig.block(
                x = -2f,
                y = 0f,
                width = 2f,
                height = 3f
            )
            rig.block(
                x = 8f,
                y = 0f,
                width = 2f,
                height = 3f
            )
            rig.placePlayer(
                x = -1.5f,
                y = 3f
            )
            val tank = tank(4f)
            val sequence = DELTA_SEQUENCES[1]
            for (bout in 0 until 2) {
                nextBout(
                    sequence = sequence,
                    tank = tank
                ) { tank.seeThroughPieces().isEmpty.shouldBeTrue() }
                tank.seeThroughPieces().isEmpty.shouldBeTrue()
            }
        }
    }

    fun DrillableBlock.drawnTileX(): Float {
        getComponent(SpritesComponent::class)!!.preProcess(0f)
        return sprites["tile"]!!.x - body.getX()
    }

    fun DrillableBlock.drawnCrackX(): Float {
        getComponent(SpritesComponent::class)!!.preProcess(0f)
        val sprite = sprites["crack"]!!
        return if (sprite.hidden) 0f else sprite.x - (crack!!.faceX - if (crack!!.drilledFromLeft) 0f else CRACK_SIZE)
    }

    describe("the drillable block shake") {
        for (sequence in DELTA_SEQUENCES) {
            it("jitters the drilled cell by 2 px every 0.05 s and the upper cell by 2 px every 0.1 s, only in the " +
                "grind; the body stays put (${sequence.name})") {
                val tank = drillableScene(-1)
                val drilled = MegaGameEntities.getOfId(
                    drillableCellId(
                        column = -1,
                        row = 0
                    )
                ).first() as DrillableBlock
                val upper = MegaGameEntities.getOfId(
                    drillableCellId(
                        column = -1,
                        row = 1
                    )
                ).first() as DrillableBlock
                val top = MegaGameEntities.getOfId(
                    drillableCellId(
                        column = -1,
                        row = 2
                    )
                ).first() as DrillableBlock
                for (bout in 1..2) {
                    val drilledShakes = HashSet<Float>()
                    val upperShakes = HashSet<Float>()
                    nextLeftBout(
                        sequence = sequence,
                        tank = tank
                    ) { f ->
                        val grindTime = f.time - THRUST_DUR
                        withClue("bout $bout t=${f.time}") {
                            drilled.body.getX() shouldBe -MET_PPM
                            upper.body.getX() shouldBe -MET_PPM
                            top.drawnTileX() shouldBe 0f
                            when {
                                grindTime > TIME_TOLERANCE && grindTime < GRIND_DUR - TIME_TOLERANCE -> {
                                    val drilledX = drilled.drawnTileX()
                                    drilledShakes.add(drilledX)
                                    upperShakes.add(upper.drawnTileX())
                                    drilled.drawnCrackX() shouldBe drilledX
                                }
                                grindTime < -TIME_TOLERANCE || grindTime > GRIND_DUR + TIME_TOLERANCE -> {
                                    drilled.drawnTileX() shouldBe 0f
                                    upper.drawnTileX() shouldBe 0f
                                    drilled.drawnCrackX() shouldBe 0f
                                }
                            }
                        }
                    }
                    drilledShakes shouldBe setOf(0f, 2f)
                    upperShakes shouldBe setOf(0f, 2f)
                    drilled.drawnTileX() shouldBe 0f
                    upper.drawnTileX() shouldBe 0f
                }
            }
        }

        /** Culls the drilled cell mid-grind and respawns its instance as the cell of column -6; runs one left bout. */
        fun cullDrilledCellMidGrind(tank: DrillTankXT, drilled: DrillableBlock, afterSwap: (DrillableBlock) -> Unit) {
            var swapped = false
            nextLeftBout(
                sequence = DELTA_SEQUENCES[1],
                tank = tank
            ) { f ->
                if (!swapped && f.time > THRUST_DUR + 0.1f) {
                    drilled.destroy()
                    rig.engine.update(0f)
                    drilled.spawn(
                        props(
                            ConstKeys.ID pairTo drillableCellId(
                                column = -6,
                                row = 0
                            ),
                            ConstKeys.BOUNDS pairTo GameRectangle(
                                x = -6 * MET_PPM,
                                y = 0f,
                                width = MET_PPM,
                                height = MET_PPM
                            )
                        )
                    ) shouldBe true
                    swapped = true
                } else if (swapped) afterSwap(drilled)
            }
            swapped.shouldBeTrue()
        }

        fun drilledCellOfColumnMinus1() = MegaGameEntities.getOfId(
            drillableCellId(
                column = -1,
                row = 0
            )
        ).first() as DrillableBlock

        it("does not shake a block that took the pooled instance of a drilled cell that was culled mid-grind") {
            val tank = drillableScene(-1)
            var strangerShakes = 0
            cullDrilledCellMidGrind(
                tank = tank,
                drilled = drilledCellOfColumnMinus1()
            ) { if (it.drawShakeX != 0f) strangerShakes++ }
            strangerShakes shouldBe 0
        }

        it("does not break a block at the last crack stage that took the pooled instance of a culled drilled cell") {
            val tank = drillableScene(-1)
            val drilled = drilledCellOfColumnMinus1()
            val prepared = drillable(
                column = -6,
                row = 0
            )
            rig.engine.update(0f)
            repeat(WallCracks.MAX_STAGE) {
                prepared.drill(
                    drilledFromLeft = true,
                    kind = DrillableBlockCrackKind.DRILL
                )
            }
            damageOf(
                column = -6,
                row = 0
            ).crack.shouldNotBeNull().stage shouldBe WallCracks.MAX_STAGE
            prepared.destroy()
            rig.engine.update(0f)
            cullDrilledCellMidGrind(
                tank = tank,
                drilled = drilled
            ) {}
            damageOf(
                column = -6,
                row = 0
            ).broken.shouldBeFalse()
            drilled.broken.shouldBeFalse()
            drilled.existenceState.liveNow.shouldBeTrue()
        }

        it("keeps the upper cell free of drill pieces: pieces stay in the drilled cell") {
            val tank = drillableScene(-1)
            val sequence = DELTA_SEQUENCES[1]
            var shown = 0
            for (bout in 1..3) nextLeftBout(
                sequence = sequence,
                tank = tank
            ) {
                val pieces = tank.seeThroughPieces(preProcess = false)
                for (index in 0 until pieces.size) {
                    pieces[index].y shouldBeGreaterThanOrEqual 0f
                    pieces[index].y + pieces[index].height shouldBeLessThanOrEqual MET_PPM
                    shown++
                }
            }
            shown shouldBeGreaterThan 0
        }
    }
})
