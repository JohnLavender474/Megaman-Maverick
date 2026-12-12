"""ASCII parts of the Gator, round 2. K black, G green, W white (steel), R red, '.' keep, '_' erase. Faces left.
Palette rule that shapes the design: red (lens, mouth lining, belly light) never shares an 8x8 cell with green.
The steel head keeps the lens in the cell column x 16..23; green armor starts at x 24."""
# Head, jaws shut: interlocked saw teeth, hinge bolt. 17 x 15, origin (6, 14) in the crawl pose. Eye patch (5 x 3) at (9, 2).
HEAD = """
..........KKKKK..
.........KWWWWWK.
.........KKKKKWK.
.KKK....KKRRKKWWK
KWWWK...KWRRKKWWK
KWKWWKKKKWKKKKWWK
KWWWWWWWWWWWWKWWK
KWWWWWWWWWWWWKWWK
KWKWWWKWWWKWKKWWK
KKWKWKWKWKWKWWKWK
KWWWKWWWKWWKWWKWK
KWWWWWWWWWWWKKWWK
.KWWWWWWWWWWWWWWK
..KKWWWWWWWWWWKK.
....KKKKKKKKKK...
"""
# Head, jaws half open. 17 x 17, same origin as the shut head.
HEAD_HALF = """
..........KKKKK..
.........KWWWWWK.
.........KKKKKWK.
.KKK....KKRRKKWWK
KWWWKKKKKWRRKKWWK
KWKWWWWWKWKKKKWWK
KWWWWWWWWWWWWKWWK
KKWKWWWWWWWWWKWWK
.KWRWKWKWWWWKKWWK
..RRWRWRWKKKWWKWK
..RRRRRWKWKKWWKWK
..RWRWRWKWKWKKWWK
..RWKWKWWWWWWWWWK
.KKWWWWWWWWWWWWK.
KWWWWWWWWWWWWWK..
KWWWWWWKKKKKKK...
.KKKKKK..........
"""
# Head, jaws wide open (telegraph, leap). 17 x 21, its row 5 is the shut head's row 0.
HEAD_WIDE = """
.KK..............
KWWKK............
KWKWWKK..........
KWWWWWWKK........
KKWWWWWWWK.......
.KWKWWWWWKKKKKK..
..RRWKWWWKWWWWWK.
...RRRWKWKKKKKWK.
....RRRRWKRRKKWWK
.....RRRKKRRKKWWK
......RRRKKKKKWWK
......RRKWKWWKWWK
......RRKWKWKKWWK
.....RRRRWKKWWKWK
....RRRWRWKKWWKWK
...WRWKWKWWWKKWWK
..RWKWWWWWWWWWWWK
.KKWWWWWWWWWWWWK.
KWWWWWWWWKKKKKK..
KWWWWWKKK........
.KKKKK...........
"""
# Eye patches, 5 x 3 at head (9, 2).
EYE_SHUT = """
KKKKK
WWWWK
KKKKK
"""
EYE_WIDE = """
KWWWK
WWRWK
KWWWK
"""
EYE_ANGRY = """
KKKKK
KKRRK
RRRKK
"""
EYE_FLASH = """
KRRKK
RWWRK
RWWRK
"""
EYE_DIZZY_A = """
KWKWK
KKWKK
KWKWK
"""
EYE_DIZZY_B = """
KKWKK
KWWWK
KKWKK
"""
# Body: two back plates and a three-part tail, one hull, a steel scute on each segment. 22 x 13.
# SEGS = column ranges of the segments (they share a seam column).
BODY = """
...K..................
..KWK....K............
..KWK...KWK...........
.KKWKK..KWK..K........
KWWGGGKKKWKKKWK.......
KWGGGGKWWGGKKWK.......
KGGGGGKWGGGKWGKKKK....
KGGGGGKGGGGKGGKWGKKKK.
KGGWGGKGGGGKGGKGGKWGGK
KGGGGGKGGWGKGGKGGKKKK.
KGGGGGKGGGGKGGKKKK....
KKWWWWKWWWKKKKK.......
.KKKKKKKKKK...........
"""
SEGS = ((0, 6), (6, 11), (11, 14), (14, 17), (17, 21))
# Body on its back (dizzy): the steel belly hatch with the red core light (weak spot) is up; the scutes dig into the ground.
BELLYUP = """
..KKKKKK..............
.KWWWWWWKKKKK.........
KWWWWWWWWKGGGKK.......
KWWKKKKWWKGGGGKKKK....
KWKRRRRKWKGGGGKGGKKKK.
KWKRRRRKWKWGGGKGGKWGGK
KWWKKKKWWKGGGGKGGKKKK.
KWWWWWWWWKGGWGKKKK....
KWWWWWWWWKGGGGK.......
KKWKKWKKWKKKKK........
.KKKKKKKK.............
"""
LEG = """
.KKKK..
KGGGGK.
KGGGGK.
.KGGK..
KWKWKWK
KKKKKKK
"""
LEG_FWD = """
...KKKK.
..KGGGGK
..KGGGK.
.KKGGK..
KWKWKWK.
KKKKKKK.
"""
LEG_BACK = """
.KKKK...
KGGGGK..
.KGGGK..
..KGGKK.
.KWKWKWK
.KKKKKKK
"""
LEG_LIFT = """
.KKKK..
KGGGGK.
KGGGK..
KWKWKK.
KKKKK..
"""
LEG_LONG = """
.KKKK..
KGGGGK.
KGGGGK.
.KGGK..
.KGGK..
.KKKK..
.KGGK..
.KGGK..
KWKWKWK
KKKKKKK
"""
LEG_FLAT = """
...KKKK.
.KKGGGGK
KWKWKGGK
KKKKKKKK
"""

# Effects (white, no outline).
BUBBLE_S = """
.W.
W.W
.W.
"""
BUBBLE_L = """
.WW.
W..W
W..W
.WW.
"""
SPARK_S = """
.W.
WWW
.W.
"""
SPARK_L = """
W..W..W
.W.W.W.
..WWW..
WWWWWWW
..WWW..
.W.W.W.
W..W..W
"""
TICKS = """
W..
.W.
...
WW.
...
.W.
W..
"""
DUST_A = """
..W...W
.WW.W..
WWWW..W
"""
DUST_B = """
W...W..
..WW..W
.WWWW..
"""
# Overhead sprite frames, 16 x 16, palette B.
Z_1 = """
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
.KKKKKK.........
.KWWWWK.........
.KKKWKK.........
..KWKK..........
.KKWKKK.........
.KWWWWK.........
"""
Z_BIG = """
KKKKKKKK
KWWWWWWK
KKKKWWKK
..KWWKK.
.KWWKK..
KKWWKKKK
KWWWWWWK
KKKKKKKK
"""
Z_SMALL = """
KKKKKK
KWWWWK
KKKWKK
.KWKK.
KKWKKK
KWWWWK
KKKKKK
"""
Z_TINY = """
KKKKK
KWWWK
KKWKK
KWWWK
KKKKK
"""
ALERT = """
.KKKK.
KRRRRK
KRRRRK
KRRRRK
KRRRRK
.KRRK.
.KRRK.
.KRRK.
..KK..
.KKKK.
KRRRRK
KRRRRK
.KKKK.
"""
STAR = """
..K..
.KWK.
KWWWK
.KWK.
..K..
"""
STAR_S = """
.W.
WRW
.W.
"""
