# EdTech Platform - Spring Boot Backend

Spring Boot API for EdTech platform. Built for performance and scalability.

## Quick Start

```bash
# Clone
git clone https://github.com/mexyusef/edtech-springboot.git
cd edtech-springboot

# Requirements
- Java 17+
- Maven 3.6+

# Run
mvn spring-boot:run

# Or build and run
mvn clean package
java -jar target/edtech-platform-1.0.0.jar
```

API runs on `http://localhost:8003`

## Tech Stack
- **Spring Boot 3.2** - Application framework
- **Spring Security** - Authentication & authorization
- **Spring Data JPA** - Database access
- **H2/PostgreSQL** - Database
- **JWT** - Token-based authentication
- **Maven** - Build tool

## Features
- JWT authentication with refresh tokens
- User management with role-based access
- Course creation and management
- Video streaming and processing
- Assignment system
- Analytics and reporting
- Real-time notifications
- File upload handling

## API Endpoints

### Authentication
- `POST /api/auth/signup` - Register user
- `POST /api/auth/login` - User login
- `POST /api/auth/refresh` - Refresh JWT token
- `POST /api/auth/logout` - User logout

### Courses
- `GET /api/courses` - List all courses
- `POST /api/courses` - Create new course
- `GET /api/courses/{id}` - Get course details
- `PUT /api/courses/{id}` - Update course
- `DELETE /api/courses/{id}` - Delete course

### Videos
- `GET /api/videos` - List videos
- `POST /api/videos/upload` - Upload video
- `GET /api/videos/{id}/stream` - Stream video

### Analytics
- `GET /api/analytics/dashboard` - Dashboard data
- `GET /api/analytics/reports` - Generate reports

## Configuration

Edit `src/main/resources/application.yml`:

```yaml
server:
  port: 8003

spring:
  datasource:
    url: jdbc:h2:mem:edtech_db
    username: sa
    password: password

jwt:
  secret: your-secret-key
  expiration: 86400000
```

## Environment Variables

```bash
# Database
DATABASE_URL=jdbc:postgresql://host:port/dbname
DB_USERNAME=username
DB_PASSWORD=password

# JWT
JWT_SECRET=your-super-secret-jwt-key

# File upload
UPLOAD_DIR=uploads
MAX_FILE_SIZE=100MB
```

## Development

```bash
# Run tests
mvn test

# Clean build
mvn clean compile

# Package
mvn clean package -DskipTests

# Run specific profile
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

## Production

```bash
# Build for production
mvn clean package -Pprod

# Run with production config
java -jar -Dspring.profiles.active=prod target/edtech-platform-1.0.0.jar
```

## License

MIT License © 2025 Yusef Ulum