import React, { useEffect, useState } from 'react';
import { useSelector } from 'react-redux';
import { RootState } from '../store';
import { rideService, EarningsStats } from '../services/rideService';
import Navigation from '../components/Navigation';
import './Earnings.css';

const Earnings: React.FC = () => {
  const { profile } = useSelector((state: RootState) => state.driver);
  const [earnings, setEarnings] = useState<EarningsStats | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    const loadEarnings = async () => {
      try {
        const data = await rideService.getEarnings();
        setEarnings(data);
      } catch (err: any) {
        setError(err.response?.data?.message || 'Failed to load earnings');
      } finally {
        setLoading(false);
      }
    };

    loadEarnings();
  }, []);

  if (loading) {
    return (
      <div>
        <Navigation />
        <div className="container">
          <div className="loading">Loading earnings...</div>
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
        <h1>Earnings</h1>

        <div className="earnings-grid">
          <div className="earnings-card daily">
            <div className="earnings-icon">📅</div>
            <h3>Today</h3>
            <p className="earnings-amount">${earnings?.daily.toFixed(2) || '0.00'}</p>
          </div>

          <div className="earnings-card weekly">
            <div className="earnings-icon">📊</div>
            <h3>This Week</h3>
            <p className="earnings-amount">${earnings?.weekly.toFixed(2) || '0.00'}</p>
          </div>

          <div className="earnings-card monthly">
            <div className="earnings-icon">💰</div>
            <h3>This Month</h3>
            <p className="earnings-amount">${earnings?.monthly.toFixed(2) || '0.00'}</p>
          </div>

          <div className="earnings-card total">
            <div className="earnings-icon">🚗</div>
            <h3>Total Rides</h3>
            <p className="earnings-amount">{earnings?.totalRides || 0}</p>
          </div>
        </div>

        <div className="card stats-section">
          <h2>Driver Statistics</h2>
          <div className="stats-grid">
            <div className="stat-item">
              <span className="stat-label">Rating</span>
              <span className="stat-value">{profile?.rating.toFixed(1) || '0.0'} ⭐</span>
            </div>
            <div className="stat-item">
              <span className="stat-label">Total Rides</span>
              <span className="stat-value">{profile?.totalRides || 0}</span>
            </div>
            <div className="stat-item">
              <span className="stat-label">Acceptance Rate</span>
              <span className="stat-value">{((profile?.acceptanceRate || 0) * 100).toFixed(0)}%</span>
            </div>
            <div className="stat-item">
              <span className="stat-label">Average per Ride</span>
              <span className="stat-value">
                ${profile?.totalRides && earnings?.monthly 
                  ? (earnings.monthly / profile.totalRides).toFixed(2) 
                  : '0.00'}
              </span>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
};

export default Earnings;
