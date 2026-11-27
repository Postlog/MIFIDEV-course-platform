# Учебная платформа

Итоговый проект по ORM. Преподаватель добавляет уроки и задания, студенты записываются на курсы, сдают решения и проходят тесты. Стек — Java 17, Spring Boot и PostgreSQL.

## Запуск

```sh
export DB_PASSWORD=learning-local
docker compose up --build
```

Каталог откроется на [localhost:8080](http://localhost:8080). При первом запуске появится курс «Hibernate на практике» с уроком, заданием и тестом. В демо-базе ID курса и задания — 1, студента — 2.

Чтобы сдать решение и посмотреть его в списке работ:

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
| `/lessons/{id}/materials` | POST | title, url |
| `/courses/{id}/enroll?studentId=…` | POST | Запись студента |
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

В базе 16 сущностей. У пользователя есть профиль (1:1), у курса — модули и уроки (1:N). У курса может быть несколько тегов, каждый тег может встречаться в нескольких курсах (M:N). Запись студента на курс хранится в `Enrollment`, решение задания — в `Submission`, результат теста — в `QuizAttempt`.

Код находится в `src/main/java/ru/postlog/learning`. В `PlatformController` описаны маршруты, в `PlatformService` — запись на курс, сдача и оценивание. `Reports` собирает списки работ и результатов. С PostgreSQL работают репозитории Spring Data. Удаление курса удаляет его уроки, а курс с записанными студентами защищён внешним ключом.

## Тесты

Нужны Java 17+ и Maven. Зависимости Maven скачает сам.

```sh
mvn verify
```

Тесты запускаются на H2. Среди проверок — создание и удаление курса, запись студента, оценки, тесты и загрузка коллекции модулей после закрытия транзакции.
