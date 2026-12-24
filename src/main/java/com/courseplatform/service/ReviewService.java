package com.courseplatform.service;

import com.courseplatform.entity.Course;
import com.courseplatform.entity.CourseReview;
import com.courseplatform.entity.User;
import com.courseplatform.exception.BusinessException;
import com.courseplatform.repository.CourseRepository;
import com.courseplatform.repository.CourseReviewRepository;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReviewService {

    private final CourseReviewRepository reviewRepository;
    private final CourseRepository courseRepository;
    private final UserService userService;
    private final EnrollmentService enrollmentService;

    @Transactional
    public CourseReview create(Long courseId, Long studentId, int rating, String comment) {
        validateRating(rating);
        Course course = requireCourse(courseId);
        User student = userService.requireStudent(studentId);
        requireActiveEnrollment(student.getId(), courseId, "Оставить отзыв");
        if (reviewRepository.existsByCourseIdAndStudentId(courseId, student.getId())) {
            throw BusinessException.conflict("Студент %d уже оставил отзыв о курсе %d"
                    .formatted(student.getId(), courseId));
        }
        return reviewRepository.save(new CourseReview(course, student, rating, comment, LocalDateTime.now()));
    }

    @Transactional
    public CourseReview update(Long reviewId, int rating, String comment) {
        validateRating(rating);
        CourseReview review = findById(reviewId);
        review.setRating(rating);
        review.setComment(comment);
        return review;
    }

    @Transactional
    public void delete(Long reviewId) {
        reviewRepository.delete(findById(reviewId));
    }

    public Page<CourseReview> findByCourse(Long courseId, Pageable pageable) {
        requireCourse(courseId);
        return reviewRepository.findByCourseId(courseId, pageable);
    }

    public Page<CourseReview> findByStudent(Long studentId, Pageable pageable) {
        userService.requireUser(studentId);
        return reviewRepository.findByStudentId(studentId, pageable);
    }

    public CourseReview findById(Long id) {
        return reviewRepository.findById(id).orElseThrow(() -> BusinessException.notFound("Отзыв", id));
    }

    public Double averageRating(Long courseId) {
        requireCourse(courseId);
        return reviewRepository.averageRatingOfCourse(courseId);
    }

    private void requireActiveEnrollment(Long studentId, Long courseId, String action) {
        if (!enrollmentService.isActivelyEnrolled(studentId, courseId)) {
            throw BusinessException.rule("%s может только студент с активной записью на курс".formatted(action));
        }
    }

    private static void validateRating(int rating) {
        if (rating < 1 || rating > 5) {
            throw BusinessException.rule("Оценка должна быть от 1 до 5");
        }
    }

    private Course requireCourse(Long id) {
        return courseRepository.findById(id).orElseThrow(() -> BusinessException.notFound("Курс", id));
    }

}
