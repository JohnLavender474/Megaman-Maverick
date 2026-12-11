"""The scenario API and the run: build a world from a scenario, simulate it, write `<name>.gif` and
`<name>.sources.md`.

A scenario is a Python file with a `build(scene)` function (see README.md and scenarios/). Example:

    def build(s):
        s.tmx_room('assets/tiled_maps/tmx/TimberWoman_16x14_v4.tmx', 'room13')
        mm = s.megaman(spawn='5')
        mm.run_to(24.5, at=0.3)
        mm.jump(at=2.0)            # full jump: A held until the jump ends by itself
        mm.jump(at=4.0, hold=0.2)  # short hop: A released after 0.2 s
        mm.shoot(at=5.0)
        s.duration(8)
"""
import importlib.util
import os

from PIL import Image

from . import entities  # noqa: F401  (registers the entity classes)
from . import maps, render
from .approximations import APPROXIMATIONS
from .assets import REPO
from .sources import SOURCES, Spec


class MegamanHandle:
    """Choreography of Mega Man. Times in seconds from the start, x in tiles (room-local, from the left edge)."""

    def __init__(self, scene, entity):
        self.scene, self.e = scene, entity
        self.timeline = []

    def _add(self, text, kind, at, **kw):
        self.timeline.append((at, text))
        self.e.add_action(kind, at, **kw)
        return self

    def run_to(self, x, at):
        """Hold right or left from `at` until the body center passes x (then release: Mega Man stops at once)."""
        return self._add(f'run to x={x}', 'run_to', at, x=x)

    def run(self, direction, at, until=None):
        """Hold 'left' or 'right' from `at` to `until`."""
        return self._add(f'hold {direction} until {until}', 'run', at, direction=direction, until=until)

    def jump(self, at=0.0, hold=None, at_x=None):
        """Press A at `at` (or, with at_x, on the first frame after `at` where the body center passes x = at_x in
        the facing direction). hold=None: keep A held until the jump ends (full height); else release after `hold` s."""
        what = 'jump (full)' if hold is None else f'jump, release A after {hold} s'
        when = f' when x passes {at_x}' if at_x is not None else ''
        return self._add(what + when, 'jump', at, hold=hold, at_x=at_x)

    def shoot(self, at):
        """Fire the buster (B pressed and released)."""
        return self._add('shoot', 'shoot', at)

    def hold(self, button, at, until):
        """Hold another button ('up', 'down') from `at` to `until` (UP doubles a spring bounce)."""
        return self._add(f'hold {button} until {until}', 'hold', at, button=button, until=until)

    def face(self, direction, at):
        return self._add(f'face {direction}', 'face', at, direction=direction)


class Scene:
    def __init__(self, name):
        self.name = name
        self.world = None
        self.info = None
        self.mm = None
        self.seconds = 5.0
        self.fps = 25
        self.captions = []
        self.notes = []

    # ---- map ----
    def tmx_room(self, tmx, room, hard_mode=False):
        path = tmx if os.path.isabs(tmx) else os.path.join(REPO, tmx)
        self.world, self.info = maps.load_tmx(path, room, hard_mode)
        self.info.source = f'{tmx}, room `{room}`'
        return self

    def layout(self, text, background='ForestBKG_v2'):
        self.world, self.info = maps.load_layout(text, background)
        return self

    # ---- actors ----
    def megaman(self, x=None, y=None, spawn=None, facing='right'):
        """Place Mega Man: by a player spawn of the map (`spawn`, e.g. '5' or 'M'), or at x, y (tiles: bottom center)."""
        w = self.world
        if spawn is not None:
            px, py = self.info.player_spawns[spawn]
        else:
            px, py = x * w.ppm, y * w.ppm
        e = w.spawn('Megaman', {'facing': facing})
        w._apply_queues()
        e.body.set_bottom_center(px, py)
        w.player = e
        w.camera.update()
        self.mm = MegamanHandle(self, e)
        return self.mm

    def spawn(self, kind, x, y, w=0.5, h=0.5, **props):
        """Spawn an entity now with a Tiled-style rectangle whose bottom center is (x, y) in tiles."""
        ppm = self.world.ppm
        props = dict(props)
        props['rect'] = (x * ppm - w * ppm / 2, y * ppm, w * ppm, h * ppm)
        return self.world.spawn(kind, props)

    def camera(self, x=None, y=None):
        """Pin the camera center (tiles); default: follow Mega Man."""
        self.world.camera.fixed = (x * self.world.ppm, y * self.world.ppm)

    def duration(self, seconds):
        self.seconds = seconds

    def gif_fps(self, fps):
        self.fps = fps

    def caption(self, text, start=0.0, end=None):
        self.captions.append((start, end, text))

    def note(self, text):
        self.notes.append(text)

    def caption_at(self, t):
        for start, end, text in self.captions:
            if t + 1e-9 >= start and (end is None or t < end):
                return text
        return '' if self.captions else None


def load_scenario(path):
    spec = importlib.util.spec_from_file_location('scenario_' + os.path.basename(path).replace('.', '_'), path)
    mod = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(mod)
    return mod


def run_scenario(path, out_dir, png_every=0, scale=1.0):
    mod = load_scenario(path)
    name = getattr(mod, 'NAME', os.path.splitext(os.path.basename(path))[0])
    scene = Scene(name)
    mod.build(scene)
    return simulate_and_write(scene, out_dir, path, png_every, scale)


def simulate_and_write(scene, out_dir, scenario_path='(in code)', png_every=0, scale=1.0):
    w = scene.world
    w.touch(approx=['CHOREO_INPUT'] if scene.mm else [])
    w.run(scene.seconds)
    os.makedirs(out_dir, exist_ok=True)
    frames = []
    n_out = int(scene.seconds * scene.fps)
    for k in range(n_out):
        t = k / scene.fps
        idx = min(len(w.records) - 1, int(round(t * (1 / w.frame_dt))))
        rec = w.records[idx]
        im = render.render_frame(w, scene.info, rec, scene.caption_at(rec.t))
        if scale != 1.0:
            im = im.resize((int(im.width * scale), int(im.height * scale)), Image.NEAREST)
        frames.append(im)
        if png_every and k % png_every == 0:
            im.save(os.path.join(out_dir, f'{scene.name}_{k:04d}.png'))
    gif_path = os.path.join(out_dir, scene.name + '.gif')
    render.write_gif(gif_path, frames, scene.fps)
    md_path = os.path.join(out_dir, scene.name + '.sources.md')
    with open(md_path, 'w') as f:
        f.write(sidecar(scene, scenario_path))
    return gif_path, md_path


def sidecar(scene, scenario_path):
    w = scene.world
    out = [f'# {scene.name}.gif', '',
           f'- Scenario: `{os.path.relpath(scenario_path, REPO) if os.path.isabs(scenario_path) else scenario_path}`',
           f'- Map: {scene.info.source}',
           f'- Length: {scene.seconds} s, sim at {round(1 / w.frame_dt)} Hz with world steps of '
           f'{w.clock.fixed_step:.6f} s, GIF at {scene.fps} fps, one shared palette',
           '- Motion comes from the ported code (gifkit); Mega Man\'s actions and their times are choreographed.', '']
    for n in scene.notes:
        out.append(f'- Note: {n}')
    out += ['', '## Sources touched', '', '| id | value | units | where | note |', '|---|---|---|---|---|']
    for sid in sorted(w.touched_sources):
        r = SOURCES[sid]
        if isinstance(r, Spec):
            where = f'SPEC, not in code yet: `{r.spec_file}`'
        else:
            where = f'`{r.file.split("/")[-1]}` {r.name}'
        out.append(f'| {sid} | {_fmt(r.value)} | {r.units} | {where} | {r.note} |')
    out += ['', '## Approximations', '', '| id | kind | real code | sim | visible effect |', '|---|---|---|---|---|']
    for aid in sorted(w.touched_approx):
        a = APPROXIMATIONS[aid]
        out.append(f'| {aid} | {a.kind} | {a.real} | {a.sim} | {a.effect} |')
    out += ['', '## Input timeline (choreography)', '']
    if scene.mm:
        for at, text in sorted(scene.mm.timeline, key=lambda p: p[0]):
            out.append(f'- {at:.2f} s: {text}')
    else:
        out.append('- (no Mega Man)')
    out += ['', '## Event log (computed)', '']
    for t, text in w.events:
        out.append(f'- {t:.3f} s: {text}')
    if scene.info.static or scene.info.not_drawn:
        out += ['', '## Map objects not simulated', '']
        for name, x, y in scene.info.static:
            out.append(f'- {name} at ({x:.2f}, {y:.2f}) tiles: still frame (SPRITE_FIRST_FRAME_STATIC)')
        for name, x, y in scene.info.not_drawn:
            out.append(f'- {name} at ({x:.2f}, {y:.2f}) tiles: not drawn')
    return '\n'.join(out) + '\n'


def _fmt(v):
    return f'{v:.6g}' if isinstance(v, float) else str(v)

