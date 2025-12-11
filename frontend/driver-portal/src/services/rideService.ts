import api from './api';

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

export interface RideHistoryResponse {
  rides: Ride[];
  totalPages: number;
  currentPage: number;
}

export interface EarningsStats {
  daily: number;
  weekly: number;
  monthly: number;
  totalRides: number;
}

export const rideService = {
  getRide: async (rideId: string): Promise<Ride> => {
    const response = await api.get(`/rides/${rideId}`);
    return response.data;
  },

  acceptRide: async (rideId: string): Promise<Ride> => {
    const response = await api.post(`/rides/${rideId}/accept`);
    return response.data;
  },

  rejectRide: async (rideId: string): Promise<void> => {
    await api.post(`/rides/${rideId}/reject`);
  },

  updateRideStatus: async (rideId: string, status: string): Promise<Ride> => {
    const response = await api.put(`/rides/${rideId}/status`, { status });
    return response.data;
  },

  getRideHistory: async (page: number = 0, size: number = 10): Promise<RideHistoryResponse> => {
    const response = await api.get('/rides/history', {
      params: { page, size },
    });
    return response.data;
  },

  getEarnings: async (): Promise<EarningsStats> => {
    const response = await api.get('/drivers/earnings');
    return response.data;
  },
};
