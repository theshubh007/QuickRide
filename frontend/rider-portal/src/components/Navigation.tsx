import React from 'react';
import { useNavigate } from 'react-router-dom';
import { useDispatch } from 'react-redux';
import { logout } from '../store/slices/authSlice';
import { authService } from '../services/authService';
import './Navigation.css';

const Navigation: React.FC = () => {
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
    <nav className="navigation">
      <div className="nav-brand">
        <h1>QuickRide</h1>
      </div>
      <div className="nav-links">
        <button className="nav-link" onClick={() => navigate('/dashboard')}>
          Home
        </button>
        <button className="nav-link" onClick={() => navigate('/history')}>
          History
        </button>
        <button className="nav-link" onClick={() => navigate('/profile')}>
          Profile
        </button>
        <button className="logout-button" onClick={handleLogout}>
          Logout
        </button>
      </div>
    </nav>
  );
};

export default Navigation;
