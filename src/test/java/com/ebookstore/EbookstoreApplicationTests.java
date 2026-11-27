package com.ebookstore;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

/**
 * Smoke test: verifies the Spring application context loads successfully.
 *
 * <p>Uses the {@code test} profile with an in-memory H2 database so that
 * no external PostgreSQL instance is required during CI.  Flyway migrations
 * are disabled in this profile; schema validation is not needed at this stage.
 */
@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:ebookstore_test;DB_CLOSE_DELAY=-1;MODE=PostgreSQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "app.jwt.secret=testsecretvaluethatisatleast256bitslong1234567890ab",
        "app.jwt.access-token-expiry=900000",
        "app.jwt.refresh-token-expiry=604800000"
})
class EbookstoreApplicationTests {

    @Test
    void contextLoads() {
        // Passes if the Spring context starts without errors.
    }
}
