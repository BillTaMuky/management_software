package com.example.management_software.domain.workflow;

import com.example.management_software.domain.repository.TaskRepository;

import java.util.Optional;

public class WipLimitHandler extends StatusChangeHandler {

    private final TaskRepository tasks;

    public WipLimitHandler(TaskRepository tasks) {
        this.tasks = tasks;
    }

    @Override
    protected Optional<StatusChangeResult> check(StatusChangeRequest r) {
        Integer limit = r.target().getWipLimit();
        if (limit == null || r.target().equals(r.task().getStatus())) return Optional.empty();
        if (tasks.countByStatus(r.target()) < limit) return Optional.empty();
        return reject(409, "Колонка «" + r.target().getName() + "» заповнена, WIP-ліміт " + limit);
    }
}
