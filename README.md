# Учебная платформа онлайн-курсов

REST API для онлайн-курсов: пользователи, курсы с модулями и уроками, задания и решения,
тесты, записи студентов и отзывы. Java 21, Spring Boot 3.5, Hibernate, PostgreSQL.

## Стек

- Java 21, Maven
- Spring Boot 3.5: Web, Data JPA, Validation, Actuator
- Hibernate 6.6, PostgreSQL 16
- springdoc-openapi (Swagger UI), Lombok
- JUnit 5, MockMvc, AssertJ, Testcontainers, JaCoCo

## Запуск

### Docker Compose

```bash
cp .env.example .env
docker compose up --build
```

Приложение и PostgreSQL поднимаются вместе, по умолчанию с профилем `demo` и демо-данными.
Параметры запуска задаются в `.env`.

- Приложение: http://localhost:8080
- Swagger UI: http://localhost:8080/swagger-ui/index.html
- Healthcheck: http://localhost:8080/actuator/health

При повторном запуске на существующей базе скрипт демо-данных упадёт на уникальности.
Пересоздать базу:

```bash
docker compose down -v && docker compose up --build
```

### Локально

Нужны JDK 21, Maven 3.9+ и PostgreSQL 16/17. Базу можно поднять через Docker:

```bash
docker compose up -d postgres
mvn spring-boot:run -Dspring-boot.run.profiles=demo
```

По умолчанию приложение подключается к `jdbc:postgresql://localhost:5432/course_platform`
под `course_user` / `course_pass`. Подключение и другие параметры задаются переменными
окружения: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `SERVER_PORT`, `JPA_DDL_AUTO`, `JPA_SHOW_SQL`,
`APP_LOG_LEVEL`. Без профиля `demo` база остаётся пустой, схему создаёт Hibernate.

### Демо-данные

[`src/main/resources/db/demo-data.sql`](src/main/resources/db/demo-data.sql) создаёт:

- преподавателя `teacher@platform.local`, студентов `student@platform.local` и `oleg@platform.local`,
  администратора `admin@platform.local`;
- курс "Основы Hibernate" с категорией, тегами, двумя модулями, уроками, материалом и заданием;
- тест из двух вопросов, запись студента на курс, проверенное решение, отзыв и результат теста.

Авторизации нет, пароли не нужны. В чистой демо-базе преподаватель имеет `id=1`, студент - `id=2`,
курс - `id=1`.

## API

Базовый путь - `/api`, запросы и ответы в JSON. В ответах `201` заголовок `Location` ссылается
на созданный ресурс. Пользователь не аутентифицируется: его `id` передаётся в теле запроса
(`studentId`, `teacherId`). Все эндпойнты и примеры запросов можно посмотреть и выполнить в
Swagger UI.

Списки возвращаются страницами: параметры `page` (с 0), `size` (по умолчанию 20) и
`sort=поле,asc|desc`, в ответе `content` и объект `page` (`size`, `number`, `totalElements`,
`totalPages`). Общих списков `/api/courses`, `/api/users`, `/api/categories` нет.

| Ресурс | Эндпойнты |
|---|---|
| Пользователи | `POST /api/users`; `GET, PUT, DELETE /api/users/{id}`; `GET /api/users/{id}/courses`, `/assignments`, `/quiz-results`, `/reviews` |
| Категории | `POST /api/categories`; `GET, PUT, DELETE /api/categories/{id}` |
| Курсы | `POST /api/courses`; `GET /api/courses/{id}`; `GET /api/courses/{id}/structure`; `PUT, DELETE /api/courses/{id}` |
| Записи на курс | `POST, GET /api/courses/{courseId}/enrollments`; `PUT, DELETE /api/courses/{courseId}/enrollments/{studentId}` |
| Модули | `POST, GET /api/courses/{courseId}/modules`; `GET, PUT, DELETE /api/modules/{id}` |
| Уроки | `POST /api/modules/{moduleId}/lessons`; `PUT, DELETE /api/lessons/{id}` |
| Материалы | `POST /api/lessons/{lessonId}/materials`; `PUT, DELETE /api/materials/{id}` |
| Задания | `POST /api/lessons/{lessonId}/assignments`; `GET, PUT, DELETE /api/assignments/{id}` |
| Решения | `POST, GET /api/assignments/{assignmentId}/submissions`; `GET, PUT, DELETE /api/submissions/{id}`; `PUT /api/submissions/{id}/grade` |
| Отзывы | `POST, GET /api/courses/{courseId}/reviews`; `GET /api/courses/{courseId}/rating`; `GET, PUT, DELETE /api/reviews/{id}` |
| Тесты | `POST, GET /api/modules/{moduleId}/quiz`; `GET, PUT, DELETE /api/quizzes/{id}` |
| Результаты тестов | `POST /api/quizzes/{quizId}/submit`; `GET /api/quizzes/{quizId}/results`; `GET /api/quiz-results/{resultId}` |

Примеры запросов:

```bash
curl http://localhost:8080/api/courses/1/structure

curl -X POST http://localhost:8080/api/users \
  -H 'Content-Type: application/json' \
  -d '{"name":"Анна Смирнова","email":"anna@example.com","role":"STUDENT"}'

curl -X POST http://localhost:8080/api/courses \
  -H 'Content-Type: application/json' \
  -d '{"title":"Java ORM","categoryId":1,"teacherId":1,"tags":["Java"],"modules":[{"title":"Введение","lessons":[{"title":"Что такое ORM","assignments":[{"title":"ДЗ","maxScore":100}]}]}]}'
```

Запись на курс: `POST /api/courses/{courseId}/enrollments` с `{"studentId": 2}`. Сдача решения:
`POST /api/assignments/{assignmentId}/submissions` с `{"studentId": 2, "content": "..."}`.
Оценка: `PUT /api/submissions/{id}/grade` с `{"score": 95, "feedback": "Отлично"}`.
Прохождение теста: `POST /api/quizzes/{quizId}/submit` с
`{"studentId": 2, "answers": {"<questionId>": [<optionId>]}}`.

Ошибки возвращаются в JSON с полями `timestamp`, `status`, `error`, `message`, `path`,
`fieldErrors`. Ошибка валидации запроса - `400`, отсутствие ресурса - `404`, неверный метод -
`405`, дубликат или конфликт в БД - `409`, нарушение бизнес-правила - `422`.

## Архитектура

```
src/main/java/com/courseplatform/
|-- entity/       JPA-сущности, BaseEntity (id, @Version)
|-- repository/   Spring Data JPA репозитории
|-- service/      бизнес-логика и транзакции
|-- web/          контроллеры, DTO, мапперы, GlobalExceptionHandler
|   |-- dto/      request и response
|   |-- mapper/   маппинг DTO и сущностей
|-- exception/    доменные исключения
```

Контроллеры валидируют DTO, вызывают сервисы и маппят результат в DTO. Сервисы работают с
сущностями и репозиториями и владеют транзакциями. Доменные исключения обрабатываются в
`GlobalExceptionHandler` и преобразуются в HTTP-ответы.

### Модель данных

16 сущностей и 5 enum. Основные связи: пользователь - профиль (1-1), курс - модули - уроки
(1-M), студент - курсы через `Enrollment` (M-M), курсы - теги (M-M).

| Сущности | Назначение |
|---|---|
| `User`, `Profile` | пользователь с ролью `STUDENT`, `TEACHER` или `ADMIN` и необязательный профиль |
| `Course`, `Category`, `Tag` | курс, категория и теги курса |
| `Module`, `Lesson`, `LessonMaterial` | модуль курса, урок и материал |
| `Assignment`, `Submission` | задание и решение студента |
| `Quiz`, `Question`, `AnswerOption`, `QuizSubmission` | тест, вопросы, варианты ответов и результат |
| `Enrollment`, `CourseReview` | запись студента на курс и отзыв |

### Основные правила

- Email, названия категорий и теги уникальны без учёта регистра. Нельзя удалить пользователя
  с курсами или учебной историей, курс с записями, решениями, результатами тестов или отзывами,
  а также модуль, урок, задание, тест или категорию, на которые есть ссылки.
- Записать на курс можно только студента и только один раз. Запись имеет статус `ACTIVE` или
  `COMPLETED`; сдавать решения, проходить тесты и оставлять отзывы можно только при `ACTIVE`.
- Решение одно на задание от студента. Сдавать и редактировать его можно до дедлайна;
  оценённое решение изменить или удалить нельзя. Оценка - от 0 до `maxScore` задания
  (по умолчанию 100).
- Тест один на модуль. Тип вопроса `SINGLE_CHOICE` требует один правильный вариант,
  `MULTIPLE_CHOICE` - один или несколько. Вопрос засчитывается только при полном наборе
  правильных вариантов. Вопросы можно менять, пока по тесту нет результатов.
- Отзыв один на курс от студента, оценка от 1 до 5. Средний рейтинг доступен по
  `GET /api/courses/{id}/rating`.

## Тестирование

Нужен Docker: интеграционные тесты используют PostgreSQL 16 в Testcontainers.

Без проверки покрытия:

```bash
mvn test
```

С проверкой покрытия:

```bash
mvn verify
```

Тесты покрывают сущности и связи, CRUD и бизнес-правила сервисов, HTTP API без тестовой
транзакции, ленивую загрузку, создание схемы и направление зависимостей между слоями.
Отчёт JaCoCo - `target/site/jacoco/index.html`. CI собирает проект, запускает тесты, Docker-образ
и стек compose.
