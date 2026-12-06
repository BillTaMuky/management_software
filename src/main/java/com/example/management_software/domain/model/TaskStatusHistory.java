package com.example.management_software.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * Запис журналу змін статусу задачі. Створюється один раз останнім обробником ланцюжка перевірок
 * у тій самій транзакції, що й сама зміна статусу, і більше не змінюється, тому сеттерів немає.
 * Також з цих записів будується діаграма згоряння спринту.
 */
@Entity
@Table(name = "task_status_history")
public class TaskStatusHistory extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "task_id", nullable = false)
    private Task task;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "to_status_id", nullable = false)
    private TaskStatus toStatus;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "changed_by", nullable = false)
    private User changedBy;

    @Column(name = "changed_at", nullable = false, updatable = false)
    private LocalDateTime changedAt;

    protected TaskStatusHistory() {
    }

    public TaskStatusHistory(Task task, TaskStatus toStatus, User changedBy) {
        this.task = task;
        this.toStatus = toStatus;
        this.changedBy = changedBy;
    }

    @PrePersist
    void onCreate() {
        changedAt = LocalDateTime.now();
    }

    public Task getTask() {
        return task;
    }

    public TaskStatus getToStatus() {
        return toStatus;
    }

    public User getChangedBy() {
        return changedBy;
    }

    public LocalDateTime getChangedAt() {
        return changedAt;
    }
}
