package com.courseplatform.web.mapper;

import com.courseplatform.entity.AnswerOption;
import com.courseplatform.entity.Question;
import com.courseplatform.entity.Quiz;
import com.courseplatform.entity.QuizSubmission;
import com.courseplatform.web.dto.request.AnswerOptionRequest;
import com.courseplatform.web.dto.request.QuestionRequest;
import com.courseplatform.web.dto.request.QuizCreateRequest;
import com.courseplatform.web.dto.response.AnswerOptionResponse;
import com.courseplatform.web.dto.response.QuestionResponse;
import com.courseplatform.web.dto.response.QuizResponse;
import com.courseplatform.web.dto.response.QuizSubmissionResponse;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class QuizMapper {

    private final UserMapper userMapper;

    public Quiz toQuiz(QuizCreateRequest request) {
        Quiz quiz = new Quiz(request.title());
        if (request.passPercent() != null) {
            quiz.setPassPercent(request.passPercent());
        }
        request.questions().forEach(question -> quiz.addQuestion(toQuestion(question)));
        return quiz;
    }

    public List<Question> toQuestions(List<QuestionRequest> requests) {
        return requests.stream().map(this::toQuestion).toList();
    }

    private Question toQuestion(QuestionRequest request) {
        Question question = new Question(request.text(), request.type());
        request.options().forEach(option -> question.addOption(toOption(option)));
        return question;
    }

    private AnswerOption toOption(AnswerOptionRequest request) {
        return new AnswerOption(request.text(), request.isCorrect());
    }

    public QuizResponse toQuiz(Quiz quiz) {
        if (quiz == null) {
            return null;
        }
        List<QuestionResponse> questions = quiz.getQuestions().stream()
                .sorted(Comparator.comparing(Question::getId))
                .map(this::toQuestion)
                .toList();
        return new QuizResponse(quiz.getId(), quiz.getTitle(), quiz.getPassPercent(), quiz.maxScore(), questions);
    }

    private QuestionResponse toQuestion(Question question) {
        List<AnswerOptionResponse> options = question.getOptions().stream()
                .sorted(Comparator.comparing(AnswerOption::getId))
                .map(this::toOption)
                .toList();
        return new QuestionResponse(question.getId(), question.getText(), question.getType(), options);
    }

    private AnswerOptionResponse toOption(AnswerOption option) {
        return new AnswerOptionResponse(option.getId(), option.getText());
    }

    public QuizSubmissionResponse toQuizSubmission(QuizSubmission result) {
        return new QuizSubmissionResponse(result.getId(), result.getQuiz().getId(), result.getQuiz().getTitle(),
                userMapper.toBrief(result.getStudent()), result.getScore(), result.getMaxScore(), result.percent(),
                Boolean.TRUE.equals(result.getPassed()), result.getTakenAt());
    }
}
