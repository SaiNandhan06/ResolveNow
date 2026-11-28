FROM eclipse-temurin:21-jre
WORKDIR /app
COPY target/notificationService-0.0.1-SNAPSHOT.war app.war
EXPOSE 8084
ENTRYPOINT ["java", "-jar", "app.war"]
