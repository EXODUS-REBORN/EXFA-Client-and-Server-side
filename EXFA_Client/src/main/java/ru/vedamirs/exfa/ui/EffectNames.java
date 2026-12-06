package ru.vedamirs.exfa.ui;

import java.util.List;

public final class EffectNames {
    public record Choice(String id, String title) {
    }

    public static final List<Choice> ALL = List.of(
            choice("speed", "Скорость"),
            choice("slowness", "Медлительность"),
            choice("haste", "Спешка"),
            choice("mining_fatigue", "Усталость"),
            choice("strength", "Сила"),
            choice("instant_health", "Исцеление"),
            choice("instant_damage", "Мгновенный урон"),
            choice("jump_boost", "Прыгучесть"),
            choice("nausea", "Тошнота"),
            choice("regeneration", "Регенерация"),
            choice("resistance", "Сопротивление"),
            choice("fire_resistance", "Огнестойкость"),
            choice("water_breathing", "Подводное дыхание"),
            choice("invisibility", "Невидимость"),
            choice("blindness", "Слепота"),
            choice("night_vision", "Ночное зрение"),
            choice("hunger", "Голод"),
            choice("weakness", "Слабость"),
            choice("poison", "Отравление"),
            choice("wither", "Иссушение"),
            choice("health_boost", "Прилив здоровья"),
            choice("absorption", "Поглощение"),
            choice("saturation", "Насыщение"),
            choice("glowing", "Свечение"),
            choice("levitation", "Левитация"),
            choice("luck", "Удача"),
            choice("unluck", "Неудача"),
            choice("slow_falling", "Плавное падение"),
            choice("conduit_power", "Сила кондуита"),
            choice("dolphins_grace", "Грация дельфина"),
            choice("darkness", "Тьма"),
            choice("wind_charged", "Заряд ветра"),
            choice("weaving", "Плетение"),
            choice("oozing", "Слизь"),
            choice("infested", "Заражение")
    );

    private EffectNames() {
    }

    public static String title(String id) {
        for (Choice choice : ALL) {
            if (choice.id.equals(id)) {
                return choice.title;
            }
        }
        return id;
    }

    private static Choice choice(String id, String title) {
        return new Choice(id, title);
    }
}
