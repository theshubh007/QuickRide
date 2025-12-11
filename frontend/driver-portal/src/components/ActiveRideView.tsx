import React, { useEffect, useRef, useState } from 'react';
import { useDispatch } from 'react-redux';
import mapboxgl from 'mapbox-gl';
import { Ride, setActiveRide, updateRideStatus } from '../store/slices/rideSlice';
import { updateDriverStatus } from '../store/slices/driverSlice';
import { rideService } from '../services/rideService';
import { locationService } from '../services/locationService';
import './ActiveRideView.css';

interface ActiveRideViewProps {
  ride: Ride;
}

mapboxgl.accessToken = process.env.REACT_APP_MAPBOX_TOKEN || '';

const ActiveRideView: React.FC<ActiveRideViewProps> = ({ ride }) => {
  const dispatch = useDispatch();
  const mapContainer = useRef<HTMLDivElement>(null);
  const map = useRef<mapboxgl.Map | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    if (!mapContainer.current || map.current) return;

    // Initialize map
    map.current = new mapboxgl.Map({
      container: mapContainer.current,
      style: 'mapbox://styles/mapbox/streets-v12',
      center: [ride.pickup.lng, ride.pickup.lat],
      zoom: 13,
    });

    // Add pickup marker
    new mapboxgl.Marker({ color: '#4CAF50' })
      .setLngLat([ride.pickup.lng, ride.pickup.lat])
      .setPopup(new mapboxgl.Popup().setHTML('<h3>Pickup</h3>'))
      .addTo(map.current);

    // Add dropoff marker
    new mapboxgl.Marker({ color: '#f44336' })
      .setLngLat([ride.dropoff.lng, ride.dropoff.lat])
      .setPopup(new mapboxgl.Popup().setHTML('<h3>Dropoff</h3>'))
      .addTo(map.current);

    // Fit bounds to show both markers
    const bounds = new mapboxgl.LngLatBounds();
    bounds.extend([ride.pickup.lng, ride.pickup.lat]);
    bounds.extend([ride.dropoff.lng, ride.dropoff.lat]);
    map.current.fitBounds(bounds, { padding: 50 });

    // Start location tracking if ride is started
    if (ride.status === 'STARTED') {
      locationService.startTracking();
    }

    return () => {
      map.current?.remove();
    };
  }, [ride]);

  const handleStartTrip = async () => {
    setError('');
    setLoading(true);

    try {
      const updatedRide = await rideService.updateRideStatus(ride.id, 'STARTED');
      dispatch(setActiveRide(updatedRide));
      dispatch(updateRideStatus({ rideId: ride.id, status: 'STARTED' }));
      
      // Start location tracking
      locationService.startTracking();
    } catch (err: any) {
      setError(err.response?.data?.message || 'Failed to start trip');
    } finally {
      setLoading(false);
    }
  };

  const handleCompleteTrip = async () => {
    setError('');
    setLoading(true);

    try {
      const updatedRide = await rideService.updateRideStatus(ride.id, 'COMPLETED');
      dispatch(setActiveRide(null));
      dispatch(updateDriverStatus('AVAILABLE'));
      
      // Stop location tracking
      locationService.stopTracking();
    } catch (err: any) {
      setError(err.response?.data?.message || 'Failed to complete trip');
    } finally {
      setLoading(false);
    }
  };

  const getStatusText = () => {
    switch (ride.status) {
      case 'ACCEPTED':
        return 'Heading to pickup';
      case 'STARTED':
        return 'Trip in progress';
      default:
        return ride.status;
    }
  };

  const getActionButton = () => {
    if (ride.status === 'ACCEPTED') {
      return (
        <button
          className="btn btn-primary action-btn"
          onClick={handleStartTrip}
          disabled={loading}
        >
          {loading ? 'Starting...' : 'Start Trip'}
        </button>
      );
    } else if (ride.status === 'STARTED') {
      return (
        <button
          className="btn btn-primary action-btn"
          onClick={handleCompleteTrip}
          disabled={loading}
        >
          {loading ? 'Completing...' : 'Complete Trip'}
        </button>
      );
    }
    return null;
  };

  return (
    <div className="active-ride-view">
      <div className="ride-header">
        <h2>Active Ride</h2>
        <span className="ride-status">{getStatusText()}</span>
      </div>

      <div className="map-container" ref={mapContainer}></div>

      <div className="ride-info">
        <div className="info-section">
          <h3>Trip Details</h3>
          <div className="info-row">
            <span className="label">Pickup:</span>
            <span className="value">{ride.pickup.address || `${ride.pickup.lat.toFixed(4)}, ${ride.pickup.lng.toFixed(4)}`}</span>
          </div>
          <div className="info-row">
            <span className="label">Dropoff:</span>
            <span className="value">{ride.dropoff.address || `${ride.dropoff.lat.toFixed(4)}, ${ride.dropoff.lng.toFixed(4)}`}</span>
          </div>
          <div className="info-row">
            <span className="label">Fare:</span>
            <span className="value fare">${ride.fare.toFixed(2)}</span>
          </div>
          <div className="info-row">
            <span className="label">Distance:</span>
            <span className="value">{ride.distance.toFixed(1)} km</span>
          </div>
        </div>

        {error && <div className="error-message">{error}</div>}

        <div className="action-section">
          {getActionButton()}
        </div>
      </div>
    </div>
  );
};

export default ActiveRideView;
