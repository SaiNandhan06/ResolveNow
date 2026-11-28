FROM eclipse-temurin:21-jre
WORKDIR /app
COPY target/assignmentService-0.0.1-SNAPSHOT.war app.war
EXPOSE 8083
ENTRYPOINT ["java", "-jar", "app.war"]
