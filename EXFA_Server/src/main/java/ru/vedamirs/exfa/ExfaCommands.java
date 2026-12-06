package ru.vedamirs.exfa;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.OptionalLong;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public final class ExfaCommands implements CommandExecutor, TabCompleter {
    private final ExfaPlugin plugin;

    public ExfaCommands(ExfaPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player admin)) {
            sender.sendMessage("Эту команду может выполнить только игрок.");
            return true;
        }
        try {
            return switch (command.getName().toLowerCase(Locale.ROOT)) {
                case "exfa" -> help(admin);
                case "tp" -> tp(admin, args);
                case "tphere" -> tphere(admin, args);
                case "back" -> back(admin, args);
                case "invsee" -> invsee(admin, args);
                case "endersee" -> ender(admin, args);
                case "heal" -> heal(admin, args);
                case "feed" -> feed(admin, args);
                case "god" -> god(admin, args);
                case "fly" -> fly(admin, args);
                case "speed" -> speed(admin, args);
                case "give" -> give(admin, args);
                case "kick" -> kick(admin, args);
                case "mute" -> mute(admin, args);
                case "unmute" -> unmute(admin, args);
                case "spy" -> spy(admin);
                case "spectate" -> spectate(admin, args);
                case "warn" -> warn(admin, args);
                case "warns" -> warns(admin, args);
                case "tempban" -> tempban(admin, args);
                case "ban" -> ban(admin, args);
                case "unban" -> unban(admin, args);
                case "vanish" -> vanish(admin, args);
                case "stun" -> stun(admin, args);
                case "warp" -> warp(admin, args);
                case "vital" -> vital(admin, args);
                default -> false;
            };
        } catch (IllegalArgumentException exception) {
            admin.sendMessage("Неверное время. Пример: 30m, 2h, 1d.");
            return true;
        }
    }

    private boolean help(Player admin) {
        admin.sendMessage("EXFA: /tp /tphere /back /heal /feed /god /fly /vanish");
        admin.sendMessage("EXFA: /speed <1-10> [игрок], /speed fly <1-10> [игрок]");
        admin.sendMessage("EXFA: /exfa:spectate /exfa:spy /exfa:invsee /exfa:endersee /exfa:give /exfa:kick");
        admin.sendMessage("EXFA: /exfa:tempban /exfa:ban /exfa:unban /exfa:stun /exfa:warp. Права: exfa.* через LuckPerms.");
        admin.sendMessage("EXFA: /exfa:vital health|food|armor|effect|slot");
        return true;
    }

    private boolean tp(Player admin, String[] args) {
        if (args.length == 1) {
            Player target = Bukkit.getPlayerExact(args[0]);
            if (target != null) {
                plugin.remember(admin);
                admin.teleport(target.getLocation());
                admin.sendMessage("Телепорт к " + target.getName());
                return true;
            }
            java.util.UUID id = OfflineItems.findId(args[0]);
            if (id == null) {
                admin.sendMessage("Игрок " + args[0] + " не найден.");
                return true;
            }
            try {
                plugin.remember(admin);
                admin.teleport(OfflineItems.readLocation(id));
                admin.sendMessage("Телепорт к последней точке " + args[0]);
            } catch (java.io.IOException exception) {
                admin.sendMessage("Не удалось: " + exception.getMessage());
            }
            return true;
        }
        if (args.length == 2) {
            Player who = need(admin, args[0]);
            Player to = need(admin, args[1]);
            if (who == null || to == null) {
                return true;
            }
            plugin.remember(who);
            who.teleport(to.getLocation());
            admin.sendMessage(who.getName() + " перемещён к " + to.getName());
            return true;
        }
        if (args.length == 3) {
            double x = Double.parseDouble(args[0]);
            double y = Double.parseDouble(args[1]);
            double z = Double.parseDouble(args[2]);
            plugin.remember(admin);
            admin.teleport(new Location(admin.getWorld(), x, y, z, admin.getYaw(), admin.getPitch()));
            admin.sendMessage("Телепорт на координаты.");
            return true;
        }
        admin.sendMessage("Использование: /tp <игрок> [куда] или /tp <x> <y> <z>");
        return true;
    }

    private boolean tphere(Player admin, String[] args) {
        if (args.length < 1) {
            admin.sendMessage("Использование: /tphere <игрок>");
            return true;
        }
        for (String name : args) {
            Player target = Bukkit.getPlayerExact(name);
            if (target != null) {
                plugin.remember(target);
                target.teleport(admin.getLocation());
                admin.sendMessage(target.getName() + " телепортирован к вам.");
                continue;
            }
            java.util.UUID id = OfflineItems.findId(name);
            if (id == null) {
                admin.sendMessage("Игрок " + name + " не найден.");
                continue;
            }
            try {
                OfflineItems.writeLocation(id, admin.getLocation());
                admin.sendMessage(name + " появится у вас при следующем входе.");
            } catch (java.io.IOException exception) {
                admin.sendMessage(name + ": " + exception.getMessage());
            }
        }
        return true;
    }

    private boolean spectate(Player admin, String[] args) {
        if (args.length != 1) {
            admin.sendMessage("Использование: /spectate <игрок>");
            return true;
        }
        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null) {
            admin.sendMessage("Игрок " + args[0] + " не в сети.");
            return true;
        }
        if (target.equals(admin)) {
            admin.sendMessage("Нельзя войти в самого себя.");
            return true;
        }
        plugin.remember(admin);
        admin.setGameMode(org.bukkit.GameMode.SPECTATOR);
        admin.teleport(target.getLocation());
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (admin.isOnline() && target.isOnline() && admin.getGameMode() == org.bukkit.GameMode.SPECTATOR) {
                admin.setSpectatorTarget(target);
            }
        });
        admin.sendMessage("Наблюдение за " + target.getName());
        return true;
    }

    private boolean back(Player admin, String[] args) {
        Player target = args.length == 0 ? admin : need(admin, args[0]);
        if (target == null) {
            return true;
        }
        if (!plugin.goBack(target)) {
            admin.sendMessage("Точки возврата нет.");
            return true;
        }
        admin.sendMessage(target.getName() + " возвращён назад.");
        return true;
    }

    private boolean invsee(Player admin, String[] args) {
        if (args.length != 1) {
            admin.sendMessage("Использование: /invsee <игрок>");
            return true;
        }
        Player online = Bukkit.getPlayerExact(args[0]);
        if (online != null) {
            InvseeListener.open(plugin, admin, online);
            admin.sendMessage("Инвентарь " + online.getName() + ". Изменения записываются игроку.");
            return true;
        }
        java.util.UUID id = OfflineItems.findId(args[0]);
        if (id == null) {
            admin.sendMessage("Игрок " + args[0] + " не найден.");
            return true;
        }
        try {
            InvseeListener.openOffline(plugin, admin, OfflineItems.open(id));
            admin.sendMessage("Инвентарь " + args[0] + ". Изменения записываются в файл игрока.");
        } catch (java.io.IOException exception) {
            admin.sendMessage("Не удалось открыть инвентарь: " + exception.getMessage());
        }
        return true;
    }

    private boolean ender(Player admin, String[] args) {
        if (args.length != 1) {
            admin.sendMessage("Использование: /endersee <игрок>");
            return true;
        }
        Player online = Bukkit.getPlayerExact(args[0]);
        if (online != null) {
            admin.openInventory(online.getEnderChest());
            admin.sendMessage("Эндер-сундук " + online.getName());
            return true;
        }
        java.util.UUID id = OfflineItems.findId(args[0]);
        if (id == null) {
            admin.sendMessage("Игрок " + args[0] + " не найден.");
            return true;
        }
        try {
            InvseeListener.openOfflineEnder(plugin, admin, OfflineItems.open(id));
            admin.sendMessage("Эндер-сундук " + args[0] + ". Изменения записываются в файл игрока.");
        } catch (java.io.IOException exception) {
            admin.sendMessage("Не удалось открыть эндер-сундук: " + exception.getMessage());
        }
        return true;
    }

    private boolean heal(Player admin, String[] args) {
        Player target = args.length == 0 ? admin : need(admin, args[0]);
        if (target == null) {
            return true;
        }
        target.setHealth(target.getMaxHealth());
        target.setFireTicks(0);
        target.setFoodLevel(20);
        admin.sendMessage(target.getName() + " вылечен.");
        return true;
    }

    private boolean feed(Player admin, String[] args) {
        Player target = args.length == 0 ? admin : need(admin, args[0]);
        if (target == null) {
            return true;
        }
        target.setFoodLevel(20);
        target.setSaturation(20f);
        admin.sendMessage(target.getName() + " накормлен.");
        return true;
    }

    private boolean god(Player admin, String[] args) {
        Player target = args.length == 0 ? admin : need(admin, args[0]);
        if (target == null) {
            return true;
        }
        target.setInvulnerable(!target.isInvulnerable());
        admin.sendMessage(target.getName() + (target.isInvulnerable() ? " бессмертен." : " снова смертен."));
        return true;
    }

    private boolean fly(Player admin, String[] args) {
        Player target = args.length == 0 ? admin : need(admin, args[0]);
        if (target == null) {
            return true;
        }
        boolean allow = !target.getAllowFlight();
        target.setAllowFlight(allow);
        target.setFlying(allow);
        admin.sendMessage(target.getName() + (allow ? " может летать." : " больше не летает."));
        return true;
    }

    private boolean speed(Player admin, String[] args) {
        boolean fly = args.length > 0 && args[0].equalsIgnoreCase("fly");
        int index = fly ? 1 : 0;
        if (args.length <= index) {
            admin.sendMessage("Использование: /speed <1-10> [игрок] или /speed fly <1-10> [игрок]");
            return true;
        }
        int value;
        try {
            value = Integer.parseInt(args[index]);
        } catch (NumberFormatException exception) {
            admin.sendMessage("Скорость от 1 до 10.");
            return true;
        }
        if (value < 1 || value > 10) {
            admin.sendMessage("Скорость от 1 до 10.");
            return true;
        }
        Player target = args.length > index + 1 ? need(admin, args[index + 1]) : admin;
        if (target == null) {
            return true;
        }
        if (fly) {
            target.setFlySpeed(Math.min(1f, value / 10f));
            admin.sendMessage("Скорость полёта " + target.getName() + ": " + value);
        } else {
            target.setWalkSpeed(Math.min(1f, 0.2f * value));
            admin.sendMessage("Скорость ходьбы " + target.getName() + ": " + value);
        }
        return true;
    }

    private boolean give(Player admin, String[] args) {
        if (args.length < 2) {
            admin.sendMessage("Использование: /give <ники...> <предмет> [количество]");
            return true;
        }
        int amount = 1;
        int itemIndex = args.length - 1;
        if (args.length >= 3 && args[args.length - 1].matches("\\d+")) {
            amount = Integer.parseInt(args[args.length - 1]);
            itemIndex--;
        }
        if (itemIndex < 1 || amount < 1 || amount > 9999) {
            admin.sendMessage("Использование: /give <ники...> <предмет> [количество]");
            return true;
        }
        org.bukkit.Material material = org.bukkit.Material.matchMaterial(args[itemIndex]);
        if (material == null || material.isAir()) {
            admin.sendMessage("Такого предмета нет.");
            return true;
        }
        for (int i = 0; i < itemIndex; i++) {
            org.bukkit.inventory.ItemStack stack = new org.bukkit.inventory.ItemStack(material, amount);
            try {
                int left = OfflineItems.give(args[i], stack);
                if (left < 0) {
                    admin.sendMessage("Игрок " + args[i] + " не найден.");
                } else if (left > 0) {
                    admin.sendMessage(args[i] + ": не влезло " + left + ".");
                } else {
                    admin.sendMessage("Выдано " + args[i] + ".");
                }
            } catch (java.io.IOException exception) {
                admin.sendMessage(args[i] + ": " + exception.getMessage());
            }
        }
        return true;
    }

    private boolean kick(Player admin, String[] args) {
        if (args.length < 1) {
            admin.sendMessage("Использование: /kick <игрок> [причина]");
            return true;
        }
        Player target = need(admin, args[0]);
        if (target == null) {
            return true;
        }
        String reason = args.length == 1 ? "кик" : String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length));
        target.kickPlayer(reason);
        admin.sendMessage(target.getName() + " кикнут: " + reason);
        return true;
    }

    private boolean mute(Player admin, String[] args) {
        if (args.length < 1) {
            admin.sendMessage("Использование: /mute <игрок> [время] [причина]");
            return true;
        }
        Player target = need(admin, args[0]);
        if (target == null) {
            return true;
        }
        long until = 0L;
        String reason = "без причины";
        if (args.length >= 2) {
            OptionalLong parsed = Durations.parse(args[1]);
            if (parsed.isPresent()) {
                until = System.currentTimeMillis() + parsed.getAsLong();
                if (args.length >= 3) {
                    reason = String.join(" ", Arrays.copyOfRange(args, 2, args.length));
                }
            } else {
                reason = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
            }
        }
        if (until == 0L) {
            until = System.currentTimeMillis() + 365L * 86_400_000L;
        }
        plugin.setMute(target.getUniqueId(), until);
        admin.sendMessage(target.getName() + " заглушен: " + reason);
        target.sendMessage("Вы заглушены: " + reason);
        return true;
    }

    private boolean unmute(Player admin, String[] args) {
        if (args.length != 1) {
            admin.sendMessage("Использование: /unmute <игрок>");
            return true;
        }
        Player target = need(admin, args[0]);
        if (target == null) {
            return true;
        }
        plugin.setMute(target.getUniqueId(), 0L);
        admin.sendMessage(target.getName() + " снова может писать.");
        return true;
    }

    private boolean spy(Player admin) {
        boolean enabled = plugin.toggleSpy(admin);
        admin.sendMessage(enabled ? "Слежка за чатом включена." : "Слежка за чатом выключена.");
        return true;
    }

    private boolean warn(Player admin, String[] args) {
        if (args.length < 1) {
            admin.sendMessage("Использование: /warn <игрок> [причина]");
            return true;
        }
        Player target = need(admin, args[0]);
        if (target == null) {
            return true;
        }
        String reason = args.length == 1 ? "без причины" : String.join(" ", Arrays.copyOfRange(args, 1, args.length));
        plugin.addWarn(target.getUniqueId(), admin.getName(), reason);
        admin.sendMessage("Предупреждение выдано " + target.getName());
        target.sendMessage("Предупреждение от " + admin.getName() + ": " + reason);
        return true;
    }

    private boolean warns(Player admin, String[] args) {
        if (args.length != 1) {
            admin.sendMessage("Использование: /warns <игрок>");
            return true;
        }
        Player target = need(admin, args[0]);
        if (target == null) {
            return true;
        }
        List<String> lines = plugin.warns(target.getUniqueId());
        if (lines.isEmpty()) {
            admin.sendMessage("Предупреждений нет.");
            return true;
        }
        admin.sendMessage("Предупреждения " + target.getName() + ":");
        lines.forEach(admin::sendMessage);
        return true;
    }

    private boolean tempban(Player admin, String[] args) {
        if (args.length < 2) {
            admin.sendMessage("Использование: /tempban <игрок> <время> [причина]");
            return true;
        }
        String name = args[0];
        OptionalLong parsed = Durations.parse(args[1]);
        if (parsed.isEmpty()) {
            admin.sendMessage("Укажите время, например 2h или 1d.");
            return true;
        }
        String reason = args.length == 2 ? "временная блокировка" : String.join(" ", Arrays.copyOfRange(args, 2, args.length));
        plugin.tempBan(name, admin.getName(), reason, new Date(System.currentTimeMillis() + parsed.getAsLong()));
        admin.sendMessage(name + " заблокирован на " + args[1] + ": " + reason);
        return true;
    }

    private boolean ban(Player admin, String[] args) {
        if (args.length < 1) {
            admin.sendMessage("Использование: /ban <игрок> [причина]");
            return true;
        }
        String name = args[0];
        String reason = args.length == 1 ? "блокировка" : String.join(" ", Arrays.copyOfRange(args, 1, args.length));
        plugin.ban(name, admin.getName(), reason);
        admin.sendMessage(name + " заблокирован: " + reason);
        return true;
    }

    private boolean unban(Player admin, String[] args) {
        if (args.length != 1) {
            admin.sendMessage("Использование: /unban <игрок>");
            return true;
        }
        admin.sendMessage(plugin.unban(args[0]) ? args[0] + " разблокирован." : "Этот игрок не заблокирован.");
        return true;
    }

    private boolean vanish(Player admin, String[] args) {
        Player target = args.length == 0 ? admin : need(admin, args[0]);
        if (target == null) {
            return true;
        }
        boolean hidden = plugin.toggleVanish(target);
        admin.sendMessage(target.getName() + (hidden ? " скрыт." : " снова виден."));
        return true;
    }

    private boolean warp(Player admin, String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("list")) {
            List<String> names = plugin.warps();
            admin.sendMessage(names.isEmpty() ? "Варпов нет." : "Варпы: " + String.join(", ", names));
            return true;
        }
        if (args[0].equalsIgnoreCase("set") && args.length == 2) {
            plugin.saveWarp(args[1], admin.getLocation());
            admin.sendMessage("Варп " + args[1] + " сохранён.");
            return true;
        }
        if ((args[0].equalsIgnoreCase("del") || args[0].equalsIgnoreCase("delete")) && args.length == 2) {
            admin.sendMessage(plugin.deleteWarp(args[1]) ? "Варп удалён." : "Такого варпа нет.");
            return true;
        }
        if (args.length == 1) {
            Location location = plugin.warp(args[0]);
            if (location == null) {
                admin.sendMessage("Такого варпа нет.");
                return true;
            }
            plugin.remember(admin);
            admin.teleport(location);
            admin.sendMessage("Телепорт на варп " + args[0]);
            return true;
        }
        admin.sendMessage("Использование: /warp <имя>, /warp set <имя>, /warp del <имя>, /warp list");
        return true;
    }

    private boolean vital(Player admin, String[] args) {
        if (args.length < 2) {
            admin.sendMessage("Использование: /exfa:vital health <игрок> <сейчас> <максимум>");
            admin.sendMessage("Использование: /exfa:vital food <игрок> <0-20>");
            admin.sendMessage("Использование: /exfa:vital armor <игрок> <очки>");
            admin.sendMessage("Использование: /exfa:vital effect give <игрок> <эффект> <секунды> <уровень>");
            admin.sendMessage("Использование: /exfa:vital effect infinite <игрок> <эффект> <уровень>");
            admin.sendMessage("Использование: /exfa:vital effect clear <игрок> <эффект>");
            admin.sendMessage("Использование: /exfa:vital slot take|put <игрок> inv|ender <слот>");
            return true;
        }
        String kind = args[0].toLowerCase(Locale.ROOT);
        try {
            String message = switch (kind) {
                case "health" -> {
                    if (args.length < 4) {
                        yield "Использование: /exfa:vital health <игрок> <сейчас> <максимум>";
                    }
                    yield Vitals.health(args[1], Double.parseDouble(args[2]), Double.parseDouble(args[3]));
                }
                case "food" -> {
                    if (args.length < 3) {
                        yield "Использование: /exfa:vital food <игрок> <0-20>";
                    }
                    yield Vitals.food(args[1], Integer.parseInt(args[2]));
                }
                case "armor" -> {
                    if (args.length < 3) {
                        yield "Использование: /exfa:vital armor <игрок> <очки>";
                    }
                    yield Vitals.armor(args[1], Integer.parseInt(args[2]));
                }
                case "effect" -> effectCommand(args);
                case "slot" -> slotCommand(admin, args);
                default -> "Неизвестное действие. health, food, armor, effect или slot.";
            };
            admin.sendMessage(message);
        } catch (NumberFormatException exception) {
            admin.sendMessage("Нужно число.");
        }
        return true;
    }

    private static String effectCommand(String[] args) {
        if (args.length < 4) {
            return "Использование: /exfa:vital effect give|infinite|clear <игрок> <эффект> ...";
        }
        String mode = args[1].toLowerCase(Locale.ROOT);
        if (mode.equals("clear")) {
            return Vitals.clearEffect(args[2], args[3]);
        }
        if (args.length < 5) {
            return "Использование: /exfa:vital effect give <игрок> <эффект> <секунды> <уровень>";
        }
        if (mode.equals("infinite")) {
            return Vitals.giveEffect(args[2], args[3], 1, Integer.parseInt(args[4]), true);
        }
        if (args.length < 6) {
            return "Использование: /exfa:vital effect give <игрок> <эффект> <секунды> <уровень>";
        }
        return Vitals.giveEffect(args[2], args[3], Integer.parseInt(args[4]), Integer.parseInt(args[5]), false);
    }

    private static String slotCommand(Player admin, String[] args) {
        if (args.length < 5) {
            return "Использование: /exfa:vital slot take|put <игрок> inv|ender <слот>";
        }
        boolean ender = args[3].equalsIgnoreCase("ender");
        if (!args[3].equalsIgnoreCase("inv") && !ender) {
            return "Укажите inv или ender.";
        }
        int slot = Integer.parseInt(args[4]);
        int limit = ender ? 26 : 40;
        if (slot < 0 || slot > limit) {
            return "Нет такого слота.";
        }
        if (args[1].equalsIgnoreCase("put")) {
            return Vitals.put(admin, args[2], ender, slot);
        }
        return Vitals.take(admin, args[2], ender, slot);
    }

    private boolean stun(Player admin, String[] args) {
        Player target = args.length == 0 ? admin : need(admin, args[0]);
        if (target == null) {
            return true;
        }
        boolean frozen = plugin.toggleStun(target);
        admin.sendMessage(target.getName() + (frozen ? " заморожен." : " снова может ходить."));
        if (!target.equals(admin)) {
            target.sendMessage(frozen ? "Вас заморозили." : "Вас разморозили.");
        }
        return true;
    }

    private Player need(Player admin, String name) {
        Player target = Bukkit.getPlayerExact(name);
        if (target == null) {
            admin.sendMessage("Игрок " + name + " не в сети.");
        }
        return target;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 0) {
            return List.of();
        }
        String prefix = args[args.length - 1].toLowerCase(Locale.ROOT);
        List<String> names = new ArrayList<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getName().toLowerCase(Locale.ROOT).startsWith(prefix)) {
                names.add(player.getName());
            }
        }
        return names;
    }
}
