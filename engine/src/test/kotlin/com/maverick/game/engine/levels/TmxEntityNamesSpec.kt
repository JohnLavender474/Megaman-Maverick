package com.megaman.maverick.game.levels

import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.assets.GameAssets
import com.megaman.maverick.game.assets.TEXTURE_ASSET_PREFIX
import com.megaman.maverick.game.entities.EntityClassResolver
import com.megaman.maverick.game.entities.EntityKey
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.screens.levels.tiled.layers.MegaMapLayerBuilders
import com.megaman.maverick.game.titles.IGameTitle
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class TmxProperty(val type: String?, val value: String)

class TmxMapObject(
    val id: Int,
    val name: String?,
    val layerName: String,
    val isRectangle: Boolean,
    val properties: Map<String, TmxProperty>
) {
    fun objectRef(key: String): Int? {
        val property = properties[key] ?: return null
        if (property.type != "object") return null
        return property.value.toInt()
    }

    override fun toString() = "object id=$id name=$name in layer $layerName"
}

class TmxEntityName(val entityType: EntityType, val name: String, val source: String)

class TmxMap(val file: File) {

    val layers: List<Pair<String, List<TmxMapObject>>>
    val objectsById: Map<Int, TmxMapObject>

    init {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val root = document.documentElement
        val parsedLayers = ArrayList<Pair<String, List<TmxMapObject>>>()
        val byId = HashMap<Int, TmxMapObject>()
        root.childElements("objectgroup").forEach { group ->
            val layerName = group.getAttribute("name")
            val objects = group.childElements("object").map { element -> parseObject(element, layerName) }
            objects.forEach { byId[it.id] = it }
            if (group.getAttribute("visible") != "0") parsedLayers.add(layerName to objects)
        }
        layers = parsedLayers
        objectsById = byId
    }

    private fun parseObject(element: Element, layerName: String): TmxMapObject {
        val properties = HashMap<String, TmxProperty>()
        element.childElements("properties").flatMap { it.childElements("property") }.forEach { property ->
            val value = if (property.hasAttribute("value")) property.getAttribute("value") else property.textContent
            val type = if (property.hasAttribute("type")) property.getAttribute("type") else null
            properties[property.getAttribute("name")] = TmxProperty(type, value)
        }
        val isRectangle = !element.hasAttribute("gid") &&
            NON_RECTANGLE_SHAPES.none { element.childElements(it).isNotEmpty() }
        return TmxMapObject(
            id = element.getAttribute("id").toInt(),
            name = if (element.hasAttribute("name")) element.getAttribute("name") else null,
            layerName = layerName,
            isRectangle = isRectangle,
            properties = properties
        )
    }

    private companion object {
        val NON_RECTANGLE_SHAPES = listOf("ellipse", "polygon", "polyline", "point", "text")

        fun Element.childElements(tag: String): List<Element> {
            val children = ArrayList<Element>()
            val nodes = childNodes
            for (index in 0 until nodes.length) {
                val node = nodes.item(index)
                if (node is Element && node.tagName == tag) children.add(node)
            }
            return children
        }
    }
}

fun interface TmxPropertyNameRule {
    fun namesIn(owner: TmxMapObject, map: TmxMap, problems: MutableList<String>): List<TmxEntityName>
}

private fun bossNames(map: TmxMap, problems: MutableList<String>): List<TmxEntityName> {
    val rooms = map.layers.filter { (layerName, _) -> layerName == ConstKeys.GAME_ROOMS }.flatMap { it.second }
    return rooms.filter { it.properties[ConstKeys.EVENT]?.value == ConstKeys.BOSS }.mapNotNull { room ->
        val refId = room.objectRef(ConstKeys.OBJECT)
        val boss = if (refId == null) null else map.objectsById[refId]
        if (boss?.name == null) {
            problems.add("$room: boss room with no boss object (property ${ConstKeys.OBJECT})")
            return@mapNotNull null
        }
        TmxEntityName(EntityType.BOSS, boss.name, "$room, property ${ConstKeys.OBJECT}")
    }
}

private fun layerNames(map: TmxMap, problems: MutableList<String>): List<Pair<TmxMapObject, TmxEntityName>> {
    val names = ArrayList<Pair<TmxMapObject, TmxEntityName>>()
    map.layers.forEach { (layerName, objects) ->
        val entityType = MegaMapLayerBuilders.getEntityTypeOfLayer(layerName) ?: return@forEach
        objects.forEach objects@{ mapObject ->
            if (entityType == EntityType.SENSOR && !mapObject.isRectangle) return@objects
            val name = mapObject.name ?: if (entityType == EntityType.BLOCK) Block.TAG else null
            if (name == null) {
                problems.add("$mapObject: no name")
                return@objects
            }
            names.add(mapObject to TmxEntityName(entityType, name, mapObject.toString()))
        }
    }
    return names
}

private fun assetNameProblems(map: TmxMap, level: LevelDefinition, gameAssets: GameAssets): List<String> {
    val problems = ArrayList<String>()
    fun check(source: String, lookUp: () -> Unit) {
        runCatching(lookUp).exceptionOrNull()?.let { problems.add("$source: ${it.message}") }
    }
    level.mugshotAtlas?.let { atlas -> check("level ${level.name}, mugshotAtlas") { gameAssets.texture(atlas) } }
    map.layers.flatMap { it.second }.forEach { mapObject ->
        mapObject.properties.forEach { (key, property) ->
            if (property.type != null) return@forEach
            val source = "$mapObject, property $key"
            when (key) {
                ConstKeys.MUSIC -> check(source) { gameAssets.music(property.value) }
                ConstKeys.SOUND -> check(source) { gameAssets.sound(property.value) }
                ConstKeys.ATLAS -> if (gameAssets.textures.none { it.source == TEXTURE_ASSET_PREFIX + property.value })
                    problems.add("$source: no texture asset of the shared list or the title's list has the file ${property.value}")
            }
        }
    }
    return problems
}

fun knownUnresolvedTmxObjects(resource: String): Set<String> {
    val file = requireNotNull(TmxMap::class.java.getResource(resource)) { resource }
    return file.readText().lines().map { it.substringBefore('#').trim() }.filter { it.isNotEmpty() }.toSet()
}

fun tmxEntityNamesSpec(
    title: IGameTitle,
    tmxDir: File,
    propertyRules: Map<EntityKey<out MegaGameEntity>, TmxPropertyNameRule> = emptyMap(),
    knownUnresolved: Set<String> = emptySet()
): DescribeSpec.() -> Unit = {

    val resolver = EntityClassResolver(title.entityPackageRoots, title.itemDefs)
    val gameAssets = GameAssets(title.assets)

    fun resolveProblem(entityName: TmxEntityName): Pair<EntityKey<out MegaGameEntity>?, String?> = try {
        resolver.resolveKey(entityName.entityType, entityName.name) to null
    } catch (e: Exception) {
        null to "${entityName.source}: ${entityName.entityType} ${entityName.name} does not resolve (${e.message})"
    }

    describe("the object names of each live TMX map of ${title::class.simpleName}") {
        val levels = title.levels.values().toList()

        it("have known unresolved objects only in live maps") {
            val liveMaps = levels.map { it.tmxMapSource }.toSet()
            knownUnresolved.filter { it.substringBefore(':') !in liveMaps }.shouldBeEmpty()
        }

        levels.forEach { level ->
            it("${level.name} (${level.tmxMapSource}) resolve to entity classes and item defs") {
                val map = TmxMap(File(tmxDir, level.tmxMapSource))
                val problems = ArrayList<String>()
                val knownOfMap = knownUnresolved.filter { it.substringBefore(':') == level.tmxMapSource }.toMutableSet()
                layerNames(map, problems).forEach { (mapObject, entityName) ->
                    val (key, problem) = resolveProblem(entityName)
                    if (problem != null && !knownOfMap.remove("${level.tmxMapSource}:${mapObject.id}"))
                        problems.add(problem)
                    val rule = propertyRules[key] ?: return@forEach
                    rule.namesIn(mapObject, map, problems).forEach { resolveProblem(it).second?.let(problems::add) }
                }
                bossNames(map, problems).forEach { resolveProblem(it).second?.let(problems::add) }
                knownOfMap.forEach { problems.add("$it is on the known-unresolved list but resolves: remove the line") }
                withClue("Unresolved names in ${map.file.path}:\n${problems.joinToString("\n")}") { problems.size shouldBe 0 }
            }

            it("${level.name} (${level.tmxMapSource}) names only assets of the shared list and the title's list") {
                val problems = assetNameProblems(TmxMap(File(tmxDir, level.tmxMapSource)), level, gameAssets)
                withClue("Unknown asset names:\n${problems.joinToString("\n")}") { problems.shouldBeEmpty() }
            }
        }
    }
}
