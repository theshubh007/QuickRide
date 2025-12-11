from fastapi import APIRouter, Request
from datetime import datetime
import redis

from app.core.config import settings

router = APIRouter()


@router.get("/health")
async def health_check(request: Request):
    """Health check endpoint"""
    
    # Check model status
    model_loader = request.app.state.model_loader
    model_info = model_loader.get_model_info()
    
    # Check Redis connection
    redis_status = "healthy"
    try:
        r = redis.Redis(
            host=settings.REDIS_HOST,
            port=settings.REDIS_PORT,
            db=settings.REDIS_DB,
            socket_connect_timeout=1
        )
        r.ping()
    except Exception as e:
        redis_status = f"unhealthy: {str(e)}"
    
    return {
        "status": "healthy",
        "timestamp": datetime.utcnow().isoformat(),
        "service": settings.APP_NAME,
        "version": settings.APP_VERSION,
        "model": {
            "loaded": model_info["loaded"],
            "version": model_info["version"],
            "num_features": model_info["num_features"]
        },
        "redis": redis_status
    }


@router.post("/model/reload")
async def reload_model(request: Request):
    """Hot-reload the ML model"""
    model_loader = request.app.state.model_loader
    model_loader.reload_model()
    
    return {
        "status": "success",
        "message": "Model reloaded successfully",
        "model_info": model_loader.get_model_info()
    }
