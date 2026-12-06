package ru.vedamirs.exfa.browser;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/**
 * Keeps one browser screen for the whole client session. Closing it returns to the game
 * without destroying the Chromium profile, so site cookies survive the next open.
 */
public final class BrowserSessionManager {
    private static BrowserScreen screen;

    private BrowserSessionManager() {
    }

    public static void open(Minecraft minecraft, String url, Screen returnTo) {
        if (screen == null) {
            screen = new BrowserScreen(url, returnTo);
        } else {
            screen.show(url, returnTo);
        }
        minecraft.setScreen(screen);
    }
}
