package com.slashcode.supportticket.config;

import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;

@Configuration
@OpenAPIDefinition(
		info = @Info(
				title = "Support Ticket Management System APIs",
				version = "1.0.0",
				description = "REST APIs for Support Ticket Management System"
				),
		security = {
				@SecurityRequirement(name = "bearerAuth")
		}
		)
@SecurityScheme(
		name = "bearerAuth",
		type = SecuritySchemeType.HTTP,
		scheme = "bearer",
		bearerFormat = "JWT",
		description = "Enter Your JWT access token"
		)
public class OpenApiConfig {

}
