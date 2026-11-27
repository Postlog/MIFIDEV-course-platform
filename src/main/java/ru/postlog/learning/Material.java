package ru.postlog.learning;

import jakarta.persistence.*;

@Entity
@Table(name = "materials")
public class Material extends RecordId {
    @Column(nullable = false)
    String title;

    @Column(nullable = false)
    String url;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lesson_id", nullable = false)
    Lesson lesson;
}
