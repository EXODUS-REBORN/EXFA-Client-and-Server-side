package ru.vedamirs.exfa.ui;

import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import ru.vedamirs.exfa.render.ExfaText;

public final class EffectPicker {
    private static final int WIDTH = 280;
    private static final int HEIGHT = 320;
    private boolean open;
    private int scroll;
    private String selected = "speed";
    private boolean infinite = true;
    private EditBox seconds;
    private EditBox level;
    private int left;
    private int top;

    public void open(Font font) {
        open = true;
        if (seconds == null) {
            seconds = new EditBox(font, 0, 0, 80, 18, Component.literal("секунды"));
            seconds.setHint(Component.literal("секунды"));
            seconds.setValue("30");
            level = new EditBox(font, 0, 0, 50, 18, Component.literal("уровень"));
            level.setHint(Component.literal("уровень"));
            level.setValue("1");
        }
    }

    public boolean isOpen() {
        return open;
    }

    public EditBox seconds() {
        return seconds;
    }

    public EditBox level() {
        return level;
    }

    public String selectedId() {
        return selected;
    }

    public boolean infinite() {
        return infinite;
    }

    public int secondsValue() {
        return parse(seconds == null ? "30" : seconds.getValue(), 30);
    }

    public int levelValue() {
        return Math.max(1, parse(level == null ? "1" : level.getValue(), 1));
    }

    public void close() {
        open = false;
    }

    public void place(int screenWidth, int screenHeight) {
        left = Math.max(8, (screenWidth - WIDTH) / 2);
        top = Math.max(8, (screenHeight - HEIGHT) / 2);
        if (seconds != null) {
            seconds.setX(left + 16);
            seconds.setY(top + HEIGHT - 78);
            seconds.setWidth(90);
            level.setX(left + 150);
            level.setY(top + HEIGHT - 78);
            level.setWidth(50);
        }
    }

    public void render(GuiGraphics graphics, int screenWidth, int screenHeight) {
        if (!open) {
            return;
        }
        place(screenWidth, screenHeight);
        if (!ru.vedamirs.exfa.render.GradientFill.plate(graphics, left, top, WIDTH, HEIGHT, 12, ru.vedamirs.exfa.ui.GradientStyle.Target.WINDOW)) {
            Paint.surface(graphics, left, top, WIDTH, HEIGHT, 12, false, 1.0F, 0xFF1A1C24);
        }
        ExfaText.draw(graphics, "Эффект", left + 14, top + 10, 0xFFF4F7FB);
        ExfaText.draw(graphics, "x", left + WIDTH - 18, top + 8, 0xFFF4F7FB);
        List<EffectNames.Choice> choices = EffectNames.ALL;
        int row = 18;
        int listTop = top + 32;
        int listHeight = 170;
        int visible = Math.max(1, listHeight / row);
        scroll = Math.max(0, Math.min(scroll, Math.max(0, choices.size() - visible)));
        graphics.enableScissor(left + 10, listTop, left + WIDTH - 10, listTop + listHeight);
        for (int i = 0; i < visible; i++) {
            int index = scroll + i;
            if (index >= choices.size()) {
                break;
            }
            EffectNames.Choice choice = choices.get(index);
            int y = listTop + i * row;
            boolean marked = choice.id().equals(selected);
            if (marked) {
                Paint.rounded(graphics, left + 12, y, WIDTH - 24, row - 2, 6, Paint.shade(0x55FF8AD4, 1.0F), Paint.shade(0x33FF8AD4, 1.0F));
            }
            ExfaText.draw(graphics, choice.title(), left + 18, y + 2, marked ? 0xFFFF8AD4 : 0xFFF4F7FB);
        }
        graphics.disableScissor();
        ExfaText.draw(graphics, "Секунды", left + 16, top + HEIGHT - 96, 0xFFB7C0CE);
        ExfaText.draw(graphics, "Уровень", left + 150, top + HEIGHT - 96, 0xFFB7C0CE);
        ExfaText.draw(graphics, infinite ? "[x] Бесконечно" : "[ ] Бесконечно", left + 16, top + HEIGHT - 52, 0xFFF4F7FB);
        drawButton(graphics, left + 16, top + HEIGHT - 30, 110, "Добавить");
        drawButton(graphics, left + 140, top + HEIGHT - 30, 110, "Закрыть");
    }

    public int mouseClicked(double mouseX, double mouseY, int screenWidth, int screenHeight) {
        if (!open) {
            return 0;
        }
        place(screenWidth, screenHeight);
        if (mouseX < left || mouseX > left + WIDTH || mouseY < top || mouseY > top + HEIGHT) {
            return 3;
        }
        if (overField(seconds, mouseX, mouseY) || overField(level, mouseX, mouseY)) {
            return 0;
        }
        if (mouseX >= left + WIDTH - 24 && mouseX <= left + WIDTH - 6 && mouseY >= top + 4 && mouseY <= top + 22) {
            return 3;
        }
        int listTop = top + 32;
        int row = 18;
        int visible = Math.max(1, 170 / row);
        if (mouseY >= listTop && mouseY < listTop + visible * row) {
            int index = scroll + (int) ((mouseY - listTop) / row);
            if (index >= 0 && index < EffectNames.ALL.size()) {
                selected = EffectNames.ALL.get(index).id();
            }
            return 1;
        }
        if (mouseY >= top + HEIGHT - 56 && mouseY <= top + HEIGHT - 38 && mouseX >= left + 16 && mouseX <= left + 160) {
            infinite = !infinite;
            return 1;
        }
        if (mouseY >= top + HEIGHT - 30 && mouseY <= top + HEIGHT - 8) {
            if (mouseX >= left + 16 && mouseX <= left + 126) {
                return 2;
            }
            if (mouseX >= left + 140 && mouseX <= left + 250) {
                return 3;
            }
        }
        return 1;
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double scrollY) {
        if (!open || mouseX < left + 10 || mouseX > left + WIDTH - 10 || mouseY < top + 32 || mouseY > top + 202) {
            return open;
        }
        scroll = Math.max(0, scroll - (int) Math.signum(scrollY));
        return true;
    }

    private static void drawButton(GuiGraphics graphics, int x, int y, int width, String label) {
        Paint.surface(graphics, x, y, width, 20, 8, false, 1.0F, 0xFF1A1C24);
        ExfaText.draw(graphics, label, x + (width - ExfaText.width(label)) / 2, y + (20 - ExfaText.lineHeight()) / 2, 0xFFF4F7FB);
    }

    private static boolean overField(EditBox box, double mouseX, double mouseY) {
        return box != null && mouseX >= box.getX() && mouseX <= box.getX() + box.getWidth()
                && mouseY >= box.getY() && mouseY <= box.getY() + box.getHeight();
    }

    private static int parse(String text, int fallback) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }
}
