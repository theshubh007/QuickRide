#!/bin/bash
set -e

echo "QuickRide Auto-Scaling Setup"
echo "============================="
echo ""

# Check kubectl is configured
if ! kubectl cluster-info &> /dev/null; then
    echo "Error: kubectl is not configured or cluster is not accessible"
    exit 1
fi

# Install metrics server if not already installed
echo "Checking metrics server..."
if ! kubectl get deployment metrics-server -n kube-system &> /dev/null; then
    echo "Installing metrics server..."
    kubectl apply -f https://github.com/kubernetes-sigs/metrics-server/releases/latest/download/components.yaml
    
    # Wait for metrics server to be ready
    echo "Waiting for metrics server to be ready..."
    kubectl wait --for=condition=available --timeout=300s deployment/metrics-server -n kube-system
else
    echo "✓ Metrics server already installed"
fi

# Deploy cluster autoscaler
echo ""
echo "Deploying cluster autoscaler..."
kubectl apply -f infrastructure/kubernetes/cluster-autoscaler.yaml

# Wait for cluster autoscaler to be ready
echo "Waiting for cluster autoscaler to be ready..."
kubectl wait --for=condition=available --timeout=300s deployment/cluster-autoscaler -n kube-system

# Deploy HPA configurations
echo ""
echo "Deploying Horizontal Pod Autoscalers..."
kubectl apply -f infrastructure/kubernetes/hpa.yaml

echo ""
echo "Auto-scaling setup complete!"
echo ""
echo "Verify cluster autoscaler:"
echo "  kubectl logs -f deployment/cluster-autoscaler -n kube-system"
echo ""
echo "Check HPA status:"
echo "  kubectl get hpa -n quickride"
echo ""
echo "Monitor scaling events:"
echo "  kubectl get events -n quickride --sort-by='.lastTimestamp'"
