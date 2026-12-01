# Process log: mega-refactor-187a-intro-story-art

## Status

- State: merged (2026-11-30, #30, `46086d041`)
- Ticket: #240
- Goal: First round of NES-style art for the intro story slides: the city by day, dusk and night, and the exploding city with a billboard screen and a screen carried by a flying Met, as exported layers.
- Done: item `187` and this folder created on `master`; the art, the previews and the style guide added; draft PR opened (brief: in chat, `claude-web.md`).
- Next: none in this branch; the open work is listed in the item `ITEM.md`.
- Blocked:

## Entries

## 2026-11-26

- Item `187` created from the owner's request. Branch started from `master` (`2189b7a`). No code changes: art and docs only.
- Art added from the Fable rounds (the first stills were redrawn in the NES style from the owner's reference sheets; then the city, the explosions, the screens and the Met). 19 PNG files in `assets/sprites/frames/IntroStory/`, the GIF and strips in `docs/previews/`.
- Art checks (script in the session, not committed): sizes and 2x copies exact; no semi-transparent pixels; the text band of the burning city is black. **Palette against the NES master palette of `art.md`: not met.** Ten colors are outside it (`0070EC`, `183C5C`, `4CDC48`, `7C0800`, `D82800`, `E0F8A0`, `F0BC3C`, `FC7460`, `FC9838`, `FCE4A0`); they come from the ripped reference sheets. The rule of 4 colors for each 16x16 area was not met either in an earlier round (about 8% of the cells of the day city and 13% of those of the burning city had more than 4 colors); it was not measured again on these final files.
- Not run: the Gradle checks (the wrapper cannot download Gradle in the cloud, `claude-web.md`); CI of the push is the automated check.

- Main menu title entrance (option D, beam-in) added at the owner's request: Opus subagent made 5 options with GIFs (`docs/TITLE_OPTIONS.md`); the owner chose D and answered the questions (replay every time, menu locked until it ends, work from the current image). Frames and atlas in `TitleLetters`; code in `screens/menus/title/`; `MainMenuScreen` draws the entrance and the menu text only after the title is formed. The atlas was written by a script (shelf packing, no rotation, 2 px padding) because TexturePacker is not in the cloud: repack with `TitleLetters.tps` on a laptop if wanted.
- Checks: a numpy re-implementation of `TitleAnimation.draw`, run on the packed atlas, equals option D's GIF on all 72 steps (script in the session, not committed). Gradle cannot run in the cloud; the first CI run found one compile error (`rint`, fixed with `round`), and CI of the second push passes (gradle, utils). Not played: no window in the cloud.
- Owner correction: no skip. The menu is 100% locked until the entrance ends, and the buttons and the arrow are not drawn or updated until then. The skip code was removed.

## 2026-11-29

- `master` merged in (18 commits behind, no conflict).
- Review before the play test: one Sonnet code-review agent (the diff, the contract, no launch). No bug. Findings: (1) `swooshScratch` built before the region checks; (2) a frame longer than 0.5 s skipped up to 10 steps and dropped the rest, so a hitch on the first frame after `show()` cut the start of the entrance; (3) the step counts deviate from `CODE_STYLE.md` "Timing and units"; (4) unused `TAG`, `LAST_REVEAL_STEP` and `TitleLetter.name`; (5) a press on the frame the title forms is not counted (safe side, kept).
- Fixes: (1) moved below the checks; (2) one update adds at most one step of time, so a long frame slows the entrance and never skips; (3) recorded as an accepted exception in the package `README.md`; (4) removed. Manual checks 1 and 6 cover the change to the step clock.
- Play scripts in `temp/play/` of the worktree (`play-1.sh` ... `play-6.sh`). The game has no 144 FPS tier: check 6 runs `--performance very_low|medium|high` (30, 60, 90 FPS) with `--autoPerf false`.

## 2026-11-30

- Owner: "187a is ready to merge" (play test passed, PR approved). No open review threads.
- `master` merged in (`ef955161f`): no conflict; the branch and `master` both changed `TextureAsset.kt` (one enum line each). CI passes on `ef955161f`.
- Other active branches: `007a` and `185c` change `MainMenuScreen.kt`, `188b` changes `TextureAsset.kt`; no hunk overlaps this branch's hunks.
- Squash-merged as `46086d041`; ticket #240 closed.
