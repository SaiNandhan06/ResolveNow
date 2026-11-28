terraform {
  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 5.0"
    }
  }
  required_version = ">= 1.3.0"
}

provider "aws" {
  region = var.aws_region
}

# Security group — open ports 9080 (API Gateway) and 9000 (Eureka)
resource "aws_security_group" "resolvenow_sg" {
  name        = "resolvenow-sg"
  description = "Allow inbound traffic to ResolveNow microservices"

  ingress {
    description = "API Gateway"
    from_port   = 9080
    to_port     = 9080
    protocol    = "tcp"
    cidr_blocks = ["0.0.0.0/0"]
  }

  ingress {
    description = "Eureka Dashboard"
    from_port   = 9000
    to_port     = 9000
    protocol    = "tcp"
    cidr_blocks = ["0.0.0.0/0"]
  }

  ingress {
    description = "SSH"
    from_port   = 22
    to_port     = 22
    protocol    = "tcp"
    cidr_blocks = ["0.0.0.0/0"]
  }

  egress {
    from_port   = 0
    to_port     = 0
    protocol    = "-1"
    cidr_blocks = ["0.0.0.0/0"]
  }

  tags = {
    Name    = "resolvenow-sg"
    Project = "ResolveNow"
  }
}

# EC2 instance running Docker + docker compose
resource "aws_instance" "resolvenow" {
  ami                    = "ami-0c02fb55956c7d316" # Amazon Linux 2 (us-east-1)
  instance_type          = var.instance_type
  vpc_security_group_ids = [aws_security_group.resolvenow_sg.id]
  key_name               = var.key_name

  user_data = <<-EOF
    #!/bin/bash
    yum update -y
    yum install -y docker git
    systemctl start docker
    systemctl enable docker
    usermod -aG docker ec2-user

    # Install docker compose v2
    mkdir -p /usr/local/lib/docker/cli-plugins
    curl -SL https://github.com/docker/compose/releases/latest/download/docker-compose-linux-x86_64 \
      -o /usr/local/lib/docker/cli-plugins/docker-compose
    chmod +x /usr/local/lib/docker/cli-plugins/docker-compose

    # Clone and start the application
    git clone https://github.com/SaiNandhan06/ResolveNow.git /opt/resolvenow
    cd /opt/resolvenow

    # Set environment variables
    cat > .env <<ENVFILE
    JWT_SECRET=${var.jwt_secret}
    INTERNAL_SERVICE_TOKEN=${var.internal_service_token}
    SEED_USER_PASSWORD=${var.seed_user_password}
    DB_PASSWORD=${var.db_password}
    ENVFILE

    docker compose up --build -d
  EOF

  tags = {
    Name    = "resolvenow-app"
    Project = "ResolveNow"
  }
}
