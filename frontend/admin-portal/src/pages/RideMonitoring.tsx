import React, { useEffect, useState } from 'react';
import Navigation from '../components/Navigation';
import { adminService, Ride } from '../services/adminService';
import './RideMonitoring.css';

const RideMonitoring: React.FC = () => {
  const [rides, setRides] = useState<Ride[]>([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [statusFilter, setStatusFilter] = useState<string>('');
  const [startDate, setStartDate] = useState('');
  const [endDate, setEndDate] = useState('');
  const [selectedRide, setSelectedRide] = useState<Ride | null>(null);
  const [showRideModal, setShowRideModal] = useState(false);

  useEffect(() => {
    fetchRides();
    
    // Auto-refresh every 10 seconds for active rides
    const interval = setInterval(() => {
      if (!statusFilter || statusFilter === 'REQUESTED' || statusFilter === 'ASSIGNED' || 
          statusFilter === 'ACCEPTED' || statusFilter === 'STARTED') {
        fetchRides();
      }
    }, 10000);
    
    return () => clearInterval(interval);
  }, [statusFilter, startDate, endDate]);

  const fetchRides = async () => {
    setLoading(true);
    setError('');
    try {
      const params: any = {};
      if (statusFilter) params.status = statusFilter;
      if (startDate) params.startDate = startDate;
      if (endDate) params.endDate = endDate;
      
      const data = await adminService.getRides(params);
      setRides(data);
    } catch (err: any) {
      setError(err.message || 'Failed to fetch rides');
    } finally {
      setLoading(false);
    }
  };

  const handleViewRide = async (rideId: string) => {
    try {
      const ride = await adminService.getRideById(rideId);
      setSelectedRide(ride);
      setShowRideModal(true);
    } catch (err: any) {
      setError(err.message || 'Failed to fetch ride details');
    }
  };

  const getStatusColor = (status: string) => {
    const colors: { [key: string]: string } = {
      REQUESTED: 'requested',
      ASSIGNED: 'assigned',
      ACCEPTED: 'accepted',
      STARTED: 'started',
      COMPLETED: 'completed',
      CANCELLED: 'cancelled',
    };
    return colors[status] || 'default';
  };

  const formatDateTime = (dateString: string) => {
    const date = new Date(dateString);
    return date.toLocaleString();
  };

  return (
    <div className="ride-monitoring-page">
      <Navigation />
      <div className="ride-monitoring-content">
        <h1>Ride Monitoring</h1>
        
        {error && <div className="error-banner">{error}</div>}
        
        <div className="filters-section">
          <div className="filter-controls">
            <select
              value={statusFilter}
              onChange={(e) => setStatusFilter(e.target.value)}
              className="filter-select"
            >
              <option value="">All Status</option>
              <option value="REQUESTED">Requested</option>
              <option value="ASSIGNED">Assigned</option>
              <option value="ACCEPTED">Accepted</option>
              <option value="STARTED">Started</option>
              <option value="COMPLETED">Completed</option>
              <option value="CANCELLED">Cancelled</option>
            </select>
            
            <div className="date-filters">
              <input
                type="date"
                value={startDate}
                onChange={(e) => setStartDate(e.target.value)}
                className="date-input"
                placeholder="Start Date"
              />
              <span className="date-separator">to</span>
              <input
                type="date"
                value={endDate}
                onChange={(e) => setEndDate(e.target.value)}
                className="date-input"
                placeholder="End Date"
              />
            </div>
            
            <button onClick={fetchRides} className="refresh-btn">
              🔄 Refresh
            </button>
          </div>
        </div>

        {loading ? (
          <div className="loading">Loading rides...</div>
        ) : (
          <div className="rides-table-container">
            <table className="rides-table">
              <thead>
                <tr>
                  <th>Ride ID</th>
                  <th>Rider</th>
                  <th>Driver</th>
                  <th>Pickup</th>
                  <th>Dropoff</th>
                  <th>Status</th>
                  <th>Fare</th>
                  <th>Distance</th>
                  <th>Created</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {rides.length === 0 ? (
                  <tr>
                    <td colSpan={10} className="no-data">No rides found</td>
                  </tr>
                ) : (
                  rides.map((ride) => (
                    <tr key={ride.id}>
                      <td className="ride-id">{ride.id.substring(0, 8)}...</td>
                      <td>{ride.riderName}</td>
                      <td>{ride.driverName || 'N/A'}</td>
                      <td className="address-cell">{ride.pickup.address}</td>
                      <td className="address-cell">{ride.dropoff.address}</td>
                      <td>
                        <span className={`status-badge ${getStatusColor(ride.status)}`}>
                          {ride.status}
                        </span>
                      </td>
                      <td>${ride.fare.toFixed(2)}</td>
                      <td>{ride.distance.toFixed(1)} km</td>
                      <td>{formatDateTime(ride.createdAt)}</td>
                      <td>
                        <button
                          onClick={() => handleViewRide(ride.id)}
                          className="btn-view"
                        >
                          View
                        </button>
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        )}

        {showRideModal && selectedRide && (
          <div className="modal-overlay" onClick={() => setShowRideModal(false)}>
            <div className="modal-content" onClick={(e) => e.stopPropagation()}>
              <div className="modal-header">
                <h2>Ride Details</h2>
                <button onClick={() => setShowRideModal(false)} className="modal-close">×</button>
              </div>
              <div className="modal-body">
                <div className="ride-detail-section">
                  <h3>General Information</h3>
                  <div className="ride-detail-row">
                    <span className="detail-label">Ride ID:</span>
                    <span className="detail-value">{selectedRide.id}</span>
                  </div>
                  <div className="ride-detail-row">
                    <span className="detail-label">Status:</span>
                    <span className={`status-badge ${getStatusColor(selectedRide.status)}`}>
                      {selectedRide.status}
                    </span>
                  </div>
                  <div className="ride-detail-row">
                    <span className="detail-label">Fare:</span>
                    <span className="detail-value">${selectedRide.fare.toFixed(2)}</span>
                  </div>
                  <div className="ride-detail-row">
                    <span className="detail-label">Distance:</span>
                    <span className="detail-value">{selectedRide.distance.toFixed(1)} km</span>
                  </div>
                </div>

                <div className="ride-detail-section">
                  <h3>Participants</h3>
                  <div className="ride-detail-row">
                    <span className="detail-label">Rider:</span>
                    <span className="detail-value">{selectedRide.riderName}</span>
                  </div>
                  <div className="ride-detail-row">
                    <span className="detail-label">Driver:</span>
                    <span className="detail-value">{selectedRide.driverName || 'Not assigned'}</span>
                  </div>
                </div>

                <div className="ride-detail-section">
                  <h3>Locations</h3>
                  <div className="ride-detail-row">
                    <span className="detail-label">Pickup:</span>
                    <span className="detail-value">{selectedRide.pickup.address}</span>
                  </div>
                  <div className="ride-detail-row">
                    <span className="detail-label">Coordinates:</span>
                    <span className="detail-value">
                      {selectedRide.pickup.lat.toFixed(6)}, {selectedRide.pickup.lng.toFixed(6)}
                    </span>
                  </div>
                  <div className="ride-detail-row">
                    <span className="detail-label">Dropoff:</span>
                    <span className="detail-value">{selectedRide.dropoff.address}</span>
                  </div>
                  <div className="ride-detail-row">
                    <span className="detail-label">Coordinates:</span>
                    <span className="detail-value">
                      {selectedRide.dropoff.lat.toFixed(6)}, {selectedRide.dropoff.lng.toFixed(6)}
                    </span>
                  </div>
                </div>

                <div className="ride-detail-section">
                  <h3>Timeline</h3>
                  <div className="ride-detail-row">
                    <span className="detail-label">Created:</span>
                    <span className="detail-value">{formatDateTime(selectedRide.createdAt)}</span>
                  </div>
                  {selectedRide.completedAt && (
                    <div className="ride-detail-row">
                      <span className="detail-label">Completed:</span>
                      <span className="detail-value">{formatDateTime(selectedRide.completedAt)}</span>
                    </div>
                  )}
                </div>
              </div>
            </div>
          </div>
        )}
      </div>
    </div>
  );
};

export default RideMonitoring;
