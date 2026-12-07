package com.example.management_software.domain.workflow;

import com.example.management_software.domain.model.ProjectMember;
import com.example.management_software.service.ProjectAccessChecker;

import java.util.Optional;

public class TesterApprovalHandler extends StatusChangeHandler {

    private final ProjectAccessChecker access;

    public TesterApprovalHandler(ProjectAccessChecker access) {
        this.access = access;
    }

    @Override
    protected Optional<StatusChangeResult> check(StatusChangeRequest r) {
        if (!r.target().isDone() || r.task().getStatus().isDone()) return Optional.empty();
        boolean tester = access.findMember(r.projectId(), r.actor())
                .map(ProjectMember::isTester).orElse(false);
        if (!tester) {
            return reject(403, "Завершення задачі має підтвердити тестувальник");
        }
        return Optional.empty();
    }
}
