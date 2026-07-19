output "local_dev_user_name" {
  description = "IAM user name for local development"
  value       = aws_iam_user.local_dev.name
}

output "local_dev_credentials_secret_arn" {
  description = "Secrets Manager ARN for local dev credentials"
  value       = aws_secretsmanager_secret.local_dev_credentials.arn
}

output "local_processor_cert_secret_arn" {
  description = "Secrets Manager ARN for local processor IoT certificate"
  value       = aws_secretsmanager_secret.local_processor_cert.arn
}

output "local_processor_cert_secret_name" {
  description = "Secrets Manager name for local processor IoT certificate"
  value       = aws_secretsmanager_secret.local_processor_cert.name
}
