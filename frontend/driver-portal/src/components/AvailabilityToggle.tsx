import React, { useState } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { RootState } from '../store';
import { updateDriverStatus, setLocationTracking } from '../store/slices/driverSlice';
import { driverService, DriverProfile } from '../services/driverService';
import { locationService } from '../services/locationService';
import './AvailabilityToggle.css';

type DriverStatus = 'AVAILABLE' | 'BUSY' | 'OFFLINE';

const AvailabilityToggle: React.FC = () => {
  const dispatch = useDispatch();
  const { status } = useSelector((state: RootState) => state.driver);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const handleToggle = async () => {
    setError('');
    setLoading(true);

    try {
      const newStatus: DriverStatus = status === 'AVAILABLE' ? 'OFFLINE' : 'AVAILABLE';
      
      await driverService.updateAvailability(newStatus);
      dispatch(updateDriverStatus(newStatus));

      // Start or stop location tracking based on status
      if (newStatus === 'AVAILABLE') {
        locationService.startTracking();
        dispatch(setLocationTracking(true));
      } else {
        locationService.stopTracking();
        dispatch(setLocationTracking(false));
      }
    } catch (err: any) {
      setError(err.response?.data?.message || 'Failed to update availability');
    } finally {
      setLoading(false);
    }
  };

  const getStatusDisplay = () => {
    switch (status) {
      case 'AVAILABLE':
        return { text: 'Available', color: 'green' };
      case 'BUSY':
        return { text: 'Busy', color: 'orange' };
      case 'OFFLINE':
        return { text: 'Offline', color: 'gray' };
      default:
        return { text: 'Unknown', color: 'gray' };
    }
  };

  const statusDisplay = getStatusDisplay();

  return (
    <div className="availability-toggle">
      <div className="status-display">
        <span className={`status-indicator ${statusDisplay.color}`}></span>
        <span className="status-text">{statusDisplay.text}</span>
      </div>
      <button
        className={`toggle-btn ${status === 'AVAILABLE' ? 'active' : ''}`}
        onClick={handleToggle}
        disabled={loading || status === 'BUSY'}
      >
        {loading ? 'Updating...' : status === 'AVAILABLE' ? 'Go Offline' : 'Go Online'}
      </button>
      {error && <div className="error-message">{error}</div>}
    </div>
  );
};

export default AvailabilityToggle;
