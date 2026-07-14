# Anti-Inflation Shop

A Spigot/Paper 1.20+ plugin implementing a global player shop where prices react
to supply, then self-correct over time — so no single player (or bot script) can
crash the economy by dumping thousands of items at once.

## How the pricing model works

Each item has a `basePrice` and a `priceModifier` (starts at `1.0`).

```
currentBuyPrice  = basePrice * priceModifier
currentSellPrice = currentBuyPrice * sellMargin      (sellMargin < 1, e.g. 0.7)
```

- **Buying from the shop** (supply drops): for each unit bought,
  `priceModifier *= (1 + fluctuationRate)`, and `stock` decreases.
- **Selling to the shop** (supply rises): for each unit sold,
  `priceModifier *= (1 - fluctuationRate)`, and `stock` increases (capped at `maxStock`).
- `priceModifier` is always clamped between `min-modifier` and `max-modifier`
  (default `0.25`–`4.0`) so prices can never collapse to zero or run away to infinity.
- **Anti-inflation decay**: every `decay-interval-minutes` (default 10), every
  item's `priceModifier` drifts back toward `1.0` by `decay-rate` (default 2%).
  This is the core anti-inflation mechanic — it prevents one-off spikes from
  permanently distorting prices and prevents markets from staying artificially
  crashed after a mass sell-off.

Buying N units and selling N units compounds per-unit, so bulk trades quote a
smooth blended price rather than a single flat rate for the whole stack.

## Requirements

- Java 17+
- Spigot or Paper 1.20+
- [Vault](https://www.spigotmc.org/resources/vault.34315/)
- Any Vault-compatible economy plugin (EssentialsX, CMI, etc.)

## Building

```bash
mvn clean package
```

The shaded jar will be at `target/AntiInflationShop.jar`. Drop it into your
server's `plugins/` folder alongside Vault and an economy plugin, then restart.

> Note: this project was written and reviewed in a sandboxed environment without
> internet access to Maven Central / the SpigotMC / JitPack repositories, so it
> could not be compiled here. Run `mvn clean package` on a machine with normal
> internet access before deploying — that's a standard step for any Spigot
> plugin build and should complete without issues given the dependencies declared.

## Commands & Permissions

| Command | Permission | Description |
|---|---|---|
| `/shop` | `aishop.use` (default: true) | Opens the player trading GUI |
| `/shop reload` | `aishop.admin` (default: op) | Reloads `config.yml` |
| `/shop setprice <item> <price>` | `aishop.admin` | Sets an item's base price |
| `/shop setstock <item> <amount>` | `aishop.admin` | Sets an item's current stock |
| `/shop setmaxstock <item> <amount>` | `aishop.admin` | Sets an item's max stock cap |
| `/shop admin` | `aishop.admin` | Opens the admin configuration GUI |
| `/shop info <item>` | `aishop.use` | Prints current price/stock info for an item |

## GUIs

**Player shop (`/shop`)**
- Left-click: buy 1
- Shift+Left-click: buy 10
- Right-click: sell 1
- Shift+Right-click: sell 10
- Bottom row: Refresh Prices / Close

**Admin panel (`/shop admin`)**
- Left-click an item: prompts in chat to set its **base price**
- Right-click an item: prompts in chat to set its **current stock**
- Shift+Right-click: prompts in chat to set its **max stock**
- Shift+Left-click: prompts in chat to set its **fluctuation rate**
- Bottom row: Reload Config / Save Config

Type `cancel` in chat to abort a pending admin edit.

## Persistence

All item state (base price, current price modifier, stock, max stock,
fluctuation rate, sell margin) lives in `plugins/AntiInflationShop/config.yml`
and is:
- Loaded on startup / `/shop reload`
- Autosaved every 5 minutes
- Saved on plugin disable / server stop
- Saved immediately after any admin edit

## Pre-built catalog

The bundled `config.yml` ships with 17 ready-to-use items spanning building
blocks, ores/ingots, food, and rare materials (stone, oak log, coal, iron,
gold, diamond, emerald, netherite scrap, string, leather, wheat, cooked beef,
apple, ender pearl, glass, bone, gunpowder) — each pre-tuned with sensible
base prices, stock caps, and fluctuation rates so the shop is playable out of
the box. Admins can add more entries directly under `items:` in `config.yml`
following the same structure, then `/shop reload`.
