package com.example.management_software.domain.workflow;

import com.example.management_software.domain.model.Task;
import com.example.management_software.domain.model.TaskStatus;
import com.example.management_software.domain.model.User;

public record StatusChangeRequest(Task task, TaskStatus target, User actor, int position) {

    public Long projectId() {
        return task.getProject().getId();
    }
}
