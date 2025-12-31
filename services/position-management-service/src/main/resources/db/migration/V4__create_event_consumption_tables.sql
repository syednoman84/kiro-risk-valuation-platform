-- Event Consumption Infrastructure Tables
-- These tables track event consumption, failures, and audit trails for the event consumer

-- Create event_consumption_log table
-- Tracks all events consumed and processed by the event consumer
CREATE TABLE IF NOT EXISTS public.event_consumption_log (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    event_id VARCHAR(255) NOT NULL UNIQUE,
    tenant_id VARCHAR(3) NOT NULL,
    event_type VARCHAR(255) NOT NULL,
    processed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    status VARCHAR(50) NOT NULL,
    details TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Create indexes for efficient querying
CREATE INDEX IF NOT EXISTS idx_event_consumption_log_event_id ON public.event_consumption_log(event_id);
CREATE INDEX IF NOT EXISTS idx_event_consumption_log_tenant_id ON public.event_consumption_log(tenant_id);
CREATE INDEX IF NOT EXISTS idx_event_consumption_log_timestamp ON public.event_consumption_log(processed_at);
CREATE INDEX IF NOT EXISTS idx_event_consumption_log_status ON public.event_consumption_log(status);
CREATE INDEX IF NOT EXISTS idx_event_consumption_log_event_type ON public.event_consumption_log(event_type);

-- Add comments to table
COMMENT ON TABLE public.event_consumption_log IS 'Tracks all events consumed and processed by the event consumer for idempotency and audit purposes';
COMMENT ON COLUMN public.event_consumption_log.id IS 'Unique identifier for the consumption log entry';
COMMENT ON COLUMN public.event_consumption_log.event_id IS 'Unique event identifier from the message broker (used for idempotency)';
COMMENT ON COLUMN public.event_consumption_log.tenant_id IS 'Tenant ID associated with the event';
COMMENT ON COLUMN public.event_consumption_log.event_type IS 'Type of event (e.g., TenantCreatedEvent, TenantUpdatedEvent)';
COMMENT ON COLUMN public.event_consumption_log.processed_at IS 'Timestamp when the event was processed';
COMMENT ON COLUMN public.event_consumption_log.status IS 'Processing status (SUCCESS, FAILURE, PENDING)';
COMMENT ON COLUMN public.event_consumption_log.details IS 'Additional details about the processing';
COMMENT ON COLUMN public.event_consumption_log.created_at IS 'Timestamp when the log entry was created';

-- Create dead_letter_queue table
-- Stores events that failed processing after all retries
CREATE TABLE IF NOT EXISTS public.dead_letter_queue (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    event_id VARCHAR(255) NOT NULL,
    tenant_id VARCHAR(3) NOT NULL,
    event_type VARCHAR(255) NOT NULL,
    event_payload TEXT NOT NULL,
    error_message TEXT NOT NULL,
    retry_count INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    retried_at TIMESTAMP
);

-- Create indexes for efficient querying
CREATE INDEX IF NOT EXISTS idx_dead_letter_queue_event_id ON public.dead_letter_queue(event_id);
CREATE INDEX IF NOT EXISTS idx_dead_letter_queue_tenant_id ON public.dead_letter_queue(tenant_id);
CREATE INDEX IF NOT EXISTS idx_dead_letter_queue_created_at ON public.dead_letter_queue(created_at);
CREATE INDEX IF NOT EXISTS idx_dead_letter_queue_event_type ON public.dead_letter_queue(event_type);

-- Add comments to table
COMMENT ON TABLE public.dead_letter_queue IS 'Stores events that failed processing after all retries for manual investigation and retry';
COMMENT ON COLUMN public.dead_letter_queue.id IS 'Unique identifier for the dead letter queue entry';
COMMENT ON COLUMN public.dead_letter_queue.event_id IS 'Original event ID from the message broker';
COMMENT ON COLUMN public.dead_letter_queue.tenant_id IS 'Tenant ID associated with the event';
COMMENT ON COLUMN public.dead_letter_queue.event_type IS 'Type of event that failed';
COMMENT ON COLUMN public.dead_letter_queue.event_payload IS 'Original event payload as JSON';
COMMENT ON COLUMN public.dead_letter_queue.error_message IS 'Error message from the last failed attempt';
COMMENT ON COLUMN public.dead_letter_queue.retry_count IS 'Number of retry attempts made';
COMMENT ON COLUMN public.dead_letter_queue.created_at IS 'Timestamp when the event was sent to DLQ';
COMMENT ON COLUMN public.dead_letter_queue.retried_at IS 'Timestamp when the event was manually retried (if applicable)';

-- Create tenant_event_audit_log table
-- Maintains a complete audit trail of all tenant-related events
CREATE TABLE IF NOT EXISTS public.tenant_event_audit_log (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    event_id VARCHAR(255) NOT NULL,
    tenant_id VARCHAR(3) NOT NULL,
    event_type VARCHAR(255) NOT NULL,
    action VARCHAR(50) NOT NULL,
    status VARCHAR(50) NOT NULL,
    details TEXT,
    timestamp TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Create indexes for efficient querying
CREATE INDEX IF NOT EXISTS idx_tenant_event_audit_log_event_id ON public.tenant_event_audit_log(event_id);
CREATE INDEX IF NOT EXISTS idx_tenant_event_audit_log_tenant_id ON public.tenant_event_audit_log(tenant_id);
CREATE INDEX IF NOT EXISTS idx_tenant_event_audit_log_timestamp ON public.tenant_event_audit_log(timestamp);
CREATE INDEX IF NOT EXISTS idx_tenant_event_audit_log_event_type ON public.tenant_event_audit_log(event_type);
CREATE INDEX IF NOT EXISTS idx_tenant_event_audit_log_action ON public.tenant_event_audit_log(action);

-- Add comments to table
COMMENT ON TABLE public.tenant_event_audit_log IS 'Maintains a complete audit trail of all tenant-related events for compliance and troubleshooting';
COMMENT ON COLUMN public.tenant_event_audit_log.id IS 'Unique identifier for the audit log entry';
COMMENT ON COLUMN public.tenant_event_audit_log.event_id IS 'Event ID for traceability';
COMMENT ON COLUMN public.tenant_event_audit_log.tenant_id IS 'Tenant ID associated with the event';
COMMENT ON COLUMN public.tenant_event_audit_log.event_type IS 'Type of event (e.g., TenantCreatedEvent, TenantUpdatedEvent)';
COMMENT ON COLUMN public.tenant_event_audit_log.action IS 'Action performed (CREATED, UPDATED, DELETED, ACTIVATED, DEACTIVATED)';
COMMENT ON COLUMN public.tenant_event_audit_log.status IS 'Status of the action (SUCCESS, FAILURE)';
COMMENT ON COLUMN public.tenant_event_audit_log.details IS 'Additional details about the action';
COMMENT ON COLUMN public.tenant_event_audit_log.timestamp IS 'Timestamp when the event was processed';
