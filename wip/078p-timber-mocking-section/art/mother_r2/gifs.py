"""4x preview GIFs (one shared palette per GIF).  The motion is CHOREOGRAPHED here, not simulated:
speeds follow specs/mother.md (feather 8 tiles/s, drop 14 tiles/s, glob gravity 22.5 tiles/s2, sweep 5 tiles/s,
1 tile = 16 art px), but Mega Man's poop jump is a hand-set arc (about 1 tile high, 0.44 s), her glide/bob is a
sine, the screen shake is +-1 px, and animation times are rounded to the 0.02 s GIF tick."""
import os, math
from PIL import Image
import build as Bd, fx
from build import A, MF, R
OUT=os.path.join(Bd.OUT,'gifs'); os.makedirs(OUT,exist_ok=True)
DT=0.02; BG=(0,0x40,0x58,255); FLOOR=(0x50,0x30,0,255); FTOP=(0xAC,0x7C,0,255)
def fr(name,t,loop=None,spf=None):
    fs,s,lp,_=A[name]; s=spf or s; i=int(t/s+1e-6)
    lp=lp if loop is None else loop
    return fs[i%len(fs)] if lp else (fs[i] if i<len(fs) else None)
def scene(w,h,floor=None):
    im=Image.new('RGBA',(w,h),BG)
    if floor is not None:
        for y in range(floor,h):
            for x in range(w): im.putpixel((x,y),FTOP if y==floor else (FLOOR if ((x//16+(y-floor)//16)%2==0 or True) else BG))
        for x in range(0,w,16):
            for y in range(floor+1,h): im.putpixel((x,y),(0,0,0,255))
    return im
def put(im,cv,x,y,flipx=False):
    if cv is None: return
    g=cv.img() if hasattr(cv,'img') else cv
    if flipx: g=g.transpose(Image.FLIP_LEFT_RIGHT)
    im.alpha_composite(g,(int(round(x)),int(round(y)))) if 0<=int(round(x)) and 0<=int(round(y)) else im.paste(g,(int(round(x)),int(round(y))),g)
def save(frames,name,S=4):
    cols=[]
    for f in frames:
        for c in f.convert('RGB').getcolors(100000): 
            if c[1] not in cols: cols.append(c[1])
    assert len(cols)<=256
    pal=[v for c in cols for v in c]+[0]*(768-3*len(cols)); idx={c:i for i,c in enumerate(cols)}
    out=[]
    for f in frames:
        f=f.convert('RGB').resize((f.width*S,f.height*S),Image.NEAREST)
        p=Image.new('P',f.size); p.putpalette(pal); p.putdata([idx[c] for c in f.getdata()]); out.append(p)
    # merge identical neighbours to keep files small
    seq=[]; 
    for p in out:
        if seq and seq[-1][0].tobytes()==p.tobytes(): seq[-1][1]+=int(DT*1000)
        else: seq.append([p,int(DT*1000)])
    seq[0][0].save(os.path.join(OUT,name),save_all=True,append_images=[s[0] for s in seq[1:]],duration=[s[1] for s in seq],loop=0,optimize=False)
    # contact strip for review
    n=min(12,len(seq)); pick=[seq[int(i*(len(seq)-1)/(n-1))][0].convert('RGB') for i in range(n)]
    w,h=pick[0].size; st=Image.new('RGB',((w//2+2)*6,(h//2+2)*2))
    for i,p in enumerate(pick): st.paste(p.resize((w//2,h//2),Image.NEAREST),((i%6)*(w//2+2),(i//6)*(h//2+2)))
    st.save(os.path.join(Bd.OUT,'passes','gif_'+name.replace('.gif','.png')))
    print(name,len(seq),'frames',len(cols),'colours')
MMS=Image.open(R+'Megaman_v3/stand.png').convert('RGBA').crop((0,0,48,48))
MMJ=Image.open(R+'Megaman_v3/jump.png').convert('RGBA').crop((0,0,48,48))
def mm(im,x,foot_y,jump=False):
    g=MMJ if jump else MMS; bb=g.getbbox(); g=g.crop(bb); im.alpha_composite(g,(int(x-g.width//2),int(foot_y-g.height)))

def poop_gif():
    W,H,FL=128,96,80; frames=[]; px=40          # puddle left x
    def base(): return scene(W,H,FL)
    # 1 glob falls (g = 22.5 tiles/s2 = 360 px/s2) from y=-8 to the floor
    t=0
    while True:
        y=-8+0.5*360*t*t
        if y+14>=FL: break
        im=base(); mm(im,100,FL); g=A['poop_glob'][0][0 if t<0.05 else 1 if t<0.1 else 2+int((t-0.1)/0.1)%2]; put(im,g,px+16,y); frames.append(im); t+=DT
    for k in range(int(0.2/DT)):                # 2 impact
        im=base(); mm(im,100,FL); put(im,fr('poop_impact',k*DT),px,FL-24+1); frames.append(im)
    def pud(im,stage,t,x=px): put(im,fr('poop_puddle_'+stage,t),x,FL-12+1)
    for k in range(int(0.96/DT)):               # 3 settle + wobble; Mega Man walks in
        im=base(); mx=100-min(1,k*DT/0.7)*36; mm(im,mx,FL); pud(im,'full',k*DT); frames.append(im)
    stages=['full','splashed','thin']
    for j in range(3):                          # 4 three jumps out of the poop
        for k in range(int(0.44/DT)):
            tt=k*DT; yy=16*4*(tt/0.44)*(1-tt/0.44)*1.0
            im=base(); mm(im,64,FL-yy,jump=True)
            if j<2:
                pud(im,stages[j+1] if tt>0.06 else stages[j],tt); put(im,fr('poop_jump_stretch',tt),64-12,FL-16+1)
            else:
                put(im,fr('poop_splatter',tt),px,FL-24+1)
                if tt<0.4:                      # 5 pieces, hand-set arcs
                    for i,(vx,vy) in enumerate([(-70,-150),(-30,-190),(0,-210),(35,-185),(75,-150)]):
                        put(im,A['poop_pieces'][0][i],64-4+vx*tt,FL-12+vy*tt+0.5*360*tt*tt)
            frames.append(im)
        for k in range(int((0.3 if j<2 else 0.5)/DT)):
            im=base(); mm(im,64,FL)
            if j<2: pud(im,stages[j+1],0.44+k*DT)
            frames.append(im)
    # 6 a second puddle is swept away by the gust (slides right at 5 tiles/s = 80 px/s for 0.4 s)
    for k in range(int(0.6/DT)):
        im=base(); mm(im,20,FL); pud(im,'full',k*DT,24); put(im,fr('gust_streaks',k*DT),0,FL-16) if k*DT>0.3 else None; frames.append(im)
    for k in range(int(0.4/DT)):
        tt=k*DT; im=base(); mm(im,20,FL); put(im,fr('gust_streaks',tt),0,FL-16); put(im,fr('poop_sweep',tt),24+80*tt,FL-12+1); frames.append(im)
    for k in range(int(0.4/DT)): im=base(); mm(im,20,FL); frames.append(im)
    save(frames,'poop_life_cycle.gif')

def nest_scene(im,x,top): put(im,Bd.nb,x,top)
def screech_gif():
    W,H=128,80; frames=[]; nx,ny=48,52
    def draw(pose,t,rings=None,shake=0):
        im=scene(W,H); dy=shake
        put(im,Bd.nb,nx,ny+dy); put(im,fr('mother_'+pose,t),nx,ny-64+6+dy); put(im,Bd.nl,nx,ny+dy)
        if rings is not None: put(im,fr('screech_rings',rings,loop=False),nx+4-48,ny-64+6+38+8-24+dy)
        return im
    for k in range(int(0.6/DT)): frames.append(draw('perch_idle',k*DT))
    for k in range(int(0.7/DT)): frames.append(draw('screech_tell',k*DT))
    for k in range(int(0.6/DT)):
        t=k*DT; frames.append(draw('screech',t,rings=(t%0.32),shake=(1 if int(t/0.1)%2 else -1) if t<0.5 else 0))
    for k in range(int(0.4/DT)): frames.append(draw('perch_idle',k*DT))
    save(frames,'screech.gif')

def feather_gif():
    W,H,FL=160,128,112; frames=[]; bx,by=48,8
    def draw(pose,t,fe=None):
        im=scene(W,H,FL); mm(im,40,FL); put(im,fr('mother_'+pose,t),bx,by+round(1.5*math.sin(t*8)) if pose=='fly' else by)
        if fe is not None:
            cx,cy=bx+32,by+48; d=128*fe          # 8 tiles/s
            for name,(ux,uy) in (('sw',(-.7071,.7071)),('s',(0,1)),('se',(.7071,.7071))):
                x=cx+ux*d-8; y=cy+uy*d-8
                if y<FL-10: put(im,fr('feather_'+name,fe),x,y)
        return im
    for k in range(int(0.48/DT)): frames.append(draw('fly',k*DT))
    for k in range(int(0.5/DT)): frames.append(draw('fan_tell',k*DT))
    for k in range(int(0.3/DT)): frames.append(draw('fan_throw',0,fe=k*DT))
    for k in range(int(0.6/DT)): frames.append(draw('fly',k*DT,fe=0.3+k*DT))
    save(frames,'feather_throw.gif')

def flight_gif():
    W,H=192,96; frames=[]
    for k in range(int(1.6/DT)):
        t=k*DT; u=t/1.6; e=u*u*(3-2*u)          # eased glide (hand-set, stands in for 4->12->4 tiles/s)
        im=scene(W,H); put(im,A['mother_fly'][0][int(t/0.08)%4],120-e*112,16+round(2*math.sin(t*9))); frames.append(im)
    save(frames,'flight.gif')

def landing_gif():
    W,H,FL=128,160,144; frames=[]; bx=32
    def draw(pose,t,y,shake=0,i=None):
        im=scene(W,H,FL); f=A['mother_'+pose][0][i] if i is not None else fr('mother_'+pose,t); put(im,f,bx,y-64+shake); return im
    y0=40
    for k in range(int(0.32/DT)): frames.append(draw('fly',k*DT,y0))
    for k in range(int(0.6/DT)): frames.append(draw('land_tell',k*DT,y0))
    y=y0
    while y<FL: frames.append(draw('drop',0,y)); y+=224*DT      # 14 tiles/s
    for k in range(int(0.15/DT)): frames.append(draw('land',0,FL,shake=(1 if k%2 else -1)*(k<5)))
    for k in range(int(1.2/DT)): frames.append(draw('pant',k*DT,FL))
    for k in range(int(0.2/DT)): frames.append(draw('takeoff',0,FL-(0 if k<5 else 6),i=0 if k<5 else 1))
    y=FL-8; t=0
    while y>30: frames.append(draw('fly',t,y)); t+=DT; y-=(64+160*min(t,0.5))*DT
    save(frames,'landing.gif')
if __name__=='__main__':
    poop_gif(); screech_gif(); feather_gif(); flight_gif(); landing_gif()
