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
Sections: Item Caps, Bans, Cooldowns, Combat Rules, Enchant & Damage Caps, SMP Utilities, Presets, and a **Current Rules Overview**.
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

### 📈 Enchant & Damage Caps
- **Enchantment level limiter** – set a max level for any enchantment (e.g. Protection 3, Sharpness 4, Breach 2, Density 3). Set it to `0` to ban an enchantment like Thorns. Over-capped items are lowered when they are equipped, held, made (anvil, enchanting table, smithing) or used to attack.
- **Mace damage cap** – a hard limit on how much damage one mace hit can do. Nerf the mace without banning it.
- **Explosion damage cap** – a hard limit on End Crystal, Respawn Anchor and TNT Minecart damage to players.

### 🛠️ SMP Utilities
- **Check mode** – `STRICT` (checks caps on pickup, clicks, crafting and swaps) or `ON_HIT` (extra items only drop when you get hit by a player).
- **Invisible kills** – if the killer was invisible, their name is hidden in the death message.
- **Instant villager restock** – villagers restock on open, with no price increases.
- **Explosion-proof items** – dropped loot can't be destroyed by crystals or TNT.
- **Global craft limits** – a server-wide limit on how many of an item can ever be crafted (e.g. only 1 Mace). Counts are saved in `data.yml`.

### ⚡ 9 SMP Presets
Left-click a preset to **preview its kit**. Shift + left-click to apply it straight away.

| Preset | Key | Highlights |
|---|---|---|
| **Lifesteal SMP** | `lifesteal` | Cap 2 Totems, 16 Pearls, 16 Wind Charges, 8 Cobwebs; Mace cap 14; Elytra locked in combat; Invisible kills; Explosion-proof items |
| **DonutSMP Style** | `donutsmp` | Cap 4 Totems, 16 Pearls; Crystals & Anchors with explosion cap 12; Villager restock; Explosion-proof items |
| **Unstable SMP Style** | `unstable` | Mace cap 18; Crystals, Anchors, Cobwebs, Wind Charges allowed; Invisible kills |
| **Bliss / Infuse SMP** | `bliss-infuse` | Cap 1 Totem, 16 Pearls; Ban Crystals, Anchors, Mace; Elytra locked in combat |
| **Competitive / Netherite Pot** | `netherite-pot` | Thorns banned; Cap 2 Totems, 16 Pearls; Ban Crystals, Anchors, Mace; Elytra locked |
| **Mace / Trial SMP** | `mace-smp` | Breach 2, Density 3; Mace cap 16; 10s smash cooldown; Cap 32 Wind Charges, 16 Pearls, 2 Totems |
| **Crystal PvP / Anarchy** | `cpvp` | Crystals, Obsidian, Anchors, Glowstone allowed; Cap 6 Totems, 16 Pearls; Explosion-proof items |
| **Early-Game / Diamond SMP** | `diamond-smp` | Ban Netherite, Crystals, Anchors, Mace; Protection 3, Sharpness 4; Cap 1 Totem |
| **Vanilla+ Chill SMP** | `vanilla-plus` | No bans or caps; Villager restock; Explosion-proof items |

Plus **Reset to Vanilla** (`vanilla`), and your own presets: set up the rules, then `/mg preset save <name>`.

When the preset changes, every player gets a message with a clickable **/mg kit** link (can be turned off).

### 👀 Visual Kit Preview
A read-only 54-slot screen that shows a preset at a glance:
- **Row 1:** preset info, the best allowed armor (with max enchantments) and the offhand item
- **Row 2:** the active rules (combat lock, damage caps, invisible kills, and more)
- **Row 3:** the PvP hotbar, with stack sizes matching the item caps (e.g. "Max Allowed: 2 | Cooldown: 15s")
- **Row 4:** extra potions and utilities
- **Row 5:** everything that is **banned** in red
- **Row 6:** Back, **Apply This Preset** (admins) and Close

Players can open the live server rules any time with **`/mg kit`** (or `/mg rules`).

---

## Commands

| Command | What it does | Permission |
|---|---|---|
| `/metaguard` or `/mg` | Opens the admin menu (players without admin see the kit preview) | `metaguard.admin` |
| `/mg kit` or `/mg rules` | Shows the allowed gear and rules | `metaguard.kit` |
| `/mg preset <name>` | Applies a preset and announces it | `metaguard.admin` |
| `/mg preset save <name>` | Saves the current rules as a custom preset | `metaguard.admin` |
| `/mg preset delete <name>` | Deletes a custom preset | `metaguard.admin` |
| `/mg preset list` | Lists every preset | `metaguard.admin` |
| `/mg status` | Shows every active rule in chat | `metaguard.admin` |
| `/mg reload` | Reloads `config.yml`, `messages.yml`, `presets.yml` and `data.yml` | `metaguard.admin` |
| `/mg help` | Shows the command list | everyone |

All commands have tab completion. `/mg preset` also works from the console.

---

## Permissions

| Permission | What it does | Default |
|---|---|---|
| `metaguard.admin` | Use the admin menu and every admin command | OP |
| `metaguard.kit` | Use `/mg kit` and `/mg rules` | Everyone |
| `metaguard.bypass` | Bypass **all** MetaGuard rules | Nobody |
| `metaguard.bypass.caps` | Bypass item caps and global craft limits | Nobody |
| `metaguard.bypass.bans` | Bypass item & mechanic bans | Nobody |
| `metaguard.bypass.cooldowns` | Bypass item cooldowns | Nobody |
| `metaguard.bypass.combat` | Never get combat tagged | Nobody |
| `metaguard.bypass.enchants` | Keep enchantments above the caps | Nobody |
| `metaguard.bypass.damage` | Ignore the mace and explosion damage caps | Nobody |

> Bypass is **off for OPs by default**, so you can test your own rules.
> Give it with a permissions plugin (like LuckPerms) if you want it.

---

## Configuration

- `config.yml` – every setting, with comments. The menu writes to this file.
- `messages.yml` – every message, in [MiniMessage](https://docs.advntr.dev/minimessage/format.html) format.
- `presets.yml` – your custom presets (made with `/mg preset save <name>`).
- `data.yml` – server-wide craft counts for global craft limits.

Useful options that are only in `config.yml`:
- `disabled-worlds` – MetaGuard does nothing in these worlds.
- `ignore-creative-and-spectator` – players in Creative or Spectator ignore all rules (default: on).
- `item-caps.periodic-check-seconds` – how often inventories are re-checked (default: 10).

Run `/mg reload` after editing a file by hand.

---

## Installing

1. Put `MetaGuard-1.1.0.jar` in your server's `plugins` folder.
2. Restart the server.
3. Type `/mg` in game.

## Building from source

You need **JDK 21 or newer**.

```
gradlew build
```

On Windows, use `gradlew.bat build`.
The JAR appears in `build/libs/MetaGuard-1.1.0.jar`.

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
