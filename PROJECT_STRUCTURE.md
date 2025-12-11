# QuickRide Project Structure

## Directory Layout

```
quickride/
├── .github/
│   └── workflows/
│       └── ci-cd.yml                    # GitHub Actions CI/CD pipeline
│
├── .kiro/
│   └── specs/
│       └── quickride-platform/
│           ├── requirements.md          # Requirements specification
│           ├── design.md                # Design document
│           └── tasks.md                 # Implementation tasks
│
├── backend/
│   ├── pom.xml                          # Parent POM for all services
│   │
│   ├── api-gateway/                     # Spring Cloud Gateway
│   │   ├── src/main/
│   │   │   └── resources/
│   │   │       └── application.yml
│   │   ├── pom.xml
│   │   └── Dockerfile
│   │
│   ├── auth-service/                    # Authentication & JWT
│   │   ├── src/main/
│   │   │   ├── java/com/quickride/auth/
│   │   │   └── resources/
│   │   │       └── application.yml
│   │   ├── pom.xml
│   │   └── Dockerfile
│   │
│   ├── user-service/                    # User & Driver profiles
│   │   ├── src/main/
│   │   ├── pom.xml
│   │   └── Dockerfile
│   │
│   ├── ride-service/                    # Ride management
│   │   ├── src/main/
│   │   ├── pom.xml
│   │   └── Dockerfile
│   │
│   ├── matching-service/                # Driver-Rider matching
│   │   ├── src/main/
│   │   ├── pom.xml
│   │   └── Dockerfile
│   │
│   └── pricing-service/                 # FastAPI ML pricing
│       ├── main.py
│       ├── requirements.txt
│       ├── .env.example
│       └── Dockerfile
│
├── frontend/
│   ├── rider-portal/                    # Rider React app
│   │   ├── src/
│   │   ├── public/
│   │   ├── package.json
│   │   └── .env.example
│   │
│   ├── driver-portal/                   # Driver React app
│   │   ├── src/
│   │   ├── public/
│   │   └── package.json
│   │
│   └── admin-portal/                    # Admin React app
│       ├── src/
│       ├── public/
│       └── package.json
│
├── infrastructure/
│   ├── terraform/                       # AWS infrastructure as code
│   │   ├── main.tf                      # Main Terraform config
│   │   ├── variables.tf                 # Variable definitions
│   │   └── outputs.tf                   # Output values
│   │
│   ├── kubernetes/                      # K8s manifests
│   │   ├── namespace.yaml
│   │   ├── api-gateway-deployment.yaml
│   │   └── hpa.yaml                     # Horizontal Pod Autoscaler
│   │
│   └── docker/                          # Docker configurations
│
├── docs/                                # Documentation
│   └── SETUP.md                         # Setup guide
│
├── docker-compose.yml                   # Local development infrastructure
├── Makefile                             # Build automation
├── README.md                            # Project overview
├── .gitignore                           # Git ignore rules
└── PROJECT_STRUCTURE.md                 # This file
```

## Service Ports

### Backend Services
- **API Gateway**: 8080
- **Auth Service**: 8081
- **User Service**: 8082
- **Ride Service**: 8083
- **Pricing Service**: 8084
- **Matching Service**: 8085

### Frontend Applications
- **Rider Portal**: 3000
- **Driver Portal**: 3001
- **Admin Portal**: 3002

### Infrastructure Services
- **MySQL**: 3306
- **Redis**: 6379
- **Kafka**: 9092 (internal), 29092 (external)
- **Zookeeper**: 2181

## Technology Stack by Component

### Backend Services (Spring Boot)
- **Framework**: Spring Boot 3.2.0
- **Language**: Java 17
- **Build Tool**: Maven
- **Database**: MySQL 8.0
- **Cache**: Redis 7
- **Messaging**: Kafka 3.5
- **Security**: JWT (jjwt 0.12.3)

### Pricing Service (FastAPI)
- **Framework**: FastAPI 0.104.1
- **Language**: Python 3.11
- **ML Library**: LightGBM 4.1.0
- **Server**: Uvicorn

### Frontend Applications (React)
- **Framework**: React 18.2
- **Language**: TypeScript 5.3
- **State Management**: Redux Toolkit 2.0
- **Routing**: React Router 6.21
- **Maps**: Mapbox GL JS 3.0
- **Charts**: Chart.js 4.4 (Admin only)

### Infrastructure
- **Containers**: Docker
- **Orchestration**: Kubernetes (EKS)
- **Cloud**: AWS
- **IaC**: Terraform
- **CI/CD**: GitHub Actions

## Key Configuration Files

### Backend
- `pom.xml` - Maven dependencies and build configuration
- `application.yml` - Spring Boot application configuration
- `Dockerfile` - Container image definition

### Frontend
- `package.json` - NPM dependencies and scripts
- `.env` - Environment variables
- `tsconfig.json` - TypeScript configuration

### Infrastructure
- `docker-compose.yml` - Local development services
- `main.tf` - Terraform AWS infrastructure
- `*.yaml` - Kubernetes deployment manifests

## Next Steps

1. ✅ **Task 1 Complete**: Project structure and infrastructure configuration
2. **Task 2**: Implement database schema and migrations
3. **Task 3**: Set up Kafka infrastructure and event schemas
4. **Task 4**: Set up Redis caching layer
5. **Task 5**: Implement Auth Service

See `.kiro/specs/quickride-platform/tasks.md` for the complete implementation plan.
