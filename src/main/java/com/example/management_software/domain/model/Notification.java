package com.example.management_software.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * Збережене сповіщення, яке користувач бачить у системі. Це запис для каналу «в застосунку»;
 * лист на пошту відправляє окремий канал і в цю таблицю нічого не пише. Не плутати з абстракцією
 * сповіщення з патерна Bridge у пакеті domain.notification - та лише формує і доставляє подію.
 */
@Entity
@Table(name = "notifications")
public class Notification extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User recipient;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "task_id")
    private Task task;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, length = 20)
    private NotificationEventType eventType;

    @Column(nullable = false)
    private String message;

    @Column(name = "is_read", nullable = false)
    private boolean read;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected Notification() {
    }

    public Notification(User recipient, Task task, NotificationEventType eventType, String message) {
        this.recipient = recipient;
        this.task = task;
        this.eventType = eventType;
        this.message = message;
    }

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
    }

    public void markRead() {
        read = true;
    }

    public User getRecipient() {
        return recipient;
    }

    public Task getTask() {
        return task;
    }

    public NotificationEventType getEventType() {
        return eventType;
    }

    public String getMessage() {
        return message;
    }

    public boolean isRead() {
        return read;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
