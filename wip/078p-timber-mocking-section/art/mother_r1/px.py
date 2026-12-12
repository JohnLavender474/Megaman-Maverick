"""Tiny pixel-art engine: logical colour chars on a grid. 1 px = 1 NES px."""
import math
from PIL import Image
PAL={'#':(0,0,0),'d':(0x7C,0x7C,0x7C),'l':(0xBC,0xBC,0xBC),'w':(0xFC,0xFC,0xFC),'y':(0xF8,0xB8,0x00)}
class Cv:
    def __init__(s,w,h): s.w,s.h=w,h; s.a=[['.']*w for _ in range(h)]
    def get(s,x,y): return s.a[y][x] if 0<=x<s.w and 0<=y<s.h else '.'
    clip=None
    def put(s,x,y,c):
        if 0<=x<s.w and 0<=y<s.h and (s.clip is None or s.clip(x,y)): s.a[y][x]=c
    def mask_ell(s,cx,cy,rx,ry):
        m=set()
        for y in range(int(cy-ry)-1,int(cy+ry)+2):
            for x in range(int(cx-rx)-1,int(cx+rx)+2):
                if ((x+.5-cx)/rx)**2+((y+.5-cy)/ry)**2<=1: m.add((x,y))
        return m
    def mask_poly(s,pts):
        m=set(); xs=[p[0] for p in pts]; ys=[p[1] for p in pts]; n=len(pts)
        for y in range(int(min(ys))-1,int(max(ys))+2):
            for x in range(int(min(xs))-1,int(max(xs))+2):
                px,py=x+.5,y+.5; ins=False
                for i in range(n):
                    x1,y1=pts[i]; x2,y2=pts[(i+1)%n]
                    if (y1>py)!=(y2>py) and px<(x2-x1)*(py-y1)/(y2-y1)+x1: ins=not ins
                if ins: m.add((x,y))
        return m
    def blob(s,m,fill,ring='#',clip=None):
        """draw mask with a 1px outer black ring (4-neighbour)."""
        if ring:
            for (x,y) in m:
                for dx,dy in((1,0),(-1,0),(0,1),(0,-1)):
                    q=(x+dx,y+dy)
                    if q not in m and (clip is None or clip(*q)): s.put(q[0],q[1],ring)
        for (x,y) in m:
            if clip is None or clip(x,y): s.put(x,y,fill(x,y) if callable(fill) else fill)
    def solid(s,m,fill,edge='#'):
        """draw mask; its own border pixels (4-neighbour test) become the black outline."""
        for (x,y) in m:
            inner=all(((x+dx,y+dy) in m) for dx,dy in((1,0),(-1,0),(0,1),(0,-1)))
            s.put(x,y,(fill(x,y) if callable(fill) else fill) if inner else edge)
    def line(s,x0,y0,x1,y1,c):
        n=max(abs(x1-x0),abs(y1-y0))
        for i in range(n+1):
            t=i/n if n else 0; s.put(round(x0+(x1-x0)*t),round(y0+(y1-y0)*t),c)
    def stamp(s,x,y,rows,flip=False):
        for j,r in enumerate(rows):
            if flip: r=r[::-1]
            for i,c in enumerate(r):
                if c!=' ': s.put(x+i,y+j,c)
    def pts(s,c,lst):
        for x,y in lst: s.put(x,y,c)
    def hrun(s,c,y,x0,x1):
        for x in range(x0,x1+1): s.put(x,y,c)
    def vrun(s,c,x,y0,y1):
        for y in range(y0,y1+1): s.put(x,y,c)
    def bbox(s):
        xs=[x for y in range(s.h) for x in range(s.w) if s.a[y][x]!='.']; ys=[y for y in range(s.h) for x in range(s.w) if s.a[y][x]!='.']
        return min(xs),min(ys),max(xs)+1,max(ys)+1
    def img(s,crop=None):
        im=Image.new('RGBA',(s.w,s.h),(0,0,0,0))
        for y in range(s.h):
            for x in range(s.w):
                c=s.a[y][x]
                if c!='.': im.putpixel((x,y),PAL[c]+(255,))
        return im.crop(crop) if crop else im
    def text(s): return '\n'.join(''.join(r) for r in s.a)
def checker(a,b,ph=0): return lambda x,y: a if (x+y+ph)%2==0 else b
def seg_d(px,py,a,b):
    ax,ay=a;bx,by=b; dx,dy=bx-ax,by-ay; L=dx*dx+dy*dy
    t=max(0,min(1,((px-ax)*dx+(py-ay)*dy)/L)) if L else 0
    return math.hypot(px-ax-dx*t,py-ay-dy*t)
def capsule(a,b,r):
    m=set()
    for y in range(int(min(a[1],b[1])-r)-1,int(max(a[1],b[1])+r)+2):
        for x in range(int(min(a[0],b[0])-r)-1,int(max(a[0],b[0])+r)+2):
            if seg_d(x+.5,y+.5,a,b)<=r: m.add((x,y))
    return m
