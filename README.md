<p align="center">
  <img src=".github/icon.png" alt="RexNpcs logo" width="128">
</p>

# RexNpcs

Player-like NPCs for Paper, Purpur, and Folia. Each NPC wears any skin, can turn its head towards nearby players, shows a name and hologram lines above it, and runs commands, messages, sounds, or a server switch when clicked.

<p>
  <img src="https://img.shields.io/badge/Minecraft-1.21.9%2B-62B47A?style=for-the-badge" alt="Minecraft 1.21.9+">
  <img src="https://img.shields.io/badge/Java-21-blue?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java 21">
</p>

## Features

- NPCs are vanilla mannequin entities, so there is no packet library, no fake player in the tab list, and nothing breaks on Folia
- Skins from a player name (follows their current skin), a locked copy of a player's skin, a `textures.minecraft.net` URL (classic or slim), or a raw texture value and signature
- Looks at the nearest player in range, then turns back to its saved direction
- Name and description lines with MiniMessage, plus any number of hologram lines above them
- Left, right, or any-click actions: player command, console command, message, action bar, sound, and proxy server switch
- `{player}`, `{uuid}`, `{world}`, and `{npc}` placeholders, plus PlaceholderAPI when it is installed
- Per-NPC permission, per-player cooldown, equipment in all six slots, poses (standing, sneaking, swimming, sleeping, and more), and glowing
- Everything is saved in `plugins/RexNpcs/npcs.yml`. NPC entities are never saved into the world, they are spawned from that file when their chunk loads

## Requirements

- Java 21
- Paper, Purpur, or Folia 1.21.9+ (mannequins were added in 1.21.9)
- PlaceholderAPI, optional
- BungeeCord or Velocity, only for `[server]` actions

## Install

1. Put the jar in `plugins/`
2. Restart
3. Stand where the NPC should be and run `/npc create shop`
4. Add actions, for example `/npc action shop add right console eco give {player} 100`

## Commands

All commands need `rexnpcs.admin` (op by default). `/npc reload` also works with `rexnpcs.reload`.

| Command | What it does |
|---|---|
| `/npc create <id> [skin]` | New NPC at your position. The skin defaults to yours |
| `/npc remove <id>` | Delete an NPC |
| `/npc list` | All NPCs and where they are |
| `/npc info <id>` | Settings of one NPC |
| `/npc tp <id>` | Teleport to an NPC |
| `/npc movehere <id>` | Move an NPC to you, facing your direction |
| `/npc name <id> <text\|none>` | Name above the head |
| `/npc description <id> <text\|none>` | Small line under the name |
| `/npc skin <id> <player> [lock]` | Skin of a player. `lock` keeps today's skin |
| `/npc skin <id> url <url> [slim]` | Skin from a `textures.minecraft.net` URL |
| `/npc skin <id> texture <value> [signature]` | Raw texture value |
| `/npc skin <id> none` | Default mannequin look |
| `/npc look <id> <on\|off>` | Look at nearby players |
| `/npc glow <id> <on\|off>` | Glowing outline |
| `/npc pose <id> <pose>` | Standing, sneaking, swimming, sleeping, and others |
| `/npc equip <id> <slot> [clear]` | Put the item in your hand on the NPC |
| `/npc hologram <id> add\|set\|remove\|clear` | Hologram lines above the name |
| `/npc action <id> add <left\|right\|any> <type> <value>` | Add a click action |
| `/npc action <id> list\|remove <n>\|clear` | Manage actions |
| `/npc permission <id> <node\|none>` | Players need this node to use the NPC |
| `/npc cooldown <id> <seconds>` | Per-player cooldown between uses |
| `/npc reload` | Reload config and NPCs |

Aliases: `/rexnpcs`, `/rnpc`

Action types:

| Type | Value |
|---|---|
| `player` | Command run by the player, without `/` |
| `console` | Command run by the console |
| `message` | MiniMessage chat line |
| `actionbar` | MiniMessage action bar |
| `sound` | `<sound> [volume] [pitch]`, for example `entity.experience_orb.pickup 1 1.4` |
| `server` | Server name on your proxy |

Any skin image can become a `textures.minecraft.net` URL by uploading it to a skin site such as MineSkin.

## License

Licensed under the [GNU Affero General Public License v3.0](LICENSE).
