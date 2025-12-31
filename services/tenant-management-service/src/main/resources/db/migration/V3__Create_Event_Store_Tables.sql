-- Create event_store table for persisting events
CREATE TABLE IF NOT EXISTS public.event_store (
    event_id VARCHAR(36) PRIMARY KEY,
    event_type VARCHAR(50) NOT NULL,
    tenant_id VARCHAR(3) NOT NULL,
    timestamp TIMESTAMP NOT NULL,
    source VARCHAR(100) NOT NULL,
    version INTEGER NOT NULL,
    sequence_number BIGINT NOT NULL,
    user_id VARCHAR(255),
    username VARCHAR(255),
    event_payload JSONB,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Create indexes for efficient querying
CREATE INDEX idx_event_store_tenant_id ON public.event_store(tenant_id);
CREATE INDEX idx_event_store_event_type ON public.event_store(event_type);
CREATE INDEX idx_event_store_timestamp ON public.event_store(timestamp);
CREATE INDEX idx_event_store_tenant_sequence ON public.event_store(tenant_id, sequence_number);
CREATE INDEX idx_event_store_user_id ON public.event_store(user_id);

-- Create event_sequence table for tracking sequence numbers per tenant
CREATE TABLE IF NOT EXISTS public.event_sequence (
    tenant_id VARCHAR(3) PRIMARY KEY,
    next_sequence_number BIGINT NOT NULL DEFAULT 1,
    last_updated TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Create index for efficient lookups
CREATE INDEX idx_event_sequence_tenant_id ON public.event_sequence(tenant_id);
