# Items

An item is a pickup: a body that falls, a sprite, and an effect on the player who touches it. All items share one
class, `Item`, and differ only in data: each item kind is an `ItemDef` that a game supplies. So two games can give the
same kind of item their own art, values and effect, and a new item needs no class.

The research and the decisions are in ticket #462 (item `194e`, part of item `194`, #449).

## Status

`Item`, `ItemDef` and the shared contact effects (`ItemContacts`) are in `engine` (moved from `core` with item
`194d`). The defs are in the games: `MaverickItems` (`maverick-core`) and `LostMemoriesItems` (`lost-memories-core`).
The `engine` tests use `TestItems`.

## The parts

```mermaid
flowchart TD
    Title["IGameTitle.itemDefs"] --> Def["ItemDef<br/>name, forms, look, gravity, flags,<br/>canSpawn, onPlayerContact"]
    Def -- "is an EntityKey" --> Factory["MegaEntityFactory<br/>one pool per def"]
    Factory -- "def.create(services)" --> Item["Item(services, def)"]
    Resolver["EntityClassResolver.resolveKey"] -- "items layer name" --> Def
    Drops["addEnemyItemDrops"] --> Def
    Rule["PlayerItemRule"] -- "contactWithPlayer" --> Item
    Item -- "def.onPlayerContact" --> Effect["an event, a life, a coin"]
```

- An `ItemDef` is an `EntityKey<Item>`. `MegaEntityFactory.fetch(def)` takes an `Item` from the pool of that def, and
  the destroy returns it to the same pool. An `Item` gets its def in its constructor and never changes it, so `init()`
  builds the sprite, the animations and the fixtures of that def once.
- `ItemForm` is one size of an item: its region, its animation and its body size. A def with a `small` form reads the
  `large` spawn prop to choose one; a def without one ignores it. Each `Item` instance looks up the regions of its def
  once, in `init()`, and keeps them; there is no shared region cache, because a pool holds instances of one def only.
- The flags and small types of the def (`ItemGravity`, `ItemCullTimer`, `ItemLight`, `ItemAnchor`, `sinksInSand`,
  `passesThrough`, `followsWorldGravity`, `cullsOutOfCamera`) each select one of the behaviors that `Item` holds.
- `canSpawn` and `onPlayerContact` are the two callbacks. `canSpawn` runs before `onSpawn` (also for
  `LevelOverride.canSpawn`, which can read `item.def`). `onPlayerContact` runs after the item destroys itself.
- Each item has one tag, the def `name`, so `MegaGameEntities.getOfTag("HealthBulb")` finds the health bulbs.

## Maps

A TMX object in the `items` layer names a def, not a class: `name="HealthBulb"` is the def whose `name` is
`HealthBulb` in the title's `itemDefs`. No other layer can name an item. `TmxEntityNamesSpec` checks the names of every
live map against the defs.

## How to change

- A new item kind: add an `ItemDef` to the game's item object and to its `itemDefs`. Add its tag line
  `items.Item/<name>: <name>` to the module's `entity-tags.txt`. The constructor and entity-init smoke specs then cover
  it through the module's `EntityClassScan.itemDefs`.
- A new behavior: add a def field only when a def uses it, and keep the default the behavior of the other items.
- A check of the kind in code compares the def (`item.def === MaverickItems.LIFE`), not the class.

## Rules

- No item class: every item is an `Item` with a def (`EntityConstructorsTest` fails on an entity class in an `items`
  package).
- A def's `name` is unique in its title (`EntityClassResolver` throws on two defs of one name).
- `onSpawn` only sets values from the def and the spawn props; it makes no objects (`docs/CODE_STYLE.md`,
  "A pooled entity makes its objects once").
