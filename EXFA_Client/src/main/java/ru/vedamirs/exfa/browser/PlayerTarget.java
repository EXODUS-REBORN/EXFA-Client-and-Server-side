package ru.vedamirs.exfa.browser;

import java.util.Objects;
import java.util.UUID;
import net.minecraft.world.entity.player.PlayerSkin;

public record PlayerTarget(String name, UUID uuid, boolean self, PlayerSkin skin) {
    public PlayerTarget {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(uuid, "uuid");
    }
}
