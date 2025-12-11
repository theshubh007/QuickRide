import { createSlice, PayloadAction } from '@reduxjs/toolkit';

interface SystemMetrics {
  activeRides: number;
  availableDrivers: number;
  totalUsers: number;
  apiLatency: number;
  errorRate: number;
}

interface DashboardState {
  metrics: SystemMetrics | null;
  loading: boolean;
  error: string | null;
}

const initialState: DashboardState = {
  metrics: null,
  loading: false,
  error: null,
};

const dashboardSlice = createSlice({
  name: 'dashboard',
  initialState,
  reducers: {
    fetchMetricsStart: (state) => {
      state.loading = true;
      state.error = null;
    },
    fetchMetricsSuccess: (state, action: PayloadAction<SystemMetrics>) => {
      state.loading = false;
      state.metrics = action.payload;
      state.error = null;
    },
    fetchMetricsFailure: (state, action: PayloadAction<string>) => {
      state.loading = false;
      state.error = action.payload;
    },
  },
});

export const { fetchMetricsStart, fetchMetricsSuccess, fetchMetricsFailure } = dashboardSlice.actions;
export default dashboardSlice.reducer;
