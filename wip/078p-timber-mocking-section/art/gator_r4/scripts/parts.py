"""ASCII parts of the Gator, round 4 ("Dredge Gator", 3/4 view, four legs). Faces left. Light from the top left.
The camera is a little above the near side: top planes (snout top, back, tail top) show in the light green B with
L highlights, side planes in G, undersides in D, the far side and everything behind the body in D/T.
K outline | L B G D T green armor (T = deep shadow, also dark steel) | W S N steel | R M lens/mouth | Y O brass.
'.' keep, '_' erase."""
# ---- head, mouth shut. 22 x 14. Lens patch 3 x 2 at (13, 4). ---------------------------------------------------
HEAD = """
..............KKKK....
...........KKKWWSSK...
.KK........KNKWSSSNK..
KBDK.KK...KKTKKKKKNNK.
KLBBKBDKKKBBKRRWKSNTK.
KLLBBBBBBBBBKRRRKNTKKK
KBBBBLLLLBBBBKKKKTKGGK
KGGGGGGGGGGGGGGGGKGGDK
KDGGDGGDGGDGGDGGKSWKDK
KWKWKWKWKWKWKWKKKSNKK.
KSWWWSSSSSSSSSNNKKKK..
KSSSSSSSSSSSSNNTK.....
.KNNNNNNNNNNTTTK......
..KKKKKKKKKKKKK.......
"""
EYE_OPEN = "RRW\nRRR"
EYE_ANGRY = "KKK\nWRR"
EYE_SHUT = "SSN\nKKK"
EYE_FLASH = "YWW\nYYW"
EYE_SQUINT = "KSK\nSKS"
# ---- torso. 18 x 18. --------------------------------------------------------------------------------------------
TORSO = """
.......KKKK.......
......KWWSNK......
......KKKKKK......
.......KSNK.......
.......KSNK....K..
..K....KSNK...KWK.
.KWKKKKKSNKKKKKWSK
KKWSKBBKTTKBBBKKNK
KBKKBLLLBBDBLLLBBK
KBLLLBBBBBDKKKBBBK
KGBBBGGGGGKYWYKGGK
KGGGGGGGGGKYYOKGDK
KGGGGGGGGGDKKKGDDK
KDGGGDDDDDKGDDDDDK
KDDDDDDDDDKDDDDDTK
KTNSNNSNNSNNSNNSTK
.KKKKKKKKKKKKKKKK.
"""
# ---- tail. 13 x 11. Three wave segments: columns 0-3, 4-8, 9-12. -------------------------------------------------
TAIL = """
...K.........
..KWK........
KKKWSKK......
BBKKNBBKK....
LLBBDLLBBKK..
BBBBDBBBBBBKK
GGGGDGGGGBSWK
GGGDKGGGDKNNK
DDDDKDDDKKKK.
DDKKKKKKK....
KKK..........
"""
# ---- legs. Hand-drawn whole-limb poses, 12 rows, feet on the last row. Sprawling: a thick armored upper limb leaves
# the lower flank and runs out to the elbow/knee (steel pivot bolt W S / S N); front elbows point back, hind knees point
# forward; an armored lower limb, a steel cuff and three flat steel claws. Shoulder/hip dome: columns 4..11, rows 0..4.
F_REACH = """
......KKKK....
.....KLLBBKK..
....KLLBBBBGK.
....KLBBBBGGGK
...KKBBBGGKWSK
..KLBBGGGDKSNK
.KLBBGGDDKKKK.
.KBBGGDKK.....
.KBGGDK.......
.KSSSNK.......
KWWKWKWK......
KKKKKKKK......
"""
F_MID = """
......KKKK....
.....KLLBBKK..
....KLLBBBBGK.
....KLBBBBGGGK
....KBBBGGKWSK
.....KGGGDKSNK
......KKBGGDK.
......KLBGDK..
.....KKBGGDK..
.....KSSSSNK..
....KWWKWWKWK.
....KKKKKKKKK.
"""
F_PUSH = """
......KKKK.....
.....KLLBBKK...
....KLLBBBBGK..
....KLBBBBGGK..
....KBBBGGWSK..
.....KKGGDSNK..
.......KBGGDK..
.......KLBGGDK.
........KBGGDK.
........KSSSNK.
.......KWWKWKWK
.......KKKKKKKK
"""
F_LIFT = """
......KKKK.KK.
.....KLLBBKWSK
....KLLBBBBSNK
....KLBBBGGGK.
....KBBGGGDK..
....KKBGGDK...
...KLBGGDK....
...KBGGDK.....
..KSSSNK......
.KWKWWKK......
.KKKKKK.......
"""
H_REACH = """
......KKKK....
....KKBLLBK...
..KKBLLBBBGK..
.KLBBBBBBGGK..
KWSKBBGGGDDK..
KSNKGGGDKKK...
KKLBGDKK......
.KLBGDK.......
.KBGGDK.......
.KSSSNK.......
KWWKWKWK......
KKKKKKKK......
"""
H_MID = """
......KKKK....
....KKBLLBK...
...KBLLBBBGK..
..KLBBBBBGGK..
.KWSKBBGGGDK..
.KSNKGGGGDK...
..KKLBGDKK....
....KLBGDK....
....KBGGDKK...
....KSSSSNK...
...KWWKWWKWK..
...KKKKKKKKK..
"""
H_PUSH = """
......KKKK.....
.....KBLLBK....
....KBLLBBGK...
...KLBBBBGGK...
...KWSBBGGDK...
...KSNKGGGDK...
....KKKLBGGDK..
.......KLBGDK..
........KBGGDK.
........KSSSNK.
.......KWWKWKWK
.......KKKKKKKK
"""
H_LIFT = """
..KK..KKKK....
.KWSKKBLLBK...
.KSNBLLBBBGK..
..KLBBBBBGGK..
..KBBGGGGDK...
...KLBGGDK....
...KBGGDK.....
...KBGDK......
..KSSSNK......
.KWKWWKK......
.KKKKKK.......
"""

# resting / special limb poses ------------------------------------------------------------------------------------
F_FLAT = """
......KKKK....
.....KLLBBKKK.
.KKKKKLBBBGWSK
KWWKSSKBGGDSNK
KWKWSNKKKKKKK.
KKKKKKK.......
"""
H_FLAT = """
....KKKK......
.KKKBLLBKKKKK.
KWSBBBBGKSKWWK
KSNGGGDDKNWKWK
.KKKKKKKKKKKKK
"""
TUCK = """
..KKKK........
.KLLBBKKKKKK..
KLBBBGGWSSKWWK
KBGGGDDSNNKWKK
.KKKKKKKKKKKK.
"""
STRAIGHT = """
......KKKK....
.....KLLBBK...
....KLLBBBGK..
....KLBBBGGK..
....KBBGGWSK..
.....KGGDSNK..
.....KLBGDK...
.....KLBGDK...
.....KBGGDK...
.....KBGGDK...
.....KBGGDK...
.....KSSSNK...
....KWWKWKWK..
....KKKKKKKK..
"""
# ---- open jaws: the skull and the jaw are hinged apart in build.py (whole-pixel shear), the mouth is filled there
JAW_O = """
KWKWKWKWKWKWKWKK.
KSWWWSSSSSSSSSNNK
KSSSSSSSSSSSSNNTK
.KNNNNNNNNNNTTTK.
..KKKKKKKKKKKKK..
"""
EYE_POP = """
KWWWK
WWWWW
WWKWW
KWWWK
"""
# ---- dizzy: belly-up, drawn for this pose. The belly (brass hatch = weak spot) is now the lit top plane. ----------
DZ_HEAD = """
..KKKKKKKKKKKK........
.KWWWWWSSSSSSNK.......
KWSSSSSSSSSSNNTK......
KWKWKWKWKWKWKNNK......
.KRRRRRRRRMMMKKKKKKK..
KWKWKWKWKWKWKWKKKSWKK.
KBGGBGGBGGBGGBGGKSNKGK
KGGGGGGGGGGGGGGGGKGGDK
KGGGGGDDDGGGKWWWKTKGDK
KDDGGDDDDDDKWKKWWKNKKK
KDGDKDTKKKDKWWKKWKNTK.
KDTK.KK...KKKWWWKNNK..
.KK.........KKKKKNK...
..............KKKK....
"""
DZ_EYE_A = "KWWWK\nWKKWW\nWWKKW\nKWWWK"
DZ_EYE_B = "KWWWK\nWWKKW\nWKKWW\nKWWWK"
DZ_TORSO = """
.KKKKKKKKKKKKKKKK.
KSNKYYYYWWYYKYYYOK
KSNKYWYYYYYOKYYOOK
KSNKYYYYYOOOKYOOOK
KLLBKKKKKKKKKBBBBK
KBBBBBBGGGDGGGGGGK
KGGGGGGGGGDGGGGGDK
KGGGGGGGGGDGGGGDDK
KDDGGDDDDDKDDDDDTK
KTKKDDDKKKKKDDKKKK
.KWSKKKK.KSNKKK...
..KK......KK......
"""
DZ_TAIL = """
KKKKKKKK....
BBBBDBBBKKK.
GGGGDGGGGSWK
GGGDKGGDKNNK
DDDKKNKK.KK.
KKKSNK......
..KKK.......
"""
DZ_LEG_A = """
KKKKK..
KWKWKK.
KKSSNK.
.KLBGDK
..KBGDK
.KWSGDK
.KLBGDK
.KBGGDK
.KBGGDK
"""
DZ_LEG_B = """
..KKKKK
.KKWKWK
.KSSNKK
KLBGDK.
KBGDK..
KWSGDK.
KLBGDK.
KBGGDK.
KBGGDK.
"""
TONGUE = """
RR.
KRR
.KR
"""
# Effects
BUB_S = """
.W.
W.W
.W.
"""
BUB_L = """
.WWW.
W.W.W
W...W
W...W
.WWW.
"""
PUFF_S = """
.SW.
SWWS
.SS.
"""
PUFF_L = """
.SWW.
SWWWS
SWWSS
.SS..
"""
SPARK_L = """
...W...
.Y.W.Y.
..YWY..
WWWWWWW
..YWY..
.Y.W.Y.
...W...
"""
SPARK_S = """
..W..
.YWY.
WWWWW
.YWY.
..W..
"""
DUST_A = """
..S...
.SWS.W
SWWWS.
"""
DUST_B = """
....W.
.S....
SWS..S
"""
# ---- overhead 16 x 16 -------------------------------------------------------------------------------------------
Z_S = """
KKKKKK
KWWWWK
KKKWSK
KWSKKK
KWWWWK
KKKKKK
"""
Z_M = """
KKKKKKK
KWWWWWK
KKKKWSK
.KWSKK.
KWSKKKK
KWWWWWK
KKKKKKK
"""
Z_L = """
KKKKKKKKK
KWWWWWWWK
KSSSSWWSK
KKKKWWSKK
..KWWSK..
KKWWSKKKK
KWWSSSSSK
KWWWWWWWK
KKKKKKKKK
"""
ALERT = """
.KKKKK.
KWYYYYK
KWYYYYK
KWYYYYK
.KWYYK.
.KWYYK.
.KWYYK.
..KYK..
..KKK..
.KKKKK.
.KWYYK.
.KYYYK.
.KKKKK.
"""
STAR_L = """
..K..
.KWK.
KWYWK
.KYK.
..K..
"""
STAR_S = """
.K.
KYK
.K.
"""
