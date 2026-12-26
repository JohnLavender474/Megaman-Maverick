# Code style

The rules for how Kotlin code in `engine/` and `core/` looks and is shaped. Read this file before you write or
review code. The review before a play test (`docs/ways-of-working/gameplay.md`) checks the diff against it.

The game conventions for entities (`TAG`s, tags, texture regions, `props`, fixtures, logging) are under "Entities".

Old code does not follow every rule. Apply the rules to new and changed code; do not reformat untouched code only for
them.

## Types and collections

- **LibGDX collections** for fields, parameters, return types and data types: `Array`, `ObjectMap`, `OrderedMap`,
  `ObjectSet`, not Kotlin's `List`, `Map` or `Set`. Helpers: `gdxArrayOf`, `objectMapOf`, `objectSetOf`,
  `orderedMapOf`. Test code is exempt: it may use Kotlin's `listOf`, `mapOf` and `setOf` (owner, 2026-12-24, PR #615).

  ```kotlin
  class SabreParams(val moves: ObjectMap<SabreState, Array<SabreMove>>)   // not Map<SabreState, List<SabreMove>>
  ```

- **`ObjectSet.addAll` of a set with another element type adds the set itself.** `ObjectSet.addAll(ObjectSet<T>)`
  takes only the same `T`, so `ObjectSet<Any>.addAll(ObjectSet<EventType>)` resolves to `addAll(vararg T)` and adds
  one element: the set. It compiles with no warning. Add the elements one by one, or declare both sets with the same
  element type.

  ```kotlin
  onEvents.forEach { eventKeyMask.add(it) }   // not eventKeyMask.addAll(onEvents)
  ```

- **Iterate a shared LibGDX `Array` by index.** LibGDX collections (`Array`, `ObjectSet`, `OrderedSet`, `ObjectMap`
  and its `values()`, `keys()` and `entries()`) reuse a cached iterator, so `for (x in coll)` and `forEach` on them
  make no garbage per frame. The cost of that reuse: a second `for (x in array)`, `forEach` or `forEachIndexed` over
  the same collection while the first one runs throws `GdxRuntimeException: #iterator() cannot be used nested`. The
  second walk can be far away: a spawn inside the loop runs the new entity's `init()`, an event handler or a callback,
  which walks the same `Array`. So walk an `Array` that more than one place reads (a companion table, a static spec
  list, a list other code can reach during the loop) with an index loop. A local `Array` that only this loop reads can
  use `forEach`.

  ```kotlin
  for (index in 0 until DebrisSpec.ALL.size) {   // not DebrisSpec.ALL.forEach { ... }
      val spec = DebrisSpec.ALL[index]
      MegaEntityFactory.fetch(Debris::class)!!.spawn(props(ConstKeys.INDEX pairTo index))   // Debris.init() reads ALL
  }
  ```

  (Branch `077i`, 2026-11-29: the Reactor Monkey's blast crashed this way.)

  In per-frame code, a loop over a Kotlin `List`, `Set` or `Map`, or over an enum's `entries`, makes a new iterator
  each time, and so does `(0 until n).forEach`. Use an index loop (`for (i in 0 until n)` makes no object), or a
  LibGDX collection.

- **One shape for every case.** When a value can have one or many entries for some owners, make it a collection for
  all of them, so that one rule handles each case (a list of 1 move, not a single move next to a list of moves).

## Design

- **Code only with a production caller.** A test alone is not a caller. Do not add a type, function, helper,
  overload or field because a design or a later branch may need it. Until a real caller exists, leave a `TODO` at
  the place where it will be needed (see "Comments"). In the brief and the plan, list each new API with its first
  caller; drop any API that has none. (Lesson of `029a`: `ComponentKey` and `nearestTo` were added with no caller
  and later removed.)
- **One interface with one implementation:** avoid it, but it is not forbidden. Use the concrete type by default,
  and say in the brief or the review when an interface has one implementation. It is a good choice when it narrows a
  dependency: the caller needs one small part of a larger type, and the interface names only that part (owner,
  2026-11-24, `178b`: the pathfinding search applies its result through a one-method interface, not through the whole
  `PathfindingComponent`). Name the interface for its job, not after the class that implements it.
- **Keep concerns separate.** Put new state and new API on the type that owns the concern, not on the type that is
  easiest to reach. For example, the body (`Body`, `IBody`) is the physics and world state of an entity; draw state
  (a draw offset, a link to the body whose offset a sprite uses) goes on the draw side (`SpritesComponent`,
  `GameSprite`, the sprites system), not on the body (owner, 2026-11-09, `134b`). When a design puts state of one
  concern on a type of another concern, ask the owner in the brief.
- **A generic name holds no tunings of one use** (owner, 2026-12-05, branch `078i`). A class or file whose name sounds
  generic (`DebrisPieces`, `StormDebrisHelpers.kt`) holds only the mechanism: helper functions, or a small class, that
  take the sizes, speeds, counts and timings as parameters or as a def (`FallingPieceDef`). The class that uses the
  mechanism owns its tunings and calls the helpers with them, so that another class can reuse the helpers with its own
  tunings. A class that does hold the tunings of one use has a specific name (`SandstormDebris`, not `StormDebris`).

  ```kotlin
  // weather/: the mechanism, with no tumbleweed values
  fun hasClearRun(map: StormRoomMap, x: Float, floorY: Float, wind: Facing, run: Float, def: StormDebrisDef): Boolean
  // entities/decorations/Tumbleweed.kt: the tunings of the sandstorm tumbleweed
  val DEF = StormDebrisDef(capacity = 4, size = 48f, hopHeight = 44f, hopTime = 0.3125f, ...)
  ```

- **React to what reaches the body, not to the entity that makes it** (owner, 2026-12-16, branch `078o`). An entity
  that a force or a hazard affects reads its contacts, its body senses, the push that it records in `PushComponent`
  (`pushVelocityX`, `sourceVelocityX`, `isPushedBy`, `isFullPush`) and events of a kind. It does not hold or look up
  the concrete entity that makes the force (no `SandstormZone`, `StormPhase` or `ShelterField` in a Met or a Cactus).
  When it must act before the contact (to get ready, or to seek cover), an event gives it a small interface with a
  kind (`PushHazard` in `PUSH_HAZARD_PHASE`), and it filters on the kind. Exceptions: an entity with its own parts and
  spawns (a Met passes its push to its helmet), and the system that owns the hazard (the zone, its tornado bound to
  it by a map property, its decor and its sky).

  ```kotlin
  val pushX = pushComponent.sourceVelocityX(PushKind.STORM)   // not zone.pushVelocityXAt(body.getBounds())
  if (hazard.pushKind != BLOW_AWAY_KIND) return               // hazard: a PushHazard, not a SandstormZone
  ```

## Calls

- **Named arguments, one per line, in a call with more than one argument** (owner, 2026-12-06, PR #501). When a
  Kotlin function or constructor gets two or more arguments, name each argument and put each on its own line. A call
  with one argument needs no name. Kotlin cannot name the arguments of a Java method (for example LibGDX
  `Vector2.set(x, y)` or `OrderedMap.put(key, value)`) or of a lambda, so those calls stay positional.
  Two more kinds of call may stay positional on one line (owner, 2026-12-24, PR #615): a Kotlin standard library
  function, such as `maxOf(a, b)`, and a read of `Properties`, such as `get(key, Type::class)` or
  `getOrDefault(key, default, Type::class)`.
  So may these (owner, 2026-12-25, PR #487): a `GameLogger` log call, `BodyComponentCreator.create(...)`,
  `isProperty(key, value)`, a call with one value plus a trailing lambda, and a call with a `vararg`.

  ```kotlin
  spawnShot(
      target = null,
      charged = false
  )   // not spawnShot(null, false) or spawnShot(target = null, charged = false)
  ```

- **One entry point per interface method.** Do not add an overload or a second method next to it to pass one more
  value (for example a `draw(batch, offset)` next to `override fun draw(batch)`). Put the value in a field of the
  object, which the caller sets before the call (as `Background.cameraDrawOffset` and `GameSprite.drawOffsetX`), or
  change the interface for all of its implementations. Then each caller goes through the same contract, and a later
  change cannot miss a path.

## Names

- **Explicit, not clever.** A name says what it computes in plain words, and a reader with no context reads it one
  way only. Do not use a pun or a word with a second meaning in the game (for example "blocks" next to block
  entities). When a clever name seems better, give it to the owner as a suggestion; do not choose it.

  ```kotlin
  fun Megaman.currentWeaponPrevents(move: BehaviorType)   // not firingBlocks(move)
  ```

- **Long where a short name has two meanings** (owner, 2026-11-22, item `178`). Use the longer name when a short one
  can mean two things in the code or the game. This applies most to a new type next to existing concepts. Build the
  name from existing type names. Search the code to make sure that no other thing already uses the word, for example
  "Controller" for gamepad and keyboard input. Give each implementation the full name of its interface, so that each
  one reads clearly on its own. A long name costs little at a declaration and at a few call sites.

  ```kotlin
  sealed interface PlayerSlotAgent                     // not Agent, Seat or Controller
  class HumanPlayerSlotAgent(...) : PlayerSlotAgent    // not Human
  class BotPlayerSlotAgent(...) : PlayerSlotAgent      // not Bot
  ```

- **A boolean names its subject** (owner, 2026-11-30, branch `078h`). A boolean name says what is true, not only an
  adjective: a reader must not ask "what is hard?" or "what is fast?".

  ```kotlin
  private var inPhase2 = false                    // not phase2
  private fun usesPhase2Rules() = ...             // not fast
  services.gameState.hardMode                     // not hard
  ```

## Session state and shared helpers

- **Read session state where it is used; do not copy it into an entity** (owner, 2026-11-30, branch `078h`). The
  difficulty, the settings and other session values belong to the session, not to an entity. Do not keep them in an
  entity field set in `onSpawn`. Read them at the use through `services`. For the difficulty, use the shared
  extension `GameState.hardMode` (`entities/utils/GameStateExtensions.kt`).

  ```kotlin
  val speed = if (services.gameState.hardMode) SPEED_HARD else SPEED
  // not: private var hard = false; onSpawn { hard = ... == DifficultyMode.HARD }
  // not: private fun isHardMode() = services.gameState.getDifficultyMode() == DifficultyMode.HARD
  ```

- **Call a hook at each use; do not keep its result** (owner, 2026-12-07, PR #503). A parameter or field of a
  function type that gives a value (a hook, such as `drawsOnWholeUnits: () -> Boolean`) is called again at each
  place that needs the value, also inside a loop. Do not store its result in a local or a field for later uses: the
  value can change between uses, and the hook is the single source of it.

  ```kotlin
  private fun drawOffsetFor(position: Float, offset: Float) =
      if (drawsOnWholeUnits()) MathUtils.round(position + offset) - position else offset
  // not: val onWholeUnits = drawsOnWholeUnits() at the top of process(), then passed down
  ```

- **Search for a shared helper before you write a private one.** When the same check or formula is in more than one
  class (a difficulty check, a stepped ratio), use the shared helper, or add one in a shared place and tell the owner
  about the old copies. Do not add one more private copy.

## Errors

- **Fail fast.** A state that only a mistake can cause (bad map data, a wrong label, a missing entity) throws at once;
  do not fall back to a default with `as?` or a silent `return`. Where the raw error would be unclear (for example a
  bare `ClassCastException`), catch it and throw a custom exception made for that case. Its message says what is
  wrong and how to fix it, and the original error is its `cause`. Put the class next to the code that throws it
  (examples: `engine/.../components/MissingComponentException.kt`, `core/.../world/collisions/InvalidSlopeLabelException.kt`),
  and test that it is thrown.

## Layout

- **Imports at the top; no fully qualified names in code** (owner, 2026-12-07, branch `078k`). Name a type by its
  simple name and import it, also in a one-time edit such as a mutation check. Where two types share a simple name,
  use an import alias (`import com.badlogic.gdx.utils.Array as GdxArray`).

  ```kotlin
  import com.megaman.maverick.game.entities.blocks.DrillableBlock
  if (blockEntity !is DrillableBlock) return false
  // not: if (blockEntity !is com.megaman.maverick.game.entities.blocks.DrillableBlock) return false
  ```

- **No blank lines between short statements.** Several one-line calls or assignments in a function or lambda body
  stay in one block. A blank line goes only between real groups: multi-line blocks, a `return` after a block, class
  members.

  ```kotlin
  override fun onSpawn(spawnProps: Properties) {
      super.onSpawn(spawnProps)
      trajectory.set(spawnProps.get(ConstKeys.TRAJECTORY, Vector2::class)!!)
      body.setCenter(spawnProps.get(ConstKeys.POSITION, Vector2::class)!!)
  }
  ```

- **Class-level properties go together at the top** (owner, 2026-12-15, PR #535). Declare all properties of a class
  (`val`, `var`, and lambdas held in a field) in one group above its functions, after the companion object and the
  `init` blocks. Do not put a new property next to the function that uses it.

  ```kotlin
  class WorldSystem(...) {
      private val counters = WorldSystemCounters()
      private val countBounds = GameRectangle()
      private val countFixture: (IFixture) -> Unit = { ... }   // not below cellsOf(), next to its user

      private fun cellsOf(bounds: GameRectangle): Int { ... }
  }
  ```

- **A guard is its own statement.** Do not put a `?: return`, `?: continue` or `?: break` inside a loop header, a
  condition or a call argument. Put the null check on its own line before the code that uses the value. Then the
  jump target is easy to see, and a `return` in a lambda cannot end the outer function by mistake.

  ```kotlin
  entities.forEach { entity ->
      val cullables = entity.getComponent(CullablesComponent::class)?.cullables?.values() ?: return@forEach
      for (cullable in cullables) {
          ...
      }
  }
  // not: for (cullable in cullables ?: return) { ... }
  ```

## Comments

- **No comments in code**, except a `TODO` at the code for an edge case that a change knowingly accepts, or for a
  deferred decision, and a trap KDoc (next rule). The `TODO` says what the case is, when it happens, and the ticket or
  item that tracks the follow-up, in one line where possible. A deferred decision (a type to widen for a later caller,
  a value to move to its own home, a gap that another item closes) gets one `TODO` at each place that the later work
  must change, without being asked (owner, 2026-11-10).

  ```kotlin
  // TODO: widen the player type when an enemy clone calls this (item 121)
  ```

- **A trap gets a short KDoc at its declaration.** When a declaration hides a trap that a reader cannot see from
  the code (an order, a side effect, a rule that a caller must keep), state the fact in one or two lines of KDoc
  (`/** ... */`) on that declaration, so that the IDE shows it where the declaration is used. For a function
  parameter, use `@param` in the function's KDoc. Keep it true when the code changes, and remove it when the trap
  goes away.

  ```kotlin
  /** render() drains this queue with removeLast(): the last runnable added runs first. */
  val runQueue = Queue<() -> Unit>()
  ```

- **A trap KDoc goes where the code that causes the trap lives** (owner, 2026-12-15, PR #535). Put the KDoc on the
  declaration of the code that creates the trap or enforces the rule, not on the data or the type that other code
  reads (a flag, a field, a contract). A note on the data drifts when that code changes. The data declaration can stay
  with no note, or name the place in a short line.

  ```kotlin
  /** `physics.collisionOn` is read once per cycle, at the insert ... */   // on WorldSystem.cycle()
  var collisionOn: Boolean = true                                           // in PhysicsData: no note about WorldSystem
  ```

## Timing and units

- **Seconds and tiles.** Timings are `Timer`s in seconds, updated with `delta`. Sizes and speeds are in tiles, scaled
  by `ConstVals.PPM`. A value ported from another game (for example X6 frames or pixels per frame) is converted once
  into a named constant, not counted in frames at run time.

## Allocation and pooled objects

- **No `new` of a math object in per-frame code.** In code that runs each frame (an `update`, an updatable, a body
  `preProcess`, a sprite or shape supplier, a system), do not call `Vector2(...)`, `GameRectangle(...)` or a
  constructor of another type in `GameObjectPools`. Choose by how long the value lives:

  | The value lives | Use |
  |---|---|
  | Only in this frame | a pool scratch: `GameObjectPools.fetch(Vector2::class)`, or a helper with no `out`, such as `body.getCenter()` |
  | For the life of the entity or the spawn | an owned field, made once and set each time: `private val home = Vector2()`, then `home.set(...)` |
  | A list for the spawn | an `OwnedArray`: `points.clear()`, then `points.add().set(...)` |
  | Once per spawn or event, in a pooled entity | an owned field, set each time (see the next rule) |
  | Once per level load or screen build, outside a pooled entity | a plain `new` |

  ```kotlin
  body.preProcess.put(ConstKeys.DEFAULT) {
      val size = GameObjectPools.fetch(Vector2::class).set(WIDTH, HEIGHT)   // not Vector2(WIDTH, HEIGHT)
      body.setSize(size)
  }
  ```

- **A pooled entity makes its objects once.** An entity from `MegaEntityFactory` lives through many spawns. Make
  its vectors, shapes, sprites, timers, motions and lambdas in field initializers or in `init()` (or the first time
  a spawn needs one more, then keep it). `onSpawn`, `onDestroy` and event handlers only `set(...)`, `reset()`,
  `clear()`, hide or show; they do not call a constructor, and `onDestroy` does not remove what the next spawn
  makes again. A value that a spawn keeps (an anchor, a home point) is an owned field, never a pool scratch. A timer
  is set again with `resetDuration(...)`; a cullable with `reset()` before `putCullable(...)`; a motion with its
  `set(...)` (`SineWave`, `Trajectory`, `RotatingLine`) or its fields and `reset()` (`Pendulum`). A list whose size
  depends on the spawn grows only, and hides what this spawn does not use. A value that only goes into a child's spawn
  props is a pool scratch (the child copies it). `SpawnAllocationGuardTest` scans these bodies for constructor calls
  against a baseline that only shrinks.

  ```kotlin
  private val anchor = Vector2()
  private lateinit var pendulum: Pendulum                 // made in init() with anchor

  override fun onSpawn(spawnProps: Properties) {
      spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getCenter(anchor)   // not getCenter(Vector2())
      pendulum.length = spawnProps.get(ConstKeys.LENGTH, Float::class)!! * ConstVals.PPM
      pendulum.reset()
  }
  ```

- **Never keep a scratch.** A pool scratch is valid until the end of the frame after next, and then another caller
  gets it. Do not put one in a field, a list, a delayed runnable or a lambda that runs later; copy it. An entity
  copies what it keeps from its spawn props into its own fields (`trajectory.set(...)`, not
  `trajectory = spawnProps.get(...)`). No `free()` exists. The rules and the `--poolChecks` debug flag are in
  `core/.../utils/README.md`.
- **A list that a spawn keeps is an `OwnedArray`, not pool fetches** (owner, 2026-11-30, branch `078h`). The pool
  has no "keep" flag (`fetch(reclaim = false)`) and no `free()`: item `045a` removed both, and the utils README
  forbids adding them back. Make the `OwnedArray` once, `clear()` it in `onSpawn`, and fill it with `add()`.

  ```kotlin
  private val fallSpawns = OwnedArray { Vector2() }            // made once

  override fun onSpawn(spawnProps: Properties) {
      fallSpawns.clear()
      spawnProps.forEach { key, value ->
          if (key.toString().startsWith(FALL_SPAWN))
              (value as RectangleMapObject).rectangle.getCenter(fallSpawns.add())
      }
  }
  // not: fallSpawns.add(GameObjectPools.fetch(Vector2::class)), then a free() in onDestroy
  // not: fallSpawns.add(rectangle.getCenter(Vector2()))
  ```
- **No pool fetch in a default parameter.** Take an `out` parameter, or give a function with no `out` that returns a
  scratch (`PoolOwnershipGuardTest` checks it).

## Entities

- **`TAG`.** Each entity has `companion object { const val TAG = "ClassName" }`. `TAG` is also the atlas region
  prefix.
- **Tags** are held by `TagsComponent` (`entities/state/`), which `MegaGameEntity.init()` adds from
  `defineTagsComponent()`, so an `init()` override calls `super.init()`. The default is one tag, the runtime class
  name, so an entity class needs no tag code. A base class can give its subclasses its own name as a second tag (for
  example `Block`), and a class whose tag differs from its name overrides `defineTagsComponent()`. Match with
  `hasTag(x)` or `hasAnyTag(set)`, never with one "first" tag. A class that needs its own name (an atlas key, a lookup
  of its own kind) uses its `TAG`. `core/src/smokeTest/resources/entity-tags.txt` lists the tags of every entity
  class; update it when a class or its tags change.
- **Texture regions** shared by all instances go in a companion `ObjectMap` and load once in `init()`, before
  `super.init()`.
- **Components** are built in `define...Component()` methods and added in `init()`. Body fixtures use `FixtureType`;
  build the body component with `BodyComponentCreator.create(this, body, BodyFixtureDef.of(...))`.
- **Properties.** Build them with `props(ConstKeys.OWNER pairTo this, ConstKeys.POSITION pairTo spawn)`. Read them with
  `spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!` or `getOrDefault(key, default, Type::class)`. Use an
  existing `ConstKeys` key before you add a new one.
- **Events.** An entity that listens registers in `onSpawn` (`services.events.addListener(this)`) and removes itself
  in `onDestroy`.
- **Logging.** Log with `GameLogger.debug(TAG, ...)`, `GameLogger.log(TAG, ...)` and `GameLogger.error(TAG, ...)`.

## Tests

- **Drive the public flow.** Spawn for real, hit through the public damage path, and read results through public
  state. No reflection (`getDeclaredField`, `isAccessible`) and no other access to private state. If a value cannot be
  reached through a flow, ask the owner before you widen a visibility.
- **A temporary contract test suite** can prove that a rewrite keeps the old behavior. Put a frozen copy of the old
  code (for example the old `WorldSystem`) in the test sources, run the old and the new code on the same seeded
  inputs, and assert that their outputs are equal (for example the ordered contacts and the body positions after
  each step). Name the suite and its copy so that they are clearly temporary, and list them in the plan. Delete both
  in the last commit before the merge: they do not go to `master`. Also write a permanent suite against the new code
  for the rules that must stay true (for example a stable contact order). The frozen copy is test code, so "code only
  with a production caller" does not apply to it.
- More rules for the `core` tests (heap, natives, the test services) are in `core/src/test/AGENTS.md`.
