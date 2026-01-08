FROM openjdk:8-jdk-alpine
WORKDIR /app
COPY target/m3saga-payment-*.jar app.jar
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]

