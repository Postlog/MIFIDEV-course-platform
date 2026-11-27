# Учебная платформа

Преподаватель собирает курс из модулей и уроков, выдаёт задания и проверяет решения. Студент записывается на курс, сдаёт работу и проходит тесты. Сервер хранит учебные материалы и результаты в PostgreSQL. Стек проекта — Java 17, Spring Boot 3.5, Hibernate 6 и Maven.

## Запуск демонстрации

Из корня репозитория выполните:

```sh
export DB_PASSWORD="$(openssl rand -hex 18)"
docker compose up --build
```

Откройте [каталог курсов](http://localhost:8080). В демо-профиле при первом запуске создаются курс «Hibernate на практике», преподаватель, студент, модуль с уроком, задание и тест. Каталог позволяет раскрыть программу курса. Учебные операции доступны через JSON API. Идентификатор участника передаётся в запросе явно, поэтому демонстрация запускается на локальном интерфейсе.

Если PostgreSQL уже установлен, создайте пустую БД и пользователя с правами на её схему. Пример запуска приложения из исходников:

```sh
export DB_URL=jdbc:postgresql://localhost:5432/learning
export DB_USER=learning
export DB_PASSWORD='ваш локальный пароль'
SPRING_PROFILES_ACTIVE=demo mvn spring-boot:run
```

Maven загрузит библиотеки по описанию в `pom.xml`. При запуске Hibernate создаёт таблицы и ограничения. Для старта с пустым каталогом опустите профиль `demo`.

## Сценарий работы

На свежей демо-базе преподаватель имеет ID 1, студент — 2, курс, урок, задание и тест — 1. Примеры для shell:

```sh
api=http://localhost:8080/api
curl "$api/courses/1"
curl "$api/courses/1/students"
curl -H 'Content-Type: application/json' -d '{"studentId":2,"solution":"Проверил удаление дочерней записи после flush."}' "$api/assignments/1/submissions"
curl -X PUT -H 'Content-Type: application/json' -d '{"teacherId":1,"score":9,"feedback":"Принято"}' "$api/submissions/1/grade"
curl "$api/users/2/submissions"
curl "$api/quizzes/1/questions"
curl -H 'Content-Type: application/json' -d '{"studentId":2,"choices":[1]}' "$api/quizzes/1/attempts"
curl "$api/courses/1/attempts"
```

ID варианта берётся из ответа на запрос вопросов. Студенту видны формулировки и варианты. Сервер сверяет выбранные ответы с ключом и сохраняет балл и число вопросов.

## HTTP API

Пути указаны относительно `/api`. Создание возвращает HTTP 201 и числовой ID или результат попытки. Получение отсутствующего объекта возвращает 404, ошибка входных данных — 400, нарушение уникальности или внешнего ключа — 409.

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

## Устройство проекта

В `src/main/java/ru/postlog/learning` находятся классы предметной области и 16 репозиториев Spring Data. `PlatformController` принимает JSON, `PlatformService` проверяет роли, запись на курс, сроки и границы баллов. Каждая операция сервиса выполняется в отдельной транзакции. `Reports` собирает выборки с решениями и результатами. `ApiErrors` преобразует нарушения ограничений базы в HTTP 409. `DemoCatalog` заполняет пустой каталог, HTML-представление находится в `src/main/resources/static`.

| Зона модели | Сущности и связи |
|---|---|
| Участники | Account содержит роль и уникальный email. Profile относится к одному Account, внешний ключ уникален. |
| Каталог | Course ссылается на преподавателя и Category. Tag связан с курсами через таблицу course_tags (M:N). |
| Программа | Course → CourseModule → Lesson → Material и Assignment. Позиция модуля уникальна внутри курса, позиция урока — внутри модуля. |
| Учебная работа | Enrollment связывает курс и студента. Submission хранит одно решение студента на задание, балл и комментарий. CourseReview связывает студента, курс и отзыв. |
| Тестирование | Quiz содержит Question и AnswerOption. QuizAttempt хранит результат конкретного студента и время попытки. |

Удаление пустого курса каскадно удаляет его модули, уроки и материалы. Записи студентов, тесты и сохранённые результаты защищены внешними ключами. Повторная запись и повторная сдача одного задания ограничены уникальными ключами базы. Для связей используются ленивые коллекции, Open Session in View отключён. Полная программа формируется внутри транзакции, а метод `findWithModulesById` позволяет заранее загрузить модули для чтения после её завершения.

## Проверка

```sh
mvn verify
```

По умолчанию интеграционные тесты создают схему H2 в памяти. Для проверки на PostgreSQL укажите **отдельную тестовую БД**. Тестовый профиль использует `create-drop`.

```sh
TEST_DB_URL=jdbc:postgresql://localhost:5432/learning_test \
TEST_DB_USER=learning TEST_DB_PASSWORD="$DB_PASSWORD" mvn verify
```

Набор проверяет CRUD, каскадное удаление и защиту записанного курса, ленивую загрузку и EntityGraph, дубликаты записей, ролевые ограничения, выдачу и проверку задания, оценку тестов, транзакционный откат и обе стороны выборки результатов. GitHub Actions запускает проверку при каждом push и pull request.
