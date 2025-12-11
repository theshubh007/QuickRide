import logging
import numpy as np
from datetime import datetime
from typing import Tuple
import redis

from app.core.config import settings
from app.core.model_loader import ModelLoader
from app.services.mapbox_service import MapboxService
from app.services.surge_service import SurgeService

logger = logging.getLogger(__name__)


class PricingService:
    """Service for fare estimation and calculation"""
    
    def __init__(self, model_loader: ModelLoader):
        self.model_loader = model_loader
        self.mapbox_service = MapboxService()
        self.surge_service = SurgeService()
        self.redis_client = redis.Redis(
            host=settings.REDIS_HOST,
            port=settings.REDIS_PORT,
            db=settings.REDIS_DB,
            decode_responses=True
        )
    
    async def estimate_fare(
        self,
        pickup_lat: float,
        pickup_lon: float,
        dropoff_lat: float,
        dropoff_lon: float,
        vehicle_type: str = "SEDAN"
    ) -> dict:
        """
        Estimate fare for a ride
        
        Returns dict with fare breakdown
        """
        
        # Get route info from Mapbox
        distance_km, duration_minutes = await self.mapbox_service.get_route_info(
            pickup_lon, pickup_lat, dropoff_lon, dropoff_lat
        )
        
        # Extract features for ML model
        features = self._extract_features(
            distance_km,
            duration_minutes,
            pickup_lat,
            pickup_lon,
            dropoff_lat,
            dropoff_lon
        )
        
        # Get base fare from ML model
        try:
            ml_fare = self.model_loader.predict(features)
        except Exception as e:
            logger.error(f"ML prediction failed: {e}, using rule-based calculation")
            ml_fare = self._calculate_rule_based_fare(distance_km, duration_minutes)
        
        # Calculate surge multiplier based on pickup location
        surge_multiplier = self._calculate_surge_multiplier(pickup_lat, pickup_lon)
        
        # Calculate fare components
        base_fare = settings.BASE_FARE
        distance_fare = distance_km * settings.COST_PER_KM
        time_fare = duration_minutes * settings.COST_PER_MINUTE
        
        # Apply surge to distance and time components
        total_fare = base_fare + (distance_fare + time_fare) * surge_multiplier
        total_fare = round(total_fare, 2)
        
        return {
            "estimated_fare": total_fare,
            "base_fare": base_fare,
            "distance_fare": round(distance_fare * surge_multiplier, 2),
            "time_fare": round(time_fare * surge_multiplier, 2),
            "surge_multiplier": surge_multiplier,
            "distance_km": distance_km,
            "duration_minutes": duration_minutes,
            "currency": "USD"
        }
    
    def calculate_final_fare(
        self,
        ride_id: str,
        actual_distance_km: float,
        actual_duration_minutes: int,
        ride_start_time: datetime,
        vehicle_type: str = "SEDAN"
    ) -> dict:
        """
        Calculate final fare for a completed ride
        
        Returns dict with fare breakdown
        """
        
        # Get surge multiplier from ride start time
        surge_multiplier = self._get_historical_surge(ride_start_time)
        
        # Calculate fare components
        base_fare = settings.BASE_FARE
        distance_fare = actual_distance_km * settings.COST_PER_KM
        time_fare = actual_duration_minutes * settings.COST_PER_MINUTE
        
        # Apply surge
        total_fare = base_fare + (distance_fare + time_fare) * surge_multiplier
        total_fare = round(total_fare, 2)
        
        return {
            "ride_id": ride_id,
            "final_fare": total_fare,
            "base_fare": base_fare,
            "distance_fare": round(distance_fare * surge_multiplier, 2),
            "time_fare": round(time_fare * surge_multiplier, 2),
            "surge_multiplier": surge_multiplier,
            "actual_distance_km": actual_distance_km,
            "actual_duration_minutes": actual_duration_minutes,
            "currency": "USD"
        }
    
    def _extract_features(
        self,
        distance_km: float,
        duration_minutes: int,
        pickup_lat: float,
        pickup_lon: float,
        dropoff_lat: float,
        dropoff_lon: float
    ) -> np.ndarray:
        """Extract features for ML model"""
        
        now = datetime.now()
        
        features = [
            distance_km,
            duration_minutes,
            now.hour,  # time_of_day
            now.weekday(),  # day_of_week (0=Monday, 6=Sunday)
            1.0  # demand_factor (placeholder)
        ]
        
        return np.array([features])
    
    def _calculate_rule_based_fare(self, distance_km: float, duration_minutes: int) -> float:
        """Fallback rule-based fare calculation"""
        base_fare = settings.BASE_FARE
        distance_fare = distance_km * settings.COST_PER_KM
        time_fare = duration_minutes * settings.COST_PER_MINUTE
        return base_fare + distance_fare + time_fare
    
    def _calculate_surge_multiplier(self, latitude: float = None, longitude: float = None) -> float:
        """
        Calculate current surge multiplier based on demand
        
        Uses SurgeService to analyze:
        - Active ride requests vs available drivers in the area
        - Time-based factors (peak hours, weekends)
        """
        
        if latitude is not None and longitude is not None:
            return self.surge_service.calculate_surge_multiplier(latitude, longitude)
        
        # Fallback: try to get global surge from Redis
        try:
            surge_key = "surge:current"
            surge = self.redis_client.get(surge_key)
            
            if surge:
                multiplier = float(surge)
                return min(multiplier, settings.SURGE_MULTIPLIER_MAX)
            
        except Exception as e:
            logger.error(f"Error getting surge from Redis: {e}")
        
        # Default: no surge
        return 1.0
    
    def _get_historical_surge(self, timestamp: datetime) -> float:
        """Get surge multiplier from historical data"""
        
        try:
            # Try to get from Redis using timestamp
            surge_key = f"surge:historical:{timestamp.strftime('%Y%m%d%H')}"
            surge = self.redis_client.get(surge_key)
            
            if surge:
                return float(surge)
                
        except Exception as e:
            logger.error(f"Error getting historical surge: {e}")
        
        # Default: no surge
        return 1.0
