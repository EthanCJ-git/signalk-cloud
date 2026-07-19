variable "name_prefix" {
  description = "Prefix for resource names"
  type        = string
}

variable "vpc_id" {
  description = "VPC ID"
  type        = string
}

variable "private_subnets" {
  description = "Private subnet IDs"
  type        = list(string)
}

variable "public_subnets" {
  description = "Public subnet IDs"
  type        = list(string)
}

variable "cpu" {
  description = "CPU units for task"
  type        = number
}

variable "memory" {
  description = "Memory for task in MB"
  type        = number
}

variable "desired_count" {
  description = "Desired number of tasks"
  type        = number
}

variable "iot_endpoint" {
  description = "IoT Core endpoint"
  type        = string
}

variable "timestream_database" {
  description = "TimeStream database name"
  type        = string
}

variable "timestream_table" {
  description = "TimeStream table name"
  type        = string
}

variable "dynamodb_table_arns" {
  description = "DynamoDB table ARNs"
  type        = list(string)
}

variable "iot_policy_arn" {
  description = "IoT policy ARN for processor"
  type        = string
}

variable "account_id" {
  description = "AWS account ID"
  type        = string
}

variable "region" {
  description = "AWS region"
  type        = string
}

variable "cognito_user_pool_id" {
  description = "Cognito User Pool ID, for JWT issuer validation"
  type        = string
}

variable "cognito_client_id" {
  description = "Cognito User Pool web client ID, for JWT audience validation"
  type        = string
}
