package com.example.management_software.domain.methodology;

import com.example.management_software.domain.model.Iteration;
import com.example.management_software.domain.model.MemberRole;
import com.example.management_software.domain.model.Project;
import com.example.management_software.domain.model.RupPhase;
import com.example.management_software.domain.model.StatusCategory;
import com.example.management_software.domain.model.Task;
import com.example.management_software.domain.model.TaskStatus;
import com.example.management_software.domain.model.User;
import com.example.management_software.domain.repository.IterationRepository;
import com.example.management_software.domain.repository.TaskRepository;
import com.example.management_software.domain.repository.TaskStatusRepository;
import com.example.management_software.service.ProjectAccessChecker;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static com.example.management_software.domain.Fixtures.access;
import static com.example.management_software.domain.Fixtures.fake;
import static com.example.management_software.domain.Fixtures.project;
import static com.example.management_software.domain.Fixtures.status;
import static com.example.management_software.domain.Fixtures.task;
import static com.example.management_software.domain.Fixtures.user;
import static com.example.management_software.domain.Fixtures.withId;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TaskMigratorTest {

    private final Project project = project();
    private final User dev = user("Dev");
    private final ProjectAccessChecker access = access(Map.of(dev, MemberRole.DEVELOPER), project);

    private final TaskStatus backlog = status(project, "Backlog", 1, StatusCategory.TODO, null);
    private final TaskStatus todo = status(project, "To Do", 2, StatusCategory.TODO, null);
    private final TaskStatus progress = status(project, "In Progress", 3, StatusCategory.IN_PROGRESS, 3);
    private final TaskStatus testing = status(project, "Testing", 4, StatusCategory.IN_REVIEW, 2);
    private final TaskStatus done = status(project, "Done", 5, StatusCategory.DONE, null);
    private final List<TaskStatus> statuses = new ArrayList<>(List.of(backlog, todo, progress, testing, done));
    private final List<Task> tasks = List.of(task(backlog, dev, 0), task(todo, dev, 0),
            task(progress, dev, 0), task(testing, dev, 0), task(done, dev, 0));
    private final List<Iteration> iterations = new ArrayList<>();

    @SuppressWarnings("unchecked")
    private TaskMigrator migrator() {
        TaskStatusRepository statusRepo = fake(TaskStatusRepository.class, Map.of(
                "findByProject", a -> statuses,
                "saveAllAndFlush", a -> {
                    for (TaskStatus s : (Iterable<TaskStatus>) a[0]) {
                        if (s.getId() == null) {
                            withId(s);
                            statuses.add(s);
                        }
                    }
                    return a[0];
                }));
        TaskRepository taskRepo = fake(TaskRepository.class, Map.of("findActiveByProject", a -> tasks));
        IterationRepository itRepo = fake(IterationRepository.class, Map.of(
                "findCurrent", a -> iterations.stream().filter(i -> !i.isArchived()).toList(),
                "findArchived", a -> iterations.stream().filter(Iteration::isArchived).toList(),
                "saveAll", a -> {
                    for (Iteration i : (Iterable<Iteration>) a[0]) if (!iterations.contains(i)) iterations.add(withId(i));
                    return a[0];
                }));
        return new TaskMigrator(statusRepo, taskRepo, itRepo);
    }

    @Test
    void dryRunCountsButChangesNothing() {
        MigrationPlan plan = migrator().migrate(project, new AgileFactory(access), MethodologySettings.NONE, true);
        assertEquals(2, plan.movedTasks());                         // з Backlog і Testing
        assertEquals(List.of("Backlog", "Testing"), plan.archivedColumns());
        assertEquals(List.of("In Review"), plan.newColumns());
        assertFalse(backlog.isArchived());
        assertEquals(backlog, tasks.get(0).getStatus());
    }

    @Test
    void kanbanToAgileMovesByCategoryAndArchives() {
        migrator().migrate(project, new AgileFactory(access), MethodologySettings.NONE, false);

        assertTrue(backlog.isArchived());
        assertTrue(testing.isArchived());
        assertFalse(todo.isArchived());
        assertEquals(todo, tasks.get(0).getStatus());               // Backlog -> To Do
        assertEquals("In Review", tasks.get(3).getStatus().getName());
        assertEquals(StatusCategory.IN_REVIEW, tasks.get(3).getStatus().getCategory());
        assertEquals(null, progress.getWipLimit());                 // в Agile WIP-лімітів немає
        assertEquals(1, todo.getPosition());
    }

    @Test
    void returningToKanbanRestoresArchivedColumns() {
        migrator().migrate(project, new AgileFactory(access), MethodologySettings.NONE, false);
        Iteration sprint = withId(Iteration.sprint(project, "S1", null, LocalDate.now(), LocalDate.now().plusDays(6)));
        iterations.add(sprint);

        MigrationPlan back = migrator().migrate(project, new KanbanFactory(null, access),
                new MethodologySettings(Map.of("Testing", 4)), false);

        assertFalse(backlog.isArchived());
        assertFalse(testing.isArchived());
        assertEquals(Integer.valueOf(4), testing.getWipLimit());
        assertEquals(testing, tasks.get(3).getStatus());
        assertTrue(sprint.isArchived());
        assertEquals(1, back.archivedIterations());
        assertEquals(5, statuses.stream().filter(s -> !s.isArchived()).count());
    }

    @Test
    void rupCreatesFourPhasesWithFirstActive() {
        MigrationPlan plan = migrator().migrate(project, new RupFactory(access), MethodologySettings.NONE, false);
        assertEquals(4, plan.createdIterations());
        assertEquals(RupPhase.INCEPTION, iterations.getFirst().getPhase());
        assertTrue(iterations.getFirst().isActive());
        assertEquals(iterations.get(0).getEndDate().plusDays(1), iterations.get(1).getStartDate());
    }

    @Test
    void negativeWipLimitIsRejected() {
        try {
            new MethodologySettings(Map.of("In Progress", 0));
        } catch (IllegalArgumentException expected) {
            return;
        }
        throw new AssertionError("очікувалась помилка");
    }
}
