# MetaGuard

**A lightweight, GUI-driven SMP Item & PvP Meta Limiter.**

Cap totems. Ban crystals. Put pearls on cooldown. Stop elytra escapes in combat.
Do it all from one clean in-game menu. No config editing needed.

---

## Supported versions

| | |
|---|---|
| **Minecraft** | `1.21.4 – 26.3+` |
| **Loaders** | `Paper` · `Purpur` · `Folia` |
| **Java** | 21 (1.21.x) or 25 (26.x) – one JAR runs on both |
| **Dependencies** | None |

MetaGuard uses only the pure Paper API. No NMS. No CraftBukkit. No legacy chat colours.
That is why the same JAR works on 1.21.4 and on 26.x.

---

## Features

### 🎛️ In-game admin menu
Type `/mg` to open it. Every change saves to `config.yml` straight away.
Menus are protected, so items can't be taken out or duplicated.

### 🧱 Item Caps
Set the most of an item a player can carry.
Defaults in the list: Totems of Undying, Enchanted Golden Apples, Golden Apples, Ender Pearls, Wind Charges and Cobwebs.
Add any other item with one click.

| Click | Action |
|---|---|
| Left-click | +1 |
| Right-click | -1 |
| Shift-click | +5 / -5 |
| Middle-click or Q | Toggle unlimited |
| Ctrl + Q | Remove from the list |

Caps are checked on item pickup, inventory clicks and drags, crafting, and hand swaps.
Items hidden in **bundles** and **shulker boxes** are counted too.
Extra items go back into the open chest. If there is no chest, they drop at the player's feet (or get deleted – your choice).

### ⛔ Item & Mechanic Bans
One-click toggles:
- **Mace** – can't be crafted or used
- **End Crystals** – can't be placed, and crystal explosions don't hurt players (dragon respawn still works)
- **Respawn Anchors** – can't be charged or exploded in the Overworld or The End
- **Netherite Armor & Tools** – can't be upgraded, worn or used
- **Tipped Arrows** – can't be crafted or shot
- **TNT Minecarts** – can't be crafted or placed
- **Custom Banned Items** – pick up any item and click a slot to ban it

### ⏱️ Item Cooldowns
Set a cooldown (in seconds) for:
Ender Pearls · Wind Charges · Chorus Fruit · Totems · Mace Smash · Riptide Trident

Uses the vanilla cooldown overlay, plus an optional action bar countdown.
A totem on cooldown will **not** save the player.

### ⚔️ Combat Rules
Built-in combat tagger with an action bar or boss bar timer.
Optional rules while tagged:
- No elytra gliding
- No firework boosting
- No riptide

### ⚡ One-Click SMP Presets
Each preset asks you to confirm first.

| Preset | What it does |
|---|---|
| **Balanced SMP** | Cap 2 Totems, 16 Pearls, no Elytra in combat |
| **No-Crystal / Mace Cap** | Ban End Crystals & Anchor PvP, 10s Mace cooldown, cap 1 Totem |
| **Lifesteal Meta** | Cap 2 Totems, 8 Cobwebs, 16 Wind Charges, 15s combat Elytra lock |
| **Reset to Vanilla** | Clears every restriction |

---

## Commands

| Command | What it does |
|---|---|
| `/metaguard` or `/mg` | Opens the admin menu |
| `/mg reload` | Reloads `config.yml` and `messages.yml` |
| `/mg preset <name>` | Applies a preset (`balanced`, `no-crystal`, `lifesteal`, `vanilla`). Works from console. |
| `/mg status` | Shows all active limits and bans in chat |
| `/mg help` | Shows the command list |

All commands have tab completion.

---

## Permissions

| Permission | What it does | Default |
|---|---|---|
| `metaguard.admin` | Use `/metaguard` and every sub-command | OP |
| `metaguard.bypass` | Bypass **all** limits, bans, cooldowns and combat rules | Nobody |
| `metaguard.bypass.caps` | Bypass item caps | Nobody |
| `metaguard.bypass.bans` | Bypass item & mechanic bans | Nobody |
| `metaguard.bypass.cooldowns` | Bypass item cooldowns | Nobody |
| `metaguard.bypass.combat` | Never get combat tagged | Nobody |

> Bypass is **off for OPs by default**, so you can test your own rules.
> Give it with a permissions plugin (like LuckPerms) if you want it.

---

## Configuration

- `config.yml` – every setting, with comments. The menu writes to this file.
- `messages.yml` – every message, in [MiniMessage](https://docs.advntr.dev/minimessage/format.html) format.

Useful options that are only in `config.yml`:
- `disabled-worlds` – MetaGuard does nothing in these worlds.
- `ignore-creative-and-spectator` – players in Creative or Spectator ignore all rules (default: on).
- `item-caps.periodic-check-seconds` – how often inventories are re-checked (default: 10).

Run `/mg reload` after editing a file by hand.

---

## Installing

1. Put `MetaGuard-1.0.0.jar` in your server's `plugins` folder.
2. Restart the server.
3. Type `/mg` in game.

## Building from source

You need **JDK 21 or newer**.

```
gradlew build
```

On Windows, use `gradlew.bat build`.
The JAR appears in `build/libs/MetaGuard-1.0.0.jar`.

### Quick test (Windows)

Double-click `run-test.bat`. It will:
1. Build the plugin.
2. Download a Paper 1.21.11 test server into `test-server/`.
3. Start it, run every `/mg` command from the console, then stop it.

The results are saved in `test-run-log.txt`.
To join the test server yourself, double-click `start-server.bat` and connect to `localhost`.

Tested on Paper 1.21.4 (build 232) and Paper 1.21.11 (build 132) with Java 25: no errors from MetaGuard.

---

## Folia

MetaGuard is fully Folia-safe.
It never uses the old Bukkit scheduler. All tasks run on the player's own region thread
(`EntityScheduler`) or the global region thread (`GlobalRegionScheduler`).
