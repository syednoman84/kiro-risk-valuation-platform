# Docker Setup Guide - Position Management Service

This guide explains how to run the Position Management Service locally using Docker Compose.

## Prerequisites

- Docker (version 20.10+)
- Docker Compose (version 2.0+)
- Git

## Quick Start

### 1. Clone the repository and navigate to the project

```bash
cd position-management-service
```

### 2. Create .env file from template

```bash
cp .env.example .env
```

### 3. Start the services

```bash
docker-compose up -d
```

This will start:
- PostgreSQL database on `localhost:5432`
- Spring Boot application on `localhost:8080`

### 4. Verify services are running

```bash
docker-compose ps
```

You should see:
- `position-service-db` (PostgreSQL) - healthy
- `position-service-app` (Spring Boot) - running

### 5. Check application logs

```bash
docker-compose logs -f position-service
```

Wait for the message: `Started PositionServiceApplication`

## Testing the API

### Upload a Position File

```bash
# Create a sample ZIP file with CSV files (or use your own)
curl -X POST http://localhost:8080/api/positions/upload \
  -F "file=@position_file.zip" \
  -F "name=Q1_2024" \
  -F "positionDate=2024-01-15"

# Response:
# {
#   "positionId": "550e8400-e29b-41d4-a716-446655440000",
#   "uploadStatus": "IN_PROGRESS",
#   "uploadProgress": 0,
#   "message": "Position file upload started..."
# }
```

### Check Upload Progress

```bash
curl http://localhost:8080/api/positions/550e8400-e29b-41d4-a716-446655440000
```

Response will show increasing `uploadProgress` (0 → 25 → 50 → 75 → 100)

### List All Positions

```bash
curl http://localhost:8080/api/positions?page=0&size=20
```

### Search Positions by Name

```bash
curl http://localhost:8080/api/positions/search?name=Q1
```

### Get Loans from a Position

```bash
curl http://localhost:8080/api/positions/550e8400-e29b-41d4-a716-446655440000/loans?page=0&size=20
```

## Database Access

### Connect to PostgreSQL

```bash
docker-compose exec postgres psql -U position_user -d position_service
```

### Common SQL Queries

```sql
-- View all positions
SELECT * FROM position_metadata;

-- View upload queue
SELECT * FROM upload_queue;

-- View audit logs
SELECT * FROM position_audit_log;

-- View loans
SELECT * FROM loan LIMIT 10;
```

## Configuration

### Environment Variables

Edit `.env` file to customize:

```env
# Database
DB_USER=position_user
DB_PASSWORD=position_password
DB_NAME=position_service

# Upload Queue (default: database)
UPLOAD_QUEUE_PROVIDER=database

# File Storage
STORAGE_KEEP_ORIGINAL_FILES=true
STORAGE_BACKEND_TYPE=LOCAL
STORAGE_LOCAL_BASE_PATH=/app/uploads

# Logging
LOGGING_LEVEL_ROOT=INFO
LOGGING_LEVEL_COM_POSITION_SERVICE=DEBUG
```

### Application Configuration

Edit `application.yml` in the Spring Boot project to customize:

```yaml
upload:
  queue:
    provider: database
    database:
      batch-size: 10
      poll-interval-ms: 1000
      max-retries: 3

storage:
  keep-original-files: true
  backend-type: LOCAL
  local:
    base-path: /app/uploads
```

## Advanced: Using RabbitMQ (Optional)

### Start with RabbitMQ

```bash
docker-compose -f docker-compose.yml -f docker-compose-rabbitmq.yml up -d
```

### Update .env

```env
UPLOAD_QUEUE_PROVIDER=rabbitmq
RABBITMQ_USER=guest
RABBITMQ_PASSWORD=guest
```

### Access RabbitMQ Management UI

Open browser: `http://localhost:15672`
- Username: `guest`
- Password: `guest`

## Advanced: Using Kafka (Optional)

### Start with Kafka

```bash
docker-compose -f docker-compose.yml -f docker-compose-kafka.yml up -d
```

### Update .env

```env
UPLOAD_QUEUE_PROVIDER=kafka
```

### Access Kafka UI

Open browser: `http://localhost:8081`

## Stopping Services

### Stop all services

```bash
docker-compose down
```

### Stop and remove volumes (clean slate)

```bash
docker-compose down -v
```

## Troubleshooting

### Application won't start

Check logs:
```bash
docker-compose logs position-service
```

Common issues:
- Database not ready: Wait 10-15 seconds for PostgreSQL to start
- Port already in use: Change ports in docker-compose.yml
- Out of memory: Increase Docker memory allocation

### Database connection error

```bash
# Verify PostgreSQL is running
docker-compose logs postgres

# Test connection
docker-compose exec postgres psql -U position_user -d position_service -c "SELECT 1"
```

### Upload queue not processing

Check if background job is running:
```bash
docker-compose logs position-service | grep "UploadProcessingJob"
```

Verify queue table:
```bash
docker-compose exec postgres psql -U position_user -d position_service -c "SELECT * FROM upload_queue"
```

### Rebuild application

```bash
docker-compose down
docker-compose build --no-cache
docker-compose up -d
```

## Performance Tuning

### Increase thread pool for uploads

Edit `.env`:
```env
UPLOAD_QUEUE_DATABASE_BATCH_SIZE=20
UPLOAD_QUEUE_DATABASE_POLL_INTERVAL_MS=500
```

### Increase PostgreSQL memory

Edit `docker-compose.yml`:
```yaml
postgres:
  environment:
    POSTGRES_INITDB_ARGS: "-c shared_buffers=256MB -c max_connections=200"
```

## Development Workflow

### 1. Make code changes

Edit source files in your IDE

### 2. Rebuild and restart

```bash
docker-compose down
docker-compose build
docker-compose up -d
```

### 3. View logs

```bash
docker-compose logs -f position-service
```

### 4. Test changes

Use curl or Postman to test API endpoints

## Next Steps

- Implement the tasks from `tasks.md`
- Add more comprehensive tests
- Set up CI/CD pipeline
- Deploy to production environment
