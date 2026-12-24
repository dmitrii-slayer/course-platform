package com.courseplatform.web.mapper;

import com.courseplatform.entity.Enrollment;
import com.courseplatform.web.dto.response.EnrollmentResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class EnrollmentMapper {

    private final UserMapper userMapper;

    public EnrollmentResponse toEnrollment(Enrollment enrollment) {
        return new EnrollmentResponse(enrollment.getId(), enrollment.getCourse().getId(),
                enrollment.getCourse().getTitle(), userMapper.toBrief(enrollment.getStudent()),
                enrollment.getEnrollDate(), enrollment.getStatus());
    }
}
