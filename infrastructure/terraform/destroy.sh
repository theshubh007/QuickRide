#!/bin/bash
set -e

echo "QuickRide Infrastructure Destruction"
echo "====================================="
echo "WARNING: This will destroy all infrastructure resources!"
echo ""

# Ask for confirmation
read -p "Are you sure you want to destroy all resources? Type 'destroy' to confirm: " confirm
if [ "$confirm" != "destroy" ]; then
    echo "Destruction cancelled"
    exit 0
fi

# Plan destruction
echo "Planning infrastructure destruction..."
terraform plan -destroy -out=tfplan-destroy

# Final confirmation
read -p "Last chance! Type 'yes' to proceed with destruction: " final_confirm
if [ "$final_confirm" != "yes" ]; then
    echo "Destruction cancelled"
    exit 0
fi

# Destroy infrastructure
echo "Destroying infrastructure..."
terraform apply tfplan-destroy

echo ""
echo "Infrastructure destroyed successfully"
