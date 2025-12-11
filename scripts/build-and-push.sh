#!/bin/bash
set -e

# Configuration
AWS_REGION=${AWS_REGION:-us-east-1}
AWS_ACCOUNT_ID=${AWS_ACCOUNT_ID:-$(aws sts get-caller-identity --query Account --output text)}
ECR_REGISTRY="${AWS_ACCOUNT_ID}.dkr.ecr.${AWS_REGION}.amazonaws.com"
VERSION=${VERSION:-latest}

echo "QuickRide Docker Build and Push"
echo "================================"
echo "AWS Account: $AWS_ACCOUNT_ID"
echo "AWS Region: $AWS_REGION"
echo "ECR Registry: $ECR_REGISTRY"
echo "Version: $VERSION"
echo ""

# Login to ECR
echo "Logging in to ECR..."
aws ecr get-login-password --region $AWS_REGION | docker login --username AWS --password-stdin $ECR_REGISTRY

# Build and push each service
services=("api-gateway" "auth-service" "user-service" "ride-service" "matching-service" "pricing-service")

for service in "${services[@]}"; do
    echo ""
    echo "Building $service..."
    
    # Build Docker image
    docker build -t quickride/$service:$VERSION -f backend/$service/Dockerfile backend/
    
    # Tag for ECR
    docker tag quickride/$service:$VERSION $ECR_REGISTRY/quickride/$service:$VERSION
    
    # Push to ECR
    echo "Pushing $service to ECR..."
    docker push $ECR_REGISTRY/quickride/$service:$VERSION
    
    echo "✓ $service completed"
done

echo ""
echo "All services built and pushed successfully!"
echo ""
echo "Next steps:"
echo "1. Update Kubernetes manifests with image tags"
echo "2. Deploy to Kubernetes cluster"
