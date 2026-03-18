
create network → docker network create microservices-network

eureka-server
-------------
Go to eureka-server folder and run the below command
docker build -t eureka-server:latest . 
docker run -d -p 8761:8761 --name eureka-server -network microservices-network eureka-server:latest


user-service → Go to user-service folder and run the below command
-------------
mvn clean package
docker build -t user-service:latest .
docker run -d --name user-service -p 8081:8080 --network microservices-network -e DATASOURCE_URL=jdbc:postgresql://host.docker.internal:5432/user_service -e EUREKA_CLIENT_SERVICEURL_DEFAULTZONE=http://admin:admin123@eureka-server:8761/eureka user-service:latest


product-service → Go to product-service folder and run the below command
-------------
mvn clean package
docker build -t product-service:latest .
docker run -d --name product-service -p 8082:8080 --network microservices-network -e DATASOURCE_URL=jdbc:postgresql://host.docker.internal:5432/product_service -e EUREKA_CLIENT_SERVICEURL_DEFAULTZONE=http://admin:admin123@eureka-server:8761/eureka product-service:latest


order-service → Go to order-service folder and run the below command
-------------
mvn clean package
docker build -t order-service:latest .
docker run -d --name order-service -p 8083:8080 --network microservices-network -e DATASOURCE_URL=jdbc:postgresql://host.docker.internal:5432/order_service -e EUREKA_CLIENT_SERVICEURL_DEFAULTZONE=http://admin:admin123@eureka-server:8761/eureka order-service:latest

gateway-service → Go to gateway-service folder and run the below command
------------- 
mvn clean package
docker build -t gateway-service:latest .
docker run -d --name gateway-service -p 8080:8080 --network microservices-network -e EUREKA_CLIENT_SERVICEURL_DEFAULTZONE=http://admin:admin123@eureka-server:8761/eureka gateway-service:latest