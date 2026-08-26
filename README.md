# My_Clone

A Quarkus-based booking coursework application (CSC8104) combining a static HTML frontend with a Java Quarkus backend. This project implements Customers, Hotels and Bookings, a transactional GuestBooking endpoint, and a TravelAgent aggregate that coordinates remote taxi/flight services.

Detected tech
- Java 11
- Quarkus 2.10.3.Final (RESTEasy Reactive, Hibernate ORM, H2, SmallRye OpenAPI)
- Build: Maven (mvnw wrapper included)
- In-memory DB: H2 (seeded with src/main/resources/import.sql)

Table of contents
- Overview
- Quickstart
- API summary (endpoints + examples)
- Transactional GuestBooking
- TravelAgent (aggregate)
- Configuration
- Run & test
- Project structure
- Contributing
- License

Overview

This repository is a Quarkus Maven project that implements the CSC8104 coursework booking service. It exposes JSON REST endpoints to manage Customers, Hotels and Bookings, documents the API with OpenAPI/Swagger, and contains REST clients to coordinate remote services for Part 3.

Quickstart

Prerequisites
- Java 11+ JDK
- Git
- (Optional) Docker / OpenShift for deployment

Clone and run in dev mode (recommended during development):

```bash
git clone https://github.com/ram063527/My_Clone.git
cd My_Clone
# Linux / macOS
./mvnw quarkus:dev
# Windows
mvnw.cmd quarkus:dev
```

When running in dev mode:
- Application: http://localhost:8080
- Swagger UI: http://localhost:8080/q/swagger-ui
- OpenAPI JSON: http://localhost:8080/q/openapi

Build and run packaged JAR

```bash
./mvnw package -DskipTests
java -jar target/*-runner.jar
```

Run tests

```bash
./mvnw test
```

API summary (endpoints + examples)

All endpoints consume and produce application/json. Below are the primary endpoints implemented and brief example requests/responses.

Customers
- GET /customers
  - 200: JSON array of Customer objects
- GET /customers/{id}
  - 200: Customer object
  - 404: Not found
- GET /customers/email/{email}
  - 200: Customer object
  - 404: Not found
- POST /customers
  - Create a customer. 201: created Customer
  - 400: validation error
  - 409: duplicate email

Example request (POST /customers)
{
  "firstName": "Alice",
  "lastName": "Smith",
  "email": "alice@example.com",
  "telephone": "07123456789"
}

Example response (201)
{
  "id": 1,
  "firstName": "Alice",
  "lastName": "Smith",
  "email": "alice@example.com",
  "telephone": "07123456789"
}

Hotels
- GET /hotels
  - 200: list of hotels
- GET /hotels/{id}
  - 200: hotel
  - 404: not found
- GET /hotels/phonenumber/{phoneNumber}
  - 200: hotel
  - 404: not found
- POST /hotels
  - Create hotel. 201 created
  - 400 validation error
  - 409 duplicate phone number
- DELETE /hotels/{id}
  - 204 on success — cascades deletion of bookings associated with the hotel

Example request (POST /hotels)
{
  "name": "Newcastle Hotel",
  "address": "1 Example St, Newcastle",
  "phoneNumber": "07123456789"
}

Bookings
- GET /bookings
  - 200: list of bookings
- GET /bookings/{id}
  - 200: booking
  - 404: not found
- GET /bookings/customer/{customerId}
  - 200: bookings for customer
  - 404: customer not found
- POST /bookings
  - Create booking from BookingRequestDto. 201 created
  - 400 validation error
  - 404 customer/hotel not found
  - 409 unique booking conflict (hotel/date)
- DELETE /bookings/{id}
  - 204 on success

Example request (POST /bookings)
{
  "customerId": 1,
  "hotelId": 2,
  "bookingDate": "2026-09-01"
}

Example response (201)
{
  "id": 10,
  "bookingDate": "2026-09-01",
  "customer": { "id":1, "firstName":"Alice", "lastName":"Smith", "email":"alice@example.com" },
  "hotel": { "id":2, "name":"Newcastle Hotel" }
}

GuestBooking (transactional)
- POST /guestbookings
  - Accepts a GuestBooking object that contains a Customer and a BookingRequestDto.
  - The endpoint performs creation of Customer and Booking in a single manual JTA transaction — if either operation fails the whole transaction is rolled back.
  - 201 returns the created Booking
  - 400/404/409 on validation, missing hotel, or unique conflicts

Example request (POST /guestbookings)
{
  "customer": {
    "firstName": "Guest",
    "lastName": "User",
    "email": "guest@example.com",
    "telephone": "07100000000"
  },
  "bookingRequest": {
    "hotelId": 2,
    "bookingDate": "2026-09-10"
  }
}

TravelAgent (aggregate)
- The travelagent package contains code to coordinate bookings across three commodity services (hotel, taxi, flight) using Quarkus REST client (rest-client-reactive).
- Remote service URLs are configured in application.properties (quarkus.rest-client.taxi-api.url and quarkus.rest-client.flight-api.url). The TravelAgent endpoints make upstream calls and must ensure all-or-nothing booking semantics: if one upstream booking fails the TravelAgent cancels prior successful bookings to avoid partial bookings.

Configuration
Key configuration lives in src/main/resources/application.properties. Notable properties:
- quarkus.hibernate-orm.database.generation=drop-and-create
- quarkus.datasource.db-kind=h2
- quarkus.datasource.jdbc.url=jdbc:h2:mem:default;DB_CLOSE_DELAY=-1
- quarkus.swagger-ui.enable=true
- quarkus.rest-client.taxi-api.url (set to colleague REST API URL)
- quarkus.rest-client.flight-api.url (set to colleague REST API URL)

The project includes src/main/resources/import.sql to seed example data on startup.

Running & testing notes
- Dev mode: ./mvnw quarkus:dev — hot reload and quick testing
- Package: ./mvnw package
- Test: ./mvnw test (REST Assured tests included in the project will run)
- OpenAPI: http://localhost:8080/q/openapi
- Swagger UI: http://localhost:8080/q/swagger-ui

Project structure (important files)
- src/main/java/uk/ac/newcastle/enterprisemiddleware/customer — Customer entity, service, rest endpoints
- src/main/java/uk/ac/newcastle/enterprisemiddleware/hotel — Hotel entity, service, rest endpoints
- src/main/java/uk/ac/newcastle/enterprisemiddleware/booking — Booking entity, service, endpoints, DTOs
- src/main/java/uk/ac/newcastle/enterprisemiddleware/guestBooking — GuestBooking DTO, service, transactional endpoint
- src/main/java/uk/ac/newcastle/enterprisemiddleware/travelagent — TravelAgent aggregator and REST client code
- src/main/resources/application.properties — runtime config
- src/main/resources/import.sql — DB seed data

Contributing
- Fork, branch, implement changes and open a PR. Use mvn test to ensure REST Assured tests pass.

License
- No license detected. Add a LICENSE file (e.g., MIT) to permit reuse.

Contact
- Maintainer: ram063527 (GitHub)

---
This README was updated to include a concise API reference and run/test instructions based on the repository's Quarkus implementation.