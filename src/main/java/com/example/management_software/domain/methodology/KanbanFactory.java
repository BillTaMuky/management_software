package com.example.management_software.domain.methodology;

import com.example.management_software.domain.model.Iteration;
import com.example.management_software.domain.model.Methodology;
import com.example.management_software.domain.model.Project;
import com.example.management_software.domain.model.StatusCategory;
import com.example.management_software.domain.model.TaskStatus;
import com.example.management_software.domain.repository.TaskRepository;
import com.example.management_software.domain.workflow.PermissionHandler;
import com.example.management_software.domain.workflow.StatusChangeHandler;
import com.example.management_software.domain.workflow.TesterApprovalHandler;
import com.example.management_software.domain.workflow.TransitionRuleHandler;
import com.example.management_software.domain.workflow.WipLimitHandler;
import com.example.management_software.service.ProjectAccessChecker;

import java.util.List;

public class KanbanFactory implements MethodologyFactory {

    private final TaskRepository tasks;
    private final ProjectAccessChecker access;

    public KanbanFactory(TaskRepository tasks, ProjectAccessChecker access) {
        this.tasks = tasks;
        this.access = access;
    }

    @Override
    public Methodology methodology() {
        return Methodology.KANBAN;
    }

    @Override
    public List<TaskStatus> createStatuses(Project p, MethodologySettings s) {
        return List.of(
                new TaskStatus(p, "Backlog", 1, StatusCategory.TODO, null),
                new TaskStatus(p, "To Do", 2, StatusCategory.TODO, null),
                new TaskStatus(p, "In Progress", 3, StatusCategory.IN_PROGRESS, s.wipLimit("In Progress")),
                new TaskStatus(p, "Testing", 4, StatusCategory.IN_REVIEW, s.wipLimit("Testing")),
                new TaskStatus(p, "Done", 5, StatusCategory.DONE, null));
    }

    @Override
    public List<Iteration> createPlanningStructure(Project p) {
        return List.of(); // у Kanban ітерацій немає
    }

    @Override
    public StatusChangeHandler createStatusChangeChain() {
        StatusChangeHandler head = new PermissionHandler(access);
        head.setNext(new TransitionRuleHandler())
                .setNext(new WipLimitHandler(tasks))
                .setNext(new TesterApprovalHandler(access));
        return head;
    }

    @Override
    public boolean ownsIteration(Iteration iteration) {
        return false;
    }
}
