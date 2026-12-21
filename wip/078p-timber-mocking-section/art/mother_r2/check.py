"""Round 2 checks on the 1x strips: NES colours, <=3 colours per 8x8 cell (grid from each frame's top-left),
<=2 sprite palettes per entity, frame sizes against specs/mother.md, registration, and the legalizer count."""
import os, json, itertools, sys
from PIL import Image
D=os.path.dirname(os.path.abspath(__file__)); X=os.path.join(D,'1x'); man=json.load(open(os.path.join(D,'manifest.json')))
NES=set("""000000 7C7C7C BCBCBC F8F8F8 FCFCFC 787878 0000FC 0000BC 4428BC 940084 A80020 A81000 881400 503000 007800 006800 005800 004058
0078F8 0058F8 6844FC D800CC E40058 F83800 E45C10 AC7C00 00B800 00A800 00A844 008888 3CBCFC 6888FC 9878F8 F878F8 F85898 F87858 FCA044 F8B800 B8F818 58D854 58F898 00E8D8
A4E4FC B8B8F8 D8B8F8 F8B8F8 F8A4C0 F0D0B0 FCE0A8 F8D878 D8F878 B8F8B8 B8F8D8 00FCFC F8D8F8""".split())
ENT={'mother':['mother_'],'feather':['feather_e','feather_s','feather_w','feather_n'],'feather_puff':['feather_puff'],'poop':['poop_'],
     'screech_rings':['screech_rings'],'gust_streaks':['gust_streaks'],'great_nest':['great_nest']}
SIZE={'mother_':(64,64),'feather_':(16,16),'poop_glob':(16,16),'poop_puddle':(48,12),'poop_splatter':(48,24),'poop_impact':(48,24),'poop_sweep':(48,12),
      'poop_jump':(24,16),'poop_pieces':(8,8),'screech_rings':(48,48),'gust_streaks':(32,16),'great_nest_lip':(64,8),'great_nest':(64,24)}
COUNT={'mother_fly':4,'mother_perch_idle':2,'mother_screech_tell':2,'mother_screech':2,'mother_fan_tell':2,'mother_fan_throw':1,'mother_poop_tell':2,
 'mother_poop_drop':1,'mother_gust':3,'mother_land_tell':2,'mother_drop':1,'mother_land':1,'mother_pant':2,'mother_takeoff':2,'mother_defeat_fall':2,'mother_routed':2,
 'feather_puff':3,'screech_rings':4,'gust_streaks':2,'poop_pieces':5}
bad=0; notes=[]
def frames(n):
    im=Image.open(os.path.join(X,n+'.png')).convert('RGBA'); m=man[n]; w,h=m['frame_w'],m['frame_h']
    assert im.size==(w*m['frames'],h),(n,im.size)
    return [im.crop((i*w,0,(i+1)*w,h)) for i in range(m['frames'])]
def cells(im):
    out={}
    for y in range(im.height):
        for x in range(im.width):
            p=im.getpixel((x,y))
            if p[3]==0: continue
            if p[3]!=255: raise SystemExit('semi-transparent pixel')
            out.setdefault((x//8,y//8),set()).add('%02X%02X%02X'%p[:3])
    return out
for ent,pre in ENT.items():
    names=[n for n in man if any(n.startswith(p) for p in pre)]; sets=set(); cols=set()
    for n in names:
        for i,f in enumerate(frames(n)):
            for k,v in cells(f).items():
                cols|=v; sets.add(frozenset(v))
                if len(v)>3: bad+=1; print('FAIL >3 colours',n,i,k,sorted(v))
    if cols-NES: bad+=1; print('FAIL non-NES',ent,sorted(cols-NES))
    cl=sorted(cols); pals=[frozenset(c) for k in (1,2,3) for c in itertools.combinations(cl,k)]; found=None
    for a in pals:
        if all(u<=a for u in sets): found=(a,); break
    if not found:
        for a,b in itertools.combinations(pals,2):
            if all(u<=a or u<=b for u in sets): found=(a,b); break
    if found: print('OK  %-14s %2d strips  palettes: %s'%(ent,len(names),' | '.join(' '.join(sorted(p)) for p in found)))
    else: bad+=1; print('FAIL',ent,'needs more than 2 palettes')
for n,m in man.items():
    for p,(w,h) in SIZE.items():
        if n.startswith(p):
            if (m['frame_w'],m['frame_h'])!=(w,h): bad+=1; print('FAIL size',n,(m['frame_w'],m['frame_h']),'want',(w,h))
            break
    if n in COUNT and m['frames']!=COUNT[n]: bad+=1; print('FAIL frame count',n,m['frames'],'want',COUNT[n])
for n in COUNT:
    if n not in man: bad+=1; print('FAIL missing',n)
# registration
GROUND=['mother_land','mother_pant','mother_takeoff','mother_land_tell','mother_drop']
for n in man:
    if not n.startswith('mother_'): continue
    for i,f in enumerate(frames(n)):
        bb=f.getbbox()
        if n in ('mother_perch_idle','mother_screech_tell','mother_screech') and bb[1]<32: bad+=1; print('FAIL perch frame taller than 32 px (crest leaves the room)',n,i,bb)
        if n in GROUND and not (n=='mother_takeoff' and i==1) and bb[3]<63: bad+=1; print('FAIL feet not on the frame bottom',n,i,bb)
        # the visor band (yellow eye) must sit on one cell row in every frame = the head is registered
        ys=[y for y in range(64) for x in range(64) if f.getpixel((x,y))[:3]==(0xF8,0xB8,0x00) and 16<=x<32 and y<48]
        if ys and (min(ys)//8!=max(ys)//8): bad+=1; print('FAIL eye off the cell row',n,i)
    w=max(fr.getbbox()[2]-fr.getbbox()[0] for fr in frames(n))
for n in ('poop_puddle_full','poop_puddle_splashed','poop_puddle_thin','poop_sweep','poop_impact','poop_splatter','poop_jump_stretch'):
    for i,f in enumerate(frames(n)):
        bb=f.getbbox()
        if bb and bb[3]!=f.height: 
            if not (n=='poop_splatter' and i>=4): bad+=1; print('FAIL not on the floor line',n,i,bb)
import poses
tot=0
for n,ps in poses.POSES.items():
    for i,p in enumerate(ps):
        k=poses.legalize(poses.build(**p)); tot+=k
        if k: notes.append('%s f%d: %d px'%(n,i+1,k))
print('legalizer (pixels recoloured to keep a cell on one palette): total',tot,'|',', '.join(notes))
fly=frames('mother_fly'); print('flight wingspan px:',max(f.getbbox()[2]-f.getbbox()[0] for f in fly),' perch height px:',64-min(f.getbbox()[1] for f in frames('mother_perch_idle')))
print('violations:',bad); sys.exit(1 if bad else 0)
