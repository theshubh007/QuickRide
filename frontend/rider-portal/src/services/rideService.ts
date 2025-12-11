import api from './api';

interface Location {
  lat: number;
  lng: number;
  address?: string;
}

interface CreateRideRequest {
  pickup: Location;
  dropoff: Location;
}

interface FareEstimateRequest {
  pickup: Location;
  dropoff: Location;
}

interface FareEstimateResponse {
  estimatedFare: number;
  distance: number;
  duration: number;
}

interface Ride {
  id: string;
  riderId: string;
  driverId?: string;
  pickup: Location;
  dropoff: Location;
  status: string;
  fare: number;
  distance?: number;
  duration?: number;
  createdAt: string;
  startedAt?: string;
  completedAt?: string;
}

export const rideService = {
  createRide: async (rideData: CreateRideRequest): Promise<Ride> => {
    const response = await api.post<Ride>('/rides', rideData);
    return response.data;
  },

  getRide: async (rideId: string): Promise<Ride> => {
    const response = await api.get<Ride>(`/rides/${rideId}`);
    return response.data;
  },

  getRideHistory: async (page: number = 0, size: number = 10): Promise<Ride[]> => {
    const response = await api.get<Ride[]>('/rides/history', {
      params: { page, size },
    });
    return response.data;
  },

  estimateFare: async (request: FareEstimateRequest): Promise<FareEstimateResponse> => {
    const response = await api.post<FareEstimateResponse>('/pricing/estimate', request);
    return response.data;
  },

  cancelRide: async (rideId: string): Promise<void> => {
    await api.put(`/rides/${rideId}/cancel`);
  },
};
