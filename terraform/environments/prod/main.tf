terraform {
  backend "s3" {
    bucket         = "your-terraform-state-bucket"
    key            = "signalk-cloud/prod/terraform.tfstate"
    region         = "us-east-1"
    encrypt        = true
    dynamodb_table = "terraform-locks"
  }
}

module "signalk_cloud" {
  source = "../../"

  project_name = "signalk-cloud"
  environment  = "prod"
  aws_region   = "us-east-1"

  vpc_cidr           = "10.1.0.0/16"
  availability_zones = ["us-east-1a", "us-east-1b", "us-east-1c"]

  ecs_cpu           = 512
  ecs_memory        = 1024
  ecs_desired_count = 2

  timestream_memory_retention_hours  = 24
  timestream_magnetic_retention_days = 365

  domain_name = "signalk.yourdomain.com"

  tags = {
    Environment = "prod"
    Team        = "platform"
  }
}

output "all_outputs" {
  value = module.signalk_cloud
}
