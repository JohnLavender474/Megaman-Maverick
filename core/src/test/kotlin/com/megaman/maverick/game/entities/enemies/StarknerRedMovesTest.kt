package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Intersector
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Rectangle
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.camera.CameraView
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.interfaces.IDirectional
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.cullables.CullablesSystem
import com.maverick.game.engine.cullables.GameEntityCuller
import com.maverick.game.engine.damage.IDamageableEntity
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.EntityExistenceState
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.players.IPlayer
import com.maverick.game.engine.points.PointsSystem
import com.maverick.game.engine.systems.GameSystem
import com.maverick.game.engine.updatables.UpdatablesSystem
import com.maverick.game.engine.world.WorldSystem
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.contacts.ContactRuleDispatcher
import com.maverick.game.engine.world.container.SimpleGridWorldContainer
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.enemies.Starkner.StarknerPhase
import com.megaman.maverick.game.entities.enemies.Starkner.StarknerState
import com.megaman.maverick.game.entities.enemies.starkner.StarknerMove
import com.megaman.maverick.game.entities.decorations.StarknerMeteorHole
import com.megaman.maverick.game.entities.decorations.BulletResidual
import com.megaman.maverick.game.entities.projectiles.StarknerFlare
import com.megaman.maverick.game.entities.projectiles.StarknerFlare.StarknerFlareMode
import com.megaman.maverick.game.entities.projectiles.StarknerShard
import com.megaman.maverick.game.entities.projectiles.StarknerShardFrame
import com.megaman.maverick.game.entities.projectiles.starknerShardFrame
import com.megaman.maverick.game.oneRegionAtlas
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.players.WorldGravity
import com.megaman.maverick.game.state.GameMode
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.testTexture
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getCenter
import com.megaman.maverick.game.world.collisions.MegaCollisionHandler
import com.megaman.maverick.game.world.contacts.MegaContactFilter
import com.megaman.maverick.game.world.contacts.megaContactRules
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import io.mockk.clearAllMocks
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

private const val FRAME = 1f / 60f
private const val PPM = ConstVals.PPM.toFloat()
private const val ROOM_WIDTH = 16f

class StarknerRedMovesTest : DescribeSpec({

    lateinit var engine: GameEngine
    lateinit var services: MegaServices
    lateinit var playerBody: Body
    lateinit var camera: OrthographicCamera
    lateinit var cullables: CullablesSystem

    beforeEach {
        val players = mockk<MegaPlayers>(relaxed = true)
        val container = SimpleGridWorldContainer(ConstVals.PPM)
        val world = WorldSystem(
            ppm = ConstVals.PPM,
            fixedStep = 1f / 150f,
            worldContainerSupplier = { container },
            contactListener = ContactRuleDispatcher(
                megaContactRules(players, WorldGravity(players), GameMode.SINGLE.rules) { _, _ -> false }
            ),
            collisionHandler = MegaCollisionHandler { container },
            contactFilter = MegaContactFilter()
        )
        cullables = CullablesSystem(object : GameEntityCuller {
            override fun cull(entity: IGameEntity) {
                entity.destroy()
            }
        })
        cullables.on = false
        engine = GameEngine(Array<GameSystem>().apply {
            add(world)
            add(cullables)
            add(PointsSystem())
            add(UpdatablesSystem())
        })
        camera = OrthographicCamera().apply {
            viewportWidth = ROOM_WIDTH * PPM
            viewportHeight = 14f * PPM
            position.set(8f * PPM, 6f * PPM, 0f)
        }
        services = testServices(engine = engine, players = players, gameCamera = CameraView(camera))
        services.levelState.worldContainer = container
        val atlas = oneRegionAtlas()
        every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
        playerBody = Body(BodyType.ABSTRACT)
        playerBody.setSize(PPM, 1.5f * PPM)
        val target = mockk<IPlayer>(relaxed = true, moreInterfaces = arrayOf(IDirectional::class))
        every { (target as IDirectional).direction } returns Direction.UP
        every { target.getComponent(BodyComponent::class) } returns BodyComponent(playerBody)
        every { target.existenceState } returns EntityExistenceState.LIVE
        every { services.players.targetFor(any()) } returns target
        MegaEntityFactory.init(services)
    }

    afterEach {
        engine.reset()
        MegaEntityFactory.reset()
        val left = Array<MegaGameEntity>()
        EntityType.entries.forEach { type -> MegaGameEntities.getOfType(type).forEach { left.add(it) } }
        left.forEach { MegaGameEntities.remove(it) }
        clearAllMocks(answers = false)
    }

    fun block(x: Float, y: Float, width: Float, height: Float) {
        Block(services).spawn(
            props(ConstKeys.BOUNDS pairTo GameRectangle(x * PPM, y * PPM, width * PPM, height * PPM))
        ) shouldBe true
    }

    /** A floor with its top at y 0 and two walls. */
    fun room() {
        block(-1f, -1f, ROOM_WIDTH + 2f, 1f)
        block(-1f, 0f, 1f, 12f)
        block(ROOM_WIDTH, 0f, 1f, 12f)
    }

    fun spawn(position: Vector2, extra: Properties): Starkner {
        val starkner = Starkner(services)
        val spawnProps = props(
            ConstKeys.ID pairTo 403,
            ConstKeys.POSITION pairTo position,
            ConstKeys.STATE pairTo StarknerState.RED
        )
        spawnProps.putAll(extra)
        starkner.spawn(spawnProps) shouldBe true
        engine.update(0f)
        return starkner
    }

    fun runUntil(starkner: Starkner, phase: StarknerPhase) {
        var steps = 0
        while (starkner.phase != phase) {
            engine.update(FRAME)
            steps++
            (steps < 2000) shouldBe true
        }
    }

    fun runFor(seconds: Float) = repeat(MathUtils.round(seconds / FRAME)) { engine.update(FRAME) }

    fun center(starkner: Starkner) = Vector2(starkner.body.getCenter())

    fun flares() = MegaGameEntities.getOfTag(StarknerFlare.TAG).map { it as StarknerFlare }

    fun shards() = MegaGameEntities.getOfTag(StarknerShard.TAG).map { it as StarknerShard }

    fun holes() = MegaGameEntities.getOfTag(StarknerMeteorHole.TAG).map { it as StarknerMeteorHole }

    describe("the meteor") {
        it("rises out of the view, then lands on the floor top under the player's x at the time of the marker") {
            room()
            playerBody.setCenter(3f * PPM, 0.75f * PPM)
            val starkner = spawn(
                position = Vector2(10f * PPM, 6f * PPM),
                extra = props(ConstKeys.MOVES pairTo "meteor")
            )
            runUntil(starkner, StarknerPhase.MOVE)
            starkner.move shouldBe StarknerMove.METEOR
            var highest = center(starkner).y

            runFor(Starkner.METEOR_RISE_TIME)
            playerBody.setCenter(5f * PPM, 0.75f * PPM)
            highest = maxOf(highest, center(starkner).y)
            runFor(Starkner.METEOR_MARKER_DELAY + 3f * FRAME)
            playerBody.setCenter(9f * PPM, 0.75f * PPM)
            var lowest = center(starkner)
            var last = center(starkner)
            while (starkner.phase == StarknerPhase.MOVE) {
                engine.update(FRAME)
                last = center(starkner)
                if (last.y < lowest.y) lowest = last
            }

            val cameraTop = 13f * PPM
            (highest > cameraTop) shouldBe true
            lowest.x shouldBe (5f * PPM plusOrMinus 0.01f)
            lowest.y shouldBe (-Starkner.METEOR_BURY_DEPTH * PPM plusOrMinus 0.01f)
            last.y shouldBe (6f * PPM plusOrMinus 0.01f)
        }

        it("lands on the ground under the player, wherever he stands") {
            room()
            block(12f, 0f, 2f, 1f)
            playerBody.setCenter(3f * PPM, 0.75f * PPM)
            val starkner = spawn(
                position = Vector2(10f * PPM, 6f * PPM),
                extra = props(ConstKeys.MOVES pairTo "meteor")
            )
            runUntil(starkner, StarknerPhase.MOVE)
            var lowest = center(starkner)
            var steps = 0
            while (starkner.phase == StarknerPhase.MOVE) {
                engine.update(FRAME)
                if (center(starkner).y < lowest.y) lowest = center(starkner)
                steps++
                (steps < 2000) shouldBe true
            }

            lowest.x shouldBe (3f * PPM plusOrMinus 0.01f)
            lowest.y shouldBe (-Starkner.METEOR_BURY_DEPTH * PPM plusOrMinus 0.01f)
        }

        it("leaves a crater that stays, and is in the ground until it has risen out of it") {
            room()
            playerBody.setCenter(5f * PPM, 0.75f * PPM)
            val starkner = spawn(
                position = Vector2(10f * PPM, 6f * PPM),
                extra = props(ConstKeys.MOVES pairTo "meteor")
            )
            runUntil(starkner, StarknerPhase.MOVE)
            var inGroundAbove = false
            var inGroundOnPullOut = false
            while (starkner.phase == StarknerPhase.MOVE) {
                engine.update(FRAME)
                val bottom = center(starkner).y - Starkner.METEOR_STAR_HALF_HEIGHT * 2f
                if (starkner.isMeteorInGround()) {
                    if (bottom >= 0f) inGroundAbove = true
                    if (holes().isNotEmpty() && bottom > -PPM / 2f) inGroundOnPullOut = true
                }
            }

            inGroundOnPullOut shouldBe true
            inGroundAbove shouldBe false
            starkner.isMeteorInGround() shouldBe false
            runFor(2f)
            val craters = holes()
            craters.size shouldBe 1
            craters[0].existenceState.liveAfterUpdate shouldBe true
        }

        it("throws a fan of arcing flares and 2 flares that skid left and right at the impact") {
            room()
            playerBody.setCenter(8f * PPM, 0.75f * PPM)
            val starkner = spawn(
                position = Vector2(4f * PPM, 6f * PPM),
                extra = props(ConstKeys.MOVES pairTo "meteor")
            )
            runUntil(starkner, StarknerPhase.MOVE)
            var steps = 0
            while (holes().isEmpty()) {
                flares().size shouldBe 0
                engine.update(FRAME)
                steps++
                (steps < 1000) shouldBe true
            }

            val arcs = flares().filter { it.mode == StarknerFlareMode.ARC }
            val skids = flares().filter { it.mode == StarknerFlareMode.SKID }
            arcs.size shouldBe Starkner.METEOR_FLARE_ARC_VELOCITIES_X.size
            (arcs.size in 3..5) shouldBe true
            arcs.all { it.body.physics.velocity.y > 0f } shouldBe true
            arcs.map { it.body.physics.velocity.x }.distinct().size shouldBe arcs.size
            skids.size shouldBe 2
            skids.map { Math.signum(it.body.physics.velocity.x) }.toSet() shouldBe setOf(-1f, 1f)
            skids.all { it.body.physics.velocity.y == 0f } shouldBe true
            skids.forEach { it.body.getY() shouldBe (0f plusOrMinus 0.01f) }
        }

        it("waits for its fall at the landing spot, not drawn, and hurts nothing and is not hurt there") {
            room()
            playerBody.setCenter(5f * PPM, 0.75f * PPM)
            val starkner = spawn(
                position = Vector2(10f * PPM, 6f * PPM),
                extra = props(ConstKeys.MOVES pairTo "meteor")
            )
            runUntil(starkner, StarknerPhase.MOVE)
            val damageable = mockk<IDamageableEntity>()
            starkner.canDamage(damageable) shouldBe true
            runFor(Starkner.METEOR_RISE_TIME + Starkner.METEOR_MARKER_DELAY + 3f * FRAME)

            val sprites = starkner.getComponent(SpritesComponent::class)!!
            val view = GameRectangle(0f, -PPM, ROOM_WIDTH * PPM, 14f * PPM)
            repeat(MathUtils.round(Starkner.METEOR_FALL_DELAY / FRAME) - 6) {
                engine.update(FRAME)
                sprites.preProcess(FRAME)
                center(starkner).x shouldBe (5f * PPM plusOrMinus 0.01f)
                starkner.body.getBounds().overlaps(view) shouldBe true
                sprites.sprites[Starkner.TAG].hidden shouldBe true
                starkner.canDamage(damageable) shouldBe false
            }
            runFor(9f * FRAME)

            sprites.preProcess(FRAME)
            (center(starkner).y > view.getMaxY()) shouldBe true
            sprites.sprites[Starkner.TAG].hidden shouldBe false
            starkner.canDamage(damageable) shouldBe true
        }

        it("is not culled while the player runs on with the mark in view, and lands on the mark") {
            block(-1f, -1f, 40f, 1f)
            playerBody.setCenter(12f * PPM, 0.75f * PPM)
            val starkner = spawn(
                position = Vector2(2f * PPM, 6f * PPM),
                extra = props(ConstKeys.MOVES pairTo "meteor")
            )
            cullables.on = true
            runUntil(starkner, StarknerPhase.TELEGRAPH)
            // Out of view for less than PANIC_AFTER when the move starts, so it does not panic. With the rise and the
            // wait for the fall, that is longer than CULL_TIME.
            val outOfViewBefore = 0.4f
            runFor(Starkner.RED_TELEGRAPH_DUR - outOfViewBefore)
            camera.position.x = 13f * PPM
            playerBody.setCenter(15f * PPM, 0.75f * PPM)
            runUntil(starkner, StarknerPhase.MOVE)
            runFor(Starkner.METEOR_RISE_TIME + Starkner.METEOR_MARKER_DELAY + 3f * FRAME)
            camera.position.x = 17f * PPM
            playerBody.setCenter(21f * PPM, 0.75f * PPM)

            var steps = 0
            while (holes().isEmpty()) {
                engine.update(FRAME)
                starkner.existenceState.liveAfterUpdate shouldBe true
                steps++
                (steps < 1000) shouldBe true
            }

            center(starkner).x shouldBe (15f * PPM plusOrMinus 0.01f)
            center(starkner).y shouldBe (-Starkner.METEOR_BURY_DEPTH * PPM plusOrMinus 0.01f)
        }

        it("draws in front of the terrain with nothing under the floor top while it is in the ground") {
            room()
            playerBody.setCenter(5f * PPM, 0.75f * PPM)
            val starkner = spawn(
                position = Vector2(10f * PPM, 6f * PPM),
                extra = props(ConstKeys.MOVES pairTo "meteor")
            )
            runUntil(starkner, StarknerPhase.MOVE)
            var steps = 0
            while (holes().isEmpty()) {
                engine.update(FRAME)
                steps++
                (steps < 1000) shouldBe true
            }
            val sprites = starkner.getComponent(SpritesComponent::class)!!
            val star = sprites.sprites[Starkner.TAG]
            star.setRegion(TextureRegion(testTexture(), 0, 0, 64, 64))
            sprites.preProcess(FRAME)
            var lowest = Float.MAX_VALUE
            var highest = -Float.MAX_VALUE
            val batch = mockk<Batch>(relaxed = true)
            every { batch.draw(any<Texture>(), any<FloatArray>(), any(), any()) } answers {
                val vertices = secondArg<FloatArray>()
                for (i in 1 until vertices.size step 5) {
                    lowest = minOf(lowest, vertices[i])
                    highest = maxOf(highest, vertices[i])
                }
            }
            star.draw(batch)

            (star.y < 0f) shouldBe true
            lowest shouldBe (0f plusOrMinus 0.01f)
            highest shouldBe (star.y + star.height plusOrMinus 0.01f)
            star.priority.section shouldBe DrawingSection.PLAYGROUND
        }

        it("over a pit, lands on the nearest ground ahead of the player's run") {
            for (velocityX in listOf(-5f, 5f)) {
                block(-1f, -1f, 7f, 1f)
                block(10f, -1f, ROOM_WIDTH - 9f, 1f)
                playerBody.setCenter(8f * PPM, 3f * PPM)
                playerBody.physics.velocity.set(velocityX * PPM, 0f)
                val starkner = spawn(
                    position = Vector2(8f * PPM, 6f * PPM),
                    extra = props(ConstKeys.MOVES pairTo "meteor")
                )
                runUntil(starkner, StarknerPhase.MOVE)
                var lowest = center(starkner)
                var steps = 0
                while (starkner.phase == StarknerPhase.MOVE) {
                    engine.update(FRAME)
                    if (center(starkner).y < lowest.y) lowest = center(starkner)
                    steps++
                    (steps < 2000) shouldBe true
                }

                lowest.x shouldBe ((if (velocityX < 0f) 6f else 10f) * PPM plusOrMinus 0.01f)
                lowest.y shouldBe (-Starkner.METEOR_BURY_DEPTH * PPM plusOrMinus 0.01f)
                starkner.destroy()
                engine.update(0f)
            }
        }
    }

    describe("the supernova") {
        it("swells for its swell time, then fires 8 shards 45° apart, each drawn with only 90° steps") {
            room()
            playerBody.setCenter(8f * PPM, 0.75f * PPM)
            val starkner = spawn(
                position = Vector2(8f * PPM, 6f * PPM),
                extra = props(ConstKeys.MOVES pairTo "supernova")
            )
            runUntil(starkner, StarknerPhase.MOVE)
            starkner.move shouldBe StarknerMove.SUPERNOVA
            runFor(Starkner.SUPERNOVA_SWELL_TIME - 3f * FRAME)
            shards().size shouldBe 0
            verify(exactly = 0) { services.audio.playSound(SoundAsset.STARKNER_SUPERNOVA_SHOT_SOUND, any()) }
            runFor(5f * FRAME)
            verify(exactly = 1) { services.audio.playSound(SoundAsset.STARKNER_SUPERNOVA_SHOT_SOUND, false) }

            val fired = shards()
            fired.size shouldBe Starkner.SUPERNOVA_SHARDS
            val angles = fired.map { it.body.physics.velocity.angleDeg() }.sorted()
            for (i in angles.indices) angles[i] shouldBe (i * 45f plusOrMinus 0.01f)
            fired.forEach { shard ->
                val velocity = shard.body.physics.velocity
                velocity.len() shouldBe (Starkner.SUPERNOVA_SHARD_SPEED * PPM plusOrMinus 0.01f)
                val frame = shard.shardFrame
                (frame.frame == 0 || frame.frame == 1) shouldBe true
                (frame.rotation % 90f) shouldBe 0f
                val tip = if (frame.frame == 0) 0f else -45f
                Math.floorMod(MathUtils.round(tip + frame.rotation - velocity.angleDeg()), 360) shouldBe 0
                val sprites = shard.getComponent(SpritesComponent::class)!!
                sprites.preProcess(FRAME)
                val sprite = sprites.sprites[StarknerShard.TAG]
                sprite.rotation shouldBe frame.rotation
                sprite.isFlipX shouldBe false
                sprite.isFlipY shouldBe false
            }
        }

        it("stops the shared charge sound only when the last swelling star dies") {
            room()
            playerBody.setCenter(8f * PPM, 0.75f * PPM)
            val stars = listOf(403, 404).map { id ->
                spawn(
                    position = Vector2(8f * PPM, 6f * PPM),
                    extra = props(ConstKeys.ID pairTo id, ConstKeys.MOVES pairTo "supernova")
                )
            }
            stars.forEach { runUntil(it, StarknerPhase.MOVE) }
            runFor(5f * FRAME)
            stars.forEach { it.phase shouldBe StarknerPhase.MOVE }
            val charge = SoundAsset.STARKNER_SUPERNOVA_CHARGE_SOUND

            stars[0].destroy()
            engine.update(0f)
            verify(exactly = 0) { services.audio.stopSound(charge) }

            stars[1].destroy()
            engine.update(0f)
            verify(exactly = 1) { services.audio.stopSound(charge) }
        }

        it("lines up a shard on the player during its swell, without flying into him") {
            room()
            val player = Vector2(12f * PPM, 0.75f * PPM)
            playerBody.setCenter(player)
            val starkner = spawn(
                position = Vector2(8f * PPM, 6f * PPM),
                extra = props(ConstKeys.MOVES pairTo "supernova")
            )
            runUntil(starkner, StarknerPhase.MOVE)
            var nearest = Float.MAX_VALUE
            var steps = 0
            while (shards().isEmpty()) {
                engine.update(FRAME)
                steps++
                (steps < 2000) shouldBe true
                nearest = minOf(nearest, center(starkner).dst(player))
            }

            (nearest >= Starkner.SUPERNOVA_AIM_MIN_DISTANCE * PPM - 1f) shouldBe true
            shards().any { shard ->
                val position = shard.body.getCenter()
                val velocity = shard.body.physics.velocity
                val toPlayer = Vector2(player).sub(position)
                val far = Vector2(position).mulAdd(velocity, 10f)
                toPlayer.dot(velocity) > 0f &&
                    Intersector.distanceSegmentPoint(position, far, player) <= Starkner.SUPERNOVA_AIM_HIT_RADIUS * PPM
            } shouldBe true
        }

        /** True when one of the shards flies at [player] and passes within the hit radius of him. */
        fun aShardHits(player: Vector2) = shards().any { shard ->
            val position = shard.body.getCenter()
            val velocity = shard.body.physics.velocity
            val far = Vector2(position).mulAdd(velocity, 10f)
            Vector2(player).sub(position).dot(velocity) > 0f &&
                Intersector.distanceSegmentPoint(position, far, player) <= Starkner.SUPERNOVA_AIM_HIT_RADIUS * PPM
        }

        it("lines up a shard on a player nearer than the min distance, and does not close in on him") {
            room()
            val player = Vector2(10f * PPM, 5f * PPM)
            playerBody.setCenter(player)
            val starkner = spawn(
                position = Vector2(8f * PPM, 6f * PPM),
                extra = props(ConstKeys.MOVES pairTo "supernova")
            )
            runUntil(starkner, StarknerPhase.MOVE)
            val start = center(starkner).dst(player)
            (start < Starkner.SUPERNOVA_AIM_MIN_DISTANCE * PPM) shouldBe true
            var nearest = start
            var steps = 0
            while (shards().isEmpty()) {
                engine.update(FRAME)
                steps++
                (steps < 2000) shouldBe true
                nearest = minOf(nearest, center(starkner).dst(player))
            }

            (nearest >= start - 0.25f * PPM) shouldBe true
            aShardHits(player) shouldBe true
        }

        it("lines up a shot past a block between it and the player, and flies around the block") {
            room()
            block(9f, 2f, 2f, 2f)
            val player = Vector2(12f * PPM, 0.75f * PPM)
            playerBody.setCenter(player)
            val starkner = spawn(
                position = Vector2(8f * PPM, 6f * PPM),
                extra = props(ConstKeys.MOVES pairTo "supernova")
            )
            runUntil(starkner, StarknerPhase.MOVE)
            val blockBounds = GameRectangle(9f * PPM, 2f * PPM, 2f * PPM, 2f * PPM)
            val blockRectangle = blockBounds.get(Rectangle())
            var flewIntoBlock = false
            var steps = 0
            while (shards().isEmpty()) {
                engine.update(FRAME)
                steps++
                (steps < 2000) shouldBe true
                flewIntoBlock = flewIntoBlock || starkner.body.getBounds().overlaps(blockBounds)
            }

            // With no block it takes the diagonal shot from (7.375, 5.375) tiles, through where the block is now. It
            // may stop short of the straight drop from (12, 6) once its down shard passes within the hit radius.
            flewIntoBlock shouldBe false
            shards().any { shard ->
                val position = shard.body.getCenter()
                val velocity = shard.body.physics.velocity
                val far = Vector2(position).mulAdd(velocity, 10f)
                Vector2(player).sub(position).dot(velocity) > 0f &&
                    Intersector.distanceSegmentPoint(position, far, player) <=
                    Starkner.SUPERNOVA_AIM_HIT_RADIUS * PPM &&
                    !Intersector.intersectSegmentRectangle(position, player, blockRectangle)
            } shouldBe true
        }

        it("faces the player through its swell, as it does at rest") {
            room()
            playerBody.setCenter(12f * PPM, 0.75f * PPM)
            val starkner = spawn(
                position = Vector2(8f * PPM, 6f * PPM),
                extra = props(ConstKeys.MOVES pairTo "supernova")
            )
            runUntil(starkner, StarknerPhase.MOVE)
            val sprites = starkner.getComponent(SpritesComponent::class)!!
            val star = sprites.sprites[Starkner.TAG]
            // With no animation system the star sprite has no region, and a flip of an empty region does not show.
            star.setRegion(TextureRegion(testTexture(), 0, 0, 64, 64))

            repeat(MathUtils.round(Starkner.SUPERNOVA_SWELL_TIME / FRAME) - 3) {
                engine.update(FRAME)
                sprites.preProcess(FRAME)
                star.isFlipX shouldBe true
            }
        }

        it("draws each of the 8 shard directions from its 2 frames and a 90° step") {
            val out = StarknerShardFrame()
            for (i in 0 until 8) {
                starknerShardFrame(
                    directionIndex = i,
                    out = out
                )
                val tip = if (out.frame == 0) 0f else -45f
                (out.rotation % 90f) shouldBe 0f
                Math.floorMod(MathUtils.round(tip + out.rotation - i * 45f), 360) shouldBe 0
            }
        }
    }

    describe("the flare and the shard") {
        fun spawnFlare(mode: StarknerFlareMode, position: Vector2, trajectory: Vector2): StarknerFlare {
            val flare = MegaEntityFactory.fetch(StarknerFlare::class)!!
            flare.spawn(
                props(
                    ConstKeys.TYPE pairTo mode,
                    ConstKeys.POSITION pairTo position,
                    ConstKeys.TRAJECTORY pairTo trajectory
                )
            ) shouldBe true
            engine.update(0f)
            return flare
        }

        it("an arcing flare rises, falls under gravity and dies on the floor") {
            room()
            val flare = spawnFlare(
                mode = StarknerFlareMode.ARC,
                position = Vector2(5f * PPM, 1f * PPM),
                trajectory = Vector2(0f, 3f * PPM)
            )
            runFor(0.1f)
            flare.existenceState.liveNow shouldBe true
            (flare.body.getCenter().y > 1f * PPM) shouldBe true
            runFor(1.5f)
            flare.existenceState.liveNow shouldBe false
        }

        it("a skidding flare slides along the floor, stops at a wall, fades harmless and dies") {
            room()
            val flare = spawnFlare(
                mode = StarknerFlareMode.SKID,
                position = Vector2(12f * PPM, 0f),
                trajectory = Vector2(Starkner.METEOR_FLARE_SKID_SPEED * PPM, 0f)
            )
            runFor(0.2f)
            flare.fading shouldBe false
            runFor(0.4f)
            flare.existenceState.liveNow shouldBe true
            flare.fading shouldBe true
            flare.canDamage(mockk<IDamageableEntity>()) shouldBe false
            flare.body.physics.velocity.x shouldBe 0f
            (flare.body.getCenter().x < ROOM_WIDTH * PPM) shouldBe true
            runFor(StarknerFlare.SKID_FADE_DUR)
            flare.existenceState.liveNow shouldBe false
        }

        it("a skidding flare ignores the floor it sinks into by 1 px, and fades out after its max distance") {
            room()
            val flare = spawnFlare(
                mode = StarknerFlareMode.SKID,
                position = Vector2(2f * PPM, -1f),
                trajectory = Vector2(Starkner.METEOR_FLARE_SKID_SPEED * PPM, 0f)
            )
            var steps = 0
            while (!flare.fading) {
                engine.update(FRAME)
                flare.existenceState.liveNow shouldBe true
                (steps++ < 1000) shouldBe true
            }
            val fadeStartX = flare.body.getCenter().x
            (fadeStartX - 2f * PPM) shouldBe (StarknerFlare.SKID_MAX_DISTANCE * PPM plusOrMinus 0.2f * PPM)
            runFor(StarknerFlare.SKID_FADE_DUR / 2f)
            flare.existenceState.liveNow shouldBe true
            (flare.body.getCenter().x > fadeStartX) shouldBe true
            runFor(StarknerFlare.SKID_FADE_DUR / 2f + 0.1f)
            flare.existenceState.liveNow shouldBe false
            (flare.body.getCenter().x < ROOM_WIDTH * PPM) shouldBe true
        }

        it("a shard dies on a block contact and leaves a residual") {
            room()
            val shard = MegaEntityFactory.fetch(StarknerShard::class)!!
            shard.spawn(
                props(
                    ConstKeys.POSITION pairTo Vector2(3f * PPM, 4f * PPM),
                    ConstKeys.TRAJECTORY pairTo Vector2(-Starkner.SUPERNOVA_SHARD_SPEED * PPM, 0f)
                )
            ) shouldBe true
            engine.update(0f)
            runFor(0.1f)
            shard.existenceState.liveNow shouldBe true
            MegaGameEntities.getOfTag(BulletResidual.TAG).size shouldBe 0
            var steps = 0
            while (shard.existenceState.liveAfterUpdate) {
                engine.update(FRAME)
                (steps++ < 60) shouldBe true
            }
            engine.update(0f)
            shard.existenceState.liveNow shouldBe false
            MegaGameEntities.getOfTag(BulletResidual.TAG).size shouldBe 1
        }
    }
})
