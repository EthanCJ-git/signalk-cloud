# Organizations table
resource "aws_dynamodb_table" "organizations" {
  name         = "${var.name_prefix}-organizations"
  billing_mode = "PAY_PER_REQUEST"
  hash_key     = "tenantId"

  attribute {
    name = "tenantId"
    type = "S"
  }

  attribute {
    name = "billingCustomerId"
    type = "S"
  }

  global_secondary_index {
    name            = "BillingCustomerIndex"
    hash_key        = "billingCustomerId"
    projection_type = "ALL"
  }

  point_in_time_recovery {
    enabled = true
  }

  tags = {
    Name = "${var.name_prefix}-organizations"
  }
}

# Organization members table
resource "aws_dynamodb_table" "organization_members" {
  name         = "${var.name_prefix}-organization-members"
  billing_mode = "PAY_PER_REQUEST"
  hash_key     = "tenantId"
  range_key    = "userId"

  attribute {
    name = "tenantId"
    type = "S"
  }

  attribute {
    name = "userId"
    type = "S"
  }

  global_secondary_index {
    name            = "UserIndex"
    hash_key        = "userId"
    projection_type = "ALL"
  }

  point_in_time_recovery {
    enabled = true
  }

  tags = {
    Name = "${var.name_prefix}-organization-members"
  }
}

# Boats table
resource "aws_dynamodb_table" "boats" {
  name         = "${var.name_prefix}-boats"
  billing_mode = "PAY_PER_REQUEST"
  hash_key     = "boatId"

  attribute {
    name = "boatId"
    type = "S"
  }

  attribute {
    name = "tenantId"
    type = "S"
  }

  attribute {
    name = "iotThingName"
    type = "S"
  }

  global_secondary_index {
    name            = "TenantIndex"
    hash_key        = "tenantId"
    projection_type = "ALL"
  }

  global_secondary_index {
    name            = "ThingNameIndex"
    hash_key        = "iotThingName"
    projection_type = "ALL"
  }

  point_in_time_recovery {
    enabled = true
  }

  tags = {
    Name = "${var.name_prefix}-boats"
  }
}

# Trips table
resource "aws_dynamodb_table" "trips" {
  name         = "${var.name_prefix}-trips"
  billing_mode = "PAY_PER_REQUEST"
  hash_key     = "tripId"

  attribute {
    name = "tripId"
    type = "S"
  }

  attribute {
    name = "boatId"
    type = "S"
  }

  global_secondary_index {
    name            = "BoatIndex"
    hash_key        = "boatId"
    projection_type = "ALL"
  }

  point_in_time_recovery {
    enabled = true
  }

  tags = {
    Name = "${var.name_prefix}-trips"
  }
}
