# L'application est compilee avant (mvnw.cmd package -DskipTests) : l'image ne fait que copier le jar.
# Avantage : aucun telechargement Maven dans Docker, build quasi instantane.
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY target/gamification-service-0.0.1-SNAPSHOT.jar app.jar
EXPOSE 8085
ENTRYPOINT ["java", "-jar", "app.jar"]
