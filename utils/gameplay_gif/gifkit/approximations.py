"""Every place where the GIF does not do what the game does, as data.

An entity class or a system lists the `Approx` ids it relies on (`APPROX = [...]`). A run collects the ids of the
entities and systems it used, and the sidecar `<name>.sources.md` lists them with the effect a viewer may see.

kind:
- "simplified": the sim runs the real rule in a reduced form;
- "choreographed": the author places or times it; the game would get it from player input or other systems;
- "not ported": the GIF leaves the real behavior out.
"""
from dataclasses import dataclass


@dataclass(frozen=True)
class Approx:
    id: str
    kind: str
    real: str
    sim: str
    effect: str


APPROXIMATIONS = {}


def _a(id, kind, real, sim, effect):
    APPROXIMATIONS[id] = Approx(id, kind, real, sim, effect)


_a('CHOREO_INPUT', 'choreographed',
   'The player presses buttons (Megaman.defineControllerComponent, PlayerRun.kt, JumpBehavior.kt).',
   'The scenario gives actions with times (run_to, jump, shoot, stop); the sim turns each action into held buttons '
   'for the frames it lasts. Run speed, jump arc and landing come from the ported physics, not from the author.',
   'Timing is the author\'s; motion is the code\'s. A real player would not move with frame-exact starts.')
_a('WORLD_SINGLE_PASS', 'simplified',
   'WorldSystem.cycle: preProcess, process, quadtree contact collection, contact listener, collision handler '
   '(MegaCollisionHandler then StandardCollisionHandler) per body pair in container order, postProcess.',
   'Same order per fixed step, but the contacts are tested directly for the player\'s feet, head, sides and feet '
   'gravity fixtures against all blocks, and collisions resolve in block list order.',
   'Corner cases (a body touching two blocks at a seam) may resolve in a different order; the gap is under 1 px.')
_a('NO_INTERPOLATION', 'simplified',
   'BodyInterpolation draws bodies between the last two world steps by the accumulator alpha; '
   'SpritesSystem snaps to whole px in pixel-perfect mode.',
   'Sprites draw at the body position after the last world step of the frame, rounded to whole game px.',
   'Up to 1 step (1/150 s) of lag in where a sprite is drawn: under 2 px at run speed.')
_a('CAMERA_DIRECT', 'simplified',
   'Camera parts (CameraFollow, CameraRoomBounds, CameraLimitStage): follow the focus, clamp to the room limits that '
   'ease at CAMERA_LIMIT_EASE_SPEED, smooth follow after a gravity change, shakes.',
   'Camera center = player focus (body bottom center + focus height / 2), clamped to the room rectangle. '
   'No easing, no room transitions, no shake.',
   'Same framing inside one room. Room transitions are not shown.')
_a('ONLY_MOVES_RUN_JUMP', 'not ported',
   'Megaman behaviors: wall slide, air dash, ground slide, crouch, climb, swim, jetpack; post-action momentum; '
   'ice and snow; A-button task switching (jump, air dash, swim).',
   'Only run, jump (with release cut), fall, land, shoot, hurt, swim (water), stun, bounce. A jump may start only '
   'while bodyOverGround.',
   'A scenario cannot show a slide, an air dash, a climb or a wall slide.')
_a('BUSTER_UNCHARGED', 'simplified',
   'MegamanWeaponFire.fireMegaBuster: charge levels, shoot-down, movement scalar, max shots on screen.',
   'Uncharged shots only, at the real spawn offset and speed (clamp 10 tiles/s), cooldown 0.1 s.',
   'No charged shots.')
_a('DAMAGE_SIMPLE', 'simplified',
   'DamageRule + damage negotiators + MegaPlayer.takeDamageFrom: health, invincibility, knockback (Knockbacks.kt).',
   'A player overlapping an enemy damager body is hurt: knockback (DMG_X, DMG_Y) away from it, 0.5 s "damaged" '
   'with no control, then 1.5 s flashing. Health is not tracked for the player; enemies have 30 hp and a buster '
   'shot does 5 (Size.MEDIUM).',
   'No health bar; the player never dies.')
_a('ENEMY_SPAWN_CAMERA', 'simplified',
   'SpawnersLayerBuilder: enemies spawn through SpawnerFactory.spawnerForWhenInCamera (respawn after re-arm), '
   'decorations with spawn_type spawn_room spawn on room entry; canSpawn can refuse.',
   'An enemy spawns the first frame its Tiled rectangle overlaps the camera and its canSpawn passes; it does not '
   'respawn. spawn_room objects of the room spawn at the start.',
   'An enemy killed and scrolled back into view stays dead.')
_a('SPRITE_FIRST_FRAME_STATIC', 'not ported',
   'The entity runs its own behavior (for example CanonHopper hops and shoots).',
   'Entities of the map that have no port are drawn as one still frame at their spawn point and do nothing.',
   'They look frozen. The sidecar lists them.')
_a('TILES_LAYERS_FLAT', 'simplified',
   'Tiled layers are drawn by the map renderer in their sections; the background (ForestBKG_v2) is a preset '
   'Background with parallax.',
   'Tile layers are drawn in file order under all sprites; the background image (2x) tiles horizontally and '
   'scrolls at DEFAULT_PARALLAX_X; no animated tiles, no foreground layer.',
   'A foreground tile that should cover a sprite does not.')
_a('BLOCKS_STATIC', 'simplified',
   'Special blocks move or react (WoodCrate falls, floats and breaks; LadderTop lets a climber pass).',
   'All blocks are static. WoodCrate draws its idle frame; LadderTop acts as a one-way block.',
   'A crate never falls or breaks.')
_a('LAYOUT_TILES', 'simplified',
   'Levels are TMX maps with real tile art.',
   'A text layout draws X as the Timber Woman grass/dirt tiles of the swamp tileset (gids 6/7/8 top, 16 below) '
   'and - as a one-way block with the grass top tile.',
   'The look is close to the stage; tile variety is lower.')
_a('BYTE_SORT_INT', 'simplified',
   'MockingByte sorts nests and return positions with a comparator that truncates dst2 differences to Int.',
   'The sim sorts by the exact squared distance.',
   'Only differs when two candidates are within ~1 px^2 of each other.')
_a('ENEMY_NO_FREEZE', 'not ported',
   'Freeze (ice weapon) and frozen animations of MockingByte and MockingBit.',
   'Not simulated.', 'None unless a scenario needs the ice weapon.')
_a('NO_SOUND', 'not ported', 'Sound effects and music.', 'GIFs are silent.', 'None.')
_a('NO_ITEM_DROPS', 'not ported', 'AbstractEnemy.collectDeathEffects may drop an item on death.',
   'No drops.', 'A killed enemy never leaves a health bulb.')
_a('SPEC_ENTITY', 'choreographed',
   'The entity does not exist in Kotlin yet.',
   'Its behavior and numbers come from a spec file (Spec records).',
   'It shows the design intent, not shipped behavior.')
_a('WATER_SIMPLE', 'simplified',
   'WaterRule + the PlayerBody water listener (the whole body): IN_WATER sense, vy = 0 on entry from dry, gravity '
   'WATER_GRAVITY x WATER_GRAVITY_SCALAR, run cap x0.5, A = SWIM with the feet off the ground, splash on entry and '
   'exit, no stick to moving blocks; Water clamps its body to the camera; bubbles (BubbleEmitterComponent).',
   'Same rules per world step with the body rectangle as the listener. No under-water bubbles; the splash on exit is '
   'placed at the water the body just left.',
   'No bubbles rise from a swimmer.')
_a('SWIM_STROKE', 'simplified',
   'PlayerSwim: SWIMMING starts on a new A press while IN_WATER and aButtonTask == SWIM, adds SWIM_VEL_Y to vy, '
   'lasts SWIM_TIMER; JUMP_BOOST enhancement scales it.',
   'Same, without enhancements; the scenario presses A (jump action) for each stroke.',
   'None for the default loadout.')
_a('STUN_SIMPLE', 'simplified',
   'STUN_PLAYER event -> Stuns.onStunPlayerEvent -> StunComponent (bounce (2.5 x -facing, 2), the timer counts '
   'only while the feet are on the ground, controls locked, "stunned" animation).',
   'The same rules, started by the entity that sends the event.',
   'None.')
_a('CAMERA_SHAKE_OFFSET', 'simplified',
   'CameraShake moves camera.position by +(x, y) * PPM, then back, each interval; other camera parts also move the '
   'camera each frame.',
   'The offset is added on top of the follow/pinned position: it alternates between +(x, y) * PPM and 0 each interval.',
   'The shake amplitude reads the same; its phase against other camera moves may differ.')
_a('SPLASH_DECOR', 'simplified',
   'Splash.splashOnWaterSurface: one Splash per tile of the splasher width on the water top; 5 frames x 0.075 s; '
   'cull after 0.375 s.',
   'The same; the splash is drawn at its type\'s priority and alpha.',
   'None.')
_a('BOUNCER_SIMPLE', 'simplified',
   'BouncerRule on BEGIN of the BOUNCER fixture with BODY, FEET, HEAD or SIDE: VelocityAlterator (vy SET, vx ADD 0), '
   'then the RUNNABLE receivers (end swim/slide/air dash, A = air dash out of water); DINK sound.',
   'A bounce when the body plus feet rectangle starts to overlap the bouncer; the same velocity and behavior ends.',
   'None.')
_a('MOVING_BLOCK', 'simplified',
   'A block body moves in Body.process (STATIC bodies move too); FeetBlockRule translates the feet owner by the '
   'block\'s position delta; collisions then push.',
   'The block moves in the same world step before the player\'s contacts; the player is translated by its delta.',
   'Under 1 px of difference at a contact edge.')
_a('ENEMY_BODY_BLOCKS', 'simplified',
   'An enemy body collides with blocks through the WorldSystem handlers and senses FEET_ON_GROUND, '
   'HEAD_TOUCHING_BLOCK and the sides through fixtures.',
   'The feet and head fixture rectangles are tested against the blocks each step; collisions resolve in block order.',
   'Corner cases may differ by a pixel.')
