package com.courseplatform.web.mapper;

import com.courseplatform.entity.Submission;
import com.courseplatform.web.dto.response.SubmissionResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SubmissionMapper {

    private final UserMapper userMapper;

    public SubmissionResponse toSubmission(Submission submission) {
        return new SubmissionResponse(submission.getId(), submission.getAssignment().getId(),
                submission.getAssignment().getTitle(), userMapper.toBrief(submission.getStudent()),
                submission.getSubmittedAt(), submission.getContent(), submission.getScore(),
                submission.getFeedback(), submission.getStatus());
    }
}
