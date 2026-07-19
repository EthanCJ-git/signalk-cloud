# IAM User for local development
resource "aws_iam_user" "local_dev" {
  name = "${var.name_prefix}-local-dev"
  path = "/developers/"

  tags = {
    Name = "${var.name_prefix}-local-dev-user"
  }
}

resource "aws_iam_access_key" "local_dev" {
  user = aws_iam_user.local_dev.name
}

# Store credentials in Secrets Manager
resource "aws_secretsmanager_secret" "local_dev_credentials" {
  name        = "${var.name_prefix}/local-dev/credentials"
  description = "AWS credentials for local development"
}

resource "aws_secretsmanager_secret_version" "local_dev_credentials" {
  secret_id = aws_secretsmanager_secret.local_dev_credentials.id
  secret_string = jsonencode({
    access_key_id     = aws_iam_access_key.local_dev.id
    secret_access_key = aws_iam_access_key.local_dev.secret
  })
}

# IAM Policy for local development
resource "aws_iam_user_policy" "local_dev" {
  name = "${var.name_prefix}-local-dev-policy"
  user = aws_iam_user.local_dev.name

  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      # DynamoDB access
      {
        Effect = "Allow"
        Action = [
          "dynamodb:GetItem",
          "dynamodb:PutItem",
          "dynamodb:UpdateItem",
          "dynamodb:DeleteItem",
          "dynamodb:Query",
          "dynamodb:Scan",
          "dynamodb:DescribeTable"
        ]
        Resource = [
          "arn:aws:dynamodb:${var.region}:${var.account_id}:table/${var.name_prefix}-*",
          "arn:aws:dynamodb:${var.region}:${var.account_id}:table/${var.name_prefix}-*/index/*"
        ]
      },
      # TimeStream access
      {
        Effect = "Allow"
        Action = [
          "timestream:WriteRecords",
          "timestream:DescribeEndpoints",
          "timestream:Select",
          "timestream:DescribeTable",
          "timestream:DescribeDatabase"
        ]
        Resource = "*"
      },
      # IoT access
      {
        Effect = "Allow"
        Action = [
          "iot:Connect",
          "iot:Publish",
          "iot:Subscribe",
          "iot:Receive",
          "iot:CreateThing",
          "iot:DeleteThing",
          "iot:DescribeThing",
          "iot:UpdateThing",
          "iot:ListThings",
          "iot:CreateKeysAndCertificate",
          "iot:DeleteCertificate",
          "iot:UpdateCertificate",
          "iot:DescribeCertificate",
          "iot:AttachPolicy",
          "iot:DetachPolicy",
          "iot:AttachThingPrincipal",
          "iot:DetachThingPrincipal",
          "iot:DescribeEndpoint"
        ]
        Resource = "*"
      },
      # Secrets Manager access (for IoT certs)
      {
        Effect = "Allow"
        Action = [
          "secretsmanager:GetSecretValue"
        ]
        Resource = "arn:aws:secretsmanager:${var.region}:${var.account_id}:secret:${var.name_prefix}/*"
      },
      # Cognito access (for testing auth)
      {
        Effect = "Allow"
        Action = [
          "cognito-idp:AdminCreateUser",
          "cognito-idp:AdminDeleteUser",
          "cognito-idp:AdminGetUser",
          "cognito-idp:AdminSetUserPassword",
          "cognito-idp:ListUsers"
        ]
        Resource = "arn:aws:cognito-idp:${var.region}:${var.account_id}:userpool/*"
      }
    ]
  })
}

# IoT certificate for local processor
resource "aws_iot_certificate" "local_processor" {
  active = true
}

# Attach processor policy to local certificate
resource "aws_iot_policy" "local_processor" {
  name = "${var.name_prefix}-local-processor-policy"

  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Effect   = "Allow"
        Action   = "iot:Connect"
        Resource = "arn:aws:iot:${var.region}:${var.account_id}:client/${var.name_prefix}-local-*"
      },
      {
        Effect   = "Allow"
        Action   = "iot:Subscribe"
        Resource = "arn:aws:iot:${var.region}:${var.account_id}:topicfilter/boats/+/raw/*"
      },
      {
        Effect   = "Allow"
        Action   = "iot:Receive"
        Resource = "arn:aws:iot:${var.region}:${var.account_id}:topic/boats/+/raw/*"
      },
      {
        Effect   = "Allow"
        Action   = "iot:Publish"
        Resource = "arn:aws:iot:${var.region}:${var.account_id}:topic/boats/+/live/*"
      }
    ]
  })
}

resource "aws_iot_policy_attachment" "local_processor" {
  policy = aws_iot_policy.local_processor.name
  target = aws_iot_certificate.local_processor.arn
}

# Store local processor certificate in Secrets Manager
resource "aws_secretsmanager_secret" "local_processor_cert" {
  name        = "${var.name_prefix}/local-dev/iot-certificate"
  description = "IoT certificate for local development processor"
}

resource "aws_secretsmanager_secret_version" "local_processor_cert" {
  secret_id = aws_secretsmanager_secret.local_processor_cert.id
  secret_string = jsonencode({
    certificate_pem = aws_iot_certificate.local_processor.certificate_pem
    private_key     = aws_iot_certificate.local_processor.private_key
    certificate_arn = aws_iot_certificate.local_processor.arn
  })
}
