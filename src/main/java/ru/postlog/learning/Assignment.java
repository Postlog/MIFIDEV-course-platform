package ru.postlog.learning;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "assignments")
public class Assignment extends RecordId {
    @Column(nullable = false)
    String title;

    @Column(nullable = false, columnDefinition = "text")
    String instructions;

    @Column(nullable = false)
    int maxScore;

    Instant dueAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lesson_id", nullable = false)
    Lesson lesson;
}
