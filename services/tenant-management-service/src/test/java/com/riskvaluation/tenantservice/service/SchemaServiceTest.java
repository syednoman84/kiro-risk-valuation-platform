package com.riskvaluation.tenantservice.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SchemaServiceTest {

    @Mock
    private JdbcTemplate jdbcTemplate;

    private SchemaService schemaService;

    @BeforeEach
    void setUp() {
        schemaService = new SchemaServiceImpl(jdbcTemplate);
    }

    @Test
    void testGetSchemaName_Success() {
        String schemaName = schemaService.getSchemaName("ABC");
        assertEquals("tenant_abc", schemaName);
    }

    @Test
    void testSchemaExists_True() {
        when(jdbcTemplate.queryForObject(anyString(), eq(Boolean.class), eq("tenant_abc")))
                .thenReturn(true);
        boolean exists = schemaService.schemaExists("ABC");
        assertTrue(exists);
    }

    @Test
    void testSchemaExists_False() {
        when(jdbcTemplate.queryForObject(anyString(), eq(Boolean.class), eq("tenant_abc")))
                .thenReturn(false);
        boolean exists = schemaService.schemaExists("ABC");
        assertFalse(exists);
    }

    @Test
    void testCreateSchema_Success() {
        when(jdbcTemplate.queryForObject(anyString(), eq(Boolean.class), eq("tenant_abc")))
                .thenReturn(false);
        schemaService.createSchema("ABC");
        verify(jdbcTemplate).execute(contains("CREATE SCHEMA"));
    }

    @Test
    void testDropSchema_Success() {
        when(jdbcTemplate.queryForObject(anyString(), eq(Boolean.class), eq("tenant_abc")))
                .thenReturn(true);
        schemaService.dropSchema("ABC");
        verify(jdbcTemplate).execute(contains("DROP SCHEMA"));
    }
}
