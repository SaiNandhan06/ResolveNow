FROM eclipse-temurin:21-jre
WORKDIR /app
COPY target/apiGateway-0.0.1-SNAPSHOT.war app.war
EXPOSE 9080
ENTRYPOINT ["java", "-jar", "app.war"]
