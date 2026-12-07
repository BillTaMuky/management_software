package com.example.management_software.domain.repository;

import com.example.management_software.domain.model.Iteration;
import com.example.management_software.domain.model.Project;
import com.example.management_software.domain.model.Task;
import com.example.management_software.domain.model.TaskStatus;
import com.example.management_software.domain.model.TaskType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TaskRepository extends JpaRepository<Task, Long> {

    long countByStatus(TaskStatus status);

    // Дошка: один запит на всі картки разом зі статусами й виконавцями
    @Query("""
            select t from Task t
            join fetch t.status s
            left join fetch t.iteration
            left join fetch t.assignees a
            left join fetch a.user
            where s.project = :project and s.archived = false
            order by s.position, t.position
            """)
    List<Task> findBoardTasks(@Param("project") Project project);

    @Query("select t from Task t join fetch t.status s where s.project = :project and s.archived = false")
    List<Task> findActiveByProject(@Param("project") Project project);

    @Query("select t from Task t join fetch t.status s where s.project = :project order by t.id")
    List<Task> findAllByProject(@Param("project") Project project);

    @Query("""
            select t from Task t join fetch t.status s
            where s.project = :project and s.archived = false and t.iteration is null
            and s.category <> com.example.management_software.domain.model.StatusCategory.DONE
            order by t.id
            """)
    List<Task> findBacklog(@Param("project") Project project);

    @Query("select t from Task t join fetch t.status where t.iteration = :iteration order by t.id")
    List<Task> findByIteration(@Param("iteration") Iteration iteration);

    @Query("select t from Task t join fetch t.status s where s.project = :project and t.type = :type order by t.id")
    List<Task> findByProjectAndType(@Param("project") Project project, @Param("type") TaskType type);

    List<Task> findByParent(Task parent);

    List<Task> findByStatusOrderByPositionAsc(TaskStatus status);

    @Query("select coalesce(max(t.position), 0) from Task t where t.status = :status")
    int maxPosition(@Param("status") TaskStatus status);

    @Query("select t from Task t join fetch t.status s join fetch s.project where t.id = :id")
    Optional<Task> findWithProject(@Param("id") Long id);
}
