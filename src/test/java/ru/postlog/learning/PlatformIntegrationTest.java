package ru.postlog.learning;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.hibernate.LazyInitializationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
class PlatformIntegrationTest {
    @Autowired PlatformService service;
    @Autowired Reports reports;
    @Autowired CourseRepository courses;
    @Autowired CourseModuleRepository modules;
    @Autowired LessonRepository lessons;
    @Autowired ProfileRepository profiles;
    @Autowired TagRepository tags;
    @Autowired AccountRepository accounts;
    @Autowired TransactionTemplate tx;
    long teacher, student, category, course, module, lesson;

    @BeforeEach
    void createCourse() {
        String suffix = UUID.randomUUID().toString();
        teacher = service.register(new PlatformService.AccountInput("Нина", "teacher" + suffix + "@example.org", Role.TEACHER));
        student = service.register(new PlatformService.AccountInput("Илья", "student" + suffix + "@example.org", Role.STUDENT));
        category = service.category("Разработка " + suffix);
        course = service.saveCourse(null, new PlatformService.CourseInput("JPA", "Практика", teacher, category));
        module = service.module(course, "Основы", 1);
        lesson = service.lesson(module, new PlatformService.LessonInput("Транзакция", 1, "Текст"));
    }

    @Test void courseStructureSurvivesTransaction() {
        assertThat(service.course(course).modules().get(0).lessons())
                .containsExactly(new PlatformService.Item(lesson, "Транзакция"));
    }

    @Test void updatePreservesCourseId() {
        assertThat(service.saveCourse(course, new PlatformService.CourseInput("ORM", "Новое описание", teacher, category)))
                .isEqualTo(course);
        assertThat(service.course(course).title()).isEqualTo("ORM");
    }

    @Test void deleteCascadesToLessons() {
        service.deleteCourse(course);
        assertThat(courses.existsById(course)).isFalse();
        assertThat(modules.existsById(module)).isFalse();
        assertThat(lessons.existsById(lesson)).isFalse();
    }

    @Test void enrolledCourseCannotBeDeleted() {
        service.enroll(course, student);
        assertThatThrownBy(() -> service.deleteCourse(course)).isInstanceOf(RuntimeException.class);
        assertThat(service.course(course).modules()).hasSize(1);
    }

    @Test void collectionsAreLazyAndGraphCanLoadThem() {
        Course detached = courses.findById(course).orElseThrow();
        assertThatThrownBy(() -> detached.modules.size()).isInstanceOf(LazyInitializationException.class);
        assertThat(courses.findWithModulesById(course).orElseThrow().modules).hasSize(1);
    }

    @Test void enrollmentAvailableToTeacherAndStudent() {
        service.enroll(course, student);
        assertThat(reports.students(course)).containsExactly(new PlatformService.Item(student, "Илья"));
        assertThat(reports.courses(student)).containsExactly(new PlatformService.Item(course, "JPA"));
    }

    @Test void duplicateEnrollmentBlockedByDatabase() {
        service.enroll(course, student);
        assertThatThrownBy(() -> service.enroll(course, student)).isInstanceOf(RuntimeException.class);
        assertThat(reports.students(course)).hasSize(1);
    }

    @Test void enrollmentValidatesRole() {
        assertThatThrownBy(() -> service.enroll(course, teacher)).isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> service.saveCourse(null, new PlatformService.CourseInput("Курс", "", student, category)))
                .isInstanceOf(ResponseStatusException.class);
    }

    @Test void submitAndGrade() {
        service.enroll(course, student);
        long task = assignment(null);
        long work = service.submit(task, student, "Запрос JPQL");
        service.grade(work, teacher, 8, "Принято");
        var grade = new Reports.Work(work, task, student, "Запрос JPQL", 8, "Принято");
        assertThat(reports.submissions(student, null)).containsExactly(grade);
        assertThat(reports.submissions(null, task)).containsExactly(grade);
    }

    @Test void honorEnrollmentAndDeadline() {
        long task = assignment(null);
        assertThatThrownBy(() -> service.submit(task, student, "Решение")).isInstanceOf(ResponseStatusException.class);
        service.enroll(course, student);
        long expired = assignment(Instant.EPOCH);
        assertThatThrownBy(() -> service.submit(expired, student, "Решение")).isInstanceOf(ResponseStatusException.class);
    }

    @Test void invalidGradeRollsBack() {
        service.enroll(course, student);
        long work = service.submit(assignment(null), student, "JPQL");
        assertThatThrownBy(() -> service.grade(work, teacher, 11, ""))
                .isInstanceOf(ResponseStatusException.class);
        assertThat(reports.submissions(student, null).get(0).score()).isNull();
    }

    @Test void correctAndIncorrectQuizAnswersAreRecorded() {
        service.enroll(course, student);
        long quiz = quiz();
        var options = service.questions(quiz).get(0).options();
        long right = options.stream().filter(o -> o.caption().equals("flush")).findFirst().orElseThrow().id();
        long wrong = options.stream().filter(o -> o.caption().equals("clear")).findFirst().orElseThrow().id();
        assertThat(service.takeQuiz(quiz, student, Set.of(right)).score()).isOne();
        assertThat(service.takeQuiz(quiz, student, Set.of(wrong)).score()).isZero();
        assertThat(reports.attempts(student, null)).isEqualTo(reports.attempts(null, course)).hasSize(2);
    }

    @Test void rejectAnswerFromDifferentQuiz() {
        service.enroll(course, student);
        long quiz = quiz();
        long foreign = service.questions(quiz()).get(0).options().get(0).id();
        assertThatThrownBy(() -> service.takeQuiz(quiz, student, Set.of(foreign))).isInstanceOf(ResponseStatusException.class);
        assertThat(reports.attempts(student, null)).isEmpty();
    }

    @Test void moduleOrderIsUniqueWithinCourse() {
        assertThatThrownBy(() -> service.module(course, "Повтор", 1)).isInstanceOf(RuntimeException.class);
        service.module(course, "Следующий", 2);
        assertThat(service.course(course).modules()).extracting(PlatformService.ModuleView::title)
                .containsExactly("Основы", "Следующий");
    }

    @Test void profileAndCourseTagPersist() {
        tx.executeWithoutResult(status -> {
            Profile profile = new Profile();
            profile.account = accounts.getReferenceById(student);
            profile.bio = "Студент";
            profiles.save(profile);
            Tag tag = new Tag();
            tag.name = "hibernate-" + course;
            tags.save(tag);
            courses.findById(course).orElseThrow().tags.add(tag);
        });
        tx.executeWithoutResult(status -> assertThat(courses.findById(course).orElseThrow().tags)
                .extracting(t -> t.name).containsExactly("hibernate-" + course));
    }

    private long assignment(Instant due) {
        return service.assignment(lesson, new PlatformService.AssignmentInput("Задание", "Напишите запрос", 10, due));
    }

    private long quiz() {
        return service.quiz(course, new PlatformService.QuizInput("Тест", List.of(
                new PlatformService.QuestionInput("Синхронизация с БД?", List.of(
                        new PlatformService.OptionInput("flush", true), new PlatformService.OptionInput("clear", false))))));
    }
}
