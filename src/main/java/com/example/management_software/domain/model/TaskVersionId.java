package com.example.management_software.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

import java.io.Serializable;
import java.util.Objects;

/**
 * Складений ключ task_versions (task_id, version_id, relation). Тип зв'язку входить до ключа,
 * бо одна задача може бути і знайдена в 1.0, і виправлена в 1.1 - це два різні записи.
 */
@Embeddable
public class TaskVersionId implements Serializable {

    @Column(name = "task_id")
    private Long taskId;

    @Column(name = "version_id")
    private Long versionId;

    @Enumerated(EnumType.STRING)
    @Column(name = "relation", length = 12)
    private VersionRelation relation;

    protected TaskVersionId() {
    }

    public TaskVersionId(Long taskId, Long versionId, VersionRelation relation) {
        this.taskId = taskId;
        this.versionId = versionId;
        this.relation = relation;
    }

    public Long getTaskId() {
        return taskId;
    }

    public Long getVersionId() {
        return versionId;
    }

    public VersionRelation getRelation() {
        return relation;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TaskVersionId other)) return false;
        return Objects.equals(taskId, other.taskId)
                && Objects.equals(versionId, other.versionId)
                && relation == other.relation;
    }

    @Override
    public int hashCode() {
        return Objects.hash(taskId, versionId, relation);
    }
}
