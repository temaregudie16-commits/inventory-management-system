# Backend Dockerfile
FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /app

# Copy parent POM and shared module first
COPY pom.xml .
COPY inventory-shared/pom.xml inventory-shared/
COPY inventory-backend/pom.xml inventory-backend/

# Build shared module
RUN mvn -pl inventory-shared -am install -DskipTests

# Copy backend source
COPY inventory-backend/src inventory-backend/src

# Build backend
RUN mvn -pl inventory-backend package -DskipTests

# Runtime stage
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

# Create non-root user
RUN addgroup -g 1000 -S appgroup && \
    adduser -u 1000 -S appuser -G appgroup

# Copy built JAR
COPY --from=build /app/inventory-backend/target/inventory-backend-*.jar app.jar

# Create directories
RUN mkdir -p /app/uploads /app/exports && \
    chown -R appuser:appgroup /app

USER appuser

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]