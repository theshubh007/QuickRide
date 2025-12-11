import httpx
import logging
from typing import Tuple, Optional

from app.core.config import settings

logger = logging.getLogger(__name__)


class MapboxService:
    """Service for interacting with Mapbox API"""
    
    def __init__(self):
        self.api_key = settings.MAPBOX_API_KEY
        self.api_url = settings.MAPBOX_API_URL
        self.timeout = settings.REQUEST_TIMEOUT
    
    async def get_route_info(
        self,
        pickup_lon: float,
        pickup_lat: float,
        dropoff_lon: float,
        dropoff_lat: float
    ) -> Tuple[float, int]:
        """
        Get route distance and duration from Mapbox Directions API
        
        Returns:
            Tuple of (distance_km, duration_minutes)
        """
        
        # If no API key, use Haversine distance estimation
        if not self.api_key:
            logger.warning("No Mapbox API key configured, using Haversine estimation")
            distance_km = self._calculate_haversine_distance(
                pickup_lat, pickup_lon, dropoff_lat, dropoff_lon
            )
            # Estimate duration: assume average speed of 30 km/h in city
            duration_minutes = int((distance_km / 30) * 60)
            return distance_km, duration_minutes
        
        try:
            # Mapbox Directions API endpoint
            coordinates = f"{pickup_lon},{pickup_lat};{dropoff_lon},{dropoff_lat}"
            url = f"{self.api_url}/directions/v5/mapbox/driving/{coordinates}"
            
            params = {
                "access_token": self.api_key,
                "geometries": "geojson",
                "overview": "simplified"
            }
            
            async with httpx.AsyncClient(timeout=self.timeout) as client:
                response = await client.get(url, params=params)
                response.raise_for_status()
                
                data = response.json()
                
                if data.get("routes"):
                    route = data["routes"][0]
                    distance_meters = route["distance"]
                    duration_seconds = route["duration"]
                    
                    distance_km = round(distance_meters / 1000, 2)
                    duration_minutes = int(duration_seconds / 60)
                    
                    logger.info(f"Mapbox route: {distance_km}km, {duration_minutes}min")
                    return distance_km, duration_minutes
                else:
                    logger.warning("No routes found from Mapbox, using Haversine")
                    return self._fallback_estimation(pickup_lat, pickup_lon, dropoff_lat, dropoff_lon)
                    
        except Exception as e:
            logger.error(f"Error calling Mapbox API: {e}")
            return self._fallback_estimation(pickup_lat, pickup_lon, dropoff_lat, dropoff_lon)
    
    def _fallback_estimation(
        self,
        pickup_lat: float,
        pickup_lon: float,
        dropoff_lat: float,
        dropoff_lon: float
    ) -> Tuple[float, int]:
        """Fallback to Haversine distance calculation"""
        distance_km = self._calculate_haversine_distance(
            pickup_lat, pickup_lon, dropoff_lat, dropoff_lon
        )
        duration_minutes = int((distance_km / 30) * 60)
        return distance_km, duration_minutes
    
    @staticmethod
    def _calculate_haversine_distance(
        lat1: float,
        lon1: float,
        lat2: float,
        lon2: float
    ) -> float:
        """Calculate distance between two points using Haversine formula"""
        import math
        
        R = 6371  # Earth's radius in kilometers
        
        lat1_rad = math.radians(lat1)
        lat2_rad = math.radians(lat2)
        delta_lat = math.radians(lat2 - lat1)
        delta_lon = math.radians(lon2 - lon1)
        
        a = (math.sin(delta_lat / 2) ** 2 +
             math.cos(lat1_rad) * math.cos(lat2_rad) *
             math.sin(delta_lon / 2) ** 2)
        
        c = 2 * math.atan2(math.sqrt(a), math.sqrt(1 - a))
        distance = R * c
        
        return round(distance, 2)
