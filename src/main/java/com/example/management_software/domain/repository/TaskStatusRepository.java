package com.example.management_software.domain.repository;

import com.example.management_software.domain.model.Project;
import com.example.management_software.domain.model.TaskStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TaskStatusRepository extends JpaRepository<TaskStatus, Long> {

    List<TaskStatus> findByProjectAndArchivedFalseOrderByPositionAsc(Project project);

    List<TaskStatus> findByProject(Project project);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from TaskStatus s where s.id = :id")
    Optional<TaskStatus> findByIdForUpdate(@Param("id") Long id);
}
