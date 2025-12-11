import { createSlice, PayloadAction } from '@reduxjs/toolkit';

export interface Ride {
  id: string;
  riderId: string;
  driverId?: string;
  pickup: {
    lat: number;
    lng: number;
    address?: string;
  };
  dropoff: {
    lat: number;
    lng: number;
    address?: string;
  };
  status: 'REQUESTED' | 'ASSIGNED' | 'ACCEPTED' | 'STARTED' | 'COMPLETED' | 'CANCELLED';
  fare: number;
  distance: number;
  duration: number;
  createdAt: string;
  startedAt?: string;
  completedAt?: string;
}

interface RideState {
  activeRide: Ride | null;
  pendingRideRequest: Ride | null;
  rideHistory: Ride[];
}

const initialState: RideState = {
  activeRide: null,
  pendingRideRequest: null,
  rideHistory: [],
};

const rideSlice = createSlice({
  name: 'ride',
  initialState,
  reducers: {
    setActiveRide: (state, action: PayloadAction<Ride | null>) => {
      state.activeRide = action.payload;
    },
    setPendingRideRequest: (state, action: PayloadAction<Ride | null>) => {
      state.pendingRideRequest = action.payload;
    },
    updateRideStatus: (state, action: PayloadAction<{ rideId: string; status: string }>) => {
      if (state.activeRide?.id === action.payload.rideId) {
        state.activeRide.status = action.payload.status as any;
      }
    },
    setRideHistory: (state, action: PayloadAction<Ride[]>) => {
      state.rideHistory = action.payload;
    },
    clearPendingRequest: (state) => {
      state.pendingRideRequest = null;
    },
  },
});

export const {
  setActiveRide,
  setPendingRideRequest,
  updateRideStatus,
  setRideHistory,
  clearPendingRequest,
} = rideSlice.actions;
export default rideSlice.reducer;
