package ru.postlog.learning;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "submissions", uniqueConstraints = @UniqueConstraint(columnNames = {"assignment_id", "student_id"}))
public class Submission extends RecordId {
    @Column(nullable = false, columnDefinition = "text")
    String solution;

    @Column(nullable = false)
    Instant submittedAt;

    Integer score;

    @Column(nullable = true, columnDefinition = "text")
    String feedback;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assignment_id", nullable = false)
    Assignment assignment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    Account student;
}
