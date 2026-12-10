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
import ru.vedamirs.exfa.render.GradientFill;
import ru.vedamirs.exfa.ui.ColorPalette;
import ru.vedamirs.exfa.ui.GradientStyle;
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
    private static final String[] FORMAT_CODES = {
            "&0", "&1", "&2", "&3", "&4", "&5", "&6", "&7", "&8", "&9",
            "&a", "&b", "&c", "&d", "&e", "&f", "&l", "&o", "&n", "&m", "&k", "&r"
    };
    private static final String[] FORMAT_LABELS = {
            "чёрный", "синий", "зелёный", "бирюза", "тёмно-красный", "фиолетовый", "золото", "серый",
            "тёмно-серый", "голубой", "салатовый", "лазурь", "красный", "розовый", "жёлтый", "белый",
            "жирный", "наклонный", "подчёркнутый", "зачёркнутый", "случайный", "сброс"
    };
    private static final int[] FORMAT_COLORS = {
            0xFF555555, 0xFF0000AA, 0xFF00AA00, 0xFF00AAAA, 0xFFAA0000, 0xFFAA00AA, 0xFFFFAA00, 0xFFAAAAAA,
            0xFF555555, 0xFF5555FF, 0xFF55FF55, 0xFF55FFFF, 0xFFFF5555, 0xFFFF55FF, 0xFFFFFF55, 0xFFFFFFFF,
            0xFFF4F7FB, 0xFFF4F7FB, 0xFFF4F7FB, 0xFFF4F7FB, 0xFFF4F7FB, 0xFFF4F7FB
    };

    private enum Page {
        PLAYER, PUNISH, MASS, WORLD, SETTINGS, LOG, CORE, ADMIN, MAP
    }

    private enum ListKind {
        NONE, WARP, WARN, EFFECT, PUNISH
    }

    private record Command(String label, Runnable action) {
    }

    private record SlotHit(String container, int slot) {
    }

    private enum Resize {
        NONE, N, S, E, W, NE, NW, SE, SW
    }

    private final String suggested;
    private Page page = Page.PLAYER;
    private String selectedName = "";
    private String extraText = "";
    private String warpName = "";
    private String coordText = "";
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
    private boolean onlineOnly = true;
    private boolean fontOpen;
    private int flowX;
    private final ColorPalette palette = new ColorPalette();
    private final EffectPicker effectPicker = new EffectPicker();
    private final List<ScrollPiece> scrollPieces = new ArrayList<>();
    private boolean trackScroll;
    private int playerScroll;
    private boolean enderView;
    private String itemServer = "";
    private boolean selfEnder;
    private int speedDrag = -1;
    private String toast = "";
    private int toastTicks;
    private ListKind listKind = ListKind.NONE;
    private int listEdit = -1;
    private int listX = Integer.MIN_VALUE;
    private int listY = Integer.MIN_VALUE;
    private boolean listDragging;
    private String listKey = "";
    private String listEditA = "";
    private String listEditB = "";
    private EditBox listBox;
    private EditBox listBoxB;
    private int attrEdit = -1;
    private int adminPage;
    private boolean adminStickBottom = true;
    private int refreshInspect;
    private int watch;
    private int barDrag = -1;
    private Double dragHearts;
    private Integer dragFood;
    private Integer dragArmor;
    private int shownRevision = -1;
    private int editorSlot = -1;
    private String editorContainer = "inv";
    private String editorName = "";
    private String editorLore = "";
    private String editorSnbt = "";
    private String attrKey = "";
    private String attrValue = "";
    private String adminChatText = "";
    private String coreSeconds = "3600";
    private String coreRadius = "0";
    private int logPage;
    private int chatPage;
    private int logScroll;
    private boolean chatLog;
    private EditBox heartsMax;
    private EditBox itemName;
    private EditBox itemLore;
    private EditBox itemSnbt;
    private EditBox attrBox;
    private EditBox adminChat;
    private EditBox coreTime;
    private EditBox coreRadiusBox;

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
    private EditBox coords;
    private EditBox mass;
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
        listBox = new EditBox(this.font, -1000, -1000, 140, 16, Component.literal("правка"));
        listBox.setMaxLength(80);
        listBox.setResponder(value -> listEditA = value);
        addRenderableWidget(listBox);
        listBoxB = new EditBox(this.font, -1000, -1000, 48, 16, Component.literal("уровень"));
        listBoxB.setMaxLength(8);
        listBoxB.setResponder(value -> listEditB = value);
        addRenderableWidget(listBoxB);
        addPageTabs();

        int left = contentLeft();
        int width = contentWidth();
        int y = contentTop();

        switch (page) {
            case PLAYER -> {
                trackScroll = true;
                heartsMax = vitalBox(left + width - 52, vitalsY(), 46, "макс");
                int editorW = Math.max(ClientSettings.fontSize(), width - 76);
                itemName = vitalBox(left, fieldsTop(), editorW, "название, &a");
                itemName.setMaxLength(128);
                itemName.setValue(editorName);
                itemName.setResponder(value -> editorName = value);
                itemLore = vitalBox(left, fieldsTop() + rowH() + rowGap(), editorW, "lore через |");
                itemLore.setMaxLength(256);
                itemLore.setValue(editorLore);
                itemLore.setResponder(value -> editorLore = value);
                itemSnbt = vitalBox(left, fieldsTop() + 2 * (rowH() + rowGap()), editorW, "snbt");
                itemSnbt.setMaxLength(512);
                itemSnbt.setValue(editorSnbt);
                itemSnbt.setResponder(value -> editorSnbt = value);
                attrBox = new EditBox(this.font, -1000, -1000, 80, su(rowH()), Component.literal("значение"));
                attrBox.setMaxLength(16);
                attrBox.setValue(attrValue);
                attrBox.setResponder(value -> attrValue = value);
                addRenderableWidget(attrBox);
                trackScroll = false;
                Inspection.request(name(), enderView, selfEnder, remoteServer());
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
            case ADMIN -> {
                int boxW = Math.max(ClientSettings.fontSize(), width - 96);
                adminChat = new EditBox(this.font, ox(left), oy(panelHeight - pad() - rowH()), su(boxW), su(rowH()), Component.literal("админ"));
                adminChat.setHint(Component.literal("Только эта вкладка"));
                adminChat.setMaxLength(200);
                adminChat.setValue(adminChatText);
                adminChat.setResponder(value -> adminChatText = value);
                addRenderableWidget(adminChat);
                StaffFeed.requestAdmin(adminPage + 1);
            }
            case LOG -> {
                if (chatLog) {
                    StaffFeed.requestChat(name(), chatPage + 1);
                } else {
                    StaffFeed.requestLog(logPage + 1);
                }
            }
            case CORE -> {
                coreTime = new EditBox(this.font, ox(left), oy(y), su(90), su(rowH()), Component.literal("сек"));
                coreTime.setHint(Component.literal("секунды"));
                coreTime.setValue(coreSeconds);
                coreTime.setResponder(value -> coreSeconds = value);
                addRenderableWidget(coreTime);
                coreRadiusBox = new EditBox(this.font, ox(left + 98), oy(y), su(70), su(rowH()), Component.literal("радиус"));
                coreRadiusBox.setHint(Component.literal("радиус"));
                coreRadiusBox.setValue(coreRadius);
                coreRadiusBox.setResponder(value -> coreRadius = value);
                addRenderableWidget(coreRadiusBox);
            }
            case WORLD -> {
                y = choiceRow(left, width, y, SERVERS.get(serverIndex), "На сервер", () -> changeServer(-1), () -> changeServer(1), () -> run("server " + name() + " " + SERVERS.get(serverIndex)));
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
                y = row(left, y, "На варп", () -> run("warp to " + name() + " " + warpName.trim()), "Создать варп", () -> runWarp("warp set "));
                y = row(left, y, "Удалить варп", () -> runWarp("warp del "), "Список варпов", this::openWarps);
                coords = new EditBox(this.font, ox(left), oy(y), su(Math.max(ClientSettings.fontSize(), width - 150)), su(rowH()), Component.literal("координаты"));
                coords.setHint(Component.literal("x y z"));
                coords.setMaxLength(64);
                coords.setValue(coordText);
                coords.setResponder(value -> coordText = value);
                addRenderableWidget(coords);
                addRenderableWidget(button(left + width - 142, y, 142, "На координаты", this::teleportCoords));
                y += rowH() + rowGap();
                y = row(left, y, "День", () -> run("time set day"), "Рассвет", () -> run("time set 23000"));
                y = row(left, y, "Вечер", () -> run("time set 12000"), "Ночь", () -> run("time set night"));
                y = row(left, y, "Ясно", () -> run("weather clear"), "Дождь", () -> run("weather rain"));
                addRenderableWidget(button(left, y, Math.max(ClientSettings.fontSize(), contentWidth() / 2), "Гроза", () -> run("weather thunder")));
            }
        }
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        VectorGraphics.drawBlur(graphics);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        refreshPlayers();
        if (!GradientFill.plate(graphics, anchorX, anchorY, visualW(), visualH(), Math.max(4, su(16)), GradientStyle.Target.PANEL)) {
            Paint.surface(graphics, anchorX, anchorY, visualW(), visualH(), Math.max(4, su(16)), false, 1.0F);
        }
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
            if (!Inspection.holdId().isEmpty()) {
                ItemIcons.draw(graphics, this.font, Inspection.holdId(), Math.max(1, Inspection.holdCount()), mouseX - 8, mouseY - 8);
            }
        } else if (page == Page.PUNISH) {
            drawPunishBody(graphics);
        } else if (page == Page.LOG) {
            drawLog(graphics);
        } else if (page == Page.ADMIN) {
            drawAdmin(graphics);
        } else if (page == Page.CORE) {
            drawCore(graphics);
        } else if (page == Page.MAP) {
            drawPanelMap(graphics);
        }
        ExfaText.draw(graphics, "x", ox(panelWidth - 16), oy(6), 0xFFF4F7FB);
        drawGrip(graphics);
        drawToast(graphics);
        drawListWindow(graphics);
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
        EditBox hex = palette.isOpen() ? palette.hexBox() : null;
        if (hex != null && getFocused() == hex) {
            if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
                closePalette();
                return true;
            }
            return super.keyPressed(event);
        }
        if (attrBox != null && getFocused() == attrBox) {
            if (event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER) {
                commitAttr();
                return true;
            }
            return super.keyPressed(event);
        }
        if ((listBox != null && getFocused() == listBox) || (listBoxB != null && getFocused() == listBoxB)) {
            return super.keyPressed(event);
        }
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
                Inspection.request(selectedName, enderView, selfEnder, remoteServer());
            }
            return true;
        }
        if (page == Page.PLAYER && event.key() == GLFW.GLFW_KEY_ENTER && statFocused()) {
            applyVitals();
            return true;
        }
        if (page == Page.PLAYER && event.key() == GLFW.GLFW_KEY_ENTER && attrBox != null && attrBox.isFocused()) {
            commitAttr();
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
        if (toastTicks > 0) {
            toastTicks--;
        }
        followKeys();
        watch++;
        if (page == Page.LOG && watch % 40 == 0) {
            if (chatLog) {
                StaffFeed.requestChat(name(), chatPage + 1);
            } else {
                StaffFeed.requestLog(logPage + 1);
            }
            return;
        }
        if (page == Page.ADMIN && watch % 40 == 0) {
            StaffFeed.requestAdmin(adminPage + 1);
            return;
        }
        ru.vedamirs.exfa.map.TerrainView.tick(minecraft, page == Page.MAP);
        if (page != Page.PLAYER || name().isBlank()) {
            return;
        }
        if (refreshInspect > 0) {
            refreshInspect--;
        }
        if (watch == 1 || watch % 40 == 0 || refreshInspect == 1) {
            Inspection.request(name(), enderView, selfEnder, remoteServer());
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (listKind != ListKind.NONE && clickListWindow(event.x(), event.y())) {
            return true;
        }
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
        if (page == Page.MAP && clickPanelMap(event.x(), event.y(), event.button())) {
            return true;
        }
        if (page == Page.PLAYER && event.button() == 0 && beginBar(event.x(), event.y())) {
            return true;
        }
        if (page == Page.PLAYER && event.button() == 0 && statFocused() && !overStatBox(event.x(), event.y())) {
            applyVitals();
        }
        if (palette.isOpen() && event.button() == 0 && palette.overHex(event.x(), event.y())) {
            EditBox hex = palette.hexBox();
            if (hex != null) {
                setFocused(hex);
                hex.setFocused(true);
                hex.mouseClicked(event, doubled);
            }
            return true;
        }
        if (palette.mouseClicked(event.x(), event.y())) {
            if (palette.isClosing()) {
                closePalette();
            } else {
                blurHex();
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
        if (page == Page.PLAYER && attrEdit >= 0 && attrBox != null && !attrBox.isMouseOver(event.x(), event.y())) {
            commitAttr();
        }
        if (page == Page.PLAYER && clickPlayerBody(event.x(), event.y(), event.button(), doubled)) {
            return true;
        }
        if (event.button() == 0 && clickColumn(event.x(), event.y())) {
            return true;
        }
        if (event.button() == 0 && (page == Page.LOG || page == Page.ADMIN || page == Page.CORE) && clickFeed(event.x(), event.y())) {
            return true;
        }
        return super.mouseClicked(event, doubled);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (page == Page.MAP && dragPanelMap(event.x(), event.y(), dragX, dragY)) {
            return true;
        }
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
        if (speedDrag >= 0) {
            moveSpeed(event.x());
            return true;
        }
        if (listDragging) {
            listX += (int) Math.round(dragX);
            listY += (int) Math.round(dragY);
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
        if (page == Page.MAP) {
            ru.vedamirs.exfa.map.TerrainView.release();
        }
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
        if (speedDrag >= 0) {
            applySpeed();
            speedDrag = -1;
            return true;
        }
        if (listDragging) {
            listDragging = false;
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
        if (page == Page.MAP && scrollPanelMap(mouseX, mouseY, scrollY)) {
            return true;
        }
        if (!insidePanel(mouseX, mouseY)) {
            return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        }
        if (overList(mouseX, mouseY)) {
            listScroll = Math.max(0, Math.min(maxListScroll(), listScroll - (int) Math.signum(scrollY)));
            return true;
        }
        if ((page == Page.PLAYER || page == Page.PUNISH || page == Page.LOG || page == Page.ADMIN || page == Page.CORE) && overPlayerPage(mouseX, mouseY)) {
            if (page == Page.LOG || page == Page.ADMIN || page == Page.CORE) {
                int step = Math.max(rowH(), 16);
                logScroll = Math.max(0, logScroll - (int) Math.signum(scrollY) * step);
                if (page == Page.ADMIN) {
                    int top = oy(contentTop()) + su(rowH()) + ExfaText.lineHeight() + 10;
                    int bottom = oy(panelHeight - pad() - rowH() - gap(6));
                    int row = ExfaText.lineHeight() * 3 + 18;
                    int maxScroll = Math.max(0, StaffFeed.lines().size() * row - Math.max(1, bottom - top));
                    logScroll = Math.min(logScroll, maxScroll);
                    adminStickBottom = logScroll >= maxScroll;
                }
            } else {
                playerScroll = Math.max(0, Math.min(maxPlayerScroll(), playerScroll - (int) Math.signum(scrollY) * Math.max(rowH(), 16)));
            }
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
        int width = Math.max(ClientSettings.fontSize(), (contentWidth() - gap * 7) / 8);
        int x = contentLeft();
        int y = tabY();
        addRenderableWidget(pageTab(x, y, width, Page.PLAYER, "Игрок"));
        x += width + gap;
        addRenderableWidget(pageTab(x, y, width, Page.PUNISH, "Наказания"));
        x += width + gap;
        addRenderableWidget(pageTab(x, y, width, Page.WORLD, "Мир"));
        x += width + gap;
        addRenderableWidget(pageTab(x, y, width, Page.LOG, "Логи"));
        x += width + gap;
        addRenderableWidget(pageTab(x, y, width, Page.ADMIN, "Админ"));
        x += width + gap;
        addRenderableWidget(pageTab(x, y, width, Page.CORE, "Core"));
        x += width + gap;
        addRenderableWidget(pageTab(x, y, width, Page.MAP, "Карта"));
        x += width + gap;
        addRenderableWidget(pageTab(x, y, Math.max(ClientSettings.fontSize(), contentLeft() + contentWidth() - x), Page.SETTINGS, "Настройки"));
    }

    private SoftButton pageTab(int x, int y, int width, Page next, String label) {
        return button(x, y, width, label, () -> {
            page = next;
            if (next == Page.CORE) {
                StaffFeed.accept("feed co\nНажмите поиск");
            }
            if (next != Page.SETTINGS) {
                fontOpen = false;
            }
            playerScroll = 0;
            if (next == Page.ADMIN) {
                adminStickBottom = true;
                logScroll = 0;
            }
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
        ru.vedamirs.exfa.ui.ButtonIcons.drawLabeled(graphics, label, x, y, width, height, 0xFFF4F7FB);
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
            String badge = person.server() == null || person.server().isBlank()
                    ? (person.online() ? (ListedPlayers.here().isBlank() ? "онлайн" : ListedPlayers.here()) : "оффлайн")
                    : person.server().split(",")[0];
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
            ru.vedamirs.exfa.ui.ButtonIcons.drawLabeled(graphics, commands.get(index).label(), x, y, su(width), su(rowH()), 0xFFF4F7FB);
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

    private List<Command> actionCommands() {
        return List.of(
                new Command("К нему", () -> run("tp " + name())),
                new Command("К себе", () -> run("tphere " + name())),
                new Command("Вылечить", () -> run("heal " + name())),
                new Command("Накормить", () -> run("feed " + name())),
                new Command("Бог", () -> run("god " + name())),
                new Command("Полёт", () -> run("fly " + name())),
                new Command("NoClip", () -> run("noclip " + name())),
                new Command("Скрыть", () -> run("vanish " + name())),
                new Command("Назад", () -> run("back"))
        );
    }

    private List<Command> punishCommands() {
        return List.of(
                new Command("Мут", () -> run(mute())),
                new Command("Снять мут", () -> run("unmute " + name())),
                new Command("Варн", () -> run("warn " + name() + " " + extra())),
                new Command("История", this::openWarns),
                new Command("Снять варн", () -> run("unwarn " + name() + " " + extra())),
                new Command("Временный бан", () -> run(tempban())),
                new Command("Снять бан", () -> run("unban " + name())),
                new Command("Бан", () -> run(permanentBan())),
                new Command("Стан", () -> run("stun " + name())),
                new Command("Кик", () -> run(kick())),
                new Command("Слежка", () -> run("spectate " + name())),
                new Command("Чат", () -> run("spy")),
                new Command("Баны", this::openPunish)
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
        selectedName = person.name();
        if (person.server() != null && !person.server().isBlank()) {
            itemServer = person.server().split(",")[0].trim();
        }
        playerScroll = 0;
        Inspection.request(selectedName, enderView, selfEnder, remoteServer());
        if (page == Page.LOG && chatLog) {
            StaffFeed.requestChat(selectedName, chatPage + 1);
        }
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
        if (attrBox != null) {
            if (attrEdit >= 0 && attrEdit < Inspection.attributes().size()) {
                int y = attrTop() + rowH() + gap(4) + attrEdit * (rowH() + 2) - playerScroll;
                boolean visible = y >= viewTop && y + rowH() <= viewBottom;
                attrBox.setX(ox(contentLeft() + 146));
                attrBox.setY(visible ? oy(y) : -1000);
                attrBox.setWidth(Math.max(40, su(contentWidth() - 146 - ExfaText.width("Сброс") - 28)));
                attrBox.setHeight(su(rowH()));
            } else {
                attrBox.setY(-1000);
            }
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
        if (speedDrag < 0) {
            walkSpeed = Inspection.walk();
            flySpeed = Inspection.fly();
        }
        if (heartsMax != null && !heartsMax.isFocused()) {
            heartsMax.setValue(Inspection.numberText(Inspection.maxHearts()));
        }
        if (itemName != null && !itemName.isFocused()) {
            itemName.setValue(Inspection.editName());
            editorName = Inspection.editName();
        }
        if (itemLore != null && !itemLore.isFocused()) {
            itemLore.setValue(Inspection.editLore());
            editorLore = Inspection.editLore();
        }
        if (itemSnbt != null && !itemSnbt.isFocused()) {
            itemSnbt.setValue(Inspection.editSnbt());
            editorSnbt = Inspection.editSnbt();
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
        send("vital health " + name() + " " + Inspection.numberText(hearts) + " " + Inspection.numberText(max));
        send("vital food " + name() + " " + Math.max(0, Math.min(20, food)));
        send("vital armor " + name() + " " + Math.max(0, armor));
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
        Inspection.request(name(), enderView, selfEnder, remoteServer());
    }

    private void giveEffect() {
        if (minecraft == null || name().isBlank()) {
            return;
        }
        String id = effectPicker.selectedId();
        if (effectPicker.infinite()) {
            send("vital effect infinite " + name() + " " + id + " " + effectPicker.levelValue());
        } else {
            send("vital effect give " + name() + " " + id + " " + effectPicker.secondsValue() + " " + effectPicker.levelValue());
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
        int step = rowH() + rowGap();
        int rows = (actionCommands().size() + 1) / 2;
        return actionButtonsTop() + rows * step + gap(10);
    }

    private int slotSize() {
        int pitch = Math.max(14, Math.min(20, (Math.max(80, contentWidth()) - 24) / 20));
        return pitch - 2;
    }

    private int pitch() {
        return slotSize() + 2;
    }

    private int gridHeight() {
        boolean tall = !enderView || !selfEnder;
        return tall ? Math.max(5 * pitch(), 4 * pitch() + 6) : 3 * pitch();
    }

    private int modeRow() {
        return inventoryTop() + rowH() + gap(4);
    }

    private int editorTop() {
        return modeRow() + rowH() + gap(4) + gridHeight() + gap(8);
    }

    private int fieldsTop() {
        return editorTop() + slotSize() + gap(6);
    }

    private int inventoryBlock() {
        return fieldsTop() + 3 * (rowH() + rowGap()) + rowH() + gap(8) - inventoryTop();
    }

    private int attrTop() {
        int rows = Math.max(1, Inspection.name().equalsIgnoreCase(name()) ? Inspection.effects().size() : 1);
        return effectsTop() + rowH() + gap(4) + rows * (rowH() + 2) + gap(12);
    }

    private int effectsTop() {
        return inventoryTop() + inventoryBlock() + gap(10);
    }

    private int maxPlayerScroll() {
        int bottom = page == Page.PUNISH ? punishBottom() : playerBottom();
        return Math.max(0, bottom - (panelHeight - pad()));
    }

    private int playerBottom() {
        int count = Math.max(1, Inspection.name().equalsIgnoreCase(name()) ? Inspection.attributes().size() : 1);
        return attrTop() + rowH() + gap(4) + count * (rowH() + 2) + gap(8);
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
        return vitalsY() + 3 * (rowH() + rowGap()) + gap(6);
    }

    private int punishButtonsTop() {
        return contentTop() + 2 * (rowH() + rowGap()) + ExfaText.lineHeight() + gap(14);
    }

    private void drawPlayerBody(GuiGraphics graphics) {
        int viewTop = oy(contentTop());
        int viewBottom = oy(panelHeight - pad());
        graphics.enableScissor(ox(contentLeft()), viewTop, ox(contentLeft() + contentWidth()), viewBottom);
        drawBars(graphics);
        drawActions(graphics);
        drawInventory(graphics);
        drawEffects(graphics);
        drawAttributes(graphics);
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
        drawSpeedSlider(graphics, speedY, "Ходьба", walkSpeed);
        drawSpeedSlider(graphics, speedY + step, "Полёт", flySpeed);
        drawCommandGrid(graphics, actionButtonsTop(), actionCommands(), 2);
    }

    private void drawSpeedSlider(GuiGraphics graphics, int designY, String label, int value) {
        int y = py(designY);
        int x = ox(contentLeft());
        int shown = Math.max(1, Math.min(10, value));
        ExfaText.draw(graphics, label, x, y + 2, 0xFFB7C0CE);
        String text = Integer.toString(shown);
        ExfaText.draw(graphics, text, x + su(contentWidth()) - ExfaText.width(text), y + 2, 0xFFF4F7FB);
        float cover = ((ClientSettings.panelColor() >>> 24) & 0xFF) / 255.0F;
        Paint.slider(graphics, x + 72, y + Math.max(2, (su(rowH()) - 6) / 2), Math.max(40, su(contentWidth()) - 100), (shown - 1) / 9.0F, cover);
    }

    private void moveSpeed(double mouseX) {
        float amount = (float) ((mouseX - (ox(contentLeft()) + 72)) / Math.max(1, su(contentWidth()) - 100));
        int value = 1 + Math.round(Math.max(0.0F, Math.min(1.0F, amount)) * 9.0F);
        if (speedDrag == 0) {
            walkSpeed = value;
        } else if (speedDrag == 1) {
            flySpeed = value;
        }
    }

    private void applySpeed() {
        int value = speedDrag == 0 ? walkSpeed : flySpeed;
        if (speedDrag == 0) {
            send("speed " + name() + " " + value);
            toast("Ходьба " + value);
        } else {
            send("speed fly " + name() + " " + value);
            toast("Полёт " + value);
        }
    }

    private void drawInventory(GuiGraphics graphics) {
        int serversY = py(inventoryTop());
        int cursor = ox(contentLeft());
        String active = activeServer();
        for (String server : ListedPlayers.servers()) {
            int width = Math.max(52, ExfaText.width(server) + 16);
            drawChip(graphics, cursor, serversY, width, su(rowH()), server, server.equalsIgnoreCase(active));
            cursor += width + 4;
        }
        int y = py(modeRow());
        int leftSpan = sideWidth(enderView);
        int leftChip = Math.max(36, (leftSpan - 4) / 2);
        int invX = ox(contentLeft());
        drawChip(graphics, invX, y, leftChip, su(rowH()), "Инвентарь", !enderView);
        drawChip(graphics, invX + leftChip + 4, y, leftChip, su(rowH()), "Эндер", enderView);
        int rightSpan = sideWidth(selfEnder);
        int rightChip = Math.max(36, (rightSpan - 4) / 2);
        int selfX = ox(selfOrigin());
        drawChip(graphics, selfX, y, rightChip, su(rowH()), "Инвентарь", !selfEnder);
        drawChip(graphics, selfX + rightChip + 4, y, rightChip, su(rowH()), "Эндер", selfEnder);
        int top = y + su(rowH()) + su(gap(4));
        drawContainer(graphics, ox(contentLeft()), top, false);
        drawContainer(graphics, selfX, top, true);
        drawEditor(graphics);
    }

    private void drawContainer(GuiGraphics graphics, int origin, int top, boolean self) {
        boolean ender = self ? selfEnder : enderView;
        String container = self ? (selfEnder ? "selfender" : "self") : (enderView ? "ender" : "inv");
        if (ender) {
            for (int row = 0; row < 3; row++) {
                for (int column = 0; column < 9; column++) {
                    drawSlot(graphics, origin + column * pitch(), top + row * pitch(), container, row * 9 + column);
                }
            }
            return;
        }
        int[] armor = {39, 38, 37, 36, 40};
        for (int i = 0; i < armor.length; i++) {
            drawSlot(graphics, origin, top + i * pitch(), container, armor[i]);
        }
        int grid = origin + pitch() + 8;
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                drawSlot(graphics, grid + column * pitch(), top + row * pitch(), container, 9 + row * 9 + column);
            }
        }
        int hotbar = top + 3 * pitch() + 6;
        for (int column = 0; column < 9; column++) {
            drawSlot(graphics, grid + column * pitch(), hotbar, container, column);
        }
    }

    private void drawEditor(GuiGraphics graphics) {
        int cell = py(editorTop());
        drawSlot(graphics, ox(contentLeft()), cell, "edit", 0);
        ExfaText.draw(graphics, "Редактор", ox(contentLeft()) + slotSize() + 8, cell + 2, 0xFFB7C0CE);
        int x = ox(contentLeft() + contentWidth() - 68);
        int width = 64;
        drawChip(graphics, x, py(fieldsTop()), width, su(rowH()), "Имя", false);
        drawChip(graphics, x, py(fieldsTop() + rowH() + rowGap()), width, su(rowH()), "Lore", false);
        drawChip(graphics, x, py(fieldsTop() + 2 * (rowH() + rowGap())), width, su(rowH()), "NBT", false);
        int codesY = py(fieldsTop() + 3 * (rowH() + rowGap()));
        int cursor = ox(contentLeft());
        for (int i = 0; i < FORMAT_CODES.length; i++) {
            String label = FORMAT_LABELS[i];
            int chip = Math.max(28, ExfaText.width(label) + 10);
            if (cursor + chip > ox(contentLeft() + contentWidth() - 4)) {
                break;
            }
            Paint.surface(graphics, cursor, codesY, chip, su(rowH()), 8, false, 1.0F);
            ExfaText.draw(graphics, label, cursor + 5, codesY + (su(rowH()) - ExfaText.lineHeight()) / 2, FORMAT_COLORS[i]);
            cursor += chip + 2;
        }
    }

    private void drawAttributes(GuiGraphics graphics) {
        int x = ox(contentLeft());
        int y = py(attrTop());
        ExfaText.draw(graphics, "Атрибуты", x, y + 2, 0xFFB7C0CE);
        if (!Inspection.name().equalsIgnoreCase(name()) || Inspection.attributes().isEmpty()) {
            ExfaText.draw(graphics, "Список придёт, когда игрок в сети", x + 90, y + 2, 0xFF8E98A8);
            return;
        }
        int rowY = py(attrTop() + rowH() + gap(4));
        int resetW = ExfaText.width("Сброс") + 16;
        for (int i = 0; i < Inspection.attributes().size(); i++) {
            Inspection.Attr attr = Inspection.attributes().get(i);
            String value = Inspection.numberText(attr.base());
            ExfaText.draw(graphics, shortAttr(attr.key()), x, rowY + 2, attrEdit == i ? 0xFFFF8AD4 : 0xFFF4F7FB);
            if (attrEdit != i) {
                ExfaText.draw(graphics, value, x + 150, rowY + 2, 0xFFF4F7FB);
            }
            drawChip(graphics, ox(contentLeft() + contentWidth()) - resetW, rowY, resetW, su(rowH()), "Сброс", false);
            rowY += rowH() + 2;
        }
    }

    private static String shortAttr(String key) {
        int colon = key.lastIndexOf(':');
        return colon >= 0 ? key.substring(colon + 1) : key;
    }

    private int sideWidth(boolean ender) {
        return ender ? 9 * pitch() : pitch() + 8 + 9 * pitch();
    }

    private int selfOrigin() {
        return contentLeft() + (enderView ? 9 * pitch() : pitch() + 8 + 9 * pitch()) + gap(8);
    }

    private void drawSlot(GuiGraphics graphics, int x, int y, String container, int slot) {
        int size = slotSize();
        boolean marked = slot == editorSlot && container.equals(editorContainer);
        int top = marked ? 0x66FF8AD4 : Paint.darken(ClientSettings.panelColor(), 18);
        int bottom = marked ? 0x44FF8AD4 : Paint.darken(ClientSettings.panelColor(), 28);
        Paint.rounded(graphics, x, y, size, size, 4, Paint.shade(top, 1.0F), Paint.shade(bottom, 1.0F));
        if ("edit".equals(container)) {
            if (!Inspection.editId().isEmpty()) {
                ItemIcons.draw(graphics, this.font, Inspection.editId(), Math.max(1, Inspection.editCount()), x + 1, y + 1);
            }
            return;
        }
        boolean ready = container.startsWith("self") || Inspection.name().equalsIgnoreCase(name());
        if (!ready) {
            return;
        }
        Inspection.Stack stack = container.startsWith("self") ? Inspection.self(slot) : Inspection.item(slot);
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
                speedDrag = (design - speedY) / step;
                moveSpeed(mouseX);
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

    private boolean clickPlayerBody(double mouseX, double mouseY, int button, boolean doubled) {
        if (page != Page.PLAYER || !inPlayerView(mouseY) || name().isBlank()) {
            return false;
        }
        int design = designY(mouseY);
        if (button == 0 && clickServer(mouseX, design)) {
            return true;
        }
        if (button == 0 && design >= modeRow() && design <= modeRow() + rowH()) {
            int leftSpan = sideWidth(enderView);
            int leftChip = Math.max(36, (leftSpan - 4) / 2);
            int localX = (int) mouseX - ox(contentLeft());
            if (localX >= 0 && localX <= leftChip) {
                showItems(false);
                return true;
            }
            if (localX >= leftChip + 4 && localX <= leftSpan) {
                showItems(true);
                return true;
            }
            int rightSpan = sideWidth(selfEnder);
            int rightChip = Math.max(36, (rightSpan - 4) / 2);
            int self = ox(selfOrigin());
            if (mouseX >= self && mouseX <= self + rightChip) {
                selfEnder = false;
                Inspection.request(name(), enderView, selfEnder, remoteServer());
                return true;
            }
            if (mouseX >= self + rightChip + 4 && mouseX <= self + rightSpan) {
                selfEnder = true;
                Inspection.request(name(), enderView, selfEnder, remoteServer());
                return true;
            }
        }
        SlotHit hit = slotAt(mouseX, mouseY);
        if (hit != null) {
            moveStack(hit, button);
            return true;
        }
        if (button == 0 && clickEditor(mouseX, design)) {
            return true;
        }
        if (clickAttribute(mouseX, design, button, doubled)) {
            return true;
        }
        if (design >= effectsTop() && design <= effectsTop() + rowH()) {
            int localX = (int) mouseX - ox(contentLeft());
            if (localX >= 90 && localX <= 118) {
                openEffects();
                return true;
            }
            if (localX >= 0 && localX < 90) {
                openEffectsList();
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
                    send("vital effect clear " + name() + " " + Inspection.effects().get(index).id());
                    refreshInspect = 8;
                    return true;
                }
            }
        }
        return false;
    }

    private void moveStack(SlotHit hit, int button) {
        boolean cursor = !Inspection.holdId().isEmpty();
        String other = hit.container.startsWith("self") ? (enderView ? "ender" : "inv") : (selfEnder ? "selfender" : "self");
        String command;
        if (button == 0 && shiftDown()) {
            command = "vital drag shift " + name() + " " + hit.container + " " + hit.slot + " " + other;
        } else if (button == 1 && !cursor) {
            editorSlot = hit.slot;
            editorContainer = hit.container;
            return;
        } else if (!cursor) {
            command = "vital drag pick " + name() + " " + hit.container + " " + hit.slot;
        } else if (button == 1) {
            command = "vital drag place " + name() + " " + hit.container + " " + hit.slot + " one";
        } else {
            command = "vital drag place " + name() + " " + hit.container + " " + hit.slot;
        }
        send(command);
        refreshInspect = 8;
    }

    private boolean shiftDown() {
        if (minecraft == null) {
            return false;
        }
        long window = minecraft.getWindow().handle();
        return GLFW.glfwGetKey(window, GLFW.GLFW_KEY_LEFT_SHIFT) == GLFW.GLFW_PRESS
                || GLFW.glfwGetKey(window, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
    }

    private boolean clickEditor(double mouseX, int design) {
        int top = fieldsTop();
        int bottom = top + 3 * (rowH() + rowGap()) + rowH();
        if (design < top || design > bottom) {
            return false;
        }
        int buttonX = contentLeft() + contentWidth() - 68;
        int local = (int) mouseX;
        if (local >= ox(buttonX) && local <= ox(buttonX + 64)) {
            if (Inspection.editId().isEmpty()) {
                toast("Сначала положите предмет в клетку редактора");
                return true;
            }
            if (design <= top + rowH()) {
                sendMeta("name", editorName);
                return true;
            }
            int loreY = top + rowH() + rowGap();
            if (design >= loreY && design <= loreY + rowH()) {
                sendMeta("lore", editorLore);
                return true;
            }
            int nbtY = top + 2 * (rowH() + rowGap());
            if (design >= nbtY && design <= nbtY + rowH()) {
                sendMeta("snbt", editorSnbt);
                return true;
            }
        }
        int codesY = top + 3 * (rowH() + rowGap());
        if (design < codesY || design > codesY + rowH()) {
            return false;
        }
        int cursor = contentLeft();
        for (int i = 0; i < FORMAT_CODES.length; i++) {
            int chip = Math.max(28, ExfaText.width(FORMAT_LABELS[i]) + 10);
            if (cursor + chip > contentLeft() + contentWidth() - 4) {
                break;
            }
            if (local >= ox(cursor) && local <= ox(cursor + chip)) {
                appendCode(FORMAT_CODES[i]);
                return true;
            }
            cursor += chip + 2;
        }
        return false;
    }

    private void appendCode(String code) {
        EditBox box = itemLore != null && itemLore.isFocused() ? itemLore : itemName;
        if (box == null) {
            return;
        }
        box.setValue(box.getValue() + code);
        box.setFocused(true);
    }

    private void sendMeta(String mode, String value) {
        String text = value == null || value.isBlank() ? "~" : value;
        send("vital meta " + name() + " edit 0 " + mode + " " + text);
        refreshInspect = 8;
    }

    private boolean clickAttribute(double mouseX, int design, int button, boolean doubled) {
        if (!Inspection.name().equalsIgnoreCase(name()) || Inspection.attributes().isEmpty()) {
            return false;
        }
        int listTop = attrTop() + rowH() + gap(4);
        int index = (design - listTop) / (rowH() + 2);
        if (index < 0 || index >= Inspection.attributes().size()) {
            return false;
        }
        if (design > listTop + index * (rowH() + 2) + rowH()) {
            return false;
        }
        Inspection.Attr attr = Inspection.attributes().get(index);
        int resetW = ExfaText.width("Сброс") + 16;
        if (mouseX >= ox(contentLeft() + contentWidth()) - resetW) {
            send("vital attr " + name() + " " + attr.key() + " reset");
            attrEdit = -1;
            refreshInspect = 8;
            return true;
        }
        if (button == 0) {
            attrEdit = index;
            attrKey = attr.key();
            attrValue = Inspection.numberText(attr.base());
        if (attrBox != null) {
            int rowY = py(attrTop() + rowH() + gap(4) + index * (rowH() + 2));
            attrBox.setX(ox(contentLeft() + 146));
            attrBox.setY(rowY);
            attrBox.setWidth(Math.max(40, su(contentWidth() - 146 - resetW - 12)));
            attrBox.setHeight(su(rowH()));
            attrBox.setValue(attrValue);
            setFocused(attrBox);
            attrBox.setFocused(true);
        }
            return true;
        }
        return false;
    }

    private void commitAttr() {
        if (attrEdit < 0 || attrKey.isBlank()) {
            attrEdit = -1;
            return;
        }
        send("vital attr " + name() + " " + attrKey + " " + (attrValue.isBlank() ? "0" : attrValue));
        attrEdit = -1;
        if (attrBox != null) {
            attrBox.setFocused(false);
            attrBox.setY(-1000);
        }
        refreshInspect = 8;
    }

    private SlotHit slotAt(double mouseX, double mouseY) {
        if (inside(mouseX, mouseY, ox(contentLeft()), py(editorTop()), slotSize(), slotSize())) {
            return new SlotHit("edit", 0);
        }
        int top = py(modeRow() + rowH() + gap(4));
        SlotHit left = hitContainer(mouseX, mouseY, ox(contentLeft()), top, false);
        if (left != null) {
            return left;
        }
        return hitContainer(mouseX, mouseY, ox(selfOrigin()), top, true);
    }

    private SlotHit hitContainer(double mouseX, double mouseY, int origin, int top, boolean self) {
        boolean ender = self ? selfEnder : enderView;
        String container = self ? (selfEnder ? "selfender" : "self") : (enderView ? "ender" : "inv");
        if (ender) {
            int slot = gridSlot(mouseX, mouseY, origin, top, 9, 3, 0);
            return slot < 0 ? null : new SlotHit(container, slot);
        }
        int[] armor = {39, 38, 37, 36, 40};
        for (int i = 0; i < armor.length; i++) {
            if (inside(mouseX, mouseY, origin, top + i * pitch(), slotSize(), slotSize())) {
                return new SlotHit(container, armor[i]);
            }
        }
        int grid = origin + pitch() + 8;
        int main = gridSlot(mouseX, mouseY, grid, top, 9, 3, 9);
        if (main >= 0) {
            return new SlotHit(container, main);
        }
        int hotbar = top + 3 * pitch() + 6;
        int bar = gridSlot(mouseX, mouseY, grid, hotbar, 9, 1, 0);
        return bar < 0 ? null : new SlotHit(container, bar);
    }

    private int gridSlot(double mouseX, double mouseY, int originX, int originY, int columns, int rows, int first) {
        int slot = slotSize();
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                int x = originX + column * pitch();
                int y = originY + row * pitch();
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
        send(trimmed);
    }

    private void send(String line) {
        if (minecraft == null) {
            return;
        }
        String trimmed = line.trim();
        String head = trimmed.contains(" ") ? trimmed.substring(0, trimmed.indexOf(' ')) : trimmed;
        boolean stay = head.equals("achat") || head.equals("time") || head.equals("weather") || head.equals("gamemode")
                || head.equals("at") || head.equals("server") || head.equals("asktp") || head.equals("tppos")
                || head.equals("effect") || head.equals("attribute") || head.equals("noclip")
                || trimmed.startsWith("warp set") || trimmed.startsWith("warp del") || trimmed.startsWith("warp list");
        String note = toastFor(trimmed);
        if (!note.isBlank()) {
            toast(note + (name().isBlank() ? "" : " · " + name()));
        }
        if (!stay && !remoteServer().isBlank()) {
            trimmed = "at " + remoteServer() + " " + trimmed;
        }
        ExfaClient.command(minecraft, trimmed);
    }

    private String activeServer() {
        return itemServer.isBlank() ? ListedPlayers.here() : itemServer;
    }

    private String remoteServer() {
        String active = activeServer();
        if (active.isBlank() || active.equalsIgnoreCase(ListedPlayers.here())) {
            return "";
        }
        return active;
    }

    private boolean clickServer(double mouseX, int design) {
        if (design < inventoryTop() || design > inventoryTop() + rowH()) {
            return false;
        }
        int cursor = contentLeft();
        int local = (int) mouseX - ox(contentLeft());
        for (String server : ListedPlayers.servers()) {
            int width = Math.max(52, ExfaText.width(server) + 16);
            if (local >= cursor - contentLeft() && local <= cursor - contentLeft() + width) {
                itemServer = server;
                Inspection.request(name(), enderView, selfEnder, remoteServer());
                return true;
            }
            cursor += width + 4;
        }
        return false;
    }

    private void teleportCoords() {
        if (minecraft == null) {
            return;
        }
        if (name().isBlank()) {
            toast("Выберите игрока");
            return;
        }
        String[] parts = coordText.trim().replace(',', ' ').split("\\s+");
        if (parts.length < 3 || parts[0].isBlank()) {
            toast("Нужны x y z");
            return;
        }
        String line = "tppos " + name() + " " + parts[0] + " " + parts[1] + " " + parts[2];
        if (!remoteServer().isBlank()) {
            line = "at " + remoteServer() + " " + line;
        }
        ExfaClient.command(minecraft, line);
        toast("Телепорт · " + name());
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
            case WORLD -> 10 * (row + 4);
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
        drawSettingsButton(graphics, left, sy(textColorY()), width, "Цвет текста");
        drawSettingsButton(graphics, left, sy(resetButtonY()), width, "Сбросить");
        graphics.disableScissor();
        if (fontOpen) {
            drawFontList(graphics, left, fontY + su(rowH()), width);
        }
    }

    private void drawSettingsButton(GuiGraphics graphics, int x, int y, int width, String label) {
        Paint.surface(graphics, x, y, Math.max(1, width), su(rowH()), 8, false, 1.0F);
        ru.vedamirs.exfa.ui.ButtonIcons.drawLabeled(graphics, label, x, y, Math.max(1, width), su(rowH()), 0xFFF4F7FB);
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
        if (hitSettings(mouseX, mouseY, textColorY(), contentWidth(), rowH())) {
            openPalette(ColorPalette.Target.TEXT);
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

    private int textColorY() {
        return colorButtonsY() + rowH() + gap(8);
    }

    private int resetButtonY() {
        return textColorY() + rowH() + gap(8);
    }

    private void openPalette(ColorPalette.Target target) {
        palette.open(target, this.font);
        var box = palette.hexBox();
        if (box != null && !this.children().contains(box)) {
            addRenderableWidget(box);
        }
    }

    private void blurHex() {
        EditBox box = palette.hexBox();
        if (box == null) {
            return;
        }
        if (getFocused() == box) {
            setFocused(null);
        }
        box.setFocused(false);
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

    private void drawLog(GuiGraphics graphics) {
        int x = ox(contentLeft());
        int y = oy(contentTop());
        int width = su(contentWidth());
        drawChip(graphics, x, y, 120, su(rowH()), "Действия", !chatLog);
        drawChip(graphics, x + 128, y, 140, su(rowH()), "Чат игрока", chatLog);
        drawChip(graphics, x + width - 64, y, 28, su(rowH()), "<", false);
        drawChip(graphics, x + width - 30, y, 28, su(rowH()), ">", false);
        String caption = chatLog ? "Чат " + name() : "Кто, над кем, действие";
        ExfaText.draw(graphics, caption, x, y + su(rowH()) + 6, 0xFFB7C0CE);
        if (!StaffFeed.pageLabel().isBlank()) {
            ExfaText.draw(graphics, StaffFeed.pageLabel(), x + width - ExfaText.width(StaffFeed.pageLabel()), y + su(rowH()) + 6, 0xFF8E98A8);
        }
        int top = y + su(rowH()) + ExfaText.lineHeight() + 12;
        int bottom = oy(panelHeight - pad());
        graphics.enableScissor(x, top, x + width, Math.max(top + 1, bottom));
        int row = chatLog ? ExfaText.lineHeight() + 3 : ExfaText.lineHeight() * 2 + 14;
        List<String> lines = StaffFeed.lines();
        int maxScroll = Math.max(0, lines.size() * row - Math.max(1, bottom - top));
        logScroll = Math.min(logScroll, maxScroll);
        for (int i = 0; i < lines.size(); i++) {
            int lineY = top + i * row - logScroll;
            if (lineY + row < top || lineY > bottom) {
                continue;
            }
            if (chatLog) {
                ExfaText.draw(graphics, lines.get(i), x, lineY, 0xFFF4F7FB);
            } else {
                drawActionCard(graphics, x, lineY, width, lines.get(i));
            }
        }
        if (lines.isEmpty()) {
            String empty = chatLog
                    ? "Сообщений пока нет. Они пишутся, когда игрок пишет в чат."
                    : "Записей нет";
            ExfaText.draw(graphics, empty, x, top, 0xFF8E98A8);
        }
        graphics.disableScissor();
    }

    private void drawPanelMap(GuiGraphics graphics) {
        int x = ox(contentLeft());
        int y = oy(contentTop());
        int width = su(contentWidth());
        int height = Math.max(20, oy(panelHeight - pad()) - y);
        ru.vedamirs.exfa.map.TerrainView.render(graphics, x, y, width, height);
    }

    private boolean clickPanelMap(double mouseX, double mouseY, int button) {
        int x = ox(contentLeft());
        int y = oy(contentTop());
        int width = su(contentWidth());
        int height = Math.max(20, oy(panelHeight - pad()) - y);
        boolean hit = ru.vedamirs.exfa.map.TerrainView.click(minecraft, mouseX, mouseY, button, x, y, width, height);
        String profile = ru.vedamirs.exfa.map.TerrainView.takeProfile();
        if (!profile.isBlank()) {
            selectedName = profile;
            page = Page.PLAYER;
            rebuildWidgets();
        }
        return hit;
    }

    private boolean dragPanelMap(double mouseX, double mouseY, double dragX, double dragY) {
        int x = ox(contentLeft());
        int y = oy(contentTop());
        int width = su(contentWidth());
        int height = Math.max(20, oy(panelHeight - pad()) - y);
        return ru.vedamirs.exfa.map.TerrainView.drag(mouseX, mouseY, dragX, dragY, x, y, width, height);
    }

    private boolean scrollPanelMap(double mouseX, double mouseY, double scrollY) {
        int x = ox(contentLeft());
        int y = oy(contentTop());
        int width = su(contentWidth());
        int height = Math.max(20, oy(panelHeight - pad()) - y);
        return ru.vedamirs.exfa.map.TerrainView.scroll(mouseX, mouseY, scrollY, x, y, width, height);
    }

    private void drawAdmin(GuiGraphics graphics) {
        int x = ox(contentLeft());
        int y = oy(contentTop());
        int width = su(contentWidth());
        ExfaText.draw(graphics, "Админ-чат. В общий чат не попадает.", x, y, 0xFFB7C0CE);
        drawChip(graphics, x + width - 64, y, 28, su(rowH()), "<", false);
        drawChip(graphics, x + width - 30, y, 28, su(rowH()), ">", false);
        if (!StaffFeed.pageLabel().isBlank()) {
            ExfaText.draw(graphics, StaffFeed.pageLabel(), x, y + su(rowH()) + 4, 0xFF8E98A8);
        }
        int top = y + su(rowH()) + ExfaText.lineHeight() + 10;
        int bottom = oy(panelHeight - pad() - rowH() - gap(6));
        graphics.enableScissor(x, top, x + width, Math.max(top + 1, bottom));
        int row = ExfaText.lineHeight() * 3 + 18;
        List<String> lines = new ArrayList<>(StaffFeed.lines());
        lines.sort(String::compareTo);
        int area = Math.max(1, bottom - top);
        int contentH = lines.size() * row;
        int maxScroll = Math.max(0, contentH - area);
        if (adminStickBottom) {
            logScroll = maxScroll;
        } else {
            logScroll = Math.min(logScroll, maxScroll);
        }
        int origin = contentH <= area ? bottom - contentH : top - logScroll;
        for (int i = 0; i < lines.size(); i++) {
            int lineY = origin + i * row;
            if (lineY + row < top || lineY > bottom) {
                continue;
            }
            drawAdminCard(graphics, x, lineY, width - 4, lines.get(i));
        }
        if (lines.isEmpty()) {
            ExfaText.draw(graphics, "Сообщений пока нет", x, bottom - ExfaText.lineHeight() - 4, 0xFF8E98A8);
        }
        graphics.disableScissor();
        drawChip(graphics, x + width - 88, oy(panelHeight - pad() - rowH()), 84, su(rowH()), "Отправить", false);
    }

    private void drawCore(GuiGraphics graphics) {
        int x = ox(contentLeft());
        int y = oy(contentTop());
        ExfaText.draw(graphics, "CoreProtect: игрок слева, время и радиус", x + 180, y + 4, 0xFFB7C0CE);
        int buttons = y + su(rowH()) + su(gap(8));
        drawChip(graphics, x, buttons, 110, su(rowH()), "Поиск", false);
        drawChip(graphics, x + 118, buttons, 110, su(rowH()), "Откат", false);
        int top = buttons + su(rowH()) + 8;
        int bottom = oy(panelHeight - pad());
        int width = su(contentWidth());
        graphics.enableScissor(x, top, x + width, Math.max(top + 1, bottom));
        int row = ExfaText.lineHeight() + 3;
        List<String> lines = StaffFeed.lines();
        int maxScroll = Math.max(0, lines.size() * row - Math.max(1, bottom - top));
        logScroll = Math.min(logScroll, maxScroll);
        for (int i = 0; i < lines.size(); i++) {
            int lineY = top + i * row - logScroll;
            if (lineY + row < top || lineY > bottom) {
                continue;
            }
            ExfaText.draw(graphics, lines.get(i), x, lineY, 0xFFF4F7FB);
        }
        if (lines.isEmpty()) {
            ExfaText.draw(graphics, "Нажмите поиск или откат. Если плагина нет, появится сообщение.", x, top, 0xFF8E98A8);
        }
        graphics.disableScissor();
    }

    private boolean clickFeed(double mouseX, double mouseY) {
        if (!overPlayerPage(mouseX, mouseY)) {
            return false;
        }
        int x = ox(contentLeft());
        int y = oy(contentTop());
        int width = su(contentWidth());
        if (page == Page.LOG) {
            if (mouseY >= y && mouseY <= y + su(rowH())) {
                if (mouseX >= x && mouseX <= x + 120) {
                    chatLog = false;
                    logScroll = 0;
                    StaffFeed.requestLog(logPage + 1);
                    return true;
                }
                if (mouseX >= x + 128 && mouseX <= x + 268) {
                    chatLog = true;
                    logScroll = 0;
                    StaffFeed.requestChat(name(), chatPage + 1);
                    return true;
                }
                if (mouseX >= x + width - 64 && mouseX <= x + width - 36) {
                    turnFeed(-1);
                    return true;
                }
                if (mouseX >= x + width - 30 && mouseX <= x + width) {
                    turnFeed(1);
                    return true;
                }
            }
            return false;
        }
        if (page == Page.ADMIN) {
            if (mouseY >= y && mouseY <= y + su(rowH())) {
                if (mouseX >= x + width - 64 && mouseX <= x + width - 36) {
                    adminPage = Math.max(0, adminPage - 1);
                    adminStickBottom = true;
                    StaffFeed.requestAdmin(adminPage + 1);
                    return true;
                }
                if (mouseX >= x + width - 30 && mouseX <= x + width) {
                    adminPage++;
                    adminStickBottom = true;
                    StaffFeed.requestAdmin(adminPage + 1);
                    return true;
                }
            }
            int sendY = oy(panelHeight - pad() - rowH());
            if (mouseY >= sendY && mouseY <= sendY + su(rowH()) && mouseX >= x + width - 88 && mouseX <= x + width - 4) {
                if (!adminChatText.isBlank()) {
                    ExfaClient.command(minecraft, "achat " + adminChatText);
                    adminChatText = "";
                    if (adminChat != null) {
                        adminChat.setValue("");
                    }
                    adminPage = 0;
                    adminStickBottom = true;
                    StaffFeed.requestAdmin(1);
                }
                return true;
            }
            return false;
        }
        if (page != Page.CORE) {
            return false;
        }
        int buttons = y + su(rowH()) + su(gap(8));
        if (mouseY < buttons || mouseY > buttons + su(rowH())) {
            return false;
        }
        if (mouseX >= x && mouseX <= x + 110) {
            askCore(false);
            return true;
        }
        if (mouseX >= x + 118 && mouseX <= x + 228) {
            askCore(true);
            return true;
        }
        return false;
    }

    private void turnFeed(int delta) {
        if (chatLog) {
            chatPage = Math.max(0, chatPage + delta);
            StaffFeed.requestChat(name(), chatPage + 1);
        } else {
            logPage = Math.max(0, logPage + delta);
            StaffFeed.requestLog(logPage + 1);
        }
        logScroll = 0;
    }

    private void askCore(boolean rollback) {
        int seconds = 3600;
        int radius = 0;
        try {
            if (!coreSeconds.isBlank()) {
                seconds = Integer.parseInt(coreSeconds.trim());
            }
            if (!coreRadius.isBlank()) {
                radius = Integer.parseInt(coreRadius.trim());
            }
        } catch (NumberFormatException exception) {
            return;
        }
        logScroll = 0;
        StaffFeed.requestCore(rollback, name(), seconds, radius);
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

    private String toastWho = "";

    private void toast(String text) {
        if (text == null || text.isBlank()) {
            return;
        }
        String me = minecraft != null && minecraft.player != null ? minecraft.player.getGameProfile().name() : "";
        toast = me.isBlank() ? "EXFA" : me;
        toastWho = text;
        toastTicks = 200;
    }

    private void drawToast(GuiGraphics graphics) {
        if (toastTicks <= 0 || toast.isBlank()) {
            return;
        }
        int width = 280;
        int height = 78;
        int x = this.width - width - 10;
        int y = this.height - height - 10;
        if (!GradientFill.plate(graphics, x, y, width, height, 12, GradientStyle.Target.WINDOW)) {
            Paint.surface(graphics, x, y, width, height, 12, false, 0.96F);
        }
        ExfaText.draw(graphics, "EXFA", x + 12, y + 8, 0xFFFF8AD4);
        ExfaText.draw(graphics, toast, x + 12, y + 8 + ExfaText.lineHeight(), 0xFFF4F7FB);
        ExfaText.draw(graphics, toastWho, x + 12, y + 10 + ExfaText.lineHeight() * 2, 0xFFD5DBE6);
    }

    private String toastFor(String line) {
        String head = line.contains(" ") ? line.substring(0, line.indexOf(' ')) : line;
        return switch (head) {
            case "heal" -> "Вылечил";
            case "feed" -> "Накормил";
            case "god" -> "Переключил бессмертие";
            case "fly" -> "Переключил полёт";
            case "vanish" -> "Скрыл";
            case "stun" -> "Заморозил";
            case "kick" -> "Кикнул";
            case "mute" -> "Заглушил";
            case "warn" -> "Выдал предупреждение";
            case "ban" -> "Забанил";
            case "unban" -> "Снял бан";
            case "server" -> "Отправил на сервер";
            case "tp" -> "Телепортировал";
            case "tphere" -> "Телепортировал к себе";
            case "speed" -> "Изменил скорость";
            case "vital" -> "Изменил игрока";
            case "warp" -> "Варп";
            default -> "";
        };
    }

    private void drawActionCard(GuiGraphics graphics, int x, int y, int width, String raw) {
        String[] parts = raw.split(" \\| ");
        String when = parts.length > 0 ? shortTime(parts[0]) : "";
        String actor = parts.length > 1 ? parts[1] : "";
        String target = parts.length > 2 ? parts[2] : "";
        String action = parts.length > 3 ? parts[3] : raw;
        Paint.surface(graphics, x, y, Math.max(20, width - 4), ExfaText.lineHeight() * 2 + 8, 8, false, 1.0F);
        ExfaText.draw(graphics, actor + " · " + actionTitle(action), x + 8, y + 4, 0xFFF4F7FB);
        ExfaText.draw(graphics, (target.isBlank() ? "" : target + "  ") + when, x + 8, y + 6 + ExfaText.lineHeight(), 0xFFB7C0CE);
    }

    private void drawAdminCard(GuiGraphics graphics, int x, int y, int width, String raw) {
        String[] parts = raw.split(" \\| ", 2);
        String when = parts.length > 0 ? shortTime(parts[0]) : "";
        String rest = parts.length > 1 ? parts[1] : raw;
        String nick = rest;
        String role = "";
        int roleStart = rest.indexOf(" (");
        int roleEnd = rest.indexOf("):");
        if (roleStart > 0 && roleEnd > roleStart) {
            nick = rest.substring(0, roleStart);
            role = rest.substring(roleStart + 2, roleEnd);
        }
        int cardH = ExfaText.lineHeight() * 3 + 12;
        Paint.surface(graphics, x, y, width, cardH, 8, false, 1.0F);
        int face = Math.min(Math.max(12, cardH - 12), 28);
        drawHead(graphics, nick, x + 6, y + (cardH - face) / 2, face);
        int textX = x + face + 12;
        ExfaText.draw(graphics, when, textX, y + 4, 0xFFB7C0CE);
        ExfaText.draw(graphics, nick + (role.isBlank() ? "" : " · " + role), textX, y + 4 + ExfaText.lineHeight(), 0xFFF4F7FB);
        String message = "";
        int colon = rest.indexOf("):");
        if (colon >= 0 && colon + 2 < rest.length()) {
            message = rest.substring(colon + 2).trim();
        }
        if (!message.isBlank()) {
            ExfaText.draw(graphics, message, textX, y + 6 + ExfaText.lineHeight() * 2, 0xFFD5DBE6);
        }
    }

    private static String shortTime(String instant) {
        int t = instant.indexOf('T');
        if (t < 0 || instant.length() < t + 6) {
            return instant;
        }
        String day = instant.substring(0, Math.min(10, t));
        return day + " " + instant.substring(t + 1, Math.min(instant.length(), t + 6));
    }

    private static String actionTitle(String action) {
        String text = action.toLowerCase(java.util.Locale.ROOT);
        if (text.startsWith("heal")) return "Вылечил";
        if (text.startsWith("feed")) return "Накормил";
        if (text.startsWith("god")) return "Переключил бессмертие";
        if (text.startsWith("fly")) return "Переключил полёт";
        if (text.startsWith("vanish")) return "Скрыл";
        if (text.startsWith("stun")) return "Заморозил";
        if (text.startsWith("kick")) return "Кикнул";
        if (text.startsWith("unmute")) return "Снял мут";
        if (text.startsWith("mute")) return "Заглушил";
        if (text.startsWith("unwarn")) return "Удалил предупреждение";
        if (text.startsWith("warn")) return "Выдал предупреждение";
        if (text.startsWith("tempban")) return "Временно забанил";
        if (text.startsWith("unban")) return "Снял бан";
        if (text.startsWith("ban")) return "Забанил";
        if (text.startsWith("tphere")) return "Телепортировал к себе";
        if (text.startsWith("tp")) return "Телепортировал";
        if (text.startsWith("spectate")) return "Начал слежку";
        if (text.startsWith("give")) return "Выдал предмет";
        if (text.startsWith("server")) return "Отправил на сервер";
        if (text.startsWith("warp")) return "Отправил на варп";
        if (text.startsWith("speed")) return "Изменил скорость";
        if (text.startsWith("vital health")) return "Изменил сердца";
        if (text.startsWith("vital food")) return "Изменил голод";
        if (text.startsWith("vital armor")) return "Изменил броню";
        if (text.startsWith("vital effect")) return "Изменил эффект";
        if (text.startsWith("vital attr")) return "Изменил атрибут";
        if (text.startsWith("vital drag")) return "Перенёс предмет";
        if (text.startsWith("vital meta")) return "Изменил предмет";
        return "Действие";
    }

    private void openWarps() {
        listKind = ListKind.WARP;
        listEdit = -1;
        hideListBoxes();
    }

    private void openWarns() {
        listKind = ListKind.WARN;
        listEdit = -1;
        hideListBoxes();
        InspectPayload.send("warns", name());
    }

    private void openEffectsList() {
        listKind = ListKind.EFFECT;
        listEdit = -1;
        hideListBoxes();
    }

    private void openPunish() {
        listKind = ListKind.PUNISH;
        listEdit = -1;
        hideListBoxes();
        InspectPayload.send("punish", name());
    }

    private void hideListBoxes() {
        if (listBox != null) {
            listBox.setY(-1000);
            listBox.setFocused(false);
        }
        if (listBoxB != null) {
            listBoxB.setY(-1000);
            listBoxB.setFocused(false);
        }
    }

    private void drawListWindow(GuiGraphics graphics) {
        if (listKind == ListKind.NONE) {
            return;
        }
        int width = Math.min(420, this.width - 24);
        int height = Math.min(320, this.height - 24);
        int[] place = listPlace(width, height);
        int x = place[0];
        int y = place[1];
        if (!GradientFill.plate(graphics, x, y, width, height, 12, GradientStyle.Target.WINDOW)) {
            Paint.surface(graphics, x, y, width, height, 12, false, 0.98F);
        }
        ExfaText.draw(graphics, listTitle(), x + 12, y + 10, 0xFFF4F7FB);
        ExfaText.draw(graphics, "x", x + width - 16, y + 8, 0xFFF4F7FB);
        java.util.List<String> rows = listRows();
        int top = y + 32;
        int bottom = y + height - (listEdit >= 0 ? 64 : 12);
        graphics.enableScissor(x + 8, top, x + width - 8, Math.max(top + 1, bottom));
        int row = rowH() + 6;
        for (int i = 0; i < rows.size(); i++) {
            int rowY = top + i * row;
            if (rowY + row < top || rowY > bottom) {
                continue;
            }
            Paint.surface(graphics, x + 10, rowY, width - 20, rowH(), 8, listEdit == i, 1.0F);
            String shown = rows.get(i);
            graphics.enableScissor(x + 16, rowY, x + width - 180, rowY + rowH());
            ExfaText.draw(graphics, shown, x + 18, rowY + 4, 0xFFF4F7FB);
            graphics.disableScissor();
            ExfaText.draw(graphics, "Редактировать", x + width - 168, rowY + 4, 0xFFB7C0CE);
            ExfaText.draw(graphics, "Удалить", x + width - 70, rowY + 4, 0xFFFF8AD4);
        }
        if (rows.isEmpty()) {
            ExfaText.draw(graphics, "Пусто", x + 16, top, 0xFF8E98A8);
        }
        graphics.disableScissor();
        if (listEdit >= 0 && listBox != null) {
            listBox.setX(x + 12);
            listBox.setY(y + height - 52);
            listBox.setWidth(listKind == ListKind.EFFECT ? width - 90 : width - 24);
            if (listKind == ListKind.EFFECT && listBoxB != null) {
                listBoxB.setX(x + width - 72);
                listBoxB.setY(y + height - 52);
                listBoxB.setWidth(60);
            } else if (listBoxB != null) {
                listBoxB.setY(-1000);
            }
            ExfaText.draw(graphics, "Сохранить", x + width - 96, y + height - 24, 0xFFF4F7FB);
        }
    }

    private boolean clickListWindow(double mouseX, double mouseY) {
        int width = Math.min(420, this.width - 24);
        int height = Math.min(320, this.height - 24);
        int[] place = listPlace(width, height);
        int x = place[0];
        int y = place[1];
        if (mouseX < x || mouseX > x + width || mouseY < y || mouseY > y + height) {
            listKind = ListKind.NONE;
            listEdit = -1;
            hideListBoxes();
            return true;
        }
        if (mouseX >= x + width - 24 && mouseY <= y + 24) {
            listKind = ListKind.NONE;
            listEdit = -1;
            hideListBoxes();
            return true;
        }
        if (mouseY <= y + 28) {
            listDragging = true;
            return true;
        }
        if (listEdit >= 0 && mouseY >= y + height - 28 && mouseX >= x + width - 110) {
            saveListEdit();
            return true;
        }
        java.util.List<String> rows = listRows();
        int top = y + 32;
        int row = rowH() + 6;
        int index = (int) ((mouseY - top) / row);
        int limit = y + height - (listEdit >= 0 ? 64 : 12);
        if (index >= 0 && index < rows.size() && mouseY < limit) {
            if (mouseX >= x + width - 78) {
                deleteListRow(index);
                return true;
            }
            if (mouseX >= x + width - 176) {
                beginListEdit(index, rows.get(index));
                return true;
            }
        }
        return true;
    }

    private int[] listPlace(int width, int height) {
        int x = listX == Integer.MIN_VALUE ? (this.width - width) / 2 : listX;
        int y = listY == Integer.MIN_VALUE ? (this.height - height) / 2 : listY;
        x = Math.max(0, Math.min(x, Math.max(0, this.width - width)));
        y = Math.max(0, Math.min(y, Math.max(0, this.height - height)));
        listX = x;
        listY = y;
        return new int[] {x, y};
    }

    private String listTitle() {
        return switch (listKind) {
            case WARP -> "Варпы";
            case WARN -> "Предупреждения";
            case EFFECT -> "Эффекты";
            case PUNISH -> "Баны и муты";
            case NONE -> "";
        };
    }

    private java.util.List<String> listRows() {
        return switch (listKind) {
            case WARP -> ListedWarps.get();
            case WARN -> "warns".equals(ListFeed.kind()) ? ListFeed.lines() : java.util.List.of();
            case EFFECT -> Inspection.effects().stream().map(effect -> EffectNames.title(effect.id()) + " " + effect.level() + " " + (effect.seconds() < 0 ? "∞" : effect.seconds() + "с")).toList();
            case PUNISH -> "punish".equals(ListFeed.kind()) ? ListFeed.lines() : java.util.List.of();
            case NONE -> java.util.List.of();
        };
    }

    private void beginListEdit(int index, String row) {
        listEdit = index;
        listKey = row;
        listEditA = row;
        listEditB = "";
        if (listKind == ListKind.WARN && row.contains("|")) {
            listKey = row.substring(0, row.indexOf('|'));
            listEditA = row.substring(row.indexOf('|') + 1);
        } else if (listKind == ListKind.PUNISH && row.startsWith("ban|")) {
            listKey = "ban";
            listEditA = row.substring(4);
        } else if (listKind == ListKind.PUNISH && row.startsWith("mute|")) {
            listKey = "mute";
            listEditA = row.substring(5);
        } else if (listKind == ListKind.EFFECT && index < Inspection.effects().size()) {
            Inspection.Active effect = Inspection.effects().get(index);
            listKey = effect.id();
            listEditA = effect.seconds() < 0 ? "" : Integer.toString(effect.seconds());
            listEditB = Integer.toString(effect.level());
        }
        if (listBox != null) {
            listBox.setValue(listEditA);
            listBox.setFocused(true);
        }
        if (listBoxB != null) {
            listBoxB.setValue(listEditB);
        }
    }

    private void saveListEdit() {
        switch (listKind) {
            case WARP -> send("warp rename " + listKey + " " + listEditA.trim());
            case WARN -> send("warn set " + name() + " " + listKey + " " + listEditA.trim());
            case EFFECT -> {
                if (listEditA.isBlank()) {
                    send("vital effect infinite " + name() + " " + listKey + " " + listEditB);
                } else {
                    send("vital effect give " + name() + " " + listKey + " " + listEditA.trim() + " " + listEditB.trim());
                }
            }
            case PUNISH -> {
                if ("ban".equals(listKey)) {
                    send("ban " + name() + " " + listEditA.trim());
                } else if ("mute".equals(listKey)) {
                    send("mute " + name() + " " + listEditA.trim() + "m");
                }
            }
            case NONE -> {
            }
        }
        toast("Сохранено");
        listEdit = -1;
        hideListBoxes();
    }

    private void deleteListRow(int index) {
        java.util.List<String> rows = listRows();
        if (index < 0 || index >= rows.size()) {
            return;
        }
        String row = rows.get(index);
        switch (listKind) {
            case WARP -> send("warp del " + row);
            case WARN -> {
                int bar = row.indexOf('|');
                send("unwarn " + name() + " " + (bar < 0 ? row : row.substring(0, bar)));
            }
            case EFFECT -> {
                if (index < Inspection.effects().size()) {
                    send("vital effect clear " + name() + " " + Inspection.effects().get(index).id());
                }
            }
            case PUNISH -> {
                if (row.startsWith("ban|")) {
                    send("unban " + name());
                } else if (row.startsWith("mute|")) {
                    send("unmute " + name());
                }
            }
            case NONE -> {
            }
        }
        toast("Удалено");
        listEdit = -1;
        hideListBoxes();
    }
}
