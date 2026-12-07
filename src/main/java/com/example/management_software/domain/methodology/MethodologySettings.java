package com.example.management_software.domain.methodology;

import java.util.Map;

public record MethodologySettings(Map<String, Integer> wipLimits) {

    public static final MethodologySettings NONE = new MethodologySettings(Map.of());

    public MethodologySettings {
        wipLimits = Map.copyOf(wipLimits);
        wipLimits.forEach((column, limit) -> {
            if (limit <= 0) {
                throw new IllegalArgumentException("WIP-ліміт колонки «" + column + "» має бути додатним");
            }
        });
    }

    public Integer wipLimit(String column) {
        return wipLimits.get(column);
    }
}
