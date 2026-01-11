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

EXPOSE 8084

ENV HQ_DB_HOST=hq-db \
    HQ_DB_PORT=5432 \
    HQ_DB_NAME=postgres \
    HQ_DB_USER=postgres \
    HQ_DB_PASSWORD=hq_password \
    HQ_SERVICE_PORT=8084 \
    APP_API_KEY=NxzrehYu67vkfqs9utIws2ifgzVZzjJ9XZ7LFSCTgpQ1oB9ESi9G8MCZ9 \
    APP_API_KEY_HEADER=X-API-KEY

CMD ["java", "-jar", "app.jar"]
