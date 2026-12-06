package ru.vedamirs.exfa;

import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

public final class OfflineItems {
    private static Method readCompressed;
    private static Method writeCompressed;
    private static Method getListOrEmpty;
    private static Method putTag;
    private static Method copyTag;
    private static Method removeKey;
    private static Method getByteOr;
    private static Method putByte;
    private static Method codecParse;
    private static Method codecEncode;
    private static Method asBukkit;
    private static Method asNms;
    private static Method isEmpty;
    private static Object codec;
    private static Object ops;
    private static boolean ready;

    private OfflineItems() {
    }

    public static final class FileView {
        private final UUID id;
        private final Path path;
        private final Object tag;
        private final Set<Integer> loadedMain = new HashSet<>();
        private final Set<Integer> loadedEnder = new HashSet<>();
        private final ItemStack[] contents = new ItemStack[36];
        private ItemStack helmet;
        private ItemStack chestplate;
        private ItemStack leggings;
        private ItemStack boots;
        private ItemStack offhand;
        private final ItemStack[] ender = new ItemStack[27];

        private FileView(UUID id, Path path, Object tag) {
            this.id = id;
            this.path = path;
            this.tag = tag;
        }

        public UUID id() {
            return id;
        }

        public ItemStack[] contents() {
            return contents;
        }

        public ItemStack helmet() {
            return helmet;
        }

        public ItemStack chestplate() {
            return chestplate;
        }

        public ItemStack leggings() {
            return leggings;
        }

        public ItemStack boots() {
            return boots;
        }

        public ItemStack offhand() {
            return offhand;
        }

        public ItemStack[] ender() {
            return ender;
        }

        public ItemStack at(int slot) {
            if (slot >= 0 && slot < contents.length) {
                return contents[slot];
            }
            return switch (slot) {
                case 39 -> helmet;
                case 38 -> chestplate;
                case 37 -> leggings;
                case 36 -> boots;
                case 40 -> offhand;
                default -> null;
            };
        }

        public void set(int slot, ItemStack stack) {
            ItemStack value = stack == null || stack.getType().isAir() ? null : stack.clone();
            if (slot >= 0 && slot < contents.length) {
                contents[slot] = value;
                loadedMain.add(slot);
                return;
            }
            switch (slot) {
                case 39 -> {
                    helmet = value;
                    loadedMain.add(103);
                }
                case 38 -> {
                    chestplate = value;
                    loadedMain.add(102);
                }
                case 37 -> {
                    leggings = value;
                    loadedMain.add(101);
                }
                case 36 -> {
                    boots = value;
                    loadedMain.add(100);
                }
                case 40 -> {
                    offhand = value;
                    loadedMain.add(-106);
                }
                default -> {
                }
            }
        }

        public ItemStack enderAt(int slot) {
            if (slot < 0 || slot >= ender.length) {
                return null;
            }
            return ender[slot];
        }

        public void enderSet(int slot, ItemStack stack) {
            if (slot < 0 || slot >= ender.length) {
                return;
            }
            ender[slot] = stack == null || stack.getType().isAir() ? null : stack.clone();
            loadedEnder.add(slot);
        }
    }

    public static void saveHeld(FileView view, boolean ender) throws IOException {
        if (ender) {
            saveEnder(view, view.ender);
            return;
        }
        saveMain(view, view.contents, view.helmet, view.chestplate, view.leggings, view.boots, view.offhand);
    }

    public static UUID findId(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            return online.getUniqueId();
        }
        for (OfflinePlayer offline : Bukkit.getOfflinePlayers()) {
            if (offline.getName() != null && offline.getName().equalsIgnoreCase(name) && offline.hasPlayedBefore()) {
                return offline.getUniqueId();
            }
        }
        return null;
    }

    public static FileView open(UUID id) throws IOException {
        prepare();
        Path path = file(id);
        if (!Files.isRegularFile(path)) {
            throw new IOException("файл игрока не найден");
        }
        try {
            Object tag = readCompressed.invoke(null, path, accounter());
            FileView view = new FileView(id, path, tag);
            readList(view, "Inventory", true);
            readList(view, "EnderItems", false);
            return view;
        } catch (ReflectiveOperationException exception) {
            throw new IOException(exception.getMessage(), exception);
        }
    }

    public static void saveMain(FileView view, ItemStack[] contents, ItemStack helmet, ItemStack chestplate,
            ItemStack leggings, ItemStack boots, ItemStack offhand) throws IOException {
        Player online = Bukkit.getPlayer(view.id);
        if (online != null) {
            applyLive(online, contents, helmet, chestplate, leggings, boots, offhand);
            return;
        }
        try {
            writeSlots(view, "Inventory", true, contents, helmet, chestplate, leggings, boots, offhand, null);
        } catch (ReflectiveOperationException exception) {
            throw new IOException(exception.getMessage(), exception);
        }
    }

    public static void saveEnder(FileView view, ItemStack[] ender) throws IOException {
        Player online = Bukkit.getPlayer(view.id);
        if (online != null) {
            for (int slot = 0; slot < 27; slot++) {
                online.getEnderChest().setItem(slot, ender[slot] == null ? null : ender[slot].clone());
            }
            return;
        }
        try {
            writeSlots(view, "EnderItems", false, null, null, null, null, null, null, ender);
        } catch (ReflectiveOperationException exception) {
            throw new IOException(exception.getMessage(), exception);
        }
    }

    public static int give(String name, ItemStack stack) throws IOException {
        UUID id = findId(name);
        if (id == null) {
            return -1;
        }
        Player online = Bukkit.getPlayer(id);
        if (online != null) {
            var leftover = online.getInventory().addItem(stack.clone());
            int left = 0;
            for (ItemStack extra : leftover.values()) {
                left += extra.getAmount();
                online.getWorld().dropItemNaturally(online.getLocation(), extra);
            }
            return left;
        }
        FileView view = open(id);
        int left = add(view.contents, stack);
        saveMain(view, view.contents, view.helmet, view.chestplate, view.leggings, view.boots, view.offhand);
        return left;
    }

    public static Location readLocation(UUID id) throws IOException {
        FileView view = open(id);
        try {
            String dimension = (String) view.tag.getClass()
                    .getMethod("getStringOr", String.class, String.class)
                    .invoke(view.tag, "Dimension", "minecraft:overworld");
            Object pos = getListOrEmpty.invoke(view.tag, "Pos");
            if (((List<?>) pos).size() < 3) {
                throw new IOException("нет сохранённой точки");
            }
            double x = listNumber(pos, true, 0);
            double y = listNumber(pos, true, 1);
            double z = listNumber(pos, true, 2);
            Object rotation = getListOrEmpty.invoke(view.tag, "Rotation");
            float yaw = ((List<?>) rotation).size() > 0 ? (float) listNumber(rotation, false, 0) : 0.0F;
            float pitch = ((List<?>) rotation).size() > 1 ? (float) listNumber(rotation, false, 1) : 0.0F;
            World world = world(dimension);
            if (world == null) {
                throw new IOException("мир не найден");
            }
            return new Location(world, x, y, z, yaw, pitch);
        } catch (ReflectiveOperationException exception) {
            throw new IOException(exception.getMessage(), exception);
        }
    }

    public static void writeLocation(UUID id, Location location) throws IOException {
        if (location.getWorld() == null) {
            throw new IOException("мир не найден");
        }
        Player online = Bukkit.getPlayer(id);
        if (online != null) {
            online.teleport(location);
            return;
        }
        FileView view = open(id);
        try {
            putTag.invoke(view.tag, "Pos", numericList(true, location.getX(), location.getY(), location.getZ()));
            putTag.invoke(view.tag, "Rotation", numericList(false, location.getYaw(), location.getPitch()));
            view.tag.getClass().getMethod("putString", String.class, String.class)
                    .invoke(view.tag, "Dimension", location.getWorld().getKey().toString());
            writeCompressed.invoke(null, view.tag, view.path);
        } catch (ReflectiveOperationException exception) {
            throw new IOException(exception.getMessage(), exception);
        }
    }

    private static double listNumber(Object list, boolean doubles, int index) throws ReflectiveOperationException {
        if (doubles) {
            return ((Number) list.getClass().getMethod("getDoubleOr", int.class, double.class)
                    .invoke(list, index, 0.0D)).doubleValue();
        }
        return ((Number) list.getClass().getMethod("getFloatOr", int.class, float.class)
                .invoke(list, index, 0.0F)).doubleValue();
    }

    @SuppressWarnings("unchecked")
    private static Object numericList(boolean doubles, double... values) throws ReflectiveOperationException {
        Object list = Class.forName("net.minecraft.nbt.ListTag").getConstructor().newInstance();
        Class<?> type = Class.forName(doubles ? "net.minecraft.nbt.DoubleTag" : "net.minecraft.nbt.FloatTag");
        Method valueOf = doubles
                ? type.getMethod("valueOf", double.class)
                : type.getMethod("valueOf", float.class);
        List<Object> written = (List<Object>) list;
        for (double value : values) {
            written.add(doubles ? valueOf.invoke(null, value) : valueOf.invoke(null, (float) value));
        }
        return list;
    }

    private static World world(String dimension) {
        NamespacedKey key = NamespacedKey.fromString(dimension);
        if (key != null) {
            World found = Bukkit.getWorld(key);
            if (found != null) {
                return found;
            }
        }
        if (dimension != null && dimension.endsWith("overworld") && !Bukkit.getWorlds().isEmpty()) {
            return Bukkit.getWorlds().get(0);
        }
        return null;
    }

    private static void applyLive(Player player, ItemStack[] contents, ItemStack helmet, ItemStack chestplate,
            ItemStack leggings, ItemStack boots, ItemStack offhand) {
        PlayerInventory inventory = player.getInventory();
        for (int slot = 0; slot < 36; slot++) {
            inventory.setItem(slot, contents[slot] == null ? null : contents[slot].clone());
        }
        inventory.setHelmet(helmet == null ? null : helmet.clone());
        inventory.setChestplate(chestplate == null ? null : chestplate.clone());
        inventory.setLeggings(leggings == null ? null : leggings.clone());
        inventory.setBoots(boots == null ? null : boots.clone());
        inventory.setItemInOffHand(offhand == null ? null : offhand.clone());
    }

    private static int add(ItemStack[] contents, ItemStack stack) {
        int left = stack.getAmount();
        int max = Math.max(1, stack.getMaxStackSize());
        for (int slot = 0; slot < contents.length && left > 0; slot++) {
            ItemStack existing = contents[slot];
            if (existing != null && existing.isSimilar(stack) && existing.getAmount() < max) {
                int move = Math.min(left, max - existing.getAmount());
                existing.setAmount(existing.getAmount() + move);
                left -= move;
            }
        }
        for (int slot = 0; slot < contents.length && left > 0; slot++) {
            if (contents[slot] == null || contents[slot].getType().isAir()) {
                int move = Math.min(left, max);
                ItemStack placed = stack.clone();
                placed.setAmount(move);
                contents[slot] = placed;
                left -= move;
            }
        }
        return left;
    }

    private static void readList(FileView view, String key, boolean main) throws ReflectiveOperationException {
        Object list = getListOrEmpty.invoke(view.tag, key);
        for (Object element : (List<?>) list) {
            if (!element.getClass().getName().endsWith("CompoundTag")) {
                continue;
            }
            int slot = ((Number) getByteOr.invoke(element, "Slot", (byte) 0)).intValue();
            ItemStack item = toBukkit(element);
            if (item == null) {
                continue;
            }
            if (main) {
                placeMain(view, slot, item);
            } else if (slot >= 0 && slot < view.ender.length) {
                view.ender[slot] = item;
                view.loadedEnder.add(slot);
            }
        }
    }

    private static void placeMain(FileView view, int slot, ItemStack item) {
        if (slot >= 0 && slot < view.contents.length) {
            view.contents[slot] = item;
            view.loadedMain.add(slot);
            return;
        }
        switch (slot) {
            case 103 -> {
                view.helmet = item;
                view.loadedMain.add(slot);
            }
            case 102 -> {
                view.chestplate = item;
                view.loadedMain.add(slot);
            }
            case 101 -> {
                view.leggings = item;
                view.loadedMain.add(slot);
            }
            case 100 -> {
                view.boots = item;
                view.loadedMain.add(slot);
            }
            case -106 -> {
                view.offhand = item;
                view.loadedMain.add(slot);
            }
            default -> {
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static void writeSlots(FileView view, String key, boolean main, ItemStack[] contents, ItemStack helmet,
            ItemStack chestplate, ItemStack leggings, ItemStack boots, ItemStack offhand, ItemStack[] ender)
            throws ReflectiveOperationException, IOException {
        Object list = getListOrEmpty.invoke(view.tag, key);
        List<Object> kept = new ArrayList<>();
        Set<Integer> loaded = main ? view.loadedMain : view.loadedEnder;
        for (Object element : (List<?>) list) {
            if (!element.getClass().getName().endsWith("CompoundTag")) {
                kept.add(element);
                continue;
            }
            int slot = ((Number) getByteOr.invoke(element, "Slot", (byte) 0)).intValue();
            if (!loaded.contains(slot)) {
                kept.add(element);
            }
        }
        Object replacement = Class.forName("net.minecraft.nbt.ListTag").getConstructor().newInstance();
        List<Object> written = (List<Object>) replacement;
        written.addAll(kept);
        if (main) {
            for (int slot = 0; slot < contents.length; slot++) {
                addItem(written, slot, contents[slot]);
            }
            addItem(written, 103, helmet);
            addItem(written, 102, chestplate);
            addItem(written, 101, leggings);
            addItem(written, 100, boots);
            addItem(written, -106, offhand);
        } else {
            for (int slot = 0; slot < ender.length; slot++) {
                addItem(written, slot, ender[slot]);
            }
        }
        putTag.invoke(view.tag, key, replacement);
        writeCompressed.invoke(null, view.tag, view.path);
    }

    private static void addItem(List<Object> list, int slot, ItemStack stack) throws ReflectiveOperationException {
        if (stack == null || stack.getType().isAir() || stack.getAmount() <= 0) {
            return;
        }
        Object tag = toTag(stack);
        if (tag == null) {
            return;
        }
        putByte.invoke(tag, "Slot", (byte) slot);
        list.add(tag);
    }

    private static ItemStack toBukkit(Object compound) throws ReflectiveOperationException {
        Object copy = copyTag.invoke(compound);
        removeKey.invoke(copy, "Slot");
        Object parsed = unwrap(codecParse.invoke(codec, ops, copy));
        if (parsed == null || Boolean.TRUE.equals(isEmpty.invoke(parsed))) {
            return null;
        }
        ItemStack stack = (ItemStack) asBukkit.invoke(null, parsed);
        return stack == null || stack.getType().isAir() ? null : stack.clone();
    }

    private static Object toTag(ItemStack stack) throws ReflectiveOperationException {
        Object nms = asNms.invoke(null, stack.clone());
        if (Boolean.TRUE.equals(isEmpty.invoke(nms))) {
            return null;
        }
        return unwrap(codecEncode.invoke(codec, ops, nms));
    }

    private static Object unwrap(Object dataResult) throws ReflectiveOperationException {
        Object value = dataResult.getClass().getMethod("result").invoke(dataResult);
        if (value instanceof Optional<?> optional) {
            return optional.orElse(null);
        }
        return null;
    }

    private static Path file(UUID id) {
        String name = id + ".dat";
        for (World world : Bukkit.getWorlds()) {
            Path path = world.getWorldFolder().toPath().resolve("playerdata").resolve(name);
            if (Files.isRegularFile(path)) {
                return path;
            }
        }
        return Bukkit.getWorlds().get(0).getWorldFolder().toPath().resolve("playerdata").resolve(name);
    }

    private static Object accounter() throws ReflectiveOperationException {
        return Class.forName("net.minecraft.nbt.NbtAccounter").getMethod("unlimitedHeap").invoke(null);
    }

    public static double tagNumber(FileView view, String key, double fallback) throws IOException {
        prepare();
        try {
            try {
                return ((Number) view.tag.getClass().getMethod("getDoubleOr", String.class, double.class)
                        .invoke(view.tag, key, fallback)).doubleValue();
            } catch (NoSuchMethodException ignored) {
                return ((Number) view.tag.getClass().getMethod("getFloatOr", String.class, float.class)
                        .invoke(view.tag, key, (float) fallback)).doubleValue();
            }
        } catch (ReflectiveOperationException exception) {
            throw new IOException(exception.getMessage(), exception);
        }
    }

    public static int tagInt(FileView view, String key, int fallback) throws IOException {
        prepare();
        try {
            return ((Number) view.tag.getClass().getMethod("getIntOr", String.class, int.class)
                    .invoke(view.tag, key, fallback)).intValue();
        } catch (ReflectiveOperationException exception) {
            throw new IOException(exception.getMessage(), exception);
        }
    }

    public static void putNumber(FileView view, String key, double value, boolean integer) throws IOException {
        prepare();
        try {
            if (integer) {
                view.tag.getClass().getMethod("putInt", String.class, int.class).invoke(view.tag, key, (int) Math.round(value));
            } else {
                try {
                    view.tag.getClass().getMethod("putFloat", String.class, float.class).invoke(view.tag, key, (float) value);
                } catch (NoSuchMethodException ignored) {
                    view.tag.getClass().getMethod("putDouble", String.class, double.class).invoke(view.tag, key, value);
                }
            }
        } catch (ReflectiveOperationException exception) {
            throw new IOException(exception.getMessage(), exception);
        }
    }

    public static double attributeBase(FileView view, String id, double fallback) throws IOException {
        prepare();
        try {
            Object list = getListOrEmpty.invoke(view.tag, "attributes");
            for (Object element : (List<?>) list) {
                if (!element.getClass().getName().endsWith("CompoundTag")) {
                    continue;
                }
                String key = (String) element.getClass().getMethod("getStringOr", String.class, String.class)
                        .invoke(element, "id", "");
                if (id.equals(key) || ("minecraft:generic." + id.substring(id.indexOf(':') + 1)).equals(key)) {
                    return compoundNumber(element, "base", fallback);
                }
            }
            return fallback;
        } catch (ReflectiveOperationException exception) {
            throw new IOException(exception.getMessage(), exception);
        }
    }

    public static void setAttributeBase(FileView view, String id, double value) throws IOException {
        prepare();
        try {
            Object list = getListOrEmpty.invoke(view.tag, "attributes");
            Object replacement = Class.forName("net.minecraft.nbt.ListTag").getConstructor().newInstance();
            @SuppressWarnings("unchecked")
            List<Object> written = (List<Object>) replacement;
            boolean replaced = false;
            for (Object element : (List<?>) list) {
                if (!element.getClass().getName().endsWith("CompoundTag")) {
                    written.add(element);
                    continue;
                }
                String key = (String) element.getClass().getMethod("getStringOr", String.class, String.class)
                        .invoke(element, "id", "");
                String plain = id.substring(id.indexOf(':') + 1);
                if (id.equals(key) || ("minecraft:generic." + plain).equals(key)) {
                    written.add(attributeTag(id, value));
                    replaced = true;
                } else {
                    written.add(element);
                }
            }
            if (!replaced) {
                written.add(attributeTag(id, value));
            }
            putTag.invoke(view.tag, "attributes", replacement);
        } catch (ReflectiveOperationException exception) {
            throw new IOException(exception.getMessage(), exception);
        }
    }

    public static List<String> effectLines(FileView view) throws IOException {
        prepare();
        List<String> lines = new ArrayList<>();
        try {
            Object list = getListOrEmpty.invoke(view.tag, "ActiveEffects");
            for (Object element : (List<?>) list) {
                if (!element.getClass().getName().endsWith("CompoundTag")) {
                    continue;
                }
                String id = (String) element.getClass().getMethod("getStringOr", String.class, String.class)
                        .invoke(element, "id", "");
                int duration = ((Number) element.getClass().getMethod("getIntOr", String.class, int.class)
                        .invoke(element, "duration", 0)).intValue();
                int amplifier = ((Number) element.getClass().getMethod("getIntOr", String.class, int.class)
                        .invoke(element, "amplifier", 0)).intValue();
                if (!id.isBlank()) {
                    lines.add(id + " " + duration + " " + amplifier);
                }
            }
            return lines;
        } catch (ReflectiveOperationException exception) {
            throw new IOException(exception.getMessage(), exception);
        }
    }

    public static void writeEffects(FileView view, List<String> lines) throws IOException {
        prepare();
        try {
            Object replacement = Class.forName("net.minecraft.nbt.ListTag").getConstructor().newInstance();
            @SuppressWarnings("unchecked")
            List<Object> written = (List<Object>) replacement;
            for (String line : lines) {
                String[] parts = line.split(" ");
                if (parts.length < 3) {
                    continue;
                }
                Object tag = Class.forName("net.minecraft.nbt.CompoundTag").getConstructor().newInstance();
                tag.getClass().getMethod("putString", String.class, String.class).invoke(tag, "id", parts[0]);
                tag.getClass().getMethod("putInt", String.class, int.class).invoke(tag, "duration", Integer.parseInt(parts[1]));
                tag.getClass().getMethod("putInt", String.class, int.class).invoke(tag, "amplifier", Integer.parseInt(parts[2]));
                putByte.invoke(tag, "ambient", (byte) 0);
                putByte.invoke(tag, "show_particles", (byte) 1);
                putByte.invoke(tag, "show_icon", (byte) 1);
                written.add(tag);
            }
            putTag.invoke(view.tag, "ActiveEffects", replacement);
        } catch (ReflectiveOperationException exception) {
            throw new IOException(exception.getMessage(), exception);
        }
    }

    public static void saveTag(FileView view) throws IOException {
        prepare();
        try {
            writeCompressed.invoke(null, view.tag, view.path);
        } catch (ReflectiveOperationException exception) {
            throw new IOException(exception.getMessage(), exception);
        }
    }

    private static Object attributeTag(String id, double value) throws ReflectiveOperationException {
        Object tag = Class.forName("net.minecraft.nbt.CompoundTag").getConstructor().newInstance();
        tag.getClass().getMethod("putString", String.class, String.class).invoke(tag, "id", id);
        try {
            tag.getClass().getMethod("putDouble", String.class, double.class).invoke(tag, "base", value);
        } catch (NoSuchMethodException ignored) {
            tag.getClass().getMethod("putFloat", String.class, float.class).invoke(tag, "base", (float) value);
        }
        return tag;
    }

    private static double compoundNumber(Object tag, String key, double fallback) throws ReflectiveOperationException {
        try {
            return ((Number) tag.getClass().getMethod("getDoubleOr", String.class, double.class)
                    .invoke(tag, key, fallback)).doubleValue();
        } catch (NoSuchMethodException ignored) {
            return ((Number) tag.getClass().getMethod("getFloatOr", String.class, float.class)
                    .invoke(tag, key, (float) fallback)).doubleValue();
        }
    }

    private static synchronized void prepare() throws IOException {
        if (ready) {
            return;
        }
        try {
            Class<?> nbtIo = Class.forName("net.minecraft.nbt.NbtIo");
            Class<?> accounter = Class.forName("net.minecraft.nbt.NbtAccounter");
            Class<?> compound = Class.forName("net.minecraft.nbt.CompoundTag");
            Class<?> tag = Class.forName("net.minecraft.nbt.Tag");
            Class<?> itemStack = Class.forName("net.minecraft.world.item.ItemStack");
            Class<?> dynamicOps = Class.forName("com.mojang.serialization.DynamicOps");
            Class<?> codecType = Class.forName("com.mojang.serialization.Codec");
            Class<?> craft = Class.forName("org.bukkit.craftbukkit.inventory.CraftItemStack");
            readCompressed = nbtIo.getMethod("readCompressed", Path.class, accounter);
            writeCompressed = nbtIo.getMethod("writeCompressed", compound, Path.class);
            getListOrEmpty = compound.getMethod("getListOrEmpty", String.class);
            putTag = compound.getMethod("put", String.class, tag);
            copyTag = null;
            for (Method method : compound.getDeclaredMethods()) {
                if ("copy".equals(method.getName()) && method.getParameterCount() == 0
                        && "CompoundTag".equals(method.getReturnType().getSimpleName())) {
                    copyTag = method;
                    break;
                }
            }
            if (copyTag == null) {
                throw new ReflectiveOperationException("CompoundTag.copy");
            }
            removeKey = compound.getMethod("remove", String.class);
            getByteOr = compound.getMethod("getByteOr", String.class, byte.class);
            putByte = compound.getMethod("putByte", String.class, byte.class);
            codec = itemStack.getField("CODEC").get(null);
            codecParse = codecType.getMethod("parse", dynamicOps, Object.class);
            codecEncode = codecType.getMethod("encodeStart", dynamicOps, Object.class);
            asBukkit = craft.getMethod("asBukkitCopy", itemStack);
            asNms = craft.getMethod("asNMSCopy", ItemStack.class);
            isEmpty = itemStack.getMethod("isEmpty");
            Object server = Bukkit.getServer().getClass().getMethod("getServer").invoke(Bukkit.getServer());
            Object registries = server.getClass().getMethod("registryAccess").invoke(server);
            Object nbtOps = Class.forName("net.minecraft.nbt.NbtOps").getField("INSTANCE").get(null);
            ops = registries.getClass().getMethod("createSerializationContext", dynamicOps).invoke(registries, nbtOps);
            ready = true;
        } catch (ReflectiveOperationException exception) {
            throw new IOException(exception.getMessage(), exception);
        }
    }
}
