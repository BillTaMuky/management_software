package com.example.management_software.domain.notification;

import com.example.management_software.domain.model.NotificationEventType;
import com.example.management_software.domain.model.Task;
import com.example.management_software.domain.model.User;

public class TaskAssignedNotification extends Notification {

    private final Task task;
    private final User actor;

    public TaskAssignedNotification(NotificationChannel channel, Task task, User actor) {
        super(channel);
        this.task = task;
        this.actor = actor;
    }

    @Override
    protected NotificationEventType type() {
        return NotificationEventType.TASK_ASSIGNED;
    }

    @Override
    protected String subject() {
        return "Вам призначено задачу #" + task.getId();
    }

    @Override
    protected String body() {
        return actor.getFullName() + " призначив(ла) вам задачу «" + task.getTitle()
                + "» у проєкті «" + task.getProject().getName() + "».";
    }

    @Override
    protected Task task() {
        return task;
    }
}
