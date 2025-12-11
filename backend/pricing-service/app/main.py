from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware
from contextlib import asynccontextmanager
import logging

from app.core.config import settings
from app.core.model_loader import ModelLoader
from app.api.routes import pricing, health

# Configure logging
logging.basicConfig(
    level=logging.INFO,
    format='%(asctime)s - %(name)s - %(levelname)s - %(message)s'
)
logger = logging.getLogger(__name__)

# Global model loader instance
model_loader = None


@asynccontextmanager
async def lifespan(app: FastAPI):
    """Lifespan context manager for startup and shutdown events"""
    global model_loader
    
    # Startup
    logger.info("Starting Pricing Service...")
    model_loader = ModelLoader()
    model_loader.load_model()
    app.state.model_loader = model_loader
    logger.info("Pricing Service started successfully")
    
    yield
    
    # Shutdown
    logger.info("Shutting down Pricing Service...")


app = FastAPI(
    title="QuickRide Pricing Service",
    description="ML-based dynamic pricing service for ride-sharing platform",
    version="1.0.0",
    lifespan=lifespan
)

# CORS middleware
app.add_middleware(
    CORSMiddleware,
    allow_origins=settings.CORS_ORIGINS,
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

# Include routers
app.include_router(health.router, tags=["health"])
app.include_router(pricing.router, prefix="/api/v1/pricing", tags=["pricing"])


@app.get("/")
async def root():
    return {
        "service": "QuickRide Pricing Service",
        "version": "1.0.0",
        "status": "running"
    }
