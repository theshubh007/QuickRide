# QuickRide Auto-Scaling Configuration

This document describes the auto-scaling setup for QuickRide platform, including Horizontal Pod Autoscaler (HPA) for pods and Cluster Autoscaler for nodes.

## Overview

QuickRide uses a two-tier auto-scaling approach:

1. **Horizontal Pod Autoscaler (HPA)**: Scales pods based on CPU and memory utilization
2. **Cluster Autoscaler**: Scales EKS nodes when pods cannot be scheduled due to resource constraints

## Horizontal Pod Autoscaler (HPA)

### Configuration

All services are configured with HPA targeting 70% CPU utilization:

| Service | Min Replicas | Max Replicas | CPU Target | Memory Target |
|---------|--------------|--------------|------------|---------------|
| api-gateway | 3 | 10 | 70% | 80% |
| auth-service | 2 | 8 | 70% | 80% |
| user-service | 2 | 8 | 70% | 80% |
| ride-service | 3 | 12 | 70% | 80% |
| matching-service | 3 | 10 | 70% | 80% |
| pricing-service | 2 | 8 | 70% | 80% |

### Scaling Behavior

**Scale Up:**
- Immediate response (0 second stabilization window)
- Can scale up by 100% or add 2-3 pods per 30 seconds
- Uses the maximum of percentage or pod-based policies

**Scale Down:**
- 5-minute stabilization window to prevent flapping
- Can scale down by 50% per minute
- Conservative approach to maintain service availability

### Setup

```bash
# Deploy HPA configurations
kubectl apply -f infrastructure/kubernetes/hpa.yaml

# Verify HPA status
kubectl get hpa -n quickride

# Watch HPA in real-time
kubectl get hpa -n quickride --watch

# Describe specific HPA
kubectl describe hpa api-gateway-hpa -n quickride
```

### Monitoring HPA

```bash
# View current metrics
kubectl top pods -n quickride

# Check HPA events
kubectl get events -n quickride --field-selector involvedObject.kind=HorizontalPodAutoscaler

# View detailed HPA status
kubectl describe hpa -n quickride
```

## Cluster Autoscaler

### Configuration

The Cluster Autoscaler automatically adjusts the number of nodes in the EKS cluster based on:

- Pending pods that cannot be scheduled due to insufficient resources
- Node utilization (scales down underutilized nodes)

**Settings:**
- Cloud Provider: AWS
- Expander: least-waste (chooses node group that will have least idle CPU after scale-up)
- Auto-discovery: Uses ASG tags `k8s.io/cluster-autoscaler/enabled` and `k8s.io/cluster-autoscaler/quickride-eks`
- Balance similar node groups: Enabled
- Skip nodes with system pods: Disabled

### Node Group Configuration

From Terraform (EKS module):
- **Min Size**: 2 nodes
- **Desired Size**: 3 nodes
- **Max Size**: 10 nodes
- **Instance Type**: t3.large
- **Capacity Type**: ON_DEMAND

### Setup

```bash
# Run the setup script
chmod +x scripts/setup-autoscaling.sh
./scripts/setup-autoscaling.sh
```

Or manually:

```bash
# Install metrics server (required for HPA)
kubectl apply -f https://github.com/kubernetes-sigs/metrics-server/releases/latest/download/components.yaml

# Deploy cluster autoscaler
kubectl apply -f infrastructure/kubernetes/cluster-autoscaler.yaml

# Verify cluster autoscaler is running
kubectl get deployment cluster-autoscaler -n kube-system
```

### Monitoring Cluster Autoscaler

```bash
# View logs
kubectl logs -f deployment/cluster-autoscaler -n kube-system

# Check cluster autoscaler status
kubectl get configmap cluster-autoscaler-status -n kube-system -o yaml

# View scaling events
kubectl get events -n kube-system --field-selector involvedObject.name=cluster-autoscaler
```

## RDS Read Replica Scaling

The Terraform configuration includes an RDS read replica for database scaling:

- **Primary**: Multi-AZ RDS MySQL instance for writes
- **Read Replica**: Single-AZ replica for read operations

### Configuration

```hcl
# Primary database
resource "aws_db_instance" "quickride_db" {
  multi_az = true
  # ... other settings
}

# Read replica
resource "aws_db_instance" "quickride_db_replica" {
  replicate_source_db = aws_db_instance.quickride_db.identifier
  # ... other settings
}
```

### Application Configuration

Update application to use read replica for read operations:

```yaml
# In configmap.yaml
MYSQL_READ_HOST: "quickride-mysql-replica.xxx.rds.amazonaws.com"
MYSQL_WRITE_HOST: "quickride-mysql.xxx.rds.amazonaws.com"
```

```java
// In Spring Boot application
@Configuration
public class DataSourceConfig {
    @Bean
    @Primary
    public DataSource dataSource() {
        // Configure routing data source
        // Write operations -> primary
        // Read operations -> replica
    }
}
```

## Testing Auto-Scaling

### Test HPA

Generate load to trigger pod scaling:

```bash
# Port forward to API Gateway
kubectl port-forward service/api-gateway 8080:80 -n quickride

# Generate load (using Apache Bench)
ab -n 10000 -c 100 http://localhost:8080/actuator/health

# Watch HPA scale up
kubectl get hpa -n quickride --watch

# Watch pods being created
kubectl get pods -n quickride --watch
```

### Test Cluster Autoscaler

Create resource pressure to trigger node scaling:

```bash
# Create a deployment with high resource requests
kubectl create deployment load-test --image=nginx --replicas=20 -n quickride

# Set high resource requests
kubectl set resources deployment load-test -n quickride \
  --requests=cpu=1000m,memory=1Gi \
  --limits=cpu=2000m,memory=2Gi

# Watch cluster autoscaler logs
kubectl logs -f deployment/cluster-autoscaler -n kube-system

# Watch nodes being added
kubectl get nodes --watch

# Clean up
kubectl delete deployment load-test -n quickride
```

## Scaling Metrics

### Key Metrics to Monitor

1. **Pod Metrics**
   - CPU utilization per pod
   - Memory utilization per pod
   - Request rate per pod
   - Response time per pod

2. **HPA Metrics**
   - Current replicas vs desired replicas
   - Time to scale up/down
   - Scaling frequency

3. **Node Metrics**
   - Node CPU utilization
   - Node memory utilization
   - Number of nodes
   - Pending pods

4. **Database Metrics**
   - Primary database connections
   - Read replica lag
   - Query performance

### CloudWatch Dashboards

Create CloudWatch dashboards to monitor:

```bash
# EKS cluster metrics
aws cloudwatch get-metric-statistics \
  --namespace AWS/EKS \
  --metric-name cluster_failed_node_count \
  --dimensions Name=ClusterName,Value=quickride-eks \
  --start-time 2024-01-01T00:00:00Z \
  --end-time 2024-01-02T00:00:00Z \
  --period 3600 \
  --statistics Average
```

## Troubleshooting

### HPA Not Scaling

**Issue**: HPA shows "unknown" for metrics

```bash
# Check metrics server
kubectl get deployment metrics-server -n kube-system

# Check metrics server logs
kubectl logs -n kube-system deployment/metrics-server

# Verify metrics are available
kubectl top pods -n quickride
```

**Solution**: Ensure metrics server is installed and running

### Cluster Autoscaler Not Scaling

**Issue**: Nodes not being added despite pending pods

```bash
# Check cluster autoscaler logs
kubectl logs deployment/cluster-autoscaler -n kube-system

# Check ASG tags
aws autoscaling describe-auto-scaling-groups \
  --query 'AutoScalingGroups[*].[AutoScalingGroupName,Tags]'
```

**Common Issues:**
1. Missing IAM permissions
2. Incorrect ASG tags
3. Max node count reached
4. Instance type not available in AZ

### Pods Stuck in Pending

```bash
# Check why pods are pending
kubectl describe pod <pod-name> -n quickride

# Check node resources
kubectl describe nodes

# Check cluster autoscaler status
kubectl logs deployment/cluster-autoscaler -n kube-system | grep -i "scale up"
```

### Excessive Scaling (Flapping)

**Issue**: Pods scaling up and down rapidly

**Solution**: Adjust HPA behavior:

```yaml
behavior:
  scaleDown:
    stabilizationWindowSeconds: 600  # Increase from 300
    policies:
    - type: Percent
      value: 25  # Decrease from 50
      periodSeconds: 60
```

## Best Practices

1. **Set Appropriate Resource Requests/Limits**
   - Ensure all pods have resource requests defined
   - Limits should be 2x requests for burstable workloads

2. **Monitor Scaling Events**
   - Set up alerts for scaling failures
   - Track scaling frequency and patterns

3. **Test Under Load**
   - Regularly test auto-scaling with load tests
   - Verify scaling happens within acceptable time

4. **Cost Optimization**
   - Use Spot instances for non-critical workloads
   - Set appropriate max replicas to control costs
   - Monitor node utilization to optimize instance types

5. **Database Scaling**
   - Use read replicas for read-heavy workloads
   - Monitor replication lag
   - Consider Aurora for better auto-scaling

6. **Gradual Rollout**
   - Start with conservative scaling policies
   - Adjust based on observed behavior
   - Test in staging before production

## Cost Considerations

### Estimated Costs (us-east-1)

**Compute (EKS Nodes):**
- t3.large: $0.0832/hour
- 3 nodes baseline: ~$180/month
- 10 nodes peak: ~$600/month

**Database:**
- RDS t3.large Multi-AZ: ~$280/month
- Read replica: ~$140/month

**Other:**
- ElastiCache: ~$50/month
- MSK: ~$300/month
- Data transfer: Variable

**Total Baseline**: ~$950/month
**Total Peak**: ~$1,370/month

### Cost Optimization Tips

1. Use Reserved Instances for baseline capacity
2. Use Spot instances for burst capacity
3. Right-size instance types based on actual usage
4. Set appropriate max replicas
5. Use scheduled scaling for predictable patterns

## Support

For issues or questions about auto-scaling, refer to:
- [Kubernetes HPA Documentation](https://kubernetes.io/docs/tasks/run-application/horizontal-pod-autoscale/)
- [AWS Cluster Autoscaler](https://github.com/kubernetes/autoscaler/tree/master/cluster-autoscaler)
- QuickRide DevOps team
