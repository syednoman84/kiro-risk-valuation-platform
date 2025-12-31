-- Initialize Position Management Service Database
-- This script creates the necessary tables and indexes for the Position Management Service

-- Create the position_user role
CREATE USER position_user WITH PASSWORD 'position_password';

-- Grant privileges on the position_service database to position_user
GRANT ALL PRIVILEGES ON DATABASE position_service TO position_user;

-- Connect to position_service database for table creation
\c position_service

-- Create UploadStatus enum type
CREATE TYPE upload_status AS ENUM ('PENDING', 'IN_PROGRESS', 'COMPLETED', 'FAILED', 'PARTIAL_ERROR');

-- Create ValidationStatus enum type
CREATE TYPE validation_status AS ENUM ('VALID', 'INVALID', 'PARTIAL');

-- Create AuditAction enum type
CREATE TYPE audit_action AS ENUM ('UPLOAD', 'UPDATE', 'DELETE', 'MARK_AS_USED', 'MARK_AS_UNUSED');

-- Create AuditStatus enum type
CREATE TYPE audit_status AS ENUM ('SUCCESS', 'FAILURE');

-- ============================================================================
-- PUBLIC SCHEMA TABLES (Shared across all tenants)
-- ============================================================================

-- Tenant Table (Public Schema)
CREATE TABLE IF NOT EXISTS tenant (
    tenant_id VARCHAR(3) PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    is_active BOOLEAN DEFAULT TRUE,
    schema_name VARCHAR(255),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Create indexes for tenant
CREATE INDEX idx_tenant_is_active ON tenant(is_active);

-- Dead Letter Queue Table (Public Schema - for Kafka DLQ handling)
CREATE TABLE IF NOT EXISTS dead_letter_queue (
    id UUID PRIMARY KEY,
    event_id VARCHAR(255) NOT NULL,
    tenant_id VARCHAR(3) NOT NULL,
    event_type VARCHAR(255) NOT NULL,
    event_payload TEXT NOT NULL,
    error_message TEXT NOT NULL,
    retry_count INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL,
    retried_at TIMESTAMP
) WITH (fillfactor=70);

-- Create indexes for dead_letter_queue
CREATE INDEX idx_dead_letter_queue_event_id ON dead_letter_queue(event_id);
CREATE INDEX idx_dead_letter_queue_tenant_id ON dead_letter_queue(tenant_id);
CREATE INDEX idx_dead_letter_queue_created_at ON dead_letter_queue(created_at);
CREATE INDEX idx_dead_letter_queue_event_type ON dead_letter_queue(event_type);

-- Tenant Event Audit Log Table (Public Schema)
CREATE TABLE IF NOT EXISTS tenant_event_audit_log (
    id UUID PRIMARY KEY,
    event_id VARCHAR(255) NOT NULL,
    tenant_id VARCHAR(3) NOT NULL,
    event_type VARCHAR(255) NOT NULL,
    action VARCHAR(255) NOT NULL,
    status VARCHAR(50) NOT NULL,
    details TEXT,
    timestamp TIMESTAMP NOT NULL
);

-- Create indexes for tenant_event_audit_log
CREATE INDEX idx_tenant_event_audit_log_event_id ON tenant_event_audit_log(event_id);
CREATE INDEX idx_tenant_event_audit_log_tenant_id ON tenant_event_audit_log(tenant_id);
CREATE INDEX idx_tenant_event_audit_log_timestamp ON tenant_event_audit_log(timestamp);
CREATE INDEX idx_tenant_event_audit_log_event_type ON tenant_event_audit_log(event_type);
CREATE INDEX idx_tenant_event_audit_log_action ON tenant_event_audit_log(action);

-- Event Consumption Log Table (Public Schema)
CREATE TABLE IF NOT EXISTS event_consumption_log (
    id UUID PRIMARY KEY,
    event_id VARCHAR(255) NOT NULL UNIQUE,
    tenant_id VARCHAR(3) NOT NULL,
    event_type VARCHAR(255) NOT NULL,
    processed_at TIMESTAMP NOT NULL,
    status VARCHAR(50) NOT NULL,
    details TEXT,
    created_at TIMESTAMP NOT NULL
);

-- Create indexes for event_consumption_log
CREATE INDEX idx_event_consumption_log_event_id ON event_consumption_log(event_id);
CREATE INDEX idx_event_consumption_log_tenant_id ON event_consumption_log(tenant_id);
CREATE INDEX idx_event_consumption_log_timestamp ON event_consumption_log(processed_at);
CREATE INDEX idx_event_consumption_log_status ON event_consumption_log(status);
CREATE INDEX idx_event_consumption_log_event_type ON event_consumption_log(event_type);

-- ============================================================================
-- TENANT-SPECIFIC SCHEMA TABLES (Created per tenant)
-- ============================================================================

-- Position Metadata Table (Tenant-specific)
CREATE TABLE IF NOT EXISTS position_metadata (
    position_id UUID PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    upload_timestamp TIMESTAMP NOT NULL,
    file_size BIGINT,
    loan_count INTEGER,
    used_in_execution BOOLEAN DEFAULT FALSE,
    validation_status validation_status,
    upload_status upload_status,
    upload_progress INTEGER DEFAULT 0 CHECK (upload_progress >= 0 AND upload_progress <= 100),
    position_date DATE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Create indexes for position_metadata
CREATE INDEX idx_position_metadata_name ON position_metadata(name);
CREATE INDEX idx_position_metadata_upload_timestamp ON position_metadata(upload_timestamp);
CREATE INDEX idx_position_metadata_upload_status ON position_metadata(upload_status);
CREATE INDEX idx_position_metadata_used_in_execution ON position_metadata(used_in_execution);

-- Loan Table (Tenant-specific)
CREATE TABLE IF NOT EXISTS loan (
    loan_id VARCHAR(255) NOT NULL,
    position_id UUID NOT NULL,
    position_date DATE,
    current_loan_balance DECIMAL(19, 2),
    original_loan_balance DECIMAL(19, 2),
    term INTEGER,
    maturity_date DATE,
    interest_rate DECIMAL(10, 6),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (loan_id, position_id),
    FOREIGN KEY (position_id) REFERENCES position_metadata(position_id) ON DELETE CASCADE
);

-- Create indexes for loan
CREATE INDEX idx_loan_position_id ON loan(position_id);
CREATE INDEX idx_loan_loan_id ON loan(loan_id);

-- Payment Schedule Table (Tenant-specific)
CREATE TABLE IF NOT EXISTS payment_schedule (
    payment_schedule_id UUID PRIMARY KEY,
    loan_id VARCHAR(255) NOT NULL,
    position_id UUID NOT NULL,
    position_date DATE,
    start_date DATE,
    end_date DATE,
    interest_rate DECIMAL(10, 6),
    frequency VARCHAR(50),
    payment_type VARCHAR(50),
    num_payments INTEGER,
    amount DECIMAL(19, 2),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (position_id) REFERENCES position_metadata(position_id) ON DELETE CASCADE,
    FOREIGN KEY (loan_id, position_id) REFERENCES loan(loan_id, position_id) ON DELETE CASCADE
);

-- Create indexes for payment_schedule
CREATE INDEX idx_payment_schedule_position_id ON payment_schedule(position_id);
CREATE INDEX idx_payment_schedule_loan_id ON payment_schedule(loan_id);

-- Custom Field Table (Tenant-specific)
CREATE TABLE IF NOT EXISTS custom_field (
    custom_field_id UUID PRIMARY KEY,
    loan_id VARCHAR(255) NOT NULL,
    position_id UUID NOT NULL,
    position_date DATE,
    field_name VARCHAR(255),
    field_value TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (position_id) REFERENCES position_metadata(position_id) ON DELETE CASCADE,
    FOREIGN KEY (loan_id, position_id) REFERENCES loan(loan_id, position_id) ON DELETE CASCADE
);

-- Create indexes for custom_field
CREATE INDEX idx_custom_field_position_id ON custom_field(position_id);
CREATE INDEX idx_custom_field_loan_id ON custom_field(loan_id);

-- Rate Schedule Table (Tenant-specific)
CREATE TABLE IF NOT EXISTS rate_schedule (
    rate_schedule_id UUID PRIMARY KEY,
    loan_id VARCHAR(255) NOT NULL,
    position_id UUID NOT NULL,
    position_date DATE,
    term INTEGER,
    initial_fixed_rate_period INTEGER,
    initial_interest_rate DECIMAL(10, 6),
    index VARCHAR(50),
    margin DECIMAL(10, 6),
    rate_cap DECIMAL(10, 6),
    adjustment_frequency VARCHAR(50),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (position_id) REFERENCES position_metadata(position_id) ON DELETE CASCADE,
    FOREIGN KEY (loan_id, position_id) REFERENCES loan(loan_id, position_id) ON DELETE CASCADE
);

-- Create indexes for rate_schedule
CREATE INDEX idx_rate_schedule_position_id ON rate_schedule(position_id);
CREATE INDEX idx_rate_schedule_loan_id ON rate_schedule(loan_id);

-- Validation Error Table (Tenant-specific)
CREATE TABLE IF NOT EXISTS validation_error (
    validation_error_id UUID PRIMARY KEY,
    position_id UUID NOT NULL,
    csv_file VARCHAR(50),
    row_number INTEGER,
    column_name VARCHAR(255),
    error_message TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (position_id) REFERENCES position_metadata(position_id) ON DELETE CASCADE
);

-- Create indexes for validation_error
CREATE INDEX idx_validation_error_position_id ON validation_error(position_id);

-- Upload Queue Table (Tenant-specific - for database-backed queue provider)
CREATE TABLE IF NOT EXISTS upload_queue (
    message_id UUID PRIMARY KEY,
    position_id UUID NOT NULL,
    file_name VARCHAR(255),
    file_path VARCHAR(255),
    user_id VARCHAR(255),
    username VARCHAR(255),
    ip_address VARCHAR(45),
    status VARCHAR(50) DEFAULT 'PENDING',
    error_message TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (position_id) REFERENCES position_metadata(position_id) ON DELETE CASCADE
);

-- Create indexes for upload_queue
CREATE INDEX idx_upload_queue_status ON upload_queue(status);

-- Position Execution Mapping Table (Tenant-specific)
CREATE TABLE IF NOT EXISTS position_execution_mapping (
    mapping_id UUID PRIMARY KEY,
    position_id UUID NOT NULL,
    execution_id UUID NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (position_id) REFERENCES position_metadata(position_id) ON DELETE CASCADE,
    UNIQUE(position_id, execution_id)
);

-- Create indexes for position_execution_mapping
CREATE INDEX idx_position_execution_mapping_position_id ON position_execution_mapping(position_id);
CREATE INDEX idx_position_execution_mapping_execution_id ON position_execution_mapping(execution_id);

-- Position Audit Log Table (Tenant-specific)
CREATE TABLE IF NOT EXISTS position_audit_log (
    audit_log_id UUID PRIMARY KEY,
    position_id UUID NOT NULL,
    action audit_action,
    user_id VARCHAR(255),
    username VARCHAR(255),
    timestamp TIMESTAMP,
    details TEXT,
    ip_address VARCHAR(45),
    status audit_status,
    error_message TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (position_id) REFERENCES position_metadata(position_id) ON DELETE CASCADE
);

-- Create indexes for position_audit_log
CREATE INDEX idx_position_audit_log_position_id ON position_audit_log(position_id);
CREATE INDEX idx_position_audit_log_user_id ON position_audit_log(user_id);
CREATE INDEX idx_position_audit_log_timestamp ON position_audit_log(timestamp);
CREATE INDEX idx_position_audit_log_action ON position_audit_log(action);

-- Grant permissions to application user
GRANT ALL PRIVILEGES ON ALL TABLES IN SCHEMA public TO position_user;
GRANT ALL PRIVILEGES ON ALL SEQUENCES IN SCHEMA public TO position_user;
GRANT USAGE ON SCHEMA public TO position_user;
GRANT USAGE ON TYPE upload_status TO position_user;
GRANT USAGE ON TYPE validation_status TO position_user;
GRANT USAGE ON TYPE audit_action TO position_user;
GRANT USAGE ON TYPE audit_status TO position_user;
