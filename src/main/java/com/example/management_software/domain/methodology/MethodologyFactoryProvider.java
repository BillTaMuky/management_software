package com.example.management_software.domain.methodology;

import com.example.management_software.domain.model.Methodology;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class MethodologyFactoryProvider {

    private final Map<Methodology, MethodologyFactory> factories = new EnumMap<>(Methodology.class);

    public MethodologyFactoryProvider(List<MethodologyFactory> all) {
        for (MethodologyFactory f : all) {
            if (factories.put(f.methodology(), f) != null) {
                throw new IllegalStateException("Дві фабрики для " + f.methodology());
            }
        }
    }

    public MethodologyFactory get(Methodology methodology) {
        MethodologyFactory f = factories.get(methodology);
        if (f == null) throw new IllegalArgumentException("Немає фабрики для " + methodology);
        return f;
    }
}
