"""Mockup engine of structures_v3 (v2's engine + layers far / can, animated tiles, the Water_v2-layout mud, glass reflections)

Mockup engine of structures_v2: a room is a few tile layers of kit names + the bayou pieces + sprites.
1 px = 1 NES px. Every drawn piece also writes its gameplay role into a role map, so the debug view and check.py
compare what the art says with what the layout's collision says."""
import os, sys
sys.dont_write_bytecode = True
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import kit3 as kit2  # noqa: E402
import kit3  # noqa: E402
from kit3 import px, T, ID, TILES, INDEX, ART, OUT  # noqa: E402
import mud as mudlib  # noqa: E402
import importlib.util  # noqa: E402
from PIL import Image, ImageDraw  # noqa: E402
_s = importlib.util.spec_from_file_location('tb_kit', os.path.join(ART, 'theme_bridge', 'scripts', 'kit.py'))
tb = importlib.util.module_from_spec(_s); _s.loader.exec_module(tb)
new, put, rect, hl, vl, RGB, sw, pf, game, draft, recolor, half, flip, up = (px.new, px.put, px.rect, px.hl, px.vl, px.RGB, px.sw, px.pf,
                                                                           px.game, px.draft, px.recolor, px.half, px.flip, px.up)

ROLES = ['none', 'background', 'solid', 'oneway', 'climb', 'hazard', 'foreground', 'trim', 'mud', 'moving', 'bounce', 'entity']
TINT = {'background': (110, 110, 135), 'solid': (40, 110, 255), 'oneway': (255, 220, 0), 'climb': (40, 220, 90), 'hazard': (255, 40, 40),
        'foreground': (210, 80, 230), 'trim': (255, 150, 60), 'mud': (150, 90, 30), 'moving': (0, 220, 255), 'bounce': (255, 120, 200)}
LEGEND = [('solid', 'SOLID block'), ('oneway', 'ONE-WAY (jump up through)'), ('climb', 'CLIMB (ladder, cable vine)'), ('hazard', 'HAZARD'),
          ('moving', 'solid, moves (SinkingLog)'), ('bounce', 'bouncer (LilyPad)'), ('mud', 'mud (slow, no body)'),
          ('background', 'background (no body)'), ('foreground', 'foreground (no body)'), ('trim', 'trim on a solid (no body)')]
LAYERS = ('far', 'bg', 'bg2', 'play', 'trim', 'fg', 'can')
VINE_T = (1700, 200, 200, 300)      # vine_r4 idle: 1.5, 0.2, 0.2, 0.3 s; the hold is 1.7 s here so that the loop is 2.4 s
LOOP_MS = 2400


def mm(name, i=0):
    im = game('Megaman_v3/%s.png' % name); cols = im.width // 48
    return im.crop(((i % cols) * 48, (i // cols) * 48, (i % cols) * 48 + 48, (i // cols) * 48 + 48))


def tree(name, f=None):
    return half(draft('trees_r2/frames/%s%s.png' % (name, '' if f is None else '_f%d' % f)))


def vinepiece(p, t=0):
    f = 0; tt = t % sum(VINE_T)
    for i, d in enumerate(VINE_T):
        if tt < d: f = i; break
        tt -= d
    return draft('vine_r4/1x/%s/idle.png' % p, (f * 16, 0, f * 16 + 16, 16))


class Room:
    def __init__(self, name, w, h=14, c0=0, title='', t=0):
        self.name, self.w, self.h, self.c0, self.title, self.t = name, w, h, c0, title, t
        self.L = {k: {} for k in LAYERS}
        self.waders = []; self.glass = []
        self.earth = set(); self.mud = []; self.coll = {}; self.changes = []
        self.im = new(w * 16, h * 16, 'k'); self.role = Image.new('L', (w * 16, h * 16), 0)
        self.notes = []

    # ---- collision truth (from layout2, in room columns)
    def load(self, rows):
        for r, ln in enumerate(rows):
            ln = ln.ljust(self.c0 + self.w)
            for c in range(self.w):
                ch = ln[self.c0 + c]
                if ch in 'X-Vm': self.coll[(c, r)] = ch
        return self

    def change(self, cells, ch, why):
        for cr in cells:
            if ch == ' ': self.coll.pop(cr, None)
            else: self.coll[cr] = ch
        self.changes.append(why)

    # ---- tiles
    def put(self, layer, c, r, name):
        if 0 <= c < self.w and 0 <= r < self.h: self.L[layer][(c, r)] = name

    def row(self, layer, c, r, names):
        for i, nm in enumerate(names.split() if isinstance(names, str) else names):
            if nm != '.': self.put(layer, c + i, r, nm)

    def col(self, layer, c, r, names):
        for i, nm in enumerate(names.split() if isinstance(names, str) else names):
            if nm != '.': self.put(layer, c, r + i, nm)

    def mass(self, cells, top='cap', body='pv', hung=False):
        """Autotile a solid mass exactly as the terrain sets do (autotile.md): where the corner set "Mass" has a tile
        for the cell, that tile; else (1-thick parts) the rule of the edge set "Lines". Cells past the room edge
        count as part of the mass, so a mass that leaves the view has no end there."""
        cells = set(cells)
        def has(c, r): return (c, r) in cells or not (0 <= c < self.w and 0 <= r < self.h)
        bot = 'soffit' if hung else 'foot'
        CORN = {('br',): top + '_l', ('bl', 'br'): top + '_m', ('bl',): top + '_r', ('br', 'tr'): body + '_l', ('bl', 'br', 'tl', 'tr'): body,
                ('bl', 'tl'): body + '_r', ('tr',): bot + '_l', ('tl', 'tr'): bot + '_m', ('tl',): bot + '_r',
                ('bl', 'br', 'tr'): 'in_tl', ('bl', 'br', 'tl'): 'in_tr', ('br', 'tl', 'tr'): 'in_bl', ('bl', 'tl', 'tr'): 'in_br'}
        for (c, r) in cells:
            u, d, l, rt = has(c, r - 1), has(c, r + 1), has(c - 1, r), has(c + 1, r)
            want = tuple(sorted(k for k, (dc, dr) in (('tl', (-1, -1)), ('tr', (1, -1)), ('bl', (-1, 1)), ('br', (1, 1)))
                                if has(c + dc, r) and has(c, r + dr) and has(c + dc, r + dr)))
            if want in CORN: nm = CORN[want]
            elif not u and not d: nm = 'block1' if not l and not rt else 'beam_l' if not l else 'beam_r' if not rt else 'beam_m'
            elif not l and not rt: nm = 'post_cap' if not u else ('post_pend' if hung else 'post_base') if not d else 'post_mid'
            elif not u: nm = top + ('_l' if not l else '_r' if not rt else '_m')
            elif not d: nm = bot + ('_l' if not l else '_r' if not rt else '_m')
            else: nm = body + ('_l' if not l else '_r' if not rt else '')
            self.put('play', c, r, nm)

    # ---- drawing (order matters: later pieces cover earlier ones, in the picture and in the role map)
    def stamp(self, spr, x, y, role='none'):
        put(self.im, spr, x, y)
        if role:
            a = spr.getchannel('A').point(lambda v: 255 if v else 0)
            cx, cy = max(0, -x), max(0, -y)
            if cx < spr.width and cy < spr.height:
                a = a.crop((cx, cy, spr.width, spr.height))
                self.role.paste(ROLES.index(role), (max(0, x), max(0, y)), a)

    def tile(self, spr, c, r, role='none', dx=0, dy=0): self.stamp(spr, c * 16 + dx, r * 16 + dy, role)

    def backdrop(self, shift=0, sky=None):
        b = px.bkg()
        if sky: sky(self.im)
        else:
            for x in range(-(shift % b.width), self.w * 16, b.width): put(self.im, b, x, 0)

    def layer(self, name):
        for (c, r), nm in sorted(self.L[name].items(), key=lambda kv: (kv[0][1], kv[0][0])):
            im = T(nm)
            if nm in kit3.ANIM:                      # an animated tile: its frame at time t
                tt = self.t % sum(d for _, d in kit3.ANIM[nm])
                for fn, d in kit3.ANIM[nm]:
                    if tt < d: im = T(fn); break
                    tt -= d
            self.tile(im, c, r, TILES[INDEX[nm]]['role'])

    def sprite(self, spr, x, y, wade=False, reflect=0):
        """An entity. wade: its part under a mud surface becomes a dark silhouette (specs/bayou_terrain.md).
        reflect: a static mock of the door reflection (owner, 2026-12-12): a flat grey silhouette, shifted `reflect`
        px, on every glass pixel (00262D) behind it; the sheen pixels stay on top."""
        if reflect:
            q = RGB['q']; g = (0x3C, 0x3C, 0x3C, 255); a = spr.getchannel('A')
            for yy in range(spr.height):
                for xx in range(spr.width):
                    X, Y = x + xx + reflect, y + yy
                    if a.getpixel((xx, yy)) and 0 <= X < self.im.width and 0 <= Y < self.im.height and self.im.getpixel((X, Y)) == q:
                        self.im.putpixel((X, Y), g)
        self.stamp(spr, x, y, 'entity')
        if wade: self.waders.append((spr, x, y))

    def draw_earth(self, seed=1):
        rr = px.rng(seed); E = self.earth
        def e(c, r): return (c, r) in E or not (0 <= c < self.w and 0 <= r < self.h)
        mudc = {k for k, v in self.coll.items() if v == 'm'}
        for (c, r) in sorted(E, key=lambda t: (t[1], t[0])):
            if not e(c, r - 1) and (c, r - 1) not in mudc and (c, r - 1) not in self.L['play']:
                left_open = not e(c - 1, r) and (c - 1, r) not in mudc and (c - 1, r) not in self.L['play']
                right_open = not e(c + 1, r) and (c + 1, r) not in mudc and (c + 1, r) not in self.L['play']
                self.tile(sw(5 if left_open else 7 if right_open else 6), c, r, 'solid')
            else:
                rect(self.im, c * 16, r * 16, 16, 16, 'k'); self.tile(sw(69), c, r, 'solid')
                lo = not e(c - 1, r) and (c - 1, r) not in mudc and (c - 1, r) not in self.L['play']
                ro = not e(c + 1, r) and (c + 1, r) not in mudc and (c + 1, r) not in self.L['play']
                self.tile(sw(10 if lo else 12 if ro else rr.choice((15, 20, 25, 11, 20, 25))), c, r, 'solid')
                self.role.paste(ROLES.index('solid'), (c * 16, r * 16, c * 16 + 16, r * 16 + 16))

    def draw_mud(self):
        """Mud v3 (../Mud, the Water_v2 layout) in every 'm' cell, drawn as Water.kt draws water but opaque; then the
        silhouettes of the waders under the surface (503000)."""
        cells = {k for k, v in self.coll.items() if v == 'm'}
        if not cells: return
        before = self.im.copy()
        mudlib.draw_liquid(self.im, cells, self.t // 100, 'mud')
        for (c, r) in cells: self.role.paste(ROLES.index('mud'), (c * 16, r * 16 + 3, c * 16 + 16, r * 16 + 16))
        surf = {(c, r) for (c, r) in cells if (c, r - 1) not in cells}
        for spr, x, y in self.waders:
            a = spr.getchannel('A')
            for yy in range(spr.height):
                for xx in range(spr.width):
                    X, Y = x + xx, y + yy
                    if not a.getpixel((xx, yy)) or not (0 <= X < self.im.width and 0 <= Y < self.im.height): continue
                    c, r = X // 16, Y // 16
                    if (c, r) in cells and not ((c, r) in surf and Y % 16 < 5): self.im.putpixel((X, Y), mudlib.DARK)

    # ---- outputs
    def flat(self):
        f = Image.new('RGBA', self.im.size, (0, 0, 0, 255)); f.alpha_composite(self.im); return f

    def debug(self):
        g = self.flat().convert('L').point(lambda v: int(v * 0.45)).convert('RGB')
        out = g.copy(); pxo = out.load(); rp = self.role.load(); gp = g.load()
        for y in range(out.height):
            for x in range(out.width):
                ro = ROLES[rp[x, y]]
                if ro in TINT:
                    t = TINT[ro]; a = 0.45 if ro in ('background', 'mud') else 0.8
                    b = gp[x, y]; k = 0.55 + 0.45 * (b[0] / 115.0)          # keep a little of the drawing's shading
                    pxo[x, y] = tuple(int(b[i] * (1 - a) + t[i] * k * a) for i in range(3))
        return out

    def grid_png(self, layers=LAYERS, s=4):
        base = self.flat().convert('RGB').point(lambda v: int(v * 0.5)).resize((self.w * 16 * s, self.h * 16 * s), Image.NEAREST)
        d = ImageDraw.Draw(base)
        for c in range(self.w + 1): d.line((c * 16 * s, 0, c * 16 * s, base.height), fill=(70, 70, 90))
        for r in range(self.h + 1): d.line((0, r * 16 * s, base.width, r * 16 * s), fill=(70, 70, 90))
        colr = {'far': (110, 140, 110), 'bg': (150, 150, 175), 'bg2': (120, 200, 200), 'play': (255, 255, 255), 'trim': (255, 170, 90), 'fg': (230, 120, 250), 'can': (120, 220, 120)}
        for li, ln in enumerate(layers):
            for (c, r), nm in self.L[ln].items():
                d.text((c * 16 * s + 3 + (32 if li % 2 else 0), r * 16 * s + 12 + (li // 2) * 12), str(ID[nm]), fill=colr[ln])
        for (c, r) in self.earth: d.text((c * 16 * s + 3, r * 16 * s + 16), 'E', fill=(120, 230, 120))
        for c in range(self.w): d.text((c * 16 * s + 22, 2), str(self.c0 + c), fill=(255, 230, 60))
        return base

    def grid_md(self):
        out = ['# %s: tile-id grid' % self.name, '', self.title, '',
               'Ids are tile ids of `StructureKit_v3.tsx` (gid = id + first gid). `..` = no kit tile. Columns are room columns '
               '(first column = %d), rows 0-13. Layers, back to front: `far` (what you see through a bay: canopy, trunks), `bg`, `bg2` (trays, plugs, sockets, beacons over `bg`) -> tile layers behind the play layer; `play` -> `tiles1`; '
               '`trim` -> overlays and fittings over `tiles1` (lamps, pods, socket plates); `fg` and `can` (canopy) -> tile layers in front of the sprites (`tiles0`). '
               '`EE` in the play grid = bayou ground (Anokolisa swamp tiles, not in the kit); `mm` = mud (the `Mud` entity).' % self.c0, '']
        mudc = {k for k, v in self.coll.items() if v == 'm'}
        for ln in ('play', 'far', 'bg', 'bg2', 'trim', 'fg', 'can'):
            if not self.L[ln] and ln != 'play': continue
            out += ['## ' + ln, '', '```text', 'col ' + ' '.join('%3d' % (self.c0 + c) for c in range(self.w))]
            for r in range(self.h):
                cells = []
                for c in range(self.w):
                    nm = self.L[ln].get((c, r))
                    cells.append('%3d' % ID[nm] if nm else (' EE' if ln == 'play' and (c, r) in self.earth else ' mm' if ln == 'play' and (c, r) in mudc else ' ..'))
                out.append('%2d  ' % r + ' '.join(cells))
            out += ['```', '']
        used = sorted({nm for ln in self.L for nm in self.L[ln].values()}, key=lambda n: ID[n])
        out += ['## Pieces used', '', ', '.join('%d `%s`' % (ID[n], n) for n in used), '']
        return '\n'.join(out)


def legend_bar(w, s=2):
    im = Image.new('RGB', (w, 34), (24, 24, 36)); d = ImageDraw.Draw(im); x = 8; y = 4
    for k, t in LEGEND:
        tw = int(d.textlength(t)) + 30
        if x + tw > w: x = 8; y += 15
        d.rectangle((x, y + 1, x + 12, y + 11), fill=TINT[k]); d.text((x + 17, y), t, fill=(230, 230, 235)); x += tw
    return im


def save(room, folder):
    f = room.flat().convert('RGB')
    for s in (2, 4): f.resize((f.width * s, f.height * s), Image.NEAREST).save(os.path.join(folder, '%s_%dx.png' % (room.name, s)))
    dbg = room.debug().resize((f.width * 2, f.height * 2), Image.NEAREST)
    bar = legend_bar(max(dbg.width, 520))
    o = Image.new('RGB', (max(dbg.width, 520), dbg.height + bar.height), (24, 24, 36)); o.paste(dbg, (0, 0)); o.paste(bar, (0, dbg.height))
    o.save(os.path.join(folder, '%s_debug_2x.png' % room.name))
    room.grid_png().save(os.path.join(folder, '%s_grid_4x.png' % room.name))
    open(os.path.join(OUT, 'grids', '%s.md' % room.name), 'w').write(room.grid_md())
