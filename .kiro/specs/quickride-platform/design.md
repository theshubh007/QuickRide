# QuickRide Platform Design Document

## Overview

QuickRide is a microservices-based ride-sharing platform designed for high availability, scalability, and real-time performance. The architecture leverages event-driven patterns with Kafka for inter-service communication, Redis for caching hot data, and a combination of Spring Boot and FastAPI services for business logic and ML inference.

The system is containerized using Docker and orchestrated with Kubernetes on AWS infrastructure, enabling horizontal scaling and fault tolerance. The frontend is built with React.js for responsive user experiences across Rider, Driver, and Admin portals.

## Architecture

### High-Level Architecture

```
┌─────────────────────────────────────────────────────────────────┐
│                         Load Balancer (AWS ELB)                  │
└────────────────────────────┬────────────────────────────────────┘
                             │
        ┏────────────────────┼────────────────────┓
        ▼                    ▼                    ▼
┌──────────────┐    ┌──────────────┐    ┌──────────────┐
│   Rider      │    │   Driver     │    │    Admin     │
│   Portal     │    │   Portal     │    │   Portal     │
│  (React.js)  │    │  (React.js)  │    │  (React.js)  │
└──────┬───────┘    └──────┬───────┘    └──────┬───────┘
       │                   │                    │
       └───────────────────┼────────────────────┘
                           │
                ┌──────────▼──────────┐
                │   API Gateway       │
                │   (Spring Boot)     │
                └──────────┬──────────┘
                           │
        ┏──────────────────┼──────────────────┓
        ▼                  ▼                  ▼
┌──────────────┐  ┌──────────────┐  ┌──────────────┐
│    Auth      │  │    Ride      │  │    User      │
│   Service    │  │   Service    │  │   Service    │
│(Spring Boot) │  │(Spring Boot) │  │(Spring Boot) │
└──────┬───────┘  └──────┬───────┘  └──────┬───────┘
       │                 │                  │
       │          ┌──────▼───────┐          │
       │          │   Matching   │          │
       │          │   Service    │          │
       │          │(Spring Boot) │          │
       │          └──────┬───────┘          │
       │                 │                  │
       │          ┌──────▼───────┐          │
       │          │   Pricing    │          │
       │          │   Service    │          │
       │          │  (FastAPI)   │          │
       │          └──────┬───────┘          │
       │                 │                  │
       └─────────────────┼──────────────────┘
                         │
              ┌──────────▼──────────┐
              │   Kafka Cluster     │
              │  (Event Streaming)  │
              └──────────┬──────────┘
                         │
        ┏────────────────┼────────────────┓
        ▼                ▼                ▼
┌──────────────┐  ┌──────────────┐  ┌──────────────┐
│    Redis     │  │    MySQL     │  │   Mapbox     │
│   (Cache)    │  │  (Database)  │  │     API      │
└──────────────┘  └──────────────┘  └──────────────┘
```

### Microservices Architecture

**Backend Services:**
- **API Gateway**: Entry point for all client requests, handles routing, rate limiting, and request validation
- **Auth Service**: Manages user authentication, JWT token generation/validation, and role-based access control
- **User Service**: Handles user profile management for Riders, Drivers, and Admins
- **Ride Service**: Manages ride lifecycle (creation, updates, completion, history)
- **Matching Service**: Real-time driver-rider matching algorithm with geospatial queries
- **Pricing Service**: ML-based dynamic fare calculation using LightGBM model

**Infrastructure Components:**
- **Kafka**: Event streaming for real-time updates (ride events, location updates, notifications)
- **Redis**: Caching layer for active rides, user sessions, driver locations, and frequently accessed data
- **MySQL**: Primary data store for users, rides, transactions, and historical data
- **Mapbox API**: Geolocation services, mapping, routing, and geocoding

### Deployment Architecture

```
AWS Cloud
├── VPC
│   ├── Public Subnet (Load Balancer)
│   ├── Private Subnet (Application Tier)
│   │   ├── EKS Cluster (Kubernetes)
│   │   │   ├── API Gateway Pods
│   │   │   ├── Auth Service Pods
│   │   │   ├── User Service Pods
│   │   │   ├── Ride Service Pods
│   │   │   ├── Matching Service Pods
│   │   │   └── Pricing Service Pods
│   │   ├── ElastiCache (Redis)
│   │   └── MSK (Managed Kafka)
│   └── Private Subnet (Data Tier)
│       └── RDS MySQL (Multi-AZ)
├── S3 (Static Assets, Logs)
├── CloudWatch (Monitoring)
└── Auto Scaling Groups
```

## Components and Interfaces

### 1. API Gateway

**Responsibilities:**
- Route requests to appropriate microservices
- JWT token validation
- Rate limiting (per user/IP)
- Request/response logging
- CORS handling

**Endpoints:**
```
POST   /api/v1/auth/login
POST   /api/v1/auth/register
POST   /api/v1/auth/logout
GET    /api/v1/users/{userId}
PUT    /api/v1/users/{userId}
POST   /api/v1/rides
GET    /api/v1/rides/{rideId}
GET    /api/v1/rides/history
PUT    /api/v1/drivers/availability
GET    /api/v1/admin/dashboard
POST   /api/v1/pricing/estimate
```

**Technology:** Spring Boot with Spring Cloud Gateway

### 2. Auth Service

**Responsibilities:**
- User authentication (email/password)
- JWT token generation with role claims
- Token validation and refresh
- Password hashing (BCrypt)
- Session management

**Interface:**
```java
public interface AuthService {
    AuthResponse login(LoginRequest request);
    AuthResponse register(RegisterRequest request);
    void logout(String token);
    boolean validateToken(String token);
    TokenClaims extractClaims(String token);
}
```

**Database Tables:**
- `users` (id, email, password_hash, role, created_at, updated_at)
- `sessions` (token_id, user_id, expires_at, created_at)

### 3. User Service

**Responsibilities:**
- User profile CRUD operations
- Driver verification and onboarding
- User ratings and reviews
- Profile photo management

**Interface:**
```java
public interface UserService {
    UserProfile getUserProfile(String userId);
    UserProfile updateProfile(String userId, UpdateProfileRequest request);
    DriverProfile getDriverProfile(String driverId);
    void updateDriverStatus(String driverId, DriverStatus status);
    List<Review> getUserReviews(String userId);
}
```

**Database Tables:**
- `user_profiles` (user_id, name, phone, photo_url, rating, total_rides)
- `driver_profiles` (driver_id, vehicle_type, license_number, status, current_location)
- `reviews` (id, ride_id, reviewer_id, reviewee_id, rating, comment)

### 4. Ride Service

**Responsibilities:**
- Ride request creation and management
- Ride status updates
- Ride history and analytics
- Payment processing integration

**Interface:**
```java
public interface RideService {
    Ride createRide(CreateRideRequest request);
    Ride getRide(String rideId);
    Ride updateRideStatus(String rideId, RideStatus status);
    List<Ride> getRideHistory(String userId, Pageable pageable);
    RideStats getRideStatistics(String userId);
}
```

**Database Tables:**
- `rides` (id, rider_id, driver_id, pickup_lat, pickup_lng, dropoff_lat, dropoff_lng, status, fare, created_at, completed_at)
- `ride_locations` (id, ride_id, lat, lng, timestamp)

**Kafka Events:**
- `ride.created`
- `ride.assigned`
- `ride.started`
- `ride.completed`
- `ride.cancelled`

### 5. Matching Service

**Responsibilities:**
- Real-time driver-rider matching
- Geospatial queries for nearby drivers
- Matching algorithm optimization
- Driver availability management

**Interface:**
```java
public interface MatchingService {
    MatchResult findDriver(RideRequest request);
    void updateDriverLocation(String driverId, Location location);
    List<Driver> getNearbyDrivers(Location location, double radiusKm);
    void notifyDriver(String driverId, RideAssignment assignment);
}
```

**Matching Algorithm:**
1. Query Redis for active drivers within configurable radius (default 5km)
2. Filter by vehicle type and availability
3. Calculate score: `score = (1 / distance) * rating * acceptance_rate`
4. Select top driver and send assignment
5. If no acceptance within 60s, reassign to next driver

**Redis Data Structures:**
- Geospatial index: `drivers:locations` (GEOADD/GEORADIUS)
- Hash: `driver:{driverId}:status` (available, busy, offline)
- Sorted Set: `drivers:ratings` (for ranking)

### 6. Pricing Service

**Responsibilities:**
- Dynamic fare calculation using ML model
- Surge pricing based on demand
- Fare estimation before ride
- Final fare calculation after ride

**Interface:**
```python
class PricingService:
    def estimate_fare(self, request: FareEstimateRequest) -> FareEstimate:
        pass
    
    def calculate_final_fare(self, ride: Ride) -> Decimal:
        pass
    
    def get_surge_multiplier(self, location: Location, time: datetime) -> float:
        pass
```

**ML Model (LightGBM):**
- **Features**: distance, duration, time_of_day, day_of_week, pickup_location, dropoff_location, demand_level, traffic_score
- **Target**: fare_amount
- **Training**: Historical ride data with actual fares
- **Deployment**: Model served via FastAPI endpoint, loaded at startup
- **Performance**: ~25% pricing error reduction vs. rule-based pricing

**Pricing Formula:**
```
base_fare = model.predict(features)
surge_multiplier = calculate_surge(location, time)
final_fare = base_fare * surge_multiplier
```

### 7. Frontend Applications

**Rider Portal (React.js):**
- Components: RideRequest, MapView, RideTracking, RideHistory, Profile
- State Management: Redux for global state (user, active ride)
- Real-time Updates: WebSocket connection for ride status
- Map Integration: Mapbox GL JS for interactive maps

**Driver Portal (React.js):**
- Components: AvailabilityToggle, RideRequests, Navigation, Earnings, Profile
- Real-time Updates: WebSocket for ride assignments
- Background Location: Periodic location updates to backend

**Admin Portal (React.js):**
- Components: Dashboard, UserManagement, RideMonitoring, Analytics, SystemConfig
- Charts: Real-time metrics visualization
- Data Tables: User and ride management interfaces

## Data Models

### User
```typescript
interface User {
  id: string;
  email: string;
  role: 'RIDER' | 'DRIVER' | 'ADMIN';
  profile: UserProfile;
  createdAt: Date;
  updatedAt: Date;
}

interface UserProfile {
  name: string;
  phone: string;
  photoUrl?: string;
  rating: number;
  totalRides: number;
}
```

### Driver
```typescript
interface Driver extends User {
  driverProfile: DriverProfile;
}

interface DriverProfile {
  vehicleType: 'SEDAN' | 'SUV' | 'LUXURY';
  licensePlate: string;
  licenseNumber: string;
  status: 'AVAILABLE' | 'BUSY' | 'OFFLINE';
  currentLocation?: Location;
  acceptanceRate: number;
}
```

### Ride
```typescript
interface Ride {
  id: string;
  riderId: string;
  driverId?: string;
  pickup: Location;
  dropoff: Location;
  status: RideStatus;
  fare: number;
  distance: number;
  duration: number;
  createdAt: Date;
  startedAt?: Date;
  completedAt?: Date;
}

enum RideStatus {
  REQUESTED = 'REQUESTED',
  ASSIGNED = 'ASSIGNED',
  ACCEPTED = 'ACCEPTED',
  STARTED = 'STARTED',
  COMPLETED = 'COMPLETED',
  CANCELLED = 'CANCELLED'
}

interface Location {
  lat: number;
  lng: number;
  address?: string;
}
```

### Kafka Event Schema
```typescript
interface RideEvent {
  eventType: 'RIDE_CREATED' | 'RIDE_ASSIGNED' | 'RIDE_STARTED' | 'RIDE_COMPLETED';
  rideId: string;
  riderId: string;
  driverId?: string;
  timestamp: Date;
  payload: any;
}

interface LocationUpdateEvent {
  eventType: 'LOCATION_UPDATE';
  driverId: string;
  location: Location;
  timestamp: Date;
}
```

## Error Handling

### Error Response Format
```json
{
  "error": {
    "code": "DRIVER_NOT_FOUND",
    "message": "No available drivers found in your area",
    "timestamp": "2025-11-11T10:30:00Z",
    "path": "/api/v1/rides"
  }
}
```

### Error Categories

**Authentication Errors (401):**
- `INVALID_CREDENTIALS`: Wrong email/password
- `TOKEN_EXPIRED`: JWT token expired
- `INVALID_TOKEN`: Malformed or invalid token

**Authorization Errors (403):**
- `INSUFFICIENT_PERMISSIONS`: User lacks required role
- `ACCOUNT_SUSPENDED`: User account is suspended

**Business Logic Errors (400):**
- `DRIVER_NOT_FOUND`: No drivers available
- `INVALID_LOCATION`: Invalid coordinates
- `RIDE_ALREADY_ACTIVE`: User has an active ride
- `INVALID_RIDE_STATUS`: Invalid status transition

**System Errors (500):**
- `DATABASE_ERROR`: Database connection/query failure
- `KAFKA_ERROR`: Event publishing failure
- `EXTERNAL_API_ERROR`: Mapbox API failure

### Retry Strategy

**Database Operations:**
- Retry up to 3 times with exponential backoff (100ms, 200ms, 400ms)
- Circuit breaker pattern for database connections

**Kafka Publishing:**
- Retry up to 5 times with exponential backoff
- Dead letter queue for failed events

**External API Calls (Mapbox):**
- Retry up to 2 times with 500ms delay
- Fallback to cached map data if available
- Circuit breaker with 30s timeout

### Logging

**Log Levels:**
- ERROR: System failures, unhandled exceptions
- WARN: Retries, degraded performance, business rule violations
- INFO: Request/response logs, ride lifecycle events
- DEBUG: Detailed debugging information (disabled in production)

**Structured Logging:**
```json
{
  "timestamp": "2025-11-11T10:30:00Z",
  "level": "INFO",
  "service": "ride-service",
  "traceId": "abc123",
  "userId": "user456",
  "message": "Ride created successfully",
  "metadata": {
    "rideId": "ride789",
    "pickup": {"lat": 37.7749, "lng": -122.4194}
  }
}
```

## Testing Strategy

### Unit Testing
- **Framework**: JUnit 5 (Spring Boot), pytest (FastAPI)
- **Coverage Target**: 80% code coverage for business logic
- **Focus Areas**: Service layer methods, pricing algorithms, matching logic
- **Mocking**: Mockito for Java, unittest.mock for Python

### Integration Testing
- **Framework**: Spring Boot Test, TestContainers
- **Scope**: API endpoints, database operations, Kafka producers/consumers
- **Test Database**: TestContainers MySQL for isolated testing
- **Test Kafka**: Embedded Kafka for event testing

### End-to-End Testing
- **Framework**: Selenium WebDriver for frontend
- **Scenarios**:
  - Complete ride flow (request → match → start → complete)
  - Driver availability toggle and ride acceptance
  - Admin dashboard operations
- **Environment**: Staging environment with test data

### Performance Testing
- **Tool**: Apache JMeter
- **Scenarios**:
  - 10,000 concurrent users creating rides
  - 5,000 concurrent driver location updates
  - API response time under load (target: <3s for 95th percentile)
- **Metrics**: Throughput, latency, error rate, resource utilization

### Load Testing Strategy
1. Baseline test: 1,000 users, establish performance baseline
2. Stress test: Gradually increase to 15,000 users to find breaking point
3. Spike test: Sudden traffic spike to test auto-scaling
4. Endurance test: 10,000 users for 2 hours to detect memory leaks

### API Testing
- **Tool**: Postman collections for manual testing
- **Automation**: Newman for CI/CD integration
- **Documentation**: Swagger/OpenAPI 3.0 specification
- **Contract Testing**: Ensure API contracts are maintained across versions

## Security Considerations

### Authentication & Authorization
- JWT tokens with 24-hour expiration
- Refresh tokens with 30-day expiration
- Role-based access control (RBAC)
- Password hashing with BCrypt (cost factor 12)

### Data Protection
- TLS 1.3 for all API communications
- Encryption at rest for sensitive data (PII)
- Database connection encryption
- API key rotation for external services

### Rate Limiting
- Per-user: 100 requests/minute
- Per-IP: 1000 requests/minute
- Ride creation: 5 requests/minute per user

### Input Validation
- Request payload validation using Bean Validation (Java)
- SQL injection prevention via parameterized queries
- XSS prevention in frontend (React escaping)
- CORS configuration for allowed origins

## Monitoring and Observability

### Metrics (CloudWatch)
- Request rate, error rate, latency (p50, p95, p99)
- Active rides, available drivers
- Kafka lag, Redis hit rate
- Database connection pool utilization
- CPU, memory, disk usage per service

### Distributed Tracing
- AWS X-Ray for request tracing across microservices
- Correlation IDs for request tracking

### Alerting
- High error rate (>5% for 5 minutes)
- High latency (p95 >5s for 5 minutes)
- Low driver availability (<10 drivers)
- Database connection failures
- Kafka consumer lag (>1000 messages)

### Health Checks
- Kubernetes liveness probe: `/actuator/health/liveness`
- Kubernetes readiness probe: `/actuator/health/readiness`
- Dependency checks: Database, Redis, Kafka connectivity
