output "organizations_table_name" {
  description = "Organizations table name"
  value       = aws_dynamodb_table.organizations.name
}

output "organizations_table_arn" {
  description = "Organizations table ARN"
  value       = aws_dynamodb_table.organizations.arn
}

output "organization_members_table_name" {
  description = "Organization members table name"
  value       = aws_dynamodb_table.organization_members.name
}

output "organization_members_table_arn" {
  description = "Organization members table ARN"
  value       = aws_dynamodb_table.organization_members.arn
}

output "boats_table_name" {
  description = "Boats table name"
  value       = aws_dynamodb_table.boats.name
}

output "boats_table_arn" {
  description = "Boats table ARN"
  value       = aws_dynamodb_table.boats.arn
}

output "trips_table_name" {
  description = "Trips table name"
  value       = aws_dynamodb_table.trips.name
}

output "trips_table_arn" {
  description = "Trips table ARN"
  value       = aws_dynamodb_table.trips.arn
}

output "table_arns" {
  description = "All DynamoDB table ARNs"
  value = [
    aws_dynamodb_table.organizations.arn,
    aws_dynamodb_table.organization_members.arn,
    aws_dynamodb_table.boats.arn,
    aws_dynamodb_table.trips.arn
  ]
}
