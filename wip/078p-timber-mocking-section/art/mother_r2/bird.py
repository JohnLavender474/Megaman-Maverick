"""Mother MockingByte, round 2: a puppet built from hand-placed parts on the 8x8 sprite-cell grid.
Palette A (body): black, BCBCBC 'l', FCFCFC 'w'.  Palette B (accent): black, 7C7C7C 'd', F8B800 'y'.
Frame 64x64, facing left. Layout rule: the visor band (eye) sits on a cell row, beak / talons / tail (palette B)
live in cells that the body (palette A) does not enter.  Approximations: none of physics; this is art only."""
import math
from px import Cv, capsule, from_rows, paste, remap
W=H=64
MX=61            # mirror axis for the left wing: x' = MX - x

def P(a,deg,L): return (a[0]+L*math.cos(math.radians(deg)), a[1]-L*math.sin(math.radians(deg)))
def mir(p): return (MX-p[0],p[1])

# ---------- head (origin = frame x16,y26 in the flight layout) ----------
HEAD=[
"......#######......",
"....##lllllll##....",
"...#lwwwwllllll#...",
"..#lwwlllllllllll#.",
".#lwllllllllllllll#",
".################l#",
"################ll#",
"################ll#",
"################ll#",
"################ll#",
"################ll#",
"################ll#",
"################ll#",
"################l#.",
".#llll#########ll#.",
"..#wwwwlllllllll#..",
"...##wwwwlllll##...",
]
EYES={  # 12x6, drawn at head (3,7)
'open':  ["......yyy...",
          "........yyy.",
          "y........yyy",
          "yy.......yyy",
          "yyy.....yyy.",
          ".yyyyyyyyy.."],
'wide':  ["...yyyyyy...",
          ".yyy....yyy.",
          "yy..yy...yyy",
          "yy..yy...yyy",
          ".yyy....yyy.",
          "...yyyyyy..."],
'blink': ["............",
          "............",
          "............",
          "yy.......yyy",
          ".yyyyyyyyyy.",
          "............"],
'squeeze':["yy..........",
          "..yyy.......",
          ".....yyy....",
          ".....yyy....",
          "..yyy.......",
          "yy.........."],
'happy': ["............",
          "....yyyy....",
          "..yyy..yyy..",
          ".yy......yy.",
          "yy........yy",
          "............"],
'tired': ["............",
          "............",
          "yyyyyyyyyyyy",
          "yy....yy.yyy",
          ".yy...yyyyy.",
          "..yyyyyyy..."],
'hurt':  ["yy.......yy.",
          "..yy...yy...",
          "....yyy.....",
          "....yyy.....",
          "..yy...yy...",
          "yy.......yy."],
'dazed': ["..yyyyyyy...",
          ".yy.....yy..",
          "yy..yyy..yy.",
          "yy.yy.yy.yy.",
          "yy.yy....yy.",
          ".yy.yyyyyy.."],
}
BEAKS={  # (rows, dx, dy) placed with its right edge on head x=0.  Palette A: light steel, white ridge.
'closed':(["........####",
           ".....###wwww",
           "..###wwwllll",
           "##wwllllllll",
           "#ll#########",
           ".###llllllll",
           "....########"],-12,6),
'up':    (["##..........",
           "#ww##.......",
           ".#llww###...",
           "..##lllww###",
           "....##llllll",
           "......######",
           "......#lllll",
           ".......#####"],-12,5),
'open':  (["#...........",
           "###.........",
           ".#ww##......",
           "..#llww##...",
           "...#lllww###",
           "....##llllll",
           "......######",
           ".......#####",
           ".....###l###",
           "...##lll####",
           "..#lllllllll",
           ".###########"],-12,1),
'pant':  (["........####",
           ".....###wwww",
           "..###wwwllll",
           "##wwllllllll",
           "#ll#########",
           ".###.#######",
           "....#.######",
           "..##llllllll",
           "..##########"],-12,6),
}

def head(cv,ox=16,oy=26,eye='open',beak='closed'):
    cv.stamp(ox,oy,[r.replace('.',' ') for r in HEAD])
    cv.stamp(ox+3,oy+7,[r.replace('.',' ') for r in EYES[eye]])
    rows,dx,dy=BEAKS[beak]
    cv.stamp(ox+dx,oy+dy,[r.replace('.',' ') for r in rows])

CRESTS={  # polygons relative to the head origin; a swept-back tuft of three plumes
 'flat':[[(10,1),(17,-1),(24,-2),(20,1),(25,2),(20,4),(24,6),(17,6)]],
 'up':  [[(10,1),(15,-3),(21,-7),(19,-2),(25,-3),(21,1),(25,3),(17,6)]],
 'ruffle':[[(9,1),(12,-5),(15,-2),(19,-7),(19,-1),(25,-4),(21,2),(26,5),(17,6)]],
}
def crest(cv,ox=16,oy=26,up=False,ruffle=False):
    k='ruffle' if ruffle else 'up' if up else 'flat'
    for poly in CRESTS[k]:
        m=cv.mask_poly([(ox+x+.5,oy+y+.5) for x,y in poly])
        cv.blob(m,lambda x,y:'w' if (x-ox+ (y-oy))%4==0 and y-oy<3 else 'l')

# ---------- torso ----------
def torso(cv,cx=30.5,cy=47,rx=9,ry=9,vents=True,ticks=True):
    m=cv.mask_ell(cx,cy,rx,ry)
    def fill(x,y):
        u=(x+.5-cx)/rx; v=(y+.5-cy)/ry
        # light from the upper left: grey on the right / lower rim
        if (u-(-.35))**2+(v-(-.3))**2>1.25: return 'l'
        return 'w'
    cv.blob(m,fill)
    if ticks:
        for tx,ty in [(-4,-2),(1,-3),(-2,2),(3,1),(-5,4)]:
            x=int(cx+tx*rx/9); y=int(cy+ty*ry/9)
            for q in [(x,y),(x+1,y+1),(x+2,y)]:
                if q in m and cv.get(*q)=='w': cv.put(q[0],q[1],'l')
    if vents:
        for i in range(3):
            x=int(cx+rx*.55); y=int(cy-1+i*2)
            for q in [(x,y),(x+1,y)]:
                if q in m: cv.put(q[0],q[1],'#')
    return m

# ---------- wings ----------
def feather(cv,base,tip,r=1.7,bar=(3,6)):
    m=capsule(base,tip,r)
    def fill(x,y):
        d=math.hypot(x+.5-base[0],y+.5-base[1])
        return 'w' if bar and bar[0]<=d<bar[1] else 'l'
    cv.blob(m,fill)

def joint(cv,p,r=2.2):
    m=cv.mask_ell(p[0],p[1],r,r); cv.blob(m,'l')
    cv.put(int(p[0]),int(p[1]),'#'); cv.put(int(p[0]-1),int(p[1]-1),'w')

def wing(cv,S,E,Wr,feathers,left=False,missing=(),bar=(2.5,5.5)):
    """S shoulder, E elbow, Wr wrist; feathers = [(base,tip)] drawn in list order (later ones on top)."""
    f=(lambda p:mir(p)) if left else (lambda p:p)
    for i,(b,t) in enumerate(feathers):
        if i in missing: continue
        feather(cv,f(b),f(t),bar=bar)
    for a,b in ((S,E),(E,Wr)):
        m=capsule(f(a),f(b),1.2); cv.blob(m,'l')
    for a,b in ((S,E),(E,Wr)):   # white top-light along the arm
        a2,b2=f(a),f(b); n=int(max(abs(b2[0]-a2[0]),abs(b2[1]-a2[1])))
        for i in range(n+1):
            t=i/max(n,1); x=a2[0]+(b2[0]-a2[0])*t; y=a2[1]+(b2[1]-a2[1])*t
            if cv.get(int(x),int(y-.6))=='l': cv.put(int(x),int(y-.6),'w')
    if math.hypot(E[0]-S[0],E[1]-S[1])>6: joint(cv,f(E),1.7)
    joint(cv,f(S))

S0=(39,44)
def fan(Wr,angs,lens,arm=None,step=2.6):
    """feathers hanging from the forearm, last = at the wrist"""
    out=[]; n=len(angs)
    for i,(a,L) in enumerate(zip(angs,lens)):
        k=n-1-i
        b=(Wr[0]-arm[0]*k*step, Wr[1]-arm[1]*k*step) if arm else Wr
        out.append((b,P(b,a,L)))
    return out
def unit(a,b):
    d=math.hypot(b[0]-a[0],b[1]-a[1]); return ((b[0]-a[0])/d,(b[1]-a[1])/d)

WINGS={}
def defwing(name,E,Wr,angs,lens,S=S0,cov=0):
    # feathers hang from the forearm (elbow->wrist) only: the upper arm is a bare steel strut, which keeps the
    # wing out of the tail's sprite cells.  Outer feathers first so the inner ones overlap them.
    pts=[]; n=len(angs)
    for i in range(n):
        t=i/(n-1); b=(E[0]+(Wr[0]-E[0])*t,E[1]+(Wr[1]-E[1])*t)
        pts.append((b,P(b,angs[i],lens[i])))
    pts=pts[::-1]
    if cov:   # short coverts under the upper arm (kept above the tail's cell row)
        for t in (0.9,0.62,0.34):
            b=(S[0]+(E[0]-S[0])*t,S[1]+(E[1]-S[1])*t); L=min(cov,47.2-b[1])
            if L>1.5: pts.append((b,P(b,angs[0]-4,L)))
    WINGS[name]=(S,E,Wr,pts)
#            elbow     wrist     feather angles (inner..outer)        lengths
defwing('up',   (43,39),(46,31),[ -8,  8, 24, 40, 56, 70, 84],[9,11,12,12,12,11,10])
defwing('mid',  (47,43),(55,41),[-80,-64,-50,-37,-24,-12, 0],[5,8,9,10,10,9,8],cov=4)
defwing('down', (49,45),(55,50),[-84,-78,-70,-62,-54,-46,-38],[8,9,9,9,9,8,8],cov=3)
defwing('high', (42,38),(44,29),[  5, 20, 35, 50, 64, 78, 92],[10,11,12,12,12,11,10])
defwing('spread',(47,42),(56,38),[-74,-58,-42,-27,-12, 4, 16],[6,8,9,10,9,8,8],cov=5)
defwing('slam', (49,46),(54,52),[-86,-80,-74,-68,-62,-55,-48],[7,8,9,9,9,8,7],cov=3)   # throw: wings slammed down

FOLD=[(34,42),(38,42),(40,47),(40,52),(38,57),(36,54),(34,48)]
def fold_wing(cv,left=False,dy=0):
    f=(lambda p:mir(p)) if left else (lambda p:p)
    m=cv.mask_poly([ (f((x+.5,y+.5+dy))) for x,y in FOLD])
    cv.blob(m,'l')
    for (x0,y0),(x1,y1) in (((36,46),(37,53)),):
        a=f((x0,y0+dy)); b=f((x1,y1+dy)); cv.line(int(a[0]),int(a[1]),int(b[0]),int(b[1]),'#')
    for y in range(43,47):
        p=f((35,y+dy)); 
        if (int(p[0]),int(p[1])) in m: cv.put(int(p[0]),int(p[1]),'w')

def draw_wing(cv,name,left=False,missing=(),dy=0,dx=0):
    if name=='fold': return fold_wing(cv,left,dy)
    S,E,Wr,pts=WINGS[name]
    sh=lambda p:(p[0]+dx,p[1]+dy)
    wing(cv,sh(S),sh(E),sh(Wr),[(sh(b),sh(t)) for b,t in pts],left=left,missing=missing)

# ---------- tail: three steel rudder blades, dark with a yellow band and a black tip ----------
def tail(cv,hub=(41,51),ang=-62,spread=18,L=13,n=3,clipf=None):
    for i in range(n):
        a=ang+spread*(i-(n-1)/2)
        tip=P(hub,a,L)
        m=capsule(hub,tip,1.6)
        def fill(x,y,a=a):
            d=(x+.5-hub[0])*math.cos(math.radians(a))-(y+.5-hub[1])*math.sin(math.radians(a))
            if d>L-1.5: return '#'
            if L-5<=d<L-2.5: return 'y'
            return 'd'
        if clipf: m={q for q in m if clipf(*q)}
        cv.blob(m,fill,clip=clipf)
    m=cv.mask_ell(hub[0],hub[1],2.3,2.3)
    if clipf: m={q for q in m if clipf(*q)}
    cv.blob(m,'d',clip=clipf); 
    if clipf is None or clipf(int(hub[0]),int(hub[1])): cv.put(int(hub[0]),int(hub[1]),'#')

# ---------- legs ----------
LEGS={
'tuck': (["#d#..#d#",
          "#yy##yy#",
          "#y#y#y#y",
          ".#.#.#.#"],24,56),
'stand':([".#d#....#d#.",
          ".#d#....#d#.",
          ".#d#....#d#.",
          ".#d#....#d#.",
          "##y##..##y##",
          "#yyyy##yyyy#",
          "#y#y#y#y#y#y",
          ".#.#.#.#.#.#"],20,56),
'talons':([".#d#.....#d#..",
           ".#d#.....#d#..",
           ".#dd#....#dd#.",
           "##yy##..##yy##",
           "#yyyy#..#yyyy#",
           "#y#y#y##y#y#y#",
           "#y#y#y##y#y#y#",
           ".#.#.#..#.#.#."],18,56),
'squat': (["....##d#................#d##....",
           "..####d#................#d####..",
           ".#yyyy#..................#yyyy#.",
           "#yyyyyy#................#yyyyyy#",
           "#y#yy#y#................#y#yy#y#",
           "#y#yy#y#................#y#yy#y#"],16,58),
'sit':   (["..###....###.",
           ".#yyy#..#yyy#",
           "#yy#yy##yy#yy",
           "#y#.#y##y#.#y"],8,60),
}
def legs(cv,kind='tuck',dx=0,dy=0):
    rows,x,y=LEGS[kind]; cv.stamp(x+dx,y+dy,[r.replace('.',' ') for r in rows])
