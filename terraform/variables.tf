variable "aws_region" {
  description = "AWS region to deploy ResolveNow"
  type        = string
  default     = "us-east-1"
}

variable "instance_type" {
  description = "EC2 instance type (t3.medium recommended for 8 Docker containers)"
  type        = string
  default     = "t3.medium"
}

variable "key_name" {
  description = "Name of your AWS EC2 key pair for SSH access"
  type        = string
  default     = "resolvenow-key"
}

variable "jwt_secret" {
  description = "JWT signing secret (min 32 chars)"
  type        = string
  sensitive   = true
  default     = "myverylongsupersecretkeyforjwtthatisatleast32chars"
}

variable "internal_service_token" {
  description = "Internal Feign service-to-service auth token"
  type        = string
  sensitive   = true
  default     = "myinternaltokenseparatefromjwtsecretkey32chars"
}

variable "seed_user_password" {
  description = "Default password for seeded users"
  type        = string
  sensitive   = true
  default     = "password"
}

variable "db_password" {
  description = "PostgreSQL database password"
  type        = string
  sensitive   = true
  default     = "password"
}
