package com.courseplatform.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.courseplatform.entity.Profile;
import com.courseplatform.entity.User;
import com.courseplatform.entity.UserRole;
import com.courseplatform.exception.BusinessRuleException;
import com.courseplatform.exception.ConflictException;
import com.courseplatform.exception.NotFoundException;
import com.courseplatform.repository.UserRepository;
import com.courseplatform.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

class UserServiceIT extends AbstractIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Test
    void createSavesProfileByCascadeAndReadsItBack() {
        User createdUser = userService.create("Иван Петров", "teacher@test.local", UserRole.TEACHER,
                new Profile("Преподаватель", "https://example.com/a.png", "+7 900 000-00-00", "Москва"));
        flushAndClear();

        User loadedUser = userRepository.findById(createdUser.getId()).orElseThrow();
        assertThat(loadedUser.getName()).isEqualTo("Иван Петров");
        assertThat(loadedUser.getRole()).isEqualTo(UserRole.TEACHER);
        assertThat(loadedUser.getProfile().getCity()).isEqualTo("Москва");
        assertThat(loadedUser.getProfile().getUser().getId()).isEqualTo(createdUser.getId());
        assertThat(userService.requireUser(createdUser.getId()).getProfile().getBio()).isEqualTo("Преподаватель");
    }

    @Test
    void emailIsUniqueIgnoringCase() {
        User student = createStudent();

        assertThatThrownBy(() -> createUser("Дубль", student.getEmail().toUpperCase(), UserRole.STUDENT))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("уже существует");
    }

    @Test
    void emailHasDatabaseUniqueIndexIndependentOfServiceChecks() {
        User student = createStudent();
        User duplicateUser = new User("Дубль", student.getEmail().toUpperCase(), UserRole.STUDENT);

        assertThatThrownBy(() -> userRepository.saveAndFlush(duplicateUser))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void updateChangesNameAndCreatesOrUpdatesProfile() {
        User user = createStudent();

        User userWithProfile = userService.update(user.getId(), "Анна Иванова",
                new Profile("Люблю ORM", null, null, "Казань"));
        assertThat(userWithProfile.getName()).isEqualTo("Анна Иванова");
        assertThat(userWithProfile.getProfile().getCity()).isEqualTo("Казань");

        User updatedUser = userService.update(user.getId(), "Анна Смирнова",
                new Profile("Люблю JPA", null, null, "Пермь"));
        assertThat(updatedUser.getName()).isEqualTo("Анна Смирнова");
        assertThat(updatedUser.getProfile().getBio()).isEqualTo("Люблю JPA");
        User userWithoutProfileChanges = userService.update(user.getId(), "Анна Смирнова", null);
        assertThat(userWithoutProfileChanges.getProfile().getCity()).isEqualTo("Пермь");
    }

    @Test
    void deleteRemovesUserWithProfileByCascade() {
        User user = userService.create("Олег", "oleg@test.local", UserRole.STUDENT,
                new Profile("bio", null, null, null));

        userService.delete(user.getId());
        flushAndClear();

        assertThat(userRepository.findById(user.getId())).isEmpty();
        assertThat(countProfiles()).isZero();
    }

    @Test
    void deleteIsRejectedWhenUserTeachesOrHasLearningHistory() {
        User teacher = createTeacher();
        createCourseWithProgram(teacher.getId());

        assertThatThrownBy(() -> userService.delete(teacher.getId()))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("преподавателем курсов");

        CourseWithEnrollment course = createCourseWithProgram(teacher.getId());
        User student = createStudent();
        enrollmentService.enroll(course.course().getId(), student.getId());
        assertThatThrownBy(() -> userService.delete(student.getId()))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("учебная история");
        assertThat(userRepository.existsById(teacher.getId())).isTrue();
        assertThat(userRepository.existsById(student.getId())).isTrue();
    }

    @Test
    void roleMismatchAndUnknownUserGiveProperErrors() {
        User student = createStudent();

        assertThatThrownBy(() -> userService.requireTeacher(student.getId()))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("не является преподавателем");
        assertThatThrownBy(() -> userService.requireStudent(999_999L))
                .isInstanceOf(NotFoundException.class);
        assertThat(userService.requireStudent(student.getId()).getEmail()).isEqualTo(student.getEmail());
    }

    private long countProfiles() {
        return entityManager.createQuery("select count(p) from Profile p", Long.class).getSingleResult();
    }

}
