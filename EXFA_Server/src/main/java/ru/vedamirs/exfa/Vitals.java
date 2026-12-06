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
                double extra = online.getMaxHealth() - max.getBaseValue();
                max.setBaseValue(Math.max(1.0D, maxHearts * 2.0D - extra));
            }
            online.setHealth(Math.min(hearts * 2.0D, online.getMaxHealth()));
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
            online.addPotionEffect(new PotionEffect(type, duration, amplifier, false, true, true), true);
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
        text.append("max ").append(trim(player.getMaxHealth() / 2.0D)).append('\n');
        text.append("food ").append(player.getFoodLevel()).append('\n');
        AttributeInstance armor = player.getAttribute(Attribute.ARMOR);
        text.append("armor ").append(armor == null ? 0 : (int) Math.round(armor.getValue())).append('\n');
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
        return text.toString();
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
