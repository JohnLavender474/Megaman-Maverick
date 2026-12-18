import sys, os
sys.path.insert(0, '/home/claude/megaman-maverick/temp/mega-refactor-078p-timber-mocking-section/gif_specs')
import specbase
from gifkit.scene import Scene, load_scenario
m = load_scenario(sys.argv[1]); s = Scene('p'); m.build(s)
w = s.world
names = sys.argv[3].split(',') if len(sys.argv) > 3 else []
step = float(sys.argv[2])
nxt = 0
while w.t < s.seconds:
    w.step_frame()
    if w.t >= nxt:
        nxt += step
        row = [f'{w.t:5.2f} MM({w.player.body.cx/32:5.2f},{w.player.body.y/32:4.2f})']
        for e in w.entities:
            if e.NAME in names and e.body is not None:
                row.append(f'{e.NAME[:6]}({e.body.cx/32:5.2f},{e.body.cy/32:4.2f}{","+e.state if hasattr(e,"state") and isinstance(e.state,str) else ""})')
        print(' '.join(row))
for t, e in w.events:
    if 'hurt' in e: print('HURT', t, e)
