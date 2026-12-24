package com.courseplatform.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.courseplatform.entity.AnswerOption;
import com.courseplatform.entity.EnrollmentStatus;
import com.courseplatform.entity.Module;
import com.courseplatform.entity.Question;
import com.courseplatform.entity.QuestionType;
import com.courseplatform.entity.Quiz;
import com.courseplatform.entity.QuizSubmission;
import com.courseplatform.entity.User;
import com.courseplatform.entity.UserRole;
import com.courseplatform.exception.BusinessRuleException;
import com.courseplatform.exception.ConflictException;
import com.courseplatform.exception.NotFoundException;
import com.courseplatform.repository.QuizRepository;
import com.courseplatform.support.AbstractIntegrationTest;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;

class QuizServiceIT extends AbstractIntegrationTest {

    @Autowired
    private QuizRepository quizRepository;

    private CourseWithEnrollment course;
    private User student;
    private User teacher;
    private long moduleId;
    private long quizId;

    @BeforeEach
    void setUp() {
        teacher = createTeacher();
        course = createCourseWithProgram(teacher.getId());
        student = createStudent();
        moduleId = course.course().getModules().getFirst().getId();
        quizId = createQuiz(moduleId);
        enrollmentService.enroll(course.course().getId(), student.getId());
    }

    @Test
    void createdQuizHasQuestionsWithMarksHiddenFromClient() {
        Quiz quiz = quizService.findById(quizId);

        assertThat(quiz.getQuestions()).hasSize(2);
        assertThat(quiz.getQuestions().get(0).getType()).isEqualTo(QuestionType.SINGLE_CHOICE);
        assertThat(quiz.getQuestions().get(1).getType()).isEqualTo(QuestionType.MULTIPLE_CHOICE);
        assertThat(quiz.getQuestions().getFirst().getOptions()).extracting(AnswerOption::getText)
                .containsExactly("да", "нет");
        assertThat(quiz.maxScore()).isEqualTo(2);
        assertThat(quiz.getPassPercent()).isEqualTo(60);
        assertThat(quizService.findByModule(moduleId).getId()).isEqualTo(quizId);
    }

    @Test
    void allCorrectAnswersGiveFullScoreAndPass() {
        QuizSubmission quizResult = quizService.takeQuiz(quizId, student.getId(), correctAnswers(quizId));

        assertThat(quizResult.getScore()).isEqualTo(2);
        assertThat(quizResult.getMaxScore()).isEqualTo(2);
        assertThat(quizResult.percent()).isEqualTo(100);
        assertThat(quizResult.getPassed()).isTrue();
        assertThat(quizResult.getStudent().getName()).isEqualTo("Анна Смирнова");
        assertThat(quizResult.getQuiz().getTitle()).isEqualTo("Тест");
        assertThat(quizResult.getTakenAt()).isNotNull();
    }

    @Test
    void partialWrongAndEmptyAnswersAreScoredByServer() {
        List<Question> questions = quizService.findById(quizId).getQuestions();
        Long singleId = questions.get(0).getId();
        Long multipleId = questions.get(1).getId();
        Map<Long, List<Long>> correctAnswersByQuestion = correctAnswers(quizId);

        var partialResult = quizService.takeQuiz(quizId, student.getId(), Map.of(
                singleId, correctAnswersByQuestion.get(singleId),
                multipleId, List.of(correctAnswersByQuestion.get(multipleId).getFirst())));
        assertThat(partialResult.getScore()).isEqualTo(1);
        assertThat(partialResult.percent()).isEqualTo(50);
        assertThat(partialResult.getPassed()).isFalse();

        var resultWithExtraOption = quizService.takeQuiz(quizId, student.getId(), Map.of(
                singleId, correctAnswersByQuestion.get(singleId),
                multipleId, List.of(correctAnswersByQuestion.get(multipleId).get(0),
                        correctAnswersByQuestion.get(multipleId).get(1),
                        questions.get(1).getOptions().get(2).getId())));
        assertThat(resultWithExtraOption.getScore()).isEqualTo(1);

        var wrongResult = quizService.takeQuiz(quizId, student.getId(), wrongAnswers(quizId));
        assertThat(wrongResult.getScore()).isZero();
        assertThat(wrongResult.percent()).isZero();
        assertThat(wrongResult.getPassed()).isFalse();
        assertThat(quizService.takeQuiz(quizId, student.getId(), Map.of()).getScore()).isZero();
    }

    @Test
    void resultsAreAvailableByQuizByStudentAndByIdAndRetakeAddsNewResult() {
        QuizSubmission firstResult = quizService.takeQuiz(quizId, student.getId(), correctAnswers(quizId));
        QuizSubmission secondResult = quizService.takeQuiz(quizId, student.getId(), wrongAnswers(quizId));
        flushAndClear();

        assertThat(quizService.findResultsOfQuiz(quizId, Pageable.unpaged()).getContent()).extracting(QuizSubmission::getId)
                .containsExactlyInAnyOrder(firstResult.getId(), secondResult.getId());
        assertThat(quizService.findResultsOfStudent(student.getId(), Pageable.unpaged()).getContent()).hasSize(2);
        assertThat(quizService.findResultById(firstResult.getId()).getPassed()).isTrue();
        assertThat(quizService.findResultById(firstResult.getId()).getStudent().getName()).isEqualTo("Анна Смирнова");
    }

    @Test
    void onlyStudentWithActiveEnrollmentMayTakeQuiz() {
        User adminUser = createUser("Админ", "admin@test.local", UserRole.ADMIN);
        assertThatThrownBy(() -> quizService.takeQuiz(quizId, adminUser.getId(), correctAnswers(quizId)))
                .hasMessageContaining("не является студентом");
        User outsiderStudent = createUser("Олег", "oleg@test.local", UserRole.STUDENT);
        assertThatThrownBy(() -> quizService.takeQuiz(quizId, outsiderStudent.getId(), correctAnswers(quizId)))
                .hasMessageContaining("активной записью");
        enrollmentService.changeStatus(course.course().getId(), student.getId(), EnrollmentStatus.COMPLETED);
        assertThatThrownBy(() -> quizService.takeQuiz(quizId, student.getId(), correctAnswers(quizId)))
                .hasMessageContaining("активной записью");
        assertThat(quizService.findResultsOfQuiz(quizId, Pageable.unpaged()).getContent()).isEmpty();
    }

    @Test
    void quizValidationRejectsBadQuestionsDuplicatesAndUnknownModule() {
        assertThatThrownBy(() -> quizService.createForModule(moduleId, singleQuestionQuiz("Дубль",
                QuestionType.SINGLE_CHOICE, new AnswerOption("да", true))))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("уже есть тест");

        long secondModuleId = contentService.addModule(course.course().getId(),
                new Module("Модуль 2", null, null)).getId();
        assertThatThrownBy(() -> quizService.createForModule(secondModuleId, singleQuestionQuiz("Без верных",
                QuestionType.SINGLE_CHOICE, new AnswerOption("a", false)))).hasMessageContaining("нет правильного варианта");
        assertThatThrownBy(() -> quizService.createForModule(secondModuleId, singleQuestionQuiz("Два верных в одиночном",
                QuestionType.SINGLE_CHOICE, new AnswerOption("a", true), new AnswerOption("b", true))))
                .hasMessageContaining("не может содержать несколько правильных");
        Quiz emptyQuiz = new Quiz("Пустой");
        emptyQuiz.setPassPercent(60);
        assertThatThrownBy(() -> quizService.createForModule(secondModuleId, emptyQuiz))
                .hasMessageContaining("хотя бы один вопрос");
        assertThat(quizRepository.existsByModuleId(secondModuleId)).isFalse();
        assertThatThrownBy(() -> quizService.createForModule(9999L, singleQuestionQuiz("Нет модуля",
                QuestionType.SINGLE_CHOICE, new AnswerOption("a", true))))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void updateReplacesQuestionsOnlyBeforeFirstResult() {
        List<Question> replacementQuestions = List.of(singleQuestion("Единственный вопрос", QuestionType.SINGLE_CHOICE,
                new AnswerOption("да", true), new AnswerOption("нет", false)));

        Quiz updatedQuiz = quizService.update(quizId, "Итоговый тест", 80, replacementQuestions);
        assertThat(updatedQuiz.getTitle()).isEqualTo("Итоговый тест");
        assertThat(updatedQuiz.getPassPercent()).isEqualTo(80);
        assertThat(updatedQuiz.maxScore()).isEqualTo(1);
        assertThat(updatedQuiz.getQuestions()).singleElement().extracting(Question::getText)
                .isEqualTo("Единственный вопрос");

        Quiz quizWithUpdatedMetadata = quizService.update(quizId, "Ещё имя", null, null);
        assertThat(quizWithUpdatedMetadata.getPassPercent()).isEqualTo(80);
        assertThat(quizWithUpdatedMetadata.getQuestions()).hasSize(1);

        long questionId = updatedQuiz.getQuestions().getFirst().getId();
        long optionId = updatedQuiz.getQuestions().getFirst().getOptions().getFirst().getId();
        quizService.takeQuiz(quizId, student.getId(), Map.of(questionId, List.of(optionId)));

        assertThatThrownBy(() -> quizService.update(quizId, "После попытки", 90, List.of(singleQuestion("Новый",
                QuestionType.SINGLE_CHOICE, new AnswerOption("да", true)))))
                .hasMessageContaining("Нельзя изменить вопросы теста");
        assertThat(quizService.update(quizId, "После попытки", 90, null).getPassPercent()).isEqualTo(90);
    }

    @Test
    void deleteAllowedOnlyWithoutResults() {
        quizService.takeQuiz(quizId, student.getId(), correctAnswers(quizId));

        assertThatThrownBy(() -> quizService.delete(quizId))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("уже есть результаты");
        assertThat(quizRepository.existsById(quizId)).isTrue();

        CourseWithEnrollment otherCourse = createCourseWithProgram(teacher.getId());
        long otherModuleId = otherCourse.course().getModules().getFirst().getId();
        long otherModuleQuizId = createQuiz(otherModuleId);
        quizService.delete(otherModuleQuizId);
        flushAndClear();
        assertThat(quizRepository.findById(otherModuleQuizId)).isEmpty();
        assertThat(courseService.findStructure(otherCourse.course().getId()).course().getModules().getFirst()
                .getQuiz()).isNull();
    }

    private static Quiz singleQuestionQuiz(String title, QuestionType type, AnswerOption... options) {
        Quiz quiz = new Quiz(title);
        quiz.setPassPercent(60);
        quiz.addQuestion(singleQuestion("Вопрос", type, options));
        return quiz;
    }

    private static Question singleQuestion(String text, QuestionType type, AnswerOption... options) {
        Question question = new Question(text, type);
        for (AnswerOption option : options) {
            question.addOption(new AnswerOption(option.getText(), option.getIsCorrect()));
        }
        return question;
    }

}
