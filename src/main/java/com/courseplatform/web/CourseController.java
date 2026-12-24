package com.courseplatform.web;

import com.courseplatform.entity.Course;
import com.courseplatform.entity.Enrollment;
import com.courseplatform.service.CourseService;
import com.courseplatform.service.CourseWithEnrollment;
import com.courseplatform.service.EnrollmentService;
import com.courseplatform.service.ReviewService;
import com.courseplatform.web.dto.request.CourseCreateRequest;
import com.courseplatform.web.dto.request.CourseUpdateRequest;
import com.courseplatform.web.dto.request.EnrollmentRequest;
import com.courseplatform.web.dto.request.EnrollmentUpdateRequest;
import com.courseplatform.web.dto.request.ReviewCreateRequest;
import com.courseplatform.web.dto.response.CourseDetailsResponse;
import com.courseplatform.web.dto.response.CourseResponse;
import com.courseplatform.web.dto.response.EnrollmentResponse;
import com.courseplatform.web.dto.response.ReviewResponse;
import com.courseplatform.web.mapper.CourseMapper;
import com.courseplatform.web.mapper.EnrollmentMapper;
import com.courseplatform.web.mapper.ModuleMapper;
import com.courseplatform.web.mapper.ReviewMapper;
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
@RequestMapping("/api/courses")
@RequiredArgsConstructor
public class CourseController {

    private final CourseService courseService;
    private final EnrollmentService enrollmentService;
    private final ReviewService reviewService;
    private final CourseMapper courseMapper;
    private final ModuleMapper moduleMapper;
    private final EnrollmentMapper enrollmentMapper;
    private final ReviewMapper reviewMapper;

    @PostMapping
    public ResponseEntity<CourseDetailsResponse> create(@Valid @RequestBody CourseCreateRequest request) {
        Course draftCourse = new Course(request.title(), null, null, request.startDate());
        draftCourse.setDescription(request.description());
        draftCourse.setDurationHours(request.durationHours());
        if (request.modules() != null) {
            request.modules().forEach(moduleRequest -> draftCourse.addModule(moduleMapper.toModule(moduleRequest)));
        }
        CourseWithEnrollment createdCourse = courseService.create(draftCourse, request.categoryId(),
                request.teacherId(),
                request.tags());
        CourseWithEnrollment fullCourse = courseService.findStructure(createdCourse.course().getId());
        return ResponseEntity.created(URI.create("/api/courses/" + fullCourse.course().getId()))
                .body(courseMapper.toCourseDetails(fullCourse));
    }

    @GetMapping("/{id}")
    public CourseResponse findById(@PathVariable Long id) {
        return courseMapper.toCourse(courseService.findById(id));
    }

    @GetMapping("/{id}/structure")
    public CourseDetailsResponse findStructure(@PathVariable Long id) {
        return courseMapper.toCourseDetails(courseService.findStructure(id));
    }

    @PutMapping("/{id}")
    public CourseResponse update(@PathVariable Long id, @Valid @RequestBody CourseUpdateRequest request) {
        Course courseChanges = new Course(request.title(), null, null, request.startDate());
        courseChanges.setDescription(request.description());
        courseChanges.setDurationHours(request.durationHours());
        CourseWithEnrollment updatedCourse = courseService.update(id, courseChanges, request.categoryId(),
                request.teacherId(), request.tags());
        return courseMapper.toCourse(updatedCourse);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        courseService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{courseId}/enrollments")
    public ResponseEntity<EnrollmentResponse> enroll(@PathVariable Long courseId,
                                                     @Valid @RequestBody EnrollmentRequest request) {
        Enrollment enrollment = enrollmentService.enroll(courseId, request.studentId());
        EnrollmentResponse createdEnrollment = enrollmentMapper.toEnrollment(enrollment);
        return ResponseEntity.created(URI.create("/api/courses/" + courseId + "/enrollments/" + createdEnrollment.id()))
                .body(createdEnrollment);
    }

    @GetMapping("/{courseId}/enrollments")
    public Page<EnrollmentResponse> findEnrollments(@PathVariable Long courseId,
                                                    @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return enrollmentService.findStudentsOfCourse(courseId, pageable).map(enrollmentMapper::toEnrollment);
    }

    @PutMapping("/{courseId}/enrollments/{studentId}")
    public EnrollmentResponse updateEnrollment(@PathVariable Long courseId, @PathVariable Long studentId,
                                               @Valid @RequestBody EnrollmentUpdateRequest request) {
        return enrollmentMapper.toEnrollment(enrollmentService.changeStatus(courseId, studentId, request.status()));
    }

    @DeleteMapping("/{courseId}/enrollments/{studentId}")
    public ResponseEntity<Void> unenroll(@PathVariable Long courseId, @PathVariable Long studentId) {
        enrollmentService.unenroll(courseId, studentId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{courseId}/reviews")
    public Page<ReviewResponse> findReviews(@PathVariable Long courseId,
                                            @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return reviewService.findByCourse(courseId, pageable).map(reviewMapper::toReview);
    }

    @GetMapping("/{courseId}/rating")
    public Double averageRating(@PathVariable Long courseId) {
        return reviewService.averageRating(courseId);
    }

    @PostMapping("/{courseId}/reviews")
    public ResponseEntity<ReviewResponse> addReview(@PathVariable Long courseId,
                                                    @Valid @RequestBody ReviewCreateRequest request) {
        ReviewResponse createdReview = reviewMapper.toReview(reviewService.create(courseId, request.studentId(),
                request.rating(), request.comment()));
        return ResponseEntity.created(URI.create("/api/reviews/" + createdReview.id())).body(createdReview);
    }
}
