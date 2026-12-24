package com.courseplatform.web.mapper;

import com.courseplatform.entity.CourseReview;
import com.courseplatform.web.dto.response.ReviewResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ReviewMapper {

    private final UserMapper userMapper;

    public ReviewResponse toReview(CourseReview review) {
        return new ReviewResponse(review.getId(), review.getCourse().getId(), userMapper.toBrief(review.getStudent()),
                review.getRating(), review.getComment(), review.getCreatedAt());
    }
}
