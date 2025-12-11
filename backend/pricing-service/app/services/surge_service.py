import logging
from datetime import datetime
from typing import Dict
import redis
import math

from app.core.config import settings

logger = logging.getLogger(__name__)


class SurgeService:
    """Service for calculating surge pricing multipliers"""
    
    def __init__(self):
        self.redis_client = redis.Redis(
            host=settings.REDIS_HOST,
            port=settings.REDIS_PORT,
            db=settings.REDIS_DB,
            decode_responses=True
        )
        self.max_surge = settings.SURGE_MULTIPLIER_MAX
    
    def calculate_surge_multiplier(
        self,
        latitude: float,
        longitude: float,
        timestamp: datetime = None
    ) -> float:
        """
        Calculate surge multiplier based on:
        - Ride density in the area (demand)
        - Available drivers in the area (supply)
        - Time-based factors (peak hours, weekends)
        
        Returns surge multiplier between 1.0 and SURGE_MULTIPLIER_MAX
        """
        
        if timestamp is None:
            timestamp = datetime.now()
        
        # Calculate geohash for the location (simplified - using grid)
        geohash = self._get_geohash(latitude, longitude)
        
        # Get demand-supply ratio
        demand_supply_multiplier = self._calculate_demand_supply_multiplier(geohash)
        
        # Get time-based multiplier
        time_multiplier = self._calculate_time_multiplier(timestamp)
        
        # Combine multipliers
        surge_multiplier = 1.0 + (demand_supply_multiplier - 1.0) * 0.7 + (time_multiplier - 1.0) * 0.3
        
        # Cap at maximum
        surge_multiplier = min(surge_multiplier, self.max_surge)
        surge_multiplier = max(surge_multiplier, 1.0)
        
        # Round to 1 decimal place
        surge_multiplier = round(surge_multiplier, 1)
        
        logger.info(f"Surge multiplier for {geohash} at {timestamp}: {surge_multiplier}x")
        
        return surge_multiplier
    
    def _get_geohash(self, latitude: float, longitude: float, precision: int = 2) -> str:
        """
        Get simplified geohash for location
        Divides world into grid cells
        """
        # Simple grid: divide into 0.1 degree cells
        lat_cell = int(latitude * 10)
        lon_cell = int(longitude * 10)
        return f"{lat_cell}_{lon_cell}"
    
    def _calculate_demand_supply_multiplier(self, geohash: str) -> float:
        """
        Calculate multiplier based on demand/supply ratio in the area
        
        Demand = active ride requests
        Supply = available drivers
        """
        
        try:
            # Get active rides in area from Redis
            rides_key = f"area:rides:{geohash}"
            active_rides = self.redis_client.get(rides_key)
            active_rides = int(active_rides) if active_rides else 0
            
            # Get available drivers in area from Redis
            drivers_key = f"area:drivers:{geohash}"
            available_drivers = self.redis_client.get(drivers_key)
            available_drivers = int(available_drivers) if available_drivers else 1  # Avoid division by zero
            
            # Calculate ratio
            if available_drivers == 0:
                ratio = self.max_surge
            else:
                ratio = active_rides / available_drivers
            
            # Convert ratio to multiplier
            # ratio < 0.5: no surge (1.0x)
            # ratio = 1.0: moderate surge (1.5x)
            # ratio > 2.0: high surge (up to max)
            
            if ratio < 0.5:
                multiplier = 1.0
            elif ratio < 1.0:
                multiplier = 1.0 + (ratio - 0.5) * 1.0  # Linear from 1.0 to 1.5
            elif ratio < 2.0:
                multiplier = 1.5 + (ratio - 1.0) * 1.0  # Linear from 1.5 to 2.5
            else:
                multiplier = 2.5 + (ratio - 2.0) * 0.5  # Slower growth
            
            multiplier = min(multiplier, self.max_surge)
            
            logger.debug(f"Demand/Supply for {geohash}: {active_rides}/{available_drivers} = {ratio:.2f} -> {multiplier:.1f}x")
            
            return multiplier
            
        except Exception as e:
            logger.error(f"Error calculating demand/supply multiplier: {e}")
            return 1.0
    
    def _calculate_time_multiplier(self, timestamp: datetime) -> float:
        """
        Calculate multiplier based on time factors
        
        Peak hours (7-9 AM, 5-7 PM weekdays): 1.3x
        Weekend nights (Fri-Sat 10 PM - 2 AM): 1.5x
        Regular hours: 1.0x
        """
        
        hour = timestamp.hour
        weekday = timestamp.weekday()  # 0=Monday, 6=Sunday
        
        # Weekend nights (Friday and Saturday 10 PM - 2 AM)
        if weekday in [4, 5]:  # Friday or Saturday
            if hour >= 22 or hour <= 2:
                return 1.5
        
        # Weekday peak hours
        if weekday < 5:  # Monday to Friday
            # Morning rush (7-9 AM)
            if 7 <= hour < 9:
                return 1.3
            # Evening rush (5-7 PM)
            if 17 <= hour < 19:
                return 1.3
        
        # Regular hours
        return 1.0
    
    def update_area_stats(self, geohash: str, active_rides: int, available_drivers: int):
        """
        Update area statistics in Redis
        Used by matching service to track demand/supply
        """
        
        try:
            rides_key = f"area:rides:{geohash}"
            drivers_key = f"area:drivers:{geohash}"
            
            # Set with 5 minute expiration
            self.redis_client.setex(rides_key, 300, active_rides)
            self.redis_client.setex(drivers_key, 300, available_drivers)
            
            logger.debug(f"Updated area stats for {geohash}: {active_rides} rides, {available_drivers} drivers")
            
        except Exception as e:
            logger.error(f"Error updating area stats: {e}")
    
    def get_surge_for_area(self, geohash: str) -> float:
        """Get current surge multiplier for a specific area"""
        
        try:
            surge_key = f"surge:area:{geohash}"
            surge = self.redis_client.get(surge_key)
            
            if surge:
                return float(surge)
            
        except Exception as e:
            logger.error(f"Error getting surge for area: {e}")
        
        return 1.0
    
    def set_surge_for_area(self, geohash: str, multiplier: float, ttl: int = 300):
        """Set surge multiplier for a specific area"""
        
        try:
            surge_key = f"surge:area:{geohash}"
            self.redis_client.setex(surge_key, ttl, multiplier)
            
            logger.info(f"Set surge for {geohash}: {multiplier}x (TTL: {ttl}s)")
            
        except Exception as e:
            logger.error(f"Error setting surge for area: {e}")
