package com.example.management_software.domain.workflow;

import com.example.management_software.domain.methodology.AgileFactory;
import com.example.management_software.domain.methodology.KanbanFactory;
import com.example.management_software.domain.model.Iteration;
import com.example.management_software.domain.model.MemberRole;
import com.example.management_software.domain.model.Project;
import com.example.management_software.domain.model.StatusCategory;
import com.example.management_software.domain.model.Task;
import com.example.management_software.domain.model.TaskStatus;
import com.example.management_software.domain.model.User;
import com.example.management_software.domain.repository.TaskRepository;
import com.example.management_software.service.ProjectAccessChecker;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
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

class StatusChangeChainTest {

    private final Project project = project();
    private final User dev = user("Dev");
    private final User tester = user("Tester");
    private final User observer = user("Observer");
    private final ProjectAccessChecker access = access(Map.of(
            dev, MemberRole.DEVELOPER, tester, MemberRole.TESTER, observer, MemberRole.OBSERVER), project);

    private final TaskStatus todo = status(project, "To Do", 2, StatusCategory.TODO, null);
    private final TaskStatus progress = status(project, "In Progress", 3, StatusCategory.IN_PROGRESS, 2);
    private final TaskStatus testing = status(project, "Testing", 4, StatusCategory.IN_REVIEW, null);
    private final TaskStatus done = status(project, "Done", 5, StatusCategory.DONE, null);

    private StatusChangeHandler kanban(long tasksInTarget) {
        TaskRepository repo = fake(TaskRepository.class, Map.of("countByStatus", a -> tasksInTarget));
        return new KanbanFactory(repo, access).createStatusChangeChain();
    }

    private StatusChangeResult move(StatusChangeHandler chain, TaskStatus from, TaskStatus to, User who) {
        Task t = task(from, dev, 0);
        return chain.handle(new StatusChangeRequest(t, to, who, 0));
    }

    @Test
    void observerCannotMoveCards() {
        StatusChangeResult r = move(kanban(0), todo, progress, observer);
        assertFalse(r.isAllowed());
        assertEquals(403, r.httpStatus());
    }

    @Test
    void cannotSkipStages() {
        StatusChangeResult r = move(kanban(0), todo, done, tester);
        assertEquals(409, r.httpStatus());
    }

    @Test
    void wipLimitStopsTheMove() {
        StatusChangeResult r = move(kanban(2), todo, progress, dev);
        assertEquals(409, r.httpStatus());
        assertTrue(r.message().contains("WIP"));
        assertTrue(move(kanban(1), todo, progress, dev).isAllowed());
    }

    @Test
    void onlyTesterFinishesTask() {
        assertEquals(403, move(kanban(0), testing, done, dev).httpStatus());
        assertTrue(move(kanban(0), testing, done, tester).isAllowed());
    }

    @Test
    void movingBackIsAllowed() {
        assertTrue(move(kanban(0), done, todo, dev).isAllowed());
    }

    @Test
    void agileRequiresActiveSprint() {
        StatusChangeHandler chain = new AgileFactory(access).createStatusChangeChain();
        Task t = task(todo, dev, 0);
        assertEquals(409, chain.handle(new StatusChangeRequest(t, progress, dev, 0)).httpStatus());

        Iteration sprint = withId(Iteration.sprint(project, "S1", null, LocalDate.now(), LocalDate.now().plusDays(13)));
        sprint.start();
        t.setIteration(sprint);
        assertTrue(chain.handle(new StatusChangeRequest(t, progress, dev, 0)).isAllowed());
    }
}
