package com.courseplatform.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.courseplatform.entity.Assignment;
import com.courseplatform.entity.Category;
import com.courseplatform.entity.Course;
import com.courseplatform.entity.EnrollmentStatus;
import com.courseplatform.entity.Lesson;
import com.courseplatform.entity.Module;
import com.courseplatform.entity.Tag;
import com.courseplatform.entity.User;
import com.courseplatform.entity.UserRole;
import com.courseplatform.exception.BusinessException;
import com.courseplatform.exception.BusinessRuleException;
import com.courseplatform.exception.NotFoundException;
import com.courseplatform.repository.AssignmentRepository;
import com.courseplatform.repository.CourseRepository;
import com.courseplatform.repository.LessonRepository;
import com.courseplatform.repository.ModuleRepository;
import com.courseplatform.repository.TagRepository;
import com.courseplatform.support.AbstractIntegrationTest;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

class CourseServiceIT extends AbstractIntegrationTest {

    @Autowired
    private CourseRepository courseRepository;
    @Autowired
    private ModuleRepository moduleRepository;
    @Autowired
    private LessonRepository lessonRepository;
    @Autowired
    private AssignmentRepository assignmentRepository;
    @Autowired
    private TagRepository tagRepository;

    @Test
    void createPersistsWholeProgramByCascade() {
        User teacher = createTeacher();
        Category category = createCategory("Категория");
        Course draftCourse = new Course("Курс", null, null, null);
        Module module = new Module("Модуль", "Описание модуля", null);
        Lesson lesson = new Lesson("Урок", null);
        lesson.setContent("Текст урока");
        lesson.addAssignment(new Assignment("ДЗ", "Описание ДЗ", LocalDate.now().plusDays(3), 50));
        module.addLesson(lesson);
        draftCourse.addModule(module);

        CourseWithEnrollment createdCourse = courseService.create(draftCourse, category.getId(), teacher.getId(),
                List.of("Java", "orm"));
        flushAndClear();

        Course loadedCourse = courseRepository.findById(createdCourse.course().getId()).orElseThrow();
        assertThat(loadedCourse.getModules()).hasSize(1);
        Module loadedModule = loadedCourse.getModules().getFirst();
        assertThat(loadedModule.getLessons()).hasSize(1);
        Assignment assignment = loadedModule.getLessons().getFirst().getAssignments().getFirst();
        assertThat(assignment.getTitle()).isEqualTo("ДЗ");
        assertThat(assignment.getMaxScore()).isEqualTo(50);
        assertThat(loadedCourse.getTeacher().getEmail()).isEqualTo(teacher.getEmail());
        assertThat(loadedCourse.getCategory().getId()).isEqualTo(category.getId());
        assertThat(loadedCourse.getTags()).extracting(Tag::getName).containsExactlyInAnyOrder("Java", "orm");
        assertThat(loadedCourse.getStartDate()).isEqualTo(LocalDate.now());
        assertThat(createdCourse.enrollmentCount()).isZero();
    }

    @Test
    void autoNumberingGivesModulesAndLessonsDistinctOrder() {
        User teacher = createTeacher();
        Category category = createCategory("Категория");
        Course draftCourse = new Course("Курс", null, null, LocalDate.of(2025, 9, 1));
        Module firstModule = new Module("Первый", null, null);
        firstModule.addLesson(new Lesson("Урок A", null));
        firstModule.addLesson(new Lesson("Урок B", null));
        draftCourse.addModule(firstModule);
        draftCourse.addModule(new Module("Второй", null, null));

        CourseWithEnrollment createdCourse = courseService.create(draftCourse, category.getId(), teacher.getId(), null);

        assertThat(createdCourse.course().getModules()).extracting(Module::getOrderIndex).containsExactly(1, 2);
        assertThat(createdCourse.course().getModules().getFirst().getLessons())
                .extracting(Lesson::getOrderIndex).containsExactly(1, 2);
    }

    @Test
    void createRejectsDuplicateModuleOrder() {
        User teacher = createTeacher();
        Category category = createCategory("К");
        Course draftCourse = new Course("Курс", null, null, null);
        draftCourse.addModule(new Module("A", null, 1));
        draftCourse.addModule(new Module("B", null, 1));

        assertThatThrownBy(() -> courseService.create(draftCourse, category.getId(), teacher.getId(), null))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("порядковым номером 1");
        assertThat(courseRepository.count()).isZero();
    }

    @Test
    void updateChangesFieldsAndReusesTagsIgnoringCase() {
        User teacher = createTeacher();
        CourseWithEnrollment createdCourse = createCourseWithProgram(teacher.getId());
        Category otherCategory = createCategory("Базы данных");
        Long id = createdCourse.course().getId();

        Course courseChanges = new Course("Java ORM и Hibernate", null, null, LocalDate.of(2025, 9, 1));
        courseChanges.setDescription("Новое описание");
        courseChanges.setDurationHours(30);
        CourseWithEnrollment updatedCourse = courseService.update(id, courseChanges, otherCategory.getId(),
                teacher.getId(),
                List.of("java", " Hibernate ", " "));

        assertThat(updatedCourse.course().getTitle()).isEqualTo("Java ORM и Hibernate");
        assertThat(updatedCourse.course().getDescription()).isEqualTo("Новое описание");
        assertThat(updatedCourse.course().getDurationHours()).isEqualTo(30);
        assertThat(updatedCourse.course().getCategory().getId()).isEqualTo(otherCategory.getId());
        assertThat(updatedCourse.course().getTeacher().getId()).isEqualTo(teacher.getId());
        assertThat(updatedCourse.course().getTags()).extracting(Tag::getName)
                .containsExactlyInAnyOrder("Java", "Hibernate");
        CourseWithEnrollment courseWithSameTags = courseService.update(id, courseChanges, otherCategory.getId(),
                teacher.getId(), null);
        assertThat(courseWithSameTags.course().getTags()).hasSize(2);
        Tag originalTag = updatedCourse.course().getTags().stream()
                .filter(tag -> tag.getName().equals("Java")).findFirst().orElseThrow();
        assertThat(tagRepository.findByNameIgnoreCase("java")).contains(originalTag);
    }

    @Test
    void duplicateTagNamesInRequestReuseOneRowAndDatabaseRejectsCaseVariant() {
        User teacher = createTeacher();
        Category category = createCategory("Базы данных");
        Course draftCourse = new Course("Курс с тегами", null, null, null);

        CourseWithEnrollment createdCourse = courseService.create(draftCourse, category.getId(), teacher.getId(),
                List.of("Java", "java", "JAVA"));
        flushAndClear();

        assertThat(createdCourse.course().getTags()).hasSize(1);
        assertThat(tagRepository.count()).isEqualTo(1);
        assertThatThrownBy(() -> tagRepository.saveAndFlush(new Tag("java")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void enrollmentCountReflectsEnrollments() {
        User teacher = createTeacher();
        CourseWithEnrollment firstCourse = createCourseWithProgram(teacher.getId());
        Course draftCourse = new Course("Другой курс", null, null, null);
        CourseWithEnrollment secondCourse = courseService.create(draftCourse, firstCourse.course().getCategory().getId(),
                teacher.getId(), null);
        User student = createStudent();
        User otherStudent = createUser("Олег", "oleg@test.local", UserRole.STUDENT);

        enrollmentService.enroll(firstCourse.course().getId(), student.getId());
        enrollmentService.enroll(firstCourse.course().getId(), otherStudent.getId());
        enrollmentService.changeStatus(firstCourse.course().getId(), otherStudent.getId(), EnrollmentStatus.COMPLETED);
        enrollmentService.enroll(secondCourse.course().getId(), student.getId());

        assertThat(courseService.findById(firstCourse.course().getId()).enrollmentCount()).isEqualTo(2);
        assertThat(courseService.findById(secondCourse.course().getId()).enrollmentCount()).isEqualTo(1);
    }

    @Test
    void structureIsOrderedAndContainsSubmissionCounts() {
        User teacher = createTeacher();
        CourseWithEnrollment createdCourse = createCourseWithProgram(teacher.getId());
        Long courseId = createdCourse.course().getId();
        User student = createStudent();
        enrollmentService.enroll(courseId, student.getId());
        Assignment assignment = createdCourse.course().getModules().getFirst().getLessons().getFirst()
                .getAssignments().getFirst();
        submissionService.submit(assignment.getId(), student.getId(), "Ответ");
        long quizId = createQuiz(createdCourse.course().getModules().getFirst().getId());
        flushAndClear();

        CourseWithEnrollment courseStructure = courseService.findStructure(courseId);
        assertThat(courseStructure.enrollmentCount()).isEqualTo(1);
        Module module = courseStructure.course().getModules().getFirst();
        assertThat(module.getQuiz().getId()).isEqualTo(quizId);
        assertThat(module.getQuiz().maxScore()).isEqualTo(2);
        Lesson lesson = module.getLessons().getFirst();
        Assignment assignmentInStructure = lesson.getAssignments().getFirst();
        assertThat(assignmentInStructure.getSubmissions()).hasSize(1);
        assertThat(contentService.submissionCount(assignmentInStructure.getId())).isEqualTo(1);
        assertThat(module.getQuiz().getQuestions().getFirst().getOptions()).hasSize(2);
    }

    @Test
    void deleteCascadesToModulesLessonsAndAssignmentsWhenNoHistory() {
        CourseWithEnrollment createdCourse = createCourseWithProgram(createTeacher().getId());
        Long courseId = createdCourse.course().getId();
        long moduleId = createdCourse.course().getModules().getFirst().getId();
        long lessonId = createdCourse.course().getModules().getFirst().getLessons().getFirst().getId();
        long assignmentId = createdCourse.course().getModules().getFirst().getLessons().getFirst()
                .getAssignments().getFirst().getId();
        flushAndClear();

        courseService.delete(courseId);
        flushAndClear();

        assertThat(courseRepository.findById(courseId)).isEmpty();
        assertThat(moduleRepository.findById(moduleId)).isEmpty();
        assertThat(lessonRepository.findById(lessonId)).isEmpty();
        assertThat(assignmentRepository.findById(assignmentId)).isEmpty();
    }

    @Test
    void deleteIsRejectedWhenCourseHasEnrollmentsOrReviews() {
        User teacher = createTeacher();
        CourseWithEnrollment createdCourse = createCourseWithProgram(teacher.getId());
        Long courseId = createdCourse.course().getId();
        User student = createStudent();
        enrollmentService.enroll(courseId, student.getId());

        assertThatThrownBy(() -> courseService.delete(courseId))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("записи студентов");

        CourseWithEnrollment secondCourse = createCourseWithProgram(teacher.getId());
        Long secondCourseId = secondCourse.course().getId();
        enrollmentService.enroll(secondCourseId, student.getId());
        reviewService.create(secondCourseId, student.getId(), 5, "Отзыв");
        enrollmentService.unenroll(secondCourseId, student.getId());
        assertThatThrownBy(() -> courseService.delete(secondCourseId))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("отзывы студентов");
        assertThat(courseRepository.existsById(courseId)).isTrue();
        assertThat(courseRepository.existsById(secondCourseId)).isTrue();
    }

    @Test
    void unknownCourseGivesNotFoundAndNonTeacherOrMissingCategoryIsRejected() {
        assertThatThrownBy(() -> courseService.findById(42L)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> courseService.findStructure(42L)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> courseService.delete(42L)).isInstanceOf(NotFoundException.class);

        User teacher = createTeacher();
        User student = createStudent();
        Category category = createCategory("К");
        assertThatThrownBy(() -> courseService.create(new Course("Курс", null, null, null), category.getId(),
                student.getId(), null))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("не является преподавателем");
        assertThatThrownBy(() -> courseService.create(new Course("Курс", null, null, null), 999_999L,
                teacher.getId(), null))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("Категория");
        assertThatThrownBy(() -> courseService.create(new Course(" ", null, null, null), category.getId(),
                teacher.getId(), null))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Название курса");
    }

}
