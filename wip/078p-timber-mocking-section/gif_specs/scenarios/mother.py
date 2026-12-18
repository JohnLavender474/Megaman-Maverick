"""mother: one phase-1 loop of Mother MockingByte in the arena of layout2 `mother_room` (mother.md section 2).

She idles at the great nest, screeches (camera shake, a grounded Mega Man is stunned, a MockingByte is called into
a perch nest), throws a feather fan, drops a poop glob that becomes a sticky puddle (mud friction, 0.7 jumps),
Mega Man gets stuck and jumps out of it 3 times so it splatters, she fans again, gusts at the low line, lands with a
thump and pants on the floor, where his shots do x1.5. Mother, feathers, poop: spec numbers; Mega Man, the called
byte, its egg and bit: real code. Only Mega Man's button times are set here.
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
import specbase  # noqa: E402,F401
import layout_room  # noqa: E402
import mother  # noqa: E402,F401

NAME = 'mother'
T = 32


def build(s):
    layout_room.load(s, 'mother_room', 0, 16)
    w = s.world
    ground = [b.body for b in w.blocks if b.body.max_y == 2 * T and b.body.w >= 14 * T][0]
    nests = []
    for i, cx in enumerate((1.5, 14.5)):
        s.spawn('MockingByteNest', cx, 5, w=1, h=1, id=f'n{i + 1}', rise=2,
                return_positions=[(1.5 * T, 12.5 * T), (14.5 * T, 12.5 * T)])
    w._apply_queues()
    nests = [e for e in w.entities if e.NAME == 'MockingByteNest']
    mm = s.megaman(x=4.5, y=2)
    w.spawn('MotherMockingByte', {'nest_point': (8 * T, 11 * T), 'high_y': 9 * T, 'low_y': 2.75 * T,
                                  'left': 1 * T, 'right': 15 * T, 'ground': ground, 'nests': nests})
    s.camera(x=8, y=7)
    # the times below came from a search over the sim (code ahead of time): the only hit he takes is the called
    # byte's first glide; its 2 s of flashing carry him through the puddle beat
    mm.run_to(7.0, at=2.95)        # out of the straight-down feather lane
    mm.jump(at=4.1, hold=0.15)     # hops over the MockingBit that hatched from the byte's egg
    mm.run_to(7.5, at=4.5)         # into the fresh puddle: stuck (mud friction)
    for t in (5.1, 5.7, 6.3):
        mm.jump(at=t)              # 0.7 jumps; the 3rd that starts in it splatters it
    mm.run_to(10.0, at=6.3)        # out, away from her gust spot
    mm.face('left', at=7.0)
    for t in (7.1, 7.65):
        mm.shoot(at=t)             # the gust holds her low: standing shots hit (2 each, 0.5 s between hits)
    mm.run_to(8.7, at=9.35)        # she aims her landing at him: step aside during the tell
    mm.face('right', at=10.4)
    for t in (10.6, 11.15):
        mm.shoot(at=t)             # PANT: x1.5 (3 per shot)
    s.duration(12.4)
    s.note("Art: Fable's round-1 Mother frames ($T/art/mother_r1/1x, 96 x 72) at the game's 2 game px per art px: 6 x 4.5 tiles, not the 4 x 4 tiles (64 x 64 art) of mother.md. On the great nest (top 11 tiles up) her crest reaches 15.5 tiles: above the 14-tile room, so it is cut at the top of the screen.")
    s.note('Poses with no frame yet (tells, gust, drop, land, pant) use the nearest drawn frame (MOTHER_ART_GAPS); the tells flash white.')
    s.note("Poop puddle stickiness = the mud's x friction (20/s, bayou_terrain.md) per the owner's 'like mud does', plus mother.md's 0.7 jump scalar and no y friction (POOP_FRICTION_X).")
    s.note("Mega Man's times were found by a search over the sim (code ahead of time). No choreography of the loop avoided every hit: the called byte's glides, its MockingBit, the fans and the puddle overlap; the one hit kept here is the byte's first glide.")
    s.caption('Mother idles at the great nest', 0.0, 0.78)
    s.caption('screech: shake, stun on the ground, a byte called', 0.78, 2.08)
    s.caption('feather fan (3 lanes at 8 tiles/s)', 2.08, 3.47)
    s.caption('poop glob -> sticky puddle; the byte hits him', 3.47, 4.9)
    s.caption('stuck: slow run, 0.7 jumps; 3 jumps splatter it', 4.9, 6.55)
    s.caption('gust at the low line: push; his shots hit', 6.55, 8.17)
    s.caption('landing: tell, drop at 14 tiles/s, thump', 8.17, 10.53)
    s.caption('pant on the floor: shots do x1.5', 10.53)

