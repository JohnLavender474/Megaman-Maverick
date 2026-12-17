# Gator chomp and hop: sound notes (2026-12-17)

**Picks:** land chomp `gator_chomp_B`, mud chomp `gator_chomp_mud_B`, startle hop `gator_hop_A`. Optional leap out of
the mud: `gator_leap_mud_A`.

Not checked: nobody has listened to these sounds. The checks are measurements and pictures only; confirm by ear.

## Variants

Each name has an `.ogg` (the game file, Vorbis q6), a `.wav` (16-bit) and a `.png` (waveform and spectrogram). All are
48 kHz mono, as `chomp.ogg`. "Level" is the K-weighted level of the loudest 0.2 s. All values are from the `.ogg`.

| Variant | What you hear | Length s | Peak dBFS | RMS dB | Level dB | Volume |
|---|---|---|---|---|---|---|
| `gator_chomp_A` | Clamp: one hit with a long steel ring and a short puff of air | 0.27 | -2.8 | -12.8 | -10.1 | 1.0 |
| `gator_chomp_B` | **Pick.** Gust: teeth click, heavy slam, then a push of air that swells and falls | 0.32 | -4.7 | -13.7 | -10.3 | 1.0 |
| `gator_chomp_C` | Ka-chunk: the teeth meet, then the jaw lock drops in 0.07 s later, lower | 0.29 | -4.3 | -13.5 | -10.2 | 1.0 |
| `gator_chomp_mud_A` | Glunk: dull slam, then one fat bubble rolls up | 0.29 | -3.2 | -10.7 | -10.1 | 1.0 |
| `gator_chomp_mud_B` | **Pick.** Burst: dull slam, a thick push of mud, then three small bubbles | 0.38 | -3.7 | -12.6 | -10.1 | 1.0 |
| `gator_hop_A` | **Pick.** Boing: a leg spring lets go and wobbles | 0.34 | -10.3 | -20.3 | -18.5 | 0.7 |
| `gator_hop_B` | Yelp: a low "eh", then a cracked "YIP" from a tin voice box | 0.27 | -8.2 | -21.0 | -18.5 | 0.7 |
| `gator_hop_C` | Servo: four quick motor steps up, then the plates rattle | 0.32 | -9.9 | -20.2 | -18.5 | 0.7 |
| `gator_leap_mud_A` | **Pick (optional).** Shlup: rising suction that pops at the surface | 0.24 | -10.7 | -18.5 | -18.5 | 0.7 |
| `gator_leap_mud_B` | Wet spring: a low, gargled boing with mud thrown off | 0.33 | -10.3 | -19.7 | -18.5 | 0.7 |

House references: `chomp.ogg` level -10.0 at volume 1.0, `smb3_jump.ogg` level -18.4 at volume 0.7. The full table is in
`measurements.txt`. LUFS-I is not used because it needs blocks of 0.4 s, and all these sounds are shorter.

## Why these picks

- **`gator_chomp_B`:** the only one where the air lasts longer than the steel, as the `bite_burst` effect does.
- **`gator_chomp_mud_B`:** the mud push and the bubbles match `bite_burst` and `bite_surge`, and its energy is higher in
  pitch than in A, so small speakers can play it.
- **`gator_hop_A`:** the wobble says "spring", and it is the least like Mega Man's own jump (`smb3_jump`), a plain rise.
- **`gator_leap_mud_A`:** noise and a rising tone, so it does not repeat the hop. `mud_splash` can play at about the same
  time; hear the two together before you keep it.

## Wiring

```kotlin
GATOR_CHOMP_SOUND("gator_chomp.ogg", 0.35f),
GATOR_CHOMP_MUD_SOUND("gator_chomp_mud.ogg", 0.4f),
GATOR_HOP_SOUND("gator_hop.ogg", 0.35f, volume = 0.7f),
GATOR_LEAP_MUD_SOUND("gator_leap_mud.ogg", 0.25f, volume = 0.7f),   // optional
```

- The second argument is the length in seconds. `MegaAudioManager` stops a sound at that time, so it must not be less
  than the file length. The values above fit every variant of that sound.
- **SNAP and the jaws closing in LEAP:** the land chomp. In LEAP the jaws close in the air.
- **BITE:** the mud chomp. The hit is at the start of the file, but the jaws close and `bite_burst` spawns at
  `BITE_LUNGE_DUR` (0.2 s). Play it next to `spawnBiteBurst()` in `updateBite()`, not at the start of BITE.
- **STARTLE:** the hop. **Start of LEAP:** the optional leap sound; no sound plays there today.
- Credit line for the README `Sounds` section, when the files go into `assets/sounds/`, in the pattern of
  `mud_splash.ogg`: "synthesized NES-style by Claude Fable 5.2, an AI model by
  [Anthropic](https://www.anthropic.com/claude), directed by the developer".

## Method

`python3 gator_sounds.py` rebuilds everything (numpy, Pillow and ffmpeg). No existing sound is sampled; the house sounds
are only measured.

- NES voices: two pulses, a triangle and the shift-register noise (the 93-step loop gives the steel). Pitch and 4-bit
  volume change only on 60 Hz frames. The triangle has a volume, which the real chip does not have.
- Steel = metal noise plus two pulses that are not in harmony. Jaw weight = a triangle that falls from about 300 to
  50 Hz. Air = hiss that swells after the hit. Mud = a low-pass at about 2 kHz and tones that rise as bubbles.
