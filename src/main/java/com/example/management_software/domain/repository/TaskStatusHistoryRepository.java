package com.example.management_software.domain.repository;

import com.example.management_software.domain.model.Task;
import com.example.management_software.domain.model.TaskStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface TaskStatusHistoryRepository extends JpaRepository<TaskStatusHistory, Long> {

    @Query("""
            select h from TaskStatusHistory h join fetch h.toStatus join fetch h.changedBy
            where h.task = :task order by h.changedAt desc
            """)
    List<TaskStatusHistory> findForTask(@Param("task") Task task);

    @Query("select h from TaskStatusHistory h join fetch h.toStatus where h.task in :tasks order by h.changedAt")
    List<TaskStatusHistory> findForTasks(@Param("tasks") Collection<Task> tasks);
}
