package com.courseplatform.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.courseplatform.entity.Category;
import com.courseplatform.entity.Course;
import com.courseplatform.entity.Module;
import com.courseplatform.entity.User;
import com.courseplatform.entity.UserRole;
import com.courseplatform.service.CategoryService;
import com.courseplatform.service.CourseService;
import com.courseplatform.service.CourseWithEnrollment;
import com.courseplatform.service.EnrollmentService;
import com.courseplatform.service.UserService;
import com.courseplatform.support.PostgresTestConfiguration;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@Import(PostgresTestConfiguration.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class ApiSmokeIT {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper json;
    @Autowired
    private UserService userService;
    @Autowired
    private CategoryService categoryService;
    @Autowired
    private CourseService courseService;
    @Autowired
    private EnrollmentService enrollmentService;

    @Test
    void courseProgramIsCreatedAndMappedOutsideTransaction() throws Exception {
        User teacher = userService.create("Иван Петров", "teacher@test.local", UserRole.TEACHER, null);
        User student = userService.create("Анна Смирнова", "student@test.local", UserRole.STUDENT, null);
        Category category = categoryService.create("Программирование", null);

        MvcResult created = mvc.perform(post("/api/courses").contentType(MediaType.APPLICATION_JSON).content("""
                        {"title":"Основы Hibernate","durationHours":40,"categoryId":%d,"teacherId":%d,
                         "tags":["Java","Hibernate"],"modules":[{"title":"Введение","lessons":[
                           {"title":"Что такое ORM","content":"Текст","materials":[
                             {"title":"Спецификация JPA","url":"https://jakarta.ee","type":"LINK"}],
                            "assignments":[{"title":"Эссе","description":"Опишите ORM","maxScore":100}]}]}]}
                        """.formatted(category.getId(), teacher.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Основы Hibernate"))
                .andExpect(jsonPath("$.tags", contains("Hibernate", "Java")))
                .andExpect(jsonPath("$.modules[0].lessons[0].materials[0].type").value("LINK"))
                .andExpect(jsonPath("$.modules[0].lessons[0].assignments[0].title").value("Эссе"))
                .andReturn();
        long courseId = readId(created, "/id");
        long assignmentId = readId(created, "/modules/0/lessons/0/assignments/0/id");

        mvc.perform(get("/api/courses/{id}/structure", courseId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.teacher.name").value("Иван Петров"))
                .andExpect(jsonPath("$.category.name").value("Программирование"))
                .andExpect(jsonPath("$.modules[0].lessons[0].materials[0].title").value("Спецификация JPA"))
                .andExpect(jsonPath("$.modules[0].lessons[0].assignments[0].maxScore").value(100))
                .andExpect(jsonPath("$.modules[0].lessons[0].assignments[0].submissionCount").value(0));
        mvc.perform(get("/api/courses/{id}/modules", courseId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.page.totalElements").value(1));

        mvc.perform(post("/api/courses/{id}/enrollments", courseId).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":%d}".formatted(student.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.student.name").value("Анна Смирнова"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
        mvc.perform(get("/api/users/{id}/courses", student.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].courseTitle").value("Основы Hibernate"));

        MvcResult submitted = mvc.perform(post("/api/assignments/{id}/submissions", assignmentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":%d,\"content\":\"Черновик\"}".formatted(student.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.assignmentTitle").value("Эссе"))
                .andExpect(jsonPath("$.status").value("SUBMITTED"))
                .andReturn();
        long submissionId = readId(submitted, "/id");
        mvc.perform(put("/api/submissions/{id}/grade", submissionId).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"score\":95,\"feedback\":\"Отлично\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.score").value(95))
                .andExpect(jsonPath("$.feedback").value("Отлично"))
                .andExpect(jsonPath("$.status").value("GRADED"));
        mvc.perform(get("/api/courses/{id}/structure", courseId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.modules[0].lessons[0].assignments[0].submissionCount").value(1));

        mvc.perform(post("/api/courses/{id}/reviews", courseId).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":%d,\"rating\":5,\"comment\":\"Отличный курс\"}"
                                .formatted(student.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rating").value(5))
                .andExpect(jsonPath("$.student.name").value("Анна Смирнова"));
        mvc.perform(get("/api/courses/{id}/reviews", courseId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].comment").value("Отличный курс"))
                .andExpect(jsonPath("$.page.totalElements").value(1));
    }

    @Test
    void quizOverHttpHidesCorrectAnswersAndReturnsResult() throws Exception {
        User teacher = userService.create("Иван Петров", "quiz-teacher@test.local", UserRole.TEACHER, null);
        User student = userService.create("Анна Смирнова", "quiz-student@test.local", UserRole.STUDENT, null);
        Category category = categoryService.create("Тесты", null);
        Course draft = new Course("Java ORM", null, null, LocalDate.now());
        draft.addModule(new Module("Модуль 1", null, null));
        CourseWithEnrollment createdCourse = courseService.create(draft, category.getId(), teacher.getId(),
                List.of("Java"));
        long courseId = createdCourse.course().getId();
        long moduleId = createdCourse.course().getModules().getFirst().getId();
        enrollmentService.enroll(courseId, student.getId());

        MvcResult createdQuiz = mvc.perform(post("/api/modules/{id}/quiz", moduleId)
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"title":"Тест по модулю","questions":[
                                  {"text":"Что такое JPA?","type":"SINGLE_CHOICE","options":[
                                    {"text":"Спецификация ORM","isCorrect":true},{"text":"СУБД","isCorrect":false}]}]}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.maxScore").value(1))
                .andExpect(content().string(not(containsString("isCorrect"))))
                .andReturn();
        long quizId = readId(createdQuiz, "/id");
        long questionId = readId(createdQuiz, "/questions/0/id");
        long optionId = readId(createdQuiz, "/questions/0/options/0/id");

        mvc.perform(get("/api/quizzes/{id}", quizId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Тест по модулю"))
                .andExpect(content().string(not(containsString("isCorrect"))));
        mvc.perform(post("/api/quizzes/{id}/submit", quizId).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":%d,\"answers\":{\"%d\":[%d]}}"
                                .formatted(student.getId(), questionId, optionId)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/quiz-results/")))
                .andExpect(jsonPath("$.score").value(1))
                .andExpect(jsonPath("$.maxScore").value(1))
                .andExpect(jsonPath("$.passed").value(true))
                .andExpect(jsonPath("$.quizTitle").value("Тест по модулю"));
        mvc.perform(get("/api/quizzes/{id}/results", quizId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.page.totalElements").value(1));
    }

    @Test
    void invalidRequestsUseUnifiedErrorResponse() throws Exception {
        mvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\" \",\"email\":\"не-email\",\"role\":null}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.path").value("/api/users"))
                .andExpect(jsonPath("$.message").value("Ошибка валидации запроса"))
                .andExpect(jsonPath("$.fieldErrors.name").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.role").exists());
        mvc.perform(get("/api/courses/not-a-number"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Параметр \"id\" имеет неверный формат"))
                .andExpect(jsonPath("$.fieldErrors.id").exists());
        mvc.perform(get("/api/courses/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Курс с идентификатором 999999 не найден"));
        mvc.perform(get("/api/courses"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405));
        mvc.perform(post("/api/categories").contentType(MediaType.TEXT_PLAIN).content("текст"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status").value(415));
    }

    @Test
    void duplicateCategoryAndBusinessRuleViolationReturn409And422() throws Exception {
        Category category = categoryService.create("Языки", null);
        mvc.perform(post("/api/categories").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"языки\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message", containsString("уже существует")));

        User teacher = userService.create("Иван Петров", "duplicate-teacher@test.local", UserRole.TEACHER, null);
        Course draft = new Course("Java ORM", null, null, LocalDate.now());
        draft.addModule(new Module("Модуль 1", null, null));
        courseService.create(draft, category.getId(), teacher.getId(), null);
        mvc.perform(delete("/api/categories/{id}", category.getId()))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.message", containsString("привязаны курсы")));
    }

    private long readId(MvcResult result, String pointer) throws Exception {
        JsonNode value = json.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8)).at(pointer);
        assertThat(value.isMissingNode() || value.isNull()).as("JSON pointer " + pointer).isFalse();
        return value.asLong();
    }
}
