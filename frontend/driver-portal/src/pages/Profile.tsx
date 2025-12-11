import React from 'react';
import { useSelector } from 'react-redux';
import { RootState } from '../store';
import Navigation from '../components/Navigation';
import './Profile.css';

const Profile: React.FC = () => {
  const { user } = useSelector((state: RootState) => state.auth);
  const { profile } = useSelector((state: RootState) => state.driver);

  return (
    <div>
      <Navigation />
      <div className="container">
        <h1>Driver Profile</h1>
        <div className="card">
          <div className="profile-section">
            <h2>Personal Information</h2>
            <div className="profile-field">
              <label>Name:</label>
              <span>{profile?.name}</span>
            </div>
            <div className="profile-field">
              <label>Email:</label>
              <span>{user?.email}</span>
            </div>
            <div className="profile-field">
              <label>Phone:</label>
              <span>{profile?.phone}</span>
            </div>
          </div>

          <div className="profile-section">
            <h2>Vehicle Information</h2>
            <div className="profile-field">
              <label>Vehicle Type:</label>
              <span>{profile?.vehicleType}</span>
            </div>
            <div className="profile-field">
              <label>License Plate:</label>
              <span>{profile?.licensePlate}</span>
            </div>
            <div className="profile-field">
              <label>License Number:</label>
              <span>{profile?.licenseNumber}</span>
            </div>
          </div>

          <div className="profile-section">
            <h2>Statistics</h2>
            <div className="profile-field">
              <label>Rating:</label>
              <span>{profile?.rating.toFixed(1)}</span>
            </div>
            <div className="profile-field">
              <label>Total Rides:</label>
              <span>{profile?.totalRides}</span>
            </div>
            <div className="profile-field">
              <label>Acceptance Rate:</label>
              <span>{((profile?.acceptanceRate || 0) * 100).toFixed(0)}%</span>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
};

export default Profile;
