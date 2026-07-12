# CustomBossSystem

A fully configurable custom-boss plugin for Spigot/Paper 1.20.x servers.
Create bosses from **any** mob type with custom health, damage, movement
speed, potion effects, weapon/armor, name, and boss-bar color — configured
entirely through an in-game GUI, or via commands.

## Features

- **GUI editor** (`/customboss gui`) — click-through menu to configure every
  boss stat: mob type, health, damage, speed, name, glowing, boss bar color,
  potion effects (with amplifier levels), and full armor/weapon loadout.
- **Chat-input prompts** for numeric/text values (health, damage, speed, name)
  so you can type exact numbers instead of clicking +/- buttons.
- **Equipment GUI** — drag real items (from your inventory or an anvil-named
  item) into helmet/chest/legs/boots/main-hand/off-hand slots.
- **Persistent boss bar** that tracks the boss's live health.
- **Command-based control** for server admins/console who prefer commands
  over GUIs.
- **Data persistence** — all boss templates are saved to `bosses.yml` and
  survive restarts.
- Bosses don't naturally despawn, always keep their gear (0% drop chance by
  default; drops still occur normally if you don't set drop chance to 0), and
  re-apply their potion effects automatically for as long as they're alive.

## Commands

| Command | Description |
|---|---|
| `/customboss gui` | Opens the boss list/manager GUI |
| `/customboss create <id>` | Creates a new boss template and opens the editor |
| `/customboss edit <id>` | Opens the editor for an existing boss |
| `/customboss list` | Lists all saved boss templates |
| `/customboss spawn <id> [player]` | Spawns a boss at your (or a target player's) location |
| `/customboss delete <id>` | Deletes a boss template |
| `/customboss reload` | Reloads `config.yml` and `bosses.yml` from disk |

Aliases: `/cboss`, `/bossmaker`, `/bm`

Permission: `customboss.admin` (default: op)

## GUI walkthrough

1. Run `/customboss gui` to see all saved bosses (or `/customboss create myboss`
   to jump straight into creating one).
2. Click a boss to open its editor:
   - **Mob Type** — opens a grid of mob icons; click one to select it.
   - **Health / Damage / Movement Speed / Display Name** — click, then type
     the value in chat (type `cancel` to abort).
   - **Potion Effects** — grid of effects; left-click to raise the amplifier
     (OFF → I → II → III → OFF), right-click to lower it.
   - **Weapon & Armor** — a real inventory GUI. Drag items from your own
     inventory into the labeled helmet/chest/legs/boots/main-hand/off-hand
     slots, then click **Confirm & Save Equipment**.
   - **Glowing** and **Boss Bar Color** — click to toggle/cycle.
   - **Spawn at my location** — instantly spawns the boss where you're
     standing.
   - **Delete this boss** — permanently removes the template.

## Building

This project uses Maven and targets the Spigot 1.20.4 API.

```bash
mvn clean package
```

The compiled plugin will be at `target/CustomBossSystem.jar` — drop it into
your server's `plugins/` folder and restart.

### Using a different Minecraft version

The `pom.xml` pulls `org.spigotmc:spigot-api:1.20.4-R0.1-SNAPSHOT`. To target
a different version:

1. Change the version in `pom.xml` to match your server (e.g.
   `1.21.1-R0.1-SNAPSHOT`).
2. **Important:** In 1.20.5+, Mojang remapped several attribute constants.
   `Attribute.GENERIC_MAX_HEALTH` / `GENERIC_ATTACK_DAMAGE` /
   `GENERIC_MOVEMENT_SPEED` (used in `ActiveBossManager.java` and
   `BossCombatListener.java`) became namespaced (e.g. `Attribute.MAX_HEALTH`)
   on newer API versions. Update those references if you target 1.21+.
3. `MobTypeGUI.java` intentionally omits mobs added in 1.21+ (Breeze, Bogged,
   etc.) for compatibility — feel free to add them back in with `put(...)`
   once you bump the API version.

## Project structure

```
src/main/java/com/customboss/
├── CustomBossPlugin.java        # Main plugin class
├── model/
│   ├── BossTemplate.java        # Boss "blueprint" data + YAML (de)serialization
│   └── ActiveBoss.java          # A live spawned boss instance
├── manager/
│   ├── BossManager.java         # CRUD + persistence for templates (bosses.yml)
│   └── ActiveBossManager.java   # Spawns bosses, applies stats/gear/effects
├── commands/
│   └── BossCommand.java         # /customboss command + tab-completion
├── gui/
│   ├── MainMenuGUI.java         # Per-boss editor menu
│   ├── MobTypeGUI.java          # Mob type picker
│   ├── EffectsGUI.java          # Potion effect picker
│   ├── EquipmentGUI.java        # Armor/weapon drag-and-drop GUI
│   ├── BossListGUI.java         # Boss browser / create-new
│   └── holder/GUIHolder.java    # Marker InventoryHolder for routing clicks
├── listeners/
│   ├── GUIListener.java         # All inventory click handling
│   ├── ChatInputListener.java   # Chat-based numeric/text input
│   └── BossCombatListener.java  # Damage override, boss bar sync, death cleanup
└── util/
    ├── ItemBuilder.java         # Fluent ItemStack builder for GUI icons
    └── InputManager.java        # Tracks players awaiting chat input
```

## Notes / limitations

- Ranged/attribute-less mobs (e.g. Ghast fireballs) may not perfectly reflect
  the configured "damage" stat since some vanilla AI hardcodes its own damage
  math; melee damage is force-corrected via `EntityDamageByEntityEvent`
  regardless, so this only matters for a handful of special mobs.
- The equipment GUI does not currently support enchantments through the GUI
  directly — enchant the item beforehand in a normal inventory/anvil, then
  drag the finished item in.
