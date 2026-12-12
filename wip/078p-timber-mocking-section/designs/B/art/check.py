"""Checks mockup.png: NES palette, 2x2 blocks, and the background tile palettes (bg_only_1x.png)."""
import os, re
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__))
art = open(os.path.join(HERE, "../../../../../docs/ways-of-working/art.md")).read()
blk = art[art.index("```text"):art.index("```", art.index("```text") + 7)]
PAL = {tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) for h in re.findall(r"\b[0-9A-F]{6}\b", blk)}
im = Image.open(os.path.join(HERE, "mockup.png")).convert("RGB")
p = im.load()
bad_blocks = 0
off = {}
for y in range(0, im.height, 2):
    for x in range(0, im.width, 2):
        c = p[x, y]
        if not (c == p[x + 1, y] == p[x, y + 1] == p[x + 1, y + 1]):
            bad_blocks += 1
        if c not in PAL:
            off[c] = off.get(c, 0) + 1
print("size", im.size, "| 2x2 violations:", bad_blocks)
print("off-palette colors (NES px count):", {"%02X%02X%02X" % k: v for k, v in off.items()})
bg = Image.open(os.path.join(HERE, "bg_only_1x.png")).convert("RGB")
q = bg.load()
pals = set()
badt = []
for ty in range(14):
    for tx in range(16):
        cs = frozenset(q[x, y] for y in range(ty * 16, ty * 16 + 16) for x in range(tx * 16, tx * 16 + 16)) - {(0, 0, 0)}
        if len(cs) > 3:
            badt.append((tx, ty, sorted("%02X%02X%02X" % c for c in cs)))
        pals.add(cs)
maxi = [a for a in pals if not any(a < b for b in pals)]
print("bg tiles with >3 colors + backdrop:", badt)
print("bg palettes needed (maximal sets):", [sorted("%02X%02X%02X" % c for c in a) for a in maxi])
