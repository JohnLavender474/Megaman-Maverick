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
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.players.registeredSlots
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
import com.megaman.maverick.game.entities.state.BossPhase
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.contracts.AbstractBoss
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.decorations.FallingPiece
import com.megaman.maverick.game.entities.decorations.FallingPieceDef
import com.megaman.maverick.game.entities.explosions.Explosion
import com.megaman.maverick.game.entities.hazards.AsteroidsSpawner
import com.megaman.maverick.game.entities.projectiles.Asteroid
import com.megaman.maverick.game.entities.projectiles.PreciousGem
import com.megaman.maverick.game.entities.utils.hardMode
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.events.PlayerEventKeys
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.OwnedArray
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.utils.extensions.getMotionValue
import com.megaman.maverick.game.utils.extensions.toGameRectangle
import com.megaman.maverick.game.utils.misc.StunType
import com.megaman.maverick.game.world.body.*
import kotlin.math.abs

class MoonHead(services: MegaServices) : AbstractBoss(services, dmgDuration = DAMAGE_DUR, size = Size.LARGE),
    IAnimatedEntity {

    companion object {
        const val TAG = "MoonHead"

        private const val DAMAGE_DUR = 0.5f

        private const val DISC_RADIUS = 1.25f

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

        private const val AWAKEN_FRAME_DUR = 0.1f
        private const val AWAKEN_FRAME_DUR_FAST = 0.06f

        private const val AWAKEN_FRAMES = 10
        private const val AWAKEN_HOLD = 0.6f
        private const val AWAKEN_HOLD_FAST = 0.4f

        private const val CHAIN_GAP = 0.3f

        private const val SHOOT_INIT_DELAY = 0.25f
        private const val SHOOT_DELAY = 0.25f
        private const val SHOOT_DUR = 0.75f
        private const val SHOOT_DUR_HARD = 1.25f

        private const val SPREAD_ANGLE = 25f
        private const val SPREAD_HOLD = 0.25f

        private const val SLAM_SPEED = 10f
        private const val SLAM_MAX_DUR = 2f
        private const val SLAM_STUN_DUR = 0.5f
        private const val SLAM_SHAKE_DUR = 0.5f
        private const val SLAM_SHAKE_INTERVAL = 0.1f
        private const val SLAM_SHAKE_X = 0.001f
        private const val SLAM_SHAKE_Y = 0.005f

        private const val FALL_SPAWN = "fall_spawn"
        private const val FALL_COUNT = 3
        private const val FALL_COUNT_HARD = 4
        private const val FALL_SPEED = 4f
        private const val FALL_DELAY = 0.5f

        private const val CHOICE_RANDOM_CHANCE = 0.3f
        private const val CHOICE_FAR_DIST = 5f
        private const val CHOICE_CLOSE_DIST = 3f
        private const val MAX_SAME_ATTACK_IN_ROW = 2

        private const val PHASE_2_HEALTH = 15

        private const val CRUMBLE_DUR = 0.3f
        private const val CRACK_DUR = 0.25f

        private const val PIECE_SPEED_LARGE = 6f
        private const val PIECE_SPEED_SMALL = 8f

        private const val BURST_SPREAD = 1f
        private val BURST_OFFSETS = gdxArrayOf(0 pairTo 0, -1 pairTo 1, 1 pairTo 1, -1 pairTo -1, 1 pairTo -1)

        private val PIECES = gdxArrayOf(
            MoonHeadPiece("brow", -6, 13, -0.428f, 0.904f, small = false),
            MoonHeadPiece("brow_chip", 12, 12, 0.726f, 0.688f, small = true),
            MoonHeadPiece("eye_left", -12, -2, -0.999f, -0.036f, small = false),
            MoonHeadPiece("eye_right", 9, 0, 0.999f, 0.05f, small = false),
            MoonHeadPiece("nose", -2, -6, -0.6f, -0.8f, small = true),
            MoonHeadPiece("cheek_left", -16, -9, -0.852f, -0.523f, small = true),
            MoonHeadPiece("jaw", 1, -14, -0.036f, -0.999f, small = false),
            MoonHeadPiece("cheek_right", 14, -9, 0.821f, -0.571f, small = true),
        )

        private const val PHASE_2_SUFFIX = "_p2"
        private val PALETTE_KEYS = gdxArrayOf(
            "awaken", "angry", "shoot", "crumble", "cracked"
        )

        private val regions = ObjectMap<String, TextureRegion>()
    }

    private enum class MoonHeadState { DELAY, DARK, AWAKEN, READY, VOLLEY, SPREAD, SLAM, MOVE, CRUMBLE }

    private enum class MoonHeadAttack { VOLLEY, SPREAD, SLAM }

    private class MoonHeadPiece(
        val name: String,
        val artOffsetX: Int,
        val artOffsetY: Int,
        val directionX: Float,
        val directionY: Float,
        val small: Boolean
    ) {
        val key = "$TAG/piece_$name"
        val phase2Key = "$key$PHASE_2_SUFFIX"
    }

    private var state = MoonHeadState.DELAY
    private val stateTimer = Timer(DELAY)

    private val shootTimer = Timer()
    private val shootInitTimer = Timer(SHOOT_INIT_DELAY)
    private val shootDelayTimer = Timer(SHOOT_DELAY)

    private var attack = MoonHeadAttack.VOLLEY
    private var attacksLeft = 0
    private var lastAttack: MoonHeadAttack? = null
    private var sameAttackCount = 0

    private var launched = false

    private var inPhase2 = false

    private val area = GameRectangle()
    private val fallSpawns = OwnedArray { Vector2() }
    private val fallSpawnPicks = Array<Vector2>()
    private val fallAsteroids = Array<Asteroid>()

    private val firstSpawnPos = Vector2()
    private var firstSpawn = true

    private var asteroidsSpawner: AsteroidsSpawner? = null
    private val formingAsteroids = Array<Asteroid>()

    private val crackTimer = Timer(CRACK_DUR)
    private var broken = false

    private lateinit var arcMotion: ArcMotion

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.BOSSES_1.source)
            regions.put("dark", atlas.findRegion("$TAG/dark"))
            for (i in 0 until PALETTE_KEYS.size) {
                val key = PALETTE_KEYS[i]
                regions.put(key, atlas.findRegion("$TAG/$key"))
                regions.put("$key$PHASE_2_SUFFIX", atlas.findRegion("$TAG/$key$PHASE_2_SUFFIX"))
            }
        }
        FallingPiece.load(
            services,
            kotlin.Array(PIECES.size * 2) { if (it % 2 == 0) PIECES[it / 2].key else PIECES[it / 2].phase2Key },
            TextureAsset.BOSSES_1
        )
        super.init()
        addComponent(defineAnimationsComponent())
        damageOverrides.put(PreciousGem::class, dmgNeg(4))
    }

    override fun onSpawn(spawnProps: Properties) {
        spawnProps.put(ConstKeys.ORB, false)
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        inPhase2 = false
        state = MoonHeadState.DELAY
        stateTimer.resetDuration(DELAY)
        shootTimer.resetDuration(if (services.gameState.hardMode) SHOOT_DUR_HARD else SHOOT_DUR)
        shootInitTimer.reset()
        shootDelayTimer.reset()
        attacksLeft = 0
        lastAttack = null
        sameAttackCount = 0
        launched = false
        crackTimer.reset()
        broken = false
        fallAsteroids.clear()

        area.set(spawnProps.get(ConstKeys.AREA, RectangleMapObject::class)!!.rectangle.toGameRectangle())

        firstSpawnPos.set(spawnProps.get(ConstKeys.FIRST, RectangleMapObject::class)!!.rectangle.getCenter())
        firstSpawn = true

        fallSpawns.clear()
        spawnProps.forEach { key, value ->
            if (!key.toString().startsWith(FALL_SPAWN)) return@forEach
            val reference = value as? RectangleMapObject ?: throw IllegalStateException(
                "$TAG property '$key' must be an object reference: found $value"
            )
            reference.rectangle.getCenter(fallSpawns.add())
        }
        if (fallSpawns.size < FALL_COUNT_HARD) throw IllegalStateException(
            "$TAG needs at least $FALL_COUNT_HARD '${FALL_SPAWN}_*' object references: found ${fallSpawns.size}"
        )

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
        destroyFallAsteroids()
    }

    override fun onDestroy() {
        super.onDestroy()
        destroyAsteroidsSpawner()
        destroyFormingAsteroid()
        destroyFallAsteroids()
    }

    private fun destroyFormingAsteroid() {
        for (i in 0 until formingAsteroids.size) {
            val asteroid = formingAsteroids[i]
            if (asteroid.existenceState.liveAfterUpdate) asteroid.destroy()
        }
        formingAsteroids.clear()
    }

    // TODO: a fall asteroid that exploded and was reused by another spawner before the defeat is destroyed too;
    //  only the rain spawner shares the room, and the defeat removes its asteroids anyway (bug #410)
    private fun destroyFallAsteroids() {
        for (i in 0 until fallAsteroids.size) {
            val asteroid = fallAsteroids[i]
            if (asteroid.existenceState.liveAfterUpdate) asteroid.destroy()
        }
        fallAsteroids.clear()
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
        formingAsteroids.add(asteroid)
    }

    private fun shoot() {
        for (i in 0 until formingAsteroids.size) {
            val angle = (i - (formingAsteroids.size - 1) / 2f) * SPREAD_ANGLE
            launch(formingAsteroids[i], angle)
        }
        formingAsteroids.clear()
    }

    private fun launch(asteroid: Asteroid, angle: Float) {
        if (!asteroid.existenceState.liveAfterUpdate) return
        val speed = if (services.gameState.hardMode) SHOOT_SPEED_HARD else SHOOT_SPEED
        val impulse = targetPlayer.body.getCenter().sub(getMouthCenter()).nor().rotateDeg(angle)
            .scl(speed * ConstVals.PPM)
        asteroid.launch(impulse)
    }

    private fun setState(next: MoonHeadState, duration: Float = 0f) {
        GameLogger.debug(TAG, "setState(): $state -> $next")
        state = next
        stateTimer.resetDuration(duration)
    }

    private fun awaken() {
        attacksLeft = if (usesPhase2Rules()) 2 else 1
        requestToPlaySound(SoundAsset.SHAKE_SOUND, false)
        val sweep = AWAKEN_FRAMES * if (usesPhase2Rules()) AWAKEN_FRAME_DUR_FAST else AWAKEN_FRAME_DUR
        val hold = if (usesPhase2Rules()) AWAKEN_HOLD_FAST else AWAKEN_HOLD
        setState(MoonHeadState.AWAKEN, sweep + hold)
    }

    private fun startAttack(next: MoonHeadAttack) {
        attack = next
        launched = false
        when (attack) {
            MoonHeadAttack.VOLLEY -> {
                shootTimer.reset()
                shootInitTimer.reset()
                shootDelayTimer.reset()
                setState(MoonHeadState.VOLLEY)
            }

            MoonHeadAttack.SPREAD -> {
                repeat(3) { formAsteroid() }
                setState(MoonHeadState.SPREAD, SHOOT_DELAY)
            }

            MoonHeadAttack.SLAM -> setState(MoonHeadState.SLAM, SLAM_MAX_DUR)
        }
    }

    private fun endAttack() {
        attacksLeft--
        when {
            attacksLeft > 0 -> setState(MoonHeadState.READY, CHAIN_GAP)
            else -> {
                arcMotion = calculateBestArcMotion()
                setState(MoonHeadState.MOVE)
            }
        }
    }

    private fun chooseAttack(exclude: MoonHeadAttack?): MoonHeadAttack {
        val head = body.getCenter()
        val player = targetPlayer.body.getCenter()
        val dx = abs(player.x - head.x) / ConstVals.PPM
        val dy = (player.y - head.y) / ConstVals.PPM

        var choice = when {
            services.random.nextFloat(0f, 1f) < CHOICE_RANDOM_CHANCE ->
                services.random.pick(MoonHeadAttack.entries)

            dy > 0f -> MoonHeadAttack.SPREAD
            dx >= CHOICE_FAR_DIST -> MoonHeadAttack.VOLLEY
            dx <= CHOICE_CLOSE_DIST -> MoonHeadAttack.SLAM
            else -> MoonHeadAttack.SPREAD
        }

        val tooManyInRow = choice == lastAttack && sameAttackCount >= MAX_SAME_ATTACK_IN_ROW
        if (choice == exclude || tooManyInRow) {
            val blocked = choice
            choice = services.random.pick(MoonHeadAttack.entries.filter { it != blocked && it != exclude })
        }

        sameAttackCount = if (choice == lastAttack) sameAttackCount + 1 else 1
        lastAttack = choice

        GameLogger.debug(TAG, "chooseAttack(): dx=$dx, dy=$dy, exclude=$exclude, choice=$choice")
        return choice
    }

    private fun slamImpact() {
        GameLogger.debug(TAG, "slamImpact()")
        setState(MoonHeadState.CRUMBLE, CRUMBLE_DUR)

        services.events.submitEvent(
            Event(
                EventType.SHAKE_CAM, props(
                    ConstKeys.DURATION pairTo SLAM_SHAKE_DUR,
                    ConstKeys.INTERVAL pairTo SLAM_SHAKE_INTERVAL,
                    ConstKeys.X pairTo SLAM_SHAKE_X * ConstVals.PPM,
                    ConstKeys.Y pairTo SLAM_SHAKE_Y * ConstVals.PPM
                )
            )
        )
        services.events.submitEvent(
            Event(
                EventType.STUN_PLAYER, props(
                    ConstKeys.TYPE pairTo StunType.STUN_BOUNCE_IF_ON_SURFACE,
                    PlayerEventKeys.SLOTS pairTo players.registeredSlots(),
                    ConstKeys.DURATION pairTo SLAM_STUN_DUR
                )
            )
        )
        requestToPlaySound(SoundAsset.THUMP_SOUND, false)
        requestToPlaySound(SoundAsset.QUAKE_SOUND, false)

        for (i in fallAsteroids.size - 1 downTo 0)
            if (!fallAsteroids[i].existenceState.liveAfterUpdate) fallAsteroids.removeIndex(i)
        fallSpawnPicks.clear()
        fallSpawns.forEach { fallSpawnPicks.add(it) }
        val count = if (services.gameState.hardMode) FALL_COUNT_HARD else FALL_COUNT
        for (i in 0 until count) {
            val pick = services.random.nextInt(i, fallSpawnPicks.size - 1)
            fallSpawnPicks.swap(i, pick)
            val position = GameObjectPools.fetch(Vector2::class).set(fallSpawnPicks[i])
            val impulse = GameObjectPools.fetch(Vector2::class).set(0f, -FALL_SPEED * ConstVals.PPM)
            val asteroid = MegaEntityFactory.fetch(Asteroid::class)!!
            asteroid.spawn(
                props(
                    ConstKeys.POSITION pairTo position,
                    ConstKeys.IMPULSE pairTo impulse,
                    ConstKeys.DELAY pairTo FALL_DELAY
                )
            )
            fallAsteroids.add(asteroid)
        }
    }

    private fun usesPhase2Rules() = inPhase2 || services.gameState.hardMode

    private fun updatePhase() {
        if (inPhase2 || getCurrentHealth() > PHASE_2_HEALTH) return
        if (state.equalsAny(MoonHeadState.AWAKEN, MoonHeadState.CRUMBLE)) return
        GameLogger.debug(TAG, "updatePhase(): phase 2")
        inPhase2 = true
        requestToPlaySound(SoundAsset.SHAKE_SOUND, false)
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
                if (!broken) {
                    crackTimer.update(delta)
                    if (crackTimer.isFinished()) breakApart()
                }
                return@add
            }

            updatePhase()

            when (state) {
                MoonHeadState.DELAY -> {
                    stateTimer.update(delta)
                    if (!stateTimer.isFinished()) return@add
                    val spawn = if (firstSpawn) firstSpawnPos else getRandomSpawn()
                    firstSpawn = false
                    body.setCenter(spawn)
                    setState(MoonHeadState.DARK, DARK_DUR)
                }

                MoonHeadState.DARK -> {
                    stateTimer.update(delta)
                    if (stateTimer.isFinished()) awaken()
                }

                MoonHeadState.AWAKEN -> {
                    stateTimer.update(delta)
                    if (stateTimer.isFinished()) startAttack(chooseAttack(exclude = null))
                }

                MoonHeadState.READY -> {
                    stateTimer.update(delta)
                    if (stateTimer.isFinished()) startAttack(chooseAttack(exclude = attack))
                }

                MoonHeadState.VOLLEY -> {
                    shootInitTimer.update(delta)
                    if (!shootInitTimer.isFinished()) return@add

                    if (formingAsteroids.isEmpty && shootTimer.duration - shootTimer.time >= shootDelayTimer.duration)
                        formAsteroid()

                    shootDelayTimer.update(delta)
                    if (shootDelayTimer.isFinished()) {
                        shoot()
                        shootDelayTimer.reset()
                    }

                    shootTimer.update(delta)
                    if (shootTimer.isFinished()) {
                        shoot()
                        endAttack()
                    }
                }

                MoonHeadState.SPREAD -> {
                    stateTimer.update(delta)
                    if (!stateTimer.isFinished()) return@add
                    if (!launched) {
                        shoot()
                        launched = true
                        stateTimer.resetDuration(SPREAD_HOLD)
                    } else endAttack()
                }

                MoonHeadState.SLAM -> {
                    stateTimer.update(delta)
                    if (body.isSensing(BodySense.BODY_TOUCHING_BLOCK) || stateTimer.isFinished()) {
                        slamImpact()
                        return@add
                    }
                    val center = body.getCenter()
                    body.setCenter(center.x, center.y - SLAM_SPEED * ConstVals.PPM * delta)
                }

                MoonHeadState.MOVE -> {
                    arcMotion.update(delta)
                    val position = arcMotion.getMotionValue()
                    if (position == null || body.isSensing(BodySense.BODY_TOUCHING_BLOCK)) {
                        setState(MoonHeadState.CRUMBLE, CRUMBLE_DUR)
                        requestToPlaySound(SoundAsset.BURST_SOUND, false)
                        return@add
                    }
                    body.setCenter(position)
                }

                MoonHeadState.CRUMBLE -> {
                    stateTimer.update(delta)
                    if (stateTimer.isFinished()) setState(MoonHeadState.DELAY, DELAY)
                }
            }
        }
    }

    private fun breakApart() {
        GameLogger.debug(TAG, "breakApart()")
        broken = true
        val center = body.getCenter()
        for (i in 0 until PIECES.size) {
            val piece = PIECES[i]
            val position = GameObjectPools.fetch(Vector2::class).set(
                center.x + piece.artOffsetX * 2f,
                center.y + piece.artOffsetY * 2f
            )
            val speed = if (piece.small) PIECE_SPEED_SMALL else PIECE_SPEED_LARGE
            val velocity = GameObjectPools.fetch(Vector2::class).set(
                piece.directionX * speed * ConstVals.PPM,
                piece.directionY * speed * ConstVals.PPM
            )
            val def = if (piece.small) FallingPieceDef.MOON_HEAD_SMALL else FallingPieceDef.MOON_HEAD_LARGE
            FallingPiece.spawn(def, if (inPhase2) piece.phase2Key else piece.key, position, velocity)
        }
        for (i in 0 until BURST_OFFSETS.size) {
            val (offsetX, offsetY) = BURST_OFFSETS[i]
            val position = GameObjectPools.fetch(Vector2::class).set(
                center.x + offsetX * BURST_SPREAD * ConstVals.PPM,
                center.y + offsetY * BURST_SPREAD * ConstVals.PPM
            )
            MegaEntityFactory.fetch(Explosion::class)!!.spawn(
                props(ConstKeys.POSITION pairTo position, ConstKeys.DAMAGER pairTo false)
            )
        }
        requestToPlaySound(SoundAsset.EXPLOSION_2_SOUND, false)
        // The fight ends here, not at the end of the AbstractBoss defeat timer (078h), so onDefeatEnd() does not run;
        // call endDefeat() in place of destroy() if MoonHead ever needs a defeat-end drop
        destroy()
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(3f * ConstVals.PPM)

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        val bodyFixture = Fixture(body, FixtureType.BODY, GameCircle().setRadius(DISC_RADIUS * ConstVals.PPM))
        body.addFixture(bodyFixture)
        debugShapes.add { bodyFixture }

        val damagerFixture = Fixture(body, FixtureType.DAMAGER, GameCircle().setRadius(DISC_RADIUS * ConstVals.PPM))
        body.addFixture(damagerFixture)
        debugShapes.add { damagerFixture }

        val damageableFixture =
            Fixture(body, FixtureType.DAMAGEABLE, GameCircle().setRadius(DISC_RADIUS * ConstVals.PPM))
        body.addFixture(damageableFixture)
        debugShapes.add { damageableFixture }

        body.preProcess.put(ConstKeys.DEFAULT) {
            body.forEachFixture {
                it.setActive(
                    when {
                        defeated -> false
                        else -> !state.equalsAny(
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
            sprite.hidden = when {
                defeated -> broken
                else -> damageBlink || state == MoonHeadState.DELAY
            }
        }
        return component
    }

    private fun defineAnimationsComponent(): AnimationsComponent {
        val keySupplier: (String?) -> String? = {
            if (defeated) {
                if (inPhase2) "cracked$PHASE_2_SUFFIX" else "cracked"
            } else when (state) {
                MoonHeadState.DELAY, MoonHeadState.DARK -> "dark"
                MoonHeadState.AWAKEN -> when {
                    usesPhase2Rules() -> if (inPhase2) "awaken_fast$PHASE_2_SUFFIX" else "awaken_fast"
                    else -> if (inPhase2) "awaken$PHASE_2_SUFFIX" else "awaken"
                }
                MoonHeadState.VOLLEY, MoonHeadState.SPREAD -> if (inPhase2) "shoot$PHASE_2_SUFFIX" else "shoot"
                MoonHeadState.READY, MoonHeadState.SLAM, MoonHeadState.MOVE ->
                    if (inPhase2) "angry$PHASE_2_SUFFIX" else "angry"
                MoonHeadState.CRUMBLE -> if (inPhase2) "crumble$PHASE_2_SUFFIX" else "crumble"
            }
        }
        val animations = objectMapOf<String, IAnimation>("dark" pairTo Animation(regions.get("dark")))
        gdxArrayOf("", PHASE_2_SUFFIX).forEach { suffix ->
            animations.put("awaken$suffix", Animation(regions["awaken$suffix"], 5, 2, AWAKEN_FRAME_DUR, false))
            animations.put(
                "awaken_fast$suffix", Animation(regions["awaken$suffix"], 5, 2, AWAKEN_FRAME_DUR_FAST, false)
            )
            animations.put("shoot$suffix", Animation(regions["shoot$suffix"]))
            animations.put("angry$suffix", Animation(regions["angry$suffix"]))
            animations.put("crumble$suffix", Animation(regions["crumble$suffix"], 1, 3, 0.1f, false))
            animations.put("cracked$suffix", Animation(regions["cracked$suffix"]))
        }
        val animator = Animator(keySupplier, animations)
        return AnimationsComponent(this, animator)
    }
}
