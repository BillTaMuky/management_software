package com.example.management_software.domain.repository;

import com.example.management_software.domain.model.Project;
import com.example.management_software.domain.model.Task;
import com.example.management_software.domain.model.TaskVersion;
import com.example.management_software.domain.model.TaskVersionId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TaskVersionRepository extends JpaRepository<TaskVersion, TaskVersionId> {

    @Query("select tv from TaskVersion tv join fetch tv.version where tv.task = :task")
    List<TaskVersion> findForTask(@Param("task") Task task);

    @Query("select tv from TaskVersion tv join fetch tv.task join fetch tv.version v where v.project = :project")
    List<TaskVersion> findByProject(@Param("project") Project project);
}
