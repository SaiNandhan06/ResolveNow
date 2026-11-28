# ResolveNow — Live Endpoint Test Results

> All endpoints tested live against `http://localhost:9080` with Docker running.  
> Date: 2026-11-29

---

## ✅ Working Endpoints Summary

| # | Service | Method | URL | Role | Status |
|---|---|---|---|---|---|
| 1 | Auth | POST | `/api/auth/register` | Public | ✅ WORKS |
| 2 | Auth | POST | `/api/auth/login` | Public | ✅ WORKS |
| 3 | Complaint | POST | `/api/complaints` | CUSTOMER | ✅ WORKS |
| 4 | Complaint | GET | `/api/complaints/my` | CUSTOMER | ✅ WORKS |
| 5 | Complaint | GET | `/api/complaints/{id}` | ANY | ✅ WORKS |
| 6 | Complaint | PUT | `/api/complaints/{id}/escalate` | CUSTOMER | ✅ WORKS |
| 7 | Complaint | POST | `/api/complaints/{id}/close` | CUSTOMER | ✅ WORKS |
| 8 | Complaint | POST | `/api/complaints/{id}/reopen` | CUSTOMER | ✅ WORKS |
| 9 | Complaint | DELETE | `/api/complaints/{id}` | CUSTOMER | ✅ WORKS |
| 10 | Complaint | POST | `/api/complaints/{id}/feedback` | CUSTOMER | ✅ WORKS |
| 11 | Complaint | GET | `/api/complaints/{id}/feedback` | ANY | ✅ WORKS |
| 12 | Assignment | GET | `/api/assignments/my` | AGENT | ✅ WORKS |
| 13 | Assignment | GET | `/api/assignments/my/history` | AGENT | ✅ WORKS |
| 14 | Assignment | GET | `/api/assignments/{complaintId}` | ANY | ✅ WORKS |
| 15 | Assignment | PUT | `/api/assignments/{id}/accept` | AGENT | ✅ WORKS |
| 16 | Assignment | PUT | `/api/assignments/{id}/resolve` | AGENT | ✅ WORKS |
| 17 | Notification | GET | `/api/notifications/my` | ANY | ✅ WORKS |
| 18 | Notification | PUT | `/api/notifications/{id}/read` | ANY | ✅ WORKS |
| 19 | Notification | DELETE | `/api/notifications/{id}` | ANY | ✅ WORKS |
| 20 | Notification | DELETE | `/api/notifications/my/all` | ANY | ✅ WORKS |

**20 out of 20 endpoints tested → ALL WORKING ✅**

---

## 🔐 Seeded Users (Login Credentials)

> Password for ALL seeded users: **`password`**

| Username | Role | Department |
|---|---|---|
| `admin` | ADMIN | — |
| `supervisor-billing` | SUPERVISOR | BILLING |
| `supervisor-technical` | SUPERVISOR | TECHNICAL |
| `supervisor-hr` | SUPERVISOR | HR |
| `supervisor-logistics` | SUPERVISOR | LOGISTICS |
| `supervisor-general` | SUPERVISOR | GENERAL |
| `agent-billing-1` | AGENT | BILLING |
| `agent-billing-2` | AGENT | BILLING |
| `agent-technical-1` | AGENT | TECHNICAL |
| `agent-technical-2` | AGENT | TECHNICAL |
| `agent-hr-1` | AGENT | HR |
| `agent-hr-2` | AGENT | HR |
| `agent-logistics-1` | AGENT | LOGISTICS |
| `agent-logistics-2` | AGENT | LOGISTICS |
| `agent-general-1` | AGENT | GENERAL |
| `agent-general-2` | AGENT | GENERAL |

> Customers must register themselves via `POST /api/auth/register`

---

## 📋 Postman Testing Guide (Exact Steps)

> **Base URL:** `http://localhost:9080` (local) or your localtunnel URL  
> **Add header to ALL requests if using localtunnel:** `bypass-tunnel-reminder: true`

---

### STEP 1 — Register a Customer

```
Method:  POST
URL:     {{base}}/api/auth/register
Headers: Content-Type: application/json
Body (raw JSON):
{
  "username": "myuser",
  "password": "password",
  "email": "myuser@test.com",
  "role": "CUSTOMER"
}
Expected: 200 OK → { "userId": ..., "role": "CUSTOMER" }
```

---

### STEP 2 — Login (get your JWT token)

```
Method:  POST
URL:     {{base}}/api/auth/login
Headers: Content-Type: application/json
Body (raw JSON):
{
  "username": "myuser",
  "password": "password"
}
Expected: 200 OK → { "accessToken": "eyJ...", "role": "CUSTOMER", "userId": 18 }
```
> ⚡ Copy the `accessToken` value — paste it in the Authorization tab → Bearer Token for all requests below.

---

### STEP 3 — Create a Complaint (as CUSTOMER)

```
Method:  POST
URL:     {{base}}/api/complaints
Auth:    Bearer <customer_token>
Headers: Content-Type: application/json
Body (raw JSON):
{
  "title": "Payment deducted twice",
  "description": "My account was charged twice for order #12345.",
  "category": "BILLING",
  "priority": "HIGH"
}
Expected: 200 OK → { "complaintId": 1, "status": "OPEN", ... }
```
> Categories: `BILLING`, `TECHNICAL`, `HR`, `LOGISTICS`, `GENERAL`  
> Priorities: `LOW`, `MEDIUM`, `HIGH`, `CRITICAL`

---

### STEP 4 — View My Complaints (as CUSTOMER)

```
Method:  GET
URL:     {{base}}/api/complaints/my
Auth:    Bearer <customer_token>
Expected: 200 OK → [ { "complaintId": 1, "status": "ASSIGNED", ... } ]
```
> Status changes from OPEN → ASSIGNED almost instantly (auto-assignment runs in background)

---

### STEP 5 — Agent Login + View Queue

```
Method:  POST
URL:     {{base}}/api/auth/login
Body:    { "username": "agent-billing-1", "password": "password" }
Expected: 200 OK → { "accessToken": "eyJ...", "role": "AGENT" }
```

```
Method:  GET
URL:     {{base}}/api/assignments/my
Auth:    Bearer <agent_token>
Expected: 200 OK → [ { "assignmentId": 1, "complaintId": 1, "status": "ASSIGNED" } ]
```

---

### STEP 6 — Agent Accepts Ticket (→ IN_PROGRESS)

```
Method:  PUT
URL:     {{base}}/api/assignments/1/accept
Auth:    Bearer <agent_token>
Body:    (none)
Expected: 200 OK (empty body)
```
> Complaint status automatically updates to IN_PROGRESS

---

### STEP 7 — Agent Resolves Ticket (→ RESOLVED)

```
Method:  PUT
URL:     {{base}}/api/assignments/1/resolve
Auth:    Bearer <agent_token>
Body:    (none)
Expected: 200 OK (empty body)
```
> Complaint status automatically updates to RESOLVED

---

### STEP 8 — Customer Closes Complaint (→ CLOSED)

```
Method:  POST
URL:     {{base}}/api/complaints/1/close
Auth:    Bearer <customer_token>
Body:    (none)
Expected: 200 OK → { "complaintId": 1, "status": "CLOSED", ... }
```

---

### STEP 9 — Customer Submits CSAT Feedback (after CLOSED)

```
Method:  POST
URL:     {{base}}/api/complaints/1/feedback
Auth:    Bearer <customer_token>
Headers: Content-Type: application/json
Body (raw JSON):
{
  "rating": 5,
  "comments": "Great service, resolved quickly!"
}
Expected: 201 Created → { "rating": 5, "comments": "...", "complaintId": 1 }
```
> Rating must be 1–5. If rating is 1 or 2, a supervisor alert is auto-triggered.

---

### STEP 10 — View Feedback

```
Method:  GET
URL:     {{base}}/api/complaints/1/feedback
Auth:    Bearer <customer_token>
Expected: 200 OK → { "rating": 5, "comments": "Great service..." }
```

---

### STEP 11 — Customer Escalates Complaint

```
Method:  PUT
URL:     {{base}}/api/complaints/1/escalate
Auth:    Bearer <customer_token>
Body:    (none)
Expected: 200 OK → { "status": "ESCALATED", "escalationCount": 1 }
```
> Only works if complaint is in OPEN/ASSIGNED/IN_PROGRESS status

---

### STEP 12 — Customer Reopens a RESOLVED/CLOSED Complaint

```
Method:  POST
URL:     {{base}}/api/complaints/1/reopen
Auth:    Bearer <customer_token>
Headers: Content-Type: application/json
Body (raw JSON):
{
  "reason": "Refund amount not credited to my bank account"
}
Expected: 200 OK → { "status": "ESCALATED", "escalationCount": 1, "resolutionNotes": "[REOPENED]: Refund amount..." }
```

---

### STEP 13 — Customer Cancels an OPEN/ASSIGNED Complaint

```
Method:  DELETE
URL:     {{base}}/api/complaints/1
Auth:    Bearer <customer_token>
Body:    (none)
Expected: 204 No Content
```
> Only works if status is OPEN or ASSIGNED

---

### STEP 14 — View Notifications

```
Method:  GET
URL:     {{base}}/api/notifications/my
Auth:    Bearer <any_token>
Expected: 200 OK → [ { "notificationId": 5, "message": "...", "read": false } ]
```

---

### STEP 15 — Mark Notification as Read

```
Method:  PUT
URL:     {{base}}/api/notifications/5/read
Auth:    Bearer <any_token>
Body:    (none)
Expected: 200 OK
```
> Replace `5` with the actual `notificationId` from Step 14

---

### STEP 16 — Delete Single Notification

```
Method:  DELETE
URL:     {{base}}/api/notifications/5
Auth:    Bearer <any_token>
Body:    (none)
Expected: 204 No Content
```

---

### STEP 17 — Clear All Notifications

```
Method:  DELETE
URL:     {{base}}/api/notifications/my/all
Auth:    Bearer <any_token>
Body:    (none)
Expected: 204 No Content
```

---

### STEP 18 — Agent View History (Resolved Tickets)

```
Method:  GET
URL:     {{base}}/api/assignments/my/history
Auth:    Bearer <agent_token>
Expected: 200 OK → [ { "assignmentId": 1, "status": "RESOLVED", ... } ]
```

---

### STEP 19 — View Assignment by Complaint ID

```
Method:  GET
URL:     {{base}}/api/assignments/1
Auth:    Bearer <any_token>
Expected: 200 OK → { "assignmentId": 1, "assignedTo": 3, "status": "RESOLVED" }
```

---

## ⚠️ Endpoints That Do NOT Exist (Common Mistakes)

| ❌ Wrong URL | ✅ Correct URL |
|---|---|
| `GET /api/complaints` | Use `GET /api/complaints/my` (customer) |
| `GET /api/assignments` | Use `GET /api/assignments/my` (agent) |
| `PUT /api/assignments/{id}/status` | Use `/accept` or `/resolve` separately |

---

## 🔄 Complete End-to-End Lifecycle

```
Register customer → Login → Create complaint
       ↓
Agent logs in → GET /assignments/my → PUT /accept → PUT /resolve
       ↓
Customer → POST /close → POST /feedback (rating 1-5)
       ↓
(Optional) Customer → POST /reopen  → Complaint becomes ESCALATED, reassigned
(Optional) Customer → DELETE /{id}  → Cancel if OPEN/ASSIGNED
```
