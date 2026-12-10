package ru.vedamirs.exfa;

import com.destroystokyo.paper.event.server.ServerTickStartEvent;
import io.papermc.paper.event.player.AsyncChatEvent;
import io.papermc.paper.event.player.PlayerFailMoveEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.vehicle.VehicleEnterEvent;

public final class ProtectionListener implements Listener {
    private final ExfaPlugin plugin;

    public ProtectionListener(ExfaPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        plugin.hideVanishedFrom(event.getPlayer());
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (event.getPlayer().isOnline()) {
                SiteChannel.send(plugin, event.getPlayer());
            }
        }, 40L);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        plugin.clearStun(event.getPlayer());
        plugin.clearNoclip(event.getPlayer());
    }

    @EventHandler
    public void onTickStart(ServerTickStartEvent event) {
        plugin.tickNoclip();
    }

    @EventHandler
    public void onFailMove(PlayerFailMoveEvent event) {
        if (!plugin.noclip(event.getPlayer()) || !event.getPlayer().isFlying()) {
            return;
        }
        PlayerFailMoveEvent.FailReason reason = event.getFailReason();
        if (reason == PlayerFailMoveEvent.FailReason.CLIPPED_INTO_BLOCK
                || reason == PlayerFailMoveEvent.FailReason.MOVED_WRONGLY
                || reason == PlayerFailMoveEvent.FailReason.MOVED_TOO_QUICKLY) {
            event.setAllowed(true);
            event.setLogWarning(false);
            event.getPlayer().setNoPhysics(true);
        }
    }

    @EventHandler
    public void onDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player) || !plugin.noclip(player)) {
            return;
        }
        EntityDamageEvent.DamageCause cause = event.getCause();
        if (cause == EntityDamageEvent.DamageCause.SUFFOCATION
                || cause == EntityDamageEvent.DamageCause.FALL
                || cause == EntityDamageEvent.DamageCause.FLY_INTO_WALL) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        if (plugin.muted(player)) {
            event.setCancelled(true);
            player.sendMessage("Вы заглушены.");
            return;
        }
        String text = PlainTextComponentSerializer.plainText().serialize(event.message());
        String line = player.getName() + ": " + text;
        for (Player online : player.getServer().getOnlinePlayers()) {
            if (online.equals(player) || !plugin.spy(online)) {
                continue;
            }
            online.sendMessage("[spy] " + line);
        }
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        if (!plugin.stunned(event.getPlayer())) {
            return;
        }
        Location from = event.getFrom();
        Location to = event.getTo();
        if (to == null || sameSpot(from, to)) {
            return;
        }
        Location stay = from.clone();
        stay.setYaw(to.getYaw());
        stay.setPitch(to.getPitch());
        event.setTo(stay);
    }

    @EventHandler
    public void onTeleport(PlayerTeleportEvent event) {
        if (!plugin.stunned(event.getPlayer())) {
            return;
        }
        PlayerTeleportEvent.TeleportCause cause = event.getCause();
        if (cause == PlayerTeleportEvent.TeleportCause.ENDER_PEARL
                || cause == PlayerTeleportEvent.TeleportCause.CONSUMABLE_EFFECT) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onVehicle(VehicleEnterEvent event) {
        if (event.getEntered() instanceof Player player && plugin.stunned(player)) {
            event.setCancelled(true);
        }
    }

    private static boolean sameSpot(Location from, Location to) {
        return from.getX() == to.getX() && from.getY() == to.getY() && from.getZ() == to.getZ();
    }
}
