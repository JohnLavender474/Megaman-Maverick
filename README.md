# MEGAMAN MAVERICK

---

Megaman Maverick is a non-commercial fan game based on the [classic Megaman series by Capcom](https://megaman.fandom.com/wiki/Mega_Man_(original_series)). 
All rights to "Megaman" are owned by Capcom, and this project aligns with their lenient stance on fan works.

Download and play the game on [itch.io](https://oldlavygenes474.itch.io/mega-man-maverick)!

Check out my [YouTube channel](https://youtube.com/playlist?list=PL4ZszXL-HC0r0E6Eb5NCFGhsi93AXoDZj&si=IITydzhhTSKmxc5-) for demos!


The game features assets from official Capcom titles and the community (see [Credits](#Credits)).
Special thanks to these creators for helping make this dream project become a reality!

- Framework: [LibGDX](https://libgdx.com/)
- Language: [Kotlin](https://kotlinlang.org/)

<img src="img/MainScreen.png" width="600px"/>
<img src="img/BossSelectScreen.png" width="600px"/>

---

## RUNNING THE GAME

### DOWNLOAD A RELEASE

Releases are on [itch.io](https://oldlavygenes474.itch.io/mega-man-maverick). There is a zip file for Windows and a zip
file for Linux. Each zip file contains a Java runtime, so you do not need to install Java.

1. Download the zip file for your platform.
2. Extract the zip file to a folder.
3. Run the executable in the extracted folder. Do not move the executable out of this folder, because it needs the other
   files in the folder.

The game is still in active development, so new releases come out regularly.

### BUILDING THE GAME FROM SOURCE

Since the game runs using gradle and JRE, you can build a JAR of the game yourself. To build from source and to run the
generated JAR, you need Java 17+ on your local machine. Gradle runs on JDK 17 or 21, not on JDK 25.

#### Pre-requisites:

- Git
- Java 17+

##### Notes:
- Download Git using the following link: https://git-scm.com/downloads
- Download JDK 17+ (skip this step if running IntelliJ): https://www.oracle.com/java/technologies/javase/jdk17-archive-downloads.html
  - Set JDK Home on Windows: https://confluence.atlassian.com/doc/setting-the-java_home-variable-in-windows-8895.html
  - Set JDK Home on Mac: https://stackoverflow.com/questions/22842743/how-to-set-java-home-environment-variable-on-mac-os-x-10-9
  - Set JDK Home on Linux: https://access.redhat.com/solutions/1445833
  - If running Mac/Linux, run the following command to see if Java is properly installed and configured
    ```bash
    which java
    ```

1. Use `git` to clone the project to a suitable location on your desktop using the following command
   ```bash
   git clone https://github.com/JohnLavender474/Megaman-Maverick.git
   ```
2. From the root directory of the game project, run one of the following:
   1. Mac/Linux:
      ```bash
      ./run-game-alpha.sh
      ```
      The other run scripts are `./run-game-debug.sh` (debug text, debug window and diagnostics),
      `./run-game-test.sh` (starts the test level), `./run-game-test-coop.sh` (2 players) and `./run-game-record.sh`
      (an exact 2x window of 1024x896 with `--pixelPerfect`, fixed 60 fps, for OBS recording). The scripts pass extra
      arguments to the game, for example `./run-game-alpha.sh --level DESERT_MAN`.
   2. Windows (will have to pass program args if you want to change any settings):
      ```bash
      ./gradlew lwjgl3:run
      ```
3. To build a runnable JAR, run `./gradlew lwjgl3:jar`. The output is
   `lwjgl3/build/libs/Megaman-Maverick-<version>.jar`.
4. To build a release zip with a Java runtime, run `./build-game-linux.sh`, `./build-game-windows.sh` or
   `./build-game-mac.sh`. The output goes to `game-builds/`.

See the [GDX Liftoff](#GDX-Liftoff) section for more Gradle commands and details.

---

## PLAYING THE GAME

### CONTROLS

By default, the keyboard controls for the game are the following whether the 1st value is the keyboard key and the 2nd
value is the "in-game" action:
- A: LEFT
- D: RIGHT
- S: DOWN
- W: UP
- J: B
- K: A
- ENTER: START
- L: SELECT

Some keys always do the same action and cannot be remapped: the arrow keys are the D-pad, ENTER and NUMPAD ENTER are
START, and ESC is BACK.

These can be remapped through the keyboard settings screen. To open it, select "SETTINGS" in the main menu or in the
pause menu, then select "KEYBOARD SETTINGS". Use the keys for "UP" and "DOWN" (by default the "W" and "S" keys
respectively) to navigate to the game button you wish to remap and press the key for "START" (by default the "ENTER"
key). You will be prompted to press any key on the keyboard to assign that key's code to the in-game button action.

The same screen also has these options:
- SELECT ACTION: sets the action of the SELECT button (by default, the next weapon).
- LOAD SAVED SETTINGS: loads the mappings that you saved before.
- RESET TO DEFAULTS: sets the default mappings again.

<img src="img/KeyboardSettings.png" width="600px"/>
<img src="img/PressToReassignKey.png" width="600px"/>

The game supports controllers and should detect a controller as soon as it is plugged in. The keyboard controls continue
to work even when a controller is connected. The game has been tested with the following controllers:
- PS3 controller
- Xbox 360 controller
- NES-style USB controller

When a controller is connected, default mappings are assigned. Most likely, you will want to configure these mappings.
In the "CONTROLLER SETTINGS" screen (in "SETTINGS"), you can reassign the mappings for the controller similarly to how
the same is done for the keyboard mappings. This screen opens only when a controller is connected.

### GAME MODES

- When you start a new game, you select the difficulty: NORMAL or HARD.
- After you complete a level, you can save the game. Select "LOAD SAVE FILE" in the main menu to continue a saved game.
- The "EXTRAS" menu has more levels, for example a stage where you play as X.

---

## THE STORY

The game takes place late in Megaman's life, as Dr. Light has begun development of the parts that will eventually be
used to build X. Megaman in this game has the ability to air dash and wall jump.

---

## CREDITS

The artwork, sounds, and music used in this game are sourced from Capcom and fan works from the community. Below is a
comprehensive listing of the credits for the artwork used in this game.

### Pixel Art

#### Title Screen

- Megaman Title Card - [SamuelX4](https://www.deviantart.com/samuelx4)
- Megaman Pose Sprite
    - Original by [PixelBoy127](https://www.spriters-resource.com/custom_edited/megamancustoms/sheet/166239/)
    - Updated by [SamuelX4](https://www.deviantart.com/samuelx4)

#### Megaman

- Megaman spritesheet - [SamuelX4](https://www.deviantart.com/samuelx4) and [oldlavygenes](https://www.deviantart.com/oldlavygenes474)
- Rodent Claws wall climb
  - Original by [SamuelX4](https://www.deviantart.com/samuelx4) and [oldlavygenes](https://www.deviantart.com/oldlavygenes474) (the Megaman Rodent Claws spritesheet)
  - Updated by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), and GPT-6.3 Astra, an AI model by [OpenAI](https://openai.com), directed by the developer
- Charged shot, its explosion and its residual: diagonal frames
  - Original by [SamuelX4](https://www.deviantart.com/samuelx4) and [oldlavygenes](https://www.deviantart.com/oldlavygenes474) (the straight charged shot frames)
  - Updated by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
- Needle: turned frames
  - Original by [SamuelX4](https://www.deviantart.com/samuelx4) and [oldlavygenes](https://www.deviantart.com/oldlavygenes474) (the straight needle frames)
  - Updated by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
- Axe Swinger: run while the axe is held
  - Original by [SamuelX4](https://www.deviantart.com/samuelx4) and [oldlavygenes](https://www.deviantart.com/oldlavygenes474) (the run and axe throw frames)
  - Updated by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
- Brace pose, tornado spin and squinted eyes
  - Original by [SamuelX4](https://www.deviantart.com/samuelx4) and [oldlavygenes](https://www.deviantart.com/oldlavygenes474) (the Megaman spritesheet)
  - Updated by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer

#### Proto Man

- Hansungkee, from Mister Mike, Red Flash, Molly, Warner Movie, Team MM8BDM, Rockman 7 FC Team, Medaru Daka,
  Team Megaman Maker, Sprites Inc, Yiey20, Aburtos

#### Robot Masters

- Rodent Man 
  - Original by [oldlavygenes](https://www.deviantart.com/oldlavygenes474/art/Rodent-Man-Megaman-Maverick-1087797101)
  - Updated by [SamuelX4](https://www.deviantart.com/oldlavygenes474/art/1137571452)
- Precious Woman
  - Original by [mrgranade](https://www.fiverr.com/mrgranade)
  - Updated by [SamuelX4](https://www.deviantart.com/samuelx4)
- Timber Woman
  - Original by [oldlavygenes](https://www.deviantart.com/oldlavygenes474/art/TimberWoman-Megaman-Maverick-1087794591)
  - Updated by [SamuelX4](https://www.deviantart.com/oldlavygenes474/art/Timber-Woman-Mugshot-1137568070)
- Moon Man
  - Original by [boberatu](https://www.deviantart.com/boberatu/art/MPN-006-Moon-Man-625679636)
  - Updated by [SamuelX4](https://www.deviantart.com/oldlavygenes474/art/1136876962)
- Inferno Man 
  - Original by [boberatu](https://www.deviantart.com/boberatu/art/MPN-000-Volcano-Man-313694441)
  - Updated by [SamuelX4](https://www.deviantart.com/oldlavygenes474/art/1137570993)
- Reactor Man
  - Original by [Balloon Cart](https://balloon-cart.itch.io/reactor-man-asset-pack)
  - Updated by [SamuelX4](https://www.deviantart.com/samuelx4)
  - New frames (charge-up throw, phase 2 flash, core orbit, giga attack aura, and the meltdown slam: crouch, fist charge, atoms and punch) by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
  - Inspired by [ZerXL](https://www.deviantart.com/zerxl) (Zero from Mega Man X4, Giga Attack sheet; Copyright Capcom): the slam poses and body turns
- Reactor Man's Reactor Shot, its burst and the new slam shockwave with its dissipation
  - Made by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
  - Inspired by the earlier Reactor Man shot and explosion sprites of this game
- Glacier Man
  - Original by [Balloon Cart](https://balloon-cart.itch.io/glacier-man-asset-pack)
  - New frames (throws, ground pound, forming icicles, freeze-and-shatter death) by Claude Fable 5.2, an AI model by Anthropic, directed by the developer
- Desert Man
  - Original by [rcrdcat](https://www.deviantart.com/rcrdcat/art/Desert-Man-Spritesheet-Mugshot-332165249)
  - New frames (tornado spin) by Claude Fable 5.2, an AI model by Anthropic, directed by the developer

#### Other Bosses

- Final Boss (Wily) - [kwad_rat](https://www.fiverr.com/kwad_rat)
- Wily Capsule
  - Original by [kwad_rat](https://www.fiverr.com/kwad_rat) (Final Boss (Wily))
  - Updated by GPT-6.3 Astra, an AI model by [OpenAI](https://openai.com), directed by the developer
  - Glass, thrusters and damage effects inspired by Claude Fable 5.2's Wily Ship Thruster Flames and the existing claw
    spark, steam and dust effects
- Wily Capsule claw arm break-up (the bursting joints and claws of phase 2, their pieces and blades)
  - Original joints and claw by [kwad_rat](https://www.fiverr.com/kwad_rat) (Final Boss (Wily))
  - Updated by GPT-6.3 Astra, an AI model by [OpenAI](https://openai.com), directed by the developer
- Wily Ship Thruster Flames
  - Made by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
  - Inspired by [kwad_rat](https://www.fiverr.com/kwad_rat) (Final Boss (Wily)): the thruster puffs
- Wily Plasma Pellet
  - Made by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
- Wily Ship Mouth Glow (the warm-up before a pellet volley)
  - Made by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
  - Inspired by the Wily Plasma Pellet (its colors)
- Wily Ship Laser Beam, its ground impact and its sparks
  - Made by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
  - Inspired by the old Wily ship laser beam
- Wily Ship Laser Muzzle Flare
  - Made by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
- Wily Ship Laser Fire Sound
  - Made by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
- Wily Ship Flight Effects (launch boom, shock arc, speed streaks and afterimages)
  - Made by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
  - The afterimages are silhouettes of [kwad_rat](https://www.fiverr.com/kwad_rat)'s hull frames
- Wily Stage 3 capsule hall, lift shaft and hangar backgrounds
  - Made by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
  - Inspired by the earlier Wily Stage 3 lab wall of this game: the capsules
- Wily Bomb Blast
  - Made by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
  - Inspired by the Wily ship bomb (its fire colors)
- Wily Swoop Eruption
  - Made by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
  - Inspired by the ground explosion of the game
- Wily Warning Sign
  - Made by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
- Wily Flight Arrows (the fly-by, fly-in and swoop telegraphs)
  - Made by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
  - Inspired by the old Wily warning sign
- Wily Ship Missile Launch (the missiles loading into the larger holes, the launch fire, and the up-facing frames)
  - Made by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
  - Edits [kwad_rat](https://www.fiverr.com/kwad_rat)'s missile frames of the Final Boss (Wily)
- Wily Ship Breakup (stages, wreck, pieces, junk and explosions)
  - Made by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
  - The stages, the wreck and the pieces are cut from and drawn over [kwad_rat](https://www.fiverr.com/kwad_rat)'s hull frames of the Final Boss (Wily)
- Wily Capsule Cannon Orbs (cannon smolder, charge-up, launch muzzle, orb flight, pause, launch burst and explosion)
  - Made by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
  - The cannon art follows the holes of [kwad_rat](https://www.fiverr.com/kwad_rat)'s capsule frames of the Final Boss (Wily)
- Wily Mech (phase 3: body and light levels, reactor glow, shoulder spikes, jaw plate, rocket fists, veins, damage
  states, impact dust, platform chunks, the original cubes, and the fists' crack and junk)
  - Made by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
  - Inspired by [kwad_rat](https://www.fiverr.com/kwad_rat) (Final Boss (Wily)): the capsule's colors and shading
  - The vein joints start from the joint frame of the phase 2 capsule claws; the platform chunks are cut from the Wily
    Stage 3 tileset
- Wily Mech destruction (the cracking body, jaw plate and skull of phase 3, and their pieces)
  - Original body and jaw plate by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
  - Original capsule by [kwad_rat](https://www.fiverr.com/kwad_rat) (Final Boss (Wily)), updated by GPT-6.3 Astra, an AI model by [OpenAI](https://openai.com), directed by the developer
  - Updated by GPT-6.3 Astra, an AI model by [OpenAI](https://openai.com), directed by the developer
- Wily Mech rupture, final blast, fist blast and ember trail (the blasts of the mech's defeat and of a destroyed fist)
  - Made by GPT-6.3 Astra, an AI model by [OpenAI](https://openai.com), directed by the developer
- Wily Mech glass cubes, shards and printer light
  - Made by GPT-6.3 Astra, an AI model by [OpenAI](https://openai.com), directed by the developer
- Wily Mech Dive Fist (the slanted rocket fist of phase 3, its flames and its aura)
  - Made by GPT-6.3 Astra, an AI model by [OpenAI](https://openai.com), directed by the developer
  - Inspired by the Wily Mech rocket fists: the shape and the colors
- Wily Mech Crash Waves (the red waves of a fist's crash in phase 3)
  - A red palette of Reactor Man's slam shockwave and its dissipation, made by Claude Fable 5.2, an AI model by
    [Anthropic](https://www.anthropic.com/claude), directed by the developer
  - Recolored by Claude Opus 5.6, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
- Wily Mech Burst Orbs (the lobbed orbs of phase 3, their bursts and pieces)
  - Made by Claude Opus 5.6, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
  - Inspired by the Wily Capsule Cannon Orbs: the colors; the skulls are taken from their frames
- Wily Mech Electric Orb and Pillar (the electric orbs of phase 3, their charge in the mouth, their pillars and sounds)
  - Made by GPT-6.3 Astra, an AI model by [OpenAI](https://openai.com), directed by the developer
  - Inspired by the Wily Mech mouth barrel: the slot and the place of the discharge
  - Inspired by the Wily Ship Mouth Glow: the timing of the charge and the recoil
- Wily Mech Palm Eye (the open hand of phase 3, its eye and the eye's orb)
  - Original hand, eye and orb by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
  - Eye updated by GPT-6.3 Astra, an AI model by [OpenAI](https://openai.com), directed by the developer
  - Inspired by the Wily Mech rocket fists: the nozzle, the cuff, the knuckles and the colors
- Maverick Robot (Intro Boss)
  - Original by [Ansimuz](https://ansimuz.itch.io/mega-bot)
  - Updated by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
- Inferno Dragon and its fireball
  - Original by [Ansimuz](https://ansimuz.itch.io/mega-bot)
  - Updated by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
- Inferno Dragon damage effects (snort smoke, death fire and debris)
  - Made by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
- Moon Head
  - Original by [oldlavygenes](https://www.deviantart.com/oldlavygenes474/art/MoonHead-Miniboss-Megaman-Maverick-1090151707)
  - Updated by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
- Reactor Monkey
  - Original by [Balloon Cart](https://balloon-cart.itch.io) ([Reactor Man](https://balloon-cart.itch.io/reactor-man-asset-pack))
  - Updated by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
  - Made by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer: the calm and enraged ball explosions
  - Made by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer, on the Floating Can sprite by Capcom: the crying tumble of a Floating Can that the ball knocks off the screen, and its hit flash
- Elec Devil
  - Original by [boberatu](https://www.deviantart.com/boberatu/art/Elec-Devil-276493565)
  - Updated by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
- Guts Tank - [Mister Mike](https://www.spriters-resource.com/nes/mm2/sheet/2317/)
- Penpen Maker - [Mister Mike](https://www.spriters-resource.com/nes/mm3/sheet/77911/) (currently not used)
- Mecha Santa (Santa, the sled, the reindeer, the nose shots and the presents)
  - Made by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
- Sphinx - [Mister Mike](https://www.spriters-resource.com/custom_edited/megamancustoms/sheet/108177/) (currently not used)

#### Dr. Wily

- Wily Mugshot - [Toni](https://www.spriters-resource.com/custom_edited/megamancustoms/sheet/161866/?source=genre)

#### Enemies

- [Samuel_X7](https://www.deviantart.com/samuelx4)
  - Astro Assaulter
  - Moon Flag
  - Moon Eye Stone
  - Starkner
  - Lumber Joe (original by MegaRed225)
  - Punk Fire Joe
  - Cactus
  - Lampeon Bandito
  - Scooper Pete
  - Mocking Bit & Mocking Byte
- [Nachtyama (Nakiyama)](https://youtube.com/@blueshot333)
  - Precious Cube
- [Balloon Cart](https://balloon-cart.itch.io)
  - Toxic Barrel Bot
  - UFOhNo Bot
  - Tank Bot
  - Rolling Green Bot
- [MegaRed225](https://www.deviantart.com/megared225/gallery):
  - [Random Enemies Set 1](https://www.deviantart.com/megared225/art/Random-Enemies-Set-1-517309440)
    - Toriko Plundge 
  - [Random Enemies Set 2](https://www.deviantart.com/megared225/art/Random-Enemies-Set-2-517311774)
    - Spike Copter
  - [Random Enemies Set 3](https://www.deviantart.com/megared225/art/Random-Enemies-Set-3-517312719)
    - Canno Honey
    - Beezee
  - [Random Enemies Set 4](https://www.deviantart.com/megared225/art/Random-Enemies-Set-4-517313170)
    - Mettaur Demon
    - Mettaur Angel
  - [Random Enemies Set 5](https://www.deviantart.com/megared225/art/Random-Enemies-Set-5-517418497)
    - Lumber Joe (updated by SamuelX4)
    - Big Fish Neo
    - Cannon Hopper
    - Telly Saucer
  - [Random Enemies Set 6](https://www.deviantart.com/megared225/art/Random-Enemies-Set-6-523218783)
    - Submarine Joe
  - [Random Enemies Set 7](https://www.deviantart.com/megared225/art/Random-Enemies-Set-7-539684729)
    - Iceskate Peng
    - Duo-Ball Cannon
    - Biker Kibbo
    - Diggy Duggy
  - [Random Enemies Set 8](https://www.deviantart.com/megared225/art/Random-Enemies-Set-8-543327890)
    - Cool Telly
    - Jetto
    - Steam Roller Man
  - [Random Enemies Set 9](https://www.deviantart.com/megared225/art/Random-Enemy-Sprites-Set-9-557171615):
    - Fire Dispensenator
    - Drill Tank XT
    - Builder Kibbo
  - [Random Enemies Set 10](https://www.deviantart.com/megared225/art/Random-Enemy-Sprites-Set-10-571128501)
    - Nutt Glider
- Mister Mike
  - [Sniper Joe Expanded](https://www.spriters-resource.com/custom_edited/megamancustoms/sheet/159822/)
- Met and Snow Met: helmet, stunned with stars, helmet landing, worried run, helmet pickup, crying, no helmet, jump and helmet pieces
  - Original by Capcom, sourced from https://www.spriters-resource.com/
  - Updated by Claude Opus 5.5, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
- Cannon Hopper mud frames (mud stand, skate, mud rings, skate wake)
  - Original: the Cannon Hopper sprite above, by [MegaRed225](https://www.deviantart.com/megared225/art/Random-Enemies-Set-5-517418497)
  - Updated by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
- Timber Woman bayou terrain (mud, mud splash, lily pad, sinking log)
  - Made by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
  - Inspired by the water of this game (`Water_v2`): the wave line
- Gator (all frames, eye glow, overhead marks, mud effects and bubbles)
  - Made by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
  - Inspired by the Cannon Hopper sprite above, by [MegaRed225](https://www.deviantart.com/megared225/art/Random-Enemies-Set-5-517418497): the eye
- Suction Roller
  - Original by Capcom, sourced from https://www.spriters-resource.com/
  - Updated by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
- Bulb Blaster (Wily Stage 1 skin)
  - Made by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
  - Inspired by the earlier Bulb Blaster sprite of this game (the frame layout and the wing flap)
- Wily Stage 1 skins of Uzi Joe and its shot, Duo-Ball Cannon, Spike Copter, Dragon Fly, Shield Attacker, Wanaan Launcher and its Wanaan, and Laser Beamer
  - Recolored by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
  - Original sprites by the artists credited above for each enemy
- Wily Stage 3 (lab) skins of Bat, Ice Fox and its Ice Bomb, Shield Attacker, Uzi Joe and its shot, Astro Assaulter and its Moon Flag and laser, Bunby Tank and its rocket, and Wanaan Launcher and its Wanaan
  - Recolored by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
  - Original sprites by the artists credited in this section for each enemy
  - Lab skins of the Inferno Oven, Rising Lava River and Floating Ember hazards redrawn by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer, on the original hazard sprites of this game
  - Lab skins of the Gravity Switcharoo and its Gravity Switch Aura redrawn by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer, on the original Gravity Switcharoo sprites of this game
- Sandstorm frames of Jetto (squint) and Cactus (squint); Jetto's bomb hatch (closed and open) and its bomb popping out of it
  - Updated by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
  - Original sprites: Jetto by MegaRed225 and Cactus by Samuel_X7, credited above; the pop-out frames reuse the pixels of this game's Death Bomb sprite
- Met and Snow Met: jump crouch and jump; Met blown away by the sandstorm (cry and tumble)
  - Original by Capcom, sourced from https://www.spriters-resource.com/
  - Updated by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
- Met and Snow Met: wall cling
  - Original by Capcom, sourced from https://www.spriters-resource.com/
  - Updated by GPT-6.3 Astra, an AI model by [OpenAI](https://openai.com), directed by the developer
- Santa Met (all frames, helmet and helmet pieces)
  - Original: the Snow Met sprites above, by Capcom, sourced from https://www.spriters-resource.com/
  - Updated by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
- Candy-cane Sniper Joe
  - Original by Mister Mike ([Sniper Joe Expanded](https://www.spriters-resource.com/custom_edited/megamancustoms/sheet/159822/))
  - Updated by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
- Toy Soldier, Jack-in-the-Box, Workshop Elf and Toy Plane, and their projectiles
  - Made by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
- All other enemy sprites made by Capcom and sourced from https://www.spriters-resource.com/

#### Hazards and Effects

- Lava River, Rising Lava River and default Floating Ember
  - Updated by GPT-6.3 Astra, an AI model by [OpenAI](https://openai.com), directed by the developer, on the original hazard sprites of this game
- Moon Man asteroids and their rock fragments
  - Updated by GPT-6.3 Astra, an AI model by [OpenAI](https://openai.com), directed by the developer, on the original asteroid sprites of this game
- Desert Man and Rodent Man block fragments
  - Made by GPT-6.3 Astra, an AI model by [OpenAI](https://openai.com), directed by the developer
  - Inspired by the earlier block piece sprites of this game
- Intro boss slam impact and shock waves
  - Made by GPT-6.3 Astra, an AI model by [OpenAI](https://openai.com), directed by the developer
  - Inspired by the original electric shock waves of this game
- Intro boss ceiling debris
  - Made by GPT-6.3 Astra, an AI model by [OpenAI](https://openai.com), directed by the developer
  - Inspired by [Ansimuz](https://ansimuz.itch.io/mega-bot): the intro stage arena
- Intro boss defeat fragments
  - Made by GPT-6.3 Astra, an AI model by [OpenAI](https://openai.com), directed by the developer
  - Inspired by [Ansimuz](https://ansimuz.itch.io/mega-bot) for the Maverick Robot's fists and head
  - Inspired by the varied mechanical debris of this game's Junkroid

#### Blocks / Platforms

- [Samuel_X7](https://www.deviantart.com/samuelx4):
  - Robot Master Entry Gate
  - Rocket Platform

#### Other

- [Kofi K](https://www.youtube.com/@kofi_k1st)
  - Gravity Switcharoo
- [PJCosta5](https://youtube.com/@pedrojaimecostapereira)
  - Moon Warp Portal

#### Tilesets

List of creators and the stages in which their artwork is used. Some stages contain more than one artist's works. 

- [Balloon Cart](https://balloon-cart.itch.io)
  - [Reactor Man](https://balloon-cart.itch.io/reactor-man-asset-pack)
    - Original by [Balloon Cart](https://balloon-cart.itch.io) ([Reactor Man](https://balloon-cart.itch.io/reactor-man-asset-pack))
    - Updated by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
  - [Glacier Man](https://balloon-cart.itch.io/glacier-man-asset-pack)
- [Ansimuz](https://ansimuz.itch.io)
  - [Intro Stage](https://ansimuz.itch.io/mega-bot) 
  - [Rodent Man](https://ansimuz.itch.io/mega-bot)
  - [Inferno Man](https://ansimuz.itch.io/mega-bot)
  - [Timber Woman](https://ansimuz.itch.io/mega-bot)
- [Super Icon Ltd](https://assetstore.unity.com/publishers/5990) 
  - [Mega 8-Bit Pixel Pack](https://assetstore.unity.com/packages/2d/environments/mega-8-bit-pixel-pack-60158)
  - Desert Man
    - Original by [Super Icon Ltd](https://assetstore.unity.com/publishers/5990) ([Mega 8-Bit Pixel Pack](https://assetstore.unity.com/packages/2d/environments/mega-8-bit-pixel-pack-60158))
    - Updated by Claude Fable 5.2 and Claude Opus 5.5, AI models by [Anthropic](https://www.anthropic.com/claude), directed by the developer
- [SamuelX4](https://www.deviantart.com/samuelx4)
  - Moon Man
    - Original by [SamuelX4](https://www.deviantart.com/samuelx4)
    - Updated by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
- [Gektorne](https://gektorne.itch.io/)
  - Wily Stage 2
    - Original by [Gektorne](https://gektorne.itch.io/) ([8bit Tileset for Action Platformer](https://gektorne.itch.io/8bit-tileset-for-action-platformer))
    - Updated by Claude Opus 5.5, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
  - Wily Stage 2 Background Fans
    - Made by Claude Opus 5.5, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
    - Inspired by [Gektorne](https://gektorne.itch.io/) ([8bit Tileset for Action Platformer](https://gektorne.itch.io/8bit-tileset-for-action-platformer)): the factory pipes and palette
- [Anokolisa](https://anokolisa.itch.io)
  - Timber Woman:
    - [Forest Tiles](https://anokolisa.itch.io/legacy-classic-vlii-swamp)
    - [Cave Tiles](https://anokolisa.itch.io/legacy-classic-vlii-cave)
- [Bongwater-bandit](https://www.deviantart.com/bongwater-bandit)
  - [MM6 Plant Man edit](https://www.deviantart.com/bongwater-bandit/art/MM6-Plant-Man-edit-875037908)
- Mister Mike
  - [Megaman 6 - Tomahawk Man](https://www.spriters-resource.com/nes/mm6/sheet/16402/)
  - [Megaman 3 - Wily Stage 1](https://www.spriters-resource.com/nes/mm3/sheet/16388/)
- AxeW1eld3r
  - [Megaman 9 - Endless Attack](https://www.spriters-resource.com/wii/mm9/sheet/166545/)
  - [Megaman 10 - Endless Attack](https://www.spriters-resource.com/wii/mm10/sheet/166546/)
- Rabbid4240
  - [Megaman 9 - Magma Man](https://www.spriters-resource.com/wii/mm9/sheet/197901/)
- Megaman Maker
  - [Crystal Cave Background](https://wiki.megamanmaker.com/index.php/File:SprBGCrystal5_0.png)
- Desert Man Backgrounds (`SunriseHills`, `DesertSunSky`, `SunsetHills`)
  - Made by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
  - Inspired by [Super Icon Ltd](https://assetstore.unity.com/publishers/5990) ([Mega 8-Bit Pixel Pack](https://assetstore.unity.com/packages/2d/environments/mega-8-bit-pixel-pack-60158)): the hills
  - Inspired by Capcom: the sunset
- Desert Man sandstorm (storm streaks, storm dust sheets, sand tornado, debris, tumbleweed, lee and drift decor, kickable sand piles, sand grain shades, rift sand, calm dust, sunbeams)
  - Made by Claude Fable 5.2 and Claude Opus 5.5, AI models by [Anthropic](https://www.anthropic.com/claude), directed by the developer
  - Inspired by [Super Icon Ltd](https://assetstore.unity.com/publishers/5990) ([Mega 8-Bit Pixel Pack](https://assetstore.unity.com/packages/2d/environments/mega-8-bit-pixel-pack-60158)): the Desert Man tileset that the decor is drawn for
- Desert Man animated windbreak screens and Jetto platform supports
  - Made by GPT-6.3 Astra, an AI model by [OpenAI](https://openai.com/), directed by the developer
  - Inspired by [Super Icon Ltd](https://assetstore.unity.com/publishers/5990) ([Mega 8-Bit Pixel Pack](https://assetstore.unity.com/packages/2d/environments/mega-8-bit-pixel-pack-60158)): the Desert Man tileset that the supports are drawn for
- Desert Man pump house and cistern tiles, storm arcade, delivery hall, pumps, pipes, sprinkler garden and flowers
  - Made by GPT-6.3 Astra, an AI model by [OpenAI](https://openai.com/), directed by the developer
  - Updated by GPT-6.3 Astra, an AI model by [OpenAI](https://openai.com/), directed by the developer
  - Updated by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
  - Inspired by [Super Icon Ltd](https://assetstore.unity.com/publishers/5990) ([Mega 8-Bit Pixel Pack](https://assetstore.unity.com/packages/2d/environments/mega-8-bit-pixel-pack-60158)) and the Desert Man tileset credited above
- Desert Man storm sky (`DesertSunSky` storm steps and calm haze, rift backdrops and their calm, hazy and dusty views)
  - Original: the Desert Man Backgrounds above (`DesertSunSky`)
  - Updated by Claude Fable 5.2 and Claude Opus 5.5, AI models by [Anthropic](https://www.anthropic.com/claude), directed by the developer
- Moon Man Backgrounds (`Space`, `MoonNebula`, `MoonSky`, `MoonComets`, `MoonRidge`)
  - Made by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
- Wily Stage 1 (tileset, backgrounds and the generator)
  - Made by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
  - Inspired by AxeW1eld3r ([Megaman 10 - Endless Attack](https://www.spriters-resource.com/wii/mm10/sheet/166546/)): the tile layout of the cliffside, the pit, the sand and the corridors
  - Inspired by [Balloon Cart](https://balloon-cart.itch.io) ([Reactor Man](https://balloon-cart.itch.io/reactor-man-asset-pack)): the corridor ceiling pipes and the coolant pipes
- Wily Stage 3 (tileset, backgrounds and the lab conveyor belt)
  - Made by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
- Reactor Man (backgrounds, toxic water and waterfall, laser tubes, steam vents and sparks, the `TubeBeamerV2` beamer, its beam and the beam impact)
  - Made by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
  - Inspired by [Balloon Cart](https://balloon-cart.itch.io) ([Reactor Man](https://balloon-cart.itch.io/reactor-man-asset-pack)): the pipes, tanks and louvers of the area backgrounds, and the white tubes that the beamer sits on
- Precious Woman (tileset, backgrounds, the moving `PreciousBlock`, the breakable `PinkBlock` and its debris, `LaserBeamer` and the laser beam)
  - Made by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
  - Made NES-conformant (pixel size and palette) by Claude Fable 5.2 and Claude Opus 5.5, AI models by [Anthropic](https://www.anthropic.com/claude), directed by the developer
  - Tileset refined by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
  - Inspired by [mrgranade](https://www.fiverr.com/mrgranade): the old stage tiles
  - Inspired by Capcom: the old stage tiles
- Precious Woman laser jewel explosion (where a laser beam hits a `PreciousBlock`)
  - Made by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
  - Inspired by [oldlavygenes](https://www.deviantart.com/oldlavygenes474): the old asteroid explosion
- Starkner moves and test map (the turn, telegraph, swell and flash frames, the glow ring, the black hole, the flare,
  shard, glitter, glint and beam, the meteor crater, the `StarknerTestTiles` tileset and the `StarfieldTest` background)
  - Made by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
  - Inspired by [Samuel_X7](https://www.deviantart.com/samuelx4): the Starkner sprite that the new frames build on
  - Inspired by [SamuelX4](https://www.deviantart.com/samuelx4): the rock of the Moon Man tileset, for the
    `StarknerTestTiles` rock
- Moon Man lunar facility (the `MoonFacilityTiles` tileset)
  - Made by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
  - Inspired by [SamuelX4](https://www.deviantart.com/samuelx4): the girders, the blue pillars and the palette of the
    Moon Man tileset
- Christmas Stage (the `christmas_outdoor`, `christmas_lodge` and `christmas_factory` tilesets and all backgrounds)
  - Made by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer

### Music

- [Famitard](https://www.youtube.com/@FamiTard)
  - Reactor Man Stage - [Original Composition 1 8-Bit](https://youtu.be/UwyhXokv8zw?si=arpFaqewqTtV1PXJ)
  - Rodent Man Stage - [Original Composition 2 8-Bit](https://youtu.be/x8RDDcdzs-4)
  - Moon Man Stage - [MMX5 Dark Necrobat 8-Bit](https://youtu.be/RosxPCxVOyk)
  - Precious Woman Stage - [MMX2 Crystal Snail 8-Bit](https://youtu.be/1qrbYy9qQdE)
  - Robot Master Fight - [MMX6 Boss Fight 8-Bit](https://youtu.be/IeySHEF5U_8)
  - Wily Stage 3 - [MMX6 Gate Laboratory 8-Bit](https://youtu.be/Zdtp6f57E_c?list=RDZdtp6f57E_c)
  - X6 Intro Stage - [MMX6 Intro Stage 8-Bit](https://youtu.be/EZrqRIRTA2I)
  - X6 D-1000 - [MMX6 D-1000 8-Bit](https://www.youtube.com/watch?v=KivGaSyTalc)
  - Gauntlet 1 - [MMX5 Volt Kraken 8-Bit](https://www.youtube.com/watch?v=xi7Odov_rek)
- [vinnyz29](https://soundcloud.com/mega-vinnyz279)
  - Main Menu
  - Intro Stage 
  - Intro Boss
  - Stage Select
  - Stage Intro
  - Stage Victory
  - Password Get
  - Weapon Get
  - Wily Stage Select
  - Inferno Man Stage
  - Glacier Man Stage
  - Credits
- [Cody O'Quinn](https://www.youtube.com/channel/UC3YB69gazd6mzXMGpPHdyTQ)
  - Desert Man Stage - [8-Bit Music - "Battle Man"](https://youtu.be/zA1SwzvHsZw)
- [ryanavx](https://ryanavx.itch.io/)
  - Timber Woman Stage - [Mega Quest 2 - Level 1 Music](https://ryanavx.itch.io/mega-quest-2-music-pack)
- [Wyatt](https://www.youtube.com/@WyattCroucher)
  - Wily Stage 1 - [Mega Man X - Sigma Stage 1 (8-bit)](https://www.youtube.com/watch?v=mpHnNDPZNKk)
- [JXChip](https://www.youtube.com/@JXChip)
  - Elec Devil - [Rockman X5 - Shadow Devil [Famitracker, VRC6]](https://www.youtube.com/watch?v=uVEBE9i7n7M)
- [François Gérin-Lajoie](https://oragus.itch.io/)
  - Wily Stage 2 - [8-bit Robotics - Cybernetic Factory](https://oragus.itch.io/8-bit-robotics)
- [MetallicWarrior]
  - Final Boss Fight - [Our Blood Boils (VRC6)](https://youtu.be/n0oa6aMa-dA)
- Christmas Stage and Mecha Santa fight: own arrangements, made by a script by Claude Opus 5.6, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
  - Christmas Stage - "Jingle Bells" (James Lord Pierpont, 1857) and "Deck the Halls" (traditional)
  - Mecha Santa fight - "Carol of the Bells" (Mykola Leontovych, 1916)
- Capcom
  - Logo Intro - [MM6 Capcom Logo](https://downloads.khinsider.com/game-soundtracks/album/megaman-6-original-soundtrack/01%2520Capcom%2520Logo.mp3)

### Sounds

- Megaman 5 sounds: https://www.sounds-resource.com/nes/megaman5/sound/3618/
- Megaman 6 sounds: https://www.sounds-resource.com/nes/megaman6/sound/3619/
- Sandstorm sounds (`storm_gust_loop`, `storm_telegraph`, `storm_gust_hit`)
  - Made by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
- Wily laser ground scrape (`lazor_scrape_loop`)
  - Made by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
- Wily roar, phase 1 second health bar (`wily_roar`)
  - Made by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
- Wily capsule sounds, phases 2 and 3 (`capsule_*`: tells, claw and body attacks, walk, hop, roar, collapse, recovery
  and the cannon orbs' charge-up and flight loop), except the ones below
  - Made by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
- Wily capsule slingshot sounds (`capsule_slingshot_strain`, `capsule_slingshot_snap`)
  - Made by Claude Opus 5.6, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
- Wily final boss phase 3 sounds (`wily_fist_*`, `wily_eye_*`, `wily_cube_*`, `wily_mouth_*`, `wily_lob_*`,
  `wily_big_lob_*`, `wily_barrel_*`, `wily_jaw_*`, `wily_head_*`, `wily_mech_*`, `wily_platform_smash`,
  `wily_ground_smash`) and the cannon orbs' launch, strike and explosion (`capsule_orb_launch`, `capsule_orb_strike`,
  `capsule_orb_explosion`), except the fist wall hit and the two glass shatters below
  - Made by Claude Opus 5.6, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
- Wily Mech glass shatters (`wily_cube_crash`, `wily_cube_break`)
  - Made by GPT-6.3 Astra, an AI model by [OpenAI](https://openai.com), directed by the developer
- Wily Mech fist wall hit (`wily_fist_wall_hit`)
  - Made by GPT-6.3 Astra, an AI model by [OpenAI](https://openai.com), directed by the developer
  - Inspired by the original wall hit by Claude Opus 5.6
- Starkner sounds (`starkner_blackhole_loop`, `starkner_supernova_charge`, `starkner_supernova_shot`,
  `starkner_meteor_fall`, `starkner_meteor_crash`, `starkner_dash`, `starkner_bounce`, `starkner_twinkle_vanish`,
  `starkner_twinkle_appear`)
  - Made by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
- Megaman 9 sounds: https://www.sounds-resource.com/xbox_360/megaman9/sound/33185/
- Megaman 10 sounds: https://www.sounds-resource.com/xbox_360/megaman10/sound/33186/
- `laser_loop.ogg` and `pink_block_explode.ogg`: synthesized NES-style by Claude Opus 5.5, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
- `reactor_monkey_roar.ogg`: synthesized NES-style by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
- `tube_beam_fire.ogg`: synthesized NES-style by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
- `floating_can_knock_off.ogg`: synthesized NES-style by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
- `mud_splash.ogg`: synthesized NES-style by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
- `gator_chomp.ogg`, `gator_chomp_mud.ogg`, `gator_hop.ogg` and `gator_leap_mud.ogg`: synthesized NES-style by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
- `jingle.ogg`, `ho_ho_ho.ogg` and `jack_box.ogg`: synthesized NES-style by Claude Opus 5.6, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer

Sounds belong to Capcom (Megaman-ripped sound effects) and Nintendo (Mario-ripped sound effects)

#### Proof of Permissions for Fan Community Assets

For some of the fan artwork used in this game, the artist did not state in the work's description or elsewhere that the work was
free to use. For these works, I reached out to the artist personally to ask if I could use their work. Below are screenshots
as proof of permission. No proof is required for works where the description states that the asset is free to use.

Works by boberatu:

<img src="./img/permissions/boberatu.png" width="300">

Works by rcrdcat:

<img src="./img/permissions/rcrdcat.png" width="300">

Works by Famitard:

<img src="./img/permissions/famitard.png" width="300">

Works by Metallic Warrior:

<img src="./img/permissions/metallic_warrior.png" width="300">

Works by Wyatt:

<img src="./img/permissions/Wyatt.png" width="300">

---

## GDX Liftoff

This project was first generated with the GDX Liftoff template.

### Modules

- `engine`: The "Maverick Engine", a custom ECS engine for Mega Man-like games.
- `core`: All game logic: the host game, screens, levels, entities and assets. Depends on `engine`.
- `lwjgl3`: The desktop launcher (LWJGL3 window, launch flags). Depends on `core`.

### Gradle

This project uses [Gradle](https://gradle.org/) to manage dependencies.
The Gradle wrapper was included, so you can run Gradle tasks using `gradlew.bat` or `./gradlew` commands.
Useful Gradle tasks and flags:

- `--continue`: when using this flag, errors will not stop the tasks from running.
- `--daemon`: thanks to this flag, Gradle daemon will be used to run chosen tasks.
- `--offline`: when using this flag, cached dependency archives will be used.
- `--refresh-dependencies`: this flag forces validation of all dependencies. Useful for snapshot versions.
- `build`: builds sources and archives of every project.
- `cleanEclipse`: removes Eclipse project data.
- `cleanIdea`: removes IntelliJ project data.
- `clean`: removes `build` folders, which store compiled classes and built archives.
- `eclipse`: generates Eclipse project data.
- `idea`: generates IntelliJ project data.
- `lwjgl3:jar`: builds the runnable jar, which can be found at `lwjgl3/build/libs`.
- `lwjgl3:run`: starts the game.
- `test`: runs the unit tests of every module (`engine:test`, `core:test`).
- `core:smokeTest`: builds every entity class headless and checks its sprite regions.

Note that most tasks that are not specific to a single project can be run with `name:` prefix, where the `name` should 
be replaced with the ID of a specific project. For example, `core:clean` removes `build` folder only from the `core` 
project.
