FROM openjdk:8-jdk-alpine
WORKDIR /app
COPY target/m3saga-sales-*.jar app.jar
EXPOSE 8082
ENTRYPOINT ["java", "-jar", "app.jar"]

