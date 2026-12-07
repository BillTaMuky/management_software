package com.example.management_software.domain.board;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Flyweight: один незмінний CardStyle на кожне значення, незалежно від кількості карток. */
public class CardStyleFactory {

    private final Map<StyleKey, CardStyle> pool = new ConcurrentHashMap<>();
    private final StyleCatalog catalog;

    public CardStyleFactory(StyleCatalog catalog) {
        this.catalog = catalog;
    }

    public CardStyle get(StyleKind kind, String value) {
        return pool.computeIfAbsent(new StyleKey(kind, value), catalog::describe);
    }

    public CardStyle get(StyleKind kind, Enum<?> value) {
        return get(kind, value.name());
    }

    public int size() {
        return pool.size();
    }
}
