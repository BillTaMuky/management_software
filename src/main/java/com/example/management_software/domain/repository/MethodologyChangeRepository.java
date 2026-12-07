package com.example.management_software.domain.repository;

import com.example.management_software.domain.model.MethodologyChange;
import com.example.management_software.domain.model.Project;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MethodologyChangeRepository extends JpaRepository<MethodologyChange, Long> {

    @Query("select c from MethodologyChange c join fetch c.changedBy where c.project = :project order by c.changedAt desc")
    List<MethodologyChange> findHistory(@Param("project") Project project);
}
