# Cally Mobile Calendar Service

Cally Mobile Calendar Service is a Spring Boot-based backend for a mobile calendar application. It provides robust calendar event management, integration with Google Calendar, AI-powered assistance via Gemini, and event notifications via Email and RabbitMQ.

## 🚀 Tech Stack

- **Language:** Java 21
- **Framework:** Spring Boot 3.2.1
- **Database:** MySQL
- **Messaging:** RabbitMQ (Spring AMQP)
- **AI Integration:** Google Gemini API
- **External APIs:** Google Calendar API
- **Security:** Spring Security, JWT (JSON Web Token)
- **Communication:** Spring Cloud OpenFeign
- **Infrastructure:** Docker, Kubernetes (Minikube)
- **Build Tool:** Maven

## 📁 Project Structure

```text
.
├── src/main/java          # Source code
│   └── com/example/project
│       ├── clients        # Feign clients for external services
│       ├── config         # Configuration classes (Security, RabbitMQ, etc.)
│       ├── dto            # Data Transfer Objects
│       ├── entity         # JPA Entities
│       ├── rest           # REST Controllers
│       ├── service        # Business logic implementation
│       └── util           # Utility classes (JWT, etc.)
├── src/main/resources     # Configuration files (application.properties)
├── src/test               # Unit and Integration tests
├── k8s/                   # Kubernetes manifests (Deployment, Service, PVC)
├── Dockerfile             # Containerization instructions
├── docker-compose.yml     # Local infrastructure (MySQL)
└── pom.xml                # Maven dependencies and build configuration
```

## 🛠 Requirements

- **Java 21** or higher
- **Maven 3.x**
- **Docker** & **Docker Compose**
- **Minikube** (optional, for K8s deployment)

## ⚙️ Environment Variables

The application requires several environment variables to run. You can find local defaults in `proprts.env`.

| Variable | Description | Example |
|----------|-------------|---------|
| `DB_URL` | MySQL Connection URL | `jdbc:mysql://localhost:3306/calendarservice` |
| `DB_USERNAME` | Database Username | `root` |
| `DB_PASSWORD` | Database Password | `1111` |
| `JWT_SECRET` | Secret key for JWT signing | `YourSuperSecretKey...` |
| `GOOGLE_CLIENT_ID` | Google OAuth2 Client ID | `...apps.googleusercontent.com` |
| `GOOGLE_CLIENT_SECRET` | Google OAuth2 Client Secret | `...` |
| `GEMINI_API_KEY` | Google Gemini API Key | `...` |
| `RABBIT_HOST` | RabbitMQ Host | `localhost` |
| `SMTP_PASSWORD` | SMTP Password for Email Service | `...` |

## 🏃 Setup & Run

### 1. Build the Application
```bash
mvn clean package -DskipTests
```

### 2. Run with Docker Compose (Local Infrastructure)
This starts the MySQL database:
```bash
docker-compose up -d
```

### 3. Run the Application locally
Ensure environment variables are set (you can use your IDE or a script to export them from `proprts.env`):
```bash
java -jar target/Cally-Mobile-Calendar-Service-1.0-SNAPSHOT.jar
```

### 4. Deploy to Kubernetes (Minikube)
Refer to `MinikubeBuildGuidance.txt` for detailed steps. Briefly:
```bash
# Build image in Minikube
eval $(minikube docker-env)
docker build -t calendar-service:v1 .

# Apply manifests
kubectl apply -f k8s/db/
kubectl apply -f k8s/service/
```

## 🧪 Tests

Run the test suite using Maven:
```bash
mvn test
```

## 📡 API Endpoints

The main entry point for calendar events is `/api/events`.

- `POST /api/events` - Create a new event
- `GET /api/events/me` - Get events for the current user
- `GET /api/events/{id}` - Get event details
- `PUT /api/events` - Update an existing event
- `DELETE /api/events/{id}` - Delete an event
- `PATCH /api/events/{id}/status` - Update event status
- `PATCH /api/events/{id}/type` - Update event type

## 📜 License

[TODO: Add License Information]
