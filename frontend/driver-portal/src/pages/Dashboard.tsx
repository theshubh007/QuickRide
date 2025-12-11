import React, { useEffect, useState } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { RootState } from '../store';
import { setDriverProfile } from '../store/slices/driverSlice';
import { setPendingRideRequest } from '../store/slices/rideSlice';
import { driverService } from '../services/driverService';
import { websocketService } from '../services/websocketService';
import Navigation from '../components/Navigation';
import AvailabilityToggle from '../components/AvailabilityToggle';
import RideRequestNotification from '../components/RideRequestNotification';
import ActiveRideView from '../components/ActiveRideView';
import './Dashboard.css';

const Dashboard: React.FC = () => {
  const dispatch = useDispatch();
  const { user } = useSelector((state: RootState) => state.auth);
  const { profile, status } = useSelector((state: RootState) => state.driver);
  const { activeRide, pendingRideRequest } = useSelector((state: RootState) => state.ride);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const loadDriverProfile = async () => {
      if (user?.id) {
        try {
          const driverProfile = await driverService.getProfile(user.id);
          dispatch(setDriverProfile(driverProfile));
        } catch (error) {
          console.error('Failed to load driver profile:', error);
        } finally {
          setLoading(false);
        }
      }
    };

    loadDriverProfile();

    // Connect to WebSocket for real-time updates
    const token = localStorage.getItem('token');
    if (token) {
      websocketService.connect(token);

      // Subscribe to ride assignment events
      const unsubscribe = websocketService.subscribe('RIDE_ASSIGNED', (event) => {
        dispatch(setPendingRideRequest(event.data));
      });

      return () => {
        unsubscribe();
        websocketService.disconnect();
      };
    }
  }, [user, dispatch]);

  if (loading) {
    return (
      <div>
        <Navigation />
        <div className="container">
          <div className="loading">Loading...</div>
        </div>
      </div>
    );
  }

  return (
    <div>
      <Navigation />
      <div className="dashboard-container">
        <div className="dashboard-header">
          <h1>Welcome, {profile?.name}!</h1>
          <AvailabilityToggle />
        </div>

        {pendingRideRequest && <RideRequestNotification ride={pendingRideRequest} />}

        {activeRide && <ActiveRideView ride={activeRide} />}

        {!activeRide && !pendingRideRequest && status === 'AVAILABLE' && (
          <div className="card">
            <h2>Ready for Rides</h2>
            <p>You're online and available. Waiting for ride requests...</p>
          </div>
        )}

        {status === 'OFFLINE' && (
          <div className="card">
            <h2>You're Offline</h2>
            <p>Toggle your availability to start receiving ride requests.</p>
          </div>
        )}

        <div className="stats-grid">
          <div className="stat-card">
            <h3>Rating</h3>
            <p className="stat-value">{profile?.rating.toFixed(1) || '0.0'}</p>
          </div>
          <div className="stat-card">
            <h3>Total Rides</h3>
            <p className="stat-value">{profile?.totalRides || 0}</p>
          </div>
          <div className="stat-card">
            <h3>Acceptance Rate</h3>
            <p className="stat-value">{((profile?.acceptanceRate || 0) * 100).toFixed(0)}%</p>
          </div>
        </div>
      </div>
    </div>
  );
};

export default Dashboard;
