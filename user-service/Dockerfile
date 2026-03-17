#Start with a base image containing Java runtime
FROM openjdk:25-ea-2-jdk-slim

#Information about the maintainer of the image
MAINTAINER aptota

#Add the application's jar to the container
COPY target/user-service-0.0.1-SNAPSHOT.jar user-service-0.0.1-SNAPSHOT.jar

#Excecute the application
ENTRYPOINT ["java", "-jar", "user-service-0.0.1-SNAPSHOT.jar"]