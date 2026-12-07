package com.example.management_software.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "task_statuses")
public class TaskStatus extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @Column(nullable = false, length = 50)
    private String name;

    @Column(nullable = false)
    private int position;

    @Column(name = "wip_limit")
    private Integer wipLimit;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private StatusCategory category;

    @Column(name = "is_archived", nullable = false)
    private boolean archived;

    protected TaskStatus() {
    }

    public TaskStatus(Project project, String name, int position, StatusCategory category, Integer wipLimit) {
        this.project = project;
        this.name = name;
        this.position = position;
        this.category = category;
        this.wipLimit = wipLimit;
    }

    public boolean isDone() {
        return category == StatusCategory.DONE;
    }

    public boolean hasWipLimit() {
        return wipLimit != null;
    }

    public void archive() {
        archived = true;
    }

    public void restore() {
        archived = false;
    }

    public Project getProject() {
        return project;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getPosition() {
        return position;
    }

    public void setPosition(int position) {
        this.position = position;
    }

    public Integer getWipLimit() {
        return wipLimit;
    }

    public void setWipLimit(Integer wipLimit) {
        this.wipLimit = wipLimit;
    }

    public StatusCategory getCategory() {
        return category;
    }

    public boolean isArchived() {
        return archived;
    }
}
