package ru.postlog.learning;

import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class PlatformController {
    private final PlatformService platform;
    private final Reports reports;

    public PlatformController(PlatformService platform, Reports reports) {
        this.platform = platform;
        this.reports = reports;
    }

    record Title(String title) {}
    record ModuleInput(String title, int position) {}
    record MaterialInput(String title, String url) {}
    record Answer(long studentId, String solution) {}
    record Grade(long teacherId, Integer score, String feedback) {}
    record Choices(long studentId, Set<Long> choices) {}

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    long register(@RequestBody PlatformService.AccountInput data) {
        return platform.register(data);
    }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    long category(@RequestBody Title data) {
        return platform.category(data.title());
    }

    @GetMapping("/courses")
    List<PlatformService.Item> courses() {
        return platform.courses();
    }

    @PostMapping("/courses")
    @ResponseStatus(HttpStatus.CREATED)
    long create(@RequestBody PlatformService.CourseInput data) {
        return platform.saveCourse(null, data);
    }

    @PutMapping("/courses/{id}")
    long update(@PathVariable long id, @RequestBody PlatformService.CourseInput data) {
        return platform.saveCourse(id, data);
    }

    @DeleteMapping("/courses/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable long id) {
        platform.deleteCourse(id);
    }

    @GetMapping("/courses/{id}")
    PlatformService.CourseView course(@PathVariable long id) {
        return platform.course(id);
    }

    @PostMapping("/courses/{id}/modules")
    @ResponseStatus(HttpStatus.CREATED)
    long module(@PathVariable long id, @RequestBody ModuleInput data) {
        return platform.module(id, data.title(), data.position());
    }

    @PostMapping("/modules/{id}/lessons")
    @ResponseStatus(HttpStatus.CREATED)
    long lesson(@PathVariable long id, @RequestBody PlatformService.LessonInput data) {
        return platform.lesson(id, data);
    }

    @GetMapping("/lessons/{id}")
    PlatformService.LessonView lesson(@PathVariable long id) {
        return platform.lesson(id);
    }

    @PostMapping("/lessons/{id}/materials")
    @ResponseStatus(HttpStatus.CREATED)
    long material(@PathVariable long id, @RequestBody MaterialInput data) {
        return platform.material(id, data.title(), data.url());
    }

    @PostMapping("/courses/{id}/enroll")
    @ResponseStatus(HttpStatus.CREATED)
    long enroll(@PathVariable long id, @RequestParam long studentId) {
        return platform.enroll(id, studentId);
    }

    @DeleteMapping("/courses/{id}/enroll")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void unenroll(@PathVariable long id, @RequestParam long studentId) {
        platform.unenroll(id, studentId);
    }

    @GetMapping("/courses/{id}/students")
    List<PlatformService.Item> students(@PathVariable long id) {
        return reports.students(id);
    }

    @GetMapping("/users/{id}/courses")
    List<PlatformService.Item> enrolled(@PathVariable long id) {
        return reports.courses(id);
    }

    @PostMapping("/lessons/{id}/assignments")
    @ResponseStatus(HttpStatus.CREATED)
    long assignment(@PathVariable long id, @RequestBody PlatformService.AssignmentInput data) {
        return platform.assignment(id, data);
    }

    @PostMapping("/assignments/{id}/submissions")
    @ResponseStatus(HttpStatus.CREATED)
    long submit(@PathVariable long id, @RequestBody Answer data) {
        return platform.submit(id, data.studentId(), data.solution());
    }

    @PutMapping("/submissions/{id}/grade")
    void grade(@PathVariable long id, @RequestBody Grade data) {
        platform.grade(id, data.teacherId(), data.score(), data.feedback());
    }

    @GetMapping("/assignments/{id}/submissions")
    List<Reports.Work> submissions(@PathVariable long id) {
        return reports.submissions(null, id);
    }

    @GetMapping("/users/{id}/submissions")
    List<Reports.Work> work(@PathVariable long id) {
        return reports.submissions(id, null);
    }

    @PostMapping("/courses/{id}/quizzes")
    @ResponseStatus(HttpStatus.CREATED)
    long quiz(@PathVariable long id, @RequestBody PlatformService.QuizInput data) {
        return platform.quiz(id, data);
    }

    @GetMapping("/quizzes/{id}/questions")
    List<PlatformService.QuestionView> questions(@PathVariable long id) {
        return platform.questions(id);
    }

    @PostMapping("/quizzes/{id}/attempts")
    @ResponseStatus(HttpStatus.CREATED)
    PlatformService.Attempt takeQuiz(@PathVariable long id, @RequestBody Choices data) {
        return platform.takeQuiz(id, data.studentId(), data.choices());
    }

    @GetMapping("/users/{id}/attempts")
    List<Reports.Result> studentResults(@PathVariable long id) {
        return reports.attempts(id, null);
    }

    @GetMapping("/courses/{id}/attempts")
    List<Reports.Result> courseResults(@PathVariable long id) {
        return reports.attempts(null, id);
    }
}
