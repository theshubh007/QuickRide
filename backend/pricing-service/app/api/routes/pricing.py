from fastapi import APIRouter, Request, HTTPException
import logging
import time

from app.schemas.pricing import (
    FareEstimateRequest,
    FareEstimateResponse,
    FareCalculateRequest,
    FareCalculateResponse
)
from app.services.pricing_service import PricingService

router = APIRouter()
logger = logging.getLogger(__name__)


@router.post("/estimate", response_model=FareEstimateResponse)
async def estimate_fare(request: Request, fare_request: FareEstimateRequest):
    """
    Estimate fare for a ride based on pickup and dropoff locations
    
    - Calls Mapbox API to get route distance and duration
    - Uses ML model to predict base fare
    - Applies surge multiplier based on current demand
    - Returns fare estimate within 2 seconds
    """
    
    start_time = time.time()
    
    try:
        # Get model loader from app state
        model_loader = request.app.state.model_loader
        
        # Create pricing service
        pricing_service = PricingService(model_loader)
        
        # Estimate fare
        result = await pricing_service.estimate_fare(
            pickup_lat=fare_request.pickup_latitude,
            pickup_lon=fare_request.pickup_longitude,
            dropoff_lat=fare_request.dropoff_latitude,
            dropoff_lon=fare_request.dropoff_longitude,
            vehicle_type=fare_request.vehicle_type
        )
        
        elapsed_time = time.time() - start_time
        logger.info(f"Fare estimation completed in {elapsed_time:.3f}s")
        
        if elapsed_time > 2.0:
            logger.warning(f"Fare estimation took longer than 2s: {elapsed_time:.3f}s")
        
        return FareEstimateResponse(**result)
        
    except Exception as e:
        logger.error(f"Error estimating fare: {e}")
        raise HTTPException(status_code=500, detail=f"Error estimating fare: {str(e)}")


@router.post("/calculate", response_model=FareCalculateResponse)
async def calculate_final_fare(request: Request, fare_request: FareCalculateRequest):
    """
    Calculate final fare for a completed ride
    
    - Uses actual distance and duration from ride data
    - Applies surge multiplier from ride start time
    - Returns final fare amount
    """
    
    try:
        # Get model loader from app state
        model_loader = request.app.state.model_loader
        
        # Create pricing service
        pricing_service = PricingService(model_loader)
        
        # Calculate final fare
        result = pricing_service.calculate_final_fare(
            ride_id=fare_request.ride_id,
            actual_distance_km=fare_request.actual_distance_km,
            actual_duration_minutes=fare_request.actual_duration_minutes,
            ride_start_time=fare_request.ride_start_time,
            vehicle_type=fare_request.vehicle_type
        )
        
        logger.info(f"Final fare calculated for ride {fare_request.ride_id}: ${result['final_fare']}")
        
        return FareCalculateResponse(**result)
        
    except Exception as e:
        logger.error(f"Error calculating final fare: {e}")
        raise HTTPException(status_code=500, detail=f"Error calculating final fare: {str(e)}")
