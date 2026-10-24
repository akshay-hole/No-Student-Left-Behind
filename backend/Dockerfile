# ==========================================
# Multi-stage Dockerfile for Spring Boot 3 + Java 21
# Optimized for 512MB RAM free-tier containers (Render / Koyeb)
# ==========================================

# ----------------- Stage 1: Build stage -----------------
FROM eclipse-temurin:21-jdk-alpine AS builder

WORKDIR /build

# Copy Gradle wrapper and configuration files first to leverage Docker layer caching
COPY gradlew .
COPY gradle gradle
COPY build.gradle .
COPY settings.gradle .

# Ensure Gradle wrapper script is executable and download dependencies (defensive against Windows CRLF)
RUN sed -i 's/\r$//' ./gradlew && chmod +x ./gradlew && ./gradlew dependencies --no-daemon || true

# Copy source code and build production jar (excluding tests for faster remote build)
COPY src src
RUN ./gradlew bootJar -x test --no-daemon

# ----------------- Stage 2: Runtime stage -----------------
# Minimal JRE 21 Alpine image (~150MB total footprint)
FROM eclipse-temurin:21-jre-alpine AS runner

WORKDIR /app

# Create a secure, non-privileged system user and group to run the app
RUN addgroup -S spring && adduser -S spring -G spring

# Copy compiled jar from build stage
COPY --from=builder --chown=spring:spring /build/build/libs/*.jar app.jar

USER spring:spring

# Expose container port (Default 8080, will bind to $PORT dynamically if assigned)
EXPOSE 8080

# Environment variables & Low-Footprint JVM Options for 512MB Containers:
# -Xms64m  : Fast startup, modest initial memory
# -Xmx320m : Safe heap limit leaving ample room for Metaspace and OS threads
# -XX:+UseSerialGC : Minimal GC overhead on single-core containers
# -Djava.net.preferIPv4Stack=true : Fast IPv4 DNS resolution for cloud DBs
ENV JAVA_OPTS="-Xms64m -Xmx320m -XX:+UseSerialGC -Djava.security.egd=file:/dev/./urandom -Djava.net.preferIPv4Stack=true"

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
