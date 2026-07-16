# LandClaim - Claim Protection + Consent-Based Team War

## Build
```
mvn clean package
```
Requires network access to `repo.papermc.io` (Paper API) and Maven Central (HikariCP, SQLite/MySQL
drivers, Vault API via jitpack). The shaded jar lands in `target/LandClaim.jar` - drop it into
`plugins/`. SQLite is the zero-config default; switch to MySQL any time via `/war editor` or
`storage.type: mysql` in `config.yml` (requires a restart, since the connection pool is built once
at startup - everything else hot-reloads).

## Package layout
```
config/      ConfigManager - the single read/write gateway to config.yml
claim/       Claim, ClaimManager (spatial index), ProtectionListener, ClaimToolListener
team/        Team, TeamManager
war/         WarSession, WarManager (state machine), WarBehaviorMode, WarState
war/gui/     WarEditorGUI, EditorHolder
storage/     StorageManager (HikariCP pool) + dao/ClaimDAO, dao/TeamDAO
commands/    ClaimCommand, TeamCommand, TeamAdminCommand, WarCommand, AdminConfigCommand
```

## Architecture

**Config is the source of truth, not a cache of it.** `ConfigManager` is the only class allowed to
touch `config.yml`. Every other manager (`WarManager`, `TeamManager`, `ClaimManager`) reads values
straight from `ConfigManager` getters at the moment they're needed rather than caching them in local
fields - e.g. `TeamManager.join()` calls `config.getTeamMaxSize()` on every call, so a GUI change to
max team size applies to the very next join attempt with zero extra plumbing. The one deliberate
exception is `WarSession`, which *snapshots* the relevant war-related settings (kill targets,
durations, behavior mode) at the moment a war is declared - this stops an admin from changing a
prepare-phase duration mid-war and retroactively rewriting a war that's already running.

**Writes are symmetric.** `ConfigManager#set(path, value)` is the single choke point for every
write, whether it comes from a `WarEditorGUI` click, `/waradmin set`, or `/teamadmin`. It:
1. Updates the live `YamlConfiguration` in memory immediately (so a getter called right after a
   click sees the new value with no delay).
2. Asynchronously patches `config.yml` on disk *in place*, rewriting only the matched key's value
   token by walking the file's indentation structure - this is what lets the shipped config keep
   every one of its explanatory comments forever, since Bukkit's stock
   `YamlConfiguration#save()` would silently strip them all.
3. Fires registered reload listeners back on the main thread, so anything holding derived state
   (none currently do, by design - see above) can resync.

**Protection is O(1)-ish, not O(claims).** `ClaimManager` keeps a chunk-bucketed spatial index
(`Map<"world,chunkX,chunkZ", Set<claimId>>`) alongside the primary `claimsById` map. `ProtectionListener`
and the block/interact listeners only ever look up the bucket for the chunk a player is currently
in - never the full claim list - so per-move/per-block-break cost stays flat as claim count grows.

**War behavior is one branch, everywhere.** Every listener that needs to know "is this location
under war right now, and what should that mean" asks `WarManager#getSessionForClaim(claimId)` and
branches on `session.getBehaviorMode()`:
- `DISABLE_PROTECTION` - the listener returns early (allowed) for anyone, with a block-change log
  kept for optional rollback and a check for the war-core block type.
- `TEMPORARY_TRUST` - the listener requires the trust level configured under
  `war.temp-trust-level` (set as an actual `Claim` trust entry while the war is `ACTIVE`, revoked
  automatically in `WarManager#endWar`).

**Consent, timers, and victory all funnel through `WarManager`'s single repeating task** (`tick()`,
once per second), which walks all live `WarSession`s and advances `PREPARING -> ACTIVE ->
{ATTACKER_WON, DEFENDER_WON}` based on the snapshotted durations/kill targets - no per-session
scheduled tasks beyond the one-shot consent timeout.

## Notes / things to wire up for production use
- Vault economy withdrawal in `WarCommand#handleDeclare` and claim-block deduction are stubbed with
  a comment - swap in `plugin.getEconomy().withdrawPlayer(...)` once you decide on refund-on-decline
  semantics.
- `ConfigManager`'s in-place YAML patcher assumes the 2-space indentation of the shipped
  `config.yml`; if you restructure the file's nesting, update `patchFileInPlace`'s depth math
  (or swap in a full YAML AST library like SnakeYAML's low-level API for arbitrary reformatting).
- `WarEditorGUI` currently ships 4 pages covering every setting requested in the spec; add more
  `EditorHolder.Page` entries the same way (build inventory, populate `slotActions`, register in
  `actions`) to extend it further.
