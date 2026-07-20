output "vpc_id" {
  description = "VPC ID"
  value       = module.networking.vpc_id
}

output "iot_endpoint" {
  description = "IoT Core endpoint"
  value       = module.iot.iot_endpoint
}

output "cognito_user_pool_id" {
  description = "Cognito User Pool ID"
  value       = module.cognito.user_pool_id
}

output "cognito_user_pool_client_id" {
  description = "Cognito User Pool Client ID"
  value       = module.cognito.user_pool_client_id
}

output "cognito_identity_pool_id" {
  description = "Cognito Identity Pool ID"
  value       = module.cognito.identity_pool_id
}

output "dynamodb_organizations_table" {
  description = "DynamoDB Organizations table name"
  value       = module.dynamodb.organizations_table_name
}

output "dynamodb_boats_table" {
  description = "DynamoDB Boats table name"
  value       = module.dynamodb.boats_table_name
}

output "dynamodb_trips_table" {
  description = "DynamoDB Trips table name"
  value       = module.dynamodb.trips_table_name
}

output "timestream_database" {
  description = "TimeStream database name"
  value       = module.timestream.database_name
}

output "timestream_table" {
  description = "TimeStream table name"
  value       = module.timestream.table_name
}

output "ecs_cluster_name" {
  description = "ECS cluster name"
  value       = var.deploy_ecs_service ? module.ecs[0].cluster_name : null
}

output "ecs_service_name" {
  description = "ECS service name"
  value       = var.deploy_ecs_service ? module.ecs[0].service_name : null
}

output "ecr_repository_url" {
  description = "ECR repository URL"
  value       = var.deploy_ecs_service ? module.ecs[0].ecr_repository_url : null
}

output "load_balancer_dns" {
  description = "Application Load Balancer DNS name"
  value       = var.deploy_ecs_service ? module.ecs[0].load_balancer_dns : null
}

output "local_dev_credentials_secret_arn" {
  description = "Secrets Manager ARN for local dev credentials"
  value       = var.environment == "dev" ? module.local_dev[0].local_dev_credentials_secret_arn : null
}

output "local_processor_cert_secret_name" {
  description = "Secrets Manager name for local processor IoT certificate"
  value       = var.environment == "dev" ? module.local_dev[0].local_processor_cert_secret_name : null
}
