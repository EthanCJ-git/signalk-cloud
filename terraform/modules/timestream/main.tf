resource "aws_timestreamwrite_database" "main" {
  database_name = replace("${var.name_prefix}-boatdata", "-", "_")

  tags = {
    Name = "${var.name_prefix}-timestream-db"
  }
}

resource "aws_timestreamwrite_table" "sensors" {
  database_name = aws_timestreamwrite_database.main.database_name
  table_name    = "sensors"

  retention_properties {
    memory_store_retention_period_in_hours  = var.memory_retention_hours
    magnetic_store_retention_period_in_days = var.magnetic_retention_days
  }

  magnetic_store_write_properties {
    enable_magnetic_store_writes = true
  }

  tags = {
    Name = "${var.name_prefix}-sensors-table"
  }
}
