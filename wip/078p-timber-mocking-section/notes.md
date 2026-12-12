# 078p notes

- 2026-12-10: ticket #512 (sub-issue of #118), branch pushed (no commits yet; draft PR opens with the first commit).
- Owner gave full creative freedom; asked for >= 3 redesigns with images/gifs, Opus + Fable agents. Fable use
  confirmed by the owner's own message ("Delegate to Opus and Fable agents as needed").
- Scan: section = room13 (76x14). 8 nests, 3 bytes; MockingByte.canBeDamagedBy accepts any Axe (incl. LumberJoe's).
- Tools: render_room.py (TMX room render), render_schematic.py (ASCII layout -> PNG with real tiles/sprites), kit/.
- Designs: designs/A (pure layout), designs/B (bayou set pieces), designs/C (wild card).
- 2026-12-10 23:14 owner direction: one branch only (tickets #516-518 dropped); room13 minus LumberJoes (committed 5608f37, PR #519 draft).
- GIFs: choreographed in code but every motion from real constants; tool utils/gameplay_gif (sources/approximations in code). Docs PR #520 (ask before tickets).
- Gator spec done (specs/gator.md). Owner questions from it: snore sound? frozen gator in mud as platform? Needs mud "in mud" signal + surface height.
- Mother spec done (specs/mother.md): 30 HP, 2 phases, feathers 3-fan, screech stun + calls bytes (needs MockingByte wake_on_call), poop 3 tiles cap 2, new sound mother_screech.ogg (stand-in MM2_MECHA_DRAGON_SOUND).
- Terrain spec done (specs/bayou_terrain.md): Mud entity on IWater + WaterRule friction hook (x20/y12), silhouette = second black pass; SinkingLog extends FeetRiseSinkBlock; LilyPad shares SpringBouncer bounce; CanonHopper SKATE on MudSurface.
- Decision (mine): poop puddle reuses the mud friction model (owner: "extra friction like mud does"); mother.md has separate constants -> align at implementation.
- 2026-12-11: layout2/ (room14 136x14 bayou, mother_room, room15 hall, boss_room moved; map 550->660 wide). Art: gator_r1, mother_r1, bayou_r1. gif_specs/ plugins; gifs2/ (4 GIFs). Util ports committed dcf5bca (185 tests).
- Open: Mother art is 6x4.5 tiles at 2x (spec 4x4) -> crest cut on great nest; gator wake ring vs pit; called byte nest choice (farthest); poop friction = mud x20.
- 2026-12-11 08:53 owner: gator more robotic/menacing/detailed (gator_r2); new bayou vines, darker, tangled, multi-tile, animated idle wind / brushed / rustled (vine_r1; GIF vine was SMB3 GrowingVine art); Mother: Fable's own opinionated redesign, tail != wings, wet fluid poop dissipation (mother_r2). Earlier questions (rise=2, mud color, sounds, sizes) not yet answered.
- 2026-12-11 09:06 owner: no snore sound (depiction only); Mother screech sound made by a Fable agent (sound/).
- 2026-12-11 19:27 owner: gator round 3 — more overall detail; benchmark CanonHopper (more detail and 'vision', fits Mega Man world); current gator resembles DKC gators; want more Mega Man look and feel. Mix r1 snout + r2 mech parts.
- 2026-12-11 19:29 owner: vines look good; make them slightly resemble (electric) wires — vine_r2. Optional spark flourish = art only, no gameplay.
- 2026-12-11 22:31 owner: vines may use more colors (NES-rule exceptions allowed); salmon spots read as flowers/dead parts, want twisted wiring look; a plug at the top plugged into trees OK. Gator: legs stubby like chicken bones, only 2 legs (needs 4), movement more reptilian; sprite too flat, wants CanonHopper-like 3D (perspective, coloring, shadowing, angle). -> vine_r3, gator_r4.
- 2026-12-11 22:51 owner: vine — teal -> blue; plug at the BOTTOM; the top (where it joins the branch) is a tangle of splitting wiring. Gator — near hind leg looks like flipped front leg; lifted toes too flat, add claw pixels; eyes more like CanonHopper's, no red except angry/charging. -> vine_r4, gator_r5.
- 2026-12-11 22:52 owner: vine — teal -> blue; plugs at the BOTTOM (not top); the top joins the branch as a "tangle of splitting wiring". Gator r5 — near hind leg looks like front leg flipped; lifted toes too flat, add claw pixels; eyes more like CanonHopper's, no red unless angry/charging; plus my recs: less noise, fewer greens/more contrast, ground shadow, redraw dizzy head.
- 2026-12-11/12: vine_r2 (wire, salmon) -> vine_r3 (twisted pair, plug top) -> vine_r4 (blue cord, wire tangle into branch at top, plug at bottom; optional top_grip overlay). Gator r3 (Dredge Gator) -> r4 (4 legs, 3/4 view) -> r5 (own hind leg, claws, CanonHopper-style lens eye, red only angry incl. submerge (owner to confirm), 9 colors, contact shadow). Mother r2 and screech still awaiting owner review.
- 2026-12-12 09:13 owner: push all work, notes and ideas to GitHub; next-step ideas in the PR description. Next step idea (owner): redo the tree art with a more robotic look (peeled bark revealing flashing lights and metal skin underneath).
- 2026-12-12 09:16 owner: the wip/ folder is a good idea; keep it as is.
- 2026-12-12 09:16 owner: wip/ stays on the branch but is removed before merging.
- 2026-12-12 10:22 owner: start robotic tree art (small lift: edit existing tree tiles + some new variants), Fable -> art/trees_r1.
- 2026-12-12 11:20 owner: trees r1 looks good; vine tops must look integrated into trees: add bits of wire vine on tree and branch tiles (overgrown look); non-climbable vines subtly distinct, slightly more shadowy -> art/trees_r2.
- 2026-12-12: trees_r2 done (overgrown trunk/branch tiles, vine anchors joining vine_r4 top, decorative vs climbable rule: decorative darker, no shine, thin). Open: vine_r4 top_wall_l/r lowest cord shifts 1 px in 5 frames.
