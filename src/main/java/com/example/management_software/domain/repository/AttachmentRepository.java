package com.example.management_software.domain.repository;

import com.example.management_software.domain.model.Attachment;
import com.example.management_software.domain.model.Iteration;
import com.example.management_software.domain.model.Task;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AttachmentRepository extends JpaRepository<Attachment, Long> {

    @Query("select a from Attachment a join fetch a.uploadedBy where a.task = :task order by a.uploadedAt")
    List<Attachment> findForTask(@Param("task") Task task);

    @Query("select a from Attachment a join fetch a.task where a.task.iteration = :iteration order by a.uploadedAt")
    List<Attachment> findForIteration(@Param("iteration") Iteration iteration);

    @Query("select a from Attachment a join fetch a.task t join fetch t.status s join fetch s.project where a.id = :id")
    Optional<Attachment> findWithProject(@Param("id") Long id);
}
