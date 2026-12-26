# Black hole library

This package takes a player who reached the core of a black hole out of the stage, lets the player fall through Moon
Man's library, and drops the player back in out of a tear in space. The fall costs no life and does not reset the
level: the enemies, the gates' locks and the items stay as they were. The one exception is a gauntlet wave, which
starts again when the checkpoint is in another room. The work is ticket #564 (item `205`).

## The flow

```mermaid
sequenceDiagram
    participant H as Starkner (black hole)
    participant S as MegaLevelScreen
    participant F as BlackHoleFall
    H->>S: PLAYER_IN_BLACK_HOLE (slot, ON_TAKEN)
    S->>F: take(player)
    alt taken
        S->>H: ON_TAKEN: the hole fades out
        F->>F: AWAY, at the next update SHAFT for a lone player, then RETURNED, then ARRIVING
    else refused
        Note over H: the hole asks again while the player stays in the core
    end
```

`take` refuses during a fight, the level end, the respawn, a room transition, a gate and a camera turn, while the edge
of the view holds a player, for a frozen player, and in PvP. The core then only hurts.

## The two forms of the fall

| Form | When | The world | The return |
|---|---|---|---|
| Shaft | No other human player is in the stage | Frozen: the screen updates no entity and draws `BlackHoleShaftView` in its place | At the current checkpoint |
| Away | Another human player is in the stage (co-op) | Runs on for the partner; the player is hidden and held | Next to the partner, as `SlotRespawn` places a player |

Both take `FALL_TIME`. When the partner of an away player dies or falls too, the shaft starts for all.

`take` only puts the player in the away phase; `update` starts the shaft. It first waits for the end of a camera turn, a
room transition or a gate: the return to the checkpoint would cut them off, and the locks that their end releases would
stay. `take` runs inside the event delivery, so a turn or a gate of the same frame can start right after it.

## Parts

| Type | Job |
|---|---|
| `BlackHoleFall` | The phases of each player, the locks, the place of the tear |
| `BlackHoleShaftView` | Draws the shaft from the time of the fall. It changes no player |
| `BlackHoleTear` (`entities/decorations/`) | The tear that the player drops out of |

## Rules

- The return sends no `LEVEL_RESET`. A part of the level that must follow the player to another room listens to
  `PLAYER_RETURNED_TO_CHECKPOINT`, as `Gate` does: a passed gate opens again, also when it still closes, or
  the player could not go back through it.
- A return to another room sends `SET_TO_ROOM_NO_TRANS`. `GauntletMaster` then ends its wave, as when the player walks
  out; a checkpoint in the gauntlet's own room keeps the wave.
- The hole that took a player closes, so it does not take the same player again at the return.
- At the end of the shaft the players return to the checkpoint first, and the tear opens later. In between
  (`RETURNED`) the world runs, `BlackHoleShaftView` still covers it, and the players stay held. A block that left the
  view during the play before the fall is gone, and it spawns only when the view is back at the checkpoint, so a search
  for free space in the frame of the return would miss it. The wait ends with the first world step after the
  spawners saw the view at the checkpoint, in most cases 2 frames after the return. Do not replace it by a time.
- A map needs no property for this. Each Starkner black hole can take a player.
