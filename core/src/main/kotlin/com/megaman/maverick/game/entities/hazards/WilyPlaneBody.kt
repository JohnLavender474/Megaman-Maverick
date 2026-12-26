package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyShipBreakup
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyShipBreakupEffect
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyShipBreakupEvent
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyShipBreakupEventType
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyShipBreakupTimeline
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyShipBurstSoundGate
import com.megaman.maverick.game.entities.contracts.IHazard
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.decorations.WilyShipDebris
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType

/**
 * The wreck of the phase 1 Wily ship: it falls to its target, lands, burns, and breaks into chunks and junk
 * ([WilyShipBreakup.LANDING_EVENTS]). Only its hull hurts; its flames and the debris are cosmetic.
 */
class WilyPlaneBody(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ISpritesEntity,
    IDamagerEntity, IHazard, IEventListener {

    companion object {
        const val TAG = "WilyPlaneBody"
        private const val FALL_SPEED = 16f
        private const val PX = ConstVals.GAME_PX_PER_NES_PX
        private const val SHAKE_DUR = 0.3f
        private const val SHAKE_INTERVAL = 0.05f
        private const val SHAKE_Y = 0.004f
        private val hullFrames = Array<TextureRegion>()
        private val flameFrames = Array<TextureRegion>()
        private val FLAME_KEYS = Array(WilyShipBreakup.WRECK_FLAMES.size) { "flame_$it" }
    }

    override val eventKeyMask = objectSetOf<Any>(EventType.LEVEL_RESET)

    private val current = Vector2()
    private val target = Vector2()
    private var targetReached = false
    private var clock = 0f

    private val landingTimeline = WilyShipBreakupTimeline(WilyShipBreakup.LANDING_EVENTS)
    private val soundGate = WilyShipBurstSoundGate()
    private val fireLandingEvent: (WilyShipBreakupEvent) -> Unit = { onLandingEvent(it) }

    private var debris: WilyShipDebris? = null
    private var onFinalBreak: (() -> Unit)? = null

    private val damagers = Array<Fixture>()
    private val shields = Array<Fixture>()

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (hullFrames.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.WILY_FINAL_BOSS.source)
            val wreck = atlas.findRegion(WilyShipBreakup.WRECK_REGION)
            for (i in 0 until WilyShipBreakup.STAGE_FRAMES) hullFrames.add(
                TextureRegion(
                    wreck,
                    0,
                    i * WilyShipBreakup.STAGE_FRAME_HEIGHT,
                    WilyShipBreakup.STAGE_FRAME_WIDTH,
                    WilyShipBreakup.STAGE_FRAME_HEIGHT
                )
            )
            val flame = WilyShipBreakupEffect.FLAME
            val flameRegion = atlas.findRegion(flame.key)
            for (i in 0 until flame.frames) flameFrames.add(
                TextureRegion(flameRegion, i * flame.frameSize, 0, flame.frameSize, flame.frameSize)
            )
        }
        super.init()
        addComponent(defineBodyComponent())
        addComponent(defineSpritesComponent())
        addComponent(defineUpdatablesComponent())
    }

    /**
     * @param spawnProps [ConstKeys.POSITION] the start, [ConstKeys.TARGET] the landing spot, [ConstKeys.PARENT] the
     * [WilyShipDebris] that takes the bursts and chunks, [ConstKeys.RUNNABLE] the `() -> Unit` that runs at the final
     * break, in the frame that the wreck goes.
     */
    @Suppress("UNCHECKED_CAST")
    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        current.set(spawnProps.get(ConstKeys.POSITION, Vector2::class)!!)
        target.set(spawnProps.get(ConstKeys.TARGET, Vector2::class)!!)
        debris = spawnProps.get(ConstKeys.PARENT, WilyShipDebris::class)!!
        onFinalBreak = spawnProps.get(ConstKeys.RUNNABLE) as () -> Unit
        targetReached = false
        clock = 0f
        landingTimeline.reset()
        soundGate.reset()
        body.setCenter(current)
        services.events.addListener(this)
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        services.events.removeListener(this)
        debris = null
        onFinalBreak = null
    }

    override fun onEvent(event: Event) {
        if (event.key == EventType.LEVEL_RESET) destroy()
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        clock += delta
        if (!targetReached) {
            val step = FALL_SPEED * ConstVals.PPM * delta
            val distance = current.dst(target)
            if (distance <= step || current.y <= target.y) {
                current.set(target)
                targetReached = true
                landingTimeline.update(
                    delta = 0f,
                    fire = fireLandingEvent
                )
            } else current.add(
                (target.x - current.x) / distance * step,
                (target.y - current.y) / distance * step
            )
        } else {
            soundGate.update(delta)
            landingTimeline.update(
                delta = delta,
                fire = fireLandingEvent
            )
        }
        body.setCenter(current)
    })

    private fun onLandingEvent(event: WilyShipBreakupEvent) {
        val debris = debris!!
        if (debris.existenceState.liveNow) debris.field.spawnEvent(
            event = event,
            originX = current.x,
            originY = current.y
        )
        val sound = soundGate.soundFor(event)
        if (sound != null) services.audio.playSound(
            key = sound,
            loop = false
        )
        when (event.type) {
            WilyShipBreakupEventType.LANDING -> shakeRoom()
            WilyShipBreakupEventType.FINAL_BREAK -> {
                shakeRoom()
                onFinalBreak!!.invoke()
                destroy()
            }

            else -> {}
        }
    }

    private fun shakeRoom() = services.events.submitEvent(
        Event(
            key = EventType.SHAKE_CAM,
            properties = props(
                ConstKeys.DURATION pairTo SHAKE_DUR,
                ConstKeys.INTERVAL pairTo SHAKE_INTERVAL,
                ConstKeys.X pairTo 0f,
                ConstKeys.Y pairTo SHAKE_Y * ConstVals.PPM
            )
        )
    )

    /** The sprite shake in art px: none in the fall. */
    private fun shakeY() = if (targetReached) WilyShipBreakup.landingShakeY(landingTimeline.time) else 0

    private fun defineSpritesComponent(): SpritesComponent {
        val builder = SpritesComponentBuilder()
            .sprite(
                key = TAG,
                sprite = GameSprite(DrawingPriority(
                    section = DrawingSection.FOREGROUND,
                    value = 0
                ))
            )
            .preProcess { _, sprite ->
                sprite.setRegion(hullFrames[WilyShipBreakup.hullFrame(clock)])
                val width = WilyShipBreakup.STAGE_FRAME_WIDTH * PX
                val height = WilyShipBreakup.STAGE_FRAME_HEIGHT * PX
                sprite.setSize(width, height)
                sprite.setPosition(current.x - width / 2f, current.y + shakeY() * PX - height / 2f)
            }
        for (i in 0 until WilyShipBreakup.WRECK_FLAMES.size) {
            builder.sprite(
                key = FLAME_KEYS[i],
                sprite = GameSprite(DrawingPriority(
                    section = DrawingSection.FOREGROUND,
                    value = 1
                ))
            )
            builder.preProcess { _, sprite ->
                val anchor = WilyShipBreakup.WRECK_FLAMES[i]
                val size = WilyShipBreakupEffect.FLAME.frameSize * PX
                sprite.setRegion(flameFrames[WilyShipBreakup.flameFrame(
                    time = clock,
                    index = i
                )])
                sprite.setSize(size, size)
                val centerY = current.y + (anchor.y + shakeY() + WilyShipBreakup.FLAME_CENTER_ABOVE_ANCHOR) * PX
                sprite.setPosition(current.x + anchor.x * PX - size / 2f, centerY - size / 2f)
            }
        }
        return builder.build()
    }

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(8f * ConstVals.PPM, 4f * ConstVals.PPM)

        val debugShapes = Array<() -> IDrawableShape?>()
        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        val boxes = WilyShipBreakup.WRECK_BOXES
        for (i in 0 until boxes.size) {
            val damager = Fixture(
                body = body,
                type = FixtureType.DAMAGER,
                rawShape = GameRectangle()
            )
            damager.attachedToBody = false
            body.addFixture(damager)
            damagers.add(damager)
            debugShapes.add { damager.drawingColor = Color.RED; damager }

            if (!boxes[i].hasShield) continue
            val shield = Fixture(
                body = body,
                type = FixtureType.SHIELD,
                rawShape = GameRectangle()
            )
            shield.attachedToBody = false
            body.addFixture(shield)
            shields.add(shield)
            debugShapes.add { shield.drawingColor = Color.BLUE; shield }
        }

        body.preProcess.put(ConstKeys.DEFAULT) {
            var shieldIndex = 0
            for (i in 0 until boxes.size) {
                val box = boxes[i]
                placeBox(
                    fixture = damagers[i],
                    minX = box.minX,
                    maxX = box.maxX,
                    minY = box.minY,
                    maxY = box.maxY
                )
                if (box.hasShield) placeBox(
                    fixture = shields[shieldIndex++],
                    minX = box.minX,
                    maxX = box.maxX,
                    minY = box.minY,
                    maxY = box.maxY
                )
            }
        }

        return BodyComponentCreator.create(this, body)
    }

    private fun placeBox(fixture: Fixture, minX: Int, maxX: Int, minY: Int, maxY: Int) {
        (fixture.rawShape as GameRectangle).set(
            x = current.x + minX * PX,
            y = current.y + minY * PX,
            width = (maxX - minX) * PX,
            height = (maxY - minY) * PX
        )
    }

    override fun getType() = EntityType.HAZARD
}
