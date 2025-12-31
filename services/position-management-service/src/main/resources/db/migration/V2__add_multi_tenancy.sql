-- Schema-per-tenant multi-tenancy migration
-- This migration is kept for reference but is not used with schema-per-tenant approach
-- Each tenant gets their own schema (tenant_<tenant_id>)
-- Tables are created automatically by Hibernate in each tenant schema

-- Note: With schema-per-tenant approach:
-- 1. Each tenant has their own database schema
-- 2. No tenant_id column needed in tables
-- 3. Complete data isolation at database level
-- 4. Tenant identification via schema name

-- Example tenant schema creation (done programmatically):
-- CREATE SCHEMA tenant_11111111_1111_1111_1111_111111111111;
-- CREATE SCHEMA tenant_22222222_2222_2222_2222_222222222222;
