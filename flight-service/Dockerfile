# ---------- BUILD ----------
FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /app

# Cache Maven dependencies
COPY pom.xml .
RUN mvn -B -ntp dependency:go-offline

# Build application
COPY src ./src
RUN mvn -B -ntp clean package -DskipTests


# ---------- RUNTIME ----------
FROM eclipse-temurin:17-jre-alpine

# Run as non-root user (required for prod & K8s)
RUN addgroup -S spring && adduser -S spring -G spring
USER spring:spring

WORKDIR /app

# Copy only the built JAR
COPY --from=build /app/target/flight-service-*.jar app.jar

ENV SPRING_PROFILES_ACTIVE=docker
ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0"

EXPOSE 8081

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
