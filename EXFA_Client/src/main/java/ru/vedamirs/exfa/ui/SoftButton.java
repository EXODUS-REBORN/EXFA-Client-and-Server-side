package ru.vedamirs.exfa.ui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import ru.vedamirs.exfa.render.ExfaText;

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
        int textWidth = ExfaText.width(label);
        int textX = this.getX() + (this.getWidth() - textWidth) / 2;
        int textY = this.getY() + (this.getHeight() - ExfaText.lineHeight()) / 2;
        if (this.getWidth() > 10 && this.getHeight() > 4) {
            graphics.enableScissor(this.getX() + 3, this.getY(), this.getX() + this.getWidth() - 3, this.getY() + this.getHeight());
            ExfaText.draw(graphics, label, textX, textY, color);
            graphics.disableScissor();
        } else {
            ExfaText.draw(graphics, label, textX, textY, color);
        }
    }
}
