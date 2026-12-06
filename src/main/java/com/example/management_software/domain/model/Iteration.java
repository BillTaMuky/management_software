package com.example.management_software.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;

/**
 * Ітерація проєкту: спринт Agile або фаза RUP, обидва зберігаються в таблиці iterations.
 * Різниця лише в полі phase - у спринта воно null. Тому для створення є два фабричні методи,
 * sprint(...) і phase(...), а конструктор закритий. Перетин спринтів у часі забороняє
 * обмеження EXCLUDE у базі, тож при збереженні може прилетіти DataIntegrityViolationException.
 */
@Entity
@Table(name = "iterations")
public class Iteration extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @Column(nullable = false, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(length = 15)
    private RupPhase phase;

    private String goal;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private IterationState state = IterationState.PLANNED;

    @Column(name = "is_archived", nullable = false)
    private boolean archived;

    protected Iteration() {
    }

    private Iteration(Project project, String name, RupPhase phase, String goal,
                      LocalDate startDate, LocalDate endDate) {
        this.project = project;
        this.name = name;
        this.phase = phase;
        this.goal = goal;
        this.startDate = startDate;
        this.endDate = endDate;
    }

    public static Iteration sprint(Project project, String name, String goal,
                                   LocalDate startDate, LocalDate endDate) {
        return new Iteration(project, name, null, goal, startDate, endDate);
    }

    public static Iteration phase(Project project, RupPhase phase,
                                  LocalDate startDate, LocalDate endDate) {
        return new Iteration(project, phase.name(), phase, null, startDate, endDate);
    }

    public boolean isSprint() {
        return phase == null;
    }

    public boolean isActive() {
        return state == IterationState.ACTIVE;
    }

    public void start() {
        if (state != IterationState.PLANNED) {
            throw new IllegalStateException("Запустити можна лише заплановану ітерацію");
        }
        state = IterationState.ACTIVE;
    }

    // Для фази RUP закриття і є контрольною точкою (milestone)
    public void close() {
        if (state != IterationState.ACTIVE) {
            throw new IllegalStateException("Закрити можна лише активну ітерацію");
        }
        state = IterationState.CLOSED;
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

    public RupPhase getPhase() {
        return phase;
    }

    public String getGoal() {
        return goal;
    }

    public void setGoal(String goal) {
        this.goal = goal;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void reschedule(LocalDate startDate, LocalDate endDate) {
        this.startDate = startDate;
        this.endDate = endDate;
    }

    public IterationState getState() {
        return state;
    }

    public boolean isArchived() {
        return archived;
    }
}
