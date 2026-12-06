package ru.vedamirs.exfa;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.PlayerSkin;
import org.lwjgl.glfw.GLFW;
import ru.vedamirs.exfa.browser.ClientSettings;
import ru.vedamirs.exfa.render.ExfaText;
import ru.vedamirs.exfa.render.VectorGraphics;
import ru.vedamirs.exfa.ui.ColorPalette;
import ru.vedamirs.exfa.ui.EffectNames;
import ru.vedamirs.exfa.ui.EffectPicker;
import ru.vedamirs.exfa.ui.ItemIcons;
import ru.vedamirs.exfa.ui.Paint;
import ru.vedamirs.exfa.ui.SoftButton;

public final class ExfaScreen extends Screen {
    private static final int GRIP = 6;
    private static final List<String> SERVERS = List.of("dev", "build");
    private static final List<String> BAN_UNITS = List.of("мин", "час", "дни");
    private static final List<String> BAN_SUFFIX = List.of("m", "h", "d");
    private static final String[] SLIDERS = {"Яркость", "Размер"};

    private enum Page {
        PLAYER, PUNISH, MASS, WORLD, SETTINGS
    }

    private record Command(String label, Runnable action) {
    }

    private enum Resize {
        NONE, N, S, E, W, NE, NW, SE, SW
    }

    private final String suggested;
    private Page page = Page.PLAYER;
    private String selectedName = "";
    private String extraText = "";
    private String warpName = "";
    private String massItem = "";
    private int walkSpeed = 1;
    private int flySpeed = 1;
    private int banAmount = 1;
    private int banUnit = 1;
    private int serverIndex;
    private int panelWidth = ClientSettings.panelWidth();
    private int panelHeight = ClientSettings.panelHeight();
    private int anchorX = -1;
    private int anchorY = -1;
    private boolean dragging;
    private Resize resize = Resize.NONE;
    private int resizeX;
    private int resizeY;
    private int resizeW;
    private int resizeH;
    private double resizeMouseX;
    private double resizeMouseY;
    private int slider = -1;
    private float sliderAmount;
    private double sliderMouse;
    private int sliderTrackX;
    private int sliderTrackW;
    private int fontScroll;
    private int settingsScroll;
    private int listScroll;
    private int actionScroll;
    private boolean onlineOnly = true;
    private boolean fontOpen;
    private int flowX;
    private final ColorPalette palette = new ColorPalette();
    private final EffectPicker effectPicker = new EffectPicker();
    private final List<ScrollPiece> scrollPieces = new ArrayList<>();
    private boolean trackScroll;
    private int playerScroll;
    private boolean enderView;
    private int refreshInspect;
    private int watch;
    private int barDrag = -1;
    private Double dragHearts;
    private Integer dragFood;
    private Integer dragArmor;
    private int shownRevision = -1;
    private EditBox heartsNow;
    private EditBox heartsMax;
    private EditBox foodBox;
    private EditBox armorBox;

    private record ScrollPiece(net.minecraft.client.gui.components.AbstractWidget widget, int x, int y, int width, int height) {
    }
    private boolean cursorApplied;
    private long cursorH;
    private long cursorV;
    private long cursorNwse;
    private long cursorNesw;
    private EditBox search;
    private String searchText = "";
    private EditBox extra;
    private EditBox warp;
    private EditBox mass;
    private int massScroll;
    private final Set<String> selected = new LinkedHashSet<>();

    public ExfaScreen(String suggested) {
        super(Component.translatable("screen.exfa.title"));
        this.suggested = suggested;
    }

    public ExfaScreen() {
        this(null);
    }

    @Override
    protected void init() {
        if (selectedName.isBlank()) {
            if (suggested != null && !suggested.isBlank()) {
                selectedName = suggested;
            } else if (minecraft != null && minecraft.player != null) {
                selectedName = minecraft.player.getGameProfile().name();
            }
        }
        refreshPlayers();
        PlayerListPayload.request();

        ensureAnchor();
        fitPage();
        scrollPieces.clear();
        trackScroll = false;
        search = new EditBox(this.font, ox(railInnerX()), oy(searchY()), Math.max(1, su(railInnerW())), su(rowH()), Component.literal("Поиск"));
        search.setHint(Component.literal("Поиск игрока..."));
        search.setValue(searchText);
        search.setResponder(value -> searchText = value);
        addRenderableWidget(search);
        addPageTabs();

        int left = contentLeft();
        int width = contentWidth();
        int y = contentTop();

        switch (page) {
            case PLAYER -> {
                trackScroll = true;
                heartsMax = vitalBox(left + width - 52, vitalsY(), 46, "макс");
                trackScroll = false;
                Inspection.request(name(), enderView);
            }
            case PUNISH -> {
                trackScroll = true;
                extra = new EditBox(this.font, ox(left), oy(y), Math.max(1, su(width)), su(rowH()), Component.translatable("screen.exfa.extra"));
                extra.setHint(Component.translatable("screen.exfa.extra"));
                extra.setValue(extraText);
                extra.setResponder(value -> extraText = value);
                addRenderableWidget(extra);
                remember(extra, left, y, width, rowH());
                banRow(left, width, y + rowH() + rowGap());
                trackScroll = false;
            }
            case MASS -> {
                int fieldY = y + rowH() + rowGap();
                int space = gap(6);
                int bringW = box(84);
                int giveW = box(80);
                int fieldW = Math.max(ClientSettings.fontSize(), width - giveW - bringW - space * 2);
                mass = new EditBox(this.font, ox(left), oy(fieldY), su(fieldW), su(rowH()), Component.literal("предмет"));
                mass.setHint(Component.literal("diamond 64"));
                mass.setValue(massItem);
                mass.setResponder(value -> massItem = value);
                addRenderableWidget(mass);
                addRenderableWidget(button(left + fieldW + space, fieldY, giveW, "Выдать", this::giveSelected));
                addRenderableWidget(button(left + fieldW + space * 2 + giveW, fieldY, bringW, "К себе", this::bringSelected));
            }
            case SETTINGS -> {
            }
            case WORLD -> {
                y = choiceRow(left, width, y, SERVERS.get(serverIndex), "На сервер", () -> changeServer(-1), () -> changeServer(1), () -> run("server " + SERVERS.get(serverIndex)));
                int arrow = box(20);
                int space = gap(4);
                beginRow(left);
                flowButton(y, arrow, "<", () -> nudgeWarp(-1));
                flowGap(space);
                int fieldW = Math.max(ClientSettings.fontSize(), width - arrow * 2 - space * 2);
                warp = new EditBox(this.font, ox(flowX), oy(y), su(fieldW), su(rowH()), Component.literal("варп"));
                warp.setHint(Component.literal("варп"));
                warp.setValue(warpName);
                warp.setResponder(value -> warpName = value);
                addRenderableWidget(warp);
                flowGap(fieldW + space);
                flowButton(y, arrow, ">", () -> nudgeWarp(1));
                y += rowH() + rowGap();
                y = row(left, y, "На варп", () -> runWarp("warp "), "Создать варп", () -> runWarp("warp set "));
                y = row(left, y, "Удалить варп", () -> runWarp("warp del "), "Список варпов", () -> run("warp list"));
                y = row(left, y, "День", () -> run("time set day"), "Рассвет", () -> run("time set 23000"));
                y = row(left, y, "Вечер", () -> run("time set 12000"), "Ночь", () -> run("time set night"));
                y = row(left, y, "Ясно", () -> run("weather clear"), "Дождь", () -> run("weather rain"));
                addRenderableWidget(button(left, y, Math.max(ClientSettings.fontSize(), contentWidth() / 2), "Гроза", () -> run("weather thunder")));
            }
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        refreshPlayers();
        VectorGraphics.drawBlur(graphics);
        Paint.surface(graphics, anchorX, anchorY, visualW(), visualH(), Math.max(4, su(16)), false, 1.0F);
        Paint.rounded(
                graphics,
                ox(railX()),
                oy(bodyTop()),
                su(railW()),
                su(Math.max(8, panelHeight - bodyTop() - pad())),
                Math.max(4, su(12)),
                Paint.shade(Paint.darken(ClientSettings.panelColor(), 8), 1.0F),
                Paint.shade(Paint.darken(ClientSettings.panelColor(), 18), 1.0F)
        );
        ExfaText.draw(graphics, "EXFA", ox(pad() + 6), oy(6), 0xFFFF8AD4);
        drawStats(graphics);
        drawFilters(graphics);
        drawList(graphics);
        drawProfile(graphics);
        if (page == Page.PLAYER || page == Page.PUNISH) {
            syncPlayerWidgets();
        }
        if (page == Page.PLAYER) {
            pullVitals();
        }
        super.render(graphics, mouseX, mouseY, partialTick);
        if (page == Page.SETTINGS) {
            drawSettings(graphics);
        } else if (page == Page.MASS) {
            drawMass(graphics);
        } else if (page == Page.PLAYER) {
            drawPlayerBody(graphics);
        } else if (page == Page.PUNISH) {
            drawPunishBody(graphics);
        }
        ExfaText.draw(graphics, "x", ox(panelWidth - 16), oy(6), 0xFFF4F7FB);
        drawGrip(graphics);
        updateCursor(mouseX, mouseY);
        if (palette.isOpen()) {
            palette.render(graphics, this.width, this.height);
            var box = palette.hexBox();
            if (box != null) {
                box.render(graphics, mouseX, mouseY, partialTick);
            }
        }
        if (effectPicker.isOpen()) {
            effectPicker.render(graphics, this.width, this.height);
            if (effectPicker.seconds() != null) {
                effectPicker.seconds().render(graphics, mouseX, mouseY, partialTick);
            }
            if (effectPicker.level() != null) {
                effectPicker.level().render(graphics, mouseX, mouseY, partialTick);
            }
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (palette.isOpen() && event.key() == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE) {
            closePalette();
            return true;
        }
        if (effectPicker.isOpen() && event.key() == GLFW.GLFW_KEY_ESCAPE) {
            closeEffects();
            return true;
        }
        if (search != null && search.isFocused() && event.key() == GLFW.GLFW_KEY_ENTER) {
            String typed = search.getValue().trim();
            if (!typed.isBlank()) {
                selectedName = typed;
                Inspection.request(selectedName, enderView);
            }
            return true;
        }
        if (page == Page.PLAYER && event.key() == GLFW.GLFW_KEY_ENTER && statFocused()) {
            applyVitals();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void removed() {
        if (cursorApplied && minecraft != null) {
            GLFW.glfwSetCursor(minecraft.getWindow().handle(), 0L);
            cursorApplied = false;
        }
        super.removed();
    }

    @Override
    public void tick() {
        super.tick();
        followKeys();
        if (page != Page.PLAYER || name().isBlank()) {
            return;
        }
        watch++;
        if (refreshInspect > 0) {
            refreshInspect--;
        }
        if (watch == 1 || watch % 40 == 0 || refreshInspect == 1) {
            Inspection.request(name(), enderView);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (effectPicker.isOpen()) {
            int hit = effectPicker.mouseClicked(event.x(), event.y(), this.width, this.height);
            if (hit == 2) {
                giveEffect();
                closeEffects();
                return true;
            }
            if (hit == 3) {
                closeEffects();
                return true;
            }
            if (hit == 1) {
                return true;
            }
            return super.mouseClicked(event, doubled);
        }
        if (page == Page.PLAYER && event.button() == 0 && beginBar(event.x(), event.y())) {
            return true;
        }
        if (page == Page.PLAYER && event.button() == 0 && statFocused() && !overStatBox(event.x(), event.y())) {
            applyVitals();
        }
        if (palette.mouseClicked(event.x(), event.y())) {
            if (palette.isClosing()) {
                closePalette();
            }
            return true;
        }
        if (onClose(event.x(), event.y())) {
            if (minecraft != null) {
                minecraft.setScreen(null);
            }
            return true;
        }
        Resize edge = hitResize(event.x(), event.y());
        if (edge != Resize.NONE && event.button() == 0) {
            resize = edge;
            resizeX = anchorX;
            resizeY = anchorY;
            resizeW = panelWidth;
            resizeH = panelHeight;
            resizeMouseX = event.x();
            resizeMouseY = event.y();
            return true;
        }
        if (page == Page.SETTINGS && event.button() == 0 && handleSettingsClick(event.x(), event.y())) {
            return true;
        }
        if (page == Page.SETTINGS && event.button() == 0 && beginSlider(event.x(), event.y())) {
            return true;
        }
        if (onHandle(event.x(), event.y())) {
            dragging = true;
            return true;
        }
        if (!insidePanel(event.x(), event.y())) {
            setFocused(null);
            return true;
        }
        if (event.button() == 0 && clickFilter(event.x(), event.y())) {
            return true;
        }
        if (event.button() == 0 && clickCopy(event.x(), event.y())) {
            return true;
        }
        if (event.button() == 0 && clickList(event.x(), event.y())) {
            return true;
        }
        if (event.button() == 0 && clickColumn(event.x(), event.y())) {
            return true;
        }
        if (event.button() == 0 && clickPlayerBody(event.x(), event.y())) {
            return true;
        }
        return super.mouseClicked(event, doubled);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (palette.mouseDragged(event.x(), event.y())) {
            return true;
        }
        if (resize != Resize.NONE) {
            resizeTo(event.x(), event.y());
            return true;
        }
        if (slider >= 0) {
            moveSlider(event.x(), false);
            return true;
        }
        if (barDrag >= 0) {
            moveBar(event.x());
            return true;
        }
        if (!dragging) {
            return super.mouseDragged(event, dragX, dragY);
        }
        int nextX = clampX(anchorX + (int) Math.round(dragX));
        int nextY = clampY(anchorY + (int) Math.round(dragY));
        shiftWidgets(nextX - anchorX, nextY - anchorY);
        anchorX = nextX;
        anchorY = nextY;
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (palette.mouseReleased()) {
            return true;
        }
        if (resize != Resize.NONE) {
            resize = Resize.NONE;
            ClientSettings.placePanel(anchorX, anchorY, panelWidth, panelHeight);
            return true;
        }
        if (slider >= 0) {
            moveSlider(event.x(), true);
            slider = -1;
            return true;
        }
        if (barDrag >= 0) {
            moveBar(event.x());
            barDrag = -1;
            applyVitals();
            return true;
        }
        if (dragging) {
            dragging = false;
            ClientSettings.placePanel(anchorX, anchorY, panelWidth, panelHeight);
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (effectPicker.isOpen()) {
            effectPicker.mouseScrolled(mouseX, mouseY, scrollY);
            return true;
        }
        if (palette.isOpen()) {
            return true;
        }
        if (page == Page.SETTINGS && fontOpen && overFontList(mouseX, mouseY)) {
            int visible = Math.min(8, ExfaText.choices().size());
            fontScroll = Math.max(0, Math.min(fontScroll - (int) Math.signum(scrollY), Math.max(0, ExfaText.choices().size() - visible)));
            return true;
        }
        if (!insidePanel(mouseX, mouseY)) {
            return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        }
        if (overList(mouseX, mouseY)) {
            listScroll = Math.max(0, Math.min(maxListScroll(), listScroll - (int) Math.signum(scrollY)));
            return true;
        }
        if ((page == Page.PLAYER || page == Page.PUNISH) && overPlayerPage(mouseX, mouseY)) {
            playerScroll = Math.max(0, Math.min(maxPlayerScroll(), playerScroll - (int) Math.signum(scrollY) * Math.max(rowH(), 16)));
            return true;
        }
        if (page == Page.SETTINGS) {
            settingsScroll = Math.max(0, Math.min(maxSettingsScroll(), settingsScroll - (int) Math.signum(scrollY) * Math.max(12, rowH())));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void ensureAnchor() {
        if (anchorX >= 0) {
            return;
        }
        int savedX = ClientSettings.panelX();
        int savedY = ClientSettings.panelY();
        anchorX = savedX >= 0 ? savedX : Math.max(4, (this.width - visualW()) / 2);
        anchorY = savedY >= 0 ? savedY : 12;
        clampAnchor();
    }

    private boolean insidePanel(double x, double y) {
        return x >= anchorX && x <= anchorX + visualW() && y >= anchorY && y <= anchorY + visualH();
    }

    private boolean onHandle(double x, double y) {
        return x >= ox(8) && x < ox(panelWidth - 28) && y >= oy(8) && y <= oy(26);
    }

    private boolean onClose(double x, double y) {
        return x >= ox(panelWidth - 22) && x <= ox(panelWidth - 4) && y >= oy(2) && y <= oy(20);
    }

    private int clampX(int x) {
        return Math.max(-visualW() + 48, Math.min(x, this.width - 48));
    }

    private int clampY(int y) {
        return Math.max(0, Math.min(y, this.height - 48));
    }

    private void clampAnchor() {
        anchorX = clampX(anchorX);
        anchorY = clampY(anchorY);
    }

    private void shiftWidgets(int dx, int dy) {
        if (dx == 0 && dy == 0) {
            return;
        }
        for (var child : children()) {
            if (child instanceof net.minecraft.client.gui.components.AbstractWidget widget) {
                widget.setX(widget.getX() + dx);
                widget.setY(widget.getY() + dy);
            }
        }
    }

    private void followKeys() {
        if (minecraft == null || getFocused() instanceof EditBox) {
            return;
        }
        long window = minecraft.getWindow().handle();
        follow(minecraft.options.keyUp, window);
        follow(minecraft.options.keyDown, window);
        follow(minecraft.options.keyLeft, window);
        follow(minecraft.options.keyRight, window);
        follow(minecraft.options.keyJump, window);
        follow(minecraft.options.keyShift, window);
        follow(minecraft.options.keySprint, window);
    }

    private static void follow(net.minecraft.client.KeyMapping mapping, long window) {
        try {
            var field = net.minecraft.client.KeyMapping.class.getDeclaredField("key");
            field.setAccessible(true);
            var key = (com.mojang.blaze3d.platform.InputConstants.Key) field.get(mapping);
            boolean down = key.getType() == com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM
                    ? org.lwjgl.glfw.GLFW.glfwGetKey(window, key.getValue()) == org.lwjgl.glfw.GLFW.GLFW_PRESS
                    : org.lwjgl.glfw.GLFW.glfwGetMouseButton(window, key.getValue()) == org.lwjgl.glfw.GLFW.GLFW_PRESS;
            mapping.setDown(down);
        } catch (ReflectiveOperationException exception) {
            mapping.setDown(false);
        }
    }

    private void refreshPlayers() {
        if (minecraft == null || minecraft.getConnection() == null) {
            return;
        }
        List<String> names = new ArrayList<>();
        for (PlayerInfo info : minecraft.getConnection().getOnlinePlayers()) {
            String name = info.getProfile().name();
            if (name != null && !name.isBlank()) {
                names.add(name);
            }
        }
        ListedPlayers.mergeOnline(names);
    }

    private String fitStatus(String text, int maxWidth) {
        if (ExfaText.width(text) <= maxWidth) {
            return text;
        }
        String ellipsis = "...";
        int end = text.length();
        while (end > 0 && ExfaText.width(text.substring(0, end) + ellipsis) > maxWidth) {
            end--;
        }
        return text.substring(0, end) + ellipsis;
    }

    private String statusLabel() {
        if (!ListedPlayers.loaded() || selectedName.isBlank()) {
            return "";
        }
        Boolean online = ListedPlayers.online(selectedName);
        if (online == null) {
            return "не в списке";
        }
        return online ? "онлайн" : "оффлайн";
    }

    private void nudgeWarp(int delta) {
        move(ListedWarps.get(), warpName, delta, value -> {
            warpName = value;
            if (warp != null) {
                warp.setValue(value);
            }
        });
    }

    private void move(List<String> list, String current, int delta, java.util.function.Consumer<String> apply) {
        if (list.isEmpty()) {
            return;
        }
        int index = -1;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).equalsIgnoreCase(current)) {
                index = i;
                break;
            }
        }
        if (index < 0) {
            index = delta > 0 ? 0 : list.size() - 1;
        } else {
            index = Math.floorMod(index + delta, list.size());
        }
        apply.accept(list.get(index));
    }

    private void changeWalk(int delta) {
        walkSpeed = Math.max(1, Math.min(10, walkSpeed + delta));
        rebuildWidgets();
    }

    private void changeFly(int delta) {
        flySpeed = Math.max(1, Math.min(10, flySpeed + delta));
        rebuildWidgets();
    }

    private void changeBanAmount(int delta) {
        banAmount = Math.max(1, Math.min(99, banAmount + delta));
        rebuildWidgets();
    }

    private void changeBanUnit(int delta) {
        banUnit = Math.floorMod(banUnit + delta, BAN_UNITS.size());
        rebuildWidgets();
    }

    private void changeServer(int delta) {
        serverIndex = Math.floorMod(serverIndex + delta, SERVERS.size());
        rebuildWidgets();
    }

    private void addPageTabs() {
        int gap = gap(4);
        int width = Math.max(ClientSettings.fontSize(), (contentWidth() - gap * 4) / 5);
        int x = contentLeft();
        int y = tabY();
        addRenderableWidget(pageTab(x, y, width, Page.PLAYER, "Игрок"));
        x += width + gap;
        addRenderableWidget(pageTab(x, y, width, Page.PUNISH, "Наказания"));
        x += width + gap;
        addRenderableWidget(pageTab(x, y, width, Page.WORLD, "Мир"));
        x += width + gap;
        addRenderableWidget(pageTab(x, y, width, Page.MASS, "Массово"));
        x += width + gap;
        addRenderableWidget(pageTab(x, y, Math.max(ClientSettings.fontSize(), contentLeft() + contentWidth() - x), Page.SETTINGS, "Настройки"));
    }

    private SoftButton pageTab(int x, int y, int width, Page next, String label) {
        return button(x, y, width, label, () -> {
            page = next;
            if (next != Page.SETTINGS) {
                fontOpen = false;
            }
            actionScroll = 0;
            playerScroll = 0;
            rebuildWidgets();
        }).selected(page == next);
    }

    private int contentWidth() {
        return Math.max(ClientSettings.fontSize(), panelWidth - contentLeft() - pad());
    }

    private void drawStats(GuiGraphics graphics) {
        int x = ox(railInnerX());
        int y = oy(statsY());
        int space = su(gap(4));
        int width = Math.max(1, (su(railInnerW()) - space) / 2);
        int height = su(statsH());
        drawStat(graphics, x, y, width, height, "Игроки", onlineCount() + "/" + ListedPlayers.get().size());
        drawStat(graphics, x + width + space, y, width, height, "EXFA", ExfaClient.VERSION);
    }

    private void drawStat(GuiGraphics graphics, int x, int y, int width, int height, String label, String value) {
        Paint.surface(graphics, x, y, width, height, 8, false, 1.0F);
        ExfaText.draw(graphics, label, x + 6, y + 4, 0xFF8E98A8);
        ExfaText.draw(graphics, value, x + 6, y + 4 + ExfaText.lineHeight(), 0xFFF4F7FB);
    }

    private void drawFilters(GuiGraphics graphics) {
        int x = ox(railInnerX());
        int y = oy(filterY());
        int space = su(gap(4));
        int width = Math.max(1, (su(railInnerW()) - space) / 2);
        int height = su(rowH());
        drawChip(graphics, x, y, width, height, "Онлайн (" + onlineCount() + ")", onlineOnly);
        drawChip(graphics, x + width + space, y, width, height, "Все (" + ListedPlayers.get().size() + ")", !onlineOnly);
    }

    private void drawChip(GuiGraphics graphics, int x, int y, int width, int height, String label, boolean selected) {
        Paint.surface(graphics, x, y, width, height, 8, selected, 1.0F);
        ExfaText.draw(graphics, label, x + (width - ExfaText.width(label)) / 2, y + (height - ExfaText.lineHeight()) / 2, 0xFFF4F7FB);
    }

    private void drawList(GuiGraphics graphics) {
        List<ListedPlayers.Person> people = visiblePeople();
        int visible = listVisible();
        listScroll = Math.max(0, Math.min(listScroll, Math.max(0, people.size() - visible)));
        int x = ox(railInnerX());
        int width = su(railInnerW());
        int top = oy(listTop());
        int bottom = oy(panelHeight - pad());
        graphics.enableScissor(x, top, x + width, bottom);
        int row = Math.max(1, su(listRow()));
        for (int i = 0; i < visible; i++) {
            int index = listScroll + i;
            if (index >= people.size()) {
                break;
            }
            ListedPlayers.Person person = people.get(index);
            int y = top + i * row;
            boolean current = person.name().equalsIgnoreCase(selectedName);
            boolean marked = page == Page.MASS && selected.contains(person.name());
            Paint.surface(graphics, x, y + 1, width, Math.max(1, row - 2), 8, current || marked, 1.0F);
            int face = Math.min(Math.max(8, row - 8), 20);
            drawHead(graphics, person.name(), x + 4, y + (row - face) / 2, face);
            String badge = person.online() ? "онлайн" : "оффлайн";
            int badgeWidth = ExfaText.width(badge) + 12;
            int textX = x + face + 10;
            int textRight = x + width - badgeWidth - 10;
            graphics.enableScissor(textX, y, Math.max(textX + 1, textRight), y + row);
            ExfaText.draw(graphics, person.name(), textX, y + 3, person.online() ? 0xFFF4F7FB : 0xFF8E98A8);
            String id = shortId(person.name());
            if (!id.isEmpty()) {
                ExfaText.draw(graphics, id, textX, y + 3 + ExfaText.lineHeight(), 0xFF8E98A8);
            }
            graphics.disableScissor();
            drawBadge(graphics, badge, x + width - 4 - badgeWidth, y + (row - badgeH()) / 2);
        }
        graphics.disableScissor();
    }

    private void drawProfile(GuiGraphics graphics) {
        int x = ox(contentLeft());
        int y = oy(bodyTop());
        int width = su(contentWidth());
        int height = su(profileH());
        Paint.surface(graphics, x, y, width, height, 10, false, 1.0F);
        int face = Math.min(height - 12, 32);
        drawHead(graphics, selectedName, x + 8, y + (height - face) / 2, face);
        int textX = x + face + 16;
        String title = selectedName.isBlank() ? "Нет игрока" : selectedName;
        ExfaText.draw(graphics, title, textX, y + 8, 0xFFF4F7FB);
        String id = playerId(selectedName);
        String second = id.isEmpty() ? statusLabel() : id;
        if (!second.isBlank()) {
            int lineY = y + 8 + ExfaText.lineHeight() + 2;
            String shown = fitStatus(second, Math.max(8, width - (textX - x) - 84));
            ExfaText.draw(graphics, shown, textX, lineY, 0xFF8E98A8);
            if (!id.isEmpty()) {
                ExfaText.draw(graphics, "копия", textX + ExfaText.width(shown) + 8, lineY, 0xFFD5DBE6);
            }
        }
        String badge = statusLabel();
        if (!badge.isBlank()) {
            int badgeWidth = ExfaText.width(badge) + 12;
            drawBadge(graphics, badge, x + width - 10 - badgeWidth, y + (height - badgeH()) / 2);
        }
    }

    private void drawCommandGrid(GuiGraphics graphics, int designY, List<Command> commands, int columns) {
        int step = rowH() + rowGap();
        int width = Math.max(ClientSettings.fontSize(), (contentWidth() - gap(6) * (columns - 1)) / columns);
        int rows = (commands.size() + columns - 1) / columns;
        for (int index = 0; index < commands.size(); index++) {
            int column = index % columns;
            int row = index / columns;
            int x = ox(contentLeft() + column * (width + gap(6)));
            int y = py(designY + row * step);
            Paint.surface(graphics, x, y, su(width), su(rowH()), 8, false, 1.0F);
            String label = commands.get(index).label();
            graphics.enableScissor(x + 3, y, x + su(width) - 3, y + su(rowH()));
            ExfaText.draw(graphics, label, x + (su(width) - ExfaText.width(label)) / 2, y + (su(rowH()) - ExfaText.lineHeight()) / 2, 0xFFF4F7FB);
            graphics.disableScissor();
        }
        if (rows < 0) {
            return;
        }
    }

    private void drawBadge(GuiGraphics graphics, String text, int x, int y) {
        int width = ExfaText.width(text) + 12;
        int height = badgeH();
        Paint.surface(graphics, x, y, width, height, Math.max(4, height / 2), false, 1.0F);
        ExfaText.draw(graphics, text, x + 6, y + (height - ExfaText.lineHeight()) / 2, 0xFFF4F7FB);
    }

    private void drawHead(GuiGraphics graphics, String name, int x, int y, int size) {
        PlayerInfo info = findInfo(name);
        PlayerSkin skin = info == null ? null : info.getSkin();
        if (skin != null && size > 0) {
            PlayerFaceRenderer.draw(graphics, skin, x, y, size);
            return;
        }
        Paint.rounded(
                graphics,
                x,
                y,
                Math.max(1, size),
                Math.max(1, size),
                4,
                Paint.shade(Paint.darken(ClientSettings.panelColor(), 6), 1.0F),
                Paint.shade(Paint.darken(ClientSettings.panelColor(), 16), 1.0F)
        );
    }

    private int badgeH() {
        return ExfaText.lineHeight() + 4;
    }

    private int onlineCount() {
        int count = 0;
        for (ListedPlayers.Person person : ListedPlayers.get()) {
            if (person.online()) {
                count++;
            }
        }
        return count;
    }

    private List<ListedPlayers.Person> visiblePeople() {
        String query = searchText.trim().toLowerCase(Locale.ROOT);
        List<ListedPlayers.Person> people = new ArrayList<>();
        for (ListedPlayers.Person person : ListedPlayers.get()) {
            if (onlineOnly && !person.online()) {
                continue;
            }
            if (!query.isEmpty() && !person.name().toLowerCase(Locale.ROOT).contains(query)) {
                continue;
            }
            people.add(person);
        }
        return people;
    }

    private PlayerInfo findInfo(String name) {
        if (name == null || name.isBlank() || minecraft == null || minecraft.getConnection() == null) {
            return null;
        }
        for (PlayerInfo info : minecraft.getConnection().getOnlinePlayers()) {
            String profileName = info.getProfile().name();
            if (profileName != null && profileName.equalsIgnoreCase(name)) {
                return info;
            }
        }
        return null;
    }

    private String playerId(String name) {
        PlayerInfo info = findInfo(name);
        if (info == null || info.getProfile().id() == null) {
            return "";
        }
        return info.getProfile().id().toString();
    }

    private String shortId(String name) {
        String id = playerId(name);
        if (id.length() <= 8) {
            return id;
        }
        return id.substring(0, 8);
    }

    private int listVisible() {
        int space = panelHeight - pad() - listTop();
        return Math.max(1, space / Math.max(1, listRow()));
    }

    private int maxListScroll() {
        return Math.max(0, visiblePeople().size() - listVisible());
    }

    private int columnWidth() {
        return Math.max(ClientSettings.fontSize(), (contentWidth() - gap(6) * 2) / 3);
    }

    private int columnX(int column) {
        return contentLeft() + column * (columnWidth() + gap(6));
    }

    private List<Command> actionCommands() {
        return List.of(
                new Command("К нему", () -> run("tp " + name())),
                new Command("К себе", () -> run("tphere " + name())),
                new Command("Вылечить", () -> run("heal " + name())),
                new Command("Накормить", () -> run("feed " + name())),
                new Command("Бог", () -> run("god " + name())),
                new Command("Полёт", () -> run("fly " + name())),
                new Command("Скрыть", () -> run("vanish " + name())),
                new Command("Назад", () -> run("back"))
        );
    }

    private List<Command> punishCommands() {
        return List.of(
                new Command("Мут", () -> run(mute())),
                new Command("Снять мут", () -> run("unmute " + name())),
                new Command("Варн", () -> run("warn " + name() + " " + extra())),
                new Command("История", () -> run("warns " + name())),
                new Command("Временный бан", () -> run(tempban())),
                new Command("Снять бан", () -> run("unban " + name())),
                new Command("Бан", () -> run(permanentBan())),
                new Command("Стан", () -> run("stun " + name())),
                new Command("Кик", () -> run(kick())),
                new Command("Слежка", () -> run("spectate " + name())),
                new Command("Чат", () -> run("spy"))
        );
    }

    private boolean clickFilter(double mouseX, double mouseY) {
        int y = oy(filterY());
        if (mouseY < y || mouseY > y + su(rowH())) {
            return false;
        }
        int x = ox(railInnerX());
        int width = su(railInnerW());
        int space = su(gap(4));
        int half = (width - space) / 2;
        if (mouseX >= x && mouseX <= x + half) {
            onlineOnly = true;
            listScroll = 0;
            return true;
        }
        if (mouseX >= x + half + space && mouseX <= x + width) {
            onlineOnly = false;
            listScroll = 0;
            return true;
        }
        return false;
    }

    private boolean clickCopy(double mouseX, double mouseY) {
        String id = playerId(selectedName);
        if (id.isEmpty() || minecraft == null) {
            return false;
        }
        int x = ox(contentLeft());
        int y = oy(bodyTop());
        int face = Math.min(su(profileH()) - 12, 32);
        int textX = x + face + 16;
        int lineY = y + 8 + ExfaText.lineHeight() + 2;
        String shown = fitStatus(id, Math.max(8, su(contentWidth()) - (textX - x) - 84));
        int copyX = textX + ExfaText.width(shown) + 8;
        int copyW = ExfaText.width("копия");
        if (mouseX < copyX || mouseX > copyX + copyW || mouseY < lineY || mouseY > lineY + ExfaText.lineHeight()) {
            return false;
        }
        minecraft.keyboardHandler.setClipboard(id);
        return true;
    }

    private boolean clickList(double mouseX, double mouseY) {
        if (!overList(mouseX, mouseY)) {
            return false;
        }
        List<ListedPlayers.Person> people = visiblePeople();
        int top = oy(listTop());
        int row = Math.max(1, su(listRow()));
        int index = listScroll + (int) ((mouseY - top) / row);
        if (index < 0 || index >= people.size()) {
            return true;
        }
        ListedPlayers.Person person = people.get(index);
        if (page == Page.MASS && person.online() && !selected.remove(person.name())) {
            selected.add(person.name());
        }
        selectedName = person.name();
        playerScroll = 0;
        Inspection.request(selectedName, enderView);
        return true;
    }

    private boolean clickColumn(double mouseX, double mouseY) {
        if (!inPlayerView(mouseY)) {
            return false;
        }
        if (page == Page.PLAYER) {
            return clickGrid(mouseX, mouseY, actionButtonsTop(), actionCommands(), 2, true);
        }
        if (page == Page.PUNISH) {
            return clickGrid(mouseX, mouseY, punishButtonsTop(), punishCommands(), 2, false);
        }
        return false;
    }

    private boolean overList(double mouseX, double mouseY) {
        int x = ox(railInnerX());
        int top = oy(listTop());
        return mouseX >= x && mouseX <= x + su(railInnerW()) && mouseY >= top && mouseY <= oy(panelHeight - pad());
    }

    private boolean overColumns(double mouseX, double mouseY) {
        return overPlayerPage(mouseX, mouseY);
    }

    private boolean overPlayerPage(double mouseX, double mouseY) {
        int x = ox(contentLeft());
        return mouseX >= x && mouseX <= x + su(contentWidth()) && inPlayerView(mouseY);
    }

    private boolean inPlayerView(double mouseY) {
        return mouseY >= oy(contentTop()) && mouseY <= oy(panelHeight - pad());
    }

    private boolean scrollingPage() {
        return page == Page.PLAYER || page == Page.PUNISH;
    }

    private int py(int design) {
        return oy(design - (scrollingPage() ? playerScroll : 0));
    }

    private int designY(double mouseY) {
        return (int) Math.round(mouseY - anchorY) + (scrollingPage() ? playerScroll : 0);
    }

    private void remember(net.minecraft.client.gui.components.AbstractWidget widget, int x, int y, int width, int height) {
        scrollPieces.add(new ScrollPiece(widget, x, y, width, height));
    }

    private EditBox vitalBox(int x, int y, int width, String hint) {
        EditBox box = new EditBox(this.font, ox(x), oy(y), Math.max(1, su(width)), su(rowH()), Component.literal(hint));
        box.setHint(Component.literal(hint));
        addRenderableWidget(box);
        remember(box, x, y, width, rowH());
        return box;
    }

    private void syncPlayerWidgets() {
        playerScroll = Math.max(0, Math.min(playerScroll, maxPlayerScroll()));
        int viewTop = contentTop();
        int viewBottom = panelHeight - pad();
        for (ScrollPiece piece : scrollPieces) {
            int y = piece.y() - playerScroll;
            boolean visible = y >= viewTop && y + piece.height() <= viewBottom;
            piece.widget().setX(ox(piece.x()));
            piece.widget().setY(visible ? oy(y) : -1000);
            piece.widget().setWidth(Math.max(1, su(piece.width())));
            piece.widget().setHeight(Math.max(1, su(piece.height())));
        }
    }

    private void pullVitals() {
        if (!Inspection.name().equalsIgnoreCase(name()) || Inspection.revision() == shownRevision) {
            return;
        }
        shownRevision = Inspection.revision();
        if (barDrag < 0) {
            dragHearts = null;
            dragFood = null;
            dragArmor = null;
        }
        if (heartsMax != null && !heartsMax.isFocused()) {
            heartsMax.setValue(Inspection.numberText(Inspection.maxHearts()));
        }
    }

    private boolean statFocused() {
        return focused(heartsMax);
    }

    private static boolean focused(EditBox box) {
        return box != null && box.isFocused();
    }

    private boolean overStatBox(double mouseX, double mouseY) {
        return overBox(heartsMax, mouseX, mouseY);
    }

    private static boolean overBox(EditBox box, double mouseX, double mouseY) {
        return box != null && mouseX >= box.getX() && mouseX <= box.getX() + box.getWidth()
                && mouseY >= box.getY() && mouseY <= box.getY() + box.getHeight();
    }

    private void applyVitals() {
        if (minecraft == null || name().isBlank()) {
            return;
        }
        double hearts = dragHearts != null ? dragHearts : Inspection.hearts();
        double max = parseDouble(heartsMax == null ? "" : heartsMax.getValue(), Inspection.maxHearts());
        int food = dragFood != null ? dragFood : Inspection.food();
        int armor = dragArmor != null ? dragArmor : Inspection.armor();
        ExfaClient.command(minecraft, "vital health " + name() + " " + Inspection.numberText(hearts) + " " + Inspection.numberText(max));
        ExfaClient.command(minecraft, "vital food " + name() + " " + Math.max(0, Math.min(20, food)));
        ExfaClient.command(minecraft, "vital armor " + name() + " " + Math.max(0, armor));
        refreshInspect = 8;
    }

    private static double parseDouble(String text, double fallback) {
        try {
            return Double.parseDouble(text.trim().replace(',', '.'));
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }

    private void showItems(boolean ender) {
        enderView = ender;
        Inspection.request(name(), enderView);
    }

    private void giveEffect() {
        if (minecraft == null || name().isBlank()) {
            return;
        }
        String id = effectPicker.selectedId();
        if (effectPicker.infinite()) {
            ExfaClient.command(minecraft, "vital effect infinite " + name() + " " + id + " " + effectPicker.levelValue());
        } else {
            ExfaClient.command(minecraft, "vital effect give " + name() + " " + id + " " + effectPicker.secondsValue() + " " + effectPicker.levelValue());
        }
        refreshInspect = 8;
    }

    private void closeEffects() {
        if (effectPicker.seconds() != null) {
            removeWidget(effectPicker.seconds());
        }
        if (effectPicker.level() != null) {
            removeWidget(effectPicker.level());
        }
        effectPicker.close();
    }

    private void openEffects() {
        effectPicker.open(this.font);
        effectPicker.place(this.width, this.height);
        if (effectPicker.seconds() != null && !this.children().contains(effectPicker.seconds())) {
            addRenderableWidget(effectPicker.seconds());
        }
        if (effectPicker.level() != null && !this.children().contains(effectPicker.level())) {
            addRenderableWidget(effectPicker.level());
        }
    }

    private int vitalsY() {
        return contentTop();
    }

    private int inventoryTop() {
        return vitalsY() + 3 * (rowH() + rowGap()) + gap(8);
    }

    private int slotSize() {
        return 18;
    }

    private int inventoryBlock() {
        int slot = slotSize() + 2;
        return rowH() + gap(4) + (enderView ? 3 : 5) * slot;
    }

    private int effectsTop() {
        return inventoryTop() + inventoryBlock() + gap(10);
    }

    private int maxPlayerScroll() {
        int bottom = page == Page.PUNISH ? punishBottom() : playerBottom();
        return Math.max(0, bottom - (panelHeight - pad()));
    }

    private int playerBottom() {
        int step = rowH() + rowGap();
        int actionRows = (actionCommands().size() + 1) / 2;
        return actionButtonsTop() + actionRows * step + gap(12);
    }

    private int punishBottom() {
        int step = rowH() + rowGap();
        int rows = (punishCommands().size() + 1) / 2;
        return punishButtonsTop() + rows * step + gap(12);
    }

    private int actionButtonsTop() {
        int step = rowH() + rowGap();
        return actionsTop() + ExfaText.lineHeight() + gap(4) + 2 * step;
    }

    private int actionsTop() {
        int rows = Math.max(1, Inspection.name().equalsIgnoreCase(name()) ? Inspection.effects().size() : 1);
        return effectsTop() + rowH() + gap(4) + rows * (rowH() + 2) + gap(14);
    }

    private int punishButtonsTop() {
        return contentTop() + 2 * (rowH() + rowGap()) + gap(8);
    }

    private void drawPlayerBody(GuiGraphics graphics) {
        int viewTop = oy(contentTop());
        int viewBottom = oy(panelHeight - pad());
        graphics.enableScissor(ox(contentLeft()), viewTop, ox(contentLeft() + contentWidth()), viewBottom);
        drawBars(graphics);
        drawInventory(graphics);
        drawEffects(graphics);
        drawActions(graphics);
        graphics.disableScissor();
    }

    private void drawPunishBody(GuiGraphics graphics) {
        int viewTop = oy(contentTop());
        int viewBottom = oy(panelHeight - pad());
        graphics.enableScissor(ox(contentLeft()), viewTop, ox(contentLeft() + contentWidth()), viewBottom);
        ExfaText.draw(graphics, "Наказания", ox(contentLeft()), py(punishButtonsTop() - ExfaText.lineHeight() - 4), 0xFFB7C0CE);
        drawCommandGrid(graphics, punishButtonsTop(), punishCommands(), 2);
        graphics.disableScissor();
    }

    private void drawBars(GuiGraphics graphics) {
        double max = Math.max(1.0D, shownMax());
        drawBar(graphics, 0, "Сердца", shownHearts() / max, Inspection.numberText(shownHearts()));
        drawBar(graphics, 1, "Голод", shownFood() / 20.0D, Integer.toString(shownFood()));
        drawBar(graphics, 2, "Броня", shownArmor() / 20.0D, Integer.toString(shownArmor()));
        int noteX = ox(contentLeft() + 150);
        if (!Inspection.error().isBlank() && Inspection.name().equalsIgnoreCase(name())) {
            ExfaText.draw(graphics, Inspection.error(), noteX, py(vitalsY() + rowH() + rowGap()) + 2, 0xFFFF8AD4);
        } else if (!Inspection.name().equalsIgnoreCase(name())) {
            ExfaText.draw(graphics, "Загрузка...", noteX, py(vitalsY() + rowH() + rowGap()) + 2, 0xFF8E98A8);
        }
    }

    private void drawBar(GuiGraphics graphics, int index, String label, double amount, String value) {
        int y = py(barRow(index));
        int x = ox(contentLeft());
        ExfaText.draw(graphics, label, x, y + 2, 0xFFB7C0CE);
        int barX = ox(barX());
        int barY = y + Math.max(2, (su(rowH()) - 6) / 2);
        float cover = ((ClientSettings.panelColor() >>> 24) & 0xFF) / 255.0F;
        Paint.slider(graphics, barX, barY, su(barW(index)), (float) Math.max(0.0D, Math.min(1.0D, amount)), cover);
        ExfaText.draw(graphics, value, barX + su(barW(index)) + 6, y + 2, 0xFFF4F7FB);
    }

    private void drawActions(GuiGraphics graphics) {
        int x = ox(contentLeft());
        ExfaText.draw(graphics, "Действия", x, py(actionsTop()), 0xFFB7C0CE);
        int step = rowH() + rowGap();
        int speedY = actionsTop() + ExfaText.lineHeight() + gap(4);
        drawSpeedRow(graphics, speedY, "Ходьба " + walkSpeed);
        drawSpeedRow(graphics, speedY + step, "Полёт " + flySpeed);
        drawCommandGrid(graphics, actionButtonsTop(), actionCommands(), 2);
    }

    private void drawSpeedRow(GuiGraphics graphics, int designY, String label) {
        int y = py(designY);
        int x = ox(contentLeft());
        int h = su(rowH());
        Paint.surface(graphics, x, y, 28, h, 8, false, 1.0F);
        Paint.surface(graphics, x + 34, y, 28, h, 8, false, 1.0F);
        ExfaText.draw(graphics, "<", x + 10, y + (h - ExfaText.lineHeight()) / 2, 0xFFF4F7FB);
        ExfaText.draw(graphics, ">", x + 44, y + (h - ExfaText.lineHeight()) / 2, 0xFFF4F7FB);
        ExfaText.draw(graphics, label, x + 72, y + (h - ExfaText.lineHeight()) / 2, 0xFFF4F7FB);
    }

    private void drawInventory(GuiGraphics graphics) {
        int y = py(inventoryTop());
        int invX = ox(contentLeft());
        int enderX = invX + 120;
        drawChip(graphics, invX, y, 110, su(rowH()), "Инвентарь", !enderView);
        drawChip(graphics, enderX, y, 110, su(rowH()), "Эндер", enderView);
        int top = y + su(rowH()) + su(gap(4));
        int slot = slotSize();
        if (enderView) {
            for (int row = 0; row < 3; row++) {
                for (int column = 0; column < 9; column++) {
                    drawSlot(graphics, invX + column * (slot + 2), top + row * (slot + 2), row * 9 + column);
                }
            }
            return;
        }
        int[] armor = {39, 38, 37, 36, 40};
        for (int i = 0; i < armor.length; i++) {
            drawSlot(graphics, invX, top + i * (slot + 2), armor[i]);
        }
        int grid = invX + slot + 10;
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                drawSlot(graphics, grid + column * (slot + 2), top + row * (slot + 2), 9 + row * 9 + column);
            }
        }
        int hotbar = top + 3 * (slot + 2) + 6;
        for (int column = 0; column < 9; column++) {
            drawSlot(graphics, grid + column * (slot + 2), hotbar, column);
        }
    }

    private void drawSlot(GuiGraphics graphics, int x, int y, int slot) {
        int size = slotSize();
        Paint.rounded(graphics, x, y, size, size, 4, Paint.shade(Paint.darken(ClientSettings.panelColor(), 18), 1.0F), Paint.shade(Paint.darken(ClientSettings.panelColor(), 28), 1.0F));
        if (!Inspection.name().equalsIgnoreCase(name())) {
            return;
        }
        Inspection.Stack stack = Inspection.item(slot);
        if (stack != null) {
            ItemIcons.draw(graphics, this.font, stack.id(), stack.count(), x + 1, y + 1);
        }
    }

    private void drawEffects(GuiGraphics graphics) {
        int y = py(effectsTop());
        int x = ox(contentLeft());
        ExfaText.draw(graphics, "Эффекты", x, y + 4, 0xFFB7C0CE);
        drawChip(graphics, x + 90, y, 28, su(rowH()), "+", false);
        if (!Inspection.name().equalsIgnoreCase(name())) {
            return;
        }
        int rowY = y + su(rowH()) + 4;
        for (Inspection.Active effect : Inspection.effects()) {
            String time = effect.seconds() < 0 ? "∞" : effect.seconds() + "с";
            String line = EffectNames.title(effect.id()) + " " + effect.level() + "  " + time;
            ExfaText.draw(graphics, line, x, rowY + 2, 0xFFF4F7FB);
            ExfaText.draw(graphics, "снять", x + su(contentWidth()) - ExfaText.width("снять") - 8, rowY + 2, 0xFFFF8AD4);
            rowY += rowH() + 2;
        }
    }

    private boolean clickGrid(double mouseX, double mouseY, int origin, List<Command> commands, int columns, boolean speeds) {
        int design = designY(mouseY);
        int step = rowH() + rowGap();
        if (speeds) {
            int speedY = actionsTop() + ExfaText.lineHeight() + gap(4);
            if (design >= speedY && design < speedY + 2 * step) {
                int which = (design - speedY) / step;
                int local = (int) Math.round(mouseX) - ox(contentLeft());
                if (local >= 0 && local <= 28) {
                    if (which == 0) {
                        changeWalk(-1);
                    } else {
                        changeFly(-1);
                    }
                } else if (local >= 34 && local <= 62) {
                    if (which == 0) {
                        changeWalk(1);
                    } else {
                        changeFly(1);
                    }
                }
                return true;
            }
        }
        if (design < origin) {
            return false;
        }
        int width = Math.max(1, (contentWidth() - gap(6) * (columns - 1)) / columns);
        int localX = (int) Math.round(mouseX) - ox(contentLeft());
        int column = localX / (width + gap(6));
        int within = localX - column * (width + gap(6));
        int row = (design - origin) / step;
        int rows = (commands.size() + columns - 1) / columns;
        if (column < 0 || column >= columns || within < 0 || within > width || row < 0 || row >= rows) {
            return false;
        }
        int index = row * columns + column;
        if (index >= 0 && index < commands.size()) {
            commands.get(index).action().run();
        }
        return true;
    }

    private int barRow(int index) {
        return vitalsY() + index * (rowH() + rowGap());
    }

    private int barX() {
        return contentLeft() + 72;
    }

    private int barW(int index) {
        return Math.max(48, contentWidth() - 72 - (index == 0 ? 118 : 42));
    }

    private boolean beginBar(double mouseX, double mouseY) {
        if (!inPlayerView(mouseY)) {
            return false;
        }
        int design = designY(mouseY);
        for (int index = 0; index < 3; index++) {
            if (design < barRow(index) || design > barRow(index) + rowH()) {
                continue;
            }
            int x = ox(barX());
            int width = su(barW(index));
            if (mouseX >= x && mouseX <= x + width) {
                barDrag = index;
                moveBar(mouseX);
                return true;
            }
        }
        return false;
    }

    private void moveBar(double mouseX) {
        float amount = (float) ((mouseX - ox(barX())) / Math.max(1, su(barW(Math.max(0, barDrag)))));
        amount = Math.max(0.0F, Math.min(1.0F, amount));
        if (barDrag == 0) {
            dragHearts = amount * Math.max(1.0D, shownMax());
        } else if (barDrag == 1) {
            dragFood = Math.round(amount * 20.0F);
        } else if (barDrag == 2) {
            dragArmor = Math.round(amount * 20.0F);
        }
    }

    private double shownMax() {
        double fallback = Math.max(1.0D, Inspection.maxHearts());
        if (heartsMax == null || heartsMax.getValue().isBlank()) {
            return fallback;
        }
        return Math.max(1.0D, parseDouble(heartsMax.getValue(), fallback));
    }

    private double shownHearts() {
        return dragHearts != null ? dragHearts : Inspection.hearts();
    }

    private int shownFood() {
        return dragFood != null ? dragFood : Inspection.food();
    }

    private int shownArmor() {
        return dragArmor != null ? dragArmor : Inspection.armor();
    }

    private boolean clickPlayerBody(double mouseX, double mouseY) {
        if (page != Page.PLAYER || !inPlayerView(mouseY) || name().isBlank()) {
            return false;
        }
        int design = designY(mouseY);
        if (design >= inventoryTop() && design <= inventoryTop() + rowH()) {
            int localX = (int) mouseX - ox(contentLeft());
            if (localX >= 0 && localX <= 110) {
                showItems(false);
                return true;
            }
            if (localX >= 120 && localX <= 230) {
                showItems(true);
                return true;
            }
        }
        int slot = slotAt(mouseX, mouseY);
        if (slot >= 0) {
            boolean holding = minecraft != null && minecraft.player != null && !minecraft.player.getMainHandItem().isEmpty();
            String view = enderView ? "ender" : "inv";
            ExfaClient.command(minecraft, "vital slot " + (holding ? "put " : "take ") + name() + " " + view + " " + slot);
            refreshInspect = 8;
            return true;
        }
        if (design >= effectsTop() && design <= effectsTop() + rowH()) {
            int localX = (int) mouseX - ox(contentLeft());
            if (localX >= 90 && localX <= 118) {
                openEffects();
                return true;
            }
        }
        int rowTop = effectsTop() + rowH() + 4;
        int step = rowH() + 2;
        if (design >= rowTop && Inspection.name().equalsIgnoreCase(name())) {
            int index = (design - rowTop) / step;
            if (index >= 0 && index < Inspection.effects().size()) {
                int removeX = ox(contentLeft() + contentWidth()) - ExfaText.width("снять") - 8;
                if (mouseX >= removeX) {
                    ExfaClient.command(minecraft, "vital effect clear " + name() + " " + Inspection.effects().get(index).id());
                    refreshInspect = 8;
                    return true;
                }
            }
        }
        return false;
    }

    private int slotAt(double mouseX, double mouseY) {
        int top = py(inventoryTop() + rowH() + gap(4));
        int slot = slotSize();
        int left = ox(contentLeft());
        if (enderView) {
            return gridSlot(mouseX, mouseY, left, top, 9, 3, 0);
        }
        int[] armor = {39, 38, 37, 36, 40};
        for (int i = 0; i < armor.length; i++) {
            int x = left;
            int y = top + i * (slot + 2);
            if (inside(mouseX, mouseY, x, y, slot, slot)) {
                return armor[i];
            }
        }
        int grid = left + slot + 10;
        int main = gridSlot(mouseX, mouseY, grid, top, 9, 3, 9);
        if (main >= 0) {
            return main;
        }
        int hotbar = top + 3 * (slot + 2) + 6;
        return gridSlot(mouseX, mouseY, grid, hotbar, 9, 1, 0);
    }

    private int gridSlot(double mouseX, double mouseY, int originX, int originY, int columns, int rows, int first) {
        int slot = slotSize();
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                int x = originX + column * (slot + 2);
                int y = originY + row * (slot + 2);
                if (inside(mouseX, mouseY, x, y, slot, slot)) {
                    return first + row * columns + column;
                }
            }
        }
        return -1;
    }

    private static boolean inside(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
    }

    private int row(int x, int y, String leftLabel, Runnable left, String rightLabel, Runnable right) {
        int space = gap(8);
        int rightEdge = x + contentWidth();
        int first = Math.max(ClientSettings.fontSize(), (contentWidth() - space) / 2);
        int secondX = x + first + space;
        int second = Math.max(ClientSettings.fontSize(), rightEdge - secondX);
        addRenderableWidget(button(x, y, first, leftLabel, left));
        addRenderableWidget(button(secondX, y, second, rightLabel, right));
        return y + rowH() + rowGap();
    }

    private SoftButton button(int x, int y, int width, String label, Runnable action) {
        SoftButton widget = SoftButton.create(ox(x), oy(y), Math.max(1, su(width)), Math.max(1, su(rowH())), label, action);
        if (trackScroll) {
            remember(widget, x, y, width, rowH());
        }
        return widget;
    }

    private void run(String command) {
        if (minecraft == null) {
            return;
        }
        String trimmed = command.trim();
        int space = trimmed.indexOf(' ');
        String head = space < 0 ? trimmed : trimmed.substring(0, space);
        if (head.equals("invsee") || head.equals("endersee") || head.equals("spectate")) {
            minecraft.setScreen(null);
        }
        ExfaClient.command(minecraft, trimmed);
    }

    private void runWarp(String prefix) {
        String value = warpName.trim();
        if (value.isBlank()) {
            return;
        }
        run(prefix + value);
    }

    private String name() {
        return selectedName.trim();
    }

    private String extra() {
        return extraText.trim();
    }

    private String mute() {
        String value = extra();
        if (value.isBlank()) {
            return "mute " + name();
        }
        return "mute " + name() + " " + value;
    }

    private String tempban() {
        String command = "tempban " + name() + " " + banAmount + BAN_SUFFIX.get(banUnit);
        if (!extra().isBlank()) {
            command += " " + extra();
        }
        return command;
    }

    private String kick() {
        String reason = extra().isBlank() ? "кик" : extra();
        return "kick " + name() + " " + reason;
    }

    private void giveSelected() {
        String item = massItem.trim();
        if (item.isBlank() || selected.isEmpty() || minecraft == null) {
            return;
        }
        List<String> commands = new ArrayList<>();
        StringBuilder names = new StringBuilder();
        for (String name : selected) {
            if (names.length() > 0 && names.length() + name.length() + item.length() + 8 > 180) {
                commands.add("give " + names + item);
                names.setLength(0);
            }
            if (names.length() > 0) {
                names.append(' ');
            }
            names.append(name).append(' ');
        }
        if (names.length() > 0) {
            commands.add("give " + names + item);
        }
        for (String command : commands) {
            ExfaClient.command(minecraft, command);
        }
    }

    private void bringSelected() {
        if (selected.isEmpty() || minecraft == null) {
            return;
        }
        List<String> commands = new ArrayList<>();
        StringBuilder names = new StringBuilder();
        for (String playerName : selected) {
            if (names.length() > 0 && names.length() + playerName.length() + 10 > 180) {
                commands.add("tphere " + names.toString().trim());
                names.setLength(0);
            }
            if (names.length() > 0) {
                names.append(' ');
            }
            names.append(playerName);
        }
        if (names.length() > 0) {
            commands.add("tphere " + names);
        }
        for (String command : commands) {
            ExfaClient.command(minecraft, command);
        }
    }

    private void drawMass(GuiGraphics graphics) {
        ExfaText.draw(graphics, "Выбрано: " + selected.size(), ox(contentLeft()), oy(contentTop()), 0xFFB7C0CE);
    }

    private String permanentBan() {
        String reason = extra().isBlank() ? "блокировка" : extra();
        return "ban " + name() + " " + reason;
    }

    private int rowH() {
        int floor = Math.max(18, ClientSettings.fontSize() + 6);
        int sized = Math.round(floor * panelHeight / 480.0F);
        return Math.max(ClientSettings.fontSize(), Math.min(floor + 4, sized));
    }

    private int rowGap() {
        return Math.max(3, Math.min(6, Math.round(4.0F * panelHeight / 480.0F)));
    }

    private int pad() {
        return gap(10);
    }

    private int bodyTop() {
        return Math.max(28, rowH() + 6);
    }

    private int railX() {
        return pad();
    }

    private int railW() {
        return sidebar();
    }

    private int railInnerX() {
        return railX() + gap(8);
    }

    private int railInnerW() {
        return Math.max(ClientSettings.fontSize(), railW() - gap(16));
    }

    private int statsH() {
        return Math.max(rowH() + ExfaText.lineHeight(), ExfaText.lineHeight() * 2 + 12);
    }

    private int statsY() {
        return bodyTop() + gap(6);
    }

    private int filterY() {
        return statsY() + statsH() + gap(4);
    }

    private int searchY() {
        return filterY() + rowH() + gap(4);
    }

    private int listTop() {
        return searchY() + rowH() + gap(6);
    }

    private int listRow() {
        return Math.max(rowH(), ExfaText.lineHeight() * 2 + 8);
    }

    private int profileH() {
        return Math.max(48, ExfaText.lineHeight() * 2 + 18);
    }

    private int tabY() {
        return bodyTop() + profileH() + gap(6);
    }

    private int contentTop() {
        return tabY() + rowH() + gap(8);
    }

    private int sidebar() {
        int sized = Math.round(panelWidth * 0.32F);
        int floor = Math.max(168, ClientSettings.fontSize() * 14);
        int limit = Math.max(floor, panelWidth - floor);
        return Math.max(floor, Math.min(sized, limit));
    }

    private int contentLeft() {
        return railX() + railW() + gap(8);
    }

    private int box(int base) {
        return Math.max(ClientSettings.fontSize(), Math.round(base * panelWidth / 760.0F));
    }

    private int gap(int base) {
        return Math.max(2, Math.round(base * panelWidth / 760.0F));
    }

    private void beginRow(int x) {
        flowX = x;
    }

    private void flowGap(int amount) {
        flowX += amount;
    }

    private void flowButton(int y, int width, String label, Runnable action) {
        addRenderableWidget(button(flowX, y, width, label, action));
        flowX += width;
    }

    private int speedRow(int left, int width, int y, String value, String label, Runnable down, Runnable up, Runnable send) {
        int arrow = box(20);
        int number = box(36);
        int space = gap(4);
        beginRow(left);
        flowButton(y, arrow, "<", down);
        flowGap(space);
        flowButton(y, number, value, () -> {
        });
        flowGap(space);
        flowButton(y, arrow, ">", up);
        flowGap(space);
        flowButton(y, Math.max(ClientSettings.fontSize(), left + width - flowX), label, send);
        return y + rowH() + rowGap();
    }

    private int choiceRow(int left, int width, int y, String value, String label, Runnable down, Runnable up, Runnable send) {
        int arrow = box(20);
        int name = box(70);
        int space = gap(4);
        beginRow(left);
        flowButton(y, arrow, "<", down);
        flowGap(space);
        flowButton(y, name, value, () -> {
        });
        flowGap(space);
        flowButton(y, arrow, ">", up);
        flowGap(space);
        flowButton(y, Math.max(ClientSettings.fontSize(), left + width - flowX), label, send);
        return y + rowH() + rowGap();
    }

    private int banRow(int left, int width, int y) {
        int arrow = box(20);
        int number = box(36);
        int unit = box(64);
        int space = gap(4);
        beginRow(left);
        flowButton(y, arrow, "<", () -> changeBanAmount(-1));
        flowGap(space);
        flowButton(y, number, Integer.toString(banAmount), () -> {
        });
        flowGap(space);
        flowButton(y, arrow, ">", () -> changeBanAmount(1));
        flowGap(space);
        flowButton(y, arrow, "<", () -> changeBanUnit(-1));
        flowGap(space);
        int unitWidth = Math.min(unit, Math.max(ClientSettings.fontSize(), left + width - flowX - arrow - space));
        flowButton(y, unitWidth, BAN_UNITS.get(banUnit), () -> {
        });
        flowGap(space);
        flowButton(y, Math.max(1, Math.min(arrow, left + width - flowX)), ">", () -> changeBanUnit(1));
        return y + rowH() + rowGap();
    }

    private float ui() {
        return 1.0F;
    }

    private int ox(int design) {
        return anchorX + Math.round(design * ui());
    }

    private int oy(int design) {
        return anchorY + Math.round(design * ui());
    }

    private int su(int design) {
        return Math.max(1, Math.round(Math.abs(design) * ui()));
    }

    private int visualW() {
        return su(panelWidth);
    }

    private int visualH() {
        return su(panelHeight);
    }

    private int minWidth() {
        int font = Math.max(1, ClientSettings.fontSize());
        int rail = Math.max(168, font * 14);
        int column = font * 12;
        int needed = pad() * 2 + rail + gap(8) + column * 3 + gap(6) * 2;
        return Math.min(Math.max(needed, 640), Math.max(320, this.width - 8));
    }

    private int minHeight() {
        int row = Math.max(18, ClientSettings.fontSize() + 6);
        int chrome = bodyTop() + profileH() + gap(6) + row + gap(8) + pad();
        int rows = switch (page) {
            case PLAYER -> 4 * (row + 4) + ExfaText.lineHeight() + 6 * (row + 4);
            case WORLD -> 8 * (row + 4);
            default -> 5 * (row + 4);
        };
        return Math.min(chrome + rows, Math.max(row * 8, this.height - 8));
    }

    private void fitPage() {
        for (int pass = 0; pass < 2; pass++) {
            int width = minWidth();
            int height = minHeight();
            if (panelWidth < width) {
                panelWidth = width;
            }
            if (panelHeight < height) {
                panelHeight = height;
            }
        }
    }

    private int settingsTop() {
        return contentTop();
    }

    private int sliderBlock() {
        return Math.max(ClientSettings.fontSize() + 10, Math.round(28.0F * panelHeight / 300.0F));
    }

    private void drawSettings(GuiGraphics graphics) {
        settingsScroll = Math.max(0, Math.min(settingsScroll, maxSettingsScroll()));
        ExfaText.pumpPreview();
        int left = ox(contentLeft());
        int width = su(contentWidth());
        int top = oy(settingsTop());
        int bottom = oy(panelHeight - 8);
        graphics.enableScissor(left, top, left + width, bottom);
        for (int index = 0; index < SLIDERS.length; index++) {
            int y = sy(settingsTop() + index * sliderBlock());
            ExfaText.draw(graphics, SLIDERS[index], left, y, 0xFFD5DBE6);
            String value = sliderValue(index);
            ExfaText.draw(graphics, value, left + width - ExfaText.width(value), y, 0xFFF4F7FB);
            float cover = ((ClientSettings.panelColor() >>> 24) & 0xFF) / 255.0F;
            Paint.slider(graphics, left, y + ExfaText.lineHeight() + su(2), width, sliderAmount(index), cover);
        }
        int fontY = sy(fontSelectorY());
        Paint.surface(graphics, left, fontY, width, su(rowH()), 8, fontOpen, 1.0F);
        String caption = ru.vedamirs.exfa.render.FontCatalog.ready() ? ExfaText.selectedName() : "Ищу шрифты…";
        ExfaText.draw(graphics, caption, left + 8, fontY + (su(rowH()) - ExfaText.lineHeight()) / 2, 0xFFF4F7FB);
        ExfaText.draw(graphics, fontOpen ? "^" : "v", left + width - 16, fontY + (su(rowH()) - ExfaText.lineHeight()) / 2, 0xFFD5DBE6);
        int half = width / 2 - gap(4);
        drawSettingsButton(graphics, left, sy(colorButtonsY()), half, "Цвет панели");
        drawSettingsButton(graphics, left + width / 2 + gap(4), sy(colorButtonsY()), half, "Цвет колеса");
        drawSettingsButton(graphics, left, sy(resetButtonY()), width, "Сбросить");
        graphics.disableScissor();
        if (fontOpen) {
            drawFontList(graphics, left, fontY + su(rowH()), width);
        }
    }

    private void drawSettingsButton(GuiGraphics graphics, int x, int y, int width, String label) {
        Paint.surface(graphics, x, y, Math.max(1, width), su(rowH()), 8, false, 1.0F);
        ExfaText.draw(graphics, label, x + (width - ExfaText.width(label)) / 2, y + (su(rowH()) - ExfaText.lineHeight()) / 2, 0xFFF4F7FB);
    }

    private void drawFontList(GuiGraphics graphics, int x, int y, int width) {
        List<String> fonts = ExfaText.choices();
        int row = Math.max(rowH(), ExfaText.lineHeight() + 4);
        int visible = Math.min(8, Math.max(1, fonts.size()));
        int height = visible * row;
        fontScroll = Math.max(0, Math.min(fontScroll, Math.max(0, fonts.size() - visible)));
        Paint.surface(graphics, x, y, width, height, 8, false, 0.98F);
        graphics.enableScissor(x + 2, y + 2, x + width - 2, y + height - 2);
        String current = ExfaText.selectedName();
        for (int i = 0; i < visible; i++) {
            int index = fontScroll + i;
            if (index >= fonts.size()) {
                break;
            }
            String name = fonts.get(index);
            int rowY = y + i * row;
            if (name.equals(current)) {
                Paint.rounded(graphics, x + 4, rowY + 2, width - 8, row - 4, 6, Paint.shade(0x55FF8AD4, 1.0F), Paint.shade(0x33FF8AD4, 1.0F));
            }
            ExfaText.drawPreview(graphics, name, x + 10, rowY + (row - ExfaText.lineHeight()) / 2, name.equals(current) ? 0xFFFF8AD4 : 0xFFF4F7FB);
        }
        graphics.disableScissor();
    }

    private String sliderValue(int index) {
        return switch (index) {
            case 0 -> ClientSettings.brightness() + "%";
            default -> Integer.toString(ClientSettings.fontSize());
        };
    }

    private float sliderAmount(int index) {
        return switch (index) {
            case 0 -> ClientSettings.brightness() / 100.0F;
            default -> (ClientSettings.fontSize() - 5) / 15.0F;
        };
    }

    private boolean beginSlider(double mouseX, double mouseY) {
        for (int index = 0; index < SLIDERS.length; index++) {
            int y = sy(settingsTop() + index * sliderBlock());
            int height = su(sliderBlock());
            if (mouseX >= ox(contentLeft()) && mouseX <= ox(contentLeft()) + su(contentWidth()) && mouseY >= y && mouseY <= y + height) {
                slider = index;
                sliderTrackX = ox(contentLeft());
                sliderTrackW = Math.max(1, su(contentWidth()));
                sliderMouse = mouseX;
                sliderAmount = Math.max(0.0F, Math.min(1.0F, (float) ((mouseX - sliderTrackX) / sliderTrackW)));
                moveSlider(mouseX, false);
                return true;
            }
        }
        return false;
    }

    private void moveSlider(double mouseX, boolean persist) {
        float amount = sliderAmount + (float) ((mouseX - sliderMouse) / sliderTrackW);
        amount = Math.max(0.0F, Math.min(1.0F, amount));
        boolean layout = false;
        switch (slider) {
            case 0 -> ClientSettings.brightness(Math.round(amount * 100.0F), persist);
            case 1 -> {
                int next = 5 + Math.round(amount * 15.0F);
                layout = next != ClientSettings.fontSize();
                ClientSettings.fontSize(next, persist);
            }
            default -> {
            }
        }
        if (layout) {
            rebuildWidgets();
        }
    }

    private boolean handleSettingsClick(double mouseX, double mouseY) {
        if (fontOpen) {
            if (overFontList(mouseX, mouseY)) {
                List<String> fonts = ExfaText.choices();
                int row = Math.max(rowH(), ExfaText.lineHeight() + 4);
                int index = fontScroll + (int) ((mouseY - fontListTop()) / row);
                if (index >= 0 && index < fonts.size()) {
                    String name = fonts.get(index);
                    ClientSettings.font(ru.vedamirs.exfa.render.FontCatalog.STANDARD.equals(name) ? "" : name, true);
                }
                fontOpen = false;
                return true;
            }
            boolean onSelector = hitSettings(mouseX, mouseY, fontSelectorY(), contentWidth(), rowH());
            fontOpen = false;
            if (onSelector) {
                return true;
            }
        }
        if (hitSettings(mouseX, mouseY, fontSelectorY(), contentWidth(), rowH())) {
            fontOpen = true;
            return true;
        }
        int half = contentWidth() / 2 - gap(4);
        if (hitSettings(mouseX, mouseY, colorButtonsY(), half, rowH())) {
            openPalette(ColorPalette.Target.PANEL);
            return true;
        }
        if (mouseX >= ox(contentLeft() + contentWidth() / 2 + gap(4)) && hitSettings(mouseX, mouseY, colorButtonsY(), contentWidth(), rowH())) {
            openPalette(ColorPalette.Target.WHEEL);
            return true;
        }
        if (hitSettings(mouseX, mouseY, resetButtonY(), contentWidth(), rowH())) {
            resetSettings();
            return true;
        }
        return false;
    }

    private boolean hitSettings(double mouseX, double mouseY, int designY, int width, int height) {
        int x = ox(contentLeft());
        int y = sy(designY);
        return mouseX >= x && mouseX <= x + su(width) && mouseY >= y && mouseY <= y + su(height);
    }

    private boolean overFontList(double mouseX, double mouseY) {
        int row = Math.max(rowH(), ExfaText.lineHeight() + 4);
        int visible = Math.min(8, Math.max(1, ExfaText.choices().size()));
        int x = ox(contentLeft());
        int y = fontListTop();
        return mouseX >= x && mouseX <= x + su(contentWidth()) && mouseY >= y && mouseY <= y + visible * row;
    }

    private int fontListTop() {
        return sy(fontSelectorY() + rowH());
    }

    private int sy(int designY) {
        return oy(designY - settingsScroll);
    }

    private int maxSettingsScroll() {
        int content = resetButtonY() + rowH() + gap(8) - settingsTop();
        int visible = panelHeight - settingsTop() - gap(8);
        return Math.max(0, content - visible);
    }

    private int fontSelectorY() {
        return settingsTop() + SLIDERS.length * sliderBlock() + gap(8);
    }

    private int colorButtonsY() {
        return fontSelectorY() + rowH() + gap(10);
    }

    private int resetButtonY() {
        return colorButtonsY() + rowH() + gap(8);
    }

    private void openPalette(ColorPalette.Target target) {
        palette.open(target, this.font);
        var box = palette.hexBox();
        if (box != null && !this.children().contains(box)) {
            addRenderableWidget(box);
        }
    }

    private void closePalette() {
        var box = palette.hexBox();
        palette.dismiss(true);
        if (box != null) {
            removeWidget(box);
        }
    }

    private void resetSettings() {
        ClientSettings.resetAppearance();
        rebuildWidgets();
    }

    private Resize hitResize(double x, double y) {
        int left = anchorX;
        int top = anchorY;
        int right = anchorX + visualW();
        int bottom = anchorY + visualH();
        boolean north = y >= top - GRIP && y <= top + GRIP && x >= left && x <= right;
        boolean south = y >= bottom - GRIP && y <= bottom + GRIP && x >= left && x <= right;
        boolean west = x >= left - GRIP && x <= left + GRIP && y >= top && y <= bottom;
        boolean east = x >= right - GRIP && x <= right + GRIP && y >= top && y <= bottom;
        if (north && west) {
            return Resize.NW;
        }
        if (north && east) {
            return Resize.NE;
        }
        if (south && west) {
            return Resize.SW;
        }
        if (south && east) {
            return Resize.SE;
        }
        if (north) {
            return Resize.N;
        }
        if (south) {
            return Resize.S;
        }
        if (west) {
            return Resize.W;
        }
        if (east) {
            return Resize.E;
        }
        return Resize.NONE;
    }

    private void resizeTo(double mouseX, double mouseY) {
        float scale = ui();
        double dx = mouseX - resizeMouseX;
        double dy = mouseY - resizeMouseY;
        int nextW = resizeW;
        int nextH = resizeH;
        int nextX = resizeX;
        int nextY = resizeY;
        if (resize == Resize.E || resize == Resize.NE || resize == Resize.SE) {
            nextW = clampW(resizeW + (int) Math.round(dx / scale));
        }
        if (resize == Resize.W || resize == Resize.NW || resize == Resize.SW) {
            nextW = clampW(resizeW - (int) Math.round(dx / scale));
            nextX = resizeX + Math.round((resizeW - nextW) * scale);
        }
        if (resize == Resize.S || resize == Resize.SE || resize == Resize.SW) {
            nextH = clampH(resizeH + (int) Math.round(dy / scale));
        }
        if (resize == Resize.N || resize == Resize.NE || resize == Resize.NW) {
            nextH = clampH(resizeH - (int) Math.round(dy / scale));
            nextY = resizeY + Math.round((resizeH - nextH) * scale);
        }
        boolean changed = nextW != panelWidth || nextH != panelHeight || nextX != anchorX || nextY != anchorY;
        panelWidth = nextW;
        panelHeight = nextH;
        anchorX = nextX;
        anchorY = nextY;
        if (changed) {
            rebuildWidgets();
        }
    }

    private int clampW(int width) {
        return Math.max(minWidth(), Math.min(4096, width));
    }

    private int clampH(int height) {
        return Math.max(minHeight(), Math.min(4096, height));
    }

    private void drawGrip(GuiGraphics graphics) {
        int x = anchorX + visualW();
        int y = anchorY + visualH();
        int color = Paint.tone(0x99F4F7FB);
        VectorGraphics.drawLine(graphics, x - 12, y - 3, x - 3, y - 12, 1.2F, color);
        VectorGraphics.drawLine(graphics, x - 8, y - 3, x - 3, y - 8, 1.2F, color);
        VectorGraphics.drawLine(graphics, x - 4, y - 3, x - 3, y - 4, 1.2F, color);
    }

    private void updateCursor(double mouseX, double mouseY) {
        if (minecraft == null) {
            return;
        }
        Resize edge = resize != Resize.NONE ? resize : hitResize(mouseX, mouseY);
        long cursor = switch (edge) {
            case N, S -> verticalCursor();
            case E, W -> horizontalCursor();
            case NW, SE -> diagonalCursor();
            case NE, SW -> antiDiagonalCursor();
            case NONE -> 0L;
        };
        long window = minecraft.getWindow().handle();
        if (cursor != 0L) {
            GLFW.glfwSetCursor(window, cursor);
            cursorApplied = true;
        } else if (cursorApplied) {
            GLFW.glfwSetCursor(window, 0L);
            cursorApplied = false;
        }
    }

    private long horizontalCursor() {
        if (cursorH == 0L) {
            cursorH = GLFW.glfwCreateStandardCursor(GLFW.GLFW_HRESIZE_CURSOR);
        }
        return cursorH;
    }

    private long verticalCursor() {
        if (cursorV == 0L) {
            cursorV = GLFW.glfwCreateStandardCursor(GLFW.GLFW_VRESIZE_CURSOR);
        }
        return cursorV;
    }

    private long diagonalCursor() {
        if (cursorNwse == 0L) {
            cursorNwse = GLFW.glfwCreateStandardCursor(GLFW.GLFW_RESIZE_NWSE_CURSOR);
        }
        return cursorNwse;
    }

    private long antiDiagonalCursor() {
        if (cursorNesw == 0L) {
            cursorNesw = GLFW.glfwCreateStandardCursor(GLFW.GLFW_RESIZE_NESW_CURSOR);
        }
        return cursorNesw;
    }
}
