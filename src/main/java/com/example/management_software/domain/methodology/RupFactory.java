package com.example.management_software.domain.methodology;

import com.example.management_software.domain.model.Iteration;
import com.example.management_software.domain.model.Methodology;
import com.example.management_software.domain.model.Project;
import com.example.management_software.domain.model.RupPhase;
import com.example.management_software.domain.model.StatusCategory;
import com.example.management_software.domain.model.TaskStatus;
import com.example.management_software.domain.workflow.PermissionHandler;
import com.example.management_software.domain.workflow.StatusChangeHandler;
import com.example.management_software.domain.workflow.TesterApprovalHandler;
import com.example.management_software.domain.workflow.TransitionRuleHandler;
import com.example.management_software.service.ProjectAccessChecker;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class RupFactory implements MethodologyFactory {

    static final int DEFAULT_PHASE_DAYS = 28;

    private final ProjectAccessChecker access;

    public RupFactory(ProjectAccessChecker access) {
        this.access = access;
    }

    @Override
    public Methodology methodology() {
        return Methodology.RUP;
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
        LocalDate start = p.getStartDate() != null ? p.getStartDate() : LocalDate.now();
        List<Iteration> phases = new ArrayList<>();
        for (RupPhase phase : RupPhase.values()) {
            LocalDate end = start.plusDays(DEFAULT_PHASE_DAYS - 1);
            phases.add(Iteration.phase(p, phase, start, end));
            start = end.plusDays(1);
        }
        phases.getFirst().start();
        return phases;
    }

    @Override
    public StatusChangeHandler createStatusChangeChain() {
        StatusChangeHandler head = new PermissionHandler(access);
        head.setNext(new TransitionRuleHandler())
                .setNext(new TesterApprovalHandler(access));
        return head;
    }

    @Override
    public boolean ownsIteration(Iteration iteration) {
        return !iteration.isSprint();
    }
}
