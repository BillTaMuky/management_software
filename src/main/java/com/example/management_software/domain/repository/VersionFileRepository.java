package com.example.management_software.domain.repository;

import com.example.management_software.domain.model.Project;
import com.example.management_software.domain.model.VersionFile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface VersionFileRepository extends JpaRepository<VersionFile, Long> {

    @Query("select f from VersionFile f join fetch f.version v where v.project = :project")
    List<VersionFile> findByProject(@Param("project") Project project);

    @Query("select f from VersionFile f join fetch f.version v join fetch v.project where f.id = :id")
    Optional<VersionFile> findWithProject(@Param("id") Long id);
}
