# ─────────────────────────────────────────────
# Stage 1: Build
# ─────────────────────────────────────────────
FROM maven:3.9-eclipse-temurin-21 AS builder

WORKDIR /build

# Cache dependency downloads by copying pom.xml first
COPY pom.xml .
RUN mvn dependency:go-offline -q

# Copy source and build (skip tests in Docker build; CI runs them separately)
COPY src ./src
RUN mvn clean package -DskipTests -q

# ─────────────────────────────────────────────
# Stage 2: Runtime
# ─────────────────────────────────────────────
FROM eclipse-temurin:21-jre-alpine

# Non-root user for security
RUN addgroup -S appgroup && adduser -S appuser -G appgroup
USER appuser

WORKDIR /app

COPY --from=builder /build/target/metatrack-*.jar app.jar

# Expose the default application port
EXPOSE 8080

# Use exec form so the JVM receives OS signals cleanly (graceful shutdown)
ENTRYPOINT ["java", "-jar", "app.jar"]
