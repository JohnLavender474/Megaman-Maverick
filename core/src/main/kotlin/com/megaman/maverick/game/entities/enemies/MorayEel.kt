package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Intersector
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Rectangle
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.orderedMapOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.splitAndFlatten
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.animations.AnimationDef
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.contracts.IFreezableEntity
import com.megaman.maverick.game.entities.contracts.overlapsGameCamera
import com.megaman.maverick.game.entities.utils.FreezableEntityHandler
import com.megaman.maverick.game.entities.projectiles.MorayEelGlob
import com.megaman.maverick.game.entities.utils.hardMode
import com.megaman.maverick.game.lights.LightSourceUtils
import com.megaman.maverick.game.utils.AnimationUtils
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getPositionPoint
import com.megaman.maverick.game.utils.extensions.getRotatedBounds
import com.megaman.maverick.game.utils.misc.DirectionPositionMapper
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getCenter
import com.megaman.maverick.game.world.body.isSensing
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

class MorayEel(services: MegaServices) : AbstractEnemy(services, size = Size.MEDIUM), IAnimatedEntity,
    IFreezableEntity {

    companion object {
        const val TAG = "MorayEel"

        private const val REACH = "reach"
        private const val DEFAULT_REACH = 5f
        private const val GLOB = "glob"

        private const val TRIGGER_AHEAD_OF_REACH = 1f
        private const val TRIGGER_BESIDE = 3f

        private const val HOLE_SIZE = 2f
        private const val PEEK_EXTENSION = 1f

        private const val HIDE_DUR = 1.4f
        private const val HIDE_DUR_HARD = 1f
        private const val PEEK_DUR = 0.7f
        private const val PEEK_DUR_HARD = 0.55f
        private const val HOLD_DUR = 0.5f
        private const val STRIKE_SPEED = 10f
        private const val STRIKE_SPEED_HARD = 12f
        private const val RETRACT_SPEED = 3f

        private const val AIM_EXTENSION = 1.5f
        private const val AIM_EMERGE_SPEED = 6f
        private const val AIM_DUR = 0.8f
        private const val AIM_DUR_HARD = 0.6f
        private const val SPIT_DUR = 0.3f

        private const val GLOB_RANGE = 9f

        /** The cosine of 45 degrees: the widest angle between the line of the hole and the line to the player. */
        private const val GLOB_MIN_COS = 0.7071f
        private const val GLOB_LINE_MARGIN = 0.3f
        private const val GLOB_SPEED = 5f
        private const val GLOB_SPEED_HARD = 6.5f
        private const val GLOB_PAUSE = 3f
        private const val GLOB_PAUSE_HARD = 2.2f
        private const val GLOB_BEHIND_TIP = 2f
        private const val GLOB_CHARGE_FRAMES = 3
        private const val GLOB_CHARGE_FRAME_WIDTH = 16

        private const val EYES_LIGHT_RADIUS = 1
        private const val EYES_RADIANCE = 1.5f
        private const val EYES_RADIANCE_DIM = 0.75f

        private const val ART_PIXELS_PER_TILE = 16
        private const val ART_PIXEL = ConstVals.PPM.toFloat() / ART_PIXELS_PER_TILE
        private const val HEAD_FRAME_WIDTH = 32
        private const val BODY_FRAME_WIDTH = 16
        private const val HIDE_FRAME_FRONT = 16

        private const val HEAD_AREA_FRONT = 2f
        private const val NECK_BREADTH = 15f
        private const val NECK_DORSAL = 1.5f

        private const val EYES_BEHIND_TIP = 10.5f
        private const val EYES_AHEAD_HIDDEN = -10f
        private const val EYES_DORSAL_HIDDEN = 2f

        private const val BODY = "body"
        private const val FROZEN = "frozen"
        private const val FROZEN_BODY = "frozen_body"
        private const val BODY_FRAMES = 2
        private const val BODY_FRAME_DUR = 0.15f

        private val headAnimDefs = orderedMapOf(
            "hide" pairTo AnimationDef(1, 2, gdxArrayOf(1.6f, 0.15f), true),
            "peek" pairTo AnimationDef(1, 2, 0.08f, true),
            "strike" pairTo AnimationDef(1, 2, 0.1f, true),
            "retract" pairTo AnimationDef(),
            "aim" pairTo AnimationDef(1, 3, 0.1f, true),
            "spit" pairTo AnimationDef(1, 2, 0.15f, false),
            FROZEN pairTo AnimationDef()
        )
        private val bodyKeys = gdxArrayOf(BODY, FROZEN_BODY)
        private val regions = ObjectMap<String, TextureRegion>()
        private val globChargeRegions = Array<TextureRegion>()
    }

    /** The drawn head in art pixels. The dorsal values are from the middle line of the hole toward the back fin. */
    private enum class HeadPose(
        val areaBack: Float,
        val areaBreadth: Float,
        val areaDorsal: Float,
        val eyesDorsal: Float
    ) {
        PEEKING(areaBack = 16f, areaBreadth = 16f, areaDorsal = 0f, eyesDorsal = 4.5f),
        JAWS_OPEN(areaBack = 22f, areaBreadth = 24f, areaDorsal = -1f, eyesDorsal = 7.5f),
        JAWS_CLOSED(areaBack = 24f, areaBreadth = 17f, areaDorsal = 0.5f, eyesDorsal = 4.5f)
    }

    private enum class MorayEelState(val animKey: String, val headPose: HeadPose) {
        HIDE("hide", HeadPose.JAWS_CLOSED),
        PEEK("peek", HeadPose.PEEKING),
        STRIKE("strike", HeadPose.JAWS_OPEN),
        HOLD("strike", HeadPose.JAWS_OPEN),
        RETRACT("retract", HeadPose.JAWS_CLOSED),
        AIM("aim", HeadPose.JAWS_CLOSED),
        SPIT("spit", HeadPose.JAWS_CLOSED)
    }

    override var frozen: Boolean
        get() = freezeHandler.isFrozen()
        set(value) {
            freezeHandler.setFrozen(value)
        }

    private var direction = Direction.RIGHT
    private var reach = DEFAULT_REACH
    private var spitsGlobs = true

    /** How far the tip of the head is out of the hole, in tiles. */
    private var extension = 0f
    private var state = MorayEelState.HIDE

    private val hideTimer = Timer(HIDE_DUR)
    private val peekTimer = Timer(PEEK_DUR)
    private val holdTimer = Timer(HOLD_DUR)
    private val aimTimer = Timer(AIM_DUR)
    private val spitTimer = Timer(SPIT_DUR)
    private val globPauseTimer = Timer(GLOB_PAUSE)

    private val hole = GameRectangle()
    private val mouth = Vector2()
    private val outward = Vector2()

    /** Where a glob leaves the lips: the head is [AIM_EXTENSION] out of the hole. */
    private val muzzle = Vector2()
    private val aimPoint = Vector2()
    private val aimArea = GameRectangle()
    private val blockBounds = GameRectangle()

    /** Where the back fin of the drawn eel points. */
    private val dorsal = Vector2()

    private val headArea = GameRectangle()
    private val neckArea = GameRectangle()
    private val outArea = GameRectangle()
    private val cullArea = GameRectangle()
    private val cullBoundsSupplier: () -> GameRectangle = { cullArea }

    private val headFixtures = Array<Fixture>()
    private val neckFixtures = Array<Fixture>()

    private val bodySprites = Array<GameSprite>()
    private val globChargeSprite = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 2))
    private lateinit var bodyAnimation: Animation
    private lateinit var headAnimator: Animator

    private val lightSourceKeys = ObjectSet<Int>()

    private val freezeHandler = FreezableEntityHandler(
        entity = this,
        onFrozen = { state = MorayEelState.RETRACT },
        frozenShieldBoundsSupplier = { outArea }
    )

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.ENEMIES_3.source)
            AnimationUtils.loadRegions(TAG, atlas, headAnimDefs.keys(), regions)
            AnimationUtils.loadRegions(TAG, atlas, bodyKeys, regions)
            atlas.findRegion("${MorayEelGlob.TAG}/charge").splitAndFlatten(
                rows = 1,
                columns = GLOB_CHARGE_FRAMES,
                out = globChargeRegions
            )
        }
        super.init()
        bodyAnimation = Animation(regions[BODY], 1, BODY_FRAMES, BODY_FRAME_DUR, true)
        addComponent(defineAnimationsComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        spawnProps.put("${ConstKeys.CULL}_${ConstKeys.BOUNDS}_${ConstKeys.SUPPLIER}", cullBoundsSupplier)
        super.onSpawn(spawnProps)

        direction = Direction.valueOf(spawnProps.get(ConstKeys.DIRECTION, String::class)!!.uppercase())
        reach = spawnProps.getOrDefault(REACH, DEFAULT_REACH, Float::class)
        spitsGlobs = spawnProps.getOrDefault(GLOB, true, Boolean::class)

        hole.set(spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!)
        mouth.set(hole.getPositionPoint(DirectionPositionMapper.getPosition(direction)))
        when (direction) {
            Direction.UP -> outward.set(0f, 1f)
            Direction.DOWN -> outward.set(0f, -1f)
            Direction.LEFT -> outward.set(-1f, 0f)
            Direction.RIGHT -> outward.set(1f, 0f)
        }
        when (direction) {
            Direction.UP -> dorsal.set(-1f, 0f)
            Direction.DOWN -> dorsal.set(1f, 0f)
            Direction.LEFT, Direction.RIGHT -> dorsal.set(0f, 1f)
        }
        setAlongLine(
            out = cullArea,
            from = -HOLE_SIZE * ART_PIXELS_PER_TILE,
            to = reach * ART_PIXELS_PER_TILE,
            breadth = HOLE_SIZE * ART_PIXELS_PER_TILE,
            dorsalOffset = 0f
        )

        muzzle.set(pointAhead(ahead = AIM_EXTENSION * ART_PIXELS_PER_TILE - GLOB_BEHIND_TIP, dorsalOffset = 0f))
        setAlongLine(
            out = aimArea,
            from = -HOLE_SIZE * ART_PIXELS_PER_TILE,
            to = AIM_EXTENSION * ART_PIXELS_PER_TILE,
            breadth = HOLE_SIZE * ART_PIXELS_PER_TILE,
            dorsalOffset = 0f
        )
        globPauseTimer.setToEnd()

        LightSourceUtils.loadLightSourceKeysFromProps(lightSourceKeys, spawnProps)
        growBodySprites(MathUtils.ceil(reach * ART_PIXELS_PER_TILE - HEAD_FRAME_WIDTH) / BODY_FRAME_WIDTH + 1)

        frozen = false
        startHide()
        updateAreas()
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        frozen = false
        lightSourceKeys.clear()
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta ->
            freezeHandler.update(delta)
            if (!frozen) {
                updateState(delta)
                bodyAnimation.update(delta)
            }
            updateAreas()
            shineEyes()
        }
    }

    private fun updateState(delta: Float) {
        globPauseTimer.update(delta)
        when (state) {
            MorayEelState.HIDE -> {
                hideTimer.update(delta)
                if (!hideTimer.isFinished() || !isHoleInView()) return
                when {
                    isPlayerNearLine() -> startPeek()
                    canSpitGlob() -> startAim()
                }
            }

            MorayEelState.PEEK -> {
                peekTimer.update(delta)
                if (peekTimer.isFinished()) startStrike()
            }

            MorayEelState.STRIKE -> {
                val speed = if (services.gameState.hardMode) STRIKE_SPEED_HARD else STRIKE_SPEED
                extension = min(reach, extension + speed * delta)
                if (extension >= reach) {
                    state = MorayEelState.HOLD
                    holdTimer.reset()
                }
            }

            MorayEelState.HOLD -> {
                holdTimer.update(delta)
                if (holdTimer.isFinished()) state = MorayEelState.RETRACT
            }

            MorayEelState.RETRACT -> {
                extension = max(0f, extension - RETRACT_SPEED * delta)
                if (extension <= 0f) startHide()
            }

            MorayEelState.AIM -> {
                extension = min(AIM_EXTENSION, extension + AIM_EMERGE_SPEED * delta)
                aimAtGlobTarget()
                aimTimer.update(delta)
                if (aimTimer.isFinished()) spitGlob()
            }

            MorayEelState.SPIT -> {
                spitTimer.update(delta)
                if (spitTimer.isFinished()) state = MorayEelState.RETRACT
            }
        }
    }

    private fun startHide() {
        state = MorayEelState.HIDE
        extension = 0f
        hideTimer.resetDuration(if (services.gameState.hardMode) HIDE_DUR_HARD else HIDE_DUR)
    }

    private fun startPeek() {
        GameLogger.debug(TAG, "startPeek()")
        state = MorayEelState.PEEK
        extension = PEEK_EXTENSION
        peekTimer.resetDuration(if (services.gameState.hardMode) PEEK_DUR_HARD else PEEK_DUR)
        requestToPlaySound(SoundAsset.MORAY_EEL_PEEK_SOUND, false)
    }

    private fun startStrike() {
        GameLogger.debug(TAG, "startStrike()")
        state = MorayEelState.STRIKE
        if (overlapsGameCamera()) requestToPlaySound(SoundAsset.MORAY_EEL_STRIKE_SOUND, false)
    }

    /** Call it only after [canSpitGlob] is true: that sets the first [aimPoint]. From here the eel always spits. */
    private fun startAim() {
        GameLogger.debug(TAG, "startAim()")
        state = MorayEelState.AIM
        aimTimer.resetDuration(if (services.gameState.hardMode) AIM_DUR_HARD else AIM_DUR)
        requestToPlaySound(SoundAsset.MORAY_EEL_GURGLE_SOUND, false)
    }

    private fun spitGlob() {
        GameLogger.debug(TAG, "spitGlob()")
        state = MorayEelState.SPIT
        spitTimer.reset()
        globPauseTimer.resetDuration(if (services.gameState.hardMode) GLOB_PAUSE_HARD else GLOB_PAUSE)

        val speed = (if (services.gameState.hardMode) GLOB_SPEED_HARD else GLOB_SPEED) * ConstVals.PPM
        val trajectory = GameObjectPools.fetch(Vector2::class).set(aimPoint).sub(muzzle).setLength(speed)
        MegaEntityFactory.fetch(MorayEelGlob::class)!!.spawn(
            props(
                ConstKeys.OWNER pairTo this,
                ConstKeys.POSITION pairTo muzzle,
                ConstKeys.TRAJECTORY pairTo trajectory,
                ConstKeys.KEYS pairTo lightSourceKeys
            )
        )
        requestToPlaySound(SoundAsset.MORAY_EEL_SPIT_SOUND, false)
    }

    /** Also sets [aimPoint]. */
    private fun canSpitGlob() =
        spitsGlobs && globPauseTimer.isFinished() && isAimAreaInView() && isNoOtherGlobOut() && aimAtGlobTarget()

    private fun isAimAreaInView(): Boolean {
        val view = services.gameCamera.getRotatedBounds()
        return aimArea.getX() >= view.getX() && aimArea.getMaxX() <= view.getMaxX() &&
            aimArea.getY() >= view.getY() && aimArea.getMaxY() <= view.getMaxY()
    }

    private fun isNoOtherGlobOut(): Boolean {
        if (!MegaGameEntities.getOfTag(MorayEelGlob.TAG).isEmpty) return false
        for (eel in MegaGameEntities.getOfTag(TAG)) {
            if (eel != this && (eel as MorayEel).state == MorayEelState.AIM) return false
        }
        return true
    }

    /** Sets [aimPoint] to the nearest player that a glob can go to. With none, [aimPoint] keeps its last value. */
    private fun aimAtGlobTarget(): Boolean {
        var nearest = Float.MAX_VALUE
        players.forEachLive { player ->
            if (!player.body.isSensing(BodySense.IN_WATER)) return@forEachLive

            val center = player.body.getCenter()
            val distance = center.dst(muzzle)
            if (distance >= nearest || distance > GLOB_RANGE * ConstVals.PPM) return@forEachLive

            val ahead = (center.x - muzzle.x) * outward.x + (center.y - muzzle.y) * outward.y
            if (ahead <= 0f || ahead < GLOB_MIN_COS * distance || !isLineClearTo(center)) return@forEachLive

            nearest = distance
            aimPoint.set(center)
        }
        return nearest != Float.MAX_VALUE
    }

    /** Only the blocks of the camera view are spawned, so both ends of the line must be in view. */
    private fun isLineClearTo(target: Vector2): Boolean {
        val margin = GLOB_LINE_MARGIN * ConstVals.PPM
        val area = GameObjectPools.fetch(Rectangle::class)
        for (block in MegaGameEntities.getOfType(EntityType.BLOCK)) {
            val blockBody = (block as IBodyEntity).body
            if (!blockBody.physics.collisionOn) continue

            blockBody.getBounds(blockBounds)
            area.set(
                blockBounds.getX() - margin,
                blockBounds.getY() - margin,
                blockBounds.getWidth() + 2f * margin,
                blockBounds.getHeight() + 2f * margin
            )
            if (Intersector.intersectSegmentRectangle(muzzle, target, area)) return false
        }
        return true
    }

    private fun isHoleInView() = services.gameCamera.getRotatedBounds().overlaps(hole)

    private fun isPlayerNearLine() = players.anyLive { player ->
        val offset = player.body.getCenter().sub(mouth)
        val ahead = offset.dot(outward)
        ahead >= 0f && ahead <= (reach + TRIGGER_AHEAD_OF_REACH) * ConstVals.PPM &&
            abs(offset.crs(outward)) <= TRIGGER_BESIDE * ConstVals.PPM
    }

    private fun updateAreas() {
        val pose = state.headPose
        val tip = extension * ART_PIXELS_PER_TILE
        val headFront = max(0f, tip - HEAD_AREA_FRONT)
        val headBack = max(0f, tip - pose.areaBack)
        val out = headFront > 0f
        setAlongLine(
            out = headArea,
            from = headBack,
            to = headFront,
            breadth = pose.areaBreadth,
            dorsalOffset = pose.areaDorsal
        )
        setAlongLine(
            out = neckArea,
            from = 0f,
            to = headBack,
            breadth = NECK_BREADTH,
            dorsalOffset = NECK_DORSAL
        )
        setAlongLine(
            out = outArea,
            from = 0f,
            to = headFront,
            breadth = pose.areaBreadth,
            dorsalOffset = pose.areaDorsal
        )
        for (i in 0 until headFixtures.size) headFixtures[i].setActive(out)
        for (i in 0 until neckFixtures.size) neckFixtures[i].setActive(headBack > 0f)
        body.set(if (out) headArea else hole)
    }

    /** All values are art pixels. [from] and [to] start at the opening of the hole; a negative one is in the rock. */
    private fun setAlongLine(out: GameRectangle, from: Float, to: Float, breadth: Float, dorsalOffset: Float) {
        val length = (to - from) * ART_PIXEL
        val width = breadth * ART_PIXEL
        if (direction.isHorizontal()) out.setSize(length, width) else out.setSize(width, length)
        out.setCenter(pointAhead((from + to) / 2f, dorsalOffset))
    }

    private fun pointAhead(ahead: Float, dorsalOffset: Float): Vector2 =
        GameObjectPools.fetch(Vector2::class)
            .set(mouth)
            .mulAdd(outward, ahead * ART_PIXEL)
            .mulAdd(dorsal, dorsalOffset * ART_PIXEL)

    private fun shineEyes() {
        val hidden = state == MorayEelState.HIDE
        services.lights.add(
            keys = lightSourceKeys,
            center = pointAhead(
                ahead = if (hidden) EYES_AHEAD_HIDDEN else extension * ART_PIXELS_PER_TILE - EYES_BEHIND_TIP,
                dorsalOffset = if (hidden) EYES_DORSAL_HIDDEN else state.headPose.eyesDorsal
            ),
            radius = EYES_LIGHT_RADIUS * ConstVals.PPM,
            radiance = if (hidden) EYES_RADIANCE_DIM else EYES_RADIANCE
        )
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        body.drawingColor = Color.GRAY

        addAreaFixtures(
            body = body,
            area = headArea,
            fixtures = headFixtures,
            types = gdxArrayOf(FixtureType.BODY, FixtureType.DAMAGER, FixtureType.DAMAGEABLE)
        )
        addAreaFixtures(
            body = body,
            area = neckArea,
            fixtures = neckFixtures,
            types = gdxArrayOf(FixtureType.DAMAGER, FixtureType.SHIELD)
        )

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body }
        debugShapes.add { if (neckFixtures.first().isActive()) neckArea else null }
        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    private fun addAreaFixtures(
        body: Body,
        area: GameRectangle,
        fixtures: Array<Fixture>,
        types: Array<FixtureType>
    ) = types.forEach { type ->
        val fixture = Fixture(
            body = body,
            type = type,
            rawShape = area,
            attachedToBody = false
        )
        body.addFixture(fixture)
        fixtures.add(fixture)
    }

    override fun defineSpritesComponent(): SpritesComponent {
        val head = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 1))
        val component = SpritesComponent(TAG pairTo head)
        component.putPreProcess(TAG) { _, _ -> placeSprites(head) }
        component.putSprite(GLOB, globChargeSprite)
        component.putPreProcess(GLOB) { _, _ -> placeGlobChargeSprite() }
        return component
    }

    private fun growBodySprites(count: Int) {
        while (bodySprites.size < count) {
            val sprite = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 0))
            putSprite("${BODY}_${bodySprites.size}", sprite)
            bodySprites.add(sprite)
        }
    }

    private fun placeSprites(head: GameSprite) {
        val tip = MathUtils.round(extension * ART_PIXELS_PER_TILE)
        val headFront = when {
            frozen -> tip
            state == MorayEelState.HIDE -> HIDE_FRAME_FRONT
            state == MorayEelState.PEEK -> HEAD_FRAME_WIDTH
            else -> tip
        }
        val inHole = state == MorayEelState.HIDE && !frozen
        placeSprite(
            sprite = head,
            region = headAnimator.currentAnimation?.getCurrentRegion(),
            front = headFront,
            shown = if (inHole) HEAD_FRAME_WIDTH else min(HEAD_FRAME_WIDTH, headFront)
        )

        val bodyRegion = if (frozen) regions[FROZEN_BODY] else bodyAnimation.getCurrentRegion()
        for (i in 0 until bodySprites.size) {
            val front = tip - HEAD_FRAME_WIDTH - i * BODY_FRAME_WIDTH
            placeSprite(
                sprite = bodySprites[i],
                region = bodyRegion,
                front = front,
                shown = min(BODY_FRAME_WIDTH, front)
            )
        }
    }

    /** The glob grows at the lips over the tell, and the glob that flies starts where the last frame is drawn. */
    private fun placeGlobChargeSprite() {
        globChargeSprite.hidden = damageBlink || frozen || state != MorayEelState.AIM
        if (globChargeSprite.hidden) return

        val frame = min(GLOB_CHARGE_FRAMES - 1, (aimTimer.getRatio() * GLOB_CHARGE_FRAMES).toInt())
        globChargeSprite.setRegion(globChargeRegions[frame])
        globChargeSprite.setSize(GLOB_CHARGE_FRAME_WIDTH * ART_PIXEL, GLOB_CHARGE_FRAME_WIDTH * ART_PIXEL)
        val tip = MathUtils.round(extension * ART_PIXELS_PER_TILE)
        val center = pointAhead(ahead = tip - GLOB_BEHIND_TIP, dorsalOffset = 0f)
        globChargeSprite.setCenter(center.x, center.y)
    }

    /**
     * Draws the last [shown] columns of [region], so that nothing covers the rock behind the opening of the hole.
     * [front] is the place of the last column. Both are art pixels, [front] from the opening.
     */
    private fun placeSprite(sprite: GameSprite, region: TextureRegion?, front: Int, shown: Int) {
        sprite.hidden = damageBlink || region == null || shown <= 0
        if (region == null || shown <= 0) return

        sprite.setRegion(region, region.regionWidth - shown, 0, shown, region.regionHeight)
        sprite.setFlip(direction == Direction.LEFT, false)
        sprite.setSize(shown * ART_PIXEL, region.regionHeight * ART_PIXEL)
        sprite.setOriginCenter()
        sprite.rotation = when (direction) {
            Direction.UP -> 90f
            Direction.DOWN -> 270f
            Direction.LEFT, Direction.RIGHT -> 0f
        }
        val center = pointAhead(ahead = front - shown / 2f, dorsalOffset = 0f)
        sprite.setCenter(center.x, center.y)
    }

    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .key(TAG)
        .animator(
            AnimatorBuilder()
                .setKeySupplier { if (frozen) FROZEN else state.animKey }
                .applyToAnimations { animations -> AnimationUtils.loadAnimationDefs(headAnimDefs, animations, regions) }
                .build()
                .also { headAnimator = it }
        )
        .build()
}
