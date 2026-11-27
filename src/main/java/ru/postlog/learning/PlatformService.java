package ru.postlog.learning;

import jakarta.persistence.EntityManager;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.hibernate.Hibernate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class PlatformService {
    private final EntityManager em;
    private final EnrollmentRepository enrollments;

    public PlatformService(EntityManager em, EnrollmentRepository enrollments) {
        this.em = em;
        this.enrollments = enrollments;
    }

    public record CourseInput(String title, String description, long teacherId, long categoryId) {}
    public record AccountInput(String name, String email, Role role) {}
    public record LessonInput(String title, int position, String content) {}
    public record AssignmentInput(String title, String instructions, int maxScore, Instant dueAt) {}
    public record OptionInput(String caption, boolean correct) {}
    public record QuestionInput(String prompt, List<OptionInput> options) {}
    public record QuizInput(String title, List<QuestionInput> questions) {}
    public record Attempt(long id, int score, int total) {}
    public record Item(long id, String title) {}
    public record ModuleView(long id, String title, List<Item> lessons) {}
    public record CourseView(long id, String title, String description, List<ModuleView> modules) {}
    public record LessonView(long id, String title, String content, List<MaterialView> materials, List<TaskView> assignments) {}
    public record MaterialView(long id, String title, String url) {}
    public record TaskView(long id, String title, String instructions, int maxScore, Instant dueAt) {}
    public record OptionView(long id, String caption) {}
    public record QuestionView(long id, String prompt, List<OptionView> options) {}

    private <T> T find(Class<T> type, long id) {
        T row = em.find(type, id);
        if (row == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, type.getSimpleName() + " #" + id);
        return Hibernate.unproxy(row, type);
    }

    private static String text(String value) {
        require(value != null && !value.isBlank(), "Обязательное поле пусто");
        return value.strip();
    }

    private static String shortText(String value) {
        String result = text(value);
        require(result.codePointCount(0, result.length()) <= 255, "Максимальная длина поля — 255 символов");
        return result;
    }

    private static void require(boolean ok, String message) {
        if (!ok) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private long insert(RecordId item) {
        em.persist(item);
        return item.getId();
    }

    public long register(AccountInput data) {
        Account user = new Account();
        user.name = shortText(data.name());
        user.email = shortText(data.email()).toLowerCase(Locale.ROOT);
        require(user.email.matches("[^@\\s]+@[^@\\s]+") && data.role() != null, "Проверьте почту и роль");
        user.role = data.role();
        return insert(user);
    }

    public long category(String name) {
        Category category = new Category();
        category.name = shortText(name);
        return insert(category);
    }

    public long saveCourse(Long id, CourseInput data) {
        Course course = id == null ? new Course() : find(Course.class, id);
        course.title = shortText(data.title());
        course.description = data.description();
        course.category = find(Category.class, data.categoryId());
        course.teacher = find(Account.class, data.teacherId());
        require(course.teacher.role == Role.TEACHER, "Курс ведёт преподаватель");
        if (id == null) return insert(course);
        return id;
    }

    public void deleteCourse(long id) {
        em.remove(find(Course.class, id));
        em.flush();
    }

    public long module(long courseId, String title, int position) {
        require(position > 0, "Порядковый номер должен быть положительным");
        CourseModule module = new CourseModule();
        module.course = find(Course.class, courseId);
        module.title = shortText(title);
        module.position = position;
        return insert(module);
    }

    public long lesson(long moduleId, LessonInput input) {
        require(input.position() > 0, "Порядковый номер должен быть положительным");
        Lesson lesson = new Lesson();
        lesson.module = find(CourseModule.class, moduleId);
        lesson.title = shortText(input.title());
        lesson.content = text(input.content());
        lesson.position = input.position();
        return insert(lesson);
    }

    @Transactional(readOnly = true)
    public LessonView lesson(long id) {
        Lesson lesson = find(Lesson.class, id);
        return new LessonView(id, lesson.title, lesson.content,
                lesson.materials.stream().map(m -> new MaterialView(m.getId(), m.title, m.url)).toList(),
                lesson.assignments.stream()
                        .map(a -> new TaskView(a.getId(), a.title, a.instructions, a.maxScore, a.dueAt)).toList());
    }

    public long material(long lessonId, String title, String url) {
        Material material = new Material();
        material.lesson = find(Lesson.class, lessonId);
        material.title = shortText(title);
        material.url = shortText(url);
        try {
            URI address = URI.create(material.url);
            require(address.getHost() != null && ("https".equalsIgnoreCase(address.getScheme())
                    || "http".equalsIgnoreCase(address.getScheme())), "Укажите HTTP(S)-ссылку на материал");
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Некорректная ссылка на материал");
        }
        return insert(material);
    }

    public long enroll(long courseId, long studentId) {
        Enrollment enrollment = new Enrollment();
        enrollment.course = find(Course.class, courseId);
        enrollment.student = find(Account.class, studentId);
        require(enrollment.student.role == Role.STUDENT, "Записаться может студент");
        enrollment.joinedAt = Instant.now();
        return insert(enrollment);
    }

    public void unenroll(long courseId, long studentId) {
        if (enrollments.removeEnrollment(courseId, studentId) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Запись на курс не найдена");
        }
    }

    private Account enrolled(long courseId, long studentId) {
        Account user = find(Account.class, studentId);
        require(enrollments.existsByCourseIdAndStudentId(courseId, studentId), "Студент не записан на курс");
        return user;
    }

    public long assignment(long lessonId, AssignmentInput data) {
        Assignment task = new Assignment();
        task.lesson = find(Lesson.class, lessonId);
        task.title = shortText(data.title());
        task.instructions = text(data.instructions());
        require(data.maxScore() > 0, "Максимальный балл должен быть положительным");
        task.maxScore = data.maxScore();
        task.dueAt = data.dueAt();
        return insert(task);
    }

    public long submit(long assignmentId, long studentId, String solution) {
        Assignment task = find(Assignment.class, assignmentId);
        Long courseId = em.createQuery("select a.lesson.module.course.id from Assignment a where a.id=:id", Long.class)
                .setParameter("id", assignmentId).getSingleResult();
        require(task.dueAt == null || !Instant.now().isAfter(task.dueAt), "Срок сдачи прошёл");
        Submission result = new Submission();
        result.assignment = task;
        result.student = enrolled(courseId, studentId);
        result.solution = text(solution);
        result.submittedAt = Instant.now();
        return insert(result);
    }

    public void grade(long id, long teacherId, Integer score, String feedback) {
        Submission submission = find(Submission.class, id);
        long owner = em.createQuery("select s.assignment.lesson.module.course.teacher.id from Submission s where s.id=:id", Long.class)
                .setParameter("id", id).getSingleResult();
        require(owner == teacherId, "Оценку выставляет преподаватель курса");
        require(score != null && score >= 0 && score <= find(Assignment.class, submission.assignment.getId()).maxScore, "Балл вне диапазона");
        submission.score = score;
        submission.feedback = feedback;
    }

    public long quiz(long courseId, QuizInput data) {
        Quiz quiz = new Quiz();
        quiz.course = find(Course.class, courseId);
        quiz.title = shortText(data.title());
        require(data.questions() != null && !data.questions().isEmpty(), "Добавьте вопросы");
        for (QuestionInput input : data.questions()) {
            require(input != null && input.options() != null && input.options().size() >= 2,
                    "Нужно два варианта или больше");
            require(input.options().stream().allMatch(o -> o != null)
                    && input.options().stream().filter(OptionInput::correct).count() == 1,
                    "Требуется ровно один правильный вариант");
            Question question = new Question();
            question.quiz = quiz;
            question.prompt = shortText(input.prompt());
            quiz.questions.add(question);
            for (OptionInput item : input.options()) {
                AnswerOption option = new AnswerOption();
                option.question = question;
                option.caption = shortText(item.caption());
                option.correct = item.correct();
                question.options.add(option);
            }
        }
        return insert(quiz);
    }

    @Transactional(readOnly = true)
    public List<QuestionView> questions(long quizId) {
        return find(Quiz.class, quizId).questions.stream()
                .map(q -> new QuestionView(q.getId(), q.prompt, q.options.stream()
                        .map(o -> new OptionView(o.getId(), o.caption)).toList())).toList();
    }

    public Attempt takeQuiz(long quizId, long studentId, Set<Long> choices) {
        Quiz quiz = find(Quiz.class, quizId);
        QuizAttempt attempt = new QuizAttempt();
        attempt.quiz = quiz;
        attempt.student = enrolled(quiz.course.getId(), studentId);
        attempt.total = quiz.questions.size();
        require(choices != null && choices.size() == attempt.total, "Ответьте один раз на каждый вопрос");
        for (Question question : quiz.questions) {
            var selected = question.options.stream().filter(o -> choices.contains(o.getId())).toList();
            require(selected.size() == 1, "Выбранный вариант не соответствует вопросу");
            if (selected.get(0).correct) attempt.score++;
        }
        attempt.takenAt = Instant.now();
        return new Attempt(insert(attempt), attempt.score, attempt.total);
    }

    @Transactional(readOnly = true)
    public List<Item> courses() {
        return em.createQuery("from Course order by title, id", Course.class).getResultList()
                .stream().map(c -> new Item(c.getId(), c.title)).toList();
    }

    @Transactional(readOnly = true)
    public CourseView course(long id) {
        Course course = find(Course.class, id);
        return new CourseView(id, course.title, course.description, course.modules.stream()
                .map(m -> new ModuleView(m.getId(), m.title, m.lessons.stream()
                        .map(l -> new Item(l.getId(), l.title)).toList())).toList());
    }
}
