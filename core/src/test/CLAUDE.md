# Tests in `core`

## Run

- Run with a time limit: `timeout 900 ./gradlew core:test --console=plain`. An `OutOfMemoryError` can kill the Kotest thread, and the run then hangs with no output. A full run takes 5 to 9 minutes on the owner's laptop (2026-12-01).
- On a branch with a pull request, CI runs the full suite on each push; do not run it locally as well (`docs/ways-of-working/git.md`). A local run is of the target specs only: `--tests 'full.package.ClassName'` (a `*Name` pattern finds no Kotest tests). Read the results in `core/build/test-results/test/*.xml`.

## Do not

- Do not call code that needs the LibGDX natives. They are not loaded, and the call throws `UnsatisfiedLinkError`. Example: `OrthographicCamera.update()` calls `Matrix4.prj`. Set `camera.position` and the viewport fields, and do not call `update()`: `CameraView` reads those fields.
- Do not make many calls to a MockK mock. MockK keeps each call with a full stack trace, and a mock held in a static field keeps them for the whole run. The test heap is 1 GB (`core/build.gradle`). A spec with many steps can call `clearAllMocks(answers = false)` in `afterEach` to drop the recorded calls and keep the stubs (`ProtomanTest`). Example: each spawn of `QuickSand` reads a mocked `Texture` for each 1-tile cell, and the regions are static, so keep test sand small.
- Do not rely on state that an earlier spec left. MockK `1.14.11` keeps every mock for the whole run, so `ProjectConfig` (`io/kotest/provided/`) cleans up after each spec: it clears the answers, child mocks and recorded calls of every mock except the `Texture`, `TextureRegion` and `TextureAtlas` mocks (the companion region caches keep those), and it removes every entity from `MegaGameEntities`. After each test it reclaims the `GameObjectPools` scratch, as the game does at each frame end. An answer that captures a rig or an entity kept that whole test world alive before this cleanup.

## What the test setup does not do

- `testServices()` has a camera with no viewport. An `ABSTRACT` body with the default `doUpdate` updates only while it overlaps the camera, so it does not update in such a test. Give the test a `CameraView` with a viewport.
- An entity that was not spawned has a running damage timer, so `canBeDamagedBy` is false for it. A test that expects `false` can pass for the wrong reason. Check the case that expects `true` too.
- An entity with no `PlayPhaseComponent` counts as in play. With a player in play, `FeetSandRule` spawns a splash through `MegaEntityFactory`, which a test does not start. Give a test player `PlayPhaseComponent(PlayPhase.PRE_PLAY)`.
- `MegaEntityFactory` is global. Call `MegaEntityFactory.init(services)` in `beforeEach` and `reset()` in `afterEach`.
- A relaxed MockK entity returns a mock for `getComponent(...)`, not `null`, and the mock has the wrong type. So an extension such as `mapObjectId` throws a `ClassCastException` on it. Stub the call: `every { entity.getComponent(MapObjectComponent::class) } returns null`. This matters when code under test builds an exception message from the entity.

## Check that a test can fail

When a new test passes on its first run, break the code it covers and confirm that it fails.
