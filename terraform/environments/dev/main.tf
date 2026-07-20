terraform {
  backend "s3" {
    bucket         = "ethan-tfstate"
    key            = "signalk-cloud/dev/terraform.tfstate"
    region         = "us-east-2"
    encrypt        = true
    dynamodb_table = "terraform-locks"
  }
}

module "signalk_cloud" {
  source = "../../"

  project_name = "signalk-cloud"
  environment  = "dev"
  aws_region   = "us-east-1"

  vpc_cidr           = "10.0.0.0/16"
  availability_zones = ["us-east-1a", "us-east-1b"]

  ecs_cpu           = 256
  ecs_memory        = 512
  ecs_desired_count = 1

  timestream_memory_retention_hours  = 24
  timestream_magnetic_retention_days = 90

  deploy_ecs_service = var.deploy_ecs_service
  single_nat_gateway = var.single_nat_gateway

  tags = {
    Environment = "dev"
    Team        = "platform"
  }
}

output "all_outputs" {
  value = module.signalk_cloud
}
