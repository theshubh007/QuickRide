"""
CloudWatch metrics integration for Pricing Service
"""
import time
from typing import Optional
from functools import wraps
import boto3
from datetime import datetime

class CloudWatchMetrics:
    """CloudWatch metrics publisher for FastAPI service"""
    
    def __init__(self, namespace: str = "QuickRide", service_name: str = "pricing-service", 
                 region: str = "us-east-1", enabled: bool = True):
        self.namespace = namespace
        self.service_name = service_name
        self.enabled = enabled
        
        if self.enabled:
            self.cloudwatch = boto3.client('cloudwatch', region_name=region)
        else:
            self.cloudwatch = None
    
    def put_metric(self, metric_name: str, value: float, unit: str = "Count", 
                   dimensions: Optional[dict] = None):
        """Publish a metric to CloudWatch"""
        if not self.enabled or not self.cloudwatch:
            return
        
        metric_data = {
            'MetricName': metric_name,
            'Value': value,
            'Unit': unit,
            'Timestamp': datetime.utcnow(),
            'Dimensions': [
                {'Name': 'Service', 'Value': self.service_name}
            ]
        }
        
        if dimensions:
            for key, value in dimensions.items():
                metric_data['Dimensions'].append({'Name': key, 'Value': str(value)})
        
        try:
            self.cloudwatch.put_metric_data(
                Namespace=self.namespace,
                MetricData=[metric_data]
            )
        except Exception as e:
            print(f"Failed to publish metric {metric_name}: {e}")
    
    def record_request(self, endpoint: str, method: str, status_code: int, duration_ms: float):
        """Record HTTP request metrics"""
        self.put_metric(
            'http.server.requests',
            1,
            'Count',
            {'endpoint': endpoint, 'method': method, 'status': str(status_code)}
        )
        
        self.put_metric(
            'http.server.request.duration',
            duration_ms,
            'Milliseconds',
            {'endpoint': endpoint, 'method': method}
        )
        
        if status_code >= 400:
            error_type = 'server_error' if status_code >= 500 else 'client_error'
            self.increment_error(error_type)
    
    def increment_error(self, error_type: str):
        """Increment error counter"""
        self.put_metric('application.errors', 1, 'Count', {'type': error_type})
    
    def record_fare_estimation(self, duration_ms: float):
        """Record fare estimation timing"""
        self.put_metric('pricing.fare.estimation.time', duration_ms, 'Milliseconds')
    
    def increment_fare_estimation_count(self):
        """Increment fare estimation counter"""
        self.put_metric('pricing.fare.estimations', 1, 'Count')
    
    def record_model_prediction_time(self, duration_ms: float):
        """Record ML model prediction time"""
        self.put_metric('pricing.model.prediction.time', duration_ms, 'Milliseconds')
    
    def record_surge_multiplier(self, multiplier: float, location: str):
        """Record surge pricing multiplier"""
        self.put_metric('pricing.surge.multiplier', multiplier, 'None', {'location': location})
    
    def increment_pricing_error(self, error_type: str):
        """Increment pricing error counter"""
        self.put_metric('pricing.errors', 1, 'Count', {'type': error_type})
    
    def record_redis_operation(self, operation: str, duration_ms: float, hit: Optional[bool] = None):
        """Record Redis operation metrics"""
        self.put_metric('redis.operation.time', duration_ms, 'Milliseconds', {'operation': operation})
        
        if hit is not None:
            metric_name = 'redis.cache.hits' if hit else 'redis.cache.misses'
            self.put_metric(metric_name, 1, 'Count', {'cache': 'pricing'})


def track_request_metrics(metrics: CloudWatchMetrics):
    """Decorator to track request metrics"""
    def decorator(func):
        @wraps(func)
        async def wrapper(*args, **kwargs):
            start_time = time.time()
            status_code = 200
            
            try:
                result = await func(*args, **kwargs)
                return result
            except Exception as e:
                status_code = 500
                raise
            finally:
                duration_ms = (time.time() - start_time) * 1000
                endpoint = func.__name__
                metrics.record_request(endpoint, 'POST', status_code, duration_ms)
        
        return wrapper
    return decorator


def track_timing(metrics: CloudWatchMetrics, metric_name: str):
    """Decorator to track function execution time"""
    def decorator(func):
        @wraps(func)
        async def async_wrapper(*args, **kwargs):
            start_time = time.time()
            try:
                result = await func(*args, **kwargs)
                return result
            finally:
                duration_ms = (time.time() - start_time) * 1000
                metrics.put_metric(metric_name, duration_ms, 'Milliseconds')
        
        @wraps(func)
        def sync_wrapper(*args, **kwargs):
            start_time = time.time()
            try:
                result = func(*args, **kwargs)
                return result
            finally:
                duration_ms = (time.time() - start_time) * 1000
                metrics.put_metric(metric_name, duration_ms, 'Milliseconds')
        
        # Return appropriate wrapper based on whether function is async
        import asyncio
        if asyncio.iscoroutinefunction(func):
            return async_wrapper
        else:
            return sync_wrapper
    
    return decorator
