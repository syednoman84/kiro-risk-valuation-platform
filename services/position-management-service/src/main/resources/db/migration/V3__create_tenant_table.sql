-- Create tenant table in public schema
-- This table stores metadata for all tenants in the system

CREATE TABLE IF NOT EXISTS public.tenant (
    tenant_id VARCHAR(3) PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    is_active BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Create index on is_active for faster queries
CREATE INDEX IF NOT EXISTS idx_tenant_is_active ON public.tenant(is_active);

-- Create index on created_at for sorting
CREATE INDEX IF NOT EXISTS idx_tenant_created_at ON public.tenant(created_at);

-- Add comment to table
COMMENT ON TABLE public.tenant IS 'Stores metadata for all tenants in the system. Each tenant has a unique 3-letter ID and a human-readable name.';

-- Add comments to columns
COMMENT ON COLUMN public.tenant.tenant_id IS 'Unique 3-letter tenant identifier (e.g., ABC, XYZ)';
COMMENT ON COLUMN public.tenant.name IS 'Human-readable tenant name (e.g., Acme Corporation)';
COMMENT ON COLUMN public.tenant.description IS 'Optional description of the tenant';
COMMENT ON COLUMN public.tenant.is_active IS 'Whether the tenant is active (true) or deactivated (false)';
COMMENT ON COLUMN public.tenant.created_at IS 'Timestamp when the tenant was created';
COMMENT ON COLUMN public.tenant.updated_at IS 'Timestamp when the tenant was last updated';
