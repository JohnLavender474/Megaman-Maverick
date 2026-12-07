# OBS recording profile

An OBS Studio profile and scene collection for recording gameplay launched by `./run-game-record.sh` (a fixed 2x
window of 1024x896 with `--pixelPerfect`). Made with OBS 27; newer versions import it too.

## Import

1. Profile > Import: pick the `Maverick_Recording` folder.
2. Scene Collection > Import: pick `Maverick_Recording_scenes.json`.
3. Settings > Output > Recording: set the recording path.
4. Add a mic (Audio Capture) if you want one, and set it to tracks 1 and 3 in Advanced Audio Properties.

## What it sets

- Canvas and output 1024x896 at 60 fps: the game window 1:1, so its pixels stay square. Not 59.94, which drops a game
  frame about every 17 s.
- Color I444, Rec. 709, partial range: no chroma smear on one-pixel edges.
- Recording: x264 CRF 0 (lossless), preset veryfast, keyframe every 1 s, MKV. Remux to MP4 after a take
  (File > Remux Recordings).
- Audio 48 kHz, AAC 320 kbps. Track 1 is the mix, track 2 the game (desktop audio), track 3 the mic.
- Scene "Game": a window capture of "Megaman Maverick" at scale 1.0, no bounds, Point filter, no cursor.

## After the edit

Export at the same 1024x896 size, then upscale with nearest neighbor before the upload. 3x gives 3072x2688, which
YouTube serves in its 4K tier with a higher bitrate:

```bash
ffmpeg -i in.mp4 -vf "scale=iw*3:ih*3:flags=neighbor" -c:v libx264 -preset slow -crf 14 -pix_fmt yuv420p \
  -color_primaries bt709 -color_trc bt709 -colorspace bt709 -color_range tv -c:a aac -b:a 320k \
  -movflags +faststart out.mp4
```
