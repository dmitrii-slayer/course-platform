package com.courseplatform.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.courseplatform.entity.Assignment;
import com.courseplatform.entity.Lesson;
import com.courseplatform.entity.LessonMaterial;
import com.courseplatform.entity.MaterialType;
import com.courseplatform.entity.Module;
import com.courseplatform.entity.Submission;
import com.courseplatform.entity.User;
import com.courseplatform.exception.BusinessRuleException;
import com.courseplatform.repository.LessonRepository;
import com.courseplatform.repository.ModuleRepository;
import com.courseplatform.support.AbstractIntegrationTest;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

class ContentServiceIT extends AbstractIntegrationTest {

    @Autowired
    private ModuleRepository moduleRepository;
    @Autowired
    private LessonRepository lessonRepository;

    private Long courseId;
    private Long moduleId;
    private Long lessonId;
    private Long assignmentId;

    @BeforeEach
    void setUp() {
        CourseWithEnrollment course = createCourseWithProgram(createTeacher().getId());
        courseId = course.course().getId();
        Module module = course.course().getModules().getFirst();
        moduleId = module.getId();
        Lesson lesson = module.getLessons().getFirst();
        lessonId = lesson.getId();
        assignmentId = lesson.getAssignments().getFirst().getId();
    }

    @Test
    void addModuleWithLessonsMaterialsAndAssignments() {
        Module draftModule = new Module("Модуль 2", "Описание", null);
        Lesson lesson1 = new Lesson("Урок 1", null);
        lesson1.setContent("Текст");
        lesson1.addMaterial(new LessonMaterial("Ссылка", "https://example.com", MaterialType.LINK));
        lesson1.addAssignment(new Assignment("ДЗ", null, LocalDate.now().plusDays(1), 50));
        draftModule.addLesson(lesson1);
        draftModule.addLesson(new Lesson("Урок 2", null));

        Module module = contentService.addModule(courseId, draftModule);

        assertThat(module.getOrderIndex()).isEqualTo(2);
        assertThat(module.getLessons()).extracting(Lesson::getOrderIndex).containsExactly(1, 2);
        assertThat(module.getLessons().getFirst().getMaterials()).hasSize(1);
        assertThat(module.getLessons().getFirst().getAssignments().getFirst().getMaxScore()).isEqualTo(50);
        assertThat(courseService.findStructure(courseId).course().getModules()).hasSize(2);
        assertThat(contentService.findModule(module.getId()).getTitle()).isEqualTo("Модуль 2");
    }

    @Test
    void updateModuleChangesFieldsAndRejectsDuplicateOrder() {
        Module secondModule = contentService.addModule(courseId, new Module("Модуль 2", null, null));

        assertThatThrownBy(() -> contentService.addModule(courseId, new Module("Дубль", null, 1)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("порядковым номером 1");
        assertThatThrownBy(() -> contentService.updateModule(secondModule.getId(), new Module("Модуль 2", null, 1)))
                .hasMessageContaining("порядковым номером 1");
        Module updatedModule = contentService.updateModule(secondModule.getId(),
                new Module("Переименован", "Новое", 3));
        assertThat(updatedModule.getTitle()).isEqualTo("Переименован");
        assertThat(updatedModule.getOrderIndex()).isEqualTo(3);
        assertThat(contentService.findModulesOfCourse(courseId,
                PageRequest.of(0, 20, Sort.by("orderIndex"))).getContent()).extracting(Module::getTitle)
                .containsExactly("Модуль 1", "Переименован");
    }

    @Test
    void moduleOrderIsProtectedByDatabase() {
        Module secondModule = contentService.addModule(courseId, new Module("Модуль 2", null, null));
        Module duplicateModule = new Module("Дубль", null, 1);
        duplicateModule.setCourse(secondModule.getCourse());

        assertThatThrownBy(() -> moduleRepository.saveAndFlush(duplicateModule))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void lessonOrderIsUniqueInModuleAndRejectsDuplicatesOnAddAndUpdate() {
        Lesson secondLesson = contentService.addLesson(moduleId, new Lesson("Урок 2", null));
        assertThat(secondLesson.getOrderIndex()).isEqualTo(2);

        assertThatThrownBy(() -> contentService.addLesson(moduleId, new Lesson("Дубль", 1)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("порядковым номером 1");
        assertThatThrownBy(() -> contentService.updateLesson(secondLesson.getId(), new Lesson("Урок 2", 1)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("порядковым номером 1");
        Lesson duplicateLesson = new Lesson("Дубль", 1);
        duplicateLesson.setModule(secondLesson.getModule());
        assertThatThrownBy(() -> lessonRepository.saveAndFlush(duplicateLesson))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void addUpdateAndRemoveLessonAndMaterial() {
        Lesson lesson = new Lesson("Урок 2", null);
        lesson.setContent("Содержимое");
        lesson.setVideoUrl("https://video");
        Lesson addedLesson = contentService.addLesson(moduleId, lesson);
        assertThat(addedLesson.getOrderIndex()).isEqualTo(2);
        Lesson lessonChanges = new Lesson("Урок 2 (обновлён)", null);
        lessonChanges.setContent("Новый текст");
        Lesson updatedLesson = contentService.updateLesson(addedLesson.getId(), lessonChanges);
        assertThat(updatedLesson.getTitle()).isEqualTo("Урок 2 (обновлён)");
        assertThat(updatedLesson.getContent()).isEqualTo("Новый текст");

        LessonMaterial addedMaterial = contentService.addMaterial(lessonId,
                new LessonMaterial("Статья", "https://example.com/article", MaterialType.DOCUMENT));
        assertThat(contentService.updateMaterial(addedMaterial.getId(),
                new LessonMaterial("Статья 2", "https://example.com/2", MaterialType.VIDEO)).getType())
                .isEqualTo(MaterialType.VIDEO);
        contentService.removeMaterial(addedMaterial.getId());
        assertThat(contentService.updateLesson(lessonId, new Lesson("Урок 1", null)).getMaterials()).isEmpty();

        contentService.removeLesson(addedLesson.getId());
        assertThat(courseService.findStructure(courseId).course().getModules().getFirst().getLessons()).hasSize(1);
        contentService.removeModule(moduleId);
        assertThat(courseService.findStructure(courseId).course().getModules()).isEmpty();
    }

    @Test
    void createUpdateAndRemoveAssignment() {
        Assignment createdAssignment = contentService.createAssignment(lessonId,
                new Assignment("ДЗ 2", "Описание", LocalDate.of(2099, 1, 1), null));
        assertThat(createdAssignment.getMaxScore()).isEqualTo(100);
        Assignment assignmentChanges = new Assignment("ДЗ 2", "Другое описание", LocalDate.of(2099, 2, 1), 10);
        Assignment updatedAssignment = contentService.updateAssignment(createdAssignment.getId(), assignmentChanges);
        assertThat(updatedAssignment.getMaxScore()).isEqualTo(10);
        assertThat(updatedAssignment.getDescription()).isEqualTo("Другое описание");
        assertThat(contentService.findAssignment(createdAssignment.getId()).getTitle()).isEqualTo("ДЗ 2");

        contentService.removeAssignment(createdAssignment.getId());
        assertThat(courseService.findStructure(courseId).course().getModules().getFirst().getLessons().getFirst()
                .getAssignments()).hasSize(1);
    }

    @Test
    void assignmentMaxScoreIsValidatedInService() {
        assertThatThrownBy(() -> contentService.createAssignment(lessonId,
                new Assignment("ДЗ", null, null, 0)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("от 1 до 1000");
        assertThatThrownBy(() -> contentService.createAssignment(lessonId,
                new Assignment("ДЗ", null, null, 1001)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void assignmentWithSubmissionsCannotBeDeletedOrNarrowedBelowGrade() {
        User student = createStudent();
        enrollmentService.enroll(courseId, student.getId());
        Submission submission = submissionService.submit(assignmentId, student.getId(), "Решение");
        submissionService.grade(submission.getId(), 90, null);

        assertThatThrownBy(() -> contentService.removeAssignment(assignmentId))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("решения студентов");
        assertThatThrownBy(() -> contentService.updateAssignment(assignmentId,
                new Assignment("ДЗ 1", null, null, 80)))
                .hasMessageContaining("более высокой оценкой");
        assertThat(contentService.updateAssignment(assignmentId,
                new Assignment("ДЗ 1", null, null, 95)).getMaxScore()).isEqualTo(95);
        assertThat(contentService.submissionCount(assignmentId)).isEqualTo(1);
    }
}
