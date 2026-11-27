package ru.postlog.learning;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;

public interface CourseRepository extends JpaRepository<Course, Long> {
    @EntityGraph(attributePaths = "modules")
    Optional<Course> findWithModulesById(Long id);
}
