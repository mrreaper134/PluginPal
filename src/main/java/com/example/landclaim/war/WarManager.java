package com.example.landclaim.war;

import com.example.landclaim.ClaimPlugin;
import com.example.landclaim.claim.Claim;
import com.example.landclaim.claim.ClaimManager;
import com.example.landclaim.claim.TrustLevel;
import com.example.landclaim.config.ConfigManager;
import com.example.landclaim.team.Team;
import com.example.landclaim.team.TeamManager;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.ComponentBuilder;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class WarManager {

    private final ClaimPlugin plugin;
    private final ConfigManager config;
    private final TeamManager teamManager;
    private final ClaimManager claimManager;

    private final Map<UUID, WarSession> sessions = new ConcurrentHashMap<>();
    private final Map<UUID, BukkitTask> consentTimeouts = new ConcurrentHashMap<>();
    private BukkitTask tickerTask;

    public WarManager(ClaimPlugin plugin) {
        this.plugin = plugin;
        this.config = plugin.getConfigManager();
        this.teamManager = plugin.getTeamManager();
        this.claimManager = plugin.getClaimManager();
        startTicker();
    }

    /** One repeating task drives countdowns/timeouts for every active session - cheap even with many wars. */
    private void startTicker() {
        tickerTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, 20L);
    }

    public void reloadTicker() {
        // Called after config reload in case timing-relevant settings changed; ticker itself
        // doesn't need restarting since durations are snapshotted per-session, but exposed
        // here for symmetry / future use (e.g. changing tick interval via config).
    }

    private void tick() {
        long now = System.currentTimeMillis();
        for (WarSession session : sessions.values()) {
            if (session.getState() == WarState.PREPARING) {
                broadcastCountdown(session, session.prepareEndsAt() - now);
                if (now >= session.prepareEndsAt()) {
                    beginActivePhase(session);
                }
            } else if (session.getState() == WarState.ACTIVE) {
                if (session.attackerHasWonByKills()) {
                    endWar(session, WarState.ATTACKER_WON);
                } else if (session.defenderHasWonByKills()) {
                    endWar(session, WarState.DEFENDER_WON);
                } else if (now >= session.activeEndsAt()) {
                    endWar(session, config.getDefenderWinsOnTimeout() ? WarState.DEFENDER_WON : WarState.ATTACKER_WON);
                }
            }
        }
    }

    // ------------------------------------------------------------------
    //  Declaration & consent
    // ------------------------------------------------------------------

    public void declareWar(Player attackerPlayer, Team attackerTeam, Team defenderTeam, Claim claim) {
        UUID attackerId = attackerTeam != null ? attackerTeam.getId() : attackerPlayer.getUniqueId();
        UUID defenderId = defenderTeam != null ? defenderTeam.getId() : claim.getOwnerPlayer();

        WarSession session = new WarSession(
                attackerId, defenderId, claim.getId(),
                WarBehaviorMode.valueOf(config.getWarBehaviorMode()),
                config.getAttackerKillsRequired(),
                config.getDefenderKillsRequired(),
                config.getWarCoreBlock(),
                config.getWarRollbackOnEnd(),
                config.getWarPrepareDurationMinutes(),
                config.getWarActiveDurationMinutes()
        );
        sessions.put(session.getId(), session);

        Player defenderNotify = resolveNotifyTarget(defenderTeam, claim);
        if (defenderNotify != null) sendConsentPrompt(defenderNotify, session, attackerPlayer.getName());

        int timeoutSeconds = config.getWarConsentTimeoutSeconds(); // fully GUI-configurable
        BukkitTask timeoutTask = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (session.getState() == WarState.PENDING_CONSENT) {
                session.setState(WarState.DECLINED);
                sessions.remove(session.getId());
                if (defenderNotify != null) {
                    defenderNotify.sendMessage("§cThe war challenge expired (no response within " + timeoutSeconds + "s).");
                }
            }
        }, timeoutSeconds * 20L);
        consentTimeouts.put(session.getId(), timeoutTask);
    }

    private Player resolveNotifyTarget(Team defenderTeam, Claim claim) {
        UUID target = defenderTeam != null ? defenderTeam.getLeader() : claim.getOwnerPlayer();
        return target == null ? null : Bukkit.getPlayer(target);
    }

    private void sendConsentPrompt(Player defender, WarSession session, String attackerName) {
        TextComponent msg = new TextComponent("§6" + attackerName + " has declared war on your claim! ");
        TextComponent accept = new TextComponent("§a§l[ACCEPT] ");
        accept.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/war accept " + session.getId()));
        TextComponent decline = new TextComponent("§c§l[DECLINE]");
        decline.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/war decline " + session.getId()));
        defender.spigot().sendMessage(new ComponentBuilder().append(msg).append(accept).append(decline).create());
    }

    public void accept(WarSession session) {
        if (session.getState() != WarState.PENDING_CONSENT) return;
        cancelTimeout(session);
        session.setState(WarState.PREPARING);
        session.setPrepareStartedAt(System.currentTimeMillis());
        broadcastToBothSides(session, "§eWar accepted! Prepare phase has begun ("
                + config.getWarPrepareDurationMinutes() + " minutes).");
    }

    public void decline(WarSession session) {
        if (session.getState() != WarState.PENDING_CONSENT) return;
        cancelTimeout(session);
        session.setState(WarState.DECLINED);
        sessions.remove(session.getId());
        broadcastToBothSides(session, "§cWar declined.");
    }

    private void cancelTimeout(WarSession session) {
        BukkitTask t = consentTimeouts.remove(session.getId());
        if (t != null) t.cancel();
    }

    // ------------------------------------------------------------------
    //  Active phase / protection behavior
    // ------------------------------------------------------------------

    private void beginActivePhase(WarSession session) {
        session.setState(WarState.ACTIVE);
        session.setActiveStartedAt(System.currentTimeMillis());
        Claim claim = findClaim(session);

        if (session.getBehaviorMode() == WarBehaviorMode.TEMPORARY_TRUST && claim != null) {
            TrustLevel grantedLevel = TrustLevel.valueOf(config.getWarTempTrustLevel());
            for (UUID attackerMember : resolveMembers(session.getAttackerTeamId())) {
                claim.setTrust(attackerMember, grantedLevel); // temporary - reverted in endWar()
            }
        }
        // MODE A (DISABLE_PROTECTION) needs no setup here: the protection listener checks
        // getSessionForClaim(claim) and, if state==ACTIVE and mode==DISABLE_PROTECTION,
        // simply lets the interaction through - see ProtectionListener.

        broadcastToBothSides(session, "§c§lThe active combat phase has begun!");
    }

    /** Called by the war-core block-break listener. */
    public void onWarCoreBroken(WarSession session) {
        endWar(session, WarState.ATTACKER_WON);
    }

    public void onPlayerKilled(WarSession session, Player victim, Player killer) {
        boolean victimIsDefender = resolveMembers(session.getDefenderTeamId()).contains(victim.getUniqueId());
        if (victimIsDefender) session.recordAttackerKill(killer.getUniqueId());
        else session.recordDefenderKill(killer.getUniqueId());
    }

    private void endWar(WarSession session, WarState result) {
        session.setState(result);
        Claim claim = findClaim(session);

        if (claim != null && session.getBehaviorMode() == WarBehaviorMode.TEMPORARY_TRUST) {
            for (UUID attackerMember : resolveMembers(session.getAttackerTeamId())) {
                claim.setTrust(attackerMember, TrustLevel.NONE); // revoke temp trust
            }
            claimManager.saveTrust(claim);
        }

        if (session.isRollbackOnEnd()) {
            rollbackBlocks(session);
        }

        broadcastToBothSides(session, result == WarState.ATTACKER_WON
                ? "§c§lAttackers win the war!" : "§a§lDefenders successfully held the claim!");

        sessions.remove(session.getId());
    }

    private void rollbackBlocks(WarSession session) {
        for (Map.Entry<String, String> entry : session.getBlockChangeLog().entrySet()) {
            String[] parts = entry.getKey().split(",");
            String world = parts[0];
            int x = Integer.parseInt(parts[1]);
            int y = Integer.parseInt(parts[2]);
            int z = Integer.parseInt(parts[3]);
            Material original = Material.matchMaterial(entry.getValue());
            if (original == null) continue;
            Bukkit.getScheduler().runTask(plugin, () -> {
                var w = Bukkit.getWorld(world);
                if (w != null) w.getBlockAt(x, y, z).setType(original, false);
            });
        }
    }

    private void broadcastCountdown(WarSession session, long millisLeft) {
        if (!config.getWarShowActionbarCountdown()) return;
        String text = "§ePrepare phase: §f" + formatDuration(millisLeft) + " §euntil combat opens";
        for (UUID member : resolveMembers(session.getAttackerTeamId())) sendActionBar(member, text);
        for (UUID member : resolveMembers(session.getDefenderTeamId())) sendActionBar(member, text);
    }

    private void sendActionBar(UUID uuid, String text) {
        Player p = Bukkit.getPlayer(uuid);
        if (p != null) p.sendActionBar(net.kyori.adventure.text.Component.text(text));
    }

    private void broadcastToBothSides(WarSession session, String message) {
        for (UUID member : resolveMembers(session.getAttackerTeamId())) {
            Player p = Bukkit.getPlayer(member);
            if (p != null) p.sendMessage(message);
        }
        for (UUID member : resolveMembers(session.getDefenderTeamId())) {
            Player p = Bukkit.getPlayer(member);
            if (p != null) p.sendMessage(message);
        }
    }

    private java.util.Set<UUID> resolveMembers(UUID teamOrPlayerId) {
        Team t = teamManager.getTeamById(teamOrPlayerId);
        if (t != null) return t.getMembers();
        return java.util.Set.of(teamOrPlayerId); // solo participant
    }

    private Claim findClaim(WarSession session) {
        return claimManager.all().stream().filter(c -> c.getId() == session.getClaimId()).findFirst().orElse(null);
    }

    private String formatDuration(long millis) {
        long totalSeconds = Math.max(0, millis / 1000);
        return String.format("%02d:%02d", totalSeconds / 60, totalSeconds % 60);
    }

    public WarSession getSession(UUID id) { return sessions.get(id); }

    public WarSession getSessionForClaim(int claimId) {
        for (WarSession s : sessions.values()) {
            if (s.getClaimId() == claimId
                    && (s.getState() == WarState.ACTIVE || s.getState() == WarState.PREPARING)) {
                return s;
            }
        }
        return null;
    }

    public Map<UUID, WarSession> getAllSessions() { return sessions; }
}
