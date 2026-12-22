"""Glass reflection spec plugin (spec: specs/glass_reflections.md).

ReflectiveGlassFacade: a stand-in building front (planks, one door, one window) drawn as a BACKGROUND decoration,
with black-tinted glass and a small diagonal sheen. Fable's door art is not ready (art/structures_v3 has no door
pieces yet), so the facade is drawn here in code, on the NES grid (2 game px per art px) with NES palette colors.

The reflection pass (`GlassReflections` in the spec): every PLAYGROUND sprite drawn this frame (player, enemies,
shots) is redrawn as a flat grey silhouette (50% checker of 7C7C7C), not mirrored, shifted by the spec offset, clipped to each glass rect, under the sheen and under the sprites themselves.
"""
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
UTIL = '/home/claude/megaman-maverick/.worktrees/mega-refactor-078p-timber-mocking-section/utils/gameplay_gif'
if UTIL not in sys.path:
    sys.path.insert(0, UTIL)

from PIL import Image, ImageDraw  # noqa: E402

from gifkit.approximations import APPROXIMATIONS, Approx  # noqa: E402
from gifkit.sources import SOURCES, S, spec  # noqa: E402
from gifkit.spec_entity import SpecEntity  # noqa: E402
from gifkit.world import DrawItem, PLAYGROUND, register  # noqa: E402

SPEC = 'temp/mega-refactor-078p-timber-mocking-section/specs/glass_reflections.md'
BACKGROUND = 0


def sp(id, value, section, units, note=''):
    if id not in SOURCES:
        spec(id, value, f'{SPEC} ({section})', units, note)
    return id


def approx(id, kind, real, sim, effect):
    if id not in APPROXIMATIONS:
        APPROXIMATIONS[id] = Approx(id, kind, real, sim, effect)
    return id


sp('GLASS_REFLECTION_GREY', '7C7C7C', '1. Look', 'NES color', 'NES palette $00; the glass is 000000')
sp('GLASS_REFLECTION_DITHER', 'checker', '1. Look', 'pattern', '50% checker on the world NES-pixel grid (2 game px)')
sp('GLASS_REFLECTION_OFFSET_X', -12, '1. Look', 'game px', '6 NES px left, away from the sheen (upper right)')
sp('GLASS_REFLECTION_OFFSET_Y', 4, '1. Look', 'game px', '2 NES px up')
sp('GLASS_REFLECTION_MIRROR', False, '1. Look', 'bool', 'not flipped: a glass parallel to the screen does not flip the outline')
sp('GLASS_REFLECTION_PRIORITY', -30, '3. Draw order', 'PLAYGROUND value', 'after the tile layers, under every entity')

approx('GLASS_FACADE_STAND_IN', 'simplified',
       'Fable\'s black-tinted glass door and window tiles (Timber Woman structures, not drawn yet).',
       'A facade drawn in code: planks 503000/881400, frame AC7C00, glass 000000, sheen BCBCBC/7C7C7C.',
       'The look of the door; the glass rects and the reflection are as specified.')
approx('GLASS_REFLECTION_PASS_ORDER', 'simplified',
       'GlassReflections draws at PLAYGROUND -30 from the live sprites of the reflected entities (their state is '
       'final when the draw queue runs), so it is under every entity.',
       'gifkit gives a custom pass only the sprites drawn before it, so the pass runs after the PLAYGROUND sprites '
       'and then draws those sprites again over the reflection, and the sheen again over the reflection.',
       'None for opaque sprites (a sprite drawn twice over itself looks the same).')

PAL = {
    'plank': (0x50, 0x30, 0x00), 'plank_line': (0x88, 0x14, 0x00), 'frame': (0xAC, 0x7C, 0x00),
    'frame_dark': (0x50, 0x30, 0x00), 'glass': (0, 0, 0), 'sheen': (0xBC, 0xBC, 0xBC), 'sheen_dim': (0x7C, 0x7C, 0x7C),
    'outline': (0, 0, 0), 'grey': (0x7C, 0x7C, 0x7C),
}


def _sheen(d, x0, y0, x1, y1):
    """Small diagonal sheen in the upper right of a glass rect (art px): one 2-px band and one 1-px band at 45 deg."""
    w = x1 - x0
    for k in range(0, 3):
        for i in range(0, 6):
            d.point((x0 + w - 6 - k + i - 2, y0 + 2 + i + k - 0), fill=PAL['sheen'] if k < 2 else None)
    for i in range(0, 4):
        d.point((x0 + w - 3 + i - 2, y0 + 2 + i + 3), fill=PAL['sheen_dim'])


def build_facade(w_art, h_art, door, window):
    """Facade image in art px (y down). door/window = (x, y_top, w, h) of the glass in art px."""
    im = Image.new('RGBA', (w_art, h_art), PAL['plank'] + (255,))
    d = ImageDraw.Draw(im)
    for y in range(0, h_art, 8):
        d.line([(0, y), (w_art - 1, y)], fill=PAL['plank_line'])
    d.rectangle([0, 0, w_art - 1, h_art - 1], outline=PAL['outline'])
    glass = []
    for (x, y, w, h) in (door, window):
        d.rectangle([x - 3, y - 3, x + w + 2, y + h + 2], fill=PAL['outline'])
        d.rectangle([x - 2, y - 2, x + w + 1, y + h + 1], fill=PAL['frame'])
        d.rectangle([x - 1, y - 1, x + w, y + h], fill=PAL['frame_dark'])
        d.rectangle([x, y, x + w - 1, y + h - 1], fill=PAL['glass'])
        glass.append((x, y, w, h))
    sheen = Image.new('RGBA', im.size, (0, 0, 0, 0))
    ds = ImageDraw.Draw(sheen)
    for (x, y, w, h) in glass:
        _sheen(ds, x, y, x + w, y + h)
    return im, sheen


@register('ReflectiveGlassFacade')
class ReflectiveGlassFacade(SpecEntity):
    """Props: `x`, `y` (bottom left, game px), `variant` (dict overriding the look for the comparison still)."""
    SPEC_FILE = SPEC
    SOURCES = ['GLASS_REFLECTION_GREY', 'GLASS_REFLECTION_DITHER', 'GLASS_REFLECTION_OFFSET_X',
               'GLASS_REFLECTION_OFFSET_Y', 'GLASS_REFLECTION_MIRROR', 'GLASS_REFLECTION_PRIORITY', 'PPM']
    APPROX = ['GLASS_FACADE_STAND_IN', 'GLASS_REFLECTION_PASS_ORDER']

    W_ART, H_ART = 96, 80                 # 6 x 5 tiles
    DOOR = (12, 24, 30, 54)               # glass of a 2 x 3-tile door (art px, y down from the facade top)
    WINDOW = (56, 18, 28, 22)             # glass of a window

    def on_spawn(self):
        self.x0, self.y0 = self.props['x'], self.props['y']
        self.img, self.sheen = build_facade(self.W_ART, self.H_ART, self.DOOR, self.WINDOW)
        self.variant = dict(mirror=S('GLASS_REFLECTION_MIRROR'), dx=S('GLASS_REFLECTION_OFFSET_X'),
                            dy=S('GLASS_REFLECTION_OFFSET_Y'), dither=S('GLASS_REFLECTION_DITHER'), alpha=1.0)
        self.variant.update(self.props.get('variant', {}))
        # glass rects in room game px (x, y bottom, w, h)
        self.glass = []
        for (x, y, w, h) in (self.DOOR, self.WINDOW):
            self.glass.append((self.x0 + 2 * x, self.y0 + 2 * (self.H_ART - y - h), 2 * w, 2 * h))

    def moves(self):
        return False

    def draw(self, dt):
        size = (2 * self.W_ART, 2 * self.H_ART)
        cx = self.x0 + size[0] / 2
        return [DrawItem(self.img, size, cx, self.y0, priority=(BACKGROUND, 1)),
                DrawItem(None, (0, 0), 0, 0, priority=(PLAYGROUND, 99), custom=self._reflections)]

    def _reflections(self, canvas, placed, to_screen):
        v = self.variant
        cw, ch = canvas.size
        mask = Image.new('L', canvas.size, 0)
        md = ImageDraw.Draw(mask)
        for (x, y, w, h) in self.glass:
            x0, y0 = to_screen(x, y + h)
            x1, y1 = to_screen(x + w, y)
            md.rectangle([round(x0), round(y0), round(x1) - 1, round(y1) - 1], fill=255)
        if v['dither'] == 'checker':
            # 50% checker on the world NES-pixel grid: anchored to the room, not to the screen or the sprite
            ox, oy = to_screen(0, 0)
            chk = Image.new('L', canvas.size, 0)
            px = chk.load()
            for yy in range(ch):
                for xx in range(cw):
                    if (((xx - round(ox)) // 2) + ((round(oy) - yy) // 2)) % 2 == 0:
                        px[xx, yy] = 255
            mask = Image.composite(mask, Image.new('L', canvas.size, 0), chk)
        grey = PAL['grey']
        refl = Image.new('RGBA', canvas.size, (0, 0, 0, 0))
        redraw = []
        for it, spr, px_, py_ in placed:
            if it.priority[0] != PLAYGROUND:
                continue
            redraw.append((spr, px_, py_))
            if it.alpha <= 0 or it.rotation:
                continue
            a = spr.getchannel('A')
            if v['mirror']:
                a = a.transpose(Image.FLIP_LEFT_RIGHT)
            sil = Image.new('RGBA', spr.size, grey + (255,))
            sil.putalpha(a.point(lambda q: int(255 * v['alpha']) if q > 0 else 0))
            refl.alpha_composite(sil, (px_ + int(v['dx']), py_ - int(v['dy'])))
        refl.putalpha(Image.composite(refl.getchannel('A'), Image.new('L', canvas.size, 0), mask))
        canvas.alpha_composite(refl)
        # the sheen is over the reflection, the sprites over both (GLASS_REFLECTION_PASS_ORDER)
        sx, sy = to_screen(self.x0, self.y0 + 2 * self.H_ART)
        sh = self.sheen.resize((2 * self.W_ART, 2 * self.H_ART), Image.NEAREST)
        layer = Image.new('RGBA', canvas.size, (0, 0, 0, 0))
        layer.paste(sh, (round(sx), round(sy)))
        canvas.alpha_composite(layer)
        for spr, px_, py_ in redraw:
            layer = Image.new('RGBA', canvas.size, (0, 0, 0, 0))
            layer.paste(spr, (px_, py_))
            canvas.alpha_composite(layer)
