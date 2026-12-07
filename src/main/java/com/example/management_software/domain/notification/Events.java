package com.example.management_software.domain.notification;

/** Події предметної області; NotificationService обробляє їх після коміту транзакції. */
public final class Events {

    private Events() {
    }

    public record TaskAssignedEvent(Long taskId, Long assigneeId, Long actorId) {
    }

    public record StatusChangedEvent(Long taskId, Long actorId) {
    }

    public record CommentAddedEvent(Long commentId) {
    }
}
