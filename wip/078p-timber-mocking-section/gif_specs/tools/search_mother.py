import sys, itertools, time
sys.path.insert(0, '/home/claude/megaman-maverick/temp/mega-refactor-078p-timber-mocking-section/gif_specs')
import specbase, layout_room, mother
from gifkit.scene import Scene
import importlib.util
spec = importlib.util.spec_from_file_location('ms', 'scenarios/mother.py'); ms = importlib.util.module_from_spec(spec); spec.loader.exec_module(ms)

def run(px, hop_t, run_t, jumps, until=8.3, pre=7.0, esc=None):
    s = Scene('m')
    # build arena only
    layout_room.load(s, 'mother_room', 0, 16)
    w = s.world; T = 32
    ground = [b.body for b in w.blocks if b.body.max_y == 2 * T and b.body.w >= 14 * T][0]
    for i, cx in enumerate((1.5, 14.5)):
        s.spawn('MockingByteNest', cx, 5, w=1, h=1, id=f'n{i+1}', rise=2, return_positions=[(1.5*T, 12.5*T), (14.5*T, 12.5*T)])
    w._apply_queues()
    nests = [e for e in w.entities if e.NAME == 'MockingByteNest']
    mm = s.megaman(x=4.5, y=2)
    w.spawn('MotherMockingByte', {'nest_point': (8*T, 11*T), 'high_y': 9*T, 'low_y': 2.75*T, 'left': T, 'right': 15*T, 'ground': ground, 'nests': nests})
    mm.run_to(pre, at=2.95)
    mm.jump(at=hop_t, hold=0.15)
    mm.run_to(px, at=run_t)
    for t in jumps:
        mm.jump(at=t)
    if esc:
        mm.run_to(esc[0], at=esc[1])
    w.run(until)
    hurts = [(t, e) for t, e in w.events if 'hurt' in e]
    splat = any('splatters' in e for _, e in w.events)
    return hurts, splat, w

best = []
t0 = time.time()
import random
random.seed(2)
for k in range(1500):
    pre = random.choice([6.6, 7.0, 7.5, 8.0])
    px = random.choice([4.25, 4.35, 7.5, 7.55, 7.6])
    hop_t = random.choice([4.0, 4.1, 4.2, 4.3])
    run_t = random.choice([3.7, 3.9, 4.1, 4.3, 4.5])
    j1 = random.choice([4.9, 5.0, 5.1, 5.2, 5.3])
    dj = random.choice([0.6, 0.65, 0.7])
    jumps = (j1, j1 + dj, j1 + 2 * dj)
    esc = (random.choice([10.0, 11.5, 2.5, 3.0]), jumps[2] + random.choice([0.0, 0.1, 0.25, 0.45]))
    hurts, splat, w = run(px, hop_t, run_t, jumps, pre=pre, esc=esc)
    if splat:
        best.append((len(hurts), pre, px, hop_t, run_t, jumps, esc, hurts[:3]))
print(time.time() - t0, len(best))
best.sort(key=lambda b: b[0])
for b in best[:12]:
    print(b)
