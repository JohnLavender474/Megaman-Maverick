package com.megaman.maverick.game.entities.projectiles

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.damage.IDamageableEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setCenter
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
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechElectricAim
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechElectricSurface
import com.megaman.maverick.game.entities.contracts.AbstractBoss
import com.megaman.maverick.game.entities.contracts.AbstractProjectile
import com.megaman.maverick.game.entities.utils.hardMode
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.loadStrip
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getCenter
import kotlin.math.min
import kotlin.math.round

enum class WilyMechElectricOrbState { FLYING, CRACKLING, BURNING, FADING, POPPING }

/**
 * The strips of the electric orb and its pillar, in art px. Those of the pillar are drawn for the floor and stand on the
 * bottom of their cell. [CONTACT] has a frame for each frame of [CRACKLE], [BURN] and [FADE], in that order.
 */
private enum class WilyMechElectricStrip(val cellWidth: Int, val cellHeight: Int, val frames: Int) {
    ORB(cellWidth = 32, cellHeight = 32, frames = 8),
    POP(cellWidth = 32, cellHeight = 32, frames = 4),
    CRACKLE(cellWidth = 46, cellHeight = 256, frames = 10),
    BURN(cellWidth = 46, cellHeight = 256, frames = 10),
    FADE(cellWidth = 46, cellHeight = 256, frames = 4),
    CONTACT(cellWidth = 46, cellHeight = 24, frames = 24)
}

/**
 * The electric orb of the phase 3 mouth, and the pillar that it becomes. It flies straight to its point of the floor,
 * the ceiling or a wall ([WilyMechElectricAim]). There a thin line of electricity crackles over the pillar's whole length,
 * harmless, then the thick pillar burns, and it fades, harmless again.
 *
 * It is one entity from the shot to the end, so that the attack never sees a moment with neither orb nor pillar. It runs
 * on its own clock, so it always ends. It passes through blocks and fists, Wily is never hurt by it, and no shot meets it.
 */
class WilyMechElectricOrb(services: MegaServices) : AbstractProjectile(services) {

    companion object {
        const val TAG = "WilyMechElectricOrb"

        /** Tiles per second. */
        private const val SPEED = 12f
        private const val SPEED_HARD = 14.5f

        /** Art px: the ball, and how far the damager of the burning pillar reaches to each side of its middle. */
        private const val RADIUS = 9f
        private const val HIT_RADIUS = 8f
        private const val PILLAR_HIT_HALF_THICKNESS = 20f

        private const val FRAME_DUR = 0.05f

        /**
         * The warning in steps of [FRAME_DUR]: 0.85 s, in hard mode 0.8 s (owner, 2026-12-25: too short to escape). From the
         * corner under it, Mega Man needs 0.79 s to run out: 0.3 s to react, and 43 art px.
         */
        private const val CRACKLE_STEPS = 17
        private const val CRACKLE_STEPS_HARD = 16

        /**
         * The last two frames of the crackle are the swell just before the burning. The ones before it play once, then
         * those from [CRACKLE_LOOP_FRAME] on, after the splash of the hit, repeat until the swell.
         */
        private const val SWELL_FRAMES = 2
        private const val CRACKLE_LOOP_FRAME = 3

        /** The line shoots out of the surface in this time. */
        private const val REACH_DUR = 0.1f

        private const val ORB = "orb"
        private const val SHAFT = "shaft"
        private const val NEAR_CONTACT = "near_contact"
        private const val FAR_CONTACT = "far_contact"

        /** The shaft is under the mouth's charge (5), so that a pillar never hides the start of the next shot. */
        private const val SHAFT_DRAW_VALUE = 4
        private const val CONTACT_DRAW_VALUE = 7
        private const val ORB_DRAW_VALUE = 8

        private const val REGION_PREFIX = "phase_3/electric_orb/"

        /** Per strip, in the order of the enum: its frames. */
        private val regions = Array<Array<TextureRegion>>()
    }

    var state = WilyMechElectricOrbState.FLYING
        private set

    private var surface = WilyMechElectricSurface.FLOOR
    private val trajectory = Vector2()
    private val surfacePoint = Vector2()
    private val pillarBounds = GameRectangle()
    private var flightDuration = 0f
    private var stateTime = 0f

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) loadRegions()
        super.init()
        addComponent(UpdatablesComponent({ delta -> update(delta) }))
    }

    private fun loadRegions() {
        val atlas = services.assets.getTextureAtlas(TextureAsset.WILY_FINAL_BOSS.source)
        val strips = WilyMechElectricStrip.entries
        for (i in 0 until strips.size) {
            val strip = strips[i]
            val frames = Array<TextureRegion>()
            atlas.loadStrip(
                name = "$REGION_PREFIX${strip.name.lowercase()}",
                tag = TAG,
                frames = strip.frames,
                width = strip.cellWidth,
                height = strip.cellHeight,
                out = frames
            )
            regions.add(frames)
        }
    }

    /**
     * @param spawnProps [ConstKeys.OWNER] the boss, [ConstKeys.POSITION] the center, [ConstKeys.TYPE] the
     * [WilyMechElectricSurface], [ConstKeys.TARGET] the point of that surface that the orb hits.
     */
    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        val px = ConstVals.GAME_PX_PER_NES_PX
        surface = spawnProps.get(ConstKeys.TYPE, WilyMechElectricSurface::class)!!
        surfacePoint.set(spawnProps.get(ConstKeys.TARGET, Vector2::class)!!)
        val start = spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
        trajectory.set(surfacePoint).add(surface.growsX * RADIUS * px, surface.growsY * RADIUS * px).sub(start)
        val speed = (if (services.gameState.hardMode) SPEED_HARD else SPEED) * ConstVals.PPM
        flightDuration = trajectory.len() / speed
        trajectory.nor().scl(speed)
        placePillar()
        body.setSize(2f * RADIUS * px)
        body.setCenter(start)
        body.physics.velocity.set(trajectory)
        enterState(WilyMechElectricOrbState.FLYING)
    }

    private fun pillarLength() =
        if (surface.growsX == 0f) WilyMechElectricAim.HEIGHT else WilyMechElectricAim.WIDTH

    private fun placePillar() {
        val px = ConstVals.GAME_PX_PER_NES_PX
        val length = pillarLength() * px
        val thickness = 2f * PILLAR_HIT_HALF_THICKNESS * px
        if (surface.growsX == 0f) pillarBounds.setSize(
            width = thickness,
            height = length
        ) else pillarBounds.setSize(
            width = length,
            height = thickness
        )
        pillarBounds.setCenter(
            x = surfacePoint.x + surface.growsX * length / 2f,
            y = surfacePoint.y + surface.growsY * length / 2f
        )
    }

    private fun hurts() = state == WilyMechElectricOrbState.FLYING || state == WilyMechElectricOrbState.BURNING

    override fun canDamage(damageable: IDamageableEntity) = hurts() && super.canDamage(damageable)

    override fun onBossDefeated(boss: AbstractBoss) = end()

    /** The mech is defeated: the orb or the pillar goes, harmless from now on. */
    private fun end() {
        when (state) {
            WilyMechElectricOrbState.FLYING -> {
                body.physics.velocity.setZero()
                enterState(WilyMechElectricOrbState.POPPING)
            }

            WilyMechElectricOrbState.CRACKLING, WilyMechElectricOrbState.BURNING ->
                enterState(WilyMechElectricOrbState.FADING)

            WilyMechElectricOrbState.FADING, WilyMechElectricOrbState.POPPING -> {}
        }
    }

    private fun enterState(state: WilyMechElectricOrbState) {
        this.state = state
        stateTime = 0f
    }

    private fun update(delta: Float) {
        if ((owner as? WilyFinalBoss)?.defeated == true) end()
        stateTime += delta
        when (state) {
            WilyMechElectricOrbState.FLYING ->
                if (stateTime >= flightDuration) hitSurface() else body.physics.velocity.set(trajectory)

            WilyMechElectricOrbState.CRACKLING -> if (stateTime >= crackleSteps() * FRAME_DUR) burn()
            WilyMechElectricOrbState.BURNING ->
                if (stateTime >= durationOf(WilyMechElectricStrip.BURN)) enterState(WilyMechElectricOrbState.FADING)

            WilyMechElectricOrbState.FADING -> if (stateTime >= durationOf(WilyMechElectricStrip.FADE)) destroy()
            WilyMechElectricOrbState.POPPING -> if (stateTime >= durationOf(WilyMechElectricStrip.POP)) destroy()
        }
    }

    private fun durationOf(strip: WilyMechElectricStrip) = strip.frames * FRAME_DUR

    private fun crackleSteps() = if (services.gameState.hardMode) CRACKLE_STEPS_HARD else CRACKLE_STEPS

    private fun hitSurface() {
        GameLogger.debug(TAG, "hitSurface(): surface=$surface, surfacePoint=$surfacePoint")
        body.physics.velocity.setZero()
        body.setSize(
            width = pillarBounds.getWidth(),
            height = pillarBounds.getHeight()
        )
        body.setCenter(pillarBounds.getCenter(GameObjectPools.fetch(Vector2::class)))
        enterState(WilyMechElectricOrbState.CRACKLING)
        requestToPlaySound(
            source = SoundAsset.WILY_ELECTRIC_STRIKE_SOUND,
            loop = false
        )
    }

    private fun burn() {
        enterState(WilyMechElectricOrbState.BURNING)
        requestToPlaySound(
            source = SoundAsset.WILY_ELECTRIC_BURN_SOUND,
            loop = false
        )
    }

    override fun defineBodyComponent(): BodyComponent {
        val hitRadius = HIT_RADIUS * ConstVals.GAME_PX_PER_NES_PX
        val body = Body(BodyType.ABSTRACT)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        val projectile = Fixture(
            body = body,
            type = FixtureType.PROJECTILE,
            rawShape = GameCircle().setRadius(hitRadius)
        )
        body.addFixture(projectile)
        val orbDamager = Fixture(
            body = body,
            type = FixtureType.DAMAGER,
            rawShape = GameCircle().setRadius(hitRadius)
        )
        orbDamager.drawingColor = Color.MAGENTA
        body.addFixture(orbDamager)
        val pillarDamager = Fixture(
            body = body,
            type = FixtureType.DAMAGER,
            rawShape = GameRectangle()
        )
        pillarDamager.drawingColor = Color.MAGENTA
        body.addFixture(pillarDamager)
        body.preProcess.put(ConstKeys.DEFAULT) {
            (pillarDamager.rawShape as GameRectangle).setSize(
                width = pillarBounds.getWidth(),
                height = pillarBounds.getHeight()
            )
            projectile.setActive(state == WilyMechElectricOrbState.FLYING)
            orbDamager.setActive(state == WilyMechElectricOrbState.FLYING)
            pillarDamager.setActive(state == WilyMechElectricOrbState.BURNING)
        }
        addComponent(
            DrawableShapesComponent(
                debugShapeSuppliers = gdxArrayOf(
                    { if (orbDamager.isActive()) orbDamager else null },
                    { if (pillarDamager.isActive()) pillarDamager else null }
                ),
                debug = true
            )
        )
        return BodyComponentCreator.create(this, body)
    }

    override fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(
            key = ORB,
            sprite = sprite(ORB_DRAW_VALUE)
        )
        .preProcess { _, sprite -> placeOrb(sprite) }
        .sprite(
            key = SHAFT,
            sprite = sprite(SHAFT_DRAW_VALUE)
        )
        .preProcess { _, sprite -> placeShaft(sprite) }
        .sprite(
            key = NEAR_CONTACT,
            sprite = sprite(CONTACT_DRAW_VALUE)
        )
        .preProcess { _, sprite ->
            placeContact(
                sprite = sprite,
                onFarSurface = false
            )
        }
        .sprite(
            key = FAR_CONTACT,
            sprite = sprite(CONTACT_DRAW_VALUE)
        )
        .preProcess { _, sprite ->
            placeContact(
                sprite = sprite,
                onFarSurface = true
            )
        }
        .build()

    /** Without the body's draw offset, which would take the sprite off the pixel grid. */
    private fun sprite(drawValue: Int) = GameSprite(DrawingPriority(
        section = DrawingSection.PLAYGROUND,
        value = drawValue
    )).also {
        it.usesBodyDrawOffset = false
    }

    private fun regionOf(strip: WilyMechElectricStrip, frame: Int) = regions[strip.ordinal][frame]

    private fun step() = (stateTime / FRAME_DUR).toInt()

    private fun placeOrb(sprite: GameSprite) {
        val strip = when (state) {
            WilyMechElectricOrbState.FLYING -> WilyMechElectricStrip.ORB
            WilyMechElectricOrbState.POPPING -> WilyMechElectricStrip.POP
            else -> null
        }
        sprite.hidden = strip == null
        if (strip == null) return
        val frame = if (strip == WilyMechElectricStrip.ORB) step() % strip.frames
        else step().coerceAtMost(strip.frames - 1)
        sprite.setRegion(
            regionOf(
                strip = strip,
                frame = frame
            )
        )
        val px = ConstVals.GAME_PX_PER_NES_PX
        val center = body.getCenter()
        sprite.setSize(strip.cellWidth * px, strip.cellHeight * px)
        sprite.setCenter(round(center.x / px) * px, round(center.y / px) * px)
    }

    private fun pillarStrip() = when (state) {
        WilyMechElectricOrbState.CRACKLING -> WilyMechElectricStrip.CRACKLE
        WilyMechElectricOrbState.BURNING -> WilyMechElectricStrip.BURN
        WilyMechElectricOrbState.FADING -> WilyMechElectricStrip.FADE
        WilyMechElectricOrbState.FLYING, WilyMechElectricOrbState.POPPING -> null
    }

    private fun pillarFrame(strip: WilyMechElectricStrip): Int {
        if (strip != WilyMechElectricStrip.CRACKLE) return step().coerceAtMost(strip.frames - 1)
        val steps = crackleSteps()
        val step = step().coerceAtMost(steps - 1)
        if (step >= steps - SWELL_FRAMES) return step + strip.frames - steps
        if (step < CRACKLE_LOOP_FRAME) return step
        return CRACKLE_LOOP_FRAME + (step - CRACKLE_LOOP_FRAME) % (strip.frames - SWELL_FRAMES - CRACKLE_LOOP_FRAME)
    }

    /** How much of the pillar's length shows, in whole art px. */
    private fun pillarReach(): Int {
        val part = if (state == WilyMechElectricOrbState.CRACKLING) min(1f, stateTime / REACH_DUR) else 1f
        return (pillarLength() * part).toInt()
    }

    private fun placeShaft(sprite: GameSprite) {
        val strip = pillarStrip()
        val reach = pillarReach()
        sprite.hidden = strip == null || reach == 0
        if (strip == null || reach == 0) return
        val region = regionOf(
            strip = strip,
            frame = pillarFrame(strip)
        )
        sprite.setRegion(region, 0, strip.cellHeight - reach, strip.cellWidth, reach)
        placeOnPillar(
            sprite = sprite,
            onFarSurface = false
        )
    }

    /** The splash of the pillar on its surface or, once it reaches that, on the opposite one, in step. */
    private fun placeContact(sprite: GameSprite, onFarSurface: Boolean) {
        val strip = pillarStrip()
        val shown = strip != null && (!onFarSurface || pillarReach() >= pillarLength())
        sprite.hidden = !shown
        if (strip == null || !shown) return
        val firstFrame = when (strip) {
            WilyMechElectricStrip.BURN -> WilyMechElectricStrip.CRACKLE.frames
            WilyMechElectricStrip.FADE -> WilyMechElectricStrip.CRACKLE.frames + WilyMechElectricStrip.BURN.frames
            else -> 0
        }
        sprite.setRegion(
            regionOf(
                strip = WilyMechElectricStrip.CONTACT,
                frame = firstFrame + pillarFrame(strip)
            )
        )
        placeOnPillar(
            sprite = sprite,
            onFarSurface = onFarSurface
        )
    }

    /**
     * Stands the sprite's region on the pillar's surface or, turned round, on the opposite one
     * ([onFarSurface]). The turns are steps of 90 degrees around the bottom center.
     */
    private fun placeOnPillar(sprite: GameSprite, onFarSurface: Boolean) {
        val px = ConstVals.GAME_PX_PER_NES_PX
        val width = sprite.regionWidth * px
        val along = if (onFarSurface) pillarLength() * px else 0f
        sprite.setBounds(
            surfacePoint.x + surface.growsX * along - width / 2f,
            surfacePoint.y + surface.growsY * along,
            width,
            sprite.regionHeight * px
        )
        sprite.setOrigin(width / 2f, 0f)
        sprite.rotation = surface.rotation + if (onFarSurface) 180f else 0f
    }
}
