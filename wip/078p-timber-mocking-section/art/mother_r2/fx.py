"""Effects for the Mother MockingByte (round 2): poop life cycle, feathers, screech rings, gust streaks, nest.
Everything is drawn on the NES pixel grid from hand-placed 'metaballs' (goo) or hand-typed pixel rows.
Poop palette: black '#', white 'w', light grey 'l'.  Only the look is designed here; the motion between frames
is choreographed by hand (ball positions per frame), not simulated."""
import math, random
from px import Cv, from_rows, paste, capsule

# ---------------- goo engine ----------------
def goo_mask(w,h,balls,floor=None,thr=1.0):
    m=set()
    for y in range(h):
        for x in range(w):
            f=0
            for (bx,by,r) in balls:
                d=(x+.5-bx)**2+(y+.5-by)**2
                f+= r*r/max(d,1e-6)
            if f>=thr and (floor is None or y<floor): m.add((x,y))
    return m
def paint_goo(cv,m,specks=(),floor=None,shade=True):
    for (x,y) in m:
        for dx,dy in((1,0),(-1,0),(0,1),(0,-1)):
            q=(x+dx,y+dy)
            if q not in m and not (floor is not None and q[1]>=floor): cv.put(q[0],q[1],'#')
    for (x,y) in m:
        c='w'
        if shade:
            below=(x,y+1) not in m; right=(x+1,y) not in m; diag=(x+1,y+1) not in m
            if (below or (right and diag)) and ((x-1,y) in m or (x,y-1) in m): c='l'
        cv.put(x,y,c)
    for (x,y) in specks:
        if (x,y) in m: cv.put(x,y,'#')
def goo(w,h,balls,specks=(),floor=None,extra=None):
    cv=Cv(w,h); m=goo_mask(w,h,balls,floor); paint_goo(cv,m,specks,floor)
    if extra: extra(cv,m)
    return cv

# ---------------- PoopGlob 16x16: 0 = just out (round), 1 = stretching, 2/3 = falling loop ----------------
def glob_frames():
    F=[]
    F.append(goo(16,16,[(8,8,3.4),(7,6,1.5)],specks=[(9,9),(10,8),(7,10),(6,7)]))
    F.append(goo(16,16,[(8,9.5,3.2),(8,6,1.9),(8,3.6,1.0)],specks=[(9,10),(10,9),(7,11),(8,6)]))
    F.append(goo(16,16,[(8,10.5,3.1),(8,7,1.7),(8.3,4.2,1.1),(7.6,1.6,0.75)],specks=[(9,11),(10,10),(7,12),(8,7),(6,10)]))
    F.append(goo(16,16,[(8,10.2,3.3),(8,6.6,1.5),(7.6,3.8,1.0),(8.4,1.4,0.75)],specks=[(7,11),(9,12),(10,9),(8,6),(6,9)]))
    return F
def glob_burst():   # glob hits a player or a perch: 3 frames
    return [goo(16,16,[(8,8.5,3.0),(3.5,7,1.5),(12.5,9.5,1.5),(9,3.5,1.3),(6.5,13,1.3)],specks=[(8,8),(9,7)]),
            goo(16,16,[(3,6,1.6),(13,6,1.6),(8,2.5,1.3),(5,12,1.4),(11,12,1.4),(8,8,1.2)],specks=[(8,8)]),
            goo(16,16,[(1.5,5,1.0),(14.5,5,1.0),(8,1.2,0.8),(4,14,0.9),(12,14,0.9)])]

# ---------------- puddle 48x12 ----------------
def puddle(k,stage):
    """stage 0 FULL, 1 SPLASHED, 2 THIN; k = wobble frame 0..3.  Bottom row 11 = contact line on the floor."""
    cv=Cv(48,12); ph=k*math.pi/2
    def H(x):
        if stage==0:
            e=min(x-1,46-x); 
            if e<0: return 0
            h=4.2+0.9*math.sin(x*0.42+ph)+0.6*math.sin(x*0.17-ph)
            ends=[0.6,1.6,2.4,3.0,3.5]; lim=ends[e] if e<len(ends) else 9
            if x<24: lim+= (0.7 if k in (1,2) else 0)*(e<3)
            else: lim+= (0.7 if k in (3,0) else 0)*(e<3)
            return min(h,lim)
        if stage==1:
            e=min(x-4,43-x)
            if e<0: return 0
            crater=math.exp(-((x-24)/5.5)**2)
            h=3.4+0.7*math.sin(x*0.5+ph)-2.3*crater+1.1*math.exp(-((x-15)/2.5)**2)+1.1*math.exp(-((x-33)/2.5)**2)
            ends=[0.6,1.5,2.2,2.8]; lim=ends[e] if e<len(ends) else 9
            return max(1.0,min(h,lim))
        if stage==2:
            segs=[(6,16),(20,29),(33,41)]
            for a,b in segs:
                a2=a-(1 if k==1 else 0); b2=b+(1 if k==3 else 0)
                if a2<=x<=b2:
                    e=min(x-a2,b2-x); h=1.6+0.7*math.sin(x*0.8+ph)
                    return max(1.0,min(h,[0.8,1.6][e] if e<2 else 9))
            return 0
    m=set()
    for x in range(48):
        h=int(round(H(x)))
        for y in range(11-h,11):
            m.add((x,y))
    # outline: top contour + ends in black, bottom row black (contact shadow)
    for (x,y) in m:
        for dx,dy in((1,0),(-1,0),(0,-1)):
            q=(x+dx,y+dy)
            if q not in m: cv.put(q[0],q[1],'#')
    for (x,y) in m:
        top=(x,y-1) not in m
        cv.put(x,y,'w' if (top or (x,y-2) not in m) else 'l')
    for x in range(48):
        if (x,10) in m: cv.put(x,11,'#')
    # wet glint: a white dash that slides along inside the grey body
    if stage==0:
        gx=10+k*2
        for x in range(gx,gx+4): 
            if cv.get(x,9)=='l': cv.put(x,9,'w')
        gx=34-k
        for x in range(gx,gx+3):
            if cv.get(x,9)=='l': cv.put(x,9,'w')
    # black swirls (the dark part of the dropping)
    sw={0:[(18,8),(19,9),(20,9),(21,8),(29,9),(30,10),(31,10),(8,9),(40,9),(39,10)],
        1:[(12,9),(13,10),(35,9),(36,10),(24,10)],2:[(10,10),(25,10),(37,10)]}[stage]
    for (x,y) in sw:
        x+= (1 if k in (1,2) else 0) if stage==0 else 0
        if (x,y) in m and cv.get(x,y)!='#': cv.put(x,y,'#')
    # bubble: swells, swells, pops (droplets), gone
    def bubble(bx,kk,big=True):
        by=10
        while (bx,by-1) in m: by-=1
        by-=1   # outline row of the surface
        if kk==0: cv.stamp(bx-1,by-1,[" # ","#w#"])
        elif kk==1: cv.stamp(bx-2,by-3,[" ### ","#wwl#","#www#"] if big else [" # ","#w#","#w#"])
        elif kk==2: cv.stamp(bx-3,by-4,["#  #  #","       "," #   # "]) if big else cv.stamp(bx-2,by-3,["#   #","     "])
    if stage==0: bubble(13,k); bubble(34,(k+2)%4)
    if stage==1: bubble(33,(k+1)%4,False)
    if stage==1:   # detached side droplets
        for x0 in (1,45):
            cv.stamp(x0-1 if x0<24 else x0-1,9+(1 if k%2 else 0),[" # ","#w#"] if k%2 else ["##","#w#"[:2]])
    return cv
def puddle_frames(stage): return [puddle(k,stage) for k in range(4)]

def spk(n,seed,w=48,h=24):
    r=random.Random(seed); return [(r.randrange(w),r.randrange(h)) for _ in range(n)]
# ---------------- impact: glob -> puddle, 48x24, 4 frames ----------------
def impact_frames():
    FL=23
    B=[ [(24,20,4.2),(24,23,5.0),(17,22.5,2.0),(31,22.5,2.0)],
        [(24,22.5,3.0),(18,21,2.8),(30,21,2.8),(13,17.5,2.0),(35,17.5,2.0),(9.5,13,1.2),(38.5,13,1.2),(24,12,1.1),(19,8,0.8),(29.5,9,0.8)],
        [(24,22.5,2.6),(16,22,2.8),(32,22,2.8),(10,20,2.3),(38,20,2.3),(6,15.5,1.2),(42,15.5,1.2),(24,7,0.9),(15,6,0.8),(34,7,0.8),(4,11,0.7),(44.5,11,0.7)],
        [(24,22.5,2.4),(17,22.3,2.5),(31,22.3,2.5),(10,22,2.5),(38,22,2.5),(5,21,2.2),(43,21,2.2),(24,11,0.8),(13,12,0.8),(36,13,0.8),(2.5,16,0.7),(45.5,16,0.7)] ]
    S=[[(24,21),(25,20),(22,22)],[(18,21),(30,22),(24,22)],[(16,22),(33,22),(10,21),(38,20)],[(18,22),(31,22),(9,22),(39,22)]]
    out=[]
    for b,s in zip(B,S):
        cv=goo(48,24,b,specks=s,floor=FL)
        m=goo_mask(48,24,b,FL)
        for x in range(48):
            if (x,22) in m: cv.put(x,23,'#')
        out.append(cv)
    return out
# ---------------- splatter (cleared): 48x24, 6 frames at 0.04 s ----------------
def splatter_frames():
    FL=23
    B=[ [(8,22,2.6),(16,20.5,3.4),(24,19.5,3.8),(32,20.5,3.4),(40,22,2.6)],
        [(6,20,2.4),(14,16,2.9),(24,14,3.2),(34,16,2.9),(42,20,2.4),(10,21,1.4),(19,19,1.4),(29,19,1.4),(38,21,1.4),(24,21.5,1.5)],
        [(4,16,1.9),(12,10.5,2.3),(24,8,2.5),(36,10.5,2.3),(44,16,1.9),(13.5,13,1.1),(24,11.5,1.2),(34.5,13,1.1),(6,18,0.9),(42,18,0.9),(18,15,1.3),(30,15,1.3),(8,21,1.2),(24,17,1.1),(40,21,1.2),(16,21.8,1.0),(32,21.8,1.0)],
        [(2.5,13,1.3),(10,6.5,1.6),(24,4,1.8),(38,6.5,1.6),(45.5,13,1.3),(11.3,8.8,0.8),(24,6.6,0.9),(36.7,8.8,0.8),(17,12,1.0),(31,12,1.0),(24,13,0.8),(7,20,0.9),(41,20,0.9),(20,22,1.0),(29,22,1.0)],
        [(1.5,14,0.8),(8,6,1.0),(24,3,1.1),(40,6,1.0),(46.5,14,0.8),(16,13,0.75),(32,13,0.75),(6,22,0.9),(42,22,0.9),(22,22.3,0.9)],
        [(8,10,0.7),(24,7,0.7),(40,10,0.7),(6,22.4,0.8),(42,22.4,0.8),(22,22.5,0.75),(31,22.5,0.7)] ]
    out=[]
    for i,b in enumerate(B):
        cv=goo(48,24,b,specks=[(24,19),(17,20),(31,21)] if i==0 else [(24,14),(14,16)] if i==1 else [(24,8)] if i==2 else [],floor=FL)
        m=goo_mask(48,24,b,FL)
        for x in range(48):
            if (x,22) in m: cv.put(x,23,'#')
        out.append(cv)
    return out
# ---------------- jump stretch at the boots: 24x16, 5 frames at 0.06 s ----------------
def jump_frames():
    FL=15
    B=[ [(6.5,13,2.6),(17.5,13,2.6),(12,14.6,2.2),(7,10,1.6),(17,10.4,1.4),(12,13,1.0)],
        [(6,14,2.3),(18,14,2.3),(12,15,1.7),(6.8,11,1.25),(17.3,11.2,1.15),(7.5,8,0.85),(16.8,8.3,0.8),(8,5,1.0),(16.4,5.2,0.9),(8.2,2.6,1.6),(16,2.8,1.5)],
        [(5.5,14.4,2.1),(18.5,14.4,2.1),(12,15.2,1.3),(6.3,11.6,1.0),(17.8,11.8,0.9),(7.2,9,0.6),(17,9.2,0.55),(7.9,6.4,0.55),(16.4,6.6,0.55),(8.4,4,0.75),(16,4.2,0.7),(8.6,1.6,1.3),(15.8,1.8,1.2)],
        [(5.5,14.5,1.9),(18.5,14.5,1.9),(6,11.8,1.0),(18,12.2,0.8),(6.4,9.6,0.6),(8.2,5.6,0.7),(16.6,7,0.7),(9,1.6,1.0),(15.4,1.4,0.9),(12,15.2,1.0)],
        [(5,14.9,1.7),(19,14.9,1.5),(6.5,10.5,0.7),(18.5,11.5,0.65),(12,15.3,0.9),(1.8,15,0.75),(22.2,15,0.75)] ]
    out=[]
    for i,b in enumerate(B):
        cv=goo(24,16,b,specks=[(7,13),(18,14)] if i<2 else [(7,14)],floor=FL)
        m=goo_mask(24,16,b,FL)
        for x in range(24):
            if (x,14) in m: cv.put(x,15,'#')
        out.append(cv)
    return out
# ---------------- swept by the gust: 48x12, 4 frames at 0.1 s, drawn moving RIGHT (flip for left) ----------------
def sweep_frames():
    FL=11; out=[]
    B=[ [(8,10.6,1.4),(14,10.4,1.8),(21,10,2.3),(28,9.4,2.9),(35,8.6,3.3),(40,7.6,2.6),(44,5.5,1.3),(46.5,3,0.8)],
        [(4,10.9,0.9),(11,10.8,1.1),(18,10.6,1.3),(25,10.4,1.7),(32,9.8,2.3),(38,9,2.7),(43,8,2.0),(46,5,1.0),(40.5,3.5,0.75)],
        [(3,10.9,0.75),(9,10.9,0.8),(21,10.9,0.9),(28,10.8,1.0),(36,10.5,1.4),(42,10,1.8),(46,8.5,1.1),(44,5,0.75)],
        [(6,11,0.7),(18,11,0.7),(31,11,0.75),(40,10.9,0.9),(45.5,10.6,1.0),(47,7.5,0.65)] ]
    for i,b in enumerate(B):
        cv=goo(48,12,b,specks=[(29,10),(36,9),(22,10)] if i==0 else [(33,10),(39,9)] if i==1 else [],floor=FL)
        m=goo_mask(48,12,b,FL)
        for x in range(48):
            if (x,10) in m: cv.put(x,11,'#')
        # smear streaks dragged behind (thin black-and-white lines on the floor)
        for (x0,x1) in ([(0,5)] if i==0 else [(0,2),(13,15)] if i==1 else [(13,17),(30,33)] if i==2 else [(10,13),(22,26)]):
            for x in range(x0,x1+1):
                if cv.get(x,10)=='.': cv.put(x,10,'w' if (x+i)%3 else 'l'); cv.put(x,11,'#')
        out.append(cv)
    return out
# ---------------- splatter pieces 8x8 (egg-shatter physics) ----------------
def piece_frames():
    return [goo(8,8,[(4,4.5,2.2),(3.5,2.5,1.0)],specks=[(4,5)]),
            goo(8,8,[(3,4,1.6),(5.2,4.6,1.3)],specks=[(3,4)]),
            goo(8,8,[(4,4,1.5),(4.5,2.2,0.8),(3.6,5.8,0.8)]),
            goo(8,8,[(4,4,1.3)],specks=[(4,4)]),
            goo(8,8,[(4,4,0.9),(5.5,2.5,0.6)])]

# ---------------- feathers 16x16 ----------------
FE=[["................","................","................","................",
     "...#####........",
     "..#lllll###.....",
     "..#llllllll###..",
     "##wwwwwwwwwwww##",
     "..#ll#lllll###..",
     "..#l#.#l###.....",
     "...#...#........","................","................","................","................","................"],
    ["................","................","................","................","................",
     "..########......",
     "..#l#llllll###..",
     "##wwwwwwwwwwww##",
     "..#llllll#l###..",
     "..########......",
     "................","................","................","................","................","................"]]
FSE=[["................",
      ".#..............",
      "#w#####.........",
      ".#wlllll#.......",
      ".#lwllll#.......",
      ".#llwllll#......",
      ".#lllwlll#......",
      "..#lllwlll#.....",
      "..##lllwll#.....",
      "....#llwwl#.....",
      ".....#llwl#.....",
      "......##lw#.....",
      "........#w#.....",
      ".........#w#....",
      "..........##....",
      "................"],
     ["................",
      ".#..............",
      "#w###...........",
      ".#wll###........",
      ".#lwllll#.......",
      "..#lwllll#......",
      "..#llwlll#......",
      "...#l#wlll#.....",
      "....#.#wll#.....",
      "......#lwl#.....",
      ".......#lw#.....",
      "........#w#.....",
      ".........#w#....",
      "..........##....",
      "................",
      "................"]]
def rot90cw(cv):
    o=Cv(cv.h,cv.w)
    for y in range(cv.h):
        for x in range(cv.w): o.a[x][cv.h-1-y]=cv.a[y][x]
    return o
def flip(cv,fx=False,fy=False):
    o=Cv(cv.w,cv.h); paste(o,cv,0,0,fx,fy); return o
def feather_frames():
    """dict dir -> 2 frames.  Drawn: E and SE (hand pixels).  S = E turned 90 degrees (a legal turn);
    the rest are flips: W = flipX(E), N = flipY(S), SW = flipX(SE), NE = flipY(SE), NW = both."""
    E=[from_rows(r) for r in FE]; SE=[from_rows(r) for r in FSE]
    # shift SE to the centre of the 16x16
    SE2=[]
    for f in SE:
        o=Cv(16,16); paste(o,f,2,0); SE2.append(o)
    S=[rot90cw(f) for f in E]
    return {'e':E,'se':SE2,'s':S,'w':[flip(f,True) for f in E],'n':[flip(f,False,True) for f in S],
            'sw':[flip(f,True) for f in SE2],'ne':[flip(f,False,True) for f in SE2],'nw':[flip(f,True,True) for f in SE2]}
PUFF=[["................","................","................","................","................",
       ".....##.##......","....#ww#lw#.....","....#wwwww#.....",".....#lwl#......","....#ww#ww#.....",
       ".....##.##......","................","................","................","................","................"],
      ["................","................","...##.....##....","..#wl#...#lw#...","...#w#...#w#....",
       "....#.....#.....","................","......###.......","......#w#.......","....#..#..#.....",
       "...#w#...#w#....","..#lw#...#wl#...","...##.....##....","................","................","................"],
      ["..#..........#..",".#w#........#w#.","..#l#......#l#..","...#........#...","................",
       "................","................","................","................","................",
       "................","................","...#........#...","..#l#......#l#..",".#w#........#w#.","..#..........#.."]]
def puff_frames(): return [from_rows(r) for r in PUFF]

# ---------------- screech rings 48x48 (facing left: arcs open to the left, origin = right middle) ----------------
def ring_frames():
    out=[]
    for k,(radii,gap) in enumerate([([9],0),([9,19],0),([14,25,36],0),([25,36,44],1)]):
        cv=Cv(48,48); cx,cy=47.5,24
        for r in radii:
            m=set()
            for y in range(48):
                for x in range(48):
                    dx=x+.5-cx; dy=y+.5-cy; d=math.hypot(dx,dy); a=math.degrees(math.atan2(dy,-dx))
                    if abs(d-r)<=1.0 and abs(a)<=48:
                        if gap and int((a+48)//12)%2==1: continue
                        m.add((x,y))
            for (x,y) in m:
                for ddx,ddy in((1,0),(-1,0),(0,1),(0,-1)):
                    q=(x+ddx,y+ddy)
                    if q not in m: cv.put(q[0],q[1],'#')
            for (x,y) in m:
                inner=math.hypot(x+.5-cx,y+.5-cy)<r
                cv.put(x,y,'y' if inner else 'w')
        out.append(cv)
    return out
# ---------------- gust streaks 32x16 (blowing right; flip for the left side) ----------------
GUST=[["................................","................................","................................",
       "......wwwwwwwwww........ww......","..................ww......w.....","....................w.....w.....",
       "..wwwwww...........w....ww......","........wwwwwww....w............","...............www.w............",
       "..................w.............","................................","....wwwwwwwwwwwwwwwww...........",
       ".....................ww....ll...","..ll..................w...l..l..",".l..l...wwwwwwwww.....w....ll...",".ll..............wwwww.........."],
      ["................................","................................","................................",
       "..........wwwwwwwwww........ww..","......................ww......w.","........................w.....w.",
       "......wwwwww...........w....ww..","............wwwwwww....w........","...................www.w........",
       "......................w.........","................................","wwwwwwwwwwwwwwwwwwwwwwwww.......",
       ".........................ww.....","......ll..................w..ll.",".....l..l...wwwwwwwww.....w.l..l","......ll.............wwwww...ll."]]
def gust_frames(): return [from_rows(r) for r in GUST]

# ---------------- great nest 64x24 + front lip 64x8 ----------------
def nest_parts():
    """Twig weave in the family's nest style, NES browns; two rope lashings (logger's rope) on whole cell columns.
    Twig palette: black, 881400 't', E45C10 'o'.  Rope palette: black, AC7C00 'r', F8D878 's'."""
    r=random.Random(7)
    def weave(w,h,inset):
        cv=Cv(w,h)
        for y in range(0,h,3):
            ins=inset(y)
            x=ins+r.randrange(0,3)
            row=y//3
            while x<w-ins-2:
                L=r.randrange(5,10); L=min(L,w-ins-x)
                up=(row+x//7)%2
                for i in range(L):
                    yy=y+(0 if (i<L//2)==bool(up) else 1)
                    for (dy,c) in ((0,'o'),(1,'t')):
                        if 0<=yy+dy<h: cv.put(x+i,yy+dy,c)
                    if yy+2<h and cv.get(x+i,yy+2)=='.': cv.put(x+i,yy+2,'#')
                    if yy-1>=0 and cv.get(x+i,yy-1)=='.': cv.put(x+i,yy-1,'#')
                if 0<=y<h:
                    for dy in (0,1,2):
                        if y+dy<h: cv.put(x+L,y+dy,'#')
                    cv.put(x-1,y,'#') if x-1>=ins else None
                x+=L+1
        # fill leftover holes inside with black, outline the silhouette
        for y in range(h):
            ins=inset(y)
            for x in range(ins,w-ins):
                if cv.get(x,y)=='.': cv.put(x,y,'#')
            cv.put(ins,y,'#'); cv.put(w-ins-1,y,'#')
        return cv
    def rope(cv,x0,h,y0=0):
        for y in range(y0,h):
            for x in range(x0,x0+8):
                if cv.get(x,y)=='.': continue
                k=(x-x0+y)%4
                cv.put(x,y,'#' if (x in (x0,x0+7)) else 's' if k in (0,1) else 'r' if k==2 else '#')
    body=weave(64,24,lambda y: 2 if y<3 else 0 if y<6 else 1 if y<9 else 3 if y<15 else 5 if y<18 else 8 if y<21 else 12)
    for x in range(64):
        if x//8 in (2,5): continue
        g=[0,2,1,3,0,1,3,2,1,0,2,3][x%12]
        for y in range(g):
            body.a[y][x]='.'
        if g and body.get(x,g)!='.': body.put(x,g,'#')
    for x in range(64):
        if body.get(x,23)!='.': body.put(x,23,'#')
        body.put(x,0,'#') if body.get(x,0)!='.' and x%5==0 else None
    lip=weave(64,8,lambda y: 0 if y<6 else 1)
    for x in range(64):
        lip.put(x,0,'#') if x%2==0 else None
        lip.put(x,7,'#')
    for cv,h in ((body,24),(lip,8)):
        rope(cv,16,h); rope(cv,40,h)
    return body,lip
