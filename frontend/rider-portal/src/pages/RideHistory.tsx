import React, { useEffect, useState } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { RootState } from '../store';
import { setRideHistory } from '../store/slices/rideSlice';
import { rideService } from '../services/rideService';
import Navigation from '../components/Navigation';
import './RideHistory.css';

interface Ride {
  id: string;
  pickup: { address?: string };
  dropoff: { address?: string };
  status: string;
  fare: number;
  createdAt: string;
  completedAt?: string;
}

const RideHistory: React.FC = () => {
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [page, setPage] = useState(0);
  const [hasMore, setHasMore] = useState(true);

  const dispatch = useDispatch();
  const { rideHistory } = useSelector((state: RootState) => state.ride);

  useEffect(() => {
    loadRideHistory();
  }, [page]);

  const loadRideHistory = async () => {
    setLoading(true);
    setError(null);

    try {
      const rides = await rideService.getRideHistory(page, 10);
      
      if (page === 0) {
        dispatch(setRideHistory(rides));
      } else {
        dispatch(setRideHistory([...rideHistory, ...rides]));
      }

      setHasMore(rides.length === 10);
    } catch (err: any) {
      setError('Failed to load ride history');
      console.error('Error loading ride history:', err);
    } finally {
      setLoading(false);
    }
  };

  const formatDate = (dateString: string) => {
    const date = new Date(dateString);
    return date.toLocaleDateString('en-US', {
      month: 'short',
      day: 'numeric',
      year: 'numeric',
      hour: '2-digit',
      minute: '2-digit',
    });
  };

  const getStatusBadge = (status: string) => {
    const statusColors: { [key: string]: string } = {
      COMPLETED: '#10b981',
      CANCELLED: '#ef4444',
      REQUESTED: '#f59e0b',
      ASSIGNED: '#3b82f6',
      ACCEPTED: '#10b981',
      STARTED: '#8b5cf6',
    };

    return (
      <span
        className="status-badge"
        style={{ backgroundColor: statusColors[status] || '#6b7280' }}
      >
        {status}
      </span>
    );
  };

  const loadMore = () => {
    setPage(page + 1);
  };

  return (
    <div className="ride-history-page">
      <Navigation />
      <div className="ride-history-container">
        <h1>Ride History</h1>

        {error && <div className="error-message">{error}</div>}

        {rideHistory.length === 0 && !loading ? (
          <div className="empty-state">
            <p>No rides yet</p>
            <p className="empty-subtitle">Your ride history will appear here</p>
          </div>
        ) : (
          <div className="rides-list">
            {rideHistory.map((ride: Ride) => (
              <div key={ride.id} className="ride-card">
                <div className="ride-header">
                  <span className="ride-date">{formatDate(ride.createdAt)}</span>
                  {getStatusBadge(ride.status)}
                </div>

                <div className="ride-locations">
                  <div className="location-item">
                    <div className="location-icon pickup">●</div>
                    <div className="location-text">
                      <span className="location-label">Pickup</span>
                      <span className="location-address">
                        {ride.pickup.address || 'Location not available'}
                      </span>
                    </div>
                  </div>

                  <div className="location-divider"></div>

                  <div className="location-item">
                    <div className="location-icon dropoff">●</div>
                    <div className="location-text">
                      <span className="location-label">Dropoff</span>
                      <span className="location-address">
                        {ride.dropoff.address || 'Location not available'}
                      </span>
                    </div>
                  </div>
                </div>

                <div className="ride-footer">
                  <span className="ride-id">Ride #{ride.id.substring(0, 8)}</span>
                  <span className="ride-fare">${ride.fare.toFixed(2)}</span>
                </div>
              </div>
            ))}
          </div>
        )}

        {loading && (
          <div className="loading-spinner">
            <p>Loading...</p>
          </div>
        )}

        {!loading && hasMore && rideHistory.length > 0 && (
          <button className="load-more-button" onClick={loadMore}>
            Load More
          </button>
        )}
      </div>
    </div>
  );
};

export default RideHistory;
