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
# -Xms128m               : Start heap footprint small to prevent startup memory spikes
# -Xmx384m               : Restrict max heap to 384MB, reserving 128MB for OS, metaspace, & thread stacks
# -XX:+UseSerialGC       : Ultra-low overhead garbage collector ideal for single-core / low-memory containers
# -Xss256k               : Reduce per-thread stack overhead from default 1MB
# -XX:MaxMetaspaceSize=128m : Guard against Metaspace runaway memory leaks
# -XX:+ExitOnOutOfMemoryError : Fast failure and restart rather than silent deadlocks
# -Djava.security.egd=file:/dev/./urandom : Non-blocking entropy source for fast cryptographic startup
ENV JAVA_OPTS="-Xms128m -Xmx384m -XX:+UseSerialGC -Xss256k -XX:MaxMetaspaceSize=128m -XX:+ExitOnOutOfMemoryError -Djava.security.egd=file:/dev/./urandom -Djava.net.preferIPv4Stack=true"

# Healthcheck to verify Spring Boot is responding
HEALTHCHECK --interval=30s --timeout=5s --start-period=45s --retries=3 \
  CMD wget --no-verbose --tries=1 --spider http://localhost:${PORT:-8080}/api/v1/health || exit 1

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
