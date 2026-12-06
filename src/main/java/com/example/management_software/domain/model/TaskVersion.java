package com.example.management_software.domain.model;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;

import java.util.Objects;

/**
 * Зв'язок задачі з версією. Неключових полів немає, тому сутність незмінна: щоб змінити тип зв'язку,
 * старий запис видаляють і створюють новий. Створюється так: new TaskVersion(task, version, FIXED_IN).
 */
@Entity
@Table(name = "task_versions")
public class TaskVersion {

    @EmbeddedId
    private TaskVersionId id;

    @MapsId("taskId")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "task_id")
    private Task task;

    @MapsId("versionId")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "version_id")
    private Version version;

    protected TaskVersion() {
    }

    public TaskVersion(Task task, Version version, VersionRelation relation) {
        this.id = new TaskVersionId(task.getId(), version.getId(), relation);
        this.task = task;
        this.version = version;
    }

    public TaskVersionId getId() {
        return id;
    }

    public Task getTask() {
        return task;
    }

    public Version getVersion() {
        return version;
    }

    public VersionRelation getRelation() {
        return id.getRelation();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TaskVersion other)) return false;
        return Objects.equals(id, other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
