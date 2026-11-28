# ResolveNow — AWS EC2 & Terraform Cloud Deployment Guide

This guide provides step-by-step instructions for deploying the **ResolveNow Microservices Platform** to the cloud on **AWS (EC2 / Terraform IaC)** and creating a live public deployment URL for project evaluations and grading reviews.

---

## Architecture in Cloud Deployment

```text
Internet / Evaluator / Browser / Postman
                  │
                  ▼
         [AWS Security Group]
   (Port 9080: Gateway | Port 9000: Eureka | Port 22: SSH)
                  │
                  ▼
         [AWS EC2 Instance (Ubuntu 24.04)]
         [Docker Engine + Docker Compose]
                  │
  ┌───────────────┼────────────────────────────────┐
  │               ▼                                │
  │    ┌────────────────────┐                      │
  │    │ resolvenow-gateway │ (:9080)              │
  │    └─────────┬──────────┘                      │
  │              │                                 │
  │              ▼                                 │
  │    ┌────────────────────┐                      │
  │    │    eurekaServer    │ (:9000)              │
  │    └─────────┬──────────┘                      │
  │              │                                 │
  │  ┌───────────┼──────────────┬───────────────┐  │
  │  ▼           ▼              ▼               ▼  │
  │ [Auth]  [Complaint x2] [Assignment] [Notification]
  │  │           │              │               │  │
  │  └───────────┼──────────────┴───────────────┘  │
  │              ▼                                 │
  │      [PostgreSQL 18 Container]                 │
  └────────────────────────────────────────────────┘
```

---

## Method 1: Automated Deployment via Terraform (IaC)

This method automates the entire AWS cloud provisioning, security group creation, Docker installation, and microservices startup using **Infrastructure as Code (IaC)**.

### 1.1 Prerequisites
1. **Terraform CLI**: Installed on your local machine (`winget install Hashicorp.Terraform` or from [terraform.io](https://developer.hashicorp.com/terraform/downloads)).
2. **AWS CLI**: Installed and configured (`aws configure` with your Access Key and Secret Key).
3. **AWS Account**: Default VPC available in region `ap-south-1` (Mumbai) or `us-east-1` (N. Virginia).

---

### 1.2 Terraform Configuration Files

Create a directory named `terraform/` in the project root containing the following 3 files:

#### `terraform/main.tf`
```hcl
terraform {
  required_version = ">= 1.5.0"
  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 5.0"
    }
  }
}

provider "aws" {
  region = var.aws_region
}

# Fetch latest Ubuntu 24.04 AMI
data "aws_ami" "ubuntu" {
  most_recent = true
  owners      = ["099720109477"] # Canonical

  filter {
    name   = "name"
    values = ["ubuntu/images/hvm-ssd-gp3/ubuntu-noble-24.04-amd64-server-*"]
  }

  filter {
    name   = "virtualization-type"
    values = ["hvm"]
  }
}

# Default VPC & Subnet
data "aws_vpc" "default" {
  default = true
}

# Security Group allowing HTTP, Gateway, Eureka, and SSH
resource "aws_security_group" "resolvenow_sg" {
  name        = "resolvenow-sg"
  description = "Security group for ResolveNow Microservices Platform"
  vpc_id      = data.aws_vpc.default.id

  ingress {
    description = "SSH access"
    from_port   = 22
    to_port     = 22
    protocol    = "tcp"
    cidr_blocks = ["0.0.0.0/0"]
  }

  ingress {
    description = "API Gateway Public Port"
    from_port   = 9080
    to_port     = 9080
    protocol    = "tcp"
    cidr_blocks = ["0.0.0.0/0"]
  }

  ingress {
    description = "Eureka Registry Dashboard"
    from_port   = 9000
    to_port     = 9000
    protocol    = "tcp"
    cidr_blocks = ["0.0.0.0/0"]
  }

  egress {
    from_port        = 0
    to_port          = 0
    protocol         = "-1"
    cidr_blocks      = ["0.0.0.0/0"]
    ipv6_cidr_blocks = ["::/0"]
  }

  tags = {
    Name = "resolvenow-security-group"
  }
}

# EC2 Instance
resource "aws_instance" "resolvenow" {
  ami                         = data.aws_ami.ubuntu.id
  instance_type               = var.instance_type
  vpc_security_group_ids      = [aws_security_group.resolvenow_sg.id]
  associate_public_ip_address = true
  key_name                    = var.key_name != "" ? var.key_name : null

  root_block_device {
    volume_size           = 25
    volume_type           = "gp3"
    delete_on_termination = true
  }

  user_data = <<-EOF
              #!/bin/bash
              set -e

              # 1. Update & install Docker
              apt-get update -y
              apt-get install -y ca-certificates curl gnupg git maven openjdk-21-jdk
              install -m 0755 -d /etc/apt/keyrings
              curl -fsSL https://download.docker.com/linux/ubuntu/gpg | gpg --dearmor -o /etc/apt/keyrings/docker.gpg
              chmod a+r /etc/apt/keyrings/docker.gpg

              echo "deb [arch="$(dpkg --print-architecture)" signed-by=/etc/apt/keyrings/docker.gpg] https://download.docker.com/linux/ubuntu "$(. /etc/os-release && echo "$VERSION_CODENAME")" stable" | tee /etc/apt/sources.list.d/docker.list > /dev/null

              apt-get update -y
              apt-get install -y docker-ce docker-ce-cli containerd.io docker-buildx-plugin docker-compose-plugin

              systemctl enable docker
              systemctl start docker

              # Add swap space (4GB) to ensure smooth Maven packaging
              fallocate -l 4G /swapfile
              chmod 600 /swapfile
              mkswap /swapfile
              swapon /swapfile
              echo '/swapfile none swap sw 0 0' >> /etc/fstab

              # 2. Clone Git Repository
              cd /home/ubuntu
              git clone https://github.com/SaiNandhan06/ResolveNow.git
              cd ResolveNow

              # 3. Create .env file
              cat <<EOT > .env
              JWT_SECRET=${var.jwt_secret}
              INTERNAL_SERVICE_TOKEN=${var.internal_service_token}
              DB_PASSWORD=password
              SEED_USER_PASSWORD=password
              EOT

              # 4. Package WARs and launch containers
              mvn -q -DskipTests package
              docker compose up --build -d
              EOF

  tags = {
    Name        = "ResolveNow-Microservices-Host"
    Environment = "Production"
    Project     = "ResolveNow"
  }
}
```

#### `terraform/variables.tf`
```hcl
variable "aws_region" {
  description = "AWS region for deployment"
  type        = string
  default     = "ap-south-1" # Mumbai (or change to us-east-1)
}

variable "instance_type" {
  description = "EC2 instance type (t3.medium recommended for running 6 microservices + DB)"
  type        = string
  default     = "t3.medium"
}

variable "key_name" {
  description = "Optional EC2 Key Pair name for SSH access"
  type        = string
  default     = ""
}

variable "jwt_secret" {
  description = "JWT Secret for ResolveNow Auth"
  type        = string
  default     = "F2q8mV9xL3pR7wK1nD6sT0aB4cY5eHjU8iO2gN9zQxW6fA1kM3vP7rS5dL0bC4uE"
  sensitive   = true
}

variable "internal_service_token" {
  description = "Internal service token for Feign inter-service calls"
  type        = string
  default     = "K8mQ2vN7xR4pL9wT1aB6cD3eF5gH0jU8"
  sensitive   = true
}
```

#### `terraform/outputs.tf`
```hcl
output "ec2_public_ip" {
  description = "Public IP address of the deployed EC2 instance"
  value       = aws_instance.resolvenow.public_ip
}

output "api_gateway_url" {
  description = "Live Public Deployment URL for ResolveNow API Gateway"
  value       = "http://${aws_instance.resolvenow.public_ip}:9080"
}

output "eureka_dashboard_url" {
  description = "Live Eureka Service Discovery Dashboard URL"
  value       = "http://${aws_instance.resolvenow.public_ip}:9000"
}

output "health_check_url" {
  description = "Gateway Health check endpoint"
  value       = "http://${aws_instance.resolvenow.public_ip}:9080/actuator/health"
}
```

---

### 1.3 How to Run Terraform Deployment

From your local machine terminal:

```bash
cd terraform
terraform init
terraform plan
terraform apply -auto-approve
```

Once provisioning finishes, Terraform outputs your live URLs:
```text
Outputs:
api_gateway_url      = "http://13.233.104.22:9080"
eureka_dashboard_url = "http://13.233.104.22:9000"
ec2_public_ip        = "13.233.104.22"
```

*Wait 3–4 minutes for the EC2 startup script to clone the repository, package the services, and start Docker.*

To destroy and stop cloud charges when evaluation is complete:
```bash
terraform destroy -auto-approve
```

---

## Method 2: Manual AWS Console EC2 Deployment (Zero Terraform)

If you need to launch directly from the **AWS Management Console**:

### Step 2.1: Launch EC2 Instance
1. Sign in to AWS Console > **EC2** > **Launch Instance**.
2. **Name**: `ResolveNow-Server`
3. **AMI**: Ubuntu Server 24.04 LTS (HVM), SSD Volume Type (64-bit x86).
4. **Instance Type**: `t3.medium` (2 vCPU, 4 GiB Memory) or `t2.medium`.
5. **Key Pair**: Select an existing key pair or create one to download your `.pem` key.
6. **Network Settings**:
   * Auto-assign public IP: **Enable**.
   * Create Security Group: Allow SSH (Port 22), Custom TCP Port **9080** (Anywhere `0.0.0.0/0`), and Custom TCP Port **9000** (Anywhere `0.0.0.0/0`).
7. **Storage**: Configure 25 GiB gp3.
8. Click **Launch Instance**.

### Step 2.2: Connect via SSH
From your local terminal:
```bash
ssh -i "your-key.pem" ubuntu@<YOUR-EC2-PUBLIC-IP>
```

### Step 2.3: Install Docker, Maven & Java on EC2
Run these commands inside the EC2 terminal:
```bash
sudo apt update -y && sudo apt upgrade -y
sudo apt install -y ca-certificates curl gnupg git openjdk-21-jdk maven docker.io docker-compose-v2

# Start and enable Docker
sudo systemctl enable --now docker
sudo usermod -aG docker ubuntu
newgrp docker

# Add 4GB Swap Space (prevents memory exhaustion)
sudo fallocate -l 4G /swapfile
sudo chmod 600 /swapfile
sudo mkswap /swapfile
sudo swapon /swapfile
echo '/swapfile none swap sw 0 0' | sudo tee -a /etc/fstab
```

### Step 2.4: Clone & Deploy
```bash
git clone https://github.com/SaiNandhan06/ResolveNow.git
cd ResolveNow

# Create .env file
cat <<EOF > .env
JWT_SECRET=F2q8mV9xL3pR7wK1nD6sT0aB4cY5eHjU8iO2gN9zQxW6fA1kM3vP7rS5dL0bC4uE
INTERNAL_SERVICE_TOKEN=K8mQ2vN7xR4pL9wT1aB6cD3eF5gH0jU8
DB_PASSWORD=password
SEED_USER_PASSWORD=password
EOF

# Package all microservices
mvn -DskipTests package

# Launch all 8 containers
docker compose up -d
```

### Step 2.5: Verify
```bash
docker compose ps
```
Open in browser:
* **Eureka Registry**: `http://<YOUR-EC2-PUBLIC-IP>:9000`
* **API Gateway**: `http://<YOUR-EC2-PUBLIC-IP>:9080/actuator/health`

---

## Method 3: Emergency Instant Public URL via ngrok (Zero Cloud Fees)

If you are presenting locally and need a **live, accessible public URL** right now without deploying to AWS:

1. Ensure your local Docker containers are running (`docker compose ps`).
2. Run ngrok in PowerShell:
   ```powershell
   ngrok http 9080
   ```
3. Copy the generated forwarding URL (e.g., `https://a1b2-c3d4.ngrok-free.app`).
4. Share that URL with reviewers — all requests to `https://a1b2-c3d4.ngrok-free.app/api/...` route straight to your live Docker container stack!

---

## Review & Viva Submission Reference

| Item | Value |
| :--- | :--- |
| **GitHub Repository** | `https://github.com/SaiNandhan06/ResolveNow` |
| **API Gateway Public URL** | `http://<EC2-PUBLIC-IP>:9080` (or ngrok HTTPS URL) |
| **Service Registry (Eureka)** | `http://<EC2-PUBLIC-IP>:9000` |
| **Public Test Endpoint** | `POST http://<EC2-PUBLIC-IP>:9080/api/auth/login` |
| **Default Test Credentials** | `username: admin`, `password: password` |
| **PostgreSQL Port** | Host `5433` / Container internal `5432` |
