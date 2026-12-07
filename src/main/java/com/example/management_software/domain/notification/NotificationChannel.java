package com.example.management_software.domain.notification;

public interface NotificationChannel {

    void deliver(NotificationMessage message);
}
