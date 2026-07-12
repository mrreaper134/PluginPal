package com.customboss.model;

import org.bukkit.boss.BossBar;
import org.bukkit.entity.LivingEntity;

import java.util.UUID;

/**
 * A live, spawned instance of a BossTemplate in the world.
 */
public class ActiveBoss {

    private final UUID entityUuid;
    private final BossTemplate template;
    private final BossBar bossBar;

    public ActiveBoss(LivingEntity entity, BossTemplate template, BossBar bossBar) {
        this.entityUuid = entity.getUniqueId();
        this.template = template;
        this.bossBar = bossBar;
    }

    public UUID getEntityUuid() { return entityUuid; }
    public BossTemplate getTemplate() { return template; }
    public BossBar getBossBar() { return bossBar; }
}
