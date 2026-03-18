FROM openjdk:25-ea-2-jdk-slim
LABEL maintainer="aptota"
WORKDIR /app
COPY target/eureka-server-0.0.1-SNAPSHOT.jar eureka-server.jar
RUN apt-get update && apt-get install -y curl && rm -rf /var/lib/apt/lists/*
EXPOSE 8761
ENTRYPOINT ["java", "-jar", "eureka-server.jar"]