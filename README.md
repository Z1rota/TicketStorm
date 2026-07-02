# TicketStorm
**TicketStorm** — Высоконагруженная API-система бронирования и покупки билетов

Проект моделирует ситуацию, когда большое количество пользователей одновременно пытаются зарезервировать ограниченное количество билетов. Основная цель системы — не допустить **oversell**, то есть продажи большего количества билетов, чем реально есть в пуле.

---

## Стек

- Java 21
- Spring Boot
- Spring Web
- Spring Data JPA
- PostgreSQL
- Flyway
- Kafka
- Redis
- Docker Compose
- JUnit
- Testcontainers

---

## Архитектура

```text
Client
  -> order-service
      -> PostgreSQL
      -> Redis admission control / rate limit
      -> Transactional Outbox
      -> Kafka topic: order.confirmed
          -> ticket-worker-service
```

В проекте есть два сервиса:

```text
order-service
ticket-worker-service
```

`order-service` отвечает за события, пулы билетов, резервации, заказы, outbox и публикацию событий в Kafka.

`ticket-worker-service` читает события из Kafka и имитирует генерацию билета и отправку email.

---

## Основные возможности

- Создание события
- Создание пула билетов
- Активация продажи
- Резервация билета
- Подтверждение заказа
- Истечение срока резервации
- Защита от oversell через pessimistic locking
- Поддержка `Idempotency-Key`
- Transactional Outbox
- Публикация событий в Kafka
- Kafka consumer в отдельном worker-сервисе
- Redis rate limit перед резервацией
- Интеграционные тесты
- Конкурентный тест на отсутствие oversell

---

## Сервисы

### order-service

Основной backend-сервис.

Отвечает за:

- создание событий;
- создание ticket pools;
- активацию продаж;
- резервацию билетов;
- подтверждение заказов;
- учёт `availableCapacity`, `reservedCapacity`, `soldCapacity`;
- истечение резерваций;
- создание outbox-событий;
- публикацию событий в Kafka;
- Redis rate limit.

Порт по умолчанию:

```text
8080
```

---

### ticket-worker-service

Worker-сервис, который слушает Kafka topic:

```text
order.confirmed
```

Пока сервис имитирует:

- генерацию билета;
- отправку email пользователю.

Порт по умолчанию:

```text
8081
```

---

## Инфраструктура

Проект использует:

### PostgreSQL

Используется как основная база данных.

В ней хранятся:

- события;
- пулы билетов;
- резервации;
- заказы;
- outbox-события.

### Kafka

Используется для асинхронной доставки события о подтверждённом заказе.

Topic:

```text
order.confirmed
```

### Redis

Используется для rate limit / admission control перед резервацией билета.

Это позволяет отсекать лишние запросы до похода в PostgreSQL.

---

## Запуск проекта

Из корня проекта:

```bash
docker compose up --build
```

После запуска будут доступны:

```text
PostgreSQL: localhost:5432
Kafka: localhost:9092
Redis: localhost:6379

order-service: localhost:8080
ticket-worker-service: localhost:8081
```

---

## Health checks

Проверка `order-service`:

```http
GET http://localhost:8080/actuator/health
```

Проверка `ticket-worker-service`:

```http
GET http://localhost:8081/actuator/health
```

---

## Основной сценарий API

### 1. Создание события

```http
POST http://localhost:8080/admin/events
Content-Type: application/json

{
  "title": "Big Ass Concert",
  "city": "Moscow",
  "venue": "Stadium",
  "startsAt": "2026-08-01T20:00:00",
  "saleStartsAt": "2026-01-01T12:00:00"
}
```

После создания событие находится в статусе:

```text
DRAFT
```

---

### 2. Создание пула билетов

```http
POST http://localhost:8080/admin/events/{eventId}/ticket-pools
Content-Type: application/json

{
  "name": "Regular",
  "price": 4990.00,
  "currency": "RUB",
  "totalCapacity": 100
}
```

После создания ticket pool:

```text
availableCapacity = totalCapacity
reservedCapacity = 0
soldCapacity = 0
```

---

### 3. Активация продажи

```http
POST http://localhost:8080/admin/events/{eventId}/activate-sale
```

После активации событие переходит в статус:

```text
SALE_ACTIVE
```

---

### 4. Резервация билета

```http
POST http://localhost:8080/orders/reserve
Content-Type: application/json
X-User-Id: 11111111-1111-1111-1111-111111111111
Idempotency-Key: 99999999-9999-9999-9999-999999999999

{
  "eventId": "{eventId}",
  "ticketPoolId": "{ticketPoolId}"
}
```

Правило для `Idempotency-Key`:

```text
новая попытка резервации = новый Idempotency-Key
повтор того же запроса = тот же Idempotency-Key
```

Если повторить тот же самый запрос с тем же `X-User-Id`, тем же `Idempotency-Key` и тем же body, сервис вернёт уже созданный заказ и не создаст дубль.

---

### 5. Подтверждение заказа

```http
POST http://localhost:8080/orders/{orderId}/confirm
X-User-Id: 11111111-1111-1111-1111-111111111111
```

После подтверждения:

```text
order.status = CONFIRMED
reservation.status = CONFIRMED
ticket_pool.reserved_capacity уменьшается на 1
ticket_pool.sold_capacity увеличивается на 1
```

Также создаётся outbox-событие:

```text
ORDER_CONFIRMED
```

Затем оно публикуется в Kafka topic:

```text
order.confirmed
```

После этого `ticket-worker-service` читает событие и имитирует генерацию билета.

---

## Надёжность

### Защита от oversell

При резервации билета используется pessimistic locking на строку ticket pool в PostgreSQL.

Это нужно, чтобы несколько параллельных запросов не могли одновременно списать один и тот же билет.

Пример проверенного сценария:

```text
Ticket capacity: 10
Concurrent reserve attempts: 100

Successful reservations: 10
Failed reservations: 90
Oversell: 0
```

---

### Idempotency-Key

`Idempotency-Key` нужен для безопасных повторных запросов.

Например, клиент отправил запрос на резервацию, но из-за сетевой ошибки не получил ответ. Он может повторить тот же запрос с тем же ключом, и система вернёт уже созданный заказ.

Это защищает от дублей:

```text
один пользователь
один Idempotency-Key
один payload
один order
одна reservation
```

Если тот же `Idempotency-Key` используется с другим payload, сервис возвращает ошибку конфликта.

---

### Reservation expiration

Резервация имеет ограниченное время жизни.

Если пользователь зарезервировал билет, но не подтвердил заказ, резервация истекает.

После истечения:

```text
reservation.status = EXPIRED
order.status = CANCELLED
reservedCapacity уменьшается
availableCapacity увеличивается
```

Таким образом билет возвращается в продажу.

---

### Transactional Outbox

При подтверждении заказа событие не отправляется в Kafka напрямую.

Сначала событие сохраняется в таблицу:

```text
outbox_events
```

Это происходит в той же транзакции, где подтверждается заказ.

После этого отдельный publisher читает новые события из outbox-таблицы, отправляет их в Kafka и помечает как:

```text
PUBLISHED
```

Такой подход защищает от ситуации, когда заказ уже подтверждён в базе, но событие в Kafka не отправилось из-за падения приложения.

---

### Kafka worker

После публикации события в Kafka его читает `ticket-worker-service`.

Пример лога worker-сервиса:

```text
Receiver ORDER_CONFIRMED event: {...}
Ticket generated and email sending simulated for event payload: {...}
```

---

### Redis admission control

Перед резервацией используется Redis rate limit.

Он нужен, чтобы при большом количестве запросов не отправлять весь поток сразу в PostgreSQL.

Пример поведения при лимите `2` попытки в минуту:

```text
1-й reserve -> 201 CREATED
2-й reserve -> 201 CREATED
3-й reserve -> 429 TOO MANY REQUESTS
```

При этом повтор того же idempotent-запроса не расходует лимит повторно.

---

## Тесты

Запуск тестов для `order-service`:

```bash
cd order-service
./mvnw test
```

На Windows:

```bash
cd order-service
mvnw.cmd test
```

Тесты покрывают:

- создание события;
- создание ticket pool;
- активацию продажи;
- резервацию билета;
- sold out сценарий;
- конкурентные резервации;
- отсутствие oversell;
- работу `Idempotency-Key`;
- конфликт idempotency key при другом payload;
- истечение резервации;
- подтверждение заказа;
- создание outbox-события;
- отсутствие дублей outbox-событий.

---

## Структура проекта

```text
TicketStorm/
  order-service/
    src/
    Dockerfile
    pom.xml

  ticket-worker-service/
    src/
    Dockerfile
    pom.xml

  docker-compose.yml
  README.md
```

---

Для остановки:

```bash
docker compose down
```

Для остановки с удалением volume PostgreSQL:

```bash
docker compose down -v
```

---

## Что демонстрирует проект

Проект ориентирован на практики enterprise backend-разработки:

- конкурентный доступ к ограниченному ресурсу;
- защита от oversell;
- транзакционность;
- безопасные retry через idempotency;
- отложенная публикация событий через transactional outbox;
- асинхронная обработка через Kafka;
- защита API через Redis rate limit;
- интеграционное тестирование;
- конкурентное тестирование.

---

## TODO

Что можно добавить дальше:

- полноценную авторизацию через JWT;
- отдельный payment-service;
- отдельный notification-service;
- retry-механику для failed outbox events;
- dead-letter topic для Kafka;
- OpenAPI / Swagger документацию;
- метрики Prometheus + Grafana;
- нагрузочное тестирование через JMeter или Gatling;
- CI pipeline на GitHub Actions.
