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
import com.maverick.game.engine.drawables.sprites.SpritesComponent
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
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechElectricAim
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechElectricArt
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechElectricStrip
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyMechElectricSurface
import com.megaman.maverick.game.entities.contracts.AbstractBoss
import com.megaman.maverick.game.entities.contracts.AbstractProjectile
import com.megaman.maverick.game.entities.utils.hardMode
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getCenter
import kotlin.math.min

enum class WilyMechElectricOrbState { FLYING, CRACKLING, BURNING, FADING, POPPING }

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

        private const val CRACKLE_DUR = 0.5f
        private const val CRACKLE_DUR_HARD = 0.4f

        /** The line shoots out of the surface in this time. */
        private const val REACH_DUR = 0.1f
        private const val BURN_DUR = 0.5f

        private const val BALL = "ball"
        private const val ARCS = "arcs"
        private const val BASE = "base"
        private const val FAR_END = "far_end"
        private const val PILLAR = "pillar"

        /** The first column of the pillar; each further one draws over it. */
        private const val PILLAR_DRAW_VALUE = 4
        private const val PILLAR_ENDS_DRAW_VALUE = 7
        private const val BALL_DRAW_VALUE = 8
        private const val ARCS_DRAW_VALUE = 9

        /** Per strip, in the order of the enum: one region per entry of its `frames`. */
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
        val strips = WilyMechElectricStrip.entries
        for (i in 0 until strips.size) {
            val strip = strips[i]
            val region = services.assets.getTextureAtlas(strip.asset.source).findRegion(strip.region)
                ?: throw IllegalStateException("$TAG: no region ${strip.region} in the atlas ${strip.asset.source}")
            val columns = region.regionWidth / strip.cellWidth
            val frames = Array<TextureRegion>()
            for (cell in strip.frames) frames.add(
                TextureRegion(
                    region,
                    cell % columns * strip.cellWidth,
                    cell / columns * strip.cellHeight,
                    strip.cellWidth,
                    strip.cellHeight
                )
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
        if (surface.growsX == 0f) pillarBounds.setSize(thickness, length) else pillarBounds.setSize(length, thickness)
        pillarBounds.setCenter(
            surfacePoint.x + surface.growsX * length / 2f,
            surfacePoint.y + surface.growsY * length / 2f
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

            WilyMechElectricOrbState.CRACKLING -> if (stateTime >= crackleDuration()) burn()
            WilyMechElectricOrbState.BURNING ->
                if (stateTime >= BURN_DUR) enterState(WilyMechElectricOrbState.FADING)

            WilyMechElectricOrbState.FADING -> if (stateTime >= WilyMechElectricStrip.FADE.duration) destroy()
            WilyMechElectricOrbState.POPPING -> if (stateTime >= WilyMechElectricStrip.POP.duration) destroy()
        }
    }

    private fun crackleDuration() = if (services.gameState.hardMode) CRACKLE_DUR_HARD else CRACKLE_DUR

    private fun hitSurface() {
        GameLogger.debug(TAG, "hitSurface(): surface=$surface, surfacePoint=$surfacePoint")
        body.physics.velocity.setZero()
        body.setSize(pillarBounds.getWidth(), pillarBounds.getHeight())
        body.setCenter(pillarBounds.getCenter(GameObjectPools.fetch(Vector2::class)))
        enterState(WilyMechElectricOrbState.CRACKLING)
    }

    private fun burn() {
        enterState(WilyMechElectricOrbState.BURNING)
        requestToPlaySound(WilyMechElectricArt.PILLAR_SOUND, false)
    }

    override fun defineBodyComponent(): BodyComponent {
        val hitRadius = HIT_RADIUS * ConstVals.GAME_PX_PER_NES_PX
        val body = Body(BodyType.ABSTRACT)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        val projectile = Fixture(body, FixtureType.PROJECTILE, GameCircle().setRadius(hitRadius))
        body.addFixture(projectile)
        val orbDamager = Fixture(body, FixtureType.DAMAGER, GameCircle().setRadius(hitRadius))
        orbDamager.drawingColor = Color.MAGENTA
        body.addFixture(orbDamager)
        val pillarDamager = Fixture(body, FixtureType.DAMAGER, GameRectangle())
        pillarDamager.drawingColor = Color.MAGENTA
        body.addFixture(pillarDamager)
        body.preProcess.put(ConstKeys.DEFAULT) {
            (pillarDamager.rawShape as GameRectangle).setSize(pillarBounds.getWidth(), pillarBounds.getHeight())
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

    override fun defineSpritesComponent(): SpritesComponent {
        val builder = SpritesComponentBuilder()
            .sprite(BALL, GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, BALL_DRAW_VALUE)))
            .preProcess { _, sprite -> placeBall(sprite) }
            .sprite(ARCS, GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, ARCS_DRAW_VALUE)))
            .preProcess { _, sprite -> placeArcs(sprite) }
            .sprite(BASE, pillarSprite(PILLAR_ENDS_DRAW_VALUE))
            .preProcess { _, sprite -> placeBase(sprite) }
            .sprite(FAR_END, pillarSprite(PILLAR_ENDS_DRAW_VALUE))
            .preProcess { _, sprite -> placeFarEnd(sprite) }
        for (column in 0 until WilyMechElectricArt.MAX_COLUMNS) for (segment in 0 until WilyMechElectricArt.MAX_SEGMENTS)
            builder.sprite("${PILLAR}_${column}_$segment", pillarSprite(PILLAR_DRAW_VALUE + column))
                .preProcess { _, sprite ->
                    placeSegment(
                        sprite = sprite,
                        column = column,
                        segment = segment
                    )
                }
        return builder.build()
    }

    private fun pillarSprite(drawValue: Int) = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, drawValue)).also {
        it.usesBodyDrawOffset = false
    }

    private fun regionOf(strip: WilyMechElectricStrip, time: Float, shift: Int) = regions[strip.ordinal][strip.frameAt(
        time = time,
        shift = shift
    )]

    private fun placeBall(sprite: GameSprite) = placeOnBody(
        sprite = sprite,
        strip = when (state) {
            WilyMechElectricOrbState.FLYING -> WilyMechElectricStrip.BALL
            WilyMechElectricOrbState.POPPING -> WilyMechElectricStrip.POP
            else -> null
        }
    )

    private fun placeArcs(sprite: GameSprite) = placeOnBody(
        sprite = sprite,
        strip = if (state == WilyMechElectricOrbState.FLYING) WilyMechElectricStrip.ARCS else null
    )

    private fun placeOnBody(sprite: GameSprite, strip: WilyMechElectricStrip?) {
        sprite.hidden = strip == null
        if (strip == null) return
        sprite.setRegion(
            regionOf(
                strip = strip,
                time = stateTime,
                shift = 0
            )
        )
        val px = ConstVals.GAME_PX_PER_NES_PX
        sprite.setSize(strip.cellWidth * px, strip.cellHeight * px)
        sprite.setCenter(body.getCenter())
    }

    private fun placeBase(sprite: GameSprite) {
        val shown = state == WilyMechElectricOrbState.CRACKLING || state == WilyMechElectricOrbState.BURNING
        sprite.hidden = !shown
        if (!shown) return
        sprite.setRegion(
            regionOf(
                strip = WilyMechElectricStrip.BASE,
                time = stateTime,
                shift = 0
            )
        )
        placeOnPillar(
            sprite = sprite,
            along = 0f,
            across = 0f
        )
    }

    private fun placeFarEnd(sprite: GameSprite) {
        sprite.hidden = state != WilyMechElectricOrbState.BURNING
        if (sprite.hidden) return
        val strip = WilyMechElectricStrip.FAR_END
        sprite.setRegion(
            regionOf(
                strip = strip,
                time = stateTime,
                shift = 0
            )
        )
        sprite.setFlip(false, true)
        placeOnPillar(
            sprite = sprite,
            along = pillarLength() - strip.cellHeight,
            across = 0f
        )
    }

    private fun placeSegment(sprite: GameSprite, column: Int, segment: Int) {
        val strip = pillarStrip()
        val length = WilyMechElectricArt.SEGMENT_LENGTH
        val rows = (pillarReach() - segment * length).toInt().coerceAtMost(length)
        if (strip == null || rows <= 0 || column >= strip.columnOffsets.size) {
            sprite.hidden = true
            return
        }
        sprite.hidden = false
        val time = if (strip == WilyMechElectricStrip.SWELL) stateTime - swellStart() else stateTime
        val region = regionOf(
            strip = strip,
            time = time,
            shift = strip.columnFrameShifts[column]
        )
        sprite.setRegion(region, 0, length - rows, strip.cellWidth, rows)
        sprite.setFlip(strip.flippedAt(time), false)
        placeOnPillar(
            sprite = sprite,
            along = (segment * length).toFloat(),
            across = strip.columnOffsets[column]
        )
    }

    private fun pillarStrip() = when (state) {
        WilyMechElectricOrbState.CRACKLING ->
            if (stateTime >= swellStart()) WilyMechElectricStrip.SWELL else WilyMechElectricStrip.CRACKLE

        WilyMechElectricOrbState.BURNING -> WilyMechElectricStrip.BURN
        WilyMechElectricOrbState.FADING -> WilyMechElectricStrip.FADE
        WilyMechElectricOrbState.FLYING, WilyMechElectricOrbState.POPPING -> null
    }

    private fun swellStart() = crackleDuration() - WilyMechElectricStrip.SWELL.duration

    /** How much of the pillar's length shows, in art px. */
    private fun pillarReach() = when (state) {
        WilyMechElectricOrbState.CRACKLING -> pillarLength() * min(1f, stateTime / REACH_DUR)
        WilyMechElectricOrbState.BURNING, WilyMechElectricOrbState.FADING -> pillarLength()
        else -> 0f
    }

    /**
     * Stands the sprite's region on the pillar's axis, [along] art px from the surface and [across] to its side, turned
     * with the surface in steps of 90 degrees.
     */
    private fun placeOnPillar(sprite: GameSprite, along: Float, across: Float) {
        val px = ConstVals.GAME_PX_PER_NES_PX
        val width = sprite.regionWidth * px
        val height = sprite.regionHeight * px
        val x = surfacePoint.x + (surface.growsX * along + surface.growsY * across) * px
        val y = surfacePoint.y + (surface.growsY * along - surface.growsX * across) * px
        sprite.setBounds(x - width / 2f, y, width, height)
        sprite.setOrigin(width / 2f, 0f)
        sprite.rotation = surface.rotation
    }
}
