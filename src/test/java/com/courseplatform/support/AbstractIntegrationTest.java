package com.courseplatform.support;

import com.courseplatform.entity.AnswerOption;
import com.courseplatform.entity.Assignment;
import com.courseplatform.entity.BaseEntity;
import com.courseplatform.entity.Category;
import com.courseplatform.entity.Course;
import com.courseplatform.entity.Lesson;
import com.courseplatform.entity.Module;
import com.courseplatform.entity.Question;
import com.courseplatform.entity.QuestionType;
import com.courseplatform.entity.Quiz;
import com.courseplatform.entity.User;
import com.courseplatform.entity.UserRole;
import com.courseplatform.repository.QuizRepository;
import com.courseplatform.service.CategoryService;
import com.courseplatform.service.ContentService;
import com.courseplatform.service.CourseService;
import com.courseplatform.service.CourseWithEnrollment;
import com.courseplatform.service.EnrollmentService;
import com.courseplatform.service.QuizService;
import com.courseplatform.service.ReviewService;
import com.courseplatform.service.SubmissionService;
import com.courseplatform.service.UserService;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Import(PostgresTestConfiguration.class)
@ActiveProfiles("test")
@Transactional
public abstract class AbstractIntegrationTest {

    @Autowired
    protected UserService userService;
    @Autowired
    protected CategoryService categoryService;
    @Autowired
    protected CourseService courseService;
    @Autowired
    protected ContentService contentService;
    @Autowired
    protected EnrollmentService enrollmentService;
    @Autowired
    protected SubmissionService submissionService;
    @Autowired
    protected QuizService quizService;
    @Autowired
    protected ReviewService reviewService;
    @Autowired
    protected QuizRepository quizRepository;
    @Autowired
    protected EntityManager entityManager;

    protected User createUser(String name, String email, UserRole role) {
        return userService.create(name, email, role, null);
    }

    protected User createTeacher() {
        return createUser("Иван Петров", "teacher-" + UUID.randomUUID() + "@test.local", UserRole.TEACHER);
    }

    protected User createStudent() {
        return createUser("Анна Смирнова", "student-" + UUID.randomUUID() + "@test.local", UserRole.STUDENT);
    }

    protected Category createCategory(String name) {
        return categoryService.create(name, null);
    }

    private CourseWithEnrollment createCourseWithProgram(Long teacherId, Long categoryId) {
        Course draftCourse = new Course("Java ORM", null, null, LocalDate.now());
        draftCourse.setDescription("Курс о Hibernate");
        draftCourse.setDurationHours(20);
        Module module = new Module("Модуль 1", null, 1);
        Lesson lesson = new Lesson("Урок 1", 1);
        lesson.setContent("Текст");
        lesson.addAssignment(new Assignment("ДЗ 1", "Описание", LocalDate.now().plusDays(7), 100));
        module.addLesson(lesson);
        draftCourse.addModule(module);
        return courseService.create(draftCourse, categoryId, teacherId, List.of("Java"));
    }

    protected CourseWithEnrollment createCourseWithProgram(Long teacherId) {
        return createCourseWithProgram(teacherId, createCategory("Категория " + UUID.randomUUID()).getId());
    }

    private Quiz newTestQuiz() {
        Quiz quiz = new Quiz("Тест");
        quiz.setPassPercent(60);
        Question singleChoiceQuestion = new Question("Вопрос 1", QuestionType.SINGLE_CHOICE);
        singleChoiceQuestion.addOption(new AnswerOption("да", true));
        singleChoiceQuestion.addOption(new AnswerOption("нет", false));
        quiz.addQuestion(singleChoiceQuestion);
        Question multipleChoiceQuestion = new Question("Вопрос 2", QuestionType.MULTIPLE_CHOICE);
        multipleChoiceQuestion.addOption(new AnswerOption("да", true));
        multipleChoiceQuestion.addOption(new AnswerOption("оба", true));
        multipleChoiceQuestion.addOption(new AnswerOption("нет", false));
        quiz.addQuestion(multipleChoiceQuestion);
        return quiz;
    }

    protected long createQuiz(long moduleId) {
        return quizService.createForModule(moduleId, newTestQuiz()).getId();
    }

    protected Map<Long, List<Long>> correctAnswers(long quizId) {
        return answers(quizId, true);
    }

    protected Map<Long, List<Long>> wrongAnswers(long quizId) {
        return answers(quizId, false);
    }

    private Map<Long, List<Long>> answers(long quizId, boolean correctAnswersOnly) {
        Quiz quiz = quizRepository.findById(quizId).orElseThrow();
        Map<Long, List<Long>> answers = new HashMap<>();
        for (Question question : quiz.getQuestions()) {
            List<Long> optionIds = question.getOptions().stream()
                    .filter(option -> correctAnswersOnly == Boolean.TRUE.equals(option.getIsCorrect()))
                    .map(BaseEntity::getId)
                    .toList();
            answers.put(question.getId(), correctAnswersOnly ? optionIds : List.of(optionIds.getLast()));
        }
        return answers;
    }

    protected void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
