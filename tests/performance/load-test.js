import http from 'k6/http';
import { check, sleep } from 'k6';
import { Rate, Trend } from 'k6/metrics';

// Custom metrics
const errorRate = new Rate('errors');
const responseTime = new Trend('response_time');

// Test configuration
export const options = {
  stages: [
    { duration: '2m', target: 100 },   // Ramp up to 100 users
    { duration: '5m', target: 100 },   // Stay at 100 users
    { duration: '2m', target: 500 },   // Ramp up to 500 users
    { duration: '5m', target: 500 },   // Stay at 500 users
    { duration: '2m', target: 1000 },  // Ramp up to 1000 users
    { duration: '10m', target: 1000 }, // Stay at 1000 users
    { duration: '5m', target: 5000 },  // Spike to 5000 users
    { duration: '10m', target: 10000 }, // Peak load: 10,000 users
    { duration: '5m', target: 0 },     // Ramp down
  ],
  thresholds: {
    http_req_duration: ['p(95)<3000'], // 95% of requests under 3s
    http_req_failed: ['rate<0.1'],     // Error rate under 10%
    errors: ['rate<0.05'],             // Custom error rate under 5%
  },
};

// Base URL configuration
const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';

// Test data
const testUsers = [
  { email: 'rider1@test.com', password: 'password123', role: 'RIDER' },
  { email: 'rider2@test.com', password: 'password123', role: 'RIDER' },
  { email: 'driver1@test.com', password: 'password123', role: 'DRIVER' },
  { email: 'driver2@test.com', password: 'password123', role: 'DRIVER' },
];

const rideLocations = [
  {
    pickup: { lat: 37.7749, lng: -122.4194, address: 'San Francisco, CA' },
    dropoff: { lat: 37.7849, lng: -122.4094, address: 'Mission District, SF' }
  },
  {
    pickup: { lat: 37.8044, lng: -122.2711, address: 'Oakland, CA' },
    dropoff: { lat: 37.7749, lng: -122.4194, address: 'San Francisco, CA' }
  },
  {
    pickup: { lat: 37.4419, lng: -122.1430, address: 'Palo Alto, CA' },
    dropoff: { lat: 37.3861, lng: -122.0839, address: 'Mountain View, CA' }
  }
];

// Helper functions
function getRandomUser() {
  return testUsers[Math.floor(Math.random() * testUsers.length)];
}

function getRandomLocation() {
  return rideLocations[Math.floor(Math.random() * rideLocations.length)];
}

function authenticateUser(user) {
  const loginPayload = {
    email: user.email,
    password: user.password
  };

  const response = http.post(`${BASE_URL}/api/v1/auth/login`, JSON.stringify(loginPayload), {
    headers: { 'Content-Type': 'application/json' },
  });

  const success = check(response, {
    'login successful': (r) => r.status === 200,
    'login response has token': (r) => r.json('accessToken') !== undefined,
  });

  if (success && response.json('accessToken')) {
    return response.json('accessToken');
  }
  
  errorRate.add(1);
  return null;
}

function createRide(token, location) {
  const ridePayload = {
    riderId: 'test-rider-' + Math.random().toString(36).substr(2, 9),
    pickupLatitude: location.pickup.lat,
    pickupLongitude: location.pickup.lng,
    pickupAddress: location.pickup.address,
    dropoffLatitude: location.dropoff.lat,
    dropoffLongitude: location.dropoff.lng,
    dropoffAddress: location.dropoff.address
  };

  const response = http.post(`${BASE_URL}/api/v1/rides`, JSON.stringify(ridePayload), {
    headers: {
      'Content-Type': 'application/json',
      'Authorization': `Bearer ${token}`
    },
  });

  const success = check(response, {
    'ride creation successful': (r) => r.status === 201,
    'ride response has id': (r) => r.json('id') !== undefined,
  });

  responseTime.add(response.timings.duration);
  
  if (!success) {
    errorRate.add(1);
    return null;
  }

  return response.json('id');
}

function estimateFare(location) {
  const farePayload = {
    pickup_latitude: location.pickup.lat,
    pickup_longitude: location.pickup.lng,
    dropoff_latitude: location.dropoff.lat,
    dropoff_longitude: location.dropoff.lng
  };

  const response = http.post(`${BASE_URL}/api/v1/pricing/estimate`, JSON.stringify(farePayload), {
    headers: { 'Content-Type': 'application/json' },
  });

  const success = check(response, {
    'fare estimation successful': (r) => r.status === 200,
    'fare estimation under 2s': (r) => r.timings.duration < 2000,
    'fare response has amount': (r) => r.json('final_fare') !== undefined,
  });

  responseTime.add(response.timings.duration);
  
  if (!success) {
    errorRate.add(1);
  }

  return success;
}

function updateDriverLocation(token) {
  const locationPayload = {
    latitude: 37.7749 + (Math.random() - 0.5) * 0.1, // Random location in SF area
    longitude: -122.4194 + (Math.random() - 0.5) * 0.1,
    heading: Math.random() * 360,
    speed: Math.random() * 60
  };

  const response = http.post(`${BASE_URL}/api/v1/drivers/location`, JSON.stringify(locationPayload), {
    headers: {
      'Content-Type': 'application/json',
      'Authorization': `Bearer ${token}`
    },
  });

  const success = check(response, {
    'location update successful': (r) => r.status === 200,
  });

  if (!success) {
    errorRate.add(1);
  }

  return success;
}

function getRideHistory(token) {
  const response = http.get(`${BASE_URL}/api/v1/rides/history?page=0&size=10`, {
    headers: {
      'Authorization': `Bearer ${token}`
    },
  });

  const success = check(response, {
    'ride history retrieval successful': (r) => r.status === 200,
    'ride history response time acceptable': (r) => r.timings.duration < 1000,
  });

  responseTime.add(response.timings.duration);
  
  if (!success) {
    errorRate.add(1);
  }

  return success;
}

// Main test scenarios
export default function () {
  const user = getRandomUser();
  const location = getRandomLocation();
  
  // Scenario weights based on expected usage patterns
  const scenario = Math.random();
  
  if (scenario < 0.4) {
    // 40% - Rider journey: Login -> Estimate fare -> Create ride
    riderJourney(user, location);
  } else if (scenario < 0.7) {
    // 30% - Driver journey: Login -> Update location
    driverJourney(user);
  } else if (scenario < 0.9) {
    // 20% - Fare estimation only (browsing users)
    fareEstimationOnly(location);
  } else {
    // 10% - History retrieval
    historyRetrieval(user);
  }
  
  sleep(Math.random() * 3 + 1); // Random sleep 1-4 seconds
}

function riderJourney(user, location) {
  // Authenticate
  const token = authenticateUser(user);
  if (!token) return;
  
  // Estimate fare
  estimateFare(location);
  sleep(2); // User thinks about the price
  
  // Create ride
  const rideId = createRide(token, location);
  if (rideId) {
    console.log(`Ride created: ${rideId}`);
  }
}

function driverJourney(user) {
  // Authenticate
  const token = authenticateUser(user);
  if (!token) return;
  
  // Update location multiple times (simulating driving)
  for (let i = 0; i < 3; i++) {
    updateDriverLocation(token);
    sleep(5); // 5 second intervals
  }
}

function fareEstimationOnly(location) {
  // Just estimate fare without authentication
  estimateFare(location);
}

function historyRetrieval(user) {
  // Authenticate
  const token = authenticateUser(user);
  if (!token) return;
  
  // Get ride history
  getRideHistory(token);
}

// Setup function to create test users
export function setup() {
  console.log('Setting up test users...');
  
  // Register test users if they don't exist
  testUsers.forEach(user => {
    const registerPayload = {
      email: user.email,
      password: user.password,
      firstName: 'Test',
      lastName: 'User',
      phoneNumber: '+1234567890',
      role: user.role
    };
    
    const response = http.post(`${BASE_URL}/api/v1/auth/register`, JSON.stringify(registerPayload), {
      headers: { 'Content-Type': 'application/json' },
    });
    
    // Ignore if user already exists (409 conflict)
    if (response.status === 201 || response.status === 409) {
      console.log(`User ${user.email} ready for testing`);
    } else {
      console.log(`Failed to setup user ${user.email}: ${response.status}`);
    }
  });
  
  return { message: 'Setup completed' };
}

// Teardown function
export function teardown(data) {
  console.log('Performance test completed');
  console.log('Check the results for performance metrics and thresholds');
}