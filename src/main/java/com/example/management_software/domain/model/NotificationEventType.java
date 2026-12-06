package com.example.management_software.domain.model;

/**
 * Подія, про яку сповіщається користувач. Канал доставки від типу події не залежить (Bridge).
 */
public enum NotificationEventType {
    TASK_ASSIGNED, STATUS_CHANGED, COMMENT_ADDED
}
