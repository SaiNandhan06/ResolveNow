# ResolveNow — Deployment Report

## Project Info

| Item | Details |
|---|---|
| **Project Name** | ResolveNow |
| **Type** | Spring Boot Microservices (SOA) |
| **GitHub** | https://github.com/SaiNandhan06/ResolveNow |
| **Live API URL** | https://cool-friends-crash.loca.lt *(changes on restart — see Section 4)* |
| **Deployment Method** | Docker Compose (local) + LocalTunnel (public access) |
| **IaC** | Terraform files in `/terraform` folder (AWS EC2) |

---

## 1. Architecture

```
Client (Postman / Browser)
        │
        ▼
  API Gateway :9080  ◄── JWT validation on every request
        │
        ├──► Auth Service        :8081  ──► authdb (PostgreSQL)
        ├──► Complaint Service   :8082  ──► complaintdb (PostgreSQL)
        ├──► Complaint Service   :8085  ──► complaintdb (Load balanced, 2nd instance)
        ├──► Assignment Service  :8083  ──► assignmentdb (PostgreSQL)
        └──► Notification Service:8084  ──► notificationdb (PostgreSQL)
                │
        Eureka Server :9000  (service registry — all services register here)
```

**Inter-service communication:** OpenFeign (synchronous REST calls)  
**Database:** PostgreSQL (1 shared container, 4 separate databases)  
**Security:** JWT Bearer tokens validated at the Gateway layer

---

## 2. What Was Deployed (All Features)

### Core Features (Original)
| Feature | Endpoints |
|---|---|
| User Registration & Login | `POST /api/auth/register`, `POST /api/auth/login` |
| Raise a Complaint | `POST /api/complaints` |
| View Complaint | `GET /api/complaints/{id}`, `GET /api/complaints/my` |
| Auto-Assignment to Agent | Internal — triggered on complaint creation |
| Agent Work Queue | `GET /api/assignments/my` |
| Update Assignment Status | `PUT /api/assignments/{id}/status` |
| SLA Escalation (scheduler) | Auto-triggered by background job |
| Notifications | `GET /api/notifications/my` |

### New Features (Added for Review 2)
| Feature | Endpoint | HTTP Method |
|---|---|---|
| Cancel Complaint | `/api/complaints/{id}` | DELETE |
| Reopen / Dispute Complaint | `/api/complaints/{id}/reopen` | POST |
| Submit CSAT Feedback | `/api/complaints/{id}/feedback` | POST |
| View Feedback | `/api/complaints/{id}/feedback` | GET |
| Dismiss Notification | `/api/notifications/{id}` | DELETE |
| Clear All Notifications | `/api/notifications/my/all` | DELETE |

---

## 3. Docker Containers Running

| Container | Image | Port |
|---|---|---|
| postgres | postgres:15 | 5433 (host) |
| eurekaServer | custom | 9000 |
| authService | custom | 8081 |
| complaintService | custom | 8082 |
| complaintService2 | custom | 8085 |
| assignmentService | custom | 8083 |
| notificationService | custom | 8084 |
| apiGateway | custom | 9080 |

---

## 4. How to Restart Everything (Step-by-Step)

> Follow these steps every time you restart your laptop or close the terminals.

### Step 1 — Start Docker Desktop
Open **Docker Desktop** from the Start Menu. Wait until it shows **"Engine running"** (green icon in taskbar).

### Step 2 — Start all containers
Open **Command Prompt** at `C:\Users\sharv\Soa final project\ResolveNow` and run:
```cmd
docker compose up
```
> Use `docker compose up --build` only if you changed Java code and re-built `.war` files.

Wait ~60 seconds for all services to boot. You'll see Spring Boot startup logs.

### Step 3 — Verify (optional)
Open browser: **http://localhost:9000**  
You should see Eureka with 5 services: APIGATEWAY, AUTHSERVICE, COMPLAINTSERVICE (×2), ASSIGNMENTSERVICE, NOTIFICATIONSERVICE — all **UP**.

### Step 4 — Get a public URL
Open a **second Command Prompt** (keep the docker one running!) and run:
```cmd
npx localtunnel --port 9080
```
You'll get a URL like: `your url is: https://xxxx-xxxx-xxxx.loca.lt`

> When you visit the URL in a browser, enter your **public IP** shown on the page and click **Continue** to unlock it.

### Step 5 — Test in Postman
Use the base URL from Step 4 for all API calls. See Section 5 below.

### To Stop Everything
In the docker terminal, press `Ctrl+C`, then run:
```cmd
docker compose down
```

---

## 5. Postman Testing Guide (All Endpoints)

### 🔧 Setup — Add this header to EVERY request
```
bypass-tunnel-reminder: true
```
This prevents the localtunnel warning page from blocking API responses.

---

### 🔐 AUTH SERVICE

#### Register a new user
```
Method:  POST
URL:     https://bumpy-books-leave.loca.lt/api/auth/register
Headers: Content-Type: application/json
         bypass-tunnel-reminder: true
Body:
{
  "username": "newuser",
  "password": "password",
  "email": "newuser@test.com",
  "role": "CUSTOMER"
}
```

#### Login (get JWT token)
```
Method:  POST
URL:     https://bumpy-books-leave.loca.lt/api/auth/login
Headers: Content-Type: application/json
         bypass-tunnel-reminder: true
Body:
{
  "username": "admin",
  "password": "password"
}
Response: { "accessToken": "eyJ...", "role": "ADMIN", "userId": 1 }
```

> **Copy the `accessToken`** — use it as `Bearer <token>` in Authorization header for all requests below.

#### Seeded Users (ready to use)
| Username | Password | Role | Department |
|---|---|---|---|
| admin | password | ADMIN | — |
| supervisor1 | password | SUPERVISOR | BILLING |
| agent1 | password | AGENT | BILLING |
| agent2 | password | AGENT | TECHNICAL |
| customer1 | password | CUSTOMER | — |

---

### 📋 COMPLAINT SERVICE

#### Create a complaint (as CUSTOMER)
```
Method:  POST
URL:     https://bumpy-books-leave.loca.lt/api/complaints
Headers: Authorization: Bearer <customer_token>
         Content-Type: application/json
         bypass-tunnel-reminder: true
Body:
{
  "title": "Payment deducted twice",
  "description": "My account was charged twice for the same order.",
  "category": "BILLING",
  "priority": "HIGH"
}
```

#### View my complaints (as CUSTOMER)
```
Method:  GET
URL:     https://bumpy-books-leave.loca.lt/api/complaints/my
Headers: Authorization: Bearer <customer_token>
         bypass-tunnel-reminder: true
```

#### View single complaint (any role)
```
Method:  GET
URL:     https://bumpy-books-leave.loca.lt/api/complaints/1
Headers: Authorization: Bearer <token>
         bypass-tunnel-reminder: true
```

#### Cancel a complaint (CUSTOMER — only OPEN or ASSIGNED)
```
Method:  DELETE
URL:     https://bumpy-books-leave.loca.lt/api/complaints/1
Headers: Authorization: Bearer <customer_token>
         bypass-tunnel-reminder: true
```

#### Reopen / Dispute a complaint (CUSTOMER — only RESOLVED or CLOSED)
```
Method:  POST
URL:     https://bumpy-books-leave.loca.lt/api/complaints/1/reopen
Headers: Authorization: Bearer <customer_token>
         Content-Type: application/json
         bypass-tunnel-reminder: true
Body:
{
  "reason": "The refund was not credited to my account."
}
```

#### Submit CSAT Feedback (CUSTOMER — only after CLOSED)
```
Method:  POST
URL:     https://bumpy-books-leave.loca.lt/api/complaints/1/feedback
Headers: Authorization: Bearer <customer_token>
         Content-Type: application/json
         bypass-tunnel-reminder: true
Body:
{
  "rating": 4,
  "comments": "Issue was resolved but took too long."
}
```

#### View feedback (CUSTOMER sees own, AGENT/SUPERVISOR sees all)
```
Method:  GET
URL:     https://bumpy-books-leave.loca.lt/api/complaints/1/feedback
Headers: Authorization: Bearer <token>
         bypass-tunnel-reminder: true
```

#### Manually escalate complaint (CUSTOMER)
```
Method:  PUT
URL:     https://bumpy-books-leave.loca.lt/api/complaints/1/escalate
Headers: Authorization: Bearer <customer_token>
         bypass-tunnel-reminder: true
```

#### Close a complaint (CUSTOMER)
```
Method:  POST
URL:     https://bumpy-books-leave.loca.lt/api/complaints/1/close
Headers: Authorization: Bearer <customer_token>
         bypass-tunnel-reminder: true
```

---

### 🗂️ ASSIGNMENT SERVICE

#### View my assignments (AGENT)
```
Method:  GET
URL:     https://bumpy-books-leave.loca.lt/api/assignments/my
Headers: Authorization: Bearer <agent_token>
         bypass-tunnel-reminder: true
```

#### Update assignment status (AGENT)
```
Method:  PUT
URL:     https://bumpy-books-leave.loca.lt/api/assignments/1/status
Headers: Authorization: Bearer <agent_token>
         Content-Type: application/json
         bypass-tunnel-reminder: true
Body:
{
  "status": "IN_PROGRESS"
}
```
> Valid statuses: `IN_PROGRESS`, `RESOLVED`

#### View all assignments (SUPERVISOR/ADMIN)
```
Method:  GET
URL:     https://bumpy-books-leave.loca.lt/api/assignments
Headers: Authorization: Bearer <supervisor_token>
         bypass-tunnel-reminder: true
```

#### Enable/Disable an agent (SUPERVISOR/ADMIN)
```
Method:  PUT
URL:     https://bumpy-books-leave.loca.lt/api/assignments/agents/2/toggle
Headers: Authorization: Bearer <supervisor_token>
         bypass-tunnel-reminder: true
```

---

### 🔔 NOTIFICATION SERVICE

#### View my notifications
```
Method:  GET
URL:     https://bumpy-books-leave.loca.lt/api/notifications/my
Headers: Authorization: Bearer <token>
         bypass-tunnel-reminder: true
```

#### Mark notification as read
```
Method:  PUT
URL:     https://bumpy-books-leave.loca.lt/api/notifications/1/read
Headers: Authorization: Bearer <token>
         bypass-tunnel-reminder: true
```

#### Dismiss a single notification
```
Method:  DELETE
URL:     https://bumpy-books-leave.loca.lt/api/notifications/1
Headers: Authorization: Bearer <token>
         bypass-tunnel-reminder: true
```

#### Clear all notifications
```
Method:  DELETE
URL:     https://bumpy-books-leave.loca.lt/api/notifications/my/all
Headers: Authorization: Bearer <token>
         bypass-tunnel-reminder: true
```

---

## 6. Complete Workflow Demo (End-to-End)

> Follow this sequence to demonstrate the full complaint lifecycle.

```
1. POST /api/auth/login          → login as customer1       → copy token
2. POST /api/complaints          → raise a complaint         → note complaint ID
3. GET  /api/complaints/my       → customer sees their ticket
4. POST /api/auth/login          → login as agent1           → copy token
5. GET  /api/assignments/my      → agent sees the complaint assigned
6. PUT  /api/assignments/1/status { "status": "IN_PROGRESS" } → agent working
7. PUT  /api/assignments/1/status { "status": "RESOLVED" }    → agent resolves
8. POST /api/auth/login          → login as customer1 again  → copy token
9. POST /api/complaints/1/close  → customer closes ticket
10. POST /api/complaints/1/feedback { "rating": 5 }           → customer rates
11. GET  /api/notifications/my   → customer sees all events
```

---

## 7. Terraform / IaC

Terraform files are in `/terraform` folder:
- `main.tf` — AWS EC2 instance with Docker startup script
- `variables.tf` — configurable region, instance type, secrets
- `outputs.tf` — outputs the public IP and API Gateway URL

To deploy to AWS (requires AWS CLI configured):
```bash
cd terraform
terraform init
terraform apply
```

---

## 8. Docs Folder Structure

| File | Purpose |
|---|---|
| `DEPLOYMENT_REPORT.md` | This file — full deployment guide |
| `ARCHITECTURE.md` | System design and service relationships |
| `MANUAL_TESTING_GUIDE.md` | Detailed Postman testing scenarios |
| `CURRENT_FLOW.md` | Complaint lifecycle state machine |
| `PROBLEM_STATEMENT.md` | Original problem definition |
| `PROJECT_CONTEXT.md` | Project background and decisions |
| `TARGET_FLOW_AND_DATABASE.md` | DB schema and flow diagrams |
