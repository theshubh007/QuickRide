from pydantic import BaseModel, Field
from typing import Optional
from datetime import datetime


class FareEstimateRequest(BaseModel):
    pickup_latitude: float = Field(..., ge=-90, le=90, description="Pickup latitude")
    pickup_longitude: float = Field(..., ge=-180, le=180, description="Pickup longitude")
    dropoff_latitude: float = Field(..., ge=-90, le=90, description="Dropoff latitude")
    dropoff_longitude: float = Field(..., ge=-180, le=180, description="Dropoff longitude")
    vehicle_type: Optional[str] = Field(default="SEDAN", description="Vehicle type")
    
    class Config:
        json_schema_extra = {
            "example": {
                "pickup_latitude": 37.7749,
                "pickup_longitude": -122.4194,
                "dropoff_latitude": 37.8044,
                "dropoff_longitude": -122.2712,
                "vehicle_type": "SEDAN"
            }
        }


class FareEstimateResponse(BaseModel):
    estimated_fare: float = Field(..., description="Estimated fare in USD")
    base_fare: float = Field(..., description="Base fare component")
    distance_fare: float = Field(..., description="Distance-based fare component")
    time_fare: float = Field(..., description="Time-based fare component")
    surge_multiplier: float = Field(..., description="Current surge multiplier")
    distance_km: float = Field(..., description="Estimated distance in kilometers")
    duration_minutes: int = Field(..., description="Estimated duration in minutes")
    currency: str = Field(default="USD", description="Currency code")
    
    class Config:
        json_schema_extra = {
            "example": {
                "estimated_fare": 25.50,
                "base_fare": 5.00,
                "distance_fare": 15.00,
                "time_fare": 3.50,
                "surge_multiplier": 1.2,
                "distance_km": 6.0,
                "duration_minutes": 15,
                "currency": "USD"
            }
        }


class FareCalculateRequest(BaseModel):
    ride_id: str = Field(..., description="Ride ID")
    actual_distance_km: float = Field(..., gt=0, description="Actual distance traveled in km")
    actual_duration_minutes: int = Field(..., gt=0, description="Actual duration in minutes")
    ride_start_time: datetime = Field(..., description="Ride start timestamp")
    vehicle_type: Optional[str] = Field(default="SEDAN", description="Vehicle type")
    
    class Config:
        json_schema_extra = {
            "example": {
                "ride_id": "ride-123",
                "actual_distance_km": 6.5,
                "actual_duration_minutes": 18,
                "ride_start_time": "2024-01-15T10:30:00Z",
                "vehicle_type": "SEDAN"
            }
        }


class FareCalculateResponse(BaseModel):
    ride_id: str = Field(..., description="Ride ID")
    final_fare: float = Field(..., description="Final calculated fare in USD")
    base_fare: float = Field(..., description="Base fare component")
    distance_fare: float = Field(..., description="Distance-based fare component")
    time_fare: float = Field(..., description="Time-based fare component")
    surge_multiplier: float = Field(..., description="Applied surge multiplier")
    actual_distance_km: float = Field(..., description="Actual distance in kilometers")
    actual_duration_minutes: int = Field(..., description="Actual duration in minutes")
    currency: str = Field(default="USD", description="Currency code")
    
    class Config:
        json_schema_extra = {
            "example": {
                "ride_id": "ride-123",
                "final_fare": 28.75,
                "base_fare": 5.00,
                "distance_fare": 16.25,
                "time_fare": 4.50,
                "surge_multiplier": 1.3,
                "actual_distance_km": 6.5,
                "actual_duration_minutes": 18,
                "currency": "USD"
            }
        }
