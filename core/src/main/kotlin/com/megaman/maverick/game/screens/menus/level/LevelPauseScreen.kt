package com.megaman.maverick.game.screens.menus.level

import com.megaman.maverick.game.screens.ScreenEnum
import com.badlogic.gdx.math.Vector3
import com.badlogic.gdx.assets.AssetManager
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.OrderedMap
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.extensions.toGdxArray
import com.maverick.game.engine.common.interfaces.Initializable
import com.maverick.game.engine.common.objects.IntPair
import com.maverick.game.engine.common.objects.table.Table
import com.maverick.game.engine.common.objects.table.TableBuilder
import com.maverick.game.engine.common.objects.table.TableNode
import com.maverick.game.engine.common.time.TimeMarkedRunnable
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.IDrawable
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.containsRegion
import com.maverick.game.engine.players.IPlayer
import com.maverick.game.engine.players.PlayerSlot
import com.maverick.game.engine.screens.menus.IMenuButton
import com.megaman.maverick.game.ConstFuncs
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegamanMaverickGame
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.audio.MegaAudioManager
import com.megaman.maverick.game.drawables.fonts.CachedIntText
import com.megaman.maverick.game.drawables.fonts.MegaFontHandle
import com.megaman.maverick.game.entities.currentHealth
import com.megaman.maverick.game.entities.maxHealth
import com.megaman.maverick.game.entities.megaman.weapons.MEGAMAN_LOADOUT
import com.megaman.maverick.game.players.CharacterLoadout
import com.megaman.maverick.game.players.CharacterLoadouts
import com.megaman.maverick.game.players.weapons
import com.megaman.maverick.game.entities.megaman.constants.MegaHealthTank
import com.megaman.maverick.game.entities.megaman.constants.MegamanValues
import com.megaman.maverick.game.entities.megaman.weapons.MegamanWeapons
import com.megaman.maverick.game.weapons.WeaponDef
import com.megaman.maverick.game.entities.translateHealth
import com.megaman.maverick.game.screens.menus.MegaMenuScreen
import com.megaman.maverick.game.screens.utils.Fade
import com.megaman.maverick.game.screens.utils.Fade.FadeType
import com.megaman.maverick.game.screens.utils.GameSettingsPanel
import com.megaman.maverick.game.screens.utils.ScreenSlide
import com.megaman.maverick.game.state.GameState
import com.megaman.maverick.game.utils.extensions.getDefaultCameraPosition
import kotlin.math.min

class LevelPauseScreen(game: MegamanMaverickGame) :
    MegaMenuScreen(game, pauseMusicOnPause = false, playMusicOnResume = false), Initializable {

    companion object {
        const val TAG = "LevelPauseScreen"

        private const val BKG_REG_KEY = "background_no_screws_v2"

        // This array sorts the healths in the order that they're displayed, starting at the top
        // and moving to the right...
        private val HEALTH_TANKS = gdxArrayOf(
            MegaHealthTank.A, MegaHealthTank.C, MegaHealthTank.B, MegaHealthTank.D
        )

        // TODO: one layout for every character, Megaman's; a layout per loadout comes with a second loadout (item 060h)
        private val FULL_TABLE = TableBuilder<Any>()
            .row(gdxArrayOf(MegamanWeapons.MEGA_BUSTER, MegamanWeapons.REACTOR_SHOT))
            .row(gdxArrayOf(MegamanWeapons.NEEDLE_SPIN, MegamanWeapons.RODENT_CLAWS))
            .row(gdxArrayOf(MegamanWeapons.FRIGID_SHOT, MegamanWeapons.AXE_SWINGER))
            .row(gdxArrayOf(MegamanWeapons.INFERNAL_BARRAGE, MegamanWeapons.RUSH_JET))
            .row(gdxArrayOf(MegamanWeapons.MOON_SCYTHES, null)) // adapter 1
            .row(gdxArrayOf(MegamanWeapons.PRECIOUS_GUARD, null)) // adapter 2
            // Both rows of health tanks have the exit and settings buttons on purpose
            .row(gdxArrayOf(HEALTH_TANKS[0], HEALTH_TANKS[1], ConstKeys.EXIT, ConstKeys.SETTINGS))
            .row(gdxArrayOf(HEALTH_TANKS[2], HEALTH_TANKS[3], ConstKeys.EXIT, ConstKeys.SETTINGS))
            .build()

        private const val OPTIONS_PREFIX = "options"
        private const val HEALTH_TANKS_PREFIX = "health_tanks"

        private const val SELECTED_SUFFIX = "_selected"

        private const val LIVES_X = 13.15f
        private const val LIVES_Y = 3.75f

        private const val BACKGROUND_SPRITE_TARGET_POS_Y = 0f

        private const val SLIDE_OFFSET_Y = ConstVals.VIEW_HEIGHT
        private const val SLIDE_DUR = 0.5f

        private const val WEAPON_ROWS = 5
        private const val WEAPON_BITS_ROWS_1_Y = 6.6f
        private const val WEAPON_BITS_COLUMN_1_X = 3.45f
        private const val WEAPON_BITS_ROW_OFFSET = 1.075f
        private const val WEAPON_BITS_COLUMN_OFFSET = 6.675f

        private const val HEALTH_TANK_ROWS = 2
        private const val HEALTH_TANK_BITS_COLUMN_1_X = 2.275f
        private const val HEALTH_TANK_BITS_ROW_1_Y = 2.125f
        private const val HEALTH_TANK_BITS_ROW_OFFSET = 1.375f
        private const val HEALTH_TANK_BITS_COLUMN_OFFSET = 4.625f

        private const val EXIT_DUR = 1f

        private val buttonRegions = OrderedMap<String, TextureRegion>()
    }

    // TODO: the pause screen acts on the lead player in slot 0; which player the pause screen shows is a session
    //  policy (item 047)
    private val player: IPlayer
        get() = game.players.get(PlayerSlot(0))!!

    // TODO: a player with no weapons sees Megaman's grid and owned weapons with 0 ammo, as before (item 060h)
    private val gridLoadout: CharacterLoadout<*>
        get() = player.weapons?.loadout ?: MEGAMAN_LOADOUT
    private val state: GameState
        get() = game.gameState
    private val audioMan: MegaAudioManager
        get() = game.audio

    private lateinit var table: Table<Any>
    private lateinit var node: TableNode<Any>

    private val backgroundSprite = GameSprite()
    private val buttonSprites = OrderedMap<String, GameSprite>()
    private val bitsBars = Array<LevelPauseScreenBitsBar>()
    private val fontHandles = Array<MegaFontHandle>()
    private val livesTextCache = CachedIntText { lives -> "0$lives" }

    private val slideTimer = Timer(SLIDE_DUR)
    private var closing = false

    private val fillHealthTimer = Timer()

    private val settingsScreenSlide = ScreenSlide(
        game.getUiCamera(),
        getDefaultCameraPosition(Vector3()),
        getDefaultCameraPosition(Vector3()).add(GameSettingsPanel.SLIDE_TRAJ),
        GameSettingsPanel.SLIDE_DUR,
        true
    )
    private val settingsPanel = GameSettingsPanel(
        game = game,
        onBack = {
            settingsScreenSlide.init()
            showingSettings = false
        },
        isInLevelScreen = true
    )
    private var showingSettings = false
    private val settingsBkgSprite = GameSprite()

    private val fadeout = Fade(FadeType.FADE_OUT, EXIT_DUR)
    private var exiting = false

    private var initialized = false

    override fun init(vararg params: Any) {
        if (initialized) return
        initialized = true

        settingsPanel.init()

        val blackRegion = game.assets.getTextureRegion(
            TextureAsset.COLORS.source,
            ConstKeys.BLACK
        )
        fadeout.setRegion(blackRegion)
        fadeout.setPosition(0f, 0f)
        fadeout.setWidth(ConstVals.VIEW_WIDTH * ConstVals.PPM)
        fadeout.setHeight(ConstVals.VIEW_HEIGHT * ConstVals.PPM)

        settingsBkgSprite.setRegion(blackRegion)
        settingsBkgSprite.setBounds(
            GameSettingsPanel.SLIDE_TRAJ.x,
            GameSettingsPanel.SLIDE_TRAJ.y,
            ConstVals.VIEW_WIDTH * ConstVals.PPM,
            ConstVals.VIEW_HEIGHT * ConstVals.PPM
        )

        val levelPauseScreenAtlas = game.assets.getTextureAtlas(
            TextureAsset.LEVEL_PAUSE_SCREEN_V2.source
        )

        val backgroundRegion = levelPauseScreenAtlas.findRegion(BKG_REG_KEY)
        backgroundSprite.setBounds(
            0f,
            0f,
            ConstVals.VIEW_WIDTH * ConstVals.PPM,
            ConstVals.VIEW_HEIGHT * ConstVals.PPM
        )
        backgroundSprite.setRegion(backgroundRegion)

        buttonRegions.put(
            ConstKeys.EXIT,
            levelPauseScreenAtlas.findRegion("$OPTIONS_PREFIX/${ConstKeys.EXIT}_v2")
        )
        buttonRegions.put(
            "${ConstKeys.EXIT}${SELECTED_SUFFIX}",
            levelPauseScreenAtlas.findRegion("$OPTIONS_PREFIX/${ConstKeys.EXIT}${SELECTED_SUFFIX}_v2")
        )

        buttonRegions.put(
            ConstKeys.SETTINGS,
            levelPauseScreenAtlas.findRegion("${OPTIONS_PREFIX}/gear")
        )
        buttonRegions.put(
            "${ConstKeys.SETTINGS}${SELECTED_SUFFIX}",
            levelPauseScreenAtlas.findRegion("$OPTIONS_PREFIX/gear${SELECTED_SUFFIX}")
        )

        // TODO: the regions are keyed by weapon id, so a shared def with a look per character needs a (character, def) key (item 060h)
        CharacterLoadouts.all.forEach { loadout ->
            loadout.weapons.forEach { weapon ->
                val key = weapon.id
                val region = loadout.lookOf(weapon).pauseRegion

                if (levelPauseScreenAtlas.containsRegion(region)) {
                    buttonRegions.put(key, levelPauseScreenAtlas.findRegion(region))
                    buttonRegions.put(
                        "$key$SELECTED_SUFFIX", levelPauseScreenAtlas.findRegion("$region$SELECTED_SUFFIX")
                    )
                }
            }
        }

        MegaHealthTank.entries.forEach { healthTank ->
            val key = healthTank.name.lowercase()

            if (levelPauseScreenAtlas.containsRegion("$HEALTH_TANKS_PREFIX/$key")) {
                buttonRegions.put(key, levelPauseScreenAtlas.findRegion("$HEALTH_TANKS_PREFIX/$key"))
                buttonRegions.put(
                    "$key$SELECTED_SUFFIX",
                    levelPauseScreenAtlas.findRegion("$HEALTH_TANKS_PREFIX/$key$SELECTED_SUFFIX")
                )
            }
        }

        fontHandles.addAll(
            MegaFontHandle(
                textSupplier = { livesTextCache.get(game.gameState.getLives(PlayerSlot(0))) },
                positionX = LIVES_X * ConstVals.PPM,
                positionY = LIVES_Y * ConstVals.PPM,
                centerX = false,
                centerY = false
            )
        )

        GameLogger.debug(TAG, "init(): buttonRegions=$buttonRegions")
    }

    override fun show() {
        if (!initialized) init()
        super.show()

        settingsScreenSlide.reset()
        showingSettings = false
        settingsPanel.buttons.forEach { buttons.put(it.key, it.value) }

        closing = false
        // slideTimer.reset()

        exiting = false
        fadeout.reset()

        resetFillHealthTimer()

        val builder = TableBuilder<Any>()
        for (i in 0 until FULL_TABLE.rowCount()) {
            val row = Array<Any>()

            val columnCount = FULL_TABLE.columnCount(i)

            for (j in 0 until columnCount) {
                when (val element = FULL_TABLE.get(i, j).element) {
                    is WeaponDef<*> -> {
                        if (state.ownsWeapon(gridLoadout.character, element)) {
                            row.add(element)

                            val button = createWeaponButton(element)
                            // TODO: the button is keyed by weapon id; a shared def needs a (character, def) key (item 060h)
                            buttons.put(element.toString().lowercase(), button)

                            val bitsBarX = WEAPON_BITS_COLUMN_1_X + j * WEAPON_BITS_COLUMN_OFFSET
                            val bitsBarY = WEAPON_BITS_ROWS_1_Y + (WEAPON_ROWS - i - 1) * WEAPON_BITS_ROW_OFFSET
                            val bitsSupplier: () -> Int = when {
                                element.infiniteAmmo -> {
                                    { player.currentHealth }
                                }

                                else -> {
                                    { player.weapons?.ammo(element) ?: 0 }
                                }
                            }
                            val bitsBar = LevelPauseScreenBitsBar(
                                game.assets, bitsBarX * ConstVals.PPM, bitsBarY * ConstVals.PPM, bitsSupplier
                            )
                            bitsBars.add(bitsBar)
                        }
                    }

                    is MegaHealthTank -> {
                        if (state.containsHealthTank(element)) {
                            row.add(element)

                            val button = createHealthTankButton(element)
                            buttons.put(element.toString().lowercase(), button)

                            val bitsBarX = HEALTH_TANK_BITS_COLUMN_1_X + j * HEALTH_TANK_BITS_COLUMN_OFFSET
                            val bitsBarY =
                                HEALTH_TANK_BITS_ROW_1_Y + (WEAPON_ROWS + HEALTH_TANK_ROWS - i) * HEALTH_TANK_BITS_ROW_OFFSET
                            val bitsSupplier: () -> Int = { game.gameState.getHealthTankValue(element) }
                            val bitsBar = LevelPauseScreenBitsBar(
                                game.assets, bitsBarX * ConstVals.PPM, bitsBarY * ConstVals.PPM, bitsSupplier
                            )
                            bitsBars.add(bitsBar)
                        }
                    }

                    ConstKeys.EXIT -> {
                        row.add(ConstKeys.EXIT)

                        val button = object : IMenuButton {

                            override fun onSelect(delta: Float): Boolean {
                                GameLogger.debug(TAG, "exit button: onSelect()")

                                if (game.levelState.isInExtraLevel || game.levelState.isInTestLevel ||
                                    game.gameState.isLevelCompleted(game.levelState.currentLevel!!)
                                ) {
                                    game.audio.playSound(SoundAsset.SELECT_PING_SOUND, false)
                                    game.audio.fadeOutMusic(EXIT_DUR)
                                    exiting = true
                                } else game.audio.playSound(SoundAsset.ERROR_SOUND)

                                return false
                            }

                            override fun onNavigate(direction: Direction, delta: Float): String? {
                                GameLogger.debug(TAG, "exit button: onNavigate(): direction=$direction")
                                navigatePauseScreen(direction)
                                return null
                            }
                        }

                        buttons.put(ConstKeys.EXIT, button)
                    }

                    ConstKeys.SETTINGS -> {
                        row.add(ConstKeys.SETTINGS)

                        val button = object : IMenuButton {

                            override fun onSelect(delta: Float): Boolean {
                                GameLogger.debug(TAG, "settings button: onSelect()")
                                settingsScreenSlide.init()
                                showingSettings = true
                                settingsPanel.reset()
                                return false
                            }

                            override fun onNavigate(direction: Direction, delta: Float): String? {
                                GameLogger.debug(TAG, "settings button: onNavigate(): direction=$direction")
                                navigatePauseScreen(direction)
                                return null
                            }
                        }

                        buttons.put(ConstKeys.SETTINGS, button)
                    }
                }
            }

            if (!row.isEmpty) builder.row(row)
        }

        table = builder.build()

        try {
            node = table.get(0, 0)
        } catch (e: Exception) {
            throw IllegalStateException("Failed to initialize node: builder=$builder, table=$table", e)
        }

        val exitButtonSprite = GameSprite(buttonRegions[ConstKeys.EXIT])
        exitButtonSprite.setBounds(
            0f,
            0f,
            ConstVals.VIEW_WIDTH * ConstVals.PPM,
            ConstVals.VIEW_HEIGHT * ConstVals.PPM
        )
        buttonSprites.put(ConstKeys.EXIT, exitButtonSprite)

        val settingsButtonSprite = GameSprite(buttonRegions[ConstKeys.SETTINGS])
        settingsButtonSprite.setBounds(
            0f,
            0f,
            ConstVals.VIEW_WIDTH * ConstVals.PPM,
            ConstVals.VIEW_HEIGHT * ConstVals.PPM
        )
        buttonSprites.put(ConstKeys.SETTINGS, settingsButtonSprite)

        val loadout = gridLoadout
        loadout.weapons.forEach { weapon ->
            if (!state.ownsWeapon(loadout.character, weapon)) return@forEach

            val key = weapon.id
            try {
                val buttonSprite = GameSprite(buttonRegions[key])
                buttonSprite.setBounds(
                    0f, 0f, ConstVals.VIEW_WIDTH * ConstVals.PPM, ConstVals.VIEW_HEIGHT * ConstVals.PPM
                )
                buttonSprites.put(key, buttonSprite)
            } catch (e: Exception) {
                throw IllegalStateException(
                    "Failed to create button sprite for key=$key. Button regions: ${buttonRegions.map { it.key }}", e
                )
            }
        }

        MegaHealthTank.entries.forEach { healthTank ->
            if (!state.containsHealthTank(healthTank)) return@forEach

            val key = healthTank.toString().lowercase()
            try {
                val buttonSprite = GameSprite(buttonRegions[key])
                buttonSprite.setBounds(
                    0f, 0f, ConstVals.VIEW_WIDTH * ConstVals.PPM, ConstVals.VIEW_HEIGHT * ConstVals.PPM
                )
                buttonSprites.put(key, buttonSprite)
            } catch (e: Exception) {
                throw IllegalStateException("Failed to create button sprite for key=$key", e)
            }
        }

        GameLogger.debug(
            TAG,
            "show(): currentButtonKey=${getCurrentButtonKey()}, " + "node=$node, " + "table=$table, " + "buttons=${
                buttons.keys().toGdxArray()
            }, " + "buttonSprites=${buttonSprites.keys().toGdxArray()}"
        )
    }

    override fun isInteractionAllowed() =
        super.isInteractionAllowed() &&
            // slideTimer.isFinished() &&
            fillHealthTimer.isFinished() &&
            !closing &&
            !exiting

    override fun render(delta: Float) {
        super.render(delta)

        if (exiting) {
            fadeout.update(delta)
            if (fadeout.isJustFinished()) game.runQueue.addLast {
                game.setCurrentScreen(ScreenEnum.SAVE_GAME_SCREEN.name)
            }
            return
        }

        settingsScreenSlide.update(delta)
        if (settingsScreenSlide.justFinished) settingsScreenSlide.reverse()

        if (showingSettings) settingsPanel.update(delta)
        else {
            fillHealthTimer.update(delta)
            if (fillHealthTimer.isJustFinished()) resetFillHealthTimer()

            /*
            if (!slideTimer.isFinished()) {
                slideTimer.update(delta)

                val start: Float
                val target: Float
                if (closing) {
                    start = BACKGROUND_SPRITE_TARGET_POS_Y * ConstVals.PPM
                    target = (BACKGROUND_SPRITE_TARGET_POS_Y - SLIDE_OFFSET_Y) * ConstVals.PPM
                } else {
                    start = (BACKGROUND_SPRITE_TARGET_POS_Y - SLIDE_OFFSET_Y) * ConstVals.PPM
                    target = BACKGROUND_SPRITE_TARGET_POS_Y * ConstVals.PPM
                }

                backgroundSprite.y = UtilMethods.interpolate(start, target, slideTimer.getRatio())

                if (closing && slideTimer.isFinished()) game.runQueue.addLast { game.resume() }
            }
            */

            buttonSprites.forEach { entry ->
                val key = entry.key
                val buttonSprite = entry.value

                val buttonRegion = when {
                    key == getCurrentButtonKey() -> {
                        val selectedKey = "$key$SELECTED_SUFFIX"
                        buttonRegions[selectedKey]
                    }

                    else -> buttonRegions[key]
                }
                buttonSprite.setRegion(buttonRegion)
            }
        }
    }

    override fun draw(drawer: Batch) {
        game.viewports.get(ConstKeys.UI).apply()
        drawer.projectionMatrix = game.getUiCamera().combined

        val drawing = drawer.isDrawing
        if (!drawing) drawer.begin()

        if (showingSettings || !settingsScreenSlide.finished) settingsBkgSprite.draw(drawer)
        settingsPanel.draw(drawer)

        backgroundSprite.draw(drawer)

        // if (slideTimer.isFinished() && !closing) {
        buttonSprites.values().forEach { it.draw(drawer) }
        fontHandles.forEach { it.draw(drawer) }
        bitsBars.forEach { it.draw(drawer) }
        // }

        if (exiting) fadeout.draw(drawer)
        if (!drawing) drawer.end()
    }

    override fun getCurrentButtonKey() = when {
        showingSettings -> settingsPanel.currentKey
        else -> node.element.toString().lowercase()
    }

    override fun setCurrentButtonKey(key: String?) =
        GameLogger.debug(TAG, "setCurrentButtonKey(): ignore setting button key: $key")

    override fun onAnySelection() {
        GameLogger.debug(TAG, "onAnySelection()")
        if (showingSettings) {
            undoSelection()
            return
        }
        if (!exiting && settingsScreenSlide.finished) {
            // closing = true
            // slideTimer.reset()
            game.runQueue.addLast { game.resume() }
        }
    }

    override fun getNavigationDirection() = if (settingsScreenSlide.finished) super.getNavigationDirection() else null

    override fun selectionRequested() = settingsScreenSlide.finished && super.selectionRequested()

    override fun backRequested() = settingsScreenSlide.finished && super.backRequested()

    override fun onBack(delta: Float) {
        selectionMade = if (showingSettings) buttons[GameSettingsPanel.BACK_KEY].onSelect(delta) else true
        if (selectionMade) onAnySelection()
    }

    override fun reset() {
        GameLogger.debug(TAG, "reset()")
        super.reset()
        buttons.clear()
        buttonSprites.clear()
        bitsBars.clear()
    }

    private fun resetFillHealthTimer() = fillHealthTimer.clearRunnables().resetDuration(0f).setToEnd(false)

    private fun createWeaponButton(weapon: WeaponDef<*>) = object : IMenuButton {

        override fun onSelect(delta: Float): Boolean {
            GameLogger.debug(TAG, "createWeaponButton(): onSelect(): weapon=$weapon")
            player.weapons?.select(weapon)
            return true
        }

        override fun onNavigate(direction: Direction, delta: Float): String? {
            GameLogger.debug(TAG, "createWeaponButton(): onNavigate(): weapon=$weapon, direction=$direction")
            navigatePauseScreen(direction)
            return null
        }
    }

    private fun createHealthTankButton(healthTank: MegaHealthTank) = object : IMenuButton {

        override fun onSelect(delta: Float): Boolean {
            GameLogger.debug(TAG, "createHealthTankButton(): onSelect(): healthTank=$healthTank")

            if (player.currentHealth >= player.maxHealth || state.getHealthTankValue(healthTank) <= 0) {
                audioMan.playSound(SoundAsset.ERROR_SOUND, false)
                return false
            }

            val healthToUse = min(
                player.maxHealth - player.currentHealth, state.getHealthTankValue(healthTank)
            )

            val duration = healthToUse * ConstVals.DUR_PER_BIT
            fillHealthTimer.resetDuration(duration)

            for (i in 0 until healthToUse) {
                val time = ConstFuncs.fillBitTime(i)

                fillHealthTimer.addRunnable(TimeMarkedRunnable(time) {
                    player.translateHealth(1)
                    state.removeHealthFromHealthTank(healthTank, 1)
                    game.audio.playSound(SoundAsset.ENERGY_FILL_SOUND, false)
                })
            }

            return false
        }

        override fun onNavigate(direction: Direction, delta: Float): String? {
            GameLogger.debug(
                TAG, "createHealthTankButton(): onNavigate(): healthTank=$healthTank, direction=$direction"
            )
            navigatePauseScreen(direction)
            return null
        }
    }

    private fun navigatePauseScreen(direction: Direction) {
        val oldNode = node
        try {
            node = when (direction) {
                Direction.UP, Direction.DOWN -> {
                    var nextNode = if (direction == Direction.UP) node.nextRow() else node.previousRow()

                    // If moving up or down from the EXIT button causes the EXIT button to continue to be hovered,
                    // then force the hover to the MEGA_BUSTER weapon.
                    if (oldNode.element == ConstKeys.EXIT && nextNode.element == ConstKeys.EXIT) {
                        val (row, column) = table.findPositionOf(MegamanWeapons.MEGA_BUSTER) ?: IntPair(0, 0)
                        nextNode = table.get(row, column)
                    }

                    // Moving from a weapon to the exit button should be intercepted and changed if there are any
                    // health tanks. In this case, find the first available health tank and move the selection there.
                    if (oldNode.element is WeaponDef<*> &&
                        nextNode.element == ConstKeys.EXIT &&
                        state.hasAnyHealthTanks()
                    ) {
                        val iteration = when (direction) {
                            Direction.UP -> IntProgression.fromClosedRange(HEALTH_TANKS.size - 1, 0, -1)
                            else -> IntProgression.fromClosedRange(0, HEALTH_TANKS.size - 1, 1)
                        }

                        for (index in iteration) {
                            val healthTank = HEALTH_TANKS[index]

                            if (state.containsHealthTank(healthTank)) {
                                val position = table.findPositionOf(healthTank)

                                if (position != null) {
                                    val (row, column) = position
                                    nextNode = table.get(row, column)
                                    break
                                }
                            }
                        }
                    }

                    nextNode
                }

                Direction.LEFT -> node.previousColumn()
                Direction.RIGHT -> node.nextColumn()
            }
        } catch (e: Exception) {
            throw IllegalStateException(
                "Failed to navigate to next node: direction=$direction, currentNode=$node, $table=$table", e
            )
        }
        GameLogger.debug(TAG, "navigate(): direction=$direction, oldNode=$oldNode, node=$node")
    }
}

private class LevelPauseScreenBitsBar(
    private val assMan: AssetManager, private val x: Float, private val y: Float, private val countSupplier: () -> Int
) : Initializable, IDrawable<Batch> {

    private val bitSprites = Array<GameSprite>()
    private var initialized = false

    override fun init(vararg params: Any) {
        if (initialized) return
        initialized = true

        for (i in 0 until MegamanValues.MAX_WEAPON_AMMO) {
            val bit = GameSprite(
                assMan.getTextureRegion(
                    TextureAsset.BITS.source, "${ConstKeys.STANDARD}_${ConstKeys.ROTATED}"
                )
            )

            bit.setSize(ConstVals.STAT_BIT_HEIGHT * ConstVals.PPM, ConstVals.STAT_BIT_WIDTH * ConstVals.PPM)
            bit.setPosition(x + i * ConstVals.STAT_BIT_HEIGHT * ConstVals.PPM, y)

            bitSprites.add(bit)
        }
    }

    override fun draw(drawer: Batch) {
        if (!initialized) init()

        val bitCount = countSupplier()
        for (i in 0 until bitCount) bitSprites.get(i).draw(drawer)
    }
}

