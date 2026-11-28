# ResolveNow

ResolveNow is a Spring Boot microservices service-desk platform. Customers create complaints, the system routes them to the least-loaded enabled agent, tracks lifecycle status, escalates SLA breaches, and stores notifications.

## 🌐 Live Deployment

| Resource | URL |
|---|---|
| **API Gateway (Public)** | https://eighty-swans-matter.loca.lt |
| **GitHub Repository** | https://github.com/SaiNandhan06/ResolveNow |
| **Eureka Dashboard (local)** | http://localhost:9000 |

> **Note:** The tunnel URL requires clicking "Continue" on first visit. All API calls go through the API Gateway — authenticate first via `POST /api/auth/login`.

## 🐳 Docker Deployment (Local)

```bash
# 1. Build all services
mvnw.cmd clean package -DskipTests

# 2. Start all containers
docker compose up --build
```

All 8 containers start automatically: PostgreSQL, Eureka, API Gateway, Auth, Complaint (×2), Assignment, Notification.

## Architecture

```text
Client -> API Gateway -> Eureka-discovered services
                         ├─ Auth Service -> authdb
                         ├─ Complaint Service -> complaintdb
                         ├─ Assignment Service -> assignmentdb
                         └─ Notification Service -> notificationdb
```

Services communicate synchronously with OpenFeign. Each business service owns its database; there are no cross-service foreign keys.

## Services

| Service | Port | Responsibility |
|---|---:|---|
| Eureka Server | 9000 | Service registry |
| API Gateway | 9080 | JWT validation and routing |
| Auth Service | 8081 | Registration, login, JWTs, seeded staff |
| Complaint Service | 8082 | Complaint lifecycle and SLA scheduler |
| Assignment Service | 8083 | Department routing and agent workload balancing |
| Notification Service | 8084 | Notification persistence and read state |

## Complaint lifecycle

```text
  OPEN ──▶ ASSIGNED ──▶ IN_PROGRESS ──▶ RESOLVED ──▶ CLOSED ──▶ [FEEDBACK]
    │          │                              │          │
    │          │                              └────┬─────┘
    │          │                                   │ (reopen)
    │          │                                   ▼
    │          └─────────────────────────────▶ ESCALATED ──▶ ASSIGNED
    │
    ▼ (cancel)
CANCELLED
```

Customers create, view, escalate, dispute/reopen, close, cancel, and submit CSAT feedback on their complaints. Agents can view their queue, accept, and resolve only their assignments. Users can view, mark read, dismiss, and bulk-clear notifications. Internal Feign callbacks require `X-Internal-Token`.

## Local setup

Requirements: JDK 21, Maven, PostgreSQL, and four databases:
`authdb`, `complaintdb`, `assignmentdb`, `notificationdb`.

Set:

```text
JWT_SECRET=<long shared signing secret>
DB_PASSWORD=password
INTERNAL_SERVICE_TOKEN=<internal service secret>
SEED_USER_PASSWORD=password
```

Then run:

```text
mvn test
mvn package
```

Start Eureka first, then Auth, Complaint, Assignment, Notification, and finally the Gateway. All external requests use `http://localhost:9080`.

## Docker deployment

The repository includes one multi-stage Dockerfile per service and a root `docker-compose.yml`. It starts PostgreSQL, Eureka, all services, and two Complaint Service instances:

```text
JWT_SECRET=<long shared signing secret>
INTERNAL_SERVICE_TOKEN=<internal service secret>
docker compose up --build
```

## Documentation

- [ARCHITECTURE.md](docs/ARCHITECTURE.md) - component and database design
- [CURRENT_FLOW.md](docs/CURRENT_FLOW.md) - implemented request flow and security boundaries
- [FEATURES_ROADMAP.md](docs/FEATURES_ROADMAP.md) - future enhancements
- [PROJECT_CONTEXT.md](docs/PROJECT_CONTEXT.md) - conventions and continuation notes
- [ResolveNowTesting.md](docs/ResolveNowTesting.md) - API walkthrough
- [MANUAL_TESTING_GUIDE.md](docs/MANUAL_TESTING_GUIDE.md) - clone, Eclipse, Docker, environment, and complete manual test procedure
- [PUBLIC_TUNNEL_AND_NGINX_DEPLOYMENT_GUIDE.md](docs/PUBLIC_TUNNEL_AND_NGINX_DEPLOYMENT_GUIDE.md) - Public ingress via ngrok, Cloudflare Tunnel, and Nginx reverse proxy
- [AWS_TERRAFORM_DEPLOYMENT_GUIDE.md](docs/AWS_TERRAFORM_DEPLOYMENT_GUIDE.md) - AWS EC2 manual setup, Terraform IaC automated deployment, and live public URL generation

## Testing

The Maven suite includes service context tests isolated on H2 plus unit tests for complaint lifecycle rules, assignment balancing, notification ownership, and customer-only registration.
