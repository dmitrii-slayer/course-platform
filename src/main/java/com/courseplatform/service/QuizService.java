package com.courseplatform.service;

import com.courseplatform.entity.AnswerOption;
import com.courseplatform.entity.Module;
import com.courseplatform.entity.Question;
import com.courseplatform.entity.QuestionType;
import com.courseplatform.entity.Quiz;
import com.courseplatform.entity.QuizSubmission;
import com.courseplatform.entity.User;
import com.courseplatform.exception.BusinessException;
import com.courseplatform.repository.QuizRepository;
import com.courseplatform.repository.QuizSubmissionRepository;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
@Slf4j
public class QuizService {

    private final QuizRepository quizRepository;
    private final QuizSubmissionRepository quizSubmissionRepository;
    private final ContentService contentService;
    private final UserService userService;
    private final EnrollmentService enrollmentService;

    @Transactional
    public Quiz createForModule(Long moduleId, Quiz quiz) {
        Module module = contentService.requireModule(moduleId);
        if (quizRepository.existsByModuleId(moduleId)) {
            throw BusinessException.conflict("У модуля %d уже есть тест".formatted(moduleId));
        }
        validateQuiz(quiz);
        quiz.setModule(module);
        module.setQuiz(quiz);
        Quiz savedQuiz = quizRepository.save(quiz);
        contentService.initializeQuiz(savedQuiz);
        return savedQuiz;
    }

    @Transactional
    public Quiz update(Long quizId, String title, Integer passPercent, List<Question> replacementQuestions) {
        Quiz quiz = requireQuizWithQuestions(quizId);
        String trimmedTitle = requireTrimmedText(title, "Название теста обязательно");
        quiz.setTitle(trimmedTitle);
        if (passPercent != null) {
            validatePassPercent(passPercent);
            quiz.setPassPercent(passPercent);
        }
        if (replacementQuestions != null) {
            if (replacementQuestions.isEmpty()) {
                throw BusinessException.rule("Тест должен содержать хотя бы один вопрос");
            }
            if (quizSubmissionRepository.existsByQuizId(quizId)) {
                throw BusinessException.rule(
                        "Нельзя изменить вопросы теста: уже есть результаты его прохождения студентами");
            }
            replacementQuestions.forEach(QuizService::validateQuestion);
            quiz.getQuestions().clear();
            quizRepository.flush();
            replacementQuestions.forEach(quiz::addQuestion);
            quizRepository.flush();
        }
        contentService.initializeQuiz(quiz);
        return quiz;
    }

    public Quiz findById(Long id) {
        Quiz quiz = requireQuizWithQuestions(id);
        contentService.initializeQuiz(quiz);
        return quiz;
    }

    public Quiz findByModule(Long moduleId) {
        contentService.requireModule(moduleId);
        Quiz quiz = quizRepository.findByModuleId(moduleId)
                .orElseThrow(() -> BusinessException.notFound("Тест модуля", moduleId));
        contentService.initializeQuiz(quiz);
        return quiz;
    }

    @Transactional
    public QuizSubmission takeQuiz(Long quizId, Long studentId, Map<Long, List<Long>> answers) {
        Quiz quiz = requireQuizWithQuestions(quizId);
        User student = userService.requireStudent(studentId);
        Long courseId = quiz.getModule().getCourse().getId();
        if (!enrollmentService.isActivelyEnrolled(student.getId(), courseId)) {
            throw BusinessException.rule(
                    "Пройти тест может только студент с активной записью на курс %d".formatted(courseId));
        }
        int score = 0;
        for (Question question : quiz.getQuestions()) {
            if (isFullyCorrect(question, answers == null ? null : answers.get(question.getId()))) {
                score++;
            }
        }
        int maxScore = quiz.maxScore();
        int percent = (int) Math.round(score * 100.0 / maxScore);
        boolean quizPassed = percent >= quiz.getPassPercent();
        QuizSubmission quizResult = new QuizSubmission(quiz, student, score, maxScore, quizPassed, LocalDateTime.now());
        QuizSubmission savedResult = quizSubmissionRepository.save(quizResult);
        log.info("Студент id={} прошёл тест id={}: {}/{} ({}%), passed={}",
                student.getId(), quizId, score, maxScore, percent, quizPassed);
        contentService.initializeQuiz(quiz);
        return savedResult;
    }

    public Page<QuizSubmission> findResultsOfQuiz(Long quizId, Pageable pageable) {
        if (!quizRepository.existsById(quizId)) {
            throw BusinessException.notFound("Тест", quizId);
        }
        return quizSubmissionRepository.findByQuizId(quizId, pageable);
    }

    public QuizSubmission findResultById(Long resultId) {
        return quizSubmissionRepository.findById(resultId)
                .orElseThrow(() -> BusinessException.notFound("Результат теста", resultId));
    }

    public Page<QuizSubmission> findResultsOfStudent(Long studentId, Pageable pageable) {
        userService.requireUser(studentId);
        return quizSubmissionRepository.findByStudentId(studentId, pageable);
    }

    @Transactional
    public void delete(Long quizId) {
        Quiz quiz = quizRepository.findById(quizId).orElseThrow(() -> BusinessException.notFound("Тест", quizId));
        if (quizSubmissionRepository.existsByQuizId(quizId)) {
            throw BusinessException.rule("Нельзя удалить тест: уже есть результаты прохождения студентами");
        }
        quiz.getModule().setQuiz(null);
        quiz.setModule(null);
        quizRepository.delete(quiz);
    }

    private void validateQuiz(Quiz quiz) {
        requireTrimmedText(quiz.getTitle(), "Название теста обязательно");
        if (quiz.getPassPercent() != null) {
            validatePassPercent(quiz.getPassPercent());
        }
        List<Question> questions = quiz.getQuestions();
        if (questions == null || questions.isEmpty()) {
            throw BusinessException.rule("Тест должен содержать хотя бы один вопрос");
        }
        questions.forEach(QuizService::validateQuestion);
    }

    private static void validatePassPercent(int passPercent) {
        if (passPercent < 1 || passPercent > 100) {
            throw BusinessException.rule("Проходной процент должен быть от 1 до 100");
        }
    }

    private static void validateQuestion(Question question) {
        if (question == null || question.getText() == null || question.getText().isBlank()
                || question.getType() == null) {
            throw BusinessException.rule("Вопрос должен содержать текст и тип");
        }
        List<AnswerOption> options = question.getOptions();
        if (options == null || options.isEmpty()) {
            throw BusinessException.rule("У вопроса должен быть хотя бы один вариант ответа");
        }
        long correctOptionCount = 0;
        for (AnswerOption option : options) {
            if (option == null || option.getText() == null || option.getText().isBlank()
                    || option.getIsCorrect() == null) {
                throw BusinessException.rule("Вариант ответа должен содержать текст и признак правильности");
            }
            if (option.getIsCorrect()) {
                correctOptionCount++;
            }
        }
        if (correctOptionCount == 0) {
            throw BusinessException.rule("В вопросе \"%s\" нет правильного варианта".formatted(question.getText()));
        }
        if (question.getType() == QuestionType.SINGLE_CHOICE && correctOptionCount > 1) {
            throw BusinessException.rule(
                    "Вопрос \"%s\" типа SINGLE_CHOICE не может содержать несколько правильных вариантов"
                            .formatted(question.getText()));
        }
    }

    private Quiz requireQuizWithQuestions(Long id) {
        return quizRepository.findById(id).orElseThrow(() -> BusinessException.notFound("Тест", id));
    }

    private static boolean isFullyCorrect(Question question, List<Long> selectedOptionIds) {
        if (selectedOptionIds == null || selectedOptionIds.isEmpty()) {
            return false;
        }
        Set<Long> correctOptionIds = new HashSet<>();
        for (AnswerOption option : question.getOptions()) {
            if (Boolean.TRUE.equals(option.getIsCorrect())) {
                correctOptionIds.add(option.getId());
            }
        }
        return !correctOptionIds.isEmpty() && correctOptionIds.equals(new HashSet<>(selectedOptionIds));
    }

    private static String requireTrimmedText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw BusinessException.rule(message);
        }
        return value.trim();
    }
}
