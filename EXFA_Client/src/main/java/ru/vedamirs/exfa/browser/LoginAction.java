package ru.vedamirs.exfa.browser;

import org.lwjgl.glfw.GLFW;

public enum LoginAction {
    ALLOW("key.exfa.allow", "ПУСТИТЬ", GLFW.GLFW_KEY_F6),
    PUNISH("key.exfa.punish", "НАКАЗАТЬ", GLFW.GLFW_KEY_F7),
    REJECT("key.exfa.reject", "ОТКЛОНИТЬ", GLFW.GLFW_KEY_F8);

    private final String translationKey;
    private final String siteLabel;
    private final int defaultKey;

    LoginAction(String translationKey, String siteLabel, int defaultKey) {
        this.translationKey = translationKey;
        this.siteLabel = siteLabel;
        this.defaultKey = defaultKey;
    }

    public String translationKey() {
        return translationKey;
    }

    public String siteLabel() {
        return siteLabel;
    }

    public int defaultKey() {
        return defaultKey;
    }

    public String buttonKey() {
        return switch (this) {
            case ALLOW -> "notice.exfa.allow";
            case PUNISH -> "notice.exfa.punish";
            case REJECT -> "notice.exfa.reject";
        };
    }
}
