package com.megaman.maverick.game

import com.megaman.maverick.game.difficulty.DifficultyMode
import com.megaman.maverick.game.state.MegaHealthTank
import com.megaman.maverick.game.state.MegaHeartTank
import com.badlogic.gdx.utils.Array as GdxArray
import com.badlogic.gdx.utils.ObjectSet
import com.megaman.maverick.game.weapons.WeaponDef
import com.megaman.maverick.game.levels.LevelDefinition
import com.megaman.maverick.game.players.IPlayerCharacter
import com.megaman.maverick.game.titles.IGameTitle
import com.megaman.maverick.game.players.bots.BotKind
import com.megaman.maverick.game.screens.CoreScreenKeys
import com.megaman.maverick.game.state.GameMode
import com.megaman.maverick.game.state.SessionRules
import com.megaman.maverick.game.state.ViewEdgeRule
import com.megaman.maverick.game.state.ViewEdgeRules

sealed interface LaunchStart {

    data object Default : LaunchStart

    data class OpenScreen(val screen: String, val stagedLevel: LevelDefinition?) : LaunchStart

    data class StartLevel(val level: LevelDefinition) : LaunchStart
}

data class ResolvedLaunch(
    val start: LaunchStart,
    val room: String?,
    val logTags: Set<String>,
    val logAllTags: Boolean,
    val autoPerf: Boolean,
    val weapons: ObjectSet<WeaponDef<*>>,
    val heartTanks: Set<MegaHeartTank>,
    val healthTanks: Set<MegaHealthTank>,
    val players: Int = 1,
    val mode: GameMode = GameMode.SINGLE,
    val rules: SessionRules = mode.rules,
    val saveFile: String? = null,
    val difficulty: DifficultyMode? = null,
    val randSeed: Long? = null,
    val bot: BotKind? = null
) {

    val slots: Int
        get() = players + if (bot != null) 1 else 0

    val savesAllowed: Boolean
        get() = heartTanks.isEmpty() && healthTanks.isEmpty() && difficulty == null
}

class LaunchResult(val resolved: ResolvedLaunch?, val errors: List<String>) {

    val isValid: Boolean
        get() = errors.isEmpty()
}

private const val LOG_ALL_TAGS = "all"

private const val ALL_ENTRIES = "all"

const val MAX_PLAYERS = 2

fun resolveLaunchOptions(options: LaunchOptions, title: IGameTitle): LaunchResult {
    val errors = ArrayList<String>()

    val screenKeys = CoreScreenKeys.all.toMutableList()
    title.screenFactories.keys().forEach { screenKeys.add(it) }
    val screen = options.screen?.takeIf { it.isNotBlank() }
        ?.let { parseNameOption("--screen", it, screenKeys, errors) }
    val level = options.level?.takeIf { it.isNotBlank() }
        ?.let { parseNameOption("--level", it, title.levels.keys().toList(), errors) }
        ?.let { title.levels[it] }

    val levelGiven = !options.level.isNullOrBlank()
    val room = options.room?.trim()?.takeIf { it.isNotEmpty() }
    if (room != null && !levelGiven) errors.add("--room '$room' needs --level.")
    val screenNeedsALevel = screen != null &&
        (screen == CoreScreenKeys.LEVEL_SCREEN || title.launchScreensThatNeedALevel.contains(screen))
    if (screenNeedsALevel && !levelGiven) errors.add("--screen $screen needs --level.")

    val weapons = parseWeaponListOption(options.weapons, title.playerCharacters, errors)
    val heartTanks = parseEnumListOption<MegaHeartTank>("--heartTanks", options.heartTanks, errors)
    val healthTanks = parseEnumListOption<MegaHealthTank>("--healthTanks", options.healthTanks, errors)
    val players = parsePlayers(options.players, errors)
    val bot = parseBot(options.bot, players, errors)
    val slots = players?.let { it + if (bot != null) 1 else 0 }
    val mode = parseMode(options.mode, slots, errors)
    if (bot != null && mode == GameMode.PVP) errors.add("--bot plays only in coop; remove --mode pvp.")
    val viewEdgeDefaults = if (bot != null) BOT_VIEW_EDGES else mode.rules.viewEdges
    val viewEdges = parseViewEdges(options.viewEdges, slots, viewEdgeDefaults, errors)
    val saveFile = parseSaveFile(options.saveFile, errors)
    val difficulty = options.difficulty?.takeIf { it.isNotBlank() }
        ?.let { parseEnumOption<DifficultyMode>("--difficulty", it, errors) }
    val randSeed = parseRandSeed(options.randSeed, errors)
    if (slots != null && slots > 1) {
        val remove = if (bot != null) "--bot" else "--players"
        val coopCharacter = title.coopCharacter
        if (coopCharacter == null) errors.add("This game plays only with 1 player; remove $remove.")
        else if (level != null && coopCharacter !in level.characters)
            errors.add("--level $level plays only with 1 player (${level.characters.joinToString()}); remove $remove.")
    }

    if (errors.isNotEmpty()) return LaunchResult(null, errors)

    val start = when {
        screen == null && level == null -> LaunchStart.Default
        screen == null || screen == CoreScreenKeys.LEVEL_SCREEN -> LaunchStart.StartLevel(level!!)
        else -> LaunchStart.OpenScreen(screen, level)
    }

    val tags = options.logTags?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()
    val logAllTags = tags.any { it.equals(LOG_ALL_TAGS, ignoreCase = true) }
    val logTags = tags.filterNot { it.equals(LOG_ALL_TAGS, ignoreCase = true) }.toSet()

    return LaunchResult(
        ResolvedLaunch(
            start, room, logTags, logAllTags, options.autoPerf, weapons, heartTanks, healthTanks, players!!, mode,
            mode.rules.copy(viewEdges = viewEdges), saveFile, difficulty, randSeed, bot
        ),
        errors
    )
}

private val BOT_VIEW_EDGES = GameMode.COOP.rules.viewEdges.copy(left = ViewEdgeRule.WARP, right = ViewEdgeRule.WARP)

private fun parseBot(value: String?, players: Int?, errors: MutableList<String>): BotKind? {
    val text = value?.trim()
    if (text.isNullOrEmpty()) return null

    val bot = parseEnumOption<BotKind>("--bot", text, errors) ?: return null
    if (players != null && players > 1)
        errors.add("--bot puts the bot in slot 1, so it needs 1 player; remove --players $players.")
    return bot
}

private fun parseMode(value: String?, slots: Int?, errors: MutableList<String>): GameMode {
    val text = value?.trim()
    if (text.isNullOrEmpty()) return if (slots != null && slots > 1) GameMode.COOP else GameMode.SINGLE

    val mode = parseEnumOption("--mode", text, errors, arrayOf(GameMode.COOP, GameMode.PVP)) ?: return GameMode.SINGLE
    if (slots == 1) errors.add("--mode $text needs --players 2 or --bot.")
    return mode
}

private val VIEW_EDGE_KEYS = listOf("left", "right", "top", "bottom", "delay", "damage", "cap")

private fun parseViewEdges(
    value: String?,
    slots: Int?,
    defaults: ViewEdgeRules,
    errors: MutableList<String>
): ViewEdgeRules {
    val text = value?.trim()
    if (text.isNullOrEmpty()) return defaults
    if (slots == 1) errors.add("--viewEdges needs --players 2 or --bot.")

    var rules = defaults
    for (entry in text.split(",").map { it.trim() }.filter { it.isNotEmpty() }) {
        val parts = entry.split("=").map { it.trim() }
        val key = parts[0].lowercase()
        if (parts.size != 2 || parts[1].isEmpty() || key !in VIEW_EDGE_KEYS) {
            errors.add("Invalid --viewEdges entry '$entry'. Use key=value with a key from ${VIEW_EDGE_KEYS.joinToString(", ")}")
            continue
        }
        val raw = parts[1]
        when (key) {
            "delay", "damage", "cap" -> {
                val number = raw.toFloatOrNull()?.takeIf { it >= 0f && (key != "damage" || it % 1f == 0f) }
                if (number == null) errors.add("Invalid --viewEdges $key '$raw'. Use a number of 0 or more")
                else rules = when (key) {
                    "delay" -> rules.copy(delay = number)
                    "cap" -> rules.copy(warpCap = number)
                    else -> rules.copy(damage = number.toInt())
                }
            }

            else -> {
                val rule = parseEnumOption<ViewEdgeRule>("--viewEdges $key", raw, errors) ?: continue
                rules = when (key) {
                    "left" -> rules.copy(left = rule)
                    "right" -> rules.copy(right = rule)
                    "top" -> rules.copy(top = rule)
                    else -> rules.copy(bottom = rule)
                }
            }
        }
    }
    return rules
}

private fun parseSaveFile(value: String?, errors: MutableList<String>): String? {
    if (value == null) return null
    val name = value.trim()
    if (name.isEmpty()) errors.add("--saveFile needs a name, for example --saveFile test-save.")
    return name
}

private fun parseRandSeed(value: String?, errors: MutableList<String>): Long? {
    val text = value?.trim()
    if (text.isNullOrEmpty()) return null

    val randSeed = text.toLongOrNull()
    if (randSeed == null) errors.add("Invalid --randSeed '$text'. Use a whole number, for example --randSeed 12345.")
    return randSeed
}

private fun parsePlayers(value: String?, errors: MutableList<String>): Int? {
    val text = value?.trim()
    if (text.isNullOrEmpty()) return 1

    val players = text.toIntOrNull()
    if (players == null || players !in 1..MAX_PLAYERS) {
        errors.add("Invalid --players '$value'. Allowed: 1 to $MAX_PLAYERS")
        return null
    }
    return players
}

private inline fun <reified E : Enum<E>> parseEnumListOption(
    optionName: String,
    value: String?,
    errors: MutableList<String>
): Set<E> {
    val names = value?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()
    val named = names.filterNot { it.equals(ALL_ENTRIES, ignoreCase = true) }
        .mapNotNull { parseEnumOption<E>(optionName, it, errors) }
    return if (names.any { it.equals(ALL_ENTRIES, ignoreCase = true) }) enumValues<E>().toSet() else named.toSet()
}

private fun parseWeaponListOption(
    value: String?,
    characters: GdxArray<IPlayerCharacter>,
    errors: MutableList<String>
): ObjectSet<WeaponDef<*>> {
    val names = value?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()
    val weapons = ObjectSet<WeaponDef<*>>()
    names.filterNot { it.equals(ALL_ENTRIES, ignoreCase = true) }.forEach { name ->
        val weapon = weaponById(characters, name)
        if (weapon == null) {
            val allowed = (0 until characters.size).flatMap { i -> characters[i].loadout.weapons.map { it.id.uppercase() } }
            val suggestion = nearestName(name, allowed)?.let { " Did you mean $it?" } ?: ""
            errors.add("Invalid --weapons '$name'.$suggestion Allowed: ${allowed.joinToString(", ")}")
        } else weapons.add(weapon)
    }
    if (names.any { it.equals(ALL_ENTRIES, ignoreCase = true) })
        for (i in 0 until characters.size) characters[i].loadout.weapons.forEach { weapons.add(it) }
    return weapons
}

private fun weaponById(characters: GdxArray<IPlayerCharacter>, id: String): WeaponDef<*>? {
    for (i in 0 until characters.size) {
        characters[i].loadout.weapons.forEach { weapon -> if (weapon.id.equals(id, ignoreCase = true)) return weapon }
    }
    return null
}

fun parseNameOption(optionName: String, value: String, names: List<String>, errors: MutableList<String>): String? {
    names.firstOrNull { it.equals(value.trim(), ignoreCase = true) }?.let { return it }

    val suggestion = nearestName(value, names)?.let { " Did you mean $it?" } ?: ""
    errors.add("Invalid $optionName '$value'.$suggestion Allowed: ${names.joinToString(", ")}")
    return null
}

inline fun <reified E : Enum<E>> parseEnumOption(
    optionName: String,
    value: String,
    errors: MutableList<String>,
    entries: Array<E> = enumValues<E>()
): E? {
    entries.firstOrNull { it.name.equals(value.trim(), ignoreCase = true) }?.let { return it }

    val names = entries.map { it.name }
    val suggestion = nearestName(value, names)?.let { " Did you mean $it?" } ?: ""
    errors.add("Invalid $optionName '$value'.$suggestion Allowed: ${names.joinToString(", ")}")
    return null
}

fun nearestName(value: String, names: List<String>): String? {
    fun normalize(text: String) = text.uppercase().filter { it.isLetterOrDigit() }

    val wanted = normalize(value)
    if (wanted.isEmpty()) return null

    names.filter { normalize(it).contains(wanted) }.minByOrNull { it.length }?.let { return it }

    return names
        .map { it to editDistance(wanted, normalize(it)) }
        .filter { (name, distance) -> distance <= maxOf(2, normalize(name).length / 3) }
        .minByOrNull { (_, distance) -> distance }
        ?.first
}

private fun editDistance(a: String, b: String): Int {
    var previous = IntArray(b.length + 1) { it }
    for (i in 1..a.length) {
        val current = IntArray(b.length + 1)
        current[0] = i
        for (j in 1..b.length) {
            val cost = if (a[i - 1] == b[j - 1]) 0 else 1
            current[j] = minOf(current[j - 1] + 1, previous[j] + 1, previous[j - 1] + cost)
        }
        previous = current
    }
    return previous[b.length]
}
