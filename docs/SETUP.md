# QuickRide Setup Guide

## Prerequisites

### Required Software
- **Java 17+** - For Spring Boot services
- **Python 3.9+** - For FastAPI pricing service
- **Node.js 18+** - For React frontends
- **Docker & Docker Compose** - For local development
- **Maven 3.8+** - For building Java services
- **kubectl** - For Kubernetes deployment
- **Terraform** - For AWS infrastructure

### Required Accounts
- AWS Account with appropriate permissions
- Mapbox API key for geolocation services

## Local Development Setup

### 1. Clone the Repository
```bash
git clone <repository-url>
cd quickride
```

### 2. Start Infrastructure Services
```bash
# Start MySQL, Redis, Kafka, and Zookeeper
docker-compose up -d

# Verify services are running
docker-compose ps
```

### 3. Configure Environment Variables

#### Backend Services
Create `.env` files in each service directory:

**backend/auth-service/.env**
```
SPRING_DATASOURCE_URL=jdbc:mysql://localhost:3306/quickride
SPRING_DATASOURCE_USERNAME=quickride_user
SPRING_DATASOURCE_PASSWORD=quickride_pass
SPRING_REDIS_HOST=localhost
SPRING_REDIS_PORT=6379
JWT_SECRET=your-secret-key-min-256-bits
```

**backend/pricing-service/.env**
```
REDIS_HOST=localhost
REDIS_PORT=6379
MAPBOX_API_KEY=your_mapbox_api_key
MODEL_PATH=./models/pricing_model.pkl
```

#### Frontend Apps
Create `.env` files in each frontend directory:

**frontend/rider-portal/.env**
```
REACT_APP_API_URL=http://localhost:8080/api/v1
REACT_APP_MAPBOX_TOKEN=your_mapbox_token
REACT_APP_WS_URL=ws://localhost:8080/ws
```

### 4. Build and Run Backend Services

#### API Gateway
```bash
cd backend/api-gateway
./mvnw clean install
./mvnw spring-boot:run
```

#### Auth Service
```bash
cd backend/auth-service
./mvnw clean install
./mvnw spring-boot:run
```

#### Pricing Service
```bash
cd backend/pricing-service
pip install -r requirements.txt
uvicorn main:app --reload --port 8084
```

### 5. Run Frontend Applications

#### Rider Portal
```bash
cd frontend/rider-portal
npm install
npm start
# Runs on http://localhost:3000
```

#### Driver Portal
```bash
cd frontend/driver-portal
npm install
npm start
# Runs on http://localhost:3001
```

#### Admin Portal
```bash
cd frontend/admin-portal
npm install
npm start
# Runs on http://localhost:3002
```

## Database Setup

### Initialize Database Schema
The database schema will be automatically created when you first run the services with `spring.jpa.hibernate.ddl-auto=update`.

For production, use Flyway migrations:
```bash
cd backend/auth-service
./mvnw flyway:migrate
```

### Seed Test Data
```bash
# Run the data seeding script
cd scripts
./seed-test-data.sh
```

## AWS Deployment

### 1. Configure AWS Credentials
```bash
aws configure
# Enter your AWS Access Key ID, Secret Access Key, and region
```

### 2. Deploy Infrastructure with Terraform
```bash
cd infrastructure/terraform

# Initialize Terraform
terraform init

# Review the plan
terraform plan

# Apply the configuration
terraform apply
```

### 3. Build and Push Docker Images
```bash
# Login to ECR
aws ecr get-login-password --region us-east-1 | docker login --username AWS --password-stdin <ecr-registry>

# Build and push images
cd backend/api-gateway
docker build -t <ecr-registry>/api-gateway:latest .
docker push <ecr-registry>/api-gateway:latest

# Repeat for other services
```

### 4. Deploy to Kubernetes
```bash
# Update kubeconfig
aws eks update-kubeconfig --name quickride-eks --region us-east-1

# Create namespace
kubectl apply -f infrastructure/kubernetes/namespace.yaml

# Deploy services
kubectl apply -f infrastructure/kubernetes/

# Verify deployments
kubectl get pods -n quickride
kubectl get services -n quickride
```

## Testing

### Run Backend Tests
```bash
cd backend/auth-service
./mvnw test
```

### Run Frontend Tests
```bash
cd frontend/rider-portal
npm test
```

### Run Integration Tests
```bash
cd backend
./mvnw verify -P integration-tests
```

## Monitoring

### Access Kubernetes Dashboard
```bash
kubectl proxy
# Access at http://localhost:8001/api/v1/namespaces/kubernetes-dashboard/services/https:kubernetes-dashboard:/proxy/
```

### View Logs
```bash
# View logs for a specific pod
kubectl logs -f <pod-name> -n quickride

# View logs for all pods of a deployment
kubectl logs -f deployment/api-gateway -n quickride
```

### Access Metrics
- Prometheus: `http://<load-balancer>/prometheus`
- Grafana: `http://<load-balancer>/grafana`

## Troubleshooting

### Services Not Starting
1. Check if infrastructure services are running: `docker-compose ps`
2. Verify database connection: `mysql -h localhost -u quickride_user -p`
3. Check Redis: `redis-cli ping`
4. Verify Kafka: `docker-compose logs kafka`

### Database Connection Issues
```bash
# Reset database
docker-compose down -v
docker-compose up -d mysql
# Wait for MySQL to be ready
docker-compose logs mysql
```

### Port Conflicts
If ports are already in use, modify the ports in `docker-compose.yml` and update service configurations accordingly.

## Additional Resources

- [Architecture Documentation](./ARCHITECTURE.md)
- [API Documentation](./API.md)
- [Deployment Guide](./DEPLOYMENT.md)
- [Contributing Guidelines](../CONTRIBUTING.md)
