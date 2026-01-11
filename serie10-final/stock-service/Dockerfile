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

EXPOSE 8082

ENV STOCK_DB_HOST=stock-db \
    STOCK_DB_PORT=5432 \
    STOCK_DB_NAME=stock_service \
    STOCK_DB_USER=postgres \
    STOCK_DB_PASSWORD=a_passwd234 \
    STOCK_SERVICE_PORT=8082

CMD ["java", "-jar", "app.jar"]
