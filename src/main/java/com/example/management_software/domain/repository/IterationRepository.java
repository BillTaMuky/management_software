package com.example.management_software.domain.repository;

import com.example.management_software.domain.model.Iteration;
import com.example.management_software.domain.model.IterationState;
import com.example.management_software.domain.model.Project;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface IterationRepository extends JpaRepository<Iteration, Long> {

    @Query("select i from Iteration i where i.project = :project and i.phase is null and i.archived = false order by i.startDate")
    List<Iteration> findSprints(@Param("project") Project project);

    @Query("select i from Iteration i where i.project = :project and i.phase is not null and i.archived = false order by i.startDate, i.id")
    List<Iteration> findPhases(@Param("project") Project project);

    @Query("select i from Iteration i where i.project = :project and i.archived = true")
    List<Iteration> findArchived(@Param("project") Project project);

    @Query("select i from Iteration i where i.project = :project and i.archived = false")
    List<Iteration> findCurrent(@Param("project") Project project);

    @Query("""
            select i from Iteration i where i.project = :project and i.phase is null
            and i.archived = false and i.state = :state order by i.startDate
            """)
    List<Iteration> findSprintsInState(@Param("project") Project project, @Param("state") IterationState state);

    default Optional<Iteration> findActiveSprint(Project project) {
        return findSprintsInState(project, IterationState.ACTIVE).stream().findFirst();
    }

    @Query("""
            select count(i) from Iteration i
            where i.project = :project and i.phase is null and i.archived = false
            and i.startDate <= :end and i.endDate >= :start
            """)
    long countOverlappingSprints(@Param("project") Project project,
                           @Param("start") LocalDate start, @Param("end") LocalDate end);

    boolean existsByProjectAndNameIgnoreCase(Project project, String name);
}
