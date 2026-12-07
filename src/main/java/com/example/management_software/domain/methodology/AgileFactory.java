package com.example.management_software.domain.methodology;

import com.example.management_software.domain.model.Iteration;
import com.example.management_software.domain.model.Methodology;
import com.example.management_software.domain.model.Project;
import com.example.management_software.domain.model.StatusCategory;
import com.example.management_software.domain.model.TaskStatus;
import com.example.management_software.domain.workflow.ActiveSprintHandler;
import com.example.management_software.domain.workflow.PermissionHandler;
import com.example.management_software.domain.workflow.StatusChangeHandler;
import com.example.management_software.domain.workflow.TesterApprovalHandler;
import com.example.management_software.domain.workflow.TransitionRuleHandler;
import com.example.management_software.service.ProjectAccessChecker;

import java.util.List;

public class AgileFactory implements MethodologyFactory {

    private final ProjectAccessChecker access;

    public AgileFactory(ProjectAccessChecker access) {
        this.access = access;
    }

    @Override
    public Methodology methodology() {
        return Methodology.AGILE;
    }

    @Override
    public List<TaskStatus> createStatuses(Project p, MethodologySettings s) {
        return List.of(
                new TaskStatus(p, "To Do", 1, StatusCategory.TODO, null),
                new TaskStatus(p, "In Progress", 2, StatusCategory.IN_PROGRESS, null),
                new TaskStatus(p, "In Review", 3, StatusCategory.IN_REVIEW, null),
                new TaskStatus(p, "Done", 4, StatusCategory.DONE, null));
    }

    @Override
    public List<Iteration> createPlanningStructure(Project p) {
        return List.of(); // беклог без спринтів, спринти створює менеджер
    }

    @Override
    public StatusChangeHandler createStatusChangeChain() {
        StatusChangeHandler head = new PermissionHandler(access);
        head.setNext(new TransitionRuleHandler())
                .setNext(new ActiveSprintHandler())
                .setNext(new TesterApprovalHandler(access));
        return head;
    }

    @Override
    public boolean ownsIteration(Iteration iteration) {
        return iteration.isSprint();
    }
}
