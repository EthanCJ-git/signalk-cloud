# Any dev-specific variable overrides

variable "deploy_ecs_service" {
  description = "Whether to deploy the ECS/Fargate service (ECR repo, ALB, task, monitoring)."
  type        = bool
  default     = true
}

variable "single_nat_gateway" {
  description = "Use a single NAT Gateway for all private subnets instead of one per AZ."
  type        = bool
  default     = false
}
