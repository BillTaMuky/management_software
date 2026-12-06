package com.example.management_software.domain.model;

/**
 * Фази RUP у порядку проходження. Метод next() повертає фазу, у яку проєкт переходить після
 * завершення поточної, або null для Transition - останньої фази.
 */
public enum RupPhase {
    INCEPTION, ELABORATION, CONSTRUCTION, TRANSITION;

    public RupPhase next() {
        RupPhase[] all = values();
        return ordinal() + 1 < all.length ? all[ordinal() + 1] : null;
    }
}
