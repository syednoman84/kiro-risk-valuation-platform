#!/bin/bash

# Kafka Event Consumption Diagnostic Script
# This script helps diagnose why the position service isn't consuming Kafka events
# Supports both Docker and local/external service deployments

set -e

echo "=========================================="
echo "Kafka Event Consumption Diagnostic"
echo "=========================================="
echo ""

# Color codes
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# Helper functions
check_pass() {
    echo -e "${GREEN}✓ PASS${NC}: $1"
}

check_fail() {
    echo -e "${RED}✗ FAIL${NC}: $1"
}

check_warn() {
    echo -e "${YELLOW}⚠ WARN${NC}: $1"
}

# Detect deployment mode
echo "Step 0: Detecting deployment mode..."
echo ""

DOCKER_MODE=false
POSITION_SERVICE_HOST="localhost"
POSITION_SERVICE_PORT="8080"
KAFKA_HOST="localhost"
KAFKA_PORT="9092"

# Check if position service is running in Docker
if docker ps 2>/dev/null | grep -q "position-management-service"; then
    DOCKER_MODE=true
    check_pass "Position service detected in Docker"
elif curl -s http://localhost:8080/actuator/health > /dev/null 2>&1; then
    DOCKER_MODE=false
    check_pass "Position service detected running locally"
else
    check_warn "Position service not detected in Docker or locally"
    echo "Assuming local deployment..."
    DOCKER_MODE=false
fi

# Check if Kafka is in Docker
if docker ps 2>/dev/null | grep -q "kafka"; then
    check_pass "Kafka detected in Docker"
else
    check_warn "Kafka not detected in Docker, assuming external/local"
fi

echo ""

# Step 1: Check if services are running
echo "Step 1: Checking if services are running..."
echo ""

if [ "$DOCKER_MODE" = true ]; then
    if docker ps | grep -q "position-management-service"; then
        check_pass "Position service is running (Docker)"
    else
        check_fail "Position service is NOT running (Docker)"
        exit 1
    fi
    
    if docker ps | grep -q "kafka"; then
        check_pass "Kafka is running (Docker)"
    else
        check_fail "Kafka is NOT running (Docker)"
        exit 1
    fi
else
    # Check local services
    if curl -s http://localhost:8080/actuator/health > /dev/null 2>&1; then
        check_pass "Position service is running (Local)"
    else
        check_warn "Position service may not be running locally (http://localhost:8080/actuator/health not responding)"
        echo "Continuing with diagnostics..."
    fi
    
    if nc -z localhost 9092 2>/dev/null || telnet localhost 9092 </dev/null 2>/dev/null; then
        check_pass "Kafka is accessible (Local)"
    else
        check_warn "Kafka may not be accessible on localhost:9092"
        echo "Continuing with diagnostics..."
    fi
fi

echo ""

# Step 2: Check Kafka connectivity
echo "Step 2: Checking Kafka connectivity..."
echo ""

if [ "$DOCKER_MODE" = true ]; then
    if docker exec kafka kafka-broker-api-versions.sh --bootstrap-server localhost:9092 > /dev/null 2>&1; then
        check_pass "Kafka broker is accessible (Docker)"
    else
        check_fail "Kafka broker is NOT accessible (Docker)"
        exit 1
    fi
    
    if docker exec kafka kafka-topics.sh --list --bootstrap-server localhost:9092 | grep -q "tenant-events"; then
        check_pass "tenant-events topic exists (Docker)"
    else
        check_fail "tenant-events topic does NOT exist (Docker)"
        exit 1
    fi
else
    # Check local Kafka
    if command -v kafka-broker-api-versions.sh &> /dev/null; then
        if kafka-broker-api-versions.sh --bootstrap-server localhost:9092 > /dev/null 2>&1; then
            check_pass "Kafka broker is accessible (Local)"
        else
            check_fail "Kafka broker is NOT accessible (Local)"
            exit 1
        fi
    else
        # Try with nc or telnet
        if nc -z localhost 9092 2>/dev/null || timeout 2 bash -c 'cat < /dev/null > /dev/tcp/localhost/9092' 2>/dev/null; then
            check_pass "Kafka broker port is accessible (Local)"
        else
            check_fail "Kafka broker is NOT accessible on localhost:9092"
            exit 1
        fi
    fi
    
    if command -v kafka-topics.sh &> /dev/null; then
        if kafka-topics.sh --list --bootstrap-server localhost:9092 | grep -q "tenant-events"; then
            check_pass "tenant-events topic exists (Local)"
        else
            check_fail "tenant-events topic does NOT exist (Local)"
            exit 1
        fi
    else
        check_warn "Cannot verify tenant-events topic (kafka-topics.sh not found)"
    fi
fi

echo ""

# Step 3: Check position service environment
echo "Step 3: Checking position service environment..."
echo ""

if [ "$DOCKER_MODE" = true ]; then
    KAFKA_BOOTSTRAP=$(docker exec position-management-service env | grep KAFKA_BOOTSTRAP_SERVERS | cut -d= -f2)
    KAFKA_ENABLED=$(docker exec position-management-service env | grep KAFKA_ENABLED | cut -d= -f2)
    KAFKA_CONSUMER_GROUP=$(docker exec position-management-service env | grep KAFKA_CONSUMER_GROUP | cut -d= -f2)
else
    # For local services, check environment variables
    KAFKA_BOOTSTRAP=${KAFKA_BOOTSTRAP_SERVERS:-""}
    KAFKA_ENABLED=${KAFKA_ENABLED:-""}
    KAFKA_CONSUMER_GROUP=${KAFKA_CONSUMER_GROUP:-""}
    
    # Try to get from .env file
    if [ -f "services/position-management-service/.env" ]; then
        KAFKA_BOOTSTRAP=$(grep KAFKA_BOOTSTRAP_SERVERS services/position-management-service/.env | cut -d= -f2 || echo "")
        KAFKA_ENABLED=$(grep KAFKA_ENABLED services/position-management-service/.env | cut -d= -f2 || echo "")
        KAFKA_CONSUMER_GROUP=$(grep KAFKA_CONSUMER_GROUP services/position-management-service/.env | cut -d= -f2 || echo "")
    fi
fi

if [ -z "$KAFKA_BOOTSTRAP" ]; then
    check_warn "KAFKA_BOOTSTRAP_SERVERS not set (will default to localhost:9092)"
else
    if [ "$KAFKA_BOOTSTRAP" = "kafka:9092" ] || [ "$KAFKA_BOOTSTRAP" = "localhost:9092" ]; then
        check_pass "KAFKA_BOOTSTRAP_SERVERS is correctly set to: $KAFKA_BOOTSTRAP"
    else
        check_warn "KAFKA_BOOTSTRAP_SERVERS is set to: $KAFKA_BOOTSTRAP"
    fi
fi

if [ "$KAFKA_ENABLED" = "true" ]; then
    check_pass "KAFKA_ENABLED is true"
else
    check_warn "KAFKA_ENABLED is: $KAFKA_ENABLED (expected true)"
fi

if [ -z "$KAFKA_CONSUMER_GROUP" ]; then
    check_warn "KAFKA_CONSUMER_GROUP not set (will default to position-service)"
else
    check_pass "KAFKA_CONSUMER_GROUP is: $KAFKA_CONSUMER_GROUP"
fi

echo ""

# Step 4: Check consumer group
echo "Step 4: Checking Kafka consumer group..."
echo ""

if [ "$DOCKER_MODE" = true ]; then
    if docker exec kafka kafka-consumer-groups.sh --bootstrap-server localhost:9092 --list 2>/dev/null | grep -q "position-service"; then
        check_pass "Consumer group 'position-service' exists"
        
        echo ""
        echo "Consumer group details:"
        docker exec kafka kafka-consumer-groups.sh \
            --bootstrap-server localhost:9092 \
            --group position-service \
            --describe 2>/dev/null || true
    else
        check_warn "Consumer group 'position-service' does NOT exist yet (will be created on first connection)"
    fi
else
    if command -v kafka-consumer-groups.sh &> /dev/null; then
        if kafka-consumer-groups.sh --bootstrap-server localhost:9092 --list 2>/dev/null | grep -q "position-service"; then
            check_pass "Consumer group 'position-service' exists"
            
            echo ""
            echo "Consumer group details:"
            kafka-consumer-groups.sh \
                --bootstrap-server localhost:9092 \
                --group position-service \
                --describe 2>/dev/null || true
        else
            check_warn "Consumer group 'position-service' does NOT exist yet (will be created on first connection)"
        fi
    else
        check_warn "Cannot check consumer group (kafka-consumer-groups.sh not found)"
    fi
fi

echo ""

# Step 5: Check for events in topic
echo "Step 5: Checking for events in tenant-events topic..."
echo ""

if [ "$DOCKER_MODE" = true ]; then
    SAMPLE_EVENT=$(docker exec kafka kafka-console-consumer.sh \
        --bootstrap-server localhost:9092 \
        --topic tenant-events \
        --from-beginning \
        --max-messages 1 \
        --timeout-ms 5000 2>/dev/null || echo "")
else
    if command -v kafka-console-consumer.sh &> /dev/null; then
        SAMPLE_EVENT=$(kafka-console-consumer.sh \
            --bootstrap-server localhost:9092 \
            --topic tenant-events \
            --from-beginning \
            --max-messages 1 \
            --timeout-ms 5000 2>/dev/null || echo "")
    else
        SAMPLE_EVENT=""
    fi
fi

if [ -z "$SAMPLE_EVENT" ]; then
    check_warn "No events found in tenant-events topic"
else
    check_pass "Events found in tenant-events topic"
    echo ""
    echo "Sample event:"
    echo "$SAMPLE_EVENT" | head -5
fi

echo ""

# Step 6: Check position service logs
echo "Step 6: Checking position service logs..."
echo ""

if [ "$DOCKER_MODE" = true ]; then
    LOGS=$(docker logs position-management-service 2>&1)
else
    # For local services, check if there's a log file
    if [ -f "logs/position-service.log" ]; then
        LOGS=$(tail -500 logs/position-service.log)
    elif [ -f "services/position-management-service/logs/position-service.log" ]; then
        LOGS=$(tail -500 services/position-management-service/logs/position-service.log)
    else
        check_warn "Position service log file not found"
        LOGS=""
    fi
fi

if [ -n "$LOGS" ]; then
    if echo "$LOGS" | grep -q "Kafka connectivity validation successful"; then
        check_pass "Kafka connectivity validation passed"
    else
        check_warn "Kafka connectivity validation message not found in logs"
    fi

    if echo "$LOGS" | grep -q "Configuring Kafka listener container factory"; then
        check_pass "Kafka listener container factory configured"
    else
        check_warn "Kafka listener container factory configuration message not found"
    fi

    if echo "$LOGS" | grep -q "Received tenant event"; then
        check_pass "Position service is receiving tenant events"
    else
        check_warn "No 'Received tenant event' messages found in logs"
    fi

    if echo "$LOGS" | grep -q "Successfully processed tenant event"; then
        check_pass "Position service is processing tenant events"
    else
        check_warn "No 'Successfully processed tenant event' messages found in logs"
    fi

    # Check for errors
    if echo "$LOGS" | grep -i "error\|exception" | head -5 > /tmp/errors.txt; then
        if [ -s /tmp/errors.txt ]; then
            check_warn "Errors found in position service logs:"
            head -3 /tmp/errors.txt
        fi
    fi
else
    check_warn "Could not retrieve position service logs"
fi

echo ""

# Step 7: Check database
echo "Step 7: Checking position database..."
echo ""

if [ "$DOCKER_MODE" = true ]; then
    DB_CMD="docker exec position-service-db psql -U postgres -d position_service"
else
    DB_CMD="psql -h localhost -U postgres -d position_service"
fi

if $DB_CMD -c "SELECT COUNT(*) FROM event_consumption_log;" 2>/dev/null | grep -q "[0-9]"; then
    EVENT_LOG_COUNT=$($DB_CMD -c "SELECT COUNT(*) FROM event_consumption_log;" 2>/dev/null | tail -2 | head -1 | xargs)
    check_pass "Event consumption log has $EVENT_LOG_COUNT entries"
else
    check_warn "Could not query event_consumption_log table"
fi

if $DB_CMD -c "SELECT COUNT(*) FROM dead_letter_queue;" 2>/dev/null | grep -q "[0-9]"; then
    DLQ_COUNT=$($DB_CMD -c "SELECT COUNT(*) FROM dead_letter_queue;" 2>/dev/null | tail -2 | head -1 | xargs)
    if [ "$DLQ_COUNT" -gt 0 ]; then
        check_warn "Dead letter queue has $DLQ_COUNT failed events"
        echo ""
        echo "Failed events:"
        $DB_CMD -c "SELECT event_id, tenant_id, error_message FROM dead_letter_queue LIMIT 3;" 2>/dev/null || true
    else
        check_pass "Dead letter queue is empty"
    fi
else
    check_warn "Could not query dead_letter_queue table"
fi

echo ""

# Summary
echo "=========================================="
echo "Diagnostic Summary"
echo "=========================================="
echo ""
echo "If all checks passed, the issue might be:"
echo "1. Events are not being published to the correct topic"
echo "2. Event format doesn't match TenantEvent class"
echo "3. Deserialization is failing silently"
echo "4. Schema initializer is not being invoked"
echo ""
echo "Next steps:"
echo "1. Check tenant management service logs to verify event publishing"
echo "2. Verify event JSON format in Kafdrop matches TenantEvent class"
echo "3. Enable DEBUG logging in position service"
echo "4. Check position service logs for deserialization errors"
echo "5. Check dead_letter_queue table for failed events"
echo ""
