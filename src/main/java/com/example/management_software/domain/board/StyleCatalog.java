package com.example.management_software.domain.board;

import java.util.Map;

public class StyleCatalog {

    private static final Map<StyleKey, CardStyle> CATALOG = Map.ofEntries(
            entry(StyleKind.PRIORITY, "LOW", "Низький", "#6b9e78", "▽"),
            entry(StyleKind.PRIORITY, "MEDIUM", "Середній", "#c99a2e", "◇"),
            entry(StyleKind.PRIORITY, "HIGH", "Високий", "#c4453c", "▲"),
            entry(StyleKind.TYPE, "STORY", "Вимога", "#4a6fa5", "📘"),
            entry(StyleKind.TYPE, "TASK", "Задача", "#5b6770", "✔"),
            entry(StyleKind.TYPE, "BUG", "Помилка", "#b23b3b", "🐞"),
            entry(StyleKind.CATEGORY, "TODO", "Очікує", "#8a94a0", "○"),
            entry(StyleKind.CATEGORY, "IN_PROGRESS", "У роботі", "#3b82c4", "◐"),
            entry(StyleKind.CATEGORY, "IN_REVIEW", "На перевірці", "#a46ad4", "◑"),
            entry(StyleKind.CATEGORY, "DONE", "Завершено", "#3f9b5f", "●"));

    private static Map.Entry<StyleKey, CardStyle> entry(StyleKind kind, String value, String label,
                                                          String color, String icon) {
        String css = kind.name().toLowerCase() + "-" + value.toLowerCase().replace('_', '-');
        return Map.entry(new StyleKey(kind, value), new CardStyle(label, css, color, icon));
    }

    public CardStyle describe(StyleKey key) {
        CardStyle style = CATALOG.get(key);
        if (style == null) throw new IllegalArgumentException("Невідомий стиль " + key);
        return style;
    }
}
