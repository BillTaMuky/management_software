package com.example.management_software.domain.notification;

import com.example.management_software.domain.model.NotificationEventType;
import com.example.management_software.domain.model.Task;
import com.example.management_software.domain.model.User;

public record NotificationMessage(User recipient, NotificationEventType type, String subject, String body, Task task) {
}
