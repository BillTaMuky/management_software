package com.example.management_software.domain.workflow;

import com.example.management_software.domain.model.ProjectMember;
import com.example.management_software.service.ProjectAccessChecker;

import java.util.Optional;

public class PermissionHandler extends StatusChangeHandler {

    private final ProjectAccessChecker access;

    public PermissionHandler(ProjectAccessChecker access) {
        this.access = access;
    }

    @Override
    protected Optional<StatusChangeResult> check(StatusChangeRequest r) {
        Optional<ProjectMember> member = access.findMember(r.projectId(), r.actor());
        if (member.isEmpty() || !member.get().canEditTasks()) {
            return reject(403, "Недостатньо прав, щоб змінювати задачі цього проєкту");
        }
        if (r.task().getProject().isArchived()) {
            return reject(409, "Проєкт заархівовано");
        }
        return Optional.empty();
    }
}
