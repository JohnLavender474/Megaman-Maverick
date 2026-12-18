"""Bayou terrain spec entities (spec: specs/bayou_terrain.md): Mud (IWater + mud friction + opaque fill + the
silhouette pass + a MudSurface skate floor + MudSplash), SinkingLog (a FeetRiseSinkBlock with a bob),
LilyPad (SpringBouncer's bounce, feet landing from above only), CanonHopperMud (CanonHopper + SKATE on mud).

Art: $T/art/bayou_r1/1x (Fable, final for this round), drawn at 2 game px per art px.
"""
import math

import specbase as sb
from specbase import SPEC_BAYOU as SB

from gifkit import physics
from gifkit.assets import Animation
from gifkit.entities.canon_hopper import CanonHopper
from gifkit.entities.feet_rise_sink_block import FeetRiseSinkBlock
from gifkit.entities.spring_bouncer import SpringBouncer
from gifkit.entities.water import SPLASH_TYPES, splash_on_surface
from gifkit.sources import S
from gifkit.spec_entity import SpecEntity
from gifkit.world import DrawItem, PLAYGROUND, Timer, register

from PIL import Image

# ---- numbers ---------------------------------------------------------------------------------------------------------
sb.sp('MUD_FRICTION_X', 20, SB, '1. Mud, Swim + friction', '1/s', '0.625 x PPM; set each step in mud (+2.5 on a floor)')
sb.sp('MUD_FRICTION_Y', 12, SB, '1. Mud, Swim + friction', '1/s', '0.375 x PPM; sink terminal 18.75/12 = 1.56 tiles/s')
sb.sp('MUD_SURFACE_ANIM', 0.2, SB, '6. Art list (Mud/surface)', 's', '4 frames, loop')
sb.sp('MUD_FILL_PRIORITY', 20, SB, '1. Mud, Rendering', 'PLAYGROUND value', 'opaque fill; silhouettes at 21, pads/splash 22')
sb.sp('MUD_SILHOUETTE_CLIP', 4, SB, '1. Mud, Rendering', 'game px', 'clipY = mud top - 4 px; cut snapped to 2 px')
sb.sp('MUD_SKATE_SURFACE_H', 0.25, SB, '1. Mud, Code changes (MudSurface)', 'tiles', 'one-way, skaters only')
sb.sp('MUD_SPLASH_PRIORITY', 22, SB, '1. Mud, Code changes (SplashType.MUD)', 'PLAYGROUND value', '2 tiles, alpha 1')
sb.sp('LOG_W', 3, SB, '2. Sinking log, Behavior', 'tiles', 'body 3 x 0.5')
sb.sp('LOG_H', 0.5, SB, '2. Sinking log, Behavior', 'tiles')
sb.sp('LOG_REST_ABOVE', 0.25, SB, '2. Sinking log, Behavior', 'tiles', 'rest top = mud top + 0.25')
sb.sp('LOG_BOB_DUR', 0.3, SB, '2. Sinking log, BOB', 's')
sb.sp('LOG_BOB_DEPTH', 4, SB, '2. Sinking log, BOB', 'game px', 'd(t) = -4 px sin(pi t / 0.3), as vy = d\'(t)')
sb.sp('LOG_FALL', 0.5, SB, '2. Sinking log, SINK', 'tiles/s', '= Desert Man quicksand fall')
sb.sp('LOG_MIN', 1, SB, '2. Sinking log, SINK', 'tiles', 'below rest')
sb.sp('LOG_RISE', 1, SB, '2. Sinking log, RISE', 'tiles/s')
sb.sp('LOG_RIPPLE_ANIM', 0.25, SB, '6. Art list (SinkingLog/ripple)', 's', '2 frames, while top > mud top - 0.5 tile')
sb.sp('PAD_W', 2, SB, '3. Lily pad', 'tiles', 'not a block; bottom = mud top, 0.5 tall')
sb.sp('PAD_BOUNCE_ANIM', 0.05, SB, '3. Lily pad', 's', '5 frames once, then still 2 x 0.5 s')
sb.sp('PAD_STILL_ANIM', 0.5, SB, '3. Lily pad', 's')
sb.sp('PAD_SPRITE_DROP', 4, SB, '3. Lily pad', 'game px', 'sprite 64 x 32, bottom 4 px below the object bottom')
sb.sp('HOPPER_SKATE_FRICTION', 3, SB, '4. CanonHopper on mud', '1/s', 'vx *= exp(-3 dt): 5 tiles/s glides 1.67 tiles')
sb.sp('HOPPER_SKATE_STOP', 0.25, SB, '4. CanonHopper on mud', 'tiles/s', 'SKATE -> STAND under this')
sb.sp('HOPPER_MUD_STAND_ANIM', 0.2, SB, '6. Art list (CanonHopper/mud_stand)', 's', '2 frames')
sb.sp('HOPPER_SKATE_ANIM', 0.1, SB, '6. Art list (CanonHopper/skate)', 's', '2 frames')

sb.approx('MUD_SILHOUETTE_MASK', 'simplified',
          'MudSilhouettes (spec): every sprite of a body inside the mud, priority < PLAYGROUND 20, redrawn flat black '
          'below mud top - 4 px, the cut snapped to 2 px from the sprite bottom.',
          'Every drawn sprite with priority PLAYGROUND < 20 whose pixels fall on mud cells below the clip line is '
          'redrawn black there (the mud cells are the mask), so a sprite next to a bank is cut at the bank edge.',
          'Same look; a sprite of a body not inside the mud but drawn over it would also be silhouetted.')
sb.approx('MUD_ART_ROUND1', 'simplified', 'The final atlas regions of Environs1/Mud, Specials1/SinkingLog and LilyPad.',
          'Fable\'s round-1 art from $T/art/bayou_r1/1x at 2 game px per art px; edge tiles at the pool ends.',
          'The art may change before it ships.')

MUD = 'bayou_r1/1x/Environs1/'
SPLASH_TYPES['MUD'] = (sb.strip(MUD + 'MudSplash.png', 32), None, 1.0, (PLAYGROUND, S('MUD_SPLASH_PRIORITY')), 2.0)


class MudArea(physics.Rect):
    """The mud's water fixture: the union of its cells (a pool with stepped ends is one Mud)."""

    def __init__(self, cells):
        xs = [c.x for c in cells] + [c.max_x for c in cells]
        ys = [c.y for c in cells] + [c.max_y for c in cells]
        super().__init__(min(xs), min(ys), max(xs) - min(xs), max(ys) - min(ys))
        self.cells = cells

    def overlaps(self, o):
        return any(c.overlaps(o) for c in self.cells)


@register('Mud')
class Mud(SpecEntity):
    """Mud (spec: specs/bayou_terrain.md section 1). Props: `cells` = list of (x, y, w, h) tile rects in game px."""
    SPEC_FILE = SB
    SOURCES = ['MUD_FRICTION_X', 'MUD_FRICTION_Y', 'MUD_SURFACE_ANIM', 'MUD_FILL_PRIORITY', 'MUD_SILHOUETTE_CLIP',
               'MUD_SKATE_SURFACE_H', 'MUD_SPLASH_PRIORITY', 'SPLASH_ANIM', 'SPLASH_CULL_TIME', 'SPLASH_PER_TILE']
    APPROX = ['WATER_SIMPLE', 'SWIM_STROKE', 'MUD_SILHOUETTE_MASK', 'MUD_ART_ROUND1', 'SPLASH_DECOR']
    is_water = True

    def on_spawn(self):
        ppm = self.ppm
        cells = [physics.Rect(*c) for c in self.props['cells']]
        self.area = MudArea(cells)
        self.body = physics.Body(physics.ABSTRACT, self.area.x, self.area.y, self.area.w, self.area.h)
        self.top = self.area.max_y
        from gifkit.entities.megaman import Megaman
        self.world.touch(Megaman.WATER_SOURCES)
        # MudSurface: a one-way skate floor for skaters only
        tops = [c for c in cells if c.max_y == self.top]
        x0, x1 = min(c.x for c in tops), max(c.max_x for c in tops)
        h = S('MUD_SKATE_SURFACE_H') * ppm
        self.world.add_block(x0, self.top - h, x1 - x0, h, one_way=True, name='MudSurface')
        blk = self.world.blocks[-1]
        blk.owner = self
        blk.hits_shots = False
        self.surface_block = blk
        self.anim = Animation(sb.strip(MUD + 'Mud/surface.png', 16), S('MUD_SURFACE_ANIM'))
        self.anim_l = Animation(sb.strip(MUD + 'Mud/surface_left.png', 16), S('MUD_SURFACE_ANIM'))
        self.anim_r = Animation(sb.strip(MUD + 'Mud/surface_right.png', 16), S('MUD_SURFACE_ANIM'))
        self.under = {k: sb.png(MUD + f'Mud/{k}.png') for k in
                      ('under', 'under_left', 'under_right', 'under_deep', 'under_deep_left', 'under_deep_right')}
        self._mask_cache = None

    def moves(self):
        return False

    def accepts(self, entity):
        """MudSurface BLOCK_FILTERS: only skaters stand on it."""
        return getattr(entity, 'skates_on_mud', False)

    # IWater
    def water_rect(self):
        return self.area

    def apply_friction(self, body):
        body.fric_x, body.fric_y = S('MUD_FRICTION_X'), S('MUD_FRICTION_Y')

    def splash_type(self):
        return 'MUD'

    def splash(self, splasher):
        splash_on_surface(self.world, splasher, physics.Rect(self.area.x, self.top - 1, self.area.w, 1), 'MUD')

    def _is_cell(self, x, y):
        return any(abs(c.x - x) < 1 and abs(c.y - y) < 1 for c in self.area.cells)

    def draw(self, dt):
        for a in (self.anim, self.anim_l, self.anim_r):
            a.update(dt)
        ppm = self.ppm
        pr = (PLAYGROUND, S('MUD_FILL_PRIORITY'))
        out = []
        for c in self.area.cells:
            left = not self._is_cell(c.x - ppm, c.y)
            right = not self._is_cell(c.x + ppm, c.y)
            if c.max_y == self.top:
                img = (self.anim_l if left else self.anim_r if right else self.anim).current()
            else:
                deep = 'under_deep' if c.max_y < self.top - ppm else 'under'
                img = self.under[deep + ('_left' if left else '_right' if right else '')]
            out.append(DrawItem(img, (ppm, ppm), c.x + ppm / 2, c.y, priority=pr))
        out.append(DrawItem(None, (0, 0), 0, 0, priority=(PLAYGROUND, S('MUD_FILL_PRIORITY') + 1),
                            custom=self._silhouettes))
        return out

    def _silhouettes(self, canvas, placed, to_screen):
        """MudSilhouettes: the part of each earlier PLAYGROUND sprite (< 20) on mud cells below the clip, flat black."""
        clip_y = self.top - S('MUD_SILHOUETTE_CLIP')
        mask = Image.new('L', canvas.size, 0)
        from PIL import ImageDraw
        d = ImageDraw.Draw(mask)
        for c in self.area.cells:
            x0, y0 = to_screen(c.x, min(c.max_y, clip_y))
            x1, y1 = to_screen(c.max_x, c.y)
            if y1 > y0:
                d.rectangle([round(x0), round(y0), round(x1) - 1, round(y1) - 1], fill=255)
        black = Image.new('RGBA', canvas.size, (0, 0, 0, 0))
        _, clip_screen = to_screen(0, clip_y)
        for it, spr, px, py in placed:
            if it.priority[0] != PLAYGROUND or it.priority[1] >= S('MUD_FILL_PRIORITY') or it.rotation:
                continue
            bottom = py + spr.height
            cut = math.floor((bottom - clip_screen) / 2) * 2     # snapped to 2 game px from the sprite bottom
            if cut <= 0:
                continue
            a = spr.getchannel('A')
            sil = Image.new('RGBA', spr.size, (0, 0, 0, 255))
            keep = Image.new('L', spr.size, 0)
            keep.paste(a.crop((0, max(0, spr.height - cut), spr.width, spr.height)), (0, max(0, spr.height - cut)))
            sil.putalpha(keep)
            black.paste(sil, (px, py), sil)
        black.putalpha(Image.composite(black.getchannel('A'), Image.new('L', canvas.size, 0), mask))
        canvas.alpha_composite(black)


@register('SinkingLog')
class SinkingLog(FeetRiseSinkBlock, SpecEntity):
    """SinkingLog (spec: specs/bayou_terrain.md section 2): REST, BOB, SINK, SUNK, RISE. Props: `rect` (game px,
    the log at rest), `mud` (the Mud entity, for the ripple and the wet look)."""
    SPEC_FILE = SB
    SOURCES = FeetRiseSinkBlock.SOURCES + ['LOG_W', 'LOG_H', 'LOG_REST_ABOVE', 'LOG_BOB_DUR', 'LOG_BOB_DEPTH',
                                           'LOG_FALL', 'LOG_MIN', 'LOG_RISE', 'LOG_RIPPLE_ANIM']
    APPROX = ['MOVING_BLOCK', 'MUD_ART_ROUND1']
    LISTENERS = ()     # extra entity classes that weigh it down (the gator spec adds Gator)

    def on_spawn(self):
        self.props.setdefault('min', S('LOG_MIN'))
        self.props.setdefault('fall', S('LOG_FALL'))
        self.props.setdefault('rise', S('LOG_RISE'))
        super().on_spawn()
        self.bob = Timer(S('LOG_BOB_DUR')).set_to_end()
        self.state = 'REST'
        self.img = sb.png('bayou_r1/1x/Specials1/SinkingLog/log.png')
        self.img_wet = sb.png('bayou_r1/1x/Specials1/SinkingLog/log_wet.png')
        self.ripple = Animation(sb.strip('bayou_r1/1x/Specials1/SinkingLog/ripple.png', 48), S('LOG_RIPPLE_ANIM'))

    def listens_to(self, entity):
        return entity is self.world.player or isinstance(entity, self.LISTENERS)

    def hit_by_feet(self, state, entity):
        had = bool(self.feet)
        super().hit_by_feet(state, entity)
        if not had and self.feet:
            self.bob = Timer(S('LOG_BOB_DUR'))
            self._set('BOB')

    def _set(self, s):
        if s != self.state:
            self.log(f'{self.state} -> {s} (top {self.body.max_y / self.ppm:.2f})')
            self.state = s

    def move_vy(self):
        ppm = self.ppm
        if not self.bob.finished():
            t, T = self.bob.time, self.bob.duration
            return -S('LOG_BOB_DEPTH') * math.pi / T * math.cos(math.pi * t / T)
        if self.feet:
            if self.body.y > self.min_y:
                self._set('SINK')
                return self.falling_speed * ppm
            self._set('SUNK')
            return 0.0
        if self.body.max_y < self.max_y:
            self._set('RISE')
            return self.rising_speed * ppm
        self._set('REST')
        return 0.0

    def pre_step(self, dt):
        if not self.bob.finished():
            self.bob.update(dt)
        super().pre_step(dt)
        if self.body.y < self.min_y:
            self.body.y = self.min_y

    def draw(self, dt):
        self.ripple.update(dt)
        ppm, b = self.ppm, self.body
        y = math.floor(b.y / 2) * 2       # sprite y snaps down to 2 px
        mud = self.props.get('mud')
        wet = self.state in ('SINK', 'SUNK')
        out = [DrawItem(self.img_wet if wet else self.img, (b.w, b.h), b.cx, y, priority=(PLAYGROUND, 0))]
        if mud is not None and b.max_y > mud.top - 0.5 * ppm:
            out.append(DrawItem(self.ripple.current(), (b.w, 8), b.cx, mud.top - 4, priority=(PLAYGROUND, 22)))
        return out


@register('LilyPad')
class LilyPad(SpringBouncer, SpecEntity):
    """LilyPad (spec: specs/bayou_terrain.md section 3): SpringBouncer's bounce for a player's FEET landing from
    above (vy <= 0) only; a MudSplash at its center; bounce 5 x 0.05 s once, else still 2 x 0.5 s."""
    SPEC_FILE = SB
    SOURCES = SpringBouncer.SOURCES + ['PAD_W', 'PAD_BOUNCE_ANIM', 'PAD_STILL_ANIM', 'PAD_SPRITE_DROP']
    APPROX = ['BOUNCER_SIMPLE', 'MUD_ART_ROUND1']

    def on_spawn(self):
        super().on_spawn()
        self.still = Animation(sb.strip('bayou_r1/1x/Specials1/LilyPad/still.png', 32), S('PAD_STILL_ANIM'))
        self.flex = Animation(sb.strip('bayou_r1/1x/Specials1/LilyPad/bounce.png', 32), S('PAD_BOUNCE_ANIM'), False)
        self.flexing = False

    def contact_rect(self, mm):
        fw = S('PB_FEET_SIZE') * self.ppm
        return physics.Rect(mm.body.cx - fw / 2, mm.body.y - 0.125 * self.ppm, fw, 0.25 * self.ppm)

    def should_bounce(self, mm):
        return mm.body.vy <= 0

    def on_bounce(self, mm):
        self.flex = Animation(self.flex.frames, S('PAD_BOUNCE_ANIM'), False)
        self.flexing = True
        self.world.spawn('Splash', {'x': self.body.cx, 'y': self.body.y, 'type': 'MUD'})

    def draw(self, dt):
        if self.flexing:
            self.flex.update(dt)
            img = self.flex.current()
            if self.flex.finished():
                self.flexing = False
        else:
            self.still.update(dt)
            img = self.still.current()
        b = self.body
        return [DrawItem(img, (64, 32), b.cx, b.y - S('PAD_SPRITE_DROP'), priority=(PLAYGROUND, 22))]


@register('CanonHopperMud')
class CanonHopperMud(CanonHopper, SpecEntity):
    """CanonHopper on mud (spec: specs/bayou_terrain.md section 4): MudReaction SKATE: stands on MudSurface;
    a HOP that lands on mud does not zero x and SKATEs (vx *= exp(-3 dt)) until |vx| < 0.25, a side hits a block, or
    it slides onto ground. Real CanonHopper numbers for STAND, HOP and the shot."""
    SPEC_FILE = SB
    SOURCES = CanonHopper.SOURCES + ['HOPPER_SKATE_FRICTION', 'HOPPER_SKATE_STOP', 'HOPPER_MUD_STAND_ANIM',
                                     'HOPPER_SKATE_ANIM']
    APPROX = CanonHopper.APPROX + ['MUD_ART_ROUND1']
    skates_on_mud = True

    def on_spawn(self):
        super().on_spawn()
        art = 'bayou_r1/1x/Enemies1/CanonHopper/'
        self.mud_stand = Animation(sb.strip(art + 'mud_stand.png', 32), S('HOPPER_MUD_STAND_ANIM'))
        self.skate = Animation(sb.strip(art + 'skate.png', 32), S('HOPPER_SKATE_ANIM'))
        self.rings = sb.strip(art + 'mud_stand_rings.png', 32)
        self.wake = sb.png(art + 'skate_wake.png')
        self.side_hit = False

    @property
    def on_mud(self):
        return any(blk.name == 'MudSurface' for blk in self.feet_blocks)

    def pre_step(self, dt):
        b, ppm = self.body, self.ppm
        b.gy = (S('CH_GROUND_GRAVITY') if self.on_ground else S('CH_GRAVITY')) * ppm
        if self.head_touching and b.vy > 0:
            b.vy = 0.0
        if self.state == 'SKATE':
            b.vx *= math.exp(-S('HOPPER_SKATE_FRICTION') * dt)
            b.vy = min(b.vy, 0.0)
        elif b.vy <= 0 and self.on_ground and not self.on_mud:
            b.vx = 0.0     # the existing rule, only off the mud
        elif self.state == 'STAND' and b.vy <= 0 and self.on_ground:
            b.vx = 0.0

    def after_step(self, dt):
        from gifkit.entities.common import block_contacts
        ppm = self.ppm
        was_ground = self.on_ground
        feet, head, left, right = block_contacts(self, S('CH_FEET_W') * ppm, 0.1 * ppm, S('CH_FEET_W') * ppm,
                                                 0.1 * ppm)
        self.feet_blocks, self.on_ground, self.head_touching = feet, bool(feet), head
        self.side_hit = left or right
        if self.on_ground and not was_ground and self.on_mud:
            self.world.spawn('Splash', {'x': self.body.cx, 'y': self.body.y, 'type': 'MUD'})

    def state_after_hop(self):
        return 'SKATE' if self.on_mud else 'STAND'

    def update(self, dt):
        if self.state == 'SKATE':
            self.update_damage(dt)
            b = self.body
            if abs(b.vx) < S('HOPPER_SKATE_STOP') * self.ppm or self.side_hit or (self.on_ground and not self.on_mud):
                if self.on_ground and not self.on_mud:
                    b.vx = 0.0
                self.set_state('STAND')
            elif not self.on_ground:
                self.set_state('HOP')
            return
        super().update(dt)

    def draw(self, dt):
        if self.damage_blink:
            return []
        size = S('CH_SPRITE') * self.ppm
        b, flip = self.body, self.facing < 0
        if self.state == 'HOP':
            return [DrawItem(self.region('hop'), (size, size), b.cx, b.cy, 'center', flip_x=flip)]
        if self.state == 'SKATE':
            self.skate.update(dt)
            out = [DrawItem(self.skate.current(), (size, size), b.cx, b.y, flip_x=flip)]
            out.append(DrawItem(self.wake, (64, 8), b.cx - 32 * self.facing, b.y - 4, flip_x=flip,
                                priority=(PLAYGROUND, 22)))
            return out
        if self.on_mud:
            self.mud_stand.update(dt)
            i = self.mud_stand.index
            return [DrawItem(self.mud_stand.current(), (size, size), b.cx, b.y, flip_x=flip),
                    DrawItem(self.rings[i], (size, 4), b.cx, b.y - 2, flip_x=flip, priority=(PLAYGROUND, 22))]
        return [DrawItem(self.region('stand'), (size, size), b.cx, b.y, flip_x=flip)]
