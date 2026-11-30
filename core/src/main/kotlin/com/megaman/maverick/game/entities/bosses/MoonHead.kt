package com.megaman.maverick.game.entities.bosses

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.animations.IAnimation
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.*
import com.maverick.game.engine.common.objects.Loop
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.motion.ArcMotion
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.damage.dmgNeg
import com.megaman.maverick.game.difficulty.DifficultyMode
import com.megaman.maverick.game.entities.state.BossPhase
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.contracts.AbstractBoss
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.hazards.AsteroidsSpawner
import com.megaman.maverick.game.entities.projectiles.Asteroid
import com.megaman.maverick.game.entities.projectiles.PreciousGem
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.utils.extensions.getMotionValue
import com.megaman.maverick.game.utils.extensions.toGameRectangle
import com.megaman.maverick.game.world.body.*

class MoonHead(services: MegaServices) : AbstractBoss(services, dmgDuration = DAMAGE_DUR, size = Size.LARGE),
    IAnimatedEntity {

    companion object {
        const val TAG = "MoonHead"

        private const val DAMAGE_DUR = 0.5f

        private const val SHOOT_SPEED = 6f
        private const val SHOOT_SPEED_HARD = 10f

        private const val MOUTH_OFFSET_X = 2f / ConstVals.PPM
        private const val MOUTH_OFFSET_Y = -28f / ConstVals.PPM

        private const val ARC_SPEED = 6f
        private const val ARC_FACTOR = 0.35f
        private const val ARC_FACTOR_CALCULATIONS = 8

        private const val DISTANCE_FACTOR = 0.75f

        private const val DELAY = 0.5f

        private const val DARK_DUR = 0.75f

        private const val AWAKEN_DUR = 1.75f

        private const val SHOOT_INIT_DELAY = 0.25f
        private const val SHOOT_DELAY = 0.25f
        private const val SHOOT_DUR = 0.75f
        private const val SHOOT_DUR_HARD = 1.25f

        private const val CRUMBLE_DUR = 0.3f
        private const val DEFEAT_FADE_STEPS = 5

        private val regions = ObjectMap<String, TextureRegion>()
    }

    private enum class MoonHeadState { DELAY, DARK, AWAKEN, SHOOT, MOVE, CRUMBLE }

    private val loop = Loop(MoonHeadState.entries.toGdxArray())

    private val timers = objectMapOf(
        "delay" pairTo Timer(DELAY),
        "dark" pairTo Timer(DARK_DUR),
        "awaken" pairTo Timer(AWAKEN_DUR),
        "shoot" pairTo Timer(),
        "shoot_init" pairTo Timer(SHOOT_INIT_DELAY),
        "shoot_delay" pairTo Timer(SHOOT_DELAY),
        "crumble" pairTo Timer(CRUMBLE_DUR),
    )

    private val area = GameRectangle()

    private val firstSpawnPos = Vector2()
    private var firstSpawn = true

    private var asteroidsSpawner: AsteroidsSpawner? = null
    private var formingAsteroid: Asteroid? = null

    private lateinit var arcMotion: ArcMotion

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.BOSSES_1.source)
            gdxArrayOf("dark", "awaken", "angry", "shoot", "crumble", "damaged").forEach { key ->
                regions.put(key, atlas.findRegion("$TAG/$key"))
            }
        }
        super.init()
        addComponent(defineAnimationsComponent())
        damageOverrides.put(PreciousGem::class, dmgNeg(4))
    }

    override fun onSpawn(spawnProps: Properties) {
        spawnProps.put(ConstKeys.ORB, false)
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        loop.reset()

        timers["shoot"].resetDuration(
            if (services.gameState.getDifficultyMode() == DifficultyMode.HARD) SHOOT_DUR_HARD else SHOOT_DUR
        )
        timers.values().forEach { it.reset() }

        area.set(spawnProps.get(ConstKeys.AREA, RectangleMapObject::class)!!.rectangle.toGameRectangle())

        firstSpawnPos.set(spawnProps.get(ConstKeys.FIRST, RectangleMapObject::class)!!.rectangle.getCenter())
        firstSpawn = true

        if (spawnProps.containsKey(AsteroidsSpawner.TAG)) {
            val spawnerObj = spawnProps.get(AsteroidsSpawner.TAG, RectangleMapObject::class)!!
            asteroidsSpawner = MegaEntityFactory.fetch(AsteroidsSpawner::class)!!
            asteroidsSpawner!!.spawn(
                props(
                    ConstKeys.SPAWNER pairTo spawnerObj,
                    "${ConstKeys.DESTROY}_${ConstKeys.CHILDREN}" pairTo true,
                )
            )
        }
    }

    override fun isReady(delta: Float) = true

    override fun onDefeated(delta: Float) {
        super.onDefeated(delta)
        destroyAsteroidsSpawner()
        destroyFormingAsteroid()
    }

    override fun onDestroy() {
        super.onDestroy()
        destroyAsteroidsSpawner()
        destroyFormingAsteroid()
    }

    private fun destroyFormingAsteroid() {
        formingAsteroid?.let { if (it.existenceState.liveAfterUpdate) it.destroy() }
        formingAsteroid = null
    }

    private fun destroyAsteroidsSpawner() {
        asteroidsSpawner?.destroy()
        asteroidsSpawner = null
    }

    private fun getRandomSpawn(): Vector2 {
        val randomX = services.random.nextFloat(area.getX(), area.getMaxX())
        val randomY = services.random.nextFloat(area.getY(), area.getMaxY())
        return Vector2(randomX, randomY)
    }

    private fun getMouthCenter() =
        body.getCenter().add(MOUTH_OFFSET_X * ConstVals.PPM, MOUTH_OFFSET_Y * ConstVals.PPM)

    private fun formAsteroid() {
        val asteroid = MegaEntityFactory.fetch(Asteroid::class)!!
        asteroid.spawn(
            props(
                ConstKeys.OWNER pairTo this,
                ConstKeys.POSITION pairTo getMouthCenter(),
                ConstKeys.TYPE pairTo Asteroid.BLUE,
                ConstKeys.FORM pairTo true,
            )
        )
        formingAsteroid = asteroid
    }

    private fun shoot() {
        val asteroid = formingAsteroid ?: return
        formingAsteroid = null
        if (!asteroid.existenceState.liveAfterUpdate) return

        val speed = if (services.gameState.getDifficultyMode() == DifficultyMode.HARD)
            SHOOT_SPEED_HARD else SHOOT_SPEED

        val impulse = targetPlayer.body.getCenter().sub(getMouthCenter()).nor().scl(speed * ConstVals.PPM)
        asteroid.launch(impulse)
    }

    private fun calculateBestArcMotion(): ArcMotion {
        val left = body.getX() < targetPlayer.body.getX()
        val position = when {
            body.getY() < targetPlayer.body.getY() -> if (left) Position.BOTTOM_LEFT else Position.BOTTOM_RIGHT
            else -> if (left) Position.TOP_LEFT else Position.TOP_RIGHT
        }
        val target = targetPlayer.body.getPositionPoint(position)
        val arcMotion1 = ArcMotion(
            startPosition = body.getCenter(),
            targetPosition = target,
            speed = ARC_SPEED * ConstVals.PPM,
            arcFactor = ARC_FACTOR,
            continueBeyondTarget = true
        )
        val arcMotion2 = arcMotion1.copy()
        arcMotion2.arcFactor = -ARC_FACTOR

        val blocks = MegaGameEntities.getOfType(EntityType.BLOCK).map { it as Block }
        val mockBody = GameRectangle(body)

        val totalDistance = body.getCenter().dst(target) * DISTANCE_FACTOR
        var winningArcMotion = arcMotion1

        val pos1 = GameObjectPools.fetch(Vector2::class)
        val pos2 = GameObjectPools.fetch(Vector2::class)
        for (i in 0..ARC_FACTOR_CALCULATIONS) {
            val t = i * (totalDistance / ARC_FACTOR_CALCULATIONS)
            arcMotion1.compute(t, pos1)
            arcMotion2.compute(t, pos2)

            mockBody.setCenter(pos1)
            val hitsBlockPos1 = blocks.any { it.body.getBounds().overlaps(mockBody) }
            mockBody.setCenter(pos2)
            val hitsBlockPos2 = blocks.any { it.body.getBounds().overlaps(mockBody) }
            when {
                hitsBlockPos1 -> {
                    winningArcMotion = arcMotion2
                    break
                }

                hitsBlockPos2 -> {
                    winningArcMotion = arcMotion1
                    break
                }
            }

            val dist1 = pos1.dst2(target)
            val dist2 = pos2.dst2(target)
            winningArcMotion = if (dist1 < dist2) arcMotion1 else arcMotion2
        }

        return winningArcMotion
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta ->
            if (bossComponent.phase == BossPhase.ENTRANCE) return@add
            if (defeated) {
                explodeOnDefeat(delta)
                return@add
            }

            when (loop.getCurrent()) {
                MoonHeadState.DELAY, MoonHeadState.DARK, MoonHeadState.AWAKEN, MoonHeadState.CRUMBLE -> {
                    val key = loop.getCurrent().name.lowercase()
                    val timer = timers[key]

                    timer.update(delta)
                    if (timer.isFinished()) {
                        timer.reset()

                        loop.next()

                        when {
                            loop.getCurrent() == MoonHeadState.DARK -> {
                                val spawn = if (firstSpawn) firstSpawnPos else getRandomSpawn()
                                firstSpawn = false
                                body.setCenter(spawn)
                            }

                            loop.getCurrent() == MoonHeadState.AWAKEN -> requestToPlaySound(
                                SoundAsset.SHAKE_SOUND,
                                false
                            )
                        }
                    }
                }

                MoonHeadState.SHOOT -> {
                    val shootInitTimer = timers["shoot_init"]
                    shootInitTimer.update(delta)
                    if (!shootInitTimer.isFinished()) return@add

                    val shootDelayTimer = timers["shoot_delay"]
                    val shootTimer = timers["shoot"]

                    if (formingAsteroid == null && shootTimer.duration - shootTimer.time >= shootDelayTimer.duration)
                        formAsteroid()

                    shootDelayTimer.update(delta)
                    if (shootDelayTimer.isFinished()) {
                        shoot()
                        shootDelayTimer.reset()
                    }

                    shootTimer.update(delta)
                    if (shootTimer.isFinished()) {
                        shoot()
                        shootTimer.reset()
                        shootInitTimer.reset()
                        shootDelayTimer.reset()

                        arcMotion = calculateBestArcMotion()

                        loop.next()
                        return@add
                    }
                }

                MoonHeadState.MOVE -> {
                    arcMotion.update(delta)
                    val position = arcMotion.getMotionValue()
                    if (position == null || body.isSensing(BodySense.BODY_TOUCHING_BLOCK)) {
                        loop.next()
                        requestToPlaySound(SoundAsset.BURST_SOUND, false)
                        return@add
                    }
                    body.setCenter(position)
                }
            }
        }
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(3f * ConstVals.PPM)

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        val bodyFixture = Fixture(body, FixtureType.BODY, GameCircle().setRadius(1.5f * ConstVals.PPM))
        body.addFixture(bodyFixture)
        debugShapes.add { bodyFixture }

        val damagerFixture = Fixture(body, FixtureType.DAMAGER, GameCircle().setRadius(1.75f * ConstVals.PPM))
        body.addFixture(damagerFixture)
        debugShapes.add { damagerFixture }

        val damageableFixture = Fixture(body, FixtureType.DAMAGEABLE, GameCircle().setRadius(1.75f * ConstVals.PPM))
        body.addFixture(damageableFixture)
        debugShapes.add { damageableFixture }

        body.preProcess.put(ConstKeys.DEFAULT) {
            body.forEachFixture {
                it.setActive(
                    when {
                        defeated -> false
                        else -> !loop.getCurrent().equalsAny(
                            MoonHeadState.DELAY, MoonHeadState.DARK, MoonHeadState.CRUMBLE
                        )
                    }
                )
            }
        }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    override fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 5))
        sprite.setSize(3.5f * ConstVals.PPM, 3f * ConstVals.PPM)
        val component = SpritesComponent(sprite)
        component.putPreProcess { _, _ ->
            sprite.setCenter(body.getCenter())
            sprite.hidden = damageBlink || loop.getCurrent() == MoonHeadState.DELAY
            val alpha = if (defeated) 1f - defeatTimer.getRatio().stepped(DEFEAT_FADE_STEPS) else 1f
            sprite.setAlpha(alpha)
        }
        return component
    }

    private fun defineAnimationsComponent(): AnimationsComponent {
        val keySupplier: (String?) -> String? = {
            if (defeated) "damaged"
            else when (loop.getCurrent()) {
                MoonHeadState.DELAY, MoonHeadState.DARK -> "dark"
                MoonHeadState.AWAKEN -> "awaken"
                MoonHeadState.SHOOT -> "shoot"
                MoonHeadState.MOVE -> "angry"
                MoonHeadState.CRUMBLE -> "crumble"
            }
        }
        val animations = objectMapOf<String, IAnimation>(
            "dark" pairTo Animation(regions.get("dark")),
            "awaken" pairTo Animation(regions.get("awaken"), 5, 2, 0.1f, false),
            "shoot" pairTo Animation(regions.get("shoot")),
            "angry" pairTo Animation(regions.get("angry")),
            "crumble" pairTo Animation(regions.get("crumble"), 1, 3, 0.1f, false),
            "damaged" pairTo Animation(regions.get("damaged"), 3, 1, 0.1f, true)
        )
        val animator = Animator(keySupplier, animations)
        return AnimationsComponent(this, animator)
    }
}
