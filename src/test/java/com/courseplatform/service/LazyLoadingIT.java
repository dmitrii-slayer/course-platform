package com.courseplatform.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.courseplatform.entity.Course;
import com.courseplatform.entity.User;
import com.courseplatform.repository.CourseRepository;
import com.courseplatform.support.AbstractIntegrationTest;
import org.hibernate.LazyInitializationException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Transactional(propagation = Propagation.NOT_SUPPORTED)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class LazyLoadingIT extends AbstractIntegrationTest {

    @Autowired
    private TransactionTemplate transactionTemplate;
    @Autowired
    private CourseRepository courseRepository;

    @Test
    void detachedCourseThrowsLazyInitializationExceptionOnUnloadedCollection() {
        long courseId = createCourseWithProgram(createTeacher().getId()).course().getId();

        Course detachedCourse = courseRepository.findById(courseId).orElseThrow();
        assertThatThrownBy(() -> detachedCourse.getModules().size())
                .isInstanceOf(LazyInitializationException.class)
                .hasMessageContaining("modules");

        Integer moduleCount = transactionTemplate.execute(status -> {
            Course managedCourse = courseRepository.findById(courseId).orElseThrow();
            return managedCourse.getModules().size();
        });
        assertThat(moduleCount).isEqualTo(1);
    }

    @Test
    void lazyRelatedObjectsCanBeLoadedInsideTransactionBeforeClosingIt() {
        User teacher = createTeacher();
        long courseId = createCourseWithProgram(teacher.getId()).course().getId();

        String teacherEmail = transactionTemplate.execute(status -> {
            Course managedCourse = courseRepository.findById(courseId).orElseThrow();
            return managedCourse.getModules().getFirst().getLessons().getFirst().getAssignments().getFirst()
                    .getLesson().getModule().getCourse().getTeacher().getEmail();
        });
        assertThat(teacherEmail).isEqualTo(teacher.getEmail());
    }

    @Test
    void serviceInitializesStructureInsideItsTransactionSoAdapterCanMapAfterwards() {
        long courseId = createCourseWithProgram(createTeacher().getId()).course().getId();
        long moduleId = courseService.findStructure(courseId).course().getModules().getFirst().getId();
        createQuiz(moduleId);

        CourseWithEnrollment structure = courseService.findStructure(courseId);
        Course course = structure.course();
        assertThat(course.getModules()).hasSize(1);
        var loadedModule = course.getModules().getFirst();
        assertThat(loadedModule.getLessons()).hasSize(1);
        assertThat(loadedModule.getLessons().getFirst().getAssignments()).hasSize(1);
        assertThat(loadedModule.getQuiz().getQuestions()).hasSize(2);
        assertThat(loadedModule.getQuiz().getQuestions().getFirst().getOptions()).hasSize(2);
        assertThat(structure.enrollmentCount()).isZero();
    }

}
