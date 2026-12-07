package com.example.management_software.domain.workflow;

import com.example.management_software.domain.model.Iteration;

import java.util.Optional;

public class ActiveSprintHandler extends StatusChangeHandler {

    @Override
    protected Optional<StatusChangeResult> check(StatusChangeRequest r) {
        if (r.task().getStatus().equals(r.target())) return Optional.empty();
        Iteration it = r.task().getIteration();
        if (it == null || !it.isSprint() || !it.isActive() || it.isArchived()) {
            return reject(409, "Задача не входить до активного спринту");
        }
        return Optional.empty();
    }
}
