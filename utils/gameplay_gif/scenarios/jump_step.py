"""Jump test: Mega Man runs right on flat ground, full-jumps onto a 2-tile step, short-hops, and shoots.

Every arc, speed and landing comes from the ported code; only the action times are set here.
"""
NAME = 'jump_step'

LAYOUT = """
................
................
................
................
................
................
................
................
................
................
................
...........XXXXX
.M.........XXXXX
XXXXXXXXXXXXXXXX
"""

def build(s):
    s.layout(LAYOUT)
    mm = s.megaman(spawn='M')
    mm.run_to(12.5, at=0.4)
    mm.jump(at=1.95)                # full jump, A held: clears the 2-tile step and lands on it
    mm.jump(at=3.0, hold=0.1)       # short hop: A released early, the jump cut sets vy = 0
    mm.shoot(at=3.7)
    mm.face('left', at=4.2)
    mm.shoot(at=4.3)
    mm.run_to(9.0, at=4.8)          # runs off the step and falls (FALL_GRAVITY)
    s.duration(6.4)
    s.caption('full jump onto a 2-tile step', 0.0, 2.9)
    s.caption('short hop (A released after 0.1 s), then shots', 2.9, 4.8)
    s.caption('run off the edge: fall', 4.8)
