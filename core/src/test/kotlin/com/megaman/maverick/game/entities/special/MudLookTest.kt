package com.megaman.maverick.game.entities.special

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.audio.AudioComponent
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Speed
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyType
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.decorations.Splash
import com.megaman.maverick.game.entities.decorations.Splash.SplashType
import com.megaman.maverick.game.entities.decorations.UnderWaterBubble
import com.megaman.maverick.game.entities.enemies.CanonHopper
import com.megaman.maverick.game.entities.items.HealthBulb
import com.megaman.maverick.game.entities.players.PlayerSabreSlash
import com.megaman.maverick.game.entities.state.TagsComponent
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.BodyFixtureDef
import com.megaman.maverick.game.world.body.FixtureType
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import io.kotest.matchers.ints.shouldBeInRange
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import java.util.IdentityHashMap

private val BLACK = Color.toFloatBits(0f, 0f, 0f, 1f)

private fun sprite(section: DrawingSection, priority: Int, x: Float, y: Float, width: Float, height: Float) =
    GameSprite(DrawingPriority(section, priority)).apply {
        val texture = mockk<Texture>(relaxed = true)
        every { texture.width } returns 1024
        every { texture.height } returns 1024
        setRegion(TextureRegion(texture, 0, 0, 32, 32))
        setBounds(x * BAYOU_PPM, y * BAYOU_PPM, width * BAYOU_PPM, height * BAYOU_PPM)
    }

/** An entity with sprites and no body, so a mud never counts it as inside. */
private class Drawn(services: MegaServices, private val entityType: EntityType, private val tagName: String? = null) :
    MegaGameEntity(services), ISpritesEntity {

    override fun init(vararg params: Any) {
        super.init()
        addComponent(SpritesComponent())
    }

    override fun defineTagsComponent() = if (tagName != null) TagsComponent(tagName) else super.defineTagsComponent()

    override fun getType() = entityType
}

/** A still body with a body fixture and sprites. */
private class DrawnBody(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ISpritesEntity {

    override fun init(vararg params: Any) {
        super.init()
        val body = Body(BodyType.DYNAMIC)
        body.setSize(BAYOU_PPM, BAYOU_PPM)
        addComponent(BodyComponentCreator.create(this, body, BodyFixtureDef.of(FixtureType.BODY)))
        addComponent(SpritesComponent())
    }

    override fun getType() = EntityType.ENEMY
}

class MudLookTest : DescribeSpec({

    lateinit var rig: BayouRig

    beforeEach { rig = BayouRig() }

    afterEach { rig.tearDown() }

    fun ticksUntilWaveFrameChanges(): Int {
        val start = Mud.waveFrame
        var count = 0
        while (Mud.waveFrame == start) {
            rig.tick()
            count++
        }
        return count
    }

    fun GameSprite.regionCell() = regionX / regionWidth to regionY / regionHeight

    describe("the wave frame") {
        fun ticksPerFrame(muds: Int): Int {
            repeat(muds) { rig.mud(-20f + 12f * it, 0f, 10f, 3f) }
            ticksUntilWaveFrameChanges()
            return ticksUntilWaveFrameChanges()
        }

        it("advances once each 0.2 s with one mud") {
            ticksPerFrame(1) shouldBeInRange 11..13
        }

        it("advances at the same speed with three muds") {
            ticksPerFrame(3) shouldBeInRange 11..13
        }

        it("is shown by every mud surface and every mud splash") {
            val muds = listOf(rig.mud(-20f, 0f, 10f, 3f), rig.mud(-8f, 0f, 10f, 3f))
            val seen = HashSet<Pair<Int, Int>>()
            repeat(4) {
                ticksUntilWaveFrameChanges()
                val splash = rig.splash(0f, 3f, SplashType.MUD)
                val outline = muds[0].sprites["surface_waves_outline_0"]!!.regionCell()
                seen.add(outline)
                for (mud in muds) for (key in arrayOf("surface_waves_outline_0", "surface_background_3", "fill_2"))
                    mud.sprites[key]!!.regionCell() shouldBe outline
                splash.defaultSprite.regionCell().second shouldBe Mud.waveFrame
            }
            seen.size shouldBe Mud.WAVE_FRAMES
        }
    }

    describe("a mud splash") {
        it("starts on a tile column") {
            rig.mud(-20f, 0f, 40f, 3f)
            for (x in floatArrayOf(0.3f, 1.5f, 2.8f, -3.4f))
                (rig.splash(x, 3f, SplashType.MUD).defaultSprite.x % BAYOU_PPM == 0f) shouldBe true
        }

        it("shows the frame of its age on the row of the wave frame") {
            rig.mud(-20f, 0f, 40f, 3f)
            val splash = rig.splash(0f, 3f, SplashType.MUD)
            splash.defaultSprite.regionCell() shouldBe (0 to Mud.waveFrame)
            for ((ticks, stage) in listOf(5 to 1, 5 to 2, 4 to 3, 6 to 4, 2 to 4)) {
                rig.ticks(ticks)
                splash.defaultSprite.regionCell() shouldBe (stage to Mud.waveFrame)
            }
        }

        it("draws none of itself over a terrain block") {
            val block = rig.block(5f, 0f, 1f, 3f)
            val quads = drawnQuads(rig.splash(5f, 3f, SplashType.MUD).defaultSprite)
            quads.size shouldBeInRange 1..4
            val bounds = block.body.getBounds(GameRectangle())
            for (quad in quads) {
                val overlapsX = quad.xs().min() < bounds.getMaxX() && quad.xs().max() > bounds.getX()
                val overlapsY = quad.ys().min() < bounds.getMaxY() && quad.ys().max() > bounds.getY()
                (overlapsX && overlapsY) shouldBe false
            }
        }

        it("draws whole away from terrain") {
            rig.block(5f, 0f, 1f, 3f)
            val sprite = rig.splash(15f, 3f, SplashType.MUD).defaultSprite
            val quads = drawnQuads(sprite)
            quads shouldHaveSize 1
            (quads[0].xs().max() - quads[0].xs().min()) shouldBe sprite.width
            (quads[0].ys().max() - quads[0].ys().min()) shouldBe sprite.height
        }
    }

    describe("a bubble") {
        it("draws in its own colours under the mud surface, and no silhouette is drawn for it") {
            val mud = rig.mud(-5f, 0f, 10f, 3f)
            val bubble = rig.spawned(
                MegaEntityFactory.fetch(UnderWaterBubble::class)!!,
                props(
                    ConstKeys.POSITION pairTo Vector2(0f, BAYOU_PPM),
                    ConstKeys.DIRECTION pairTo Direction.UP,
                    ConstKeys.SPEED pairTo Speed.SLOW
                )
            )
            rig.tick()
            bubble.getComponent(SpritesComponent::class)!!.preProcess(0f)
            val color = bubble.sprites.values().first().color
            (color.r to color.g to color.b) shouldBe (1f to 1f to 1f)
            drawnQuads(mud.sprites[Mud.TAG]!!).shouldBeEmpty()
            drawnQuads(mud.sprites["${Mud.TAG}_foreground"]!!).shouldBeEmpty()
        }
    }

    describe("the mud splash sound") {
        class Watched(val splashes: Int, val sounds: Int, val overlapping: Int)

        val counted = IdentityHashMap<Splash, Int>()

        fun watch(ticks: Int, sound: SoundAsset, action: () -> Unit = {}): Watched {
            val seen = IdentityHashMap<Splash, Int>()
            var sounds = 0
            var overlapping = 0
            fun look() {
                val active = rig.splashes()
                counted.keys.retainAll(active)
                for (splash in active) {
                    seen[splash] = 1
                    val requests = splash.getComponent(AudioComponent::class)!!.playSoundRequests
                        .filter { it.source == sound }
                    val already = counted[splash] ?: 0
                    if (requests.size > already) {
                        sounds += requests.size - already
                        overlapping += requests.drop(already).count { it.allowOverlap == true }
                        counted[splash] = requests.size
                    }
                }
            }
            action()
            look()
            repeat(ticks) {
                rig.tick()
                look()
            }
            return Watched(seen.size, sounds, overlapping)
        }

        beforeEach { counted.clear() }

        it("plays once when a player enters the mud and once when it leaves") {
            rig.block(-10f, -1f, 20f, 1f)
            rig.mud(-5f, 0f, 10f, 3f)
            val entering = watch(30, SoundAsset.MUD_SPLASH_SOUND) { rig.walker.place(0f, 3.5f) }
            entering.sounds shouldBe 1
            entering.overlapping shouldBe 0
            val leaving = watch(10, SoundAsset.MUD_SPLASH_SOUND) { rig.walker.place(20f, 10f) }
            leaving.sounds shouldBe 1
        }

        it("plays once when an item enters the mud and once when it leaves") {
            rig.block(-10f, -1f, 20f, 1f)
            rig.mud(-5f, 0f, 10f, 3f)
            val bulb = rig.spawned(
                MegaEntityFactory.fetch(HealthBulb::class)!!,
                props(
                    ConstKeys.BOUNDS pairTo tilesRect(0f, 3.5f, 1f, 1f),
                    ConstKeys.CULL_OUT_OF_BOUNDS pairTo false
                )
            )
            watch(45, SoundAsset.MUD_SPLASH_SOUND).sounds shouldBe 1
            watch(ticks = 10, sound = SoundAsset.MUD_SPLASH_SOUND) {
                bulb.body.setX(8f * BAYOU_PPM)
            }.sounds shouldBe 1
        }

        it("plays for a lily pad bounce") {
            rig.block(-10f, -2f, 20f, 1f)
            rig.lilyPad(0f, 0f)
            watch(20, SoundAsset.MUD_SPLASH_SOUND) { rig.walker.place(0.5f, 2f) }.sounds shouldBe 1
        }

        it("does not play for a hopper's landing on the mud") {
            rig.block(-20f, -2f, 40f, 1f)
            rig.mud(-10f, -1f, 20f, 1f)
            rig.walker.place(15f, 0f)
            rig.spawned(
                MegaEntityFactory.fetch(CanonHopper::class)!!,
                props(
                    ConstKeys.BOUNDS pairTo tilesRect(-0.75f, 0f, 1.5f, 1f),
                    ConstKeys.CULL_OUT_OF_BOUNDS pairTo false,
                    ConstKeys.CULL_EVENTS pairTo false
                )
            )
            val watched = watch(150, SoundAsset.MUD_SPLASH_SOUND)
            watched.splashes shouldBe 1
            watched.sounds shouldBe 0
        }

        it("does not play on a mud with splash sounds off, which still splashes") {
            rig.block(-10f, -1f, 20f, 1f)
            rig.mud(-5f, 0f, 10f, 3f, ConstKeys.SPLASH to false)
            val watched = watch(30, SoundAsset.MUD_SPLASH_SOUND) { rig.walker.place(0f, 3.5f) }
            watched.splashes shouldBe 1
            watched.sounds shouldBe 0
        }

        it("leaves the water splash silent as before") {
            rig.block(-10f, -1f, 20f, 1f)
            rig.water(-5f, 0f, 10f, 3f)
            val watched = watch(30, SoundAsset.SPLASH_SOUND) { rig.walker.place(0f, 3.5f) }
            watched.splashes shouldBe 1
            watched.sounds shouldBe 0
        }

        it("leaves the sounds of the other splash types as before") {
            soundsOf(rig.splash(0f, 0f, SplashType.SAND), SoundAsset.BRUSH_SOUND) shouldBe 1
            soundsOf(rig.splash(3f, 0f, SplashType.BLUE, ConstKeys.SOUND to true), SoundAsset.SPLASH_SOUND) shouldBe 1
            soundsOf(rig.splash(6f, 0f, SplashType.BLUE), SoundAsset.SPLASH_SOUND) shouldBe 0
            soundsOf(rig.splash(9f, 0f, SplashType.MUD), SoundAsset.MUD_SPLASH_SOUND) shouldBe 0
        }
    }

    describe("the mud silhouette") {
        val clipY = 3f * BAYOU_PPM - Mud.SILHOUETTE_CLIP_DEPTH

        fun drawn(type: EntityType, vararg sprites: GameSprite, tag: String? = null): Drawn {
            val entity = rig.spawned(Drawn(rig.services, type, tag), props())
            sprites.forEachIndexed { i, sprite -> entity.sprites.put("s$i", sprite) }
            return entity
        }

        fun silhouettes(mud: Mud) = drawnQuads(mud.sprites[Mud.TAG]!!)

        fun foregroundSilhouettes(mud: Mud) = drawnQuads(mud.sprites["${Mud.TAG}_foreground"]!!)

        fun List<FloatArray>.shouldAllBeUnder(maxY: Float, minX: Float, maxX: Float) = forEach { quad ->
            quad[2] shouldBe BLACK
            quad.ys().max() shouldBeLessThanOrEqual maxY
            quad.xs().min() shouldBeGreaterThanOrEqual minX
            quad.xs().max() shouldBeLessThanOrEqual maxX
        }

        it("draws a projectile black only below the mud line") {
            val mud = rig.mud(-5f, 0f, 10f, 3f)
            drawn(EntityType.PROJECTILE, sprite(DrawingSection.PLAYGROUND, 10, 0f, 2.5f, 1f, 1f))
            val quads = silhouettes(mud)
            quads.shouldHaveSize(1)
            quads.shouldAllBeUnder(clipY, 0f, BAYOU_PPM)
            quads[0].ys().max() shouldBe (clipY plusOrMinus 2f)
            quads[0].ys().min() shouldBe 2.5f * BAYOU_PPM
        }

        it("draws a rotated projectile black at its rotation") {
            val mud = rig.mud(-5f, 0f, 10f, 3f)
            val rotated = sprite(DrawingSection.PLAYGROUND, 10, 0f, 1f, 1f, 1f).apply {
                setOriginCenter()
                rotation = 30f
            }
            drawn(EntityType.PROJECTILE, rotated)
            val quads = silhouettes(mud)
            quads.shouldHaveSize(1)
            quads[0][2] shouldBe BLACK
            val vertices = rotated.vertices
            for (i in 0 until 4) {
                quads[0][i * 5] shouldBe (vertices[i * 5] plusOrMinus 0.01f)
                quads[0][i * 5 + 1] shouldBe (vertices[i * 5 + 1] plusOrMinus 0.01f)
            }
        }

        it("draws a projectile's background and foreground sprites black, each in its own pass") {
            val mud = rig.mud(-5f, 0f, 10f, 3f)
            drawn(EntityType.PROJECTILE, sprite(DrawingSection.BACKGROUND, 0, 0f, 1f, 1f, 1f))
            drawn(EntityType.PROJECTILE, sprite(DrawingSection.FOREGROUND, 0, 2f, 1f, 1f, 1f))
            val playground = silhouettes(mud)
            playground.shouldHaveSize(1)
            playground.shouldAllBeUnder(clipY, 0f, BAYOU_PPM)
            val foreground = foregroundSilhouettes(mud)
            foreground.shouldHaveSize(1)
            foreground.shouldAllBeUnder(clipY, 2f * BAYOU_PPM, 3f * BAYOU_PPM)
        }

        it("draws black only the part of a projectile in the mud") {
            val mud = rig.mud(-5f, 0f, 10f, 3f)
            drawn(EntityType.PROJECTILE, sprite(DrawingSection.PLAYGROUND, 10, 4.5f, 1f, 1f, 1f))
            val quads = silhouettes(mud)
            quads.shouldHaveSize(1)
            quads.shouldAllBeUnder(clipY, 4.5f * BAYOU_PPM, 5f * BAYOU_PPM)
            quads[0].xs().max() shouldBe 5f * BAYOU_PPM
        }

        it("draws a sabre slash black below the mud line") {
            val mud = rig.mud(-5f, 0f, 10f, 3f)
            drawn(EntityType.OTHER, sprite(DrawingSection.PLAYGROUND, 2, -1f, 1f, 2f, 1f), tag = PlayerSabreSlash.TAG)
            val quads = silhouettes(mud)
            quads.shouldHaveSize(1)
            quads.shouldAllBeUnder(clipY, -BAYOU_PPM, BAYOU_PPM)
        }

        it("does not draw another entity's sprites outside the mud's inside set") {
            val mud = rig.mud(-5f, 0f, 10f, 3f)
            drawn(EntityType.ENEMY, sprite(DrawingSection.PLAYGROUND, 2, 0f, 1f, 1f, 1f))
            silhouettes(mud).shouldBeEmpty()
        }

        it("draws a body flush at the mud's wall black past the mud edge, and not its foreground sprite") {
            val mud = rig.mud(-5f, 0f, 10f, 3f)
            val body = rig.spawned(DrawnBody(rig.services), props())
            body.body.setPosition(-5f * BAYOU_PPM, BAYOU_PPM)
            body.sprites.put("body", sprite(DrawingSection.PLAYGROUND, 5, -5.5f, 1f, 2f, 1f))
            body.sprites.put("front", sprite(DrawingSection.FOREGROUND, 0, -5.5f, 1f, 2f, 1f))
            rig.tick()
            val quads = silhouettes(mud)
            quads.shouldHaveSize(1)
            quads[0][2] shouldBe BLACK
            quads[0].xs().min() shouldBe -5.5f * BAYOU_PPM
            quads[0].xs().min() shouldBeLessThan -5f * BAYOU_PPM
            foregroundSilhouettes(mud).shouldBeEmpty()
        }
    }
})
