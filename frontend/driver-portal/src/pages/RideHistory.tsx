import React, { useEffect, useState } from 'react';
import { rideService, Ride } from '../services/rideService';
import Navigation from '../components/Navigation';
import './RideHistory.css';

const RideHistory: React.FC = () => {
  const [rides, setRides] = useState<Ride[]>([]);
  const [currentPage, setCurrentPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    loadRideHistory(currentPage);
  }, [currentPage]);

  const loadRideHistory = async (page: number) => {
    setLoading(true);
    setError('');

    try {
      const response = await rideService.getRideHistory(page, 10);
      setRides(response.rides);
      setTotalPages(response.totalPages);
    } catch (err: any) {
      setError(err.response?.data?.message || 'Failed to load ride history');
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

  const handlePreviousPage = () => {
    if (currentPage > 0) {
      setCurrentPage(currentPage - 1);
    }
  };

  const handleNextPage = () => {
    if (currentPage < totalPages - 1) {
      setCurrentPage(currentPage + 1);
    }
  };

  if (loading) {
    return (
      <div>
        <Navigation />
        <div className="container">
          <div className="loading">Loading ride history...</div>
        </div>
      </div>
    );
  }

  if (error) {
    return (
      <div>
        <Navigation />
        <div className="container">
          <div className="error-message">{error}</div>
        </div>
      </div>
    );
  }

  return (
    <div>
      <Navigation />
      <div className="container">
        <div className="history-header">
          <h1>Ride History</h1>
        </div>

        {rides.length === 0 ? (
          <div className="card empty-state">
            <div className="empty-state-icon">🚗</div>
            <h2>No rides yet</h2>
            <p>Your completed rides will appear here</p>
          </div>
        ) : (
          <>
            <div className="rides-list">
              {rides.map((ride) => (
                <div key={ride.id} className="ride-card">
                  <div className="ride-card-header">
                    <div>
                      <div className="ride-date">{formatDate(ride.createdAt)}</div>
                      <span className={`ride-status ${ride.status.toLowerCase()}`}>
                        {ride.status}
                      </span>
                    </div>
                    <div className="ride-fare">${ride.fare.toFixed(2)}</div>
                  </div>

                  <div className="ride-details">
                    <div className="ride-location">
                      <span className="location-icon">📍</span>
                      <div className="location-text">
                        <div className="location-label">Pickup</div>
                        <div className="location-address">
                          {ride.pickup.address || `${ride.pickup.lat.toFixed(4)}, ${ride.pickup.lng.toFixed(4)}`}
                        </div>
                      </div>
                    </div>

                    <div className="ride-location">
                      <span className="location-icon">🎯</span>
                      <div className="location-text">
                        <div className="location-label">Dropoff</div>
                        <div className="location-address">
                          {ride.dropoff.address || `${ride.dropoff.lat.toFixed(4)}, ${ride.dropoff.lng.toFixed(4)}`}
                        </div>
                      </div>
                    </div>

                    <div className="ride-stats">
                      <div className="ride-stat">
                        <span className="ride-stat-label">Distance</span>
                        <span className="ride-stat-value">{ride.distance.toFixed(1)} km</span>
                      </div>
                      <div className="ride-stat">
                        <span className="ride-stat-label">Duration</span>
                        <span className="ride-stat-value">{ride.duration} min</span>
                      </div>
                      {ride.completedAt && (
                        <div className="ride-stat">
                          <span className="ride-stat-label">Completed</span>
                          <span className="ride-stat-value">{formatDate(ride.completedAt)}</span>
                        </div>
                      )}
                    </div>
                  </div>
                </div>
              ))}
            </div>

            {totalPages > 1 && (
              <div className="pagination">
                <button onClick={handlePreviousPage} disabled={currentPage === 0}>
                  Previous
                </button>
                <span>
                  Page {currentPage + 1} of {totalPages}
                </span>
                <button onClick={handleNextPage} disabled={currentPage === totalPages - 1}>
                  Next
                </button>
              </div>
            )}
          </>
        )}
      </div>
    </div>
  );
};

export default RideHistory;
