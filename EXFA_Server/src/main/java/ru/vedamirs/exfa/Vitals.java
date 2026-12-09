package ru.vedamirs.exfa;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public final class Vitals {
    private Vitals() {
    }

    public static String text(String name, boolean ender) {
        Player online = Bukkit.getPlayerExact(name);
        try {
            if (online != null) {
                return onlineText(online, ender);
            }
            java.util.UUID id = OfflineItems.findId(name);
            if (id == null) {
                return "missing";
            }
            return offlineText(name, OfflineItems.open(id), ender);
        } catch (IOException exception) {
            return "error " + exception.getMessage();
        }
    }

    public static double maxHealth(Player player) {
        AttributeInstance max = player.getAttribute(Attribute.MAX_HEALTH);
        return max == null ? 20.0D : max.getValue();
    }

    public static String health(String name, double hearts, double maxHearts) {
        hearts = Math.max(0.0D, hearts);
        maxHearts = Math.max(1.0D, maxHearts);
        if (hearts > maxHearts) {
            hearts = maxHearts;
        }
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            AttributeInstance max = online.getAttribute(Attribute.MAX_HEALTH);
            if (max != null) {
                double extra = maxHealth(online) - max.getBaseValue();
                max.setBaseValue(Math.max(1.0D, maxHearts * 2.0D - extra));
            }
            online.setHealth(Math.min(hearts * 2.0D, maxHealth(online)));
            return "Сердца " + name + ": " + trim(hearts) + " / " + trim(maxHearts);
        }
        double currentHearts = hearts;
        double limitHearts = maxHearts;
        return offline(name, view -> {
            int boost = boostHearts(OfflineItems.effectLines(view));
            OfflineItems.setAttributeBase(view, "minecraft:max_health", Math.max(1.0D, (limitHearts - boost) * 2.0D));
            OfflineItems.putNumber(view, "Health", Math.min(currentHearts, limitHearts) * 2.0D, false);
            OfflineItems.saveTag(view);
            return "Сердца " + name + " запишутся при входе: " + trim(currentHearts) + " / " + trim(limitHearts);
        });
    }

    public static String food(String name, int food) {
        int value = Math.max(0, Math.min(20, food));
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            online.setFoodLevel(value);
            return "Голод " + name + ": " + value;
        }
        return offline(name, view -> {
            OfflineItems.putNumber(view, "foodLevel", value, true);
            OfflineItems.saveTag(view);
            return "Голод " + name + " запишется при входе: " + value;
        });
    }

    public static String armor(String name, int points) {
        int value = Math.max(0, Math.min(40, points));
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            AttributeInstance armor = online.getAttribute(Attribute.ARMOR);
            if (armor != null) {
                double extra = armor.getValue() - armor.getBaseValue();
                armor.setBaseValue(value - extra);
            }
            return "Броня " + name + ": " + value;
        }
        return offline(name, view -> {
            int worn = wornArmor(view);
            OfflineItems.setAttributeBase(view, "minecraft:armor", value - worn);
            OfflineItems.saveTag(view);
            return "Броня " + name + " запишется при входе: " + value;
        });
    }

    public static String giveEffect(String name, String effectId, int seconds, int level, boolean infinite) {
        String id = effectId(effectId);
        PotionEffectType type = effect(id);
        if (type == null) {
            return "Неизвестный эффект " + effectId;
        }
        int amplifier = Math.max(0, Math.min(254, level - 1));
        int duration = infinite ? PotionEffect.INFINITE_DURATION : Math.max(1, seconds) * 20;
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            online.addPotionEffect(new PotionEffect(type, duration, amplifier, false, true, true));
            return "Эффект " + id + " выдан " + name;
        }
        return offline(name, view -> {
            List<String> lines = new ArrayList<>(OfflineItems.effectLines(view));
            lines.removeIf(line -> line.startsWith("minecraft:" + id + " ") || line.startsWith(id + " "));
            lines.add("minecraft:" + id + " " + duration + " " + amplifier);
            OfflineItems.writeEffects(view, lines);
            OfflineItems.saveTag(view);
            return "Эффект " + id + " запишется " + name + " при входе";
        });
    }

    public static String clearEffect(String name, String effectId) {
        String id = effectId(effectId);
        PotionEffectType type = effect(id);
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            if (type != null) {
                online.removePotionEffect(type);
            }
            return "Эффект " + id + " снят с " + name;
        }
        return offline(name, view -> {
            List<String> lines = new ArrayList<>(OfflineItems.effectLines(view));
            lines.removeIf(line -> line.startsWith("minecraft:" + id + " ") || line.startsWith(id + " "));
            OfflineItems.writeEffects(view, lines);
            OfflineItems.saveTag(view);
            return "Эффект " + id + " снимется с " + name + " при входе";
        });
    }

    public static String take(Player admin, String name, boolean ender, int slot) {
        ItemStack stack = item(name, ender, slot);
        if (stack == null || stack.getType().isAir()) {
            return "Слот пуст.";
        }
        if (!fits(admin, stack)) {
            return "В инвентаре нет места.";
        }
        admin.getInventory().addItem(stack.clone());
        setItem(name, ender, slot, null);
        return "Предмет забран у " + name;
    }

    public static String put(Player admin, String name, boolean ender, int slot) {
        ItemStack hand = admin.getInventory().getItemInMainHand();
        if (hand == null || hand.getType().isAir()) {
            return "Возьмите предмет в руку.";
        }
        ItemStack previous = item(name, ender, slot);
        setItem(name, ender, slot, hand.clone());
        admin.getInventory().setItemInMainHand(previous == null || previous.getType().isAir() ? null : previous.clone());
        return previous == null || previous.getType().isAir()
                ? "Предмет положен " + name
                : "Предметы обменены с " + name;
    }

    private static String onlineText(Player player, boolean ender) {
        StringBuilder text = new StringBuilder("ok\n");
        text.append("name ").append(player.getName()).append('\n');
        text.append("hearts ").append(trim(player.getHealth() / 2.0D)).append('\n');
        text.append("max ").append(trim(maxHealth(player) / 2.0D)).append('\n');
        text.append("food ").append(player.getFoodLevel()).append('\n');
        AttributeInstance armor = player.getAttribute(Attribute.ARMOR);
        text.append("armor ").append(armor == null ? 0 : (int) Math.round(armor.getValue())).append('\n');
        text.append("walk ").append(trim(Math.max(1.0D, Math.min(10.0D, player.getWalkSpeed() / 0.2D)))).append('\n');
        text.append("fly ").append(trim(Math.max(1.0D, Math.min(10.0D, player.getFlySpeed() * 10.0D)))).append('\n');
        for (PotionEffect effect : player.getActivePotionEffects()) {
            NamespacedKey key = effect.getType().getKey();
            int seconds = effect.getDuration() < 0 || effect.isInfinite() ? -1 : effect.getDuration() / 20;
            text.append("effect ").append(key.getKey()).append(' ').append(seconds).append(' ')
                    .append(effect.getAmplifier() + 1).append('\n');
        }
        if (ender) {
            for (int slot = 0; slot < player.getEnderChest().getSize(); slot++) {
                appendItem(text, slot, player.getEnderChest().getItem(slot));
            }
        } else {
            PlayerInventory inventory = player.getInventory();
            for (int slot = 0; slot <= 40; slot++) {
                appendItem(text, slot, inventory.getItem(slot));
            }
        }
        for (Attribute attribute : Registry.ATTRIBUTE) {
            AttributeInstance instance = player.getAttribute(attribute);
            if (instance == null) {
                continue;
            }
            text.append("attr ").append(attribute.getKey()).append(' ')
                    .append(trim(instance.getBaseValue())).append(' ')
                    .append(trim(instance.getValue())).append('\n');
        }
        return text.toString();
    }

    public static String describe(org.bukkit.entity.Player admin, String name, boolean ender, boolean selfEnder) {
        return attachSelf(admin, text(name, ender), selfEnder);
    }

    public static String attachSelf(org.bukkit.entity.Player admin, String body, boolean selfEnder) {
        if (admin == null || body == null || !body.startsWith("ok")) {
            return body == null ? "" : body;
        }
        StringBuilder extra = new StringBuilder(body);
        if (!extra.toString().endsWith("\n")) {
            extra.append('\n');
        }
        if (selfEnder) {
            for (int slot = 0; slot < admin.getEnderChest().getSize(); slot++) {
                appendNamed(extra, "self", slot, admin.getEnderChest().getItem(slot));
            }
        } else {
            for (int slot = 0; slot <= 40; slot++) {
                appendNamed(extra, "self", slot, admin.getInventory().getItem(slot));
            }
        }
        Hold held = HOLD.get(admin.getUniqueId());
        if (held != null && held.stack != null && !held.stack.getType().isAir() && held.stack.getAmount() > 0) {
            extra.append("hold ").append(held.stack.getType().getKey()).append(' ').append(held.stack.getAmount()).append('\n');
        } else {
            extra.append("hold none\n");
        }
        appendEdit(extra, EDIT.get(admin.getUniqueId()));
        return extra.toString();
    }

    public static ItemStack lift(org.bukkit.entity.Player admin, String target, String container, int slot) {
        ItemStack stack = fetch(admin, target, container, slot);
        if (stack == null || stack.getType().isAir()) {
            return null;
        }
        ItemStack copy = stack.clone();
        put(admin, target, container, slot, null);
        return copy;
    }

    public static ItemStack swapIn(org.bukkit.entity.Player admin, String target, String container, int slot, ItemStack incoming) {
        ItemStack previous = fetch(admin, target, container, slot);
        put(admin, target, container, slot, incoming);
        if (previous == null || previous.getType().isAir()) {
            return null;
        }
        return previous.clone();
    }

    public static void hold(org.bukkit.entity.Player admin, String target, String container, int slot, ItemStack stack) {
        if (stack == null || stack.getType().isAir()) {
            HOLD.remove(admin.getUniqueId());
            return;
        }
        HOLD.put(admin.getUniqueId(), new Hold(target, container, slot, stack));
    }

    public static ItemStack takeHold(org.bukkit.entity.Player admin) {
        Hold held = HOLD.remove(admin.getUniqueId());
        return held == null ? null : held.stack;
    }

    public static String pack(ItemStack stack) {
        if (stack == null || stack.getType().isAir()) {
            return "";
        }
        return java.util.Base64.getEncoder().encodeToString(stack.serializeAsBytes());
    }

    public static ItemStack unpack(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return ItemStack.deserializeBytes(java.util.Base64.getDecoder().decode(raw));
    }

    private static String offlineText(String name, OfflineItems.FileView view, boolean ender) throws IOException {
        StringBuilder text = new StringBuilder("ok\n");
        text.append("name ").append(name).append('\n');
        double health = OfflineItems.tagNumber(view, "Health", 20.0D) / 2.0D;
        int boost = boostHearts(OfflineItems.effectLines(view));
        double max = OfflineItems.attributeBase(view, "minecraft:max_health", 20.0D) / 2.0D + boost;
        text.append("hearts ").append(trim(health)).append('\n');
        text.append("max ").append(trim(Math.max(1.0D, max))).append('\n');
        text.append("food ").append(OfflineItems.tagInt(view, "foodLevel", 20)).append('\n');
        text.append("armor ").append((int) Math.round(OfflineItems.attributeBase(view, "minecraft:armor", 0.0D) + wornArmor(view))).append('\n');
        for (String line : OfflineItems.effectLines(view)) {
            String[] parts = line.split(" ");
            if (parts.length < 3) {
                continue;
            }
            int duration = Integer.parseInt(parts[1]);
            int seconds = duration < 0 ? -1 : duration / 20;
            int level = Integer.parseInt(parts[2]) + 1;
            text.append("effect ").append(effectId(parts[0])).append(' ').append(seconds).append(' ').append(level).append('\n');
        }
        if (ender) {
            for (int slot = 0; slot < 27; slot++) {
                appendItem(text, slot, view.enderAt(slot));
            }
        } else {
            for (int slot = 0; slot <= 40; slot++) {
                appendItem(text, slot, view.at(slot));
            }
        }
        return text.toString();
    }

    private static void appendItem(StringBuilder text, int slot, ItemStack stack) {
        if (stack == null || stack.getType().isAir() || stack.getAmount() <= 0) {
            return;
        }
        text.append("item ").append(slot).append(' ').append(stack.getType().getKey()).append(' ').append(stack.getAmount()).append('\n');
    }

    private static void appendNamed(StringBuilder text, String prefix, int slot, ItemStack stack) {
        if (stack == null || stack.getType().isAir() || stack.getAmount() <= 0) {
            return;
        }
        text.append(prefix).append(' ').append(slot).append(' ').append(stack.getType().getKey()).append(' ').append(stack.getAmount()).append('\n');
    }

    private static ItemStack item(String name, boolean ender, int slot) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            return ender ? online.getEnderChest().getItem(slot) : online.getInventory().getItem(slot);
        }
        try {
            java.util.UUID id = OfflineItems.findId(name);
            if (id == null) {
                return null;
            }
            OfflineItems.FileView view = OfflineItems.open(id);
            return ender ? view.enderAt(slot) : view.at(slot);
        } catch (IOException exception) {
            return null;
        }
    }

    private static void setItem(String name, boolean ender, int slot, ItemStack stack) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            if (ender) {
                if (slot >= 0 && slot < online.getEnderChest().getSize()) {
                    online.getEnderChest().setItem(slot, stack);
                }
            } else if (slot >= 0 && slot <= 40) {
                online.getInventory().setItem(slot, stack);
            }
            return;
        }
        try {
            java.util.UUID id = OfflineItems.findId(name);
            if (id == null) {
                return;
            }
            OfflineItems.FileView view = OfflineItems.open(id);
            if (ender) {
                view.enderSet(slot, stack);
            } else {
                view.set(slot, stack);
            }
            OfflineItems.saveHeld(view, ender);
        } catch (IOException exception) {
            Bukkit.getLogger().warning("EXFA slot was not saved: " + exception.getMessage());
        }
    }

    private static boolean fits(Player admin, ItemStack stack) {
        int need = stack.getAmount();
        int max = Math.max(1, stack.getMaxStackSize());
        for (ItemStack slot : admin.getInventory().getStorageContents()) {
            if (slot == null || slot.getType().isAir()) {
                need -= max;
            } else if (slot.isSimilar(stack)) {
                need -= max - slot.getAmount();
            }
            if (need <= 0) {
                return true;
            }
        }
        return false;
    }

    private static int wornArmor(OfflineItems.FileView view) {
        return armorOf(view.at(39)) + armorOf(view.at(38)) + armorOf(view.at(37)) + armorOf(view.at(36));
    }

    private static int armorOf(ItemStack stack) {
        if (stack == null || stack.getType().isAir()) {
            return 0;
        }
        Material type = stack.getType();
        String name = type.name();
        boolean helmet = name.endsWith("_HELMET") || type == Material.TURTLE_HELMET;
        boolean chest = name.endsWith("_CHESTPLATE");
        boolean legs = name.endsWith("_LEGGINGS");
        boolean boots = name.endsWith("_BOOTS");
        if (!helmet && !chest && !legs && !boots) {
            return 0;
        }
        if (type == Material.TURTLE_HELMET) {
            return 2;
        }
        if (name.startsWith("LEATHER_")) {
            return helmet ? 1 : chest ? 3 : legs ? 2 : 1;
        }
        if (name.startsWith("CHAINMAIL_")) {
            return helmet ? 2 : chest ? 5 : legs ? 4 : 1;
        }
        if (name.startsWith("IRON_")) {
            return helmet ? 2 : chest ? 6 : legs ? 5 : 2;
        }
        if (name.startsWith("GOLDEN_")) {
            return helmet ? 2 : chest ? 5 : legs ? 3 : 1;
        }
        if (name.startsWith("DIAMOND_") || name.startsWith("NETHERITE_")) {
            return helmet ? 3 : chest ? 8 : legs ? 6 : 3;
        }
        return 0;
    }

    private static int boostHearts(List<String> lines) {
        for (String line : lines) {
            String[] parts = line.split(" ");
            if (parts.length >= 3 && effectId(parts[0]).equals("health_boost")) {
                return (Integer.parseInt(parts[2]) + 1) * 2;
            }
        }
        return 0;
    }

    private static PotionEffectType effect(String id) {
        NamespacedKey key = NamespacedKey.minecraft(id);
        return Registry.POTION_EFFECT_TYPE.get(key);
    }

    private static String effectId(String raw) {
        String id = raw.toLowerCase(Locale.ROOT);
        int colon = id.indexOf(':');
        return colon >= 0 ? id.substring(colon + 1) : id;
    }

    private static String trim(double value) {
        if (Math.abs(value - Math.rint(value)) < 0.05D) {
            return Integer.toString((int) Math.rint(value));
        }
        return String.format(Locale.US, "%.1f", value);
    }

    public static String pick(org.bukkit.entity.Player admin, String target, String container, int slot, boolean half) {
        if (HOLD.containsKey(admin.getUniqueId())) {
            return "Сначала положите взятый предмет.";
        }
        ItemStack stack = fetch(admin, target, container, slot);
        if (stack == null || stack.getType().isAir()) {
            return "Слот пуст.";
        }
        int amount = half ? Math.max(1, (stack.getAmount() + 1) / 2) : stack.getAmount();
        ItemStack taken = stack.clone();
        taken.setAmount(amount);
        int left = stack.getAmount() - amount;
        put(admin, target, container, slot, left <= 0 ? null : withAmount(stack, left));
        HOLD.put(admin.getUniqueId(), new Hold(target, container, slot, taken));
        return "Взято " + amount + " " + taken.getType().getKey();
    }

    public static String place(org.bukkit.entity.Player admin, String target, String container, int slot, boolean one) {
        Hold hold = HOLD.get(admin.getUniqueId());
        if (hold == null || hold.stack.getAmount() <= 0) {
            HOLD.remove(admin.getUniqueId());
            return "Нечего класть.";
        }
        int move = Math.min(one ? 1 : hold.stack.getAmount(), hold.stack.getAmount());
        ItemStack dest = fetch(admin, target, container, slot);
        if (dest == null || dest.getType().isAir()) {
            put(admin, target, container, slot, withAmount(hold.stack, move));
            hold.stack.setAmount(hold.stack.getAmount() - move);
        } else if (dest.isSimilar(hold.stack)) {
            int room = dest.getMaxStackSize() - dest.getAmount();
            int moved = Math.min(room, move);
            if (moved <= 0) {
                return swap(admin, target, container, slot, hold, dest);
            }
            put(admin, target, container, slot, withAmount(dest, dest.getAmount() + moved));
            hold.stack.setAmount(hold.stack.getAmount() - moved);
        } else if (!one) {
            return swap(admin, target, container, slot, hold, dest);
        } else {
            return "В слоте другой предмет.";
        }
        if (hold.stack.getAmount() <= 0) {
            HOLD.remove(admin.getUniqueId());
        }
        return "Предмет переложен.";
    }

    public static String shift(org.bukkit.entity.Player admin, String target, String from, int slot, String to) {
        ItemStack stack = fetch(admin, target, from, slot);
        if (stack == null || stack.getType().isAir()) {
            return "Слот пуст.";
        }
        int limit = "ender".equals(to) ? 26 : 40;
        int dest = -1;
        for (int index = 0; index <= limit; index++) {
            ItemStack there = fetch(admin, target, to, index);
            if (there != null && there.isSimilar(stack) && there.getAmount() < there.getMaxStackSize()) {
                dest = index;
                break;
            }
        }
        if (dest < 0) {
            for (int index = 0; index <= limit; index++) {
                ItemStack there = fetch(admin, target, to, index);
                if (there == null || there.getType().isAir()) {
                    dest = index;
                    break;
                }
            }
        }
        if (dest < 0) {
            return "Во втором инвентаре нет места.";
        }
        ItemStack moving = stack.clone();
        put(admin, target, from, slot, null);
        ItemStack there = fetch(admin, target, to, dest);
        if (there == null || there.getType().isAir()) {
            put(admin, target, to, dest, moving);
        } else {
            int room = there.getMaxStackSize() - there.getAmount();
            int moved = Math.min(room, moving.getAmount());
            put(admin, target, to, dest, withAmount(there, there.getAmount() + moved));
            if (moving.getAmount() > moved) {
                put(admin, target, from, slot, withAmount(moving, moving.getAmount() - moved));
            }
        }
        return "Предмет перенесён.";
    }

    public static void refund(org.bukkit.entity.Player admin) {
        ItemStack editing = EDIT.remove(admin.getUniqueId());
        if (editing != null && !editing.getType().isAir()) {
            admin.getInventory().addItem(editing);
        }
        Hold hold = HOLD.remove(admin.getUniqueId());
        if (hold == null) {
            return;
        }
        ItemStack back = fetch(admin, hold.target, hold.container, hold.slot);
        if (back == null || back.getType().isAir()) {
            put(admin, hold.target, hold.container, hold.slot, hold.stack);
            return;
        }
        admin.getInventory().addItem(hold.stack);
    }

    public static String meta(org.bukkit.entity.Player admin, String target, String container, int slot, String mode, String value) {
        ItemStack stack = fetch(admin, target, container, slot);
        if (stack == null || stack.getType().isAir()) {
            return "Слот пуст.";
        }
        if ("snbt".equals(mode)) {
            String result = applySnbt(stack, value);
            put(admin, target, container, slot, stack);
            return result;
        }
        org.bukkit.inventory.meta.ItemMeta itemMeta = stack.getItemMeta();
        if (itemMeta == null) {
            return "У предмета нет меты.";
        }
        var serializer = net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer.legacyAmpersand();
        boolean clear = value == null || value.isBlank() || "~".equals(value);
        if ("name".equals(mode)) {
            itemMeta.displayName(clear ? null : serializer.deserialize(value));
        } else if ("lore".equals(mode)) {
            if (clear) {
                itemMeta.lore(null);
            } else {
                itemMeta.lore(java.util.Arrays.stream(value.split("\\|")).map(serializer::deserialize).toList());
            }
        } else {
            return "Режим: name, lore или snbt.";
        }
        stack.setItemMeta(itemMeta);
        put(admin, target, container, slot, stack);
        return "Предмет изменён.";
    }

    public static String attribute(String name, String key, Double value, boolean reset) {
        org.bukkit.entity.Player player = org.bukkit.Bukkit.getPlayerExact(name);
        if (player == null) {
            return "Игрок не в сети.";
        }
        org.bukkit.NamespacedKey parsed = key.contains(":")
                ? org.bukkit.NamespacedKey.fromString(key)
                : org.bukkit.NamespacedKey.minecraft(key);
        org.bukkit.attribute.Attribute attribute = parsed == null ? null : org.bukkit.Registry.ATTRIBUTE.get(parsed);
        if (attribute == null) {
            return "Нет атрибута " + key;
        }
        org.bukkit.attribute.AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) {
            return "У игрока нет атрибута " + key;
        }
        if (reset) {
            instance.setBaseValue(instance.getDefaultValue());
            return "Атрибут сброшен: " + attribute.getKey();
        }
        instance.setBaseValue(value);
        return attribute.getKey() + " = " + trim(value);
    }

    private static String applySnbt(ItemStack stack, String snbt) {
        try {
            Class<?> parser = Class.forName("net.minecraft.nbt.TagParser");
            Object tag = parser.getMethod("parseCompoundFully", String.class).invoke(null, snbt);
            Class<?> craft = Class.forName("org.bukkit.craftbukkit.inventory.CraftItemStack");
            Class<?> nmsItem = Class.forName("net.minecraft.world.item.ItemStack");
            Object nms = craft.getMethod("asNMSCopy", ItemStack.class).invoke(null, stack);
            java.lang.reflect.Method apply = null;
            for (java.lang.reflect.Method method : nms.getClass().getMethods()) {
                if ("applyComponents".equals(method.getName()) && method.getParameterCount() == 1) {
                    apply = method;
                    break;
                }
            }
            if (apply == null) {
                return "SNBT прочитан, но сервер не принял applyComponents. Название и lore применяются отдельно.";
            }
            apply.invoke(nms, tag);
            ItemStack updated = (ItemStack) craft.getMethod("asBukkitCopy", nmsItem).invoke(null, nms);
            if (updated.getItemMeta() != null) {
                stack.setItemMeta(updated.getItemMeta());
            }
            return "NBT применён.";
        } catch (ReflectiveOperationException exception) {
            Throwable cause = exception.getCause() == null ? exception : exception.getCause();
            return "NBT не применён: " + cause.getMessage();
        }
    }

    private static ItemStack withAmount(ItemStack stack, int amount) {
        ItemStack copy = stack.clone();
        copy.setAmount(amount);
        return copy;
    }

    private static ItemStack fetch(org.bukkit.entity.Player admin, String target, String container, int slot) {
        if ("edit".equals(container)) {
            return EDIT.get(admin.getUniqueId());
        }
        if ("selfender".equals(container)) {
            return admin.getEnderChest().getItem(slot);
        }
        if ("self".equals(container)) {
            return admin.getInventory().getItem(slot);
        }
        return item(target, "ender".equals(container), slot);
    }

    private static void put(org.bukkit.entity.Player admin, String target, String container, int slot, ItemStack stack) {
        if ("edit".equals(container)) {
            if (stack == null || stack.getType().isAir()) {
                EDIT.remove(admin.getUniqueId());
            } else {
                EDIT.put(admin.getUniqueId(), stack.clone());
            }
            return;
        }
        if ("selfender".equals(container)) {
            if (slot >= 0 && slot < admin.getEnderChest().getSize()) {
                admin.getEnderChest().setItem(slot, stack);
            }
            return;
        }
        if ("self".equals(container)) {
            admin.getInventory().setItem(slot, stack);
            return;
        }
        setItem(target, "ender".equals(container), slot, stack);
    }

    private static void appendEdit(StringBuilder text, ItemStack stack) {
        if (stack == null || stack.getType().isAir()) {
            text.append("edit none\n");
            return;
        }
        text.append("edit ").append(stack.getType().getKey()).append(' ').append(stack.getAmount()).append('\n');
        var serializer = net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer.legacyAmpersand();
        org.bukkit.inventory.meta.ItemMeta meta = stack.getItemMeta();
        String display = "";
        String lore = "";
        if (meta != null && meta.displayName() != null) {
            display = serializer.serialize(meta.displayName()).replace('\n', ' ');
        }
        if (display.isBlank()) {
            String key = stack.getType().getKey().getKey();
            display = key;
        }
        if (meta != null && meta.lore() != null) {
            lore = meta.lore().stream().map(serializer::serialize).reduce((left, right) -> left + "|" + right).orElse("").replace('\n', ' ');
        }
        text.append("editname ").append(display).append('\n');
        text.append("editlore ").append(lore).append('\n');
        text.append("editsnbt\n");
    }

    private static String swap(org.bukkit.entity.Player admin, String target, String container, int slot, Hold hold, ItemStack dest) {
        ItemStack previous = dest.clone();
        put(admin, target, container, slot, hold.stack.clone());
        HOLD.put(admin.getUniqueId(), new Hold(hold.target, hold.container, hold.slot, previous));
        return "Предметы обменены.";
    }

    private static final java.util.Map<java.util.UUID, Hold> HOLD = new java.util.HashMap<>();
    private static final java.util.Map<java.util.UUID, ItemStack> EDIT = new java.util.HashMap<>();

    private record Hold(String target, String container, int slot, ItemStack stack) {
    }

    private static String offline(String name, Edit edit) {
        java.util.UUID id = OfflineItems.findId(name);
        if (id == null) {
            return "Игрок " + name + " не найден.";
        }
        try {
            return edit.apply(OfflineItems.open(id));
        } catch (IOException exception) {
            return "Не удалось: " + exception.getMessage();
        }
    }

    @FunctionalInterface
    private interface Edit {
        String apply(OfflineItems.FileView view) throws IOException;
    }
}
