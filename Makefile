.PHONY: help install start stop clean build test deploy

help:
	@echo "QuickRide Platform - Available Commands:"
	@echo "  make install       - Install all dependencies"
	@echo "  make start         - Start all services locally"
	@echo "  make stop          - Stop all services"
	@echo "  make clean         - Clean build artifacts"
	@echo "  make build         - Build all services"
	@echo "  make test          - Run all tests"
	@echo "  make deploy        - Deploy to Kubernetes"
	@echo "  make infra-up      - Start infrastructure (MySQL, Redis, Kafka)"
	@echo "  make infra-down    - Stop infrastructure"

install:
	@echo "Installing dependencies..."
	cd backend/api-gateway && mvn clean install -DskipTests
	cd backend/auth-service && mvn clean install -DskipTests
	cd backend/pricing-service && pip install -r requirements.txt
	cd frontend/rider-portal && npm install
	cd frontend/driver-portal && npm install
	cd frontend/admin-portal && npm install

infra-up:
	@echo "Starting infrastructure services..."
	docker-compose up -d
	@echo "Waiting for services to be ready..."
	sleep 10
	docker-compose ps

infra-down:
	@echo "Stopping infrastructure services..."
	docker-compose down

start: infra-up
	@echo "Starting backend services..."
	cd backend/api-gateway && mvn spring-boot:run &
	cd backend/auth-service && mvn spring-boot:run &
	cd backend/pricing-service && uvicorn main:app --reload --port 8084 &
	@echo "Backend services started. Starting frontend..."
	cd frontend/rider-portal && npm start &
	@echo "Services are starting. Check logs for status."

stop:
	@echo "Stopping all services..."
	pkill -f "spring-boot:run" || true
	pkill -f "uvicorn" || true
	pkill -f "react-scripts" || true
	docker-compose down

clean:
	@echo "Cleaning build artifacts..."
	cd backend/api-gateway && mvn clean
	cd backend/auth-service && mvn clean
	find backend -name "target" -type d -exec rm -rf {} + 2>/dev/null || true
	find frontend -name "node_modules" -type d -exec rm -rf {} + 2>/dev/null || true
	find frontend -name "build" -type d -exec rm -rf {} + 2>/dev/null || true
	find backend/pricing-service -name "__pycache__" -type d -exec rm -rf {} + 2>/dev/null || true

build:
	@echo "Building all services..."
	cd backend/api-gateway && mvn clean package -DskipTests
	cd backend/auth-service && mvn clean package -DskipTests
	cd frontend/rider-portal && npm run build
	cd frontend/driver-portal && npm run build
	cd frontend/admin-portal && npm run build

test:
	@echo "Running all tests..."
	cd backend/api-gateway && mvn test
	cd backend/auth-service && mvn test
	cd backend/user-service && mvn test
	cd backend/ride-service && mvn test
	cd backend/matching-service && mvn test
	cd backend/mapbox-common && mvn test
	cd backend/pricing-service && pytest tests/
	cd frontend/rider-portal && npm test -- --watchAll=false
	cd frontend/driver-portal && npm test -- --watchAll=false
	cd frontend/admin-portal && npm test -- --watchAll=false

test-unit:
	@echo "Running unit tests..."
	cd backend/auth-service && mvn test -Dtest="*Test"
	cd backend/matching-service && mvn test -Dtest="*ServiceTest"
	cd backend/pricing-service && pytest tests/test_pricing_service.py

test-integration:
	@echo "Running integration tests..."
	cd backend/user-service && mvn test -Dtest="*IntegrationTest"
	cd backend/ride-service && mvn test -Dtest="*IntegrationTest"
	cd backend/mapbox-common && mvn test -Dtest="*IntegrationTest"

test-performance:
	@echo "Running performance tests..."
	cd tests/performance && ./run-performance-tests.sh

train-model:
	@echo "Setting up and training ML model..."
	cd backend/pricing-service && python setup_model.py

train-model-advanced:
	@echo "Training ML model with custom parameters..."
	cd backend/pricing-service && python scripts/train_model.py --samples 100000

docker-build:
	@echo "Building Docker images..."
	cd backend/api-gateway && docker build -t quickride/api-gateway:latest .
	cd backend/auth-service && docker build -t quickride/auth-service:latest .
	cd backend/pricing-service && docker build -t quickride/pricing-service:latest .

deploy:
	@echo "Deploying to Kubernetes..."
	kubectl apply -f infrastructure/kubernetes/namespace.yaml
	kubectl apply -f infrastructure/security/
	kubectl apply -f infrastructure/kubernetes/
	kubectl rollout status deployment/api-gateway -n quickride

deploy-security:
	@echo "Deploying security configurations..."
	kubectl apply -f infrastructure/security/tls-config.yaml
	kubectl apply -f infrastructure/security/rate-limiting.yaml
	kubectl apply -f infrastructure/security/secrets-management.yaml

setup-monitoring:
	@echo "Setting up monitoring dashboards..."
	cd infrastructure/monitoring && ./create-dashboard.sh

logs:
	@echo "Tailing logs from Kubernetes..."
	kubectl logs -f deployment/api-gateway -n quickride

status:
	@echo "Checking service status..."
	docker-compose ps
	kubectl get pods -n quickride 2>/dev/null || echo "Kubernetes not configured"
