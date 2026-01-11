FROM amazoncorretto:8 as builder

WORKDIR /app

RUN yum install -y maven

COPY pom.xml .
COPY src ./src

RUN mvn clean package -DskipTests && \
    mv target/*.jar app.jar

FROM amazoncorretto:8

WORKDIR /app

COPY --from=builder /app/app.jar app.jar

EXPOSE 8085

ENV SHARED_DB_HOST=shared-db \
    SHARED_DB_PORT=5432 \
    SHARED_DB_NAME=shared_service \
    SHARED_DB_USER=postgres \
    SHARED_DB_PASSWORD=a_passwd234 \
    SALES_SERVICE_PORT=8085 \
    STOCK_SERVICE_URL=http://stock-service:8082 \
    PAYMENT_SERVICE_URL=http://payment-service:8081

CMD ["java", "-jar", "app.jar"]

