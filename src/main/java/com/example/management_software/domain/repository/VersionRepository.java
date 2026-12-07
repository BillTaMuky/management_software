package com.example.management_software.domain.repository;

import com.example.management_software.domain.model.Project;
import com.example.management_software.domain.model.Version;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface VersionRepository extends JpaRepository<Version, Long> {

    @Query("select v from Version v join fetch v.createdBy where v.project = :project order by v.releasedAt desc nulls last, v.id desc")
    List<Version> findHistory(@Param("project") Project project);

    boolean existsByProjectAndVersionNumberIgnoreCase(Project project, String versionNumber);
}
