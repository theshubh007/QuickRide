import React from 'react';
import { useSelector, useDispatch } from 'react-redux';
import { useNavigate } from 'react-router-dom';
import { RootState } from '../store';
import { logout } from '../store/slices/authSlice';
import { authService } from '../services/authService';
import RideRequest from '../components/RideRequest';
import RideTracking from '../components/RideTracking';
import './Dashboard.css';

const Dashboard: React.FC = () => {
  const { user } = useSelector((state: RootState) => state.auth);
  const { activeRide } = useSelector((state: RootState) => state.ride);
  const dispatch = useDispatch();
  const navigate = useNavigate();

  const handleLogout = async () => {
    try {
      await authService.logout();
    } catch (error) {
      console.error('Logout error:', error);
    } finally {
      dispatch(logout());
      navigate('/login');
    }
  };

  return (
    <div className="dashboard">
      <nav className="dashboard-nav">
        <div className="nav-brand">
          <h1>QuickRide</h1>
        </div>
        <div className="nav-links">
          <button
            className="nav-link"
            onClick={() => navigate('/dashboard')}
          >
            Home
          </button>
          <button
            className="nav-link"
            onClick={() => navigate('/history')}
          >
            History
          </button>
          <button
            className="nav-link"
            onClick={() => navigate('/profile')}
          >
            Profile
          </button>
          <button className="logout-button" onClick={handleLogout}>
            Logout
          </button>
        </div>
      </nav>

      <div className="dashboard-content">
        {activeRide ? <RideTracking /> : <RideRequest />}
      </div>
    </div>
  );
};

export default Dashboard;
