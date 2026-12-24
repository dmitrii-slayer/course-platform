INSERT INTO users (name, email, role, created_at, version)
VALUES
    ('Иван Петров', 'teacher@platform.local', 'TEACHER', CURRENT_TIMESTAMP, 0),
    ('Анна Смирнова', 'student@platform.local', 'STUDENT', CURRENT_TIMESTAMP, 0),
    ('Олег Кузнецов', 'oleg@platform.local', 'STUDENT', CURRENT_TIMESTAMP, 0),
    ('Администратор платформы', 'admin@platform.local', 'ADMIN', CURRENT_TIMESTAMP, 0);

INSERT INTO profiles (user_id, bio, city, version)
VALUES
    ((SELECT id FROM users WHERE email = 'teacher@platform.local'),
     'Преподаватель ORM и Hibernate', 'Москва', 0),
    ((SELECT id FROM users WHERE email = 'student@platform.local'),
     'Студентка курса по ORM', 'Санкт-Петербург', 0);

INSERT INTO categories (name, version)
VALUES
    ('Программирование', 0),
    ('Базы данных', 0);

INSERT INTO tags (name, version)
VALUES
    ('Java', 0),
    ('Hibernate', 0),
    ('Beginner', 0);

INSERT INTO courses (title, description, duration_hours, start_date, category_id, teacher_id, version)
VALUES ('Основы Hibernate',
        'Практический курс по JPA/Hibernate: связи, каскады, ленивая загрузка.',
        40, CURRENT_DATE - 14,
        (SELECT id FROM categories WHERE name = 'Программирование'),
        (SELECT id FROM users WHERE email = 'teacher@platform.local'),
        0);

INSERT INTO course_tag (course_id, tag_id)
SELECT c.id, t.id
FROM courses c, tags t
WHERE c.title = 'Основы Hibernate'
  AND t.name IN ('Java', 'Hibernate', 'Beginner');

INSERT INTO modules (title, order_index, course_id, version)
VALUES
    ('Введение в ORM', 1, (SELECT id FROM courses WHERE title = 'Основы Hibernate'), 0),
    ('Связи и ленивая загрузка', 2, (SELECT id FROM courses WHERE title = 'Основы Hibernate'), 0);

INSERT INTO lessons (title, content, order_index, module_id, version)
VALUES
    ('Что такое ORM',
     'Разбираем идею объектно-реляционного отображения и роль Hibernate.',
     1, (SELECT id FROM modules WHERE title = 'Введение в ORM'), 0),
    ('Первые сущности',
     'Аннотации @Entity, @Id, @Column и генерация схемы.',
     2, (SELECT id FROM modules WHERE title = 'Введение в ORM'), 0),
    ('Многие-ко-многим и ленивость',
     'Почему коллекции грузятся лениво и как получить LazyInitializationException.',
     1, (SELECT id FROM modules WHERE title = 'Связи и ленивая загрузка'), 0);

INSERT INTO lesson_materials (title, url, type, lesson_id, version)
VALUES ('Спецификация JPA', 'https://jakarta.ee/specifications/persistence/', 'LINK',
        (SELECT id FROM lessons WHERE title = 'Что такое ORM'), 0);

INSERT INTO assignments (title, description, due_date, max_score, lesson_id, version)
VALUES ('Спроектировать ER-модель',
        'Опишите связи между студентами, курсами и заданиями.',
        CURRENT_DATE + 14, 100,
        (SELECT id FROM lessons WHERE title = 'Первые сущности'), 0);

INSERT INTO quizzes (title, pass_percent, module_id, version)
VALUES ('Тест по модулю 1', 60,
        (SELECT id FROM modules WHERE title = 'Введение в ORM'), 0);

INSERT INTO questions (text, type, quiz_id, version)
VALUES
    ('Что описывает аннотация @Entity?', 'SINGLE_CHOICE',
     (SELECT id FROM quizzes WHERE title = 'Тест по модулю 1'), 0),
    ('Какие типы связей поддерживает JPA?', 'MULTIPLE_CHOICE',
     (SELECT id FROM quizzes WHERE title = 'Тест по модулю 1'), 0);

INSERT INTO answer_options (text, is_correct, question_id, version)
VALUES
    ('Таблицу в базе данных', TRUE,
     (SELECT id FROM questions WHERE text = 'Что описывает аннотация @Entity?'), 0),
    ('Транзакцию', FALSE,
     (SELECT id FROM questions WHERE text = 'Что описывает аннотация @Entity?'), 0),
    ('Конфигурацию пула соединений', FALSE,
     (SELECT id FROM questions WHERE text = 'Что описывает аннотация @Entity?'), 0),
    ('Один-к-одному', TRUE,
     (SELECT id FROM questions WHERE text = 'Какие типы связей поддерживает JPA?'), 0),
    ('Один-ко-многим', TRUE,
     (SELECT id FROM questions WHERE text = 'Какие типы связей поддерживает JPA?'), 0),
    ('Многие-ко-многим', TRUE,
     (SELECT id FROM questions WHERE text = 'Какие типы связей поддерживает JPA?'), 0),
    ('Двоичное дерево', FALSE,
     (SELECT id FROM questions WHERE text = 'Какие типы связей поддерживает JPA?'), 0);

INSERT INTO enrollments (student_id, course_id, enroll_date, status, version)
VALUES ((SELECT id FROM users WHERE email = 'student@platform.local'),
        (SELECT id FROM courses WHERE title = 'Основы Hibernate'),
        CURRENT_TIMESTAMP, 'ACTIVE', 0);

INSERT INTO submissions (assignment_id, student_id, submitted_at, content, score, feedback, status, version)
VALUES ((SELECT id FROM assignments WHERE title = 'Спроектировать ER-модель'),
        (SELECT id FROM users WHERE email = 'student@platform.local'),
        CURRENT_TIMESTAMP,
        'Студент - Курс (1:N), Курс - Задание (1:N), Студент - Задание (N:M через Submission).',
        92, 'Хорошая модель, добавьте ограничения уникальности.', 'GRADED', 0);

INSERT INTO course_reviews (course_id, student_id, rating, comment, created_at, version)
VALUES ((SELECT id FROM courses WHERE title = 'Основы Hibernate'),
        (SELECT id FROM users WHERE email = 'student@platform.local'),
        5, 'Отличный курс', CURRENT_TIMESTAMP, 0);

INSERT INTO quiz_submissions (quiz_id, student_id, score, max_score, passed, taken_at, version)
VALUES ((SELECT id FROM quizzes WHERE title = 'Тест по модулю 1'),
        (SELECT id FROM users WHERE email = 'student@platform.local'),
        2, 2, TRUE, CURRENT_TIMESTAMP, 0);
