# Fun Student

Учебное веб-приложение для учёта студентов: REST API на Spring Boot и веб-интерфейс на HTML, CSS и JavaScript.

## Возможности

- Вход по email и паролю с JWT-авторизацией.
- Три роли с разными правами:
  - **ADMIN** — просмотр, добавление, редактирование и удаление студентов;
  - **TEACHER** — только просмотр студентов;
  - **SUPER_ADMIN** — управление пользователями системы и их ролями.
- Список студентов с поиском, карточка студента с контактами.
- Веб-интерфейс, который показывает каждому пользователю только доступные ему действия.

## Технологии

| Часть | Технологии |
|---|---|
| Бэкенд | Java 21, Spring Boot 4, Spring Web MVC, Spring Data JPA (Hibernate), Spring Security, JWT (jjwt), Lombok |
| База данных | PostgreSQL |
| Фронтенд | HTML, CSS, JavaScript (без фреймворков) |
| Сборка | Maven |

## Структура проекта

```
fun-student/
├── src/main/java/com/example/student/
│   ├── controller/      # REST-контроллеры: auth, student, users
│   ├── service/         # бизнес-логика
│   ├── repository/      # доступ к базе (Spring Data JPA)
│   ├── model/           # сущности: Student, User, Role
│   ├── dto/             # объекты запросов и ответов API
│   ├── mapper/          # преобразование сущностей в DTO и обратно
│   ├── security/        # JWT: генерация, проверка, фильтр
│   ├── configuration/   # настройки Security и начальные данные
│   └── exception/       # обработка ошибок
├── src/main/resources/
│   └── application.yml  # порт, подключение к БД
├── frontend/            # веб-интерфейс (подробнее в frontend/README.md)
└── pom.xml
```

## Запуск через Docker Compose

Запустите Docker Desktop и выполните из корня проекта:

```powershell
docker compose up -d --build
docker compose ps
```

Compose запускает PostgreSQL, бэкенд и фронтенд. Откройте [http://localhost:3000](http://localhost:3000) и войдите под одним из тестовых аккаунтов, указанных ниже.

При первом запуске с пустым томом Flyway применяет миграцию `V1`. При следующих запусках база сохраняется в томе `postgres_data`. Журнал приложения можно посмотреть командой `docker compose logs backend`. Чтобы остановить сервисы с сохранением данных, выполните `docker compose down`.

## Запуск

### 1. База данных

Нужен PostgreSQL на `localhost:5432` с пользователем `postgres` и паролем `postgres`. Создай пустую базу:

```sql
CREATE DATABASE students_db;
```

Схему `students_schema`, таблицы и тестовые данные приложение создаст само при первом запуске.

### 2. Бэкенд

Открой проект в IntelliJ IDEA (нужен JDK 21) и запусти `StudentApplication`. Либо из терминала:

```
./mvnw spring-boot:run
```

API будет доступен на `http://localhost:8080`.

### 3. Фронтенд

```
cd frontend
java DevServer.java
```

Открой в браузере **http://localhost:3000**

## Тестовые аккаунты

Создаются автоматически при первом запуске:

| Email | Пароль | Роль |
|---|---|---|
| superadmin@example.com | superAdmin | SUPER_ADMIN |
| admin@example.com | admin | ADMIN |
| teacher@example.com | teacher | TEACHER |

## API

### Swagger UI

После запуска бэкенда откройте [Swagger UI](http://localhost:8080/swagger-ui.html). Описание OpenAPI доступно по адресу [`/v3/api-docs`](http://localhost:8080/v3/api-docs).

1. Выполните `GET /api/v1/student` без токена. Ожидается `403 Forbidden`.
2. Выполните `POST /api/v1/auth/login` с данными тестового администратора и скопируйте значение поля `token` из ответа.
3. Нажмите **Authorize**, вставьте токен без префикса `Bearer` и повторите `GET /api/v1/student`. Ожидается `200 OK` со списком студентов.

Все запросы, кроме входа, требуют заголовок `Authorization: Bearer <токен>`.

| Метод | Адрес | Доступ | Описание |
|---|---|---|---|
| POST | `/api/v1/auth/login` | все | вход, возвращает JWT-токен и роли |
| GET | `/api/v1/student` | ADMIN, TEACHER | список студентов |
| GET | `/api/v1/student/{id}` | ADMIN, TEACHER | студент с контактами |
| POST | `/api/v1/student/save` | ADMIN | добавить студента |
| PUT | `/api/v1/student/{id}` | ADMIN | изменить телефон и email |
| DELETE | `/api/v1/student/{id}` | ADMIN | удалить студента |
| GET | `/api/v1/users` | SUPER_ADMIN | список пользователей |
| POST | `/api/v1/users/save` | SUPER_ADMIN | создать пользователя |
| PUT | `/api/v1/users/{id}` | SUPER_ADMIN | изменить роли пользователя |
| DELETE | `/api/v1/users/{id}` | SUPER_ADMIN | удалить пользователя |

Пример входа:

```http
POST http://localhost:8080/api/v1/auth/login
Content-Type: application/json

{"email": "admin@example.com", "password": "admin"}
```

## Как устроен фронтенд

Фронтенд — отдельное приложение в папке `frontend`, которое работает с бэкендом только через REST API. Страницы отправляют запросы через `fetch()`, а из полученного JSON JavaScript строит таблицы и формы.

В бэкенде не настроен CORS, поэтому страницы раздаются через небольшой прокси-сервер `DevServer.java` на порту 3000. Он отдаёт файлы интерфейса и пересылает запросы `/api/...` на бэкенд, так что для браузера всё приходит с одного адреса. Подробнее в [frontend/README.md](frontend/README.md).
