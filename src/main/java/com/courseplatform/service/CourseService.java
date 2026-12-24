package com.courseplatform.service;

import com.courseplatform.entity.Category;
import com.courseplatform.entity.Course;
import com.courseplatform.entity.Module;
import com.courseplatform.entity.Tag;
import com.courseplatform.entity.User;
import com.courseplatform.exception.BusinessException;
import com.courseplatform.repository.CourseRepository;
import com.courseplatform.repository.CourseReviewRepository;
import com.courseplatform.repository.EnrollmentRepository;
import com.courseplatform.repository.QuizSubmissionRepository;
import com.courseplatform.repository.SubmissionRepository;
import com.courseplatform.repository.TagRepository;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
@Slf4j
public class CourseService {

    private final CourseRepository courseRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final SubmissionRepository submissionRepository;
    private final QuizSubmissionRepository quizSubmissionRepository;
    private final CourseReviewRepository reviewRepository;
    private final TagRepository tagRepository;
    private final CategoryService categoryService;
    private final UserService userService;
    private final ContentService contentService;

    @Transactional
    public CourseWithEnrollment create(Course course, Long categoryId, Long teacherId, List<String> tagNames) {
        User teacher = userService.requireTeacher(teacherId);
        Category category = categoryService.requireCategory(categoryId);
        course.setCategory(category);
        course.setTeacher(teacher);
        String title = requireTrimmedText(course.getTitle(), "Название курса обязательно");
        course.setTitle(title);
        if (course.getStartDate() == null) {
            course.setStartDate(LocalDate.now());
        }
        applyTags(course, tagNames);
        Set<Integer> usedOrders = new HashSet<>();
        int maxOrder = 0;
        for (Module module : course.getModules()) {
            int order = module.getOrderIndex() != null ? module.getOrderIndex() : maxOrder + 1;
            if (!usedOrders.add(order)) {
                throw BusinessException.rule("В курсе \"%s\" уже есть модуль с порядковым номером %d"
                        .formatted(course.getTitle(), order));
            }
            contentService.prepareModule(module, order);
            maxOrder = Math.max(maxOrder, order);
        }
        Course savedCourse = courseRepository.save(course);
        log.info("Создан курс id={} title={} модулей={}", savedCourse.getId(), savedCourse.getTitle(),
                savedCourse.getModules().size());
        return new CourseWithEnrollment(savedCourse, 0L);
    }

    public CourseWithEnrollment findById(Long id) {
        Course course = requireCourse(id);
        return new CourseWithEnrollment(course, enrollmentRepository.countByCourseId(id));
    }

    public CourseWithEnrollment findStructure(Long id) {
        Course course = courseRepository.findStructureById(id)
                .orElseThrow(() -> BusinessException.notFound("Курс", id));
        contentService.initializeStructure(course);
        return new CourseWithEnrollment(course, enrollmentRepository.countByCourseId(id));
    }

    @Transactional
    public CourseWithEnrollment update(Long id, Course changes, Long categoryId, Long teacherId,
                                       List<String> tagNames) {
        Course course = requireCourse(id);
        String title = requireTrimmedText(changes.getTitle(), "Название курса обязательно");
        course.setTitle(title);
        course.setDescription(changes.getDescription());
        course.setDurationHours(changes.getDurationHours());
        course.setStartDate(changes.getStartDate());
        Category category = categoryService.requireCategory(categoryId);
        course.setCategory(category);
        User teacher = userService.requireTeacher(teacherId);
        course.setTeacher(teacher);
        if (tagNames != null) {
            applyTags(course, tagNames);
        }
        return new CourseWithEnrollment(course, enrollmentRepository.countByCourseId(id));
    }

    @Transactional
    public void delete(Long id) {
        Course course = requireCourse(id);
        if (enrollmentRepository.existsByCourseId(id)) {
            throw BusinessException.rule("Нельзя удалить курс: на него есть записи студентов");
        }
        if (submissionRepository.existsByAssignmentLessonModuleCourseId(id)) {
            throw BusinessException.rule("Нельзя удалить курс: по его заданиям есть решения студентов");
        }
        if (quizSubmissionRepository.existsByQuizModuleCourseId(id)) {
            throw BusinessException.rule("Нельзя удалить курс: по его тестам есть результаты студентов");
        }
        if (reviewRepository.existsByCourseId(id)) {
            throw BusinessException.rule("Нельзя удалить курс: у него есть отзывы студентов");
        }
        courseRepository.delete(course);
        courseRepository.flush();
        log.info("Удалён курс id={}", id);
    }

    private Course requireCourse(Long id) {
        return courseRepository.findById(id).orElseThrow(() -> BusinessException.notFound("Курс", id));
    }

    private static String requireTrimmedText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw BusinessException.rule(message);
        }
        return value.trim();
    }

    private void applyTags(Course course, List<String> tagNames) {
        if (tagNames == null) {
            return;
        }
        course.getTags().clear();
        Set<String> requestedKeys = new HashSet<>();
        for (String name : tagNames) {
            if (name == null || name.isBlank()) {
                continue;
            }
            String trimmedName = name.trim();
            String tagKey = trimmedName.toLowerCase(Locale.ROOT);
            if (!requestedKeys.add(tagKey)) {
                continue;
            }
            Tag tag = tagRepository.findByNameIgnoreCase(trimmedName)
                    .orElseGet(() -> tagRepository.save(new Tag(trimmedName)));
            course.getTags().add(tag);
        }
    }
}
