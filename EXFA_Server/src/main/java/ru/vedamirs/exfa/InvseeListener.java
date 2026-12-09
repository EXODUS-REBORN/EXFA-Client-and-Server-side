package ru.vedamirs.exfa;

import java.io.IOException;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.Material;

public final class InvseeListener implements Listener {
    private final ExfaPlugin plugin;

    public InvseeListener(ExfaPlugin plugin) {
        this.plugin = plugin;
    }

    public static void open(ExfaPlugin plugin, Player admin, Player target) {
        Holder holder = new Holder(target);
        Inventory inventory = Bukkit.createInventory(holder, 54, Component.text("Инвентарь " + target.getName()));
        holder.inventory = inventory;
        fill(target, inventory);
        admin.openInventory(inventory);
    }

    public static void openOffline(ExfaPlugin plugin, Player admin, OfflineItems.FileView view) {
        Holder holder = new Holder(view, false);
        Inventory inventory = Bukkit.createInventory(holder, 54, Component.text("Инвентарь " + name(view)));
        holder.inventory = inventory;
        ItemStack[] contents = view.contents();
        for (int slot = 0; slot < 27; slot++) {
            inventory.setItem(slot, copy(contents[slot + 9]));
        }
        for (int slot = 0; slot < 9; slot++) {
            inventory.setItem(27 + slot, copy(contents[slot]));
        }
        inventory.setItem(36, copy(view.helmet()));
        inventory.setItem(37, copy(view.chestplate()));
        inventory.setItem(38, copy(view.leggings()));
        inventory.setItem(39, copy(view.boots()));
        inventory.setItem(40, copy(view.offhand()));
        fillGlass(inventory);
        admin.openInventory(inventory);
    }

    public static void openOfflineEnder(ExfaPlugin plugin, Player admin, OfflineItems.FileView view) {
        Holder holder = new Holder(view, true);
        Inventory inventory = Bukkit.createInventory(holder, 27, Component.text("Эндер " + name(view)));
        holder.inventory = inventory;
        ItemStack[] ender = view.ender();
        for (int slot = 0; slot < 27; slot++) {
            inventory.setItem(slot, copy(ender[slot]));
        }
        admin.openInventory(inventory);
    }

    private static String name(OfflineItems.FileView view) {
        String found = Bukkit.getOfflinePlayer(view.id()).getName();
        return found == null ? "игрока" : found;
    }

    private static ItemStack copy(ItemStack stack) {
        return stack == null ? null : stack.clone();
    }

    private static void fill(Player target, Inventory inventory) {
        PlayerInventory items = target.getInventory();
        for (int slot = 0; slot < 27; slot++) {
            inventory.setItem(slot, items.getItem(slot + 9));
        }
        for (int slot = 0; slot < 9; slot++) {
            inventory.setItem(27 + slot, items.getItem(slot));
        }
        inventory.setItem(36, items.getHelmet());
        inventory.setItem(37, items.getChestplate());
        inventory.setItem(38, items.getLeggings());
        inventory.setItem(39, items.getBoots());
        inventory.setItem(40, items.getItemInOffHand());
        fillGlass(inventory);
    }

    private static void fillGlass(Inventory inventory) {
        ItemStack filler = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta meta = filler.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(" ");
            filler.setItemMeta(meta);
        }
        for (int slot = 41; slot < 54; slot++) {
            inventory.setItem(slot, filler);
        }
    }

    private void push(Holder holder) {
        if (holder.inventory == null) {
            return;
        }
        if (holder.view != null) {
            try {
                if (holder.ender) {
                    ItemStack[] ender = new ItemStack[27];
                    for (int slot = 0; slot < 27; slot++) {
                        ender[slot] = clean(holder.inventory.getItem(slot));
                    }
                    OfflineItems.saveEnder(holder.view, ender);
                } else {
                    ItemStack[] contents = new ItemStack[36];
                    Inventory inventory = holder.inventory;
                    for (int slot = 0; slot < 27; slot++) {
                        contents[slot + 9] = clean(inventory.getItem(slot));
                    }
                    for (int slot = 0; slot < 9; slot++) {
                        contents[slot] = clean(inventory.getItem(27 + slot));
                    }
                    OfflineItems.saveMain(
                            holder.view,
                            contents,
                            clean(inventory.getItem(36)),
                            clean(inventory.getItem(37)),
                            clean(inventory.getItem(38)),
                            clean(inventory.getItem(39)),
                            clean(inventory.getItem(40))
                    );
                }
            } catch (IOException exception) {
                plugin.getLogger().warning("Could not save an offline inventory: " + exception.getMessage());
            }
            return;
        }
        Player target = Bukkit.getPlayer(holder.target);
        if (target == null) {
            return;
        }
        PlayerInventory items = target.getInventory();
        Inventory inventory = holder.inventory;
        for (int slot = 0; slot < 27; slot++) {
            items.setItem(slot + 9, clean(inventory.getItem(slot)));
        }
        for (int slot = 0; slot < 9; slot++) {
            items.setItem(slot, clean(inventory.getItem(27 + slot)));
        }
        items.setHelmet(clean(inventory.getItem(36)));
        items.setChestplate(clean(inventory.getItem(37)));
        items.setLeggings(clean(inventory.getItem(38)));
        items.setBoots(clean(inventory.getItem(39)));
        items.setItemInOffHand(clean(inventory.getItem(40)));
    }

    private static ItemStack clean(ItemStack stack) {
        if (stack == null || stack.getType() == Material.GRAY_STAINED_GLASS_PANE) {
            return null;
        }
        return stack.clone();
    }

    private static boolean locked(int slot) {
        return slot >= 41 && slot < 54;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof Holder holder)) {
            return;
        }
        if (event.getClickedInventory() == event.getView().getTopInventory() && locked(event.getSlot())) {
            event.setCancelled(true);
            return;
        }
        Bukkit.getScheduler().runTask(plugin, () -> push(holder));
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof Holder holder)) {
            return;
        }
        for (int slot : event.getRawSlots()) {
            if (slot < 54 && locked(slot)) {
                event.setCancelled(true);
                return;
            }
        }
        Bukkit.getScheduler().runTask(plugin, () -> push(holder));
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (event.getInventory().getHolder() instanceof Holder holder) {
            push(holder);
        }
    }

    private static final class Holder implements InventoryHolder {
        private final UUID target;
        private final OfflineItems.FileView view;
        private final boolean ender;
        private Inventory inventory;

        private Holder(Player player) {
            this.target = player.getUniqueId();
            this.view = null;
            this.ender = false;
        }

        private Holder(OfflineItems.FileView view, boolean ender) {
            this.target = view.id();
            this.view = view;
            this.ender = ender;
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }
}
