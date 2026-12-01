# TODO: mega-refactor-078h-moon-man-art

## Tasks

- The `.tsx` says `tilecount="196"` but the image holds 64 tiles: decide whether to correct it in the map pass.

## Backlog candidates

- A real flying-comet sprite (the layer approach only drifts the whole layer). -> Item `078` (#118), Moon Man point 4 (no new item)
- Animated tiles for the lunar surface (dust, lights). -> Item `078` (#118), Moon Man point 4 (no new item)
- NES grid fixes that change draw sizes in code (shared art, every level that uses it): `BunbyTank` (175 px frames
  drawn at 80, `translateX` 0.15 PPM), `RocketPlatform_v2` (scale 2.25), `StagedMoonLandingFlag` (x2.5),
  `SpaceLazer` (x3), `Gate` standard (vertical x1.5), `BunbyRedRocket` (x1, off the 2 px grid). Also the `Eyee` lid
  grey and the `PortalHopper` black core (4 colors per area). Scan: main checkout `temp/078h-entity-scan/`. -> Item `192` (#409)
- `Moon.kt` looks dead (no atlas region, no map object): remove it or reuse it, in a cleanup item. -> Item `039` (#79), known candidate (no new item)

## Bug candidates
- `MoonHead.destroyFallAsteroids()` keeps plain references to its ownerless slam asteroids. If one explodes and the pool
  hands it to another spawner before the head's defeat, the defeat destroys that asteroid too. Only the rain spawner
  shares the room, and the defeat removes its asteroids anyway. A spawn generation on `Asteroid` would make it exact. -> bug #410
