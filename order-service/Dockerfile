FROM openjdk:25-ea-2-jdk-slim
LABEL maintainer="aptota"
WORKDIR /app
COPY target/order-service-0.0.1-SNAPSHOT.jar order-service.jar
RUN apt-get update && apt-get install -y curl && rm -rf /var/lib/apt/lists/*
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "order-service.jar"]