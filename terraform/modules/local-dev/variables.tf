variable "name_prefix" {
  description = "Prefix for resource names"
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

variable "developer_ips" {
  description = "List of developer IP addresses for security group access"
  type        = list(string)
  default     = []
}
