package ru.vedamirs.exfa;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.OptionalLong;
import net.kyori.adventure.text.Component;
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
            boolean done = switch (command.getName().toLowerCase(Locale.ROOT)) {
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
                case "noclip" -> noclip(admin, args);
                case "speed" -> speed(admin, args);
                case "give" -> give(admin, args);
                case "kick" -> kick(admin, args);
                case "mute" -> mute(admin, args);
                case "unmute" -> unmute(admin, args);
                case "spy" -> spy(admin);
                case "spectate" -> spectate(admin, args);
                case "warn" -> warn(admin, args);
                case "warns" -> warns(admin, args);
                case "unwarn" -> unwarn(admin, args);
                case "tempban" -> tempban(admin, args);
                case "ban" -> ban(admin, args);
                case "unban" -> unban(admin, args);
                case "vanish" -> vanish(admin, args);
                case "stun" -> stun(admin, args);
                case "warp" -> warp(admin, args);
                case "vital" -> vital(admin, args);
                case "effect" -> bulkEffect(admin, args);
                case "attribute" -> bulkAttribute(admin, args);
                case "tppos" -> tppos(admin, args);
                case "asktp" -> asktp(admin, args);
                case "historychat" -> history(admin, args);
                case "achat" -> achat(admin, args);
                case "core" -> core(admin, args);
                case "server" -> sendServer(admin, args);
                case "at" -> at(admin, args);
                default -> false;
            };
            if (done && !"exfa".equalsIgnoreCase(command.getName())) {
                String target = args.length == 0 ? "-" : args[0];
                plugin.records().audit(admin.getName(), target, command.getName() + " " + String.join(" ", args));
            }
            return done;
        } catch (IllegalArgumentException exception) {
            admin.sendMessage("Неверное время. Пример: 30m, 2h, 1d.");
            return true;
        }
    }

    private boolean help(Player admin) {
        admin.sendMessage("EXFA: /exfa:tp /exfa:tphere /exfa:tppos /exfa:back /exfa:heal /exfa:feed /exfa:god /exfa:fly /exfa:noclip");
        admin.sendMessage("EXFA: ники через запятую. Пример: /exfa:heal Nick1,Nick2");
        admin.sendMessage("EXFA: /exfa:effect Nick1,Nick2 speed,strength 60,120 1,2");
        admin.sendMessage("EXFA: /exfa:attribute Nick1,Nick2 armor,scale 10,2");
        admin.sendMessage("EXFA: /exfa:tppos Nick1,Nick2 x y z [мир], /exfa:asktp x y z");
        admin.sendMessage("EXFA: /exfa:warp to Nick1,Nick2 имя, /exfa:server Nick1,Nick2 dev");
        return true;
    }

    private boolean tp(Player admin, String[] args) {
        if (args.length >= 4 && looksCoord(args[args.length - 3])) {
            String nicks = args.length == 4 ? admin.getName() : args[0];
            return tppos(admin, new String[] {nicks, args[args.length - 3], args[args.length - 2], args[args.length - 1]});
        }
        if (args.length == 1) {
            for (String name : names(args[0])) {
                Player target = Bukkit.getPlayerExact(name);
                if (target != null) {
                    plugin.remember(admin);
                    admin.teleport(target.getLocation());
                    admin.sendMessage("Телепорт к " + target.getName());
                    continue;
                }
                java.util.UUID id = OfflineItems.findId(name);
                if (id == null) {
                    admin.sendMessage("Игрок " + name + " не найден.");
                    continue;
                }
                try {
                    plugin.remember(admin);
                    admin.teleport(OfflineItems.readLocation(id));
                    admin.sendMessage("Телепорт к последней точке " + name);
                } catch (java.io.IOException exception) {
                    admin.sendMessage("Не удалось: " + exception.getMessage());
                }
            }
            return true;
        }
        if (args.length == 2) {
            Player to = need(admin, args[1]);
            if (to == null) {
                return true;
            }
            for (String name : names(args[0])) {
                Player who = Bukkit.getPlayerExact(name);
                if (who == null) {
                    admin.sendMessage("Игрок " + name + " не в сети.");
                    continue;
                }
                plugin.remember(who);
                who.teleport(to.getLocation());
                admin.sendMessage(who.getName() + " перемещён к " + to.getName());
            }
            return true;
        }
        if (args.length == 3) {
            return tppos(admin, new String[] {admin.getName(), args[0], args[1], args[2]});
        }
        admin.sendMessage("Использование: /tp <игрок> [куда] | /tp <x> <y> <z> | /tp <ники> <x> <y> <z>");
        return true;
    }

    private boolean tphere(Player admin, String[] args) {
        if (args.length < 1) {
            admin.sendMessage("Использование: /tphere <ники>");
            return true;
        }
        List<String> targets = new ArrayList<>();
        for (String arg : args) {
            targets.addAll(names(arg));
        }
        for (String name : targets) {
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

    private boolean tppos(Player admin, String[] args) {
        if (args.length < 4) {
            admin.sendMessage("Использование: /exfa:tppos <ники> <x> <y> <z> [мир]");
            return true;
        }
        try {
            double x = Double.parseDouble(args[1]);
            double y = Double.parseDouble(args[2]);
            double z = Double.parseDouble(args[3]);
            String worldName = args.length > 4 ? args[4] : admin.getWorld().getName();
            org.bukkit.World world = Bukkit.getWorld(worldName);
            if (world == null) {
                admin.sendMessage("Мир " + worldName + " не найден.");
                return true;
            }
            Location location = new Location(world, x, y, z);
            for (String name : names(args[0])) {
                Player target = Bukkit.getPlayerExact(name);
                if (target == null) {
                    plugin.defer(name, "tppos " + x + " " + y + " " + z + " " + worldName);
                    admin.sendMessage(name + " не в сети. Телепорт применится при входе.");
                    continue;
                }
                plugin.remember(target);
                target.teleport(location);
                admin.sendMessage(target.getName() + " телепортирован на координаты.");
            }
        } catch (NumberFormatException exception) {
            admin.sendMessage("Координаты должны быть числами.");
        }
        return true;
    }

    private boolean asktp(Player admin, String[] args) {
        if (args.length < 3) {
            admin.sendMessage("Использование: /exfa:asktp <x> <y> <z> [мир]");
            return true;
        }
        try {
            double x = Double.parseDouble(args[0]);
            double y = Double.parseDouble(args[1]);
            double z = Double.parseDouble(args[2]);
            String world = args.length > 3 ? args[3] : admin.getWorld().getName();
            plugin.askTp(admin, x, y, z, world);
        } catch (NumberFormatException exception) {
            admin.sendMessage("Координаты должны быть числами.");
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
        plugin.records().watch(admin, target);
        admin.sendMessage("Наблюдение за " + target.getName() + ". Камера на уровне глаз.");
        return true;
    }

    private boolean back(Player admin, String[] args) {
        if (args.length == 0) {
            if (!plugin.goBack(admin)) {
                admin.sendMessage("Некуда возвращаться.");
            } else {
                admin.sendMessage("Возврат выполнен.");
            }
            return true;
        }
        for (String name : names(args[0])) {
            Player target = Bukkit.getPlayerExact(name);
            if (target == null) {
                admin.sendMessage("Игрок " + name + " не в сети.");
                continue;
            }
            if (!plugin.goBack(target)) {
                admin.sendMessage(name + ": некуда возвращаться.");
            } else {
                admin.sendMessage(name + ": возврат выполнен.");
            }
        }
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
        return live(admin, args, "heal", target -> {
            target.setHealth(Vitals.maxHealth(target));
            target.setFireTicks(0);
            target.setFoodLevel(20);
            admin.sendMessage(target.getName() + " вылечен.");
        });
    }

    private boolean feed(Player admin, String[] args) {
        return live(admin, args, "feed", target -> {
            target.setFoodLevel(20);
            target.setSaturation(20f);
            admin.sendMessage(target.getName() + " накормлен.");
        });
    }

    private boolean god(Player admin, String[] args) {
        return live(admin, args, "god", target -> {
            target.setInvulnerable(!target.isInvulnerable());
            admin.sendMessage(target.getName() + (target.isInvulnerable() ? " бессмертен." : " снова смертен."));
        });
    }

    private boolean fly(Player admin, String[] args) {
        return live(admin, args, "fly", target -> {
            boolean allow = !target.getAllowFlight();
            target.setAllowFlight(allow);
            target.setFlying(allow);
            if (!allow) {
                plugin.clearNoclip(target);
            }
            admin.sendMessage(target.getName() + (allow ? " может летать." : " больше не летает."));
        });
    }

    private boolean noclip(Player admin, String[] args) {
        return live(admin, args, "noclip", target -> {
            boolean enabled = plugin.toggleNoclip(target);
            admin.sendMessage(target.getName() + (enabled ? " проходит сквозь блоки в полёте." : " снова сталкивается с блоками."));
        });
    }

    private boolean bulkEffect(Player admin, String[] args) {
        if (args.length < 4) {
            admin.sendMessage("Использование: /exfa:effect <ники> <эффекты> <секунды...> <уровни...>");
            admin.sendMessage("Пример: /exfa:effect Nick1,Nick2 speed,strength 60,120 1,2");
            return true;
        }
        List<String> effects = csv(args[1]);
        List<String> times = csv(args[2]);
        List<String> levels = csv(args[3]);
        if (effects.isEmpty()) {
            admin.sendMessage("Укажите эффекты.");
            return true;
        }
        StringBuilder text = new StringBuilder();
        for (String nick : names(args[0])) {
            for (int i = 0; i < effects.size(); i++) {
                int seconds = parseListInt(times, i, 60);
                int level = parseListInt(levels, i, 1);
                boolean infinite = seconds < 0;
                String line = Vitals.giveEffect(nick, effects.get(i), Math.max(1, Math.abs(seconds)), level, infinite);
                if (!text.isEmpty()) {
                    text.append('\n');
                }
                text.append(line);
            }
        }
        admin.sendMessage(text.isEmpty() ? "Укажите ники." : text.toString());
        return true;
    }

    private boolean bulkAttribute(Player admin, String[] args) {
        if (args.length < 3) {
            admin.sendMessage("Использование: /exfa:attribute <ники> <атрибуты> <значения...>");
            admin.sendMessage("Пример: /exfa:attribute Nick1,Nick2 armor,scale 10,2");
            return true;
        }
        List<String> attrs = csv(args[1]);
        List<String> values = csv(args[2]);
        if (attrs.isEmpty()) {
            admin.sendMessage("Укажите атрибуты.");
            return true;
        }
        StringBuilder text = new StringBuilder();
        for (String nick : names(args[0])) {
            for (int i = 0; i < attrs.size(); i++) {
                String raw = values.isEmpty() ? "reset" : values.get(Math.min(i, values.size() - 1));
                String line;
                if (raw.equalsIgnoreCase("reset")) {
                    line = Vitals.attribute(nick, attrs.get(i), 0.0D, true);
                } else {
                    line = Vitals.attribute(nick, attrs.get(i), Double.parseDouble(raw), false);
                }
                if (!text.isEmpty()) {
                    text.append('\n');
                }
                text.append(line);
            }
        }
        admin.sendMessage(text.isEmpty() ? "Укажите ники." : text.toString());
        return true;
    }

    private boolean speed(Player admin, String[] args) {
        boolean flySpeed = args.length > 0 && args[0].equalsIgnoreCase("fly");
        String[] rest = flySpeed ? Arrays.copyOfRange(args, 1, args.length) : args;
        if (rest.length == 0) {
            admin.sendMessage("Использование: /exfa:speed <ники> <1-10> или /exfa:speed fly <ники> <1-10>");
            return true;
        }
        String nicks = "";
        int value;
        try {
            if (rest.length == 1) {
                value = Integer.parseInt(rest[0]);
            } else {
                nicks = rest[0];
                value = Integer.parseInt(rest[1]);
            }
        } catch (NumberFormatException exception) {
            admin.sendMessage("Скорость от 1 до 10. Пример: /exfa:speed Nick1,Nick2 5");
            return true;
        }
        if (value < 1 || value > 10) {
            admin.sendMessage("Скорость от 1 до 10.");
            return true;
        }
        String queued = "speed " + (flySpeed ? "fly " : "walk ") + value;
        java.util.function.Consumer<Player> effect = target -> {
            if (flySpeed) {
                target.setFlySpeed(Math.min(1f, value / 10f));
                admin.sendMessage("Скорость полёта " + target.getName() + ": " + value);
            } else {
                target.setWalkSpeed(Math.min(1f, 0.2f * value));
                admin.sendMessage("Скорость ходьбы " + target.getName() + ": " + value);
            }
        };
        if (nicks.isBlank()) {
            effect.accept(admin);
            return true;
        }
        for (String name : names(nicks)) {
            Player target = Bukkit.getPlayerExact(name);
            if (target == null) {
                plugin.defer(name, queued);
                admin.sendMessage(name + " не в сети. Применится при входе.");
                continue;
            }
            effect.accept(target);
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
        java.util.List<String> targets = new ArrayList<>();
        for (int i = 0; i < itemIndex; i++) {
            targets.addAll(names(args[i]));
        }
        for (String name : targets) {
            org.bukkit.inventory.ItemStack stack = new org.bukkit.inventory.ItemStack(material, amount);
            try {
                int left = OfflineItems.give(name, stack);
                if (left < 0) {
                    admin.sendMessage("Игрок " + name + " не найден.");
                } else if (left > 0) {
                    admin.sendMessage(name + ": не влезло " + left + ".");
                } else {
                    admin.sendMessage("Выдано " + name + ".");
                }
            } catch (java.io.IOException exception) {
                admin.sendMessage(name + ": " + exception.getMessage());
            }
        }
        return true;
    }

    private boolean kick(Player admin, String[] args) {
        if (args.length < 1) {
            admin.sendMessage("Использование: /exfa:kick <ники> [причина]");
            return true;
        }
        String reason = args.length == 1 ? "кик" : String.join(" ", Arrays.copyOfRange(args, 1, args.length));
        for (String name : names(args[0])) {
            Player target = Bukkit.getPlayerExact(name);
            if (target == null) {
                plugin.defer(name, "kick " + reason);
                admin.sendMessage(name + " не в сети. Кик применится при входе.");
                continue;
            }
            target.kick(Component.text(reason));
            admin.sendMessage(target.getName() + " кикнут: " + reason);
        }
        return true;
    }

    private boolean mute(Player admin, String[] args) {
        if (args.length < 1) {
            admin.sendMessage("Использование: /exfa:mute <ники> [время] [причина]");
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
        for (String name : names(args[0])) {
            java.util.UUID id = identity(name);
            if (id == null) {
                plugin.defer(name, "mute " + until + " " + reason);
                admin.sendMessage(name + " не найден. Мут применится при входе.");
                continue;
            }
            plugin.setMute(id, until);
            Player online = Bukkit.getPlayerExact(name);
            if (online != null) {
                online.sendMessage("Вы заглушены: " + reason);
            }
            admin.sendMessage(name + " заглушен: " + reason);
        }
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
        if (args.length >= 1 && args[0].equalsIgnoreCase("set")) {
            if (args.length < 4) {
                admin.sendMessage("Использование: /exfa:warn set <ник> <id> <причина>");
                return true;
            }
            java.util.UUID id = identity(args[1]);
            if (id == null) {
                admin.sendMessage("Игрок не найден.");
                return true;
            }
            String reason = String.join(" ", java.util.Arrays.copyOfRange(args, 3, args.length));
            admin.sendMessage(plugin.editWarn(id, args[2], reason) ? "Причина обновлена." : "Такого предупреждения нет.");
            return true;
        }
        if (args.length < 1) {
            admin.sendMessage("Использование: /exfa:warn <ники> [причина]");
            return true;
        }
        String reason = args.length == 1 ? "без причины" : String.join(" ", Arrays.copyOfRange(args, 1, args.length));
        for (String name : names(args[0])) {
            java.util.UUID id = identity(name);
            if (id == null) {
                plugin.defer(name, "warn " + reason);
                admin.sendMessage(name + " не найден. Варн применится при входе.");
                continue;
            }
            plugin.addWarn(id, admin.getName(), reason);
            Player online = Bukkit.getPlayerExact(name);
            if (online != null) {
                online.sendMessage("Предупреждение от " + admin.getName() + ": " + reason);
            }
            admin.sendMessage("Предупреждение выдано " + name);
        }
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

    private boolean unwarn(Player admin, String[] args) {
        if (args.length < 2) {
            admin.sendMessage("Использование: /exfa:unwarn <игрок> <id>");
            return true;
        }
        java.util.UUID id = identity(args[0]);
        if (id == null) {
            admin.sendMessage("Игрок " + args[0] + " не найден.");
            return true;
        }
        admin.sendMessage(plugin.removeWarn(id, args[1]) ? "Предупреждение " + args[1] + " удалено." : "Такого предупреждения нет.");
        return true;
    }

    private boolean history(Player admin, String[] args) {
        if (args.length < 1) {
            admin.sendMessage("Использование: /exfa:historychat <ник> [страница]");
            return true;
        }
        int page = 0;
        if (args.length > 1) {
            try {
                page = Math.max(0, Integer.parseInt(args[1]) - 1);
            } catch (NumberFormatException exception) {
                admin.sendMessage("Страница должна быть числом.");
                return true;
            }
        }
        for (String line : plugin.records().feedChat(args[0], page).split("\n")) {
            if (!line.startsWith("feed ")) {
                admin.sendMessage(line);
            }
        }
        return true;
    }

    private boolean achat(Player admin, String[] args) {
        if (args.length < 1) {
            admin.sendMessage("Использование: /exfa:achat <сообщение>");
            return true;
        }
        if (!plugin.records().client(admin)) {
            plugin.records().markClient(admin);
        }
        plugin.records().adminChat(admin, String.join(" ", args));
        return true;
    }

    private boolean at(Player admin, String[] args) {
        if (args.length < 2) {
            admin.sendMessage("Использование: /exfa:at <сервер> <команда>");
            return true;
        }
        String server = args[0];
        String line = String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length));
        if (line.startsWith("vital drag ")) {
            plugin.link().transfer(admin, server, line);
            return true;
        }
        if (line.contains(" edit ")) {
            admin.performCommand("exfa:" + line);
            return true;
        }
        plugin.link().exec(admin, server, line);
        return true;
    }

    private boolean core(Player admin, String[] args) {
        if (args.length < 3) {
            admin.sendMessage("Использование: /exfa:core lookup|rollback <игрок> <секунды> [радиус]");
            return true;
        }
        int seconds;
        int radius = 0;
        try {
            seconds = Integer.parseInt(args[2]);
            if (args.length > 3) {
                radius = Integer.parseInt(args[3]);
            }
        } catch (NumberFormatException exception) {
            admin.sendMessage("Секунды и радиус должны быть числами.");
            return true;
        }
        String body = args[0].equalsIgnoreCase("rollback")
                ? CoreBridge.rollback(admin, args[1], seconds, radius)
                : CoreBridge.lookup(admin, args[1], seconds, radius);
        for (String line : body.split("\n")) {
            if (!line.startsWith("feed ")) {
                admin.sendMessage(line);
            }
        }
        return true;
    }

    private java.util.UUID identity(String name) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            return online.getUniqueId();
        }
        return OfflineItems.findId(name);
    }

    private boolean tempban(Player admin, String[] args) {
        if (args.length < 2) {
            admin.sendMessage("Использование: /tempban <игрок> <время> [причина]");
            return true;
        }
        OptionalLong parsed = Durations.parse(args[1]);
        if (parsed.isEmpty()) {
            admin.sendMessage("Укажите время, например 2h или 1d.");
            return true;
        }
        String reason = args.length == 2 ? "временная блокировка" : String.join(" ", Arrays.copyOfRange(args, 2, args.length));
        Date until = new Date(System.currentTimeMillis() + parsed.getAsLong());
        for (String name : names(args[0])) {
            plugin.tempBan(name, admin.getName(), reason, until);
            admin.sendMessage(name + " заблокирован на " + args[1] + ": " + reason);
        }
        return true;
    }

    private boolean ban(Player admin, String[] args) {
        if (args.length < 1) {
            admin.sendMessage("Использование: /ban <игрок> [причина]");
            return true;
        }
        String reason = args.length == 1 ? "блокировка" : String.join(" ", Arrays.copyOfRange(args, 1, args.length));
        for (String name : names(args[0])) {
            plugin.ban(name, admin.getName(), reason);
            admin.sendMessage(name + " заблокирован: " + reason);
        }
        return true;
    }

    private boolean unban(Player admin, String[] args) {
        if (args.length != 1) {
            admin.sendMessage("Использование: /unban <ники>");
            return true;
        }
        for (String name : names(args[0])) {
            admin.sendMessage(plugin.unban(name) ? name + " разблокирован." : name + " не заблокирован.");
        }
        return true;
    }

    private boolean vanish(Player admin, String[] args) {
        return live(admin, args, "vanish", target -> {
            boolean hidden = plugin.toggleVanish(target);
            admin.sendMessage(target.getName() + (hidden ? " скрыт." : " снова виден."));
        });
    }

    private boolean warp(Player admin, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("rename") && args.length >= 3) {
            Location location = plugin.warp(args[1]);
            if (location == null) {
                admin.sendMessage("Такого варпа нет.");
                return true;
            }
            plugin.deleteWarp(args[1]);
            plugin.saveWarp(args[2], location);
            admin.sendMessage("Варп " + args[1] + " теперь называется " + args[2]);
            return true;
        }
        if (args.length > 0 && args[0].equalsIgnoreCase("to")) {
            if (args.length < 3) {
                admin.sendMessage("Использование: /exfa:warp to <ники> <имя>");
                return true;
            }
            String warpName = String.join(" ", Arrays.copyOfRange(args, 2, args.length));
            if (sendAway(admin, names(args[1]), warpName)) {
                return true;
            }
            Location location = plugin.warp(warpName);
            if (location == null) {
                admin.sendMessage("Такого варпа нет.");
                return true;
            }
            for (String name : names(args[1])) {
                Player target = Bukkit.getPlayerExact(name);
                if (target == null) {
                    plugin.defer(name, "warp " + plugin.warpKey(warpName));
                    admin.sendMessage(name + " не в сети. Телепорт применится при входе.");
                    continue;
                }
                plugin.remember(target);
                target.teleport(location);
                admin.sendMessage(target.getName() + " отправлен на варп " + plugin.warpKey(warpName));
            }
            return true;
        }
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
            if (sendAway(admin, java.util.List.of(admin.getName()), args[0])) {
                return true;
            }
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

    private boolean sendAway(Player admin, java.util.List<String> people, String warpName) {
        String home = plugin.warpHome(warpName);
        if (home.isBlank() || plugin.link() == null || home.equalsIgnoreCase(plugin.link().here())) {
            return false;
        }
        String key = plugin.warpKey(warpName);
        for (String name : people) {
            plugin.link().sendWarp(admin, home, name, key);
            if (!alreadyThere(name, home)) {
                Bukkit.getScheduler().runTaskLater(plugin, () -> plugin.connect(admin, name, home), 20L);
                admin.sendMessage(name + " сначала на " + home + ", затем на варп " + key);
            } else {
                admin.sendMessage(name + " уже на " + home + ", телепорт на варп " + key);
            }
        }
        return true;
    }

    private boolean alreadyThere(String name, String server) {
        if (plugin.link() == null) {
            return false;
        }
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            return server.equalsIgnoreCase(plugin.link().here());
        }
        for (Link.RemotePerson person : plugin.link().remote()) {
            if (person.name().equalsIgnoreCase(name) && person.online() && person.server().equalsIgnoreCase(server)) {
                return true;
            }
        }
        return false;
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
            admin.sendMessage("Использование: /exfa:vital drag pick|place|shift ...");
            admin.sendMessage("Использование: /exfa:vital meta <игрок> inv|ender|self <слот> name|lore|snbt <текст>");
            admin.sendMessage("Использование: /exfa:vital attr <игрок> <атрибут> <значение|reset>");
            return true;
        }
        String kind = args[0].toLowerCase(Locale.ROOT);
        try {
            String message = switch (kind) {
                case "health" -> {
                    if (args.length < 4) {
                        yield "Использование: /exfa:vital health <ники> <сейчас> <максимум>";
                    }
                    yield eachNick(args[1], nick -> Vitals.health(nick, Double.parseDouble(args[2]), Double.parseDouble(args[3])));
                }
                case "food" -> {
                    if (args.length < 3) {
                        yield "Использование: /exfa:vital food <ники> <0-20>";
                    }
                    yield eachNick(args[1], nick -> Vitals.food(nick, Integer.parseInt(args[2])));
                }
                case "armor" -> {
                    if (args.length < 3) {
                        yield "Использование: /exfa:vital armor <ники> <очки>";
                    }
                    yield eachNick(args[1], nick -> Vitals.armor(nick, Integer.parseInt(args[2])));
                }
                case "effect" -> effectCommand(args);
                case "slot" -> slotCommand(admin, args);
                case "drag" -> dragCommand(admin, args);
                case "meta" -> metaCommand(admin, args);
                case "attr" -> attrCommand(args);
                default -> "Неизвестное действие. health, food, armor, effect, slot, drag, meta или attr.";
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
            return eachNick(args[2], nick -> Vitals.clearEffect(nick, args[3]));
        }
        if (args.length < 5) {
            return "Использование: /exfa:vital effect give <ники> <эффект> <секунды> <уровень>";
        }
        if (mode.equals("infinite")) {
            return eachNick(args[2], nick -> Vitals.giveEffect(nick, args[3], 1, Integer.parseInt(args[4]), true));
        }
        if (args.length < 6) {
            return "Использование: /exfa:vital effect give <ники> <эффект> <секунды> <уровень>";
        }
        return eachNick(args[2], nick -> Vitals.giveEffect(nick, args[3], Integer.parseInt(args[4]), Integer.parseInt(args[5]), false));
    }

    private static String eachNick(String raw, java.util.function.Function<String, String> action) {
        StringBuilder text = new StringBuilder();
        for (String nick : names(raw)) {
            if (!text.isEmpty()) {
                text.append('\n');
            }
            text.append(action.apply(nick));
        }
        return text.isEmpty() ? "Укажите ник." : text.toString();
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

    private static String dragCommand(Player admin, String[] args) {
        if (args.length < 5) {
            return "Использование: /exfa:vital drag pick|place <игрок> inv|ender|self <слот>";
        }
        String mode = args[1].toLowerCase(Locale.ROOT);
        String container = container(args[3]);
        if (container == null) {
            return "Контейнер: inv, ender или self.";
        }
        int slot = Integer.parseInt(args[4]);
        if (!slotAllowed(container, slot)) {
            return "Нет такого слота.";
        }
        if (mode.equals("pick")) {
            return Vitals.pick(admin, args[2], container, slot, args.length > 5 && args[5].equalsIgnoreCase("half"));
        }
        if (mode.equals("place")) {
            return Vitals.place(admin, args[2], container, slot, args.length > 5 && args[5].equalsIgnoreCase("one"));
        }
        if (mode.equals("shift")) {
            if (args.length < 6) {
                return "Использование: /exfa:vital drag shift <игрок> <откуда> <слот> <куда>";
            }
            String to = container(args[5]);
            if (to == null) {
                return "Куда: inv, ender или self.";
            }
            return Vitals.shift(admin, args[2], container, slot, to);
        }
        return "Режим drag: pick, place или shift.";
    }

    private static String metaCommand(Player admin, String[] args) {
        if (args.length < 5) {
            return "Использование: /exfa:vital meta <игрок> inv|ender|self <слот> name|lore|snbt <текст>";
        }
        String container = container(args[2]);
        if (container == null) {
            return "Контейнер: inv, ender или self.";
        }
        int slot = Integer.parseInt(args[3]);
        if (!slotAllowed(container, slot)) {
            return "Нет такого слота.";
        }
        String value = args.length < 6 ? "~" : String.join(" ", java.util.Arrays.copyOfRange(args, 5, args.length));
        return Vitals.meta(admin, args[1], container, slot, args[4].toLowerCase(Locale.ROOT), value);
    }

    private static String attrCommand(String[] args) {
        if (args.length < 3) {
            return "Использование: /exfa:vital attr <игрок> <атрибут> <значение|reset>";
        }
        if (args.length >= 4 && args[3].equalsIgnoreCase("reset")) {
            return eachNick(args[1], nick -> Vitals.attribute(nick, args[2], 0.0D, true));
        }
        if (args.length < 4) {
            return "Использование: /exfa:vital attr <ники> <атрибут> <значение|reset>";
        }
        return eachNick(args[1], nick -> Vitals.attribute(nick, args[2], Double.parseDouble(args[3]), false));
    }

    private static String container(String raw) {
        if (raw.equalsIgnoreCase("inv") || raw.equalsIgnoreCase("ender") || raw.equalsIgnoreCase("self")
                || raw.equalsIgnoreCase("selfender") || raw.equalsIgnoreCase("edit")) {
            return raw.toLowerCase(Locale.ROOT);
        }
        return null;
    }

    private static boolean slotAllowed(String container, int slot) {
        if ("edit".equals(container)) {
            return slot == 0;
        }
        int limit = "ender".equals(container) || "selfender".equals(container) ? 26 : 40;
        return slot >= 0 && slot <= limit;
    }

    private boolean stun(Player admin, String[] args) {
        return live(admin, args, "stun", target -> {
            boolean frozen = plugin.toggleStun(target);
            admin.sendMessage(target.getName() + (frozen ? " заморожен." : " снова может ходить."));
            if (!target.equals(admin)) {
                target.sendMessage(frozen ? "Вас заморозили." : "Вас разморозили.");
            }
        });
    }

    private boolean sendServer(Player admin, String[] args) {
        if (args.length < 2) {
            admin.sendMessage("Использование: /exfa:server <ники> <сервер>");
            return true;
        }
        String server = args[1];
        for (String name : names(args[0])) {
            plugin.connect(admin, name, server);
            admin.sendMessage(name + " отправлен на " + server);
        }
        return true;
    }

    private boolean live(Player admin, String[] args, String queued, java.util.function.Consumer<Player> effect) {
        if (args.length == 0) {
            effect.accept(admin);
            return true;
        }
        for (String name : names(args[0])) {
            Player target = Bukkit.getPlayerExact(name);
            if (target == null) {
                plugin.defer(name, queued);
                admin.sendMessage(name + " не в сети. Применится при входе.");
                continue;
            }
            effect.accept(target);
        }
        return true;
    }

    public void applyLater(Player player) {
        java.util.List<String> actions = plugin.takeDeferred(player.getName());
        if (actions.isEmpty()) {
            return;
        }
        for (String action : actions) {
            try {
                applyOne(player, action);
            } catch (RuntimeException exception) {
                plugin.getLogger().warning("Deferred action failed for " + player.getName() + ": " + exception.getMessage());
            }
        }
        player.sendMessage("К вам применены отложенные действия администратора.");
    }

    private void applyOne(Player player, String action) {
        if ("heal".equals(action)) {
            player.setHealth(Vitals.maxHealth(player));
            player.setFireTicks(0);
            player.setFoodLevel(20);
        } else if ("feed".equals(action)) {
            player.setFoodLevel(20);
            player.setSaturation(20f);
        } else if ("god".equals(action)) {
            player.setInvulnerable(!player.isInvulnerable());
        } else if ("fly".equals(action)) {
            boolean allow = !player.getAllowFlight();
            player.setAllowFlight(allow);
            player.setFlying(allow);
            if (!allow) {
                plugin.clearNoclip(player);
            }
        } else if ("noclip".equals(action)) {
            plugin.toggleNoclip(player);
        } else if (action.startsWith("tppos ")) {
            String[] parts = action.substring(6).trim().split(" ");
            if (parts.length >= 3) {
                org.bukkit.World world = parts.length > 3 ? Bukkit.getWorld(parts[3]) : player.getWorld();
                if (world != null) {
                    player.teleport(new Location(world, Double.parseDouble(parts[0]), Double.parseDouble(parts[1]), Double.parseDouble(parts[2])));
                }
            }
        } else if ("vanish".equals(action)) {
            plugin.toggleVanish(player);
        } else if ("stun".equals(action)) {
            plugin.toggleStun(player);
        } else if (action.startsWith("speed walk ")) {
            player.setWalkSpeed(Math.min(1f, 0.2f * parseSpeed(action.substring(11))));
        } else if (action.startsWith("speed fly ")) {
            player.setFlySpeed(Math.min(1f, parseSpeed(action.substring(10)) / 10f));
        } else if (action.startsWith("kick ")) {
            player.kick(Component.text(action.substring(5)));
        } else if (action.startsWith("warp ")) {
            Location location = plugin.warp(action.substring(5));
            if (location != null) {
                player.teleport(location);
            }
        } else if (action.startsWith("server ")) {
            plugin.connect(player, player.getName(), action.substring(7).trim());
        } else if (action.startsWith("mute ")) {
            String[] parts = action.substring(5).split(" ", 2);
            long until = Long.parseLong(parts[0]);
            plugin.setMute(player.getUniqueId(), until);
        } else if (action.startsWith("warn ")) {
            plugin.addWarn(player.getUniqueId(), "EXFA", action.substring(5));
        }
    }

    private static int parseSpeed(String raw) {
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException exception) {
            return 1;
        }
    }

    private static java.util.List<String> names(String raw) {
        return csv(raw);
    }

    private static java.util.List<String> csv(String raw) {
        java.util.List<String> list = new ArrayList<>();
        if (raw == null || raw.isBlank()) {
            return list;
        }
        for (String part : raw.split(",")) {
            String name = part.trim();
            if (!name.isEmpty()) {
                list.add(name);
            }
        }
        return list;
    }

    private static int parseListInt(List<String> values, int index, int fallback) {
        if (values.isEmpty()) {
            return fallback;
        }
        String raw = values.get(Math.min(index, values.size() - 1));
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }

    private static boolean looksCoord(String raw) {
        if (raw == null || raw.isBlank()) {
            return false;
        }
        try {
            Double.parseDouble(raw);
            return true;
        } catch (NumberFormatException exception) {
            return false;
        }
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
