import sys
def grid(w,h): return [[' ']*w for _ in range(h)]
def fill(g,x0,x1,y0,y1,c):
    for y in range(y0,y1+1):
        for x in range(x0,x1+1): g[y][x]=c
def put(g,x,y,c): g[y][x]=c
def out(name,g,notes):
    s=f"=== {name} ===\n"+"\n".join(''.join(r) for r in g)+"\n"
    return "\n".join("# "+n for n in notes)+"\n"+s+"\n"

rooms=[]
# ---------- room13_hollow 48x14
W,H=48,14; g=grid(W,H)
fill(g,0,1,0,13,'X'); fill(g,2,47,10,13,'X'); fill(g,46,47,0,6,'X')
fill(g,2,2,10,12,'L'); put(g,2,13,'\\')
for x in (6,19,25): fill(g,x,x,3,9,'T')
put(g,4,9,'5')
fill(g,9,11,6,6,'-'); put(g,10,5,'n'); put(g,10,2,'r')
put(g,14,9,'B'); put(g,16,9,'B')
fill(g,21,23,10,10,' '); fill(g,21,23,11,11,'^')
fill(g,27,31,8,9,'X')
fill(g,33,35,3,3,'-'); put(g,34,2,'N'); put(g,27,0,'r'); put(g,40,0,'r')
put(g,30,7,'B')
fill(g,37,39,10,10,' '); fill(g,37,39,11,11,'^')
fill(g,42,44,4,4,'-'); put(g,43,3,'n'); put(g,45,1,'r')
fill(g,47,47,7,9,'\\')
rooms.append(out('room13_hollow',g,[
 "room13_hollow (48x14): ladder up from room12 at col 2; teaches copycat chicks, then the first mocking byte.",
 "hard: K at (24,4) and (40,5); a 4th chick at (26,9)."]))

# ---------- room13_snag 16x42 (vertical, inside the hollow dead cypress)
W,H=16,42; g=grid(W,H)
fill(g,0,0,0,41,'X'); fill(g,15,15,0,41,'X'); fill(g,0,15,0,5,'X')
fill(g,0,15,40,41,'X'); fill(g,0,0,37,39,'\\'); put(g,2,39,'7')
fill(g,9,14,37,37,'X')                       # ledge (rise 3)
fill(g,3,7,34,34,'-')                        # branch
fill(g,10,14,31,31,'X'); put(g,13,30,'N'); put(g,14,35,'r'); put(g,8,26,'r')
fill(g,1,5,31,31,'-')
fill(g,1,1,26,30,'L'); fill(g,1,4,25,25,'X'); put(g,1,25,'L')
put(g,3,24,'H')
fill(g,7,10,28,28,'-')
fill(g,8,14,22,22,'X'); put(g,12,21,'J')     # logger notching the trunk
fill(g,1,5,19,19,'-'); put(g,2,18,'N'); put(g,1,23,'r'); put(g,8,13,'r')
fill(g,7,10,16,16,'-')
fill(g,11,14,14,14,'X'); put(g,13,13,'n')
fill(g,1,4,11,11,'X'); put(g,2,10,'n'); put(g,7,7,'r'); put(g,14,6,'r')
fill(g,8,14,11,11,'-')
fill(g,15,15,8,10,'\\')
rooms.append(out('room13_snag',g,[
 "room13_snag (16x42): climb up inside the hollow snag; checkpoint 7; nests are breakable here; LumberJoe's axes hit the flock.",
 "hard: K at (8,26) and (6,14); a CanonHopper on the ledge at (12,36)."]))
open('/tmp/cview/partial.txt','w').write(''.join(rooms))

# ---------- room13_crown 16x14 (mini-boss arena on the snag's crown)
W,H=16,14; g=grid(W,H)
fill(g,0,15,11,13,'X'); fill(g,0,0,0,7,'X'); fill(g,15,15,0,7,'X')
fill(g,0,0,8,10,'\\'); fill(g,15,15,8,10,'\\')
fill(g,2,4,7,7,'-'); fill(g,11,13,7,7,'-')
put(g,3,6,'N'); put(g,12,6,'N')
fill(g,6,9,5,5,'G'); put(g,7,4,'M'); put(g,8,4,'M')
put(g,1,1,'r'); put(g,14,1,'r'); put(g,7,0,'r')
rooms.append(out('room13_crown',g,[
 "room13_crown (16x14): the Mother Mocking Byte on her great nest; gates lock until she is routed (AbstractBoss mini=true).",
 "hard: perches shrink to 2 tiles; she calls both bytes at once."]))

# ---------- room13_felled 32x14 (down the felled crown to the logging camp, into room14)
W,H=32,14; g=grid(W,H)
fill(g,0,0,0,7,'X'); fill(g,0,0,8,10,'\\')
fill(g,0,9,11,11,'W'); fill(g,12,19,11,11,'W')
fill(g,1,19,13,13,'^'); fill(g,0,0,11,13,'X')
fill(g,20,31,12,13,'X'); fill(g,20,20,11,11,'X')
fill(g,31,31,0,8,'X'); fill(g,31,31,9,11,'\\')
put(g,5,10,'B'); put(g,7,10,'B'); put(g,15,10,'B')
fill(g,13,16,6,6,'-'); put(g,15,5,'N'); put(g,9,0,'r'); put(g,22,0,'r')
fill(g,24,25,6,11,'W'); put(g,24,5,'Q')
fill(g,27,29,3,3,'-'); put(g,28,2,'n'); put(g,30,0,'r')
put(g,22,11,'J'); put(g,29,11,'C')
for x in (4,18): fill(g,x,x,2,9,'T')
rooms.append(out('room13_felled',g,[
 "room13_felled (32x14): run down the felled trunk over a bramble floor; last chicks, a byte, the logging camp; right gate into room14.",
 "hard: AxeJoe on the fort top (26,5) in place of Q; a K at (11,4)."]))

hdr='''# Design C "The Mocking Snag" - schematic layout (render with render_schematic.py)
legend: M=MotherMockingByte (mini boss)
legend: G=great nest (MotherMockingByte perch)
legend: Q=CannoHoney + Scanner
# 5 = section start (as today), 7 = new mid checkpoint at the foot of the snag.
# B = BabyMockingByte copycat chick (new entity). All nests in room13_snag are breakable (MockingByteNest breakable=true).
# World placement: room12's top ladder exits into room13_hollow col 2; hollow right gate rows 7-9 -> snag left gate rows 37-39;
# snag right gate rows 8-10 -> crown left gate rows 8-10 (same world rows); crown right -> felled left (rows 8-10);
# felled right gate rows 9-11 (floor row 12) -> room14 left gate rows 9-11.

'''
open('../layout.txt','w').write(hdr+''.join(rooms))
