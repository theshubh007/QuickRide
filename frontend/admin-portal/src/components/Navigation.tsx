import React from 'react';
import { Link, useNavigate, useLocation } from 'react-router-dom';
import { useDispatch, useSelector } from 'react-redux';
import { RootState } from '../store';
import { logout } from '../store/slices/authSlice';
import { authService } from '../services/authService';
import './Navigation.css';

const Navigation: React.FC = () => {
  const navigate = useNavigate();
  const location = useLocation();
  const dispatch = useDispatch();
  const { user } = useSelector((state: RootState) => state.auth);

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

  const isActive = (path: string) => location.pathname === path;

  return (
    <nav className="navigation">
      <div className="nav-brand">
        <h2>QuickRide Admin</h2>
      </div>
      <ul className="nav-links">
        <li>
          <Link to="/dashboard" className={isActive('/dashboard') ? 'active' : ''}>
            Dashboard
          </Link>
        </li>
        <li>
          <Link to="/users" className={isActive('/users') ? 'active' : ''}>
            Users
          </Link>
        </li>
        <li>
          <Link to="/rides" className={isActive('/rides') ? 'active' : ''}>
            Rides
          </Link>
        </li>
        <li>
          <Link to="/config" className={isActive('/config') ? 'active' : ''}>
            Configuration
          </Link>
        </li>
      </ul>
      <div className="nav-user">
        <span className="user-name">{user?.name || user?.email}</span>
        <button onClick={handleLogout} className="logout-btn">
          Logout
        </button>
      </div>
    </nav>
  );
};

export default Navigation;
