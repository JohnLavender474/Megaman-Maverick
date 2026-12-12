"""Zoom views (10x) of chosen assets for the critique passes."""
import sys, os
from PIL import Image
from px import *
def zoom(names, out, s=10, bg=(96, 80, 40, 255)):
    ims = []
    for n in names:
        a = load(n); b = Image.new('RGBA', a.size, bg); b.alpha_composite(a); ims.append(up(b, s))
    W = max(i.width for i in ims); H = sum(i.height + 8 for i in ims)
    z = Image.new('RGBA', (W, H), (30, 30, 30, 255)); y = 0
    for i in ims: z.paste(i, (0, y)); y += i.height + 8
    os.makedirs(os.path.join(OUT, 'passes'), exist_ok=True); z.save(os.path.join(OUT, 'passes', out))
if __name__ == '__main__':
    zoom(['Enemies1/CanonHopper/mud_stand', 'Enemies1/CanonHopper/skate'], 'zoom_hopper.png', 12)
    zoom(['Specials1/SinkingLog/log', 'Specials1/SinkingLog/log_wet', 'Specials1/SinkingLog/ripple',
          'Specials1/LilyPad/still'], 'zoom_log_pad.png', 10)
    zoom(['Specials1/LilyPad/bounce'], 'zoom_bounce.png', 7)
    zoom(['Environs1/MudSplash'], 'zoom_splash.png', 7, (0, 0, 0, 255))
    zoom(['Environs1/Mud/surface', 'Environs1/Mud/under', 'Environs1/Mud/under_deep'], 'zoom_mud.png', 10, (0, 0, 0, 255))
