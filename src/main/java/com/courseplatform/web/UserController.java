package com.courseplatform.web;

import com.courseplatform.entity.User;
import com.courseplatform.service.EnrollmentService;
import com.courseplatform.service.QuizService;
import com.courseplatform.service.ReviewService;
import com.courseplatform.service.SubmissionService;
import com.courseplatform.service.UserService;
import com.courseplatform.web.dto.request.UserCreateRequest;
import com.courseplatform.web.dto.request.UserUpdateRequest;
import com.courseplatform.web.dto.response.EnrollmentResponse;
import com.courseplatform.web.dto.response.QuizSubmissionResponse;
import com.courseplatform.web.dto.response.ReviewResponse;
import com.courseplatform.web.dto.response.SubmissionResponse;
import com.courseplatform.web.dto.response.UserResponse;
import com.courseplatform.web.mapper.EnrollmentMapper;
import com.courseplatform.web.mapper.QuizMapper;
import com.courseplatform.web.mapper.ReviewMapper;
import com.courseplatform.web.mapper.SubmissionMapper;
import com.courseplatform.web.mapper.UserMapper;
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
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final EnrollmentService enrollmentService;
    private final SubmissionService submissionService;
    private final QuizService quizService;
    private final ReviewService reviewService;
    private final UserMapper userMapper;
    private final EnrollmentMapper enrollmentMapper;
    private final SubmissionMapper submissionMapper;
    private final QuizMapper quizMapper;
    private final ReviewMapper reviewMapper;

    @PostMapping
    public ResponseEntity<UserResponse> create(@Valid @RequestBody UserCreateRequest request) {
        User createdUser = userService.create(request.name(), request.email(), request.role(),
                request.profile() == null ? null : userMapper.toProfile(request.profile()));
        return ResponseEntity.created(URI.create("/api/users/" + createdUser.getId()))
                .body(userMapper.toUser(createdUser));
    }

    @GetMapping("/{id}")
    public UserResponse findById(@PathVariable Long id) {
        return userMapper.toUser(userService.requireUser(id));
    }

    @PutMapping("/{id}")
    public UserResponse update(@PathVariable Long id, @Valid @RequestBody UserUpdateRequest request) {
        User updatedUser = userService.update(id, request.name(),
                request.profile() == null ? null : userMapper.toProfile(request.profile()));
        return userMapper.toUser(updatedUser);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        userService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/courses")
    public Page<EnrollmentResponse> courses(@PathVariable Long id,
                                            @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return enrollmentService.findEnrollmentsOfStudent(id, pageable).map(enrollmentMapper::toEnrollment);
    }

    @GetMapping("/{id}/assignments")
    public Page<SubmissionResponse> submissions(@PathVariable Long id,
                                                @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return submissionService.findByStudent(id, pageable).map(submissionMapper::toSubmission);
    }

    @GetMapping("/{id}/quiz-results")
    public Page<QuizSubmissionResponse> quizResults(@PathVariable Long id,
                                                    @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return quizService.findResultsOfStudent(id, pageable).map(quizMapper::toQuizSubmission);
    }

    @GetMapping("/{id}/reviews")
    public Page<ReviewResponse> reviews(@PathVariable Long id,
                                        @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return reviewService.findByStudent(id, pageable).map(reviewMapper::toReview);
    }
}
