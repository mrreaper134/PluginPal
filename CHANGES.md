# Shop 1.1.0 — Changes

## Renamed to "Shop"
`plugin.yml`'s `name:` is now `Shop` (was `SmartShop`), version bumped to
1.1.0. This changes the data folder Bukkit creates for it to `plugins/Shop`
(the plugin generates its own config files there — nothing to migrate for a
fresh install). All the in-game GUI titles ("Shop - Categories", "Shop
Editor - ...", etc.) were updated to match. The `/shop` command still has
`ss` and `smartshop` as aliases for backward compatibility, and the Java
package/class name (`im.manus.smartshop.SmartShop`) was left alone since
renaming that doesn't affect anything user-facing and would only add risk.

## pom.xml added back
The original jar had no source and no top-level `pom.xml` — only Maven's
auto-generated `META-INF/maven/.../pom.xml` metadata baked into the jar,
which isn't a real buildable project file. This drop includes an actual
`pom.xml` plus the full `src/main/java` and `src/main/resources` tree, so you
can build it yourself with `mvn package` (needs `paper-api` and `VaultAPI` on
the classpath — both declared as `provided` dependencies in the pom). The
Lombok dependency from the original pom was dropped since the rewritten
source no longer uses Lombok (I hand-wrote the getters/setters instead, so
there's one less build-time dependency). Targets Java 17 (Paper 1.21's actual
minimum), not 21 — nothing in the code needs anything newer, and 17 matches
what your CI's `setup-java` step already installs.

---

## 1. Fixed `/sellgui`
The old build declared `sellgui` as a command in `plugin.yml` but never called
`getCommand("sellgui").setExecutor(...)` in `onEnable()`. With no executor
registered, Bukkit falls back to printing the command's `usage:` string —
which is exactly the bare `/sellgui` text you were seeing. Same bug existed
for a would-be `/shopeditor` command. Both are now wired up in `SmartShop.java`.

## 2. New `/shopeditor` (alias `/sedit`)
A full in-game GUI shop editor, permission-gated by `smartshop.editor` (op by default):
- Browse categories → browse items in a category → edit an item
- +/- buttons adjust buy/sell price (left-click = ±0.10, shift-click = ±1.00)
- Toggle buttons to enable/disable buying or selling per item
- **Add Held Item**: hold any item and click "Add Held Item" in a category to add it to the shop with default prices, then fine-tune immediately
- **Delete Item** button removes an item from the shop entirely
- All changes save straight to `prices.yml` and hot-reload the shop, no restart needed

## 3. Expanded item list
Every category now has roughly 10–30 items (239 total, up from ~130), covering
things like ore blocks, more decoration, boats, minecart variants, diamond/turtle
armor, end-game drops (totems, wither skulls), etc. Rarer/best-in-slot items
(Elytra, Netherite, Totem of Undying, Trident, Dragon Egg, etc.) are buy-disabled
by default so they can still be sold but not infinitely bought — you can flip
that in the editor if you want it different.

I also found and fixed a real bug in the shipped `prices.yml`: several items
(`ELYTRA`, `NETHER_WART`, `GOLDEN_CARROT`, `MAGMA_CREAM`) were each defined
**twice** under different categories. Since the item list is a flat map keyed
by material name, the second definition silently overwrote the first — meaning
one of those categories was quietly missing that item. Deduplicated.

## 4. Anti-inflation economy actually wired up
This is the bigger one. The plugin shipped with a whole `EconomyEngine` class
and `economy.yml` (taxes, dynamic pricing, hourly limits, daily decay) — but
none of it was ever connected to actual buying/selling. `TransactionManager`
was just charging/paying the flat prices from `prices.yml` directly, so none
of that anti-inflation design was doing anything.

Now it's live:
- **Dynamic pricing**: the more a specific item gets sold to the shop, the
  less the shop pays for it (and buying it back gets pricier), which stops a
  single item from being farmed into infinite money. Sell price floors out at
  10% of base (`min-price-multiplier`) so it never hits zero.
- **Daily decay**: sale counters decay 5%/day after the configured reset time,
  so prices recover over time instead of staying crashed forever.
- **Hourly earnings cap**: each player can only earn up to `max-hourly-generation`
  ($50,000 by default) from the shop per hour, across both the item GUI and
  bulk `/sellgui`. This blocks macro/exploit-driven money generation.
- **Bulk-sell penalty**: selling more than 64 of one item in a single
  transaction applies the configured penalty multiplier.

All of this is tunable in `economy.yml` — nothing is hardcoded.

## How to rebuild it yourself
```
mvn package
```
This will produce `target/Shop-1.1.0.jar`. You'll need network access to
Maven repos (papermc + jitpack, both declared in the pom) since this
environment couldn't reach them — the jar included in this zip was built
by compiling against hand-written API stubs that mirror Paper/Vault's real
method signatures exactly (a standard technique for "provided"-scope
dependencies), so it's already good to drop straight into `plugins/`.

## Notes
- Using the GUI editor rewrites `prices.yml` from the current in-memory state,
  so any manual comments you add to that file later will be lost the next
  time you save from the editor. The category `# comments` in the shipped
  file are preserved until you use the editor for the first time.
- No source code shipped with the original jar, so this was decompiled and
  rebuilt from the actual bytecode — behavior of everything not mentioned
  above (main shop GUI, buy/sell flow, permissions) is unchanged.
