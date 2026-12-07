package com.example.management_software.service;

import com.example.management_software.domain.CurrentUser;
import com.example.management_software.domain.model.Attachment;
import com.example.management_software.domain.model.Iteration;
import com.example.management_software.domain.model.IterationState;
import com.example.management_software.domain.model.Methodology;
import com.example.management_software.domain.model.Project;
import com.example.management_software.domain.model.ProjectMember;
import com.example.management_software.domain.model.RupPhase;
import com.example.management_software.domain.model.StatusCategory;
import com.example.management_software.domain.model.Task;
import com.example.management_software.domain.model.User;
import com.example.management_software.domain.repository.AttachmentRepository;
import com.example.management_software.domain.repository.IterationRepository;
import com.example.management_software.domain.repository.TaskRepository;
import com.example.management_software.domain.repository.TaskStatusHistoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class PlanningService {

    static final BigDecimal SPRINT_CAPACITY_HOURS = BigDecimal.valueOf(40);

    public record TaskRow(Long id, String title, String status, StatusCategory category,
                          BigDecimal estimate, String assignees) {
        static TaskRow of(Task t) {
            return new TaskRow(t.getId(), t.getTitle(), t.getStatus().getName(), t.getStatus().getCategory(),
                    t.getEstimateHours(),
                    t.getAssigneeUsers().stream().map(User::getFullName).collect(Collectors.joining(", ")));
        }

        public boolean done() {
            return category == StatusCategory.DONE;
        }
    }

    public record SprintView(Long id, String name, String goal, LocalDate start, LocalDate end,
                             IterationState state, List<TaskRow> tasks, Burndown burndown) {
        public long doneCount() {
            return tasks.stream().filter(TaskRow::done).count();
        }
    }

    public record SprintsPage(ProjectHeader project, List<SprintView> sprints, List<TaskRow> backlog) {
    }

    public record ArtifactView(Long id, String fileName, String taskTitle) {
    }

    public record PhaseView(Long id, RupPhase phase, LocalDate start, LocalDate end, IterationState state,
                            List<TaskRow> tasks, List<ArtifactView> artifacts) {
    }

    public record PhasesPage(ProjectHeader project, List<PhaseView> phases) {
    }

    private final IterationRepository iterations;
    private final TaskRepository tasks;
    private final TaskStatusHistoryRepository history;
    private final AttachmentRepository attachments;
    private final ProjectAccessChecker access;
    private final CurrentUser currentUser;

    public PlanningService(IterationRepository iterations, TaskRepository tasks, TaskStatusHistoryRepository history,
                           AttachmentRepository attachments, ProjectAccessChecker access, CurrentUser currentUser) {
        this.iterations = iterations;
        this.tasks = tasks;
        this.history = history;
        this.attachments = attachments;
        this.access = access;
        this.currentUser = currentUser;
    }

    // ---------- Agile ----------

    @Transactional(readOnly = true)
    public SprintsPage sprints(Long projectId) {
        ProjectMember m = access.requireMember(projectId, currentUser.get());
        Project p = m.getProject();
        LocalDate today = LocalDate.now();
        List<SprintView> views = iterations.findSprints(p).stream().map(s -> {
            List<Task> sprintTasks = tasks.findByIteration(s);
            Burndown bd = s.getState() != IterationState.ACTIVE || sprintTasks.isEmpty() ? null
                    : Burndown.of(s, sprintTasks, history.findForTasks(sprintTasks), today);
            return new SprintView(s.getId(), s.getName(), s.getGoal(), s.getStartDate(), s.getEndDate(),
                    s.getState(), sprintTasks.stream().map(TaskRow::of).toList(), bd);
        }).toList();
        List<TaskRow> backlog = tasks.findBacklog(p).stream().map(TaskRow::of).toList();
        return new SprintsPage(ProjectHeader.of(m), views, backlog);
    }

    @Transactional
    public void createSprint(Long projectId, String name, String goal, LocalDate start, LocalDate end) {
        Project p = agileProject(projectId);
        if (start == null || end == null || end.isBefore(start)) {
            throw new RuleViolationException("Вкажіть коректні дати спринту");
        }
        if (iterations.existsByProjectAndNameIgnoreCase(p, name.trim())) {
            throw new RuleViolationException("Ітерація з назвою «" + name + "» уже існує");
        }
        if (iterations.countOverlappingSprints(p, start, end) > 0) {
            throw new RuleViolationException("Дати спринту перетинаються з іншим спринтом");
        }
        iterations.save(Iteration.sprint(p, name.trim(), goal, start, end));
    }

    /** Повертає попередження, якщо виконавець перевантажений (сценарій UC9, 4а). */
    @Transactional
    public Optional<String> addToSprint(Long sprintId, Long taskId) {
        Iteration sprint = sprint(sprintId);
        agileProject(sprint.getProject().getId());
        if (sprint.getState() == IterationState.CLOSED) throw new RuleViolationException("Спринт уже закрито");
        Task task = tasks.findWithProject(taskId).filter(t -> t.getProject().equals(sprint.getProject()))
                .orElseThrow(() -> new NotFoundException("Задачу не знайдено"));
        task.setIteration(sprint);

        List<Task> inSprint = tasks.findByIteration(sprint);
        for (User u : task.getAssigneeUsers()) {
            BigDecimal load = inSprint.stream().filter(t -> t.isAssignedTo(u) && t.getEstimateHours() != null)
                    .map(Task::getEstimateHours).reduce(BigDecimal.ZERO, BigDecimal::add);
            if (load.compareTo(SPRINT_CAPACITY_HOURS) > 0) {
                return Optional.of(u.getFullName() + " має " + load + " год у спринті (більше " + SPRINT_CAPACITY_HOURS + ")");
            }
        }
        return Optional.empty();
    }

    @Transactional
    public void moveToBacklog(Long taskId) {
        Task task = tasks.findWithProject(taskId).orElseThrow(() -> new NotFoundException("Задачу не знайдено"));
        access.requireManager(task.getProject().getId(), currentUser.get());
        task.setIteration(null);
    }

    @Transactional
    public void startSprint(Long sprintId) {
        Iteration sprint = sprint(sprintId);
        Project p = agileProject(sprint.getProject().getId());
        if (iterations.findActiveSprint(p).isPresent()) {
            throw new RuleViolationException("Інший спринт уже активний");
        }
        sprint.start();
    }

    @Transactional
    public void closeSprint(Long sprintId) {
        Iteration sprint = sprint(sprintId);
        Project p = agileProject(sprint.getProject().getId());
        if (!sprint.isActive()) throw new RuleViolationException("Закрити можна лише активний спринт");
        sprint.close();
        Iteration next = iterations.findSprintsInState(p, IterationState.PLANNED).stream()
                .filter(s -> !s.getStartDate().isBefore(sprint.getStartDate()))
                .findFirst().orElse(null);
        tasks.findByIteration(sprint).stream()
                .filter(t -> !t.getStatus().isDone())
                .forEach(t -> t.setIteration(next));
    }

    private Iteration sprint(Long id) {
        return iterations.findById(id).filter(Iteration::isSprint)
                .orElseThrow(() -> new NotFoundException("Спринт не знайдено"));
    }

    private Project agileProject(Long projectId) {
        Project p = access.requireManager(projectId, currentUser.get()).getProject();
        if (p.getMethodology() != Methodology.AGILE) throw new RuleViolationException("Спринти доступні лише в Agile");
        return p;
    }

    // ---------- RUP ----------

    @Transactional(readOnly = true)
    public PhasesPage phases(Long projectId) {
        ProjectMember m = access.requireMember(projectId, currentUser.get());
        List<PhaseView> views = iterations.findPhases(m.getProject()).stream().map(ph -> new PhaseView(
                ph.getId(), ph.getPhase(), ph.getStartDate(), ph.getEndDate(), ph.getState(),
                tasks.findByIteration(ph).stream().map(TaskRow::of).toList(),
                attachments.findForIteration(ph).stream()
                        .map(a -> new ArtifactView(a.getId(), a.getFileName(), a.getTask().getTitle())).toList()
        )).toList();
        return new PhasesPage(ProjectHeader.of(m), views);
    }

    @Transactional
    public void completePhase(Long phaseId) {
        Iteration phase = iterations.findById(phaseId).filter(i -> !i.isSprint())
                .orElseThrow(() -> new NotFoundException("Фазу не знайдено"));
        Project p = access.requireManager(phase.getProject().getId(), currentUser.get()).getProject();
        if (!phase.isActive()) throw new RuleViolationException("Завершити можна лише поточну фазу");
        List<Task> phaseTasks = tasks.findByIteration(phase);
        long open = phaseTasks.stream().filter(t -> !t.getStatus().isDone()).count();
        if (open > 0) throw new RuleViolationException("У фазі є незавершені задачі: " + open);
        List<Attachment> artifacts = attachments.findForIteration(phase);
        if (artifacts.isEmpty()) {
            throw new RuleViolationException("Завантажте артефакти фази (вкладення до її задач) перед контрольною точкою");
        }
        phase.close();
        RupPhase nextPhase = phase.getPhase().next();
        if (nextPhase != null) {
            iterations.findPhases(p).stream()
                    .filter(i -> i.getPhase() == nextPhase && i.getState() == IterationState.PLANNED)
                    .findFirst().ifPresent(Iteration::start);
        }
    }
}
