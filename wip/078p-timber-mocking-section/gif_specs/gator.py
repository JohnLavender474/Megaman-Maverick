"""Gator (spec: specs/gator.md): a robot alligator that snores, startles awake, crawls, snaps, curls into a wheel
and spins, bounces off walls, lies dizzy (belly weak spot), and in mud lurks, leaps at players above it and climbs
out on a low bank.

State machine (gator.md section 3): SLEEP / LURK_SLEEP -> STARTLE -> CRAWL | LURK; CRAWL -> OPEN_JAWS -> SNAP ->
RECOVER -> CRAWL; CRAWL -> CURL -> SPIN -> DIZZY -> CRAWL; LURK -> SUBMERGE -> LEAP -> LURK; LURK -> CLIMB_OUT ->
CRAWL; LURK -> CURL (in mud) -> SPIN (torpedo, pinned) -> LURK. Normal difficulty. Frozen states are not shown.

Art: Fable's round-1 poses ($T/art/gator_r1/poses/1x, 48 x 32 frames on 3 x 2 tiles, spin 24 x 24 on 1.5 tiles,
Z 8 x 8). Poses with no art yet use the nearest drawn pose (GATOR_ART_GAPS).
"""
import math

import specbase as sb
from specbase import SPEC_GATOR as SG

from gifkit import physics
from gifkit.assets import Animation
from gifkit.entities.common import Enemy, block_contacts
from gifkit.sources import S
from gifkit.spec_entity import SpecEntity
from gifkit.world import DrawItem, PLAYGROUND, Timer, register
from PIL import Image, ImageDraw

import bayou

for _id, _v, _sec, _u, _n in (
    ('GATOR_WAKE_RADIUS', 4, '3. Wake triggers', 'tiles', 'half MockingByte.AWAKEN_RADIUS'),
    ('GATOR_NOISE_RANGE', 8, '3. Wake triggers', 'tiles', 'a player shooting toward it within this wakes it'),
    ('GATOR_STARTLE_DUR', 0.6, '3. State table (STARTLE)', 's', ''),
    ('GATOR_STARTLE_HOP', 6, '3. State table (STARTLE)', 'tiles/s', 'vy once, on land'),
    ('GATOR_CRAWL_SPEED', 2.5, '3. State table (CRAWL)', 'tiles/s', 'SuctionRoller.VEL_X'),
    ('GATOR_CRAWL_TIMER', 1.5, '3. State table (CRAWL)', 's', ''),
    ('GATOR_CURL_MIN_DX', 3, '3. State table (CRAWL)', 'tiles', 'no spin closer than this'),
    ('GATOR_SNAP_DX', 2.5, '3. State table (OPEN_JAWS)', 'tiles', 'snap box ahead of the snout'),
    ('GATOR_SNAP_DY', 1.5, '3. State table (OPEN_JAWS)', 'tiles', ''),
    ('GATOR_OPEN_JAWS_DUR', 0.4, '3. State table (OPEN_JAWS)', 's', ''),
    ('GATOR_SNAP_DUR', 0.15, '3. State table (SNAP)', 's', ''),
    ('GATOR_SNAP_SPEED', 6.67, '3. State table (SNAP)', 'tiles/s', 'lunge 1 tile'),
    ('GATOR_RECOVER_DUR', 0.5, '3. State table (RECOVER)', 's', ''),
    ('GATOR_CURL_DUR', 0.5, '3. State table (CURL)', 's', ''),
    ('GATOR_SPIN_SPEED', 8, '3. State table (SPIN)', 'tiles/s',
     'land; vs Mega Man\'s real ground run of about 4.4 tiles/s (friction), not 6 as the spec assumes'),
    ('GATOR_SPIN_MUD_SPEED', 6, '3. State table (SPIN)', 'tiles/s', 'torpedo in mud'),
    ('GATOR_SPIN_MAX', 2.0, '3. State table (SPIN)', 's', ''),
    ('GATOR_BOUNCE_VY', 4, '3. State table (SPIN)', 'tiles/s', 'wall bounce hop'),
    ('GATOR_BOUNCES', 1, '3. State table (SPIN)', 'count', 'normal mode'),
    ('GATOR_DIZZY_DUR', 1.0, '3. State table (DIZZY)', 's', ''),
    ('GATOR_DIZZY_BULLET', 10, '2. Damage it takes, by state', 'hp', 'belly weak spot: 3 shots'),
    ('GATOR_LURK_SPEED', 2.0, '3. State table (LURK)', 'tiles/s', ''),
    ('GATOR_PIN_TOP', 0.375, '3. State table', 'tiles', 'pinned: body top = mud surface + 0.375'),
    ('GATOR_SUBMERGE_DUR', 0.5, '3. State table (SUBMERGE)', 's', ''),
    ('GATOR_LEAP_MIN', 1.5, '3. State table (LEAP)', 'tiles', 'h clamped 1.5..4'),
    ('GATOR_LEAP_MAX', 4, '3. State table (LEAP)', 'tiles', ''),
    ('GATOR_LEAP_COOLDOWN', 1.0, '3. State table (LEAP)', 's', ''),
    ('GATOR_CLIMB_VX', 1.5, '3. State table (CLIMB_OUT)', 'tiles/s', 'vy +8 once (CanonHopper.JUMP_Y)'),
    ('GATOR_GRAVITY', -22.5, '3. State table', 'tiles/s^2', 'air; CanonHopper.GRAVITY'),
    ('GATOR_GROUND_GRAVITY', -1.5, '3. State table', 'tiles/s^2', 'ground; CanonHopper.GROUND_GRAVITY'),
    ('GATOR_BODY_W', 2, '2. Body, sprite, damage', 'tiles', 'land body 2 x 1'),
    ('GATOR_WHEEL', 1.25, '2. Body, sprite, damage', 'tiles', 'CURL/SPIN body 1.25 x 1.25'),
    ('GATOR_SPRITE_W', 3, '2. Body, sprite, damage', 'tiles', '3 x 2 tiles, 48 x 32 art'),
    ('GATOR_OVERHEAD_UP', 1.5, '2. Body, sprite, damage', 'tiles', 'overhead sprite above the top-center toward the snout'),
    ('GATOR_ANIM_SLEEP', 0.8, '8. Art list (sleep)', 's', '0.8 then 0.6'),
    ('GATOR_ANIM_CRAWL', 0.1, '8. Art list (crawl)', 's', ''),
    ('GATOR_ANIM_SPIN', 0.05, '8. Art list (spin)', 's', '4 frames'),
    ('GATOR_ANIM_ZZZ', 0.3, '8. Art list (overhead zzz)', 's', '3 frames'),
):
    sb.sp(_id, _v, SG, _sec, _u, _n)
sb.approx('GATOR_ART_GAPS', 'simplified', 'gator.md section 8: curl, snap, recover, dizzy, lurk, leap, climb_out, '
          'alert and stars frames.',
          'Round-1 art has sleep, startled, walk, jaws_open, spin, submerged and Z only: curl = spin frame 1, snap '
          '= jaws_open, recover = walk, dizzy = walk flipped belly-up, lurk/submerge = submerged, leap = jaws_open, '
          'alert "!" and stars are drawn as simple placeholders.',
          'Those poses are stand-ins, not the final look.')
sb.approx('GATOR_DINK', 'simplified', 'Bullet.kt bounce code: a shot on the SHIELD dinks off.',
          'A buster shot on the wheel is reflected back up-and-away at its speed.', 'The angle may differ.')

ART = 'gator_r1/poses/1x/'
LAND_STATES = ('SLEEP', 'STARTLE', 'CRAWL', 'OPEN_JAWS', 'SNAP', 'RECOVER', 'DIZZY')


def _alert():
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.rectangle([6, 1, 9, 10], fill=(0, 0, 0, 255))
    d.rectangle([7, 2, 8, 9], fill=(252, 252, 252, 255))
    d.rectangle([6, 12, 9, 15], fill=(0, 0, 0, 255))
    d.rectangle([7, 13, 8, 14], fill=(252, 252, 252, 255))
    return im


def _stars(k):
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    pts = [(3, 4), (12, 6), (7, 12)] if k == 0 else [(4, 10), (11, 3), (12, 12)]
    for x, y in pts:
        d.point([(x, y - 1), (x - 1, y), (x, y), (x + 1, y), (x, y + 1)], fill=(252, 216, 168, 255))
    return im


def _zzz():
    small, big = sb.png(ART + 'gator_z_small.png'), sb.png(ART + 'gator_z_big.png')
    out = []
    for k in range(3):
        im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
        im.alpha_composite(small, (1, 8 - 2 * k))
        if k >= 1:
            im.alpha_composite(big, (7, 4 - 2 * (k - 1)))
        out.append(im)
    return out


_BELLY = None


def _belly_up():
    """DIZZY stand-in: the walk pose flipped belly-up, moved down so it lies on the frame bottom."""
    global _BELLY
    if _BELLY is None:
        f = sb.png(ART + 'gator_walk_1.png').transpose(Image.FLIP_TOP_BOTTOM)
        bbox = f.getbbox()
        _BELLY = Image.new('RGBA', f.size, (0, 0, 0, 0))
        _BELLY.alpha_composite(f.crop(bbox), (bbox[0], f.height - (bbox[3] - bbox[1])))
    return _BELLY


@register('Gator')
class Gator(Enemy, SpecEntity):
    """Gator (spec: specs/gator.md). Props: `x`, `y` (body bottom center, game px), `facing` ('left'), `asleep`."""
    SPEC_FILE = SG
    SOURCES = [k for k in sb.SOURCES if k.startswith('GATOR_')]
    APPROX = ['ENEMY_BODY_BLOCKS', 'GATOR_ART_GAPS', 'GATOR_DINK']

    def on_spawn(self):
        ppm = self.ppm
        self.body = physics.Body(physics.DYNAMIC, 0, 0, S('GATOR_BODY_W') * ppm, 1.0 * ppm)
        self.body.apply_fric_x = self.body.apply_fric_y = False
        self.body.set_bottom_center(self.props['x'], self.props['y'])
        self.facing = -1 if self.props.get('facing', 'left') == 'left' else 1
        self.state, self.t = None, 0.0
        self.on_ground = False
        self.side_l = self.side_r = False
        self.spin_dir = self.facing
        self.bounces = 0
        self.leap_cd = Timer(S('GATOR_LEAP_COOLDOWN')).set_to_end()
        self.leap_target = 0.0
        self.mud_dx_time = 0.0
        self.startle_hopped = False
        self.anims = {
            'sleep': Animation([sb.png(ART + 'gator_sleep_1.png'), sb.png(ART + 'gator_sleep_2.png')], [0.8, 0.6]),
            'crawl': Animation([sb.png(ART + 'gator_walk_1.png'), sb.png(ART + 'gator_walk_2.png')],
                               S('GATOR_ANIM_CRAWL')),
            'spin': Animation([sb.png(ART + f'gator_spin_{i}.png') for i in (1, 2, 3, 4)], S('GATOR_ANIM_SPIN')),
            'zzz': Animation(_zzz(), S('GATOR_ANIM_ZZZ')),
            'stars': Animation([_stars(0), _stars(1)], 0.15),
        }
        self.alert = _alert()
        self.set_state('SLEEP' if not self.mud() else 'LURK_SLEEP')

    # ---- helpers ----
    def mud(self):
        for e in self.world.entities:
            if isinstance(e, bayou.Mud) and e.area.overlaps(self.body):
                return e
        return None

    def player(self):
        return self.world.player

    def dx_to_player(self):
        return (self.player().body.cx - self.body.cx) / self.ppm

    def face_player(self):
        self.facing = 1 if self.dx_to_player() > 0 else -1

    def resize(self, w, h):
        b = self.body
        cx, by = b.cx, b.y
        b.w, b.h = w * self.ppm, h * self.ppm
        b.set_bottom_center(cx, by)

    def set_state(self, s):
        if self.state is not None:
            self.log(f'{self.state} -> {s} at ({self.body.cx / self.ppm:.2f}, {self.body.y / self.ppm:.2f})')
        self.state, self.t = s, 0.0
        ppm = self.ppm
        if s in ('CURL', 'SPIN'):
            self.resize(S('GATOR_WHEEL'), S('GATOR_WHEEL'))
        else:
            self.resize(S('GATOR_BODY_W'), 1.0)
        if s == 'STARTLE':
            self.startle_hopped = False
        elif s == 'CURL':
            self.spin_dir = 1 if self.dx_to_player() > 0 else -1     # locked at CURL start (normal)
        elif s == 'SPIN':
            self.bounces = int(S('GATOR_BOUNCES'))
        elif s == 'LEAP':
            m = self.mud()
            surf = m.top if m else self.body.max_y
            h = (self.player().body.y - surf) / ppm + 0.5
            h = min(max(h, S('GATOR_LEAP_MIN')), S('GATOR_LEAP_MAX'))
            self.body.vy = math.sqrt(2 * -S('GATOR_GRAVITY') * h) * ppm
        elif s == 'CLIMB_OUT':
            self.body.vy = 8 * ppm
        self.anims['sleep'].reset()

    @property
    def attacking(self):
        return self.state in ('SNAP', 'LEAP', 'SPIN')

    def take_damage(self, amount, by=None):
        if self.state in ('CURL', 'SPIN'):
            if by is not None and by.body is not None:   # dink: the shot bounces off the shield
                by.body.vx = -by.body.vx
                by.body.vy = abs(by.body.vx)
                by.by_player = False
                by.is_damager = False
                self.log('a shot dinks off the wheel')
            return False
        if self.state == 'DIZZY':
            amount = S('GATOR_DIZZY_BULLET')
        hit = super().take_damage(amount, by)
        if hit and self.state in ('SLEEP', 'LURK_SLEEP') and not self.dead:
            self.set_state('STARTLE')
        return hit

    # ---- physics ----
    def pinned(self):
        return self.state in ('LURK', 'LURK_SLEEP', 'SUBMERGE') or (self.state in ('CURL', 'SPIN') and self.mud()
                                                                       and self.in_mud_mode)

    def pre_step(self, dt):
        b, ppm = self.body, self.ppm
        m = self.mud()
        if self.state in ('LURK', 'LURK_SLEEP', 'SUBMERGE') or (self.state in ('CURL', 'SPIN') and
                                                                 getattr(self, 'in_mud_mode', False) and m):
            b.gy = 0.0
            b.vy = 0.0
            depth = -0.25 if self.state == 'SUBMERGE' and self.t > 0.1 else S('GATOR_PIN_TOP')
            if m is not None:
                b.y = m.top + depth * ppm - b.h
            return
        b.gy = (S('GATOR_GROUND_GRAVITY') if self.on_ground else S('GATOR_GRAVITY')) * ppm

    def after_step(self, dt):
        ppm = self.ppm
        was = self.on_ground
        feet, head, l, r = block_contacts(self, self.body.w, 0.1 * ppm, self.body.w, 0.1 * ppm)
        self.on_ground = bool(feet)
        self.side_l, self.side_r = l, r
        if self.state == 'SPIN' and ((self.spin_dir < 0 and l) or (self.spin_dir > 0 and r)):
            if self.bounces > 0:
                self.bounces -= 1
                self.spin_dir = -self.spin_dir
                self.body.vy = S('GATOR_BOUNCE_VY') * ppm
                self.log(f'wheel bounces off a wall at x={self.body.cx / ppm:.2f}')
            else:
                self.log(f'wheel hits a wall at x={self.body.cx / ppm:.2f}, 0 bounces left')
                self._end_spin()

    def _end_spin(self):
        self.body.vx = 0.0
        self.set_state('LURK' if self.mud() else 'DIZZY')

    # ---- the state machine (gator.md section 3) ----
    def update(self, dt):
        self.update_damage(dt)
        self.leap_cd.update(dt)
        self.t += dt
        b, ppm, mm = self.body, self.ppm, self.player()
        s = self.state
        if s in ('SLEEP', 'LURK_SLEEP'):
            b.vx = 0.0
            if mm.body.overlaps_circle(b.cx, b.cy, S('GATOR_WAKE_RADIUS') * ppm) or self._noise():
                self.set_state('STARTLE')
        elif s == 'STARTLE':
            b.vx = 0.0
            if not self.startle_hopped and self.on_ground:
                b.vy = S('GATOR_STARTLE_HOP') * ppm
                self.startle_hopped = True
            if self.t >= S('GATOR_STARTLE_DUR') and (self.on_ground or self.mud()):
                self.face_player()
                self.set_state('LURK' if self.mud() else 'CRAWL')
        elif s == 'CRAWL':
            if self.mud():
                self.set_state('LURK')
                self.world.spawn('Splash', {'x': b.cx, 'y': self.mud().top, 'type': 'MUD'})
                return
            if (self.facing < 0 and self.side_l) or (self.facing > 0 and self.side_r) or self._ledge_ahead():
                self.facing = -self.facing
            b.vx = S('GATOR_CRAWL_SPEED') * ppm * self.facing
            if self._in_snap_box():
                b.vx = 0.0
                self.set_state('OPEN_JAWS')
            elif self.t >= S('GATOR_CRAWL_TIMER'):
                if abs(self.dx_to_player()) >= S('GATOR_CURL_MIN_DX') and self.on_ground:
                    b.vx = 0.0
                    self.in_mud_mode = False
                    self.set_state('CURL')
                else:
                    self.face_player()
                    self.t = 0.0
        elif s == 'OPEN_JAWS':
            b.vx = 0.0
            if self.t >= S('GATOR_OPEN_JAWS_DUR'):
                self.set_state('SNAP')
        elif s == 'SNAP':
            b.vx = S('GATOR_SNAP_SPEED') * ppm * self.facing
            if self.t >= S('GATOR_SNAP_DUR'):
                b.vx = 0.0
                self.set_state('RECOVER')
        elif s == 'RECOVER':
            b.vx = 0.0
            if self.t >= S('GATOR_RECOVER_DUR'):
                self.face_player()
                self.set_state('CRAWL')
        elif s == 'CURL':
            b.vx = 0.0
            if self.t >= S('GATOR_CURL_DUR'):
                self.set_state('SPIN')
        elif s == 'SPIN':
            in_mud = self.mud() is not None
            self.in_mud_mode = in_mud
            speed = S('GATOR_SPIN_MUD_SPEED') if in_mud else S('GATOR_SPIN_SPEED')
            b.vx = speed * ppm * self.spin_dir
            self.facing = self.spin_dir
            if self.t >= S('GATOR_SPIN_MAX') and (self.on_ground or in_mud):
                self.log('spin timer ends')
                self._end_spin()
        elif s == 'DIZZY':
            b.vx = 0.0
            if self.t >= S('GATOR_DIZZY_DUR'):
                self.face_player()
                self.set_state('CRAWL')
        elif s == 'LURK':
            m = self.mud()
            if m is None:
                self.set_state('CRAWL')
                return
            self.face_player()
            dx = self.dx_to_player()
            b.vx = S('GATOR_LURK_SPEED') * ppm * self.facing if abs(dx) > 0.25 else 0.0
            pf = (mm.body.y - m.top) / ppm
            in_mud = mm.in_water
            if not in_mud and abs(dx) <= 3 and 0.5 <= pf <= 4 and self.leap_cd.finished():
                b.vx = 0.0
                self.leap_target = mm.body.cx
                self.set_state('SUBMERGE')
            elif in_mud and abs(dx) >= 3:
                self.mud_dx_time += dt
                if self.mud_dx_time >= 1.5:
                    self.mud_dx_time = 0.0
                    self.in_mud_mode = True
                    self.set_state('CURL')
            else:
                self.mud_dx_time = 0.0
            if (self.facing < 0 and self.side_l) or (self.facing > 0 and self.side_r):
                self.set_state('CLIMB_OUT')
        elif s == 'SUBMERGE':
            b.vx = 0.0
            if self.t >= S('GATOR_SUBMERGE_DUR'):
                self.set_state('LEAP')
        elif s == 'LEAP':
            d = self.leap_target - b.cx
            b.vx = math.copysign(min(abs(d) / max(dt, 1e-6), 3 * ppm), d) if b.vy > 0 else b.vx
            if b.vy < 0 and self.mud() and b.y < self.mud().top:
                self.leap_cd.reset()
                self.world.spawn('Splash', {'x': b.cx, 'y': self.mud().top, 'type': 'MUD'})
                self.set_state('LURK')
        elif s == 'CLIMB_OUT':
            b.vx = S('GATOR_CLIMB_VX') * ppm * self.facing
            if self.on_ground and not self.mud() and self.t > 0.1:
                self.set_state('CRAWL')

    def _noise(self):
        mm = self.player()
        if abs(self.dx_to_player()) > S('GATOR_NOISE_RANGE'):
            return False
        for e in self.world.entities:
            if e.NAME == 'Bullet' and getattr(e, 'by_player', False) and e.body is not None:
                if (e.body.vx > 0) == (self.body.cx > mm.body.cx):
                    return True
        return False

    def _in_snap_box(self):
        mm, ppm, b = self.player().body, self.ppm, self.body
        snout = b.max_x if self.facing > 0 else b.x
        if self.facing > 0:
            gap = (mm.x - snout) / ppm
        else:
            gap = (snout - mm.max_x) / ppm
        return -0.5 <= gap <= S('GATOR_SNAP_DX') and abs(mm.cy - b.cy) / ppm <= S('GATOR_SNAP_DY')

    def _ledge_ahead(self):
        """RatRobot foot consumers: a foot past the front edge that sees no block and no mud turns the gator."""
        b, ppm = self.body, self.ppm
        if not self.on_ground:
            return False
        fx = b.max_x + 0.1 * ppm if self.facing > 0 else b.x - 0.1 * ppm
        probe = physics.Rect(fx - 1, b.y - 0.3 * ppm, 2, 0.3 * ppm)
        if any(blk.body.overlaps(probe) and not blk.name == 'MudSurface' for blk in self.world.blocks):
            return False
        if any(isinstance(e, bayou.Mud) and e.area.overlaps(probe) for e in self.world.entities):
            return False
        return True

    # ---- art ----
    def draw(self, dt):
        if self.damage_blink:
            return []
        ppm, b, s = self.ppm, self.body, self.state
        flip = self.facing > 0
        sw, sh = S('GATOR_SPRITE_W') * ppm, 2 * ppm
        overhead = None
        rot_flip_v = False
        if s in ('SLEEP', 'LURK_SLEEP'):
            img = self.anims['sleep']
            self.anims['sleep'].update(dt)
            img = img.current()
            self.anims['zzz'].update(dt)
            overhead = self.anims['zzz'].current()
            if s == 'LURK_SLEEP':
                img = sb.png(ART + 'gator_submerged.png')
        elif s == 'STARTLE':
            img = sb.png(ART + 'gator_startled.png')
            overhead = self.alert
        elif s in ('CRAWL', 'CLIMB_OUT', 'RECOVER'):
            if s == 'CRAWL':
                self.anims['crawl'].update(dt)
            img = self.anims['crawl'].current()
        elif s in ('OPEN_JAWS', 'SNAP', 'LEAP'):
            img = sb.png(ART + 'gator_jaws_open.png') if s != 'SNAP' else sb.png(ART + 'gator_walk_1.png')
        elif s in ('LURK', 'SUBMERGE'):
            img = sb.png(ART + 'gator_submerged.png')
        elif s == 'DIZZY':
            img = _belly_up()
            self.anims['stars'].update(dt)
            overhead = self.anims['stars'].current()
        else:   # CURL, SPIN: the wheel, 24 x 24 art on 1.5 tiles, bottom on the body bottom
            if s == 'SPIN':
                self.anims['spin'].update(dt)
                img = self.anims['spin'].current()
            else:
                img = sb.png(ART + 'gator_spin_1.png')
            return [DrawItem(img, (1.5 * ppm, 1.5 * ppm), b.cx, b.y, flip_x=self.spin_dir > 0,
                             priority=(PLAYGROUND, 0))]
        out = [DrawItem(img, (sw, sh), b.cx, b.y, flip_x=flip, priority=(PLAYGROUND, 0))]
        if overhead is not None:
            ox = b.cx + 0.5 * ppm * self.facing
            out.append(DrawItem(overhead, (ppm, ppm), ox, b.max_y + (S('GATOR_OVERHEAD_UP') - 1) * ppm,
                                priority=(PLAYGROUND, 22)))
        return out


bayou.SinkingLog.LISTENERS = (Gator,)    # gator.md section 4: a gator on a log sinks it
