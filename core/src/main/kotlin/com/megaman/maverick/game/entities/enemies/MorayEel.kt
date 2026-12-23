package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.MathUtils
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
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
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
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.contracts.IFreezableEntity
import com.megaman.maverick.game.entities.contracts.overlapsGameCamera
import com.megaman.maverick.game.entities.utils.FreezableEntityHandler
import com.megaman.maverick.game.entities.utils.hardMode
import com.megaman.maverick.game.lights.LightSourceUtils
import com.megaman.maverick.game.utils.AnimationUtils
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getPositionPoint
import com.megaman.maverick.game.utils.extensions.getRotatedBounds
import com.megaman.maverick.game.utils.misc.DirectionPositionMapper
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getCenter
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

class MorayEel(services: MegaServices) : AbstractEnemy(services, size = Size.MEDIUM), IAnimatedEntity,
    IFreezableEntity {

    companion object {
        const val TAG = "MorayEel"

        private const val REACH = "reach"
        private const val DEFAULT_REACH = 5f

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
            FROZEN pairTo AnimationDef()
        )
        private val bodyKeys = gdxArrayOf(BODY, FROZEN_BODY)
        private val regions = ObjectMap<String, TextureRegion>()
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
        RETRACT("retract", HeadPose.JAWS_CLOSED)
    }

    override var frozen: Boolean
        get() = freezeHandler.isFrozen()
        set(value) {
            freezeHandler.setFrozen(value)
        }

    private var direction = Direction.RIGHT
    private var reach = DEFAULT_REACH

    /** How far the tip of the head is out of the hole, in tiles. */
    private var extension = 0f
    private var state = MorayEelState.HIDE

    private val hideTimer = Timer(HIDE_DUR)
    private val peekTimer = Timer(PEEK_DUR)
    private val holdTimer = Timer(HOLD_DUR)

    private val hole = GameRectangle()
    private val mouth = Vector2()
    private val outward = Vector2()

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
        when (state) {
            MorayEelState.HIDE -> {
                hideTimer.update(delta)
                if (hideTimer.isFinished() && isHoleInView() && isPlayerNearLine()) startPeek()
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
    }

    private fun startStrike() {
        GameLogger.debug(TAG, "startStrike()")
        state = MorayEelState.STRIKE
        if (overlapsGameCamera()) requestToPlaySound(SoundAsset.CHOMP_SOUND, false)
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
