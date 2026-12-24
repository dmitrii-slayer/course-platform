package com.courseplatform.web.mapper;

import com.courseplatform.entity.Lesson;
import com.courseplatform.entity.Module;
import com.courseplatform.web.dto.request.ModuleCreateRequest;
import com.courseplatform.web.dto.response.LessonResponse;
import com.courseplatform.web.dto.response.ModuleResponse;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ModuleMapper {

    private final LessonMapper lessonMapper;
    private final QuizMapper quizMapper;

    public Module toModule(ModuleCreateRequest request) {
        Module module = new Module(request.title(), request.description(), request.orderIndex());
        if (request.lessons() != null) {
            request.lessons().forEach(lesson -> module.addLesson(lessonMapper.toLesson(lesson)));
        }
        return module;
    }

    public ModuleResponse toModule(Module module) {
        List<LessonResponse> lessons = module.getLessons().stream()
                .sorted(Comparator.comparing(Lesson::getOrderIndex))
                .map(lessonMapper::toLesson)
                .toList();
        return new ModuleResponse(module.getId(), module.getTitle(), module.getDescription(), module.getOrderIndex(),
                lessons, quizMapper.toQuiz(module.getQuiz()));
    }
}
