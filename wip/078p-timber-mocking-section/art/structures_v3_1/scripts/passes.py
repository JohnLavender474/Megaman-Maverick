"""Critique views for passes/: p6 = the rooms at 1x (the NES screen size) and in 3 tones (squint test);
p7 = Ansimuz's preview, a room of the game with live water (as Water.kt draws it) and v3 crops at one scale."""
import os, sys
sys.dont_write_bytecode = True
from scene import *
import rooms, sheets
import mud as M


def squint():
    ims = [fn().flat().convert('RGB') for fn in rooms.ROOMS]
    W = max(i.width for i in ims); H = sum(i.height for i in ims) + 8 * len(ims)
    out = Image.new('RGB', (W * 2 + 8, H), (30, 30, 40)); y = 0
    for im in ims:
        out.paste(im, (0, y))
        g = im.convert('L').point(lambda v: 0 if v < 40 else 110 if v < 120 else 235).convert('RGB'); out.paste(g, (W + 8, y)); y += im.height + 8
    out = out.resize((out.width * 2, out.height * 2), Image.NEAREST) if False else out
    out.save(os.path.join(OUT, 'passes', 'p6_squint_1x_and_3tone.png'))


def same_scale():
    prev = Image.open(os.path.join(px.PNG, 'pipe forest preview.png')).convert('RGB'); prev = prev.resize((prev.width // 2, prev.height // 2), Image.NEAREST).crop((432, 16, 704, 240))
    live = sheets.liquid_scene(0).flat().convert('RGB').crop((0, 0, 176, 144))
    a = rooms.s6().flat().convert('RGB').crop((0, 0, 272, 224)); b = rooms.mother().flat().convert('RGB'); c = rooms.s13().flat().convert('RGB').crop((416, 0, 688, 224))
    ims = [prev, live, a, c, b]; W = sum(i.width for i in ims) + 8 * (len(ims) + 1)
    out = Image.new('RGB', (W, 240), (30, 30, 40)); x = 8
    for im in ims: out.paste(im, (x, 8)); x += im.width + 8
    out.resize((out.width * 2, out.height * 2), Image.NEAREST).save(os.path.join(OUT, 'passes', 'p7_ansimuz__live_water__v3_s6__v3_mill__v3_arena.png'))


if __name__ == '__main__': squint(); same_scale()
