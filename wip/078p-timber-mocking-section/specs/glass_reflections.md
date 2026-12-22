# Glass reflections on black-tinted doors and windows (design)

Owner, 2026-12-12: "Might be cool to have a grey silhouette of the player and other entities as a reflection on
the doors." Context: Fable draws black-tinted glass doors and windows with a small diagonal sheen for Timber Woman's
buildings, as background decoration (tile layers or decoration entities). Status: design only; no game code changed.

Media (all in `specs/glass_reflections/`):

- `glass_door.gif` (+ `glass_door.sources.md`): Mega Man runs to a glass door, shoots, turns, jumps past a window,
  runs off. Real ported physics (run, jump, buster) from `utils/gameplay_gif`; the button times are choreographed.
  The door is a stand-in (Fable's door art is not in `art/structures_v3/` yet).
- `compare_looks.png`: 8 looks at the same frame (offset, mirror, dither, solid, alpha).
- `contact_sheet.png`: 4 frames of the GIF.
- `scripts/`: `glass.py` (the spec plugin: facade + reflection pass, every number a `Spec` record),
  `scenarios/glass_door.py`, `compare.py`, `run.sh`. `utils/gameplay_gif` is unchanged.

## 1. Look

### What "reflection" means in a side view

The glass is parallel to the screen, behind the actors. Under the orthographic camera of a 2D game, the mirror image
of a point (x, y, z) is (x, y, -z), which projects to the same (x, y): a physically right reflection is the actor's
own outline, **not mirrored, at the same place**, so the actor hides it completely (panel A of `compare_looks.png`).
A real camera would shift it a little toward the view center and shrink it (it is twice as far away), but the camera
follows Mega Man, so he is nearly always at the center and that shift is near 0.

So the reflection needs a small fixed offset to be seen at all. Options compared in `compare_looks.png`:

| Panel | Look | Read |
|---|---|---|
| A | same place, not mirrored | hidden behind the actor: no effect |
| B | mirrored about the sprite center, same place | a few grey pixels at the arm and the back; looks like a glitch |
| **C** | **not mirrored, 6 NES px left and 2 up, 50% checker** | **a grey "ghost" just behind his back and head; reads as glass that shows him** |
| D | C, mirrored | the arm points the other way behind his back: reads as a second character |
| E | mirrored, 6 NES px right | face to face when he looks right, but swaps sides when he turns: odd |
| F | C in solid 7C7C7C | too strong for "a small amount of sheen"; a flat grey copy |
| G | C at alpha 0.4 | the softest, but its color (32 32 32) is not in the NES palette (`art.md`) |

Mirrored horizontally around the glass's center line (the reflection walks the other way) is what a glass
perpendicular to the screen would show; with a door parallel to the screen it reads as a ghost that walks toward
him. Not proposed.

**Recommendation: C.** Not mirrored (physically right, and it never changes side when the actor turns), offset
-12, +4 game px (6 and 2 NES px: up-left, away from the sheen in the upper right, as if the light comes from the
upper right), drawn as a 50% checker of NES grey `7C7C7C` on the world NES-pixel grid. The checker is the NES way to
show "half there" with palette colors only (the sandstorm already uses dither: it is drawn from a baked `StormSheets` atlas). Anchored to the
world grid, the pattern stays still while the silhouette moves through it, like a screen door: the classic look.
The offset and the mirror flag are constants, so the owner can judge them in play (`reports.md`: a look question
goes in a play check, not before).

### Values

| What | Value | Why |
|---|---|---|
| Color | `7C7C7C` (NES `$00`), 50% checker (2x2 game px cells) | the only NES grey between black and BCBCBC; the glass is `000000` |
| Offset | x -12, y +4 game px | whole NES pixels (`art.md` grid); enough to show past Mega Man's outline |
| Alpha | source sprite alpha (1 or 0) | the damage blink (`applyHideAndFlash` sets alpha 0) blinks the reflection too |
| Frame | the source sprite's current region and flip, every frame | runs, shoots, turns and frozen frames follow for free |

### Who reflects

Entities of type `MEGAMAN` (both co-op players), `ENEMY`, `BOSS`, `PROJECTILE`: only their `PLAYGROUND` sprites that
are not hidden. Not blocks, decorations, explosions, items or `FOREGROUND` sprites (the charge dots, splashes): they
would add noise and many quads. The type set is a constant of `ReflectiveGlass`.

### Edges and the sheen

- Clipped to each glass rect exactly; a part of a sprite outside the rect is not drawn (GIF: entering the door, the
  window during the jump).
- The sheen is **over** the reflection: the sheen is a highlight on the glass surface and must stay crisp; a grey
  ghost over it would eat the one detail that says "glass". The tile art keeps its sheen (rooms with no reflection
  look the same), and `ReflectiveGlass` draws the sheen again over the reflection from a small separate region that
  Fable delivers with the door (for example `GlassSheen/door`, `GlassSheen/window`).
- The actors are over both (the reflection is behind them).

## 2. Implementation options (grounded in the code)

### How the frame is drawn today

`MegaLevelScreen.draw()` draws, in one `SpriteBatch` pass: the parallax `Background`s, then the `BACKGROUND` queue,
then **all visible Tiled tile layers** (`TiledMapLevelRenderer.render`, an `OrthogonalTiledMapRenderer` on the same
batch), then the `PLAYGROUND` queue, then `FOREGROUND`. The queues are filled during `engine.update()` by
`SpritesSystem`'s collector (`MegamanMaverickGame.addDrawable`), sorted by `DrawingPriority` (section, value). So:

- A drawable at `PLAYGROUND` with a value below every entity draws after the tiles (and after `BACKGROUND`
  decorations such as `MapSprite`) and before every entity. The lowest value in use is -22 (`SandstormZone`,
  `LavaFall`); **-30** is free and under all of them. Water at -10 and its foreground surface stay over the reflection.
- By the time the queues are drawn, every sprite's pre-process, `drawOffsetX/Y` and `wrapOffsetX` of this frame are
  final, so a drawable can read the live sprites of other entities in `draw()` and never lag a frame (same argument
  as the mud spec).
- `SpritesSystem` stays on during pause and the health-fill freezes (`LevelStateHandler` turns off every system but
  it); a drawable that lives in a `SpritesComponent` keeps drawing then (`DarknessV2.DarknessTileGrid` pattern).
- No `ShaderProgram`, `FrameBuffer`, scissor or stencil is used anywhere in the game today. The only tints are
  multiply tints (`setColor`: the second player's orange, `MetHelmet`, `D1000Lamp`) and alpha (the damage blink).
- The camera draw offset (screen shake) moves `gameCamera` before the world draw; the world coordinates of sprites
  do not change. With `--pixelPerfect` the camera rounds to whole units and `SpritesSystem` snaps draw offsets to
  whole units. 1 world unit = 1 game px (`ConstVals.PPM` = 32 per tile).

### Flat grey needs a shader

The default batch shader is `color * texel`. A multiply tint gives flat **black** (mud spec), but no tint can give
flat grey from a colored texel, and no blend function can add a constant color (the source color is the texel). So
grey needs one of: a small flat-color shader, or a second set of white silhouette art per entity (doubles the atlas
work for every enemy: rejected).

### (a) Clip rect + redraw each overlapping sprite (recommended)

Per glass rect, for each reflected sprite whose drawn bounds (plus the offset) overlap the rect: build one quad,
cropped on the CPU to the rect (the UVs interpolated from the sprite's own vertices, so `flipX`/`flipY` stay right),
color = grey with the source alpha, and draw it with `batch.draw(texture, vertices, 0, 20)` through the flat-color
shader. Before the first quad set `batch.shader = flat` and after the last restore the old shader.

- Cost: a bounds test per reflected entity per glass (tens), a quad per overlapping sprite (usually 1 to 3). Changing
  the shader flushes the batch: 2 extra flushes per glass that has a reflection this frame, none when nothing
  overlaps. Same texture as the source, so no texture switch. Negligible on weak hardware.
- CPU crop, not `glScissor`: a scissor needs a flush per rect and a world-to-screen conversion through the
  pixel-perfect viewport, and does not crop to the NES grid. The CPU crop needs no flush between rects.
- Dither in the shader from the world position (a varying from `a_position`), so it is anchored to the world, stable
  under screen shake and camera moves, and needs no texture.
- Limits: rotated sprites (`rotation != 0`) are skipped (an axis-aligned crop of a rotated quad is wrong); Timber
  Woman has gravity `UP`. Tile art drawn in front of the glass inside a rect would be covered: the rects must cover
  only clean glass (authoring rule).

### (b) Stencil or FrameBuffer

- Stencil: write the glass pixels into the stencil buffer (a discard-by-alpha shader on the glass mask), then draw
  the reflections with a stencil test. Gives exact glass shapes, but the launcher has no stencil back buffer
  (`Lwjgl3ApplicationConfiguration.setBackBufferConfig` would have to change), it needs a shader anyway, and each
  stencil change flushes and changes GL state on the shared batch.
- FrameBuffer: draw the reflected sprites into an off-screen buffer, then composite it through the glass mask. One
  extra full-view render target per frame, a resize path for every viewport mode, and the pixel-perfect scaling has
  to be redone for the buffer. The most GPU cost on weak hardware, for no visible gain here.

### (c) A mask texture per door

A mask region per door (white where the glass is), sampled in the shader as a second texture: exact for arched
windows, mullions or a plant in front of the glass. `SpriteBatch` binds one texture; a second unit means binding it
by hand around the batch and a flush per door. Worth it only if Fable's doors have non-rectangular glass that several
rects cannot cover. Not for the first version.

### Finding the glass rects

| Source | For | Against |
|---|---|---|
| **`ReflectiveGlass` rectangle objects in the existing `decorations` layer** | no new layer builder (`SpawnersLayerBuilder` resolves the name to `entities/decorations/ReflectiveGlass`); spawn, cull and room life cycle come free; object props can name the sheen region | one object per pane to place by hand |
| A new `reflective_glass` object layer | groups the panes | a new builder in `MegaMapLayerBuilders`, a manager outside the entity system |
| A tile property `glass_rect` on the door tiles | automatic when painting | scan every tile layer at load, merge cells into rects, sub-tile rects per tile; most code |

Recommended: `ReflectiveGlass` objects in `decorations` (a `decorations_glass` sub-layer would need `DECORATIONS` in
`MULTI_LAYER_KEYS`; only add it if the owner wants to hide them as a group, `levels.md`).

### Draw order, pause, shake, rooms, co-op

- Order: the reflection sprite at `PLAYGROUND -30` (after the tile layers and `BACKGROUND` doors, under every
  entity), the sheen sprite at `PLAYGROUND -29`.
- Pause, health refill, boss-bar fill: the reflection is a `GameSprite` in the entity's `SpritesComponent`, so it
  keeps drawing from the frozen sprites.
- Screen shake: everything moves with the world camera; the world-anchored checker does not crawl.
- Room transitions: the panes are entities of their room's spawners; a pane that spawns as it enters the view may
  appear 1 frame late (the `MapSprite` TODO, ticket #178), which shows only as 1 frame with no reflection at the
  edge of the screen.
- Co-op: both players are `MEGAMAN` entities in `MegaGameEntities`; both reflect, in the same grey (the second
  player's orange tint is ignored by the flat color).
- Teleport, beam-in: hidden sprites are skipped; `BeamDown` is not an entity sprite, so the beam does not reflect.

### Shared with the mud silhouette

The mud spec redraws submerged sprites flat black, cropped below a line, with a multiply tint. Both are "redraw a
sprite's current frame as a flat color, cropped to a rect". One mechanism serves both: `SpriteSilhouetteDrawer`
(crop to a rect, offset, color, optional checker), with mud as rect = the mud area below the trough line, color
black, offset 0, no checker. With the shared drawer the mud also uses the shader (one flush pair per mud with a body
inside); its look does not change. Whichever of the two lands first adds the drawer; the second reuses it
(`CODE_STYLE.md`: code only with a production caller).

## 3. Recommended design

### Classes

| Class | Package | Responsibility |
|---|---|---|
| `SilhouetteShader` (new) | `engine/.../drawables/silhouettes/` | Owns the `ShaderProgram` (GLSL below): flat color from `v_color.rgb`, alpha = `v_color.a * texel.a`, optional world checker (uniform `u_checker`). Compiles on first `program` access, throws with the shader log if it fails, `Disposable`. |
| `SpriteSilhouetteDrawer` (new) | same | `draw(batch, sprite, clip: GameRectangle, offsetX, offsetY, color, checker)`: the CPU crop into an owned `FloatArray(20)`, the packed color, `batch.draw`. Plus `begin(batch)`/`end(batch)` that swap the shader in and restore the old one. No game tunings. |
| `SilhouetteQuad` math (new, pure) | same | The crop: sprite drawn bounds + offset intersected with the clip rect, UVs interpolated from the 4 vertices; returns false when empty. Unit-tested. |
| `ReflectiveGlass` (new entity) | `core/.../entities/decorations/` | `EntityType.DECORATION`. Spawn props: `bounds` (the glass rect, required, whole NES px), optional `atlas` + `region` for the sheen. Holds the tunings (grey, offset, checker, priority, `REFLECTED_TYPES`). Its `SpritesComponent` holds the inner `GlassReflectionsSprite : GameSprite(PLAYGROUND, -30)` whose `draw()` walks `MegaGameEntities.getOfType` for each reflected type (index loop, `CODE_STYLE.md`), filters sprites (not hidden, has texture, section `PLAYGROUND`, rotation 0, alpha > 0, overlap), and calls the drawer; and the sheen `GameSprite(PLAYGROUND, -29)`. |
| `MegaServices` (change) | `core` | One new field `silhouetteShader: SilhouetteShader` (as `stormLayers`), made in `MegamanMaverickGame.postCreate`, disposed with the game. Tests get a relaxed mock from `testServices()`. |
| `entity-tags.txt` (change) | `core/src/smokeTest/resources/` | the `ReflectiveGlass` line. |

Shader (GLSL ES 2 / GL 2, the LibGDX attribute names):

```glsl
// vertex
attribute vec4 a_position; attribute vec4 a_color; attribute vec2 a_texCoord0;
uniform mat4 u_projTrans;
varying vec4 v_color; varying vec2 v_texCoords; varying vec2 v_world;
void main() {
    v_color = a_color; v_color.a *= 255.0 / 254.0;
    v_texCoords = a_texCoord0; v_world = a_position.xy;
    gl_Position = u_projTrans * a_position;
}
// fragment
#ifdef GL_ES
precision highp float;
#endif
varying vec4 v_color; varying vec2 v_texCoords; varying vec2 v_world;
uniform sampler2D u_texture; uniform float u_checker;
void main() {
    float a = v_color.a * texture2D(u_texture, v_texCoords).a;
    float cell = mod(floor(v_world.x * 0.5) + floor(v_world.y * 0.5), 2.0);
    if (a <= 0.0 || (u_checker > 0.5 && cell > 0.5)) discard;
    gl_FragColor = vec4(v_color.rgb, a);
}
```

`highp` matters: world x reaches thousands of px and `mediump` would break the 2-px cells far into a stage.

Sketch at the first caller:

```kotlin
private inner class GlassReflectionsSprite : GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, PRIORITY)) {
    override fun draw(drawer: Batch) {
        if (hidden) return
        var begun = false
        for (t in 0 until REFLECTED_TYPES.size) {
            val entities = MegaGameEntities.getOfType(REFLECTED_TYPES[t])
            for (entity in entities) {
                val sprites = entity.getComponent(SpritesComponent::class)?.sprites ?: continue
                for (sprite in sprites.values()) {
                    if (!reflects(sprite)) continue
                    if (!begun) { silhouettes.begin(drawer); begun = true }
                    silhouettes.draw(drawer, sprite, glass, OFFSET_X, OFFSET_Y, GREY, checker = true)
                }
            }
        }
        if (begun) silhouettes.end(drawer)
    }
}
```

(`OrderedSet` iteration is not nestable either: if a reviewer sees a nested walk risk, copy into an owned `Array`
first.)

### Constants (`ReflectiveGlass` companion)

```kotlin
private val GREY = Color(0x7C7C7CFF)                  // NES $00
private const val OFFSET_X = -12f                     // game px: 6 NES px left
private const val OFFSET_Y = 4f                       // game px: 2 NES px up
private const val PRIORITY = -30                      // PLAYGROUND: after tile layers, under every entity
private const val SHEEN_PRIORITY = -29
private val REFLECTED_TYPES = gdxArrayOf(EntityType.MEGAMAN, EntityType.ENEMY, EntityType.BOSS, EntityType.PROJECTILE)
```

### Tiled authoring rules

- One `ReflectiveGlass` rectangle per pane, in `decorations`, its edges on the glass pixels, on the 2-game-px grid
  (whole NES pixels). It covers only clean glass: no frame, mullion or tile drawn in front. A door with a mullion is
  two objects.
- Optional `atlas` and `region` props for the sheen overlay; the region is placed at the rect's top-left.
- Not behind mud or water (the mud silhouette and the reflection would disagree about the submerged part), and not in
  a room where gravity turns (rotated sprites are skipped).
- Fable's art: the glass a clean `000000` area (the spec of the doors already says near-black: make it exactly
  `000000` so the checker reads), the sheen also delivered alone as `GlassSheen/<name>`.

### Tests (core, per `core/src/test/AGENTS.md`; engine for the math)

- `SilhouetteQuadTest` (engine, pure): no overlap gives false; a partial overlap crops the positions and UVs exactly
  (left, right, top, bottom); `flipX` keeps the crop on the drawn side; the offset is applied before the crop; a
  sprite fully inside keeps its own UVs.
- `ReflectiveGlassTest` (core, `testServices()`, `MegaEntityFactory.init/reset`, relaxed `Batch` mock, the
  `SilhouetteShader` mock): spawn with a bounds rect; a test entity of type `ENEMY` with a sprite over the glass gives
  one `batch.draw(texture, vertices, 0, 20)` with the grey packed color; a hidden sprite, an alpha-0 sprite, a
  `FOREGROUND` sprite, a rotated sprite, a `DECORATION` entity and a sprite outside the rect give none; no overlap
  sets no shader (no flush); the shader is restored after the pass. Missing `bounds` throws with a clear message.
  Mutation checks per `git.md` (batch of 3 to 6).
- The shader itself cannot run in tests (no natives): only its source and its use are covered; the play check covers
  the look.

### Play checks (for the branch that builds it)

Test map: rooms `glass_reflection` (a stand-in or Fable door + window with `ReflectiveGlass` panes, a `Met` that walks
past the glass) in `RefactorTest078.tmx`.

- `./run-game-alpha.sh --level REFACTOR_TEST_078 --room glass_reflection`: run past the door: grey checker silhouette
  6 NES px up-left of Mega Man, cut at the glass edges, under the sheen; shoot (shots reflect); take a hit (the
  reflection blinks); pause (stays); jump in front of the window. Look question: offset and mirror (old: none; new:
  -12/+4, not mirrored), compare with `compare_looks.png`.
- Same command with `--players 2 --mode coop`: both players reflect in the same grey.
- Same command with `--diagnostics`: the frame time with 4 actors on the glass, compared with the same room with the
  panes hidden in Tiled.
- Control: `./run-game-alpha.sh --level TIMBER_WOMAN --room <the room with the first glass door>`, once the art is in.

### Size

Medium-small, one branch: about 300 to 400 lines of Kotlin (shader holder 60, drawer and crop math 120, entity 120,
services wiring 10) plus about 250 lines of tests, the test room, and Fable's sheen regions. One implementation
session; no new layer builder, no launcher change.

### Risks

1. **First shader in the game.** A compile failure on an old GPU or driver (GL 2 / GLSL 1.10 dialects, `highp` in
   fragments) would break the level; compile at load, fail fast with the log, and keep the shader tiny.
2. **Tile art inside a glass rect gets covered** (all tile layers draw before `PLAYGROUND`): only clean-glass rects;
   the play check looks at the frame edges.
3. **The look in motion** (checker grain, offset) is a taste call that only a play test answers; the constants make it
   a one-line change.

## 4. The proof and its approximations

`glass_door.gif` is made with `utils/gameplay_gif` and the plugin in `scripts/glass.py`: Mega Man's run, stop, jump
arc, landing and buster shot are the ported physics (sources in the sidecar); the times are choreographed
(`CHOREO_INPUT`). The reflection numbers are `Spec` records of this file. Approximations, also in the sidecar:

- `GLASS_FACADE_STAND_IN`: a facade drawn in code (planks `503000`/`881400`, frame `AC7C00`, glass `000000`, sheen
  `BCBCBC`/`7C7C7C`, on the NES grid), not Fable's door.
- `GLASS_REFLECTION_PASS_ORDER`: gifkit gives a custom pass only the sprites drawn before it, so the pass runs after
  the sprites and draws them (and the sheen) again over the reflection; same image for opaque sprites.
- The layout room and the forest background are gifkit's text layout, not a Timber Woman building room.
