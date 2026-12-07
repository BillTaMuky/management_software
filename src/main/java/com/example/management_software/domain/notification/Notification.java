package com.example.management_software.domain.notification;

import com.example.management_software.domain.model.NotificationEventType;
import com.example.management_software.domain.model.Task;
import com.example.management_software.domain.model.User;

/** Абстракція патерна Bridge; доставку виконує NotificationChannel. */
public abstract class Notification {

    protected final NotificationChannel channel;

    protected Notification(NotificationChannel channel) {
        this.channel = channel;
    }

    public final void send(User recipient) {
        channel.deliver(new NotificationMessage(recipient, type(), subject(), body(), task()));
    }

    protected abstract NotificationEventType type();

    protected abstract String subject();

    protected abstract String body();

    protected abstract Task task();
}
