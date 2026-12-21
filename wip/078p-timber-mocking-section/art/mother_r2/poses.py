"""All Mother MockingByte poses (round 2).  Each pose = dict of part choices; build() -> Cv 64x64."""
from px import Cv, remap
import bird as B
A_ONLY=set('lw'); B_ONLY=set('dy')

def build(wl='mid',wr=None,eye='open',beak='closed',crest_up=False,ruffle=False,legs='tuck',
          tail=dict(),dy=0,torso=dict(),missing_l=(),missing_r=(),wing_dy=0,flash=False,no_tail=False,
          legs_dx=0,legs_dy=0,extra=None,wl_dy=0,wr_dy=0,head_dy=None):
    cv=Cv(64,64); wr=wr or wl
    hd=dy if head_dy is None else head_dy
    t=dict(tail); t.setdefault('hub',(41,51+dy))
    if 'clipf' not in t: t['clipf']=(lambda x,y: x>=40)
    if not no_tail: B.tail(cv,**t)
    back=[n for n in ((wl,True),(wr,False)) if n[0] not in ('cross',)]
    for n,left in back:
        B.draw_wing(cv,n,left=left,missing=missing_l if left else missing_r,dy=dy+wing_dy+(wl_dy if left else wr_dy))
    tt=dict(cx=30.5,cy=47+dy,rx=9,ry=9); tt.update(torso)
    B.torso(cv,**tt)
    if legs: B.legs(cv,legs,dx=legs_dx,dy=dy+legs_dy)
    B.crest(cv,16,26+hd,up=crest_up,ruffle=ruffle)
    B.head(cv,16,26+hd,eye=eye,beak=beak)
    for n,left in ((wl,True),(wr,False)):
        if n=='cross': B.draw_wing(cv,n,left=left,dy=dy+wing_dy)
    if extra: extra(cv)
    if flash: cv=remap(cv,{'l':'w','d':'w','y':'w'})
    return cv

def legalize(cv,report=False):
    """Per 8x8 cell: if palette-A-only and palette-B-only colours mix, the minority turns into its grey twin
    (l<->d) or black.  Returns the number of changed pixels (0 = the drawing was already legal)."""
    n=0
    for cy in range(0,cv.h,8):
        for cx in range(0,cv.w,8):
            px=[(x,y) for y in range(cy,min(cy+8,cv.h)) for x in range(cx,min(cx+8,cv.w)) if cv.a[y][x]!='.']
            a=[p for p in px if cv.a[p[1]][p[0]] in A_ONLY]; b=[p for p in px if cv.a[p[1]][p[0]] in B_ONLY]
            if a and b:
                if report: print('   cell',cx//8,cy//8,'A',len(a),'B',len(b))
                if len(a)<=len(b):
                    for x,y in a: cv.a[y][x]={'l':'d','w':'d'}[cv.a[y][x]]; n+=1
                else:
                    for x,y in b: cv.a[y][x]={'d':'l','y':'#'}[cv.a[y][x]]; n+=1
    return n

def sparks(pts):
    def f(cv):
        for x,y in pts:
            for q in [(x,y-2),(x,y-1),(x-2,y),(x-1,y),(x,y),(x+1,y),(x+2,y),(x,y+1),(x,y+2)]: cv.put(q[0],q[1],'y')
            cv.put(x,y,'#')
    return f
def steam(k):
    def f(cv):
        # puffs from the flank vents (palette A: white with light grey, black ring)
        for (x,y,r) in ([(44,47,2.0),(47,44,1.4)] if k==0 else [(45,45,2.6),(49,41,2.0),(52,37,1.2)]):
            m=cv.mask_ell(x,y,r,r); cv.blob(m,lambda px,py,x=x,y=y:'l' if (px-x>0 and py-y>0) else 'w')
    return f

PERCH=dict(dy=8,legs=None,wl='fold',tail=dict(hub=(43,60),ang=30,spread=15,L=13))
STAND=dict(legs='stand',tail=dict(hub=(41,52),ang=-12,spread=15,L=13))
SQUAT=dict(dy=8,legs='squat',legs_dy=-8,wing_dy=-8,torso=dict(cx=31.5,cy=51.5,rx=9.5,ry=8),tail=dict(hub=(43,55),ang=24,spread=15,L=12))
MISS=dict(missing_l=(1,4),missing_r=(2,5))
POSES={
 'fly':[dict(wl='up'),dict(wl='mid'),dict(wl='down'),dict(wl='mid')],
 'perch_idle':[dict(PERCH),dict(PERCH,eye='blink',tail=dict(hub=(43,60),ang=24,spread=15,L=13))],
 'screech_tell':[dict(PERCH,beak='up',torso=dict(cx=30.5,cy=55,rx=9,ry=9)),
                 dict(PERCH,beak='up',eye='blink',torso=dict(cx=30.5,cy=54,rx=9.4,ry=10))],
 'screech':[dict(PERCH,beak='open',eye='wide',wl='spread',wing_dy=-2,tail=dict(hub=(43,60),ang=6,spread=13,L=13)),
            dict(PERCH,beak='open',eye='wide',wl='spread',wing_dy=-3,tail=dict(hub=(43,60),ang=4,spread=15,L=13))],
 'fan_tell':[dict(wl='high',crest_up=True),dict(wl='high',crest_up=True,flash=True)],
 'fan_throw':[dict(wl='slam',crest_up=True,eye='wide')],
 'poop_tell':[dict(wl='up',eye='squeeze',tail=dict(hub=(41,52),ang=-2,spread=15),torso=dict(rx=8,ry=9)),
              dict(wl='up',eye='squeeze',tail=dict(hub=(41,52),ang=2,spread=13),torso=dict(rx=8,ry=9,cy=46),wing_dy=-1)],
 'poop_drop':[dict(wl='mid',eye='happy',tail=dict(ang=-74,spread=16,L=12))],
 'gust':[dict(wl='spread'),dict(wl='mid',wing_dy=1),dict(wl='down')],
 'land_tell':[dict(wl='high',legs='talons'),dict(wl='high',legs='talons',flash=True)],
 'drop':[dict(wl='fold',legs='talons',crest_up=True,tail=dict(ang=42,hub=(42,50),spread=14))],
 'land':[dict(SQUAT,wl='spread',eye='squeeze',crest_up=False)],
 'pant':[dict(SQUAT,wl='fold',eye='tired',beak='pant',extra=steam(0),wing_dy=-9),
         dict(SQUAT,wl='fold',eye='tired',beak='pant',extra=steam(1),torso=dict(cx=31.5,cy=51,rx=9.5,ry=8.5),wing_dy=-10)],
 'takeoff':[dict(SQUAT,wl='high'),dict(wl='slam',legs='talons',crest_up=True)],
 'defeat_fall':[dict(MISS,wl='up',wr='down',eye='hurt',beak='pant',ruffle=True,extra=sparks([(57,30),(5,56)])),
                dict(MISS,wl='down',wr='up',eye='hurt',beak='pant',ruffle=True,extra=sparks([(11,22),(52,60)]))],
 'routed':[dict(MISS,wl='up',wr='mid',eye='dazed',beak='pant',ruffle=True),
           dict(MISS,wl='mid',wr='down',eye='dazed',beak='pant',ruffle=True)],
}
TIMING={'fly':0.08,'perch_idle':0.3,'screech_tell':0.15,'screech':0.08,'fan_tell':0.1,'fan_throw':0.3,'poop_tell':0.1,
 'poop_drop':0.3,'gust':0.06,'land_tell':0.1,'drop':0.1,'land':0.15,'pant':0.2,'takeoff':0.1,'defeat_fall':0.1,'routed':0.1}
def all_frames(report=False):
    out={}
    for n,ps in POSES.items():
        fs=[]
        for i,p in enumerate(ps):
            cv=build(**p); k=legalize(cv,report)
            if report and k: print('legalized %-13s f%d: %d px'%(n,i,k))
            fs.append(cv)
        out[n]=fs
    return out
