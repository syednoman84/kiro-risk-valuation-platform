-----------------------------------------------
-- Validation Queries after Tenant Creation --
-----------------------------------------------

1. Event Store Table (public.event_store)
-- Check all events persisted
SELECT * FROM public.event_store ORDER BY created_at DESC;

-- Check event count by type
SELECT event_type, COUNT(*) as count FROM public.event_store GROUP BY event_type;

-- Check events for a specific tenant
SELECT * FROM public.event_store WHERE tenant_id = 'ABC' ORDER BY sequence_number;

-- Verify sequence numbers are incrementing per tenant
SELECT tenant_id, sequence_number FROM public.event_store ORDER BY tenant_id, sequence_number;

-- Check event payload (JSONB)
SELECT event_id, event_type, event_payload FROM public.event_store LIMIT 5;
2. Event Sequence Table (public.event_sequence)
-- Check sequence tracking per tenant
SELECT * FROM public.event_sequence;

-- Verify next sequence number matches event count
SELECT es.tenant_id, es.next_sequence_number, COUNT(pe.event_id) as event_count
FROM public.event_sequence es
LEFT JOIN public.event_store pe ON es.tenant_id = pe.tenant_id
GROUP BY es.tenant_id, es.next_sequence_number;
3. Tenant Table (public.tenant)
-- Check all tenants created
SELECT * FROM public.tenant;

-- Verify tenant schema names
SELECT tenant_id, schema_name, is_active FROM public.tenant;

-- Check creation timestamps
SELECT tenant_id, created_at, updated_at FROM public.tenant ORDER BY created_at DESC;
4. Audit Log Table (public.audit_log)
-- Check audit trail for tenant operations
SELECT * FROM public.audit_log WHERE tenant_id = 'ABC' ORDER BY timestamp DESC;

-- Check operation types
SELECT operation, COUNT(*) FROM public.audit_log GROUP BY operation;

-- Verify user who performed operations
SELECT DISTINCT user_id, username FROM public.audit_log;
5. Event Ordering Validation
-- Verify events are in order per tenant
SELECT tenant_id, sequence_number, event_type, timestamp 
FROM public.event_store 
WHERE tenant_id = 'ABC'
ORDER BY sequence_number;

-- Check for gaps in sequence numbers
SELECT tenant_id, sequence_number 
FROM public.event_store 
WHERE tenant_id = 'ABC'
ORDER BY sequence_number;
6. Event Payload Validation
-- View event payload as JSON
SELECT 
  event_id,
  event_type,
  event_payload->>'tenantId' as tenant_id,
  event_payload->>'userId' as user_id,
  event_payload->>'timestamp' as timestamp
FROM public.event_store
LIMIT 10;

-- Extract specific fields from JSONB
SELECT 
  event_id,
  event_payload->'tenantName' as tenant_name,
  event_payload->'schemaName' as schema_name
FROM public.event_store
WHERE event_type = 'TENANT_CREATED';
7. Data Integrity Checks
-- Verify all events have required fields
SELECT COUNT(*) as missing_event_id FROM public.event_store WHERE event_id IS NULL;
SELECT COUNT(*) as missing_tenant_id FROM public.event_store WHERE tenant_id IS NULL;
SELECT COUNT(*) as missing_timestamp FROM public.event_store WHERE timestamp IS NULL;

-- Check for orphaned events (events for non-existent tenants)
SELECT DISTINCT pe.tenant_id 
FROM public.event_store pe
LEFT JOIN public.tenant t ON pe.tenant_id = t.tenant_id
WHERE t.tenant_id IS NULL;
8. Performance Metrics

-- Check event creation rate
SELECT DATE(created_at), COUNT(*) as events_per_day
FROM public.event_store
GROUP BY DATE(created_at)
ORDER BY DATE(created_at) DESC;

-- Check average event payload size
SELECT 
  event_type,
  AVG(LENGTH(event_payload::text)) as avg_size,
  MAX(LENGTH(event_payload::text)) as max_size
FROM public.event_store
GROUP BY event_type;

-- Check database size
SELECT 
  schemaname,
  tablename,
  pg_size_pretty(pg_total_relation_size(schemaname||'.'||tablename)) as size
FROM pg_tables
WHERE schemaname = 'public'
ORDER BY pg_total_relation_size(schemaname||'.'||tablename) DESC;

-- Event-Driven Architecture Validation
SELECT 'Tenant Count' as check_name, COUNT(*) as value FROM public.tenant
UNION ALL
SELECT 'Total Events', COUNT(*) FROM public.event_store
UNION ALL
SELECT 'Event Types', COUNT(DISTINCT event_type) FROM public.event_store
UNION ALL
SELECT 'Tenants with Events', COUNT(DISTINCT tenant_id) FROM public.event_store
UNION ALL
SELECT 'Audit Log Entries', COUNT(*) FROM public.audit_log;

