package im.manus.smartshop.trade;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Tracks outstanding /trade invites and currently-open trade sessions, keyed by player UUID. */
public class TradeManager {
    /** requestee UUID -> requester UUID, with a timestamp for expiry. */
    private final Map<UUID, PendingInvite> pendingInvites = new HashMap<UUID, PendingInvite>();
    /** player UUID -> the session they're currently in (both participants map to the same session). */
    private final Map<UUID, TradeSession> activeSessions = new HashMap<UUID, TradeSession>();

    private static final long INVITE_EXPIRY_MS = 60_000L;

    public void addInvite(UUID requester, UUID target) {
        this.pendingInvites.put(target, new PendingInvite(requester, System.currentTimeMillis()));
    }

    /** Returns the requester's UUID if a non-expired invite from them to `target` exists, otherwise null. */
    public UUID consumeInvite(UUID target, UUID expectedRequester) {
        PendingInvite invite = this.pendingInvites.get(target);
        if (invite == null) return null;
        if (System.currentTimeMillis() - invite.timestamp > INVITE_EXPIRY_MS) {
            this.pendingInvites.remove(target);
            return null;
        }
        if (!invite.requester.equals(expectedRequester)) return null;
        this.pendingInvites.remove(target);
        return invite.requester;
    }

    public boolean hasPendingInviteFrom(UUID target, UUID requester) {
        PendingInvite invite = this.pendingInvites.get(target);
        return invite != null && invite.requester.equals(requester)
                && System.currentTimeMillis() - invite.timestamp <= INVITE_EXPIRY_MS;
    }

    public void clearInvite(UUID target) {
        this.pendingInvites.remove(target);
    }

    public boolean isTrading(UUID player) {
        return this.activeSessions.containsKey(player);
    }

    public TradeSession getSession(UUID player) {
        return this.activeSessions.get(player);
    }

    public void startSession(TradeSession session) {
        this.activeSessions.put(session.getPlayerA(), session);
        this.activeSessions.put(session.getPlayerB(), session);
    }

    public void endSession(TradeSession session) {
        this.activeSessions.remove(session.getPlayerA());
        this.activeSessions.remove(session.getPlayerB());
    }

    private static class PendingInvite {
        final UUID requester;
        final long timestamp;

        PendingInvite(UUID requester, long timestamp) {
            this.requester = requester;
            this.timestamp = timestamp;
        }
    }
}
