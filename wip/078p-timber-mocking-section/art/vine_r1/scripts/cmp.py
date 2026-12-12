import os, sys, subprocess
sys.path.insert(0, os.path.dirname(__file__))
from PIL import Image
out = []
for dark in '01':
    os.environ['VINE_DARK'] = dark
    for m in ('vine', 'pieces', 'sheet', 'preview'): sys.modules.pop(m, None)
    import vine as V, preview
    im = preview.bg()
    for v in (preview.Vine(4, 1, ['top', 'm1', 'm3', 'm2', 'm5', 'm4', 'm2', 'm1', 'm3']), preview.Vine(1, 2, ['top', 'm4', 'm1', 'm5', 'm2', 'bot'])):
        v.moving = False; v.draw(im, 0)
    out.append(im)
w = Image.new('RGB', (128 * 2 * 4 + 8, 160 * 4))
for i, im in enumerate(out): w.paste(im.resize((512, 640), Image.NEAREST).convert('RGB'), (i * 520, 0))
w.save(os.path.join(V.OUT, 'passes', 'pass7_dark_vs_light.png'))
