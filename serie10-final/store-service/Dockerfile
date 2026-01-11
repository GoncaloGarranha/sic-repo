FROM amazoncorretto:8 as builder

WORKDIR /app

RUN yum install -y maven

COPY pom.xml .
COPY src ./src

RUN rm -rf target && \
    rm -rf ~/.m2/repository/sic && \
    mvn clean package -DskipTests && \
    mv target/*.jar app.jar

FROM amazoncorretto:8

WORKDIR /app

COPY --from=builder /app/app.jar app.jar

EXPOSE 8083

ENV STORE_DB_HOST=store-db \
    STORE_DB_PORT=5432 \
    STORE_DB_NAME=postgres \
    STORE_DB_USER=postgres \
    STORE_DB_PASSWORD=store_password \
    STORE_SERVICE_PORT=8083

CMD ["java", "-jar", "app.jar"]
