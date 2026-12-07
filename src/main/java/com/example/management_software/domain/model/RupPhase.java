package com.example.management_software.domain.model;

public enum RupPhase {
    INCEPTION, ELABORATION, CONSTRUCTION, TRANSITION;

    public RupPhase next() {
        RupPhase[] all = values();
        return ordinal() + 1 < all.length ? all[ordinal() + 1] : null;
    }
}
