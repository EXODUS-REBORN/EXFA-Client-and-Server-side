package ru.vedamirs.exfa.browser;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public final class KeybindManager {
    public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
            Identifier.fromNamespaceAndPath("exfa", "main")
    );

    private final MenuKeyMapping mapping;
    private boolean wasDown;
    private boolean suppressMenu;

    public KeybindManager() {
        mapping = new MenuKeyMapping();
        KeyBindingHelper.registerKeyBinding(mapping);
    }

    public boolean held(Minecraft minecraft) {
        return mapping.physicallyDown(minecraft.getWindow().handle());
    }

    public Component boundKeyName() {
        return mapping.getTranslatedKeyMessage();
    }

    public void onClientTick(Minecraft minecraft) {
        boolean down = held(minecraft);
        boolean pressed = down && !wasDown;
        wasDown = down;
        if (!down) {
            suppressMenu = false;
            return;
        }
        if (!pressed || suppressMenu || minecraft.screen instanceof ContextMenuScreen) {
            return;
        }
        if (minecraft.screen instanceof BrowserScreen browser) {
            browser.onClose();
            suppressMenu = true;
            return;
        }
        boolean inWorld = minecraft.player != null;
        if (inWorld && minecraft.screen != null) {
            return;
        }
        Screen parent = minecraft.screen;
        minecraft.setScreen(ContextMenuScreen.create(minecraft, parent));
    }

    private static final class MenuKeyMapping extends KeyMapping {
        private MenuKeyMapping() {
            super(
                    "key.vedamirs_browser.open",
                    InputConstants.Type.KEYSYM,
                    GLFW.GLFW_KEY_RIGHT_SHIFT,
                    CATEGORY
            );
        }

        private boolean physicallyDown(long window) {
            InputConstants.Key bound = this.key;
            if (bound.getType() == InputConstants.Type.MOUSE) {
                return GLFW.glfwGetMouseButton(window, bound.getValue()) == GLFW.GLFW_PRESS;
            }
            if (bound.getType() == InputConstants.Type.KEYSYM) {
                return GLFW.glfwGetKey(window, bound.getValue()) == GLFW.GLFW_PRESS;
            }
            return false;
        }
    }
}
