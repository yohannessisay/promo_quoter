# PromoQuoter API

A production-ready Spring Boot REST microservice that calculates cart pricing with pluggable promotion rules and manages inventory reservations with concurrency control.

## Features

✅ **Product Management**
- Create products with validation
- Support for multiple product categories
- Inventory tracking with optimistic locking

✅ **Pluggable Promotion System**
- Strategy pattern for promotion rules
- Chain of responsibility for promotion application
- Support for PERCENT_OFF_CATEGORY and BUY_X_GET_Y promotions
- Priority-based promotion ordering

✅ **Cart Operations**
- Quote calculation with itemized pricing breakdown
- Atomic inventory reservation on confirmation
- Idempotency support for duplicate prevention

✅ **Concurrency & Consistency**
- Optimistic locking for stock updates
- Thread-safe inventory operations
- Proper error handling for stock conflicts

✅ **Comprehensive Testing**
- Unit tests with high coverage
- Integration tests for end-to-end scenarios
- Concurrency testing for race conditions

✅ **API Documentation**
- Complete OpenAPI 3.0 specification
- Interactive Swagger UI
- Detailed request/response examples

## Architecture

The application follows clean architecture principles with:

- **Controllers** - REST API endpoints with comprehensive validation
- **Services** - Business logic with transaction management
- **Repositories** - Data persistence with JPA
- **Entities** - Domain models with optimistic locking
- **DTOs** - API contracts with validation
- **Promotion Engine** - Pluggable rules using Strategy and Chain of Responsibility patterns

## Technology Stack

- **Java 17** - Latest LTS version
- **Spring Boot 3.2.0** - Framework
- **Spring Data JPA** - Database access
- **H2 Database** - In-memory database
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

## API Endpoints

### Products
- `POST /products` - Create a new product

### Promotions  
- `POST /promotions` - Create a new promotion rule

### Cart Operations
- `POST /cart/quote` - Calculate cart pricing with promotions
- `POST /cart/confirm` - Confirm cart and reserve inventory (requires Idempotency-Key header)

## API Documentation

Once the application is running, you can access:

- **Swagger UI**: http://localhost:8080/swagger-ui.html
- **OpenAPI JSON**: http://localhost:8080/v3/api-docs
- **H2 Console**: http://localhost:8080/h2-console (for development)

## Sample API Usage

### 1. Create Products

```bash
# Create a laptop product
curl -X POST http://localhost:8080/products \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Gaming Laptop",
    "category": "ELECTRONICS",
    "price": 1299.99,
    "stock": 50
  }'

# Create a book product
curl -X POST http://localhost:8080/products \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Spring Boot Guide",
    "category": "BOOKS",
    "price": 29.99,
    "stock": 100
  }'
```

### 2. Create Promotions

```bash
# Create 10% off Electronics promotion
curl -X POST http://localhost:8080/promotions \
  -H "Content-Type: application/json" \
  -d '{
    "type": "PERCENT_OFF_CATEGORY",
    "parameters": {
      "category": "ELECTRONICS",
      "percentage": 10.0
    },
    "active": true,
    "priority": 1
  }'

# Create Buy 2 Get 1 Free promotion for a specific product
curl -X POST http://localhost:8080/promotions \
  -H "Content-Type: application/json" \
  -d '{
    "type": "BUY_X_GET_Y",
    "parameters": {
      "productId": "YOUR_PRODUCT_ID_HERE",
      "buyQuantity": 2,
      "getQuantity": 1
    },
    "active": true,
    "priority": 2
  }'
```

### 3. Calculate Cart Quote

```bash
curl -X POST http://localhost:8080/cart/quote \
  -H "Content-Type: application/json" \
  -d '{
    "items": [
      {
        "productId": "YOUR_LAPTOP_ID_HERE",
        "qty": 2
      },
      {
        "productId": "YOUR_BOOK_ID_HERE", 
        "qty": 3
      }
    ],
    "customerSegment": "REGULAR"
  }'
```

### 4. Confirm Cart

```bash
curl -X POST http://localhost:8080/cart/confirm \
  -H "Content-Type: application/json" \
  -H "Idempotency-Key: unique-request-123" \
  -d '{
    "items": [
      {
        "productId": "YOUR_LAPTOP_ID_HERE",
        "qty": 1
      }
    ],
    "customerSegment": "REGULAR"
  }'
```

## Database Configuration

The application uses H2 in-memory database by default:

- **URL**: `jdbc:h2:mem:promoquoter`
- **Username**: `sa`
- **Password**: (empty)
- **Console**: http://localhost:8080/h2-console

## Design Patterns Implemented

### Strategy Pattern
- `PromotionRule` interface with concrete implementations
- `PercentOffCategoryRule` and `BuyXGetYRule`
- Pluggable and testable promotion logic

### Chain of Responsibility
- `PromotionEngine` applies rules in priority order
- Each rule can modify the cart calculation context
- Composable promotion application

### Factory Pattern
- `PromotionRuleFactory` creates rules from persisted definitions
- Decouples rule creation from rule execution

### Repository Pattern
- Clean separation between business logic and data access
- JPA repositories with custom query methods

## Concurrency Control

- **Optimistic Locking**: Uses `@Version` annotation on entities
- **Atomic Operations**: Inventory reservation is transactional
- **Idempotency**: Duplicate requests are handled safely
- **Error Handling**: Proper HTTP status codes for conflicts

## Testing

The project includes comprehensive testing:

- **Unit Tests**: Service layer with mocked dependencies
- **Integration Tests**: End-to-end scenarios with real database
- **Concurrency Tests**: Multi-threaded inventory operations
- **Controller Tests**: API endpoint validation

Run tests with:
```bash
./mvnw test
```

## Error Handling

The API provides structured error responses:

- **400 Bad Request**: Validation errors with field details
- **404 Not Found**: Resource not found errors
- **409 Conflict**: Insufficient stock or concurrency conflicts
- **500 Internal Server Error**: Unexpected server errors

## Assumptions

- Single-node deployment (no distributed locking required)
- In-memory H2 database for simplicity
- USD currency for all prices
- Prices rounded to 2 decimal places using HALF_UP
- Promotions applied in priority order (lower number = higher priority)