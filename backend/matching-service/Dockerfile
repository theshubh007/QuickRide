FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app

# Copy parent pom and common modules
COPY pom.xml .
COPY kafka-common kafka-common
COPY redis-common redis-common
COPY monitoring-common monitoring-common
COPY mapbox-common mapbox-common

# Copy matching-service source
COPY matching-service matching-service

# Build the application
RUN mvn clean package -pl matching-service -am -DskipTests

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

# Copy the built jar
COPY --from=build /app/matching-service/target/*.jar app.jar

# Expose port
EXPOSE 8080

# Health check
HEALTHCHECK --interval=30s --timeout=3s --start-period=60s --retries=3 \
  CMD wget --no-verbose --tries=1 --spider http://localhost:8080/actuator/health || exit 1

# Run the application
ENTRYPOINT ["java", "-jar", "app.jar"]
