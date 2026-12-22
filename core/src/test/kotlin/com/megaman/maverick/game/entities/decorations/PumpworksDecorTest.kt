package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.cullables.CullablesSystem
import com.maverick.game.engine.cullables.GameEntityCuller
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.SpritesSystem
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.systems.GameSystem
import com.maverick.game.engine.updatables.UpdatablesSystem
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.TestAtlas
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.screens.levels.spawns.SpawnType
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.entities.special.SandstormZone
import com.megaman.maverick.game.entities.special.sendRoomEvent
import com.megaman.maverick.game.entities.special.stormTestRoom
import com.megaman.maverick.game.testTexture
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.mockk.every
import io.mockk.mockk

private const val PPM = ConstVals.PPM.toFloat()
private const val ART_FRAME = 0.08f
private const val ROOMS = "a,b"
private const val SHEET_HEIGHT = 32
private const val BELT_WIDTH = 16
private const val BELT_HEIGHT = 8
private const val BELT_FRAMES = 8

private val FRAME_COUNTS = mapOf(
    "wheel" to 24,
    "wheel_small" to 12,
    "spray0" to 24,
    "spray1" to 24,
    "spray2" to 24,
    "spray3" to 24,
    "lamp" to 2,
    "daisy0" to 11,
    "daisy1" to 11,
    "daisy2" to 11,
    "cup0" to 11,
    "cup1" to 11,
    "cup2" to 11,
    "water" to 4
)

private fun stubPumpworksAtlas(services: MegaServices) {
    val texture = testTexture()
    val regions = mutableMapOf<String, AtlasRegion>()
    FRAME_COUNTS.entries.forEachIndexed { row, (name, frames) ->
        regions["Decor/$name"] = AtlasRegion(texture, 0, row * SHEET_HEIGHT, frames * SHEET_HEIGHT, SHEET_HEIGHT)
    }
    regions["Decor/belt"] =
        AtlasRegion(texture, 0, FRAME_COUNTS.size * SHEET_HEIGHT, BELT_FRAMES * BELT_WIDTH, BELT_HEIGHT)
    every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns TestAtlas { regions[it] }
}

class PumpworksDecorTest : DescribeSpec({

    lateinit var engine: GameEngine
    lateinit var services: MegaServices
    val culled = mutableListOf<IGameEntity>()
    var time = 0f

    beforeEach {
        culled.clear()
        time = 0f
        engine = GameEngine(Array<GameSystem>().apply {
            add(UpdatablesSystem())
            add(SpritesSystem(collector = {}))
            add(CullablesSystem(object : GameEntityCuller {
                override fun cull(entity: IGameEntity) {
                    culled.add(entity)
                }
            }))
        })
        services = testServices(engine = engine)
        stubPumpworksAtlas(services)
    }

    afterEach {
        engine.reset()
    }

    fun spawn(
        region: String?,
        bank: Int = 0,
        width: Float = 1f,
        height: Float = 1f,
        flip: Boolean = false,
        rooms: String? = ROOMS,
        direction: String? = null
    ): PumpworksDecor {
        val decor = PumpworksDecor(services)
        val spawnProps = props(
            ConstKeys.BOUNDS pairTo GameRectangle(PPM, PPM, width * PPM, height * PPM),
            ConstKeys.BANK pairTo bank,
            ConstKeys.FLIP pairTo flip
        )
        if (region != null) spawnProps.put(ConstKeys.REGION, region)
        if (rooms != null) spawnProps.put(SpawnType.SPAWN_ROOM, rooms)
        if (direction != null) spawnProps.put(ConstKeys.DIRECTION, direction)
        decor.spawn(spawnProps) shouldBe true
        engine.update(0f)
        return decor
    }

    /** Steps to the middle of the art frame [artFrame], counted from the spawn. */
    fun stepTo(artFrame: Int) {
        val target = (artFrame + 0.5f) * ART_FRAME
        engine.update(target - time)
        time = target
    }

    fun PumpworksDecor.frame() = defaultSprite.regionX / SHEET_HEIGHT

    fun PumpworksDecor.shownFrame() = if (defaultSprite.hidden) null else frame()

    describe("the pumps") {

        it("turn during each burst and hold still during each rest") {
            val wheel = spawn("wheel")
            val smallWheel = spawn("wheel_small")

            val shown = listOf(0, 5, 23, 24, 35, 36, 41, 60).map { at ->
                stepTo(at)
                wheel.frame() to smallWheel.frame()
            }

            shown shouldBe listOf(0 to 0, 5 to 5, 23 to 11, 0 to 0, 0 to 0, 0 to 0, 5 to 5, 0 to 0)
        }
    }

    describe("the sprinklers") {

        it("spray and light their lamp only during the burst of their own bank, one bank at a time") {
            val first = spawn("spray0", bank = 0)
            val second = spawn("spray0", bank = 1)
            val firstLamp = spawn("lamp", bank = 0)
            val secondLamp = spawn("lamp", bank = 1)

            stepTo(3)
            first.shownFrame() shouldBe 3
            second.shownFrame() shouldBe null
            firstLamp.frame() shouldBe 1
            secondLamp.frame() shouldBe 0

            stepTo(30)
            first.shownFrame() shouldBe null
            second.shownFrame() shouldBe null
            firstLamp.frame() shouldBe 0

            stepTo(39)
            first.shownFrame() shouldBe null
            second.shownFrame() shouldBe 3
            secondLamp.frame() shouldBe 1

            stepTo(75)
            first.shownFrame() shouldBe 3
        }
    }

    describe("the flowers") {

        it("stay parched until watered, stand up under the spray, then droop again") {
            val flower = spawn("daisy0", bank = 0)

            val poses = listOf(2, 3, 8, 13, 20, 31, 32, 41, 43, 44, 60).map { at ->
                stepTo(at)
                flower.frame()
            }

            poses shouldBe listOf(0, 0, 5, 10, 9, 9, 8, 1, 0, 0, 0)
        }

        it("start later by the delay in their region name") {
            val flower = spawn("daisy1", bank = 0)

            stepTo(8)

            flower.frame() shouldBe 4
        }

        it("water the second bank half a loop later") {
            val flower = spawn("cup0", bank = 1)

            stepTo(13)
            flower.frame() shouldBe 0
            stepTo(49)
            flower.frame() shouldBe 10
        }

        it("mirror their art when the map object says flip") {
            val flower = spawn("daisy0", flip = true)

            stepTo(1)

            flower.defaultSprite.isFlipX.shouldBeTrue()
        }
    }

    describe("the water in a pipe window") {

        fun glintsAt(window: PumpworksDecor, at: Int): List<Pair<Float, Float>> {
            stepTo(at)
            val glints = mutableListOf<Pair<Float, Float>>()
            val batch = mockk<Batch>()
            every { batch.draw(any<TextureRegion>(), any(), any(), any(), any()) } answers {
                glints.add(secondArg<Float>() to thirdArg())
            }
            window.defaultSprite.draw(batch)
            return glints
        }

        it("moves while the pumps run and holds still while they rest") {
            val window = spawn("water", width = 19f / 16f, height = 3f / 16f)

            val start = glintsAt(window, 0)
            val running = glintsAt(window, 12)
            val rest = glintsAt(window, 24)
            val laterRest = glintsAt(window, 35)

            running shouldNotBe start
            rest shouldBe start
            laterRest shouldBe start
        }

        it("keeps every draw inside the window") {
            val window = spawn("water", width = 19f / 16f, height = 3f / 16f)

            (0 until 24).forEach { at ->
                glintsAt(window, at).forEach { (x, y) ->
                    withClue("frame=$at, x=$x, y=$y") {
                        (x >= PPM && x <= PPM + 19f / 16f * PPM - 2f).shouldBeTrue()
                        (y >= PPM && y <= PPM + 3f / 16f * PPM - 2f).shouldBeTrue()
                    }
                }
            }
        }
    }

    describe("the belts") {

        data class BeltDraw(val x: Float, val width: Float, val height: Float, val frame: Int, val artWidth: Int)

        fun spawnBelt(direction: String? = "right", widthPixels: Int = 40, heightPixels: Int = BELT_HEIGHT) = spawn(
            region = "belt",
            width = widthPixels / PPM,
            height = heightPixels / PPM,
            direction = direction
        )

        fun beltDrawsAt(belt: PumpworksDecor, at: Int): List<BeltDraw> {
            stepTo(at)
            val draws = mutableListOf<BeltDraw>()
            val batch = mockk<Batch>()
            every { batch.draw(any<TextureRegion>(), any(), any(), any(), any()) } answers {
                val region = firstArg<TextureRegion>()
                region.regionHeight shouldBe BELT_HEIGHT
                draws.add(
                    BeltDraw(
                        x = secondArg(),
                        width = arg(3),
                        height = arg(4),
                        frame = region.regionX / BELT_WIDTH,
                        artWidth = region.regionWidth
                    )
                )
            }
            belt.defaultSprite.draw(batch)
            return draws
        }

        it("repeats whole segments from the left end and crops the last one at the end of the run") {
            val belt = spawnBelt(widthPixels = 40)

            val draws = beltDrawsAt(belt, 0)

            draws.map { it.x } shouldBe listOf(PPM, PPM + 16f, PPM + 32f)
            draws.map { it.artWidth } shouldBe listOf(16, 16, 8)
            draws.forEach { draw ->
                draw.width shouldBe draw.artWidth.toFloat()
                draw.height shouldBe BELT_HEIGHT.toFloat()
            }
        }

        it("shows the same frame in each segment, so that the tread runs on with no seam") {
            val belt = spawnBelt(widthPixels = 64)

            val draws = beltDrawsAt(belt, 5)

            draws.map { it.frame } shouldBe listOf(5, 5, 5, 5)
        }

        it("moves its top the way of its direction while the wheels turn and stops at frame 0 with them") {
            val right = spawnBelt(direction = "right")
            val left = spawnBelt(direction = "left")

            val shown = listOf(0, 1, 3, 23, 24, 30, 37).map { at ->
                beltDrawsAt(right, at).first().frame to beltDrawsAt(left, at).first().frame
            }

            shown shouldBe listOf(0 to 0, 1 to 7, 3 to 5, 7 to 1, 0 to 0, 0 to 0, 1 to 7)
        }

        it("draws just behind the wheels, and both under every other entity") {
            val wheel = spawn("wheel")
            val smallWheel = spawn("wheel_small")
            val belt = spawnBelt()
            val lowestOtherEntity = listOf(
                SunBeam.PRIORITY.value,
                SandstormDecor.PRIORITY.value,
                SandstormZone.BACK_STRIPS_PRIORITY.value,
                SandstormZone.SHINE_PRIORITY.value,
                PumpworksArt.DAISY_0.priority,
                PumpworksArt.SPRAY_0.priority
            ).min()

            wheel.defaultSprite.priority shouldBe DrawingPriority(
                section = DrawingSection.PLAYGROUND,
                value = PUMPWORKS_WHEEL_PRIORITY
            )
            smallWheel.defaultSprite.priority shouldBe wheel.defaultSprite.priority
            belt.defaultSprite.priority.section shouldBe DrawingSection.PLAYGROUND
            belt.defaultSprite.priority.value shouldBe PUMPWORKS_BELT_PRIORITY
            (PUMPWORKS_WHEEL_PRIORITY < lowestOtherEntity).shouldBeTrue()
        }

        it("fails at its spawn without a direction of left or right") {
            shouldThrow<IllegalArgumentException> { spawnBelt(direction = null) }
            shouldThrow<IllegalArgumentException> { spawnBelt(direction = "up") }
        }

        it("fails at its spawn when it is not as tall as its art or its width is off the art pixels") {
            shouldThrow<IllegalArgumentException> { spawnBelt(heightPixels = 6) }
            shouldThrow<IllegalArgumentException> { spawnBelt(heightPixels = 16) }
            shouldThrow<IllegalArgumentException> { spawnBelt(widthPixels = 41) }
        }
    }

    describe("the rooms of a pumpworks decor") {

        it("keeps its clock across the rooms of its list and is culled when the player leaves them") {
            val wheel = spawn("wheel")
            stepTo(4)

            sendRoomEvent(services, EventType.END_ROOM_TRANS, stormTestRoom("b"))
            services.events.run()
            stepTo(6)
            culled.shouldBeEmpty()
            wheel.frame() shouldBe 6

            sendRoomEvent(services, EventType.END_ROOM_TRANS, stormTestRoom("c"))
            services.events.run()
            stepTo(7)
            culled shouldBe listOf(wheel)
        }

        it("is culled at a room set with no transition out of its list, and at each level reset") {
            val wheel = spawn("wheel")
            sendRoomEvent(services, EventType.SET_TO_ROOM_NO_TRANS, stormTestRoom("b"))
            engine.update(0f)
            culled.shouldBeEmpty()

            sendRoomEvent(services, EventType.SET_TO_ROOM_NO_TRANS, stormTestRoom("c"))
            engine.update(0f)
            culled shouldBe listOf(wheel)

            culled.clear()
            engine.reset()
            val next = spawn("wheel")
            sendRoomEvent(services, EventType.LEVEL_RESET, stormTestRoom("b"))
            engine.update(0f)
            culled shouldBe listOf(next)
        }
    }

    describe("a bad map object") {

        it("fails at its spawn for an unknown region") {
            shouldThrow<IllegalArgumentException> { spawn("wheel_huge") }
        }

        it("fails at its spawn without a room list") {
            shouldThrow<IllegalArgumentException> { spawn("wheel", rooms = null) }
        }

        it("fails at its spawn without a bank of 0 or 1") {
            shouldThrow<IllegalArgumentException> { spawn("lamp", bank = 2) }
        }
    }
})
