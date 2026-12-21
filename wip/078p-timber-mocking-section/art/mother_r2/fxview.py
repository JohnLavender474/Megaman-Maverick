import sys
from PIL import Image
import fx
S=6
rows=[('glob',fx.glob_frames()),('burst',fx.glob_burst()),('impact',fx.impact_frames()),('full',fx.puddle_frames(0)),('splashed',fx.puddle_frames(1)),('thin',fx.puddle_frames(2)),
 ('jump',fx.jump_frames()),('splatter',fx.splatter_frames()),('sweep',fx.sweep_frames()),('pieces',fx.piece_frames())]
if len(sys.argv)>2:
    ff=fx.feather_frames(); rows=[('f',[ff[d][i] for d in ('e','se','s','sw','w','nw','n','ne') for i in (0,1)]),('puff',fx.puff_frames()),('rings',fx.ring_frames()),('gust',fx.gust_frames()),('nest',list(fx.nest_parts()))]
W=max(sum(f.w+2 for f in fs) for n,fs in rows); H=sum(max(f.h for f in fs)+3 for n,fs in rows)
im=Image.new('RGBA',(W*S,H*S),(80,56,32,255)); y=1
for n,fs in rows:
    x=1
    for f in fs:
        g=f.img().resize((f.w*S,f.h*S),Image.NEAREST); im.paste(g,(x*S,y*S),g); x+=f.w+2
    y+=max(f.h for f in fs)+3
im.save(sys.argv[1])
