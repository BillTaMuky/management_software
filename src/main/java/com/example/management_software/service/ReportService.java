package com.example.management_software.service;

import com.example.management_software.domain.CurrentUser;
import com.example.management_software.domain.model.Iteration;
import com.example.management_software.domain.model.ProjectMember;
import com.example.management_software.domain.model.Project;
import com.example.management_software.domain.model.Task;
import com.example.management_software.domain.model.TaskVersion;
import com.example.management_software.domain.model.VersionFile;
import com.example.management_software.domain.model.VersionRelation;
import com.example.management_software.domain.repository.IterationRepository;
import com.example.management_software.domain.repository.ProjectMemberRepository;
import com.example.management_software.domain.repository.TaskRepository;
import com.example.management_software.domain.repository.TaskVersionRepository;
import com.example.management_software.domain.repository.VersionFileRepository;
import com.example.management_software.domain.repository.VersionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/** Звіти не зберігаються, а будуються під час запиту. */
@Service
public class ReportService {

    public enum ReportType { PROGRESS, WORKLOAD, VERSIONS }

    public record ProgressRow(String name, LocalDate start, LocalDate end, String state,
                              int total, int done, BigDecimal hoursTotal, BigDecimal hoursDone) {
        public int percent() {
            return total == 0 ? 0 : done * 100 / total;
        }
    }

    public record WorkloadRow(String member, String role, int open, int done, BigDecimal openHours) {
    }

    public record VersionRow(String number, LocalDateTime releasedAt, int included, int fixed, int found,
                             int builds, long buildBytes) {
    }

    public record Report(ProjectHeader project, ReportType type, LocalDate from, LocalDate to,
                         List<ProgressRow> progress, List<WorkloadRow> workload, List<VersionRow> versions) {
    }

    private final IterationRepository iterations;
    private final TaskRepository tasks;
    private final ProjectMemberRepository members;
    private final VersionRepository versions;
    private final VersionFileRepository files;
    private final TaskVersionRepository taskVersions;
    private final ProjectAccessChecker access;
    private final CurrentUser currentUser;

    public ReportService(IterationRepository iterations, TaskRepository tasks, ProjectMemberRepository members,
                         VersionRepository versions, VersionFileRepository files, TaskVersionRepository taskVersions,
                         ProjectAccessChecker access, CurrentUser currentUser) {
        this.iterations = iterations;
        this.tasks = tasks;
        this.members = members;
        this.versions = versions;
        this.files = files;
        this.taskVersions = taskVersions;
        this.access = access;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public Report build(Long projectId, ReportType type, LocalDate from, LocalDate to) {
        ProjectMember m = access.requireMember(projectId, currentUser.get());
        if (!ProjectHeader.of(m).canSeeReports()) throw new ForbiddenException("Звіти доступні менеджеру та спостерігачу");
        Project p = m.getProject();
        ReportType t = type == null ? ReportType.PROGRESS : type;
        return switch (t) {
            case PROGRESS -> new Report(ProjectHeader.of(m), t, from, to, progress(p, from, to), List.of(), List.of());
            case WORKLOAD -> new Report(ProjectHeader.of(m), t, from, to, List.of(), workload(p), List.of());
            case VERSIONS -> new Report(ProjectHeader.of(m), t, from, to, List.of(), List.of(), versionStats(p, from, to));
        };
    }

    private List<ProgressRow> progress(Project p, LocalDate from, LocalDate to) {
        List<ProgressRow> rows = iterations.findCurrent(p).stream()
                .filter(i -> (from == null || !i.getEndDate().isBefore(from)) && (to == null || !i.getStartDate().isAfter(to)))
                .sorted(Comparator.comparing(Iteration::getStartDate))
                .map(i -> row(i, tasks.findByIteration(i)))
                .collect(Collectors.toList());
        List<Task> all = tasks.findActiveByProject(p);
        rows.add(row("Увесь проєкт", null, null, p.getStatus().name(), all));
        return rows;
    }

    private static ProgressRow row(Iteration i, List<Task> list) {
        String name = (i.isSprint() ? "Спринт " : "Фаза ") + i.getName();
        return row(name, i.getStartDate(), i.getEndDate(), i.getState().name(), list);
    }

    private static ProgressRow row(String name, LocalDate start, LocalDate end, String state, List<Task> list) {
        List<Task> done = list.stream().filter(x -> x.getStatus().isDone()).toList();
        return new ProgressRow(name, start, end, state, list.size(), done.size(), hours(list), hours(done));
    }

    private List<WorkloadRow> workload(Project p) {
        List<Task> all = tasks.findBoardTasks(p);
        return members.findByProjectWithUsers(p).stream().map(m -> {
            List<Task> mine = all.stream().filter(x -> x.isAssignedTo(m.getUser())).toList();
            List<Task> open = mine.stream().filter(x -> !x.getStatus().isDone()).toList();
            return new WorkloadRow(m.getUser().getFullName(), m.getRole().name(), open.size(),
                    mine.size() - open.size(), hours(open));
        }).toList();
    }

    private List<VersionRow> versionStats(Project p, LocalDate from, LocalDate to) {
        Map<Long, List<TaskVersion>> links = taskVersions.findByProject(p).stream()
                .collect(Collectors.groupingBy(tv -> tv.getVersion().getId()));
        Map<Long, List<VersionFile>> builds = files.findByProject(p).stream()
                .collect(Collectors.groupingBy(f -> f.getVersion().getId()));
        return versions.findHistory(p).stream()
                .filter(v -> v.getReleasedAt() == null
                        || ((from == null || !v.getReleasedAt().toLocalDate().isBefore(from))
                        && (to == null || !v.getReleasedAt().toLocalDate().isAfter(to))))
                .map(v -> {
                    List<TaskVersion> l = links.getOrDefault(v.getId(), List.of());
                    List<VersionFile> b = builds.getOrDefault(v.getId(), List.of());
                    return new VersionRow(v.getVersionNumber(), v.getReleasedAt(),
                            count(l, VersionRelation.INCLUDED_IN), count(l, VersionRelation.FIXED_IN),
                            count(l, VersionRelation.FOUND_IN), b.size(),
                            b.stream().mapToLong(VersionFile::getSizeBytes).sum());
                }).toList();
    }

    private static int count(List<TaskVersion> links, VersionRelation r) {
        return (int) links.stream().filter(tv -> tv.getRelation() == r).count();
    }

    private static BigDecimal hours(List<Task> list) {
        return list.stream().map(Task::getEstimateHours).filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
