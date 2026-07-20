provider "aws" {
  region = var.aws_region

  default_tags {
    tags = merge(var.tags, {
      Project     = var.project_name
      Environment = var.environment
      ManagedBy   = "terraform"
    })
  }
}

data "aws_caller_identity" "current" {}
data "aws_region" "current" {}

locals {
  name_prefix = "${var.project_name}-${var.environment}"
  account_id  = data.aws_caller_identity.current.account_id
  region      = data.aws_region.current.name
}

# Networking
module "networking" {
  source = "./modules/networking"

  name_prefix        = local.name_prefix
  vpc_cidr           = var.vpc_cidr
  availability_zones = var.availability_zones
  single_nat_gateway = var.single_nat_gateway
}

# IoT Core
module "iot" {
  source = "./modules/iot"

  name_prefix = local.name_prefix
  account_id  = local.account_id
  region      = local.region
}

# Cognito
module "cognito" {
  source = "./modules/cognito"

  name_prefix  = local.name_prefix
  domain_name  = var.domain_name
  iot_endpoint = module.iot.iot_endpoint
  account_id   = local.account_id
  region       = local.region
}

# DynamoDB
module "dynamodb" {
  source = "./modules/dynamodb"

  name_prefix = local.name_prefix
}

# TimeStream
module "timestream" {
  source = "./modules/timestream"

  name_prefix             = local.name_prefix
  memory_retention_hours  = var.timestream_memory_retention_hours
  magnetic_retention_days = var.timestream_magnetic_retention_days
}

# ECS (the deployed app itself - skip when running the app locally against real AWS infra)
module "ecs" {
  source = "./modules/ecs"
  count  = var.deploy_ecs_service ? 1 : 0

  name_prefix          = local.name_prefix
  vpc_id               = module.networking.vpc_id
  private_subnets      = module.networking.private_subnet_ids
  public_subnets       = module.networking.public_subnet_ids
  cpu                  = var.ecs_cpu
  memory               = var.ecs_memory
  desired_count        = var.ecs_desired_count
  iot_endpoint         = module.iot.iot_endpoint
  timestream_database  = module.timestream.database_name
  timestream_table     = module.timestream.table_name
  dynamodb_table_arns  = module.dynamodb.table_arns
  iot_policy_arn       = module.iot.processor_policy_arn
  account_id           = local.account_id
  region               = local.region
  cognito_user_pool_id = module.cognito.user_pool_id
  cognito_client_id    = module.cognito.user_pool_client_id
}

# Monitoring (dashboards/alarms only watch the ECS service, so gate it the same way)
module "monitoring" {
  source = "./modules/monitoring"
  count  = var.deploy_ecs_service ? 1 : 0

  name_prefix         = local.name_prefix
  ecs_cluster_name    = module.ecs[0].cluster_name
  ecs_service_name    = module.ecs[0].service_name
  timestream_database = module.timestream.database_name
}

# Local Development Resources (only for dev environment)
module "local_dev" {
  source = "./modules/local-dev"
  count  = var.environment == "dev" ? 1 : 0

  name_prefix = local.name_prefix
  account_id  = local.account_id
  region      = local.region
}
