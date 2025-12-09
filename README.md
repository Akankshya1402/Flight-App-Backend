Flight Booking Microservices System (Spring Boot + Docker + JWT + Eureka + RabbitMQ)

A distributed airline booking system implementing a secure microservices architecture using Spring Boot. The system supports real-time service discovery, authentication, asynchronous messaging, and automated API testing.

-----------------------------------------------------

## 1. Project Overview

The project demonstrates a microservices-based design using Spring Boot, featuring:
- Secure API routing via Gateway (JWT Authentication)
- Centralized service discovery via Eureka
- Asynchronous messaging between services using RabbitMQ
- Separate services communicating over REST and Queues
- Deployment handled completely using Docker Compose
- Automated testing using Postman-Newman
- MySQL used for persistent storage

-----------------------------------------------------

## 2. Architecture Diagram

<img width="960" height="473" alt="architecture_diagram_vertical_db" src="https://github.com/user-attachments/assets/c7438c7d-e96a-4f03-8fc9-93d1ab9af09c" />



-----------------------------------------------------

## 3. RabbitMQ Event Flow

Booking events are transferred asynchronously between services to avoid coupling.

Flow Representation:
Booking Service → RabbitMQ Queue → Notification Service

vbnet
Copy code
Explanation:
- Booking Service publishes event when booking is confirmed.
- Notification Service consumes event and triggers required notifications (email/log entry).

-----------------------------------------------------

## 4. Microservices and Responsibilities

| Service | Description |
|--------|-------------|
| eureka-server | Maintains service registry and enables service discovery |
| api-gateway | Handles routing, authentication, request forwarding |
| auth-service | Generates and validates JWT tokens |
| flight-service | Manages flight search, details, and availability |
| booking-service | Handles booking logic and publishes events |
| notification-service | Consumes RabbitMQ messages and processes notifications |
| RabbitMQ | Messaging system for asynchronous event transmission |
| MySQL | Database for persistent data storage |

-----------------------------------------------------

## 5. Project Structure

flight-microservices/
├── api-gateway
├── auth-service
├── booking-service
├── flight-service
├── notification-service
├── eureka-server
└── docker-compose.yml

yaml
Copy code

-----------------------------------------------------

## 6. Port Mapping

| Service | Port |
|--------|------|
| API Gateway | 8080 |
| Flight Service | 8081 |
| Booking Service | 8082 |
| Notification Service | 8083 |
| Auth Service | 8084 |
| Eureka Dashboard | 8761 |
| RabbitMQ Management UI | 15672 |
| MySQL | 3306 |

-----------------------------------------------------

## 7. JWT Authentication Flow

1. Client sends login request via API Gateway  
2. API Gateway forwards request to Auth Service  
3. Auth Service returns JWT token  
4. Client uses JWT in request headers:
Authorization: Bearer <JWT_TOKEN>

shell
Copy code
5. Gateway validates JWT and routes request to target microservice.

-----------------------------------------------------

## 8. Docker Deployment Commands

### 8.1 Build individual services (optional)
docker build -t eureka-server ./eureka-server
docker build -t api-gateway ./api-gateway
docker build -t auth-service ./auth-service
docker build -t flight-service ./flight-service
docker build -t booking-service ./booking-service
docker build -t notification-service ./notification-service

shell
Copy code

### 8.2 Run complete system
docker compose up --build -d

shell
Copy code

### 8.3 Stop complete system
docker compose down

shell
Copy code

### 8.4 Remove all containers
docker rm -f $(docker ps -aq)

shell
Copy code

### 8.5 Remove unused Docker images
docker image prune -f

sql
Copy code

-----------------------------------------------------

## 9. Health Check Validation

Execute the following URLs to validate service health:

http://localhost:8761/actuator/health (Eureka)
http://localhost:8080/actuator/health (Gateway)
http://localhost:8084/actuator/health (Auth-Service)
http://localhost:8081/actuator/health (Flight)
http://localhost:8082/actuator/health (Booking)
http://localhost:8083/actuator/health (Notification)

yaml
Copy code

Expected Output:
{"status":"UP"}

shell
Copy code

-----------------------------------------------------

## 10. Newman - Automated API Testing

### 10.1 Execute complete test collection
newman run FlightBookingDocker.json -e flight-env.json --insecure

shell
Copy code

### 10.2 Generate HTML Report
newman run FlightBookingDocker.json -e flight-env.json
--reporters cli,html --reporter-html-export newman-report.html

shell
Copy code

### 10.3 Generate JSON Report
newman run FlightBookingDocker.json -e flight-env.json
--reporters cli,json --reporter-json-export newman-report.json

pgsql
Copy code

-----------------------------------------------------

## 11. Postman Environment Configuration

flight-env.json
json
{
  "gateway": "http://localhost:8080",
  "flight": "http://localhost:8081",
  "booking": "http://localhost:8082",
  "notification": "http://localhost:8083"
}


12. Manual Execution Without Docker (Spring Boot)
arduino
Copy code
cd eureka-server && mvn spring-boot:run
cd api-gateway && mvn spring-boot:run
cd auth-service && mvn spring-boot:run
cd flight-service && mvn spring-boot:run
cd booking-service && mvn spring-boot:run
cd notification-service && mvn spring-boot:run
13. RabbitMQ Validation
RabbitMQ UI:

arduino
Copy code
http://localhost:15672
Default credentials:

makefile
Copy code
username: guest
password: guest
Expected queue:

cpp
Copy code
booking.events.queue
14. Troubleshooting Reference
View container logs:

php-template
Copy code
docker logs <container-id>
Restart a container:

php-template
Copy code
docker restart <container-id>
View running containers:

powershell
Copy code
docker ps
15. System Highlights and Future Improvements
Current Highlights:

Stateless authentication using JWT

Asynchronous messaging using RabbitMQ

Centralized routing and token validation

Dynamic discovery using Eureka

Scalable microservice architecture

Docker-based deployment automation

Automated API workflow validation

Future Enhancements:

Distributed tracing using Jaeger

Monitoring using Grafana and Prometheus

Kubernetes deployment orchestration
