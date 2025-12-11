import { driverService } from './driverService';

const LOCATION_UPDATE_INTERVAL = parseInt(
  process.env.REACT_APP_LOCATION_UPDATE_INTERVAL || '5000'
);

class LocationService {
  private watchId: number | null = null;
  private intervalId: NodeJS.Timeout | null = null;
  private currentLocation: { lat: number; lng: number } | null = null;
  private isTracking = false;

  startTracking(): void {
    if (this.isTracking) {
      return;
    }

    if (!navigator.geolocation) {
      console.error('Geolocation is not supported by this browser');
      return;
    }

    this.isTracking = true;

    // Watch position for real-time updates
    this.watchId = navigator.geolocation.watchPosition(
      (position) => {
        this.currentLocation = {
          lat: position.coords.latitude,
          lng: position.coords.longitude,
        };
      },
      (error) => {
        console.error('Error getting location:', error);
      },
      {
        enableHighAccuracy: true,
        timeout: 10000,
        maximumAge: 0,
      }
    );

    // Send location updates to server every 5 seconds
    this.intervalId = setInterval(() => {
      if (this.currentLocation) {
        this.sendLocationUpdate(this.currentLocation);
      }
    }, LOCATION_UPDATE_INTERVAL);
  }

  stopTracking(): void {
    if (this.watchId !== null) {
      navigator.geolocation.clearWatch(this.watchId);
      this.watchId = null;
    }

    if (this.intervalId !== null) {
      clearInterval(this.intervalId);
      this.intervalId = null;
    }

    this.isTracking = false;
    this.currentLocation = null;
  }

  private async sendLocationUpdate(location: { lat: number; lng: number }): Promise<void> {
    try {
      await driverService.updateLocation(location);
    } catch (error) {
      console.error('Failed to send location update:', error);
    }
  }

  getCurrentLocation(): { lat: number; lng: number } | null {
    return this.currentLocation;
  }

  isCurrentlyTracking(): boolean {
    return this.isTracking;
  }
}

export const locationService = new LocationService();
