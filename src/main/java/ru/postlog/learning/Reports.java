package ru.postlog.learning;

import jakarta.persistence.EntityManager;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class Reports {
    private final EntityManager em;

    public Reports(EntityManager em) {
        this.em = em;
    }

    public record Work(long id, long assignmentId, long studentId, String solution, Integer score, String feedback) {}
    public record Result(long id, long quizId, long studentId, int score, int total) {}

    public List<Work> submissions(Long studentId, Long assignmentId) {
        String filter = studentId != null ? "s.student.id = :id" : "s.assignment.id = :id";
        return em.createQuery("from Submission s where " + filter + " order by s.id", Submission.class)
                .setParameter("id", studentId != null ? studentId : assignmentId)
                .getResultList().stream().map(s -> new Work(s.getId(), s.assignment.getId(), s.student.getId(),
                        s.solution, s.score, s.feedback)).toList();
    }

    public List<Result> attempts(Long studentId, Long courseId) {
        String filter = studentId != null ? "a.student.id = :id" : "a.quiz.course.id = :id";
        return em.createQuery("from QuizAttempt a where " + filter + " order by a.id", QuizAttempt.class)
                .setParameter("id", studentId != null ? studentId : courseId)
                .getResultList().stream().map(a -> new Result(a.getId(), a.quiz.getId(), a.student.getId(),
                        a.score, a.total)).toList();
    }

    public List<PlatformService.Item> students(long id) {
        return em.createQuery("""
                select new ru.postlog.learning.PlatformService$Item(s.id, s.name)
                from Enrollment e join e.student s where e.course.id = :id order by s.name
                """, PlatformService.Item.class).setParameter("id", id).getResultList();
    }

    public List<PlatformService.Item> courses(long id) {
        return em.createQuery("""
                select new ru.postlog.learning.PlatformService$Item(c.id, c.title)
                from Enrollment e join e.course c where e.student.id = :id order by c.title
                """, PlatformService.Item.class).setParameter("id", id).getResultList();
    }
}
