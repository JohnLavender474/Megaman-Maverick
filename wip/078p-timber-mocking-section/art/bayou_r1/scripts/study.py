from PIL import Image
import sys,os
R='/home/claude/megaman-maverick/'; O=R+'temp/mega-refactor-078p-timber-mocking-section/art/bayou_r1/study/'
def up(path,s,name,crop=None,bg=(90,90,110)):
    im=Image.open(R+path).convert('RGBA')
    if crop: im=im.crop(crop)
    b=Image.new('RGBA',im.size,bg+(255,)); b.alpha_composite(im)
    b=b.resize((im.width*s,im.height*s),Image.NEAREST); b.save(O+name)
    cols=im.getcolors(100000); cols=sorted(cols,reverse=True)[:14]
    print(name,im.size,[('%02X%02X%02X'%c[1][:3],c[1][3],c[0]) for c in cols])
F='assets/sprites/frames/'
up(F+'Enemies1/CanonHopper/stand.png',10,'hop_stand.png')
up(F+'Enemies1/CanonHopper/hop.png',10,'hop_hop.png')
up(F+'Enemies1/CanonHopper/frozen.png',10,'hop_frozen.png')
up(F+'Specials1/SpringBouncer/bounce.png',5,'spring_bounce.png')
up(F+'Specials1/SpringBouncer/still.png',5,'spring_still.png')
up(F+'Environs1/QuickSand_v2/top_center.png',5,'qs_top.png')
up(F+'Environs1/QuickSand_v2/center.png',5,'qs_center.png')
up(F+'Environs1/Water/Splash_v2.png',5,'splash_v2.png')
up(F+'Environs1/Water/Surface.png',8,'water_surface.png')
up(F+'Environs1/SandSplash.png',5,'sandsplash.png')
up(F+'Specials1/Water_v2/surface_waves_outline.png',8,'w2_outline.png')
up(F+'Megaman_v3/stand.png',8,'mm_stand.png') if os.path.exists(R+F+'Megaman_v3/stand.png') else print('no stand')
up('assets/tiled_maps/png/Anokolisa_Swamp_Tileset.png',4,'swamp.png')
up('temp/mega-refactor-078p-timber-mocking-section/before/room13.png',2,'room13_a.png',crop=(0,0,640,448))
up('temp/mega-refactor-078p-timber-mocking-section/layout2/renders/room14_s1-3.png',1,'r14.png')
