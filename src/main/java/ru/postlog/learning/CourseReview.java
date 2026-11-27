package ru.postlog.learning;

import jakarta.persistence.*;

@Entity
@Table(name = "course_reviews", uniqueConstraints = @UniqueConstraint(columnNames = {"course_id", "student_id"}))
public class CourseReview extends RecordId {
    @Column(nullable = false)
    int rating;

    @Column(nullable = true, columnDefinition = "text")
    String comment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id", nullable = false)
    Course course;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    Account student;
}
