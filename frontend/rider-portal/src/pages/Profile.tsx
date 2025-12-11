import React, { useEffect, useState } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { RootState } from '../store';
import { setUser } from '../store/slices/authSlice';
import { userService } from '../services/userService';
import Navigation from '../components/Navigation';
import './Profile.css';

const Profile: React.FC = () => {
  const { user } = useSelector((state: RootState) => state.auth);
  const dispatch = useDispatch();

  const [editing, setEditing] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState(false);

  const [formData, setFormData] = useState({
    name: user?.name || '',
    phone: '',
    photoUrl: '',
  });

  const [profileData, setProfileData] = useState<any>(null);

  useEffect(() => {
    if (user?.id) {
      loadProfile();
    }
  }, [user?.id]);

  const loadProfile = async () => {
    if (!user?.id) return;

    try {
      const profile = await userService.getProfile(user.id);
      setProfileData(profile);
      setFormData({
        name: profile.name,
        phone: profile.phone,
        photoUrl: profile.photoUrl || '',
      });
    } catch (err) {
      console.error('Error loading profile:', err);
    }
  };

  const handleChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    setFormData({
      ...formData,
      [e.target.name]: e.target.value,
    });
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!user?.id) return;

    setLoading(true);
    setError(null);
    setSuccess(false);

    try {
      const updatedProfile = await userService.updateProfile(user.id, formData);
      setProfileData(updatedProfile);
      dispatch(setUser({ ...user, name: updatedProfile.name }));
      setEditing(false);
      setSuccess(true);
      setTimeout(() => setSuccess(false), 3000);
    } catch (err: any) {
      setError(err.response?.data?.error?.message || 'Failed to update profile');
    } finally {
      setLoading(false);
    }
  };

  const handleCancel = () => {
    if (profileData) {
      setFormData({
        name: profileData.name,
        phone: profileData.phone,
        photoUrl: profileData.photoUrl || '',
      });
    }
    setEditing(false);
    setError(null);
  };

  return (
    <div className="profile-page">
      <Navigation />
      <div className="profile-container">
        <h1>My Profile</h1>

        {success && (
          <div className="success-message">Profile updated successfully!</div>
        )}

        {error && <div className="error-message">{error}</div>}

        <div className="profile-card">
          <div className="profile-header">
            <div className="profile-avatar">
              {formData.photoUrl ? (
                <img src={formData.photoUrl} alt="Profile" />
              ) : (
                <div className="avatar-placeholder">
                  {formData.name.charAt(0).toUpperCase()}
                </div>
              )}
            </div>
            <div className="profile-info">
              <h2>{formData.name}</h2>
              <p className="profile-email">{user?.email}</p>
              {profileData && (
                <div className="profile-stats">
                  <div className="stat-item">
                    <span className="stat-value">{profileData.totalRides}</span>
                    <span className="stat-label">Total Rides</span>
                  </div>
                  <div className="stat-item">
                    <span className="stat-value">{profileData.rating.toFixed(1)}</span>
                    <span className="stat-label">Rating</span>
                  </div>
                </div>
              )}
            </div>
          </div>

          <form onSubmit={handleSubmit} className="profile-form">
            <div className="form-group">
              <label htmlFor="name">Full Name</label>
              <input
                type="text"
                id="name"
                name="name"
                value={formData.name}
                onChange={handleChange}
                disabled={!editing || loading}
                required
              />
            </div>

            <div className="form-group">
              <label htmlFor="phone">Phone Number</label>
              <input
                type="tel"
                id="phone"
                name="phone"
                value={formData.phone}
                onChange={handleChange}
                disabled={!editing || loading}
                required
              />
            </div>

            <div className="form-group">
              <label htmlFor="photoUrl">Photo URL</label>
              <input
                type="url"
                id="photoUrl"
                name="photoUrl"
                value={formData.photoUrl}
                onChange={handleChange}
                disabled={!editing || loading}
                placeholder="https://example.com/photo.jpg"
              />
            </div>

            <div className="form-actions">
              {!editing ? (
                <button
                  type="button"
                  className="edit-button"
                  onClick={() => setEditing(true)}
                >
                  Edit Profile
                </button>
              ) : (
                <>
                  <button
                    type="button"
                    className="cancel-button"
                    onClick={handleCancel}
                    disabled={loading}
                  >
                    Cancel
                  </button>
                  <button
                    type="submit"
                    className="save-button"
                    disabled={loading}
                  >
                    {loading ? 'Saving...' : 'Save Changes'}
                  </button>
                </>
              )}
            </div>
          </form>
        </div>
      </div>
    </div>
  );
};

export default Profile;
