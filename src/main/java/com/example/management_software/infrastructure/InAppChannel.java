package com.example.management_software.infrastructure;

import com.example.management_software.domain.model.Notification;
import com.example.management_software.domain.notification.NotificationChannel;
import com.example.management_software.domain.notification.NotificationMessage;
import com.example.management_software.domain.repository.NotificationRepository;

public class InAppChannel implements NotificationChannel {

    private final NotificationRepository notifications;

    public InAppChannel(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    @Override
    public void deliver(NotificationMessage m) {
        notifications.save(new Notification(m.recipient(), m.task(), m.type(), m.body()));
    }
}
