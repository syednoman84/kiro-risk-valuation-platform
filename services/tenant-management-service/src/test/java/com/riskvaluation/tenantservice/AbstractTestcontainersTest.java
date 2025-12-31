package com.riskvaluation.tenantservice;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Abstract base class for integration tests.
 * 
 * This class provides a foundation for integration tests that use H2 in-memory database.
 * Tests extending this class will have access to Spring Boot context and database.
 * 
 * Usage:
 * ```java
 * @SpringBootTest
 * class MyIntegrationTest extends AbstractTestcontainersTest {
 *     // Your tests here
 * }
 * ```
 */
@SpringBootTest
@ActiveProfiles("test")
public abstract class AbstractTestcontainersTest {
    // Base class for integration tests with H2 in-memory database
}
