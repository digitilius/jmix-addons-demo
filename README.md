# Digitilius Jmix Add-ons Demo

[Русская версия](README.ru.md)

An all-in-one **Jmix 3.1.1 / Java 21 / Spring Boot 4** showcase application based on [Jmix Petclinic](https://github.com/jmix-framework/jmix-petclinic) that integrates all three open-source Digitilius Jmix add-ons together in a single runnable app:

- **[digitilius/jmix-notify](https://github.com/digitilius/jmix-notify)** (`0.1.0`) — transactional outbox notification pipeline with FreeMarker templates, idempotency, retries, user opt-out preferences, quiet hours, and **all 5 built-in channels**:
  - **In-App** (header unread badge + Inbox view + REST endpoint)
  - **Email** (preconfigured for local **Mailpit** via `docker-compose.yml`)
  - **Telegram** (Bot API `sendMessage`)
  - **Slack** (Bot API `chat.postMessage` + Incoming Webhook modes)
  - **Max** (one-time deep-link generation, `X-Max-Bot-Api-Secret` webhook endpoint, plus a local webhook `/start` simulator button)
- **[digitilius/jmix-sse](https://github.com/digitilius/jmix-sse)** (`0.1.1`) — persistent Server-Sent Events stream (`/petclinic/events`), bridged from `jmix-notify` via `InAppNotificationListener` for live inbox & unread badge updates.
- **[digitilius/digitilius-llm-connection](https://github.com/digitilius/digitilius-llm-connection)** (`0.2.2`) — encrypted multi-provider LLM connection management (**Digitilius Add-ons -> LLM Connections**) and a **Generate AI Visit Summary** workflow on Visit Detail & Notification Playground that drafts a summary and dispatches it via `jmix-notify`.

> **Disclaimer:** Independent community demo, not affiliated with, endorsed by, or sponsored by Haulmont or the Jmix project.

## What's Inside (Digitilius Add-ons Menu)

Log in with the default Petclinic credentials **`joy / joy`** (or **`admin / admin`**) and open the **Digitilius Add-ons** menu group:

1. **Header Unread Badge + Notification Inbox** (`/addons/inbox`) — live unread counter in the Petclinic header updated via `InAppNotificationListener` -> `jmix-sse` + Vaadin `@Push`, with unread filter, *Mark selected as read*, and *Mark all as read*.
2. **Notification Playground** (`/addons/playground`) — pick any Petclinic user, choose a FreeMarker template (`visit-created`, `visit-updated`, `demo-broadcast`), select individual channels or all 5 channels at once, test deduplication with `idempotencyKey`, or generate a visit summary via `digitilius-llm-connection`.
3. **Preferences & Channels** (`/addons/preferences`) — per-event channel opt-out switches, timezone & quiet hours (delays external channels while keeping `in-app` immediate), and channel bindings for **Telegram** (`chat_id`), **Slack** (`C...`/`U...` or Incoming Webhook URL), and **Max** (generate one-time `https://max.ru/<bot>?start=<token>` link + **Simulate Max webhook /start** without needing ngrok).
4. **Outbox & Deliveries Monitor** (`/addons/monitor`) — live DataGrid over `NotifyDelivery` showing channel, recipient, address, status (`PENDING`, `SENT`, `RETRY_SCHEDULED`, `FAILED`, `NO_ADDRESS`, `SKIPPED`), attempts, and errors.
5. **LLM Connections** (`dllm_LlmConnection.list`) — manage OpenAI-compatible, OpenRouter, xAI, and other LLM providers, then click **Generate AI Visit Summary & Notify** directly on any Petclinic Visit.
6. **Live Business Trigger** — creating or updating a Petclinic `Visit` automatically publishes `visit-created` / `visit-updated` notifications to the assigned nurse.

## Quick Start

### 1. Install the 3 Digitilius add-ons into `mavenLocal()`

No GitHub Packages credentials are required — all three add-on repositories are public:

```bash
./scripts/build-addons-local.sh
```

*(Alternatively, pass sibling checkouts as Gradle composite builds: `./gradlew bootRun -PjmixNotifyDir=../jmix-notify -PjmixSseDir=../jmix-sse -PllmConnectionDir=../digitilius-llm-connection`, or configure `GITHUB_ACTOR` / `GITHUB_TOKEN` for GitHub Packages.)*

### 2. Start Mailpit for local Email testing (optional)

```bash
docker compose up -d
```

Mailpit listens on SMTP `localhost:1025` and serves its web inbox at **http://localhost:8025**.

### 3. Configure optional channel tokens

Copy `.env.example` and export any external bot tokens you want to test live:

```bash
cp .env.example .env
# Edit .env with TELEGRAM_BOT_TOKEN, SLACK_BOT_TOKEN / SLACK_WEBHOOK_URL, MAX_BOT_TOKEN, etc.
set -a && source .env && set +a
```

### 4. Run the application

```bash
./gradlew bootRun
```

Open **http://localhost:8080/petclinic** and sign in with **`joy / joy`** (or **`admin / admin`**).

## Running Tests

```bash
./gradlew clean build
```

## License

Apache License 2.0 — see [LICENSE](LICENSE) and [NOTICE](NOTICE).
