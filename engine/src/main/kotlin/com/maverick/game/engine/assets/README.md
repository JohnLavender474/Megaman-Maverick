# Assets

This package holds the asset interfaces, the shared asset enums and the parts that join them with the asset lists of
the running game title. Each game loads only the shared assets and its own assets, so shared code (and later
`engine`) holds no game's asset names. Item `194f` (#463, item 194 #449).

## The parts

```mermaid
flowchart TD
    Shared["TextureAsset, SoundAsset, MusicAsset<br/>shared entries only"] --> GameAssets
    Title["IGameTitle.assets<br/>TitleAssets: textures, sounds, music"] --> GameAssets["GameAssets<br/>shared + title lists, name lookups"]
    GameEnums["game enums, for example<br/>ExampleTextureAsset (games/&lt;game&gt;/core)"] --> Title
    GameAssets -- "all(): the load queue" --> Host["MegamanMaverickGame.queueAssets()"]
    GameAssets -- "sounds, music" --> Audio["MegaAudioManager maps"]
    GameAssets -- "texture(name), sound(name), music(name)" --> Strings["names in strings:<br/>TMX music and sound, mugshotAtlas"]
```

- `IAsset` (`name`, `source`, `assClass`) with `ITextureAsset`, `ISoundAsset` and `IMusicAsset`. An enum gives
  `name` itself.
- The shared enums hold an entry only when shared code (`engine`, `desktop-common`) names it as a constant.
- A game's enums carry the game's prefix and live in the game's module. An entry that two games use, and shared code
  does not, is in each game's enum, with the same file.
- `TitleAssets` is what a title supplies; `GameAssets` (on the game and on `MegaServices`) joins the shared enums and
  the title's lists once, when the game is built.

## Rules

- Shared code that a game feeds an asset (a def, params, a level field) takes the interface (`ITextureAsset`,
  `ISoundAsset`, `IMusicAsset`), never a game enum or a shared enum.
- A name in a string resolves through `GameAssets`, never through `valueOf` of one enum. A name that no list holds
  throws at once; two entries of one name (a title entry that repeats a shared name) throw when `GameAssets` is built.
- A name in a TMX map must be in the shared list or the title's list: `TmxEntityNamesSpec` checks each live map of a
  title. The TMX `atlas` property names a file, which must be the file of one listed texture asset.
- The entity-init smoke suites load the shared atlases plus the atlases of the module's title (`EntityClassScan`), so
  a shared entity that needs a game atlas fails there.

## Add an asset

1. Put the entry in the enum of the game that uses it (for example `MaverickSoundAsset`).
2. Only when shared code names it, put it in the shared enum and remove it from the game enums.
3. A new game enum must also be listed in the title's `assets`.
