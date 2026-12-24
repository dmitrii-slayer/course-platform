package com.courseplatform.service;

import com.courseplatform.entity.Course;
import com.courseplatform.entity.Enrollment;
import com.courseplatform.entity.EnrollmentStatus;
import com.courseplatform.entity.User;
import com.courseplatform.exception.BusinessException;
import com.courseplatform.repository.CourseRepository;
import com.courseplatform.repository.EnrollmentRepository;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EnrollmentService {

    private final EnrollmentRepository enrollmentRepository;
    private final CourseRepository courseRepository;
    private final UserService userService;

    @Transactional
    public Enrollment enroll(Long courseId, Long studentId) {
        Course course = requireCourse(courseId);
        User student = userService.requireStudent(studentId);
        if (enrollmentRepository.findByStudentIdAndCourseId(studentId, courseId).isPresent()) {
            throw BusinessException.conflict("Студент %d уже записан на курс %d".formatted(studentId, courseId));
        }
        return enrollmentRepository.save(new Enrollment(student, course, LocalDateTime.now()));
    }

    @Transactional
    public Enrollment changeStatus(Long courseId, Long studentId, EnrollmentStatus status) {
        Enrollment enrollment = requireEnrollment(courseId, studentId);
        enrollment.setStatus(status);
        return enrollment;
    }

    @Transactional
    public void unenroll(Long courseId, Long studentId) {
        enrollmentRepository.delete(requireEnrollment(courseId, studentId));
    }

    public Page<Enrollment> findStudentsOfCourse(Long courseId, Pageable pageable) {
        requireCourse(courseId);
        return enrollmentRepository.findByCourseId(courseId, pageable);
    }

    public Page<Enrollment> findEnrollmentsOfStudent(Long studentId, Pageable pageable) {
        userService.requireUser(studentId);
        return enrollmentRepository.findByStudentId(studentId, pageable);
    }

    boolean isActivelyEnrolled(Long studentId, Long courseId) {
        return enrollmentRepository.existsByStudentIdAndCourseIdAndStatus(studentId, courseId,
                EnrollmentStatus.ACTIVE);
    }

    private Course requireCourse(Long id) {
        return courseRepository.findById(id).orElseThrow(() -> BusinessException.notFound("Курс", id));
    }

    private Enrollment requireEnrollment(Long courseId, Long studentId) {
        return enrollmentRepository.findByStudentIdAndCourseId(studentId, courseId)
                .orElseThrow(() -> BusinessException.notFound("Запись на курс", "студент %d, курс %d"
                        .formatted(studentId, courseId)));
    }
}
