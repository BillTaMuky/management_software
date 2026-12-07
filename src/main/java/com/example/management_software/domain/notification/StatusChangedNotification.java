package com.example.management_software.domain.notification;

import com.example.management_software.domain.model.NotificationEventType;
import com.example.management_software.domain.model.Task;
import com.example.management_software.domain.model.User;

public class StatusChangedNotification extends Notification {

    private final Task task;
    private final User actor;

    public StatusChangedNotification(NotificationChannel channel, Task task, User actor) {
        super(channel);
        this.task = task;
        this.actor = actor;
    }

    @Override
    protected NotificationEventType type() {
        return NotificationEventType.STATUS_CHANGED;
    }

    @Override
    protected String subject() {
        return "Задача #" + task.getId() + " → " + task.getStatus().getName();
    }

    @Override
    protected String body() {
        return actor.getFullName() + " перевів(ла) задачу «" + task.getTitle()
                + "» у статус «" + task.getStatus().getName() + "».";
    }

    @Override
    protected Task task() {
        return task;
    }
}
