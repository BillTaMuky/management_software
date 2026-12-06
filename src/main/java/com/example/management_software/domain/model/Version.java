package com.example.management_software.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * Версія (реліз) програмного продукту в межах проєкту. Номер унікальний лише всередині проєкту,
 * це гарантує обмеження в базі; VersionService перевіряє його заздалегідь, щоб показати
 * зрозуміле повідомлення. Білди версії - це окремі записи VersionFile, задачі прив'язуються через TaskVersion.
 */
@Entity
@Table(name = "versions")
public class Version extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @Column(name = "version_number", nullable = false, length = 30)
    private String versionNumber;

    private String description;

    @Column(name = "released_at")
    private LocalDateTime releasedAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by", nullable = false)
    private User createdBy;

    protected Version() {
    }

    public Version(Project project, String versionNumber, String description, User createdBy) {
        this.project = project;
        this.versionNumber = versionNumber;
        this.description = description;
        this.createdBy = createdBy;
    }

    public void release(LocalDateTime when) {
        this.releasedAt = when;
    }

    public boolean isReleased() {
        return releasedAt != null;
    }

    public Project getProject() {
        return project;
    }

    public String getVersionNumber() {
        return versionNumber;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDateTime getReleasedAt() {
        return releasedAt;
    }

    public User getCreatedBy() {
        return createdBy;
    }
}
