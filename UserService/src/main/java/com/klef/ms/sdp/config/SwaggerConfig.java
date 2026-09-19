package com.klef.ms.sdp.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

public class SwaggerConfig {

    @Bean
    public OpenAPI userServiceOpenAPI() {

        return new OpenAPI()
                .info(new Info()
                        .title("EduAssess Global - User Service API")
                        .description(
                                "REST APIs for managing students, teachers, and administrators"
                        )
                        .version("1.0.0"));
    }
}
