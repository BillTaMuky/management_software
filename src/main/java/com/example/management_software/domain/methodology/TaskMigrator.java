package com.example.management_software.domain.methodology;

import com.example.management_software.domain.model.Iteration;
import com.example.management_software.domain.model.Project;
import com.example.management_software.domain.model.StatusCategory;
import com.example.management_software.domain.model.Task;
import com.example.management_software.domain.model.TaskStatus;
import com.example.management_software.domain.repository.IterationRepository;
import com.example.management_software.domain.repository.TaskRepository;
import com.example.management_software.domain.repository.TaskStatusRepository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
    Перебудова дошки під іншу методологію. З dryRun = true лише рахує наслідки.
    Колонки й ітерації не видаляються: зайві архівуються, а збіжні за назвою й категорією
    (зокрема заархівовані раніше) використовуються повторно.
 */
public class TaskMigrator {

    private final TaskStatusRepository statuses;
    private final TaskRepository tasks;
    private final IterationRepository iterations;

    public TaskMigrator(TaskStatusRepository statuses, TaskRepository tasks, IterationRepository iterations) {
        this.statuses = statuses;
        this.tasks = tasks;
        this.iterations = iterations;
    }

    public MigrationPlan migrate(Project project, MethodologyFactory target, MethodologySettings settings, boolean dryRun) {
        List<TaskStatus> existing = statuses.findByProject(project);
        List<TaskStatus> wanted = target.createStatuses(project, settings);

        List<TaskStatus> finalColumns = new ArrayList<>();
        List<String> newColumns = new ArrayList<>();
        for (TaskStatus w : wanted) {
            Optional<TaskStatus> reuse = existing.stream()
                    .filter(e -> e.getName().equalsIgnoreCase(w.getName()) && e.getCategory() == w.getCategory())
                    .min(Comparator.comparing(TaskStatus::isArchived));
            if (reuse.isPresent() && !reuse.get().isArchived()) {
                finalColumns.add(reuse.get());
            } else {
                finalColumns.add(reuse.orElse(w));
                newColumns.add(w.getName());
            }
        }
        List<TaskStatus> toArchive = existing.stream()
                .filter(e -> !e.isArchived() && !finalColumns.contains(e)).toList();

        List<Task> projectTasks = tasks.findActiveByProject(project);
        Map<Task, TaskStatus> moves = new HashMap<>();
        for (Task t : projectTasks) {
            TaskStatus dest = firstWithCategory(wanted, finalColumns, t.getStatus().getCategory());
            if (!dest.equals(t.getStatus())) moves.put(t, dest);
        }

        List<Iteration> current = iterations.findCurrent(project);
        List<Iteration> archivedOwn = iterations.findArchived(project).stream().filter(target::ownsIteration).toList();
        List<Iteration> iterationsToArchive = current.stream().filter(i -> !target.ownsIteration(i)).toList();
        boolean hasOwn = current.stream().anyMatch(target::ownsIteration) || !archivedOwn.isEmpty();
        List<Iteration> created = hasOwn ? List.of() : target.createPlanningStructure(project);

        MigrationPlan plan = new MigrationPlan(moves.size(),
                toArchive.stream().map(TaskStatus::getName).toList(), newColumns,
                iterationsToArchive.size(), archivedOwn.size(), created.size());
        if (dryRun) return plan;

        // Спершу архівуємо всі активні колонки, інакше часткові унікальні індекси
        // (назва, позиція серед неархівних) спрацюють посеред перестановки.
        existing.stream().filter(e -> !e.isArchived()).forEach(TaskStatus::archive);
        statuses.saveAllAndFlush(existing);

        for (int i = 0; i < finalColumns.size(); i++) {
            TaskStatus col = finalColumns.get(i);
            TaskStatus spec = wanted.get(i);
            col.restore();
            col.setPosition(spec.getPosition());
            col.setWipLimit(spec.getWipLimit());
        }
        statuses.saveAllAndFlush(finalColumns);

        Map<TaskStatus, Integer> nextPosition = new HashMap<>();
        for (Task t : projectTasks) {
            if (!moves.containsKey(t)) nextPosition.merge(t.getStatus(), t.getPosition() + 1, Math::max);
        }
        moves.entrySet().stream()
                .sorted(Comparator.comparing((Map.Entry<Task, TaskStatus> e) -> e.getKey().getPosition()))
                .forEach(e -> {
                    int pos = nextPosition.merge(e.getValue(), 1, Integer::sum);
                    e.getKey().moveTo(e.getValue(), pos - 1);
                });

        iterationsToArchive.forEach(Iteration::archive);
        archivedOwn.forEach(Iteration::restore);
        iterations.saveAll(iterationsToArchive);
        iterations.saveAll(archivedOwn);
        iterations.saveAll(created);
        return plan;
    }

    private static TaskStatus firstWithCategory(List<TaskStatus> wanted, List<TaskStatus> finalColumns, StatusCategory c) {
        for (int i = 0; i < wanted.size(); i++) {
            if (wanted.get(i).getCategory() == c) return finalColumns.get(i);
        }
        return finalColumns.getFirst();
    }
}
