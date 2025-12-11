#!/bin/bash
set -e

echo "QuickRide Infrastructure Deployment"
echo "===================================="

# Check if terraform.tfvars exists
if [ ! -f "terraform.tfvars" ]; then
    echo "Error: terraform.tfvars not found!"
    echo "Please copy terraform.tfvars.example to terraform.tfvars and update with your values"
    exit 1
fi

# Initialize Terraform
echo "Initializing Terraform..."
terraform init

# Validate configuration
echo "Validating Terraform configuration..."
terraform validate

# Plan deployment
echo "Planning infrastructure deployment..."
terraform plan -out=tfplan

# Ask for confirmation
read -p "Do you want to apply this plan? (yes/no): " confirm
if [ "$confirm" != "yes" ]; then
    echo "Deployment cancelled"
    exit 0
fi

# Apply configuration
echo "Applying Terraform configuration..."
terraform apply tfplan

# Output important values
echo ""
echo "Deployment complete! Important outputs:"
terraform output

# Configure kubectl for EKS
echo ""
echo "Configuring kubectl for EKS cluster..."
aws eks update-kubeconfig --name $(terraform output -raw eks_cluster_name) --region $(terraform output -raw aws_region)

echo ""
echo "Infrastructure deployment complete!"
echo "Next steps:"
echo "1. Update Kubernetes secrets with actual database credentials"
echo "2. Build and push Docker images to ECR"
echo "3. Deploy microservices to Kubernetes"
