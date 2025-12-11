# QuickRide Kubernetes Deployment

This directory contains Kubernetes manifests for deploying QuickRide microservices to EKS.

## Prerequisites

- EKS cluster running (deployed via Terraform)
- kubectl configured to access the cluster
- Docker images built and pushed to ECR
- AWS CLI configured

## Architecture

### Services

- **api-gateway**: Entry point for all client requests (LoadBalancer)
- **auth-service**: Authentication and JWT management (ClusterIP)
- **user-service**: User profile management (ClusterIP)
- **ride-service**: Ride lifecycle management (ClusterIP)
- **matching-service**: Driver-rider matching (ClusterIP)
- **pricing-service**: ML-based fare calculation (ClusterIP)

### Configuration

- **namespace.yaml**: Creates the `quickride` namespace
- **configmap.yaml**: Non-sensitive configuration (database hosts, ports)
- **secrets.yaml**: Sensitive data (passwords, API keys, JWT secret)
- **hpa.yaml**: Horizontal Pod Autoscalers for auto-scaling

## Deployment Steps

### 1. Build and Push Docker Images

From the project root:

```bash
# Set environment variables
export AWS_REGION=us-east-1
export AWS_ACCOUNT_ID=$(aws sts get-caller-identity --query Account --output text)

# Build and push all services
chmod +x scripts/build-and-push.sh
./scripts/build-and-push.sh
```

This will:
- Build Docker images for all services
- Tag them for ECR
- Push to ECR repositories

### 2. Update Secrets

**IMPORTANT**: Update `secrets.yaml` with production values before deploying!

```yaml
stringData:
  MYSQL_USERNAME: "your-db-username"
  MYSQL_PASSWORD: "your-strong-password"
  JWT_SECRET: "your-jwt-secret-min-256-bits"
  MAPBOX_API_KEY: "your-mapbox-api-key"
```

For production, use AWS Secrets Manager or sealed-secrets:

```bash
# Using AWS Secrets Manager
kubectl create secret generic quickride-secrets \
  --from-literal=MYSQL_USERNAME=$(aws secretsmanager get-secret-value --secret-id quickride/db/username --query SecretString --output text) \
  --from-literal=MYSQL_PASSWORD=$(aws secretsmanager get-secret-value --secret-id quickride/db/password --query SecretString --output text) \
  --namespace quickride
```

### 3. Update ConfigMap

Update `configmap.yaml` with actual endpoints from Terraform outputs:

```bash
# Get Terraform outputs
cd infrastructure/terraform
terraform output

# Update configmap.yaml with:
# - RDS endpoint
# - Redis endpoint
# - Kafka bootstrap brokers
```

### 4. Deploy to Kubernetes

```bash
# Deploy all services
chmod +x scripts/deploy-k8s.sh
./scripts/deploy-k8s.sh
```

Or manually:

```bash
# Create namespace
kubectl apply -f infrastructure/kubernetes/namespace.yaml

# Apply configuration
kubectl apply -f infrastructure/kubernetes/configmap.yaml
kubectl apply -f infrastructure/kubernetes/secrets.yaml

# Deploy services
kubectl apply -f infrastructure/kubernetes/api-gateway-deployment.yaml
kubectl apply -f infrastructure/kubernetes/auth-service-deployment.yaml
kubectl apply -f infrastructure/kubernetes/user-service-deployment.yaml
kubectl apply -f infrastructure/kubernetes/ride-service-deployment.yaml
kubectl apply -f infrastructure/kubernetes/matching-service-deployment.yaml
kubectl apply -f infrastructure/kubernetes/pricing-service-deployment.yaml

# Apply HPA
kubectl apply -f infrastructure/kubernetes/hpa.yaml
```

### 5. Verify Deployment

```bash
# Check all resources
kubectl get all -n quickride

# Check pods
kubectl get pods -n quickride

# Check services
kubectl get services -n quickride

# Check HPA
kubectl get hpa -n quickride

# View logs
kubectl logs -f deployment/api-gateway -n quickride
```

### 6. Get API Gateway URL

```bash
# Get LoadBalancer URL
kubectl get service api-gateway -n quickride

# Or use this command
kubectl get service api-gateway -n quickride -o jsonpath='{.status.loadBalancer.ingress[0].hostname}'
```

## Updating Services

### Update Single Service

```bash
# Build and push new version
docker build -t quickride/api-gateway:v1.2.0 -f backend/api-gateway/Dockerfile backend/
docker tag quickride/api-gateway:v1.2.0 $ECR_REGISTRY/quickride/api-gateway:v1.2.0
docker push $ECR_REGISTRY/quickride/api-gateway:v1.2.0

# Update deployment
./scripts/update-deployment.sh api-gateway v1.2.0
```

### Rolling Update

```bash
# Update image
kubectl set image deployment/api-gateway api-gateway=<new-image> -n quickride

# Watch rollout
kubectl rollout status deployment/api-gateway -n quickride

# Rollback if needed
kubectl rollout undo deployment/api-gateway -n quickride
```

## Scaling

### Manual Scaling

```bash
# Scale specific service
kubectl scale deployment api-gateway --replicas=5 -n quickride
```

### Auto-Scaling (HPA)

HPA is configured to scale based on CPU and memory:

- **api-gateway**: 3-10 replicas, 70% CPU threshold
- **auth-service**: 2-8 replicas, 70% CPU threshold
- **ride-service**: 3-12 replicas, 70% CPU threshold
- **matching-service**: 3-10 replicas, 70% CPU threshold
- **user-service**: 2-8 replicas, 70% CPU threshold
- **pricing-service**: 2-8 replicas, 70% CPU threshold

View HPA status:

```bash
kubectl get hpa -n quickride
kubectl describe hpa api-gateway-hpa -n quickride
```

## Monitoring

### View Logs

```bash
# Tail logs for a service
kubectl logs -f deployment/api-gateway -n quickride

# View logs from all pods
kubectl logs -l app=api-gateway -n quickride --tail=100

# View logs from specific pod
kubectl logs <pod-name> -n quickride
```

### Check Health

```bash
# Port forward to check health endpoint
kubectl port-forward deployment/api-gateway 8080:8080 -n quickride

# In another terminal
curl http://localhost:8080/actuator/health
```

### Resource Usage

```bash
# View resource usage
kubectl top pods -n quickride
kubectl top nodes
```

## Troubleshooting

### Pods Not Starting

```bash
# Describe pod to see events
kubectl describe pod <pod-name> -n quickride

# Check logs
kubectl logs <pod-name> -n quickride

# Check if image exists in ECR
aws ecr describe-images --repository-name quickride/api-gateway --region us-east-1
```

### Service Not Accessible

```bash
# Check service endpoints
kubectl get endpoints -n quickride

# Check service
kubectl describe service api-gateway -n quickride

# Test internal connectivity
kubectl run test-pod --image=busybox -it --rm -n quickride -- wget -O- http://api-gateway:8080/actuator/health
```

### Database Connection Issues

```bash
# Check if pods can reach RDS
kubectl run test-pod --image=mysql:8.0 -it --rm -n quickride -- mysql -h <rds-endpoint> -u <username> -p

# Check security groups allow traffic from EKS nodes
```

### HPA Not Scaling

```bash
# Check metrics server is running
kubectl get deployment metrics-server -n kube-system

# Check HPA status
kubectl describe hpa api-gateway-hpa -n quickride

# View current metrics
kubectl get hpa -n quickride --watch
```

## Cleanup

### Delete All Resources

```bash
# Delete all resources in namespace
kubectl delete namespace quickride
```

### Delete Specific Service

```bash
kubectl delete deployment api-gateway -n quickride
kubectl delete service api-gateway -n quickride
kubectl delete hpa api-gateway-hpa -n quickride
```

## Security Best Practices

1. **Secrets Management**: Use AWS Secrets Manager or sealed-secrets for production
2. **RBAC**: Configure Role-Based Access Control for the namespace
3. **Network Policies**: Implement network policies to restrict pod-to-pod communication
4. **Pod Security**: Use Pod Security Standards (restricted profile)
5. **Image Scanning**: Enable ECR image scanning for vulnerabilities
6. **TLS**: Use cert-manager for automatic TLS certificate management

## Performance Tuning

### Resource Requests/Limits

Adjust based on actual usage:

```yaml
resources:
  requests:
    memory: "512Mi"
    cpu: "250m"
  limits:
    memory: "1Gi"
    cpu: "500m"
```

### JVM Tuning (Java Services)

Add JVM options to deployment:

```yaml
env:
- name: JAVA_OPTS
  value: "-Xms512m -Xmx1024m -XX:+UseG1GC"
```

### Connection Pooling

Tune database connection pools in application.properties:

```properties
spring.datasource.hikari.maximum-pool-size=20
spring.datasource.hikari.minimum-idle=5
```

## Support

For issues or questions, refer to the main project documentation or contact the DevOps team.
