package com.example.management_software.service;

import com.example.management_software.domain.CurrentUser;
import com.example.management_software.domain.board.BoardView;
import com.example.management_software.domain.board.CardStyleFactory;
import com.example.management_software.domain.board.ColumnView;
import com.example.management_software.domain.board.StyleKind;
import com.example.management_software.domain.board.TaskCardView;
import com.example.management_software.domain.methodology.MethodologyFactoryProvider;
import com.example.management_software.domain.model.Iteration;
import com.example.management_software.domain.model.Methodology;
import com.example.management_software.domain.model.Project;
import com.example.management_software.domain.model.ProjectMember;
import com.example.management_software.domain.model.Task;
import com.example.management_software.domain.model.TaskStatus;
import com.example.management_software.domain.model.TaskStatusHistory;
import com.example.management_software.domain.model.User;
import com.example.management_software.domain.notification.Events.StatusChangedEvent;
import com.example.management_software.domain.repository.IterationRepository;
import com.example.management_software.domain.repository.TaskRepository;
import com.example.management_software.domain.repository.TaskStatusHistoryRepository;
import com.example.management_software.domain.repository.TaskStatusRepository;
import com.example.management_software.domain.workflow.StatusChangeRequest;
import com.example.management_software.domain.workflow.StatusChangeResult;
import com.example.management_software.service.Views.Option;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class BoardService {

    public record BoardPage(ProjectHeader project, BoardView board, List<Option> columns,
                            List<Option> iterations, Long iterationFilter, String notice) {
    }

    public record MoveResult(StatusChangeResult result, Map<Long, Long> counts) {
    }

    private final TaskRepository tasks;
    private final TaskStatusRepository statuses;
    private final TaskStatusHistoryRepository history;
    private final IterationRepository iterations;
    private final MethodologyFactoryProvider factories;
    private final CardStyleFactory styles;
    private final ProjectAccessChecker access;
    private final CurrentUser currentUser;
    private final ApplicationEventPublisher events;

    public BoardService(TaskRepository tasks, TaskStatusRepository statuses, TaskStatusHistoryRepository history,
                        IterationRepository iterations, MethodologyFactoryProvider factories, CardStyleFactory styles,
                        ProjectAccessChecker access, CurrentUser currentUser, ApplicationEventPublisher events) {
        this.tasks = tasks;
        this.statuses = statuses;
        this.history = history;
        this.iterations = iterations;
        this.factories = factories;
        this.styles = styles;
        this.access = access;
        this.currentUser = currentUser;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public BoardPage board(Long projectId, Long iterationFilter) {
        ProjectMember member = access.requireMember(projectId, currentUser.get());
        Project project = member.getProject();
        List<TaskStatus> columns = statuses.findByProjectAndArchivedFalseOrderByPositionAsc(project);
        List<Task> all = tasks.findBoardTasks(project);

        String notice = null;
        Long filter = iterationFilter;
        List<Option> iterationOptions = List.of();
        if (project.getMethodology() == Methodology.AGILE) {
            Optional<Iteration> sprint = iterations.findActiveSprint(project);
            filter = sprint.map(Iteration::getId).orElse(-1L);
            notice = sprint.map(s -> "Активний спринт: " + s.getName() + " (" + s.getStartDate() + " – " + s.getEndDate() + ")")
                    .orElse("Немає активного спринту. Сплануйте й запустіть його на вкладці «Спринти».");
        } else if (project.getMethodology() == Methodology.RUP) {
            iterationOptions = iterations.findPhases(project).stream()
                    .map(i -> new Option(i.getId(), i.getName() + (i.isActive() ? " (поточна)" : ""))).toList();
        }

        Map<Long, List<TaskCardView>> byColumn = new LinkedHashMap<>();
        columns.forEach(c -> byColumn.put(c.getId(), new ArrayList<>()));
        for (Task t : all) {
            Long itId = t.getIteration() == null ? null : t.getIteration().getId();
            if (filter != null && !filter.equals(itId)) continue;
            List<TaskCardView> list = byColumn.get(t.getStatus().getId());
            if (list != null) list.add(card(t));
        }
        List<ColumnView> views = columns.stream()
                .map(c -> new ColumnView(c.getId(), c.getName(), c.getWipLimit(),
                        styles.get(StyleKind.CATEGORY, c.getCategory()), byColumn.get(c.getId())))
                .toList();
        List<Option> columnOptions = columns.stream().map(c -> new Option(c.getId(), c.getName())).toList();
        return new BoardPage(ProjectHeader.of(member), new BoardView(views, notice), columnOptions,
                iterationOptions, iterationFilter, notice);
    }

    private TaskCardView card(Task t) {
        String who = t.getAssigneeUsers().stream().map(User::getFullName).collect(Collectors.joining(", "));
        return new TaskCardView(t.getId(), t.getTitle(), who, t.getPosition(), t.getDueDate(),
                t.getIteration() == null ? null : t.getIteration().getName(),
                styles.get(StyleKind.PRIORITY, t.getPriority()),
                styles.get(StyleKind.TYPE, t.getType()));
    }

    @Transactional
    public MoveResult changeStatus(Long taskId, Long targetStatusId, Long beforeTaskId) {
        User actor = currentUser.get();
        Task task = tasks.findWithProject(taskId).orElseThrow(() -> new NotFoundException("Задачу не знайдено"));
        Project project = task.getProject();
        if (project.getMethodology() == null) throw new RuleViolationException("Для проєкту не обрано методологію");
        TaskStatus target = statuses.findByIdForUpdate(targetStatusId)
                .orElseThrow(() -> new NotFoundException("Колонку не знайдено"));
        TaskStatus from = task.getStatus();

        StatusChangeResult result = factories.get(project.getMethodology()).createStatusChangeChain()
                .handle(new StatusChangeRequest(task, target, actor, 0));
        if (!result.isAllowed()) return new MoveResult(result, Map.of());

        List<Task> column = new ArrayList<>(tasks.findByStatusOrderByPositionAsc(target));
        column.remove(task);
        int index = column.size();
        for (int i = 0; i < column.size(); i++) {
            if (Objects.equals(column.get(i).getId(), beforeTaskId)) {
                index = i;
                break;
            }
        }
        column.add(index, task);
        task.moveTo(target, index);
        for (int i = 0; i < column.size(); i++) column.get(i).setPosition(i);

        if (!from.equals(target)) {
            history.save(new TaskStatusHistory(task, target, actor));
            events.publishEvent(new StatusChangedEvent(task.getId(), actor.getId()));
        }
        tasks.flush();
        Map<Long, Long> counts = new LinkedHashMap<>();
        counts.put(from.getId(), tasks.countByStatus(from));
        counts.put(target.getId(), tasks.countByStatus(target));
        return new MoveResult(result, counts);
    }
}
