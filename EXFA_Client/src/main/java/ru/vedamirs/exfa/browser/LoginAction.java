package ru.vedamirs.exfa.browser;

import org.lwjgl.glfw.GLFW;

public enum LoginAction {
    ALLOW("key.vedamirs_browser.allow", "ПУСТИТЬ", GLFW.GLFW_KEY_F6),
    PUNISH("key.vedamirs_browser.punish", "НАКАЗАТЬ", GLFW.GLFW_KEY_F7),
    REJECT("key.vedamirs_browser.reject", "ОТКЛОНИТЬ", GLFW.GLFW_KEY_F8);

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
            case ALLOW -> "notice.vedamirs_browser.allow";
            case PUNISH -> "notice.vedamirs_browser.punish";
            case REJECT -> "notice.vedamirs_browser.reject";
        };
    }
}
