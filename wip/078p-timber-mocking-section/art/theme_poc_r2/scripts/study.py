"""Style study sheet: crops of the references THEME.md lists, each shown at 4 px per NES px, labeled.
-> style_study_sheet_4x.png (study only; no tile is copied into the art)."""
from PIL import ImageDraw, ImageFont
from px import *
def L(n): return Image.open(os.path.join(PNG, n)).convert('RGBA')
def half(im): return im.resize((im.width // 2, im.height // 2), Image.NEAREST)
items = [
    ('MM2 Wood Man: trunk rings, fence, leaf texture', half(L('MM2wood_01.png')).crop((96, 96, 256, 240))),
    ('Plant Man: gold riveted frames, glass grid, banded trunk', L('PlantManTileset.png').crop((320, 96, 576, 352))),
    ('MM9 Plug Man: beveled bars, corner rivets, dark far wall', L('mm9plug.png').crop((0, 0, 256, 160))),
    ('MM10 Blade Man: bolted frames, hazard marks', L('mm10blade.png').crop((0, 0, 290, 160))),
    ('Factory set: pipes with one specular line', L('TileSet_Factory_stage_1.png').crop((0, 96, 256, 352))),
    ('Inferno Man (this game): bold bands, vents', L('InfernoManTileset.png').crop((0, 0, 224, 128))),
    ('Reactor Man (this game): plates, grilles, lattice', half(L('Reactor_Man_4.png'))),
    ('Tomahawk Man: sunset in flat bands, black land', L('SprBGTomahawk.png').crop((0, 30, 256, 110))),
    ('Gear trolley: track with dashes', L('GearTrolley.png')),
    ('Desert Man (this game): chunky stone, 3-tone', half(L('desert_man_tileset.png')).crop((0, 0, 192, 96))),
    ('MM7 backgrounds: far layer in 2 dark tones', L('Mega Man 7 Backgrounds.png').crop((0, 0, 256, 224))),
]
S = 4; x = y = 8; rowh = 0; SW = 2600; pos = []
for t, im in items:
    w = im.width * S
    if x + w > SW: x = 8; y += rowh + 32; rowh = 0
    pos.append((x, y)); x += w + 16; rowh = max(rowh, im.height * S)
sheet = Image.new('RGB', (SW, y + rowh + 32), (40, 40, 56)); d = ImageDraw.Draw(sheet)
try: f = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf', 16)
except Exception: f = ImageFont.load_default()
for (t, im), (px_, py_) in zip(items, pos):
    bg = Image.new('RGBA', im.size, (24, 24, 36, 255)); bg.alpha_composite(im)
    sheet.paste(up(bg, S).convert('RGB'), (px_, py_)); d.text((px_, py_ + im.height * S + 6), t, fill=(230, 230, 240), font=f)
sheet.save(os.path.join(OUT, 'style_study_sheet_4x.png')); print(sheet.size)
