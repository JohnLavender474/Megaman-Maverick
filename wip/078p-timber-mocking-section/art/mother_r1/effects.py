"""Effect sprites of the Mother MockingByte: feather projectile (8 directions), screech wave, poop stages, big nest."""
import math
from PIL import Image
from px import Cv, PAL
from mother import blade
def feather_axis():
    """E feather: black shaft on row 7, light upper vane, shorter dark lower vane with one notch near the quill."""
    c=Cv(16,16); up=[0,1,2,2,2,2,2,2,2,2,1,1,1,0,0,0]; lo=[0,0,1,2,0,2,2,2,2,1,1,1,0,0,0,0]; m={}
    for x in range(16):
        m[(x,7)]=0
        for k in range(1,up[x]+2): m[(x,7-k)]=k if k<=up[x] else 99
        for k in range(1,lo[x]+2): m[(x,7+k)]=-k if k<=lo[x] else 99
    for x in (0,14,15):
        for y in (6,8): m.pop((x,y),None)
    m.pop((4,8),None); m.pop((13,8),None)
    c2=Cv(16,16)
    for (x,y),v in m.items(): c2.put(x,y,'#' if v in(0,99) else ('l' if v>0 else 'd'))
    return c2
def feather_diag():
    """NE feather drawn on the diagonal (not a rotated bitmap): shaft on the anti-diagonal, light vane upper-left."""
    c=Cv(16,16); prof=[0,0,1,3,4,4,4,4,4,4,3,2,0]; m={}
    for y in range(16):
        for x in range(16):
            a=(x-2)+(13-y); p=(13-y)-(x-2)
            if a<0 or a>24: continue
            lim=prof[a//2]
            if abs(p)<=lim:
                if p<0 and a in(11,12) and p<=-2: continue   # notch in the lower vane
                m[(x,y)]=p
    c.solid(set(m),lambda x,y:'#' if m[(x,y)]==0 else ('l' if m[(x,y)]>0 else 'd'))
    return c
def tr(c,transpose=False,hflip=False,vflip=False):
    a=c.a
    if transpose: a=[list(r) for r in zip(*a)]
    if hflip: a=[r[::-1] for r in a]
    if vflip: a=a[::-1]
    o=Cv(len(a[0]),len(a)); o.a=[list(r) for r in a]; return o
def feather(name):
    e=feather_axis(); ne=feather_diag()
    return {'e':e,'w':tr(e,hflip=True),'s':tr(e,transpose=True),'n':tr(e,transpose=True,vflip=True),
            'ne':ne,'nw':tr(ne,hflip=True),'se':tr(ne,vflip=True),'sw':tr(ne,hflip=True,vflip=True)}[name]
FEATHER_DIRS=['e','ne','n','nw','w','sw','s','se']
def wave(r,th=5,span=52):
    """one arc of the screech, opening to the left; black / white / yellow / black bands."""
    h=int(math.ceil(r*math.sin(math.radians(span))))*2+2; h=(h+7)//8*8
    w=int(math.ceil(r-r*math.cos(math.radians(span))))+th+1; w=(w+7)//8*8
    c=Cv(w,h); cx=r+0.5; cy=h/2
    m={}
    for y in range(h):
        for x in range(w):
            dxx=x+.5-cx; dyy=y+.5-cy; dist=math.hypot(dxx,dyy)
            ang=abs(math.degrees(math.atan2(dyy,-dxx)))
            if r-th<dist<=r and ang<=span: m[(x,y)]=dist
    c.solid(set(m),lambda x,y:'w' if m[(x,y)]>r-th/2-.5 else 'y')
    return c
BLOB=[
"................",
".......##.......",
"......#ww#......",
"......#ww#......",
".....#wwww#.....",
"....#wwwwww#....",
"...#ww##wwww#...",
"..#www##wwwwl#..",
"..#wwwwwwwwwl#..",
".#wwwwwww#wwll#.",
".#wwwwwwwwwwll#.",
".#ww##wwwwwlll#.",
".#ww##wwwwllll#.",
"..#wwwwwwllll#..",
"...##llllll##...",
".....######.....",
]
def stamp_img(rows):
    c=Cv(len(rows[0]),len(rows)); c.stamp(0,0,[r.replace('.',' ') for r in rows]); return c
def puddle():
    prof=[2,4,5,5,6,6,6,7,7,7,7,6,6,6,7,7,8,8,8,8,7,7,6,6,6,7,7,7,8,8,7,7,7,6,6,6,7,7,6,6,6,5,5,5,5,4,3,2]
    c=Cv(48,8); m={(x,7-k) for x,hh in enumerate(prof) for k in range(hh)}
    def fill(x,y):
        if y>=6 or (x,y+2) not in m: return 'l' if (y>=6) else 'w'
        return 'w'
    c.solid(m,fill)
    for (x,y,wd,hh) in((8,3,2,2),(17,2,3,2),(22,4,1,1),(29,2,3,2),(36,4,2,1),(12,5,1,1),(41,5,1,1),(25,5,2,1),(33,5,1,1)):
        for i in range(wd):
            for j in range(hh): c.put(x+i,y+j,'#')
    return c
def splatter():
    c=Cv(48,16); m=set()
    for (cx,cy,rx,ry) in((6,5,2.6,2.6),(13,10,2,2),(17,3,3.2,3.2),(24,8,2.2,2.2),(30,2.5,2.6,2.6),(35,9,2,2),(42,5,3,3),(9.5,13.5,1.5,1.5),(38,13,1.5,1.5)):
        m|=c.mask_ell(cx,cy,rx,ry)
    low={(x,15-k) for x,hh in enumerate([0,0,0,1,2,2,3,3,2,2,0,0,0,0,1,2,3,3,4,4,3,3,3,4,4,4,3,3,2,2,1,0,0,0,0,0,1,2,2,3,3,2,2,1,0,0,0,0]) for k in range(hh)}
    m|=low
    c.solid(m,lambda x,y:'l' if ((x+1,y+1) not in m or (x,y+2) not in m and y>12) else 'w')
    for p in((20,13),(24,13)): c.put(p[0],p[1],'#')
    return c
NESTPAL={'#':(0,0,0),'o':(0xE4,0x5C,0x10),'b':(0x88,0x14,0x00)}
def nest():
    """big nest in the weave of Decorations1/MockingByteNest.png (NES colours: black, E45C10, 881400)."""
    src=Image.open('/home/claude/megaman-maverick/assets/sprites/frames/Decorations1/MockingByteNest.png').convert('RGBA')
    mp={(0,0,0):'#',(0xDF,0x76,0x43):'o',(0xD7,0x72,0x41):'o',(0xB3,0x58,0x1B):'b',(0x7F,0x44,0x27):'b'}
    rows=[[mp.get(src.getpixel((x,y))[:3],'.') if src.getpixel((x,y))[3] else '.' for x in range(1,23)] for y in range(15,24)]
    Wn,Hn=64,16
    g=[['.']*Wn for _ in range(Hn)]
    def paste(ox,oy,x0=0,x1=22):
        for j,r in enumerate(rows):
            for i in range(x0,x1):
                ch=r[i]
                if ch!='.' and 0<=ox+i<Wn and 0<=oy+j<Hn: g[oy+j][ox+i]=ch
    # lower course (3 motifs), then upper course shifted half a motif
    for k in range(3): paste(k*21,7)
    for k in range(-1,4): paste(k*21+10,0)
    # trim the corners so the bowl is wider at the rim
    for y in range(8,16):
        cut=(y-8)//2
        for x in list(range(cut))+list(range(Wn-cut,Wn)): g[y][x]='.'
    im=Image.new('RGBA',(Wn,Hn),(0,0,0,0))
    for y in range(Hn):
        for x in range(Wn):
            ch=g[y][x]
            if ch=='.': continue
            edge=any(not(0<=x+dx<Wn and 0<=y+dy<Hn) or g[y+dy][x+dx]=='.' for dx,dy in((1,0),(-1,0),(0,1),(0,-1)))
            im.putpixel((x,y),((0,0,0) if edge else NESTPAL[ch])+(255,))
    return im
if __name__=='__main__':
    sh=Image.new('RGBA',(240,80),(0,64,88,255)); x=2
    for k in FEATHER_DIRS:
        f=feather(k).img(); sh.paste(f,(x,2),f); x+=18
    x=2
    for r in (9,15,21):
        f=wave(r).img(); sh.paste(f,(x,22),f); x+=f.width+4
    for f in (stamp_img(BLOB).img(),puddle().img(),splatter().img()):
        sh.paste(f,(x,40),f); x+=f.width+4
    n=nest(); sh.paste(n,(150,2),n)
    sh.resize((sh.width*6,sh.height*6),Image.NEAREST).save('passes/fx1.png')
