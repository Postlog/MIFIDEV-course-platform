package ru.postlog.learning;

import jakarta.persistence.*;

@Entity
@Table(name = "answer_options")
public class AnswerOption extends RecordId {
    @Column(nullable = false)
    String caption;

    @Column(nullable = false)
    boolean correct;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id", nullable = false)
    Question question;
}
