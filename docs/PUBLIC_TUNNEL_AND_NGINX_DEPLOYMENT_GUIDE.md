# ResolveNow — Public Deployment & Tunneling Guide (ngrok, Cloudflare, Nginx)

This guide documents how to expose the **ResolveNow Microservices Platform** (running locally or in Docker) to the public internet using **ngrok**, **Cloudflare Tunnel**, or a production **Nginx Reverse Proxy**.

---

## Architecture Overview

```text
External Client / Reviewer / Postman
                   │
                   ▼ (HTTPS)
   ┌────────────────────────────────────────┐
   │ Public Ingress Option:                 │
   │ 1. ngrok (*.ngrok-free.dev)            │
   │ 2. Cloudflare Tunnel (*.trycloudflare) │
   │ 3. Nginx Reverse Proxy (Domain + SSL)  │
   └───────────────────┬────────────────────┘
                       │
                       ▼ (HTTP localhost:9080)
            [ResolveNow API Gateway]
                       │
       ┌───────────────┼───────────────┐
       ▼               ▼               ▼
 [Auth Service]  [Complaints]   [Assignments]
     (:8081)      (:8082/:8085)     (:8083)
```

---

## Method 1: ngrok (Quickest Live Public HTTPS URL)

**ngrok** creates a secure public HTTPS tunnel directly to your running Docker API Gateway on port `9080`.

### 1.1 Prerequisites
* Docker containers running (`docker compose ps` shows `apiGateway` Up on `9080`).
* Free ngrok account: [dashboard.ngrok.com/signup](https://dashboard.ngrok.com/signup).

### 1.2 Installation & Setup
Run in PowerShell:
```powershell
# 1. Install or update ngrok to latest version (>= 3.30.0 required)
winget install ngrok.ngrok
ngrok update

# 2. Add your free authtoken (get from https://dashboard.ngrok.com/get-started/your-authtoken)
ngrok config add-authtoken <YOUR_AUTHTOKEN>
```

### 1.3 Expose API Gateway
Run in PowerShell:
```powershell
ngrok http 9080
```

**Output:**
```text
Session Status                online
Account                       Your Name (Plan: Free)
Version                       3.39.13
Region                        India (in)
Web Interface                 http://127.0.0.1:4040
Forwarding                    https://crushed-hardcover-hamster.ngrok-free.dev -> http://localhost:9080
```

### 1.4 Important Tips for ngrok
* **Keep the terminal open:** If you close the terminal, the tunnel closes.
* **Inspect Live Requests:** Open `http://127.0.0.1:4040` in your browser to view incoming requests, headers, and responses in real time.
* **Bypass Warning Screen:** For browser tests, pass the header:
  `ngrok-skip-browser-warning: true`
  *(API calls via Postman or curl bypass this automatically).*

---

## Method 2: Cloudflare Tunnel (`cloudflared`) (Zero Signup / 100% Free)

Cloudflare Quick Tunnels provide a public HTTPS URL without requiring any account, login, or authtoken.

### 2.1 Installation
Run in PowerShell:
```powershell
winget install Cloudflare.cloudflared
```

### 2.2 Launch Quick Tunnel
```powershell
cloudflared tunnel --url http://localhost:9080
```

**Output:**
```text
2026-11-29T03:10:00Z INF +--------------------------------------------------------------------------------------------+
2026-11-29T03:10:00Z INF |  Your quick Tunnel has been created! Visit it at (it may take some time to be reachable):  |
2026-11-29T03:10:00Z INF |  https://resolvenow-demo.trycloudflare.com                                                  |
2026-11-29T03:10:00Z INF +--------------------------------------------------------------------------------------------+
```

Anyone worldwide can now access your API Gateway at `https://resolvenow-demo.trycloudflare.com`!

---

## Method 3: Production Nginx Reverse Proxy & SSL

For production or cloud deployments (e.g. on AWS EC2 or an on-premise server), **Nginx** handles custom domains, SSL termination, and security headers.

### 3.1 Nginx Configuration File (`nginx.conf`)

Save this file as `docker/nginx.conf`:

```nginx
events {
    worker_connections 1024;
}

http {
    upstream gateway {
        server apiGateway:9080;
    }

    upstream eureka {
        server eurekaServer:9000;
    }

    server {
        listen 80;
        server_name api.yourdomain.com;

        # Redirect HTTP to HTTPS in production
        # return 301 https://$host$request_uri;

        # API Gateway Route
        location /api/ {
            proxy_pass http://gateway;
            proxy_set_header Host $host;
            proxy_set_header X-Real-IP $remote_addr;
            proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
            proxy_set_header X-Forwarded-Proto $scheme;
            proxy_read_timeout 90;
            proxy_connect_timeout 90;
        }

        # Eureka Dashboard Route
        location /eureka/ {
            proxy_pass http://eureka;
            proxy_set_header Host $host;
            proxy_set_header X-Real-IP $remote_addr;
        }

        # Gateway Actuator Health
        location /actuator/ {
            proxy_pass http://gateway;
        }
    }
}
```

### 3.2 Add Nginx to `docker-compose.yml`

Add this block under `services:` in your `docker-compose.yml`:

```yaml
  nginx:
    image: nginx:alpine
    container_name: resolvenow-nginx
    ports:
      - "80:80"
      - "443:443"
    volumes:
      - ./docker/nginx.conf:/etc/nginx/nginx.conf:ro
    depends_on:
      - apiGateway
      - eurekaServer
```

---

## How to Test Endpoints Over Public URLs

Regardless of which tool you use (ngrok, Cloudflare, or Nginx), the endpoint path structure remains identical.

### 1. Customer Registration
* **Method:** `POST`
* **URL:** `https://<YOUR-PUBLIC-URL>/api/auth/register`
* **Header:** `Content-Type: application/json`
* **Body:**
  ```json
  {
    "username": "publicuser",
    "email": "publicuser@example.com",
    "password": "Password123!"
  }
  ```

### 2. User Login
* **Method:** `POST`
* **URL:** `https://<YOUR-PUBLIC-URL>/api/auth/login`
* **Header:** `Content-Type: application/json`
* **Body:**
  ```json
  {
    "username": "admin",
    "password": "password"
  }
  ```
* **Returns:** `accessToken` (save for Bearer auth).

### 3. Create a Complaint
* **Method:** `POST`
* **URL:** `https://<YOUR-PUBLIC-URL>/api/complaints`
* **Headers:**
  * `Authorization: Bearer <accessToken>`
  * `Content-Type: application/json`
* **Body:**
  ```json
  {
    "title": "Public test complaint",
    "description": "Testing via public ingress tunnel",
    "category": "BILLING"
  }
  ```

---

## Comparison Summary

| Feature | ngrok | Cloudflare Tunnel | Nginx Reverse Proxy |
| :--- | :---: | :---: | :---: |
| **Setup Time** | 2 minutes | 1 minute | 10 minutes |
| **Account Required?** | Yes (Free) | No (Anonymous quick tunnel) | No (Self-hosted) |
| **Inspect Web UI** | `http://127.0.0.1:4040` | Cloudflare Dashboard (if logged in) | Access Logs |
| **Custom Domain** | Paid plan / 1 free static | Yes (with Cloudflare DNS) | Yes (DNS A Record) |
| **Best For** | College reviews, live presentations, debugging | Instant zero-setup sharing | Production cloud deployment |
