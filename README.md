# Учебная платформа

Итоговый проект по ORM. Преподаватель добавляет уроки и задания, студенты записываются на курсы, сдают решения и проходят тесты. Стек — Java 17, Spring Boot и PostgreSQL.

## Запуск

```sh
export DB_PASSWORD=learning-local
docker compose up --build
```

Каталог откроется на [localhost:8080](http://localhost:8080). При первом запуске появится курс «Hibernate на практике» с уроком, заданием и тестом. В демо-базе ID курса и задания — 1, студента — 2.

Сдача решения и просмотр оценки:

```sh
curl -H 'Content-Type: application/json' -d '{"studentId":2,"solution":"Моё решение"}' \
  http://localhost:8080/api/assignments/1/submissions
curl http://localhost:8080/api/users/2/submissions
```

## API

Все пути начинаются с `/api`.

| Ресурс | Методы | Данные |
|---|---|---|
| `/users` | POST | name, email, role (STUDENT, TEACHER, ADMIN) |
| `/categories` | POST | title |
| `/courses` | GET, POST | При создании title, description, teacherId, categoryId |
| `/courses/{id}` | GET, PUT, DELETE | Вложенная программа курса, изменение или удаление |
| `/courses/{id}/modules` | POST | title, position |
| `/modules/{id}/lessons` | POST | title, position, content |
| `/lessons/{id}` | GET | Текст урока, ссылки на материалы и условия заданий |
| `/lessons/{id}/materials` | POST | title, url |
| `/courses/{id}/enroll?studentId=…` | POST, DELETE | Запись и отписка студента. Работы и оценки сохраняются |
| `/courses/{id}/students`, `/users/{id}/courses` | GET | Состав курса, курсы студента |
| `/lessons/{id}/assignments` | POST | title, instructions, maxScore, dueAt (ISO 8601 или null) |
| `/assignments/{id}/submissions` | POST, GET | При отправке studentId, solution |
| `/submissions/{id}/grade` | PUT | teacherId, score, feedback |
| `/users/{id}/submissions` | GET | Работы студента с оценками |
| `/courses/{id}/quizzes` | POST | title, questions: массив объектов с prompt и options, каждый вариант содержит caption и correct |
| `/quizzes/{id}/questions` | GET | Вопросы с вариантами ответа |
| `/quizzes/{id}/attempts` | POST | studentId, choices: по одному ID варианта на вопрос |
| `/users/{id}/attempts`, `/courses/{id}/attempts` | GET | Сохранённые результаты по студенту и по курсу |

## Как устроено

| Часть | Что хранит и делает |
|---|---|
| Пользователи | `Account` задаёт роль, `Profile` хранит дополнительные сведения. Почта уникальна. |
| Каталог | `Course` связывает преподавателя, категорию и теги. Программа состоит из модулей, уроков и материалов. |
| Запись | В `Enrollment` одна строка на пару студент–курс. После отписки студент может записаться опять. |
| Задания | У `Assignment` есть срок и максимум баллов. Студент отправляет одно решение, преподаватель курса выставляет оценку. |
| Тесты | В каждом вопросе один верный вариант. `QuizAttempt` хранит балл каждой попытки. |

`PlatformController` принимает HTTP-запросы, `PlatformService` выполняет операции в транзакции, `Reports` выбирает списки работ и результатов. У каждой из 16 сущностей есть репозиторий Spring Data. [Схема связей](docs/model.md).

[Схема связей всех 16 сущностей](docs/model.md)

## Тесты

Нужны Java 17+ и Maven. Зависимости Maven скачает при сборке.

```sh
mvn verify
```

Профиль `dev` работает с PostgreSQL и читает `DB_URL`, `DB_USER` и `DB_PASSWORD`. По умолчанию используется база `learning` на localhost:5432 и пользователь `learning`. Compose добавляет профиль `demo` с примером курса.

Тесты включают профиль `test` и создают временную схему в H2. Для проверки на PostgreSQL передайте `TEST_DB_URL`, `TEST_DB_USER` и `TEST_DB_PASSWORD` от отдельной тестовой базы. Её таблицы пересоздаются.

Проверяются CRUD и каскады, ленивая загрузка, запись и отписка, повторная сдача, оценивание и результаты тестов. Вывод обоих прогонов доступен в [GitHub Actions](https://github.com/Postlog/MIFIDEV-course-platform/actions/workflows/verify.yml).

Оба прогона проверяют CRUD, каскады и ленивую загрузку, отписку с сохранением оценок, защиту от повторной сдачи и подсчёт результатов теста. Вывод Maven сохраняется в [GitHub Actions](https://github.com/Postlog/MIFIDEV-course-platform/actions/workflows/verify.yml).
