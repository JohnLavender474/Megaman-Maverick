"""Hard checks of the transition strips: the rules of ../../scripts/check.py that apply to them, and the joins. Exit 1 on a violation."""
import json
from trans import *
MUD = ('lurk_turn', 'uncurl_mud', 'climb_start', 'mud_in'); ANGRY = ('spin_turn', 'spin_stop', 'spin_bump'); MOUTH = ('dizzy_in', 'dizzy_out')
RED = COL['R']; bad = []; worst = 0; used = set(); E = json.load(open(HERE_T + '/eye_boxes.json'))
have = {p[:-4] for p in os.listdir(TOUT + '/strips/1x')}
if have != set(STRIPS): bad.append(f'strip set: {have ^ set(STRIPS)}')
r6 = {p[:-4] for p in os.listdir(OUT + '/strips/1x')}
if have & r6: bad.append(f'name already used in round 6: {have & r6}')
hubref = b.spin(0)
for key, (tm, _) in STRIPS.items():
    im = Image.open(f'{TOUT}/strips/1x/{key}.png').convert('RGBA')
    if im.size != (48, 32 * len(tm)): bad.append(f'{key}: size {im.size}'); continue
    if up(im, 2).tobytes() != Image.open(f'{TOUT}/strips/2x/{key}.png').convert('RGBA').tobytes(): bad.append(key + ': 2x is not the double of 1x')
    fr = split(im, 32)
    if len({f.tobytes() for f in fr}) != len(fr): bad.append(key + ': equal frames')
    for i, f in enumerate(fr):
        n = f'{key}[{i + 1}]'; cols = {c for _, c in f.getcolors(9999)}
        if any(c[3] not in (0, 255) or c[3] and c[:3] not in NES for c in cols): bad.append(n + ': color')
        ok = set(ICE.values()) | {COL['K'], COL['W']} if key.startswith('frozen') else set(COL.values())
        if {c for c in cols if c[3]} - ok: bad.append(n + ': off the gator palette')
        if not key.startswith('frozen'): used |= {c for c in cols if c[3]}
        worst = max([worst] + [len(c) for _, _, c in cells(f)])
        if f.getbbox()[3] != 32: bad.append(n + ': not on the ground line')
        if key not in MUD and sum(f.getpixel((x, 31)) == COL['K'] for x in range(48)) < 14: bad.append(n + ': no contact shadow')
        if key.startswith('frozen'): continue
        reds = [(x, y) for y in range(32) for x in range(48) if f.getpixel((x, y)) == RED]
        boxes = E[key][i]
        if not boxes: bad.append(n + ': no eye')
        ineye = [p for p in reds if any(q[0] <= p[0] < q[2] and q[1] <= p[1] < q[3] for q in boxes)]
        if key in ANGRY:
            if not ineye or len(ineye) != len(reds): bad.append(n + ': the red lens')
            x0, y0 = boxes[0][0], boxes[0][1]         # the hub is the one of spin, pixel for pixel
            if any(f.getpixel((x0 + a, y0 + c)) != hubref.getpixel((21 + a, 18 + c)) for a in range(7) for c in range(7) if math.hypot(a - 2.5, c - 2.5) <= 4.7): bad.append(n + ': the hub differs from spin')
        else:
            if ineye or any(q[4] != 'plain' for q in boxes): bad.append(n + ': red eye in a calm state')
            if reds and key not in MOUTH: bad.append(n + ': red px')
if worst > 8 or len(used) > 9: bad.append(f'E1/E2 limits: {worst} in a cell, {len(used)} in all')
print(len(STRIPS), 'strips,', sum(len(v[0]) for v in STRIPS.values()), 'frames |', len(used), 'colors, worst 8x8 cell', worst, '(the r6 exceptions allow 9 and 8)')
print('\n'.join(bad) or 'ALL HARD CHECKS PASS'); sys.exit(1 if bad else 0)
