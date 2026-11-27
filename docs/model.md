# Связи учебной платформы

```mermaid
erDiagram
    Account ||--o| Profile : profile
    Account ||--o{ Course : teaches
    Category ||--o{ Course : groups
    Course }o--o{ Tag : course_tags
    Account ||--o{ Enrollment : joins
    Course ||--o{ Enrollment : has
    Course ||--o{ CourseModule : contains
    CourseModule ||--o{ Lesson : contains
    Lesson ||--o{ Material : has
    Lesson ||--o{ Assignment : sets
    Assignment ||--o{ Submission : receives
    Account ||--o{ Submission : submits
    Course ||--o{ Quiz : has
    Quiz ||--o{ Question : contains
    Question ||--o{ AnswerOption : offers
    Quiz ||--o{ QuizAttempt : records
    Account ||--o{ QuizAttempt : takes
    Course ||--o{ CourseReview : receives
    Account ||--o{ CourseReview : writes
```

У каждой сущности свой `id`. Внешние ключи связывают таблицы, а уникальные пары `course_id + student_id` и `assignment_id + student_id` защищают от повторной записи на курс и повторной сдачи задания.

Модули и уроки загружаются лениво. При удалении пустого курса Hibernate удаляет его программу каскадом. Пока на курс записаны студенты, внешний ключ в `enrollments` не даст его удалить.
