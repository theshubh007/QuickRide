# Implementation Plan

- [x] 1. Set up project structure and infrastructure configuration





  - Create root directory structure with separate folders for backend services, frontend apps, and infrastructure
  - Set up Docker Compose for local development environment
  - Create Kubernetes deployment manifests for each microservice
  - Configure AWS infrastructure as code (Terraform or CloudFormation) for EKS, RDS, ElastiCache, MSK
  - Set up CI/CD pipeline configuration (GitHub Actions or Jenkins)
  - _Requirements: 6.3, 6.4_

- [x] 2. Implement database schema and migrations


  - Create MySQL database schema with tables for users, user_profiles, driver_profiles, rides, ride_locations, reviews, sessions
  - Write database migration scripts using Flyway or Liquibase
  - Set up database connection pooling configuration
  - Create database indexes for performance optimization (user_id, ride_id, location queries)
  - _Requirements: 9.1, 9.5_

- [x] 3. Set up Kafka infrastructure and event schemas






  - Configure Kafka topics: ride-events, location-updates, notifications
  - Define Avro or JSON schemas for ride events and location updates
  - Implement Kafka producer and consumer base classes with error handling
  - Configure Kafka consumer groups for each microservice
  - _Requirements: 4.3, 2.3, 5.5_

- [x] 4. Set up Redis caching layer






  - Configure Redis connection with connection pooling
  - Implement Redis repository classes for driver locations (geospatial), user sessions, active rides
  - Set up TTL policies for different data types
  - Create cache invalidation strategies
  - _Requirements: 4.2, 4.5, 7.1_

- [x] 5. Implement Auth Service





- [x] 5.1 Create user authentication endpoints


  - Implement POST /api/v1/auth/register endpoint with email validation and password hashing (BCrypt)
  - Implement POST /api/v1/auth/login endpoint with credential verification
  - Implement POST /api/v1/auth/logout endpoint with session invalidation
  - Create user registration for Rider, Driver, and Admin roles
  - _Requirements: 1.1, 1.4_




- [x] 5.2 Implement JWT token management









  - Create JWT token generation with role-based claims (user_id, role, expiration)
  - Implement JWT token validation middleware
  - Create refresh token mechanism with 30-day expiration
  - Implement token blacklist in Redis for logout functionality
  - _Requirements: 1.1, 1.2, 1.3, 1.5_

- [x] 5.3 Write unit tests for Auth Service
  - Test user registration with valid and invalid inputs
  - Test login with correct and incorrect credentials
  - Test JWT token generation and validation
  - Test token expiration and refresh logic
  - _Requirements: 1.1, 1.2, 1.3_

- [x] 6. Implement API Gateway





- [x] 6.1 Create API Gateway with Spring Cloud Gateway


  - Set up routing configuration for all microservices
  - Implement JWT validation filter for protected endpoints
  - Create rate limiting filter (100 req/min per user, 1000 req/min per IP)
  - Implement CORS configuration
  - Add request/response logging filter
  - _Requirements: 1.2, 4.4_

- [x] 6.2 Implement error handling and response formatting




  - Create global exception handler with standardized error response format
  - Implement HTTP status code mapping for different error types
  - Add correlation ID generation for request tracing
  - _Requirements: 10.4_

- [x] 6.3 Create API documentation
  - Set up Swagger/OpenAPI 3.0 configuration
  - Document all API endpoints with request/response examples
  - Create Postman collection for API testing
  - _Requirements: 10.1, 10.2_

- [x] 7. Implement User Service



- [x] 7.1 Create user profile management endpoints


  - Implement GET /api/v1/users/{userId} endpoint to retrieve user profile
  - Implement PUT /api/v1/users/{userId} endpoint to update profile (name, phone, photo)
  - Implement GET /api/v1/users/{userId}/reviews endpoint to fetch user reviews
  - Add input validation for profile updates
  - _Requirements: 1.4_

- [x] 7.2 Implement driver profile management


  - Create GET /api/v1/drivers/{driverId} endpoint for driver profile
  - Implement PUT /api/v1/drivers/{driverId} endpoint for driver details (vehicle type, license)
  - Create PUT /api/v1/drivers/availability endpoint to toggle driver status
  - Store driver status updates in Redis cache
  - _Requirements: 7.1, 7.4_

- [x] 7.3 Write integration tests for User Service
  - Test user profile CRUD operations
  - Test driver profile management
  - Test driver availability toggle
  - _Requirements: 7.1, 7.4_

- [x] 8. Implement Ride Service



- [x] 8.1 Create ride request endpoint


  - Implement POST /api/v1/rides endpoint to create ride request
  - Validate pickup and dropoff locations
  - Store ride in database with REQUESTED status
  - Publish ride.created event to Kafka
  - Return ride ID and estimated fare to client
  - _Requirements: 2.1, 9.2_

- [x] 8.2 Implement ride status management


  - Create PUT /api/v1/rides/{rideId}/status endpoint for status updates
  - Implement status transition validation (REQUESTED → ASSIGNED → ACCEPTED → STARTED → COMPLETED)
  - Publish status change events to Kafka (ride.assigned, ride.started, ride.completed)
  - Update ride timestamps (startedAt, completedAt) based on status
  - _Requirements: 2.3, 2.4, 9.2_

- [x] 8.3 Create ride history and retrieval endpoints


  - Implement GET /api/v1/rides/{rideId} endpoint to fetch ride details
  - Create GET /api/v1/rides/history endpoint with pagination support
  - Add filtering by date range and status
  - Implement GET /api/v1/rides/stats endpoint for ride statistics
  - _Requirements: 7.4_

- [x] 8.4 Implement ride cancellation logic


  - Create PUT /api/v1/rides/{rideId}/cancel endpoint
  - Validate cancellation is allowed based on ride status
  - Publish ride.cancelled event to Kafka
  - Update ride status to CANCELLED in database
  - _Requirements: 2.5_

- [x] 8.5 Write integration tests for Ride Service
  - Test ride creation with valid and invalid locations
  - Test ride status transitions
  - Test ride history retrieval with pagination
  - Test Kafka event publishing
  - _Requirements: 2.1, 2.3, 9.2_

- [x] 9. Implement Matching Service



- [x] 9.1 Create driver location tracking


  - Implement POST /api/v1/drivers/location endpoint to receive location updates
  - Store driver locations in Redis using GEOADD command
  - Publish location update events to Kafka
  - Update location every 5 seconds from driver app
  - _Requirements: 5.2, 5.5, 7.1_

- [x] 9.2 Implement driver matching algorithm


  - Create findDriver method that queries Redis GEORADIUS for nearby drivers (5km radius)
  - Filter drivers by availability status 1and vehicle type
  - Calculate driver score: (1 / distance) * rating * acceptance_rate
  - Select top-scored driver and create ride assignment
  - _Requirements: 2.1, 2.2_

- [x] 9.3 Implement ride assignment and notification


  - Create ride assignment logic that updates ride status to ASSIGNED
  - Publish ride.assigned event to Kafka with driver details
  - Send push notification to driver with ride details
  - Implement 60-second timeout for driver acceptance
  - _Requirements: 2.3, 7.2_

- [x] 9.4 Implement driver acceptance and reassignment


  - Create POST /api/v1/rides/{rideId}/accept endpoint for driver acceptance
  - Update ride status to ACCEPTED and publish event
  - Implement reassignment logic if driver rejects or timeout occurs
  - Retry with next best driver up to 3 times
  - _Requirements: 2.5, 7.3, 7.5_

- [x] 9.5 Consume Kafka events for ride lifecycle


  - Implement Kafka consumer for ride.created events to trigger matching
  - Consume ride.accepted events to stop reassignment timer
  - Consume ride.completed events to mark driver as available
  - _Requirements: 2.3, 4.3_

- [x] 9.6 Write unit tests for matching algorithm
  - Test geospatial queries for nearby drivers
  - Test driver scoring algorithm
  - Test reassignment logic
  - _Requirements: 2.1, 2.2, 2.5_

- [x] 10. Implement Pricing Service with FastAPI






- [x] 10.1 Set up FastAPI application and ML model loading


  - Create FastAPI application structure
  - Load pre-trained LightGBM model at startup
  - Set up model versioning and hot-reloading capability
  - Create health check endpoint
  - _Requirements: 3.2_

- [x] 10.2 Implement fare estimation endpoint


  - Create POST /api/v1/pricing/estimate endpoint
  - Extract features: distance, time_of_day, day_of_week, pickup/dropoff locations
  - Call Mapbox API to calculate route distance and duration
  - Run ML model prediction to get base fare
  - Calculate surge multiplier based on demand
  - Return fare estimate within 2 seconds
  - _Requirements: 3.1, 3.2, 3.4_

- [x] 10.3 Implement final fare calculation

  - Create POST /api/v1/pricing/calculate endpoint for completed rides
  - Use actual distance and duration from ride data
  - Apply surge multiplier from ride start time
  - Store final fare in ride record
  - _Requirements: 3.5_

- [x] 10.4 Implement surge pricing logic


  - Create function to calculate surge multiplier based on active rides in area
  - Query Redis for ride density in geohash regions
  - Apply time-based multipliers (peak hours, weekends)
  - Cache surge multipliers with 5-minute TTL
  - _Requirements: 3.2_

- [x] 10.5 Train and validate LightGBM model
  - Prepare training dataset from historical ride data
  - Train LightGBM model with features: distance, duration, time, location, demand
  - Validate model achieves <25% pricing error on test set
  - Export model in pickle or joblib format
  - _Requirements: 3.3_

- [x] 10.6 Write unit tests for Pricing Service
  - Test fare estimation with various inputs
  - Test surge multiplier calculation
  - Test model prediction accuracy
  - _Requirements: 3.1, 3.2, 3.3_

- [ ] 11. Integrate Mapbox API for geolocation




- [x] 11.1 Implement Mapbox service wrapper


  - Create MapboxService class with API key configuration
  - Implement geocoding method to convert addresses to coordinates
  - Implement reverse geocoding for coordinates to addresses
  - Add error handling and retry logic for API failures
  - _Requirements: 5.1, 5.4_

- [x] 11.2 Implement route calculation


  - Create method to calculate route between pickup and dropoff
  - Fetch turn-by-turn directions from Mapbox Directions API
  - Calculate estimated time of arrival (ETA)
  - Cache frequently requested routes in Redis
  - _Requirements: 5.3_

- [x] 11.3 Implement real-time location tracking


  - Create WebSocket endpoint for real-time location updates
  - Consume location update events from Kafka
  - Push driver location to rider's map every 5 seconds
  - _Requirements: 5.2_

- [x] 11.4 Write integration tests for Mapbox integration
  - Test geocoding and reverse geocoding
  - Test route calculation
  - Test error handling for API failures
  - _Requirements: 5.1, 5.3_

- [x] 12. Implement Rider Portal (React.js)





- [x] 12.1 Set up React application structure


  - Create React app with TypeScript
  - Set up Redux for state management (user, active ride)
  - Configure React Router for navigation
  - Set up Axios for API calls with JWT interceptor
  - _Requirements: 1.2_

- [x] 12.2 Implement authentication pages


  - Create Login component with email/password form
  - Create Register component for new riders
  - Implement JWT token storage in localStorage
  - Add protected route wrapper for authenticated pages
  - _Requirements: 1.1, 1.4_

- [x] 12.3 Create ride request interface


  - Build RideRequest component with pickup/dropoff input fields
  - Integrate Mapbox GL JS for interactive map
  - Implement location search with autocomplete
  - Display fare estimate before booking
  - Add "Request Ride" button to create ride
  - _Requirements: 2.1, 3.1, 3.4, 5.1_

- [x] 12.4 Implement real-time ride tracking


  - Create RideTracking component with live map
  - Establish WebSocket connection for ride updates
  - Display driver location on map with 5-second updates
  - Show ride status (assigned, accepted, started)
  - Display ETA and route on map
  - _Requirements: 2.4, 5.2, 5.3_

- [x] 12.5 Create ride history and profile pages


  - Build RideHistory component with paginated list
  - Display past rides with details (date, fare, driver rating)
  - Create Profile component for user details
  - Add ability to update profile information
  - _Requirements: 7.4_

- [x] 13. Implement Driver Portal (React.js)





- [x] 13.1 Set up Driver app structure


  - Create React app with TypeScript and Redux
  - Configure routing and authentication
  - Set up background location tracking
  - _Requirements: 1.2_


- [x] 13.2 Implement driver availability toggle

  - Create AvailabilityToggle component with on/off switch
  - Update driver status via API when toggled
  - Display current status (available, busy, offline)
  - _Requirements: 7.1_



- [x] 13.3 Create ride request notification interface

  - Build RideRequest notification component
  - Display ride details (pickup, dropoff, fare, distance)
  - Add Accept and Reject buttons
  - Implement 60-second countdown timer
  - Auto-dismiss on timeout
  - _Requirements: 7.2, 7.3_




- [x] 13.4 Implement navigation and ride tracking

  - Create Navigation component with turn-by-turn directions
  - Integrate Mapbox for route display
  - Add buttons for ride status updates (Start Trip, Complete Trip)
  - Send location updates every 5 seconds while on trip
  - _Requirements: 5.2, 5.3_


- [x] 13.5 Create earnings and history pages

  - Build Earnings component showing daily/weekly/monthly earnings
  - Display ride history with details
  - Show driver rating and statistics
  - _Requirements: 7.4_

- [x] 14. Implement Admin Portal (React.js)





- [x] 14.1 Set up Admin app structure

  - Create React app with TypeScript and Redux
  - Configure admin-only routing with role check
  - Set up data visualization library (Chart.js or Recharts)
  - _Requirements: 1.2_

- [x] 14.2 Create admin dashboard


  - Build Dashboard component with real-time metrics
  - Display active rides count, available drivers count, total users
  - Show system health indicators (API latency, error rate)
  - Add charts for ride trends and revenue
  - _Requirements: 8.1_

- [x] 14.3 Implement user management interface


  - Create UserManagement component with searchable table
  - Display riders and drivers with details
  - Add ability to view user profiles
  - Implement user account suspension/activation
  - _Requirements: 8.2_

- [x] 14.4 Create ride monitoring interface


  - Build RideMonitoring component with live ride list
  - Display active rides with status and locations
  - Add filters by status, date range
  - Show ride details on click
  - _Requirements: 8.4_

- [x] 14.5 Implement system configuration


  - Create SystemConfig component for parameter management
  - Add controls for pricing multipliers, matching radius
  - Implement configuration update API calls
  - _Requirements: 8.5_

  - [x] 15. Set up monitoring and observability



- [x] 15.1 Configure CloudWatch metrics


  - Set up custom metrics for request rate, error rate, latency
  - Create metrics for active rides, available drivers
  - Configure Kafka lag monitoring
  - Add Redis hit rate metrics
  - _Requirements: 4.1, 4.2, 6.1_

- [x] 15.2 Implement distributed tracing


  - Integrate AWS X-Ray SDK in all services
  - Add correlation ID generation in API Gateway
  - Propagate trace context through Kafka events
  - _Requirements: 4.4_

- [x] 15.3 Set up health checks and alerting


  - Implement /actuator/health endpoints for Kubernetes probes
  - Create CloudWatch alarms for high error rate, high latency
  - Set up alerts for low driver availability
  - Configure PagerDuty or SNS for critical alerts
  - _Requirements: 6.1, 6.4_

- [x] 15.4 Create monitoring dashboards
  - Build CloudWatch dashboard with key metrics
  - Add service-level dashboards for each microservice
  - Create operational runbooks for common issues
  - _Requirements: 6.1_

- [-] 16. Deploy to AWS and configure auto-scaling



- [x] 16.1 Deploy infrastructure with IaC


  - Apply Terraform/CloudFormation templates to create VPC, subnets, EKS cluster
  - Provision RDS MySQL with Multi-AZ configuration
  - Set up ElastiCache Redis cluster
  - Deploy MSK Kafka cluster
  - _Requirements: 6.3, 6.5_

- [x] 16.2 Deploy microservices to Kubernetes


  - Build Docker images for all services
  - Push images to ECR (Elastic Container Registry)
  - Apply Kubernetes deployment manifests
  - Configure service discovery and load balancing
  - _Requirements: 6.3_

- [x] 16.3 Configure auto-scaling policies


  - Set up Horizontal Pod Autoscaler (HPA) for each service with 70% CPU threshold
  - Configure cluster autoscaler for EKS nodes
  - Set up RDS read replicas for database scaling
  - _Requirements: 6.2_

- [x] 16.4 Deploy frontend applications

  - Build production bundles for React apps
  - Deploy static assets to S3
  - Configure CloudFront CDN for frontend delivery
  - Set up custom domain with Route 53
  - _Requirements: 6.1_

- [x] 16.5 Run performance tests
  - Execute JMeter test plan with 10,000 concurrent users
  - Verify API response times <3s for 95th percentile
  - Validate auto-scaling triggers correctly
  - Measure cache hit rate and query performance improvement
  - _Requirements: 4.1, 4.2, 6.2_

- [x] 17. Implement security hardening
- [x] 17.1 Configure TLS and encryption
  - Set up TLS 1.3 certificates for all API endpoints
  - Enable encryption at rest for RDS and S3
  - Configure database connection encryption
  - _Requirements: 1.2_

- [x] 17.2 Implement rate limiting and input validation
  - Configure rate limits in API Gateway (100 req/min per user, 1000 req/min per IP)
  - Add Bean Validation annotations for request DTOs
  - Implement SQL injection prevention with parameterized queries
  - Configure CORS with allowed origins
  - _Requirements: 4.4_

- [x] 17.3 Set up API key rotation and secrets management
  - Store API keys and secrets in AWS Secrets Manager
  - Implement automatic rotation for Mapbox API key
  - Configure IAM roles for service-to-service authentication
  - _Requirements: 1.2_
