package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.cullables.CullablesSystem
import com.maverick.game.engine.cullables.GameEntityCuller
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.systems.GameSystem
import com.maverick.game.engine.updatables.UpdatablesSystem
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.blocks.BreakableBlock
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.projectiles.Asteroid
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.utils.GameObjectPools
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import kotlin.math.roundToInt

private const val PPM = ConstVals.PPM.toFloat()
private const val DT = 1f / 60f
private const val STRIP_WIDTH = 64
private const val STRIP_HEIGHT = 8

class BreakupChipsTest : DescribeSpec({

    lateinit var engine: GameEngine
    lateinit var services: MegaServices

    beforeEach {
        engine = GameEngine(Array<GameSystem>().apply {
            add(UpdatablesSystem())
            add(CullablesSystem(object : GameEntityCuller {
                override fun cull(entity: IGameEntity) {
                    entity.destroy()
                }
            }))
        })
        services = testServices(engine = engine)
        val texture = mockk<Texture>(relaxed = true)
        every { texture.width } returns 1024
        every { texture.height } returns 1024
        val atlas = mockk<TextureAtlas>()
        every { atlas.findRegion(any()) } answers { AtlasRegion(texture, 0, 0, STRIP_WIDTH, STRIP_HEIGHT) }
        every { atlas.findRegion(any(), any()) } answers { AtlasRegion(texture, 0, 0, STRIP_WIDTH, STRIP_HEIGHT) }
        every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
        MegaEntityFactory.init(services)
    }

    afterEach {
        engine.reset()
        MegaEntityFactory.reset()
        val left = Array<MegaGameEntity>()
        EntityType.entries.forEach { type -> MegaGameEntities.getOfType(type).forEach { left.add(it) } }
        left.forEach { MegaGameEntities.remove(it) }
    }

    fun chips(): List<FallingPiece> {
        val pieces = mutableListOf<FallingPiece>()
        MegaGameEntities.getOfType(EntityType.DECORATION).forEach { if (it is FallingPiece) pieces.add(it) }
        return pieces
    }

    fun sprites(entity: IGameEntity): List<GameSprite> {
        val component = entity.getComponent(SpritesComponent::class)!!
        component.preProcess(0f)
        return component.sprites.values().map { it as GameSprite }.toList()
    }

    fun step(seconds: Float) = repeat((seconds / DT).roundToInt()) {
        engine.update(DT)
        GameObjectPools.performNextReclaim()
    }

    describe("the chips of a broken block") {

        it("throws 4 pieces of the block color, each with its own chip and start pose") {
            FallingPiece.load(services, emptyArray())
            BreakableBlock.throwChips(
                center = Vector2(PPM / 2f, PPM / 2f),
                color = BlockPieceColor.RED
            )
            engine.update(0f)
            val pieces = chips()
            pieces.map { it.key } shouldBe listOf(1, 4, 2, 5).map { "BlockPiece/red/chip$it" }
            pieces.map { sprites(it).first().regionX } shouldBe listOf(0, 6, 4, 2).map { it * STRIP_WIDTH / 8 }
        }

        it("steps through the drawn poses of the strip and never turns the sprite") {
            FallingPiece.load(services, emptyArray())
            BreakableBlock.throwChips(
                center = Vector2(PPM / 2f, PPM / 2f),
                color = BlockPieceColor.GOLD
            )
            engine.update(0f)
            val piece = chips().first()
            val seen = mutableSetOf<Int>()
            repeat(120) {
                engine.update(DT)
                val sprite = sprites(piece).first()
                sprite.rotation shouldBe 0f
                sprite.regionWidth shouldBe STRIP_WIDTH / 8
                seen.add(sprite.regionX)
            }
            seen shouldBe (0 until 8).map { it * STRIP_WIDTH / 8 }.toSet()
        }
    }

    describe("an asteroid that explodes") {

        it("throws 6 chips of its own color once, hidden for the first 0.048 s") {
            val asteroid = MegaEntityFactory.fetch(Asteroid::class)!!
            asteroid.spawn(props(ConstKeys.POSITION pairTo Vector2(PPM, PPM), ConstKeys.TYPE pairTo Asteroid.BLUE))
            engine.update(0f)
            asteroid.explodeAndDie()
            asteroid.explodeAndDie()
            engine.update(0f)
            val pieces = chips()
            pieces.map { it.key } shouldBe (1..6).map { "Asteroid/Blue/chip$it" }
            pieces.forEach { sprites(it).first().hidden shouldBe true }
            step(0.1f)
            pieces.forEach { sprites(it).first().hidden shouldBe false }
        }
    }

    describe("the intro ceiling debris") {

        fun spawnDebris(): IntroCeilingDebris {
            val spawnProps = props()
            for (i in 0 until IntroCeilingDebris.MARKERS) spawnProps.put(
                IntroCeilingDebris.MARKER_KEYS[i],
                RectangleMapObject(1000f + 100f * i, 500f, PPM, PPM)
            )
            val debris = MegaEntityFactory.fetch(IntroCeilingDebris::class)!!
            debris.spawn(spawnProps)
            engine.update(0f)
            return debris
        }

        it("breaks off in waves from the markers") {
            val debris = spawnDebris()
            val start = sprites(debris)
            start.size shouldBe 24
            start.count { !it.hidden } shouldBe 5
            start.first().x + start.first().width / 2f shouldBe 1216f
            start.first().y + start.first().height / 2f shouldBe 516f
            step(0.5f)
            val later = sprites(debris)
            later.count { it.hidden } shouldBe 0
            later.first().x + later.first().width / 2f shouldBe 1112f
            later.first().y + later.first().height / 2f shouldBe 256f
        }

        it("is gone after 1.5 s and not before") {
            val debris = spawnDebris()
            step(1.4f)
            debris.existenceState.liveAfterUpdate shouldBe true
            step(0.2f)
            debris.existenceState.liveNow shouldBe false
        }

        it("is gone at a room transition") {
            val debris = spawnDebris()
            services.events.submitEvent(Event(EventType.BEGIN_ROOM_TRANS))
            services.events.run()
            step(DT)
            debris.existenceState.liveAfterUpdate shouldBe false
        }
    }
})
