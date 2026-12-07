package com.example.management_software.domain.methodology;

import com.example.management_software.domain.model.Iteration;
import com.example.management_software.domain.model.Methodology;
import com.example.management_software.domain.model.Project;
import com.example.management_software.domain.model.TaskStatus;
import com.example.management_software.domain.workflow.StatusChangeHandler;

import java.util.List;

/** Abstract Factory: узгоджений набір об'єктів однієї методології. */
public interface MethodologyFactory {

    Methodology methodology();

    List<TaskStatus> createStatuses(Project p, MethodologySettings s);

    List<Iteration> createPlanningStructure(Project p);

    StatusChangeHandler createStatusChangeChain();

    /** Чи належить ітерація до структури планування цієї методології (для архівування / відновлення). */
    boolean ownsIteration(Iteration iteration);
}
