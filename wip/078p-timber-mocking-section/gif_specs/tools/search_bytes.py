import sys, random, time
sys.path.insert(0, '/home/claude/megaman-maverick/temp/mega-refactor-078p-timber-mocking-section/gif_specs')
import specbase, layout_room
from gifkit.scene import Scene

def run(p):
    s = Scene('b')
    layout_room.load(s, 'room14', 80, 112)
    mm = s.megaman(x=6.6, y=9)
    mm.run_to(4.6, at=p['t1'])
    mm.jump(at=p['t2'], hold=p['h2'])
    mm.run_to(p['x3'], at=p['t3'])
    if p['j3']:
        mm.jump(at=p['j3'])
    mm.run_to(14.3, at=p['t4'])
    mm.run_to(19.3, at=p['t4'] + 1.55)
    mm.jump(at=p['t4'] + 1.55, at_x=15.6)
    mm.run_to(26.5, at=p['t4'] + 2.95)
    mm.jump(at=p['t4'] + 2.95, at_x=23.6)
    s.world.run(p['t4'] + 4.5)
    hurts = [t for t, e in s.world.events if 'hurt' in e]
    end = s.world.player.body.cx / 32
    return hurts, end

random.seed(3)
res = []
t0 = time.time()
for k in range(600):
    p = dict(t1=random.choice([2.0, 2.1, 2.25]), t2=random.choice([3.4, 3.45, 3.5, 3.55]),
             h2=random.choice([None, 0.15, 0.25]), t3=random.choice([3.9, 4.1, 4.25, 4.4, 4.6]),
             x3=random.choice([7.5, 8.5, 9.5, 10.3]), j3=random.choice([None, 4.9, 5.1, 5.3]),
             t4=random.choice([5.3, 5.6, 5.85, 6.1, 6.4]))
    hurts, end = run(p)
    res.append((len(hurts), -end, p, hurts[:2]))
res.sort(key=lambda r: (r[0], r[1]))
print(time.time() - t0)
for r in res[:8]:
    print(r)
