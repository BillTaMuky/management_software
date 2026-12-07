package com.example.management_software.domain.repository;

import com.example.management_software.domain.model.MemberRole;
import com.example.management_software.domain.model.Project;
import com.example.management_software.domain.model.ProjectMember;
import com.example.management_software.domain.model.ProjectMemberId;
import com.example.management_software.domain.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ProjectMemberRepository extends JpaRepository<ProjectMember, ProjectMemberId> {

    @Query("select m from ProjectMember m join fetch m.user where m.project = :project order by m.role, m.user.fullName")
    List<ProjectMember> findByProjectWithUsers(@Param("project") Project project);

    @Query("select m from ProjectMember m join fetch m.project p where m.user = :user order by p.createdAt desc")
    List<ProjectMember> findByUserWithProjects(@Param("user") User user);

    long countByProjectAndRole(Project project, MemberRole role);
}
