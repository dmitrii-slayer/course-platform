package com.courseplatform.service;

import com.courseplatform.entity.Assignment;
import com.courseplatform.entity.Course;
import com.courseplatform.entity.Lesson;
import com.courseplatform.entity.LessonMaterial;
import com.courseplatform.entity.Module;
import com.courseplatform.entity.Quiz;
import com.courseplatform.exception.BusinessException;
import com.courseplatform.repository.AssignmentRepository;
import com.courseplatform.repository.CourseRepository;
import com.courseplatform.repository.LessonMaterialRepository;
import com.courseplatform.repository.LessonRepository;
import com.courseplatform.repository.ModuleRepository;
import com.courseplatform.repository.QuizSubmissionRepository;
import com.courseplatform.repository.SubmissionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.Hibernate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
@Slf4j
public class ContentService {

    private final CourseRepository courseRepository;
    private final ModuleRepository moduleRepository;
    private final LessonRepository lessonRepository;
    private final LessonMaterialRepository materialRepository;
    private final AssignmentRepository assignmentRepository;
    private final SubmissionRepository submissionRepository;
    private final QuizSubmissionRepository quizSubmissionRepository;

    @Transactional
    public Module addModule(Long courseId, Module module) {
        Course course = requireCourse(courseId);
        int orderIndex = module.getOrderIndex() != null ? module.getOrderIndex()
                : moduleRepository.findMaxOrderIndex(courseId) + 1;
        if (moduleRepository.existsByCourseIdAndOrderIndex(courseId, orderIndex)) {
            throw BusinessException.rule("В курсе id=%d уже есть модуль с порядковым номером %d"
                    .formatted(courseId, orderIndex));
        }
        prepareModule(module, orderIndex);
        course.addModule(module);
        moduleRepository.save(module);
        log.info("В курс id={} добавлен модуль id={}", courseId, module.getId());
        initializeModule(module);
        return module;
    }

    public Module findModule(Long moduleId) {
        Module module = requireModule(moduleId);
        initializeModule(module);
        return module;
    }

    public Page<Module> findModulesOfCourse(Long courseId, Pageable pageable) {
        requireCourse(courseId);
        Page<Module> modules = moduleRepository.findByCourseId(courseId, pageable);
        modules.forEach(this::initializeModule);
        return modules;
    }

    @Transactional
    public Module updateModule(Long moduleId, Module changes) {
        Module module = requireModule(moduleId);
        if (changes.getOrderIndex() != null) {
            if (moduleRepository.existsByCourseIdAndOrderIndexAndIdNot(
                    module.getCourse().getId(), changes.getOrderIndex(), moduleId)) {
                throw BusinessException.rule("В курсе уже есть модуль с порядковым номером %d"
                        .formatted(changes.getOrderIndex()));
            }
            module.setOrderIndex(changes.getOrderIndex());
        }
        String title = requireTrimmedText(changes.getTitle(), "Название модуля обязательно");
        module.setTitle(title);
        module.setDescription(changes.getDescription());
        initializeModule(module);
        return module;
    }

    @Transactional
    public void removeModule(Long moduleId) {
        Module module = requireModule(moduleId);
        if (submissionRepository.existsByAssignmentLessonModuleId(moduleId)) {
            throw BusinessException.rule("Нельзя удалить модуль: по его заданиям уже есть решения студентов");
        }
        if (quizSubmissionRepository.existsByQuizModuleId(moduleId)) {
            throw BusinessException.rule("Нельзя удалить модуль: по его тесту уже есть результаты студентов");
        }
        module.getCourse().removeModule(module);
        moduleRepository.delete(module);
        moduleRepository.flush();
    }

    @Transactional
    public Lesson addLesson(Long moduleId, Lesson lesson) {
        Module module = requireModule(moduleId);
        int orderIndex = lesson.getOrderIndex() != null ? lesson.getOrderIndex()
                : lessonRepository.findMaxOrderIndex(moduleId) + 1;
        if (lessonRepository.existsByModuleIdAndOrderIndex(moduleId, orderIndex)) {
            throw BusinessException.rule("В модуле id=%d уже есть урок с порядковым номером %d"
                    .formatted(moduleId, orderIndex));
        }
        prepareLesson(lesson, orderIndex);
        module.addLesson(lesson);
        lessonRepository.save(lesson);
        initializeLesson(lesson);
        return lesson;
    }

    @Transactional
    public Lesson updateLesson(Long lessonId, Lesson changes) {
        Lesson lesson = requireLesson(lessonId);
        String title = requireTrimmedText(changes.getTitle(), "Название урока обязательно");
        lesson.setTitle(title);
        lesson.setContent(changes.getContent());
        lesson.setVideoUrl(changes.getVideoUrl());
        if (changes.getOrderIndex() != null) {
            if (lessonRepository.existsByModuleIdAndOrderIndexAndIdNot(
                    lesson.getModule().getId(), changes.getOrderIndex(), lessonId)) {
                throw BusinessException.rule("В модуле уже есть урок с порядковым номером %d"
                        .formatted(changes.getOrderIndex()));
            }
            lesson.setOrderIndex(changes.getOrderIndex());
        }
        initializeLesson(lesson);
        return lesson;
    }

    @Transactional
    public void removeLesson(Long lessonId) {
        Lesson lesson = requireLesson(lessonId);
        if (submissionRepository.existsByAssignmentLessonId(lessonId)) {
            throw BusinessException.rule("Нельзя удалить урок: по его заданиям уже есть решения студентов");
        }
        lesson.getModule().removeLesson(lesson);
        lessonRepository.delete(lesson);
        lessonRepository.flush();
    }

    @Transactional
    public LessonMaterial addMaterial(Long lessonId, LessonMaterial material) {
        Lesson lesson = requireLesson(lessonId);
        prepareMaterial(material);
        lesson.addMaterial(material);
        materialRepository.save(material);
        return material;
    }

    @Transactional
    public LessonMaterial updateMaterial(Long materialId, LessonMaterial changes) {
        LessonMaterial material = requireMaterial(materialId);
        String title = requireTrimmedText(changes.getTitle(), "Название материала обязательно");
        material.setTitle(title);
        String url = requireTrimmedText(changes.getUrl(), "Ссылка обязательна");
        material.setUrl(url);
        if (changes.getType() == null) {
            throw BusinessException.rule("Тип материала обязателен");
        }
        material.setType(changes.getType());
        return material;
    }

    @Transactional
    public void removeMaterial(Long materialId) {
        LessonMaterial material = requireMaterial(materialId);
        material.getLesson().removeMaterial(material);
        materialRepository.delete(material);
        materialRepository.flush();
    }

    @Transactional
    public Assignment createAssignment(Long lessonId, Assignment assignment) {
        Lesson lesson = requireLesson(lessonId);
        prepareAssignment(assignment);
        lesson.addAssignment(assignment);
        assignmentRepository.save(assignment);
        return assignment;
    }

    @Transactional
    public Assignment updateAssignment(Long assignmentId, Assignment changes) {
        Assignment assignment = requireAssignment(assignmentId);
        int newMaxScore = changes.getMaxScore() == null
                ? assignment.getMaxScore() : validateMaxScore(changes.getMaxScore());
        if (newMaxScore < assignment.getMaxScore()
                && submissionRepository.existsByAssignmentIdAndScoreGreaterThan(assignmentId, newMaxScore)) {
            throw BusinessException.rule(
                    "Нельзя уменьшить максимальный балл до %d: уже есть решения с более высокой оценкой"
                            .formatted(newMaxScore));
        }
        String title = requireTrimmedText(changes.getTitle(), "Название задания обязательно");
        assignment.setTitle(title);
        assignment.setDescription(changes.getDescription());
        assignment.setDueDate(changes.getDueDate());
        assignment.setMaxScore(newMaxScore);
        return assignment;
    }

    @Transactional
    public void removeAssignment(Long assignmentId) {
        Assignment assignment = requireAssignment(assignmentId);
        if (submissionRepository.existsByAssignmentId(assignmentId)) {
            throw BusinessException.rule("Нельзя удалить задание: по нему уже есть решения студентов");
        }
        assignment.getLesson().removeAssignment(assignment);
        assignmentRepository.delete(assignment);
        assignmentRepository.flush();
    }

    public Assignment findAssignment(Long assignmentId) {
        return requireAssignment(assignmentId);
    }

    void prepareModule(Module module, int orderIndex) {
        String title = requireTrimmedText(module.getTitle(), "Название модуля обязательно");
        module.setTitle(title);
        module.setOrderIndex(orderIndex);
        int nextIndex = 0;
        for (Lesson lesson : module.getLessons()) {
            int order = lesson.getOrderIndex() == null ? ++nextIndex : lesson.getOrderIndex();
            prepareLesson(lesson, order);
        }
    }

    private void prepareLesson(Lesson lesson, int orderIndex) {
        String title = requireTrimmedText(lesson.getTitle(), "Название урока обязательно");
        lesson.setTitle(title);
        lesson.setOrderIndex(orderIndex);
        lesson.getMaterials().forEach(this::prepareMaterial);
        lesson.getAssignments().forEach(this::prepareAssignment);
    }

    private void prepareMaterial(LessonMaterial material) {
        String title = requireTrimmedText(material.getTitle(), "Название материала обязательно");
        material.setTitle(title);
        String url = requireTrimmedText(material.getUrl(), "Ссылка обязательна");
        material.setUrl(url);
        if (material.getType() == null) {
            throw BusinessException.rule("Тип материала обязателен");
        }
    }

    private void prepareAssignment(Assignment assignment) {
        String title = requireTrimmedText(assignment.getTitle(), "Название задания обязательно");
        assignment.setTitle(title);
        int maxScore = assignment.getMaxScore() == null ? 100 : validateMaxScore(assignment.getMaxScore());
        assignment.setMaxScore(maxScore);
    }

    private static int validateMaxScore(int maxScore) {
        if (maxScore < 1 || maxScore > 1000) {
            throw BusinessException.rule("Максимальный балл задания должен быть от 1 до 1000");
        }
        return maxScore;
    }

    void initializeStructure(Course course) {
        Hibernate.initialize(course.getTags());
        course.getModules().forEach(this::initializeModule);
    }

    private void initializeModule(Module module) {
        module.getLessons().forEach(this::initializeLesson);
        if (module.getQuiz() != null) {
            initializeQuiz(module.getQuiz());
        }
    }

    private void initializeLesson(Lesson lesson) {
        Hibernate.initialize(lesson.getMaterials());
        Hibernate.initialize(lesson.getAssignments());
    }

    void initializeQuiz(Quiz quiz) {
        quiz.getQuestions().forEach(question -> Hibernate.initialize(question.getOptions()));
    }

    public long submissionCount(Long assignmentId) {
        return submissionRepository.countByAssignmentId(assignmentId);
    }

    Module requireModule(Long id) {
        return moduleRepository.findById(id).orElseThrow(() -> BusinessException.notFound("Модуль", id));
    }

    private Lesson requireLesson(Long id) {
        return lessonRepository.findById(id).orElseThrow(() -> BusinessException.notFound("Урок", id));
    }

    Assignment requireAssignment(Long id) {
        return assignmentRepository.findById(id).orElseThrow(() -> BusinessException.notFound("Задание", id));
    }

    private Course requireCourse(Long id) {
        return courseRepository.findById(id).orElseThrow(() -> BusinessException.notFound("Курс", id));
    }

    private LessonMaterial requireMaterial(Long id) {
        return materialRepository.findById(id).orElseThrow(() -> BusinessException.notFound("Материал урока", id));
    }

    private static String requireTrimmedText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw BusinessException.rule(message);
        }
        return value.trim();
    }

}
