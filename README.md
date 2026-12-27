<div align="center">

# NovaBank

**Distributed E-Banking Platform**

Microservices banking suite built with Java 21, Spring Boot, Spring Cloud, Apache Kafka, Keycloak, Angular and Spring AI.

![Java](https://img.shields.io/badge/Java-21-334155?style=flat-square)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.1-334155?style=flat-square)
![Spring Cloud](https://img.shields.io/badge/Spring%20Cloud-2025.1.3-334155?style=flat-square)
![Spring AI](https://img.shields.io/badge/Spring%20AI-2.0.1-334155?style=flat-square)
![Angular](https://img.shields.io/badge/Angular-22-DD0031?style=flat-square)
![Docker](https://img.shields.io/badge/Docker%20Compose-ready-2496ED?style=flat-square)

**Author:** Saad AIT SAIDOU-ALI

</div>

---

## Overview

NovaBank is a distributed retail-banking platform composed of independently deployable microservices. It combines a service-oriented banking core — customer directory, bank accounts, API gateway and service registry — with a secure loan-origination workflow. Customers submit loan applications from an Angular web portal or through a conversational Telegram assistant, advisors review and decide on applications, and Kafka events keep each customer's notification inbox synchronized.

Keycloak provides OpenID Connect authentication with PKCE for the portal and validates JWT bearer tokens in the protected services. Role-based access control (`CUSTOMER`, `ADVISOR`) is enforced server-side. The AI assistant uses Spring AI with Groq's OpenAI-compatible API and communicates with business services through Model Context Protocol (MCP) tools.

## Key Capabilities

- **Customer management** — CRUD operations, search and seed data with MCP tools for AI agents.
- **Bank accounts** — CRUD operations with OpenFeign customer enrichment and Resilience4j circuit breaking.
- **Loan origination** — Submit, track, review and decide loan applications with date-range filtering and advisor dashboard metrics.
- **Event-driven notifications** — Kafka-based loan decision events persisted per customer with idempotent consumption.
- **Conversational assistant** — Telegram and Discord channels, REST chat endpoint and MCP integration with banking services.
- **Security** — Keycloak OIDC/PKCE portal login, JWT resource servers and method-level authorization.
- **Service discovery and routing** — Eureka registration and dynamic Spring Cloud Gateway routes.
- **Delivery automation** — Docker Compose stack, Jenkins CI pipeline and Kubernetes manifests.

## Architecture

```mermaid
flowchart LR
    subgraph Channels["Channels"]
        WEB["web-portal (Angular)<br/>:4200"]
        TG["Telegram"]
        DC["Discord"]
        API["REST client"]
    end

    subgraph Platform["Platform services"]
        GW["api-gateway<br/>:8888"]
        REG["registry-service (Eureka)<br/>:8761"]
        AI["assistant-service<br/>:8083"]
    end

    subgraph Core["Banking core"]
        CUS["customers-service<br/>:8081"]
        ACC["accounts-service<br/>:8082"]
        LOA["loans-service<br/>:8084"]
        NOT["notifications-service<br/>:8085"]
    end

    subgraph Infra["Infrastructure"]
        IAM["iam (Keycloak)<br/>:8080"]
        IAMDB[("iam-db (PostgreSQL)")]
        MQ[("event-broker (Kafka)<br/>:9092")]
        LDB[("loans-db (H2)")]
        NDB[("notifications-db (H2)")]
    end

    WEB -->|"OIDC / PKCE"| IAM
    WEB -->|"HTTPS /api/* via Nginx"| GW
    GW --> CUS
    GW --> ACC
    GW --> LOA
    GW --> NOT
    ACC -->|"OpenFeign + Resilience4j"| CUS
    CUS -.-> REG
    ACC -.-> REG
    LOA -.-> REG
    NOT -.-> REG
    GW -.-> REG
    LOA -->|"loan-events"| MQ
    MQ --> NOT
    LOA --> LDB
    NOT --> NDB
    IAM --> IAMDB
    LOA -.->|"JWT validation"| IAM
    NOT -.->|"JWT validation"| IAM
    TG --> AI
    DC --> AI
    API --> AI
    AI -->|"MCP"| CUS
    AI -->|"MCP"| ACC
    AI -->|"MCP"| LOA
```

### Architectural Highlights

- **Service discovery** — Every Spring service registers with `registry-service`; `api-gateway` generates routes dynamically from lower-case service IDs.
- **Resilience** — `accounts-service` calls `customers-service` through OpenFeign and falls back via a Resilience4j circuit breaker when the customer lookup fails.
- **Loan workflow** — Submitting an application stores it as pending with an `LN-` reference and publishes `LOAN_SUBMITTED`. An advisor decision publishes `LOAN_DECIDED`, and `notifications-service` persists decision events with deduplication by `eventId`.
- **AI integration** — `assistant-service` exposes a chat endpoint, connects to Telegram and Discord when tokens are configured, and consumes MCP tools exposed by the customer, account and loan services.

## Screenshots

Key screens captured from the local Docker Compose stack with fictional demonstration data.

| View | Screenshot |
| --- | --- |
| Global architecture | ![Architecture](screenshots/architecture.png) |
| Keycloak login (OIDC + PKCE) | ![Keycloak login](screenshots/keycloak-login.png) |
| Customer loan submission with reference | ![Loan submission](screenshots/loan-submission.png) |
| Advisor dashboard and applications | ![Advisor dashboard](screenshots/advisor-dashboard.png) |
| Advisor decision with reason | ![Advisor decision](screenshots/advisor-decision.png) |
| Customer requests and notifications | ![Customer requests](screenshots/customer-requests.png) |
| Circuit breaker fallback on customer lookup | ![Circuit breaker](screenshots/circuit-breaker.png) |
| Eureka service registry | ![Eureka registry](screenshots/eureka-registry.png) |
| Running containers | ![Running containers](screenshots/running-containers.png) |

## Services

| Module | Application / Artifact | Port | Responsibilities |
| --- | --- | --- | --- |
| `services/registry` | `registry-service` | 8761 | Eureka service registry |
| `services/customers` | `customers-service` | 8081 | Customer CRUD, seed data, MCP customer tools |
| `services/accounts` | `accounts-service` | 8082 | Bank account CRUD, Feign customer lookup, circuit breaker, MCP account tools |
| `services/gateway` | `api-gateway` | 8888 | Reactive API gateway with discovery-based routing |
| `services/loans` | `loans-service` | 8084 | Loan applications, advisor decisions, Kafka producer, Telegram pairing, MCP loan tools |
| `services/notifications` | `notifications-service` | 8085 | Kafka consumer and per-customer notification inbox |
| `services/assistant` | `assistant-service` | 8083 | AI agent, REST chat endpoint, Telegram/Discord channels, MCP client |
| `web/portal` | `novabank-portal` | 4200 (host) | Angular SPA served by Nginx with `/api/` proxy to the gateway |

## Technology Stack

| Area | Technologies |
| --- | --- |
| Runtime | Java 21, Spring Boot 4.1.1, Maven 3.9 |
| Microservices | Spring Cloud 2025.1.3, Spring Cloud Gateway, Eureka, OpenFeign, Resilience4j, Spring Data JPA, H2 |
| Messaging | Apache Kafka 3.9 (KRaft, single broker) |
| Security | Keycloak 26.2, OAuth 2.0 / OIDC, PKCE, JWT resource servers, method security |
| Frontend | Angular 22, Bootstrap 5, Bootstrap Icons, keycloak-js |
| AI | Spring AI 2.0.1, Groq `openai/gpt-oss-120b`, MCP server/client, Telegram Bots, Discord (JDA) |
| Delivery | Docker Compose, Jenkins, Kubernetes |

## Project Structure

```text
.
├── compose.yaml                     # Docker Compose stack (project name: novabank)
├── Jenkinsfile                      # CI/CD pipeline
├── .env.example                     # Environment variable template
├── services/
│   ├── registry/                    # registry-service   :8761  (Eureka server)
│   ├── customers/                   # customers-service  :8081  (customer directory + MCP)
│   ├── accounts/                    # accounts-service   :8082  (bank accounts + Feign + MCP)
│   ├── gateway/                     # api-gateway        :8888  (Spring Cloud Gateway)
│   ├── loans/                       # loans-service      :8084  (loan workflow + Kafka + MCP)
│   ├── notifications/               # notifications-service :8085 (Kafka consumer)
│   └── assistant/                   # assistant-service  :8083  (Spring AI channels)
├── web/
│   └── portal/                      # novabank-portal (Angular 22 + Nginx)
└── platform/
    ├── iam/keycloak/                # Keycloak image and novabank realm import
    ├── ci/jenkins/                  # Jenkins image, plugins and job bootstrap
    └── k8s/                         # Kubernetes manifests (namespace: novabank)
```

Each Java module is self-contained and includes its own Maven wrapper (`.mvn/`, `mvnw`, `mvnw.cmd`).

## Getting Started

### Prerequisites

- Docker Desktop with Linux containers (Compose v2)
- Java 21 for local builds (`JAVA_HOME` pointing to a JDK 21 installation)
- Optional: Groq API key, Telegram bot token and Discord bot token for `assistant-service`

### 1. Configure the Environment

```powershell
Copy-Item .env.example .env
```

Edit `.env` and set secure passwords. A valid `GROQ_API_KEY` and `TELEGRAM_TOKEN` are required to run the assistant with live channels. Never commit `.env`.

### 2. Build the Java Services

The service Dockerfiles package each module's Spring Boot jar from its `target/` directory, so build the artifacts first:

```powershell
.\services\registry\mvnw.cmd -f .\services\registry\pom.xml -DskipTests package
.\services\customers\mvnw.cmd -f .\services\customers\pom.xml -DskipTests package
.\services\accounts\mvnw.cmd -f .\services\accounts\pom.xml -DskipTests package
.\services\gateway\mvnw.cmd -f .\services\gateway\pom.xml -DskipTests package
.\services\loans\mvnw.cmd -f .\services\loans\pom.xml -DskipTests package
.\services\notifications\mvnw.cmd -f .\services\notifications\pom.xml -DskipTests package
.\services\assistant\mvnw.cmd -f .\services\assistant\pom.xml -DskipTests package
```

On Linux or macOS:

```bash
sh ./services/<module>/mvnw -f services/<module>/pom.xml -DskipTests package
```

Alternatively, build the Angular portal directly:

```bash
cd web/portal
npm ci
npm run build
```

### 3. Start the Platform

Core banking stack (no assistant credentials required):

```powershell
docker compose up --build -d --wait iam-db iam event-broker registry-service customers-service accounts-service api-gateway loans-service notifications-service web-portal
```

Full stack including the assistant (requires valid `GROQ_API_KEY` and `TELEGRAM_TOKEN` in `.env`):

```powershell
docker compose up --build -d --wait
```

### 4. Access the Platform

| Endpoint | URL |
| --- | --- |
| Customer portal | http://localhost:4200 |
| Keycloak (realm `novabank`) | http://localhost:8080 |
| API gateway | http://localhost:8888 |
| Eureka registry | http://localhost:8761 |
| Kafka (host listener) | `localhost:9092` |
| Jenkins (profile `ci`) | http://localhost:8085 |

### Demo Accounts

The `novabank` realm is imported by Keycloak on first startup with the public PKCE client `novabank-portal` and two demonstration accounts. These credentials are for local development only.

| Username | Password | Realm Role | Usage |
| --- | --- | --- | --- |
| `camille.client` | `NovaDemo2026!` | `CUSTOMER` | Submit and track loan applications, pair Telegram, read notifications |
| `alex.advisor` | `NovaDemo2026!` | `ADVISOR` | Review applications, view dashboard metrics, accept or refuse with a reason |

## API Reference

The portal calls `/api/...`; Nginx strips the `/api/` prefix and forwards requests to `api-gateway:8888`. Direct gateway calls use the paths below.

| Action | Method and Path via Gateway | Required Role |
| --- | --- | --- |
| Submit a loan application | `POST /loans-service/api/loan-applications` | `CUSTOMER` |
| List own loan applications | `GET /loans-service/api/loan-applications/mine` | `CUSTOMER` |
| Generate a one-time Telegram link code | `POST /loans-service/api/loan-applications/telegram-link` | `CUSTOMER` |
| List applications in a date range | `GET /loans-service/api/loan-applications?from=YYYY-MM-DD&to=YYYY-MM-DD` | `ADVISOR` |
| Advisor dashboard metrics | `GET /loans-service/api/loan-applications/dashboard?from=...&to=...` | `ADVISOR` |
| Decide on an application | `POST /loans-service/api/loan-applications/{reference}/decision` | `ADVISOR` |
| List own notifications | `GET /notifications-service/api/notifications` | `CUSTOMER` |
| Customer directory | `GET /customers-service/customers`, `GET /customers-service/customers/{id}` | Public |
| Bank accounts | `GET /accounts-service/accounts`, `GET /accounts-service/accounts/{id}` | Public |
| Assistant chat | `GET http://localhost:8083/chat?query=...&conversationId=...` | None (local endpoint) |

### Example Requests

```json
POST /loans-service/api/loan-applications
{
  "amount": 25000,
  "durationMonths": 36
}
```

```json
POST /loans-service/api/loan-applications/LN-XXXXXXXX/decision
{
  "decision": "ACCEPTED",
  "reason": "File reviewed and approved"
}
```

Validation rules:

- `amount` must be between 100 and 100,000,000 MAD.
- `durationMonths` must be between 1 and 360.
- `decision` must be `ACCEPTED` or `REFUSED` with a non-blank reason.
- A second decision on the same reference returns `409 Conflict`.

## Loan Application Flow

1. A customer submits an application from the portal or Telegram assistant. It is stored as `PENDING` with an `LN-` reference and emits `LOAN_SUBMITTED`.
2. An advisor reviews the application and records a decision (`ACCEPTED` or `REFUSED`) with a reason.
3. `loans-service` emits `LOAN_DECIDED` to Kafka topic `loan-events`, keyed by the application reference.
4. `notifications-service` consumes the topic with consumer group `notifications-service`, persists decision events and enforces `eventId` uniqueness so replays remain idempotent.
5. The customer's notification inbox and portal show the decision and reason.

### Kafka Event Example

```json
{
  "eventId": "c3d2d9a4-6b1b-41e8-a9b2-2f0a1e4d8c77",
  "reference": "LN-1A2B3C4D",
  "ownerId": "camille.client",
  "eventType": "LOAN_DECIDED",
  "status": "ACCEPTED",
  "reason": "File reviewed and approved",
  "occurredAt": "2026-01-15T10:15:30Z"
}
```

Inspect events locally:

```powershell
docker compose exec event-broker /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic loan-events --from-beginning
```

## Telegram Flow

1. Sign in to the portal as `camille.client` and generate a Telegram link code. The code is valid for 10 minutes and can be used once.
2. Start a chat with `@novabank_bot` (or the username configured in `TELEGRAM_BOT_USERNAME`) and send `/loan <code>`.
3. Describe the request, for example: `Je souhaite demander un crédit de 50 000 MAD sur 36 mois.`
4. Review the summary and reply `OUI` to confirm. Reply `NON` or send `/cancel` to abort without creating an application.
5. Use `/loan-status` to list your applications through the MCP loan tools. Web and Telegram applications both appear in the portal.

## CI/CD with Jenkins

Jenkins runs behind the `ci` Compose profile and expects a local Git repository at `/workspace/novabank` with the project at its root on branch `main`.

```powershell
git init -b main
git add .
git commit -m "Initial NovaBank project"
docker compose --profile ci up -d --build jenkins
```

Open http://localhost:8085 and sign in with `JENKINS_ADMIN_ID` and `JENKINS_ADMIN_PASSWORD` from `.env`. The bootstrap script at `platform/ci/jenkins/bootstrap.groovy`:

- creates the admin user and configures global credentials (`groq-api-key`, `telegram-token`, `discord-token`);
- registers the `novabank-delivery` pipeline job pointing to `file:///workspace/novabank`, branch `*/main`, pipeline script `Jenkinsfile`.

The pipeline builds all seven Maven artifacts, builds the Docker images and starts the stack with `docker compose up -d --wait`.

> Restart Jenkins after changing tokens in `.env` so the bootstrap credentials are refreshed. Local Git checkout is enabled for this single trusted local repository; do not reuse that setting on shared Jenkins controllers.

## Kubernetes Deployment

Kubernetes manifests are provided under `platform/k8s/` for the distributed core and assistant. All resources use namespace `novabank` and images named `novabank/<service>:1.0.0`.

```powershell
kubectl apply -f platform/k8s/namespace.yaml
kubectl apply -f platform/k8s/registry/
kubectl apply -f platform/k8s/customers/
kubectl apply -f platform/k8s/accounts/
kubectl apply -f platform/k8s/gateway/
kubectl -n novabank create secret generic assistant-secrets `
  --from-literal=GROQ_API_KEY=... `
  --from-literal=TELEGRAM_TOKEN=... `
  --from-literal=DISCORD_TOKEN=...
kubectl apply -f platform/k8s/assistant/deployment.yaml
```

Build and publish images from each module as needed:

```powershell
docker build -t novabank/<service>:1.0.0 services/<module>
```

The manifests cover `registry-service`, `customers-service`, `accounts-service`, `api-gateway` and the `assistant-service` deployment. Keycloak, Kafka, loans, notifications, the portal and databases are expected to be provided as external backing services. `platform/k8s/assistant-secret.yaml` is gitignored and should never be committed.

## Configuration Notes

- **Identity provider** — Keycloak imports `platform/iam/keycloak/novabank-realm.json` only when `iam-db` has no existing data. Run `docker compose down -v` to reset IAM, Kafka, loans and notifications volumes.
- **Customer and account storage** — `customers-service` and `accounts-service` use in-memory H2 databases; their state is not shared across replicas.
- **Loan and notification storage** — `loans-service` and `notifications-service` use file-backed H2 databases stored in named volumes `loans-data` and `notifications-data`.
- **Kafka** — Single-node KRaft broker for local development; not intended as a production cluster.
- **Secrets** — Keep API keys and bot tokens in `.env` for local development and in Jenkins Credentials for CI.

---

<div align="center">

**NovaBank** — Distributed E-Banking Platform · Author: **Saad AIT SAIDOU-ALI**

</div>
