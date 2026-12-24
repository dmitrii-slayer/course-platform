package com.courseplatform.web.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

public record LessonCreateRequest(
        @NotBlank(message = "Название урока обязательно")
        @Size(max = 200, message = "Название урока не должно превышать 200 символов") String title,
        @Size(max = 8000, message = "Содержание не должно превышать 8000 символов") String content,
        @Size(max = 500, message = "Ссылка на видео не должна превышать 500 символов") String videoUrl,
        @Positive(message = "Порядковый номер должен быть положительным") Integer orderIndex,
        List<@Valid MaterialRequest> materials,
        List<@Valid AssignmentRequest> assignments) {
}
