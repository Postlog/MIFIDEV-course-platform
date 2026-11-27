package ru.postlog.learning;

import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("demo")
public class DemoCatalog implements CommandLineRunner {
    private final PlatformService platform;
    private final CourseRepository courses;

    public DemoCatalog(PlatformService platform, CourseRepository courses) {
        this.platform = platform;
        this.courses = courses;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (courses.count() != 0) return;
        long teacher = platform.register(new PlatformService.AccountInput("Нина Миронова", "nina@example.org", Role.TEACHER));
        long student = platform.register(new PlatformService.AccountInput("Илья Волков", "ilya@example.org", Role.STUDENT));
        long category = platform.category("Разработка");
        long course = platform.saveCourse(null, new PlatformService.CourseInput(
                "Hibernate на практике", "От модели данных до проверенной транзакции", teacher, category));
        long module = platform.module(course, "Жизненный цикл сущности", 1);
        long lesson = platform.lesson(module, new PlatformService.LessonInput("Состояния сущности", 1,
                "Сравните managed и detached после завершения транзакции."));
        platform.material(lesson, "Руководство Hibernate", "https://hibernate.org/orm/documentation/");
        platform.assignment(lesson, new PlatformService.AssignmentInput(
                "Удаление сирот", "Проверьте orphanRemoval на дочерней коллекции.", 10, null));
        platform.enroll(course, student);
        platform.quiz(course, new PlatformService.QuizInput("Persistence context", List.of(
                new PlatformService.QuestionInput("Какой метод синхронизирует изменения с БД?", List.of(
                        new PlatformService.OptionInput("flush", true), new PlatformService.OptionInput("clear", false))))));
    }
}
