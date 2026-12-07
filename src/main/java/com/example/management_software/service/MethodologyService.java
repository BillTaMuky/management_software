package com.example.management_software.service;

import com.example.management_software.domain.CurrentUser;
import com.example.management_software.domain.methodology.MethodologyFactory;
import com.example.management_software.domain.methodology.MethodologyFactoryProvider;
import com.example.management_software.domain.methodology.MethodologySettings;
import com.example.management_software.domain.methodology.MigrationPlan;
import com.example.management_software.domain.methodology.TaskMigrator;
import com.example.management_software.domain.model.Methodology;
import com.example.management_software.domain.model.MethodologyChange;
import com.example.management_software.domain.model.Project;
import com.example.management_software.domain.model.User;
import com.example.management_software.domain.repository.IterationRepository;
import com.example.management_software.domain.repository.MethodologyChangeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class MethodologyService {

    public record ChangeRecord(Methodology from, Methodology to, String changedBy, int movedTasks, LocalDateTime at) {
    }

    private final MethodologyFactoryProvider factories;
    private final TaskMigrator migrator;
    private final IterationRepository iterations;
    private final MethodologyChangeRepository changes;
    private final ProjectAccessChecker access;
    private final CurrentUser currentUser;

    public MethodologyService(MethodologyFactoryProvider factories, TaskMigrator migrator,
                              IterationRepository iterations, MethodologyChangeRepository changes,
                              ProjectAccessChecker access, CurrentUser currentUser) {
        this.factories = factories;
        this.migrator = migrator;
        this.iterations = iterations;
        this.changes = changes;
        this.access = access;
        this.currentUser = currentUser;
    }

    public static MethodologySettings settings(Integer wipInProgress, Integer wipTesting) {
        Map<String, Integer> limits = new LinkedHashMap<>();
        if (wipInProgress != null) limits.put("In Progress", wipInProgress);
        if (wipTesting != null) limits.put("Testing", wipTesting);
        try {
            return new MethodologySettings(limits);
        } catch (IllegalArgumentException e) {
            throw new RuleViolationException(e.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public MigrationPlan preview(Long projectId, Methodology target, MethodologySettings settings) {
        Project project = checkedProject(projectId, target);
        return migrator.migrate(project, factories.get(target), settings, true);
    }

    @Transactional
    public MigrationPlan change(Long projectId, Methodology target, MethodologySettings settings) {
        User me = currentUser.get();
        Project project = checkedProject(projectId, target);
        MethodologyFactory factory = factories.get(target);
        Methodology from = project.getMethodology();
        MigrationPlan plan = migrator.migrate(project, factory, settings, false);
        project.activate(target);
        changes.save(new MethodologyChange(project, from, target, me, plan.movedTasks()));
        return plan;
    }

    @Transactional(readOnly = true)
    public List<ChangeRecord> history(Long projectId) {
        Project p = access.requireMember(projectId, currentUser.get()).getProject();
        return changes.findHistory(p).stream()
                .map(c -> new ChangeRecord(c.getFromMethodology(), c.getToMethodology(),
                        c.getChangedBy().getFullName(), c.getMovedTasks(), c.getChangedAt()))
                .toList();
    }

    private Project checkedProject(Long projectId, Methodology target) {
        if (target == null) throw new RuleViolationException("Оберіть методологію");
        Project project = access.requireManager(projectId, currentUser.get()).getProject();
        if (target == project.getMethodology()) {
            throw new RuleViolationException("Проєкт уже працює за методологією " + target);
        }
        if (iterations.findActiveSprint(project).isPresent()) {
            throw new RuleViolationException("У проєкті є активний спринт. Закрийте його перед зміною методології");
        }
        return project;
    }
}
