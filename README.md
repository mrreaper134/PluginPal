# CustomBossPlugin

A fully in-game-configurable custom boss system for Spigot/Paper 1.20.x servers.
Everything can be set up through a GUI (or commands) — no editing YAML by hand required.

## Features

- **Any mob as a boss** — pick from every spawnable living entity type via a paginated GUI mob picker.
- **Custom stats** — set max health and a fixed melee/ranged damage value (applies to both melee attacks and projectiles fired by ranged mobs like Skeletons/Blazes).
- **Potion effects** — toggle common effects on/off and cycle their level directly in the GUI.
- **Equipment** — drag & drop helmet/chestplate/leggings/boots/main-hand/off-hand items straight into equipment slots; the boss wears exactly what you give it and won't drop vanilla equipment on death.
- **Custom name** — full `&`-color-code support.
- **Loot table** — place any items into a 45-slot loot GUI, right-click an item to set its individual drop chance (0-100%). Vanilla drops are suppressed in favor of this table.
- **Economy rewards (Vault)** — set a total money pool per boss; when it dies, the pool is automatically split between every player who damaged it, proportional to the % of total damage they dealt. Requires Vault + any economy plugin (EssentialsX, etc).
- **Scheduled spawning** — set a spawn point (teleport there and click "Set Spawn Location") and an interval in seconds; the boss will auto-spawn on that timer if it isn't already alive. Auto-spawn can be toggled independently.
- **Fully configurable via GUI or commands** — `/customboss gui` opens the manager, or drive everything from console/commands for automation.

## Requirements

- Java 17+
- Spigot or Paper **1.20.4** (or compatible) server
- *(optional)* [Vault](https://www.spigotmc.org/resources/vault.34315/) + an economy plugin, for money rewards

## Building

This is a standard Maven project.

```bash
mvn clean package
```

The compiled plugin jar will be at `target/CustomBossPlugin.jar`. Drop it into your server's `plugins/` folder and (re)start the server. Vault is a soft-dependency — the plugin works fine without it, just without economy payouts.

## Commands

All commands require the `customboss.admin` permission (default: op).

| Command | Description |
|---|---|
| `/customboss` or `/customboss gui` | Opens the boss manager GUI |
| `/customboss create <id>` | Creates a new boss with default settings |
| `/customboss delete <id>` | Deletes a boss |
| `/customboss spawn <id>` | Manually spawns a boss right now (needs a spawn location set) |
| `/customboss setloc <id>` | Sets the boss's spawn point to your current location |
| `/customboss list` | Lists all configured boss IDs |
| `/customboss reload` | Reloads config.yml and bosses.yml from disk |

Aliases: `/cb`, `/bossgui`

## Using the GUI

1. `/customboss gui` → click **Create New Boss**, type an ID in chat.
2. In the boss editor:
   - **Mob Type** → pick from the paginated mob list
   - **Health** / **Damage** / **Display Name** → type a value in chat when prompted
   - **Potion Effects** → left-click to add/increase a level, right-click to remove
   - **Equipment** → drag items from your inventory into the 6 armor/weapon slots
   - **Loot Table** → drag items into the grid; right-click an item to set its drop %
   - **Economy Reward** → total money pool to split among attackers on death
   - **Set Spawn Location** → sets the auto-spawn point to where you're standing
   - **Auto-Spawn Interval** → seconds between automatic respawns (0 disables it)
   - **Auto-Spawn toggle** → turn scheduled spawning on/off
   - **Spawn Now** → test-spawn immediately
   - **Delete Boss** → removes it permanently

## Notes

- Only one live instance of a given boss is tracked at a time; auto-spawn checks on each interval tick whether the previous instance is still alive before spawning another.
- Damage dealt to the boss by non-tracked sources (fall damage, fire, etc.) still counts toward its health but isn't attributed to a player for reward purposes.
- All data is stored in `plugins/CustomBossPlugin/bosses.yml`.

## Project Layout

```
src/main/java/com/customboss/
├── CustomBossPlugin.java        # main class, wiring
├── boss/
│   ├── BossData.java             # per-boss config model + YAML (de)serialization
│   ├── LootEntry.java            # item + drop chance
│   ├── BossManager.java          # CRUD, spawning, auto-spawn scheduling
│   └── ActiveBossTracker.java    # live entity -> boss id + per-player damage
├── economy/EconomyHook.java      # Vault integration
├── gui/
│   ├── GuiManager.java           # builds every menu
│   ├── MenuHolder.java           # tags inventories with menu type/boss id
│   └── ChatInputManager.java     # chat-based text input for numeric/string fields
├── listeners/
│   ├── GuiListener.java          # all inventory click/close handling
│   ├── ChatInputListener.java    # routes chat to ChatInputManager
│   └── BossCombatListener.java   # damage tracking, forced damage, death/loot/economy
├── commands/BossCommand.java     # /customboss
└── util/ItemBuilder.java         # GUI item helper
```
