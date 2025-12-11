# Monitoring and Observability Integration Guide

This guide explains how to integrate monitoring and observability features into QuickRide microservices.

## Table of Contents
1. [CloudWatch Metrics](#cloudwatch-metrics)
2. [Distributed Tracing with X-Ray](#distributed-tracing)
3. [Health Checks](#health-checks)
4. [Alerting](#alerting)
5. [Kubernetes Integration](#kubernetes-integration)

## CloudWatch Metrics

### Spring Boot Services

#### 1. Add Dependency

Add the monitoring-common module to your service's `pom.xml`:

```xml
<dependency>
    <groupId>com.quickride</groupId>
    <artifactId>monitoring-common</artifactId>
    <version>1.0.0</version>
</dependency>
```

#### 2. Enable Component Scanning

Update your main application class:

```java
@SpringBootApplication
@ComponentScan(basePackages = {
    "com.quickride.yourservice",
    "com.quickride.monitoring"
})
public class YourServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(YourServiceApplication.class, args);
    }
}
```

#### 3. Configure Properties

Add to `application.yml`:

```yaml
spring:
  application:
    name: your-service-name

cloudwatch:
  enabled: true
  namespace: QuickRide
  step: 60

aws:
  region: us-east-1

# Import monitoring configuration
spring:
  config:
    import: classpath:application-monitoring.yml
```

#### 4. Use Custom Metrics

Inject `CustomMetrics` into your services:

```java
@Service
@RequiredArgsConstructor
public class RideService {
    private final CustomMetrics customMetrics;
    
    public Ride createRide(CreateRideRequest request) {
        Ride ride = // create ride logic
        
        customMetrics.incrementRideCreated();
        customMetrics.recordActiveRides(getActiveRideCount());
        
        return ride;
    }
}
```

### FastAPI Services (Pricing Service)

#### 1. Install Dependencies

```bash
pip install boto3 aws-xray-sdk prometheus-client
```

#### 2. Initialize Monitoring

```python
from app.monitoring import CloudWatchMetrics
from app.tracing import XRayTracing
from app.health import init_health_checker, router as health_router

# Initialize
metrics = CloudWatchMetrics(
    namespace="QuickRide",
    service_name="pricing-service",
    enabled=True
)

tracing = XRayTracing(
    service_name="pricing-service",
    enabled=True
)

# Add health check routes
app.include_router(health_router)
init_health_checker(redis_client)
```

#### 3. Use Metrics

```python
@app.post("/api/v1/pricing/estimate")
async def estimate_fare(request: FareEstimateRequest):
    start_time = time.time()
    
    try:
        # Your logic
        result = calculate_fare(request)
        
        metrics.increment_fare_estimation_count()
        return result
    finally:
        duration_ms = (time.time() - start_time) * 1000
        metrics.record_fare_estimation(duration_ms)
```

## Distributed Tracing

### Automatic Tracing

X-Ray tracing is automatically enabled for:
- All HTTP requests (via servlet filter)
- Service methods (via AOP)
- Repository methods (via AOP)
- Kafka messages (via interceptors)

### Manual Subsegments

For detailed tracing of specific operations:

```java
import com.amazonaws.xray.AWSXRay;
import com.amazonaws.xray.entities.Subsegment;

public void complexOperation() {
    Subsegment subsegment = AWSXRay.beginSubsegment("ComplexOperation");
    try {
        subsegment.putMetadata("input", inputData);
        // Your logic
        subsegment.putAnnotation("result", "success");
    } catch (Exception e) {
        subsegment.addException(e);
        throw e;
    } finally {
        AWSXRay.endSubsegment();
    }
}
```

### Correlation IDs

Correlation IDs are automatically generated and propagated:
- Added to all HTTP responses via `X-Correlation-Id` header
- Available in logs via MDC
- Propagated through Kafka events

To access in code:

```java
import org.slf4j.MDC;

String correlationId = MDC.get("correlationId");
```

### Kafka Trace Propagation

Configure Kafka producers and consumers with interceptors:

```yaml
spring:
  kafka:
    producer:
      properties:
        interceptor.classes: com.quickride.monitoring.kafka.TracingKafkaProducerInterceptor
    consumer:
      properties:
        interceptor.classes: com.quickride.monitoring.kafka.TracingKafkaConsumerInterceptor
```

## Health Checks

### Spring Boot Services

Health checks are automatically configured at:
- `/actuator/health` - Overall health
- `/actuator/health/liveness` - Kubernetes liveness probe
- `/actuator/health/readiness` - Kubernetes readiness probe

Custom health indicators are automatically registered for:
- Database connectivity
- Redis connectivity
- Kafka connectivity

### FastAPI Services

Health endpoints:
- `/health` - Basic health check
- `/health/liveness` - Kubernetes liveness probe
- `/health/readiness` - Kubernetes readiness probe with dependency checks
- `/health/detailed` - Detailed health with all dependencies

## Alerting

### CloudWatch Alarms

Alarms are automatically created for:
- High error rate (>5% for 5 minutes)
- High latency (p95 >5s for 5 minutes)
- Low driver availability (<10 drivers)
- High Kafka consumer lag (>1000 messages)
- Database connection errors
- Low Redis cache hit rate (<60%)

### SNS Notifications

Configure SNS topic ARN in your service:

```yaml
cloudwatch:
  alarms:
    enabled: true
    sns-topic-arn: arn:aws:sns:us-east-1:ACCOUNT_ID:quickride-alarms
```

### Manual Alarm Creation

Use the `CloudWatchAlarmManager`:

```java
@Autowired
private CloudWatchAlarmManager alarmManager;

@PostConstruct
public void init() {
    alarmManager.createStandardAlarms();
}
```

## Kubernetes Integration

### Deployment Configuration

Use the provided deployment template with health probes:

```yaml
livenessProbe:
  httpGet:
    path: /actuator/health/liveness
    port: 8080
  initialDelaySeconds: 60
  periodSeconds: 10
  failureThreshold: 3

readinessProbe:
  httpGet:
    path: /actuator/health/readiness
    port: 8080
  initialDelaySeconds: 30
  periodSeconds: 10
  failureThreshold: 3
```

### Auto-scaling

HPA is configured based on:
- CPU utilization (70% threshold)
- Memory utilization (80% threshold)

### Service Account

Ensure your pods have the necessary IAM permissions:

```yaml
serviceAccountName: quickride-service-account
```

The service account should have permissions for:
- CloudWatch PutMetricData
- X-Ray PutTraceSegments
- SNS Publish (for alarms)

## Terraform Deployment

Deploy monitoring infrastructure:

```bash
cd infrastructure/terraform/modules/monitoring
terraform init
terraform plan -var="service_name=your-service" -var="alarm_email=your@email.com"
terraform apply
```

This creates:
- CloudWatch alarms
- SNS topics and subscriptions
- CloudWatch dashboard

## Viewing Metrics and Traces

### CloudWatch Console

1. Navigate to CloudWatch in AWS Console
2. Select "Metrics" → "QuickRide" namespace
3. View metrics by service, endpoint, etc.

### X-Ray Console

1. Navigate to X-Ray in AWS Console
2. View service map showing all microservices
3. Analyze traces for specific requests
4. Filter by correlation ID

### CloudWatch Dashboard

Access the pre-built dashboard:
1. CloudWatch → Dashboards → "QuickRide-Platform-Dashboard"
2. View real-time metrics for all services

## Local Development

For local development, disable CloudWatch and X-Ray:

```yaml
cloudwatch:
  enabled: false

xray:
  enabled: false
```

Metrics are still collected and available at `/actuator/metrics`.

## Troubleshooting

### Metrics Not Appearing

1. Check AWS credentials and permissions
2. Verify `cloudwatch.enabled=true`
3. Check service logs for errors
4. Ensure correct AWS region is configured

### X-Ray Traces Missing

1. Verify `xray.enabled=true`
2. Check X-Ray daemon is running (in ECS/EKS)
3. Verify IAM permissions for X-Ray
4. Check sampling rules in `xray-sampling-rules.json`

### Health Checks Failing

1. Check dependency connectivity (DB, Redis, Kafka)
2. Review logs for specific errors
3. Verify configuration properties
4. Test endpoints manually: `curl http://localhost:8080/actuator/health`

## Best Practices

1. **Use Correlation IDs**: Always include correlation IDs in logs and traces
2. **Add Context**: Use annotations and metadata in X-Ray for searchability
3. **Monitor Business Metrics**: Track rides, drivers, not just technical metrics
4. **Set Appropriate Thresholds**: Tune alarm thresholds based on actual traffic
5. **Test Health Checks**: Regularly test liveness and readiness probes
6. **Review Dashboards**: Regularly review CloudWatch dashboards for anomalies
7. **Optimize Sampling**: Adjust X-Ray sampling rates to balance cost and visibility

## Support

For issues or questions, contact the platform team or refer to:
- [AWS CloudWatch Documentation](https://docs.aws.amazon.com/cloudwatch/)
- [AWS X-Ray Documentation](https://docs.aws.amazon.com/xray/)
- [Spring Boot Actuator Documentation](https://docs.spring.io/spring-boot/docs/current/reference/html/actuator.html)
