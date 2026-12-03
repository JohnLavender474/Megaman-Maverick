# Weapons

A weapon is one `WeaponDef` object. The def holds the rules of the weapon: its id, its cooldown and cost, its fire
function, and the hooks that change the moves of the player who holds it. Each character has a loadout: its weapons in
select order, the look of each weapon for that character, and the weapon that each level gives it. Code that needs a
fact about a weapon reads a field of the def or of the look. It does not compare the weapon with a list of weapons,
and it does not check the class of the player.

The research and the decisions are in ticket #64 (item `024`).

## Status

- Only Megaman has weapons. His defs and his loadout are Maverick content, in `maverick-core`
  (`entities/megaman/weapons/MegamanWeapons.kt`, `MegamanLoadout.kt`). X and Proto Man have empty loadouts.
- The loadout gives the weapon rows of the pause screen (`pauseGridRows`); a character with no weapons shows no
  weapon icons.

## Parts

```mermaid
flowchart LR
  Character["IPlayerCharacter<br/>one per character, listed by the title"] -->|holds| Loadout["CharacterLoadout&lt;O&gt;<br/>weapons in select order, rewards, pause grid rows"]
  Loadout -->|lists| Def["WeaponDef&lt;in O&gt;<br/>id, rules, hooks, fire"]
  Loadout -->|one per def| Look["WeaponLook&lt;in O&gt;<br/>atlas, keys, HUD and screen regions"]
  Def -->|newState, once per player| State["WeaponState<br/>ammo, cooldown, spawned"]
  Player["player with PlayerWeaponsComponent"] -->|current weapon, select, ammo| Loadout
  Screens["HUD, pause, get-weapon, beam-out"] -->|player.weapons| Player
  Owned["GameState.ownsWeapon"] -->|completed levels + given weapons| Loadout
```

- `WeaponDef` is shared and pure: it holds no state that changes during play. All play state is in the
  `WeaponState` that the player's handler makes with `newState`. A state subclass can override `canFire` and `update`.
- The owner type `O` is the player class that a def can fire for. A def typed with one player class (for example
  `WeaponDef<SomePlayer>`) reads members of that class. A def typed `WeaponDef<MegaPlayer>` reads only shared members,
  so it is a shared def: it fits the loadout of any character, and the compiler checks that it is portable.
- `WeaponLook` is the art of a weapon for one character. Two characters that share a def can have different looks.
- A player with weapons has a `PlayerWeaponsComponent`. Screens read it with `player.weapons`, which is `null` for a
  player with no weapons.
- A weapon that winds up while its button is held, such as the buster charge, has a `WeaponWindup`: `hold(delta)` and
  `clear()`. `BusterCharge` is the windup with a half and a full level and hooks for its sounds. Each player class
  builds its own windups (its times, sounds and speed) and maps its weapons to them (`Megaman.windupOf`); the
  windup is not a field of the def, so that two players can wind up the same def with different values. The
  player's `WeaponWindupComponent` holds the active windup: a hold of another windup clears the old one first, and
  a stop clears it. Research and decisions: #395.
- Owned weapons are not stored. A character owns a weapon of its loadout when the weapon is `alwaysOwned`, when a
  completed level gives it to that character, or when a launch option or a level override gives it. Completed levels
  are shared by all characters, so the save file holds no weapons.

## Example: a shared weapon

```kotlin
val SPARK_SHOT = WeaponDef<MegaPlayer>(id = "spark_shot", cooldown = 0.25f, fire = ::fireSparkShot, cost = { 2 })

val SOME_LOADOUT = CharacterLoadout<SomePlayer>(
    looksInSelectOrder = orderedMapOf(SPARK_SHOT pairTo sparkShotLookOfSomePlayer),
    rewards = objectMapOf(SomeLevels.SOME_LEVEL pairTo gdxArrayOf(SPARK_SHOT)),
    pauseGridRows = gdxArrayOf(gdxArrayOf<WeaponDef<SomePlayer>?>(SPARK_SHOT, null))
)
```

## Rules

- The id is lower case with underscores. Some strings are still made from it (Megaman's animation keys and trail
  regions, the `--weapons` values and the display name). A changed id breaks these lookups at run time.
- The order of a loadout is the `SELECT` cycle order and the energy fill order of that character.
- A rule that only some weapons have goes in a field or a hook of the def, or in the look, with a default that means
  "no change". Do not add a check for one weapon, or for one player class, in the code that reads it.
- A reward or a pause grid weapon of a loadout must be a weapon of that loadout; the loadout fails fast otherwise.
