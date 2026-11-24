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

| Edge (shared code that needs Maverick content) | Content files kept | Examples | Recommendation |
|---|---|---|---|
| TMX object names in the shared maps (X6 intro, Lost Memories mock maps) | 49 | `Block`, `GroundSlope`, `LadderTop`, `Gate` | Keep: genre parts that two titles use |
| `AbstractBoss` (boss damage table, defeat effects) | 41 | `ReactorMan`, `ShieldAttacker`, `PropellerPlatform` | A title hook for the boss damage table, as `addPlayerDamage` |
| `EntityFactories` (deprecated): the decoration and explosion factories, which shared contact rules call | 37 | `Splash`, `FallingLeaf`, `Furnace` | Replace the shared `EntityFactories.fetch` calls with `MegaEntityFactory`, then move the factories |
| Lost Memories mock entities (`AbstractMockBoss`, `MockFallingPlatform`) | 18 | `GutsTank`, `WoodCrate`, `Block` | Keep: shared by design |
| `BackgroundLayerBuilder` (a name table of preset backgrounds) | 12 | `DesertCanyon`, `Moon`, `Space` | A title hook for the preset backgrounds |
| `FightPlans` (bosses that `Megaman` or shared code still needs) | 7 | `PreciousWoman`, `RodentMan`, `MoonHead` | Moves with the bosses when their other edges go |
| `MegaPlayer`, `Megaman`, Megaman weapons (`is` checks, weapon projectiles) | 10 | `IceBlock`, `SpringHead`, `PreciousGemCluster` | A player rule or a weapon definition per title |
| `AbstractEnemy` (drops, effects) | 6 | `Life`, `WeaponEnergyBulb`, `CartV2` | Keep: genre parts |
| Contact rules and collisions (`DeathRule`, `FeetCartRule`, `MegaCollisionHandler`) | 7 | `PushableBlock`, `Cart`, `CeilingPolygonBlock` | Keep: genre parts |
| `PlayerDamageNegotiator` (shared entries) | 4 | `Laser`, `Wanaan` | Keep |
| Other single edges (level screen, room handler, camera, `StandardDamageNegotiator`) | 9 | `ViewEdgeHazard`, `CameraEdgeBlock`, `GravitySwitchAura` | Keep |

Also left in core, on purpose:

- `MaverickLevels`, `MaverickLevelTypes`, `MaverickLevelRegistry`, `ScreenEnum`, `RobotMasterLevelOnCompletion`:
  `Megaman`, `AbstractItem` and `HeartTank` compare `currentLevel == MaverickLevels.MOON_MAN` or `DESERT_MAN`
  (moon gravity, sand), and `MegamanLoadout` maps Maverick levels to weapons. Recommendation: a level property (for
  example a gravity scale on `LevelDefinition`) in place of the comparisons, then move the levels.
- `drawables/backgrounds`: `BackgroundLayerBuilder` (see the table).
- Generic code with no user today (`utils/extensions`, `world/container`, `StateLoopHandler`): not Maverick-only.
