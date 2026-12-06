package ru.vedamirs.exfa.browser;

import java.util.Objects;
import java.util.UUID;

public final class PlayerPageResolver {
    private PlayerPageResolver() {
    }

    public static String profile(UUID uuid) {
        return SiteAddress.profile(Objects.requireNonNull(uuid, "uuid"));
    }

    public static String inventory(UUID uuid) {
        return SiteAddress.inventory(Objects.requireNonNull(uuid, "uuid"));
    }

    public static String home() {
        return SiteAddress.home();
    }

    public static String skin() {
        return SiteAddress.skin();
    }
}
