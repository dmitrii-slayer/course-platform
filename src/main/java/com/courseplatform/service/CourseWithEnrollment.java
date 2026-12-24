package com.courseplatform.service;

import com.courseplatform.entity.Course;

public record CourseWithEnrollment(Course course, long enrollmentCount) {
}
