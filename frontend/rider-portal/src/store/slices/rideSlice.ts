import { createSlice, PayloadAction } from '@reduxjs/toolkit';

interface Location {
  lat: number;
  lng: number;
  address?: string;
}

interface Ride {
  id: string;
  riderId: string;
  driverId?: string;
  pickup: Location;
  dropoff: Location;
  status: 'REQUESTED' | 'ASSIGNED' | 'ACCEPTED' | 'STARTED' | 'COMPLETED' | 'CANCELLED';
  fare: number;
  distance?: number;
  duration?: number;
  createdAt: string;
  startedAt?: string;
  completedAt?: string;
}

interface RideState {
  activeRide: Ride | null;
  rideHistory: Ride[];
  loading: boolean;
  error: string | null;
  fareEstimate: number | null;
}

const initialState: RideState = {
  activeRide: null,
  rideHistory: [],
  loading: false,
  error: null,
  fareEstimate: null,
};

const rideSlice = createSlice({
  name: 'ride',
  initialState,
  reducers: {
    setActiveRide: (state, action: PayloadAction<Ride | null>) => {
      state.activeRide = action.payload;
    },
    updateRideStatus: (state, action: PayloadAction<{ rideId: string; status: Ride['status'] }>) => {
      if (state.activeRide && state.activeRide.id === action.payload.rideId) {
        state.activeRide.status = action.payload.status;
      }
    },
    setRideHistory: (state, action: PayloadAction<Ride[]>) => {
      state.rideHistory = action.payload;
    },
    setLoading: (state, action: PayloadAction<boolean>) => {
      state.loading = action.payload;
    },
    setError: (state, action: PayloadAction<string | null>) => {
      state.error = action.payload;
    },
    setFareEstimate: (state, action: PayloadAction<number | null>) => {
      state.fareEstimate = action.payload;
    },
    clearActiveRide: (state) => {
      state.activeRide = null;
      state.fareEstimate = null;
    },
  },
});

export const {
  setActiveRide,
  updateRideStatus,
  setRideHistory,
  setLoading,
  setError,
  setFareEstimate,
  clearActiveRide,
} = rideSlice.actions;

export default rideSlice.reducer;
