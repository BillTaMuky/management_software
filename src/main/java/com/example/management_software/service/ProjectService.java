package com.example.management_software.service;

import com.example.management_software.domain.CurrentUser;
import com.example.management_software.domain.methodology.MethodologySettings;
import com.example.management_software.domain.model.MemberRole;
import com.example.management_software.domain.model.Methodology;
import com.example.management_software.domain.model.Project;
import com.example.management_software.domain.model.ProjectMember;
import com.example.management_software.domain.model.ProjectMemberId;
import com.example.management_software.domain.model.User;
import com.example.management_software.domain.repository.ProjectMemberRepository;
import com.example.management_software.domain.repository.ProjectRepository;
import com.example.management_software.domain.repository.UserRepository;
import com.example.management_software.service.Views.MemberView;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class ProjectService {

    private final ProjectRepository projects;
    private final ProjectMemberRepository members;
    private final UserRepository users;
    private final ProjectAccessChecker access;
    private final CurrentUser currentUser;
    private final MethodologyService methodologyService;

    public ProjectService(ProjectRepository projects, ProjectMemberRepository members, UserRepository users,
                          ProjectAccessChecker access, CurrentUser currentUser, MethodologyService methodologyService) {
        this.projects = projects;
        this.members = members;
        this.users = users;
        this.access = access;
        this.currentUser = currentUser;
        this.methodologyService = methodologyService;
    }

    @Transactional(readOnly = true)
    public List<ProjectHeader> myProjects() {
        return members.findByUserWithProjects(currentUser.get()).stream().map(ProjectHeader::of).toList();
    }

    @Transactional(readOnly = true)
    public ProjectHeader header(Long projectId) {
        return ProjectHeader.of(access.requireMember(projectId, currentUser.get()));
    }

    @Transactional
    public Long create(String name, String description, LocalDate start, LocalDate end,
                       Methodology methodology, MethodologySettings settings) {
        checkDates(start, end);
        User me = currentUser.get();
        Project project = new Project(name.trim(), description);
        project.setStartDate(start);
        project.setEndDate(end);
        projects.saveAndFlush(project);
        members.saveAndFlush(new ProjectMember(project, me, MemberRole.MANAGER));
        if (methodology != null) {
            methodologyService.change(project.getId(), methodology, settings);
        }
        return project.getId();
    }

    @Transactional
    public void update(Long projectId, String name, String description, LocalDate start, LocalDate end) {
        checkDates(start, end);
        Project p = access.requireManager(projectId, currentUser.get()).getProject();
        p.setName(name.trim());
        p.setDescription(description);
        p.setStartDate(start);
        p.setEndDate(end);
    }

    @Transactional
    public void archive(Long projectId) {
        access.requireManager(projectId, currentUser.get()).getProject().archive();
    }

    @Transactional(readOnly = true)
    public List<MemberView> team(Long projectId) {
        Project p = access.requireMember(projectId, currentUser.get()).getProject();
        return members.findByProjectWithUsers(p).stream().map(MemberView::of).toList();
    }

    @Transactional
    public void addMember(Long projectId, String email, MemberRole role) {
        Project p = access.requireManager(projectId, currentUser.get()).getProject();
        User user = users.findByEmailIgnoreCase(email.trim())
                .orElseThrow(() -> new RuleViolationException("Користувача " + email + " не знайдено. Він має спершу зареєструватися"));
        if (members.existsById(new ProjectMemberId(projectId, user.getId()))) {
            throw new RuleViolationException(user.getFullName() + " вже входить до команди");
        }
        members.save(new ProjectMember(p, user, role));
    }

    @Transactional
    public void changeRole(Long projectId, Long userId, MemberRole role) {
        Project p = access.requireManager(projectId, currentUser.get()).getProject();
        ProjectMember m = members.findById(new ProjectMemberId(projectId, userId))
                .orElseThrow(() -> new NotFoundException("Учасника не знайдено"));
        if (m.isManager() && role != MemberRole.MANAGER) requireAnotherManager(p);
        m.setRole(role);
    }

    @Transactional
    public void removeMember(Long projectId, Long userId) {
        Project p = access.requireManager(projectId, currentUser.get()).getProject();
        ProjectMember m = members.findById(new ProjectMemberId(projectId, userId))
                .orElseThrow(() -> new NotFoundException("Учасника не знайдено"));
        if (m.isManager()) requireAnotherManager(p);
        members.delete(m);
    }

    private void requireAnotherManager(Project p) {
        if (members.countByProjectAndRole(p, MemberRole.MANAGER) <= 1) {
            throw new RuleViolationException("У проєкті має залишитися хоча б один менеджер");
        }
    }

    private static void checkDates(LocalDate start, LocalDate end) {
        if (start != null && end != null && end.isBefore(start)) {
            throw new RuleViolationException("Дата завершення раніше за дату початку");
        }
    }
}
