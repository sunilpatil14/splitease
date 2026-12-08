# --- Stage 1: build the jar ---
# Using a Maven+JDK image just for building keeps the final image small - none of this
# build tooling ends up in what actually runs in production.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
# Download dependencies first, in their own layer - Docker caches this step, so
# re-running the build after only changing source code skips re-downloading everything.
RUN mvn -B dependency:go-offline
COPY src ./src
RUN mvn -B package -DskipTests

# --- Stage 2: run the jar on a minimal JRE (no Maven, no JDK, no source code) ---
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
