# Get IoT endpoint
data "aws_iot_endpoint" "main" {
  endpoint_type = "iot:Data-ATS"
}

# Thing Type for boats
resource "aws_iot_thing_type" "boat" {
  name = "${var.name_prefix}-boat"

  properties {
    description = "SignalK boat device"
  }
}

# Policy for boats (attached during fleet provisioning)
resource "aws_iot_policy" "boat" {
  name = "${var.name_prefix}-boat-policy"

  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Effect   = "Allow"
        Action   = "iot:Connect"
        Resource = "arn:aws:iot:${var.region}:${var.account_id}:client/$${iot:Connection.Thing.ThingName}"
      },
      {
        Effect   = "Allow"
        Action   = "iot:Publish"
        Resource = "arn:aws:iot:${var.region}:${var.account_id}:topic/boats/$${iot:Connection.Thing.ThingName}/raw/*"
      },
      {
        Effect   = "Allow"
        Action   = "iot:Subscribe"
        Resource = "arn:aws:iot:${var.region}:${var.account_id}:topicfilter/boats/$${iot:Connection.Thing.ThingName}/commands/*"
      },
      {
        Effect   = "Allow"
        Action   = "iot:Receive"
        Resource = "arn:aws:iot:${var.region}:${var.account_id}:topic/boats/$${iot:Connection.Thing.ThingName}/commands/*"
      }
    ]
  })
}

# Policy for backend processor service
resource "aws_iot_policy" "processor" {
  name = "${var.name_prefix}-processor-policy"

  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Effect   = "Allow"
        Action   = "iot:Connect"
        Resource = "arn:aws:iot:${var.region}:${var.account_id}:client/${var.name_prefix}-processor-*"
      },
      {
        Effect = "Allow"
        Action = [
          "iot:Subscribe"
        ]
        Resource = "arn:aws:iot:${var.region}:${var.account_id}:topicfilter/boats/+/raw/*"
      },
      {
        Effect = "Allow"
        Action = [
          "iot:Receive"
        ]
        Resource = "arn:aws:iot:${var.region}:${var.account_id}:topic/boats/+/raw/*"
      },
      {
        Effect = "Allow"
        Action = [
          "iot:Publish"
        ]
        Resource = "arn:aws:iot:${var.region}:${var.account_id}:topic/boats/+/live/*"
      }
    ]
  })
}

# Certificate for processor service
resource "aws_iot_certificate" "processor" {
  active = true
}

resource "aws_iot_policy_attachment" "processor" {
  policy = aws_iot_policy.processor.name
  target = aws_iot_certificate.processor.arn
}

# Store certificate in Secrets Manager
resource "aws_secretsmanager_secret" "iot_processor_cert" {
  name        = "${var.name_prefix}/iot/processor-certificate"
  description = "IoT certificate for processor service"
}

resource "aws_secretsmanager_secret_version" "iot_processor_cert" {
  secret_id = aws_secretsmanager_secret.iot_processor_cert.id
  secret_string = jsonencode({
    certificate_pem = aws_iot_certificate.processor.certificate_pem
    private_key     = aws_iot_certificate.processor.private_key
    public_key      = aws_iot_certificate.processor.public_key
  })
}

# Fleet provisioning template
resource "aws_iot_provisioning_template" "boat" {
  name                  = "${var.name_prefix}-boat-provisioning"
  description           = "Fleet provisioning template for boats"
  provisioning_role_arn = aws_iam_role.fleet_provisioning.arn
  enabled               = true

  template_body = jsonencode({
    Parameters = {
      SerialNumber = { Type = "String" }
      BoatId       = { Type = "String" }
      TenantId     = { Type = "String" }
      BoatName     = { Type = "String" }
    }
    Resources = {
      thing = {
        Type = "AWS::IoT::Thing"
        Properties = {
          ThingName = { Ref = "BoatId" }
          ThingTypeName = aws_iot_thing_type.boat.name
          AttributePayload = {
            serialNumber = { Ref = "SerialNumber" }
            tenantId     = { Ref = "TenantId" }
            boatName     = { Ref = "BoatName" }
          }
        }
      }
      certificate = {
        Type = "AWS::IoT::Certificate"
        Properties = {
          CertificateId = { Ref = "AWS::IoT::Certificate::Id" }
          Status        = "ACTIVE"
        }
      }
      policy = {
        Type = "AWS::IoT::Policy"
        Properties = {
          PolicyName = aws_iot_policy.boat.name
        }
      }
    }
  })
}

# IAM role for fleet provisioning
resource "aws_iam_role" "fleet_provisioning" {
  name = "${var.name_prefix}-fleet-provisioning-role"

  assume_role_policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Effect = "Allow"
        Principal = {
          Service = "iot.amazonaws.com"
        }
        Action = "sts:AssumeRole"
      }
    ]
  })
}

resource "aws_iam_role_policy" "fleet_provisioning" {
  name = "${var.name_prefix}-fleet-provisioning-policy"
  role = aws_iam_role.fleet_provisioning.id

  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Effect = "Allow"
        Action = [
          "iot:CreateThing",
          "iot:DescribeThing",
          "iot:UpdateThing",
          "iot:CreateCertificateFromCsr",
          "iot:RegisterCertificate",
          "iot:AttachPolicy",
          "iot:AttachThingPrincipal"
        ]
        Resource = "*"
      }
    ]
  })
}
