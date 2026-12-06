package com.example.management_software.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * Запис в історії проєкту про зміну методології. MethodologyService створює його в кінці тієї ж
 * транзакції, у якій перебудовано дошку. Для першого вибору методології з чернетки from дорівнює null.
 */
@Entity
@Table(name = "methodology_changes")
public class MethodologyChange extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @Enumerated(EnumType.STRING)
    @Column(name = "from_methodology", length = 10)
    private Methodology fromMethodology;

    @Enumerated(EnumType.STRING)
    @Column(name = "to_methodology", nullable = false, length = 10)
    private Methodology toMethodology;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "changed_by", nullable = false)
    private User changedBy;

    @Column(name = "moved_tasks", nullable = false)
    private int movedTasks;

    @Column(name = "changed_at", nullable = false, updatable = false)
    private LocalDateTime changedAt;

    protected MethodologyChange() {
    }

    public MethodologyChange(Project project, Methodology from, Methodology to, User changedBy, int movedTasks) {
        this.project = project;
        this.fromMethodology = from;
        this.toMethodology = to;
        this.changedBy = changedBy;
        this.movedTasks = movedTasks;
    }

    @PrePersist
    void onCreate() {
        changedAt = LocalDateTime.now();
    }

    public Project getProject() {
        return project;
    }

    public Methodology getFromMethodology() {
        return fromMethodology;
    }

    public Methodology getToMethodology() {
        return toMethodology;
    }

    public User getChangedBy() {
        return changedBy;
    }

    public int getMovedTasks() {
        return movedTasks;
    }

    public LocalDateTime getChangedAt() {
        return changedAt;
    }
}
