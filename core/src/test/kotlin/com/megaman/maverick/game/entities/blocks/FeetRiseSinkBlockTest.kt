package com.megaman.maverick.game.entities.blocks

import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.AnimationsSystem
import com.maverick.game.engine.common.enums.ProcessState
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.systems.GameSystem
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.TestAtlas
import com.megaman.maverick.game.oneRegionAtlas
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.testTexture
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.setEntity
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.mockk.every

private const val PPM = ConstVals.PPM.toFloat()
private const val LEFT = 0
private const val RIGHT = 16
private const val IDLE = 100
private const val SINK = 200
private const val RISE = 300
private const val RAIL = 400
private const val RAIL_STOP = 500

class FeetRiseSinkBlockTest : DescribeSpec({

    lateinit var engine: GameEngine
    lateinit var services: MegaServices

    beforeEach {
        engine = GameEngine(Array<GameSystem>().apply { add(AnimationsSystem()) })
        services = testServices(engine = engine)
        val texture = testTexture()
        val atlas = TestAtlas { name ->
            when (name) {
                "FeetRiseSinkBlock/left" -> AtlasRegion(texture, LEFT, 0, 16, 16)
                "FeetRiseSinkBlock/right" -> AtlasRegion(texture, RIGHT, 0, 16, 16)
                "FeetRiseSinkBlock/middle_idle" -> AtlasRegion(texture, IDLE, 0, 32, 16)
                "FeetRiseSinkBlock/middle_sink" -> AtlasRegion(texture, SINK, 0, 64, 16)
                "FeetRiseSinkBlock/middle_rise" -> AtlasRegion(texture, RISE, 0, 64, 16)
                "FeetRiseSinkBlock/rail" -> AtlasRegion(texture, RAIL, 0, 16, 32)
                "FeetRiseSinkBlock/rail_stop" -> AtlasRegion(texture, RAIL_STOP, 0, 16, 16)
                else -> null
            }
        }
        every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
    }

    fun spawn(
        block: FeetRiseSinkBlock,
        width: Float = 3f,
        plate: Boolean = false,
        rail: Boolean = false,
        min: Float = 0f
    ) {
        val spawnProps: Properties = props(
            ConstKeys.BOUNDS pairTo GameRectangle(PPM, 9f * PPM, width * PPM, 0.5f * PPM),
            ConstKeys.CULL_OUT_OF_BOUNDS pairTo false,
            ConstKeys.MIN pairTo min
        )
        if (plate) spawnProps.put(ConstKeys.SPRITE, true)
        if (rail) spawnProps.put(ConstKeys.RAIL, true)
        block.spawn(spawnProps) shouldBe true
        engine.update(0f)
    }

    fun respawn(block: FeetRiseSinkBlock, width: Float = 3f, plate: Boolean = false, rail: Boolean = false) {
        block.destroy()
        engine.update(0f)
        spawn(
            block = block,
            width = width,
            plate = plate,
            rail = rail,
            min = 3f
        )
    }

    fun sprites(block: FeetRiseSinkBlock): List<GameSprite> {
        val component = block.getComponent(SpritesComponent::class).shouldNotBeNull()
        component.preProcess(0f)
        return component.sprites.values().toList()
    }

    fun columns(block: FeetRiseSinkBlock) =
        sprites(block).map { listOf(it.regionX, it.x.toInt(), it.width.toInt()) }

    fun rows(sprites: List<GameSprite>) = sprites.map { listOf(it.regionX, it.y.toInt(), it.height.toInt()) }

    describe("the plate sprite") {
        it("is absent without the property, and leaves no component") {
            val block = FeetRiseSinkBlock(services)
            spawn(block)

            block.getComponent(SpritesComponent::class).shouldBeNull()
            block.getComponent(AnimationsComponent::class).shouldBeNull()
        }

        it("covers a body of 1 tile with the 2 caps") {
            val block = FeetRiseSinkBlock(services)
            spawn(block, width = 1f, plate = true)

            columns(block) shouldBe listOf(listOf(LEFT, 32, 16), listOf(RIGHT, 48, 16))
        }

        it("covers a body of 3 tiles with a cap, 2 middle pieces and a cap") {
            val block = FeetRiseSinkBlock(services)
            spawn(block, width = 3f, plate = true)

            columns(block) shouldBe
                listOf(listOf(LEFT, 32, 16), listOf(IDLE, 48, 32), listOf(IDLE, 80, 32), listOf(RIGHT, 112, 16))
        }

        it("follows the body") {
            val block = FeetRiseSinkBlock(services)
            spawn(block, plate = true)
            block.body.translate(5f, -7f)

            sprites(block).first().x shouldBe 37f
            sprites(block).forEach {
                it.y shouldBe 9f * PPM - 7f
                it.height shouldBe 16f
            }
        }

        it("shows idle at the top, sink while loaded, and rise while empty below the top, on each middle piece") {
            val block = FeetRiseSinkBlock(services)
            spawn(block, plate = true, min = 3f)
            val loadBody = Body(BodyType.DYNAMIC)
            loadBody.set(block.body.getX(), block.body.getY(), PPM, PPM)
            val feet = Fixture(loadBody, FixtureType.FEET, GameRectangle().setSize(PPM))
            feet.setEntity(PushableBlock(services))
            fun middles(): List<Int> {
                val sprites = sprites(block)
                return sprites.subList(1, sprites.size - 1).map { it.regionX }
            }
            middles() shouldBe listOf(IDLE, IDLE)

            block.hitByFeet(ProcessState.BEGIN, feet)
            engine.update(0.1f)
            middles() shouldBe listOf(SINK, SINK)
            engine.update(0.1f)
            middles() shouldBe listOf(SINK + 32, SINK + 32)

            block.body.translate(0f, -PPM)
            block.hitByFeet(ProcessState.END, feet)
            engine.update(0.05f)
            middles() shouldBe listOf(RISE, RISE)
            engine.update(0.1f)
            middles() shouldBe listOf(RISE + 32, RISE + 32)

            block.body.translate(0f, PPM)
            engine.update(0.1f)
            middles() shouldBe listOf(IDLE, IDLE)
        }

        it("fits the width of the next spawn, and goes away when that spawn has no property") {
            val block = FeetRiseSinkBlock(services)
            spawn(block, width = 4f, plate = true)
            respawn(block, width = 2f, plate = true)
            sprites(block).size shouldBe 3

            respawn(block, width = 2f)
            block.getComponent(SpritesComponent::class).shouldBeNull()
            block.getComponent(AnimationsComponent::class).shouldBeNull()

            respawn(block, width = 3f, plate = true)
            sprites(block).size shouldBe 4
        }

        it("fails on a width that is not whole tiles, and on a missing region") {
            shouldThrow<IllegalStateException> {
                spawn(FeetRiseSinkBlock(services), width = 2.5f, plate = true)
            }.message shouldContain "whole tiles"

            every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns TestAtlas { null }
            shouldThrow<IllegalStateException> {
                spawn(FeetRiseSinkBlock(services), plate = true)
            }.message shouldContain "Missing region FeetRiseSinkBlock/"
        }
    }

    describe("the rail sprite") {
        it("runs behind each cap from the highest top to the lowest bottom, with a stop at both ends") {
            val block = FeetRiseSinkBlock(services)
            spawn(block, rail = true, min = 3f)
            block.body.translate(0f, -PPM)

            val sprites = sprites(block)
            val left = sprites.filter { it.x == 32f }
            val right = sprites.filter { it.x == 112f }
            left.size + right.size shouldBe sprites.size
            rows(left) shouldBe listOf(
                listOf(RAIL_STOP, 288, 16),
                listOf(RAIL, 256, 32),
                listOf(RAIL, 224, 32),
                listOf(RAIL, 208, 16),
                listOf(RAIL_STOP, 192, 16)
            )
            rows(right) shouldBe rows(left)
            left.map { it.isFlipY } shouldBe listOf(true, false, false, false, false)
            left[3].regionHeight shouldBe 16
        }

        it("is drawn behind the plate, and goes away alone") {
            val block = FeetRiseSinkBlock(services)
            spawn(block, plate = true, rail = true, min = 3f)
            val (rails, plates) = sprites(block).partition { it.regionX >= RAIL }
            rails.size shouldBe 10
            plates.size shouldBe 4
            rails.forEach { rail -> plates.forEach { (rail.priority < it.priority) shouldBe true } }

            respawn(block, plate = true)
            sprites(block).size shouldBe 4
        }

        it("fails when the travel is too short for 2 stops") {
            shouldThrow<IllegalStateException> {
                spawn(FeetRiseSinkBlock(services), rail = true, min = 0.25f)
            }.message shouldContain "height"
        }
    }

    describe("a subclass") {
        it("keeps its own sprites without the properties, also after a respawn") {
            every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns oneRegionAtlas()
            val log = SinkingLog(services)
            spawn(log)
            val own = log.getComponent(SpritesComponent::class).shouldNotBeNull()
            respawn(log)

            log.getComponent(SpritesComponent::class) shouldBeSameInstanceAs own
            log.getComponent(AnimationsComponent::class).shouldNotBeNull()
        }

        it("fails with the plate property when it has its own sprites") {
            every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns oneRegionAtlas()
            shouldThrow<IllegalStateException> {
                spawn(SinkingLog(services), plate = true)
            }.message shouldContain "own sprites"
        }
    }
})
