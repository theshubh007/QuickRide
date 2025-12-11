import React, { useEffect, useRef, useState } from 'react';
import { useSelector, useDispatch } from 'react-redux';
import mapboxgl from 'mapbox-gl';
import { RootState } from '../store';
import { updateRideStatus, clearActiveRide } from '../store/slices/rideSlice';
import { websocketService } from '../services/websocketService';
import { rideService } from '../services/rideService';
import './RideTracking.css';

mapboxgl.accessToken = process.env.REACT_APP_MAPBOX_TOKEN || '';

interface DriverLocation {
  lat: number;
  lng: number;
}

const RideTracking: React.FC = () => {
  const mapContainer = useRef<HTMLDivElement>(null);
  const map = useRef<mapboxgl.Map | null>(null);
  const driverMarker = useRef<mapboxgl.Marker | null>(null);
  const pickupMarker = useRef<mapboxgl.Marker | null>(null);
  const dropoffMarker = useRef<mapboxgl.Marker | null>(null);

  const [driverLocation, setDriverLocation] = useState<DriverLocation | null>(null);
  const [eta, setEta] = useState<string>('Calculating...');

  const dispatch = useDispatch();
  const { activeRide } = useSelector((state: RootState) => state.ride);
  const { token } = useSelector((state: RootState) => state.auth);

  useEffect(() => {
    if (!activeRide) return;

    // Initialize map
    if (!map.current && mapContainer.current) {
      map.current = new mapboxgl.Map({
        container: mapContainer.current,
        style: 'mapbox://styles/mapbox/streets-v12',
        center: [activeRide.pickup.lng, activeRide.pickup.lat],
        zoom: 14,
      });

      map.current.addControl(new mapboxgl.NavigationControl(), 'top-right');

      // Add pickup marker
      pickupMarker.current = new mapboxgl.Marker({ color: '#667eea' })
        .setLngLat([activeRide.pickup.lng, activeRide.pickup.lat])
        .setPopup(new mapboxgl.Popup().setHTML('<p>Pickup Location</p>'))
        .addTo(map.current);

      // Add dropoff marker
      dropoffMarker.current = new mapboxgl.Marker({ color: '#764ba2' })
        .setLngLat([activeRide.dropoff.lng, activeRide.dropoff.lat])
        .setPopup(new mapboxgl.Popup().setHTML('<p>Dropoff Location</p>'))
        .addTo(map.current);
    }

    // Connect to WebSocket
    if (token) {
      websocketService.connect(token);

      // Subscribe to ride status updates
      const unsubscribeStatus = websocketService.subscribe('RIDE_STATUS_UPDATE', (data) => {
        if (data.rideId === activeRide.id) {
          dispatch(updateRideStatus({ rideId: data.rideId, status: data.status }));
          
          if (data.status === 'COMPLETED' || data.status === 'CANCELLED') {
            setTimeout(() => {
              dispatch(clearActiveRide());
            }, 3000);
          }
        }
      });

      // Subscribe to driver location updates
      const unsubscribeLocation = websocketService.subscribe('DRIVER_LOCATION_UPDATE', (data) => {
        if (data.rideId === activeRide.id) {
          setDriverLocation({ lat: data.lat, lng: data.lng });
          
          // Update driver marker
          if (map.current) {
            if (!driverMarker.current) {
              driverMarker.current = new mapboxgl.Marker({ color: '#10b981' })
                .setLngLat([data.lng, data.lat])
                .setPopup(new mapboxgl.Popup().setHTML('<p>Driver Location</p>'))
                .addTo(map.current);
            } else {
              driverMarker.current.setLngLat([data.lng, data.lat]);
            }

            // Update ETA if provided
            if (data.eta) {
              setEta(data.eta);
            }
          }
        }
      });

      return () => {
        unsubscribeStatus();
        unsubscribeLocation();
        websocketService.disconnect();
      };
    }
  }, [activeRide, token, dispatch]);

  const handleCancelRide = async () => {
    if (!activeRide) return;

    if (window.confirm('Are you sure you want to cancel this ride?')) {
      try {
        await rideService.cancelRide(activeRide.id);
        dispatch(clearActiveRide());
      } catch (error) {
        console.error('Error canceling ride:', error);
      }
    }
  };

  const getStatusDisplay = (status: string) => {
    switch (status) {
      case 'REQUESTED':
        return { text: 'Finding a driver...', color: '#f59e0b' };
      case 'ASSIGNED':
        return { text: 'Driver assigned', color: '#3b82f6' };
      case 'ACCEPTED':
        return { text: 'Driver is on the way', color: '#10b981' };
      case 'STARTED':
        return { text: 'Trip in progress', color: '#8b5cf6' };
      case 'COMPLETED':
        return { text: 'Trip completed', color: '#10b981' };
      case 'CANCELLED':
        return { text: 'Trip cancelled', color: '#ef4444' };
      default:
        return { text: status, color: '#6b7280' };
    }
  };

  if (!activeRide) {
    return null;
  }

  const statusDisplay = getStatusDisplay(activeRide.status);

  return (
    <div className="ride-tracking">
      <div className="ride-tracking-info">
        <div className="status-card" style={{ borderLeftColor: statusDisplay.color }}>
          <h2>Ride Status</h2>
          <p className="status-text" style={{ color: statusDisplay.color }}>
            {statusDisplay.text}
          </p>
        </div>

        {activeRide.status !== 'COMPLETED' && activeRide.status !== 'CANCELLED' && (
          <>
            <div className="info-card">
              <h3>Trip Details</h3>
              <div className="detail-row">
                <span className="label">Pickup:</span>
                <span className="value">{activeRide.pickup.address || 'Location set'}</span>
              </div>
              <div className="detail-row">
                <span className="label">Dropoff:</span>
                <span className="value">{activeRide.dropoff.address || 'Location set'}</span>
              </div>
              <div className="detail-row">
                <span className="label">Fare:</span>
                <span className="value">${activeRide.fare.toFixed(2)}</span>
              </div>
              {driverLocation && (
                <div className="detail-row">
                  <span className="label">ETA:</span>
                  <span className="value">{eta}</span>
                </div>
              )}
            </div>

            {activeRide.status === 'REQUESTED' && (
              <button className="cancel-button" onClick={handleCancelRide}>
                Cancel Ride
              </button>
            )}
          </>
        )}

        {activeRide.status === 'COMPLETED' && (
          <div className="completion-card">
            <h3>Trip Completed!</h3>
            <p>Thank you for riding with QuickRide</p>
            <div className="final-fare">
              <span>Total Fare:</span>
              <span className="amount">${activeRide.fare.toFixed(2)}</span>
            </div>
          </div>
        )}
      </div>

      <div ref={mapContainer} className="map-container" />
    </div>
  );
};

export default RideTracking;
