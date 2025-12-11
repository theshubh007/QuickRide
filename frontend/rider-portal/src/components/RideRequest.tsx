import React, { useState, useEffect, useRef } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import mapboxgl from 'mapbox-gl';
import { RootState } from '../store';
import { setActiveRide, setFareEstimate, setLoading, setError } from '../store/slices/rideSlice';
import { rideService } from '../services/rideService';
import './RideRequest.css';

mapboxgl.accessToken = process.env.REACT_APP_MAPBOX_TOKEN || '';

interface Location {
  lat: number;
  lng: number;
  address?: string;
}

const RideRequest: React.FC = () => {
  const mapContainer = useRef<HTMLDivElement>(null);
  const map = useRef<mapboxgl.Map | null>(null);
  const pickupMarker = useRef<mapboxgl.Marker | null>(null);
  const dropoffMarker = useRef<mapboxgl.Marker | null>(null);

  const [pickupAddress, setPickupAddress] = useState('');
  const [dropoffAddress, setDropoffAddress] = useState('');
  const [pickup, setPickup] = useState<Location | null>(null);
  const [dropoff, setDropoff] = useState<Location | null>(null);
  const [pickupSuggestions, setPickupSuggestions] = useState<any[]>([]);
  const [dropoffSuggestions, setDropoffSuggestions] = useState<any[]>([]);
  const [estimating, setEstimating] = useState(false);

  const dispatch = useDispatch();
  const { fareEstimate, loading, error } = useSelector((state: RootState) => state.ride);

  useEffect(() => {
    if (!map.current && mapContainer.current) {
      map.current = new mapboxgl.Map({
        container: mapContainer.current,
        style: 'mapbox://styles/mapbox/streets-v12',
        center: [-122.4194, 37.7749], // San Francisco
        zoom: 12,
      });

      map.current.addControl(new mapboxgl.NavigationControl(), 'top-right');
    }
  }, []);

  const searchLocation = async (query: string, isPickup: boolean) => {
    if (query.length < 3) {
      isPickup ? setPickupSuggestions([]) : setDropoffSuggestions([]);
      return;
    }

    try {
      const response = await fetch(
        `https://api.mapbox.com/geocoding/v5/mapbox.places/${encodeURIComponent(query)}.json?access_token=${mapboxgl.accessToken}&limit=5`
      );
      const data = await response.json();
      isPickup ? setPickupSuggestions(data.features) : setDropoffSuggestions(data.features);
    } catch (err) {
      console.error('Error searching location:', err);
    }
  };

  const selectLocation = (feature: any, isPickup: boolean) => {
    const [lng, lat] = feature.center;
    const location: Location = {
      lat,
      lng,
      address: feature.place_name,
    };

    if (isPickup) {
      setPickup(location);
      setPickupAddress(feature.place_name);
      setPickupSuggestions([]);

      if (pickupMarker.current) {
        pickupMarker.current.remove();
      }
      pickupMarker.current = new mapboxgl.Marker({ color: '#667eea' })
        .setLngLat([lng, lat])
        .addTo(map.current!);
    } else {
      setDropoff(location);
      setDropoffAddress(feature.place_name);
      setDropoffSuggestions([]);

      if (dropoffMarker.current) {
        dropoffMarker.current.remove();
      }
      dropoffMarker.current = new mapboxgl.Marker({ color: '#764ba2' })
        .setLngLat([lng, lat])
        .addTo(map.current!);
    }

    if (map.current) {
      map.current.flyTo({ center: [lng, lat], zoom: 14 });
    }
  };

  useEffect(() => {
    if (pickup && dropoff) {
      estimateFare();
      if (map.current) {
        const bounds = new mapboxgl.LngLatBounds();
        bounds.extend([pickup.lng, pickup.lat]);
        bounds.extend([dropoff.lng, dropoff.lat]);
        map.current.fitBounds(bounds, { padding: 100 });
      }
    }
  }, [pickup, dropoff]);

  const estimateFare = async () => {
    if (!pickup || !dropoff) return;

    setEstimating(true);
    try {
      const estimate = await rideService.estimateFare({ pickup, dropoff });
      dispatch(setFareEstimate(estimate.estimatedFare));
    } catch (err: any) {
      console.error('Error estimating fare:', err);
      dispatch(setError('Failed to estimate fare'));
    } finally {
      setEstimating(false);
    }
  };

  const handleRequestRide = async () => {
    if (!pickup || !dropoff) {
      dispatch(setError('Please select both pickup and dropoff locations'));
      return;
    }

    dispatch(setLoading(true));
    dispatch(setError(null));

    try {
      const ride = await rideService.createRide({ pickup, dropoff });
      dispatch(setActiveRide(ride));
    } catch (err: any) {
      const errorMessage = err.response?.data?.error?.message || 'Failed to create ride request';
      dispatch(setError(errorMessage));
    } finally {
      dispatch(setLoading(false));
    }
  };

  return (
    <div className="ride-request">
      <div className="ride-request-form">
        <h2>Request a Ride</h2>

        <div className="location-input-group">
          <div className="location-input-wrapper">
            <label>Pickup Location</label>
            <input
              type="text"
              value={pickupAddress}
              onChange={(e) => {
                setPickupAddress(e.target.value);
                searchLocation(e.target.value, true);
              }}
              placeholder="Enter pickup address"
            />
            {pickupSuggestions.length > 0 && (
              <ul className="suggestions-list">
                {pickupSuggestions.map((feature) => (
                  <li
                    key={feature.id}
                    onClick={() => selectLocation(feature, true)}
                  >
                    {feature.place_name}
                  </li>
                ))}
              </ul>
            )}
          </div>

          <div className="location-input-wrapper">
            <label>Dropoff Location</label>
            <input
              type="text"
              value={dropoffAddress}
              onChange={(e) => {
                setDropoffAddress(e.target.value);
                searchLocation(e.target.value, false);
              }}
              placeholder="Enter dropoff address"
            />
            {dropoffSuggestions.length > 0 && (
              <ul className="suggestions-list">
                {dropoffSuggestions.map((feature) => (
                  <li
                    key={feature.id}
                    onClick={() => selectLocation(feature, false)}
                  >
                    {feature.place_name}
                  </li>
                ))}
              </ul>
            )}
          </div>
        </div>

        {fareEstimate !== null && (
          <div className="fare-estimate">
            <h3>Estimated Fare</h3>
            <p className="fare-amount">${fareEstimate.toFixed(2)}</p>
            {estimating && <p className="estimating">Calculating...</p>}
          </div>
        )}

        {error && <div className="error-message">{error}</div>}

        <button
          className="request-ride-button"
          onClick={handleRequestRide}
          disabled={!pickup || !dropoff || loading}
        >
          {loading ? 'Requesting...' : 'Request Ride'}
        </button>
      </div>

      <div ref={mapContainer} className="map-container" />
    </div>
  );
};

export default RideRequest;
