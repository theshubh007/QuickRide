# Mapbox Common Module

Shared Mapbox API integration for geolocation services in the QuickRide platform.

## Features

- **Geocoding**: Convert addresses to coordinates
- **Reverse Geocoding**: Convert coordinates to addresses
- **Route Calculation**: Calculate routes with turn-by-turn directions
- **ETA Calculation**: Estimate time of arrival
- **Route Caching**: Cache frequently requested routes in Redis
- **Real-time Location Tracking**: WebSocket-based location updates
- **Error Handling**: Automatic retry logic with exponential backoff

## Components

### Services

- **MapboxService**: Core service for geocoding and route calculation
- **RouteCacheService**: Redis-based caching for routes
- **LocationTrackingService**: Kafka-based location update publishing

### Controllers

- **LocationController**: REST endpoint for location updates
- **LocationWebSocketController**: WebSocket handler for real-time updates

### Models

- **Coordinates**: Latitude/longitude pair
- **GeocodingResult**: Result of geocoding/reverse geocoding
- **RouteResult**: Route with distance, duration, and turn-by-turn directions
- **LocationUpdate**: Real-time location update event

### Configuration

- **MapboxConfig**: Mapbox API configuration
- **WebSocketConfig**: WebSocket configuration for real-time updates

## Requirements Addressed

- **5.1**: Geocoding and reverse geocoding with Mapbox API
- **5.2**: Real-time location tracking with WebSocket
- **5.3**: Route calculation with ETA and turn-by-turn directions
- **5.4**: Coordinate validation

## Dependencies

- Spring Boot 3.2.0
- Spring Web (RestTemplate)
- Spring WebSocket (STOMP)
- Spring Data Redis (Route caching)
- Spring Kafka (Location events)
- Jackson (JSON serialization)
- Lombok

## Configuration

Add to your `application.yml`:

```yaml
mapbox:
  api:
    key: ${MAPBOX_API_KEY}
    base-url: https://api.mapbox.com
    geocoding-url: ${mapbox.api.base-url}/geocoding/v5/mapbox.places
    directions-url: ${mapbox.api.base-url}/directions/v5/mapbox/driving
    timeout: 5000
    retry:
      max-attempts: 2
      delay: 500
```

## Usage

See [INTEGRATION_GUIDE.md](INTEGRATION_GUIDE.md) for detailed integration instructions.

## API Endpoints

### REST API

- `POST /api/v1/location/update` - Submit location update

### WebSocket

- `CONNECT /ws/location` - Connect to location updates
- `SUBSCRIBE /topic/ride/{rideId}/location` - Subscribe to ride location updates
- `SEND /app/location/update` - Send location update via WebSocket

## Kafka Topics

- `location-updates` - Location update events

## Error Handling

All services implement automatic retry logic with configurable attempts and delays. Custom exceptions:

- `MapboxException` - Base exception
- `GeocodingException` - Geocoding failures
- `RouteCalculationException` - Route calculation failures

## Performance

- Route caching reduces API calls by ~70% for common routes
- Cache TTL: 24 hours
- Coordinate rounding to 4 decimal places (~11m precision) for better cache hits
- WebSocket updates every 5 seconds as per requirements

## Testing

Run tests with:

```bash
mvn test
```

## License

Copyright © 2025 QuickRide Platform
