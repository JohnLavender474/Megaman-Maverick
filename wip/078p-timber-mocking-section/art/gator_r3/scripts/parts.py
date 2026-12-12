"""ASCII parts of the Gator, round 3 ("Dredge Gator"). Faces left. Light from the top left.
K outline | G hull green, L pale highlight, D shade | W steel light, S steel mid, N steel dark | R lens / mouth, M deep mouth
| Y brass (gauge, belly hatch, sparks). '.' keep, '_' erase."""
# Upper head: long green hull snout with a nostril vent bump, a steel visor turret with the red lens, the upper row of
# square steel teeth, the jaw hinge bolt. 20 x 11. Lens patch (3 x 2) at (9, 4).
SKULL = """
...........KKKK.....
.........KKWWWWK....
........KWWSSSSSK...
........KKKKKKNSK...
.KKK....KWRRKSKNK...
KLLGK.KKKRRRKSKSKK..
KLGGGKLLLKKKKKKGGGK.
KGKKGGGGGGGLLGGGGGDK
KGGGGGGGGKGGGGKKKKDK
KDDDGGDDDKDDDKSWSKKK
KWWKKWWKKWWKKKSSSK..
"""
# Lower jaw: a steel dredge bucket with the lower teeth. 20 x 4, sits under SKULL row 10.
JAW = """
KKKWWKKWWKKWWKKKKK..
.KSSSSSSSSSSSSNK....
..KWWSSSSSSSNNK.....
...KKKKKKKKKKK......
"""
# Jaws half open (telegraph frame 1). 20 x 18, same origin as SKULL.
HEAD_HALF = """
...........KKKK.....
.........KKWWWWK....
.KKK....KWWSSSSSK...
KLLGKK..KKKKKKNSK...
KLGGGGKKKKKKKSKNK...
KGKKGGGGKWRRKSKSKK..
KGGGGGGLLKKKKKKGGGK.
.KWWKGGGGGGLLGGGGGDK
..KKWWKGGKGGGGKKKKDK
..RRKKWWKKDDDKSWSKKK
..MRRRKKWWKKKKSSSK..
..MMRRRRKKRRMKKKK...
..KKRRRRRRWWKKNK....
.KWWKKWWKKSSSSNK....
KSKKWWKKSSSSSNK.....
KWWSSSSSSSNNK.......
.KKKKKKKKKKK........
"""
# Jaws wide open (telegraph frame 2, leap). 21 x 22; its row 5 is SKULL row 0 (the turret tips back 1 px).
HEAD_WIDE = """
..KKK................
.KLLGKK..............
.KLGGGGKK............
KGKKGGGGGKK.KKKK.....
KGGGGGGGGGLKWWWWK....
.KWWKGGGGGKWWSSSSK...
..KKWWKGGGKKKKKNSK...
...RKKWWKGKYYWKSNK...
...RRRKKWKKYYYKSKSKK.
....RRRRKKWKKKKKGGGGK
....MRRRRRKKWGGGGGGDK
....MMRRRRRRKKGGKKKKK
.....MMRRRRRRMKKSWSKK
.....MMMRRRRMMKSSSK..
....KMRRRRRMMKKKKK...
...KWWRRRRRKKSNK.....
..KWWKWWRRKSSSNK.....
.KSKKKWWKKSSSNK......
KSSSSSKKSSSSNK.......
KWWSSSSSSSSNK........
.KKWSSSSNNKK.........
...KKKKKKK...........
"""
# Lens patches, 3 x 2 at SKULL (9, 4).
EYE_OPEN = "WRR\nRRR"
EYE_ANGRY = "KKK\nWRR"
EYE_SHUT = "SSS\nKKK"
EYE_FLASH = "YWW\nYYW"
EYE_SQUINT = "KSK\nSKS"
# Startled eye: the shutter snaps fully open. 5 x 4 at SKULL (8, 2).
EYE_POP = """
KWWWK
WWWWW
WWKWW
KWWWK
"""
# Torso: ribbed neck bellows, two armor shells, the exhaust stack with a rain cap between them, a steel saw fin, the pressure gauge,
# rivets, the steel chassis rail. 17 x 16. Stack = rows 0..5, shells = rows 6..13, rail = rows 14..15.
TORSO = """
.......KKKK......
.......KWSK......
.......KKKK......
......KWSK.......
......KWSK....K..
......KWSK...KWK.
.KKKKKKKKKKKKKWSK
KDKLLLGKKKKLLLGKK
KGKLLGGGKKLLGGGGK
KDKLGGGGGKLGGGGGK
KGKGKKGGGKGGGGGGK
KDKKYYKGGKGGGGGDK
KGKKYKKGDKGWGRDK.
KKKKKKDDKKKDDKK..
.KSWSSWSSWSSKK...
..KKKKKKKKKK.....
"""
# Tail: two segments, a saw fin, a steel tip. 11 x 8; the tip half (columns 5..) sways.
TAIL = """
....K......
...KWK.....
KKKKWSKK...
LLLGKKLLKK.
GGGGGKGGGGK
GGGGDKGDSWK
DDDKKKKKKK.
KKK........
"""
# Legs: green shoulder pad, steel piston, white clawed boot. Feet on the last row.
LEG = """
...KKKK.
..KLLGDK
..KGGDDK
.KKKSSKK
KWWWWSK.
KWWWSSK.
KKWKWKK.
"""
LEG_FWD = """
.....KKKK.
....KLLGDK
...KKGGDDK
..KKSSKKK.
KWWWWSK...
KWWWSSK...
KKWKWKK...
"""
LEG_BACK = """
...KKKK...
..KLLGDK..
..KGGDDKK.
..KKKSSKK.
...KWWWWSK
...KWWWSSK
...KKWKWKK
"""
LEG_LIFT = """
...KKKK.
..KLLGDK
.KKGGDDK
KWWWSSKK
KWWWSK..
KKWKKK..
"""
LEG_STRAIGHT = """
...KKKK.
..KLLGDK
..KGGDDK
..KKSSKK
...KWSK.
...KWSK.
..KKSSKK
.KWWWWSK
.KWWWSSK
.KKWKWKK
"""
LEG_FLAT = """
...KKKK.
.KKLGGDK
KWWSKKKK
KWKWK...
"""
LEG_TUCK = """
.KKKK....
KLLGDKK..
KGGDKSWKK
.KKKKWWWK
....KKKKK
"""
LEG_HANG = """
...KKKK.
..KLLGDK
..KGGDDK
..KKSSK.
..KWSK..
.KWWSK..
.KWKWK..
.KKKKK..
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
# ---- dizzy: belly-up, drawn for this pose (light still from the top left) --------------------------------------
DZ_HEAD = """
...KKKKKKKKKKK......
..KWWWWWWWWSSSK.....
.KSSSSSSSSSSSSNK....
KKKWWKKWWKKWWKKKKK..
KWWKKWWKKWWKKKSWSK..
KLLLLGGGGKLLGKSSSKKK
KGGGGGGGGKGGGGKKKKDK
KGKKGGGGGGGGGGGGGGDK
KDGGGKDKKKKKKKKDDDK.
KDDDK.KWWWWWKSKK....
.KKK..KWWWWWKNK.....
......KWWWWWKNSK....
......KWWWWWKSSK....
.......KKKKKSSK.....
.........KKKK.......
"""
DZ_EYE_A = "KKK\nKWK\nWWK"
DZ_EYE_B = "KWW\nKWK\nKKK"
DZ_TORSO = """
..KKKKKKKKKKKK...
.KWYYYSYYYSYYWK..
.KYYYYSYYYSYYYK..
KKKKKKKKKKKKKKKK.
KGKLLLLLLKLLLLLLK
KDKLKKGGGKLGGGGGK
KGKKYYKGGKGWGRGGK
KDKKKYKGGKGGGGGGK
KGKGKKGGGKGGGGGDK
KKKGGGGGDKGGGGDDK
.KKDGGDDKKKDDDDK.
..KKKKKK...KKKK..
"""
DZ_TAIL = """
........K..
KKKKKKK.KWK
LLLGKLLKKSK
GGGGKGGGGKK
GGDDKGDDKK.
DDKKKKKK...
KK.........
"""
DZ_LEG_A = """
KKWKWK..
KWWWWSK.
KSSWWSK.
.KKSWK..
..KSWK..
..KSWKK.
.KGLLDK.
.KGGDDK.
"""
DZ_LEG_B = """
..KWKWKK
.KWWWWSK
.KWWSSSK
..KSWKK.
..KSWK..
.KKSWK..
.KGLLDK.
.KGGDDK.
"""
TONGUE = """
RR.
KRR
.KR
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
