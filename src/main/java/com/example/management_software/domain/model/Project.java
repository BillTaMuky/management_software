package com.example.management_software.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Проєкт - центральна сутність, навколо якої групуються команда, дошка, ітерації та версії.
 * Новий проєкт створюється як чернетка без методології; activate() викликає MethodologyService,
 * коли фабрика вже сформувала дошку. Пряма зміна поля methodology поза цим сервісом
 * залишить проєкт без узгодженої дошки, тому окремого сеттера для неї немає.
 */
@Entity
@Table(name = "projects")
public class Project extends BaseEntity {

    @Column(nullable = false, length = 150)
    private String name;

    private String description;

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private Methodology methodology;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private ProjectStatus status = ProjectStatus.DRAFT;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected Project() {
    }

    public Project(String name, String description) {
        this.name = name;
        this.description = description;
    }

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
    }

    public void activate(Methodology methodology) {
        this.methodology = methodology;
        this.status = ProjectStatus.ACTIVE;
    }

    public void archive() {
        this.status = ProjectStatus.ARCHIVED;
    }

    public boolean isDraft() {
        return status == ProjectStatus.DRAFT;
    }

    public boolean isArchived() {
        return status == ProjectStatus.ARCHIVED;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Methodology getMethodology() {
        return methodology;
    }

    public ProjectStatus getStatus() {
        return status;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
