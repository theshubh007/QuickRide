#!/bin/bash
set -e

# Configuration
SERVICE=$1
VERSION=${2:-latest}
NAMESPACE=${NAMESPACE:-quickride}

if [ -z "$SERVICE" ]; then
    echo "Usage: ./update-deployment.sh <service-name> [version]"
    echo "Example: ./update-deployment.sh api-gateway v1.2.3"
    echo ""
    echo "Available services:"
    echo "  - api-gateway"
    echo "  - auth-service"
    echo "  - user-service"
    echo "  - ride-service"
    echo "  - matching-service"
    echo "  - pricing-service"
    exit 1
fi

AWS_REGION=${AWS_REGION:-us-east-1}
AWS_ACCOUNT_ID=${AWS_ACCOUNT_ID:-$(aws sts get-caller-identity --query Account --output text)}
ECR_REGISTRY="${AWS_ACCOUNT_ID}.dkr.ecr.${AWS_REGION}.amazonaws.com"
IMAGE="$ECR_REGISTRY/quickride/$SERVICE:$VERSION"

echo "Updating $SERVICE to version $VERSION"
echo "Image: $IMAGE"
echo ""

# Update the deployment
kubectl set image deployment/$SERVICE $SERVICE=$IMAGE -n $NAMESPACE

# Watch the rollout
echo "Watching rollout status..."
kubectl rollout status deployment/$SERVICE -n $NAMESPACE

echo ""
echo "Deployment updated successfully!"
echo ""
echo "Check pods:"
echo "  kubectl get pods -n $NAMESPACE -l app=$SERVICE"
