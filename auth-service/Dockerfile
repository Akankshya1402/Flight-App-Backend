# ---------- BUILD STAGE ----------
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app

# Cache dependencies (fast rebuilds)
COPY pom.xml .
RUN mvn -B -ntp dependency:go-offline

# Build application
COPY src ./src
RUN mvn -B -ntp clean package -DskipTests


# ---------- RUNTIME STAGE ----------
FROM eclipse-temurin:21-jre-alpine

# Run as non-root (mandatory in real deployments)
RUN addgroup -S spring && adduser -S spring -G spring
USER spring:spring

WORKDIR /app

COPY --from=build /app/target/auth-service-*.jar app.jar

ENV SPRING_PROFILES_ACTIVE=docker
ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0"

EXPOSE 8084

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
