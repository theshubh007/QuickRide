import React, { useEffect, useState } from 'react';
import Navigation from '../components/Navigation';
import { adminService, User } from '../services/adminService';
import './UserManagement.css';

const UserManagement: React.FC = () => {
  const [users, setUsers] = useState<User[]>([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [searchTerm, setSearchTerm] = useState('');
  const [roleFilter, setRoleFilter] = useState<string>('');
  const [statusFilter, setStatusFilter] = useState<string>('');
  const [selectedUser, setSelectedUser] = useState<User | null>(null);
  const [showUserModal, setShowUserModal] = useState(false);

  useEffect(() => {
    fetchUsers();
  }, [roleFilter, statusFilter]);

  const fetchUsers = async () => {
    setLoading(true);
    setError('');
    try {
      const params: any = {};
      if (roleFilter) params.role = roleFilter;
      if (statusFilter) params.status = statusFilter;
      if (searchTerm) params.search = searchTerm;
      
      const data = await adminService.getUsers(params);
      setUsers(data);
    } catch (err: any) {
      setError(err.message || 'Failed to fetch users');
    } finally {
      setLoading(false);
    }
  };

  const handleSearch = (e: React.FormEvent) => {
    e.preventDefault();
    fetchUsers();
  };

  const handleViewUser = async (userId: string) => {
    try {
      const user = await adminService.getUserById(userId);
      setSelectedUser(user);
      setShowUserModal(true);
    } catch (err: any) {
      setError(err.message || 'Failed to fetch user details');
    }
  };

  const handleToggleStatus = async (userId: string, currentStatus: string) => {
    const newStatus = currentStatus === 'ACTIVE' ? 'SUSPENDED' : 'ACTIVE';
    const confirmMessage = `Are you sure you want to ${newStatus === 'SUSPENDED' ? 'suspend' : 'activate'} this user?`;
    
    if (window.confirm(confirmMessage)) {
      try {
        await adminService.updateUserStatus(userId, newStatus);
        fetchUsers();
        if (selectedUser && selectedUser.id === userId) {
          setSelectedUser({ ...selectedUser, status: newStatus });
        }
      } catch (err: any) {
        setError(err.message || 'Failed to update user status');
      }
    }
  };

  const filteredUsers = users.filter(user => {
    if (searchTerm) {
      const search = searchTerm.toLowerCase();
      return (
        user.name.toLowerCase().includes(search) ||
        user.email.toLowerCase().includes(search) ||
        user.phone.toLowerCase().includes(search)
      );
    }
    return true;
  });

  return (
    <div className="user-management-page">
      <Navigation />
      <div className="user-management-content">
        <h1>User Management</h1>
        
        {error && <div className="error-banner">{error}</div>}
        
        <div className="filters-section">
          <form onSubmit={handleSearch} className="search-form">
            <input
              type="text"
              placeholder="Search by name, email, or phone..."
              value={searchTerm}
              onChange={(e) => setSearchTerm(e.target.value)}
              className="search-input"
            />
            <button type="submit" className="search-btn">Search</button>
          </form>
          
          <div className="filter-controls">
            <select
              value={roleFilter}
              onChange={(e) => setRoleFilter(e.target.value)}
              className="filter-select"
            >
              <option value="">All Roles</option>
              <option value="RIDER">Riders</option>
              <option value="DRIVER">Drivers</option>
              <option value="ADMIN">Admins</option>
            </select>
            
            <select
              value={statusFilter}
              onChange={(e) => setStatusFilter(e.target.value)}
              className="filter-select"
            >
              <option value="">All Status</option>
              <option value="ACTIVE">Active</option>
              <option value="SUSPENDED">Suspended</option>
            </select>
          </div>
        </div>

        {loading ? (
          <div className="loading">Loading users...</div>
        ) : (
          <div className="users-table-container">
            <table className="users-table">
              <thead>
                <tr>
                  <th>Name</th>
                  <th>Email</th>
                  <th>Phone</th>
                  <th>Role</th>
                  <th>Status</th>
                  <th>Rating</th>
                  <th>Total Rides</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {filteredUsers.length === 0 ? (
                  <tr>
                    <td colSpan={8} className="no-data">No users found</td>
                  </tr>
                ) : (
                  filteredUsers.map((user) => (
                    <tr key={user.id}>
                      <td>{user.name}</td>
                      <td>{user.email}</td>
                      <td>{user.phone}</td>
                      <td>
                        <span className={`role-badge ${user.role.toLowerCase()}`}>
                          {user.role}
                        </span>
                      </td>
                      <td>
                        <span className={`status-badge ${user.status.toLowerCase()}`}>
                          {user.status}
                        </span>
                      </td>
                      <td>{user.rating.toFixed(1)} ⭐</td>
                      <td>{user.totalRides}</td>
                      <td>
                        <div className="action-buttons">
                          <button
                            onClick={() => handleViewUser(user.id)}
                            className="btn-view"
                          >
                            View
                          </button>
                          <button
                            onClick={() => handleToggleStatus(user.id, user.status)}
                            className={`btn-toggle ${user.status === 'ACTIVE' ? 'suspend' : 'activate'}`}
                          >
                            {user.status === 'ACTIVE' ? 'Suspend' : 'Activate'}
                          </button>
                        </div>
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        )}

        {showUserModal && selectedUser && (
          <div className="modal-overlay" onClick={() => setShowUserModal(false)}>
            <div className="modal-content" onClick={(e) => e.stopPropagation()}>
              <div className="modal-header">
                <h2>User Details</h2>
                <button onClick={() => setShowUserModal(false)} className="modal-close">×</button>
              </div>
              <div className="modal-body">
                <div className="user-detail-row">
                  <span className="detail-label">Name:</span>
                  <span className="detail-value">{selectedUser.name}</span>
                </div>
                <div className="user-detail-row">
                  <span className="detail-label">Email:</span>
                  <span className="detail-value">{selectedUser.email}</span>
                </div>
                <div className="user-detail-row">
                  <span className="detail-label">Phone:</span>
                  <span className="detail-value">{selectedUser.phone}</span>
                </div>
                <div className="user-detail-row">
                  <span className="detail-label">Role:</span>
                  <span className={`role-badge ${selectedUser.role.toLowerCase()}`}>
                    {selectedUser.role}
                  </span>
                </div>
                <div className="user-detail-row">
                  <span className="detail-label">Status:</span>
                  <span className={`status-badge ${selectedUser.status.toLowerCase()}`}>
                    {selectedUser.status}
                  </span>
                </div>
                <div className="user-detail-row">
                  <span className="detail-label">Rating:</span>
                  <span className="detail-value">{selectedUser.rating.toFixed(1)} ⭐</span>
                </div>
                <div className="user-detail-row">
                  <span className="detail-label">Total Rides:</span>
                  <span className="detail-value">{selectedUser.totalRides}</span>
                </div>
                <div className="user-detail-row">
                  <span className="detail-label">Member Since:</span>
                  <span className="detail-value">
                    {new Date(selectedUser.createdAt).toLocaleDateString()}
                  </span>
                </div>
              </div>
              <div className="modal-footer">
                <button
                  onClick={() => handleToggleStatus(selectedUser.id, selectedUser.status)}
                  className={`btn-toggle ${selectedUser.status === 'ACTIVE' ? 'suspend' : 'activate'}`}
                >
                  {selectedUser.status === 'ACTIVE' ? 'Suspend Account' : 'Activate Account'}
                </button>
              </div>
            </div>
          </div>
        )}
      </div>
    </div>
  );
};

export default UserManagement;
