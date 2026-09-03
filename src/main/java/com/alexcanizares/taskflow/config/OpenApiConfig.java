package com.alexcanizares.taskflow.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI taskFlowOpenAPI() {
        return new OpenAPI().info(new Info()
                .title("TaskFlow API")
                .description("A small REST API for managing projects and their tasks.")
                .version("0.0.1")
                .license(new License().name("MIT")));
    }
}
