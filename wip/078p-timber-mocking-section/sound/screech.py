#!/usr/bin/env python3
"""Mother MockingByte screech - synthesized from scratch, 2A03 (NES APU) style.

Run:  python3 screech.py            (writes screech_{A,B,C}.wav/.ogg/.png, mother_screech.ogg/.wav, measurements.txt)

Signal chain per variant:
  control curves (pitch Hz, 4-bit volumes) sampled at the 60 Hz NES frame rate
  -> pitch snapped to the 11-bit pulse period register (f = CPU / (16 * (t + 1)))
  -> two pulse channels (duty 12.5 / 25 / 50 %) + one LFSR noise channel (long or 93-step "metal" mode)
  -> rendered 8x oversampled, mixed, bit-crushed, high-passed (DC) + low-passed (NES output stage), decimated to 48 kHz
  -> short fades, soft limiter, gain to the target loudness (measured with ffmpeg ebur128).
Nothing is sampled from any existing sound; the house sounds are only measured for the loudness table.
"""
import os, re, subprocess, sys
import numpy as np
from scipy import signal
from scipy.io import wavfile

HERE = os.path.dirname(os.path.abspath(__file__))
REPO_SOUNDS = os.path.abspath(os.path.join(HERE, "..", "..", "..", "assets", "sounds"))

# ---------------------------------------------------------------- global parameters
SR = 48000                 # output sample rate (house: 48 kHz mono)
OVERSAMPLE = 8             # render rate = SR * OVERSAMPLE (keeps the naive pulses free of audible aliasing)
FRAME_HZ = 60.0            # NES frame rate: pitch and volume change only on frames
CPU_HZ = 1789773.0         # NTSC 2A03 clock, for the period register snap
VOL_STEPS = 15             # 4-bit channel volume (0..15)
TARGET_LUFS = -10.0        # house roars: mecha_dragon -9.3, reactor_monkey_roar -10.5 LUFS
MAX_TRUE_PEAK_DB = -2.5    # house roars peak at about -2.9 dBTP; stay just under after Vorbis overshoot
FADE_IN_S = 0.004          # anti-click fades
FADE_OUT_S = 0.030
HIGHPASS_HZ = 90.0         # NES output high-pass (also removes DC)
LOWPASS_HZ = 7500.0        # tames the top so it is nasty but not painful
LIMIT_DRIVE = 1.6          # tanh soft limiter drive (glues pulses + noise, a little grit); per-variant override: limit_drive
VORBIS_QUALITY = 6         # libvorbis -q:a
FAVORITE = "C"
REFERENCES = ["mecha_dragon.mp3", "reactor_monkey_roar.ogg", "reactor_slam.ogg", "shake.ogg"]

DUTY = {0: 0.125, 1: 0.25, 2: 0.5}


def seg(points):
    """Piecewise control curve: [(t, value, shape)], shape 'lin' or 'exp' (to the next point)."""
    return points


def curve(points, t):
    ts = np.array([p[0] for p in points]); vs = np.array([p[1] for p in points], dtype=float)
    out = np.empty_like(t)
    idx = np.clip(np.searchsorted(ts, t, side="right") - 1, 0, len(ts) - 2)
    t0, t1, v0, v1 = ts[idx], ts[idx + 1], vs[idx], vs[idx + 1]
    u = np.clip((t - t0) / np.maximum(t1 - t0, 1e-9), 0, 1)
    shapes = np.array([p[2] if len(p) > 2 else "lin" for p in points])[idx]
    lin = v0 + (v1 - v0) * u
    with np.errstate(divide="ignore", invalid="ignore"):
        ex = np.where((v0 > 0) & (v1 > 0), v0 * (v1 / np.maximum(v0, 1e-9)) ** u, lin)
    out[:] = np.where(shapes == "exp", ex, lin)
    return out


def frame_hold(x_frames, n):
    """Sample-and-hold frame values to n render samples."""
    spf = SR * OVERSAMPLE / FRAME_HZ
    idx = np.minimum((np.arange(n) / spf).astype(int), len(x_frames) - 1)
    return x_frames[idx]


def snap_period(f):
    """Snap Hz to the 2A03 pulse period register (gives the stair-stepped sweep)."""
    t = np.clip(np.round(CPU_HZ / (16.0 * np.maximum(f, 1.0)) - 1.0), 8, 2047)
    return CPU_HZ / (16.0 * (t + 1.0))


def pulse(freq_frames, vol_frames, duty_frames, n):
    f = frame_hold(snap_period(freq_frames), n)
    ph = np.cumsum(f) / (SR * OVERSAMPLE)
    d = frame_hold(np.array([DUTY[int(k)] for k in duty_frames]), n)
    v = frame_hold(np.round(np.clip(vol_frames, 0, VOL_STEPS)), n) / VOL_STEPS
    return ((ph % 1.0) < d).astype(np.float64) * v            # unipolar like the APU DAC


def lfsr_bits(count, short):
    """15-bit 2A03 noise LFSR. short=True -> 93-step loop (metallic buzz)."""
    reg, tap = 1, (6 if short else 1)
    out = np.empty(count, dtype=np.float64)
    for i in range(count):
        fb = (reg ^ (reg >> tap)) & 1
        reg = (reg >> 1) | (fb << 14)
        out[i] = reg & 1
    return out


def noise(rate_frames, vol_frames, short, n):
    r = frame_hold(rate_frames, n)
    ph = np.cumsum(r) / (SR * OVERSAMPLE)
    bits = lfsr_bits(int(ph[-1]) + 2, short)
    v = frame_hold(np.round(np.clip(vol_frames, 0, VOL_STEPS)), n) / VOL_STEPS
    return bits[ph.astype(int)] * v


def vibrato(t, rate_hz, depth_semitones, start_s, ramp_s):
    """Pitch multiplier; depth ramps in after start_s."""
    amt = np.clip((t - start_s) / max(ramp_s, 1e-6), 0, 1) * depth_semitones
    return 2.0 ** (amt * np.sin(2 * np.pi * rate_hz * (t - start_s)) / 12.0)


# ---------------------------------------------------------------- the variants (all parameters named)
VARIANTS = {
    # A: shrill pulse sweep. Two 25 % pulses a detuned fifth apart shoot up, hold with a fast trill, sag at the end.
    "A": dict(
        title="A - shrill pulse sweep",
        duration=0.95,
        p1_pitch=seg([(0.00, 620, "exp"), (0.07, 2350, "exp"), (0.16, 2050, "lin"), (0.62, 1900, "exp"), (0.95, 1150, "lin")]),
        p1_vol=seg([(0.00, 12), (0.03, 15), (0.60, 14), (0.80, 10), (0.95, 0)]),
        p1_duty=seg([(0.00, 1), (0.95, 1)]),
        p2_ratio=1.498 * 1.006,       # second pulse: a fifth up, 10 cents sharp (beating = "throat")
        p2_vol=seg([(0.00, 0), (0.05, 9), (0.60, 9), (0.80, 6), (0.95, 0)]),
        p2_duty=seg([(0.00, 0), (0.95, 0)]),
        vib_rate=15.0, vib_depth=1.3, vib_start=0.12, vib_ramp=0.10,
        flutter_frames=1, flutter_low=1.0,          # volume x flutter_low on every other flutter_frames block; 1.0 = no rasp
        noise_rate=seg([(0.00, 14000), (0.10, 9000), (0.95, 5000)]),
        noise_vol=seg([(0.00, 8), (0.06, 4), (0.60, 3), (0.95, 0)]),
        noise_short=False,
        mix=dict(p1=1.0, p2=0.75, noise=0.6),
        crush_bits=6,
    ),
    # B: rasp-heavy. Lower, 12.5 % duty, volume flutters every frame (30 Hz growl), loud 93-step "metal" noise.
    "B": dict(
        title="B - rasp-heavy with noise",
        duration=1.00,
        p1_pitch=seg([(0.00, 520, "exp"), (0.09, 1500, "exp"), (0.20, 1320, "lin"), (0.70, 1240, "exp"), (1.00, 760, "lin")]),
        p1_vol=seg([(0.00, 13), (0.04, 15), (0.70, 14), (0.86, 10), (1.00, 0)]),
        p1_duty=seg([(0.00, 0), (1.00, 0)]),
        p2_ratio=0.5 * 1.012,         # second pulse: an octave down, 20 cents sharp (gravel)
        p2_vol=seg([(0.00, 8), (0.05, 11), (0.70, 10), (0.86, 7), (1.00, 0)]),
        p2_duty=seg([(0.00, 1), (1.00, 1)]),
        vib_rate=10.0, vib_depth=0.8, vib_start=0.15, vib_ramp=0.15,
        flutter_frames=1, flutter_low=0.45,
        noise_rate=seg([(0.00, 16000), (0.12, 11000), (0.70, 9500), (1.00, 6000)]),
        noise_vol=seg([(0.00, 15), (0.08, 13), (0.70, 12), (0.88, 8), (1.00, 0)]),
        noise_short=True,
        mix=dict(p1=1.0, p2=0.7, noise=1.1),
        crush_bits=5,
        limit_drive=2.6,              # harder limiter: the flutter + noise are peaky, this brings B up to the target
    ),
    # C: two-part "caw-SCREECH". A short raspy caw (the inhale), a tiny gap, then the long shrill screech with a
    # raspy attack that clears into a trill and falls away.
    "C": dict(
        title="C - two-part caw-SCREECH",
        duration=1.10,
        p1_pitch=seg([(0.00, 700, "exp"), (0.05, 1180, "exp"), (0.15, 820, "lin"), (0.21, 820, "exp"),      # caw
                      (0.22, 760, "exp"), (0.29, 2250, "exp"), (0.40, 1950, "lin"), (0.80, 1820, "exp"), (1.10, 1000, "lin")]),
        p1_vol=seg([(0.00, 11), (0.03, 14), (0.12, 12), (0.16, 0), (0.21, 0),
                    (0.22, 13), (0.25, 15), (0.80, 14), (0.95, 10), (1.10, 0)]),
        p1_duty=seg([(0.00, 0), (0.21, 0), (0.22, 1), (1.10, 1)]),
        p2_ratio=1.498 * 0.994,       # a fifth up, 10 cents flat
        p2_vol=seg([(0.00, 6), (0.12, 6), (0.16, 0), (0.21, 0), (0.24, 9), (0.80, 9), (0.95, 6), (1.10, 0)]),
        p2_duty=seg([(0.00, 0), (1.10, 0)]),
        vib_rate=15.0, vib_depth=1.1, vib_start=0.36, vib_ramp=0.10,
        flutter_frames=1, flutter_low=seg([(0.00, 0.45), (0.21, 0.45), (0.22, 0.5), (0.42, 1.0), (1.10, 1.0)]),
        noise_rate=seg([(0.00, 9000), (0.16, 7000), (0.21, 7000), (0.22, 15000), (0.34, 10000), (1.10, 5500)]),
        noise_vol=seg([(0.00, 12), (0.12, 10), (0.16, 0), (0.21, 0), (0.22, 13), (0.34, 7), (0.80, 5), (1.10, 0)]),
        noise_short=True,
        mix=dict(p1=1.0, p2=0.7, noise=0.8),
        crush_bits=6,
    ),
}


def render(p):
    n = int(round(p["duration"] * SR)) * OVERSAMPLE
    nf = int(np.ceil(p["duration"] * FRAME_HZ)) + 1
    tf = np.arange(nf) / FRAME_HZ
    f1 = curve(p["p1_pitch"], tf) * vibrato(tf, p["vib_rate"], p["vib_depth"], p["vib_start"], p["vib_ramp"])
    low = p["flutter_low"]
    low = curve(low, tf) if isinstance(low, list) else np.full(nf, float(low))
    k = (np.arange(nf) // p["flutter_frames"]) % 2
    fl = np.where(k == 0, 1.0, low)
    a = pulse(f1, curve(p["p1_vol"], tf) * fl, curve(p["p1_duty"], tf), n)
    b = pulse(f1 * p["p2_ratio"], curve(p["p2_vol"], tf) * fl, curve(p["p2_duty"], tf), n)
    nz = noise(curve(p["noise_rate"], tf), curve(p["noise_vol"], tf), p["noise_short"], n)
    m = p["mix"]
    x = m["p1"] * a + m["p2"] * b + m["noise"] * nz
    x /= (m["p1"] + m["p2"] + m["noise"])
    q = 2 ** p["crush_bits"] - 1                                  # bit-crush the unipolar mix (the "metal" edge)
    x = np.round(x * q) / q
    x = signal.resample_poly(x, 1, OVERSAMPLE)                    # anti-aliased decimation to 48 kHz
    sos = signal.butter(2, HIGHPASS_HZ, "hp", fs=SR, output="sos")
    x = signal.sosfilt(sos, np.concatenate([np.full(SR // 4, x[0]), x]))[SR // 4:]   # pre-roll: settle the DC step
    x = signal.sosfilt(signal.butter(2, LOWPASS_HZ, "lp", fs=SR, output="sos"), x)
    x -= x.mean()
    drive = p.get("limit_drive", LIMIT_DRIVE)
    x = np.tanh(drive * x / np.abs(x).max()) / np.tanh(drive)
    x = signal.sosfiltfilt(sos, x)                                # the limiter is asymmetric on thin pulses: remove DC again
    x -= x.mean()
    ni, no = int(FADE_IN_S * SR), int(FADE_OUT_S * SR)
    x[:ni] *= np.sin(0.5 * np.pi * np.arange(ni) / ni) ** 2
    x[-no:] *= np.cos(0.5 * np.pi * np.arange(no) / no) ** 2
    x[0] = 0.0; x[-1] = 0.0
    return x


# ---------------------------------------------------------------- export + analysis
def write_wav(path, x):
    wavfile.write(path, SR, np.round(np.clip(x, -1, 1) * 32767).astype(np.int16))


def decode(path):
    raw = subprocess.run(["ffmpeg", "-v", "error", "-i", path, "-f", "f32le", "-ac", "1", "-ar", str(SR), "-"],
                         capture_output=True, check=True).stdout
    return np.frombuffer(raw, dtype=np.float32).astype(np.float64)


def ebur128(path):
    err = subprocess.run(["ffmpeg", "-nostats", "-i", path, "-af", "ebur128=peak=true", "-f", "null", "-"],
                         capture_output=True, text=True).stderr
    s = err[err.rfind("Summary"):]
    return float(re.search(r"I:\s+(-?[\d.]+)", s).group(1)), float(re.search(r"Peak:\s+(-?[\d.]+)", s).group(1))


def measure(path):
    x = decode(path)
    lufs, tp = ebur128(path)
    S = np.abs(np.fft.rfft(x * np.hanning(len(x)))) ** 2
    fr = np.fft.rfftfreq(len(x), 1 / SR)
    return dict(dur=len(x) / SR, peak=20 * np.log10(np.abs(x).max()), tp=tp, lufs=lufs,
                rms=10 * np.log10(np.mean(x ** 2)), dc=x.mean(), centroid=(S * fr).sum() / S.sum(),
                edge=max(abs(x[0]), abs(x[-1])), maxstep=np.abs(np.diff(x)).max(),
                clipped=int((np.abs(x) >= 0.999).sum()))


def export(name, x):
    """Gain to TARGET_LUFS (measured on the decoded .ogg), keep the true peak under MAX_TRUE_PEAK_DB."""
    wav, ogg = os.path.join(HERE, name + ".wav"), os.path.join(HERE, name + ".ogg")
    g = 10 ** (-12 / 20) / np.abs(x).max()
    for _ in range(4):
        write_wav(wav, x * g)
        subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", wav, "-c:a", "libvorbis", "-q:a", str(VORBIS_QUALITY),
                        "-ar", str(SR), "-ac", "1", "-map_metadata", "-1", "-bitexact", ogg], check=True)
        lufs, tp = ebur128(ogg)
        step = min(TARGET_LUFS - lufs, MAX_TRUE_PEAK_DB - tp)
        if abs(step) < 0.05:
            break
        g *= 10 ** (step / 20)
    return wav, ogg


def plot(name, title, path):
    import matplotlib
    matplotlib.use("Agg")
    import matplotlib.pyplot as plt
    x = decode(path); t = np.arange(len(x)) / SR
    fig, (a0, a1) = plt.subplots(2, 1, figsize=(6.4, 4.2), dpi=110, height_ratios=[1, 2], sharex=True)
    a0.plot(t, x, lw=0.4, color="#1f4e79"); a0.set_ylim(-1, 1); a0.set_ylabel("amp"); a0.grid(alpha=0.3)
    a0.set_title(title, fontsize=10)
    a1.specgram(x, NFFT=1024, Fs=SR, noverlap=896, cmap="magma", vmin=-110, vmax=-30)
    a1.set_ylim(0, 12000); a1.set_ylabel("Hz"); a1.set_xlabel("s")
    fig.tight_layout(); fig.savefig(os.path.join(HERE, name + ".png")); plt.close(fig)


def main():
    rows = []
    for key, p in VARIANTS.items():
        name = "screech_" + key
        wav, ogg = export(name, render(p))
        plot(name, "%s  (%s.ogg)" % (p["title"], name), ogg)
        rows.append((name + ".ogg", measure(ogg))); rows.append((name + ".wav", measure(wav)))
    for ext in ("ogg", "wav"):
        with open(os.path.join(HERE, "screech_%s.%s" % (FAVORITE, ext)), "rb") as s, \
             open(os.path.join(HERE, "mother_screech." + ext), "wb") as d:
            d.write(s.read())
    rows.append(("mother_screech.ogg", measure(os.path.join(HERE, "mother_screech.ogg"))))
    for ref in REFERENCES:
        rows.append(("house: " + ref, measure(os.path.join(REPO_SOUNDS, ref))))
    head = "%-34s %5s %7s %7s %7s %7s %8s %8s %8s %7s %4s" % (
        "file", "dur s", "peak dB", "TP dB", "LUFS-I", "RMS dB", "DC", "centr Hz", "edge", "maxstep", "clip")
    lines = [head] + ["%-34s %5.2f %7.1f %7.1f %7.1f %7.1f %8.4f %8.0f %8.5f %7.3f %4d" % (
        n, m["dur"], m["peak"], m["tp"], m["lufs"], m["rms"], m["dc"], m["centroid"], m["edge"], m["maxstep"], m["clipped"])
        for n, m in rows]
    open(os.path.join(HERE, "measurements.txt"), "w").write("\n".join(lines) + "\n")
    print("\n".join(lines))


if __name__ == "__main__":
    main()
