import pytest
from unittest.mock import Mock, patch, MagicMock
from fastapi.testclient import TestClient
import numpy as np
from datetime import datetime, time
import json

from app.main import app
from app.services.pricing_service import PricingService
from app.services.surge_service import SurgeService
from app.core.model_loader import ModelLoader


client = TestClient(app)


class TestPricingService:
    
    @pytest.fixture
    def mock_model_loader(self):
        mock_loader = Mock(spec=ModelLoader)
        mock_model = Mock()
        mock_model.predict.return_value = np.array([15.50])
        mock_loader.get_model.return_value = mock_model
        return mock_loader
    
    @pytest.fixture
    def pricing_service(self, mock_model_loader):
        return PricingService(mock_model_loader)
    
    @pytest.fixture
    def sample_ride_data(self):
        return {
            "pickup_latitude": 37.7749,
            "pickup_longitude": -122.4194,
            "dropoff_latitude": 37.7849,
            "dropoff_longitude": -122.4094,
            "distance": 5.2,
            "duration": 15,
            "time_of_day": 14,
            "day_of_week": 2,
            "pickup_area": "downtown",
            "dropoff_area": "mission"
        }
    
    def test_extract_features_returns_correct_array(self, pricing_service, sample_ride_data):
        """Test that feature extraction returns correct numpy array"""
        features = pricing_service.extract_features(sample_ride_data)
        
        assert isinstance(features, np.ndarray)
        assert len(features) == 10  # Expected number of features
        assert features[0] == 5.2  # distance
        assert features[1] == 15   # duration
        assert features[2] == 14   # time_of_day
        assert features[3] == 2    # day_of_week
    
    def test_calculate_base_fare_with_valid_features(self, pricing_service, sample_ride_data):
        """Test base fare calculation with valid input"""
        base_fare = pricing_service.calculate_base_fare(sample_ride_data)
        
        assert isinstance(base_fare, float)
        assert base_fare == 15.50
        pricing_service.model_loader.get_model.assert_called_once()
    
    def test_calculate_base_fare_with_model_error(self, pricing_service, sample_ride_data):
        """Test base fare calculation when model prediction fails"""
        pricing_service.model_loader.get_model.return_value.predict.side_effect = Exception("Model error")
        
        # Should fall back to distance-based calculation
        base_fare = pricing_service.calculate_base_fare(sample_ride_data)
        
        assert isinstance(base_fare, float)
        assert base_fare > 0
        # Should be distance * base_rate + base_fare
        expected = 5.2 * 2.5 + 3.0  # distance * rate + base
        assert abs(base_fare - expected) < 0.01
    
    def test_estimate_fare_with_surge(self, pricing_service, sample_ride_data):
        """Test fare estimation with surge pricing"""
        with patch.object(pricing_service, 'surge_service') as mock_surge:
            mock_surge.calculate_surge_multiplier.return_value = 1.5
            
            estimated_fare = pricing_service.estimate_fare(sample_ride_data)
            
            assert isinstance(estimated_fare, dict)
            assert 'base_fare' in estimated_fare
            assert 'surge_multiplier' in estimated_fare
            assert 'final_fare' in estimated_fare
            assert estimated_fare['surge_multiplier'] == 1.5
            assert estimated_fare['final_fare'] == estimated_fare['base_fare'] * 1.5
    
    def test_calculate_final_fare_with_actual_data(self, pricing_service):
        """Test final fare calculation with actual ride data"""
        ride_data = {
            "distance": 6.8,
            "duration": 22,
            "time_of_day": 18,  # Peak hour
            "day_of_week": 5,   # Friday
            "pickup_latitude": 37.7749,
            "pickup_longitude": -122.4194,
            "dropoff_latitude": 37.7849,
            "dropoff_longitude": -122.4094,
            "pickup_area": "downtown",
            "dropoff_area": "mission",
            "surge_multiplier": 1.3
        }
        
        final_fare = pricing_service.calculate_final_fare(ride_data)
        
        assert isinstance(final_fare, float)
        assert final_fare > 0
        # Should be base_fare * surge_multiplier
        expected_base = 15.50  # From mock model
        expected_final = expected_base * 1.3
        assert abs(final_fare - expected_final) < 0.01


class TestSurgeService:
    
    @pytest.fixture
    def surge_service(self):
        return SurgeService()
    
    def test_calculate_surge_multiplier_normal_demand(self, surge_service):
        """Test surge calculation with normal demand"""
        with patch.object(surge_service, 'get_area_demand') as mock_demand:
            mock_demand.return_value = 0.3  # 30% demand
            
            multiplier = surge_service.calculate_surge_multiplier(
                37.7749, -122.4194, datetime.now()
            )
            
            assert isinstance(multiplier, float)
            assert 1.0 <= multiplier <= 1.2  # Normal surge range
    
    def test_calculate_surge_multiplier_high_demand(self, surge_service):
        """Test surge calculation with high demand"""
        with patch.object(surge_service, 'get_area_demand') as mock_demand:
            mock_demand.return_value = 0.8  # 80% demand
            
            multiplier = surge_service.calculate_surge_multiplier(
                37.7749, -122.4194, datetime.now()
            )
            
            assert isinstance(multiplier, float)
            assert multiplier > 1.5  # High surge
    
    def test_calculate_surge_multiplier_peak_hours(self, surge_service):
        """Test surge calculation during peak hours"""
        peak_time = datetime.combine(datetime.today(), time(18, 0))  # 6 PM
        
        with patch.object(surge_service, 'get_area_demand') as mock_demand:
            mock_demand.return_value = 0.5
            
            multiplier = surge_service.calculate_surge_multiplier(
                37.7749, -122.4194, peak_time
            )
            
            assert isinstance(multiplier, float)
            assert multiplier >= 1.2  # Peak hour bonus
    
    def test_get_time_multiplier_peak_hours(self, surge_service):
        """Test time multiplier during peak hours"""
        # Morning peak
        morning_peak = time(8, 0)
        multiplier = surge_service.get_time_multiplier(morning_peak, 1)  # Monday
        assert multiplier == 1.2
        
        # Evening peak
        evening_peak = time(18, 0)
        multiplier = surge_service.get_time_multiplier(evening_peak, 1)  # Monday
        assert multiplier == 1.3
        
        # Weekend evening
        weekend_evening = time(20, 0)
        multiplier = surge_service.get_time_multiplier(weekend_evening, 6)  # Saturday
        assert multiplier == 1.4
    
    def test_get_time_multiplier_off_peak(self, surge_service):
        """Test time multiplier during off-peak hours"""
        off_peak = time(14, 0)  # 2 PM
        multiplier = surge_service.get_time_multiplier(off_peak, 2)  # Tuesday
        assert multiplier == 1.0


class TestPricingAPI:
    
    def test_estimate_fare_endpoint_success(self):
        """Test fare estimation endpoint with valid data"""
        request_data = {
            "pickup_latitude": 37.7749,
            "pickup_longitude": -122.4194,
            "dropoff_latitude": 37.7849,
            "dropoff_longitude": -122.4094
        }
        
        with patch('app.services.mapbox_service.MapboxService.calculate_route') as mock_route:
            mock_route.return_value = {
                "distance": 5.2,
                "duration": 15,
                "route": []
            }
            
            response = client.post("/api/v1/pricing/estimate", json=request_data)
            
            assert response.status_code == 200
            data = response.json()
            assert "base_fare" in data
            assert "surge_multiplier" in data
            assert "final_fare" in data
            assert "estimated_duration" in data
            assert data["final_fare"] > 0
    
    def test_estimate_fare_endpoint_invalid_coordinates(self):
        """Test fare estimation with invalid coordinates"""
        request_data = {
            "pickup_latitude": 200.0,  # Invalid latitude
            "pickup_longitude": -122.4194,
            "dropoff_latitude": 37.7849,
            "dropoff_longitude": -122.4094
        }
        
        response = client.post("/api/v1/pricing/estimate", json=request_data)
        assert response.status_code == 422  # Validation error
    
    def test_calculate_final_fare_endpoint_success(self):
        """Test final fare calculation endpoint"""
        request_data = {
            "ride_id": "ride-123",
            "distance": 6.8,
            "duration": 22,
            "pickup_latitude": 37.7749,
            "pickup_longitude": -122.4194,
            "dropoff_latitude": 37.7849,
            "dropoff_longitude": -122.4094,
            "surge_multiplier": 1.3
        }
        
        response = client.post("/api/v1/pricing/calculate", json=request_data)
        
        assert response.status_code == 200
        data = response.json()
        assert "ride_id" in data
        assert "final_fare" in data
        assert data["final_fare"] > 0
    
    def test_calculate_final_fare_endpoint_missing_data(self):
        """Test final fare calculation with missing required data"""
        request_data = {
            "ride_id": "ride-123"
            # Missing required fields
        }
        
        response = client.post("/api/v1/pricing/calculate", json=request_data)
        assert response.status_code == 422  # Validation error
    
    def test_health_check_endpoint(self):
        """Test health check endpoint"""
        response = client.get("/health")
        
        assert response.status_code == 200
        data = response.json()
        assert data["status"] == "healthy"
        assert "model_loaded" in data
        assert "timestamp" in data


class TestModelLoader:
    
    @pytest.fixture
    def model_loader(self):
        return ModelLoader()
    
    def test_load_model_success(self, model_loader):
        """Test successful model loading"""
        with patch('joblib.load') as mock_load:
            mock_model = Mock()
            mock_load.return_value = mock_model
            
            model_loader.load_model()
            
            assert model_loader.model is not None
            assert model_loader.is_loaded is True
            mock_load.assert_called_once()
    
    def test_load_model_file_not_found(self, model_loader):
        """Test model loading when file doesn't exist"""
        with patch('joblib.load') as mock_load:
            mock_load.side_effect = FileNotFoundError("Model file not found")
            
            model_loader.load_model()
            
            assert model_loader.model is None
            assert model_loader.is_loaded is False
    
    def test_get_model_when_loaded(self, model_loader):
        """Test getting model when it's loaded"""
        mock_model = Mock()
        model_loader.model = mock_model
        model_loader.is_loaded = True
        
        result = model_loader.get_model()
        assert result == mock_model
    
    def test_get_model_when_not_loaded(self, model_loader):
        """Test getting model when it's not loaded"""
        model_loader.model = None
        model_loader.is_loaded = False
        
        with pytest.raises(RuntimeError, match="Model not loaded"):
            model_loader.get_model()


if __name__ == "__main__":
    pytest.main([__file__])