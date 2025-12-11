import React, { useEffect, useState } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { Line, Bar } from 'react-chartjs-2';
import {
  Chart as ChartJS,
  CategoryScale,
  LinearScale,
  PointElement,
  LineElement,
  BarElement,
  Title,
  Tooltip,
  Legend,
} from 'chart.js';
import Navigation from '../components/Navigation';
import { RootState } from '../store';
import { fetchMetricsStart, fetchMetricsSuccess, fetchMetricsFailure } from '../store/slices/dashboardSlice';
import { adminService } from '../services/adminService';
import './Dashboard.css';

// Register Chart.js components
ChartJS.register(
  CategoryScale,
  LinearScale,
  PointElement,
  LineElement,
  BarElement,
  Title,
  Tooltip,
  Legend
);

const Dashboard: React.FC = () => {
  const dispatch = useDispatch();
  const { metrics, loading, error } = useSelector((state: RootState) => state.dashboard);
  const [rideTrends, setRideTrends] = useState<number[]>([]);
  const [revenueData, setRevenueData] = useState<number[]>([]);

  useEffect(() => {
    fetchDashboardData();
    
    // Refresh metrics every 30 seconds
    const interval = setInterval(fetchDashboardData, 30000);
    return () => clearInterval(interval);
  }, []);

  const fetchDashboardData = async () => {
    dispatch(fetchMetricsStart());
    try {
      const metricsData = await adminService.getSystemMetrics();
      dispatch(fetchMetricsSuccess(metricsData));
      
      // Generate mock trend data (in real app, fetch from API)
      setRideTrends([120, 150, 180, 220, 190, 240, 280]);
      setRevenueData([3200, 4100, 4800, 5500, 5200, 6100, 7200]);
    } catch (err: any) {
      dispatch(fetchMetricsFailure(err.message || 'Failed to fetch metrics'));
    }
  };

  const rideTrendChartData = {
    labels: ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'],
    datasets: [
      {
        label: 'Rides',
        data: rideTrends,
        borderColor: 'rgb(52, 152, 219)',
        backgroundColor: 'rgba(52, 152, 219, 0.1)',
        tension: 0.4,
      },
    ],
  };

  const revenueChartData = {
    labels: ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'],
    datasets: [
      {
        label: 'Revenue ($)',
        data: revenueData,
        backgroundColor: 'rgba(46, 204, 113, 0.6)',
        borderColor: 'rgb(46, 204, 113)',
        borderWidth: 1,
      },
    ],
  };

  const chartOptions = {
    responsive: true,
    maintainAspectRatio: false,
    plugins: {
      legend: {
        position: 'top' as const,
      },
    },
  };

  return (
    <div className="dashboard-page">
      <Navigation />
      <div className="dashboard-content">
        <h1>Dashboard</h1>
        
        {error && <div className="error-banner">{error}</div>}
        
        {loading && <div className="loading">Loading metrics...</div>}
        
        {metrics && (
          <>
            <div className="metrics-grid">
              <div className="metric-card">
                <div className="metric-icon active-rides">🚗</div>
                <div className="metric-info">
                  <h3>Active Rides</h3>
                  <p className="metric-value">{metrics.activeRides}</p>
                </div>
              </div>
              
              <div className="metric-card">
                <div className="metric-icon available-drivers">👤</div>
                <div className="metric-info">
                  <h3>Available Drivers</h3>
                  <p className="metric-value">{metrics.availableDrivers}</p>
                </div>
              </div>
              
              <div className="metric-card">
                <div className="metric-icon total-users">👥</div>
                <div className="metric-info">
                  <h3>Total Users</h3>
                  <p className="metric-value">{metrics.totalUsers.toLocaleString()}</p>
                </div>
              </div>
              
              <div className="metric-card">
                <div className="metric-icon api-latency">⚡</div>
                <div className="metric-info">
                  <h3>API Latency</h3>
                  <p className="metric-value">{metrics.apiLatency}ms</p>
                  <p className="metric-status good">Good</p>
                </div>
              </div>
              
              <div className="metric-card">
                <div className="metric-icon error-rate">⚠️</div>
                <div className="metric-info">
                  <h3>Error Rate</h3>
                  <p className="metric-value">{metrics.errorRate.toFixed(2)}%</p>
                  <p className={`metric-status ${metrics.errorRate < 1 ? 'good' : 'warning'}`}>
                    {metrics.errorRate < 1 ? 'Healthy' : 'Monitor'}
                  </p>
                </div>
              </div>
            </div>

            <div className="charts-grid">
              <div className="chart-card">
                <h3>Ride Trends (Last 7 Days)</h3>
                <div className="chart-container">
                  <Line data={rideTrendChartData} options={chartOptions} />
                </div>
              </div>
              
              <div className="chart-card">
                <h3>Revenue (Last 7 Days)</h3>
                <div className="chart-container">
                  <Bar data={revenueChartData} options={chartOptions} />
                </div>
              </div>
            </div>
          </>
        )}
      </div>
    </div>
  );
};

export default Dashboard;
