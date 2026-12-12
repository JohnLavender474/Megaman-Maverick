r"""Render a layout text file (ASCII rooms) to PNGs with real Timber Woman tiles and sprites.

Usage: python3 render_schematic.py <layout.txt> <out_dir> [--scale 1] [--grid]

Layout file format:
  === <room name> ===            (a room; rows follow, all rows the same width; 1 char = 1 tile of 32 px)
  # comment lines are ignored
  legend: <char>=<label>          (extra custom chars, drawn as a labeled colored box; any number of lines)

Built-in chars:
  ' ' or '.'  air                  X  solid ground (grass top when air above, dirt below)
  W  wooden plank block (fort)     -  thin pass-through platform (one way)      L  ladder
  ^  brambles / spikes (death)     ~  water (swim)                               m  mud water (slow, low jump)
  o  lily pad (sinks, comes back)  =  log (moving/floating log platform)        T  background tree trunk (decor)
  N  MockingByteNest with a MockingByte sleeping in it        n  empty MockingByteNest (a byte can claim it)
  r  return position of a nest (where a byte re-enters the screen)
  b  MockingBit (spawn marker)     e  MockingByteEgg (marker)   B  BabyMockingByte (art exists, no code)
  J  LumberJoe                     A  AxeJoe                    C  CanonHopper   K  Bat
  H  health / item                 0-9  player spawn             \  gate (room transition)
Unknown chars without a legend line are drawn as a magenta box with the char.
"""
import sys, os
from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
REPO = os.path.abspath(os.path.join(HERE, '..', '..'))
FR = os.path.join(REPO, 'assets/sprites/frames')
KIT = os.path.join(HERE, 'kit')
T = 32


def frame(rel, idx=0, horizontal=False):
    p = os.path.join(FR, rel)
    if os.path.isdir(p):
        p = os.path.join(p, sorted(f for f in os.listdir(p) if f.endswith('.png'))[0])
    im = Image.open(p).convert('RGBA')
    w, h = im.size
    if horizontal:
        s = h
        return im.crop((idx * s, 0, idx * s + s, s))
    s = w
    return im.crop((0, idx * s, s, idx * s + s))


def scaled(im, size):
    return im.resize((size, int(size * im.height / im.width)), Image.NEAREST)


def kit(n):
    return Image.open(os.path.join(KIT, n + '.png')).convert('RGBA')


SPR = {}


def sprites():
    if SPR:
        return SPR
    SPR['N_nest'] = scaled(frame('Decorations1/MockingByteNest.png'), 48)
    SPR['N_byte'] = scaled(frame('Enemies1/MockingByte/sleep.png'), 48)
    SPR['b'] = scaled(frame('Enemies1/MockingBit/spin.png'), 48)
    SPR['e'] = scaled(frame('Projectiles1/MockingByteEgg/whole.png'), 48)
    SPR['B'] = scaled(frame('Enemies1/BabyMockingByte.png'), 48)
    SPR['mm'] = scaled(frame('Megaman/Stand.png', 0, horizontal=True), 72)
    for c, rel, size in (('J', 'Enemies1/LumberJoe', 64), ('C', 'Enemies1/CanonHopper', 48), ('K', 'Enemies1/Bat', 48)):
        try:
            SPR[c] = scaled(frame(rel), size)
        except Exception:
            pass
    for c, rel in (('A', 'Enemies1/AxeJoe'),):
        try:
            SPR[c] = scaled(frame(rel), 64)
        except Exception:
            pass
    return SPR


def parse(path):
    rooms, legend, cur = [], {}, None
    for line in open(path).read().split('\n'):
        if line.startswith('==='):
            cur = (line.strip('= ').split()[0], [])
            rooms.append(cur)
        elif line.startswith('legend:'):
            k, v = line[7:].strip().split('=', 1)
            legend[k.strip()[0]] = v.strip()
        elif line.startswith('#') or cur is None:
            continue
        elif line.strip() == '' and not cur[1]:
            continue
        else:
            cur[1].append(line)
    out = []
    for name, rows in rooms:
        while rows and rows[-1].strip() == '':
            rows.pop()
        w = max(len(r) for r in rows)
        out.append((name, [r.ljust(w) for r in rows]))
    return out, legend


def color_for(ch):
    h = (ord(ch) * 2654435761) & 0xFFFFFF
    return ((h >> 16) & 255) | 80, ((h >> 8) & 255) | 60, (h & 255) | 60, 200


def render(name, rows, legend, grid):
    S = sprites()
    h, w = len(rows), len(rows[0])
    img = Image.new('RGBA', (w * T, h * T), (0, 0, 0, 255))
    bg = Image.open(os.path.join(FR, 'Backgrounds3/ForestBKG_v2.png')).convert('RGBA')
    bg = bg.resize((bg.width * 2, bg.height * 2), Image.NEAREST)
    for by in range(0, h * T, bg.height):
        for bx in range(0, w * T, bg.width):
            img.alpha_composite(bg, (bx, by))
    d = ImageDraw.Draw(img)
    grass, dirt, ladder, wood, vine = (kit(n) for n in ('grass', 'dirt', 'ladder', 'wood', 'vine'))
    post = []
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            px, py = x * T, y * T
            above = rows[y - 1][x] if y > 0 else 'X'
            if c == 'X':
                img.alpha_composite(grass if above not in 'XW' else dirt, (px, py))
                if above in 'XW':
                    d.rectangle((px, py, px + 31, py + 31), fill=(40, 26, 10, 255))
                    img.alpha_composite(dirt, (px, py))
            elif c == 'W':
                img.alpha_composite(wood, (px, py))
            elif c == 'T':
                img.alpha_composite(vine, (px, py))
            elif c == 'L':
                img.alpha_composite(ladder, (px, py))
            elif c == '-':
                d.rectangle((px, py, px + 31, py + 9), fill=(150, 96, 40, 255), outline=(60, 30, 0, 255))
            elif c == '=':
                d.rounded_rectangle((px, py + 6, px + 31, py + 26), 8, fill=(124, 72, 24, 255), outline=(48, 20, 0, 255))
                d.ellipse((px + 22, py + 8, px + 30, py + 24), fill=(216, 160, 96, 255))
            elif c == '^':
                for k in range(4):
                    d.polygon([(px + k * 8, py + 31), (px + k * 8 + 4, py + 10), (px + k * 8 + 8, py + 31)],
                              fill=(120, 64, 32, 255), outline=(248, 56, 0, 255))
            elif c == '~':
                d.rectangle((px, py, px + 31, py + 31), fill=(0, 88, 248, 110))
            elif c == 'm':
                d.rectangle((px, py, px + 31, py + 31), fill=(110, 80, 30, 170))
            elif c == 'o':
                d.ellipse((px, py + 20, px + 31, py + 30), fill=(0, 168, 0, 255), outline=(0, 80, 0, 255))
            elif c == '\\':
                d.rectangle((px + 8, py, px + 23, py + 31), fill=(248, 216, 120, 120))
            elif c in 'Nn':
                post.append((c, px, py))
            elif c in 'rbeBJACKH0123456789':
                post.append((c, px, py))
            elif c in ' .':
                pass
            else:
                d.rectangle((px + 2, py + 2, px + 29, py + 29), fill=color_for(c), outline=(255, 255, 255, 255))
                d.text((px + 12, py + 10), c, fill=(0, 0, 0, 255))
    for c, px, py in post:
        cx, bot = px + 16, py + 32
        if c in 'Nn':
            n = S['N_nest']
            img.alpha_composite(n, (cx - n.width // 2, bot - n.height))
            if c == 'N':
                bb = S['N_byte']
                img.alpha_composite(bb, (cx - bb.width // 2, bot - bb.height - 4))
        elif c == 'r':
            d.ellipse((px + 10, py + 10, px + 22, py + 22), outline=(248, 120, 248, 255), width=2)
        elif c.isdigit():
            m = S['mm']
            img.alpha_composite(m, (cx - m.width // 2, bot - m.height + 4))
        elif c == 'H':
            d.rectangle((px + 8, py + 12, px + 24, py + 31), fill=(248, 56, 0, 255), outline=(252, 252, 252, 255))
        elif c in S:
            s = S[c]
            img.alpha_composite(s, (cx - s.width // 2, bot - s.height))
    if grid:
        for gx in range(0, w * T, T * 4):
            d.line((gx, 0, gx, h * T), fill=(255, 255, 255, 50))
            d.text((gx + 2, 2), str(gx // T), fill=(255, 255, 255, 180))
    return img


def main():
    path, out = sys.argv[1], sys.argv[2]
    grid = '--grid' in sys.argv
    os.makedirs(out, exist_ok=True)
    rooms, legend = parse(path)
    for name, rows in rooms:
        im = render(name, rows, legend, grid)
        p = os.path.join(out, name + '.png')
        im.convert('RGB').save(p)
        print(p, im.size)
    if legend:
        print('legend:', legend)


if __name__ == '__main__':
    main()
