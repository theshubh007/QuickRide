"""
Health check endpoints for Pricing Service
"""
from typing import Dict, Any
from datetime import datetime
import redis
from fastapi import APIRouter, status
from fastapi.responses import JSONResponse

router = APIRouter()

class HealthChecker:
    """Health check utilities"""
    
    def __init__(self, redis_client: redis.Redis = None):
        self.redis_client = redis_client
        self.start_time = datetime.utcnow()
    
    def check_redis(self) -> Dict[str, Any]:
        """Check Redis connectivity"""
        if not self.redis_client:
            return {"status": "unknown", "message": "Redis client not configured"}
        
        try:
            self.redis_client.ping()
            return {"status": "up", "message": "Connected"}
        except Exception as e:
            return {"status": "down", "error": str(e)}
    
    def check_model(self, model) -> Dict[str, Any]:
        """Check if ML model is loaded"""
        if model is None:
            return {"status": "down", "message": "Model not loaded"}
        return {"status": "up", "message": "Model loaded"}
    
    def get_uptime(self) -> float:
        """Get service uptime in seconds"""
        return (datetime.utcnow() - self.start_time).total_seconds()


health_checker = None

def init_health_checker(redis_client: redis.Redis = None):
    """Initialize health checker"""
    global health_checker
    health_checker = HealthChecker(redis_client)


@router.get("/health")
async def health():
    """Basic health check endpoint"""
    return {"status": "UP", "timestamp": datetime.utcnow().isoformat()}


@router.get("/health/liveness")
async def liveness():
    """Kubernetes liveness probe endpoint"""
    return {"status": "UP"}


@router.get("/health/readiness")
async def readiness():
    """Kubernetes readiness probe endpoint with dependency checks"""
    if not health_checker:
        return JSONResponse(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            content={"status": "DOWN", "message": "Health checker not initialized"}
        )
    
    checks = {
        "redis": health_checker.check_redis(),
    }
    
    # Determine overall status
    all_up = all(check["status"] == "up" for check in checks.values())
    overall_status = "UP" if all_up else "DOWN"
    
    response = {
        "status": overall_status,
        "checks": checks,
        "uptime": health_checker.get_uptime(),
        "timestamp": datetime.utcnow().isoformat()
    }
    
    if overall_status == "DOWN":
        return JSONResponse(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            content=response
        )
    
    return response


@router.get("/health/detailed")
async def detailed_health(model=None):
    """Detailed health check with all dependencies"""
    if not health_checker:
        return JSONResponse(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            content={"status": "DOWN", "message": "Health checker not initialized"}
        )
    
    checks = {
        "redis": health_checker.check_redis(),
        "model": health_checker.check_model(model),
    }
    
    # Determine overall status
    all_up = all(check["status"] == "up" for check in checks.values())
    overall_status = "UP" if all_up else "DOWN"
    
    response = {
        "status": overall_status,
        "service": "pricing-service",
        "checks": checks,
        "uptime": health_checker.get_uptime(),
        "timestamp": datetime.utcnow().isoformat()
    }
    
    if overall_status == "DOWN":
        return JSONResponse(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            content=response
        )
    
    return response
