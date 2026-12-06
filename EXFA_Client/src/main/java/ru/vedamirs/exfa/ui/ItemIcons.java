package ru.vedamirs.exfa.ui;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class ItemIcons {
    private static final Map<String, ItemStack> CACHE = new HashMap<>();

    private ItemIcons() {
    }

    public static void draw(GuiGraphics graphics, Font font, String id, int count, int x, int y) {
        ItemStack stack = stack(id, count);
        if (stack.isEmpty()) {
            return;
        }
        graphics.renderItem(stack, x, y);
        graphics.renderItemDecorations(font, stack, x, y);
    }

    private static ItemStack stack(String id, int count) {
        if (id == null || id.isBlank() || count <= 0) {
            return ItemStack.EMPTY;
        }
        String key = id + "#" + count;
        ItemStack cached = CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        Identifier parsed = Identifier.tryParse(id);
        Item item = parsed == null ? null : optional(parsed);
        ItemStack stack = item == null ? ItemStack.EMPTY : new ItemStack(item, Math.max(1, Math.min(99, count)));
        CACHE.put(key, stack);
        return stack;
    }

    private static Item optional(Identifier id) {
        Optional<Item> found = BuiltInRegistries.ITEM.getOptional(id);
        return found.orElse(null);
    }
}
