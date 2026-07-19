output "iot_endpoint" {
  description = "IoT Core endpoint"
  value       = data.aws_iot_endpoint.main.endpoint_address
}

output "thing_type_name" {
  description = "IoT Thing Type name for boats"
  value       = aws_iot_thing_type.boat.name
}

output "boat_policy_name" {
  description = "IoT policy name for boats"
  value       = aws_iot_policy.boat.name
}

output "processor_policy_arn" {
  description = "IoT policy ARN for processor"
  value       = aws_iot_policy.processor.arn
}

output "processor_certificate_secret_arn" {
  description = "Secrets Manager ARN for processor certificate"
  value       = aws_secretsmanager_secret.iot_processor_cert.arn
}

output "provisioning_template_name" {
  description = "Fleet provisioning template name"
  value       = aws_iot_provisioning_template.boat.name
}
