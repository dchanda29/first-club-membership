package com.firstclub.membership.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI firstClubOpenAPI() {
        return new OpenAPI()
            .info(new Info()
                .title("FirstClub Membership API")
                .description("Tiered Membership Program — Silver / Gold / Platinum subscriptions with configurable benefits")
                .version("1.0.0")
                .contact(new Contact().name("FirstClub Engineering").email("eng@firstclub.com"))
                .license(new License().name("Internal")))
            .servers(List.of(
                new Server().url("/api/v1").description("Local dev server")
            ));
    }
}
