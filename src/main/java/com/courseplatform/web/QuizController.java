package com.courseplatform.web;

import com.courseplatform.entity.Quiz;
import com.courseplatform.entity.QuizSubmission;
import com.courseplatform.service.QuizService;
import com.courseplatform.web.dto.request.QuizCreateRequest;
import com.courseplatform.web.dto.request.QuizSubmitRequest;
import com.courseplatform.web.dto.request.QuizUpdateRequest;
import com.courseplatform.web.dto.response.QuizResponse;
import com.courseplatform.web.dto.response.QuizSubmissionResponse;
import com.courseplatform.web.mapper.QuizMapper;
import jakarta.validation.Valid;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class QuizController {

    private final QuizService quizService;
    private final QuizMapper quizMapper;

    @PostMapping("/modules/{moduleId}/quiz")
    public ResponseEntity<QuizResponse> create(@PathVariable Long moduleId,
                                               @Valid @RequestBody QuizCreateRequest request) {
        Quiz createdQuiz = quizService.createForModule(moduleId, quizMapper.toQuiz(request));
        return ResponseEntity.created(URI.create("/api/quizzes/" + createdQuiz.getId()))
                .body(quizMapper.toQuiz(createdQuiz));
    }

    @GetMapping("/modules/{moduleId}/quiz")
    public QuizResponse findByModule(@PathVariable Long moduleId) {
        return quizMapper.toQuiz(quizService.findByModule(moduleId));
    }

    @GetMapping("/quizzes/{id}")
    public QuizResponse findById(@PathVariable Long id) {
        return quizMapper.toQuiz(quizService.findById(id));
    }

    @PutMapping("/quizzes/{id}")
    public QuizResponse update(@PathVariable Long id, @Valid @RequestBody QuizUpdateRequest request) {
        Quiz updatedQuiz = quizService.update(id, request.title(), request.passPercent(),
                request.questions() == null ? null : quizMapper.toQuestions(request.questions()));
        return quizMapper.toQuiz(updatedQuiz);
    }

    @DeleteMapping("/quizzes/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        quizService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/quizzes/{quizId}/submit")
    public ResponseEntity<QuizSubmissionResponse> submit(
            @PathVariable Long quizId, @Valid @RequestBody QuizSubmitRequest request) {
        QuizSubmission quizResult = quizService.takeQuiz(quizId, request.studentId(), request.answers());
        QuizSubmissionResponse resultResponse = quizMapper.toQuizSubmission(quizResult);
        return ResponseEntity.created(URI.create("/api/quiz-results/" + resultResponse.id())).body(resultResponse);
    }

    @GetMapping("/quizzes/{quizId}/results")
    public Page<QuizSubmissionResponse> findResults(@PathVariable Long quizId,
                                                    @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return quizService.findResultsOfQuiz(quizId, pageable).map(quizMapper::toQuizSubmission);
    }

    @GetMapping("/quiz-results/{resultId}")
    public QuizSubmissionResponse findResult(@PathVariable Long resultId) {
        return quizMapper.toQuizSubmission(quizService.findResultById(resultId));
    }
}
