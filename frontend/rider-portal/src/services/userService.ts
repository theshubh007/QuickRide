import api from './api';

interface UserProfile {
  id: string;
  email: string;
  name: string;
  phone: string;
  photoUrl?: string;
  rating: number;
  totalRides: number;
}

interface UpdateProfileRequest {
  name?: string;
  phone?: string;
  photoUrl?: string;
}

export const userService = {
  getProfile: async (userId: string): Promise<UserProfile> => {
    const response = await api.get<UserProfile>(`/users/${userId}`);
    return response.data;
  },

  updateProfile: async (userId: string, updates: UpdateProfileRequest): Promise<UserProfile> => {
    const response = await api.put<UserProfile>(`/users/${userId}`, updates);
    return response.data;
  },
};
