# Tomato Live – Order Dispatch and Live Tracking Backend

## 1. Project Overview

Tomato Live is a backend application developed using Java and Spring Boot. It manages food order creation, payment verification, automatic rider assignment, order dispatch, and real-time delivery tracking.

The system uses asynchronous order dispatch to assign available riders and provides APIs to track rider locations and update order statuses throughout the delivery lifecycle.

## 2. Technologies Used

- Programming Language: Java 21
- Backend Framework: Spring Boot 4.1.4
- Build Tool: Maven
- Database: PostgreSQL 18.7
- ORM: Spring Data JPA / Hibernate
- Security: Spring Security and JWT Authentication
- API Documentation: Swagger UI / OpenAPI
- API Testing: Postman
- Real-Time Communication: Server-Sent Events (SSE)
- IDE: Eclipse

## 3. Core Features

### User Authentication
- User registration and login.
- JWT-based authentication.
- Role-based access control.
- Password encryption using BCrypt.

### Order Management
- Create food orders.
- Idempotency key support for order creation.
- Retrieve order details.
- Update order status.
- Role-based order access.

### Payment Management
- Payment webhook integration.
- Payment status management.
- Payment verification.

### Rider Management
- Rider location updates.
- Online rider tracking.
- Rider availability management.
- Automatic rider assignment.

### Dispatch Management
- Asynchronous order dispatch.
- Rider offer generation.
- Rider offer acceptance.
- Rider offer expiry and retry handling.
- Rider assignment to orders.

### Live Order Tracking
- Rider latitude and longitude updates.
- Order tracking API.
- Server-Sent Events (SSE) for real-time communication.
  
  ### Live Order Tracking (SSE)

The application provides Server-Sent Events (SSE) for live order tracking.

**Subscribe to tracking updates:**

`GET /api/orders/{id}/stream`

**Send tracking updates:**

`POST /api/orders/{id}/stream/update`

The SSE endpoint maintains a connection with the client and sends updates when tracking data is published through the update endpoint.

**Note:** Automatic rider-location broadcasting and ETA calculation are not yet implemented.

## 4. Order Status Lifecycle

The application supports the following order statuses:

- PLACED
- ACCEPTED
- READY
- PICKED_UP
- DELIVERED
- CANCELLED

The order status changes according to role-based permissions and valid status transitions.

## 5. Project Architecture

The application follows a layered architecture.

- Controller Layer: Handles incoming REST API requests.
- Service Layer: Contains business logic.
- Repository Layer: Handles database operations.
- Entity Layer: Defines database entities.
- DTO Layer: Manages request and response objects.
- Security Layer: Handles JWT authentication and authorization.
- Exception Layer: Handles application exceptions.
- Configuration Layer: Contains application configurations.

## 6. API Endpoints

### Authentication APIs

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/auth/register` | Register a user |
| POST | `/api/auth/login` | Authenticate a user |

### Order APIs

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/orders` | Create an order |
| POST | /api/orders/{id}/status | Update order status |
| GET | `/api/orders/{id}` | Retrieve order details |
| GET | `/api/orders/{id}/track` | Track an order |

### Rider APIs

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/riders/{id}/location` | Update rider location |
| GET | `/api/riders/online` | Retrieve online riders |
| GET | `/api/riders/{id}/offers` | Retrieve rider offers |
| POST | `/api/riders/{id}/offers/{offerId}/accept` | Accept rider offer |

### Dispatch APIs

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/dispatch/offers` | Trigger dispatch offers |

### Payment API

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/payments/webhook` | Process payment webhook |

### Real-Time Tracking APIs

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/orders/{id}/stream` | Subscribe to order tracking stream |
| POST | `/api/orders/{id}/stream/update` | Publish tracking updates |

### Support API

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/support/ask` | Retrieve order information and support response |

### Evaluation API

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/eval/actors` | Create test riders, restaurants, and customers (requires evaluation flag) |

## 7. Database

The application uses PostgreSQL for persistent data storage.

Database name:

`tomato_live`

The application uses Spring Data JPA and Hibernate for database interaction.

## 8. Prerequisites

Make sure the following software is installed:

- Java Development Kit (JDK) 21
- PostgreSQL
- Eclipse IDE
- Maven (or the included Maven Wrapper)

## 9. How to Run the Project

### Step 1: Clone or Download the Project

Open the project directory in Eclipse.

### Step 2: Configure Database

Create a PostgreSQL database named:

`tomato_live`

Configure the database URL, username, and password in:

`src/main/resources/application.properties`

Do not commit actual database passwords or secret keys to a public repository.

### Step 3: Build the Project

Open a terminal in the project root directory and execute:

```bash
./mvnw clean compile
```

On Windows PowerShell:

```powershell
.\mvnw.cmd clean compile
```

### Step 4: Run the Application

Execute:

```powershell
.\mvnw.cmd spring-boot:run
```

The application runs on:

`http://localhost:8080`

## 10. API Documentation

Swagger UI is integrated using Springdoc OpenAPI.

Open the following URL after starting the application:

`http://localhost:8080/swagger-ui/index.html`

Swagger UI provides interactive API documentation and allows users to explore available endpoints and request schemas.

**Short documentation URL:**

http://localhost:8080/docs

## 11. Health Check

The application health endpoint is:

`http://localhost:8080/actuator/health`

## 12. Testing

The following application workflows have been manually verified:

- User authentication and JWT generation.
- Order creation.
- Payment status update.
- Rider location update.
- Rider availability.
- Automatic rider dispatch.
- Rider offer generation and acceptance.
- Rider assignment.
- Order status transitions.
- Order tracking API.
- DELIVERED status update.
- Swagger UI and OpenAPI documentation.

## 13. Future Enhancements

- Integration with external payment gateways.
- Advanced delivery route optimization.
- Improved monitoring and logging.
- Automated integration and unit testing.
- Enhanced delivery analytics.

## 14. Conclusion

Tomato Live demonstrates a backend solution for food order dispatch and live delivery tracking using Java, Spring Boot, PostgreSQL, JWT authentication, asynchronous processing, and REST APIs.

The project focuses on reliable order management, automated rider assignment, secure API access, and real-time delivery updates.
