-- Create tenant table in public schema
CREATE TABLE IF NOT EXISTS public.tenant (
    tenant_id VARCHAR(3) PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    schema_name VARCHAR(255) NOT NULL UNIQUE,
    is_active BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    description VARCHAR(1000)
);

-- Create indexes for efficient querying
CREATE INDEX idx_tenant_name ON public.tenant(name);
CREATE INDEX idx_tenant_schema_name ON public.tenant(schema_name);
CREATE INDEX idx_tenant_is_active ON public.tenant(is_active);
