package com.example.management_software.service;

import com.example.management_software.domain.model.MemberRole;
import com.example.management_software.domain.model.Methodology;
import com.example.management_software.domain.model.Project;
import com.example.management_software.domain.model.ProjectMember;
import com.example.management_software.domain.model.ProjectStatus;

import java.time.LocalDate;

/** Дані проєкту й роль поточного користувача, вже вийняті з сесії Hibernate (для шаблонів). */
public record ProjectHeader(Long id, String name, String description, Methodology methodology,
                            ProjectStatus status, LocalDate startDate, LocalDate endDate, MemberRole myRole) {

    public static ProjectHeader of(ProjectMember m) {
        Project p = m.getProject();
        return new ProjectHeader(p.getId(), p.getName(), p.getDescription(), p.getMethodology(),
                p.getStatus(), p.getStartDate(), p.getEndDate(), m.getRole());
    }

    public boolean isManager() {
        return myRole == MemberRole.MANAGER;
    }

    public boolean canEdit() {
        return myRole != MemberRole.OBSERVER && status != ProjectStatus.ARCHIVED;
    }

    public boolean canManage() {
        return isManager() && status != ProjectStatus.ARCHIVED;
    }

    public boolean canSeeReports() {
        return myRole == MemberRole.MANAGER || myRole == MemberRole.OBSERVER;
    }

    public boolean isDraft() {
        return status == ProjectStatus.DRAFT;
    }

    public boolean isArchived() {
        return status == ProjectStatus.ARCHIVED;
    }

    public boolean isAgile() {
        return methodology == Methodology.AGILE;
    }

    public boolean isKanban() {
        return methodology == Methodology.KANBAN;
    }

    public boolean isRup() {
        return methodology == Methodology.RUP;
    }
}
