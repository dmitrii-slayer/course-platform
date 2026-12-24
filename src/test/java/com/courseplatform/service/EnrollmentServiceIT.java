package com.courseplatform.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.courseplatform.entity.Course;
import com.courseplatform.entity.Enrollment;
import com.courseplatform.entity.EnrollmentStatus;
import com.courseplatform.entity.User;
import com.courseplatform.entity.UserRole;
import com.courseplatform.exception.ConflictException;
import com.courseplatform.exception.NotFoundException;
import com.courseplatform.exception.BusinessRuleException;
import com.courseplatform.repository.EnrollmentRepository;
import com.courseplatform.support.AbstractIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;

class EnrollmentServiceIT extends AbstractIntegrationTest {

    @Autowired
    private EnrollmentRepository enrollmentRepository;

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
    void enrolledStudentIsLinkedToCourseOnBothSides() {
        Enrollment enrollment = enrollmentService.enroll(course.getId(), student.getId());

        assertThat(enrollment.getStatus()).isEqualTo(EnrollmentStatus.ACTIVE);
        assertThat(enrollment.getEnrollDate()).isNotNull();
        assertThat(enrollment.getStudent().getId()).isEqualTo(student.getId());
        assertThat(enrollment.getCourse().getId()).isEqualTo(course.getId());
        assertThat(enrollmentService.findStudentsOfCourse(course.getId(), Pageable.unpaged()).getContent())
                .extracting(Enrollment::getId)
                .containsExactly(enrollment.getId());
        assertThat(enrollmentService.findEnrollmentsOfStudent(student.getId(), Pageable.unpaged()).getContent())
                .extracting(Enrollment::getCourse)
                .extracting(Course::getTitle)
                .containsExactly("Java ORM");
        assertThat(courseService.findById(course.getId()).enrollmentCount()).isEqualTo(1);
        assertThat(enrollmentService.isActivelyEnrolled(student.getId(), course.getId())).isTrue();
    }

    @Test
    void repeatedEnrollmentIsConflict() {
        enrollmentService.enroll(course.getId(), student.getId());

        assertThatThrownBy(() -> enrollmentService.enroll(course.getId(), student.getId()))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("уже записан");
        assertThat(enrollmentRepository.count()).isEqualTo(1);

        enrollmentService.changeStatus(course.getId(), student.getId(), EnrollmentStatus.COMPLETED);
        assertThatThrownBy(() -> enrollmentService.enroll(course.getId(), student.getId()))
                .hasMessageContaining("уже записан");
    }

    @Test
    void onlyStudentCanBeEnrolled() {
        assertThatThrownBy(() -> enrollmentService.enroll(course.getId(), teacher.getId()))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("не является студентом");
        assertThatThrownBy(() -> enrollmentService.enroll(course.getId(), 999_999L))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void completedEnrollmentIsNoLongerActiveAndCanBeRestored() {
        Enrollment enrollment = enrollmentService.enroll(course.getId(), student.getId());

        Enrollment completedEnrollment = enrollmentService.changeStatus(course.getId(), student.getId(),
                EnrollmentStatus.COMPLETED);
        assertThat(completedEnrollment.getStatus()).isEqualTo(EnrollmentStatus.COMPLETED);
        assertThat(enrollmentService.isActivelyEnrolled(student.getId(), course.getId())).isFalse();
        assertThat(enrollmentService.findStudentsOfCourse(course.getId(), Pageable.unpaged()).getContent()).hasSize(1);

        assertThat(enrollmentService.changeStatus(course.getId(), student.getId(), EnrollmentStatus.ACTIVE).getStatus())
                .isEqualTo(EnrollmentStatus.ACTIVE);
        assertThat(enrollmentService.isActivelyEnrolled(student.getId(), course.getId())).isTrue();
        assertThat(enrollmentService.findEnrollmentsOfStudent(student.getId(), Pageable.unpaged()).getContent())
                .extracting(Enrollment::getId)
                .containsExactly(enrollment.getId());
    }

    @Test
    void unenrollRemovesEnrollmentAndUnknownOneGivesNotFound() {
        enrollmentService.enroll(course.getId(), student.getId());
        enrollmentService.unenroll(course.getId(), student.getId());

        assertThat(enrollmentService.findEnrollmentsOfStudent(student.getId(), Pageable.unpaged()).getContent()).isEmpty();
        assertThat(enrollmentRepository.count()).isZero();
        assertThatThrownBy(() -> enrollmentService.unenroll(course.getId(), student.getId()))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void activeEnrollmentIsRequiredForStudyActions() {
        User otherStudent = createUser("Олег", "oleg@test.local", UserRole.STUDENT);
        long assignmentId = courseService.findStructure(course.getId()).course().getModules().getFirst()
                .getLessons().getFirst().getAssignments().getFirst().getId();

        assertThatThrownBy(() -> submissionService.submit(assignmentId, otherStudent.getId(), "Ответ"))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("активной записью");
        Enrollment completedEnrollment = enrollmentService.enroll(course.getId(), otherStudent.getId());
        enrollmentService.changeStatus(course.getId(), otherStudent.getId(), EnrollmentStatus.COMPLETED);
        assertThat(completedEnrollment.getId()).isNotNull();
        assertThatThrownBy(() -> submissionService.submit(assignmentId, otherStudent.getId(), "Ответ"))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("активной записью");
        enrollmentService.changeStatus(course.getId(), otherStudent.getId(), EnrollmentStatus.ACTIVE);
        assertThat(submissionService.submit(assignmentId, otherStudent.getId(), "Ответ").getId()).isNotNull();
    }
}
