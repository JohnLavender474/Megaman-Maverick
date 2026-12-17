"""ASCII parts of round 6 (the mud states). Same letters as parts.py. Rule of these parts: in the mud only the ALPHA of a
frame is seen (one flat black shape), so every gap that must read (between the jaws, the teeth, the claws, a leg and
the belly) is transparent here, not an inner black line."""
# ---- skull and jaw for an OPEN mouth: the fangs stand free in the gap ---------------------------------------------
SKULL_O = """
......................
..................KK..
.................KDDK.
.KK..............KDDDK
KLLK......KK....KKGGGK
KLLLKKKKKKLLKKKKKGGGGK
KLLLLLLLLLLLLLLGGGGGDK
KGGGGGGGGGGGGGGGGGGGDK
KGGGGGGGGGGGGGGDKSWKDK
KKKKKKKKKKKKKKKKKSNKK.
KWWK.KWWK.KWWK.KK.....
.WW...WW...WW.........
"""
JAW_OPEN = """
...W....W....W...
..WWK..WWK..WWK..
KKKKKKKKKKKKKKKKK
KWWWWSSSSSSSSNNNK
.KSSSSSSSSNNNNNK.
..KKKKKKKKKKKKK..
"""
# ---- the jaw of the swim pose: a hair open, so that the mouth line shows as a slit at the snout -------------------
SKULL_S = """
......................
..................KK..
.................KDDK.
.KK..............KDDDK
KLLK......KK....KKGGGK
KLLLKKKKKKLLKKKKKGGGGK
KLLLLLLLLLLLLLLGGGGGDK
KGGGGGGGGGGGGGGGGGGGDK
KWWKWWKWWKWWKWWDKSWKDK
KKKKKKKKKKKKKKKKKSNKK.
"""
JAW_S = """
KKKKKKKKKKKKKKKKKKK.
KWWWWSSSSSSSSNNNNK..
.KSSSSSSSSNNNNNKK...
..KKKKKKKKKKKKK.....
"""
# ---- swim strokes. Front limb: shoulder box 6 px wide. (dx, dy) of the shoulder's top-left is in mud.py ------------
SF_FWD = """
.......KKKK.
......KLLLGK
.....KLLLGGK
....KLLLGDK.
...KLLLGDK..
..KLLGGKK...
.KGGGGGK....
.KWKWKWK....
..W.W.W.....
..K.K.K.....
"""
SF_DOWN = """
.KKKK...
KLLLGK..
KLLLGGK.
.KLLGGK.
.KLLGDK.
.KLLGDK.
KGGGGGK.
KWKWKWK.
.W.W.W..
.K.K.K..
"""
SF_BACK = """
.KKKK.......
KLLLGK......
KLLLGGK.....
.KLLLGGKK...
..KKLLGGGK..
....KKGGGGK.
......KWKWKW
.......W.W.W
.......K.K.K
"""
SF_TRAIL = """
.KKKK..........
KLLLGKKKK......
KLLLLLLGGKKK...
.KGGGGGGGGWWSK.
..KKKKKKKGKKK..
.........KWWSK.
..........KKK..
"""
SF_TUCK = """
...KKKK.
..KLLLGK
.KLLLGGK
KLLLGGK.
KGGGGK..
KWKWKWK.
.W.W.W..
"""
# ---- hind limb: thigh plate with the brass pivot, piston shin, webbed foot with long claws -------------------------
SH_FWD = """
......KKKKK..
....KKLLLLLK.
..KKLLLLYYGK.
.KLLLLGGYYGK.
.KLLGGGGGGK..
.KGGKKKKKK...
.KWSK........
.KLGGK.......
KGGGGGK......
KWKWKWK......
.W.W.W.......
.K.K.K.......
"""
SH_DOWN = """
..KKKKK...
.KLLLLLK..
KLLLLYYGK.
KLLLGYYGK.
KGGGGGGGK.
.KKKWSKK..
...KWSNK..
...KLGGK..
..KLGGGGK.
..KWKWKWK.
...W.W.W..
...K.K.K..
"""
SH_BACK = """
.KKKKK.........
KLLLLLKK.......
KLLLYYGGK......
KLLGYYGGGK.....
.KGGGGGGGKK....
..KKKKKWWSKK...
.......KSSLGK..
........KLGGGK.
.........KWKWKW
..........W.W.W
..........K.K.K
"""
SH_TRAIL = """
.KKKKK............
KLLLLLKKK.........
KLLLYYGGSKKKKK....
KGGGYYGGNSLLGGWWK.
.KKKKKKKKKGGGKKK..
.........KKKGWWWK.
...........KKKKK..
"""
SH_TUCK = """
....KKKKK.
..KKLLLLLK
.KLLLLYYGK
KLLLGGYYGK
KGGGGGGGK.
.KKKWSKK..
...KLGGK..
..KGGGGGK.
..KWKWKWK.
...W.W.W..
"""
