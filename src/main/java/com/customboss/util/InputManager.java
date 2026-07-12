package com.customboss.util;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;

public class InputManager {

    public enum InputType { HEALTH, DAMAGE, NAME, SPEED }

    public static class PendingInput {
        public final String bossId;
        public final InputType type;

        public PendingInput(String bossId, InputType type) {
            this.bossId = bossId;
            this.type = type;
        }
    }

    private final Map<UUID, PendingInput> pending = new ConcurrentHashMap<>();

    public void await(UUID player, String bossId, InputType type) {
        pending.put(player, new PendingInput(bossId, type));
    }

    public PendingInput poll(UUID player) {
        return pending.remove(player);
    }

    public boolean isAwaiting(UUID player) {
        return pending.containsKey(player);
    }

    public void cancel(UUID player) {
        pending.remove(player);
    }
}
