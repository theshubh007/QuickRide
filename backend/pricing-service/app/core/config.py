from pydantic_settings import BaseSettings
from typing import List


class Settings(BaseSettings):
    # Application
    APP_NAME: str = "QuickRide Pricing Service"
    APP_VERSION: str = "1.0.0"
    DEBUG: bool = False
    
    # Server
    HOST: str = "0.0.0.0"
    PORT: int = 8084
    
    # CORS
    CORS_ORIGINS: List[str] = [
        "http://localhost:3000",
        "http://localhost:3001",
        "http://localhost:3002"
    ]
    
    # ML Model
    MODEL_PATH: str = "models/lightgbm_model.txt"
    MODEL_VERSION: str = "1.0.0"
    
    # Redis
    REDIS_HOST: str = "localhost"
    REDIS_PORT: int = 6379
    REDIS_DB: int = 0
    
    # Mapbox API
    MAPBOX_API_KEY: str = ""
    MAPBOX_API_URL: str = "https://api.mapbox.com"
    
    # Pricing Parameters
    BASE_FARE: float = 5.0
    COST_PER_KM: float = 2.5
    COST_PER_MINUTE: float = 0.5
    SURGE_MULTIPLIER_MAX: float = 3.0
    
    # Performance
    REQUEST_TIMEOUT: int = 2  # seconds
    
    class Config:
        env_file = ".env"
        case_sensitive = True


settings = Settings()
