package com.firstclub.membership;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

/**
 * FirstClub Membership Service — Entry Point
 *
 * Run with: mvn spring-boot:run
 * Swagger UI: http://localhost:8080/api/v1/swagger-ui.html
 * H2 Console: http://localhost:8080/api/v1/h2-console
 */
@SpringBootApplication
public class MembershipApplication {
    public static void main(String[] args) {
        SpringApplication.run(MembershipApplication.class, args);
    }
}
