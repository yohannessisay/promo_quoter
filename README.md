# PromoQuoter API

A Spring Boot REST microservice that calculates cart pricing with pluggable promotion rules and manages inventory reservations.

## Project Structure

```
src/
├── main/
│   ├── java/com/promoquoter/
│   │   ├── PromoQuoterApplication.java    # Main application class
│   │   ├── controller/                    # REST controllers
│   │   ├── service/                       # Business logic services
│   │   ├── repository/                    # Data access repositories
│   │   ├── entity/                        # JPA entities
│   │   ├── dto/                          # Data transfer objects
│   │   └── promotion/                     # Promotion rule implementations
│   └── resources/
│       └── application.properties         # Application configuration
└── test/
    └── java/com/promoquoter/             # Test classes
```

## Technology Stack

- **Java 17**
- **Spring Boot 3.2.0**
- **Spring Data JPA** - Database access
- **H2 Database** - In-memory database for development
- **Spring Validation** - Bean validation
- **SpringDoc OpenAPI 3** - API documentation
- **Maven** - Build tool

## Getting Started

### Prerequisites

- Java 17 or higher
- Maven 3.6+ (or use the included Maven wrapper)

### Running the Application

1. Clone the repository
2. Navigate to the project directory
3. Run the application:

```bash
# Using Maven wrapper (recommended)
./mvnw spring-boot:run

# Or using Maven directly
mvn spring-boot:run
```

The application will start on `http://localhost:8080`

### Running Tests

```bash
# Using Maven wrapper
./mvnw test

# Or using Maven directly
mvn test
```

### Building the Application

```bash
# Using Maven wrapper
./mvnw clean package

# Or using Maven directly
mvn clean package
```

## API Documentation

Once the application is running, you can access:

- **Swagger UI**: http://localhost:8080/swagger-ui.html
- **OpenAPI JSON**: http://localhost:8080/api-docs
- **H2 Console**: http://localhost:8080/h2-console (for development)

## Database Configuration

The application uses H2 in-memory database by default with the following settings:

- **URL**: `jdbc:h2:mem:promoquoter`
- **Username**: `sa`
- **Password**: (empty)

## Development

This project follows a layered architecture with:

- **Controllers** - Handle HTTP requests and responses
- **Services** - Contain business logic
- **Repositories** - Handle data persistence
- **Entities** - JPA domain models
- **DTOs** - Data transfer objects for API contracts
- **Promotion Rules** - Pluggable promotion logic using Strategy pattern

## Next Steps

This is the initial project setup. The following features will be implemented:

1. Product management (CRUD operations)
2. Promotion rule system with pluggable strategies
3. Cart pricing calculations with promotion application
4. Inventory management with concurrency control
5. Order confirmation with idempotency support
6. Comprehensive error handling and validation