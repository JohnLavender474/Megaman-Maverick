package com.megaman.maverick.game.levels

import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.EntityClassResolver
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.items.HeartTank
import com.megaman.maverick.game.screens.levels.tiled.layers.MegaMapLayerBuilders
import com.megaman.maverick.game.titles.IGameTitle
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.reflect.KClass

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

val HEART_TANK_SPAWN_RULE = TmxPropertyNameRule { owner, map, problems ->
    val names = ArrayList<TmxEntityName>()
    owner.properties.keys.filter { it.contains(ConstKeys.SPAWN) }.forEach { key ->
        val refId = owner.objectRef(key) ?: return@forEach
        val ref = map.objectsById[refId]
        val typeName = ref?.properties?.get(ConstKeys.ENTITY_TYPE)?.value
        if (ref?.name == null || typeName == null) {
            problems.add("$owner: $key refers to object id=$refId, which is missing or has no name or ${ConstKeys.ENTITY_TYPE}")
            return@forEach
        }
        names.add(TmxEntityName(EntityType.valueOf(typeName.uppercase()), ref.name, "$owner, property $key"))
    }
    names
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

fun knownUnresolvedTmxObjects(resource: String): Set<String> {
    val file = requireNotNull(TmxMap::class.java.getResource(resource)) { resource }
    return file.readText().lines().map { it.substringBefore('#').trim() }.filter { it.isNotEmpty() }.toSet()
}

fun tmxEntityNamesSpec(
    title: IGameTitle,
    tmxDir: File,
    propertyRules: Map<KClass<out MegaGameEntity>, TmxPropertyNameRule> = emptyMap(),
    knownUnresolved: Set<String> = emptySet()
): DescribeSpec.() -> Unit = {

    val rules = mapOf(HeartTank::class to HEART_TANK_SPAWN_RULE) + propertyRules
    val resolver = EntityClassResolver(title.entityPackageRoots)

    fun resolveProblem(entityName: TmxEntityName): Pair<KClass<out MegaGameEntity>?, String?> = try {
        resolver.resolve(entityName.entityType, entityName.name) to null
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
            it("${level.name} (${level.tmxMapSource}) resolve to entity classes") {
                val map = TmxMap(File(tmxDir, level.tmxMapSource))
                val problems = ArrayList<String>()
                val knownOfMap = knownUnresolved.filter { it.substringBefore(':') == level.tmxMapSource }.toMutableSet()
                layerNames(map, problems).forEach { (mapObject, entityName) ->
                    val (clazz, problem) = resolveProblem(entityName)
                    if (problem != null && !knownOfMap.remove("${level.tmxMapSource}:${mapObject.id}"))
                        problems.add(problem)
                    val rule = rules[clazz] ?: return@forEach
                    rule.namesIn(mapObject, map, problems).forEach { resolveProblem(it).second?.let(problems::add) }
                }
                bossNames(map, problems).forEach { resolveProblem(it).second?.let(problems::add) }
                knownOfMap.forEach { problems.add("$it is on the known-unresolved list but resolves: remove the line") }
                withClue("Unresolved names in ${map.file.path}:\n${problems.joinToString("\n")}") { problems.size shouldBe 0 }
            }
        }
    }
}
