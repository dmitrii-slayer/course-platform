package com.courseplatform.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.courseplatform.entity.Course;
import com.courseplatform.entity.CourseReview;
import com.courseplatform.entity.EnrollmentStatus;
import com.courseplatform.entity.User;
import com.courseplatform.entity.UserRole;
import com.courseplatform.exception.BusinessRuleException;
import com.courseplatform.exception.ConflictException;
import com.courseplatform.exception.NotFoundException;
import com.courseplatform.support.AbstractIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;

class ReviewServiceIT extends AbstractIntegrationTest {

    private Course course;
    private User student;
    private User teacher;

    @BeforeEach
    void setUp() {
        teacher = createTeacher();
        course = createCourseWithProgram(teacher.getId()).course();
        student = createStudent();
    }

    @Test
    void enrolledStudentCreatesReviewAndItIsStoredAndListed() {
        enrollmentService.enroll(course.getId(), student.getId());
        CourseReview review = reviewService.create(course.getId(), student.getId(), 5, "Отличный курс");

        flushAndClear();
        assertThat(review.getId()).isNotNull();
        assertThat(review.getRating()).isEqualTo(5);
        assertThat(review.getComment()).isEqualTo("Отличный курс");
        assertThat(review.getCreatedAt()).isNotNull();
        assertThat(review.getStudent().getName()).isEqualTo("Анна Смирнова");
        assertThat(reviewService.findByCourse(course.getId(), Pageable.unpaged()).getContent()).extracting(CourseReview::getComment)
                .containsExactly("Отличный курс");
        assertThat(reviewService.findByStudent(student.getId(), Pageable.unpaged()).getContent()).hasSize(1);
        assertThat(reviewService.findById(review.getId()).getRating()).isEqualTo(5);
        assertThat(reviewService.averageRating(course.getId())).isEqualTo(5.0);
    }

    @Test
    void averageIsCalculatedOverAllReviewsOfCourse() {
        User secondStudent = createUser("Олег", "oleg@test.local", UserRole.STUDENT);
        enrollmentService.enroll(course.getId(), student.getId());
        enrollmentService.enroll(course.getId(), secondStudent.getId());
        reviewService.create(course.getId(), student.getId(), 5, null);
        reviewService.create(course.getId(), secondStudent.getId(), 2, null);

        assertThat(reviewService.averageRating(course.getId())).isEqualTo(3.5);
        assertThat(reviewService.findByCourse(course.getId(), Pageable.unpaged()).getContent()).hasSize(2);
    }

    @Test
    void onlyActivelyEnrolledStudentMayReviewAndOthersHaveNoRating() {
        assertThatThrownBy(() -> reviewService.create(course.getId(), student.getId(), 5, "Рано"))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("активной записью");
        assertThat(reviewService.averageRating(course.getId())).isNull();

        enrollmentService.enroll(course.getId(), student.getId());
        enrollmentService.changeStatus(course.getId(), student.getId(), EnrollmentStatus.COMPLETED);
        assertThatThrownBy(() -> reviewService.create(course.getId(), student.getId(), 5, "Отчислен"))
                .hasMessageContaining("активной записью");
        assertThatThrownBy(() -> reviewService.create(course.getId(), teacher.getId(), 5, "Я преподаватель"))
                .hasMessageContaining("не является студентом");
    }

    @Test
    void secondReviewBySameStudentIsConflict() {
        enrollmentService.enroll(course.getId(), student.getId());
        reviewService.create(course.getId(), student.getId(), 4, "Первое мнение");

        assertThatThrownBy(() -> reviewService.create(course.getId(), student.getId(), 5, "Второе мнение"))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("уже оставил отзыв");
    }

    @Test
    void reviewIsUpdatedAndDeletedAndUnknownCourseGivesNotFound() {
        enrollmentService.enroll(course.getId(), student.getId());
        Long id = reviewService.create(course.getId(), student.getId(), 3, "Нормально").getId();

        CourseReview updatedReview = reviewService.update(id, 4, "Стало лучше");
        assertThat(updatedReview.getRating()).isEqualTo(4);
        assertThat(updatedReview.getComment()).isEqualTo("Стало лучше");

        reviewService.delete(id);
        flushAndClear();
        assertThat(reviewService.findByCourse(course.getId(), Pageable.unpaged()).getContent()).isEmpty();
        assertThatThrownBy(() -> reviewService.findByCourse(999_999L, Pageable.unpaged()))
                .isInstanceOf(NotFoundException.class);
    }

}
