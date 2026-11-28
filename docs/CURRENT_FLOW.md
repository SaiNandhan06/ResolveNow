# ResolveNow - Current flow

This document describes the implementation currently in the repository.

## Services

| Service | Port | Responsibility |
|---|---:|---|
| Eureka Server | 9000 | Service registry |
| API Gateway | 9080 | JWT validation, identity headers, routing |
| Auth Service | 8081 | Customer registration, login, seeded operational users |
| Complaint Service | 8082 | Complaint lifecycle and SLA escalation |
| Assignment Service | 8083 | Department routing, least-loaded agent selection |
| Notification Service | 8084 | User notifications and read state |

Each persistence service uses its own PostgreSQL database:
`authdb`, `complaintdb`, `assignmentdb`, and `notificationdb`.

## Create and assignment flow

1. A customer registers or logs in through the Gateway.
2. Auth Service issues a JWT containing the user ID, role, and department.
3. Gateway validates the JWT and injects `X-User-Id` and `X-User-Role`.
4. Complaint Service creates an `OPEN` complaint and calculates priority/SLA.
5. Complaint Service calls Assignment Service using Feign and an internal token.
6. Assignment Service maps category to department and selects the least-loaded enabled agent.
7. Assignment Service updates the complaint to `ASSIGNED`.
8. Notification Service stores messages for the customer and assigned agent.

## Lifecycle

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

- **Customer Complaint Submission:** `POST /api/complaints` creates ticket with status `OPEN` and SLA deadline.
- **Auto-Assignment:** Feign triggers `assignmentService`, setting status to `ASSIGNED`.
- **Customer Cancellation:** Customers can cancel an `OPEN` or `ASSIGNED` complaint using `DELETE /api/complaints/{id}`, which marks the ticket `CANCELLED` and closes the active assignment.
- **Agent Acceptance:** Assigned agents use `PUT /api/assignments/{assignmentId}/accept` (`ASSIGNED` → `IN_PROGRESS`).
- **Agent Resolution:** Assigned agents use `PUT /api/assignments/{assignmentId}/resolve` (`IN_PROGRESS` → `RESOLVED`).
- **Customer Closure:** Customers use `POST /api/complaints/{id}/close` after resolution (`RESOLVED` → `CLOSED`).
- **Customer Re-open (Dispute):** If an issue persists, customers can dispute and reopen a `RESOLVED` or `CLOSED` complaint using `POST /api/complaints/{id}/reopen`, resetting status to `ESCALATED` and re-assigning to a new agent.
- **CSAT Feedback:** After closure, customers rate resolution quality (1–5) and leave comments using `POST /api/complaints/{id}/feedback`. Ratings of 1 or 2 trigger an automated supervisor alert.
- **Manual Escalation:** Customers can manually escalate an active complaint with `PUT /api/complaints/{id}/escalate`.
- **SLA Auto-Escalation:** The background SLA scheduler escalates overdue active complaints automatically.
- **Notification Management:** Users view (`GET /api/notifications/my`), mark read (`PUT /api/notifications/{id}/read`), dismiss individually (`DELETE /api/notifications/{id}`), or clear all (`DELETE /api/notifications/my/all`).

## Security boundaries

- Public endpoints are registration and login only.
- Customers can create and access only their own complaints and notifications.
- Agents can access their assignment queue and act only on their own assignments.
- Assignment, notification creation, status callbacks, escalation callbacks, and agent lookup require `X-Internal-Token`.
- Gateway removes client-supplied identity/internal headers before forwarding verified values.
- Public registration always creates a `CUSTOMER`; operational users are seeded by Auth Service.

## Resilience and validation

- Feign fallbacks log downstream failures.
- Service APIs return structured errors for validation, authorization, missing records, downstream failures, and unexpected errors.
- Complaint status transitions are validated rather than accepting arbitrary strings.
- Unit tests cover complaint lifecycle rules, assignment balancing, notification ownership, and customer-only registration.
- H2 test databases isolate context tests from local PostgreSQL.

## Deployment

`docker-compose.yml` runs PostgreSQL, Eureka, all services, and two Complaint Service instances. Set
`JWT_SECRET` and `INTERNAL_SERVICE_TOKEN`, then run:

```text
docker compose up --build
```
