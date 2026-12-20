
# OpsPulse — Real-Time Operations Platform

## Appscrip — Forward Deployed Engineer Assignment

### Overview

OpsPulse is a real-time device operations monitoring platform designed
to monitor distributed devices, process incoming events, detect
operational problems through configurable rules, and manage incidents
and notifications.

The application uses a modular monolithic architecture to provide
a practical and maintainable solution within the assignment timeframe.

## Features

- Device registration and status monitoring
- REST-based event ingestion
- Duplicate event prevention
- Out-of-order event handling
- Persistent event processing queue
- Configurable rule engine
- Automatic offline device detection
- Incident acknowledgement and resolution
- Persistent notification queue
- Retry mechanisms with exponential backoff
- Real-time WebSocket dashboard
- Device simulation with offline buffering and replay
- Application health monitoring
- Automated API integration tests

## Technology Stack

| Layer | Technology |
|---|---|
| Backend | Java, Spring Boot |
| Frontend | HTML, CSS, JavaScript, Bootstrap |
| Database | MySQL |
| ORM | Spring Data JPA, Hibernate |
| Communication | REST API, WebSocket, STOMP |
| Background Processing | Spring Scheduler |
| Notification | Spring Mail, simulated LOG mode |
| Monitoring | Spring Boot Actuator, SLF4J |
| Device Simulator | Python |
| Testing | Python unittest, Postman |

## System Architecture

```mermaid
flowchart TD

    A[Python Device Simulator] -->|HTTP JSON| B[REST API]

    B --> C[Event Ingestion Service]

    C --> D[(MySQL Database)]

    D --> E[Background Event Processor]

    E --> F[Rule Engine]

    G[Device Monitoring Scheduler] --> F

    G --> D

    F --> H[Incident Service]

    H --> D

    H --> I[Notification Queue]

    I --> J[Notification Scheduler]

    J --> K[Email or LOG Mode]

    C --> L[After Commit WebSocket Publisher]

    H --> L

    G --> L

    J --> L

    L --> M[Operations Dashboard]

    M -->|REST Synchronization| B
```

## Database Design

The application uses five main entities:

- Device: Device identity, status and latest activity.
- Event: Incoming readings, timestamps and processing status.
- Rule: Configurable operational conditions.
- Incident: Detected problems and lifecycle information.
- Notification: Delivery status and retry information.

## Architecture Decisions

### 1. Modular Monolithic Architecture

A modular monolith was selected instead of microservices to reduce
infrastructure and deployment complexity within the assignment timeframe.

The application separates controllers, services, repositories, entities,
schedulers and WebSocket components.

### 2. REST Instead of MQTT

HTTP REST was selected because it is straightforward to implement,
debug and integrate with the lightweight simulator.

MQTT could be considered for production deployments involving
resource-constrained devices.

### 3. MySQL as a Persistent Event Queue

Incoming events are stored before asynchronous processing.

This provides durability and allows pending events to survive application
restarts without introducing a separate message broker.

Background processing retrieves events in bounded batches.

Kafka or RabbitMQ could be introduced for higher ingestion volumes.

### 4. Duplicate Event Handling

Each event has a unique event ID.

The database uniqueness constraint prevents duplicate event storage.
Repeated delivery of an identical event returns the existing event.

Conflicting reuse of an event ID is rejected.

### 5. Out-of-Order Event Handling

The application stores both the device-generated timestamp and
server-received timestamp.

Historical temperature readings are retained but do not overwrite
more recent temperature readings.

### 6. Incident Deduplication

An active incident key combines a device identifier and rule identifier.

Repeated matching events update the existing incident occurrence count
instead of creating uncontrolled duplicate incidents.

Resolving an incident releases its active key.

### 7. Failure Recovery

Failed events and notifications remain stored in MySQL.

Retry attempts use exponential backoff and a configurable maximum
failed-attempt limit.

Pending records remain available after application restart.

### 8. Transaction Management

Database transactions and row locking are used to protect critical
operations against concurrent modifications.

Event processing and incident creation take place within the same
transaction.

### 9. Notification Failure Isolation

Notification records are stored before delivery.

A background scheduler handles notification delivery independently
of event processing.

An unavailable external notification service does not prevent
committed incidents from remaining available to operators.

### 10. Real-Time Communication

WebSocket and STOMP provide live update notifications.

Messages are published after successful database commits.

The frontend retrieves current data through REST APIs and retains
previously loaded information during temporary connection failures.

REST synchronization and periodic refresh support reconnection recovery.

## Incident Lifecycle

```mermaid
stateDiagram-v2
    [*] --> OPEN
    OPEN --> ACKNOWLEDGED
    ACKNOWLEDGED --> RESOLVED
    RESOLVED --> [*]
```

## Running the Application Locally

### Prerequisites

- Java compatible with the project's pom.xml
- Maven or the included Maven wrapper
- MySQL
- Python 3
- Modern web browser

### Step 1: Create Database

```sql
CREATE DATABASE IF NOT EXISTS opspulse_db;
```

### Step 2: Configure Database

Update application.properties or configure environment variables
according to the existing datasource configuration.

Set your local MySQL username and password.

Do not commit database or email credentials to GitHub.

### Step 3: Start Spring Boot

Using Eclipse or Spring Tool Suite:

Run As -> Spring Boot App

Alternatively, using Maven:

```bash
mvn spring-boot:run
```

### Step 4: Open Dashboard

Open the dashboard HTML file served by Spring Boot:

http://localhost:8080/opspulse-dashboard.html

If the file is named dashboard.html instead, use:

http://localhost:8080/dashboard.html

### Step 5: Verify Health

http://localhost:8080/actuator/health

### Step 6: Create Rules

Create a temperature threshold rule and a device offline rule through
the dashboard or REST API.

For the simulator demonstration, an offline duration of 60 seconds
is recommended.

### Step 7: Run Device Simulator

```bash
cd simulator
python device_simulator.py
```

The simulator demonstrates:

- Device registration
- Continuous event generation
- Simulated disconnection
- Persistent local event buffering
- Reconnection and buffered event replay
- Out-of-order event arrivals
- Duplicate event delivery

### Step 8: Run Automated Tests

From the root project directory:

```bash
cd tests
python test_opspulse.py
```

Tests are intended for a local development database because they
create test devices, events, rules and incidents.

## API Endpoints

| Method | Endpoint |
|---|---|
| POST | /api/devices |
| GET | /api/devices |
| GET | /api/devices/{deviceId} |
| POST | /api/events |
| GET | /api/events |
| POST | /api/rules |
| GET | /api/rules |
| PUT | /api/rules/{id} |
| PATCH | /api/rules/{id}/status?enabled=true |
| GET | /api/incidents |
| PATCH | /api/incidents/{id}/acknowledge |
| PATCH | /api/incidents/{id}/resolve |
| GET | /api/notifications |
| GET | /api/dashboard/stats |

WebSocket endpoint: /ws

## Testing

Automated tests cover:

- Device registration
- Event ingestion
- Duplicate event delivery
- Out-of-order events
- Invalid payload validation
- Unknown device handling
- Duplicate device registration
- Incident creation and lifecycle

Additional reliability scenarios can be verified manually using
the simulator and failure simulation configuration.

## Deployment Strategy

For production deployment, the backend could be packaged as a Spring Boot
JAR or Docker container.

A cloud-hosted virtual machine or managed container service could run
the application with a managed MySQL database.

Recommended production improvements include:

- Environment-based secret management
- HTTPS and secure WebSocket connections
- Authentication and role-based access control
- Database backup and migration management
- Automated CI/CD pipelines
- Centralized logging and monitoring
- API rate limiting

## Scaling Strategy

For larger device fleets:

- Introduce Kafka or RabbitMQ for event ingestion.
- Use dedicated event processing workers.
- Add database indexes, pagination and retention policies.
- Replace the in-memory WebSocket broker with an external broker.
- Scale backend instances horizontally.
- Monitor queue depth, processing latency and failed events.

## Known Limitations

- Designed primarily for a single-instance prototype.
- Device authentication and operator authorization are not implemented.
- WebSocket broadcasts are best-effort and are not permanently stored.
- External email delivery cannot guarantee exactly-once behavior.
- Automatic retries stop after the configured attempt limit.
- Device monitoring scans the registered fleet.
- Historical events are evaluated against currently enabled rules.
- The simulator models disconnection by temporarily pausing transmissions.
- Production infrastructure and load testing remain future work.

## AI-Assisted Development

ChatGPT was used to assist with requirements interpretation, architecture
planning, code development, debugging, and identifying failure scenarios.

The generated implementation must be reviewed and verified through
API testing, database inspection and end-to-end execution.


## Application Screenshots

![OpsPulse Screenshot 1](Screenshot%202026-12-20%20133826.png)

![OpsPulse Screenshot 2](Screenshot%202026-12-20%20134008.png)

![OpsPulse Screenshot 3](Screenshot%202026-12-20%20134044.png)

![OpsPulse Screenshot 4](Screenshot%202026-12-20%20134128.png)

![OpsPulse Screenshot 5](Screenshot%202026-12-20%20134202.png)

![OpsPulse Screenshot 6](Screenshot%202026-12-20%20134239.png)

![OpsPulse Screenshot 7](Screenshot%202026-12-20%20134333.png)

![OpsPulse Screenshot 8](Screenshot%202026-12-20%20134402.png)


## Author

Vaishnavi Mugale

Computer Science and Engineering Graduate
