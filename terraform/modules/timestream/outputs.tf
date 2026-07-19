output "database_name" {
  description = "TimeStream database name"
  value       = aws_timestreamwrite_database.main.database_name
}

output "database_arn" {
  description = "TimeStream database ARN"
  value       = aws_timestreamwrite_database.main.arn
}

output "table_name" {
  description = "TimeStream table name"
  value       = aws_timestreamwrite_table.sensors.table_name
}

output "table_arn" {
  description = "TimeStream table ARN"
  value       = aws_timestreamwrite_table.sensors.arn
}
