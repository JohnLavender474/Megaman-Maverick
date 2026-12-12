"""Mother MockingByte mini boss (spec: specs/mother.md): MotherMockingByte, MotherFeather, PoopGlob, PoopPuddle,
the puddle splatter, the screech rings, and MockingByteCalled (MockingByte + the spec's `wake_on_call`).

Phase-1 loop (mother.md section 4): NEST_IDLE -> SCREECH_TELL -> SCREECH (camera shake, stun, CALL a byte) -> FAN
(move, tell, 3 feathers) -> POOP (move, tell, glob) -> FAN -> GUST (move, tell, push + sweep) -> LAND (move, tell,
DROP 14 tiles/s, LAND: thump + splatter) -> PANT (x1.5 damage) -> RETURN. Phase 2, the intro and the defeat are in
the spec but not played by the GIF.

The poop puddle (mother.md section 5) uses the MUD's friction model (owner: "applies extra friction like mud does"):
x friction SET to the mud's 20/s (bayou_terrain.md; mother.md had 16/s), plus the block's 2.5; no y friction; and the
mother.md jump scalar 0.7 (the mud's y friction 12 only works with the water gravity of the mud, so it has no meaning
on a floor). See POOP_FRICTION_X.

Art: Fable's round-1 frames ($T/art/mother_r1/1x, 96 x 72), drawn at 2 game px per art px (6 x 4.5 tiles; the spec
asked for 64 x 64 frames on 4 x 4 tiles). Poses with no frame yet use the nearest drawn one (MOTHER_ART_GAPS).
"""
import math

import specbase as sb
from specbase import SPEC_MOTHER as SM

from gifkit import physics
from gifkit.assets import Animation
from gifkit.entities.common import Enemy
from gifkit.entities.mocking_byte import MockingByte
from gifkit.sources import S
from gifkit.spec_entity import SpecEntity
from gifkit.world import DrawItem, Entity, PLAYGROUND, Timer, register
from PIL import Image

import bayou

for _id, _v, _sec, _u, _n in (
    ('MOTHER_BODY_W', 2, '3. Body', 'tiles', '2 x 1.75, ABSTRACT'),
    ('MOTHER_BODY_H', 1.75, '3. Body', 'tiles', ''),
    ('MOTHER_HP', 30, '3. Body', 'hp', 'ConstVals.MAX_HEALTH'),
    ('MOTHER_BULLET_DMG', 2, '3. Damage taken', 'hp', 'own table, like ReactorMonkey'),
    ('MOTHER_PANT_SCALAR', 1.5, '3. Damage taken', 'ratio', 'ceil(dmg x 1.5) in PANT: buster 3'),
    ('MOTHER_GLIDE_MIN', 4, '4. glide', 'tiles/s', 'MockingByte HOVER_MIN_SPEED (P1)'),
    ('MOTHER_GLIDE_MAX', 12, '4. glide', 'tiles/s', 'MockingByte HOVER_MAX_SPEED (P1)'),
    ('MOTHER_REACH', 0.25, '4. glide', 'tiles', 'the byte\'s epsilon'),
    ('MOTHER_NEST_IDLE', 0.8, '4. NEST_IDLE', 's', ''),
    ('MOTHER_SCREECH_TELL', 0.7, '4. SCREECH_TELL', 's', ''),
    ('MOTHER_SCREECH', 0.6, '4. SCREECH', 's', ''),
    ('MOTHER_FAN_TELL', 0.5, '4. FAN_TELL', 's', ''),
    ('MOTHER_FAN', 0.3, '4. FAN', 's', ''),
    ('MOTHER_POOP_TELL', 0.4, '4. POOP_TELL', 's', ''),
    ('MOTHER_POOP', 0.3, '4. POOP', 's', ''),
    ('MOTHER_GUST_TELL', 0.4, '4. GUST_TELL', 's', ''),
    ('MOTHER_GUST', 1.2, '4. GUST', 's', ''),
    ('MOTHER_LAND_TELL', 0.6, '4. LAND_TELL', 's', ''),
    ('MOTHER_DROP_SPEED', 14, '4. DROP', 'tiles/s', ''),
    ('MOTHER_LAND', 0.15, '4. LAND', 's', ''),
    ('MOTHER_PANT', 1.2, '4. PANT', 's', ''),
    ('MOTHER_TAKEOFF', 0.2, '4. RETURN', 's', ''),
    ('MOTHER_FAN_EDGE', 2, '4. FAN_MOVE', 'tiles', 'x clamped to [left + 2, right - 2]'),
    ('MOTHER_LAND_EDGE', 1.25, '4. LAND_MOVE', 'tiles', 'x clamped to [left + 1.25, right - 1.25]'),
    ('MOTHER_LAND_SPLAT_HALF', 1.5, '4. LAND', 'tiles', 'splatters puddles overlapping x +- 1.5'),
    ('FEATHER_SPEED', 8, '7. Feathers', 'tiles/s', '= MockingBit.SPEED'),
    ('FEATHER_BODY', 0.5, '7. Feathers', 'tiles', 'sprite 1 tile (16 x 16 art)'),
    ('FEATHER_STICK', 0.5, '7. Feathers', 's', 'stuck in a block, blinking, then gone'),
    ('GLOB_GRAVITY', -22.5, '5. Glob', 'tiles/s^2', 'MockingByteEgg.GRAVITY'),
    ('GLOB_BODY', 0.5, '5. Glob', 'tiles', 'sprite 1 tile'),
    ('PUDDLE_W', 3, '5. Puddle', 'tiles', 'sticky region 3 x 0.25 on the floor'),
    ('PUDDLE_H', 0.25, '5. Puddle', 'tiles', ''),
    ('PUDDLE_EDGE', 1.5, '5. Puddle', 'tiles', 'center clamped to [left + 1.5, right - 1.5]'),
    ('PUDDLE_MAX', 2, '5. Puddle', 'count', 'POOP is skipped at the max'),
    ('POOP_JUMP_SCALAR', 0.7, '5. Stickiness', 'ratio', 'JUMP_VEL x 0.7 for a jump that starts in the puddle'),
    ('POOP_FRICTION_Y', 0, '5. Stickiness', '1/s', 'no y friction'),
    ('SPLAT_JUMPS', 3, '5. Splatter by jumps', 'count', ''),
    ('GUST_SWEEP_TIME', 0.3, '5. Sweep by gust', 's', 'into GUST'),
    ('GUST_SWEEP_RANGE', 4.5, '5. Sweep by gust', 'tiles', 'puddle center within this of her x'),
    ('SWEPT_SPEED', 5, '5. Sweep by gust', 'tiles/s', 'slides away for 0.4 s, blinking'),
    ('SWEPT_DUR', 0.4, '5. Sweep by gust', 's', ''),
    ('SPLATTER_DUR', 0.24, '5. SPLATTER', 's', '+ 5 pieces with the egg-shatter impulses, gravity -22.5'),
    ('GUST_PUSH', 3, '8. Gust', 'tiles/s', 'players in the 10 x 4 box are pushed away from her x'),
    ('GUST_BOX_W', 10, '8. Gust', 'tiles', ''),
    ('GUST_BOX_H', 4, '8. Gust', 'tiles', ''),
    ('CALL_PER_SCREECH', 1, '6. CALL', 'count', 'P1'),
):
    sb.sp(_id, _v, SM, _sec, _u, _n)
sb.sp('POOP_FRICTION_X', 20, sb.SPEC_BAYOU, '1. Mud (MUD_FRICTION_X), per the owner: the poop sticks "like mud does"',
      '1/s', 'SET each step while the feet touch the puddle (+2.5 of the floor); mother.md 5 had 16')
sb.approx('MOTHER_ART_GAPS', 'simplified',
          'mother.md section 12: screech_tell, fan_tell, poop_tell, gust, land_tell, drop, land, pant, takeoff frames.',
          'Round-1 art has perch, fly, screech, throw, poop and hurt: tells use the fly/perch frame with a white flash '
          'on every other 0.1 s, GUST flaps the two fly frames at 0.06 s, DROP/LAND use fly 2, PANT uses hurt. The '
          'puddle stages SPLASHED/THIN are the puddle art with holes cut in it.',
          'Those poses are stand-ins.')
sb.approx('GUST_PUSH_SIMPLE', 'simplified', 'A VELOCITY_ALTERATION fixture (StormPush) pushes players in the gust box.',
          'Each world step a player whose body overlaps the box is moved 3 tiles/s away from her x.',
          'The push reads the same; it does not stack with the run the way a velocity alteration might.')
sb.approx('CALL_NEST_CHOICE', 'choreographed', 'mother.md 6: CALL wakes a sleeping byte, else spawns one in an empty nest.',
          'With no byte, the new byte goes into the empty nest farthest from the player (the fairer pick).',
          'The spec does not say which empty nest; this is a choice.')

ART = 'mother_r1/1x/'
DIRS = {(1, 0): 'e', (1, 1): 'ne', (0, 1): 'n', (-1, 1): 'nw', (-1, 0): 'w', (-1, -1): 'sw', (0, -1): 's',
        (1, -1): 'se'}


def _flash(img):
    w = Image.new('RGBA', img.size, (252, 252, 252, 255))
    w.putalpha(img.getchannel('A'))
    return w


@register('MockingByteCalled')
class MockingByteCalled(MockingByte, SpecEntity):
    """MockingByte with the spec's `wake_on_call` (mother.md section 6): SLEEP ignores AWAKEN_RADIUS and wakes only by
    call(). The rest is the real MockingByte port."""
    SPEC_FILE = SM
    SOURCES = MockingByte.SOURCES
    APPROX = MockingByte.APPROX

    def can_spawn(self):
        alive = [e for e in self.world.entities if isinstance(e, MockingByte) and not e.dead]
        return len(alive) < S('MBY_MAX_SPAWNED')

    _calling = False

    def call(self):
        if self.state == 'SLEEP':
            self._calling = True
            self.next()
            self._calling = False

    def next(self):
        if self.state == 'SLEEP' and not self._calling:
            return    # wake_on_call: the AWAKEN_RADIUS check of SLEEP does nothing
        super().next()

    def update(self, dt):
        if self.state == 'SLEEP':
            nest = self.get_nest()
            if nest is not None:
                nest.owner, nest.hidden = self, True
                self.body.set_bottom_center(*nest.position)
            self.update_damage(dt)
            return
        super().update(dt)


@register('MotherFeather')
class MotherFeather(SpecEntity):
    """MotherFeather (spec: mother.md section 7): 8 tiles/s in a 45-degree direction; sticks 0.5 s in a block."""
    SPEC_FILE = SM
    SOURCES = ['FEATHER_SPEED', 'FEATHER_BODY', 'FEATHER_STICK']
    is_damager = True
    culls_out_of_camera = True
    CULL_TIME = 0.0

    def on_spawn(self):
        ppm = self.ppm
        dx, dy = self.props['dir']
        n = math.hypot(dx, dy)
        b = physics.Body(physics.ABSTRACT, 0, 0, S('FEATHER_BODY') * ppm, S('FEATHER_BODY') * ppm)
        b.set_center(self.props['x'], self.props['y'])
        b.apply_fric_x = b.apply_fric_y = False
        b.vx, b.vy = dx / n * S('FEATHER_SPEED') * ppm, dy / n * S('FEATHER_SPEED') * ppm
        self.body = b
        self.img = sb.png(ART + f'feather_{DIRS[(dx, dy)]}.png')
        self.stuck = None

    def on_damage_inflicted(self, player):
        self.destroy()

    def after_step(self, dt):
        if self.stuck is not None:
            return
        for blk in self.world.blocks:
            if not blk.one_way and blk.body.overlaps(self.body) and blk.name != 'MudSurface':
                self.body.vx = self.body.vy = 0.0
                self.stuck = Timer(S('FEATHER_STICK'))
                self.is_damager = False
                return

    def update(self, dt):
        if self.stuck is not None:
            self.stuck.update(dt)
            if self.stuck.finished():
                self.destroy()

    def draw(self, dt):
        if self.stuck is not None and int(self.stuck.time / 0.05) % 2:
            return []
        return [DrawItem(self.img, (self.ppm, self.ppm), self.body.cx, self.body.cy, 'center',
                         priority=(PLAYGROUND, 5))]


@register('PoopGlob')
class PoopGlob(SpecEntity):
    """PoopGlob (spec: mother.md section 5): v0 = 0, gravity -22.5; on the `ground` block: a puddle; on a player:
    damage and a splatter, no puddle; on any other block: a splatter."""
    SPEC_FILE = SM
    SOURCES = ['GLOB_GRAVITY', 'GLOB_BODY']
    is_damager = True

    def on_spawn(self):
        ppm = self.ppm
        b = physics.Body(physics.ABSTRACT, 0, 0, S('GLOB_BODY') * ppm, S('GLOB_BODY') * ppm)
        b.set_center(self.props['x'], self.props['y'])
        b.gy = S('GLOB_GRAVITY') * ppm
        b.apply_fric_x = b.apply_fric_y = False
        self.body = b
        self.img = sb.png(ART + 'poop_1_blob.png')

    def on_damage_inflicted(self, player):
        self.world.spawn('PoopSplatter', {'x': self.body.cx, 'y': self.body.y})
        self.destroy()

    def after_step(self, dt):
        ground = self.props['ground']
        for blk in self.world.blocks:
            if blk.one_way or not blk.body.overlaps(self.body):
                continue
            if blk.body is ground:
                m = self.props['mother']
                self.log(f'lands at x={self.body.cx / self.ppm:.2f}')
                m.glob_landed(self.body.cx)
            else:
                self.world.spawn('PoopSplatter', {'x': self.body.cx, 'y': self.body.y})
            self.destroy()
            return

    def draw(self, dt):
        return [DrawItem(self.img, (self.ppm, self.ppm), self.body.cx, self.body.cy, 'center',
                         priority=(PLAYGROUND, 5))]


@register('PoopSplatter')
class PoopSplatter(SpecEntity):
    """SPLATTER (spec: mother.md section 5): 0.24 s burst + 5 harmless pieces with the egg-shatter impulses."""
    SPEC_FILE = SM
    SOURCES = ['SPLATTER_DUR', 'EGG_PIECE_IMPULSES', 'EGG_PIECE_GRAVITY']

    def on_spawn(self):
        self.timer = Timer(S('SPLATTER_DUR'))
        self.img = sb.png(ART + 'poop_3_splatter.png')
        from gifkit.entities.mocking_byte_egg import IMPULSES
        ppm = self.ppm
        self.pieces = [[self.props['x'], self.props['y'] + 0.25 * ppm, ix * ppm, iy * ppm] for ix, iy in IMPULSES]
        blobs = self.img.crop((0, 0, 48, 9))
        self.piece_imgs = [blobs.crop((x, 0, x + 8, 9)) for x in (2, 10, 20, 30, 38)]
        self.age = 0.0

    def update(self, dt):
        self.timer.update(dt)
        self.age += dt
        for p in self.pieces:
            p[3] += S('EGG_PIECE_GRAVITY') * self.ppm * dt
            p[0] += p[2] * dt
            p[1] += p[3] * dt
        if self.age > 1.0:
            self.destroy()

    def draw(self, dt):
        out = []
        if not self.timer.finished():
            out.append(DrawItem(self.img, (96, 32), self.props['x'], self.props['y'], priority=(PLAYGROUND, 6)))
        for (x, y, _, _), im in zip(self.pieces, self.piece_imgs):
            out.append(DrawItem(im, (16, 18), x, y, 'center', priority=(PLAYGROUND, 6)))
        return out


@register('PoopPuddle')
class PoopPuddle(SpecEntity):
    """PoopPuddle (spec: mother.md section 5): a 3 x 0.25 sticky region on the floor. A player whose feet touch it
    gets the mud's x friction (set) and a 0.7 jump; 3 jumps that start in it splatter it; a gust sweeps it; her
    landing splatters it. Drawn in front of players so the goo covers the boots."""
    SPEC_FILE = SM
    SOURCES = ['PUDDLE_W', 'PUDDLE_H', 'PUDDLE_EDGE', 'PUDDLE_MAX', 'POOP_JUMP_SCALAR', 'POOP_FRICTION_X',
               'POOP_FRICTION_Y', 'SPLAT_JUMPS', 'SWEPT_SPEED', 'SWEPT_DUR', 'BLOCK_FRICTION_X']

    def on_spawn(self):
        ppm = self.ppm
        w, h = S('PUDDLE_W') * ppm, S('PUDDLE_H') * ppm
        self.body = physics.Body(physics.ABSTRACT, self.props['x'] - w / 2, self.props['y'], w, h)
        self.stage = 0           # FULL, SPLASHED, THIN
        self.jumps = 0
        self.feet_in = False
        self._feet_last = False
        self._was_jumping = False
        self.swept = None
        self.sweep_dir = 1
        base = sb.png(ART + 'poop_2_puddle.png')
        self.imgs = [base, self._holes(base, 1), self._holes(base, 2)]
        self.log(f'puddle at x={self.body.cx / ppm:.2f}')

    @staticmethod
    def _holes(img, n):
        im = img.copy()
        px = im.load()
        for x in range(im.width):
            if (x // 4) % (4 - n) == 0 or (n == 2 and x % 6 < 2):
                for y in range(im.height):
                    px[x, y] = (0, 0, 0, 0)
        return im

    def moves(self):
        return self.swept is not None

    @property
    def sticky(self):
        return self.swept is None and not self.dead

    def affect_player(self, mm, step):
        """The sticky contact rule (FeetStickyRule, spec), shared with the mud: x friction SET, no y friction."""
        ppm = self.ppm
        fw = S('PB_FEET_SIZE') * ppm
        feet = physics.Rect(mm.body.cx - fw / 2, mm.body.y - 0.125 * ppm, fw, 0.25 * ppm)
        self.feet_in = self.sticky and feet.overlaps(self.body) and mm.on_ground
        if self.feet_in:
            mm.body.fric_x = S('POOP_FRICTION_X')
            mm.body.fric_y = S('POOP_FRICTION_Y')
            mm.jump_scalar = S('POOP_JUMP_SCALAR')

    def update(self, dt):
        mm = self.world.player
        if self.swept is not None:
            self.swept.update(dt)
            self.body.vx = S('SWEPT_SPEED') * self.ppm * self.sweep_dir
            if self.swept.finished():
                self.destroy()
            return
        if mm.jumping and not self._was_jumping and self._feet_last:
            self.jumps += 1
            self.stage = min(2, self.jumps)
            self.log(f'jump {self.jumps} out of the puddle')
            if self.jumps >= S('SPLAT_JUMPS'):
                self.splatter()
        self._was_jumping = mm.jumping
        self._feet_last = self.feet_in

    def sweep(self, from_x):
        self.sweep_dir = 1 if self.body.cx > from_x else -1
        self.swept = Timer(S('SWEPT_DUR'))
        self.log('swept by the gust')

    def splatter(self):
        if self.dead:
            return
        self.log('splatters')
        self.world.spawn('PoopSplatter', {'x': self.body.cx, 'y': self.body.y})
        self.destroy()

    def draw(self, dt):
        if self.swept is not None and int(self.swept.time / 0.05) % 2:
            return []
        b = self.body
        return [DrawItem(self.imgs[self.stage], (b.w, 16), b.cx, b.y, priority=(PLAYGROUND, 2))]


@register('ScreechWave')
class ScreechWave(Entity):
    """Screech rings (mother.md section 12; art screech_wave_1..3): three arcs grow from the beak, 0.08 s each."""
    APPROX = ['MOTHER_ART_GAPS']

    def on_spawn(self):
        self.imgs = [sb.png(ART + f'screech_wave_{i}.png') for i in (1, 2, 3)]
        self.t = 0.0

    def update(self, dt):
        self.t += dt
        if self.t >= 0.6:
            self.destroy()

    def draw(self, dt):
        p, ppm = self.props, self.ppm
        out = []
        for k in range(3):
            age = self.t - k * 0.08
            if age < 0:
                continue
            i = min(2, int(age / 0.08))
            im = self.imgs[i]
            d = (1.0 + age * 6) * ppm
            out.append(DrawItem(im, (im.width * 2, im.height * 2), p['x'] + d * p['facing'], p['y'], 'center',
                                flip_x=p['facing'] > 0, priority=(PLAYGROUND, 8)))
        return out


@register('MotherMockingByte')
class MotherMockingByte(Enemy, SpecEntity):
    """Mother MockingByte (spec: specs/mother.md). Props: `nest_point`, `high_y`, `low_y`, `left`, `right` (room
    game px), `ground` (the floor block body), `nests` (the two MockingByteNest entities)."""
    SPEC_FILE = SM
    SOURCES = [k for k in sb.SOURCES if k.startswith(('MOTHER_', 'CALL_', 'GUST_'))] + [
        'MINI_BOSS_DMG_DURATION', 'MOONHEAD_SHAKE_DUR', 'MOONHEAD_SHAKE_INTERVAL', 'MOONHEAD_SHAKE_X',
        'MOONHEAD_SHAKE_Y', 'MOONHEAD_STUN_DUR']
    APPROX = ['MOTHER_ART_GAPS', 'GUST_PUSH_SIMPLE', 'CALL_NEST_CHOICE', 'DAMAGE_SIMPLE']
    culls_out_of_camera = False
    LOOP = ['NEST_IDLE', 'SCREECH_TELL', 'SCREECH', 'FAN_MOVE', 'FAN_TELL', 'FAN', 'POOP_MOVE', 'POOP_TELL', 'POOP',
            'FAN_MOVE', 'FAN_TELL', 'FAN', 'GUST_MOVE', 'GUST_TELL', 'GUST', 'LAND_MOVE', 'LAND_TELL', 'DROP', 'LAND',
            'PANT', 'TAKEOFF', 'RETURN']

    def on_spawn(self):
        ppm = self.ppm
        self.hp = S('MOTHER_HP')
        self.dmg_timer = Timer(S('MINI_BOSS_DMG_DURATION')).set_to_end()
        b = physics.Body(physics.ABSTRACT, 0, 0, S('MOTHER_BODY_W') * ppm, S('MOTHER_BODY_H') * ppm)
        b.apply_fric_x = b.apply_fric_y = False
        b.set_bottom_center(*self.props['nest_point'])
        self.body = b
        self.i = 0
        self.state = None
        self.t = 0.0
        self.facing = -1
        self.puddles = []
        self.start = self.target = (b.cx, b.cy)
        self.swept_done = False
        a = lambda *names: [sb.png(ART + n + '.png') for n in names]  # noqa: E731
        self.frames = {'perch': a('mother_perch_1', 'mother_perch_2'), 'fly': a('mother_fly_1', 'mother_fly_2'),
                       'screech': a('mother_screech_1', 'mother_screech_2'), 'throw': a('mother_throw'),
                       'poop': a('mother_poop'), 'hurt': a('mother_hurt')}
        self.nest_img = sb.png(ART + 'nest_big.png')
        self.anim_t = 0.0
        self.enter(self.LOOP[0])

    # ---- helpers ----
    def player(self):
        return self.world.player

    def take_damage(self, amount, by=None):
        if not self.dmg_timer.finished():
            return False
        dmg = S('MOTHER_BULLET_DMG')
        if self.state == 'PANT':
            dmg = math.ceil(dmg * S('MOTHER_PANT_SCALAR'))
        self.hp -= dmg
        self.dmg_timer.reset()
        self.log(f'takes {dmg} ({self.state})')
        return True

    def glide_to(self, x, y_bottom):
        b = self.body
        self.start = (b.cx, b.cy)
        self.target = (x, y_bottom + b.h / 2)

    def _glide(self):
        """MockingByte.getSmoothSpeedByMidpointDist with the HOVER speeds; ends within 0.25 tiles."""
        b, ppm = self.body, self.ppm
        sx, sy = self.start
        tx, ty = self.target
        mx, my = (sx + tx) / 2, (sy + ty) / 2
        md = math.dist((tx, ty), (mx, my))
        sc = 0.5 if md == 0 else (md - math.dist((b.cx, b.cy), (mx, my))) / md
        if sc < 0:
            sc = 0.5
        speed = (S('MOTHER_GLIDE_MIN') + (S('MOTHER_GLIDE_MAX') - S('MOTHER_GLIDE_MIN')) * sc) * ppm
        dx, dy = tx - sx, ty - sy
        n = math.hypot(dx, dy) or 1
        b.vx, b.vy = dx / n * speed, dy / n * speed
        eps = S('MOTHER_REACH') * ppm
        return abs(b.cx - tx) <= eps and abs(b.cy - ty) <= eps

    def clamp_x(self, x, edge):
        return min(max(x, self.props['left'] + edge * self.ppm), self.props['right'] - edge * self.ppm)

    def glob_falling(self):
        return any(e.NAME == 'PoopGlob' and not e.dead for e in self.world.entities)

    def live_puddles(self):
        return [p for p in self.world.entities if p.NAME == 'PoopPuddle' and not p.dead and p.swept is None]

    def enter(self, s):
        if self.state is not None:
            self.log(f'{self.state} -> {s} at ({self.body.cx / self.ppm:.2f}, {self.body.y / self.ppm:.2f})')
        self.state, self.t, self.anim_t = s, 0.0, 0.0
        b, ppm, mm, p = self.body, self.ppm, self.player(), self.props
        b.vx = b.vy = 0.0
        if s not in ('DROP',):
            self.facing = 1 if mm.body.cx > b.cx else -1
        if s == 'FAN_MOVE':
            self.glide_to(self.clamp_x(mm.body.cx, S('MOTHER_FAN_EDGE')), p['high_y'])
        elif s == 'POOP_MOVE':
            if len(self.live_puddles()) >= S('PUDDLE_MAX'):
                self.i = self.LOOP.index('POOP') + 1
                self.enter(self.LOOP[self.i])
                return
            self.glide_to(self.clamp_x(mm.body.cx, 1.0), p['high_y'])
        elif s == 'GUST_MOVE':
            pud = sorted(self.live_puddles(), key=lambda q: abs(q.body.cx - b.cx))
            x = pud[0].body.cx if pud else (p['left'] + p['right']) / 2
            self.glide_to(self.clamp_x(x, 2.0), p['low_y'])
            self.swept_done = False
        elif s == 'LAND_MOVE':
            self.glide_to(self.clamp_x(mm.body.cx, S('MOTHER_LAND_EDGE')), p['high_y'])
        elif s == 'RETURN':
            self.glide_to(*p['nest_point'])
        elif s == 'SCREECH':
            self._screech()
        elif s == 'FAN':
            self._fan()
        elif s == 'POOP':
            self.world.spawn('PoopGlob', {'x': b.cx, 'y': b.y, 'ground': p['ground'], 'mother': self})
            self.log('drops a poop glob')
        elif s == 'LAND':
            self._land()

    def advance(self):
        self.i = (self.i + 1) % len(self.LOOP)
        self.enter(self.LOOP[self.i])

    def _screech(self):
        w, ppm = self.world, self.ppm
        w.camera.start_shake(S('MOONHEAD_SHAKE_DUR'), S('MOONHEAD_SHAKE_INTERVAL'), S('MOONHEAD_SHAKE_X') * ppm,
                             S('MOONHEAD_SHAKE_Y') * ppm)
        self.player().stun(S('MOONHEAD_STUN_DUR'), if_on_surface=True)
        b = self.body
        w.spawn('ScreechWave', {'x': b.cx + 1.2 * ppm * self.facing, 'y': b.cy + 1.2 * ppm, 'facing': self.facing})
        # CALL: a sleeping byte in a nest, else a new byte in the empty nest nearest the player
        nests = self.props['nests']
        for n in nests:
            if n.owner is not None and getattr(n.owner, 'state', '') == 'SLEEP':
                n.owner.call()
                self.log('calls the byte in its nest')
                return
        mm = self.player().body
        free = sorted([n for n in nests if n.owner is None], key=lambda n: -abs(n.position[0] - mm.cx))
        if free:
            n = free[0]
            x, y = n.position
            byte = w.spawn('MockingByteCalled', {'rect': (x - 16, y, 32, 32), 'nest': n.id})
            byte._call_on_spawn = True
            self.log(f'calls a new byte into the nest at x={x / ppm:.2f}')

    def _fan(self):
        b, mm = self.body, self.player().body
        ang = math.atan2(mm.cy - b.cy, mm.cx - b.cx)
        k = round(ang / (math.pi / 4))
        for d in (k - 1, k, k + 1):
            dx, dy = round(math.cos(d * math.pi / 4)), round(math.sin(d * math.pi / 4))
            if dy > 0:
                continue   # directions that point up from the high line are dropped
            self.world.spawn('MotherFeather', {'x': b.cx, 'y': b.cy, 'dir': (dx, dy)})
        self.log('feather fan')

    def _land(self):
        ppm = self.ppm
        self.world.camera.start_shake(S('MOONHEAD_SHAKE_DUR'), S('MOONHEAD_SHAKE_INTERVAL'),
                                      S('MOONHEAD_SHAKE_X') * ppm, S('MOONHEAD_SHAKE_Y') * ppm)
        half = S('MOTHER_LAND_SPLAT_HALF') * ppm
        for pud in self.live_puddles():
            if pud.body.max_x > self.body.cx - half and pud.body.x < self.body.cx + half:
                pud.splatter()
        self.log('lands: thump')

    def glob_landed(self, x):
        ppm = self.ppm
        x = min(max(x, self.props['left'] + S('PUDDLE_EDGE') * ppm), self.props['right'] - S('PUDDLE_EDGE') * ppm)
        y = self.props['ground'].max_y
        for pud in self.live_puddles():
            if abs(pud.body.cx - x) < S('PUDDLE_W') * ppm:
                pud.stage, pud.jumps = 0, 0
                self.log('the glob refills a puddle')
                return
        self.world.spawn('PoopPuddle', {'x': x, 'y': y})

    def update(self, dt):
        self.dmg_timer.update(dt)
        self.t += dt
        self.anim_t += dt
        b, ppm, s = self.body, self.ppm, self.state
        for e in self.world.entities:
            if getattr(e, '_call_on_spawn', False) and e.state == 'SLEEP':
                e._call_on_spawn = False
                e.call()
        timed = {'NEST_IDLE': 'MOTHER_NEST_IDLE', 'SCREECH_TELL': 'MOTHER_SCREECH_TELL', 'SCREECH': 'MOTHER_SCREECH',
                 'FAN_TELL': 'MOTHER_FAN_TELL', 'FAN': 'MOTHER_FAN', 'POOP_TELL': 'MOTHER_POOP_TELL',
                 'POOP': 'MOTHER_POOP', 'GUST_TELL': 'MOTHER_GUST_TELL', 'GUST': 'MOTHER_GUST',
                 'LAND_TELL': 'MOTHER_LAND_TELL', 'LAND': 'MOTHER_LAND', 'PANT': 'MOTHER_PANT',
                 'TAKEOFF': 'MOTHER_TAKEOFF'}
        if s in ('FAN_MOVE', 'POOP_MOVE', 'GUST_MOVE', 'LAND_MOVE', 'RETURN'):
            self.facing = 1 if self.player().body.cx > b.cx else -1
            if self._glide():
                b.vx = b.vy = 0.0
                b.set_center(*self.target)
                if self.glob_falling() and self.LOOP[(self.i + 1) % len(self.LOOP)] in ('FAN_TELL', 'GUST_TELL'):
                    return   # fairness: no new move while a glob falls
                self.advance()
            return
        if s == 'DROP':
            b.vy = -S('MOTHER_DROP_SPEED') * ppm
            if b.y <= self.props['ground'].max_y:
                b.y = self.props['ground'].max_y
                b.vy = 0.0
                self.advance()
            return
        if s == 'TAKEOFF':
            b.vy = 3 * ppm
        if s == 'GUST' and self.t >= S('GUST_SWEEP_TIME') and not self.swept_done:
            self.swept_done = True
            for pud in self.live_puddles():
                if abs(pud.body.cx - b.cx) <= S('GUST_SWEEP_RANGE') * ppm:
                    pud.sweep(b.cx)
        if s in timed and self.t >= S(timed[s]):
            if s == 'NEST_IDLE' and self.glob_falling():
                return
            self.advance()

    def affect_player(self, mm, step):
        """The gust push field (mother.md 8): 10 x 4 tiles from the floor, centered on her x."""
        if self.state != 'GUST':
            return
        ppm, b = self.ppm, self.body
        w, h = S('GUST_BOX_W') * ppm, S('GUST_BOX_H') * ppm
        box = physics.Rect(b.cx - w / 2, self.props['ground'].max_y, w, h)
        if box.overlaps(mm.body):
            mm.body.x += S('GUST_PUSH') * ppm * step * (1 if mm.body.cx > b.cx else -1)

    # ---- art ----
    def _frame(self):
        s, t = self.state, self.anim_t
        f = self.frames
        flash = int(t / 0.1) % 2 == 1
        if s in ('NEST_IDLE',):
            return f['perch'][int(t / 0.3) % 2], True
        if s == 'SCREECH_TELL':
            return f['perch'][1], True
        if s == 'SCREECH':
            return f['screech'][int(t / 0.08) % 2], False
        if s in ('FAN_TELL', 'LAND_TELL'):
            im = f['fly'][0]
            return (_flash(im) if flash else im), False
        if s == 'FAN':
            return f['throw'][0], False
        if s == 'POOP_TELL':
            return f['fly'][int(t / 0.1) % 2], False
        if s == 'POOP':
            return f['poop'][0], False
        if s in ('GUST', 'GUST_TELL'):
            return f['fly'][int(t / 0.06) % 2] if s == 'GUST' else f['fly'][0], False
        if s in ('DROP', 'LAND'):
            return f['fly'][1], False
        if s == 'PANT':
            return f['hurt'][0], False
        return f['fly'][int(t / 0.16) % 2], False

    def draw(self, dt):
        ppm, b = self.ppm, self.body
        nx, ny = self.props['nest_point']
        out = [DrawItem(self.nest_img, (128, 32), nx, ny - ppm, priority=(PLAYGROUND, -1))]
        if not self.dmg_timer.finished() and int(self.dmg_timer.time / 0.05) % 2 == 0:
            return out
        img, perched = self._frame()
        y = b.y - (ppm if perched else 0)    # the perch frames hold their own nest under her feet
        out.append(DrawItem(img, (img.width * 2, img.height * 2), b.cx, y, flip_x=self.facing > 0,
                            priority=(PLAYGROUND, 3)))
        return out
