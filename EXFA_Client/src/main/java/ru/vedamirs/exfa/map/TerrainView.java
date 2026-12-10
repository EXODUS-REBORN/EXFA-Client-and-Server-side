package ru.vedamirs.exfa.map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import ru.vedamirs.exfa.ExfaClient;
import ru.vedamirs.exfa.ListedPlayers;
import ru.vedamirs.exfa.ListedWarps;
import ru.vedamirs.exfa.MapTpScreen;
import ru.vedamirs.exfa.PlayerListPayload;
import ru.vedamirs.exfa.render.ExfaText;

/**
 * The panel map. Terrain comes from the server for loaded chunks only.
 */
public final class TerrainView {
    private static final int[] COLORS = {
            0xFF1A1E24, 0xFF5B8C3E, 0xFF6B4A2F, 0xFF8A8A8A, 0xFFD6C48A,
            0xFF2E5E8C, 0xFF2F6B32, 0xFF8B6914, 0xFFF2F6FA, 0xFF8C3A3A,
            0xFF4A4A52, 0xFFE25822, 0xFF6E8F3A, 0xFF7A7A72
    };
    private static final int[] ZOOMS = {1, 2, 4, 8, 16, 32};

    private static boolean placed;
    private static double centerX;
    private static double centerZ;
    private static int zoomIndex = 2;
    private static boolean dragging;
    private static String picked = "";
    private static String openProfile = "";
    private static int tick;

    private TerrainView() {
    }

    public static void tick(Minecraft minecraft, boolean open) {
        if (!open || minecraft.player == null) {
            dragging = false;
            return;
        }
        if (!placed) {
            centerX = minecraft.player.getX();
            centerZ = minecraft.player.getZ();
            placed = true;
        }
        tick++;
        if (tick == 1 || tick % 20 == 0) {
            PlayerListPayload.request();
            TerrainPayload.request(centerX, centerZ, ZOOMS[zoomIndex]);
        }
    }

    public static void render(GuiGraphics graphics, int x, int y, int width, int height) {
        int size = Math.max(1, TerrainPayload.size());
        int pixel = Math.max(1, Math.min(width, height) / size);
        int mapW = pixel * size;
        int mapH = pixel * size;
        int left = x + (width - mapW) / 2;
        int top = y;
        byte[] cells = TerrainPayload.cells();
        byte[] heights = TerrainPayload.heights();
        for (int row = 0; row < size; row++) {
            for (int col = 0; col < size; col++) {
                int index = row * size + col;
                int color = COLORS[0];
                if (cells != null && index < cells.length) {
                    int id = cells[index] & 0xFF;
                    if (id >= 0 && id < COLORS.length) {
                        color = COLORS[id];
                    }
                }
                graphics.fill(left + col * pixel, top + row * pixel, left + (col + 1) * pixel, top + (row + 1) * pixel, color);
            }
        }
        String here = ListedPlayers.here();
        for (ListedWarps.Warp warp : ListedWarps.details()) {
            if (!inView(warp.x(), warp.z(), left, top, mapW, mapH)) {
                continue;
            }
            int px = worldToX(warp.x(), left, mapW);
            int py = worldToY(warp.z(), top, mapH);
            boolean local = warp.local(here);
            graphics.fill(px - 2, py - 2, px + 3, py + 3, local ? 0xFF55FF55 : 0xFF8E98A8);
            String label = local ? warp.name() : warp.name() + " [" + warp.server() + "]";
            ExfaText.draw(graphics, label, px + 4, py - 4, local ? 0xFFD8FFD8 : 0xFFB7C0CE);
        }
        for (ListedPlayers.Person person : ListedPlayers.get()) {
            if (!person.online() || person.x() == null || person.z() == null) {
                continue;
            }
            if (!inView(person.x(), person.z(), left, top, mapW, mapH)) {
                continue;
            }
            int px = worldToX(person.x(), left, mapW);
            int py = worldToY(person.z(), top, mapH);
            boolean chosen = person.name().equalsIgnoreCase(picked);
            graphics.fill(px - 3, py - 3, px + 4, py + 4, chosen ? 0xFFFFAA00 : 0xFF4C8DFF);
            ExfaText.draw(graphics, person.name(), px + 5, py - 4, 0xFFF4F7FB);
        }
        int zoom = ZOOMS[zoomIndex];
        ExfaText.draw(graphics, "масштаб 1:" + zoom + "  " + (int) centerX + " " + (int) centerZ, x, y + mapH + 4, 0xFFB7C0CE);
        String hint = picked.isBlank()
                ? "Колёсико — масштаб. Тяни карту. Точка — кого телепортировать. Игрок — выбрать, ещё раз — к нему."
                : picked + "  ·  ещё ЛКМ — к нему. ПКМ — профиль. Точка — телепорт игроков.";
        ExfaText.draw(graphics, hint, x, y + mapH + 4 + ExfaText.lineHeight(), 0xFF8E98A8);
        if (heights == null) {
            ExfaText.draw(graphics, "Жду прогруженные чанки", x + 8, y + 8, 0xFFF4F7FB);
        }
    }

    public static boolean click(Minecraft minecraft, double mouseX, double mouseY, int button, int x, int y, int width, int height) {
        int size = Math.max(1, TerrainPayload.size());
        int pixel = Math.max(1, Math.min(width, height) / size);
        int mapW = pixel * size;
        int mapH = pixel * size;
        int left = x + (width - mapW) / 2;
        int top = y;
        if (mouseX < left || mouseY < top || mouseX > left + mapW || mouseY > top + mapH) {
            return false;
        }
        ListedPlayers.Person person = playerAt(mouseX, mouseY, left, top, mapW, mapH);
        if (person != null && button == 0) {
            if (person.name().equalsIgnoreCase(picked)) {
                ExfaClient.command(minecraft, "tp " + person.name());
            } else {
                picked = person.name();
            }
            return true;
        }
        if (person != null && button == 1) {
            picked = person.name();
            openProfile = person.name();
            return true;
        }
        if (person != null) {
            picked = person.name();
            return true;
        }
        ListedWarps.Warp warp = warpAt(mouseX, mouseY, left, top, mapW, mapH);
        if (warp != null) {
            if (!warp.local(ListedPlayers.here())) {
                picked = warp.name() + " [" + warp.server() + "]";
                return true;
            }
            if (button == 0) {
                minecraft.setScreen(new MapTpScreen(warp.x(), warp.y(), warp.z(), warp.world()));
            }
            return true;
        }
        if (button == 0) {
            double worldX = screenToWorldX(mouseX, left, mapW);
            double worldZ = screenToWorldZ(mouseY, top, mapH);
            int heightY = heightAt(mouseX, mouseY, left, top, pixel);
            minecraft.setScreen(new MapTpScreen(worldX, heightY, worldZ, ""));
            return true;
        }
        return true;
    }

    public static boolean drag(double mouseX, double mouseY, double dragX, double dragY, int x, int y, int width, int height) {
        int size = Math.max(1, TerrainPayload.size());
        int pixel = Math.max(1, Math.min(width, height) / size);
        int mapW = pixel * size;
        int mapH = pixel * size;
        int left = x + (width - mapW) / 2;
        if (mouseY < y || mouseY > y + mapH || mouseX < left || mouseX > left + mapW) {
            if (!dragging) {
                return false;
            }
        }
        dragging = true;
        double blocks = ZOOMS[zoomIndex] / (double) Math.max(1, pixel);
        centerX -= dragX * blocks;
        centerZ -= dragY * blocks;
        return true;
    }

    public static void release() {
        dragging = false;
        TerrainPayload.request(centerX, centerZ, ZOOMS[zoomIndex]);
    }

    public static boolean scroll(double mouseX, double mouseY, double scrollY, int x, int y, int width, int height) {
        int size = Math.max(1, TerrainPayload.size());
        int pixel = Math.max(1, Math.min(width, height) / size);
        int mapH = pixel * size;
        int left = x + (width - mapW(width, height)) / 2;
        if (mouseX < left || mouseX > left + mapW(width, height) || mouseY < y || mouseY > y + mapH) {
            return false;
        }
        if (scrollY > 0) {
            zoomIndex = Math.max(0, zoomIndex - 1);
        } else if (scrollY < 0) {
            zoomIndex = Math.min(ZOOMS.length - 1, zoomIndex + 1);
        }
        TerrainPayload.request(centerX, centerZ, ZOOMS[zoomIndex]);
        return true;
    }

    public static String picked() {
        return picked;
    }

    public static String takeProfile() {
        String name = openProfile;
        openProfile = "";
        return name;
    }

    private static int mapW(int width, int height) {
        int size = Math.max(1, TerrainPayload.size());
        int pixel = Math.max(1, Math.min(width, height) / size);
        return pixel * size;
    }

    private static boolean inView(double worldX, double worldZ, int left, int top, int mapW, int mapH) {
        int px = worldToX(worldX, left, mapW);
        int py = worldToY(worldZ, top, mapH);
        return px >= left && px <= left + mapW && py >= top && py <= top + mapH;
    }

    private static int worldToX(double worldX, int left, int mapW) {
        double span = TerrainPayload.size() * (double) ZOOMS[zoomIndex];
        double start = centerX - span / 2.0;
        return left + (int) Math.round((worldX - start) / ZOOMS[zoomIndex] * (mapW / (double) TerrainPayload.size()));
    }

    private static int worldToY(double worldZ, int top, int mapH) {
        double span = TerrainPayload.size() * (double) ZOOMS[zoomIndex];
        double start = centerZ - span / 2.0;
        return top + (int) Math.round((worldZ - start) / ZOOMS[zoomIndex] * (mapH / (double) TerrainPayload.size()));
    }

    private static double screenToWorldX(double mouseX, int left, int mapW) {
        double span = TerrainPayload.size() * (double) ZOOMS[zoomIndex];
        return centerX - span / 2.0 + (mouseX - left) / mapW * span;
    }

    private static double screenToWorldZ(double mouseY, int top, int mapH) {
        double span = TerrainPayload.size() * (double) ZOOMS[zoomIndex];
        return centerZ - span / 2.0 + (mouseY - top) / mapH * span;
    }

    private static int heightAt(double mouseX, double mouseY, int left, int top, int pixel) {
        byte[] heights = TerrainPayload.heights();
        if (heights == null || pixel <= 0) {
            return 80;
        }
        int col = (int) ((mouseX - left) / pixel);
        int row = (int) ((mouseY - top) / pixel);
        int size = TerrainPayload.size();
        if (col < 0 || row < 0 || col >= size || row >= size) {
            return 80;
        }
        int index = row * size + col;
        if (index >= heights.length) {
            return 80;
        }
        int y = heights[index] & 0xFF;
        return y <= 1 ? 80 : y;
    }

    private static ListedPlayers.Person playerAt(double mouseX, double mouseY, int left, int top, int mapW, int mapH) {
        ListedPlayers.Person found = null;
        double best = 10 * 10;
        for (ListedPlayers.Person person : ListedPlayers.get()) {
            if (!person.online() || person.x() == null || person.z() == null) {
                continue;
            }
            int px = worldToX(person.x(), left, mapW);
            int py = worldToY(person.z(), top, mapH);
            double dx = mouseX - px;
            double dy = mouseY - py;
            double dist = dx * dx + dy * dy;
            if (dist < best) {
                best = dist;
                found = person;
            }
        }
        return found;
    }

    private static ListedWarps.Warp warpAt(double mouseX, double mouseY, int left, int top, int mapW, int mapH) {
        ListedWarps.Warp found = null;
        double best = 8 * 8;
        for (ListedWarps.Warp warp : ListedWarps.details()) {
            int px = worldToX(warp.x(), left, mapW);
            int py = worldToY(warp.z(), top, mapH);
            double dx = mouseX - px;
            double dy = mouseY - py;
            double dist = dx * dx + dy * dy;
            if (dist < best) {
                best = dist;
                found = warp;
            }
        }
        return found;
    }

}
