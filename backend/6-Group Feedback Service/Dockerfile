# Étape de build : compile le jar avec Maven
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q package -DskipTests

# Étape d'exécution : image légère, utilisateur non-root
FROM eclipse-temurin:17-jre
WORKDIR /app
RUN useradd -r spring
COPY --from=build /app/target/*.jar app.jar
USER spring
EXPOSE 8086
ENTRYPOINT ["java", "-jar", "app.jar"]