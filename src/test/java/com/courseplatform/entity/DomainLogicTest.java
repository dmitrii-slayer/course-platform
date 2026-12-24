package com.courseplatform.entity;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class DomainLogicTest {

    @Test
    void quizMaxScoreEqualsNumberOfQuestions() {
        Quiz quiz = new Quiz("Тест");
        assertThat(quiz.maxScore()).isZero();

        quiz.addQuestion(new Question("Q1", QuestionType.SINGLE_CHOICE));
        quiz.addQuestion(new Question("Q2", QuestionType.MULTIPLE_CHOICE));

        assertThat(quiz.maxScore()).isEqualTo(2);
        assertThat(quiz.getQuestions()).allSatisfy(question -> assertThat(question.getQuiz()).isSameAs(quiz));
    }

    @Test
    void quizSubmissionPercentRoundsAndHandlesZeroMax() {
        Quiz quiz = new Quiz("Тест");
        User student = new User("Анна", "anna@test.local", UserRole.STUDENT);

        assertThat(new QuizSubmission(quiz, student, 1, 3, false, LocalDateTime.now()).percent()).isEqualTo(33);
        assertThat(new QuizSubmission(quiz, student, 2, 3, false, LocalDateTime.now()).percent()).isEqualTo(67);
        assertThat(new QuizSubmission(quiz, student, 0, 3, false, LocalDateTime.now()).percent()).isZero();
        assertThat(new QuizSubmission(quiz, student, 0, 0, false, LocalDateTime.now()).percent()).isZero();
        assertThat(new QuizSubmission(quiz, student, Integer.MAX_VALUE, Integer.MAX_VALUE, true, LocalDateTime.now())
                .percent()).isEqualTo(100);
    }

    @Test
    void gradeSetsScoreFeedbackAndStatus() {
        Submission submission = new Submission(new Assignment("ДЗ", null, null, 100),
                new User("Анна", "anna@test.local", UserRole.STUDENT), "Ответ", LocalDateTime.now());
        assertThat(submission.getStatus()).isEqualTo(SubmissionStatus.SUBMITTED);
        assertThat(submission.getScore()).isNull();

        submission.grade(87, "Хорошо");

        assertThat(submission.getScore()).isEqualTo(87);
        assertThat(submission.getFeedback()).isEqualTo("Хорошо");
        assertThat(submission.getStatus()).isEqualTo(SubmissionStatus.GRADED);
    }

    @Test
    void biDirectionalHelpersKeepBothSidesConsistent() {
        User teacher = new User("Иван", "ivan@test.local", UserRole.TEACHER);
        Course course = new Course("ORM", new Category("IT", null), teacher, null);
        Module module = new Module("Модуль", null, 1);
        Lesson lesson = new Lesson("Урок", 1);
        LessonMaterial material = new LessonMaterial("Ссылка", "https://example.com", MaterialType.LINK);
        Assignment assignment = new Assignment("ДЗ", null, null, 100);

        course.addModule(module);
        module.addLesson(lesson);
        lesson.addMaterial(material);
        lesson.addAssignment(assignment);

        assertThat(module.getCourse()).isSameAs(course);
        assertThat(lesson.getModule()).isSameAs(module);
        assertThat(material.getLesson()).isSameAs(lesson);
        assertThat(assignment.getLesson()).isSameAs(lesson);
        assertThat(course.getModules()).containsExactly(module);
        assertThat(module.getLessons()).containsExactly(lesson);
        assertThat(lesson.getMaterials()).containsExactly(material);
        assertThat(lesson.getAssignments()).containsExactly(assignment);

        lesson.removeMaterial(material);
        lesson.removeAssignment(assignment);
        module.removeLesson(lesson);
        course.removeModule(module);
        assertThat(material.getLesson()).isNull();
        assertThat(assignment.getLesson()).isNull();
        assertThat(lesson.getModule()).isNull();
        assertThat(module.getCourse()).isNull();
        assertThat(course.getModules()).isEmpty();
        assertThat(module.getLessons()).isEmpty();
        assertThat(lesson.getMaterials()).isEmpty();
        assertThat(lesson.getAssignments()).isEmpty();
    }

    @Test
    void userProfileAndQuizKeepConsistentState() {
        User user = new User("Анна", "anna@test.local", UserRole.STUDENT);
        Profile profile = new Profile("bio", null, null, "Москва");
        user.setProfile(profile);
        assertThat(profile.getUser()).isSameAs(user);
        assertThat(user.getProfile()).isSameAs(profile);

        Quiz quiz = new Quiz("Тест");
        quiz.setPassPercent(75);
        Question question = new Question("Q", QuestionType.SINGLE_CHOICE);
        AnswerOption correctOption = new AnswerOption("да", true);
        AnswerOption wrongOption = new AnswerOption("нет", false);
        quiz.addQuestion(question);
        question.addOption(correctOption);
        question.addOption(wrongOption);
        assertThat(question.getOptions()).containsExactly(correctOption, wrongOption);
        assertThat(correctOption.getQuestion()).isSameAs(question);
        assertThat(wrongOption.getIsCorrect()).isFalse();
        assertThat(quiz.getPassPercent()).isEqualTo(75);

        assertThat(new Enrollment(user, new Course("C", new Category("IT", null), user, null), LocalDateTime.now())
                .getStatus()).isEqualTo(EnrollmentStatus.ACTIVE);
        assertThat(EnrollmentStatus.values()).containsExactly(EnrollmentStatus.ACTIVE, EnrollmentStatus.COMPLETED);
        assertThat(UserRole.values()).containsExactly(UserRole.STUDENT, UserRole.TEACHER, UserRole.ADMIN);
        assertThat(QuestionType.values()).containsExactly(QuestionType.SINGLE_CHOICE, QuestionType.MULTIPLE_CHOICE);
        assertThat(MaterialType.values()).containsExactly(MaterialType.LINK, MaterialType.VIDEO, MaterialType.DOCUMENT,
                MaterialType.TEXT);
        assertThat(SubmissionStatus.values()).containsExactly(SubmissionStatus.SUBMITTED, SubmissionStatus.GRADED);
    }
}
