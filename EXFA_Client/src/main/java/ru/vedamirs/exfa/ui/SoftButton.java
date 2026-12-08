package ru.vedamirs.exfa.ui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

public final class SoftButton extends Button {
    private boolean selected;

    private SoftButton(int x, int y, int width, int height, Component message, Runnable action) {
        super(x, y, width, height, message, pressed -> action.run(), DEFAULT_NARRATION);
    }

    public static SoftButton create(int x, int y, int width, int height, String label, Runnable action) {
        return new SoftButton(x, y, width, height, Component.literal(label), action);
    }

    public SoftButton selected(boolean selected) {
        this.selected = selected;
        return this;
    }

    @Override
    protected void renderContents(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        boolean hot = this.selected || this.isHovered() || this.isFocused();
        Paint.surface(graphics, this.getX(), this.getY(), this.getWidth(), this.getHeight(), 8, hot, 1.0F);
        String label = this.getMessage().getString();
        int color = this.active ? 0xFFF4F7FB : 0xFF8E98A8;
        ButtonIcons.drawLabeled(graphics, label, this.getX(), this.getY(), this.getWidth(), this.getHeight(), color);
    }
}
