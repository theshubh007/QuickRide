import React, { useState, useEffect } from 'react';
import { useDispatch } from 'react-redux';
import { Ride, clearPendingRequest, setActiveRide } from '../store/slices/rideSlice';
import { updateDriverStatus } from '../store/slices/driverSlice';
import { rideService } from '../services/rideService';
import './RideRequestNotification.css';

interface RideRequestNotificationProps {
  ride: Ride;
}

const TIMEOUT_SECONDS = 60;

const RideRequestNotification: React.FC<RideRequestNotificationProps> = ({ ride }) => {
  const dispatch = useDispatch();
  const [timeLeft, setTimeLeft] = useState(TIMEOUT_SECONDS);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    // Countdown timer
    const timer = setInterval(() => {
      setTimeLeft((prev) => {
        if (prev <= 1) {
          clearInterval(timer);
          handleTimeout();
          return 0;
        }
        return prev - 1;
      });
    }, 1000);

    return () => clearInterval(timer);
  }, []);

  const handleTimeout = () => {
    // Auto-dismiss on timeout
    dispatch(clearPendingRequest());
  };

  const handleAccept = async () => {
    setError('');
    setLoading(true);

    try {
      const acceptedRide = await rideService.acceptRide(ride.id);
      dispatch(setActiveRide(acceptedRide));
      dispatch(clearPendingRequest());
      dispatch(updateDriverStatus('BUSY'));
    } catch (err: any) {
      setError(err.response?.data?.message || 'Failed to accept ride');
    } finally {
      setLoading(false);
    }
  };

  const handleReject = async () => {
    setError('');
    setLoading(true);

    try {
      await rideService.rejectRide(ride.id);
      dispatch(clearPendingRequest());
    } catch (err: any) {
      setError(err.response?.data?.message || 'Failed to reject ride');
    } finally {
      setLoading(false);
    }
  };

  const formatTime = (seconds: number) => {
    const mins = Math.floor(seconds / 60);
    const secs = seconds % 60;
    return `${mins}:${secs.toString().padStart(2, '0')}`;
  };

  const calculateDistance = () => {
    // Simple distance calculation (can be improved with actual distance from API)
    const lat1 = ride.pickup.lat;
    const lon1 = ride.pickup.lng;
    const lat2 = ride.dropoff.lat;
    const lon2 = ride.dropoff.lng;
    
    const R = 6371; // Earth's radius in km
    const dLat = (lat2 - lat1) * Math.PI / 180;
    const dLon = (lon2 - lon1) * Math.PI / 180;
    const a = Math.sin(dLat/2) * Math.sin(dLat/2) +
              Math.cos(lat1 * Math.PI / 180) * Math.cos(lat2 * Math.PI / 180) *
              Math.sin(dLon/2) * Math.sin(dLon/2);
    const c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1-a));
    const distance = R * c;
    
    return distance.toFixed(1);
  };

  return (
    <div className="ride-request-notification">
      <div className="notification-header">
        <h2>New Ride Request</h2>
        <div className={`countdown ${timeLeft <= 10 ? 'urgent' : ''}`}>
          {formatTime(timeLeft)}
        </div>
      </div>

      <div className="ride-details">
        <div className="detail-row">
          <span className="label">Pickup:</span>
          <span className="value">{ride.pickup.address || `${ride.pickup.lat.toFixed(4)}, ${ride.pickup.lng.toFixed(4)}`}</span>
        </div>
        <div className="detail-row">
          <span className="label">Dropoff:</span>
          <span className="value">{ride.dropoff.address || `${ride.dropoff.lat.toFixed(4)}, ${ride.dropoff.lng.toFixed(4)}`}</span>
        </div>
        <div className="detail-row">
          <span className="label">Distance:</span>
          <span className="value">{calculateDistance()} km</span>
        </div>
        <div className="detail-row">
          <span className="label">Fare:</span>
          <span className="value fare">${ride.fare.toFixed(2)}</span>
        </div>
      </div>

      {error && <div className="error-message">{error}</div>}

      <div className="action-buttons">
        <button
          className="btn btn-primary"
          onClick={handleAccept}
          disabled={loading || timeLeft === 0}
        >
          {loading ? 'Accepting...' : 'Accept'}
        </button>
        <button
          className="btn btn-secondary"
          onClick={handleReject}
          disabled={loading || timeLeft === 0}
        >
          {loading ? 'Rejecting...' : 'Reject'}
        </button>
      </div>
    </div>
  );
};

export default RideRequestNotification;
