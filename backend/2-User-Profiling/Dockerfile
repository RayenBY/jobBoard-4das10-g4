# Build stage
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q package -DskipTests

# Run stage
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
# In Docker, Keycloak is reached by its service name
ENV KEYCLOAK_JWKS=http://keycloak:8180/realms/jobboard/protocol/openid-connect/certs
EXPOSE 8082
ENTRYPOINT ["java", "-jar", "app.jar"]
