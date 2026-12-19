"""The game loop of the sim: entities, the order of systems in a frame, the camera, the record of draw items.

Order of a frame (MegamanMaverickGame.createGameEngine: ControllerSystem, BehaviorsSystem, WorldSystem,
CullablesSystem, ..., UpdatablesSystem, AnimationsSystem, SpritesSystem; GameEngine applies spawn and destroy queues at
the start of each update):

1. apply the spawn and destroy queues;
2. `controller(dt)` of each entity (the player's buttons: run, shoot);
3. `behaviors(dt)` (the player's jump);
4. the world steps (StepClock: 2 or 3 fixed steps of 1/150 s): for every entity `pre_step`, then `process` of each
   moving body, then `after_step` (contacts and collision resolution);
5. culling of enemies out of the camera;
6. `update(dt)` (updatables: the state machines);
7. the camera follows its focus (CAMERA_DIRECT);
8. `draw(dt)` of each entity: animation update and draw items.
"""
import math
from dataclasses import dataclass, field
from typing import Any, Optional

from . import physics
from .physics import Rect
from .sources import S

ENTITY_TYPES = {}

WORLD_SOURCES = ['PPM', 'VIEW_WIDTH', 'VIEW_HEIGHT', 'FPS', 'FIXED_STEP', 'DEFAULT_PERFORMANCE',
                 'CAMERA_FOCUS_HEIGHT', 'DEFAULT_PARALLAX_X']
WORLD_APPROX = ['WORLD_SINGLE_PASS', 'NO_INTERPOLATION', 'CAMERA_DIRECT', 'NO_SOUND']

# DrawingSection order (BACKGROUND < PLAYGROUND < FOREGROUND); sprites sort by (section, value, insertion)
PLAYGROUND = 1


def register(name):
    """Class decorator: make an entity class spawnable by its Tiled object name."""
    def deco(cls):
        cls.NAME = name
        ENTITY_TYPES[name] = cls
        return cls
    return deco


class Timer:
    """engine Timer: update adds time; finished at >= duration; just-finished on the update that reaches it;
    time-marked runnables fire once when the time passes their mark."""

    def __init__(self, duration, marks=None):
        self.duration = duration
        self.time = 0.0
        self.just = False
        self.marks = list(marks or [])  # [(time, fn)]
        self._fired = set()

    def reset(self):
        self.time, self.just = 0.0, False
        self._fired = set()
        return self

    def set_to_end(self):
        self.time, self.just = self.duration, False
        self._fired = set(range(len(self.marks)))
        return self

    def update(self, dt):
        was = self.finished()
        self.time = min(self.duration, self.time + dt)
        for i, (t, fn) in enumerate(self.marks):
            if i not in self._fired and self.time >= t:
                self._fired.add(i)
                fn()
        self.just = not was and self.finished()

    def finished(self):
        return self.time >= self.duration


@dataclass
class DrawItem:
    image: Any                 # PIL RGBA frame (art px)
    size: tuple                # drawn size in game px (w, h)
    x: float                   # anchor point in room game px, y up
    y: float
    anchor: str = 'bottom_center'   # or 'center'
    flip_x: bool = False
    rotation: float = 0.0      # degrees, counter-clockwise (libGDX)
    priority: tuple = (PLAYGROUND, 0)
    alpha: float = 1.0
    # a custom pass instead of an image: fn(canvas, placed, to_screen) where `placed` is the list of
    # (DrawItem, sprite image, px, py) drawn before it (see render.py); used for the mud silhouette pass of a plugin
    custom: Any = None
    tint: Any = None           # (r, g, b): every opaque pixel drawn in this color (flat silhouettes, hit flashes)


class Entity:
    """Base of every simulated entity. A subclass names its Kotlin source in its docstring and lists the source and
    approximation ids it relies on in SOURCES and APPROX."""
    NAME = ''
    SOURCES: list = []
    APPROX: list = []
    is_enemy = False
    is_damager = False   # its body hurts the player
    culls_out_of_camera = False

    def __init__(self, world, props=None):
        self.world = world
        self.props = dict(props or {})
        self.body: Optional[physics.Body] = None
        self.dead = False

    # life cycle
    def on_spawn(self):
        pass

    def can_spawn(self):
        return True

    def destroy(self):
        if not self.dead:
            self.dead = True
            self.world._destroy_queue.append(self)

    def on_destroy(self):
        pass

    # frame parts (see the module docstring)
    def controller(self, dt):
        pass

    def behaviors(self, dt):
        pass

    def pre_step(self, dt):
        pass

    def moves(self):
        return self.body is not None and self.body.type != physics.STATIC

    def after_step(self, dt):
        pass

    def update(self, dt):
        pass

    def draw(self, dt):
        return []

    # helpers
    @property
    def ppm(self):
        return self.world.ppm

    def log(self, text):
        self.world.log(f'{self.NAME}: {text}')


class Camera(Rect):
    """CAMERA_DIRECT: center on the focus, clamped to the room."""

    def __init__(self, world):
        ppm = world.ppm
        super().__init__(0, 0, S('VIEW_WIDTH') * ppm, S('VIEW_HEIGHT') * ppm)
        self.world = world
        self.fixed = None
        # engine CameraShake: each interval the position moves by +(x, y) * unit, the next interval back by -(x, y)
        self.shake_dur = Timer(0).set_to_end()
        self.shake_interval = Timer(0).set_to_end()
        self.shake_xy = (0.0, 0.0)
        self.shake_left = False
        self.shake_offset = (0.0, 0.0)

    def start_shake(self, duration, interval, x, y):
        """CameraShake.startShake(duration, interval, shakeX, shakeY); x and y in PPM (the event props), the shaker
        multiplies them by its unit (PPM again)."""
        if not self.shake_dur.finished():
            return   # MegaLevelScreen starts a shake only when the last one is finished
        self.world.touch(['CAM_SHAKE_TOGGLE', 'CAM_SHAKE_UNIT'], ['CAMERA_SHAKE_OFFSET'])
        self.shake_xy = (x, y)
        self.shake_left = False
        self.shake_dur = Timer(duration)
        self.shake_interval = Timer(interval)

    def _shake(self, dt):
        if self.shake_dur.finished():
            self.shake_offset = (0.0, 0.0)
            return
        self.shake_dur.update(dt)
        if self.shake_dur.finished():
            self.shake_offset = (0.0, 0.0)
            return
        self.shake_interval.update(dt)
        if self.shake_interval.finished():
            unit = S('CAM_SHAKE_UNIT')
            sx, sy = self.shake_xy[0] * unit, self.shake_xy[1] * unit
            ox, oy = self.shake_offset
            self.shake_offset = (ox - sx, oy - sy) if self.shake_left else (ox + sx, oy + sy)
            self.shake_interval.reset()
            self.shake_left = not self.shake_left

    def update(self, dt=0.0):
        w = self.world
        if self.fixed is not None:
            cx, cy = self.fixed
        elif w.player is not None:
            b = w.player.body
            cx = b.cx
            cy = b.y + S('CAMERA_FOCUS_HEIGHT') * w.ppm / 2
        else:
            cx, cy = self.w / 2, self.h / 2
        cx = min(max(cx, self.w / 2), max(self.w / 2, w.room_w - self.w / 2))
        cy = min(max(cy, self.h / 2), max(self.h / 2, w.room_h - self.h / 2))
        self._shake(dt)
        self.x, self.y = cx - self.w / 2 + self.shake_offset[0], cy - self.h / 2 + self.shake_offset[1]


@dataclass
class Block:
    """A static block (Block.kt; CollideDownOnlyBlock.kt for one_way)."""
    body: physics.Body
    one_way: bool = False
    name: str = 'Block'
    sprite: Any = None   # (image, size) drawn centered, e.g. WoodCrate
    owner: Any = None    # the entity of a special block (FeetRiseSinkBlock): accepts(entity), hit_by_feet(...)
    delta: tuple = (0.0, 0.0)   # position delta of the last world step (Body.getPositionDelta)


@dataclass
class FrameRecord:
    t: float
    camera: tuple
    items: list = field(default_factory=list)


class World:
    def __init__(self, room_w, room_h):
        self.ppm = S('PPM')
        self.frame_dt = 1.0 / S('FPS')
        self.clock = physics.StepClock(S('FIXED_STEP'), self.frame_dt)
        self.room_w, self.room_h = room_w, room_h
        self.blocks = []
        self.entities = []
        self._spawn_queue = []
        self._destroy_queue = []
        self.player = None
        self.camera = Camera(self)
        self.t = 0.0
        self.frame = 0
        self.events = []
        self.records = []
        self.touched_sources = set(WORLD_SOURCES)
        self.touched_approx = set(WORLD_APPROX)
        self.pending_spawners = []   # (rect, kind, props) waiting for the camera (ENEMY_SPAWN_CAMERA)
        self.static_notes = []

    # ---- bookkeeping ----
    def touch(self, sources=(), approx=()):
        self.touched_sources.update(sources)
        self.touched_approx.update(approx)

    def log(self, text):
        self.events.append((round(self.t, 3), text))

    def add_block(self, x, y, w, h, one_way=False, name='Block', sprite=None):
        b = physics.Body(physics.STATIC, x, y, w, h)
        b.fric_apply_x, b.fric_apply_y = S('BLOCK_FRICTION_X'), S('BLOCK_FRICTION_Y')
        self.blocks.append(Block(b, one_way, name, sprite))
        self.touch(['BLOCK_FRICTION_X', 'BLOCK_FRICTION_Y'] + (['EGG_ONE_WAY_PASS'] if one_way else []))
        return b

    def spawn(self, kind_or_entity, props=None):
        """Queue a spawn (GameEngine applies it at the start of the next frame). Returns the entity."""
        if isinstance(kind_or_entity, Entity):
            e = kind_or_entity
        else:
            if kind_or_entity not in ENTITY_TYPES:
                raise KeyError(f'no entity type {kind_or_entity!r}; known: {sorted(ENTITY_TYPES)}')
            e = ENTITY_TYPES[kind_or_entity](self, props)
        self._spawn_queue.append(e)
        return e

    def spawn_now(self, kind, props=None):
        e = self.spawn(kind, props)
        self._apply_queues()
        return e

    def of_type(self, name):
        return [e for e in self.entities if e.NAME == name and not e.dead]

    def _apply_queues(self):
        for e in self._destroy_queue:
            if e in self.entities:
                self.entities.remove(e)
                e.on_destroy()
        self._destroy_queue.clear()
        queue, self._spawn_queue = self._spawn_queue, []
        for e in queue:
            if not e.can_spawn():
                continue
            self.entities.append(e)
            self.touch(e.SOURCES, e.APPROX)
            e.on_spawn()

    def _check_spawners(self):
        keep = []
        for rect, kind, props in self.pending_spawners:
            if rect.overlaps(self.camera):
                cls = ENTITY_TYPES[kind]
                e = cls(self, props)
                if e.can_spawn():
                    self._spawn_queue.append(e)
                    continue
            keep.append((rect, kind, props))
        self.pending_spawners = keep

    # ---- the frame ----
    def step_frame(self):
        dt = self.frame_dt
        self._check_spawners()
        self._apply_queues()
        live = list(self.entities)
        for e in live:
            e.controller(dt)
        for e in live:
            e.behaviors(dt)
        for _ in range(self.clock.steps()):
            step = self.clock.fixed_step
            live = [e for e in self.entities if not e.dead]
            for e in live:
                e.pre_step(step)
            for e in live:
                if e.moves():
                    physics.process(e.body, step)
            for e in live:
                if not e.dead:
                    e.after_step(step)
        self._cull(dt)
        for e in list(self.entities):
            if not e.dead:
                e.update(dt)
        self.camera.update(dt)
        items = []
        for e in list(self.entities):
            if not e.dead:
                items.extend(e.draw(dt))
        for blk in self.blocks:
            if blk.sprite is not None:
                img, size = blk.sprite
                items.append(DrawItem(img, size, blk.body.cx, blk.body.cy, 'center', priority=(PLAYGROUND, 0)))
        self.records.append(FrameRecord(self.t, (self.camera.x, self.camera.y), items))
        self.t += dt
        self.frame += 1

    def _cull(self, dt):
        for e in self.entities:
            if not e.culls_out_of_camera or e.dead or e.body is None:
                continue
            if e.body.overlaps(self.camera):
                e._cull_time = 0.0
            else:
                e._cull_time = getattr(e, '_cull_time', 0.0) + dt
                if e._cull_time >= getattr(e, 'CULL_TIME', S('ENEMY_CULL_TIME')):
                    e.destroy()

    def run(self, seconds):
        n = int(math.ceil(seconds / self.frame_dt - 1e-9))
        for _ in range(n):
            self.step_frame()


def facing_toward(this_body, target_body):
    """FacingUtils.getPreferredFacingFor, Direction.UP: -1 left, +1 right."""
    if target_body.max_x < this_body.x:
        return -1
    if target_body.x > this_body.max_x:
        return 1
    return -1 if target_body.x < this_body.x else 1
