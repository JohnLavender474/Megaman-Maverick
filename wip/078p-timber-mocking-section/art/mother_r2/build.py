"""Round 2 export: 1x strips, 2x copies, manifest.json, the 4x labelled sheet and the preview GIFs."""
import os, json
from PIL import Image, ImageDraw
import poses, fx
from px import hstrip, Cv, PAL
OUT=os.path.dirname(os.path.abspath(__file__)); R='/home/claude/megaman-maverick/assets/sprites/frames/'
A={}   # name -> (frames, seconds per frame, loop, note)
MF=poses.all_frames()
LOOPS={'fly','perch_idle','screech_tell','screech','fan_tell','poop_tell','gust','land_tell','pant','defeat_fall','routed'}
for n,fs in MF.items(): A['mother_'+n]=(fs,poses.TIMING[n],n in LOOPS,'64x64, faces left, bottom-centre on the body')
ff=fx.feather_frames()
for d in ('e','se','s','sw','w','nw','n','ne'): A['feather_'+d]=(ff[d],0.1,True,'drawn: e, se; s = e turned 90; others are flips')
A['feather_puff']=(fx.puff_frames(),0.06,False,'')
A['poop_glob']=(fx.glob_frames(),0.1,True,'frames 0-1 once at 0.05 s (leaves her, stretches), then loop frames 2-3 at 0.1 s')
A['poop_glob_burst']=(fx.glob_burst(),0.05,False,'glob hits a player or a perch')
A['poop_impact']=(fx.impact_frames(),0.05,False,'glob hits the floor; then puddle_full')
for i,st in enumerate(('full','splashed','thin')): A['poop_puddle_'+st]=(fx.puddle_frames(i),0.16,True,'bottom 4-6 rows are goo; drawn in front of the player')
A['poop_jump_stretch']=(fx.jump_frames(),0.06,False,'at the boots when a jump starts in the puddle; bottom-centre on the feet')
A['poop_splatter']=(fx.splatter_frames(),0.04,False,'cleared (3rd jump, her landing, defeat): 6 x 0.04 = 0.24 s')
A['poop_sweep']=(fx.sweep_frames(),0.1,False,'swept by the gust, drawn moving right (flip for left): 4 x 0.1 = 0.4 s while it slides')
A['poop_pieces']=(fx.piece_frames(),0,False,'5 single pieces, egg-shatter physics')
A['screech_rings']=(fx.ring_frames(),0.08,False,'faces left; right-middle of the frame sits on the beak tip')
A['gust_streaks']=(fx.gust_frames(),0.06,True,'blows right; flip for the left side; bottom on the floor')
nb,nl=fx.nest_parts(); A['great_nest']=([nb],0,False,'64x24'); A['great_nest_lip']=([nl],0,False,'64x8, drawn over her feet')

def export():
    man={}
    for sc in (1,2): os.makedirs(os.path.join(OUT,'%dx'%sc),exist_ok=True)
    for n,(fs,t,loop,note) in A.items():
        im=hstrip(fs); im.save(os.path.join(OUT,'1x',n+'.png'))
        im.resize((im.width*2,im.height*2),Image.NEAREST).save(os.path.join(OUT,'2x',n+'.png'))
        man[n]=dict(frames=len(fs),frame_w=fs[0].w,frame_h=fs[0].h,seconds_per_frame=t,loop=loop,note=note)
    json.dump(man,open(os.path.join(OUT,'manifest.json'),'w'),indent=1)

def rgba(cv): return cv.img()
def ref(path,box): return Image.open(R+path).convert('RGBA').crop(box)
def trim(im):
    return im.crop(im.getbbox())

def sheet():
    S=4; BG=(0,64,88,255); PN=(0,88,88,255)
    cols=8; cw=66; ch=64+14
    names=list(MF.keys())
    cells=[(n,i,f) for n in names for i,f in enumerate(MF[n])]
    rows=-(-len(cells)//cols)
    W=cols*cw+4; H=rows*ch+4+300
    sh=Image.new('RGBA',(W,H),BG); lab=[]
    d=ImageDraw.Draw(sh)
    for k,(n,i,f) in enumerate(cells):
        x=4+(k%cols)*cw; y=4+(k//cols)*ch
        d.rectangle([x,y,x+63,y+ch-5],fill=PN); sh.alpha_composite(rgba(f),(x,y+10)); lab.append((x+1,y,'%s %d'%(n,i+1)))
    y0=4+rows*ch
    def strip(name,x,y,gap=2,title=None):
        fs=A[name][0]; lab.append((x,y,title or name)); xx=x
        for f in fs:
            d.rectangle([xx,y+10,xx+f.w-1,y+10+f.h-1],fill=PN); sh.alpha_composite(rgba(f),(xx,y+10)); xx+=f.w+gap
        return xx
    # row A: poop
    x=4; x=strip('poop_glob',x,y0)+6; x=strip('poop_glob_burst',x,y0)+6; x=strip('poop_impact',x,y0)+6; x=strip('poop_jump_stretch',x,y0)+6; strip('poop_pieces',x,y0)
    y1=y0+40; x=4; x=strip('poop_puddle_full',x,y1)+6; strip('poop_puddle_splashed',x,y1)
    y2=y1+26; x=4; x=strip('poop_puddle_thin',x,y2)+6; strip('poop_sweep',x,y2,title='poop_sweep (gust, moving right)')
    y3=y2+26; strip('poop_splatter',4,y3); strip('feather_puff',4+6*50+8,y3); strip('gust_streaks',4+6*50+8+60,y3)
    y4=y3+38; x=4
    lab.append((x,y4,'feathers e se s sw w nw n ne (2 frames each)'))
    for dname in ('e','se','s','sw','w','nw','n','ne'):
        for f in A['feather_'+dname][0]:
            d.rectangle([x,y4+10,x+15,y4+25],fill=PN); sh.alpha_composite(rgba(f),(x,y4+10)); x+=17
        x+=3
    y5=y4+30; strip('screech_rings',4,y5)
    # scale panel
    sx=4+4*50+10; lab.append((sx,y5,'scale: Mega Man, MockingByte, 1-tile grid, great nest + lip'))
    gy=y5+10+72
    for i in range(12): d.rectangle([sx+i*16,gy,sx+i*16+15,gy+3],outline=(0,120,0,255))
    mm=ref('Megaman_v3/stand.png',(0,0,48,48)); bb=mm.getbbox(); mm2=mm.crop(bb)
    sh.alpha_composite(mm2,(sx+4,gy-mm2.height))
    by=ref('Enemies1/MockingByte/hover.png',(0,0,24,24)); sh.alpha_composite(by,(sx+30,gy-40))
    sl=ref('Enemies1/MockingByte/sleep.png',(0,0,24,24)); t=trim(sl); sh.alpha_composite(t,(sx+30,gy-t.height))
    sh.alpha_composite(rgba(MF['fly'][1]),(sx+56,gy-66))
    # perched in the nest: nest body, her perch frame bottom = nest top + 6, lip over her
    nx=sx+124; sh.alpha_composite(rgba(nb),(nx,gy-24)); sh.alpha_composite(rgba(MF['perch_idle'][0]),(nx,gy-24-64+6)); sh.alpha_composite(rgba(nl),(nx,gy-24))
    big=sh.resize((W*S,H*S),Image.NEAREST); d2=ImageDraw.Draw(big)
    for x,y,t in lab: d2.text((x*S+2,y*S+10),t,fill=(255,255,255,255))
    big.save(os.path.join(OUT,'mother_r2_sheet.png')); sh.save(os.path.join(OUT,'mother_r2_sheet_1x.png'))

if __name__=='__main__':
    export(); sheet(); print('exported',len(A),'assets')
