package com.example.management_software.domain.repository;

import com.example.management_software.domain.model.Comment;
import com.example.management_software.domain.model.Task;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CommentRepository extends JpaRepository<Comment, Long> {

    @Query("select c from Comment c join fetch c.author where c.task = :task order by c.createdAt")
    List<Comment> findForTask(@Param("task") Task task);
}
