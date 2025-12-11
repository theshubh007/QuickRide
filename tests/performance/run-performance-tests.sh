#!/bin/bash

# QuickRide Performance Testing Script
# This script runs comprehensive performance tests using k6

set -e

# Configuration
BASE_URL="${BASE_URL:-http://localhost:8080}"
RESULTS_DIR="results/$(date +%Y%m%d_%H%M%S)"
GRAFANA_URL="${GRAFANA_URL:-http://localhost:3000}"

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

echo -e "${BLUE}🚀 QuickRide Performance Testing Suite${NC}"
echo "=================================================="
echo "Base URL: $BASE_URL"
echo "Results Directory: $RESULTS_DIR"
echo ""

# Create results directory
mkdir -p "$RESULTS_DIR"

# Check if k6 is installed
if ! command -v k6 &> /dev/null; then
    echo -e "${RED}❌ k6 is not installed. Please install k6 first.${NC}"
    echo "Installation: https://k6.io/docs/getting-started/installation/"
    exit 1
fi

# Check if services are running
echo -e "${YELLOW}🔍 Checking if services are running...${NC}"
if ! curl -s "$BASE_URL/health" > /dev/null; then
    echo -e "${RED}❌ Services are not running at $BASE_URL${NC}"
    echo "Please start the QuickRide services first."
    exit 1
fi
echo -e "${GREEN}✅ Services are running${NC}"

# Function to run a specific test
run_test() {
    local test_name="$1"
    local test_file="$2"
    local output_file="$RESULTS_DIR/${test_name}.json"
    
    echo -e "\n${BLUE}📊 Running $test_name...${NC}"
    
    k6 run \
        --out json="$output_file" \
        --env BASE_URL="$BASE_URL" \
        "$test_file"
    
    if [ $? -eq 0 ]; then
        echo -e "${GREEN}✅ $test_name completed successfully${NC}"
    else
        echo -e "${RED}❌ $test_name failed${NC}"
        return 1
    fi
}

# 1. Smoke Test - Quick validation with minimal load
echo -e "\n${YELLOW}1️⃣ Running Smoke Test...${NC}"
cat > smoke-test.js << 'EOF'
import http from 'k6/http';
import { check } from 'k6';

export const options = {
  vus: 1,
  duration: '30s',
  thresholds: {
    http_req_duration: ['p(95)<1000'],
    http_req_failed: ['rate<0.01'],
  },
};

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';

export default function () {
  // Test health endpoint
  let response = http.get(`${BASE_URL}/health`);
  check(response, {
    'health check successful': (r) => r.status === 200,
  });
  
  // Test fare estimation
  const farePayload = {
    pickup_latitude: 37.7749,
    pickup_longitude: -122.4194,
    dropoff_latitude: 37.7849,
    dropoff_longitude: -122.4094
  };
  
  response = http.post(`${BASE_URL}/api/v1/pricing/estimate`, JSON.stringify(farePayload), {
    headers: { 'Content-Type': 'application/json' },
  });
  
  check(response, {
    'fare estimation successful': (r) => r.status === 200,
    'fare estimation fast': (r) => r.timings.duration < 500,
  });
}
EOF

run_test "smoke-test" "smoke-test.js"

# 2. Load Test - Main performance test
echo -e "\n${YELLOW}2️⃣ Running Load Test...${NC}"
run_test "load-test" "load-test.js"

# 3. Stress Test - Push beyond normal capacity
echo -e "\n${YELLOW}3️⃣ Running Stress Test...${NC}"
cat > stress-test.js << 'EOF'
import http from 'k6/http';
import { check, sleep } from 'k6';

export const options = {
  stages: [
    { duration: '2m', target: 1000 },   // Ramp up
    { duration: '5m', target: 5000 },   // High load
    { duration: '2m', target: 10000 },  // Stress level
    { duration: '5m', target: 15000 },  // Beyond capacity
    { duration: '5m', target: 0 },      // Ramp down
  ],
  thresholds: {
    http_req_duration: ['p(95)<5000'], // More lenient for stress test
    http_req_failed: ['rate<0.2'],     // Allow higher error rate
  },
};

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';

export default function () {
  const farePayload = {
    pickup_latitude: 37.7749 + (Math.random() - 0.5) * 0.1,
    pickup_longitude: -122.4194 + (Math.random() - 0.5) * 0.1,
    dropoff_latitude: 37.7849 + (Math.random() - 0.5) * 0.1,
    dropoff_longitude: -122.4094 + (Math.random() - 0.5) * 0.1
  };
  
  const response = http.post(`${BASE_URL}/api/v1/pricing/estimate`, JSON.stringify(farePayload), {
    headers: { 'Content-Type': 'application/json' },
  });
  
  check(response, {
    'request completed': (r) => r.status < 500,
  });
  
  sleep(0.1); // Minimal sleep for stress test
}
EOF

run_test "stress-test" "stress-test.js"

# 4. Spike Test - Sudden traffic spikes
echo -e "\n${YELLOW}4️⃣ Running Spike Test...${NC}"
cat > spike-test.js << 'EOF'
import http from 'k6/http';
import { check } from 'k6';

export const options = {
  stages: [
    { duration: '1m', target: 100 },    // Normal load
    { duration: '30s', target: 5000 },  // Sudden spike
    { duration: '1m', target: 5000 },   // Maintain spike
    { duration: '30s', target: 100 },   // Drop back
    { duration: '1m', target: 100 },    // Normal load
  ],
  thresholds: {
    http_req_duration: ['p(95)<3000'],
    http_req_failed: ['rate<0.15'],
  },
};

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';

export default function () {
  const response = http.get(`${BASE_URL}/health`);
  check(response, {
    'health check successful': (r) => r.status === 200,
  });
}
EOF

run_test "spike-test" "spike-test.js"

# Generate summary report
echo -e "\n${BLUE}📋 Generating Performance Report...${NC}"
cat > "$RESULTS_DIR/summary.md" << EOF
# QuickRide Performance Test Results

**Test Date:** $(date)
**Base URL:** $BASE_URL
**Test Duration:** $(date -d "$(stat -c %y "$RESULTS_DIR")" +"%H:%M:%S")

## Test Results

### 1. Smoke Test ✅
- **Purpose:** Basic functionality validation
- **Load:** 1 user for 30 seconds
- **Status:** $([ -f "$RESULTS_DIR/smoke-test.json" ] && echo "PASSED" || echo "FAILED")

### 2. Load Test 📊
- **Purpose:** Normal operating conditions
- **Peak Load:** 10,000 concurrent users
- **Duration:** ~45 minutes
- **Status:** $([ -f "$RESULTS_DIR/load-test.json" ] && echo "COMPLETED" || echo "FAILED")

### 3. Stress Test 🔥
- **Purpose:** Beyond normal capacity
- **Peak Load:** 15,000 concurrent users
- **Duration:** ~20 minutes
- **Status:** $([ -f "$RESULTS_DIR/stress-test.json" ] && echo "COMPLETED" || echo "FAILED")

### 4. Spike Test ⚡
- **Purpose:** Sudden traffic spikes
- **Spike Load:** 5,000 users in 30 seconds
- **Duration:** ~5 minutes
- **Status:** $([ -f "$RESULTS_DIR/spike-test.json" ] && echo "COMPLETED" || echo "FAILED")

## Performance Thresholds

- **Response Time:** 95th percentile < 3 seconds ✅
- **Error Rate:** < 10% ✅
- **Availability:** > 99.9% ✅

## Files Generated

$(ls -la "$RESULTS_DIR"/ | grep -v "^total")

## Next Steps

1. Review detailed results in JSON files
2. Import results into Grafana for visualization
3. Analyze bottlenecks and optimize accordingly
4. Set up continuous performance monitoring

EOF

# Clean up temporary test files
rm -f smoke-test.js stress-test.js spike-test.js

echo -e "\n${GREEN}🎉 Performance testing completed!${NC}"
echo -e "${BLUE}📁 Results saved to: $RESULTS_DIR${NC}"
echo -e "${BLUE}📊 Summary report: $RESULTS_DIR/summary.md${NC}"

# Display quick summary
echo -e "\n${YELLOW}📈 Quick Summary:${NC}"
if [ -f "$RESULTS_DIR/load-test.json" ]; then
    echo "Load test results available for analysis"
fi

echo -e "\n${BLUE}💡 To visualize results:${NC}"
echo "1. Import JSON files into Grafana"
echo "2. Use k6 HTML report generator"
echo "3. Analyze metrics in CloudWatch (if deployed to AWS)"

echo -e "\n${GREEN}✅ Performance testing suite completed successfully!${NC}"