# Tests in `core`

An entity test builds its services with `testServices()` (`TestServices.kt`): a real `MegaServices`, with relaxed
mocks only for the engine, the assets and the audio. `MegamanHeartTankTest` shows its use.

## Run

- When to run tests locally, and how to run only the target specs, is in `docs/ways-of-working/git.md`.
- Run with a time limit: `timeout 900 ./gradlew core:test --console=plain`. An `OutOfMemoryError` can kill the Kotest
  thread, and the run then hangs with no output. Read the results in `core/build/test-results/test/*.xml`.

## Do not

- Do not call code that needs the LibGDX natives. They are not loaded, and the call throws `UnsatisfiedLinkError`.
  Example: `OrthographicCamera.update()` calls `Matrix4.prj`. Set `camera.position` and the viewport fields, and do
  not call `update()`: `CameraView` reads those fields.
- Do not make many calls to a MockK mock. MockK keeps each call with a full stack trace, and a mock in a static field
  keeps them for the whole run, against a small test heap (`core/build.gradle`). A spec with many steps can call
  `clearAllMocks(answers = false)` in `afterEach` (`ProtomanTest`).
- Do not call `verify` (or `every`) in a loop, for example once per simulated tick. Each call on a `Unit` function
  leaves a MockK "temporary mock" that is never released, for the whole run. To check a call each tick, stub it once
  with an answer that counts (`WilyFinalBossPhase3TransitionTest.countMusicCalls`). (2026-12-18, branch
  `mega-refactor-077j-wily-final-boss`: about 424 000 such mocks filled the 1 GiB test heap.)
- Do not step the game in a loop without `GameObjectPools.performNextReclaim()` once per step, as the game does each
  frame (`BossRig.tick`). Without it, every scratch object of the test stays in one bucket, and the free list keeps
  that peak for the whole run. (2026-12-21: `WilyFinalBossRig.tick` left about 250 MB live after its package.)
- Do not mock a `TextureAtlas`, a `Texture` or a region. An entity init reads them once per region it makes (a
  `Megaman` init about 25 000 times). Use the real ones of `TestAtlas.kt`: `oneRegionAtlas`, `TestAtlas` and
  `testTexture`, and stub only `assets.get(..., TextureAtlas::class.java)`.
- Do not rely on state that an earlier spec left. `ProjectConfig` (`io/kotest/provided/`) cleans up after each spec
  and each test; read it for what it keeps. Example: many entity classes cache their regions from the first atlas
  they read, so a spec that passes after another spec can fail alone. Stub the atlas in each spec that needs one,
  also when `MegaEntityFactory.init` is all it calls (`MegamanDeathCleanupTest`).

## Traps of the test setup

- An entity that was not spawned has a running damage timer, so `canBeDamagedBy` is false for it. A test that expects
  `false` can pass for the wrong reason. Check the case that expects `true` too.
- An entity with no `PlayPhaseComponent` counts as in play. With a player in play, `FeetSandRule` spawns a splash
  through `MegaEntityFactory`, which a test does not start. Give a test player `PlayPhaseComponent(PlayPhase.PRE_PLAY)`.
- `MegaEntityFactory` is global. Call `MegaEntityFactory.init(services)` in `beforeEach` and `reset()` in `afterEach`.
- A relaxed MockK entity returns a mock for `getComponent(...)`, not `null`, and the mock has the wrong type. So an
  extension such as `mapObjectId` throws a `ClassCastException` on it. Stub the call:
  `every { entity.getComponent(MapObjectComponent::class) } returns null`.

## Check that a test can fail

When a new test passes on its first run, break the code it covers and confirm that it fails.
