# Build stage: dependencies are cached while pom.xml does not change
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q package -DskipTests

# Run stage: small image, non-root user, H2 files in /app/data
FROM eclipse-temurin:17-jre
WORKDIR /app
RUN useradd -r spring && mkdir data && chown spring data
COPY --from=build /app/target/*.jar app.jar
USER spring
EXPOSE 8087
ENTRYPOINT ["java", "-jar", "app.jar"]
