# Tizaz  Order Management System (OMS)

A robust, scalable, and secure Tizaz  Order Management System built with Spring Boot 3.2, demonstrating advanced proficiency in event-driven architecture, security, performance optimization, and observability.

## 🏄‍♂️ Tizaz  Catalog

### Product Categories
- **Boards**: Various Tizaz boards (beginner, intermediate, advanced)
- **Sails**: Different sail sizes and types
- **Masts**: Carbon and aluminum masts
- **Booms**: Adjustable booms
- **Wetsuits**: Full suits, shorties, accessories
- **Accessories**: Harnesses, fins, bags, etc.

### Inventory Management
- Real-time stock tracking across multiple warehouses
- Automatic reorder level monitoring
- Optimistic locking for concurrent updates
- Low stock alerts

## 🚀 Features

### Core Functionality
- **User Management**: Registration, authentication, and role-based access control (RBAC)
- **Product & Inventory Management**: Tizaz  catalog with real-time inventory tracking
- **Order Management**: Complete order lifecycle with saga pattern implementation
- **Payment Processing**: Mock payment gateway integration with circuit breakers
- **Shipping & Tracking**: Automated shipping with carrier integration simulation
- **Notification System**: Multi-channel notifications (Email, SMS, Push)
- **JWT Authentication**: Stateless authentication with access and refresh tokens
- **Rate Limiting**: Protection against brute-force attacks
- **Event-Driven Architecture**: Kafka-based asynchronous communication with saga orchestration
- **Distributed Caching**: Redis for performance optimization
- **Database Migrations**: Flyway for version-controlled schema management

### Security
- ✅ JWT-based authentication
- ✅ BCrypt password encryption
- ✅ Role-based access control (ADMIN, STAFF, CUSTOMER, GUEST)
- ✅ Rate limiting on authentication endpoints
- ✅ CORS and CSRF protection
- ✅ Input validation and sanitization
- ✅ Correlation ID tracking for security auditing

### Observability
- ✅ Spring Boot Actuator endpoints
- ✅ Prometheus metrics with custom business metrics
- ✅ Grafana dashboards
- ✅ Zipkin distributed tracing
- ✅ Structured logging with correlation IDs
- ✅ Circuit breaker monitoring
- ✅ Performance metrics (order processing time, payment duration)

### Advanced Features
- ✅ **Event-Driven Saga Pattern**: Distributed transaction management across services
- ✅ **Circuit Breakers**: Resilience4j for external service calls
- ✅ **Optimistic Locking**: Concurrent inventory management
- ✅ **Idempotency**: Duplicate request prevention
- ✅ **Caching Strategy**: Multi-level caching with Redis
- ✅ **Integration Testing**: Testcontainers for full-stack testing
- ✅ **Custom Metrics**: Business KPIs monitoring
- ✅ **Correlation Tracking**: End-to-end request tracing

## 📋 Prerequisites

- **Java 17** or higher
- **Maven 3.8+**
- **Docker 20.10+** and Docker Compose
- **PostgreSQL 15** (or use Docker)
- **Redis 7** (or use Docker)
- **Apache Kafka 3.6** (or use Docker)

## 🛠️ Technology Stack

| Component | Technology |
|-----------|------------|
| Framework | Spring Boot 3.2.0 |
| Language | Java 17 |
| Build Tool | Maven |
| Database | PostgreSQL 15 |
| Cache | Redis 7 |
| Message Broker | Apache Kafka 3.6 |
| Security | Spring Security + JWT |
| API Documentation | SpringDoc OpenAPI 3 |
| Monitoring | Prometheus + Grafana |
| Tracing | Zipkin |
| Containerization | Docker + Docker Compose |

## 🚦 Quick Start

### 1. Clone the Repository
```bash
git clone <repository-url>
cd order-management-system
```

### 2. Configure Environment Variables
Create a `.env` file in the project root:
```bash
# Database
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/multipurpose_oms
SPRING_DATASOURCE_USERNAME=postgres
SPRING_DATASOURCE_PASSWORD=postgres

# Redis
REDIS_PASSWORD=your_redis_password

# JWT
JWT_SECRET=dGhpc2lzYXZlcnlsb25nc2VjcmV0a2V5Zm9yand0dG9rZW5nZW5lcmF0aW9uMTIzNDU2Nzg5MA==
```

### 3. Start Infrastructure Services
```bash
# Start PostgreSQL, Redis, Kafka, and monitoring tools
docker-compose up -d postgres redis zookeeper kafka prometheus grafana zipkin
```

### 4. Build the Application
```bash
mvn clean package -DskipTests
```

### 5. Run the Application
```bash
# Option 1: Run with Maven
mvn spring-boot:run

# Option 2: Run with Docker
docker-compose up -d app
```

### 6. Verify the Application
```bash
# Check application health
curl http://localhost:8080/actuator/health

# Check all services
docker-compose ps
```

## 📚 API Documentation

Once the application is running, access the interactive API documentation:

- **Swagger UI**: http://localhost:8080/swagger-ui.html
- **OpenAPI JSON**: http://localhost:8080/v3/api-docs

## 🔐 Authentication

### Register a New User
```bash
curl -X POST http://localhost:8080/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "john.doe",
    "email": "john.doe@example.com",
    "password": "SecurePassword123!",
    "firstName": "John",
    "lastName": "Doe"
  }'
```

### Login
```bash
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "usernameOrEmail": "john.doe",
    "password": "SecurePassword123!"
  }'
```

### Use JWT Token
```bash
curl -X GET http://localhost:8080/api/v1/users/me \
  -H "Authorization: Bearer <your-jwt-token>"
```

### Create an Order
```bash
curl -X POST http://localhost:8080/api/v1/orders \
  -H "Authorization: Bearer <your-jwt-token>" \
  -H "Content-Type: application/json" \
  -d '{
    "items": [
      {
        "productId": "<product-uuid>",
        "quantity": 2
      }
    ],
    "shippingAddress": {
      "recipientName": "John Doe",
      "phoneNumber": "+1-555-0123",
      "addressLine1": "123 Beach St",
      "city": "San Diego",
      "state": "CA",
      "zipCode": "92101",
      "country": "USA"
    },
    "notes": "Please handle with care"
  }'
```

### Track Shipment
```bash
curl -X GET http://localhost:8080/api/v1/shipments/tracking/<tracking-number>
```

## 📊 Monitoring & Observability

### Access Monitoring Tools

| Service | URL | Credentials |
|---------|-----|-------------|
| Application | http://localhost:8080 | - |
| Swagger UI | http://localhost:8080/swagger-ui.html | - |
| Actuator | http://localhost:8080/actuator | - |
| Prometheus | http://localhost:9090 | - |
| Grafana | http://localhost:3000 | admin/admin |
| Zipkin | http://localhost:9411 | - |

### Key Metrics
- **Application Metrics**: http://localhost:8080/actuator/metrics
- **Prometheus Metrics**: http://localhost:8080/actuator/prometheus
- **Health Check**: http://localhost:8080/actuator/health
- **Custom Business Metrics**:
  - `orders.placed.total` - Total orders placed
  - `payments.successful.total` - Successful payments
  - `inventory.reserved.total` - Inventory reservations
  - `order.processing.duration` - Order processing time
  - `payment.processing.duration` - Payment processing time

## 🗄️ Database

### Flyway Migrations
Database migrations are automatically applied on startup. Migration scripts are located in:
```
src/main/resources/db/migration/
```

### Manual Migration
```bash
mvn flyway:migrate
```

### Database Schema
- **users**: User accounts with authentication details
- **roles**: User roles (ADMIN, STAFF, CUSTOMER, GUEST)
- **user_roles**: Many-to-many relationship between users and roles
- **products**: Tizaz  catalog
- **inventory**: Stock levels across warehouses
- **orders**: Order management with status tracking
- **order_items**: Individual items within orders
- **payment_transactions**: Payment processing records
- **shipments**: Shipping and tracking information
- **notification_logs**: Notification delivery tracking

## 🧪 Testing

### Run All Tests
```bash
mvn test
```

### Run Integration Tests
```bash
mvn verify
```

### Run with Test Coverage
```bash
mvn clean test jacoco:report
```

## 🐳 Docker

### Build Docker Image
```bash
docker build -t multipurpose-oms:latest .
```

### Run with Docker Compose
```bash
# Start all services
docker-compose up -d

# View logs
docker-compose logs -f app

# Stop all services
docker-compose down

# Stop and remove volumes
docker-compose down -v
```

## 📁 Project Structure

```
order-management-system/
├── src/
│   ├── main/
│   │   ├── java/com/multipurpose/oms/
│   │   │   ├── config/          # Configuration classes
│   │   │   │   ├── CacheConfig.java
│   │   │   │   ├── CircuitBreakerConfig.java
│   │   │   │   ├── CorrelationIdFilter.java
│   │   │   │   ├── KafkaConfig.java
│   │   │   │   ├── MetricsConfig.java
│   │   │   │   └── SecurityConfig.java
│   │   │   ├── controller/      # REST controllers
│   │   │   │   ├── AuthController.java
│   │   │   │   ├── InventoryController.java
│   │   │   │   ├── OrderController.java
│   │   │   │   ├── PaymentController.java
│   │   │   │   ├── ProductController.java
│   │   │   │   └── ShippingController.java
│   │   │   ├── dto/             # Data Transfer Objects
│   │   │   ├── event/           # Event classes for Kafka
│   │   │   │   ├── OrderPlacedEvent.java
│   │   │   │   ├── PaymentSuccessfulEvent.java
│   │   │   │   ├── InventoryReservedEvent.java
│   │   │   │   └── NotificationEvent.java
│   │   │   ├── exception/       # Custom exceptions
│   │   │   ├── model/           # JPA entities
│   │   │   ├── repository/      # Data access layer
│   │   │   ├── security/        # Security configuration
│   │   │   └── service/         # Business logic
│   │   │       ├── OrderEventListener.java
│   │   │       ├── NotificationEventListener.java
│   │   │       └── [Other services]
│   │   └── resources/
│   │       ├── db/migration/    # Flyway migrations
│   │       └── application.yml  # Application configuration
│   └── test/                    # Test classes
│       └── java/com/multipurpose/oms/integration/
├── docker-compose.yml           # Docker Compose configuration
├── Dockerfile                   # Docker image definition
├── pom.xml                      # Maven dependencies
└── README.md                    # This file
```

## 🔧 Configuration

### Application Profiles
- **dev**: Development profile (default)
- **prod**: Production profile
- **test**: Testing profile

### Environment Variables
Key environment variables that can be configured:

| Variable | Description | Default |
|----------|-------------|---------|
| `SPRING_PROFILES_ACTIVE` | Active Spring profile | dev |
| `SPRING_DATASOURCE_URL` | Database URL | jdbc:postgresql://localhost:5432/multipurpose_oms |
| `SPRING_DATASOURCE_USERNAME` | Database username | postgres |
| `SPRING_DATASOURCE_PASSWORD` | Database password | postgres |
| `SPRING_REDIS_HOST` | Redis host | localhost |
| `SPRING_REDIS_PORT` | Redis port | 6379 |
| `SPRING_KAFKA_BOOTSTRAP_SERVERS` | Kafka servers | localhost:9092 |
| `JWT_SECRET` | JWT signing secret | (base64 encoded) |

## 🚀 Deployment

### Kubernetes (Coming Soon)
Kubernetes deployment manifests will be provided for:
- Deployment configurations
- Service definitions
- ConfigMaps and Secrets
- Horizontal Pod Autoscaling
- Ingress configuration

## 🤝 Contributing

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/amazing-feature`)
3. Commit your changes (`git commit -m 'Add amazing feature'`)
4. Push to the branch (`git push origin feature/amazing-feature`)
5. Open a Pull Request

## 📝 License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

## 📧 Contact

For questions or support, please contact the development team.

## 🙏 Acknowledgments

- Spring Boot team for the excellent framework
- All contributors who have helped shape this project

---

**Built with ❤️ using Spring Boot**
