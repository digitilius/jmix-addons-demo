# Digitilius Jmix Add-ons Demo

[English version](README.md)

Единое демонстрационное приложение на базе [Jmix Petclinic](https://github.com/jmix-framework/jmix-petclinic) (**Jmix 3.1.1 / Java 21 / Spring Boot 4**), объединяющее сразу три опенсорс-аддона Digitilius в одной живой связке:

- **[digitilius/jmix-notify](https://github.com/digitilius/jmix-notify)** (`0.1.0`) — транзакционный outbox-конвейер уведомлений с FreeMarker-шаблонами, идемпотентностью, повторами, opt-out настройками, «тихими часами» и **всеми 5 встроенными каналами**:
  - **In-App** (индикатор непрочитанных в шапке + экран ящика + REST API)
  - **Email** (из коробки настроен на локальный **Mailpit** через `docker-compose.yml`)
  - **Telegram** (Bot API `sendMessage`)
  - **Slack** (Bot API `chat.postMessage` и Incoming Webhook)
  - **Max** (одноразовые ссылки привязки `https://max.ru/<bot>?start=<token>`, вебхук с проверкой `X-Max-Bot-Api-Secret` + кнопка локальной симуляции `/start`)
- **[digitilius/jmix-sse](https://github.com/digitilius/jmix-sse)** (`0.1.1`) — поток Server-Sent Events (`/petclinic/events`), подключённый к `jmix-notify` через `InAppNotificationListener` для мгновенного обновления колокольчика и ящика.
- **[digitilius/digitilius-llm-connection](https://github.com/digitilius/digitilius-llm-connection)** (`0.2.2`) — управление подключениями к LLM (**Digitilius Add-ons -> LLM Connections**) и кнопка **Generate AI Visit Summary** в карточке визита и на пульте уведомлений для генерации краткой сводки с последующей отправкой через `jmix-notify`.

> **Дисклеймер:** Независимое демо-приложение сообщества, не аффилированное с Haulmont или проектом Jmix и не спонсируемое ими.

## Что внутри (меню Digitilius Add-ons)

Войдите под стандартными учётными данными Petclinic **`joy / joy`** (или **`admin / admin`**) и откройте раздел **Digitilius Add-ons**:

1. **Колокольчик в шапке + Notification Inbox** (`/addons/inbox`) — живой счётчик непрочитанных через `InAppNotificationListener` -> `jmix-sse` + Vaadin `@Push`, фильтр непрочитанных, *Mark selected as read* и *Mark all as read*.
2. **Notification Playground** (`/addons/playground`) — выбор получателя, FreeMarker-шаблона (`visit-created`, `visit-updated`, `demo-broadcast`), выборочная или одновременная отправка во все 5 каналов, проверка дедупликации по `idempotencyKey` и генерация сводки визита через LLM.
3. **Preferences & Channels** (`/addons/preferences`) — opt-out по событиям и каналам, таймзона и «тихие часы» (откладывают внешние каналы, не задерживая `in-app`), привязка **Telegram** (`chat_id`), **Slack** (`C...`/`U...` или Incoming Webhook URL) и **Max** (генерация одноразовой ссылки + **Simulate Max webhook /start** без ngrok).
4. **Outbox & Deliveries Monitor** (`/addons/monitor`) — таблица доставок `NotifyDelivery` со статусами, адресами, числом попыток и ошибками.
5. **LLM Connections** (`dllm_LlmConnection.list`) — настройка провайдеров LLM и кнопка **Generate AI Visit Summary & Notify** прямо в карточке визита.
6. **Живой бизнес-триггер** — создание или изменение `Visit` автоматически отправляет `visit-created` / `visit-updated` назначенной медсестре.

## Быстрый старт

### 1. Установите 3 аддона Digitilius в `mavenLocal()`

Токены GitHub Packages не нужны — все 3 репозитория публичные:

```bash
./scripts/build-addons-local.sh
```

### 2. Поднимите Mailpit для локальной проверки Email (опционально)

```bash
docker compose up -d
```

Mailpit принимает SMTP на `localhost:1025` и открывает веб-интерфейс писем на **http://localhost:8025**.

### 3. Укажите опциональные токены каналов

```bash
cp .env.example .env
# Заполните TELEGRAM_BOT_TOKEN, SLACK_BOT_TOKEN / SLACK_WEBHOOK_URL, MAX_BOT_TOKEN и т.д.
set -a && source .env && set +a
```

### 4. Запустите приложение

```bash
./gradlew bootRun
```

Откройте **http://localhost:8080/petclinic** и войдите под **`joy / joy`** (или **`admin / admin`**).

## Тесты

```bash
./gradlew clean build
```

## Лицензия

Apache License 2.0 — см. [LICENSE](LICENSE) и [NOTICE](NOTICE).
