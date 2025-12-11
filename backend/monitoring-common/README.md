# QuickRide Monitoring Common

Comprehensive monitoring and observability solution for QuickRide microservices platform.

## Overview

This module provides a unified monitoring and observability framework for all QuickRide services, including:

- **CloudWatch Metrics**: Custom business and technical metrics published to AWS CloudWatch
- **Distributed Tracing**: AWS X-Ray integration for end-to-end request tracing
- **Health Checks**: Kubernetes-ready health endpoints with dependency checks
- **Alerting**: Automated CloudWatch alarms with SNS notifications
- **Correlation IDs**: Request tracking across microservices

## Features

### 1. CloudWatch Metrics

Automatic collection and publishing of:
- HTTP request metrics (rate, latency, errors)
- Business metrics (rides, drivers, pricing)
- Infrastructure metrics (Kafka lag, Redis hit rate, database query time)
- Custom application metrics

### 2. Distributed Tracing

- AWS X-Ray integration for all services
- Automatic tracing of HTTP requests, service methods, and repository calls
- Correlation ID generation and propagation
- Trace context propagation through Kafka events
- Configurable sampling rules

### 3. Health Checks

Kubernetes-compatible health endpoints:
- `/actuator/health/liveness` - Container liveness
- `/actuator/health/readiness` - Service readiness with dependency checks
- Custom health indicators for Database, Redis, and Kafka

### 4. Alerting

Pre-configured CloudWatch alarms for:
- High error rate (>5% for 5 minutes)
- High latency (p95 >5s)
- Low driver availability (<10 drivers)
- High Kafka consumer lag (>1000 messages)
- Database connection errors
- Low Redis cache hit rate (<60%)

## Quick Start

### For Spring Boot Services

1. **Add Dependency**

```xml
<dependency>
    <groupId>com.quickride</groupId>
    <artifactId>monitoring-common</artifactId>
    <version>1.0.0</version>
</dependency>
```

2. **Enable Component Scanning**

```java
@SpringBootApplication
@ComponentScan(basePackages = {
    "com.quickride.yourservice",
    "com.quickride.monitoring"
})
public class YourServiceApplication {
    // ...
}
```

3. **Configure Properties**

```yaml
spring:
  application:
    name: your-service-name
  config:
    import: classpath:application-monitoring.yml

cloudwatch:
  enabled: true
  namespace: QuickRide

aws:
  region: us-east-1
```

4. **Use Metrics**

```java
@Service
@RequiredArgsConstructor
public class YourService {
    private final CustomMetrics customMetrics;
    
    public void doSomething() {
        customMetrics.incrementRideCreated();
        customMetrics.recordActiveRides(count);
    }
}
```

### For FastAPI Services

1. **Install Dependencies**

```bash
pip install boto3 aws-xray-sdk
```

2. **Initialize Monitoring**

```python
from app.monitoring import CloudWatchMetrics
from app.tracing import XRayTracing
from app.health import init_health_checker, router as health_router

metrics = CloudWatchMetrics(service_name="pricing-service")
tracing = XRayTracing(service_name="pricing-service")

app.include_router(health_router)
init_health_checker(redis_client)
```

## Components

### Java Components

- `CloudWatchMetricsConfig` - CloudWatch integration configuration
- `CustomMetrics` - Custom metrics collection
- `MetricsInterceptor` - HTTP request metrics
- `XRayConfig` - X-Ray tracing configuration
- `CorrelationIdFilter` - Correlation ID generation
- `TraceContextPropagator` - Trace context propagation
- `DatabaseHealthIndicator` - Database health checks
- `RedisHealthIndicator` - Redis health checks
- `KafkaHealthIndicator` - Kafka health checks
- `CloudWatchAlarmManager` - Alarm management

### Python Components

- `monitoring.py` - CloudWatch metrics for FastAPI
- `tracing.py` - X-Ray tracing for FastAPI
- `health.py` - Health check endpoints

### Infrastructure

- `cloudwatch-alarms.tf` - Terraform alarm configuration
- `cloudwatch-dashboard.tf` - Terraform dashboard configuration
- `deployment-template.yaml` - Kubernetes deployment with health probes

## Available Metrics

### HTTP Metrics
- `http.server.requests` - Request count and latency
- `application.errors` - Error count by type

### Business Metrics
- `rides.active` - Active rides count
- `rides.created` - Total rides created
- `rides.completed` - Total rides completed
- `rides.cancelled` - Total rides cancelled
- `rides.duration` - Ride duration distribution
- `drivers.available` - Available drivers count
- `drivers.busy` - Busy drivers count
- `drivers.match.time` - Driver matching time

### Infrastructure Metrics
- `kafka.consumer.lag` - Consumer lag by topic
- `kafka.messages.published` - Messages published
- `kafka.messages.consumed` - Messages consumed
- `redis.cache.hits` - Cache hits
- `redis.cache.misses` - Cache misses
- `redis.operation.time` - Redis operation timing
- `database.query.time` - Database query timing

## Health Endpoints

### Spring Boot
- `GET /actuator/health` - Overall health
- `GET /actuator/health/liveness` - Liveness probe
- `GET /actuator/health/readiness` - Readiness probe

### FastAPI
- `GET /health` - Basic health
- `GET /health/liveness` - Liveness probe
- `GET /health/readiness` - Readiness probe
- `GET /health/detailed` - Detailed health

## Kubernetes Integration

Health probes are configured in deployment manifests:

```yaml
livenessProbe:
  httpGet:
    path: /actuator/health/liveness
    port: 8080
  initialDelaySeconds: 60
  periodSeconds: 10

readinessProbe:
  httpGet:
    path: /actuator/health/readiness
    port: 8080
  initialDelaySeconds: 30
  periodSeconds: 10
```

## Terraform Deployment

Deploy monitoring infrastructure:

```bash
cd infrastructure/terraform/modules/monitoring
terraform init
terraform apply \
  -var="service_name=your-service" \
  -var="alarm_email=your@email.com"
```

## Local Development

Disable CloudWatch and X-Ray for local development:

```yaml
cloudwatch:
  enabled: false

xray:
  enabled: false
```

Metrics are still collected and available at `/actuator/metrics`.

## Documentation

- [Integration Guide](INTEGRATION_GUIDE.md) - Detailed integration instructions
- [AWS CloudWatch](https://docs.aws.amazon.com/cloudwatch/)
- [AWS X-Ray](https://docs.aws.amazon.com/xray/)
- [Spring Boot Actuator](https://docs.spring.io/spring-boot/docs/current/reference/html/actuator.html)

## Architecture

```
┌─────────────────────────────────────────────────────────┐
│                    Application Layer                     │
│  ┌──────────┐  ┌──────────┐  ┌──────────┐              │
│  │ Service  │  │ Service  │  │ Service  │              │
│  │    A     │  │    B     │  │    C     │              │
│  └────┬─────┘  └────┬─────┘  └────┬─────┘              │
└───────┼─────────────┼─────────────┼────────────────────┘
        │             │             │
        │   ┌─────────▼─────────────▼────────┐
        │   │   Monitoring Common Module     │
        │   │  - Metrics Collection          │
        │   │  - Tracing                     │
        │   │  - Health Checks               │
        │   └─────────┬──────────────────────┘
        │             │
        ▼             ▼
┌───────────────┐  ┌──────────────┐
│  CloudWatch   │  │   X-Ray      │
│   Metrics     │  │   Traces     │
└───────┬───────┘  └──────┬───────┘
        │                 │
        ▼                 ▼
┌───────────────────────────────────┐
│      CloudWatch Dashboard         │
│      Alarms & Notifications       │
└───────────────────────────────────┘
```

## Requirements

- Java 17+
- Spring Boot 3.2.0+
- AWS SDK 2.21.0+
- Python 3.9+ (for FastAPI services)
- AWS account with CloudWatch and X-Ray permissions

## License

Copyright © 2025 QuickRide. All rights reserved.
