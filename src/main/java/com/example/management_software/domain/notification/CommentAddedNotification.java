package com.example.management_software.domain.notification;

import com.example.management_software.domain.model.Comment;
import com.example.management_software.domain.model.NotificationEventType;
import com.example.management_software.domain.model.Task;

public class CommentAddedNotification extends Notification {

    private static final int PREVIEW = 200;

    private final Comment comment;

    public CommentAddedNotification(NotificationChannel channel, Comment comment) {
        super(channel);
        this.comment = comment;
    }

    @Override
    protected NotificationEventType type() {
        return NotificationEventType.COMMENT_ADDED;
    }

    @Override
    protected String subject() {
        return "Новий коментар до задачі #" + comment.getTask().getId();
    }

    @Override
    protected String body() {
        String text = comment.getBody();
        if (text.length() > PREVIEW) text = text.substring(0, PREVIEW) + "…";
        return comment.getAuthor().getFullName() + " до «" + comment.getTask().getTitle() + "»: " + text;
    }

    @Override
    protected Task task() {
        return comment.getTask();
    }
}
