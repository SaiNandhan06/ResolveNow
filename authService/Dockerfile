FROM eclipse-temurin:21-jre
WORKDIR /app
COPY target/authService-0.0.1-SNAPSHOT.war app.war
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.war"]
