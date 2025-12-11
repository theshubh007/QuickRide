import { createSlice, PayloadAction } from '@reduxjs/toolkit';

export type DriverStatus = 'AVAILABLE' | 'BUSY' | 'OFFLINE';

interface DriverProfile {
  id: string;
  name: string;
  phone: string;
  email: string;
  vehicleType: string;
  licensePlate: string;
  licenseNumber: string;
  status: DriverStatus;
  rating: number;
  totalRides: number;
  acceptanceRate: number;
}

interface DriverState {
  profile: DriverProfile | null;
  status: DriverStatus;
  isLocationTracking: boolean;
}

const initialState: DriverState = {
  profile: null,
  status: 'OFFLINE',
  isLocationTracking: false,
};

const driverSlice = createSlice({
  name: 'driver',
  initialState,
  reducers: {
    setDriverProfile: (state, action: PayloadAction<DriverProfile>) => {
      state.profile = action.payload;
      state.status = action.payload.status;
    },
    updateDriverStatus: (state, action: PayloadAction<DriverStatus>) => {
      state.status = action.payload;
      if (state.profile) {
        state.profile.status = action.payload;
      }
    },
    setLocationTracking: (state, action: PayloadAction<boolean>) => {
      state.isLocationTracking = action.payload;
    },
  },
});

export const { setDriverProfile, updateDriverStatus, setLocationTracking } = driverSlice.actions;
export default driverSlice.reducer;
