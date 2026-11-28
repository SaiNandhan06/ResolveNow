output "public_ip" {
  description = "Public IP address of the ResolveNow EC2 instance"
  value       = aws_instance.resolvenow.public_ip
}

output "api_gateway_url" {
  description = "Base URL for the ResolveNow API Gateway"
  value       = "http://${aws_instance.resolvenow.public_ip}:9080"
}

output "eureka_dashboard_url" {
  description = "Eureka service registry dashboard"
  value       = "http://${aws_instance.resolvenow.public_ip}:9000"
}

output "deployment_note" {
  description = "Deployment instructions"
  value       = "Services take ~3-5 minutes to fully start after instance launch. Run 'terraform apply' to provision."
}
