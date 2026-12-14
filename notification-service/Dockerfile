# =====================================================================
#  Dockerfile for the Notification Service
#  A Dockerfile is a recipe for building a "container image": a sealed
#  box holding the app plus everything it needs to run (Java included).
#  It has two stages, like cooking then serving:
# =====================================================================

# ---- Stage 1 ("build"): a big image that has Maven + the full JDK ----
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app

# Copy pom.xml first and download libraries. Docker caches this step,
# so later builds are fast unless pom.xml changes.
COPY pom.xml .
RUN mvn -q -B dependency:go-offline

# Now copy the source code (Java + the Flyway SQL files) and build the .jar.
# Tests run with "mvnw test" / in the CI pipeline, not here.
COPY src ./src
RUN mvn -q -B package -DskipTests

# ---- Stage 2 ("run"): a small image with only the Java runtime ----
FROM eclipse-temurin:21-jre-alpine-3.24

RUN apk upgrade --no-cache
WORKDIR /app

# Security: don't run as the all-powerful "root" user inside the container
RUN addgroup -S app && adduser -S app -G app
USER app

# Take only the finished .jar from stage 1. Maven and the source code stay behind.
COPY --from=build /app/target/*.jar app.jar

# The port this service listens on
EXPOSE 8085

# Database settings come from environment variables at run time
# (DB_HOST, DB_PORT, DB_NAME, DB_USERNAME, DB_PASSWORD, DB_SSL_MODE) - never baked into the image.
#
# Let Java use up to 75% of the container's memory limit (works with Docker and AWS Fargate limits)
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError"

# Docker checks this every 15 s. "healthy" only when the app AND its database connection are OK.
# (wget is built into the Alpine image; start-period gives Java + Flyway time to start.)
HEALTHCHECK --interval=15s --timeout=5s --start-period=60s --retries=5 \
  CMD wget -qO- http://localhost:8085/actuator/health/readiness || exit 1

# The command that starts the service when the container starts
ENTRYPOINT ["java", "-jar", "app.jar"]
