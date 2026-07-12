# LootDrops

A Paper plugin that randomly spawns loot crates around your world(s) at randomized
time intervals, with a full in-game GUI **and** command-based configuration.

## Features

- Crates spawn automatically at a random interval (min/max seconds, re-rolled every cycle)
- Multiple **crate types** (e.g. Common / Rare / Legendary), each with its own:
  - spawn weight (chance relative to other types)
  - loot table (weighted random items, amount ranges, custom names/lore)
  - optional required "key" item to open
- Crates are placed as a real block (chest by default, configurable) at a random,
  safe surface location within a configurable radius of world spawn, in any of your configured worlds
- Ambient particle effect above active crates
- Crates auto-expire after N minutes if nobody opens them (optional)
- Right-click to open: rolls loot, gives it to the player (drops on the ground if
  the inventory is full), plays a sound/particle effect, optional server-wide broadcast
- Crate blocks can't be mined/broken — they can only be removed by opening them
- Active crates and settings persist across restarts (`data.yml` / `config.yml`)
- Full in-game GUI: `/lootdrops gui`
  - Main Menu → Crate Types, Active Crates, Settings, Force Drop, Reload
  - Create/delete crate types, edit name/icon/weight/item count/key requirement
  - Edit loot tables: add/remove items, adjust amount ranges & weights, custom names
  - Edit all global settings (interval, radius, active cap, lifetime, block, particles, broadcasts, worlds)
  - Number fields: left-click `+`, right-click `-`, shift for bigger steps, drop-key (Q) for exact chat input
- Equivalent commands for everything, for console/automation use

## Building

Requires Java 17+ and Maven, with access to the PaperMC repository
(`https://repo.papermc.io/repository/maven-public/`).

```bash
mvn clean package
```

The compiled plugin will be at `target/LootDrops-1.0.0.jar`.

> This sandbox has no internet access to Maven Central / PaperMC, so the jar could not
> be compiled here — build it locally or in your own CI. The source was written and
> hand-checked against the Paper 1.20.4 API, but do a `mvn clean package` and a quick
> smoke test on your server before relying on it in production.

## Installation

1. Build the jar (above), or open the project in your IDE of choice.
2. Drop `LootDrops-1.0.0.jar` into your server's `plugins/` folder.
3. Start/restart the server. `plugins/LootDrops/config.yml` will be generated with
   three example crate types (`common`, `rare`, `legendary`).
4. Edit `config.yml` directly, or run `/lootdrops gui` in-game.

## Permissions

| Permission          | Default | Description                                  |
|----------------------|---------|-----------------------------------------------|
| `lootdrops.admin`    | op      | Access to the GUI and all admin subcommands   |
| `lootdrops.open`     | true    | Allows right-clicking a crate open            |
| `lootdrops.notify`   | op      | (reserved for future use)                     |

## Commands

All aliases: `/lootdrops`, `/ld`, `/crates`, `/lootcrate`

| Command | Description |
|---|---|
| `/lootdrops gui` | Opens the main configuration GUI |
| `/lootdrops reload` | Reloads `config.yml` |
| `/lootdrops spawn <crateId> [world] [x] [y] [z]` | Force-spawns a crate (defaults to your location) |
| `/lootdrops give <crateId> <player>` | Spawns a crate at a player's location |
| `/lootdrops list` | Lists all currently active crates |
| `/lootdrops remove <index>` | Removes an active crate by its list index |
| `/lootdrops removeall` | Removes every active crate |
| `/lootdrops create <id>` | Creates a new, empty crate type |
| `/lootdrops delete <id>` | Deletes a crate type |
| `/lootdrops additem <crateId> <material> [min] [max] [weight]` | Adds a loot entry |
| `/lootdrops setinterval <min> <max>` | Sets the spawn interval, in seconds |
| `/lootdrops setperdrop <min> <max>` | Sets how many crates spawn per cycle |

## Configuration reference (`config.yml`)

```yaml
settings:
  worlds: [world]                 # worlds crates may spawn in
  min-interval-seconds: 300       # randomized between these two each cycle
  max-interval-seconds: 1200
  min-crates-per-drop: 1          # how many crates spawn per cycle
  max-crates-per-drop: 2
  max-active-crates: 15           # safety cap
  crate-lifetime-minutes: 30      # 0 = never expire
  spawn-radius: 750               # blocks, centered on each world's spawn point
  crate-block: CHEST              # block used to represent a crate
  particle-enabled: true
  particle-effect: TOTEM
  open-sound: ENTITY_PLAYER_LEVELUP
  broadcast-spawn: true
  broadcast-open: true

crates:
  <id>:
    display-name: "&7Common Crate"
    icon: CHEST
    weight: 60                    # chance relative to other crate types
    key-required: false
    key-material: TRIPWIRE_HOOK
    min-items: 2
    max-items: 4
    loot:
      - material: IRON_INGOT
        min-amount: 1
        max-amount: 4
        weight: 30
        # display-name: "&fLucky Ingot"   (optional)
        # lore: ["&7A shiny find"]         (optional)
```

## Project layout

```
LootDrops/
├── pom.xml
├── README.md
└── src/main/
    ├── java/com/lootdrops/
    │   ├── LootDropsPlugin.java
    │   ├── config/ConfigManager.java
    │   ├── crate/ (CrateType, LootItem, ActiveCrate, CrateManager)
    │   ├── listener/ (CrateInteractListener, ChatInputListener)
    │   ├── command/LootDropsCommand.java
    │   ├── gui/ (GUIManager, GUIHolders)
    │   └── util/ (ItemBuilder, InputManager)
    └── resources/
        ├── plugin.yml
        └── config.yml
```
