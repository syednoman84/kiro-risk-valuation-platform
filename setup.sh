#!/bin/bash

# Risk Valuation Platform - Local Setup Script
# This script automates the setup of all services locally using Docker Compose

set -e

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# Functions
print_header() {
    echo -e "${BLUE}========================================${NC}"
    echo -e "${BLUE}$1${NC}"
    echo -e "${BLUE}========================================${NC}"
}

print_success() {
    echo -e "${GREEN}✓ $1${NC}"
}

print_error() {
    echo -e "${RED}✗ $1${NC}"
}

print_warning() {
    echo -e "${YELLOW}⚠ $1${NC}"
}

print_info() {
    echo -e "${BLUE}ℹ $1${NC}"
}

# Check prerequisites
check_prerequisites() {
    print_header "Checking Prerequisites"
    
    # Check Docker
    if ! command -v docker &> /dev/null; then
        print_error "Docker is not installed"
        exit 1
    fi
    print_success "Docker is installed"
    
    # Check Docker Compose
    if ! command -v docker-compose &> /dev/null; then
        print_error "Docker Compose is not installed"
        exit 1
    fi
    print_success "Docker Compose is installed"
    
    # Check Docker daemon
    if ! docker ps &> /dev/null; then
        print_error "Docker daemon is not running"
        exit 1
    fi
    print_success "Docker daemon is running"
    
    # Check available ports
    print_info "Checking required ports..."
    local ports=(8080 8081 8082 8180 5432 5433 5434 5435)
    for port in "${ports[@]}"; do
        if lsof -Pi :$port -sTCP:LISTEN -t >/dev/null 2>&1; then
            print_warning "Port $port is already in use"
        fi
    done
}

# Create environment file
setup_env() {
    print_header "Setting Up Environment"
    
    if [ -f .env ]; then
        print_warning ".env file already exists"
        read -p "Do you want to overwrite it? (y/n) " -n 1 -r
        echo
        if [[ ! $REPLY =~ ^[Yy]$ ]]; then
            print_info "Keeping existing .env file"
            return
        fi
    fi
    
    if [ -f .env.example ]; then
        cp .env.example .env
        print_success ".env file created from .env.example"
    else
        print_error ".env.example not found"
        exit 1
    fi
}

# Start services
start_services() {
    print_header "Starting Services"
    
    print_info "Starting Docker Compose services..."
    docker-compose up -d
    
    print_success "Services started"
    print_info "Waiting for services to be healthy..."
    
    # Wait for services to be healthy
    local max_attempts=60
    local attempt=0
    
    while [ $attempt -lt $max_attempts ]; do
        local healthy_count=$(docker-compose ps --services --filter "status=running" | wc -l)
        local total_services=$(docker-compose ps --services | wc -l)
        
        echo -ne "\rServices running: $healthy_count/$total_services"
        
        if [ $healthy_count -eq $total_services ]; then
            echo
            break
        fi
        
        sleep 2
        ((attempt++))
    done
    
    if [ $attempt -eq $max_attempts ]; then
        print_warning "Services did not become healthy within timeout"
    else
        print_success "All services are running"
    fi
}

# Display service information
display_info() {
    print_header "Service Information"
    
    echo
    echo -e "${GREEN}Keycloak OAuth2 Server${NC}"
    echo "  Admin Console: http://localhost:8180/admin"
    echo "  Username: admin"
    echo "  Password: admin_password"
    echo
    
    echo -e "${GREEN}Tenant Management Service${NC}"
    echo "  API: http://localhost:8081"
    echo "  Health: http://localhost:8081/actuator/health"
    echo "  Database: localhost:5434 (tenant_management)"
    echo
    
    echo -e "${GREEN}Position Management Service${NC}"
    echo "  API: http://localhost:8080"
    echo "  Health: http://localhost:8080/actuator/health"
    echo "  Database: localhost:5432 (position_service)"
    echo
    
    echo -e "${GREEN}Audit Logging Service${NC}"
    echo "  API: http://localhost:8082"
    echo "  Health: http://localhost:8082/actuator/health"
    echo "  Database: localhost:5435 (audit_logs)"
    echo
}

# Display useful commands
display_commands() {
    print_header "Useful Commands"
    
    echo
    echo -e "${YELLOW}View Logs:${NC}"
    echo "  docker-compose logs -f                    # All services"
    echo "  docker-compose logs -f tenant-service     # Tenant service"
    echo "  docker-compose logs -f position-service   # Position service"
    echo "  docker-compose logs -f keycloak           # Keycloak"
    echo
    
    echo -e "${YELLOW}Manage Services:${NC}"
    echo "  docker-compose ps                         # Show status"
    echo "  docker-compose restart                    # Restart all"
    echo "  docker-compose stop                       # Stop all"
    echo "  docker-compose down                       # Stop and remove"
    echo "  docker-compose down -v                    # Stop and remove data"
    echo
    
    echo -e "${YELLOW}Database Access:${NC}"
    echo "  psql -h localhost -p 5434 -U postgres -d tenant_management"
    echo "  psql -h localhost -p 5432 -U postgres -d position_service"
    echo "  psql -h localhost -p 5435 -U postgres -d audit_logs"
    echo
}

# Main execution
main() {
    print_header "Risk Valuation Platform - Local Setup"
    
    check_prerequisites
    setup_env
    start_services
    display_info
    display_commands
    
    print_header "Setup Complete!"
    print_success "All services are running"
    print_info "For detailed information, see LOCAL_SETUP_GUIDE.md"
}

# Run main function
main
