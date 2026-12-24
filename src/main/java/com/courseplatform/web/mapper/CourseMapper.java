package com.courseplatform.web.mapper;

import com.courseplatform.entity.Course;
import com.courseplatform.entity.Module;
import com.courseplatform.entity.Tag;
import com.courseplatform.service.CourseWithEnrollment;
import com.courseplatform.web.dto.response.CourseDetailsResponse;
import com.courseplatform.web.dto.response.CourseResponse;
import com.courseplatform.web.dto.response.ModuleResponse;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CourseMapper {

    private final CategoryMapper categoryMapper;
    private final UserMapper userMapper;
    private final ModuleMapper moduleMapper;

    public CourseResponse toCourse(CourseWithEnrollment courseWithEnrollment) {
        Course course = courseWithEnrollment.course();
        return new CourseResponse(course.getId(), course.getTitle(), course.getDescription(),
                course.getDurationHours(), course.getStartDate(), categoryMapper.toCategory(course.getCategory()),
                userMapper.toBrief(course.getTeacher()), tagNames(course), courseWithEnrollment.enrollmentCount());
    }

    public CourseDetailsResponse toCourseDetails(CourseWithEnrollment courseWithEnrollment) {
        Course course = courseWithEnrollment.course();
        List<ModuleResponse> modules = course.getModules().stream()
                .sorted(Comparator.comparing(Module::getOrderIndex))
                .map(moduleMapper::toModule)
                .toList();
        return new CourseDetailsResponse(course.getId(), course.getTitle(), course.getDescription(),
                course.getDurationHours(), course.getStartDate(), categoryMapper.toCategory(course.getCategory()),
                userMapper.toBrief(course.getTeacher()), tagNames(course), courseWithEnrollment.enrollmentCount(),
                modules);
    }

    private List<String> tagNames(Course course) {
        return course.getTags().stream().map(Tag::getName).sorted().toList();
    }
}
