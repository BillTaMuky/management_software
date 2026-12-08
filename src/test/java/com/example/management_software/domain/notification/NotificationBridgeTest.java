package com.example.management_software.domain.notification;

import com.example.management_software.domain.model.Comment;
import com.example.management_software.domain.model.NotificationEventType;
import com.example.management_software.domain.model.Project;
import com.example.management_software.domain.model.StatusCategory;
import com.example.management_software.domain.model.Task;
import com.example.management_software.domain.model.TaskStatus;
import com.example.management_software.domain.model.User;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static com.example.management_software.domain.Fixtures.project;
import static com.example.management_software.domain.Fixtures.status;
import static com.example.management_software.domain.Fixtures.task;
import static com.example.management_software.domain.Fixtures.user;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NotificationBridgeTest {

    private final List<NotificationMessage> delivered = new ArrayList<>();
    private final NotificationChannel channel = delivered::add;

    private final Project project = project();
    private final TaskStatus todo = status(project, "To Do", 1, StatusCategory.TODO, null);
    private final User manager = user("Manager");
    private final User dev = user("Dev");

    @Test
    void anyNotificationWorksWithAnyChannel() {
        Task t = task(todo, manager, 0);
        new TaskAssignedNotification(channel, t, manager).send(dev);
        new StatusChangedNotification(channel, t, dev).send(manager);
        new CommentAddedNotification(channel, new Comment(t, dev, "x".repeat(300))).send(manager);

        assertEquals(3, delivered.size());
        assertEquals(NotificationEventType.TASK_ASSIGNED, delivered.get(0).type());
        assertEquals(dev, delivered.get(0).recipient());
        assertTrue(delivered.get(1).body().contains("To Do"));
        assertTrue(delivered.get(2).body().endsWith("…"));
        assertEquals(t, delivered.get(2).task());
    }
}
