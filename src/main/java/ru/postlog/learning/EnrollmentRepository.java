package ru.postlog.learning;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {
    @Modifying
    @Query("delete from Enrollment e where e.course.id = :courseId and e.student.id = :studentId")
    int removeEnrollment(long courseId, long studentId);

    boolean existsByCourseIdAndStudentId(long courseId, long studentId);
}
