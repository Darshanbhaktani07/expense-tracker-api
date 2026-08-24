#!/bin/bash
# Pulls the latest image from ECR and (re)starts the container on this host.
# Set these as real values or export them before running, e.g.:
#   export ECR_REGISTRY=123456789012.dkr.ecr.ap-south-1.amazonaws.com
#   export DB_HOST=your-rds-endpoint.rds.amazonaws.com
#   ./run-container.sh

set -e

AWS_REGION="${AWS_REGION:-ap-south-1}"
ECR_REPOSITORY="${ECR_REPOSITORY:-expense-tracker-api}"
ECR_REGISTRY="${ECR_REGISTRY:?Set ECR_REGISTRY env var first}"

echo "Logging in to ECR..."
aws ecr get-login-password --region "$AWS_REGION" | docker login --username AWS --password-stdin "$ECR_REGISTRY"

echo "Pulling latest image..."
docker pull "$ECR_REGISTRY/$ECR_REPOSITORY:latest"

echo "Stopping old container (if running)..."
docker stop expense-api 2>/dev/null || true
docker rm expense-api 2>/dev/null || true

echo "Starting new container..."
docker run -d \
  --name expense-api \
  --restart unless-stopped \
  -p 8080:8080 \
  -e SPRING_PROFILES_ACTIVE=prod \
  -e DB_HOST="${DB_HOST:?Set DB_HOST env var}" \
  -e DB_NAME="${DB_NAME:-expensedb}" \
  -e DB_USERNAME="${DB_USERNAME:?Set DB_USERNAME env var}" \
  -e DB_PASSWORD="${DB_PASSWORD:?Set DB_PASSWORD env var}" \
  "$ECR_REGISTRY/$ECR_REPOSITORY:latest"

echo "Done. Check status with: docker ps"
echo "Check logs with: docker logs -f expense-api"
