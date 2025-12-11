# QuickRide Terraform Infrastructure

This directory contains Infrastructure as Code (IaC) for deploying QuickRide platform to AWS.

## Prerequisites

- Terraform >= 1.0
- AWS CLI configured with appropriate credentials
- kubectl installed
- An S3 bucket for Terraform state (update backend configuration in main.tf)

## Infrastructure Components

- **VPC**: Multi-AZ VPC with public, private, and database subnets
- **EKS Cluster**: Kubernetes cluster for microservices (v1.28)
- **RDS MySQL**: Multi-AZ MySQL database with read replica
- **ElastiCache Redis**: Redis cluster for caching
- **MSK Kafka**: Managed Kafka cluster for event streaming
- **ECR**: Container registries for Docker images
- **Security Groups**: Network security configurations

## Deployment Steps

### 1. Configure Variables

Copy the example variables file and update with your values:

```bash
cp terraform.tfvars.example terraform.tfvars
```

Edit `terraform.tfvars` and set:
- `db_username`: Database master username
- `db_password`: Strong database password
- `aws_region`: AWS region (default: us-east-1)
- `environment`: Environment name (default: production)

### 2. Deploy Infrastructure

Run the deployment script:

```bash
chmod +x deploy.sh
./deploy.sh
```

This will:
1. Initialize Terraform
2. Validate configuration
3. Create execution plan
4. Apply infrastructure changes (after confirmation)
5. Configure kubectl for EKS cluster

### 3. Verify Deployment

Check the outputs:

```bash
terraform output
```

Important outputs:
- `eks_cluster_endpoint`: EKS API endpoint
- `rds_endpoint`: Primary database endpoint
- `rds_replica_endpoint`: Read replica endpoint
- `redis_endpoint`: Redis cache endpoint
- `kafka_bootstrap_brokers`: Kafka broker addresses
- `ecr_repositories`: Docker image repository URLs

### 4. Configure kubectl

The deployment script automatically configures kubectl. Verify access:

```bash
kubectl get nodes
```

## Manual Deployment

If you prefer manual deployment:

```bash
# Initialize
terraform init

# Plan
terraform plan -out=tfplan

# Apply
terraform apply tfplan

# Configure kubectl
aws eks update-kubeconfig --name quickride-eks --region us-east-1
```

## Updating Infrastructure

To update existing infrastructure:

```bash
terraform plan
terraform apply
```

## Destroying Infrastructure

**WARNING**: This will destroy all resources and data!

```bash
chmod +x destroy.sh
./destroy.sh
```

## Cost Optimization

Current configuration is production-ready but can be expensive. For development:

- Reduce EKS node count (min_size = 1, desired_size = 1)
- Use smaller instance types (t3.medium instead of t3.large)
- Use single-AZ RDS (multi_az = false)
- Remove read replica
- Use smaller Kafka brokers

## Security Notes

- Database credentials are stored in Terraform state - use remote state with encryption
- Update security group rules based on your network requirements
- Enable AWS Secrets Manager for production credentials
- Rotate database passwords regularly
- Enable CloudTrail for audit logging

## Troubleshooting

### EKS Cluster Access Issues

```bash
aws eks update-kubeconfig --name quickride-eks --region us-east-1
kubectl config current-context
```

### RDS Connection Issues

Check security group rules allow traffic from EKS nodes:

```bash
terraform output vpc_id
aws ec2 describe-security-groups --filters "Name=vpc-id,Values=<vpc-id>"
```

### State Lock Issues

If Terraform state is locked:

```bash
terraform force-unlock <lock-id>
```

## Support

For issues or questions, refer to the main project documentation.
