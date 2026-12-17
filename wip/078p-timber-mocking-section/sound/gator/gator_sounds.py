#!/usr/bin/env python3
"""Gator chomp and hop sounds, synthesized from scratch in the style of the NES sound chip (2A03).

Run: python3 gator_sounds.py    (needs numpy, Pillow and ffmpeg; writes .wav, .ogg, .png and measurements.txt here)

A variant is a list of voices. Each voice has one value per 60 Hz frame for pitch and for 4-bit volume:
  ("pulse", duty, start_frame, [Hz...], [vol...], mix)   pitch snapped to the pulse period register
  ("tri",   gain, start_frame, [Hz...], [vol...], mix)   32-step triangle; the volume is a cheat the real chip does not have
  ("noise", mode, start_frame, [rate index...], [vol...], mix)   mode "long" = hiss, "metal" = 93-step loop; 0 = highest rate
The voices are rendered 8x oversampled, mixed, filtered, decimated to 48 kHz and set to the target loudness.
No existing sound is sampled; the house sounds are only measured.
"""
import os
import subprocess
import wave

import numpy as np
from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
HOUSE = os.path.abspath(os.path.join(HERE, "..", "..", "..", "..", "assets", "sounds"))
SR, OVER = 48000, 8
RATE = SR * OVER
SPF = RATE // 60                      # render samples per NES frame
CPU = 1789773.0
NOISE_PERIODS = [4, 8, 16, 32, 64, 96, 128, 160, 202, 254, 380, 508, 762, 1016, 2034, 4068]
MAX_PEAK_DB = -1.0


def lfsr(short):
    reg, tap, out = 1, 6 if short else 1, []
    for _ in range(93 * 40 if short else 32767):
        out.append(1.0 if reg & 1 else -1.0)
        reg = (reg >> 1) | (((reg ^ (reg >> tap)) & 1) << 14)
    return np.array(out)


BITS = {"long": lfsr(False), "metal": lfsr(True)}


def ramp(a, b, n, exp=True):
    """n frame values from a to b."""
    u = np.linspace(0, 1, n)
    return list(a * (b / a) ** u) if exp else list(a + (b - a) * u)


def spring(base, depth, rate, decay, n, rise=0.0):
    """A pitch that wobbles like a released spring. depth and rise in semitones, rate in Hz, decay in frames."""
    f = np.arange(n)
    semis = depth * np.exp(-f / decay) * np.cos(2 * np.pi * rate * f / 60) + rise * f / n
    return list(base * 2 ** (semis / 12))


def hold(values):
    return np.repeat(np.asarray(values, float), SPF)


def voice(kind, shape, pitch, vol):
    n = min(len(pitch), len(vol))
    v = hold(np.round(np.clip(vol[:n], 0, 15)) / 15)
    if kind == "noise":
        rate = CPU / np.array([NOISE_PERIODS[int(round(p))] for p in pitch[:n]])
        pos = np.cumsum(hold(rate)) / RATE
        bits = BITS[shape]
        # Box average over each render sample: the top noise rates are above the render rate.
        table = np.concatenate([[0], np.cumsum(np.tile(bits, int(pos[-1]) // len(bits) + 2))])
        area = np.interp(np.concatenate([[0], pos]), np.arange(len(table)), table)
        return np.diff(area) / np.maximum(np.diff(np.concatenate([[0], pos])), 1e-9) * v
    div = 16.0 if kind == "pulse" else 32.0
    period = np.clip(np.round(CPU / (div * np.array(pitch[:n])) - 1), 8, 2047)
    ph = np.cumsum(hold(CPU / (div * (period + 1)))) / RATE % 1.0
    if kind == "pulse":
        return (np.where(ph < shape, 1.0, -1.0) - (2 * shape - 1)) * v
    step = np.floor(ph * 32)
    return (np.where(step < 16, step, 31 - step) / 7.5 - 1) * v * shape


def filt(x, rate, hp, lp):
    """Causal 1-pole high-pass and 2-pole low-pass, in the frequency domain."""
    n = len(x) + rate // 4
    f = np.fft.rfftfreq(n, 1 / rate)
    s = 1j * f
    h = s / (s + hp) / ((s / lp) ** 2 + 1.414 * s / lp + 1)
    h[f > SR * 0.46] = 0
    return np.fft.irfft(np.fft.rfft(x, n) * h, n)[:len(x)]


def k_weight(x):
    """BS.1770 weighting by its 48 kHz biquads, applied in the frequency domain."""
    n = len(x) + SR // 2
    z = np.exp(-2j * np.pi * np.fft.rfftfreq(n, 1 / SR) / SR)
    shelf = (1.53512485958697 - 2.69169618940638 * z + 1.19839281085285 * z ** 2) / \
            (1 - 1.69065929318241 * z + 0.73248077421585 * z ** 2)
    hp = (1 - 2 * z + z ** 2) / (1 - 1.99004745483398 * z + 0.99007225036621 * z ** 2)
    return np.fft.irfft(np.fft.rfft(x, n) * shelf * hp, n)[:len(x)]


def loudness(x, window=0.2):
    """K-weighted level of the loudest 0.2 s. LUFS-I needs 0.4 s blocks, and most of these sounds are shorter."""
    w = int(window * SR)
    y = np.concatenate([np.zeros(w), k_weight(x), np.zeros(w)]) ** 2
    c = np.concatenate([[0], np.cumsum(y)])
    return -0.691 + 10 * np.log10((c[w:] - c[:-w]).max() / w)


def db(v):
    return 20 * np.log10(max(v, 1e-9))


def render(spec):
    frames = max(v[2] + min(len(v[3]), len(v[4])) for v in spec["voices"])
    mix = np.zeros((frames + 1) * SPF)
    for kind, shape, start, pitch, vol, gain in spec["voices"]:
        y = voice(kind, shape, pitch, vol) * gain
        mix[start * SPF:start * SPF + len(y)] += y
    x = filt(mix, RATE, spec.get("hp", 40), spec.get("lp", 9000))[::OVER]
    x = np.tanh(x * spec.get("drive", 1.0))
    x -= x.mean()
    x[:48] *= np.linspace(0, 1, 48)                     # 1 ms, keeps the hit sharp
    x[-720:] *= np.linspace(1, 0, 720)
    for _ in range(4):                                  # soft limit until loudness and peak both hold
        x *= 10 ** ((spec["target"] - loudness(x)) / 20)
        top = 10 ** (MAX_PEAK_DB / 20) * 0.92
        knee = top * 0.6
        a = np.abs(x)
        x = np.where(a > knee, np.sign(x) * (knee + (top - knee) * np.tanh((a - knee) / (top - knee))), x)
    return x


def decode(path):
    raw = subprocess.run(["ffmpeg", "-v", "error", "-i", path, "-ac", "1", "-ar", str(SR), "-f", "f32le", "-"],
                         capture_output=True, check=True).stdout
    return np.frombuffer(raw, np.float32).astype(float)


def measure(name, path, volume):
    x = decode(path)
    s = np.abs(np.fft.rfft(x - x.mean())) ** 2
    f = np.fft.rfftfreq(len(x), 1 / SR)
    cen = (s * f).sum() / s.sum()
    return (f"{name:32s}{len(x) / SR:7.3f}{db(abs(x).max()):8.1f}{db(np.sqrt((x ** 2).mean())):8.1f}"
            f"{loudness(x):8.1f}{volume:6.2f}{loudness(x) + db(volume):8.1f}{cen:8.0f}{x.mean():9.4f}"
            f"{max(abs(x[0]), abs(x[-1])):8.4f}{int((abs(x) >= 0.999).sum()):6d}")


def picture(name, title, path):
    """Waveform over a log-frequency spectrogram, 0 to 0.5 s."""
    x = np.concatenate([decode(path), np.zeros(SR)])[:SR // 2]
    w, h1, h2, left, top = 1000, 200, 320, 60, 30
    img = Image.new("RGB", (left + w + 15, top + h1 + 20 + h2 + 30), (18, 20, 28))
    d = ImageDraw.Draw(img)
    d.text((left, 10), f"{name}: {title}", fill=(235, 235, 235))
    mid, spp = top + h1 // 2, len(x) / w
    d.line((left, mid, left + w, mid), fill=(60, 64, 80))
    for i in range(w):
        seg = x[int(i * spp):int((i + 1) * spp)]
        d.line((left + i, mid - seg.max() * h1 / 2, left + i, mid - seg.min() * h1 / 2), fill=(110, 200, 120))
    d.text((8, top), "+1", fill=(170, 170, 170))
    d.text((8, top + h1 - 10), "-1", fill=(170, 170, 170))
    y0, size, pad = top + h1 + 20, 1024, 4096
    px = np.concatenate([np.zeros(size // 2), x, np.zeros(size)])
    freqs = np.geomspace(40, 12000, h2)
    cols = []
    for i in range(w):
        a = int(i * spp)
        mag = np.abs(np.fft.rfft(px[a:a + size] * np.hanning(size), pad)) / (size / 4)
        cols.append(np.interp(freqs, np.fft.rfftfreq(pad, 1 / SR), mag))
    lvl = np.clip((20 * np.log10(np.array(cols).T[::-1] + 1e-6) + 70) / 60, 0, 1)
    rgb = np.stack([np.interp(lvl, [0, .4, .7, 1], c) for c in ([18, 80, 230, 255], [20, 40, 110, 245], [28, 120, 60, 190])], -1)
    img.paste(Image.fromarray(rgb.astype(np.uint8)), (left, y0))
    for hz in (50, 100, 200, 500, 1000, 2000, 5000, 10000):
        y = y0 + h2 - np.log(hz / 40) / np.log(300) * h2
        d.line((left - 5, y, left, y), fill=(170, 170, 170))
        d.text((8, y - 6), f"{hz} Hz", fill=(170, 170, 170))
    for t in range(0, 6):
        d.text((left + t * w / 5 - (20 if t == 5 else 0), y0 + h2 + 8), f"{t / 10:.1f} s", fill=(170, 170, 170))
    img.save(os.path.join(HERE, name + ".png"))


# ---------------------------------------------------------------- the variants
CHOMP_LIKE, HOP_LIKE = "chomp", "smb3_jump"


def chomp_land_a():
    """Clamp: one hit, long steel ring, short puff."""
    return [
        ("noise", "metal", 0, [2, 3, 3, 4, 4, 4, 4], [15, 15, 13, 10, 7, 4, 2], 1.0),
        ("pulse", 0.125, 0, [1480] * 2 + [1245] * 12, [15, 14, 13, 12, 11, 10, 8, 7, 6, 5, 4, 3, 2, 1], 0.70),
        ("pulse", 0.25, 0, [587] * 2 + [523] * 10, [15, 14, 12, 11, 9, 8, 6, 5, 4, 3, 2, 1], 0.55),
        ("tri", 1.0, 0, ramp(260, 52, 9), [15, 15, 14, 12, 9, 6, 4, 2, 1], 0.75),
        ("noise", "long", 2, [3, 4, 4, 5, 5, 6, 6, 7, 7, 8], [5, 8, 9, 8, 6, 5, 4, 3, 2, 1], 0.55),
    ]


def chomp_land_b():
    """Gust: teeth click, jaw slam one frame later, then a big push of air that swells and falls."""
    return [
        ("noise", "metal", 0, [1, 3, 3, 4, 4], [14, 15, 12, 8, 4], 1.1),
        ("pulse", 0.125, 0, [1865, 1175, 1109, 1109, 1109, 1109, 1109], [14, 15, 14, 12, 9, 6, 3], 1.0),
        ("tri", 1.0, 1, ramp(300, 46, 10), [15, 15, 15, 12, 9, 6, 3, 2, 1, 1], 1.2),
        ("noise", "long", 1, [5, 4, 4, 3, 3, 4, 4, 5, 5, 6, 6, 7, 7, 8, 9, 9],
         [10, 6, 8, 11, 12, 12, 11, 10, 9, 8, 6, 5, 4, 3, 2, 1], 0.95),
    ]


def chomp_land_c():
    """Ka-chunk: teeth meet, then the jaw lock drops in 4 frames later, lower and heavier."""
    return [
        ("noise", "metal", 0, [2, 3, 4, 5, 3, 4, 5, 5, 6, 6], [14, 10, 5, 2, 15, 14, 11, 7, 4, 2], 1.0),
        ("pulse", 0.125, 0, [1568, 1397, 1397, 1397] + [880] * 2 + [784] * 7,
         [14, 10, 6, 3, 15, 13, 11, 9, 7, 5, 4, 2, 1], 0.65),
        ("tri", 1.0, 0, [330, 210, 140, 110] + ramp(210, 46, 9), [12, 9, 5, 2, 15, 15, 14, 11, 8, 5, 3, 2, 1], 0.85),
        ("noise", "long", 5, [4, 4, 4, 5, 5, 6, 6, 7, 8, 8], [8, 12, 13, 12, 10, 8, 6, 4, 2, 1], 0.95),
    ]


def chomp_mud_a():
    """Glunk: the slam under mud, then one fat bubble rolls up."""
    return [
        ("noise", "metal", 0, [5, 6, 7, 8], [13, 10, 5, 2], 0.6),
        ("tri", 1.0, 0, ramp(230, 58, 8), [15, 15, 14, 12, 9, 6, 3, 1], 0.9),
        ("pulse", 0.5, 0, ramp(330, 130, 6), [14, 12, 9, 6, 3, 1], 0.45),
        ("noise", "long", 1, [8, 8, 9, 9, 10, 10, 11, 11, 12, 12], [13, 13, 12, 11, 9, 7, 5, 3, 2, 1], 1.0),
        ("tri", 1.0, 9, ramp(125, 390, 7), [8, 12, 13, 12, 10, 6, 2], 0.9),
    ]


def chomp_mud_b():
    """Burst: the slam, a push of thick mud in slow pulses, then three small bubbles."""
    push = [13, 14, 8, 13, 12, 6, 10, 9, 4, 6, 5, 2, 3, 1]
    return [
        ("noise", "metal", 0, [4, 5, 7], [14, 9, 3], 0.6),
        ("tri", 1.0, 0, ramp(280, 48, 9), [15, 15, 14, 12, 10, 7, 4, 2, 1], 0.95),
        ("noise", "long", 1, [7, 7, 8, 8, 8, 9, 9, 9, 10, 10, 11, 11, 12, 12], push, 1.1),
        ("pulse", 0.5, 10, [210, 290, 400], [8, 9, 5], 0.45),
        ("pulse", 0.5, 14, [260, 360, 500], [7, 7, 4], 0.45),
        ("pulse", 0.5, 18, [330, 460, 620], [5, 5, 2], 0.45),
    ]


def hop_a():
    """Boing: a loaded leg spring lets go; the pitch jumps up and wobbles."""
    n = 18
    vol = [12, 15, 15, 14, 14, 13, 12, 11, 10, 9, 8, 7, 6, 5, 4, 3, 2, 1]
    return [
        ("noise", "metal", 0, [3, 5], [10, 4], 0.4),
        ("pulse", 0.25, 0, [165, 220] + spring(392, 7, 10, 8, n - 2, 4), vol, 0.6),
        ("pulse", 0.5, 2, [x * 0.5 for x in spring(392, 7, 10, 8, n - 4, 4)], [v * 0.6 for v in vol[2:]], 0.4),
    ]


def hop_b():
    """Yelp: a low 'eh' and a high cracked 'YIP' from a tin voice box, with a servo kick under it."""
    return [
        ("pulse", 0.125, 0, [294, 311, 294, 294], [10, 11, 9, 4], 0.6),
        ("pulse", 0.125, 5, [587, 880, 1175, 1319, 1319, 1245, 1109, 932, 740], [13, 15, 15, 15, 13, 11, 8, 5, 2], 0.6),
        ("pulse", 0.25, 5, [x * 1.5 for x in [587, 880, 1175, 1319, 1319, 1245, 1109, 932, 740]],
         [5, 6, 7, 7, 6, 5, 3, 2, 1], 0.4),
        ("tri", 1.0, 4, ramp(110, 330, 6), [12, 13, 12, 9, 6, 2], 0.6),
        ("noise", "metal", 4, [5, 6, 7], [8, 5, 2], 0.4),
    ]


def hop_c():
    """Servo: four quick motor steps up, then the plates rattle."""
    steps = [f for f in (196, 262, 349, 466) for _ in range(2)]
    return [
        ("pulse", 0.5, 0, steps + [622, 659, 622, 622, 587], [12, 9, 13, 10, 14, 11, 15, 12, 15, 12, 9, 5, 2], 0.5),
        ("pulse", 0.125, 0, [2 * f * 1.01 for f in steps] + [1256] * 5, [7, 4, 8, 4, 8, 5, 9, 5, 9, 7, 5, 3, 1], 0.5),
        ("noise", "metal", 9, [4, 4, 5, 4, 4, 5, 5, 5, 6], [12, 3, 0, 11, 3, 0, 8, 2, 0], 0.8),
    ]


def leap_mud_a():
    """Shlup: suction that rises and pops when the gator breaks the surface."""
    return [
        ("noise", "long", 0, [12, 11, 10, 10, 9, 8, 7, 6, 6, 7, 8, 9], [6, 8, 9, 10, 11, 12, 13, 12, 9, 6, 4, 2], 0.55),
        ("tri", 1.0, 0, ramp(75, 420, 9), [10, 12, 13, 14, 15, 15, 14, 10, 4], 1.0),
        ("pulse", 0.5, 7, [420, 620, 820], [11, 9, 4], 0.4),
        ("noise", "metal", 8, [5, 5, 6, 6], [7, 5, 3, 1], 0.35),
    ]


def leap_mud_b():
    """Wet spring: the boing of hop A, low and gargled, with mud thrown off."""
    vol = [12, 14, 15, 10, 15, 14, 9, 13, 12, 7, 10, 9, 5, 7, 5, 3, 2, 1]
    return [
        ("pulse", 0.5, 0, [98, 131, 165] + spring(262, 6, 9, 7, 15, 5), vol, 0.5),
        ("tri", 1.0, 0, ramp(65, 260, 10), [15, 15, 14, 14, 13, 12, 10, 7, 4, 1], 0.8),
        ("noise", "long", 2, [10, 9, 8, 8, 8, 9, 9, 10, 11, 12], [10, 12, 12, 10, 9, 7, 5, 4, 2, 1], 0.55),
    ]


VARIANTS = {   # name: (function, house sound to match, low-pass Hz, drive, title)
    "gator_chomp_A": (chomp_land_a, CHOMP_LIKE, 9000, 1.1, "clamp, long steel ring"),
    "gator_chomp_B": (chomp_land_b, CHOMP_LIKE, 9000, 1.1, "gust, slam and a big push of air"),
    "gator_chomp_C": (chomp_land_c, CHOMP_LIKE, 9000, 1.1, "ka-chunk, teeth then jaw lock"),
    "gator_chomp_mud_A": (chomp_mud_a, CHOMP_LIKE, 1900, 1.1, "glunk, slam and one fat bubble"),
    "gator_chomp_mud_B": (chomp_mud_b, CHOMP_LIKE, 2200, 1.1, "burst, slam, mud push, three bubbles"),
    "gator_hop_A": (hop_a, HOP_LIKE, 7500, 0.8, "boing, a leg spring lets go"),
    "gator_hop_B": (hop_b, HOP_LIKE, 7500, 0.8, "yelp, 'eh-YIP' from a tin voice box"),
    "gator_hop_C": (hop_c, HOP_LIKE, 7500, 0.8, "servo, motor steps and plate rattle"),
    "gator_leap_mud_A": (leap_mud_a, HOP_LIKE, 2600, 1.0, "shlup, rising suction and a pop"),
    "gator_leap_mud_B": (leap_mud_b, HOP_LIKE, 2600, 1.0, "wet spring, a low gargled boing"),
}
HOUSE_VOLUME = {"chomp": 1.0, "smb3_jump": 0.7}        # from SoundAsset.kt; each new sound ships at the same volume


def main():
    target = {k: loudness(decode(os.path.join(HOUSE, k + ".ogg"))) for k in HOUSE_VOLUME}
    rows = [f"{'file':32s}{'dur s':>7s}{'peak':>8s}{'RMS':>8s}{'K200':>8s}{'vol':>6s}{'in game':>8s}{'centr':>8s}"
            f"{'DC':>9s}{'edge':>8s}{'clip':>6s}"]
    for name, (fn, like, lp, drive, title) in VARIANTS.items():
        x = render(dict(voices=fn(), target=target[like], lp=lp, drive=drive))
        base = os.path.join(HERE, name)
        with wave.open(base + ".wav", "wb") as out:
            out.setnchannels(1), out.setsampwidth(2), out.setframerate(SR)
            out.writeframes((np.clip(x, -1, 1) * 32767).astype("<i2").tobytes())
        subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", base + ".wav", "-c:a", "libvorbis", "-q:a", "6",
                        "-map_metadata", "-1", base + ".ogg"], check=True)
        picture(name, title, base + ".ogg")
        rows.append(measure(name + ".ogg", base + ".ogg", HOUSE_VOLUME[like]))
    for k, v in {**HOUSE_VOLUME, "mud_splash": 1.0}.items():
        rows.append(measure("house: " + k + ".ogg", os.path.join(HOUSE, k + ".ogg"), v))
    text = "\n".join(rows) + "\n"
    with open(os.path.join(HERE, "measurements.txt"), "w") as out:
        out.write(text)
    print(text)


if __name__ == "__main__":
    main()
