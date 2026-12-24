package com.no_student_left_behind.backend.repository;

import com.no_student_left_behind.backend.entity.TaskActivity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TaskActivityRepository extends JpaRepository<TaskActivity, Long> {
    List<TaskActivity> findByTaskIdInOrderByIdDesc(List<Long> taskIds);

    @org.springframework.data.jpa.repository.Query("""
            select e from TaskActivity e join fetch e.task t join fetch t.subject s
            join fetch t.studentProfile p join fetch p.user
            where e.action = 'ESCALATE' and t.dueDate < :today
              and t.status in ('PENDING', 'IN_PROGRESS', 'NEEDS_REVISION')
              and e.id = (select max(a.id) from TaskActivity a where a.task = t and a.action = 'ESCALATE')
            order by t.dueDate, e.id
            """)
    List<TaskActivity> activeEscalations(@org.springframework.data.repository.query.Param("today") java.time.LocalDate today);

}
