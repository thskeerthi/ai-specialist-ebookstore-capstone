package com.ebookstore;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * AI-Powered E-Bookstore — application entry point.
 *
 * <p>Spring Boot auto-configuration picks up all {@code @Component},
 * {@code @Service}, {@code @Repository}, and {@code @Controller} beans
 * within the {@code com.ebookstore} package hierarchy.
 *
 * <p>Flyway migrations run automatically on startup (see {@code application.yml}).
 *
 * <p>{@link ConfigurationPropertiesScan} registers all
 * {@code @ConfigurationProperties} classes found in this package tree.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class EbookstoreApplication {

    public static void main(String[] args) {
        SpringApplication.run(EbookstoreApplication.class, args);
    }
}
