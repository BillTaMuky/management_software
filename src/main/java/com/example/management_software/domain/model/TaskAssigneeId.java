package com.example.management_software.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.Objects;

/**
 * Складений ключ таблиці task_assignees (task_id, user_id). Заповнюється через @MapsId у TaskAssignee.
 */
@Embeddable
public class TaskAssigneeId implements Serializable {

    @Column(name = "task_id")
    private Long taskId;

    @Column(name = "user_id")
    private Long userId;

    protected TaskAssigneeId() {
    }

    public TaskAssigneeId(Long taskId, Long userId) {
        this.taskId = taskId;
        this.userId = userId;
    }

    public Long getTaskId() {
        return taskId;
    }

    public Long getUserId() {
        return userId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TaskAssigneeId other)) return false;
        return Objects.equals(taskId, other.taskId) && Objects.equals(userId, other.userId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(taskId, userId);
    }
}
