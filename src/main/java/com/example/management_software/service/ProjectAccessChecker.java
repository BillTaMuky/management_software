package com.example.management_software.service;

import com.example.management_software.domain.model.MemberRole;
import com.example.management_software.domain.model.ProjectMember;
import com.example.management_software.domain.model.ProjectMemberId;
import com.example.management_software.domain.model.User;
import com.example.management_software.domain.repository.ProjectMemberRepository;
import org.springframework.stereotype.Component;

import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;

@Component
public class ProjectAccessChecker {

    public static final Set<MemberRole> EDITORS =
            EnumSet.of(MemberRole.MANAGER, MemberRole.DEVELOPER, MemberRole.TESTER);

    private final ProjectMemberRepository members;

    public ProjectAccessChecker(ProjectMemberRepository members) {
        this.members = members;
    }

    public Optional<ProjectMember> findMember(Long projectId, User user) {
        if (projectId == null || user == null) return Optional.empty();
        return members.findById(new ProjectMemberId(projectId, user.getId()));
    }

    public ProjectMember requireMember(Long projectId, User user) {
        return findMember(projectId, user)
                .orElseThrow(() -> new ForbiddenException("Ви не входите до команди цього проєкту"));
    }

    public ProjectMember requireRole(Long projectId, User user, Set<MemberRole> allowed) {
        ProjectMember member = requireMember(projectId, user);
        if (!allowed.contains(member.getRole())) {
            throw new ForbiddenException("Недостатньо прав для цієї дії");
        }
        if (member.getProject().isArchived()) {
            throw new RuleViolationException("Проєкт заархівовано, зміни недоступні");
        }
        return member;
    }

    public ProjectMember requireEditor(Long projectId, User user) {
        return requireRole(projectId, user, EDITORS);
    }

    public ProjectMember requireManager(Long projectId, User user) {
        return requireRole(projectId, user, EnumSet.of(MemberRole.MANAGER));
    }
}
