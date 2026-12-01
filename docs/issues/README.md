# Bugs

Bugs and behavior questions are GitHub tickets with the label `bug` (owner decision, 2026-11-28). Until then each bug
was a Markdown file in this folder; those files moved into tickets, and the table at the end maps each old file to its
ticket. Refactor ideas are not bugs: they are mega-refactor items (see `docs/mega-refactor/CLAUDE.md`).

The ticket format (title, labels, body) and the commands are in `docs/ways-of-working/tickets.md`.

## Rules

- One ticket per bug. Its body starts with a list: `verified`, `area`, `gameplay-change`, `found-by` (the branch or
  session, and the date) and the related items. Then the sections `Where`, `What happens`, `What should happen`,
  `How to reproduce`, and optional `Notes`.
  - `verified: yes`: confirmed by reading the code or by a test. `verified: no`: found by reading; needs a check in
    the game. `verified: question`: maybe intended; the owner decides. Each value is also a label.
  - `gameplay-change`: whether the fix changes how the game plays (the label `gameplay-change` when yes).
- Any session can file a bug ticket at once, also from a branch: a ticket cannot conflict with another branch.
- A fix goes in its own branch `fix/<slug>` off `master`, with a short contract: what changes and what must not
  change, and the named checks for both. Put the short contract in the pull request body (`Closes #<bug ticket>`).
  A fix reads the always-on rules in `docs/mega-refactor/objectives/README.md`, and a conflict goes in the short
  contract.
- A fix that changes gameplay lists its play checks in the short contract, with each full command and what to look
  at. Use the format in "Test maps" in `docs/mega-refactor/CLAUDE.md`: a list, the worktree path first, experimental
  checks before control checks, and a `--level` and `--room` on each check. Each `--room` must hold a player
  spawn: check the TMX by script before the handover (`docs/ways-of-working/gameplay.md`; owner accepted the
  recommendation, 2026-11-30, PR #413). List a control check for each live level
  that the change can affect. When the scope of a fix grows, update the short contract and its checks in the same
  session.
- Choose the home of a new bug (owner decision 2026-11-23):
  - **Fold it into an item** when the item rewrites the buggy code anyway, so a separate fix would be thrown away.
    Write the bug in the item's `ITEM.md` (section "Bugs folded in": what happens, `file:line`, found by) and later
    under "Intended changes" in the branch contract. Make no ticket. Add one line to "Folded into items" below.
  - **Make a bug ticket and a `fix/` branch** when players feel the bug before the item lands, or when the fix stands
    alone. If an item is related, name it in the ticket ("related items"). The item does not copy the fix: its
    contract keeps the fixed behavior like all other behavior.
- A refactor branch that must change the buggy behavior of an open bug names the ticket in its contract (the
  "Contract" part of `SCOPE.md`) under "Intended changes".
- A merged fix closes its ticket through `Closes #<n>`. A bug closed without a fix (not a bug, or not worth it) is
  closed as not planned, with a comment that gives the reason.

## Folded into items

Bugs that an item fixes as part of its own rewrite. They have no ticket; the item's `ITEM.md` holds the facts.

| Bug | Item | Found |
|-----|------|-------|
| `Bat` and `FloatingCan` set the re-path interval from a tier event, and the mapping looks inverted | [`010`](../mega-refactor/items/010-fixed-tick/ITEM.md) | 2026-11-23 |
| `WorldSystem` loops on `accumulator >= fixedStep` but subtracts `fixedStep / fixedStepScalar` | [`010`](../mega-refactor/items/010-fixed-tick/ITEM.md) | 2026-11-23 |
| `LaserRules` casts a polygon block shape to `GameRectangle` (`ClassCastException` on a `GroundSlope`) | [`182`](../mega-refactor/items/182-polygon-ceilings/ITEM.md) | 2026-11-23 |
| `build-game.sh` unzips `jdk.zip` on every platform, also after a Linux `.tar.gz` download | [`185`](../mega-refactor/items/185-second-title/ITEM.md) | 2026-11-23 |
| `build.gradle:85` `version = '$projectVersion'` in single quotes, so the version is not filled in | [`185`](../mega-refactor/items/185-second-title/ITEM.md) | 2026-11-23 |

## Old bug files

The files that were in this folder until 2026-11-28, and their tickets. Old docs link the files; follow the
ticket instead (the file is in git history).

| Old file | Ticket |
|---|---|
| `2026-10-22-background-section-ignored.md` | #251 |
| `2026-10-22-block-gravity-change-rule-never-runs.md` | #252 |
| `2026-10-22-bouncing-pebble-right-side-bounce.md` | #253 |
| `2026-10-22-checkpoint-changes-while-not-ready.md` | #254 |
| `2026-10-22-coins-not-reset-on-respawn.md` | #255 |
| `2026-10-22-cullables-system-early-return.md` | #256 |
| `2026-10-22-duplicate-checkpoint-4.md` | #257 |
| `2026-10-22-engine-gradle-dependencies.md` | #258 |
| `2026-10-22-float-round-locale.md` | #259 |
| `2026-10-22-frame-delta-not-clamped.md` | #260 |
| `2026-10-22-health-fill-end-unpauses-systems.md` | #261 |
| `2026-10-22-health-tank-fill-not-saved.md` | #262 |
| `2026-10-22-insertion-order-priority-queue-size.md` | #263 |
| `2026-10-22-jdk25-test-jvm-target.md` | #264 |
| `2026-10-22-literal-whitespace-regex.md` | #265 |
| `2026-10-22-mega-explosions-do-not-hurt-enemies.md` | #266 |
| `2026-10-22-misplaced-tmx-objects.md` | #267 |
| `2026-10-22-mutable-ordered-set-retain-all.md` | #268 |
| `2026-10-22-ordered-set-random-reorders.md` | #269 |
| `2026-10-22-pause-during-gate-reenables-physics.md` | #270 |
| `2026-10-22-player-death-contact-unhandled.md` | #271 |
| `2026-10-22-projectile-explosion-shape-order.md` | #272 |
| `2026-10-22-respawn-stale-room-music.md` | #273 |
| `2026-10-22-run-queue-lifo.md` | #274 |
| `2026-10-22-saved-key-bindings-not-applied.md` | #275 |
| `2026-10-22-select-button-action-resets.md` | #276 |
| `2026-10-22-shield-side-contact-never-made.md` | #277 |
| `2026-10-22-spawner-drops-room-transition-event.md` | #278 |
| `2026-10-22-stale-tps-files.md` | #279 |
| `2026-10-22-super-random-reseeds.md` | #280 |
| `2026-10-22-unused-contact-hooks.md` | #281 |
| `2026-10-22-volume-not-saved.md` | #282 |
| `2026-10-22-wily-castle-screen-not-registered.md` | #283 |
| `2026-10-22-wrong-contact-log-texts.md` | #284 |
| `2026-10-23-gaping-fish-missing-frozen-region.md` | #285 |
| `2026-10-25-bindings-screen-restarts-level.md` | #286 |
| `2026-10-25-capture-state-left-after-gamepad-disconnect.md` | #287 |
| `2026-10-25-game-line-rotate-origin-y.md` | #288 |
| `2026-10-25-gamepad-index-shift-keeps-old-codes.md` | #289 |
| `2026-10-25-is-performance-subpar-inverted.md` | #290 |
| `2026-10-25-jamepad-version-mismatch.md` | #291 |
| `2026-10-25-p-key-binding-takes-screenshots.md` | #292 |
| `2026-10-25-preferred-controller-code-zero.md` | #293 |
| `2026-10-25-reset-to-defaults-not-saved.md` | #294 |
| `2026-10-27-desert-man-enemies-on-wrong-layers.md` | #295 |
| `2026-10-27-spider-web-skips-super-on-destroy.md` | #296 |
| `2026-10-27-starkner-alive-cleanup-only-in-destroy.md` | #297 |
| `2026-10-27-wily-stage-1-duoballcanon-on-blocks-layer.md` | #298 |
| `2026-10-28-cart-pushes-dropped-items.md` | #299 |
| `2026-10-28-end-level-beam-flag-left-true.md` | #300 |
| `2026-10-28-pathfinding-component-keeps-old-path.md` | #301 |
| `2026-10-29-gravity-change-turns-camera-upside-down.md` | #302 |
| `2026-10-29-needle-spin-no-bounce-while-jump-held.md` | #303 |
| `2026-10-29-refine-wily-final-boss-fight.md` | #304 |
| `2026-10-30-big-ass-maverick-robot-hand-motion.md` | #305 |
| `2026-10-30-camera-room-transition-cancel-timers.md` | #306 |
| `2026-10-30-robot-master-intro-dispose-after-audio.md` | #307 |
| `2026-10-30-saw-trajectory-velocity-as-position.md` | #308 |
| `2026-10-30-spawn-damage-lock-no-effect.md` | #309 |
| `2026-10-30-spawn-in-start-area-replaces-start-spawn.md` | #310 |
| `2026-10-30-stun-bounce-assumes-up.md` | #311 |
| `2026-11-01-camera-room-transition-raw-viewport-size.md` | #312 |
| `2026-11-01-colton-joe-no-frozen-region.md` | #313 |
| `2026-11-01-focus-loss-pause-under-lock.md` | #314 |
| `2026-11-01-heart-tank-does-not-sink-in-sand.md` | #315 |
| `2026-11-01-jet-met-no-frozen-region.md` | #316 |
| `2026-11-01-left-right-both-held.md` | #317 |
| `2026-11-01-level-select-back-after-extra-level.md` | #318 |
| `2026-11-01-listener-lock-start-release-pauses.md` | #319 |
| `2026-11-01-press-read-carries-held-button.md` | #320 |
| `2026-11-01-rebind-confirm-held-key.md` | #321 |
| `2026-11-01-rodent-claws-run-facing.md` | #322 |
| `2026-11-01-silent-missing-regions.md` | #323 |
| `2026-11-01-start-release-at-lock-start-pauses.md` | #324 |
| `2026-11-01-stored-scratch-vector-in-entity-fields.md` | #325 |
| `2026-11-01-tree-stump-wrong-atlas-key.md` | #326 |
| `2026-11-01-two-players-stuck-in-quicksand.md` | #327 |
| `2026-11-01-unused-entities-fail-init.md` | #328 |
| `2026-11-02-big-ass-robot-hand-floats-on-second-fight.md` | #329 |
| `2026-11-02-boss-props-have-two-sources.md` | #330 |
| `2026-11-02-boss-takes-hits-during-intro.md` | #331 |
| `2026-11-02-cart-kill-drop-check-always-true.md` | #332 |
| `2026-11-02-cart-kills-boss-in-one-hit.md` | #333 |
| `2026-11-02-darkness-v4-inverted-iterator-loop.md` | #334 |
| `2026-11-02-enemy-direction-from-target.md` | #335 |
| `2026-11-02-enemy-drop-block-check-never-true.md` | #336 |
| `2026-11-02-entity-factory-preload-runs-init-twice.md` | #337 |
| `2026-11-02-koopa-shell-rolls-toward-target.md` | #338 |
| `2026-11-02-ledge-sliver-jump-pose.md` | #339 |
| `2026-11-02-locks-reset-skips-change-hook.md` | #340 |
| `2026-11-02-players-any-counts-dead-slot.md` | #341 |
| `2026-11-02-pushable-block-ledge-sliver.md` | #342 |
| `2026-11-02-pushable-block-velocity-builds-at-rest.md` | #343 |
| `2026-11-02-retire-gauntlet-2.md` | #344 |
| `2026-11-02-slot-1-death-acts-on-p1-objects.md` | #345 |
| `2026-11-02-slot-1-no-camera-edge-death.md` | #346 |
| `2026-11-02-throw-axe-no-live-check.md` | #347 |
| `2026-11-02-weapon-spawned-sets-survive-death.md` | #348 |
| `2026-11-05-bounds-spawner-respawns-greedily.md` | #349 |
| `2026-11-06-animator-casts-and-composition.md` | #350 |
| `2026-11-06-camera-shake-survives-level-exit.md` | #351 |
| `2026-11-06-x6-intro-room2-floor-below-art.md` | #352 |
| `2026-11-09-background-debug-string-each-frame.md` | #353 |
| `2026-11-09-camera-rounding-does-nothing.md` | #354 |
| `2026-11-09-per-frame-allocations-hot-paths.md` | #355 |
| `2026-11-10-darkness-v4-light-loop-inverted.md` | #356 |
| `2026-11-10-heart-tank-spawn-on-contact-not-cleared.md` | #357 |
| `2026-11-10-mega-game-entities-shared-empty-set.md` | #358 |
| `2026-11-10-stale-per-spawn-fields.md` | #359 |
| `2026-11-10-warp-spot-ignores-damagers-for-dead-player.md` | #360 |
| `2026-11-11-core-test-heap-leak.md` | #361 |
| `2026-11-11-currency-pickup-sound-idle-players.md` | #362 |
| `2026-11-11-player-tests-fail-alone.md` | #363 |
| `2026-11-11-test-jvm-hangs-on-oom.md` | #364 |
| `2026-11-14-moon-scythes-stale-array.md` | #365 |
| `2026-11-14-moon-scythes-stale-spawn-order.md` | #366 |
| `2026-11-14-projectiles-explode-on-death-fixtures.md` | #367 |
| `2026-11-14-x-landing-probe-one-way-down.md` | #368 |
| `2026-11-16-async-pathfinding-respawn-test-flaky.md` | #369 |
| `2026-11-16-background-hidden-after-pixel-perfect-toggle.md` | #370 |
| `2026-11-16-engine-pool-identity-map-cost.md` | #371 |
| `2026-11-16-reactor-shot-pieces-die-mid-air.md` | #372 |
| `2026-11-16-swim-stroke-sign-down-right.md` | #373 |
| `2026-11-17-demon-met-no-target-npe.md` | #374 |
| `2026-11-17-floating-points-combo-carries-over.md` | #375 |
| `2026-11-17-light-source-event-cull-never-acts.md` | #376 |
| `2026-11-17-precious-tron-can-pick-current-spot.md` | #377 |
| `2026-11-17-tomahawk-tileset-magenta-pixels.md` | #378 |
| `2026-11-18-desperate-met-run-frame-at-pit.md` | #379 |
| `2026-11-18-met-helmet-spin-lags-one-frame.md` | #380 |
| `2026-11-20-glacier-man-jump-over-lands-short.md` | #381 |
| `2026-11-20-glacier-man-queued-icicle-ownership.md` | #382 |
| `2026-11-20-glacier-man-standing-player-counts-as-above.md` | #383 |
| `2026-11-22-animation-reset-keeps-index.md` | #384 |
| `2026-11-22-camera-shake-dropped-while-shaking.md` | #385 |
| `2026-11-22-no-coop-boss-level.md` | #386 |
| `2026-11-22-player-2-debug-tint-only.md` | #387 |
| `2026-11-23-auto-perf-drops-tier-after-freeze.md` | #388 |
| `2026-11-23-launch-room-spawn-taken-by-camera-origin.md` | #389 |
| `2026-11-23-platforms1-png8-color-shift.md` | #390 |
| `2026-11-26-lava-drop-no-cull.md` | #391 |
