FROM maven:3.9.9-eclipse-temurin-17 AS build

WORKDIR /workspace

COPY pom.xml .
COPY src ./src

RUN mvn -B -DskipTests package

FROM eclipse-temurin:17-jre

WORKDIR /app

RUN useradd --system --uid 10001 spring
COPY --from=build /workspace/target/ms3-course-group-0.0.1-SNAPSHOT.jar /app/app.jar

USER 10001

ENV SERVER_PORT=8083
EXPOSE 8083

# Configure these at container runtime; no credentials are baked into the image:
# SPRING_DATASOURCE_URL, SPRING_DATASOURCE_USERNAME, SPRING_DATASOURCE_PASSWORD
# EUREKA_CLIENT_SERVICEURL_DEFAULTZONE
# RABBITMQ_HOST, RABBITMQ_PORT, RABBITMQ_USER, RABBITMQ_PASSWORD
# SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_ISSUER_URI

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
