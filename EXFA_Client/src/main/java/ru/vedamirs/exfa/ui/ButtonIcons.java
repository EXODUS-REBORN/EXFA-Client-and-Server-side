package ru.vedamirs.exfa.ui;

import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import ru.vedamirs.exfa.render.ExfaText;
import ru.vedamirs.exfa.render.VectorGraphics;

public final class ButtonIcons {
    private ButtonIcons() {
    }

    public static void drawLabeled(GuiGraphics graphics, String label, int x, int y, int width, int height, int color) {
        String svg = of(label);
        int icon = svg == null || width < 34 || height < 12 ? 0 : Math.max(8, Math.min(height - 4, 14));
        int gap = icon > 0 ? 4 : 0;
        int textWidth = ExfaText.width(label);
        int total = icon + gap + textWidth;
        int start = x + Math.max(4, (width - total) / 2);
        if (start + total > x + width - 3) {
            start = x + 4;
        }
        if (icon > 0) {
            VectorGraphics.drawSVG(graphics, svg, start, y + (height - icon) / 2.0F, icon, icon, color);
        }
        int textX = icon > 0 ? start + icon + gap : x + (width - textWidth) / 2;
        int textY = y + (height - ExfaText.lineHeight()) / 2;
        if (width > 16 && height > 4) {
            graphics.enableScissor(x + 2, y, x + width - 2, y + height);
            ExfaText.draw(graphics, label, textX, textY, color);
            graphics.disableScissor();
        } else {
            ExfaText.draw(graphics, label, textX, textY, color);
        }
    }

    public static int pad(String label) {
        return of(label) == null ? 0 : 18;
    }

    public static String of(String label) {
        if (label == null || label.isBlank()) {
            return null;
        }
        String text = label.toLowerCase(Locale.ROOT);
        if (text.length() <= 2 && !text.equals("+") && !text.equals("<") && !text.equals(">")) {
            return null;
        }
        if (text.startsWith("онлайн") || text.startsWith("online")) {
            return ONLINE;
        }
        if (text.startsWith("все") || text.equals("all")) {
            return LIST;
        }
        if (text.startsWith("авто-вход") || text.startsWith("auto")) {
            return CHECK;
        }
        if (text.contains("профил") || text.contains("profile")) {
            return PERSON;
        }
        if (text.contains("на сайте") || text.contains("on the site")) {
            return GLOBE;
        }
        if (text.contains("инвентар") || text.contains("inventory") || text.equals("эндер") || text.contains("ender")) {
            return text.contains("эндер") || text.contains("ender") ? ENDER : CHEST;
        }
        if (text.startsWith("выживание") || text.startsWith("survival")) {
            return SWORD;
        }
        if (text.startsWith("креатив") || text.startsWith("creative")) {
            return CUBE;
        }
        if (text.startsWith("наблюдение") || text.startsWith("spectator") || text.equals("слежка")) {
            return EYE;
        }
        if (text.contains("панель") || text.contains("panel") || text.startsWith("объём панели")) {
            return CUBE;
        }
        if (text.startsWith("объём колеса")) {
            return EYE;
        }
        if (text.contains("vedamirs") || text.contains("сайт") || text.contains("site")) {
            return HOME;
        }
        if (text.startsWith("полёт") || text.startsWith("полет") || text.startsWith("flight")) {
            return UP;
        }
        if (text.startsWith("ходьба")) {
            return WALK;
        }
        if (text.startsWith("цвет текста") || text.startsWith("text")) {
            return PALETTE;
        }
        return switch (text) {
            case "игрок" -> PERSON;
            case "наказания" -> WARN;
            case "мир" -> GLOBE;
            case "массово" -> USERS;
            case "настройки" -> GEAR;
            case "логи" -> LIST;
            case "админ" -> CHAT;
            case "core" -> UNDO;
            case "снять варн" -> CHECK;
            case "откат" -> UNDO;
            case "поиск" -> EYE;
            case "отправить" -> CHAT;
            case "к нему" -> ARROW_RIGHT;
            case "к себе" -> ARROW_LEFT;
            case "вылечить" -> HEART;
            case "накормить" -> APPLE;
            case "бог" -> SHIELD;
            case "полёт", "полет" -> UP;
            case "скрыть" -> HIDDEN;
            case "назад" -> BACK;
            case "мут" -> MUTE;
            case "снять мут" -> SOUND;
            case "варн" -> WARN;
            case "история" -> CLOCK;
            case "временный бан" -> HOURGLASS;
            case "снять бан" -> CHECK_CIRCLE;
            case "бан" -> BAN;
            case "стан" -> PAUSE;
            case "кик" -> DOOR;
            case "чат" -> CHAT;
            case "выдать" -> GIFT;
            case "на сервер" -> SERVER;
            case "на варп" -> PIN;
            case "создать варп" -> PIN_PLUS;
            case "удалить варп" -> PIN_X;
            case "список варпов" -> LIST;
            case "день", "ясно" -> SUN;
            case "рассвет" -> DAWN;
            case "вечер" -> DUSK;
            case "ночь" -> MOON;
            case "дождь" -> RAIN;
            case "гроза" -> BOLT;
            case "ходьба" -> WALK;
            case "цвет панели" -> PALETTE;
            case "цвет колеса" -> WHEEL;
            case "цвет текста" -> PALETTE;
            case "сбросить" -> RESET;
            case "+" -> PLUS;
            case "<" -> CHEVRON_LEFT;
            case ">" -> CHEVRON_RIGHT;
            default -> null;
        };
    }

    private static final String PERSON = svg("<circle cx=\"12\" cy=\"8\" r=\"3\"/><path d=\"M6 20 L6 16 Q6 12 12 12 Q18 12 18 16 L18 20\"/>");
    private static final String USERS = svg("<circle cx=\"9\" cy=\"8\" r=\"3\"/><circle cx=\"16\" cy=\"9\" r=\"2\"/><path d=\"M3 19 Q3 14 9 14 Q15 14 15 19\"/><path d=\"M14 19 Q14 15 17 15 Q21 15 21 19\"/>");
    private static final String GEAR = svg("<circle cx=\"12\" cy=\"12\" r=\"3\"/><path d=\"M12 3 L12 6\"/><path d=\"M12 18 L12 21\"/><path d=\"M3 12 L6 12\"/><path d=\"M18 12 L21 12\"/><path d=\"M5 5 L8 8\"/><path d=\"M16 16 L19 19\"/><path d=\"M19 5 L16 8\"/><path d=\"M8 16 L5 19\"/>");
    private static final String GLOBE = svg("<circle cx=\"12\" cy=\"12\" r=\"8\"/><path d=\"M4 12 L20 12\"/><path d=\"M12 4 L12 20\"/><path d=\"M7 7 Q12 10 17 7\"/><path d=\"M7 17 Q12 14 17 17\"/>");
    private static final String WARN = svg("<path d=\"M12 3 L22 20 L2 20 Z\"/><path d=\"M12 9 L12 14\"/><circle cx=\"12\" cy=\"17\" r=\"1\"/>");
    private static final String ARROW_RIGHT = svg("<path d=\"M4 12 L18 12\"/><path d=\"M13 7 L19 12 L13 17\"/>");
    private static final String ARROW_LEFT = svg("<path d=\"M20 12 L6 12\"/><path d=\"M11 7 L5 12 L11 17\"/>");
    private static final String HEART = svg("<path d=\"M12 20 L5 13 Q3 9 6 7 Q9 5 12 8 Q15 5 18 7 Q21 9 19 13 Z\"/>");
    private static final String APPLE = svg("<circle cx=\"12\" cy=\"14\" r=\"6\"/><path d=\"M12 8 L12 4\"/><path d=\"M12 5 Q16 3 17 7\"/>");
    private static final String SHIELD = svg("<path d=\"M12 3 L20 7 L20 12 Q20 19 12 22 Q4 19 4 12 L4 7 Z\"/><path d=\"M8 12 L11 15 L16 9\"/>");
    private static final String WING = svg("<path d=\"M12 20 L12 6\"/><path d=\"M6 11 L12 4 L18 11\"/>");
    private static final String UP = WING;
    private static final String EYE = svg("<path d=\"M2 12 Q12 5 22 12 Q12 19 2 12\"/><circle cx=\"12\" cy=\"12\" r=\"3\"/>");
    private static final String EYE_OFF = svg("<circle cx=\"12\" cy=\"8\" r=\"3\"/><path d=\"M5 20 Q5 13 12 13 Q19 13 19 20\"/><path d=\"M4 20 L20 4\"/>");
    private static final String HIDDEN = EYE_OFF;
    private static final String BACK = svg("<path d=\"M9 7 L4 12 L9 17\"/><path d=\"M4 12 L15 12 Q20 12 20 17 L20 19\"/>");
    private static final String MUTE = svg("<path d=\"M4 9 L4 15 L8 15 L14 20 L14 4 L8 9 Z\"/><path d=\"M17 9 L22 15\"/><path d=\"M22 9 L17 15\"/>");
    private static final String SOUND = svg("<path d=\"M4 9 L4 15 L8 15 L14 20 L14 4 L8 9 Z\"/><path d=\"M17 9 Q21 12 17 15\"/><path d=\"M19 6 Q24 12 19 18\"/>");
    private static final String CLOCK = svg("<circle cx=\"12\" cy=\"12\" r=\"8\"/><path d=\"M12 7 L12 12 L16 15\"/>");
    private static final String CLOCK_BAN = svg("<path d=\"M7 4 L17 4\"/><path d=\"M7 20 L17 20\"/><path d=\"M8 4 L12 12 L16 4\"/><path d=\"M8 20 L12 12 L16 20\"/>");
    private static final String HOURGLASS = CLOCK_BAN;
    private static final String CHECK_CIRCLE = svg("<circle cx=\"12\" cy=\"12\" r=\"8\"/><path d=\"M8 12 L11 15 L16 9\"/>");
    private static final String BAN = svg("<circle cx=\"12\" cy=\"12\" r=\"8\"/><path d=\"M7 17 L17 7\"/>");
    private static final String PAUSE = svg("<rect x=\"6\" y=\"5\" width=\"4\" height=\"14\" rx=\"1\"/><rect x=\"14\" y=\"5\" width=\"4\" height=\"14\" rx=\"1\"/>");
    private static final String DOOR = svg("<path d=\"M5 4 L5 20 L15 20 L15 4 Z\"/><path d=\"M14 12 L21 12\"/><path d=\"M18 9 L21 12 L18 15\"/>");
    private static final String CHAT = svg("<path d=\"M4 5 L20 5 L20 15 L13 15 L8 20 L8 15 L4 15 Z\"/>");
    private static final String CHEST = svg("<path d=\"M4 9 L20 9 L20 20 L4 20 Z\"/><path d=\"M4 9 L4 7 Q4 4 12 4 Q20 4 20 7 L20 9\"/><path d=\"M4 14 L20 14\"/><rect x=\"10\" y=\"11\" width=\"4\" height=\"3\" rx=\"1\"/>");
    private static final String ENDER = svg("<rect x=\"4\" y=\"6\" width=\"16\" height=\"14\" rx=\"1\"/><path d=\"M4 11 L20 11\"/><circle cx=\"12\" cy=\"15\" r=\"2\"/>");
    private static final String GIFT = svg("<rect x=\"4\" y=\"10\" width=\"16\" height=\"10\" rx=\"1\"/><path d=\"M12 10 L12 20\"/><path d=\"M4 14 L20 14\"/><path d=\"M12 10 Q8 4 6 8 Q10 11 12 10\"/><path d=\"M12 10 Q16 4 18 8 Q14 11 12 10\"/>");
    private static final String SERVER = svg("<rect x=\"4\" y=\"4\" width=\"16\" height=\"6\" rx=\"1\"/><rect x=\"4\" y=\"14\" width=\"16\" height=\"6\" rx=\"1\"/><circle cx=\"8\" cy=\"7\" r=\"1\"/><circle cx=\"8\" cy=\"17\" r=\"1\"/>");
    private static final String PIN = svg("<path d=\"M12 21 Q5 14 5 9 Q5 4 12 4 Q19 4 19 9 Q19 14 12 21\"/><circle cx=\"12\" cy=\"9\" r=\"2\"/>");
    private static final String PIN_PLUS = svg("<path d=\"M12 21 Q6 15 6 10 Q6 5 12 5 Q18 5 18 10 Q18 15 12 21\"/><path d=\"M12 8 L12 14\"/><path d=\"M9 11 L15 11\"/>");
    private static final String PIN_X = svg("<path d=\"M12 21 Q6 15 6 10 Q6 5 12 5 Q18 5 18 10 Q18 15 12 21\"/><path d=\"M9 8 L15 14\"/><path d=\"M15 8 L9 14\"/>");
    private static final String LIST = svg("<path d=\"M8 6 L20 6\"/><path d=\"M8 12 L20 12\"/><path d=\"M8 18 L20 18\"/><circle cx=\"4\" cy=\"6\" r=\"1\"/><circle cx=\"4\" cy=\"12\" r=\"1\"/><circle cx=\"4\" cy=\"18\" r=\"1\"/>");
    private static final String SUN = svg("<circle cx=\"12\" cy=\"12\" r=\"4\"/><path d=\"M12 2 L12 6\"/><path d=\"M12 18 L12 22\"/><path d=\"M2 12 L6 12\"/><path d=\"M18 12 L22 12\"/><path d=\"M5 5 L8 8\"/><path d=\"M16 16 L19 19\"/><path d=\"M19 5 L16 8\"/><path d=\"M8 16 L5 19\"/>");
    private static final String DAWN = svg("<path d=\"M3 17 L21 17\"/><path d=\"M5 21 L19 21\"/><path d=\"M7 17 Q7 10 12 10 Q17 10 17 17\"/><path d=\"M12 3 L12 7\"/>");
    private static final String DUSK = svg("<path d=\"M3 16 L21 16\"/><path d=\"M8 16 Q8 11 12 11 Q16 11 16 16\"/><path d=\"M5 20 L19 20\"/>");
    private static final String MOON = svg("<path d=\"M15 4 Q8 6 8 13 Q8 20 15 21 Q10 18 10 12 Q10 7 15 4\"/>");
    private static final String RAIN = svg("<path d=\"M6 15 Q6 10 11 10 Q12 6 17 8 Q21 9 20 14 Q16 16 6 15\"/><path d=\"M8 18 L7 21\"/><path d=\"M12 18 L11 21\"/><path d=\"M16 18 L15 21\"/>");
    private static final String BOLT = svg("<path d=\"M13 2 L6 13 L11 13 L9 22 L18 10 L13 10 Z\"/>");
    private static final String WALK = svg("<circle cx=\"13\" cy=\"5\" r=\"2\"/><path d=\"M9 22 L11 14 L8 11 L12 8 L16 11 L14 15 L16 22\"/><path d=\"M8 12 L5 15\"/>");
    private static final String PALETTE = svg("<circle cx=\"8\" cy=\"8\" r=\"3\"/><circle cx=\"16\" cy=\"9\" r=\"3\"/><circle cx=\"9\" cy=\"16\" r=\"3\"/><circle cx=\"16\" cy=\"16\" r=\"2\"/>");
    private static final String WHEEL = svg("<circle cx=\"12\" cy=\"12\" r=\"8\"/><path d=\"M12 4 L12 12 L18 8\"/>");
    private static final String RESET = svg("<path d=\"M19 12 Q19 6 12 6 Q7 6 5 10\"/><path d=\"M8 3 L4 8 L9 9\"/><path d=\"M5 12 Q5 18 12 18 Q17 18 19 14\"/><path d=\"M16 21 L20 16 L15 15\"/>");
    private static final String UNDO = svg("<path d=\"M9 8 L4 12 L9 16\"/><path d=\"M4 12 L14 12 Q20 12 20 7\"/>");
    private static final String CUBE = svg("<path d=\"M4 8 L12 4 L20 8 L12 12 Z\"/><path d=\"M4 8 L4 16 L12 20 L12 12\"/><path d=\"M20 8 L20 16 L12 20\"/>");
    private static final String SWORD = svg("<path d=\"M14 3 L21 10\"/><path d=\"M13 6 L18 11\"/><path d=\"M4 20 L11 13\"/><path d=\"M3 16 L8 21\"/><path d=\"M6 14 L10 18\"/>");
    private static final String HOME = svg("<path d=\"M4 11 L12 4 L20 11\"/><path d=\"M7 10 L7 20 L17 20 L17 10\"/>");
    private static final String CHECK = svg("<path d=\"M5 12 L10 17 L19 7\"/>");
    private static final String ONLINE = svg("<circle cx=\"12\" cy=\"12\" r=\"6\"/><path d=\"M9 12 L11 14 L15 9\"/>");
    private static final String PLUS = svg("<path d=\"M12 5 L12 19\"/><path d=\"M5 12 L19 12\"/>");
    private static final String CHEVRON_LEFT = svg("<path d=\"M15 5 L8 12 L15 19\"/>");
    private static final String CHEVRON_RIGHT = svg("<path d=\"M9 5 L16 12 L9 19\"/>");

    private static String svg(String body) {
        return "<svg viewBox=\"0 0 24 24\">" + body + "</svg>";
    }
}
