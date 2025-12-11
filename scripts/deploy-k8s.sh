#!/bin/bash
set -e

# Configuration
AWS_REGION=${AWS_REGION:-us-east-1}
AWS_ACCOUNT_ID=${AWS_ACCOUNT_ID:-$(aws sts get-caller-identity --query Account --output text)}
NAMESPACE=${NAMESPACE:-quickride}

echo "QuickRide Kubernetes Deployment"
echo "================================"
echo "AWS Account: $AWS_ACCOUNT_ID"
echo "AWS Region: $AWS_REGION"
echo "Namespace: $NAMESPACE"
echo ""

# Check kubectl is configured
if ! kubectl cluster-info &> /dev/null; then
    echo "Error: kubectl is not configured or cluster is not accessible"
    echo "Run: aws eks update-kubeconfig --name quickride-eks --region $AWS_REGION"
    exit 1
fi

# Update image references in deployment files
echo "Updating image references in deployment files..."
cd infrastructure/kubernetes

# Create temporary directory for processed files
mkdir -p .tmp

for file in *-deployment.yaml; do
    sed "s|<AWS_ACCOUNT_ID>|$AWS_ACCOUNT_ID|g; s|<AWS_REGION>|$AWS_REGION|g" $file > .tmp/$file
done

# Create namespace
echo "Creating namespace..."
kubectl apply -f namespace.yaml

# Apply ConfigMap and Secrets
echo "Applying ConfigMap and Secrets..."
kubectl apply -f configmap.yaml
kubectl apply -f secrets.yaml

# Deploy services
echo "Deploying microservices..."
kubectl apply -f .tmp/api-gateway-deployment.yaml
kubectl apply -f .tmp/auth-service-deployment.yaml
kubectl apply -f .tmp/user-service-deployment.yaml
kubectl apply -f .tmp/ride-service-deployment.yaml
kubectl apply -f .tmp/matching-service-deployment.yaml
kubectl apply -f .tmp/pricing-service-deployment.yaml

# Apply HPA
echo "Applying Horizontal Pod Autoscalers..."
kubectl apply -f hpa.yaml

# Clean up temporary files
rm -rf .tmp

echo ""
echo "Deployment initiated!"
echo ""
echo "Check deployment status:"
echo "  kubectl get pods -n $NAMESPACE"
echo "  kubectl get services -n $NAMESPACE"
echo "  kubectl get hpa -n $NAMESPACE"
echo ""
echo "Watch rollout status:"
echo "  kubectl rollout status deployment/api-gateway -n $NAMESPACE"
echo ""
echo "Get API Gateway LoadBalancer URL:"
echo "  kubectl get service api-gateway -n $NAMESPACE -o jsonpath='{.status.loadBalancer.ingress[0].hostname}'"
