# Notes: mega-refactor-185c-games-layout

## Decisions

All 2026-11-24. Owner decisions are in the item `ITEM.md`; these are the branch decisions.

- D1 (owner): folder names `games/mega-man-x-lost-memories/` and `games/mega-man-maverick/`.
- D2 (owner accepted the recommendation): 3 layers, no merge of `engine` and `core`.
- D3 (owner accepted the recommendation): all 6 blockers in this branch.
- D4 (Claude, `/go-with-recs`): X content stays in `core`; both titles list `X6_INTRO`.
- D5 (Claude, `/go-with-recs`): mock content reuses existing sprites and tilesets; each mock class has a `TODO`
  that names the temporary art.
- D6 (Claude, `/go-with-recs`): no HTML brief, as `185a`.
- D7 (Claude, `/go-with-recs`): step 6 runs in this branch, as the last code wave, while other branches are active.
  Git follows the renames in later merges; a branch that edits a moved file gets a rename conflict only where both
  sides change the same lines.

## Overlap with other branches

Files changed against `master` at the branch start:

| Branch | Files | Overlap |
|---|---|---|
| `178b-ground-pathfinding` (active) | 51 | `engine/pathfinding`, `players/bots`, `pathfinding/ground`, 4 enemies: moved enemies get rename merges |
| `183d-gravity-turn-flash` (tentative) | 19 | `screens/levels` 3, `entities/special` 2 |
| `compactor-level` | 8 | a level, a hazard, a TMX |
| `fix/projectiles-ignore-death` | 7 | `entities/projectiles` 4, `contracts` 1 |
| `fix/auto-perf-freeze` | 3 | `MegamanMaverickGame.kt`, `state/` |
| `060k`, `078f` | 2 each | art only |

## Maverick content left in core (step 5, 2026-11-24)

The move took each file of a content package (`entities/blocks`, `bosses`, `enemies`, `hazards`, `projectiles`,
`special`, `decorations`, `explosions`, `items`, `sensors`, `entities/factories/impl`, `screens/menus`,
`screens/other`) that no shared code needs: 344 main files and 54 tests. The scan is `temp/185c/movable.py`
(imports, same-package simple names, TMX object names of the shared maps); the compiler confirmed it. The edge in the
table is the first shared file on the reference chain of each kept file, so a file can have more edges than its row.

Second wave (2026-11-24, after the move): 4 edges were cut with title hooks, and the scan freed 43 more main files
(22 decorations, 5 explosions, `MagmaPellet`, the 2 factories, 11 preset backgrounds, `LevelUtils`,
`CullBoundsType`), which moved with `git mv`. No test used them.

| Edge cut | Content files before | Hook (first caller) | Files freed by it |
|---|---|---|---|
| `EntityFactories` decoration and explosion factories | 37 | none: `MaverickTitle.registerEntityFactories` registers them; shared code calls `MegaEntityFactory.fetch(X::class)` | 32 |
| `AbstractBoss` boss damage table | 41 | `ITitleEntityRules.addBossDamage` (`MaverickTitle`: 13 entries; the 4 damagers of X stay in core) | 0: other edges hold the same files |
| `BackgroundLayerBuilder` preset backgrounds | 12 | `IGameTitle.presetBackgrounds` (`MaverickTitle` → `MaverickPresetBackgrounds`) | 11 |
| `FightPlans` (`ReactorMan`, `RodentMan`, `PreciousWoman`, `MoonHead`) | 7 | none: the 4 tags go to `MaverickTitle.stageBossFightMusic` with `null`, as before | 0: other edges hold the same files |

Content files left in core after the second wave: 166 (527 core main files; 15 movable files left on purpose, see
below). The edge is the first shared file on the reference chain, as above.

| Edge (shared code that needs Maverick content) | Content files kept | Examples | Recommendation |
|---|---|---|---|
| TMX object names in the shared maps, and what these classes reach: `AbstractBlock` → `MoonScythe`, `SmallIceCube` (a tag filter); `HealthBulb` → `AbstractEnergyItem`; `Bullet` → `GutsTank` (a shield check); `ChargedShot` → `WoodCrate` (an `is` check); the `D1000` parts | 73 | `Block`, `Gate`, `D1000Core`, `SpringHead` | Keep: genre parts that two titles use. The weapon projectiles stay also through the Megaman weapons edge |
| Lost Memories mock entities and screens (`AbstractMockBoss`, `MockFallingPlatform`) | 31 | `GutsTank`, `WoodCrate` | Keep: shared by design |
| `MegaPlayer`, `Megaman`, Megaman weapons (`MegamanWeaponFire`, `MegamanWeaponStates`), `Protoman` | 17 | `PreciousWoman`, `RodentMan`, `IceBlock` | Design choice: a weapon definition per title, or `Megaman` as Maverick content. A simulated cut of `entities/megaman/` and `players/` frees 8 files |
| `AbstractEnemy` (drops, effects, the `ReactorManProjectile` owner check) | 11 | `Life`, `WeaponEnergyBulb`, `ReactorMan` | Keep the drops. A cut of the `ReactorManProjectile` check alone frees 0 files |
| `PlayerDamageNegotiator` (shared entries) | 8 | `Laser`, `Needle`, `PropellerPlatform` | Keep |
| `StandardDamageNegotiator` (the size tables of every enemy) | 4 | `GreenPelletBlast`, `LampeonBullet` | Design choice: the static `get(size, damager)` (also called by `HomingMissile`) has no `MegaServices`, so a title part needs a static registry or a services parameter. A cut frees 2 files |
| Contact rules and collisions (`DeathRule`, `MegaCollisionHandler`, `FeetCartRule`) | 7 | `PushableBlock`, `Cart` | Keep: genre parts |
| Host and level screen (`MegamanMaverickGame`, `MegaLevelScreen`, `LevelRoomHandler`, `CameraViewEdges`) | 7 | `ViewEdgeHazard`, `CameraEdgeBlock` | Keep |
| `AbstractBoss` (defeat effects) | 2 | `Explosion`, `ExplosionOrb` | Keep: genre parts |
| Other single edges (`GameEntityUtils`, `FreezableEntityHandler`, `IWater`, `MegaEntityFactory`, `BackgroundLayerBuilder`) | 6 | `AnimatedBackground`, `Block` | Keep |

A simulated cut of all named code edges at once (`entities/megaman/`, `players/`, `damage/`, `entities/contracts/`,
`AbstractBlock`, the `WoodCrate` check) frees 12 files. Recommendation: stop the layout move here. The Maverick content
that is left in core is held mostly by the shared maps and the shared genre classes; the next step with a real gain is
the design choice on `Megaman` and its weapons.

Also left in core, on purpose:

- `MaverickLevels`, `MaverickLevelTypes`, `MaverickLevelRegistry`, `ScreenEnum`, `RobotMasterLevelOnCompletion`:
  `Megaman`, `AbstractItem` and `HeartTank` compare `currentLevel == MaverickLevels.MOON_MAN` or `DESERT_MAN`
  (moon gravity, sand), and `MegamanLoadout` maps Maverick levels to weapons. Recommendation: a level property (for
  example a gravity scale on `LevelDefinition`) in place of the comparisons, then move the levels.
- `drawables/backgrounds`: `Background` and `AnimatedBackground`, which the background layer builder uses for a
  background from props.
- Generic code with no user today (`utils/extensions`, `world/container`, `StateLoopHandler`): not Maverick-only.
