"""
AWS X-Ray tracing integration for Pricing Service
"""
import uuid
from functools import wraps
from typing import Optional, Dict
from contextvars import ContextVar
from aws_xray_sdk.core import xray_recorder, patch_all
from aws_xray_sdk.ext.flask.middleware import XRayMiddleware

# Context variable for correlation ID
correlation_id_var: ContextVar[Optional[str]] = ContextVar('correlation_id', default=None)

# Patch libraries for automatic tracing
patch_all()

class XRayTracing:
    """X-Ray tracing utilities for FastAPI"""
    
    def __init__(self, service_name: str = "pricing-service", enabled: bool = True):
        self.service_name = service_name
        self.enabled = enabled
        
        if self.enabled:
            xray_recorder.configure(
                service=service_name,
                sampling=True,
                context_missing='LOG_ERROR'
            )
    
    def get_correlation_id(self) -> str:
        """Get or generate correlation ID"""
        correlation_id = correlation_id_var.get()
        if not correlation_id:
            correlation_id = str(uuid.uuid4())
            correlation_id_var.set(correlation_id)
        return correlation_id
    
    def set_correlation_id(self, correlation_id: str):
        """Set correlation ID"""
        correlation_id_var.set(correlation_id)
    
    def extract_trace_context(self, headers: Dict[str, str]) -> Dict[str, str]:
        """Extract trace context from HTTP headers"""
        context = {}
        
        # Extract X-Ray trace ID
        trace_header = headers.get('x-amzn-trace-id') or headers.get('X-Amzn-Trace-Id')
        if trace_header:
            context['X-Amzn-Trace-Id'] = trace_header
        
        # Extract correlation ID
        correlation_id = headers.get('x-correlation-id') or headers.get('X-Correlation-Id')
        if correlation_id:
            context['correlationId'] = correlation_id
            self.set_correlation_id(correlation_id)
        else:
            # Generate new correlation ID
            correlation_id = self.get_correlation_id()
            context['correlationId'] = correlation_id
        
        return context
    
    def begin_subsegment(self, name: str) -> Optional[object]:
        """Begin a subsegment for detailed tracing"""
        if not self.enabled:
            return None
        
        try:
            return xray_recorder.begin_subsegment(name)
        except Exception:
            return None
    
    def end_subsegment(self):
        """End the current subsegment"""
        if not self.enabled:
            return
        
        try:
            xray_recorder.end_subsegment()
        except Exception:
            pass
    
    def add_metadata(self, key: str, value: any, namespace: str = "default"):
        """Add metadata to current segment"""
        if not self.enabled:
            return
        
        try:
            segment = xray_recorder.current_segment()
            if segment:
                segment.put_metadata(key, value, namespace)
        except Exception:
            pass
    
    def add_annotation(self, key: str, value: str):
        """Add annotation to current segment (indexed for search)"""
        if not self.enabled:
            return
        
        try:
            segment = xray_recorder.current_segment()
            if segment:
                segment.put_annotation(key, value)
        except Exception:
            pass
    
    def capture_exception(self, exception: Exception):
        """Capture exception in current segment"""
        if not self.enabled:
            return
        
        try:
            segment = xray_recorder.current_segment()
            if segment:
                segment.add_exception(exception)
        except Exception:
            pass


def trace_subsegment(name: str, tracing: XRayTracing):
    """Decorator to trace a function as a subsegment"""
    def decorator(func):
        @wraps(func)
        async def async_wrapper(*args, **kwargs):
            subsegment = tracing.begin_subsegment(name)
            try:
                result = await func(*args, **kwargs)
                return result
            except Exception as e:
                tracing.capture_exception(e)
                raise
            finally:
                tracing.end_subsegment()
        
        @wraps(func)
        def sync_wrapper(*args, **kwargs):
            subsegment = tracing.begin_subsegment(name)
            try:
                result = func(*args, **kwargs)
                return result
            except Exception as e:
                tracing.capture_exception(e)
                raise
            finally:
                tracing.end_subsegment()
        
        # Return appropriate wrapper
        import asyncio
        if asyncio.iscoroutinefunction(func):
            return async_wrapper
        else:
            return sync_wrapper
    
    return decorator


class TracingMiddleware:
    """FastAPI middleware for X-Ray tracing"""
    
    def __init__(self, app, tracing: XRayTracing):
        self.app = app
        self.tracing = tracing
    
    async def __call__(self, scope, receive, send):
        if scope["type"] != "http":
            await self.app(scope, receive, send)
            return
        
        # Extract trace context from headers
        headers = dict(scope.get("headers", []))
        headers_dict = {k.decode(): v.decode() for k, v in headers.items()}
        
        trace_context = self.tracing.extract_trace_context(headers_dict)
        
        # Add correlation ID to response
        async def send_with_correlation_id(message):
            if message["type"] == "http.response.start":
                correlation_id = self.tracing.get_correlation_id()
                headers = message.get("headers", [])
                headers.append((b"x-correlation-id", correlation_id.encode()))
                message["headers"] = headers
            await send(message)
        
        await self.app(scope, receive, send_with_correlation_id)
