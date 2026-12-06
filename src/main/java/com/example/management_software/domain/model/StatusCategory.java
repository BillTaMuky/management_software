package com.example.management_software.domain.model;

/**
 * Спільна для всіх методологій категорія статусу. Саме за нею задачі переносяться в колонки
 * нової дошки при зміні методології, бо назви колонок у різних методологіях різні.
 */
public enum StatusCategory {
    TODO, IN_PROGRESS, IN_REVIEW, DONE
}
