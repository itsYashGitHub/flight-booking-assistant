# syntax=docker/dockerfile:1
# Stage 1: Build the React/Vite frontend into src/main/resources/static
FROM node:22-alpine AS frontend
WORKDIR /app

COPY package.json ./
RUN npm install --no-audit --no-fund

COPY tsconfig.json vite.config.ts ./
COPY frontend ./frontend
RUN npm run build

# Stage 2: Build the Spring Boot fat JAR (includes the compiled React assets)
FROM maven:3.9-eclipse-temurin-21 AS backend
WORKDIR /app

COPY pom.xml ./
COPY src ./src
COPY --from=frontend /app/src/main/resources/static ./src/main/resources/static

RUN --mount=type=cache,target=/root/.m2 mvn -B -ntp package -DskipTests

# Stage 3: Multi-arch JRE runtime tuned for Render Free (512 MB RAM)
FROM eclipse-temurin:21-jre AS runtime
WORKDIR /app

RUN groupadd -r app && useradd -r -g app -d /app app \
    && chown -R app:app /app

COPY --from=backend --chown=app:app /app/target/flight-booking-assistant-*.jar app.jar

USER app
EXPOSE 8081

ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-Xmx220m", "-XX:+UseSerialGC", "-XX:TieredStopAtLevel=1", "-XX:ReservedCodeCacheSize=64m", "-Xss256k", "-jar", "app.jar"]
