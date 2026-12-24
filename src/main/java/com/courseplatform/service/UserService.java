package com.courseplatform.service;

import com.courseplatform.entity.Profile;
import com.courseplatform.entity.User;
import com.courseplatform.entity.UserRole;
import com.courseplatform.exception.BusinessException;
import com.courseplatform.repository.CourseRepository;
import com.courseplatform.repository.CourseReviewRepository;
import com.courseplatform.repository.EnrollmentRepository;
import com.courseplatform.repository.QuizSubmissionRepository;
import com.courseplatform.repository.SubmissionRepository;
import com.courseplatform.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final CourseRepository courseRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final SubmissionRepository submissionRepository;
    private final QuizSubmissionRepository quizSubmissionRepository;
    private final CourseReviewRepository reviewRepository;

    @Transactional
    public User create(String name, String email, UserRole role, Profile profile) {
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw BusinessException.conflict("Пользователь с email %s уже существует".formatted(email));
        }
        User user = new User(name, email, role);
        if (profile != null) {
            user.setProfile(profile);
        }
        return userRepository.saveAndFlush(user);
    }

    @Transactional
    public User update(Long id, String name, Profile profile) {
        User user = requireUser(id);
        user.setName(name);
        if (profile != null) {
            if (user.getProfile() == null) {
                user.setProfile(profile);
            } else {
                applyProfile(user.getProfile(), profile);
            }
        }
        return user;
    }
    @Transactional
    public void delete(Long id) {
        User user = requireUser(id);
        if (courseRepository.existsByTeacherId(id)) {
            throw BusinessException.rule("Нельзя удалить пользователя: он является преподавателем курсов");
        }
        if (enrollmentRepository.existsByStudentId(id) || submissionRepository.existsByStudentId(id)
                || quizSubmissionRepository.existsByStudentId(id) || reviewRepository.existsByStudentId(id)) {
            throw BusinessException.rule("Нельзя удалить пользователя: у него есть учебная история");
        }
        userRepository.delete(user);
        userRepository.flush();
    }

    public User requireUser(Long id) {
        return userRepository.findById(id).orElseThrow(() -> BusinessException.notFound("Пользователь", id));
    }

    User requireStudent(Long id) {
        User user = requireUser(id);
        if (user.getRole() != UserRole.STUDENT) {
            throw BusinessException.rule("Пользователь %d не является студентом".formatted(id));
        }
        return user;
    }

    User requireTeacher(Long id) {
        User user = requireUser(id);
        if (user.getRole() != UserRole.TEACHER) {
            throw BusinessException.rule("Пользователь %d не является преподавателем".formatted(id));
        }
        return user;
    }

    private static void applyProfile(Profile target, Profile source) {
        target.setBio(source.getBio());
        target.setAvatarUrl(source.getAvatarUrl());
        target.setPhone(source.getPhone());
        target.setCity(source.getCity());
    }
}
