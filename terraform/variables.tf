variable "project_name" {
  description = "Name of the project"
  type        = string
  default     = "signalk-cloud"
}

variable "environment" {
  description = "Environment name (dev, staging, prod)"
  type        = string
}

variable "aws_region" {
  description = "AWS region"
  type        = string
  default     = "us-east-1"
}

variable "vpc_cidr" {
  description = "CIDR block for VPC"
  type        = string
  default     = "10.0.0.0/16"
}

variable "availability_zones" {
  description = "Availability zones"
  type        = list(string)
  default     = ["us-east-1a", "us-east-1b"]
}

variable "single_nat_gateway" {
  description = "Use a single NAT Gateway for all private subnets instead of one per AZ. Cuts NAT cost roughly in half at the expense of cross-AZ resilience - fine for dev, not recommended for prod."
  type        = bool
  default     = false
}

variable "ecs_cpu" {
  description = "CPU units for ECS task"
  type        = number
  default     = 256
}

variable "ecs_memory" {
  description = "Memory for ECS task in MB"
  type        = number
  default     = 512
}

variable "ecs_desired_count" {
  description = "Desired number of ECS tasks"
  type        = number
  default     = 1
}

variable "deploy_ecs_service" {
  description = "Whether to deploy the ECS/Fargate service (ECR repo, ALB, task, monitoring). Set false to stand up all supporting AWS infra (networking, IoT, Cognito, DynamoDB) while running the app itself locally."
  type        = bool
  default     = true
}

variable "domain_name" {
  description = "Domain name for the application (optional)"
  type        = string
  default     = ""
}

variable "tags" {
  description = "Tags to apply to all resources"
  type        = map(string)
  default     = {}
}
