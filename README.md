# Spring E-Commerce Microservices (Monorepo)

Монорепозиторий проекта для e-commerce платформы. Реализована микросервисная архитектура с использованием Spring Boot 3, Kafka, PostgreSQL, MongoDB, Redis, Docker и Swagger/OpenAPI.

------

## 📂 Структура

```
spring-ecom/
├── docker-compose.yaml
├── Makefile
├── README.md
├── .gitignore
├── .env
└── services/
    ├── auth-service/
    ├── api-gateway/
    ├── user-service/
    ├── product-service/
    ├── inventory-service/
    └── notification-service/
```

------

## 🏠 Сервисы

| Сервис                        | Описание                                                  |
| ----------------------------- | --------------------------------------------------------- |
| `auth-service` (MVP)          | JWT/Регистрация/Подтверждение email, Kafka `user.created` |
| `api-gateway` (IN PROGRESS)   | Единая точка входа (REST/gRPC), rate-limiting             |
| `user-service` (PLAN)         | CRUD пользователей, RBAC, Kafka consumer                  |
| `product-service` (PLAN)      | Каталог товаров (MongoDB)                                 |
| `inventory-service` (PLAN)    | Учёт запасов, резерв, gRPC + Kafka-streams                |
| `order-service` (PLAN)        | Оформление заказов, саги, Kafka                           |
| `notification-service` (PLAN) | Email/SMS/оповещения, Kafka-consumer                      |

------

## 🚀 Быстрый старт

### 1. Сборка

```bash
make build-all
```

### 2. Запуск всего стека:

```bash
make dev-up
```

### 3. Остановка:

```bash
make dev-down
```

------

## 📃 Swagger UI

| Сервис       | Swagger URL                           |
| ------------ | ------------------------------------- |
| auth-service | http://localhost:8081/swagger-ui.html |
| ...          | (добавятся по мере реализации)        |

------

## 🔧 Тест API:

```bash
curl -X POST http://localhost:8081/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email": "test@example.com", "password": "123456"}'
```

------

## 💡 Стек технологий

- Java 17
- Spring Boot 3, Security 6, Kafka
- PostgreSQL, MongoDB, Redis
- Docker Compose + Make
- Swagger / OpenAPI 3

------

## 