package com.megaman.maverick.game.entities.blocks

import com.badlogic.gdx.files.FileHandle
import com.badlogic.gdx.utils.XmlReader
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.shapes.IGameShape2D
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.maverick.game.engine.world.body.IFixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss
import com.megaman.maverick.game.entities.contracts.IProjectileEntity
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.megaman.Megaman
import com.megaman.maverick.game.state.GameMode
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.world.body.FixtureLabel
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.hasFixtureLabel
import com.megaman.maverick.game.world.contacts.rules.ProjectileRule
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.mockk.mockk
import java.io.File

private const val MAP = "../assets/tiled_maps/tmx/WilyStage3_v4.tmx"

private class WallTestShot(services: MegaServices, override var owner: IGameEntity?) : MegaGameEntity(services),
    IProjectileEntity {

    var hitBlocks = 0

    init {
        init()
    }

    override var size = Size.MEDIUM

    override fun getType() = EntityType.PROJECTILE

    override fun defineBodyComponent(): BodyComponent = error("not used")

    override fun defineSpritesComponent(): SpritesComponent = error("not used")

    override fun hitBlock(blockFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) {
        hitBlocks++
    }
}

class BossArenaWallTest : DescribeSpec({

    lateinit var services: MegaServices

    fun spawned(): BossArenaWall {
        val wall = BossArenaWall(services)
        wall.init()
        wall.onSpawn(props(ConstKeys.BOUNDS pairTo GameRectangle().setSize(
            width = 72f,
            height = 384f
        )))
        return wall
    }

    fun hit(wall: BossArenaWall, shot: WallTestShot) {
        val body = Body(
            type = BodyType.ABSTRACT,
            x = 0f,
            y = 0f,
            width = 32f,
            height = 32f
        )
        val fixture = Fixture(
            body = body,
            type = FixtureType.PROJECTILE,
            rawShape = GameRectangle(
                x = 0f,
                y = 0f,
                width = 32f,
                height = 32f
            )
        )
        fixture.putProperty(
            key = ConstKeys.ENTITY,
            p = shot
        )
        ProjectileRule(GameMode.SINGLE.rules).onBegin(
            a = fixture,
            b = wall.blockFixture,
            delta = 0f
        )
    }

    beforeEach {
        services = testServices(engine = mockk<GameEngine>(relaxed = true))
    }

    describe("BossArenaWall") {
        it("lets a projectile of the boss pass") {
            val shot = WallTestShot(
                services = services,
                owner = mockk<WilyFinalBoss>(relaxed = true)
            )
            hit(
                wall = spawned(),
                shot = shot
            )
            shot.hitBlocks shouldBe 0
        }

        it("stops a projectile of a player") {
            val shot = WallTestShot(
                services = services,
                owner = mockk<Megaman>(relaxed = true)
            )
            hit(
                wall = spawned(),
                shot = shot
            )
            shot.hitBlocks shouldBe 1
        }

        it("stops a projectile with no owner") {
            val shot = WallTestShot(
                services = services,
                owner = null
            )
            hit(
                wall = spawned(),
                shot = shot
            )
            shot.hitBlocks shouldBe 1
        }

        it("keeps the touchies of a plain block, so it can be wall-jumped and stood on") {
            val wall = spawned()
            wall.blockFixture.hasFixtureLabel(FixtureLabel.NO_SIDE_TOUCHIE) shouldBe false
            wall.blockFixture.hasFixtureLabel(FixtureLabel.NO_FEET_TOUCHIE) shouldBe false
            wall.blockFixture.hasFixtureLabel(FixtureLabel.NO_BODY_TOUCHIE) shouldBe false
        }
    }

    describe("the side walls of the Wily final boss room") {
        it("are boss arena walls with no other labels") {
            val root = XmlReader().parse(FileHandle(File(MAP)))
            val groups = root.getChildrenByName("objectgroup")
            fun XmlReader.Element.num(name: String) = getFloatAttribute(name, 0f)

            val room = groups.single { it.getAttribute("name") == "game_rooms" }
                .getChildrenByName("object").single { it.getAttribute("name", null) == "wily_room" }
            val left = room.num("x")
            val right = left + room.num("width")
            val top = room.num("y")
            val bottom = top + room.num("height")

            // a wall crosses one side edge of the room over at least half its height; the floor is wide and low
            val walls = groups.single { it.getAttribute("name") == "blocks" }.getChildrenByName("object")
                .filter { it.num("height") > it.num("width") }
                .filter { wall ->
                    val y0 = maxOf(wall.num("y"), top)
                    val y1 = minOf(wall.num("y") + wall.num("height"), bottom)
                    y1 - y0 >= (bottom - top) / 2f
                }
                .filter { wall ->
                    val x0 = wall.num("x")
                    val x1 = x0 + wall.num("width")
                    left in x0..x1 || right in x0..x1
                }

            walls shouldHaveSize 2
            walls.forEach { wall ->
                wall.getAttribute("name", null) shouldBe BossArenaWall.TAG
                wall.getChildByName("properties") shouldBe null
            }
        }
    }
})
