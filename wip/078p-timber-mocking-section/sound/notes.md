# Mother MockingByte screech - sound notes (2026-12-11)

**Pick: `mother_screech.ogg` = variant C (two-part "caw-SCREECH"), 1.10 s.**
Why: the 0.16 s raspy caw reads as "bird", the 2.2 kHz stair-stepped sweep with a 15 Hz trill reads as "angry", and
the metal-mode noise on the attack reads as "machine". The hit of the screech lands 0.22 s after the sound starts,
so the release stays punchy; the loud part lasts about 0.6 s (the `SCREECH` state) and the tail falls away over the
0.5 s stun. A is the cleanest and most "NES" but the least bird; B is the nastiest but sits close to an explosion in
the mix and has no pitch gesture to remember.

## Files (all 48 kHz mono; .ogg = Vorbis q6, .wav = 16-bit copy)

| File | What | Picture |
|---|---|---|
| `screech_A.ogg/.wav` | A - shrill pulse sweep, 0.95 s | `screech_A.png` |
| `screech_B.ogg/.wav` | B - rasp-heavy with noise, 1.00 s | `screech_B.png` |
| `screech_C.ogg/.wav` | C - two-part caw-SCREECH, 1.10 s | `screech_C.png` |
| `mother_screech.ogg/.wav` | the pick, a byte copy of C | `screech_C.png` |
| `screech.py` | the synthesizer; every parameter is named; `python3 screech.py` rebuilds all of the above | |
| `measurements.txt` | the table below, as written by the script | |

## How it was made

Synthesized from scratch in Python (numpy + scipy) as a 2A03-style patch. No existing sound was sampled or copied;
the house sounds were only measured.

- **Control at 60 Hz:** pitch and 4-bit volume curves change only on NES frames, and the pitch is snapped to the
  pulse period register (`f = 1789773 / (16 * (t + 1))`). This gives the stair-stepped sweep seen in the pictures.
- **Pulse 1:** the voice. Sweeps from about 0.7 kHz to 2.2 kHz in 70 ms, holds near 1.9 kHz with a 15 Hz vibrato
  (about 1 semitone), then falls to about 1 kHz. Duty 25 % (12.5 % for the caw and for B).
- **Pulse 2:** a detuned fifth above (A, C) or a detuned octave below (B); the beating is the "throat".
- **Noise:** a 15-bit LFSR; the 93-step short mode in B and C gives the metallic buzz. Its clock falls from about
  15 kHz to 5.5 kHz.
- **Rasp:** the volume alternates every frame (a 30 Hz flutter) in B, in the caw, and in the attack of C.
- **Output stage:** rendered 8x oversampled, 5-6 bit crush, decimated, 90 Hz high-pass, 7.5 kHz low-pass (keeps it
  nasty but not painful), tanh soft limiter, DC removal, 4 ms fade in and 30 ms fade out.

## Loudness match (ffmpeg `ebur128=peak=true`, measured on the decoded files)

| File | Dur s | Peak dBFS | True peak dB | LUFS-I | RMS dB | DC | Centroid Hz |
|---|---|---|---|---|---|---|---|
| `screech_A.ogg` | 0.95 | -5.0 | -5.0 | -10.0 | -13.0 | 0.0000 | 2911 |
| `screech_B.ogg` | 1.00 | -3.1 | -3.1 | -10.0 | -12.6 | 0.0000 | 2760 |
| `screech_C.ogg` = `mother_screech.ogg` | 1.10 | -3.5 | -3.4 | -9.9 | -13.1 | 0.0001 | 2881 |
| house `mecha_dragon.mp3` (Timber Walker roar, the stand-in) | 0.98 | -3.0 | -2.9 | -9.3 | -10.6 | 0.0100 | 1987 |
| house `reactor_monkey_roar.ogg` | 1.15 | -2.9 | -2.9 | -10.5 | -10.6 | 0.0009 | 865 |
| house `reactor_slam.ogg` | 0.50 | -1.5 | -4.4 | -12.7 | -13.0 | 0.0187 | 657 |
| house `shake.ogg` | 1.53 | 0.0 | 0.0 | -8.5 | -9.9 | 0.0008 | 2442 |

- Target -10.0 LUFS: between the two house roars (-9.3 and -10.5), so all three variants are within 0.7 LU of each.
- The screech is brighter than the roars (centroid 2.9 kHz against 2.0 and 0.9 kHz). LUFS weights that range up, so
  the same LUFS comes with about 2.5 dB less RMS. That is intended: equal perceived loudness, not equal RMS.
- Checks: 0 clipped samples; true peak at most -3.1 dB (the roars: -2.9); DC at most 0.0001; first and last samples
  at most 0.0013 (ogg) and exactly 0 (wav), so no clicks; the largest sample-to-sample step (0.39-0.53) is the
  normal pulse edge and is below that of `mecha_dragon.mp3` (0.67).
- Not checked: nobody has listened to it. All checks are by analysis; the pick should be confirmed by ear in game.

## SoundAsset line (when it ships)

Copy `mother_screech.ogg` to `assets/sounds/` and add to `assets/SoundAsset.kt`:

```kotlin
MOTHER_SCREECH_SOUND("mother_screech.ogg", 1.1f),
```

The second argument of the enum is `seconds` (the length), not the volume: `mecha_dragon.mp3` has `1f`,
`reactor_monkey_roar.ogg` has `1f`. The volume keeps its default `1f` because the file is already matched to the
roars; to turn it down in the mix use the named argument, for example
`MOTHER_SCREECH_SOUND("mother_screech.ogg", 1.1f, volume = 0.8f)`. Play it at the start of `SCREECH` (and at 0.5 s
of `INTRO_SCREECH`) with `requestToPlaySound(SoundAsset.MOTHER_SCREECH_SOUND, false)`, like `TimberWalker.kt:591`.
