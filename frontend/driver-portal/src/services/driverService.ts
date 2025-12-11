import api from './api';

export interface Location {
  lat: number;
  lng: number;
}

export interface DriverProfile {
  id: string;
  name: string;
  phone: string;
  email: string;
  vehicleType: string;
  licensePlate: string;
  licenseNumber: string;
  status: 'AVAILABLE' | 'BUSY' | 'OFFLINE';
  rating: number;
  totalRides: number;
  acceptanceRate: number;
}

export interface UpdateLocationRequest {
  lat: number;
  lng: number;
}

export const driverService = {
  getProfile: async (driverId: string): Promise<DriverProfile> => {
    const response = await api.get(`/drivers/${driverId}`);
    return response.data;
  },

  updateAvailability: async (status: 'AVAILABLE' | 'BUSY' | 'OFFLINE'): Promise<void> => {
    await api.put('/drivers/availability', { status });
  },

  updateLocation: async (location: UpdateLocationRequest): Promise<void> => {
    await api.post('/drivers/location', location);
  },

  updateProfile: async (driverId: string, data: Partial<DriverProfile>): Promise<DriverProfile> => {
    const response = await api.put(`/drivers/${driverId}`, data);
    return response.data;
  },
};
