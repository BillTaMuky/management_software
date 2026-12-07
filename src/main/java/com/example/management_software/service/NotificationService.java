package com.example.management_software.service;

import com.example.management_software.domain.CurrentUser;
import com.example.management_software.domain.model.Comment;
import com.example.management_software.domain.model.NotificationEventType;
import com.example.management_software.domain.model.Task;
import com.example.management_software.domain.model.User;
import com.example.management_software.domain.notification.CommentAddedNotification;
import com.example.management_software.domain.notification.Events.CommentAddedEvent;
import com.example.management_software.domain.notification.Events.StatusChangedEvent;
import com.example.management_software.domain.notification.Events.TaskAssignedEvent;
import com.example.management_software.domain.notification.Notification;
import com.example.management_software.domain.notification.NotificationChannel;
import com.example.management_software.domain.notification.StatusChangedNotification;
import com.example.management_software.domain.notification.TaskAssignedNotification;
import com.example.management_software.domain.repository.CommentRepository;
import com.example.management_software.domain.repository.NotificationRepository;
import com.example.management_software.domain.repository.TaskRepository;
import com.example.management_software.domain.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

@Service
public class NotificationService {

    public record NotificationView(Long id, NotificationEventType type, String message, Long taskId,
                                   boolean read, LocalDateTime createdAt) {
    }

    private final List<NotificationChannel> channels;
    private final TaskRepository tasks;
    private final CommentRepository comments;
    private final UserRepository users;
    private final NotificationRepository notifications;
    private final CurrentUser currentUser;

    public NotificationService(List<NotificationChannel> channels, TaskRepository tasks, CommentRepository comments,
                               UserRepository users, NotificationRepository notifications, CurrentUser currentUser) {
        this.channels = channels;
        this.tasks = tasks;
        this.comments = comments;
        this.users = users;
        this.notifications = notifications;
        this.currentUser = currentUser;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onTaskAssigned(TaskAssignedEvent e) {
        Task task = tasks.findWithProject(e.taskId()).orElse(null);
        User assignee = users.findById(e.assigneeId()).orElse(null);
        User actor = users.findById(e.actorId()).orElse(null);
        if (task == null || assignee == null || actor == null || assignee.equals(actor)) return;
        deliver(Set.of(assignee), ch -> new TaskAssignedNotification(ch, task, actor));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onStatusChanged(StatusChangedEvent e) {
        Task task = tasks.findWithProject(e.taskId()).orElse(null);
        User actor = users.findById(e.actorId()).orElse(null);
        if (task == null || actor == null) return;
        deliver(interested(task, actor), ch -> new StatusChangedNotification(ch, task, actor));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onCommentAdded(CommentAddedEvent e) {
        Comment c = comments.findById(e.commentId()).orElse(null);
        if (c == null) return;
        Task task = tasks.findWithProject(c.getTask().getId()).orElseThrow();
        deliver(interested(task, c.getAuthor()), ch -> new CommentAddedNotification(ch, c));
    }

    private static Set<User> interested(Task task, User actor) {
        Set<User> to = new LinkedHashSet<>(task.getAssigneeUsers());
        to.add(task.getReporter());
        to.remove(actor);
        return to;
    }

    private void deliver(Set<User> recipients, Function<NotificationChannel, Notification> kind) {
        for (NotificationChannel ch : channels) {
            Notification n = kind.apply(ch);
            recipients.forEach(n::send);
        }
    }

    @Transactional(readOnly = true)
    public List<NotificationView> mine() {
        return notifications.findRecent(currentUser.get()).stream()
                .map(n -> new NotificationView(n.getId(), n.getEventType(), n.getMessage(),
                        n.getTask() == null ? null : n.getTask().getId(), n.isRead(), n.getCreatedAt()))
                .toList();
    }

    @Transactional(readOnly = true)
    public long unreadCount(User user) {
        return notifications.countByRecipientAndReadFalse(user);
    }

    @Transactional
    public void markAllRead() {
        notifications.markAllRead(currentUser.get());
    }
}
