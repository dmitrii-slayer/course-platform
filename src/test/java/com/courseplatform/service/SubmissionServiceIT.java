package com.courseplatform.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.courseplatform.entity.Assignment;
import com.courseplatform.entity.Course;
import com.courseplatform.entity.EnrollmentStatus;
import com.courseplatform.entity.Lesson;
import com.courseplatform.entity.Module;
import com.courseplatform.entity.Submission;
import com.courseplatform.entity.SubmissionStatus;
import com.courseplatform.entity.User;
import com.courseplatform.entity.UserRole;
import com.courseplatform.exception.BusinessRuleException;
import com.courseplatform.exception.ConflictException;
import com.courseplatform.exception.NotFoundException;
import com.courseplatform.repository.SubmissionRepository;
import com.courseplatform.support.AbstractIntegrationTest;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;

class SubmissionServiceIT extends AbstractIntegrationTest {

    @Autowired
    private SubmissionRepository submissionRepository;

    private Course course;
    private User student;
    private User teacher;
    private long assignmentId;

    @BeforeEach
    void setUp() {
        teacher = createTeacher();
        course = createCourseWithProgram(teacher.getId()).course();
        student = createStudent();
        enrollmentService.enroll(course.getId(), student.getId());
        assignmentId = course.getModules().getFirst().getLessons().getFirst().getAssignments().getFirst().getId();
    }

    @Test
    void submitStoresSolutionAndReturnsItByAllQueries() {
        Submission createdSubmission = submissionService.submit(assignmentId, student.getId(), "Моё решение");

        assertThat(createdSubmission.getStatus()).isEqualTo(SubmissionStatus.SUBMITTED);
        assertThat(createdSubmission.getScore()).isNull();
        assertThat(createdSubmission.getFeedback()).isNull();
        assertThat(createdSubmission.getAssignment().getTitle()).isEqualTo("ДЗ 1");
        assertThat(createdSubmission.getStudent().getName()).isEqualTo("Анна Смирнова");
        assertThat(createdSubmission.getSubmittedAt()).isNotNull();
        assertThat(submissionService.findById(createdSubmission.getId()).getContent()).isEqualTo("Моё решение");
        assertThat(submissionService.findByAssignment(assignmentId, Pageable.unpaged()).getContent()).extracting(Submission::getId)
                .containsExactly(createdSubmission.getId());
        assertThat(submissionService.findByStudent(student.getId(), Pageable.unpaged()).getContent()).hasSize(1);
    }

    @Test
    void repeatedSubmissionIsConflict() {
        submissionService.submit(assignmentId, student.getId(), "Первое");

        assertThatThrownBy(() -> submissionService.submit(assignmentId, student.getId(), "Второе"))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("уже отправил");
        assertThat(submissionRepository.count()).isEqualTo(1);
    }

    @Test
    void gradeSetsScoreFeedbackAndStatus() {
        Long id = submissionService.submit(assignmentId, student.getId(), "Работа").getId();

        Submission gradedSubmission = submissionService.grade(id, 95, "Отлично");

        assertThat(gradedSubmission.getScore()).isEqualTo(95);
        assertThat(gradedSubmission.getFeedback()).isEqualTo("Отлично");
        assertThat(gradedSubmission.getStatus()).isEqualTo(SubmissionStatus.GRADED);
        assertThat(submissionService.findById(id).getScore()).isEqualTo(95);
    }

    @Test
    void gradeMustBeInsideAssignmentRange() {
        Long id = submissionService.submit(assignmentId, student.getId(), "Работа").getId();

        assertThatThrownBy(() -> submissionService.grade(id, 101, null))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("превышает максимальный балл");
        assertThatThrownBy(() -> submissionService.grade(id, -1, null))
                .isInstanceOf(BusinessRuleException.class);
        assertThat(submissionService.findById(id).getStatus()).isEqualTo(SubmissionStatus.SUBMITTED);
    }

    @Test
    void onlyEnrolledStudentsMaySubmit() {
        User outsiderStudent = createUser("Олег", "oleg@test.local", UserRole.STUDENT);

        assertThatThrownBy(() -> submissionService.submit(assignmentId, outsiderStudent.getId(), "Ответ"))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("активной записью");
        assertThatThrownBy(() -> submissionService.submit(assignmentId, teacher.getId(), "Ответ"))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("не является студентом");
        enrollmentService.changeStatus(course.getId(), student.getId(), EnrollmentStatus.COMPLETED);
        assertThatThrownBy(() -> submissionService.submit(assignmentId, student.getId(), "Ответ"))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("активной записью");
    }

    @Test
    void expiredDeadlineRejectsSubmittingAndEditing() {
        Course expiredDraft = new Course("Истёкший курс", null, null, null);
        Module module = new Module("М", null, 1);
        Lesson lesson = new Lesson("У", null);
        lesson.addAssignment(new Assignment("Просрочено", null, LocalDate.now().minusDays(1), 100));
        module.addLesson(lesson);
        expiredDraft.addModule(module);
        Course expiredCourse = courseService.create(expiredDraft, course.getCategory().getId(), teacher.getId(), null)
                .course();
        long expiredAssignment = expiredCourse.getModules().getFirst().getLessons().getFirst()
                .getAssignments().getFirst().getId();
        enrollmentService.enroll(expiredCourse.getId(), student.getId());

        assertThatThrownBy(() -> submissionService.submit(expiredAssignment, student.getId(), "Поздно"))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Дедлайн задания истёк");

        CourseWithEnrollment futureCourse = createCourseWithProgram(teacher.getId());
        long futureAssignment = futureCourse.course().getModules().getFirst().getLessons().getFirst()
                .getAssignments().getFirst().getId();
        enrollmentService.enroll(futureCourse.course().getId(), student.getId());
        Long submissionId = submissionService.submit(futureAssignment, student.getId(), "Вовремя").getId();
        contentService.updateAssignment(futureAssignment,
                new Assignment("ДЗ 1", "Описание", LocalDate.now().minusDays(1), 100));
        assertThatThrownBy(() -> submissionService.updateContent(submissionId, student.getId(), "Правка после дедлайна"))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Дедлайн задания истёк");
    }

    @Test
    void gradedSubmissionCannotBeEditedOrDeletedButUncheckedCan() {
        User otherStudent = createUser("Олег", "oleg@test.local", UserRole.STUDENT);
        enrollmentService.enroll(course.getId(), otherStudent.getId());
        Long id = submissionService.submit(assignmentId, student.getId(), "Черновик").getId();

        Submission editedSubmission = submissionService.updateContent(id, student.getId(), "Исправлено");
        assertThat(editedSubmission.getContent()).isEqualTo("Исправлено");
        assertThatThrownBy(() -> submissionService.updateContent(id, otherStudent.getId(), "Чужое"))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("только его автор");

        submissionService.grade(id, 80, "Хорошо");
        assertThatThrownBy(() -> submissionService.updateContent(id, student.getId(), "После проверки"))
                .hasMessageContaining("Проверенное решение редактировать нельзя");
        assertThatThrownBy(() -> submissionService.delete(id))
                .hasMessageContaining("Нельзя удалить проверенное решение");

        Long uncheckedSubmissionId = submissionService.submit(assignmentId, otherStudent.getId(), "Без оценки").getId();
        submissionService.delete(uncheckedSubmissionId);
        assertThat(submissionRepository.findById(uncheckedSubmissionId)).isEmpty();
    }

    @Test
    void unknownSubmissionGivesNotFound() {
        assertThatThrownBy(() -> submissionService.findById(999_999L))
                .isInstanceOf(NotFoundException.class);
    }
}
